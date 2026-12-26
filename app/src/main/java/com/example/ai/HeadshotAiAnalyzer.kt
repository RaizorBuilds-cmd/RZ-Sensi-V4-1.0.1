package com.example.ai

import android.util.Log
import com.example.model.AiHeadshotRecommendation
import com.example.model.DeviceAnalysis
import com.example.model.LoggerBufferBucket
import com.example.model.Playstyle
import com.example.model.SensiScale
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "HeadshotAiAnalyzer"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

object HeadshotAiAnalyzer {

    private val headshotSchema = Schema.obj(
        properties = mapOf(
            "generalSensitivity" to Schema.integer(description = "General sensitivity within the requested scale"),
            "redDotSensitivity" to Schema.integer(description = "Red Dot sensitivity tuned for drag headshots"),
            "scope2xSensitivity" to Schema.integer(description = "2x scope sensitivity"),
            "scope4xSensitivity" to Schema.integer(description = "4x scope sensitivity"),
            "sniperScopeSensitivity" to Schema.integer(description = "AWM/Sniper scope sensitivity"),
            "freeLookSensitivity" to Schema.integer(description = "Free Look camera sensitivity"),
            "recommendedDpi" to Schema.integer(description = "Device-safe Android smallest width DPI between 320 and safeMaxDpi"),
            "loggerBufferSize" to Schema.enumeration(
                values = listOf("Off", "64K", "256K", "1M", "4M", "8M"),
                description = "Exact Android Developer Options logger buffer preset",
            ),
            "fireButtonPercent" to Schema.integer(description = "Recommended Free Fire fire button size percent between 40 and 65"),
            "summary" to Schema.string(description = "Concise technical rationale explaining why these numbers fit this device and playstyle"),
            "dragTechnique" to Schema.string(description = "One concrete, actionable vertical drag headshot tip tailored to the settings"),
        ),
    )

    private val systemPrompt = content {
        text(
            "You are a precision mobile esports calibration engineer specializing in Free Fire & Free Fire MAX. " +
                "Given exact Android display telemetry (resolution, smallest width DPI, refresh rate, RAM tier, animation scale, pointer speed) " +
                "and a chosen playstyle, compute device-safe, consistent, headshot-focused sensitivity, DPI, logger buffer size, and fire button size. " +
                "Never exceed the device's safeMaxDpi. Snap loggerBufferSize strictly to one of: Off, 64K, 256K, 1M, 4M, 8M. " +
                "Keep wording terse, technical, and grounded—no hype, no emojis, no guarantees of impossible 100% aim.",
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = headshotSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt,
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt,
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun analyze(
        device: DeviceAnalysis,
        playstyle: Playstyle,
        scale: SensiScale,
        currentGeneral: Int,
        currentRedDot: Int,
        currentDpi: Int,
    ): AiHeadshotRecommendation {
        val prompt = buildString {
            appendLine("Compute the optimal Free Fire / Free Fire MAX headshot calibration profile:")
            appendLine("- Device: ${device.brandModel} (Android ${device.androidVersion})")
            appendLine("- Resolution: ${device.resolutionLabel} | Density: ${device.densityDpi} dpi")
            appendLine("- Base Smallest Width: ${device.effectiveBaseDpi} dp | Safe Max DPI: ${device.safeMaxDpi}")
            appendLine("- Refresh Rate: ${device.effectiveRefreshRateHz} Hz | RAM: ${device.totalRamGb} GB")
            appendLine("- Animation Scale: ${device.animationScale ?: "unknown"} | Pointer Speed: ${device.pointerSpeed ?: "unknown"}")
            appendLine("- Selected Playstyle: ${playstyle.label} (${playstyle.shortTag})")
            appendLine("- Sensitivity Scale: 0 to ${scale.max}")
            appendLine("- Current Baseline: General=$currentGeneral, RedDot=$currentRedDot, DPI=$currentDpi")
            appendLine("Return optimal values strictly within scale 0..${scale.max} and DPI 320..${device.safeMaxDpi}.")
        }

        val jsonText = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("Analysis returned an empty response.")
        }

        val sanitized = jsonText.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val json = JSONObject(sanitized)
        val bufferRaw = json.optString("loggerBufferSize", "1M")
        val bucket = LoggerBufferBucket.entries.firstOrNull {
            it.displayLabel.equals(bufferRaw, ignoreCase = true)
        } ?: LoggerBufferBucket.M1

        val safeGenFallback = currentGeneral.coerceIn(10, scale.max)
        val safeRedDotFallback = currentRedDot.coerceIn(10, scale.max)
        val firePct = json.optInt("fireButtonPercent", playstyle.baseFireButtonPct).coerceIn(40, 65)
        val fireSizeDp = (device.effectiveBaseDpi * (firePct / 100f) * 0.27f).toInt().coerceIn(42, 76)

        return AiHeadshotRecommendation(
            general = json.optInt("generalSensitivity", safeGenFallback).coerceIn(10, scale.max),
            redDot = json.optInt("redDotSensitivity", safeRedDotFallback).coerceIn(10, scale.max),
            scope2x = json.optInt("scope2xSensitivity", (safeGenFallback * playstyle.scope2xFactor).toInt()).coerceIn(10, scale.max),
            scope4x = json.optInt("scope4xSensitivity", (safeGenFallback * playstyle.scope4xFactor).toInt()).coerceIn(10, scale.max),
            sniperScope = json.optInt("sniperScopeSensitivity", (safeGenFallback * playstyle.sniperFactor).toInt()).coerceIn(10, scale.max),
            freeLook = json.optInt("freeLookSensitivity", (safeGenFallback * playstyle.freeLookFactor).toInt()).coerceIn(10, scale.max),
            recommendedDpi = json.optInt("recommendedDpi", currentDpi).coerceIn(320, device.safeMaxDpi),
            bufferBucket = bucket,
            fireButtonPercent = firePct,
            fireButtonDp = fireSizeDp,
            summary = json.optString("summary", "Calibrated for ${playstyle.label} on ${device.effectiveRefreshRateHz}Hz.")
                .ifBlank { "Calibrated for ${playstyle.label} on ${device.effectiveRefreshRateHz}Hz." },
            dragTechnique = json.optString("dragTechnique", "Use a crisp upward thumb pull at chest height.")
                .ifBlank { "Use a crisp upward thumb pull at chest height." },
            scale = scale,
            playstyle = playstyle,
        )
    }
}
