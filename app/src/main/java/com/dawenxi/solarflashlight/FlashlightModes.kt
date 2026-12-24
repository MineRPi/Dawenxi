package com.dawenxi.solarflashlight

import androidx.compose.ui.graphics.Color

internal const val DEFAULT_THRESHOLD_LUX = 10f
internal const val MIN_THRESHOLD_LUX = 1f
internal const val MAX_THRESHOLD_LUX = 200f

internal enum class FlashlightMode(
    val code: String,
    val title: String,
    val tagline: String,
    val accent: Color,
    val secondary: Color,
) {
    SOLAR(
        code = "01 · SOLAR",
        title = "光能",
        tagline = "有光才亮，没光绝对不亮",
        accent = Color(0xFFFFCA58),
        secondary = Color(0xFF4CC9F0),
    ),
    CRANK(
        code = "02 · CRANK",
        title = "手摇发电",
        tagline = "摇晃蓄电，停手即漏电",
        accent = Color(0xFF38BDF8),
        secondary = Color(0xFF818CF8),
    ),
    BROKEN(
        code = "03 · VINTAGE",
        title = "老手电",
        tagline = "接触不良，拍打手机拍亮",
        accent = Color(0xFFFB923C),
        secondary = Color(0xFFFDE047),
    ),
    MORSE(
        code = "04 · MORSE",
        title = "莫尔斯",
        tagline = "SOS 与自定义密文闪灯发报",
        accent = Color(0xFFFF5C77),
        secondary = Color(0xFFFF9E7D),
    ),
    STROBE(
        code = "05 · STROBE",
        title = "频闪灯",
        tagline = "1–15 Hz 夜跑警示与频闪",
        accent = Color(0xFFC084FC),
        secondary = Color(0xFF22D3EE),
    ),
    SCREAM(
        code = "06 · VOICE",
        title = "尖叫声控",
        tagline = "喊出声才亮，一停嘴即灭",
        accent = Color(0xFFF472B6),
        secondary = Color(0xFFFB923C),
    ),
    SCREEN(
        code = "07 · SOFT",
        title = "柔光灯",
        tagline = "满亮度氛围柔光补光灯",
        accent = Color(0xFF34D399),
        secondary = Color(0xFF60A5FA),
    ),
}

internal data class SoftLightPreset(val name: String, val color: Color)

internal val SOFT_LIGHT_PRESETS = listOf(
    SoftLightPreset("纯白", Color(0xFFFFFFFF)),
    SoftLightPreset("暖日", Color(0xFFFFE4B5)),
    SoftLightPreset("烛火", Color(0xFFFFB36B)),
    SoftLightPreset("樱粉", Color(0xFFFFB7D5)),
    SoftLightPreset("冰蓝", Color(0xFFB8ECFF)),
    SoftLightPreset("霓紫", Color(0xFFD8A6FF)),
)

internal fun shouldLightTorch(
    switchOn: Boolean,
    lux: Float?,
    threshold: Float,
    currentlyLit: Boolean,
): Boolean {
    if (!switchOn || lux == null || !lux.isFinite() || lux < 0f) return false
    val t = threshold.coerceAtLeast(0f)
    // Hysteresis prevents rapid blinking when sensor readings hover near the threshold.
    val hysteresis = if (t < 4f) 0f else (t * 0.12f).coerceIn(1f, 8f)
    val cutoff = if (currentlyLit) (t - hysteresis).coerceAtLeast(0f) else t
    return lux >= cutoff
}

internal fun stepCrankCharge(charge: Float, shakeIntensity: Float, dtSec: Float): Float {
    val drain = 0.14f * dtSec
    val gain = if (shakeIntensity > 3.2f) ((shakeIntensity - 3.2f) * 0.085f).coerceAtMost(0.38f) else 0f
    return (charge + gain - drain).coerceIn(0f, 1f)
}

internal fun shouldLightInCrank(charge: Float, tick: Int): Boolean = when {
    charge <= 0.02f -> false
    charge < 0.22f -> tick % 3 != 0
    else -> true
}

internal fun shouldLightInBrokenMode(health: Float, tick: Int): Boolean = when {
    health <= 0.02f -> false
    health < 0.35f -> (tick * 7 + (health * 100).toInt()) % 4 != 0
    health < 0.55f -> tick % 7 != 0
    else -> true
}

internal data class MorseStep(
    val on: Boolean,
    val durationMs: Long,
    val char: Char,
    val pattern: String,
)

private val MORSE_TABLE = mapOf(
    'A' to ".-", 'B' to "-...", 'C' to "-.-.", 'D' to "-..", 'E' to ".",
    'F' to "..-.", 'G' to "--.", 'H' to "....", 'I' to "..", 'J' to ".---",
    'K' to "-.-", 'L' to ".-..", 'M' to "--", 'N' to "-.", 'O' to "---",
    'P' to ".--.", 'Q' to "--.-", 'R' to ".-.", 'S' to "...", 'T' to "-",
    'U' to "..-", 'V' to "...-", 'W' to ".--", 'X' to "-..-", 'Y' to "-.--",
    'Z' to "--..",
    '0' to "-----", '1' to ".----", '2' to "..---", '3' to "...--", '4' to "....-",
    '5' to ".....", '6' to "-....", '7' to "--...", '8' to "---..", '9' to "----.",
)

internal fun encodeMorseTimeline(text: String, unitMs: Long = 160L): List<MorseStep> {
    val cleaned = text.uppercase().trim().ifEmpty { "SOS" }
    val steps = mutableListOf<MorseStep>()
    cleaned.forEachIndexed { index, ch ->
        if (ch == ' ') {
            if (steps.isNotEmpty()) {
                steps.add(MorseStep(on = false, durationMs = unitMs * 4, char = ' ', pattern = "/"))
            }
            return@forEachIndexed
        }
        val code = MORSE_TABLE[ch] ?: return@forEachIndexed
        val pretty = code.replace('.', '·').replace('-', '—')
        code.forEachIndexed { symIdx, sym ->
            val units = if (sym == '-') 3L else 1L
            steps.add(MorseStep(on = true, durationMs = unitMs * units, char = ch, pattern = pretty))
            if (symIdx < code.lastIndex) {
                steps.add(MorseStep(on = false, durationMs = unitMs, char = ch, pattern = pretty))
            }
        }
        if (index < cleaned.lastIndex && cleaned[index + 1] != ' ') {
            steps.add(MorseStep(on = false, durationMs = unitMs * 3, char = ch, pattern = pretty))
        }
    }
    if (steps.isNotEmpty()) {
        steps.add(MorseStep(on = false, durationMs = unitMs * 7, char = ' ', pattern = "…"))
    }
    return steps
}
