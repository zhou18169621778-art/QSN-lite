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

package com.example.eew.testlite.service

import android.util.Log
import com.example.eew.testlite.data.Eew
import com.example.eew.testlite.data.EewRepository
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/** Pancakes API GlobalQuake 实时通道: /api/v1/alert/ws/quake/gq */
class PancakesGqClient(
    private val onEew: (Eew) -> Unit,
    private val onRemoved: (String) -> Unit,
    private val onConnectionStateChanged: (Boolean) -> Unit = {}
) {
    companion object {
        private const val TAG = "PancakesGqClient"
        const val WS_URL = "wss://api.aloys23.link/api/v1/alert/ws/quake/gq"
        private const val RECONNECT_DELAY_MS = 10000L
    }

    private val client = OkHttpClient.Builder()
        .pingInterval(30, TimeUnit.SECONDS)
        .connectTimeout(15, TimeUnit.SECONDS)
        .build()

    private val reconnectLock = Any()
    private var reconnectScheduled = false
    private var socket: WebSocket? = null

    @Volatile
    private var closed = false

    fun start() {
        closed = false
        connect()
    }

    private fun connect() {
        if (closed) return
        val request = Request.Builder()
            .url(WS_URL)
            .header("User-Agent", "Mozilla/5.0")
            .build()
        socket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                Log.i(TAG, "connected")
                onConnectionStateChanged(true)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                try {
                    val root = JSONObject(text)
                    if (root.optString("source") != "gq") return
                    if (root.optString("type") != "earthquake") return
                    when (root.optString("action")) {
                        "update" -> EewRepository.parsePancakesGq(text)?.let(onEew)
                        "cancelled", "archived" -> {
                            val id = root.optJSONObject("payload")?.optString("id").orEmpty()
                            if (id.isNotBlank()) onRemoved("gq_$id")
                        }
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "parse failed", e)
                }
            }

            override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                onMessage(webSocket, bytes.utf8())
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(code, reason)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                Log.i(TAG, "closed: $code $reason")
                onConnectionStateChanged(false)
                scheduleReconnect(webSocket)
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                Log.w(TAG, "failure", t)
                onConnectionStateChanged(false)
                scheduleReconnect(webSocket)
            }
        })
    }

    private fun scheduleReconnect(from: WebSocket) {
        if (closed) return
        synchronized(reconnectLock) {
            if (socket !== from || reconnectScheduled) return
            reconnectScheduled = true
        }
        Thread {
            try {
                Thread.sleep(RECONNECT_DELAY_MS)
            } catch (e: InterruptedException) {
                return@Thread
            }
            synchronized(reconnectLock) {
                reconnectScheduled = false
            }
            if (!closed) connect()
        }.apply { isDaemon = true }.start()
    }

    fun close() {
        closed = true
        socket?.cancel()
        socket = null
        client.dispatcher.executorService.shutdown()
    }
}
