/*
 * QSN-lite - 轻量级 Android 地震监测与地震预警应用
 * Copyright (C) 2026 zhou18169621778-art
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.example.eew.testlite.data

import org.w3c.dom.Element
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory

/** JMA 海啸电文（VTSE）: eqvol feed 选电文 → 拉正文 → 结构化预警区。 */
object TsunamiRepository {

    // 海啸电文不在 extra.xml（全分类 500+ 条却无 VTSE），在 eqvol.xml 里
    private const val FEED_URL = "https://www.data.jma.go.jp/developer/xml/feed/eqvol.xml"
    private const val TTL_MS = 5 * 60 * 1000L

    @Volatile
    private var cacheTime = 0L

    @Volatile
    private var cache: List<Tsunami> = emptyList()

    /**
     * 拉取最新 JMA 海啸电文并与已有卡片合并。
     * 网络失败直接抛出，由调用方保留旧数据；feed 中无 VTSE 时不做额外解除标记，
     * JMA 海啸由 ValidDateTime 到期或解除报（InfoType 解除/取消）结束。
     */
    suspend fun fetchLatest(existing: List<Tsunami>): List<Tsunami> {
        val now = System.currentTimeMillis()
        if (now - cacheTime < TTL_MS) {
            return mergeHistory(existing, cache)
        }
        val feedXml = requestText(FEED_URL)
        val href = pickVtseHref(feedXml)
        if (href.isBlank()) {
            cache = emptyList()
            cacheTime = now
            return mergeHistory(existing, emptyList())
        }
        val xml = requestText(href)
        val parsed = parseJmaVtse(xml, href)
        cache = listOfNotNull(parsed)
        cacheTime = now
        return mergeHistory(existing, cache)
    }

    /** 从 eqvol feed 中找津波电文 entry，返回其 link@href。 */
    internal fun pickVtseHref(feedXml: String): String {
        val doc = newDoc().parse(feedXml.byteInputStream())
        val entries = all(doc.documentElement, "entry")
        val vtseRegex = Regex("_(VTSE\\d+)_")
        val entry = entries.firstOrNull { e ->
            val href = first(e, "link")?.getAttribute("href").orEmpty()
            vtseRegex.containsMatchIn(href) ||
                first(e, "title")?.textContent?.contains("津波") == true
        } ?: return ""
        return first(entry, "link")?.getAttribute("href")?.trim().orEmpty()
    }

    /**
     * 真实 VTSE41 结构: Kind 在 Item/Category/Kind 下, FirstHeight/MaxHeight 在 Item 下,
     * 波高在 Item/MaxHeight/jmx_eb:TsunamiHeight（文本数值，可读文案在 description 属性）。
     */
    internal fun parseJmaVtse(xml: String, href: String = ""): Tsunami? {
        val doc = newDoc().parse(xml.byteInputStream())
        val root = doc.documentElement
        val head = first(root, "Head") ?: return null
        val reportTime = parseJst(text(head, "ReportDateTime")) ?: return null
        val infoType = text(head, "InfoType")
        val isCancel = infoType.contains("解除") || infoType.contains("取消")
        val eventId = text(head, "EventID")
        val headline = first(head, "Headline")
            ?.let { first(it, "Text")?.textContent?.trim().orEmpty() }
            .orEmpty()
        val validUntil = parseJst(text(head, "ValidDateTime")) ?: 0L
        val agency = first(root, "EditorialOffice")?.textContent?.trim().orEmpty()

        val areas = ArrayList<TsunamiArea>()
        var cancelKind = false
        val forecast = first(root, "Tsunami")?.let { first(it, "Forecast") }
        val items = forecast?.let { all(it, "Item") } ?: emptyList()
        for (item in items) {
            val category = first(item, "Category")
            val kindName = (category?.let { first(it, "Kind") } ?: first(item, "Kind"))
                ?.let { first(it, "Name") }
                ?.textContent?.trim().orEmpty()
            if (kindName.contains("解除")) {
                cancelKind = true
                continue
            }
            val grade = when {
                kindName.contains("大津波") -> TsunamiGrade.MAJOR_WARNING
                kindName.contains("津波警報") -> TsunamiGrade.WARNING
                kindName.contains("津波注意報") -> TsunamiGrade.WATCH
                // 「津波予報（若干の海面変動）」没有警报/注意报等级, 但仍要出卡片
                kindName.contains("津波予報") -> TsunamiGrade.UNKNOWN
                else -> continue
            }
            val firstHeight = first(item, "FirstHeight")
            val arrival = firstHeight
                ?.let { first(it, "ArrivalTime")?.textContent?.trim().orEmpty() }
                .orEmpty()
            val immediate = firstHeight
                ?.let { first(it, "Condition")?.textContent?.contains("ただちに") == true } ?: false
            val maxHeightNode = first(item, "MaxHeight")
            val heightNode = maxHeightNode
                ?.let { first(it, "TsunamiHeight") ?: first(it, "Height") }
            val heightRaw = heightNode?.textContent?.trim().orEmpty()
            val heightDesc = heightNode
                ?.getAttribute("description")?.trim().orEmpty()
                .ifBlank { heightRaw }
            // 波高未知时 JMA 写 "NaN", 不能当成有效数值
            val heightValue = heightRaw.toDoubleOrNull()?.takeIf { !it.isNaN() }
                ?: parseHeightMeters(heightDesc)
            val arrivalTime = parseJst(arrival) ?: 0L
            for (area in all(item, "Area")) {
                val name = first(area, "Name")?.textContent?.trim().orEmpty()
                if (name.isBlank()) continue
                areas.add(
                    TsunamiArea(
                        grade = grade,
                        immediate = immediate,
                        name = name,
                        arrivalTimeMillis = arrivalTime,
                        maxHeightDesc = heightDesc,
                        maxHeightValue = heightValue
                    )
                )
            }
        }
        val cancelled = isCancel || (areas.isEmpty() && cancelKind)
        if (areas.isEmpty() && !cancelled) return null
        val allUnknown = areas.isNotEmpty() && areas.all { it.grade == TsunamiGrade.UNKNOWN }
        val title = when {
            cancelled -> "津波解除"
            allUnknown -> "津波予報"
            else -> "津波警報・注意報"
        }
        return Tsunami(
            id = "jma_" + eventId.ifBlank { reportTime.toString() },
            issueTimeMillis = reportTime,
            cancelled = cancelled,
            areas = areas,
            title = title,
            summary = headline,
            url = href,
            validUntilMillis = validUntil,
            agency = agency
        )
    }

    /**
     * 新抓取结果与已有卡片合并: 旧报文不删除, 同 id 以新结果为准；
     * 被同源更新报文取代的旧卡片标记为解除, 仍留在列表里可回看。
     */
    internal fun mergeHistory(existing: List<Tsunami>, fresh: List<Tsunami>): List<Tsunami> {
        val merged = expireItems((fresh + existing).distinctBy { it.id })
        val newest = merged.maxOfOrNull { it.issueTimeMillis } ?: return merged
        return merged.map { t ->
            if (!t.cancelled && t.issueTimeMillis < newest) {
                t.copy(cancelled = true)
            } else {
                t
            }
        }.sortedByDescending { it.issueTimeMillis }
    }

    /** 有效期 (JMA ValidDateTime) 到了就由客户端自行作废, 卡片原地改成解除。 */
    internal fun expireItems(items: List<Tsunami>): List<Tsunami> {
        val now = System.currentTimeMillis()
        return items.map { t ->
            if (!t.cancelled && t.validUntilMillis > 0 && now >= t.validUntilMillis) {
                t.copy(cancelled = true, title = "津波解除")
            } else {
                t
            }
        }
    }

    /** 波高文本 → 米: "3m"/"10m超"/"5m程度"/"0.2m"; 无数值返回 0 */
    private fun parseHeightMeters(desc: String): Double {
        val m = Regex("(\\d+(?:\\.\\d+)?)\\s*m").find(desc) ?: return 0.0
        return m.groupValues[1].toDoubleOrNull() ?: 0.0
    }

    /** "2026-12-18T22:00:00+09:00" -> epoch */
    private fun parseJst(value: String?): Long? {
        val v = value?.trim().orEmpty()
        if (v.isBlank()) return null
        for (pattern in listOf("yyyy-MM-dd'T'HH:mm:ssXXX", "yyyy-MM-dd'T'HH:mm:ss.SSSXXX")) {
            try {
                return SimpleDateFormat(pattern, Locale.US).parse(v)?.time
            } catch (_: Exception) {
                // 尝试下一种格式
            }
        }
        return null
    }

    private fun requestText(urlString: String): String {
        val connection = URL(urlString).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 12000
            connection.readTimeout = 12000
            connection.requestMethod = "GET"
            connection.setRequestProperty("User-Agent", "Mozilla/5.0 (EarthquakeMonitor)")
            if (connection.responseCode !in 200..299) {
                throw RuntimeException("HTTP ${connection.responseCode}")
            }
            return BufferedReader(InputStreamReader(connection.inputStream, "UTF-8"))
                .use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private fun newDoc() = DocumentBuilderFactory.newInstance().apply {
        isNamespaceAware = true
    }.newDocumentBuilder()

    private fun text(parent: Element, tag: String): String =
        first(parent, tag)?.textContent?.trim().orEmpty()

    private fun first(parent: Element, tag: String): Element? {
        val nodes = parent.getElementsByTagNameNS("*", tag)
        return if (nodes.length > 0) nodes.item(0) as? Element else null
    }

    private fun all(parent: Element, tag: String): List<Element> {
        val nodes = parent.getElementsByTagNameNS("*", tag)
        return (0 until nodes.length).mapNotNull { nodes.item(it) as? Element }
    }
}
