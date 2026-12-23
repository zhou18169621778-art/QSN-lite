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

class PancakesGqParseTest {

    private fun fixture(name: String): String =
        javaClass.classLoader!!.getResourceAsStream(name)!!.bufferedReader().use { it.readText() }

    @Test
    fun parsesRealDetailWithQualityAndMmiIntensity() {
        val eew = EewRepository.parsePancakesGq(fixture("gq_detail.json"))
        assertNotNull(eew)
        eew!!
        assertEquals("gq_1e3962e5-5243-4658-af1f-89cfe92cd37a", eew.id)
        assertEquals(DataSource.GQ, eew.source)
        assertEquals("offshore Bio-Bio, Chile", eew.hypocenter)
        assertEquals(1798027596024L, eew.originTimeMillis)
        assertEquals(1798027664728L, eew.reportTimeMillis)
        assertEquals(-38.125396728515625, eew.latitude, 0.0)
        assertEquals(-73.70977020263672, eew.longitude, 0.0)
        assertEquals(3.839406967163086, eew.magnitude, 1e-9)
        assertEquals(34.409175872802734, eew.depthKm, 0.0)
        assertEquals("III", eew.maxIntensity)
        assertTrue(eew.hasIntensity())
        assertEquals(13, eew.reportNum)
        assertEquals("B", eew.gqQuality)
        assertEquals("台站 20/21 · 匹配 100.0%", eew.gqQualityDetail)
        assertFalse(eew.isWarn)
        assertFalse(eew.isCancel)
    }

    @Test
    fun archivedWsMessageIsNotParsedAsUpdate() {
        // 真实 WS 归档消息 payload 里 quality/stationCount 为 null，不能当实时预警
        assertNull(EewRepository.parsePancakesGq(fixture("gq_ws_archived.json")))
    }

    @Test
    fun parsesRealWsUpdateMessage() {
        val eew = EewRepository.parsePancakesGq(fixture("gq_ws_update.json"))
        assertNotNull(eew)
        eew!!
        assertEquals("gq_40c23838-5d54-4555-b3da-3bc16d436c8f", eew.id)
        assertEquals(DataSource.GQ, eew.source)
        assertEquals(1798028122879L, eew.originTimeMillis)
        assertEquals(1798028158055L, eew.reportTimeMillis)
        assertEquals("Southland District, New Zealand", eew.hypocenter)
        assertEquals(-44.479515075683594, eew.latitude, 0.0)
        assertEquals(168.0960235595703, eew.longitude, 0.0)
        assertEquals(6.401707172393799, eew.depthKm, 0.0)
        assertEquals(1.887758493423462, eew.magnitude, 1e-9)
        assertEquals("I", eew.maxIntensity)
        assertEquals(1, eew.reportNum)
        assertEquals("D", eew.gqQuality)
        assertEquals("台站 5/5 · 匹配 100.0%", eew.gqQualityDetail)
    }

    @Test
    fun qualityGradeAndDetail() {
        assertEquals(
            "B",
            GqQuality.fromAdvanced(1.042, 20.3, 5.1171875, 9.7265625, 20)
        )
        assertEquals("S", GqQuality.fromAdvanced(0.5, 5.0, 3.0, 4.0, 20))
        assertEquals("", GqQuality.fromAdvanced(Double.NaN, 1.0, 1.0, 1.0, 10))
        assertEquals("", GqQuality.fromAdvanced(1.0, 1.0, 1.0, 1.0, 0))
        assertEquals("台站 20/21 · 匹配 100.0%", GqQuality.detail(20, 21, 100.0))
        assertEquals("", GqQuality.detail(0, 0, 0.0))
    }
}
