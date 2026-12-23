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

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class TsunamiRepositoryTest {

    private fun fixture(name: String): String =
        javaClass.classLoader!!.getResourceAsStream(name)!!.bufferedReader().use { it.readText() }

    @Test
    fun parsesRealForecastBulletin() {
        // 实际拉取的 2026-12-18 VTSE41: Kind 在 Category 下, 波高在 Item/MaxHeight/jmx_eb:TsunamiHeight
        val href = "https://www.data.jma.go.jp/developer/xml/data/20261218130055_0_VTSE41_010000.xml"
        val t = TsunamiRepository.parseJmaVtse(fixture("vtse41_forecast.xml"), href)
        assertNotNull(t)
        t!!
        assertEquals("jma_20261218215508", t.id)
        assertEquals(Instant.parse("2026-12-18T13:00:00Z").toEpochMilli(), t.issueTimeMillis)
        assertEquals(Instant.parse("2026-12-19T02:00:00Z").toEpochMilli(), t.validUntilMillis)
        assertEquals("津波予報", t.title)
        assertFalse(t.cancelled)
        assertEquals("気象庁本庁", t.agency)
        assertEquals("津波予報（若干の海面変動）を発表しました。", t.summary)
        assertEquals(href, t.url)
        assertEquals(5, t.areas.size)
        val first = t.areas[0]
        assertEquals("北海道太平洋沿岸東部", first.name)
        assertEquals(TsunamiGrade.UNKNOWN, first.grade)
        assertEquals("０．２ｍ未満", first.maxHeightDesc)
        assertEquals(0.2, first.maxHeightValue, 0.0)
        assertFalse(first.immediate)
        assertEquals(0L, first.arrivalTimeMillis)
        assertEquals(TsunamiGrade.UNKNOWN, t.topGrade)
        assertEquals("予報", t.gradeShort())
    }

    @Test
    fun parsesOfficialWarningSample() {
        // 気象庁サンプル 2011-03-11 VTSE41: FirstHeight/MaxHeight 在 Item 下
        val t = TsunamiRepository.parseJmaVtse(fixture("vtse41_warning.xml"))
        assertNotNull(t)
        t!!
        assertEquals("jma_20110311144640", t.id)
        assertEquals(Instant.parse("2011-03-11T05:49:00Z").toEpochMilli(), t.issueTimeMillis)
        assertEquals("津波警報・注意報", t.title)
        assertFalse(t.cancelled)
        assertEquals("大阪管区気象台", t.agency)
        assertEquals(0L, t.validUntilMillis)
        assertEquals(43, t.areas.size)
        assertEquals(TsunamiGrade.MAJOR_WARNING, t.topGrade)
        assertEquals("大津波", t.gradeShort())

        val miyagi = t.areas.first { it.name == "宮城県" }
        assertEquals(TsunamiGrade.MAJOR_WARNING, miyagi.grade)
        assertEquals(Instant.parse("2011-03-11T06:00:00Z").toEpochMilli(), miyagi.arrivalTimeMillis)
        assertEquals("巨大", miyagi.maxHeightDesc)
        assertEquals(0.0, miyagi.maxHeightValue, 0.0)

        val hokkaido = t.areas.first { it.name == "北海道太平洋沿岸中部" }
        assertEquals(TsunamiGrade.WARNING, hokkaido.grade)
        assertEquals(Instant.parse("2011-03-11T06:30:00Z").toEpochMilli(), hokkaido.arrivalTimeMillis)
        assertTrue(t.areas.any { it.grade == TsunamiGrade.WATCH })
    }

    @Test
    fun parsesCancelBulletin() {
        val t = TsunamiRepository.parseJmaVtse(fixture("vtse41_cancel.xml"))
        assertNotNull(t)
        t!!
        assertEquals("jma_20210805103531", t.id)
        assertEquals(Instant.parse("2021-08-05T03:56:00Z").toEpochMilli(), t.issueTimeMillis)
        assertTrue(t.cancelled)
        assertEquals("津波解除", t.title)
        assertTrue(t.areas.isEmpty())
        assertEquals("津波注意報を取り消します。", t.summary)
        assertEquals("気象庁本庁", t.agency)
        assertEquals("已解除", t.gradeLabel())
    }

    @Test
    fun skipsCancelledKindsInMixedBulletin() {
        // 2016-09-01 训练报文: 29 条 津波予報（若干の海面変動）+ 37 条 津波注意報解除/警報解除
        val t = TsunamiRepository.parseJmaVtse(fixture("vtse41_downgrade.xml"))
        assertNotNull(t)
        t!!
        assertEquals("津波予報", t.title)
        assertFalse(t.cancelled)
        assertEquals(29, t.areas.size)
        assertTrue(t.areas.all { it.grade == TsunamiGrade.UNKNOWN })
        assertTrue(t.areas.none { it.name.isBlank() })
    }

    @Test
    fun picksVtseFromEqvolFeed() {
        val href = TsunamiRepository.pickVtseHref(fixture("eqvol_vtse_feed.xml"))
        assertEquals(
            "https://www.data.jma.go.jp/developer/xml/data/20261218130055_0_VTSE41_010000.xml",
            href
        )
        val none = TsunamiRepository.pickVtseHref(
            "<feed><entry><title>降灰予報</title><link href=\"https://example.jp/x.xml\"/></entry></feed>"
        )
        assertEquals("", none)
        assertNull(TsunamiRepository.parseJmaVtse("<Report><Head/></Report>"))
    }

    @Test
    fun expiredBulletinBecomesCancelled() {
        val now = System.currentTimeMillis()
        val t = Tsunami(
            id = "jma_1",
            issueTimeMillis = now - 60_000,
            cancelled = false,
            areas = emptyList(),
            title = "津波警報・注意報",
            validUntilMillis = now - 1_000
        )
        val result = TsunamiRepository.expireItems(listOf(t))
        assertEquals(1, result.size)
        assertTrue(result[0].cancelled)
        assertEquals("津波解除", result[0].title)
    }

    @Test
    fun newBulletinSupersedesOlder() {
        val now = System.currentTimeMillis()
        val old = Tsunami("jma_old", now - 3_600_000, false, emptyList(), title = "津波警報・注意報")
        val fresh = Tsunami("jma_new", now, false, emptyList(), title = "津波警報・注意報")
        val merged = TsunamiRepository.mergeHistory(listOf(old), listOf(fresh))
        assertEquals(2, merged.size)
        assertEquals("jma_new", merged[0].id)
        assertFalse(merged[0].cancelled)
        assertEquals("jma_old", merged[1].id)
        assertTrue(merged[1].cancelled)
    }

    @Test
    fun sameIdPrefersFreshCopy() {
        val now = System.currentTimeMillis()
        val old = Tsunami("jma_1", now - 60_000, false, emptyList(), title = "津波警報・注意報")
        val fresh = Tsunami("jma_1", now, false, emptyList(), title = "津波警報・注意報")
        val merged = TsunamiRepository.mergeHistory(listOf(old), listOf(fresh))
        assertEquals(1, merged.size)
        assertEquals(now, merged[0].issueTimeMillis)
    }
}
