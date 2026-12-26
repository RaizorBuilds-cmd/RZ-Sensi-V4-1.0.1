package com.example.viewmodel

import android.app.Application
import android.provider.Settings
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.HeadshotAiAnalyzer
import com.example.data.RzSensiPreferences
import com.example.engine.CalibrationEngine
import com.example.engine.DeviceAnalyzer
import com.example.engine.HardwareCalibrationEngine
import com.example.launcher.GameLauncher
import com.example.model.AiAnalysisUiState
import com.example.model.AiHeadshotRecommendation
import com.example.model.AppTab
import com.example.model.AppliedProfileOverride
import com.example.model.CalculationMode
import com.example.model.CalibrationPreset
import com.example.model.CalibrationResult
import com.example.model.CrosshairConfig
import com.example.model.DeviceAnalysis
import com.example.model.DeviceOverride
import com.example.model.DpiOverrideSource
import com.example.model.GameInfo
import com.example.model.HardwareCalibrationProfile
import com.example.model.LoggerBufferBucket
import com.example.model.Playstyle
import com.example.model.SensiScale
import com.example.overlay.CrosshairOverlayService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "MainViewModel"
private const val SLIDER_PERSIST_DEBOUNCE_MS = 120L

data class MainUiState(
    val selectedTab: AppTab = AppTab.CALIBRATE,
    val mode: CalculationMode = CalculationMode.FROM_SENSITIVITY,
    val scale: SensiScale = SensiScale.SCALE_200,
    val playstyle: Playstyle = Playstyle.ONE_TAP,
    val sensiInputText: String = CalibrationEngine.DEFAULT_SENSI_200.toString(),
    val redDotInputText: String = CalibrationEngine.DEFAULT_RED_DOT_200.toString(),
    val dpiInputText: String = CalibrationEngine.DEFAULT_DPI.toString(),
    val customDpiByPlaystyle: Map<Playstyle, Int> = emptyMap(),
    val customDpiByMode: Map<CalculationMode, Int> = emptyMap(),
    val activeDpiSource: DpiOverrideSource = DpiOverrideSource.DEFAULT_SCAN,
    val lockedBufferBucket: LoggerBufferBucket? = null,
    val appliedProfileOverride: AppliedProfileOverride? = null,
    val deviceOverride: DeviceOverride = DeviceOverride(),
    val deviceAnalysis: DeviceAnalysis = DeviceAnalysis(),
    val hardwareProfile: HardwareCalibrationProfile = HardwareCalibrationEngine.analyze(
        device = DeviceAnalysis(),
        playstyle = Playstyle.ONE_TAP,
        scale = SensiScale.SCALE_200,
    ),
    val aiAnalysisState: AiAnalysisUiState = AiAnalysisUiState.Idle,
    val result: CalibrationResult = CalibrationEngine.calculate(
        mode = CalculationMode.FROM_SENSITIVITY,
        scale = SensiScale.SCALE_200,
        playstyle = Playstyle.ONE_TAP,
        inputSensi = CalibrationEngine.DEFAULT_SENSI_200,
        inputDpi = CalibrationEngine.DEFAULT_DPI,
        inputRedDot = CalibrationEngine.DEFAULT_RED_DOT_200,
    ),
    val activePresetId: String? = null,
    val crosshair: CrosshairConfig = CrosshairConfig(),
    val isOverlayActive: Boolean = false,
    val hasOverlayPermission: Boolean = false,
    val isFullscreenPreviewVisible: Boolean = false,
    val autoOverlayOnLaunch: Boolean = true,
    val games: List<GameInfo> = emptyList(),
)

/**
 * Single-Source-of-Truth calibration snapshot mutated atomically and reduced
 * synchronously into MainUiState so UI controls never lag, flicker, or lose values.
 */
private data class CalibrationCore(
    val mode: CalculationMode = CalculationMode.FROM_DPI,
    val scale: SensiScale = SensiScale.SCALE_200,
    val playstyle: Playstyle = Playstyle.ONE_TAP,
    val sensi: Int = CalibrationEngine.DEFAULT_SENSI_200,
    val redDot: Int = CalibrationEngine.DEFAULT_RED_DOT_200,
    val dpi: Int = CalibrationEngine.DEFAULT_DPI,
    val sensiText: String = CalibrationEngine.DEFAULT_SENSI_200.toString(),
    val redDotText: String = CalibrationEngine.DEFAULT_RED_DOT_200.toString(),
    val dpiText: String = CalibrationEngine.DEFAULT_DPI.toString(),
    val customDpiByPlaystyle: Map<Playstyle, Int> = emptyMap(),
    val customDpiByMode: Map<CalculationMode, Int> = emptyMap(),
    val dpiOverrideSource: DpiOverrideSource = DpiOverrideSource.DEFAULT_SCAN,
    val activePresetId: String? = null,
    val lockedBufferBucket: LoggerBufferBucket? = null,
    val appliedProfileOverride: AppliedProfileOverride? = null,
    val preserveInputSensi: Boolean = false,
    val deviceOverride: DeviceOverride = DeviceOverride(),
    val deviceAnalysis: DeviceAnalysis = DeviceAnalysis(),
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = RzSensiPreferences(application)
    private val initialDevice = DeviceAnalyzer.analyze(application)
    private val initialHostDpi = hostScanDpi(initialDevice)
    private val initialScanSource = hostScanSource(initialDevice)
    private val initialOverride = DeviceOverride(
        enabled = false,
        baseDpi = initialDevice.defaultSmallestWidthDp.coerceIn(320, 600),
        refreshRateHz = initialDevice.detectedRefreshRateHz.coerceIn(60, 144),
    )

    private var hasUserInteracted = false
    private var persistCalibrationJob: Job? = null
    private var persistCrosshairJob: Job? = null
    private var persistOverrideJob: Job? = null
    private var analysisJob: Job? = null
    private var cachedHwKey: QuadrupleHwKey? = null
    private var cachedRawHardwareProfile: HardwareCalibrationProfile? = null

    private data class QuadrupleHwKey(
        val device: DeviceAnalysis,
        val playstyle: Playstyle,
        val scale: SensiScale,
        val activeDpi: Int,
    )

    private var core: CalibrationCore = CalibrationCore(
        mode = CalculationMode.FROM_DPI,
        dpi = initialHostDpi,
        dpiText = initialHostDpi.toString(),
        dpiOverrideSource = initialScanSource,
        deviceOverride = initialOverride,
        deviceAnalysis = initialDevice,
    )

    private val _uiState = MutableStateFlow(
        buildUiState(
            core = core,
            base = MainUiState(
                hasOverlayPermission = checkOverlayPermission(),
                games = GameLauncher.getSupportedGames(application),
                isOverlayActive = CrosshairOverlayService.isRunning.value,
            ),
            syncTextFromResult = true,
        ).let { initialState ->
            // Sync initial core inputs to exact initial calculated values
            core = core.copy(
                sensi = initialState.result.effectiveSensitivity,
                redDot = initialState.result.scopes.redDot,
                dpi = initialState.result.effectiveDpi,
                sensiText = initialState.sensiInputText,
                redDotText = initialState.redDotInputText,
                dpiText = initialState.dpiInputText,
            )
            initialState
        },
    )
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        // Keep live overlay running indicator synchronized at all times
        viewModelScope.launch {
            CrosshairOverlayService.isRunning.collect { running ->
                _uiState.update { it.copy(isOverlayActive = running) }
            }
        }

        // Hydrate full persisted calibration snapshot on startup
        viewModelScope.launch {
            val saved = prefs.settingsFlow.first()
            if (hasUserInteracted) return@launch

            val effectiveOverride = if (saved.deviceOverride.enabled) {
                saved.deviceOverride.copy(
                    baseDpi = saved.deviceOverride.baseDpi.coerceIn(320, 600),
                    refreshRateHz = saved.deviceOverride.refreshRateHz.coerceIn(60, 144),
                )
            } else {
                initialOverride
            }
            val analyzed = DeviceAnalyzer.analyze(getApplication(), effectiveOverride)
            val liveHostDpi = hostScanDpi(analyzed)
            val liveHostSource = hostScanSource(analyzed)
            val isPresetActive = saved.activePresetId != null &&
                CalibrationEngine.presets.any { it.id == saved.activePresetId }

            val isSavedHostDriven = saved.dpiOverrideSource == DpiOverrideSource.DEFAULT_SCAN ||
                saved.dpiOverrideSource == DpiOverrideSource.HOST_MODIFIED

            val restoredDpi = when {
                !saved.hasPersistedCalibration -> liveHostDpi
                isSavedHostDriven -> liveHostDpi
                else -> saved.dpi.coerceIn(CalibrationEngine.MIN_DPI, CalibrationEngine.MAX_DPI)
            }
            val restoredMode = if (!saved.hasPersistedCalibration) CalculationMode.FROM_DPI else saved.mode
            val restoredSource = when {
                !saved.hasPersistedCalibration -> liveHostSource
                isSavedHostDriven -> liveHostSource
                else -> saved.dpiOverrideSource
            }

            val restoredCore = CalibrationCore(
                mode = restoredMode,
                scale = saved.scale,
                playstyle = saved.playstyle,
                sensi = saved.sensitivity.coerceIn(0, saved.scale.max),
                redDot = saved.redDotSensitivity.coerceIn(0, saved.scale.max),
                dpi = restoredDpi,
                sensiText = saved.sensitivity.coerceIn(0, saved.scale.max).toString(),
                redDotText = saved.redDotSensitivity.coerceIn(0, saved.scale.max).toString(),
                dpiText = restoredDpi.toString(),
                customDpiByPlaystyle = saved.customDpiByPlaystyle,
                customDpiByMode = saved.customDpiByMode,
                dpiOverrideSource = restoredSource,
                activePresetId = if (isPresetActive) saved.activePresetId else null,
                lockedBufferBucket = saved.lockedBufferBucket,
                appliedProfileOverride = saved.appliedProfileOverride,
                preserveInputSensi = isPresetActive || saved.appliedProfileOverride != null,
                deviceOverride = effectiveOverride,
                deviceAnalysis = analyzed,
            )

            commitCore(
                nextCore = restoredCore,
                syncTextFromResult = true,
                persistMode = PersistMode.NONE,
                transformBase = { state ->
                    state.copy(
                        crosshair = saved.crosshair,
                        autoOverlayOnLaunch = saved.autoOverlayOnLaunch,
                    )
                },
            )

            if (CrosshairOverlayService.isRunning.value) {
                CrosshairOverlayService.updateConfig(getApplication(), saved.crosshair)
            }
        }
    }

    private enum class PersistMode {
        NONE,
        DEBOUNCED,
        IMMEDIATE,
    }

    private fun hostScanSource(device: DeviceAnalysis): DpiOverrideSource =
        if (device.isHostDpiModified) DpiOverrideSource.HOST_MODIFIED else DpiOverrideSource.DEFAULT_SCAN

    private fun hostScanDpi(device: DeviceAnalysis): Int =
        device.detectedSmallestWidthDp.coerceIn(CalibrationEngine.MIN_DPI, CalibrationEngine.MAX_DPI)

    private fun isHostDriven(source: DpiOverrideSource): Boolean =
        source == DpiOverrideSource.DEFAULT_SCAN || source == DpiOverrideSource.HOST_MODIFIED

    private fun resolveActiveDpiOverride(state: CalibrationCore): Pair<Int?, DpiOverrideSource> {
        return when (state.dpiOverrideSource) {
            DpiOverrideSource.HOST_MODIFIED, DpiOverrideSource.DEFAULT_SCAN -> {
                hostScanDpi(state.deviceAnalysis) to hostScanSource(state.deviceAnalysis)
            }
            DpiOverrideSource.AI_PROFILE -> state.dpi to DpiOverrideSource.AI_PROFILE
            DpiOverrideSource.PRESET -> state.dpi to DpiOverrideSource.PRESET
            DpiOverrideSource.MODE -> {
                val modeVal = state.customDpiByMode[state.mode]
                val psVal = state.customDpiByPlaystyle[state.playstyle]
                when {
                    modeVal != null -> modeVal to DpiOverrideSource.MODE
                    psVal != null -> psVal to DpiOverrideSource.PLAYSTYLE
                    else -> null to DpiOverrideSource.AUTO
                }
            }
            DpiOverrideSource.PLAYSTYLE -> {
                val psVal = state.customDpiByPlaystyle[state.playstyle]
                val modeVal = state.customDpiByMode[state.mode]
                when {
                    psVal != null -> psVal to DpiOverrideSource.PLAYSTYLE
                    modeVal != null -> modeVal to DpiOverrideSource.MODE
                    else -> null to DpiOverrideSource.AUTO
                }
            }
            DpiOverrideSource.AUTO -> null to DpiOverrideSource.AUTO
        }
    }

    private fun buildUiState(
        core: CalibrationCore,
        base: MainUiState,
        syncTextFromResult: Boolean,
    ): MainUiState {
        val (dpiOverride, effectiveSource) = resolveActiveDpiOverride(core)
        val result = CalibrationEngine.calculate(
            mode = core.mode,
            scale = core.scale,
            playstyle = core.playstyle,
            inputSensi = core.sensi,
            inputDpi = core.dpi,
            inputRedDot = core.redDot,
            device = core.deviceAnalysis,
            customDpiOverride = dpiOverride,
            dpiSource = effectiveSource,
            lockedBufferBucket = core.lockedBufferBucket,
            appliedProfileOverride = core.appliedProfileOverride,
            preserveInputSensi = core.preserveInputSensi,
        )

        val finalSensiText = if (syncTextFromResult || core.mode == CalculationMode.FROM_DPI) {
            result.effectiveSensitivity.toString()
        } else {
            core.sensiText
        }
        val finalRedDotText = if (syncTextFromResult || core.mode == CalculationMode.FROM_DPI) {
            result.scopes.redDot.toString()
        } else {
            core.redDotText
        }
        val finalDpiText = if (syncTextFromResult || core.mode == CalculationMode.FROM_SENSITIVITY) {
            result.effectiveDpi.toString()
        } else {
            core.dpiText
        }

        val hwKey = QuadrupleHwKey(core.deviceAnalysis, core.playstyle, core.scale, result.effectiveDpi)
        val rawHardwareProfile = if (hwKey == cachedHwKey && cachedRawHardwareProfile != null) {
            cachedRawHardwareProfile!!
        } else {
            HardwareCalibrationEngine.analyze(
                device = core.deviceAnalysis,
                playstyle = core.playstyle,
                scale = core.scale,
                activeDpi = result.effectiveDpi,
            ).also {
                cachedHwKey = hwKey
                cachedRawHardwareProfile = it
            }
        }
        val hardwareProfile = rawHardwareProfile.copy(
            alignedGeneral = result.scopes.general,
            alignedRedDot = result.scopes.redDot,
            alignedFireButtonPercent = result.fireButton.percent,
            alignedFireButtonDp = result.fireButton.sizeDp,
            alignedBufferBucket = result.bufferBucket,
            tweaks = rawHardwareProfile.tweaks.map { tweak ->
                if (tweak.id == "logger_buffer") {
                    tweak.copy(
                        targetValue = result.bufferBucket.displayLabel,
                        reason = "Set Logger buffer sizes in Developer Options to ${result.bufferBucket.displayLabel} to align with active DPI & playstyle.",
                    )
                } else {
                    tweak
                }
            },
        )

        return base.copy(
            mode = core.mode,
            scale = core.scale,
            playstyle = core.playstyle,
            sensiInputText = finalSensiText,
            redDotInputText = finalRedDotText,
            dpiInputText = finalDpiText,
            customDpiByPlaystyle = core.customDpiByPlaystyle,
            customDpiByMode = core.customDpiByMode,
            activeDpiSource = effectiveSource,
            lockedBufferBucket = core.lockedBufferBucket,
            appliedProfileOverride = core.appliedProfileOverride,
            deviceOverride = core.deviceOverride,
            deviceAnalysis = core.deviceAnalysis,
            hardwareProfile = hardwareProfile,
            result = result,
            activePresetId = core.activePresetId,
        )
    }

    private fun commitCore(
        nextCore: CalibrationCore,
        syncTextFromResult: Boolean,
        persistMode: PersistMode,
        transformBase: (MainUiState) -> MainUiState = { it },
    ) {
        val updatedBase = transformBase(_uiState.value)
        val emitted = buildUiState(nextCore, updatedBase, syncTextFromResult)
        core = nextCore.copy(
            dpiOverrideSource = emitted.activeDpiSource,
            sensi = if (syncTextFromResult || nextCore.mode == CalculationMode.FROM_DPI) {
                emitted.result.effectiveSensitivity
            } else {
                nextCore.sensi
            },
            redDot = if (syncTextFromResult || nextCore.mode == CalculationMode.FROM_DPI) {
                emitted.result.scopes.redDot
            } else {
                nextCore.redDot
            },
            dpi = if (syncTextFromResult || nextCore.mode == CalculationMode.FROM_SENSITIVITY) {
                emitted.result.effectiveDpi
            } else {
                nextCore.dpi
            },
            sensiText = emitted.sensiInputText,
            redDotText = emitted.redDotInputText,
            dpiText = emitted.dpiInputText,
        )
        _uiState.value = emitted

        when (persistMode) {
            PersistMode.NONE -> Unit
            PersistMode.DEBOUNCED -> {
                persistCalibrationJob?.cancel()
                persistCalibrationJob = viewModelScope.launch {
                    delay(SLIDER_PERSIST_DEBOUNCE_MS)
                    writeCalibrationSnapshot(core, emitted.result)
                }
            }
            PersistMode.IMMEDIATE -> {
                persistCalibrationJob?.cancel()
                val snapshotCore = core
                val snapshotResult = emitted.result
                persistCalibrationJob = viewModelScope.launch {
                    writeCalibrationSnapshot(snapshotCore, snapshotResult)
                }
            }
        }
    }

    private suspend fun writeCalibrationSnapshot(
        snapshotCore: CalibrationCore,
        snapshotResult: CalibrationResult,
    ) {
        prefs.saveFullCalibration(
            mode = snapshotCore.mode,
            scale = snapshotCore.scale,
            playstyle = snapshotCore.playstyle,
            sensitivity = snapshotResult.effectiveSensitivity,
            redDotSensitivity = snapshotResult.scopes.redDot,
            dpi = snapshotResult.effectiveDpi,
            dpiOverrideSource = snapshotResult.dpiSource,
            activePresetId = snapshotCore.activePresetId,
            lockedBufferBucket = snapshotCore.lockedBufferBucket,
            appliedProfileOverride = snapshotCore.appliedProfileOverride,
            customDpiByPlaystyle = snapshotCore.customDpiByPlaystyle,
            customDpiByMode = snapshotCore.customDpiByMode,
            scope2x = snapshotResult.scopes.scope2x,
            scope4x = snapshotResult.scopes.scope4x,
            sniperScope = snapshotResult.scopes.sniperScope,
            freeLook = snapshotResult.scopes.freeLook,
            fireButtonPercent = snapshotResult.fireButton.percent,
            fireButtonDp = snapshotResult.fireButton.sizeDp,
            bufferLabel = snapshotResult.bufferBucket.displayLabel,
        )
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun refreshSystemStatus() {
        val app = getApplication<Application>()
        val granted = checkOverlayPermission()
        if (!granted && CrosshairOverlayService.isRunning.value) {
            CrosshairOverlayService.stop(app)
        }
        val latestGames = GameLauncher.getSupportedGames(app)
        val latestDevice = DeviceAnalyzer.analyze(app, core.deviceOverride)
        val nextOverride = if (!core.deviceOverride.enabled) {
            DeviceOverride(
                enabled = false,
                baseDpi = latestDevice.defaultSmallestWidthDp.coerceIn(320, 600),
                refreshRateHz = latestDevice.detectedRefreshRateHz.coerceIn(60, 144),
            )
        } else {
            core.deviceOverride
        }
        val followHost = isHostDriven(core.dpiOverrideSource)
        val nextDpi = if (followHost) hostScanDpi(latestDevice) else core.dpi
        val nextSource = if (followHost) hostScanSource(latestDevice) else core.dpiOverrideSource
        val parsedDpi = core.dpiText.toIntOrNull()
        val keepTextSync = followHost || (
            core.sensiText.isNotEmpty() &&
                core.redDotText.isNotEmpty() &&
                parsedDpi != null &&
                parsedDpi >= CalibrationEngine.MIN_DPI
            )
        commitCore(
            nextCore = core.copy(
                dpi = nextDpi,
                dpiText = if (followHost) nextDpi.toString() else core.dpiText,
                dpiOverrideSource = nextSource,
                deviceOverride = nextOverride,
                deviceAnalysis = latestDevice,
            ),
            syncTextFromResult = keepTextSync,
            persistMode = PersistMode.NONE,
            transformBase = { state ->
                state.copy(
                    hasOverlayPermission = granted,
                    games = latestGames,
                )
            },
        )
    }

    fun setMode(mode: CalculationMode) {
        if (core.mode == mode && core.activePresetId == null && core.appliedProfileOverride == null) return
        hasUserInteracted = true
        val modeDpi = core.customDpiByMode[mode]
        val psDpi = core.customDpiByPlaystyle[core.playstyle]
        val nextSource = when {
            modeDpi != null -> DpiOverrideSource.MODE
            psDpi != null -> DpiOverrideSource.PLAYSTYLE
            isHostDriven(core.dpiOverrideSource) -> hostScanSource(core.deviceAnalysis)
            else -> DpiOverrideSource.AUTO
        }
        val nextDpi = when {
            modeDpi != null -> modeDpi
            psDpi != null -> psDpi
            isHostDriven(nextSource) -> hostScanDpi(core.deviceAnalysis)
            else -> core.dpi
        }
        commitCore(
            nextCore = core.copy(
                mode = mode,
                dpi = nextDpi,
                dpiText = nextDpi.toString(),
                dpiOverrideSource = nextSource,
                activePresetId = null,
                appliedProfileOverride = null,
                preserveInputSensi = false,
            ),
            syncTextFromResult = true,
            persistMode = PersistMode.IMMEDIATE,
        )
    }

    fun setPlaystyle(playstyle: Playstyle) {
        hasUserInteracted = true
        val psDpi = core.customDpiByPlaystyle[playstyle]
        val modeDpi = core.customDpiByMode[core.mode]
        val nextSource = when {
            isHostDriven(core.dpiOverrideSource) -> hostScanSource(core.deviceAnalysis)
            psDpi != null -> DpiOverrideSource.PLAYSTYLE
            modeDpi != null -> DpiOverrideSource.MODE
            else -> DpiOverrideSource.AUTO
        }
        val nextDpi = if (isHostDriven(nextSource)) {
            hostScanDpi(core.deviceAnalysis)
        } else {
            psDpi ?: modeDpi ?: core.dpi
        }
        commitCore(
            nextCore = core.copy(
                playstyle = playstyle,
                dpi = nextDpi,
                dpiText = nextDpi.toString(),
                dpiOverrideSource = nextSource,
                activePresetId = null,
                appliedProfileOverride = null,
                lockedBufferBucket = null,
                preserveInputSensi = false,
            ),
            syncTextFromResult = true,
            persistMode = PersistMode.IMMEDIATE,
        )
    }

    fun selectLoggerBuffer(bucket: LoggerBufferBucket) {
        hasUserInteracted = true
        commitCore(
            nextCore = core.copy(
                lockedBufferBucket = bucket,
            ),
            syncTextFromResult = core.sensiText.isBlank() || core.redDotText.isBlank() || core.dpiText.isBlank(),
            persistMode = PersistMode.IMMEDIATE,
        )
    }

    fun resetLoggerBufferAuto() {
        hasUserInteracted = true
        val updatedAiOverride = core.appliedProfileOverride?.let { null }
        commitCore(
            nextCore = core.copy(
                lockedBufferBucket = null,
                appliedProfileOverride = updatedAiOverride,
            ),
            syncTextFromResult = core.sensiText.isBlank() || core.redDotText.isBlank() || core.dpiText.isBlank(),
            persistMode = PersistMode.IMMEDIATE,
        )
    }

    fun setCustomPlaystyleDpi(playstyle: Playstyle, dpi: Int) {
        hasUserInteracted = true
        val clamped = dpi.coerceIn(CalibrationEngine.MIN_DPI, CalibrationEngine.MAX_DPI)
        val updatedMap = core.customDpiByPlaystyle.toMutableMap().apply {
            put(playstyle, clamped)
        }
        val isActive = playstyle == core.playstyle
        commitCore(
            nextCore = core.copy(
                customDpiByPlaystyle = updatedMap,
                dpi = if (isActive) clamped else core.dpi,
                dpiText = if (isActive) clamped.toString() else core.dpiText,
                dpiOverrideSource = if (isActive) DpiOverrideSource.PLAYSTYLE else core.dpiOverrideSource,
                activePresetId = null,
                appliedProfileOverride = null,
                lockedBufferBucket = null,
                preserveInputSensi = false,
            ),
            syncTextFromResult = isActive,
            persistMode = PersistMode.IMMEDIATE,
        )
    }

    fun resetCustomPlaystyleDpi(playstyle: Playstyle) {
        hasUserInteracted = true
        val updatedMap = core.customDpiByPlaystyle.toMutableMap().apply {
            remove(playstyle)
        }
        val isActive = playstyle == core.playstyle
        val nextSource = if (isActive && core.dpiOverrideSource == DpiOverrideSource.PLAYSTYLE) {
            if (core.customDpiByMode[core.mode] != null) DpiOverrideSource.MODE else hostScanSource(core.deviceAnalysis)
        } else {
            core.dpiOverrideSource
        }
        val nextDpi = if (isActive && isHostDriven(nextSource)) {
            hostScanDpi(core.deviceAnalysis)
        } else {
            core.dpi
        }
        commitCore(
            nextCore = core.copy(
                customDpiByPlaystyle = updatedMap,
                dpi = nextDpi,
                dpiText = nextDpi.toString(),
                dpiOverrideSource = nextSource,
                activePresetId = null,
                appliedProfileOverride = null,
                lockedBufferBucket = null,
                preserveInputSensi = false,
            ),
            syncTextFromResult = isActive,
            persistMode = PersistMode.IMMEDIATE,
        )
    }

    fun setCustomModeDpi(mode: CalculationMode, dpi: Int) {
        hasUserInteracted = true
        val clamped = dpi.coerceIn(CalibrationEngine.MIN_DPI, CalibrationEngine.MAX_DPI)
        val updatedMap = core.customDpiByMode.toMutableMap().apply {
            put(mode, clamped)
        }
        val isActive = mode == core.mode
        commitCore(
            nextCore = core.copy(
                customDpiByMode = updatedMap,
                dpi = if (isActive) clamped else core.dpi,
                dpiText = if (isActive) clamped.toString() else core.dpiText,
                dpiOverrideSource = if (isActive) DpiOverrideSource.MODE else core.dpiOverrideSource,
                activePresetId = null,
                appliedProfileOverride = null,
                lockedBufferBucket = null,
                preserveInputSensi = false,
            ),
            syncTextFromResult = isActive,
            persistMode = PersistMode.IMMEDIATE,
        )
    }

    fun resetCustomModeDpi(mode: CalculationMode) {
        hasUserInteracted = true
        val updatedMap = core.customDpiByMode.toMutableMap().apply {
            remove(mode)
        }
        val isActive = mode == core.mode
        val nextSource = if (isActive && core.dpiOverrideSource == DpiOverrideSource.MODE) {
            if (core.customDpiByPlaystyle[core.playstyle] != null) DpiOverrideSource.PLAYSTYLE else hostScanSource(core.deviceAnalysis)
        } else {
            core.dpiOverrideSource
        }
        val nextDpi = if (isActive && isHostDriven(nextSource)) {
            hostScanDpi(core.deviceAnalysis)
        } else {
            core.dpi
        }
        commitCore(
            nextCore = core.copy(
                customDpiByMode = updatedMap,
                dpi = nextDpi,
                dpiText = nextDpi.toString(),
                dpiOverrideSource = nextSource,
                activePresetId = null,
                appliedProfileOverride = null,
                lockedBufferBucket = null,
                preserveInputSensi = false,
            ),
            syncTextFromResult = isActive,
            persistMode = PersistMode.IMMEDIATE,
        )
    }

    fun setScale(newScale: SensiScale) {
        val currentScale = core.scale
        if (currentScale == newScale) return
        hasUserInteracted = true
        val convertedGeneral = CalibrationEngine.convertScale(core.sensi, currentScale, newScale)
        val convertedRedDot = CalibrationEngine.convertScale(core.redDot, currentScale, newScale)
        val convertedOverride = core.appliedProfileOverride?.let { ov ->
            ov.copy(
                scope2x = CalibrationEngine.convertScale(ov.scope2x, ov.scale, newScale),
                scope4x = CalibrationEngine.convertScale(ov.scope4x, ov.scale, newScale),
                sniperScope = CalibrationEngine.convertScale(ov.sniperScope, ov.scale, newScale),
                freeLook = CalibrationEngine.convertScale(ov.freeLook, ov.scale, newScale),
                scale = newScale,
            )
        }
        commitCore(
            nextCore = core.copy(
                scale = newScale,
                sensi = convertedGeneral,
                redDot = convertedRedDot,
                sensiText = convertedGeneral.toString(),
                redDotText = convertedRedDot.toString(),
                appliedProfileOverride = convertedOverride,
            ),
            syncTextFromResult = true,
            persistMode = PersistMode.IMMEDIATE,
        )
    }

    fun onSensitivityTextChange(raw: String) {
        hasUserInteracted = true
        val digits = raw.filter { it.isDigit() }.take(3)
        if (digits.isEmpty()) {
            core = core.copy(sensiText = "")
            _uiState.update { it.copy(sensiInputText = "") }
            return
        }
        val parsed = digits.toIntOrNull() ?: return
        val maxVal = core.scale.max
        val clamped = parsed.coerceIn(0, maxVal)
        val display = if (parsed > maxVal) maxVal.toString() else digits
        commitCore(
            nextCore = core.copy(
                sensi = clamped,
                sensiText = display,
                activePresetId = null,
                appliedProfileOverride = null,
                lockedBufferBucket = null,
                preserveInputSensi = false,
            ),
            syncTextFromResult = false,
            persistMode = PersistMode.DEBOUNCED,
        )
    }

    fun onSensitivitySliderChange(value: Int) {
        hasUserInteracted = true
        val clamped = value.coerceIn(0, core.scale.max)
        commitCore(
            nextCore = core.copy(
                sensi = clamped,
                sensiText = clamped.toString(),
                activePresetId = null,
                appliedProfileOverride = null,
                lockedBufferBucket = null,
                preserveInputSensi = false,
            ),
            syncTextFromResult = false,
            persistMode = PersistMode.DEBOUNCED,
        )
    }

    fun onRedDotTextChange(raw: String) {
        hasUserInteracted = true
        val digits = raw.filter { it.isDigit() }.take(3)
        if (digits.isEmpty()) {
            core = core.copy(redDotText = "")
            _uiState.update { it.copy(redDotInputText = "") }
            return
        }
        val parsed = digits.toIntOrNull() ?: return
        val maxVal = core.scale.max
        val clamped = parsed.coerceIn(0, maxVal)
        val display = if (parsed > maxVal) maxVal.toString() else digits
        commitCore(
            nextCore = core.copy(
                redDot = clamped,
                redDotText = display,
                activePresetId = null,
                appliedProfileOverride = null,
                lockedBufferBucket = null,
                preserveInputSensi = false,
            ),
            syncTextFromResult = false,
            persistMode = PersistMode.DEBOUNCED,
        )
    }

    fun onRedDotSliderChange(value: Int) {
        hasUserInteracted = true
        val clamped = value.coerceIn(0, core.scale.max)
        commitCore(
            nextCore = core.copy(
                redDot = clamped,
                redDotText = clamped.toString(),
                activePresetId = null,
                appliedProfileOverride = null,
                lockedBufferBucket = null,
                preserveInputSensi = false,
            ),
            syncTextFromResult = false,
            persistMode = PersistMode.DEBOUNCED,
        )
    }

    fun onDpiTextChange(raw: String) {
        hasUserInteracted = true
        val digits = raw.filter { it.isDigit() }.take(4)
        if (digits.isEmpty()) {
            core = core.copy(dpiText = "")
            _uiState.update { it.copy(dpiInputText = "") }
            return
        }
        val parsed = digits.toIntOrNull() ?: return
        // Avoid committing partial keystrokes (e.g. "6", "64" while typing "640") as 320 DPI
        if (parsed < CalibrationEngine.MIN_DPI) {
            core = core.copy(dpiText = digits)
            _uiState.update { it.copy(dpiInputText = digits) }
            return
        }
        val clamped = parsed.coerceIn(CalibrationEngine.MIN_DPI, CalibrationEngine.MAX_DPI)
        val display = if (parsed > CalibrationEngine.MAX_DPI) clamped.toString() else digits
        val updatedModeMap = core.customDpiByMode.toMutableMap().apply {
            put(core.mode, clamped)
        }
        commitCore(
            nextCore = core.copy(
                dpi = clamped,
                dpiText = display,
                customDpiByMode = updatedModeMap,
                dpiOverrideSource = DpiOverrideSource.MODE,
                activePresetId = null,
                appliedProfileOverride = null,
                lockedBufferBucket = null,
                preserveInputSensi = false,
            ),
            syncTextFromResult = false,
            persistMode = PersistMode.DEBOUNCED,
        )
    }

    fun onDpiSliderChange(value: Int) {
        hasUserInteracted = true
        val clamped = value.coerceIn(CalibrationEngine.MIN_DPI, CalibrationEngine.MAX_DPI)
        val updatedModeMap = core.customDpiByMode.toMutableMap().apply {
            put(core.mode, clamped)
        }
        commitCore(
            nextCore = core.copy(
                dpi = clamped,
                dpiText = clamped.toString(),
                customDpiByMode = updatedModeMap,
                dpiOverrideSource = DpiOverrideSource.MODE,
                activePresetId = null,
                appliedProfileOverride = null,
                lockedBufferBucket = null,
                preserveInputSensi = false,
            ),
            syncTextFromResult = false,
            persistMode = PersistMode.DEBOUNCED,
        )
    }

    fun flushCalibrationPersistence() {
        persistCalibrationJob?.cancel()
        val snapshotCore = core
        val snapshotResult = _uiState.value.result
        persistCalibrationJob = viewModelScope.launch {
            writeCalibrationSnapshot(snapshotCore, snapshotResult)
        }
    }

    fun normalizeEmptyTextFields() {
        val currentResult = _uiState.value.result
        val fixedSensiText = if (core.sensiText.isBlank()) {
            currentResult.effectiveSensitivity.toString()
        } else {
            core.sensiText
        }
        val fixedRedDotText = if (core.redDotText.isBlank()) {
            currentResult.scopes.redDot.toString()
        } else {
            core.redDotText
        }
        val parsedDpi = core.dpiText.toIntOrNull()
        val fixedDpiText = if (parsedDpi == null || parsedDpi < CalibrationEngine.MIN_DPI) {
            currentResult.effectiveDpi.toString()
        } else {
            core.dpiText
        }
        if (fixedSensiText != core.sensiText || fixedRedDotText != core.redDotText || fixedDpiText != core.dpiText) {
            core = core.copy(
                sensiText = fixedSensiText,
                redDotText = fixedRedDotText,
                dpiText = fixedDpiText,
            )
            _uiState.update {
                it.copy(
                    sensiInputText = fixedSensiText,
                    redDotInputText = fixedRedDotText,
                    dpiInputText = fixedDpiText,
                )
            }
            flushCalibrationPersistence()
        }
    }

    fun updateDeviceOverride(
        immediate: Boolean = true,
        transform: (DeviceOverride) -> DeviceOverride,
    ) {
        hasUserInteracted = true
        val rawUpdated = transform(core.deviceOverride)
        val updated = rawUpdated.copy(
            baseDpi = rawUpdated.baseDpi.coerceIn(320, 600),
            refreshRateHz = rawUpdated.refreshRateHz.coerceIn(60, 144),
        )
        val analyzed = DeviceAnalyzer.analyze(getApplication(), updated)
        commitCore(
            nextCore = core.copy(
                deviceOverride = updated,
                deviceAnalysis = analyzed,
            ),
            syncTextFromResult = true,
            persistMode = if (immediate) PersistMode.IMMEDIATE else PersistMode.DEBOUNCED,
        )
        persistOverrideJob?.cancel()
        persistOverrideJob = viewModelScope.launch {
            if (!immediate) delay(SLIDER_PERSIST_DEBOUNCE_MS)
            prefs.saveDeviceOverride(updated)
        }
    }

    fun flushOverridePersistence() {
        persistOverrideJob?.cancel()
        val snapshot = core.deviceOverride
        persistOverrideJob = viewModelScope.launch {
            prefs.saveDeviceOverride(snapshot)
        }
        flushCalibrationPersistence()
    }

    fun rescanHardware() {
        hasUserInteracted = true
        val app = getApplication<Application>()
        val analyzed = DeviceAnalyzer.analyze(app, core.deviceOverride)
        val liveHostDpi = hostScanDpi(analyzed)
        val liveHostSource = hostScanSource(analyzed)
        val nextOverride = if (!core.deviceOverride.enabled) {
            DeviceOverride(
                enabled = false,
                baseDpi = analyzed.defaultSmallestWidthDp.coerceIn(320, 600),
                refreshRateHz = analyzed.detectedRefreshRateHz.coerceIn(60, 144),
            )
        } else {
            core.deviceOverride
        }
        // Rescan syncs to the real live host DPI (default or user-modified in Developer Options)
        // and aligns Sensitivity, Fire Button, and Buffer Size (Off/64K/256K/1M/4M/8M).
        commitCore(
            nextCore = core.copy(
                mode = CalculationMode.FROM_DPI,
                dpi = liveHostDpi,
                dpiText = liveHostDpi.toString(),
                dpiOverrideSource = liveHostSource,
                activePresetId = null,
                lockedBufferBucket = null,
                appliedProfileOverride = null,
                preserveInputSensi = false,
                deviceOverride = nextOverride,
                deviceAnalysis = analyzed,
            ),
            syncTextFromResult = true,
            persistMode = PersistMode.IMMEDIATE,
        )
    }

    fun applyPreset(preset: CalibrationPreset) {
        hasUserInteracted = true
        val targetScale = core.scale
        val scaledSensi = CalibrationEngine.convertScale(
            preset.sensi200,
            SensiScale.SCALE_200,
            targetScale,
        )
        val scaledRedDot = CalibrationEngine.convertScale(
            preset.redDot200,
            SensiScale.SCALE_200,
            targetScale,
        )
        val presetDpi = preset.dpi.coerceIn(CalibrationEngine.MIN_DPI, CalibrationEngine.MAX_DPI)
        commitCore(
            nextCore = core.copy(
                mode = preset.mode,
                playstyle = preset.playstyle,
                sensi = scaledSensi,
                redDot = scaledRedDot,
                dpi = presetDpi,
                sensiText = scaledSensi.toString(),
                redDotText = scaledRedDot.toString(),
                dpiText = presetDpi.toString(),
                dpiOverrideSource = DpiOverrideSource.PRESET,
                activePresetId = preset.id,
                lockedBufferBucket = null,
                appliedProfileOverride = null,
                preserveInputSensi = true,
            ),
            syncTextFromResult = true,
            persistMode = PersistMode.IMMEDIATE,
        )
    }

    fun runHeadshotAnalysis() {
        if (_uiState.value.aiAnalysisState is AiAnalysisUiState.Loading) return
        val current = _uiState.value
        analysisJob?.cancel()
        analysisJob = viewModelScope.launch {
            _uiState.update { it.copy(aiAnalysisState = AiAnalysisUiState.Loading) }
            try {
                val recommendation = HeadshotAiAnalyzer.analyze(
                    device = current.deviceAnalysis,
                    playstyle = current.playstyle,
                    scale = current.scale,
                    currentGeneral = current.result.scopes.general,
                    currentRedDot = current.result.scopes.redDot,
                    currentDpi = current.result.effectiveDpi,
                )
                _uiState.update { it.copy(aiAnalysisState = AiAnalysisUiState.Success(recommendation)) }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI analysis timed out", e)
                _uiState.update {
                    it.copy(aiAnalysisState = AiAnalysisUiState.Error("Analysis timed out. Please retry."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI analysis failed", e)
                _uiState.update {
                    it.copy(
                        aiAnalysisState = AiAnalysisUiState.Error(
                            e.localizedMessage ?: "Unable to complete analysis.",
                        ),
                    )
                }
            }
        }
    }

    fun applyAiRecommendation(rec: AiHeadshotRecommendation) {
        hasUserInteracted = true
        val targetScale = core.scale
        val general = CalibrationEngine.convertScale(rec.general, rec.scale, targetScale)
        val redDot = CalibrationEngine.convertScale(rec.redDot, rec.scale, targetScale)
        val scope2x = CalibrationEngine.convertScale(rec.scope2x, rec.scale, targetScale)
        val scope4x = CalibrationEngine.convertScale(rec.scope4x, rec.scale, targetScale)
        val sniperScope = CalibrationEngine.convertScale(rec.sniperScope, rec.scale, targetScale)
        val freeLook = CalibrationEngine.convertScale(rec.freeLook, rec.scale, targetScale)
        val targetDpi = rec.recommendedDpi.coerceIn(CalibrationEngine.MIN_DPI, CalibrationEngine.MAX_DPI)
        val targetMode = CalculationMode.BOTH_TO_BUFFER

        val exactOverride = AppliedProfileOverride(
            scope2x = scope2x,
            scope4x = scope4x,
            sniperScope = sniperScope,
            freeLook = freeLook,
            fireButtonPercent = rec.fireButtonPercent,
            fireButtonDp = rec.fireButtonDp,
            bufferBucket = rec.bufferBucket,
            scale = targetScale,
        )

        val updatedPsMap = core.customDpiByPlaystyle.toMutableMap().apply {
            put(rec.playstyle, targetDpi)
        }
        val updatedModeMap = core.customDpiByMode.toMutableMap().apply {
            put(targetMode, targetDpi)
        }

        commitCore(
            nextCore = core.copy(
                mode = targetMode,
                playstyle = rec.playstyle,
                sensi = general,
                redDot = redDot,
                dpi = targetDpi,
                sensiText = general.toString(),
                redDotText = redDot.toString(),
                dpiText = targetDpi.toString(),
                customDpiByPlaystyle = updatedPsMap,
                customDpiByMode = updatedModeMap,
                dpiOverrideSource = DpiOverrideSource.AI_PROFILE,
                activePresetId = null,
                lockedBufferBucket = rec.bufferBucket,
                appliedProfileOverride = exactOverride,
                preserveInputSensi = true,
            ),
            syncTextFromResult = true,
            persistMode = PersistMode.IMMEDIATE,
        )
    }

    fun updateCrosshair(
        immediate: Boolean = true,
        transform: (CrosshairConfig) -> CrosshairConfig,
    ) {
        hasUserInteracted = true
        val updated = transform(_uiState.value.crosshair)
        _uiState.update { it.copy(crosshair = updated) }
        CrosshairOverlayService.updateConfig(getApplication(), updated)
        persistCrosshairJob?.cancel()
        persistCrosshairJob = viewModelScope.launch {
            if (!immediate) delay(SLIDER_PERSIST_DEBOUNCE_MS)
            prefs.saveCrosshair(updated)
        }
    }

    fun flushCrosshairPersistence() {
        persistCrosshairJob?.cancel()
        val snapshot = _uiState.value.crosshair
        persistCrosshairJob = viewModelScope.launch {
            prefs.saveCrosshair(snapshot)
        }
    }

    fun resetCrosshairCenter() {
        updateCrosshair(immediate = true) { it.copy(offsetXPx = 0, offsetYPx = 0) }
    }

    fun setFullscreenPreview(visible: Boolean) {
        _uiState.update { it.copy(isFullscreenPreviewVisible = visible) }
    }

    fun setAutoOverlayOnLaunch(enabled: Boolean) {
        hasUserInteracted = true
        _uiState.update { it.copy(autoOverlayOnLaunch = enabled) }
        viewModelScope.launch {
            prefs.saveAutoOverlay(enabled)
        }
    }

    fun toggleOverlay(): Boolean {
        val app = getApplication<Application>()
        if (CrosshairOverlayService.isRunning.value) {
            CrosshairOverlayService.stop(app)
            return true
        }
        val granted = checkOverlayPermission()
        _uiState.update { it.copy(hasOverlayPermission = granted) }
        if (!granted) return false
        return CrosshairOverlayService.start(app, _uiState.value.crosshair)
    }

    fun launchGame(packageName: String): Boolean {
        val app = getApplication<Application>()
        val state = _uiState.value
        if (state.autoOverlayOnLaunch && checkOverlayPermission() && !CrosshairOverlayService.isRunning.value) {
            CrosshairOverlayService.start(app, state.crosshair)
        }
        return GameLauncher.launchOrInstall(app, packageName)
    }

    fun buildCopyableProfileText(): String {
        val state = _uiState.value
        val r = state.result
        val dev = state.deviceAnalysis
        val bufferText = if (r.bufferBucket == LoggerBufferBucket.OFF) {
            r.bufferBucket.displayLabel
        } else {
            "${r.bufferBucket.displayLabel} (${r.bufferBucket.bytesLabel})"
        }
        val bufferTag = if (r.isBufferLocked) " [Locked]" else ""
        val hw = state.hardwareProfile
        val dpiLine = if (r.effectiveDpi == hw.originalDefaultDpi) {
            "DPI (Default): ${r.effectiveDpi}"
        } else {
            "DPI (${r.dpiSource.label}): ${r.effectiveDpi} (Default: ${hw.originalDefaultDpi})"
        }
        return buildString {
            appendLine("RZ Sensi v1.0.1 — ${r.playstyle.label} (${r.playstyle.shortTag})")
            appendLine("Device: ${dev.brandModel} • ${dev.resolutionLabel} @ ${dev.effectiveRefreshRateHz}Hz (${hw.tierLabel} ${hw.hardwareScore}/100)")
            appendLine("Panel: ${dev.screenInches}\" • ${dev.physicalPpi} PPI • ${dev.cpuCores} Cores • ${dev.totalRamGb}GB RAM")
            if (dev.isHostDpiModified) {
                val sign = if (dev.hostDpiDelta >= 0) "+" else ""
                appendLine("Default DPI: ${hw.originalDefaultDpi} dp • Host Modified: ${hw.hostCurrentDpi} dp ($sign${dev.hostDpiDelta})")
            } else {
                appendLine("Default DPI: ${hw.originalDefaultDpi} dp • Safe Max DPI: ${dev.safeMaxDpi}")
            }
            appendLine("Mode: ${r.mode.label} (${r.scale.label} scale)")
            appendLine("Optimal Logger Buffer: $bufferText$bufferTag")
            appendLine("Response Score: ${r.responseIndex}")
            appendLine(dpiLine)
            appendLine("General: ${r.scopes.general}")
            appendLine("Red Dot: ${r.scopes.redDot}")
            appendLine("2x Scope: ${r.scopes.scope2x}")
            appendLine("4x Scope: ${r.scopes.scope4x}")
            appendLine("AWM / Sniper Scope: ${r.scopes.sniperScope}")
            appendLine("Free Look: ${r.scopes.freeLook}")
            append("Fire Button Size: ${r.fireButton.formattedLabel}")
        }
    }

    private fun checkOverlayPermission(): Boolean {
        return Settings.canDrawOverlays(getApplication())
    }
}
