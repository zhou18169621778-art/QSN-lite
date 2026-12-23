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

import android.content.Context
import java.io.File
import java.io.ObjectInputStream
import java.io.ObjectOutputStream

/** JMA 海啸情报缓存: 进程内存 + cacheDir 落盘。 */
object TsunamiStore {
    private const val FILE_NAME = "tsunami_cache.bin"

    @Volatile
    private var cache: List<Tsunami> = emptyList()

    fun list(): List<Tsunami> = cache

    @Synchronized
    fun set(items: List<Tsunami>) {
        cache = items
    }

    @Synchronized
    fun save(context: Context) {
        try {
            val file = File(context.cacheDir, FILE_NAME)
            ObjectOutputStream(file.outputStream().buffered()).use {
                it.writeObject(ArrayList(cache))
            }
        } catch (e: Exception) {
            // 缓存失败不影响主流程
        }
    }

    @Synchronized
    fun load(context: Context): List<Tsunami> {
        if (cache.isNotEmpty()) return cache
        return try {
            val file = File(context.cacheDir, FILE_NAME)
            if (!file.exists()) return emptyList()
            @Suppress("UNCHECKED_CAST")
            (ObjectInputStream(file.inputStream().buffered()).use { it.readObject() }
                as? List<Tsunami>)?.also { cache = it } ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }
}
