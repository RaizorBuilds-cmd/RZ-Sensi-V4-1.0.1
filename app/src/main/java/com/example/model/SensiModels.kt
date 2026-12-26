package com.example.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.RzEmber
import com.example.ui.theme.RzEmerald
import com.example.ui.theme.RzRed
import com.example.ui.theme.RzTextPrimary
import com.example.ui.theme.RzYellow

enum class CalculationMode(val label: String, val shortHint: String) {
    FROM_SENSITIVITY("Sensi → DPI", "Enter General & Red Dot to compute DPI & buffer"),
    FROM_DPI("DPI → Sensi", "Enter DPI to compute Sensitivity & buffer"),
    BOTH_TO_BUFFER("Both → Buffer", "Enter General, Red Dot & DPI for exact buffer"),
}

enum class SensiScale(val max: Int, val label: String) {
    SCALE_100(100, "0–100"),
    SCALE_200(200, "0–200"),
}

enum class Playstyle(
    val label: String,
    val shortTag: String,
    val description: String,
    val dpiBias: Int,
    val sensiMultiplier: Float,
    val redDotFactor: Float,
    val scope2xFactor: Float,
    val scope4xFactor: Float,
    val sniperFactor: Float,
    val freeLookFactor: Float,
    val baseFireButtonPct: Int,
) {
    ONE_TAP(
        label = "One-Tap",
        shortTag = "Headshot",
        description = "Fast vertical drag curve tuned for crisp desert-eagle & shotgun headshots.",
        dpiBias = 95,
        sensiMultiplier = 1.07f,
        redDotFactor = 0.94f,
        scope2xFactor = 0.84f,
        scope4xFactor = 0.72f,
        sniperFactor = 0.50f,
        freeLookFactor = 0.82f,
        baseFireButtonPct = 47,
    ),
    RUSHER(
        label = "Rusher",
        shortTag = "Close Range",
        description = "High agility for rapid 180° flicks, gloo-wall plays, and SMG pressure.",
        dpiBias = 65,
        sensiMultiplier = 1.04f,
        redDotFactor = 0.91f,
        scope2xFactor = 0.80f,
        scope4xFactor = 0.67f,
        sniperFactor = 0.46f,
        freeLookFactor = 0.88f,
        baseFireButtonPct = 56,
    ),
    BALANCED(
        label = "Balanced",
        shortTag = "All-Rounder",
        description = "Consistent ranked Battle Royale stability across close, mid, and long range.",
        dpiBias = 0,
        sensiMultiplier = 1.00f,
        redDotFactor = 0.90f,
        scope2xFactor = 0.81f,
        scope4xFactor = 0.69f,
        sniperFactor = 0.52f,
        freeLookFactor = 0.76f,
        baseFireButtonPct = 51,
    ),
    SNIPER(
        label = "Sniper",
        shortTag = "Long Range",
        description = "Controlled micro-tracking for steady 4x sprays and clean AWM flick shots.",
        dpiBias = -55,
        sensiMultiplier = 0.90f,
        redDotFactor = 0.84f,
        scope2xFactor = 0.75f,
        scope4xFactor = 0.62f,
        sniperFactor = 0.42f,
        freeLookFactor = 0.68f,
        baseFireButtonPct = 53,
    ),
}

enum class LoggerBufferBucket(
    val displayLabel: String,
    val bytesLabel: String,
    val index: Int,
    val explanation: String,
) {
    OFF(
        displayLabel = "Off",
        bytesLabel = "Off",
        index = 0,
        explanation = "Minimal logging overhead suited for very low sensitivity and stock/low DPI.",
    ),
    K64(
        displayLabel = "64K",
        bytesLabel = "64 KB",
        index = 1,
        explanation = "Ultra-lightweight buffer suited for low DPI or older low-RAM devices.",
    ),
    K256(
        displayLabel = "256K",
        bytesLabel = "256 KB",
        index = 2,
        explanation = "Balanced Android baseline for smooth standard touch response.",
    ),
    M1(
        displayLabel = "1M",
        bytesLabel = "1 MB",
        index = 3,
        explanation = "Optimal ranked BR profile preventing frame micro-stalls on fast drags.",
    ),
    M4(
        displayLabel = "4M",
        bytesLabel = "4 MB",
        index = 4,
        explanation = "High-throughput headroom ideal for aggressive headshot flicks & high DPI.",
    ),
    M8(
        displayLabel = "8M",
        bytesLabel = "8 MB",
        index = 5,
        explanation = "Maximum esports buffer for ultra-high DPI and 90–144Hz flagship screens.",
    ),
}

enum class StabilityRating(val label: String) {
    CONSERVATIVE("Conservative"),
    OPTIMAL("Optimal Match"),
    AGGRESSIVE("Fast / Snappy"),
    EXTREME("Ultra-High Load"),
}

data class DeviceOverride(
    val enabled: Boolean = false,
    val baseDpi: Int = 411,
    val refreshRateHz: Int = 60,
)

data class DeviceAnalysis(
    val brandModel: String = "Android Device",
    val androidVersion: String = "14",
    val widthPx: Int = 1080,
    val heightPx: Int = 2400,
    val densityDpi: Int = 440,
    val stableDensityDpi: Int = 420,
    val forcedDensityDpi: Int? = null,
    val density: Float = 2.75f,
    val physicalPpi: Int = 400,
    val screenInches: Float = 6.5f,
    val defaultSmallestWidthDp: Int = 411,
    val detectedSmallestWidthDp: Int = 411,
    val isHostDpiModified: Boolean = false,
    val detectedRefreshRateHz: Int = 60,
    val maxSupportedRefreshRateHz: Int = 60,
    val totalRamGb: Float = 6.0f,
    val availRamGb: Float = 3.0f,
    val isLowRamDevice: Boolean = false,
    val cpuCores: Int = 8,
    val socName: String = "Unknown",
    val animationScale: Float? = null,
    val windowAnimScale: Float? = null,
    val transitionAnimScale: Float? = null,
    val animatorDurationScale: Float? = null,
    val pointerSpeed: Int? = null,
    val longPressTimeoutMs: Int? = null,
    val fontScale: Float = 1.0f,
    val displaySizeRatio: Float? = null,
    val formFactor: String = "Standard",
    val effectiveBaseDpi: Int = 411,
    val effectiveRefreshRateHz: Int = 60,
    val safeMaxDpi: Int = 860,
    val isManualOverrideActive: Boolean = false,
    val scanTimestampMs: Long = 0L,
) {
    val resolutionLabel: String get() = "${widthPx}×${heightPx}"
    val hostDpiDelta: Int get() = detectedSmallestWidthDp - defaultSmallestWidthDp
}

enum class TweakStatus {
    NEEDS_TWEAK,
    OPTIMAL,
    INFO,
}

data class InternalSettingTweak(
    val id: String,
    val title: String,
    val currentValue: String,
    val targetValue: String,
    val reason: String,
    val status: TweakStatus,
)

data class HardwareCalibrationProfile(
    val hardwareScore: Int,
    val tierLabel: String,
    val originalDefaultDpi: Int,
    val hostCurrentDpi: Int,
    val isHostDpiModified: Boolean,
    val alignedGeneral: Int,
    val alignedRedDot: Int,
    val alignedFireButtonPercent: Int,
    val alignedFireButtonDp: Int,
    val alignedBufferBucket: LoggerBufferBucket,
    val tweaks: List<InternalSettingTweak>,
    val advisories: List<String>,
)

data class ScopeSensitivity(
    val general: Int,
    val redDot: Int,
    val scope2x: Int,
    val scope4x: Int,
    val sniperScope: Int,
    val freeLook: Int,
)

data class FireButtonRecommendation(
    val percent: Int,
    val sizeDp: Int,
) {
    val formattedLabel: String get() = "$percent% ($sizeDp dp)"
}

enum class DpiOverrideSource(val label: String) {
    DEFAULT_SCAN("Default DPI"),
    HOST_MODIFIED("Host Modified"),
    AUTO("Auto"),
    MODE("Mode Custom"),
    PLAYSTYLE("Playstyle Custom"),
    PRESET("Preset"),
    AI_PROFILE("Tuned Profile"),
}

data class AppliedProfileOverride(
    val scope2x: Int,
    val scope4x: Int,
    val sniperScope: Int,
    val freeLook: Int,
    val fireButtonPercent: Int,
    val fireButtonDp: Int,
    val bufferBucket: LoggerBufferBucket,
    val scale: SensiScale,
)

data class CalibrationResult(
    val mode: CalculationMode,
    val scale: SensiScale,
    val playstyle: Playstyle,
    val effectiveSensitivity: Int,
    val effectiveDpi: Int,
    val safeMaxDpi: Int,
    val isDpiCappedSafe: Boolean,
    val bufferBucket: LoggerBufferBucket,
    val isBufferLocked: Boolean = false,
    val dpiSource: DpiOverrideSource = DpiOverrideSource.AUTO,
    val responseIndex: Int,
    val normalizedLoad: Float, // 0f..1f for gauge meter
    val stability: StabilityRating,
    val tip: String,
    val scopes: ScopeSensitivity,
    val fireButton: FireButtonRecommendation,
)

data class CalibrationPreset(
    val id: String,
    val name: String,
    val tag: String,
    val sensi200: Int,
    val redDot200: Int,
    val dpi: Int,
    val mode: CalculationMode,
    val playstyle: Playstyle,
)

data class AiHeadshotRecommendation(
    val general: Int,
    val redDot: Int,
    val scope2x: Int,
    val scope4x: Int,
    val sniperScope: Int,
    val freeLook: Int,
    val recommendedDpi: Int,
    val bufferBucket: LoggerBufferBucket,
    val fireButtonPercent: Int,
    val fireButtonDp: Int,
    val summary: String,
    val dragTechnique: String,
    val scale: SensiScale,
    val playstyle: Playstyle,
)

sealed interface AiAnalysisUiState {
    data object Idle : AiAnalysisUiState
    data object Loading : AiAnalysisUiState
    data class Success(val recommendation: AiHeadshotRecommendation) : AiAnalysisUiState
    data class Error(val message: String) : AiAnalysisUiState
}

enum class CrosshairStyle(val label: String) {
    CLASSIC_PLUS("Plus"),
    DOT("Dot"),
    CROSS_DOT("Cross+Dot"),
    CIRCLE("Circle"),
    CHEVRON("Chevron"),
    DIAMOND("Diamond"),
}

enum class CrosshairColorOption(val label: String, val color: Color, val argb: Int) {
    CYAN("Cyan", Color(0xFF00E5FF), 0xFF00E5FF.toInt()),
    GREEN("Green", RzEmerald, 0xFF22C55E.toInt()),
    RED("Red", RzRed, 0xFFEF4444.toInt()),
    EMBER("Ember", RzEmber, 0xFFE54835.toInt()),
    YELLOW("Yellow", RzYellow, 0xFFFACC15.toInt()),
    WHITE("White", RzTextPrimary, 0xFFF2F5F9.toInt()),
}

data class CrosshairConfig(
    val style: CrosshairStyle = CrosshairStyle.CROSS_DOT,
    val colorOption: CrosshairColorOption = CrosshairColorOption.CYAN,
    val sizeDp: Float = 28f,
    val thicknessDp: Float = 2.2f,
    val gapDp: Float = 5f,
    val opacity: Float = 0.92f,
    val showOutline: Boolean = true,
    val rotate45: Boolean = false,
    val offsetXPx: Int = 0,
    val offsetYPx: Int = 0,
)

data class GameInfo(
    val id: String,
    val title: String,
    val subtitle: String,
    val packageName: String,
    val isInstalled: Boolean,
    val accentIsCyan: Boolean,
)

enum class AppTab {
    CALIBRATE,
    CROSSHAIR,
    LAUNCH,
}
