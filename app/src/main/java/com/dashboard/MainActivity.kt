package com.dashboard

import android.content.pm.ActivityInfo
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dashboard.dashboards.DashboardCircuit
import com.dashboard.dashboards.RallyDashboard
import com.dashboard.parsers.ACParser
import com.dashboard.parsers.GT7Parser
import com.dashboard.parsers.RBRParser
import com.dashboard.parsers.SimHubParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.exp

data class SimHubTelemetry(
    val timeStamp: Long,
    val maxRpm: Float,
    val rpmValue: Float,
    val speed: Float,
    val absActive: Boolean,
    val tcActive: Boolean,
    val gear: String,
    val currentLapTime: Int,
    val lastLapTime: Int,
    val bestLapTime: Int
)

class MainActivity : ComponentActivity() {
    private val viewModel: DashboardViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE

        setContent {
            val circuitDashboard = remember { DashboardCircuit() }
            val rallyDashboard = remember { RallyDashboard() }

            var currentScreen by rememberSaveable { mutableStateOf("menu") }
            var activePreset by rememberSaveable { mutableStateOf<GameType?>(null) }

            when (currentScreen) {
                "menu" -> {
                    StartupMenu(onGameSelected = { gameType, ip, port ->
                        activePreset = gameType
                        when (gameType) {
                            GameType.GT7 -> viewModel.startGt7Tracking(ip, port)
                            GameType.AC -> viewModel.startACTracking(ip, port)
                            GameType.RBR -> viewModel.startRBRTracking(ip, port)
                            GameType.SIMHUB -> viewModel.startSimHubTracking(ip, port)
                        }
                        currentScreen = "dashboard"
                    })
                }

                "dashboard" -> {
                    val hasData by remember {
                        derivedStateOf { viewModel.timeStampState.longValue != 0L }
                    }

                    if (!hasData) {
                        WaitingForDataScreen(
                            onBackToMenu = {
                                viewModel.resetAndStopAll()
                                activePreset = null
                                currentScreen = "menu"
                            }
                        )
                    } else {
                        when (activePreset) {
                            GameType.GT7,
                            GameType.AC,
                            GameType.SIMHUB -> circuitDashboard.DashboardScreen(viewModel = viewModel)
                            GameType.RBR -> circuitDashboard.DashboardScreen(viewModel = viewModel)
                            null -> Unit
                        }
                    }
                }
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    private fun hideSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).let { controller ->
            controller.hide(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }
}

class DashboardViewModel : ViewModel() {

    val speedState = mutableFloatStateOf(0f)
    val rpmState = mutableFloatStateOf(0f)
    val maxRpmState = mutableFloatStateOf(0f)
    val gearState = mutableStateOf("N")
    val absState = mutableStateOf(false)
    val tcState = mutableStateOf(false)
    val time0State = mutableIntStateOf(0)
    val time1State = mutableIntStateOf(0)
    val time2State = mutableIntStateOf(0)
    val paramState = mutableIntStateOf(0)
    val timeStampState = mutableLongStateOf(0L)

    private var targetSpeed = 0f
    private var targetRpm = 0f
    private var targetLapTimeMs = 0.0
    private var displayedLapTimeMs = 0.0
    private var smoothingJob: Job? = null

    private val acParser = ACParser()
    private val gt7Parser = GT7Parser()
    private val rbrParser = RBRParser()
    private var simHubParser: SimHubParser? = null

    fun startACTracking(targetIp: String, port: String) {
        stopAllParsers()
        viewModelScope.launch {
            acParser.connectToAssettoCorsa(
                targetIp,
                port
            ) { speed, rpm, maxRpm, gear, isAbs, isTc, time0, time1, time2, param, timeStamp ->
                updateStates(
                    speed = speed,
                    rpm = rpm,
                    maxRpm = maxRpm,
                    gear = gear,
                    isAbs = isAbs,
                    isTc = isTc,
                    time0 = time0,
                    time1 = time1,
                    time2 = time2,
                    param = param,
                    timeStamp = timeStamp
                )
            }
        }
    }

    fun startGt7Tracking(targetIp: String, port: String) {
        stopAllParsers()
        viewModelScope.launch {
            gt7Parser.connectToGranTurismo7(
                targetIp,
                port
            ) { speed, rpm, maxRpm, gear, isAbs, isTc, time0, time1, time2, param, timeStamp ->
                updateStates(
                    speed = speed,
                    rpm = rpm,
                    maxRpm = maxRpm,
                    gear = gear,
                    isAbs = isAbs,
                    isTc = isTc,
                    time0 = time0,
                    time1 = time1,
                    time2 = time2,
                    param = param,
                    timeStamp = timeStamp
                )
            }
        }
    }

    fun startRBRTracking(targetIp: String, port: String) {
        stopAllParsers()
        viewModelScope.launch {
            rbrParser.connectToRBR(
                targetIp,
                port
            ) { speed, rpm, maxRpm, gear, isAbs, isTc, time0, time1, time2, param, timeStamp ->
                updateStates(
                    speed = speed,
                    rpm = rpm,
                    maxRpm = maxRpm,
                    gear = gear,
                    isAbs = isAbs,
                    isTc = isTc,
                    time0 = time0,
                    time1 = time1,
                    time2 = time2,
                    param = param,
                    timeStamp = timeStamp
                )
            }
        }
    }

    fun startSimHubTracking(targetIp: String, targetPort: String) {
        stopAllParsers()

        simHubParser = SimHubParser(targetIp, targetPort) { telemetry ->
            updateStates(
                speed = telemetry.speed,
                rpm = telemetry.rpmValue,
                maxRpm = telemetry.maxRpm,
                gear = telemetry.gear,
                isAbs = telemetry.absActive,
                isTc = telemetry.tcActive,
                time0 = telemetry.currentLapTime,
                time1 = telemetry.lastLapTime,
                time2 = telemetry.bestLapTime,
                param = 0,
                timeStamp = telemetry.timeStamp
            )
        }
        simHubParser?.start()
    }

    private fun updateStates(
        speed: Float,
        rpm: Float,
        maxRpm: Float,
        gear: String,
        isAbs: Boolean,
        isTc: Boolean,
        time0: Int,
        time1: Int,
        time2: Int,
        param: Int,
        timeStamp: Long
    ) {
        viewModelScope.launch(Dispatchers.Main.immediate) {
            val wasEmpty = timeStampState.longValue == 0L

            targetSpeed = speed
            targetRpm = rpm

            val incomingLapMs = time0.toDouble()
            targetLapTimeMs = incomingLapMs

            if (wasEmpty && timeStamp != 0L) {
                speedState.floatValue = speed
                rpmState.floatValue = rpm
            }

            val isLapResetOrInvalid =
                time0 <= 0 ||
                        wasEmpty ||
                        incomingLapMs < displayedLapTimeMs - 500.0 ||
                        abs(incomingLapMs - displayedLapTimeMs) > 2_000.0

            if (isLapResetOrInvalid) {
                displayedLapTimeMs = incomingLapMs
                time0State.intValue = time0
            }

            maxRpmState.floatValue = maxRpm
            gearState.value = gear
            absState.value = isAbs
            tcState.value = isTc
            time1State.intValue = time1
            time2State.intValue = time2
            paramState.intValue = param
            timeStampState.longValue = timeStamp

            if (timeStamp != 0L) {
                ensureSmoothingLoop()
            } else {
                stopSmoothingLoop(resetDisplayed = true)
            }
        }
    }

    private fun ensureSmoothingLoop() {
        if (smoothingJob?.isActive == true) return
        smoothingJob = viewModelScope.launch(Dispatchers.Main.immediate) {
            var lastMs = SystemClock.uptimeMillis()
            while (isActive) {
                delay(16L)
                val nowMs = SystemClock.uptimeMillis()
                val dt = ((nowMs - lastMs) / 1000f).coerceIn(0.001f, 0.05f)
                lastMs = nowMs

                val rpmAlpha = (1f - exp(-dt / 0.045f)).coerceIn(0f, 1f)
                val speedAlpha = (1f - exp(-dt / 0.07f)).coerceIn(0f, 1f)

                val nextRpm = rpmState.floatValue + (targetRpm - rpmState.floatValue) * rpmAlpha
                val nextSpeed = speedState.floatValue + (targetSpeed - speedState.floatValue) * speedAlpha

                rpmState.floatValue = if (abs(targetRpm - nextRpm) < 1.5f) targetRpm else nextRpm
                speedState.floatValue = if (abs(targetSpeed - nextSpeed) < 0.15f) targetSpeed else nextSpeed

                if (targetLapTimeMs > 0.0) {
                    val lapAlpha = (1.0 - exp(-dt.toDouble() / 0.12)).coerceIn(0.0, 1.0)
                    val diff = targetLapTimeMs - displayedLapTimeMs
                    displayedLapTimeMs = if (abs(diff) < 2.0) {
                        targetLapTimeMs
                    } else {
                        displayedLapTimeMs + diff * lapAlpha
                    }
                    time0State.intValue = displayedLapTimeMs.toInt()
                }
            }
        }
    }

    private fun stopSmoothingLoop(resetDisplayed: Boolean) {
        smoothingJob?.cancel()
        smoothingJob = null
        targetSpeed = 0f
        targetRpm = 0f
        targetLapTimeMs = 0.0
        displayedLapTimeMs = 0.0
        if (resetDisplayed) {
            speedState.floatValue = 0f
            rpmState.floatValue = 0f
            time0State.intValue = 0
        }
    }

    private fun stopAllParsers() {
        gt7Parser.stop()
        acParser.stop()
        rbrParser.stop()
        simHubParser?.stop()
        simHubParser = null
    }

    override fun onCleared() {
        super.onCleared()
        stopSmoothingLoop(resetDisplayed = false)
        stopAllParsers()
    }

    fun resetAndStopAll() {
        stopSmoothingLoop(resetDisplayed = true)
        stopAllParsers()

        timeStampState.longValue = 0L
        maxRpmState.floatValue = 0f
        gearState.value = "N"
        absState.value = false
        tcState.value = false
        time1State.intValue = 0
        time2State.intValue = 0
        paramState.intValue = 0
    }
}
