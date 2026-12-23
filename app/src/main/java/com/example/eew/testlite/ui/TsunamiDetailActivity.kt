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

import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.eew.testlite.R
import com.example.eew.testlite.data.Tsunami
import com.example.eew.testlite.data.TsunamiArea
import com.example.eew.testlite.data.TsunamiGrade
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class TsunamiDetailActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_TSUNAMI = "extra_tsunami"
    }

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tsunami_detail)

        findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar)
            .setNavigationOnClickListener { finish() }

        val tsunami = intent.getSerializableExtra(EXTRA_TSUNAMI) as? Tsunami ?: run {
            finish()
            return
        }
        render(tsunami)
    }

    private fun render(tsunami: Tsunami) {
        findViewById<TextView>(R.id.tsunamiBadge).apply {
            text = tsunami.gradeLabel()
            background = GradientDrawable().apply {
                cornerRadius = dp(8).toFloat()
                setColor(gradeColor(tsunami))
            }
        }
        findViewById<TextView>(R.id.tsunamiTime).text = buildString {
            append("发布 ").append(dateFormat.format(Date(tsunami.issueTimeMillis)))
            if (tsunami.validUntilMillis > 0) {
                append(" · ").append(if (tsunami.cancelled) "解除 " else "有效期至 ")
                    .append(dateFormat.format(Date(tsunami.validUntilMillis)))
            }
            append(" · JMA")
        }

        val list = findViewById<LinearLayout>(R.id.tsunamiAreaList)
        list.removeAllViews()
        findViewById<TextView>(R.id.tsunamiAreasTitle).setText(
            if (tsunami.areas.isEmpty()) R.string.tsunami_details else R.string.tsunami_areas
        )
        if (tsunami.areas.isEmpty()) {
            if (tsunami.title.isNotBlank()) {
                list.addView(TextView(this).apply {
                    text = tsunami.title
                    textSize = 16f
                    setTextColor(getColor(R.color.on_surface))
                    setTypeface(Typeface.DEFAULT_BOLD)
                    setPadding(0, dp(10), 0, dp(6))
                })
            }
            if (tsunami.agency.isNotBlank()) {
                list.addView(infoLabel(getString(R.string.tsunami_agency)))
                list.addView(infoValue(tsunami.agency))
            }
            if (tsunami.summary.isNotBlank()) {
                list.addView(TextView(this).apply {
                    text = tsunami.summary
                    textSize = 14f
                    setTextColor(getColor(R.color.text_secondary))
                    setPadding(0, dp(4), 0, dp(8))
                })
            }
            return
        }
        tsunami.areas.forEachIndexed { index, area ->
            if (index > 0) {
                list.addView(View(this).apply {
                    setBackgroundColor(getColor(R.color.divider))
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(1)
                    )
                })
            }
            list.addView(areaRow(area))
        }
    }

    private fun infoLabel(text: String): TextView = TextView(this).apply {
        this.text = text
        textSize = 12f
        setTextColor(getColor(R.color.text_secondary))
        setTypeface(Typeface.DEFAULT_BOLD)
        setPadding(0, dp(10), 0, dp(2))
    }

    private fun infoValue(text: String): TextView = TextView(this).apply {
        this.text = text
        textSize = 15f
        setTextColor(getColor(R.color.on_surface))
        setPadding(0, 0, 0, dp(4))
    }

    private fun areaRow(area: TsunamiArea): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(10), 0, dp(10))
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(TextView(this).apply {
            text = area.name
            textSize = 16f
            setTextColor(getColor(R.color.on_surface))
            setTypeface(Typeface.DEFAULT_BOLD)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        })
        header.addView(TextView(this).apply {
            text = if (area.maxHeightDesc.isNotBlank()) area.maxHeightDesc else area.grade.label
            textSize = 16f
            setTextColor(areaColor(area.grade))
            setTypeface(Typeface.DEFAULT_BOLD)
        })
        row.addView(header)

        val meta = buildString {
            append(area.grade.label)
            if (area.maxHeightDesc.isNotBlank()) {
                append(" · 予想高さ ").append(area.maxHeightDesc)
            }
            if (area.immediate) {
                append(" · ").append(getString(R.string.tsunami_immediate))
            }
            if (area.arrivalTimeMillis > 0) {
                append(" · ").append(getString(R.string.tsunami_arrival)).append(" ")
                    .append(dateFormat.format(Date(area.arrivalTimeMillis)))
            }
        }
        row.addView(TextView(this).apply {
            text = meta
            textSize = 13f
            setTextColor(getColor(R.color.text_secondary))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        })
        return row
    }

    private fun gradeColor(tsunami: Tsunami): Int {
        if (tsunami.cancelled) return 0xFF757575.toInt()
        return areaColor(tsunami.topGrade)
    }

    private fun areaColor(grade: TsunamiGrade): Int {
        return when (grade) {
            TsunamiGrade.MAJOR_WARNING -> 0xFFC2185B.toInt()
            TsunamiGrade.WARNING -> 0xFFC62828.toInt()
            TsunamiGrade.WATCH -> 0xFFF9A825.toInt()
            TsunamiGrade.UNKNOWN -> 0xFF1565C0.toInt()
        }
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }
}
