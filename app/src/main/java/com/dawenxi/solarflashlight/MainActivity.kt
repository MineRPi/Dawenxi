package com.dawenxi.solarflashlight

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.provider.Settings
import android.view.Window
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

private data class FrostPalette(
    val isDark: Boolean,
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val card: Color,
    val circle: Color,
    val badge: Color,
    val borderTop: Color,
    val borderBottom: Color,
    val fieldBorder: Color,
    val accentPill: Color,
    val accentPillText: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val hexFill: Color,
    val hexStroke: Color,
    val trackBg: Color,
    val ringTrack: Color,
    val specular: Color,
    val noticeBg: Color,
    val noticeBorder: Color,
    val noticeText: Color,
    val sheetBg: Color,
) {
    val borderBrush: Brush
        get() = Brush.verticalGradient(listOf(borderTop, borderBottom))
}

private val DarkFrostPalette = FrostPalette(
    isDark = true,
    bgTop = Color(0xFF19242E),
    bgMid = Color(0xFF131C24),
    bgBottom = Color(0xFF0D141A),
    card = Color(0xFF1D2833).copy(alpha = 0.84f),
    circle = Color(0xFF212E3A).copy(alpha = 0.88f),
    badge = Color(0xFF283746),
    borderTop = Color.White.copy(alpha = 0.17f),
    borderBottom = Color.White.copy(alpha = 0.04f),
    fieldBorder = Color.White.copy(alpha = 0.18f),
    accentPill = Color(0xFF96BCD6),
    accentPillText = Color(0xFF0E1A24),
    textPrimary = Color(0xFFEEF3F8),
    textSecondary = Color(0xFF93A5B8),
    hexFill = Color.White.copy(alpha = 0.025f),
    hexStroke = Color.White.copy(alpha = 0.07f),
    trackBg = Color.White.copy(alpha = 0.12f),
    ringTrack = Color.White.copy(alpha = 0.09f),
    specular = Color.White.copy(alpha = 0.24f),
    noticeBg = Color(0xFF282217).copy(alpha = 0.88f),
    noticeBorder = Color(0xFFF6C667).copy(alpha = 0.35f),
    noticeText = Color(0xFFFCE3A6),
    sheetBg = Color(0xFF131C24),
)

private val LightFrostPalette = FrostPalette(
    isDark = false,
    bgTop = Color(0xFFE7EFF6),
    bgMid = Color(0xFFF2F6FA),
    bgBottom = Color(0xFFE5EDF5),
    card = Color.White.copy(alpha = 0.80f),
    circle = Color.White.copy(alpha = 0.86f),
    badge = Color(0xFFE1ECF5),
    borderTop = Color.White.copy(alpha = 0.95f),
    borderBottom = Color(0xFF8AA4BC).copy(alpha = 0.28f),
    fieldBorder = Color(0xFF567088).copy(alpha = 0.34f),
    accentPill = Color(0xFF2B6B99),
    accentPillText = Color.White,
    textPrimary = Color(0xFF13202C),
    textSecondary = Color(0xFF4F6478),
    hexFill = Color(0xFF2B4B66).copy(alpha = 0.03f),
    hexStroke = Color(0xFF2B4B66).copy(alpha = 0.09f),
    trackBg = Color(0xFF1E3244).copy(alpha = 0.13f),
    ringTrack = Color(0xFF1E3244).copy(alpha = 0.11f),
    specular = Color.White.copy(alpha = 0.85f),
    noticeBg = Color(0xFFFFF6DF).copy(alpha = 0.94f),
    noticeBorder = Color(0xFFD1941E).copy(alpha = 0.45f),
    noticeText = Color(0xFF6B4700),
    sheetBg = Color(0xFFF3F6FA),
)

private val LocalFrostPalette = staticCompositionLocalOf { DarkFrostPalette }

private fun modeAccentForTheme(mode: FlashlightMode, isDark: Boolean): Color =
    if (isDark) {
        mode.accent
    } else {
        when (mode) {
            FlashlightMode.SOLAR -> Color(0xFFC27B0E)
            FlashlightMode.CRANK -> Color(0xFF196FB0)
            FlashlightMode.BROKEN -> Color(0xFFC45B18)
            FlashlightMode.MORSE -> Color(0xFFC43452)
            FlashlightMode.STROBE -> Color(0xFF6E47C2)
            FlashlightMode.SCREAM -> Color(0xFFB83071)
            FlashlightMode.SCREEN -> Color(0xFF15825E)
        }
    }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val isDark = isSystemInDarkTheme()
            val palette = if (isDark) DarkFrostPalette else LightFrostPalette

            DisposableEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    },
                )
                onDispose {}
            }

            CompositionLocalProvider(LocalFrostPalette provides palette) {
                MaterialTheme(
                    colorScheme = if (isDark) {
                        darkColorScheme(
                            primary = palette.accentPill,
                            background = palette.bgBottom,
                            surface = palette.sheetBg,
                            onBackground = palette.textPrimary,
                            onSurface = palette.textPrimary,
                        )
                    } else {
                        lightColorScheme(
                            primary = palette.accentPill,
                            background = palette.bgBottom,
                            surface = palette.sheetBg,
                            onBackground = palette.textPrimary,
                            onSurface = palette.textPrimary,
                        )
                    }
                ) {
                    DawenxiFlashlightApp(lifecycle = lifecycle, window = window)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DawenxiFlashlightApp(lifecycle: Lifecycle, window: Window) {
    val palette = LocalFrostPalette.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val torch = remember(context) { TorchHardware(context) }
    val sensorManager = remember(context) { context.getSystemService(SensorManager::class.java) }
    val lightSensor = remember(sensorManager) { sensorManager?.getDefaultSensor(Sensor.TYPE_LIGHT) }
    val accelSensor = remember(sensorManager) { sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) }
    val reduceMotion = remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    val modeListState = rememberLazyListState()

    var mode by rememberSaveable { mutableStateOf(FlashlightMode.SOLAR) }
    var switchOn by rememberSaveable { mutableStateOf(false) }
    var isForeground by remember { mutableStateOf(false) }
    var isLit by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showModeSheet by remember { mutableStateOf(false) }

    var currentLux by remember { mutableStateOf<Float?>(null) }
    var thresholdLux by rememberSaveable { mutableFloatStateOf(DEFAULT_THRESHOLD_LUX) }
    var strengthLevel by rememberSaveable { mutableIntStateOf(torch.maxStrengthLevel) }
    var crankCharge by remember { mutableFloatStateOf(0f) }
    var brokenHealth by remember { mutableFloatStateOf(1f) }
    var slapCount by remember { mutableIntStateOf(0) }
    var morseText by rememberSaveable { mutableStateOf("SOS") }
    var morseStep by remember { mutableStateOf<MorseStep?>(null) }
    var strobeHz by rememberSaveable { mutableFloatStateOf(6f) }
    var audioLevel by remember { mutableFloatStateOf(0f) }
    var screamThreshold by rememberSaveable { mutableFloatStateOf(0.42f) }
    var hasAudioPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var softIndex by rememberSaveable { mutableIntStateOf(0) }
    var softFullscreen by remember { mutableStateOf(false) }

    val audioPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasAudioPerm = granted
        switchOn = granted
        errorMessage = if (granted) null else "需要麦克风权限才能使用「尖叫声控」"
    }

    fun selectMode(target: FlashlightMode) {
        if (mode != target) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            torch.forceOff()
            isLit = false
            switchOn = false
            errorMessage = null
            softFullscreen = false
            brokenHealth = 1f
            mode = target
        }
    }

    fun applyTorch(wantLit: Boolean) {
        if (!isForeground) return
        if (!torch.hasFlashlight) {
            isLit = wantLit
            return
        }
        val err = torch.setEnabled(wantLit, strengthLevel)
        errorMessage = err
        isLit = err == null && wantLit
    }

    // Keep screen awake while active; boost brightness only in screen soft-light mode.
    val screenLampActive = isForeground && mode == FlashlightMode.SCREEN && switchOn
    DisposableEffect(window, isLit, screenLampActive) {
        if (isLit || screenLampActive) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        window.attributes = window.attributes.apply {
            screenBrightness = if (screenLampActive) 1f else WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        }
        onDispose {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            window.attributes = window.attributes.apply {
                screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            }
        }
    }

    // Bind lifecycle and only register sensors required by the active mode.
    DisposableEffect(lifecycle, mode, torch, sensorManager, lightSensor, accelSensor) {
        var unregisterTorch: (() -> Unit)? = null
        var lastSlapMs = 0L

        val lightListener = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                e.values.firstOrNull()?.takeIf { it.isFinite() && it >= 0f }?.let { currentLux = it }
            }
            override fun onAccuracyChanged(s: Sensor?, a: Int) = Unit
        }
        val accelListener = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                val mag = abs(sqrt(e.values[0] * e.values[0] + e.values[1] * e.values[1] + e.values[2] * e.values[2]) - SensorManager.GRAVITY_EARTH)
                if (mode == FlashlightMode.CRANK && mag > 3.2f) {
                    crankCharge = stepCrankCharge(crankCharge, mag, 0f)
                } else if (mode == FlashlightMode.BROKEN && switchOn && mag > 11.5f) {
                    val now = System.currentTimeMillis()
                    if (now - lastSlapMs > 350L) {
                        lastSlapMs = now
                        brokenHealth = 1f
                        slapCount++
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                }
            }
            override fun onAccuracyChanged(s: Sensor?, a: Int) = Unit
        }

        fun stopAll() {
            isForeground = false
            sensorManager?.unregisterListener(lightListener)
            sensorManager?.unregisterListener(accelListener)
            unregisterTorch?.invoke()
            unregisterTorch = null
            torch.forceOff()
            isLit = false
            softFullscreen = false
        }

        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START) {
                isForeground = true
                if (mode == FlashlightMode.SOLAR && lightSensor != null) {
                    sensorManager?.registerListener(lightListener, lightSensor, SensorManager.SENSOR_DELAY_UI)
                }
                if ((mode == FlashlightMode.CRANK || mode == FlashlightMode.BROKEN) && accelSensor != null) {
                    sensorManager?.registerListener(accelListener, accelSensor, SensorManager.SENSOR_DELAY_GAME)
                }
                unregisterTorch = torch.registerCallback(
                    onModeChanged = { enabled ->
                        if (mode == FlashlightMode.SOLAR || mode == FlashlightMode.SCREAM) isLit = enabled
                        errorMessage = null
                    },
                    onUnavailable = {
                        isLit = false
                        errorMessage = "闪光灯正被相机或其他应用占用"
                    },
                )
            } else if (event == Lifecycle.Event.ON_STOP) {
                stopAll()
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            stopAll()
        }
    }

    // Reactive modes
    LaunchedEffect(isForeground, mode, switchOn, currentLux, thresholdLux, audioLevel, screamThreshold, hasAudioPerm, strengthLevel) {
        if (!isForeground) return@LaunchedEffect
        when (mode) {
            FlashlightMode.SOLAR -> applyTorch(shouldLightTorch(switchOn, currentLux, thresholdLux, isLit))
            FlashlightMode.SCREAM -> applyTorch(switchOn && hasAudioPerm && audioLevel >= screamThreshold)
            FlashlightMode.SCREEN -> {
                torch.forceOff()
                isLit = switchOn
            }
            else -> Unit
        }
    }

    // Audio sampling for Scream mode
    LaunchedEffect(isForeground, mode, switchOn, hasAudioPerm) {
        if (!isForeground || mode != FlashlightMode.SCREAM || !switchOn || !hasAudioPerm) {
            audioLevel = 0f
            return@LaunchedEffect
        }
        collectAudioLevel(
            onLevel = { audioLevel = it },
            onError = { msg -> errorMessage = msg; switchOn = false },
        )
    }

    // Time-driven modes
    LaunchedEffect(isForeground, mode, switchOn, morseText, strobeHz, strengthLevel) {
        if (!isForeground) return@LaunchedEffect
        when (mode) {
            FlashlightMode.CRANK -> {
                var tick = 0
                while (true) {
                    crankCharge = stepCrankCharge(crankCharge, 0f, 0.08f)
                    applyTorch(switchOn && shouldLightInCrank(crankCharge, tick++))
                    delay(80L)
                }
            }
            FlashlightMode.BROKEN -> {
                if (!switchOn) { applyTorch(false); return@LaunchedEffect }
                var tick = 0
                while (true) {
                    brokenHealth = (brokenHealth - (0.018f + Random.nextFloat() * 0.025f)).coerceAtLeast(0f)
                    applyTorch(shouldLightInBrokenMode(brokenHealth, tick++))
                    delay(110L)
                }
            }
            FlashlightMode.MORSE -> {
                if (!switchOn) { morseStep = null; applyTorch(false); return@LaunchedEffect }
                val timeline = encodeMorseTimeline(morseText)
                if (timeline.isEmpty()) { applyTorch(false); return@LaunchedEffect }
                var i = 0
                while (true) {
                    val step = timeline[i++ % timeline.size]
                    morseStep = step
                    applyTorch(step.on)
                    delay(step.durationMs)
                }
            }
            FlashlightMode.STROBE -> {
                if (!switchOn) { applyTorch(false); return@LaunchedEffect }
                val halfMs = (500f / strobeHz.coerceIn(1f, 15f)).toLong().coerceAtLeast(33L)
                var on = true
                while (true) {
                    applyTorch(on)
                    on = !on
                    delay(halfMs)
                }
            }
            else -> Unit
        }
    }

    LaunchedEffect(mode) { modeListState.animateScrollToItem(mode.ordinal) }

    val accent by animateColorAsState(modeAccentForTheme(mode, palette.isDark), tween(380), label = "accent")
    val lit = if (mode == FlashlightMode.SCREEN) switchOn else isLit
    val softColor = SOFT_LIGHT_PRESETS[softIndex].color
    val lensGlow = if (mode == FlashlightMode.SCREEN) softColor else accent

    val dialProgress = when (mode) {
        FlashlightMode.SOLAR -> currentLux?.let { (it / thresholdLux).coerceIn(0f, 1f) } ?: 0f
        FlashlightMode.CRANK -> crankCharge
        FlashlightMode.BROKEN -> brokenHealth
        FlashlightMode.MORSE -> if (morseStep?.on == true) 1f else if (switchOn) 0.25f else 0f
        FlashlightMode.STROBE -> if (switchOn) (strobeHz / 15f).coerceIn(0.08f, 1f) else 0f
        FlashlightMode.SCREAM -> audioLevel
        FlashlightMode.SCREEN -> if (switchOn) 1f else 0f
    }
    val readout = when (mode) {
        FlashlightMode.SOLAR -> currentLux?.let { "${formatLux(it)} lux" } ?: "-- lux"
        FlashlightMode.CRANK -> "${(crankCharge * 100).roundToInt()}%"
        FlashlightMode.BROKEN -> "${(brokenHealth * 100).roundToInt()}%"
        FlashlightMode.MORSE -> morseStep?.let { "${it.char}  ${it.pattern}" } ?: "待发报"
        FlashlightMode.STROBE -> "${strobeHz.roundToInt()} Hz"
        FlashlightMode.SCREAM -> "${(audioLevel * 100).roundToInt()}%"
        FlashlightMode.SCREEN -> "${SOFT_LIGHT_PRESETS[softIndex].name}柔光"
    }
    val notice = errorMessage ?: when {
        mode != FlashlightMode.SCREEN && !torch.hasFlashlight -> "未检测到物理闪光灯，仅展示界面光效"
        mode == FlashlightMode.SOLAR && lightSensor == null -> "无光线传感器，无法感应环境光照"
        (mode == FlashlightMode.CRANK || mode == FlashlightMode.BROKEN) && accelSensor == null -> "无加速度传感器"
        mode == FlashlightMode.STROBE -> "光敏提示：请勿直视高频闪光灯"
        else -> null
    }

    Box(Modifier.fillMaxSize()) {
        HoneycombGlassBackdrop(glowColor = accent, lit = lit, reduceMotion = reduceMotion)

        Scaffold(containerColor = Color.Transparent) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .imePadding()
                    .padding(top = 12.dp, bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "达闻西手电",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.textPrimary,
                        )
                        Text(
                            text = "${mode.title} · ${mode.subtitle}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StatusChip(
                            label = when {
                                lit -> "已点亮"
                                switchOn -> "待机"
                                else -> "已关闭"
                            },
                            dotColor = if (lit) accent else if (switchOn) palette.accentPill else palette.textSecondary,
                        )
                        GlassCircleButton(
                            description = "展开全部模式",
                            onClick = { showModeSheet = true },
                        ) {
                            Canvas(Modifier.size(18.dp)) {
                                val gap = 4.dp.toPx()
                                val cell = (size.width - gap) / 2f
                                val r = CornerRadius(2.5.dp.toPx())
                                listOf(
                                    Offset(0f, 0f), Offset(cell + gap, 0f),
                                    Offset(0f, cell + gap), Offset(cell + gap, cell + gap),
                                ).forEach { pos ->
                                    drawRoundRect(
                                        color = palette.textPrimary,
                                        topLeft = pos,
                                        size = Size(cell, cell),
                                        cornerRadius = r,
                                        style = Stroke(width = 1.6.dp.toPx()),
                                    )
                                }
                            }
                        }
                    }
                }

                if (notice != null) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.noticeBg,
                        border = BorderStroke(1.dp, palette.noticeBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp)
                            .clickable(enabled = errorMessage != null) { errorMessage = null },
                    ) {
                        Text(
                            text = notice,
                            color = palette.noticeText,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        )
                    }
                }

                BoxWithConstraints(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    val dialSize = if (maxHeight < 340.dp) 188.dp else 248.dp
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        GlassBulbLens(
                            mode = mode,
                            progress = dialProgress,
                            lit = lit,
                            switchOn = switchOn,
                            ringColor = accent,
                            lensGlow = lensGlow,
                            dialSize = dialSize,
                            reduceMotion = reduceMotion,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                if (mode == FlashlightMode.SCREAM && !switchOn && !hasAudioPerm) {
                                    audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                } else {
                                    errorMessage = null
                                    if (!switchOn && mode == FlashlightMode.BROKEN) brokenHealth = 1f
                                    switchOn = !switchOn
                                }
                            },
                        )
                        Text(
                            text = readout,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 26.sp,
                            letterSpacing = 1.sp,
                            color = if (lit) accent else palette.textPrimary,
                        )
                        Text(
                            text = statusHeadline(mode, switchOn, lit, currentLux, thresholdLux, crankCharge, brokenHealth, morseStep, hasAudioPerm),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 28.dp),
                        )
                    }
                }

                FrostedPanel(modifier = Modifier.padding(horizontal = 20.dp)) {
                    when (mode) {
                        FlashlightMode.SOLAR -> SlimGlassSlider(
                            label = "点亮光照阈值",
                            valueText = "${thresholdLux.roundToInt()} lux",
                            value = thresholdLux,
                            range = MIN_THRESHOLD_LUX..MAX_THRESHOLD_LUX,
                            accent = accent,
                            onValueChange = { thresholdLux = it },
                        )

                        FlashlightMode.CRANK -> Text(
                            text = "打开开关后持续摇晃手机蓄电；停手后会快速漏电并在低于 22% 时闪烁。",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                        )

                        FlashlightMode.BROKEN -> Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("已拍打修复 $slapCount 次", color = palette.textSecondary, style = MaterialTheme.typography.bodySmall)
                            FilledTonalButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    brokenHealth = 1f
                                    slapCount++
                                },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = palette.accentPill,
                                    contentColor = palette.accentPillText,
                                ),
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) { Text("模拟拍两下", fontWeight = FontWeight.Medium) }
                        }

                        FlashlightMode.MORSE -> {
                            val hasUnsupported = morseText.any { c ->
                                !c.isWhitespace() && c.uppercaseChar() !in 'A'..'Z' && c !in '0'..'9'
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = morseText,
                                    onValueChange = { morseText = it.take(32) },
                                    singleLine = true,
                                    label = { Text("发报密文") },
                                    placeholder = { Text("例如 SOS", color = palette.textSecondary) },
                                    isError = hasUnsupported,
                                    supportingText = {
                                        Text(
                                            text = if (hasUnsupported) "仅支持英文 A–Z、数字 0–9 与空格" else "支持英文 A–Z、数字 0–9 与空格",
                                            color = if (hasUnsupported) palette.noticeText else palette.textSecondary,
                                        )
                                    },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = palette.accentPill,
                                        unfocusedBorderColor = palette.fieldBorder,
                                        focusedLabelColor = palette.accentPill,
                                        unfocusedLabelColor = palette.textSecondary,
                                        focusedTextColor = palette.textPrimary,
                                        unfocusedTextColor = palette.textPrimary,
                                    ),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("SOS", "HELP", "DAWENXI").forEach { preset ->
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                                .clip(CircleShape)
                                                .clickable { morseText = preset },
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = palette.badge,
                                                border = BorderStroke(1.dp, palette.borderBrush),
                                            ) {
                                                Text(
                                                    preset,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = 12.sp,
                                                    color = palette.textPrimary,
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        FlashlightMode.STROBE -> SlimGlassSlider(
                            label = "频闪频率",
                            valueText = "${strobeHz.roundToInt()} Hz",
                            value = strobeHz,
                            range = 1f..15f,
                            accent = accent,
                            onValueChange = { strobeHz = it },
                        )

                        FlashlightMode.SCREAM -> if (!hasAudioPerm) {
                            FilledTonalButton(
                                onClick = { audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = palette.accentPill,
                                    contentColor = palette.accentPillText,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp),
                            ) { Text("授予麦克风权限（仅测音量不录音）", fontWeight = FontWeight.Medium) }
                        } else {
                            SlimGlassSlider(
                                label = "声控触发门槛",
                                valueText = "${(screamThreshold * 100).roundToInt()}%",
                                value = screamThreshold,
                                range = 0.15f..0.85f,
                                accent = accent,
                                onValueChange = { screamThreshold = it },
                            )
                        }

                        FlashlightMode.SCREEN -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                SOFT_LIGHT_PRESETS.forEachIndexed { idx, preset ->
                                    val selected = idx == softIndex
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .semantics { contentDescription = "${preset.name}柔光" }
                                            .selectable(selected = selected, role = Role.RadioButton) { softIndex = idx },
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = preset.color,
                                            border = BorderStroke(
                                                if (selected) 2.5.dp else 1.dp,
                                                if (selected) palette.accentPill else palette.fieldBorder,
                                            ),
                                            modifier = Modifier.size(32.dp),
                                        ) {}
                                    }
                                }
                            }
                            FilledTonalButton(
                                onClick = { switchOn = true; softFullscreen = true },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = palette.accentPill,
                                    contentColor = palette.accentPillText,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp),
                            ) { Text("展开全屏柔光补光", fontWeight = FontWeight.Medium) }
                        }
                    }

                    if (mode != FlashlightMode.SCREEN && torch.maxStrengthLevel > 1) {
                        SlimGlassSlider(
                            label = "闪光灯亮度",
                            valueText = "$strengthLevel / ${torch.maxStrengthLevel}",
                            value = strengthLevel.toFloat(),
                            range = 1f..torch.maxStrengthLevel.toFloat(),
                            accent = accent,
                            steps = (torch.maxStrengthLevel - 2).coerceAtLeast(0),
                            onValueChange = { strengthLevel = it.roundToInt() },
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                LazyRow(
                    state = modeListState,
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    itemsIndexed(FlashlightMode.entries) { _, item ->
                        val selected = item == mode
                        Surface(
                            shape = CircleShape,
                            color = if (selected) palette.accentPill else palette.card,
                            border = if (selected) null else BorderStroke(1.dp, palette.borderBrush),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(CircleShape)
                                .selectable(selected = selected, role = Role.Tab) { selectMode(item) },
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 18.dp)) {
                                Text(
                                    text = item.title,
                                    color = if (selected) palette.accentPillText else palette.textSecondary,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showModeSheet) {
            ModalBottomSheet(
                onDismissRequest = { showModeSheet = false },
                containerColor = palette.sheetBg,
                dragHandle = { BottomSheetDefaults.DragHandle(color = palette.textSecondary.copy(alpha = 0.4f)) },
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "全部模式",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary,
                    )
                    Text(
                        text = "7 种实用与奇葩手电玩法，点选即可切换",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                    )
                    Spacer(Modifier.height(4.dp))
                    FlashlightMode.entries.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            pair.forEach { item ->
                                ModeGridCard(
                                    item = item,
                                    selected = item == mode,
                                    onClick = {
                                        selectMode(item)
                                        showModeSheet = false
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        BackHandler(enabled = softFullscreen) { softFullscreen = false }
        AnimatedVisibility(
            visible = softFullscreen && mode == FlashlightMode.SCREEN && switchOn,
            enter = fadeIn(tween(if (reduceMotion) 0 else 220)),
            exit = fadeOut(tween(if (reduceMotion) 0 else 220)),
        ) {
            Box(
                contentAlignment = Alignment.BottomCenter,
                modifier = Modifier
                    .fillMaxSize()
                    .background(softColor)
                    .clickable { softFullscreen = false }
                    .padding(bottom = 48.dp),
            ) {
                Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.72f)) {
                    Text(
                        text = "轻点任意处退出全屏补光",
                        color = Color.White,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun HoneycombGlassBackdrop(glowColor: Color, lit: Boolean, reduceMotion: Boolean) {
    val palette = LocalFrostPalette.current
    val glowAlpha by animateFloatAsState(
        targetValue = when {
            lit && palette.isDark -> 0.28f
            lit -> 0.20f
            palette.isDark -> 0.05f
            else -> 0.04f
        },
        animationSpec = tween(if (reduceMotion) 0 else 420),
        label = "bgGlow",
    )
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(palette.bgTop, palette.bgMid, palette.bgBottom))),
    ) {
        val hexR = 46.dp.toPx()
        val dx = hexR * 1.732f
        val dy = hexR * 1.5f
        val centerY = size.height * 0.40f
        val maxDist = size.width * 0.72f

        val rows = (size.height / dy).toInt() + 2
        val cols = (size.width / dx).toInt() + 2
        for (r in 0..rows) {
            val offsetX = if (r % 2 == 1) dx / 2f else 0f
            for (c in -1..cols) {
                val cx = c * dx + offsetX
                val cy = r * dy
                val dist = sqrt((cx - size.width / 2f).let { it * it } + (cy - centerY).let { it * it })
                val fade = (1f - (dist / maxDist)).coerceIn(0f, 1f)
                if (fade <= 0.04f) continue
                val path = hexPath(cx, cy, hexR * 0.92f)
                drawPath(path, color = palette.hexFill.copy(alpha = palette.hexFill.alpha * fade))
                drawPath(
                    path,
                    color = palette.hexStroke.copy(alpha = palette.hexStroke.alpha * fade),
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
        }

        val bloomCenter = Offset(size.width / 2f, centerY)
        drawCircle(
            brush = Brush.radialGradient(
                listOf(glowColor.copy(alpha = glowAlpha), Color.Transparent),
                center = bloomCenter,
                radius = size.width * 0.75f,
            ),
            radius = size.width * 0.75f,
            center = bloomCenter,
        )
    }
}

private fun hexPath(cx: Float, cy: Float, r: Float): Path = Path().apply {
    for (i in 0 until 6) {
        val angle = (60.0 * i - 30.0) * PI / 180.0
        val x = cx + (r * cos(angle)).toFloat()
        val y = cy + (r * sin(angle)).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

@Composable
private fun GlassCircleButton(
    description: String,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val palette = LocalFrostPalette.current
    Surface(
        shape = CircleShape,
        color = palette.circle,
        border = BorderStroke(1.dp, palette.borderBrush),
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .semantics { contentDescription = description }
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) { content() }
    }
}

@Composable
private fun StatusChip(label: String, dotColor: Color) {
    val palette = LocalFrostPalette.current
    Surface(
        shape = CircleShape,
        color = palette.circle,
        border = BorderStroke(1.dp, palette.borderBrush),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(dotColor))
            Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = palette.textPrimary)
        }
    }
}

@Composable
private fun GlassBulbLens(
    mode: FlashlightMode,
    progress: Float,
    lit: Boolean,
    switchOn: Boolean,
    ringColor: Color,
    lensGlow: Color,
    dialSize: Dp,
    reduceMotion: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalFrostPalette.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed && !reduceMotion) 0.95f else 1f, tween(110), label = "scale")
    val animProgress by animateFloatAsState(progress.coerceIn(0f, 1f), tween(if (reduceMotion) 0 else 150), label = "prog")
    val pulse = if (reduceMotion || !lit) {
        1f
    } else {
        rememberInfiniteTransition(label = "pulse").animateFloat(
            initialValue = 1f,
            targetValue = 1.06f,
            animationSpec = infiniteRepeatable(tween(1300, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "pulse",
        ).value
    }

    val lensSize = dialSize * 0.72f
    val desatFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.10f) })
    }
    val stateLabel = when {
        lit -> "已点亮"
        switchOn -> "待机运行中"
        else -> "已关闭"
    }

    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(dialSize + 12.dp)) {
        if (lit) {
            Box(
                Modifier
                    .size(dialSize)
                    .scale(pulse)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(ringColor.copy(alpha = if (palette.isDark) 0.34f else 0.24f), Color.Transparent)
                        )
                    ),
            )
        }

        Canvas(Modifier.size(dialSize - 6.dp)) {
            val arcInset = 8.dp.toPx()
            val arcSize = Size(size.width - arcInset * 2, size.height - arcInset * 2)
            drawArc(
                color = palette.ringTrack,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(arcInset, arcInset),
                size = arcSize,
                style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round),
            )
            if (animProgress > 0.005f) {
                drawArc(
                    brush = Brush.sweepGradient(listOf(ringColor.copy(alpha = 0.35f), ringColor)),
                    startAngle = -90f,
                    sweepAngle = 360f * animProgress,
                    useCenter = false,
                    topLeft = Offset(arcInset, arcInset),
                    size = arcSize,
                    style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }

        Surface(
            shape = CircleShape,
            color = if (lit) ringColor.copy(alpha = if (palette.isDark) 0.14f else 0.12f) else palette.card,
            border = BorderStroke(
                1.5.dp,
                if (lit) {
                    Brush.verticalGradient(listOf(ringColor.copy(alpha = 0.78f), ringColor.copy(alpha = 0.22f)))
                } else {
                    palette.borderBrush
                },
            ),
            modifier = Modifier
                .size(lensSize)
                .scale(scale)
                .clip(CircleShape)
                .semantics {
                    contentDescription = "${mode.title}模式总开关"
                    stateDescription = stateLabel
                }
                .clickable(interactionSource = interaction, indication = null, role = Role.Switch, onClick = onClick),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    drawArc(
                        brush = Brush.verticalGradient(listOf(palette.specular, Color.Transparent)),
                        startAngle = 205f,
                        sweepAngle = 130f,
                        useCenter = false,
                        topLeft = Offset(8.dp.toPx(), 8.dp.toPx()),
                        size = Size(size.width - 16.dp.toPx(), size.height - 16.dp.toPx()),
                        style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
                if (mode == FlashlightMode.SCREEN) {
                    Box(
                        Modifier
                            .size(lensSize * 0.50f)
                            .clip(CircleShape)
                            .border(1.dp, palette.fieldBorder, CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(lensGlow.copy(alpha = if (lit) 0.96f else 0.45f), lensGlow.copy(alpha = 0.12f))
                                )
                            ),
                    )
                } else {
                    Image(
                        painter = painterResource(R.drawable.ic_glass_bulb),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        colorFilter = if (lit) null else desatFilter,
                        modifier = Modifier
                            .size(lensSize * 0.78f)
                            .alpha(if (lit) 1f else if (palette.isDark) 0.56f else 0.72f),
                    )
                }
            }
        }
    }
}

@Composable
private fun FrostedPanel(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val palette = LocalFrostPalette.current
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = palette.card,
        border = BorderStroke(1.dp, palette.borderBrush),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            content()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SlimGlassSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accent: Color,
    steps: Int = 0,
    onValueChange: (Float) -> Unit,
) {
    val palette = LocalFrostPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = palette.textSecondary, style = MaterialTheme.typography.bodySmall)
            Text(valueText, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold, color = palette.textPrimary, fontSize = 13.sp)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            steps = steps,
            modifier = Modifier.height(34.dp),
            thumb = {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(1.8.dp, accent, CircleShape),
                )
            },
            track = { state ->
                val span = (state.valueRange.endInclusive - state.valueRange.start).coerceAtLeast(0.0001f)
                val fraction = ((state.value - state.valueRange.start) / span).coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(palette.trackBg),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(Brush.horizontalGradient(listOf(accent.copy(alpha = 0.55f), accent))),
                    )
                }
            },
        )
    }
}

@Composable
private fun ModeGridCard(
    item: FlashlightMode,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalFrostPalette.current
    val itemAccent = modeAccentForTheme(item, palette.isDark)
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (selected) itemAccent.copy(alpha = if (palette.isDark) 0.14f else 0.10f) else palette.card,
        border = BorderStroke(
            1.dp,
            if (selected) {
                Brush.verticalGradient(listOf(itemAccent.copy(alpha = 0.78f), itemAccent.copy(alpha = 0.25f)))
            } else {
                palette.borderBrush
            },
        ),
        modifier = modifier
            .heightIn(min = 126.dp)
            .clip(RoundedCornerShape(22.dp))
            .selectable(selected = selected, role = Role.Tab, onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = if (selected) itemAccent.copy(alpha = 0.18f) else palette.badge,
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Canvas(Modifier.size(20.dp)) {
                        drawModeGlyph(item, if (selected) itemAccent else palette.accentPill)
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textPrimary,
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 2,
                )
            }
        }
    }
}

private fun DrawScope.drawModeGlyph(mode: FlashlightMode, color: Color) {
    val sw = 1.8.dp.toPx()
    val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val cx = size.width / 2f
    val cy = size.height / 2f
    val r = size.minDimension / 2f
    when (mode) {
        FlashlightMode.SOLAR -> {
            drawCircle(color, radius = r * 0.42f, style = stroke)
            for (i in 0 until 8) {
                val rad = i * PI / 4.0
                drawLine(
                    color,
                    Offset(cx + (r * 0.66f * cos(rad)).toFloat(), cy + (r * 0.66f * sin(rad)).toFloat()),
                    Offset(cx + (r * 0.94f * cos(rad)).toFloat(), cy + (r * 0.94f * sin(rad)).toFloat()),
                    strokeWidth = sw,
                    cap = StrokeCap.Round,
                )
            }
        }
        FlashlightMode.CRANK -> {
            val bolt = Path().apply {
                moveTo(cx + r * 0.1f, cy - r * 0.85f)
                lineTo(cx - r * 0.55f, cy + r * 0.08f)
                lineTo(cx + r * 0.05f, cy + r * 0.08f)
                lineTo(cx - r * 0.15f, cy + r * 0.85f)
                lineTo(cx + r * 0.55f, cy - r * 0.12f)
                lineTo(cx - r * 0.05f, cy - r * 0.12f)
                close()
            }
            drawPath(bolt, color = color, style = stroke)
        }
        FlashlightMode.BROKEN -> {
            drawLine(color, Offset(cx - r * 0.8f, cy), Offset(cx - r * 0.2f, cy), strokeWidth = sw, cap = StrokeCap.Round)
            drawLine(color, Offset(cx - r * 0.2f, cy), Offset(cx + r * 0.25f, cy - r * 0.45f), strokeWidth = sw, cap = StrokeCap.Round)
            drawLine(color, Offset(cx + r * 0.25f, cy), Offset(cx + r * 0.8f, cy), strokeWidth = sw, cap = StrokeCap.Round)
        }
        FlashlightMode.MORSE -> {
            drawCircle(color, radius = r * 0.16f, center = Offset(cx - r * 0.65f, cy))
            drawLine(color, Offset(cx - r * 0.25f, cy), Offset(cx + r * 0.25f, cy), strokeWidth = sw * 1.4f, cap = StrokeCap.Round)
            drawCircle(color, radius = r * 0.16f, center = Offset(cx + r * 0.65f, cy))
        }
        FlashlightMode.STROBE -> {
            val diamond = Path().apply {
                moveTo(cx, cy - r * 0.85f)
                lineTo(cx + r * 0.65f, cy)
                lineTo(cx, cy + r * 0.85f)
                lineTo(cx - r * 0.65f, cy)
                close()
            }
            drawPath(diamond, color = color, style = stroke)
            drawCircle(color, radius = r * 0.18f)
        }
        FlashlightMode.SCREAM -> {
            listOf(-0.6f to 0.35f, -0.2f to 0.8f, 0.2f to 0.55f, 0.6f to 0.7f).forEach { (ox, h) ->
                drawLine(
                    color,
                    Offset(cx + r * ox, cy - r * h),
                    Offset(cx + r * ox, cy + r * h),
                    strokeWidth = sw,
                    cap = StrokeCap.Round,
                )
            }
        }
        FlashlightMode.SCREEN -> {
            drawCircle(color, radius = r * 0.8f, style = stroke)
            drawCircle(color.copy(alpha = 0.55f), radius = r * 0.4f)
        }
    }
}

private fun statusHeadline(
    mode: FlashlightMode,
    switchOn: Boolean,
    lit: Boolean,
    lux: Float?,
    thresholdLux: Float,
    crankCharge: Float,
    brokenHealth: Float,
    morseStep: MorseStep?,
    hasAudioPerm: Boolean,
): String = when (mode) {
    FlashlightMode.SOLAR -> when {
        !switchOn -> "点击玻璃灯芯，开启达闻西光能奇迹"
        lux == null -> "正在感应周围光线…"
        lit -> "有光了，它就亮了！达闻西倾情推荐"
        else -> "没有光的时候绝对不会亮（需 ≥ ${thresholdLux.roundToInt()} lux）"
    }
    FlashlightMode.CRANK -> when {
        !switchOn -> "点击启动后用力摇晃手机发电"
        crankCharge <= 0.02f -> "没电了，快用力摇晃手机！"
        crankCharge < 0.22f -> "电量告急正在闪烁，别停！"
        else -> "电力充沛，保持手速"
    }
    FlashlightMode.BROKEN -> when {
        !switchOn -> "点击打开接触不良老手电"
        brokenHealth <= 0.02f -> "彻底黑了，拍打手机两下修好它！"
        brokenHealth < 0.35f -> "接触不良闪得厉害，快拍它"
        else -> "暂时接触良好…"
    }
    FlashlightMode.MORSE -> when {
        !switchOn -> "点击开始循环发射莫尔斯电码"
        morseStep == null -> "准备发报…"
        else -> "正在发送字符 ${morseStep.char}"
    }
    FlashlightMode.STROBE -> if (switchOn) "频闪警示运行中" else "点击启动频闪警示灯"
    FlashlightMode.SCREAM -> when {
        !hasAudioPerm -> "请先授予麦克风权限"
        !switchOn -> "点击启动，然后对着手机喊出声"
        lit -> "好嗓门，灯亮了！"
        else -> "太安静了，喊出声它才亮"
    }
    FlashlightMode.SCREEN -> if (switchOn) "屏幕已拉满亮度，可展开全屏补光" else "点击开启屏幕柔光补光"
}

private fun formatLux(lux: Float): String =
    if (lux >= 100f) lux.roundToInt().toString() else String.format(Locale.US, "%.1f", lux)
