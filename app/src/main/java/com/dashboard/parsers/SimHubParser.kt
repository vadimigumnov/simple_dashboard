package com.dashboard.parsers

import android.os.Build
import android.util.Log
import com.dashboard.SimHubTelemetry
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.text.SimpleDateFormat
import java.time.Instant
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

class SimHubParser(
    private val targetIp: String,
    private val targetPort: String,
    private val onTelemetryReceived: (SimHubTelemetry) -> Unit
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(1, TimeUnit.SECONDS)
        .readTimeout(1, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private val request = Request.Builder()
        .url("http://$targetIp:$targetPort/api/getgamedata")
        .build()

    @Volatile
    private var isRunning = false
    private var pollingThread: Thread? = null

    private val fallbackData = SimHubTelemetry(
        timeStamp = 0L,
        maxRpm = 0f,
        rpmValue = 0f,
        speed = 0f,
        absActive = false,
        tcActive = false,
        gear = "N",
        currentLapTime = -1,
        lastLapTime = -1,
        bestLapTime = -1
    )

    private val legacyDateFormat = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat =
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
    }

    private var isHighRefreshRate = true
    private var lastFrameTimeStr = ""
    private var lastFrameTimeMs = 0L
    private var slowUpdatesDetectedCount = 0
    private var fastUpdatesDetectedCount = 0

    fun parseTimeToMs(timeString: String?): Int {
        if (timeString.isNullOrEmpty() || timeString == "00:00:00") return 0

        return try {
            val firstColon = timeString.indexOf(':')
            val secondColon = if (firstColon >= 0) timeString.indexOf(':', firstColon + 1) else -1
            if (firstColon < 0 || secondColon < 0) return 0

            val hours = timeString.substring(0, firstColon).toInt()
            val minutes = timeString.substring(firstColon + 1, secondColon).toInt()

            val secPart = timeString.substring(secondColon + 1)
            val dotIdx = secPart.indexOf('.')
            val seconds: Int
            val ms: Int
            if (dotIdx >= 0) {
                seconds = secPart.substring(0, dotIdx).toInt()
                val frac = secPart.substring(dotIdx + 1)
                var acc = 0
                var mul = 100
                for (i in 0 until minOf(3, frac.length)) {
                    val c = frac[i]
                    if (c in '0'..'9') {
                        acc += (c - '0') * mul
                    }
                    mul /= 10
                }
                ms = acc
            } else {
                seconds = secPart.toInt()
                ms = 0
            }

            hours * 3_600_000 + minutes * 60_000 + seconds * 1_000 + ms
        } catch (_: Exception) {
            0
        }
    }

    private fun parseFrameTimeToMs(timeStr: String): Long {
        if (timeStr.isEmpty()) return 0L
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Instant.parse(timeStr).toEpochMilli()
            } else {
                legacyDateFormat.get()?.parse(timeStr)?.time ?: 0L
            }
        } catch (_: Exception) {
            0L
        }
    }

    private fun updateRefreshRateMode(frameTimeStr: String) {
        if (frameTimeStr.isEmpty() || frameTimeStr == lastFrameTimeStr) return

        val currentFrameMs = parseFrameTimeToMs(frameTimeStr)
        if (lastFrameTimeMs > 0L && currentFrameMs > lastFrameTimeMs) {
            val delta = currentFrameMs - lastFrameTimeMs
            if (delta in 80..120) {
                slowUpdatesDetectedCount++
                fastUpdatesDetectedCount = 0
                if (isHighRefreshRate && slowUpdatesDetectedCount > 4) {
                    isHighRefreshRate = false
                    Log.d("SimHubParser", "Delta: $delta ms. Switching to ~10Hz polling.")
                }
            } else if (delta < 80) {
                fastUpdatesDetectedCount++
                slowUpdatesDetectedCount = 0
                if (!isHighRefreshRate && fastUpdatesDetectedCount > 4) {
                    isHighRefreshRate = true
                    Log.d("SimHubParser", "Delta: $delta ms. Switching back to fast polling.")
                }
            }
        }
        lastFrameTimeStr = frameTimeStr
        lastFrameTimeMs = currentFrameMs
    }

    fun start() {
        if (isRunning) return
        isRunning = true

        pollingThread = Thread({
            while (isRunning && !Thread.currentThread().isInterrupted) {
                try {
                    client.newCall(request).execute().use { response ->
                        if (!response.isSuccessful) {
                            Log.e("SimHubParser", "HTTP Error: ${response.code} ${response.message}")
                            onTelemetryReceived(fallbackData)
                            return@use
                        }

                        val jsonData = response.body?.string().orEmpty()
                        if (jsonData.isEmpty()) {
                            onTelemetryReceived(fallbackData)
                            return@use
                        }

                        val json = JSONObject(jsonData)
                        val isGameRunning = json.optBoolean("GameRunning", false)
                        val isGameInRace = json.optBoolean("IsGameInRace", false)
                        val isGamePaused = json.optBoolean("GamePaused", false)
                        val isGameInMenu = json.optBoolean("GameInMenu", false)

                        if (!isGameRunning || !isGameInRace || isGamePaused || isGameInMenu) {
                            onTelemetryReceived(fallbackData)
                            return@use
                        }

                        val currentFrameTimeStr = json.optString("FrameTimeUTC", "")
                        updateRefreshRateMode(currentFrameTimeStr)

                        val data = json.optJSONObject("NewData") ?: json
                        val telemetry = SimHubTelemetry(
                            timeStamp = System.currentTimeMillis(),
                            maxRpm = data.optDouble("MaxRpm", 8000.0).toFloat(),
                            rpmValue = data.optDouble("Rpms", 0.0).toFloat(),
                            speed = data.optDouble("SpeedKmh", 0.0).toFloat(),
                            absActive = data.optInt("ABSActive", 0) > 0,
                            tcActive = data.optInt("TCActive", 0) > 0,
                            gear = data.optString("Gear", "N"),
                            currentLapTime = parseTimeToMs(data.optString("CurrentLapTime", "00:00:00")),
                            lastLapTime = parseTimeToMs(data.optString("LastLapTime", "00:00:00")),
                            bestLapTime = parseTimeToMs(data.optString("BestLapTime", "00:00:00"))
                        )
                        onTelemetryReceived(telemetry)
                    }

                    if (!isRunning) break
                    Thread.sleep(if (isHighRefreshRate) 16L else 100L)
                } catch (_: InterruptedException) {
                    Thread.currentThread().interrupt()
                    break
                } catch (e: IOException) {
                    if (!isRunning) break
                    Log.e("SimHubParser", "Network Error: ${e.message}")
                    onTelemetryReceived(fallbackData)
                    sleepQuietly(1000L)
                } catch (e: Exception) {
                    if (!isRunning) break
                    Log.e("SimHubParser", "Parse Error: ${e.message}")
                    onTelemetryReceived(fallbackData)
                    sleepQuietly(1000L)
                }
            }
        }, "SimHubPollingThread").apply {
            isDaemon = true
            start()
        }
    }

    private fun sleepQuietly(ms: Long) {
        try {
            Thread.sleep(ms)
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        }
    }

    fun stop() {
        isRunning = false
        pollingThread?.interrupt()
        pollingThread = null
    }
}
