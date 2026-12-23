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

package com.example.eew.testlite.ui

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.eew.testlite.R
import com.example.eew.testlite.data.DataSource
import com.example.eew.testlite.data.Earthquake
import com.example.eew.testlite.data.Eew
import com.example.eew.testlite.data.MomentTensorStore
import com.example.eew.testlite.data.Tsunami
import com.example.eew.testlite.data.TsunamiGrade
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed class EarthquakeListItem {
    abstract val timeMillis: Long

    data class Quake(val earthquake: Earthquake) : EarthquakeListItem() {
        override val timeMillis: Long
            get() = earthquake.timeMillis
    }

    data class EewAlert(val eew: Eew) : EarthquakeListItem() {
        override val timeMillis: Long
            get() = eew.originTimeMillis.takeIf { it > 0 } ?: eew.reportTimeMillis
    }

    data class TsunamiAlert(val tsunami: Tsunami) : EarthquakeListItem() {
        override val timeMillis: Long
            get() = tsunami.issueTimeMillis
    }
}

class EarthquakeAdapter(
    private var items: List<EarthquakeListItem>,
    private val onItemClick: (Earthquake) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    var onEewClick: ((Eew) -> Unit)? = null
    var onTsunamiClick: ((Tsunami) -> Unit)? = null

    fun updateData(newItems: List<EarthquakeListItem>) {
        items = newItems
        notifyDataSetChanged()
    }

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val magnitudeText: TextView = view.findViewById(R.id.magnitudeText)
        val magnitudeBadge: View = view.findViewById(R.id.magnitudeBadge)
        val placeText: TextView = view.findViewById(R.id.placeText)
        val depthText: TextView = view.findViewById(R.id.depthText)
        val timeText: TextView = view.findViewById(R.id.timeText)
        val sourceText: TextView = view.findViewById(R.id.sourceText)
        val chevron: ImageView = view.findViewById(R.id.chevron)
    }

    class EewViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val eewBadgeBg: View = view.findViewById(R.id.eewBadgeBg)
        val magnitudeText: TextView = view.findViewById(R.id.eewMagnitude)
        val tagText: TextView = view.findViewById(R.id.eewTag)
        val placeText: TextView = view.findViewById(R.id.eewPlace)
        val timeText: TextView = view.findViewById(R.id.eewTime)
        val sourceText: TextView = view.findViewById(R.id.eewSource)
    }

    class TsunamiViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val gradeBox: View = view.findViewById(R.id.tsunamiGradeBox)
        val gradeText: TextView = view.findViewById(R.id.tsunamiGradeText)
        val title: TextView = view.findViewById(R.id.tsunamiCardTitle)
        val areas: TextView = view.findViewById(R.id.tsunamiCardAreas)
        val time: TextView = view.findViewById(R.id.tsunamiCardTime)
        val source: TextView = view.findViewById(R.id.tsunamiCardSource)
    }

    override fun getItemViewType(position: Int): Int {
        return when (items[position]) {
            is EarthquakeListItem.EewAlert -> TYPE_EEW
            is EarthquakeListItem.TsunamiAlert -> TYPE_TSUNAMI
            is EarthquakeListItem.Quake -> TYPE_QUAKE
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            TYPE_EEW -> EewViewHolder(inflater.inflate(R.layout.item_eew, parent, false))
            TYPE_TSUNAMI -> TsunamiViewHolder(inflater.inflate(R.layout.item_tsunami, parent, false))
            else -> ViewHolder(inflater.inflate(R.layout.item_earthquake, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = items[position]) {
            is EarthquakeListItem.EewAlert -> bindEew(holder as EewViewHolder, item.eew)
            is EarthquakeListItem.TsunamiAlert -> bindTsunami(holder as TsunamiViewHolder, item.tsunami)
            is EarthquakeListItem.Quake -> bindQuake(holder as ViewHolder, item.earthquake)
        }
    }

    private fun bindTsunami(holder: TsunamiViewHolder, tsunami: Tsunami) {
        val color = if (tsunami.cancelled) 0xFF757575.toInt() else when (tsunami.topGrade) {
            TsunamiGrade.MAJOR_WARNING -> 0xFFC2185B.toInt()
            TsunamiGrade.WARNING -> 0xFFC62828.toInt()
            TsunamiGrade.WATCH -> 0xFFF9A825.toInt()
            TsunamiGrade.UNKNOWN -> 0xFF1565C0.toInt()
        }
        holder.gradeBox.backgroundTintList = ColorStateList.valueOf(color)
        holder.gradeText.text = tsunami.gradeShort()
        holder.title.text = if (tsunami.cancelled) {
            tsunami.title.ifBlank { tsunami.gradeLabel() }
        } else if (tsunami.areas.isNotEmpty()) {
            tsunami.gradeLabel()
        } else {
            tsunami.title.ifBlank { tsunami.gradeLabel() }
        }
        holder.areas.text = if (tsunami.areas.isNotEmpty()) {
            tsunami.areas.take(3).joinToString("、") { area ->
                area.name + if (area.maxHeightDesc.isNotBlank()) " " + area.maxHeightDesc else ""
            }
        } else {
            tsunami.summary.take(80)
        }
        holder.time.text = buildString {
            append(SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                .format(Date(tsunami.issueTimeMillis)))
            append(" 发布")
            if (tsunami.validUntilMillis > 0) {
                append(" · ")
                append(if (tsunami.cancelled) "解除 " else "有效期至 ")
                append(SimpleDateFormat("HH:mm:ss", Locale.getDefault())
                    .format(Date(tsunami.validUntilMillis)))
            }
        }
        holder.source.text = "JMA"
        holder.itemView.setOnClickListener { onTsunamiClick?.invoke(tsunami) }
    }

    private fun bindEew(holder: EewViewHolder, e: Eew) {
        holder.magnitudeText.text = String.format(Locale.US, "%.1f", e.displayMagnitude())
        holder.magnitudeText.setTextColor(0xFFFFFFFF.toInt())
        holder.eewBadgeBg.backgroundTintList =
            ColorStateList.valueOf(if (e.isWarn) 0xFFE33B2B.toInt() else 0xFFF57C00.toInt())
        holder.tagText.text = buildString {
            append("EEW预警")
            if (e.method.isNotBlank()) append("·").append(e.method)
            if (e.reportNum > 0) append("·第").append(e.reportNum).append("报")
            if (e.isFinal) append("·最终")
        }
        holder.placeText.text = e.hypocenter
        val timeText = buildString {
            append(SimpleDateFormat("MM-dd HH:mm:ss", Locale.getDefault())
                .format(Date(e.reportTimeMillis)))
            append(" 发布")
            if (e.source == DataSource.GQ) {
                if (e.hasIntensity()) append(" · MMI ").append(e.maxIntensity)
                if (e.gqQuality.isNotBlank()) append(" · 质量 ").append(e.gqQuality)
            }
        }
        holder.timeText.text = timeText
        holder.sourceText.text =
            holder.itemView.context.getString(e.sourceShortLabelRes())
        holder.itemView.setOnClickListener { onEewClick?.invoke(e) }
    }

    private fun bindQuake(holder: ViewHolder, item: Earthquake) {
        holder.magnitudeText.text = item.formattedMagnitudeShort()
        holder.magnitudeText.setTextColor(item.magnitudeColor())
        holder.magnitudeBadge.backgroundTintList = ColorStateList.valueOf(item.magnitudeColor())
        holder.placeText.text = item.place.ifBlank { "位置未定" }
        holder.depthText.text = when {
            item.source == DataSource.JRISQ && item.maxIntensity.isNotBlank() -> buildString {
                append("最大計測震度 ").append(item.maxIntensity)
                if (item.status.isNotBlank()) append(" · ").append(item.status)
            }
            item.source == DataSource.EMSC_MT -> {
                val mt = MomentTensorStore.get(item.id)
                if (mt != null) {
                    "震源机制解 · " + mt.mechanismType().label +
                        String.format(Locale.US, " · DC %.0f%%", mt.dcPercent)
                } else {
                    String.format(Locale.US, "深度 %.1f km", item.depthKm)
                }
            }
            item.depthKm > 0.0 -> String.format(Locale.US, "深度 %.1f km", item.depthKm)
            else -> "深度未知"
        }
        holder.timeText.text = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
            .format(Date(item.timeMillis))
        holder.sourceText.text = holder.itemView.context.getString(item.sourceShortLabelRes())
        holder.itemView.setOnClickListener { onItemClick(item) }
    }

    override fun getItemCount(): Int = items.size

    companion object {
        private const val TYPE_EEW = 0
        private const val TYPE_QUAKE = 1
        private const val TYPE_TSUNAMI = 2
    }
}
