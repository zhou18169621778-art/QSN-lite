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

import java.util.Locale

/** GlobalQuake 定位质量 S/A/B/C/D（按误差与台站数汇总，不直接取 pct）。 */
object GqQuality {

    private val GRADES = listOf("S", "A", "B", "C", "D")

    private val ORIGIN_THRESHOLDS = doubleArrayOf(1.2, 3.0, 9.0, 20.0)
    private val DEPTH_THRESHOLDS = doubleArrayOf(8.0, 20.0, 40.0, 100.0)
    private val LOCATION_THRESHOLDS = doubleArrayOf(5.0, 12.0, 24.0, 60.0)
    private val STATION_THRESHOLDS = doubleArrayOf(12.0, 10.0, 8.0, 6.0)

    fun fromAdvanced(
        errOrigin: Double,
        errDepth: Double,
        errNS: Double,
        errEW: Double,
        stations: Int
    ): String {
        if (!errOrigin.isFinite() || !errDepth.isFinite() ||
            !errNS.isFinite() || !errEW.isFinite() || stations <= 0
        ) {
            return ""
        }
        val worst = maxOf(
            classIndex(errOrigin, ORIGIN_THRESHOLDS, true),
            classIndex(errDepth, DEPTH_THRESHOLDS, true),
            classIndex(errNS, LOCATION_THRESHOLDS, true),
            classIndex(errEW, LOCATION_THRESHOLDS, true),
            classIndex(stations.toDouble(), STATION_THRESHOLDS, false)
        )
        return GRADES[worst]
    }

    /** 台站/匹配度摘要，用于详情；无台站信息返回空串 */
    fun detail(used: Int, total: Int, pct: Double): String {
        if (used <= 0 && total <= 0) return ""
        val stationText = if (used > 0 && total > 0) {
            "台站 $used/$total"
        } else if (used > 0) {
            "台站 $used"
        } else {
            ""
        }
        val pctText = if (pct.isFinite() && pct > 0.0) {
            String.format(Locale.US, "匹配 %.1f%%", pct)
        } else {
            ""
        }
        return listOf(stationText, pctText).filter { it.isNotBlank() }.joinToString(" · ")
    }

    /** S/A/B/C/D 对应色 */
    fun color(grade: String): Int = when (grade.uppercase()) {
        "S" -> 0xFF005AC0.toInt()
        "A" -> 0xFF2E7D32.toInt()
        "B" -> 0xFFF9A825.toInt()
        "C" -> 0xFFEF6C00.toInt()
        "D" -> 0xFFC62828.toInt()
        else -> 0xFF1F2328.toInt()
    }

    private fun classIndex(value: Double, thresholds: DoubleArray, smallerBetter: Boolean): Int {
        var result = 0
        for (threshold in thresholds) {
            if (if (smallerBetter) value > threshold else value < threshold) result++
        }
        return result.coerceIn(0, GRADES.size - 1)
    }
}
