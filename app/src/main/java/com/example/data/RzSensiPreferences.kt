package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.engine.CalibrationEngine
import com.example.model.AppliedProfileOverride
import com.example.model.CalculationMode
import com.example.model.CrosshairColorOption
import com.example.model.CrosshairConfig
import com.example.model.CrosshairStyle
import com.example.model.DeviceOverride
import com.example.model.DpiOverrideSource
import com.example.model.LoggerBufferBucket
import com.example.model.Playstyle
import com.example.model.SensiScale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.rzSensiDataStore: DataStore<Preferences> by preferencesDataStore(name = "rz_sensi_prefs")

data class StoredSettings(
    val hasPersistedCalibration: Boolean = false,
    val mode: CalculationMode = CalculationMode.FROM_SENSITIVITY,
    val scale: SensiScale = SensiScale.SCALE_200,
    val playstyle: Playstyle = Playstyle.ONE_TAP,
    val sensitivity: Int = CalibrationEngine.DEFAULT_SENSI_200,
    val redDotSensitivity: Int = CalibrationEngine.DEFAULT_RED_DOT_200,
    val dpi: Int = CalibrationEngine.DEFAULT_DPI,
    val customDpiByPlaystyle: Map<Playstyle, Int> = emptyMap(),
    val customDpiByMode: Map<CalculationMode, Int> = emptyMap(),
    val dpiOverrideSource: DpiOverrideSource = DpiOverrideSource.DEFAULT_SCAN,
    val activePresetId: String? = null,
    val lockedBufferBucket: LoggerBufferBucket? = null,
    val appliedProfileOverride: AppliedProfileOverride? = null,
    val deviceOverride: DeviceOverride = DeviceOverride(),
    val autoOverlayOnLaunch: Boolean = true,
    val crosshair: CrosshairConfig = CrosshairConfig(),
)

class RzSensiPreferences(private val context: Context) {

    private object Keys {
        val MODE = stringPreferencesKey("calc_mode")
        val SCALE = stringPreferencesKey("sensi_scale")
        val PLAYSTYLE = stringPreferencesKey("playstyle")
        val SENSITIVITY = intPreferencesKey("sensitivity")
        val RED_DOT_SENSITIVITY = intPreferencesKey("red_dot_sensitivity")
        val DPI = intPreferencesKey("dpi")
        val DPI_OVERRIDE_SOURCE = stringPreferencesKey("dpi_override_source")
        val ACTIVE_PRESET_ID = stringPreferencesKey("active_preset_id")
        val LOCKED_BUFFER_LABEL = stringPreferencesKey("locked_buffer_label")
        val OVERRIDE_ENABLED = booleanPreferencesKey("device_override_enabled")
        val OVERRIDE_BASE_DPI = intPreferencesKey("device_override_base_dpi")
        val OVERRIDE_REFRESH_HZ = intPreferencesKey("device_override_refresh_hz")
        val AUTO_OVERLAY = booleanPreferencesKey("auto_overlay_on_launch")

        val HAS_APPLIED_AI_OVERRIDE = booleanPreferencesKey("has_applied_ai_override")
        val SAVED_SCOPE_2X = intPreferencesKey("saved_scope_2x")
        val SAVED_SCOPE_4X = intPreferencesKey("saved_scope_4x")
        val SAVED_SCOPE_SNIPER = intPreferencesKey("saved_scope_sniper")
        val SAVED_FREE_LOOK = intPreferencesKey("saved_free_look")
        val SAVED_FIRE_BTN_PCT = intPreferencesKey("saved_fire_btn_pct")
        val SAVED_FIRE_BTN_DP = intPreferencesKey("saved_fire_btn_dp")
        val SAVED_BUFFER_LABEL = stringPreferencesKey("saved_buffer_label")
        val SAVED_OVERRIDE_SCALE = stringPreferencesKey("saved_override_scale")

        fun playstyleDpiKey(playstyle: Playstyle) = intPreferencesKey("custom_dpi_ps_${playstyle.name}")
        fun modeDpiKey(mode: CalculationMode) = intPreferencesKey("custom_dpi_mode_${mode.name}")

        val CROSSHAIR_STYLE = stringPreferencesKey("ch_style")
        val CROSSHAIR_COLOR = stringPreferencesKey("ch_color")
        val CROSSHAIR_SIZE = floatPreferencesKey("ch_size")
        val CROSSHAIR_THICKNESS = floatPreferencesKey("ch_thickness")
        val CROSSHAIR_GAP = floatPreferencesKey("ch_gap")
        val CROSSHAIR_OPACITY = floatPreferencesKey("ch_opacity")
        val CROSSHAIR_OUTLINE = booleanPreferencesKey("ch_outline")
        val CROSSHAIR_ROTATE = booleanPreferencesKey("ch_rotate45")
        val CROSSHAIR_OFFSET_X = intPreferencesKey("ch_offset_x")
        val CROSSHAIR_OFFSET_Y = intPreferencesKey("ch_offset_y")
    }

    val settingsFlow: Flow<StoredSettings> = context.rzSensiDataStore.data.map { prefs ->
        val mode = prefs[Keys.MODE]?.let { runCatching { CalculationMode.valueOf(it) }.getOrNull() }
            ?: CalculationMode.FROM_SENSITIVITY
        val scale = prefs[Keys.SCALE]?.let { runCatching { SensiScale.valueOf(it) }.getOrNull() }
            ?: SensiScale.SCALE_200
        val playstyle = prefs[Keys.PLAYSTYLE]?.let { runCatching { Playstyle.valueOf(it) }.getOrNull() }
            ?: Playstyle.ONE_TAP
        val hasPersistedCalibration = prefs[Keys.DPI] != null
        val dpiOverrideSource = prefs[Keys.DPI_OVERRIDE_SOURCE]?.let {
            runCatching { DpiOverrideSource.valueOf(it) }.getOrNull()
        } ?: DpiOverrideSource.DEFAULT_SCAN
        val lockedBuffer = prefs[Keys.LOCKED_BUFFER_LABEL]?.let { label ->
            LoggerBufferBucket.entries.firstOrNull {
                it.displayLabel.equals(label, ignoreCase = true) || it.name.equals(label, ignoreCase = true)
            }
        }
        val activePresetId = prefs[Keys.ACTIVE_PRESET_ID]?.takeIf { it.isNotBlank() }

        val appliedOverride = if (prefs[Keys.HAS_APPLIED_AI_OVERRIDE] == true) {
            val ovScale = prefs[Keys.SAVED_OVERRIDE_SCALE]?.let {
                runCatching { SensiScale.valueOf(it) }.getOrNull()
            } ?: scale
            val ovBuffer = prefs[Keys.SAVED_BUFFER_LABEL]?.let { label ->
                LoggerBufferBucket.entries.firstOrNull {
                    it.displayLabel.equals(label, ignoreCase = true) || it.name.equals(label, ignoreCase = true)
                }
            } ?: LoggerBufferBucket.M1
            val s2 = prefs[Keys.SAVED_SCOPE_2X]
            val s4 = prefs[Keys.SAVED_SCOPE_4X]
            val sn = prefs[Keys.SAVED_SCOPE_SNIPER]
            val fl = prefs[Keys.SAVED_FREE_LOOK]
            val fbPct = prefs[Keys.SAVED_FIRE_BTN_PCT]
            val fbDp = prefs[Keys.SAVED_FIRE_BTN_DP]
            if (s2 != null && s4 != null && sn != null && fl != null && fbPct != null && fbDp != null) {
                AppliedProfileOverride(
                    scope2x = s2,
                    scope4x = s4,
                    sniperScope = sn,
                    freeLook = fl,
                    fireButtonPercent = fbPct,
                    fireButtonDp = fbDp,
                    bufferBucket = ovBuffer,
                    scale = ovScale,
                )
            } else {
                null
            }
        } else {
            null
        }

        val style = prefs[Keys.CROSSHAIR_STYLE]?.let {
            runCatching { CrosshairStyle.valueOf(it) }.getOrNull()
        } ?: CrosshairStyle.CROSS_DOT
        val color = prefs[Keys.CROSSHAIR_COLOR]?.let {
            runCatching { CrosshairColorOption.valueOf(it) }.getOrNull()
        } ?: CrosshairColorOption.CYAN

        val psDpis = buildMap {
            Playstyle.entries.forEach { ps ->
                prefs[Keys.playstyleDpiKey(ps)]?.let { put(ps, it) }
            }
        }
        val modeDpis = buildMap {
            CalculationMode.entries.forEach { m ->
                prefs[Keys.modeDpiKey(m)]?.let { put(m, it) }
            }
        }

        StoredSettings(
            hasPersistedCalibration = hasPersistedCalibration,
            mode = mode,
            scale = scale,
            playstyle = playstyle,
            sensitivity = prefs[Keys.SENSITIVITY] ?: CalibrationEngine.DEFAULT_SENSI_200,
            redDotSensitivity = prefs[Keys.RED_DOT_SENSITIVITY] ?: CalibrationEngine.DEFAULT_RED_DOT_200,
            dpi = prefs[Keys.DPI] ?: CalibrationEngine.DEFAULT_DPI,
            customDpiByPlaystyle = psDpis,
            customDpiByMode = modeDpis,
            dpiOverrideSource = dpiOverrideSource,
            activePresetId = activePresetId,
            lockedBufferBucket = lockedBuffer,
            appliedProfileOverride = appliedOverride,
            deviceOverride = DeviceOverride(
                enabled = prefs[Keys.OVERRIDE_ENABLED] ?: false,
                baseDpi = prefs[Keys.OVERRIDE_BASE_DPI] ?: 411,
                refreshRateHz = prefs[Keys.OVERRIDE_REFRESH_HZ] ?: 60,
            ),
            autoOverlayOnLaunch = prefs[Keys.AUTO_OVERLAY] ?: true,
            crosshair = CrosshairConfig(
                style = style,
                colorOption = color,
                sizeDp = prefs[Keys.CROSSHAIR_SIZE] ?: 28f,
                thicknessDp = prefs[Keys.CROSSHAIR_THICKNESS] ?: 2.2f,
                gapDp = prefs[Keys.CROSSHAIR_GAP] ?: 5f,
                opacity = prefs[Keys.CROSSHAIR_OPACITY] ?: 0.92f,
                showOutline = prefs[Keys.CROSSHAIR_OUTLINE] ?: true,
                rotate45 = prefs[Keys.CROSSHAIR_ROTATE] ?: false,
                offsetXPx = prefs[Keys.CROSSHAIR_OFFSET_X] ?: 0,
                offsetYPx = prefs[Keys.CROSSHAIR_OFFSET_Y] ?: 0,
            ),
        )
    }

    suspend fun saveFullCalibration(
        mode: CalculationMode,
        scale: SensiScale,
        playstyle: Playstyle,
        sensitivity: Int,
        redDotSensitivity: Int,
        dpi: Int,
        dpiOverrideSource: DpiOverrideSource,
        activePresetId: String?,
        lockedBufferBucket: LoggerBufferBucket?,
        appliedProfileOverride: AppliedProfileOverride?,
        customDpiByPlaystyle: Map<Playstyle, Int>,
        customDpiByMode: Map<CalculationMode, Int>,
        scope2x: Int,
        scope4x: Int,
        sniperScope: Int,
        freeLook: Int,
        fireButtonPercent: Int,
        fireButtonDp: Int,
        bufferLabel: String,
    ) {
        context.rzSensiDataStore.edit { prefs ->
            prefs[Keys.MODE] = mode.name
            prefs[Keys.SCALE] = scale.name
            prefs[Keys.PLAYSTYLE] = playstyle.name
            prefs[Keys.SENSITIVITY] = sensitivity
            prefs[Keys.RED_DOT_SENSITIVITY] = redDotSensitivity
            prefs[Keys.DPI] = dpi
            prefs[Keys.DPI_OVERRIDE_SOURCE] = dpiOverrideSource.name

            if (activePresetId == null) prefs.remove(Keys.ACTIVE_PRESET_ID)
            else prefs[Keys.ACTIVE_PRESET_ID] = activePresetId

            if (lockedBufferBucket == null) prefs.remove(Keys.LOCKED_BUFFER_LABEL)
            else prefs[Keys.LOCKED_BUFFER_LABEL] = lockedBufferBucket.displayLabel

            prefs[Keys.SAVED_SCOPE_2X] = appliedProfileOverride?.scope2x ?: scope2x
            prefs[Keys.SAVED_SCOPE_4X] = appliedProfileOverride?.scope4x ?: scope4x
            prefs[Keys.SAVED_SCOPE_SNIPER] = appliedProfileOverride?.sniperScope ?: sniperScope
            prefs[Keys.SAVED_FREE_LOOK] = appliedProfileOverride?.freeLook ?: freeLook
            prefs[Keys.SAVED_FIRE_BTN_PCT] = appliedProfileOverride?.fireButtonPercent ?: fireButtonPercent
            prefs[Keys.SAVED_FIRE_BTN_DP] = appliedProfileOverride?.fireButtonDp ?: fireButtonDp
            prefs[Keys.SAVED_BUFFER_LABEL] = appliedProfileOverride?.bufferBucket?.displayLabel ?: bufferLabel

            if (appliedProfileOverride == null) {
                prefs[Keys.HAS_APPLIED_AI_OVERRIDE] = false
                prefs.remove(Keys.SAVED_OVERRIDE_SCALE)
            } else {
                prefs[Keys.HAS_APPLIED_AI_OVERRIDE] = true
                prefs[Keys.SAVED_OVERRIDE_SCALE] = appliedProfileOverride.scale.name
            }

            Playstyle.entries.forEach { ps ->
                val key = Keys.playstyleDpiKey(ps)
                val value = customDpiByPlaystyle[ps]
                if (value == null) prefs.remove(key) else prefs[key] = value
            }
            CalculationMode.entries.forEach { m ->
                val key = Keys.modeDpiKey(m)
                val value = customDpiByMode[m]
                if (value == null) prefs.remove(key) else prefs[key] = value
            }
        }
    }

    suspend fun saveDeviceOverride(override: DeviceOverride) {
        context.rzSensiDataStore.edit { prefs ->
            prefs[Keys.OVERRIDE_ENABLED] = override.enabled
            prefs[Keys.OVERRIDE_BASE_DPI] = override.baseDpi
            prefs[Keys.OVERRIDE_REFRESH_HZ] = override.refreshRateHz
        }
    }

    suspend fun saveCrosshair(config: CrosshairConfig) {
        context.rzSensiDataStore.edit { prefs ->
            prefs[Keys.CROSSHAIR_STYLE] = config.style.name
            prefs[Keys.CROSSHAIR_COLOR] = config.colorOption.name
            prefs[Keys.CROSSHAIR_SIZE] = config.sizeDp
            prefs[Keys.CROSSHAIR_THICKNESS] = config.thicknessDp
            prefs[Keys.CROSSHAIR_GAP] = config.gapDp
            prefs[Keys.CROSSHAIR_OPACITY] = config.opacity
            prefs[Keys.CROSSHAIR_OUTLINE] = config.showOutline
            prefs[Keys.CROSSHAIR_ROTATE] = config.rotate45
            prefs[Keys.CROSSHAIR_OFFSET_X] = config.offsetXPx
            prefs[Keys.CROSSHAIR_OFFSET_Y] = config.offsetYPx
        }
    }

    suspend fun saveAutoOverlay(enabled: Boolean) {
        context.rzSensiDataStore.edit { prefs ->
            prefs[Keys.AUTO_OVERLAY] = enabled
        }
    }
}
