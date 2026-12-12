package com.stonic.airemote.remote

import com.stonic.airemote.model.PcStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

class PcRemoteClient {

    suspend fun checkStatus(baseUrl: String, defaultLabel: String): PcStatus =
        withContext(Dispatchers.IO) {
            val cleanBase = baseUrl.trim().trimEnd('/')
            if (cleanBase.isEmpty()) {
                return@withContext PcStatus(
                    isOnline = false,
                    hostName = "Your PC is offline",
                    osLabel = defaultLabel,
                    lastCheckedAt = System.currentTimeMillis()
                )
            }

            runCatching {
                val conn = (URL("$cleanBase/status").openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 2_500
                    readTimeout = 2_500
                }
                val code = conn.responseCode
                val body = if (code in 200..299) {
                    BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
                } else ""
                conn.disconnect()

                if (code in 200..299) {
                    val obj = runCatching { JSONObject(body) }.getOrNull()
                    val label = obj?.optString("label")?.takeIf { it.isNotBlank() } ?: defaultLabel
                    PcStatus(
                        isOnline = true,
                        hostName = "Your PC is online",
                        osLabel = label,
                        lastCheckedAt = System.currentTimeMillis()
                    )
                } else {
                    PcStatus(
                        isOnline = false,
                        hostName = "Your PC is offline",
                        osLabel = defaultLabel,
                        lastCheckedAt = System.currentTimeMillis()
                    )
                }
            }.getOrElse {
                PcStatus(
                    isOnline = false,
                    hostName = "Your PC is offline",
                    osLabel = defaultLabel,
                    lastCheckedAt = System.currentTimeMillis()
                )
            }
        }

    suspend fun sendCommand(baseUrl: String, command: String): Result<String> =
        withContext(Dispatchers.IO) {
            val cleanBase = baseUrl.trim().trimEnd('/')
            if (cleanBase.isEmpty()) {
                return@withContext Result.failure(IllegalStateException("PC host URL is not configured in Settings."))
            }

            runCatching {
                val conn = (URL("$cleanBase/command").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 4_000
                    readTimeout = 8_000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                }
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(JSONObject().put("command", command).toString())
                }
                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val body = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
                conn.disconnect()

                if (code !in 200..299) {
                    error("PC returned HTTP $code")
                }
                val obj = runCatching { JSONObject(body) }.getOrNull()
                obj?.optString("message")?.takeIf { it.isNotBlank() } ?: "Sent command '$command' to PC."
            }
        }
}
