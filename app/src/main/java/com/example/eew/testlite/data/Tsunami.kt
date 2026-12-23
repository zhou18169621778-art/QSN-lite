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

import java.io.Serializable

enum class TsunamiGrade(val label: String, val shortLabel: String, val severity: Int) {
    MAJOR_WARNING("大津波警報", "大津波", 3),
    WARNING("津波警報", "津波警報", 2),
    WATCH("津波注意報", "注意報", 1),
    UNKNOWN("津波予報", "予報", 0)
}

data class TsunamiArea(
    val grade: TsunamiGrade,
    val immediate: Boolean,
    val name: String,
    val arrivalTimeMillis: Long,
    val maxHeightDesc: String,
    val maxHeightValue: Double
) : Serializable

data class Tsunami(
    val id: String,
    val issueTimeMillis: Long,
    val cancelled: Boolean,
    val areas: List<TsunamiArea>,
    val title: String = "",
    val summary: String = "",
    val url: String = "",
    val validUntilMillis: Long = 0L,
    val agency: String = ""
) : Serializable {

    val topGrade: TsunamiGrade
        get() = areas.maxByOrNull { it.grade.severity }?.grade ?: TsunamiGrade.UNKNOWN

    fun gradeLabel(): String = if (cancelled) "已解除" else topGrade.label

    fun gradeShort(): String = if (cancelled) "解除" else topGrade.shortLabel
}
