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
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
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

private val DeepInk = Color(0xFF060911)
private val GlassTint = Color(0xFF0E1626).copy(alpha = 0.72f)
private val GlassRim = Brush.linearGradient(listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.06f)))
private val MutedText = Color(0xFFB8C7DC)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(background = DeepInk, surface = Color(0xFF101828))) {
                DawenxiFlashlightApp(lifecycle = lifecycle, window = window)
            }
        }
    }
}

@Composable
private fun DawenxiFlashlightApp(lifecycle: Lifecycle, window: Window) {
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

    // Reactive modes (Solar, Scream, Screen)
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

    // Audio sampling coroutine for Scream mode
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

    // Time-driven modes (Crank, Broken, Morse, Strobe)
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

    val accent by animateColorAsState(mode.accent, tween(420), label = "accent")
    val secondary by animateColorAsState(mode.secondary, tween(420), label = "secondary")
    val lit = if (mode == FlashlightMode.SCREEN) switchOn else isLit
    val softColor = SOFT_LIGHT_PRESETS[softIndex].color

    // Unified radial meter progress + mono readout for the optical dial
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
        FlashlightMode.SOLAR -> currentLux?.let { "${formatLux(it)} LUX" } ?: "-- LUX"
        FlashlightMode.CRANK -> "${(crankCharge * 100).roundToInt()}% PWR"
        FlashlightMode.BROKEN -> "${(brokenHealth * 100).roundToInt()}% LINK"
        FlashlightMode.MORSE -> morseStep?.let { "${it.char}  ${it.pattern}" } ?: "READY"
        FlashlightMode.STROBE -> "${strobeHz.roundToInt()} HZ"
        FlashlightMode.SCREAM -> "${(audioLevel * 100).roundToInt()}% VOL"
        FlashlightMode.SCREEN -> SOFT_LIGHT_PRESETS[softIndex].name
    }
    val notice = errorMessage ?: when {
        mode != FlashlightMode.SCREEN && !torch.hasFlashlight -> "未检测到物理闪光灯，仅展示界面光效"
        mode == FlashlightMode.SOLAR && lightSensor == null -> "无光线传感器，无法感应环境光照"
        (mode == FlashlightMode.CRANK || mode == FlashlightMode.BROKEN) && accelSensor == null -> "无加速度传感器"
        mode == FlashlightMode.STROBE -> "光敏提示：请勿直视高频闪光灯"
        else -> null
    }

    LaunchedEffect(mode) {
        modeListState.animateScrollToItem(mode.ordinal)
    }

    Box(Modifier.fillMaxSize()) {
        AuroraBackdrop(
            accent = if (mode == FlashlightMode.SCREEN && lit) softColor else accent,
            secondary = secondary,
            lit = lit,
            reduceMotion = reduceMotion,
        )

        Scaffold(containerColor = Color.Transparent) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .imePadding()
                    .padding(top = 12.dp, bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Top optical instrument header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "DAWENXI",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 3.sp,
                            fontSize = 18.sp,
                            color = Color.White,
                        )
                        Text(
                            text = mode.code,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            letterSpacing = 1.5.sp,
                            color = accent,
                        )
                    }
                    StatusPill(
                        label = when {
                            lit -> "LIT"
                            switchOn -> "ARMED"
                            else -> "OFF"
                        },
                        color = if (lit) accent else if (switchOn) Color.White else MutedText,
                        glow = lit,
                    )
                }

                if (notice != null) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF2B200B).copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, Color(0xFFFFCA58).copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 8.dp)
                            .clickable(enabled = errorMessage != null) { errorMessage = null },
                    ) {
                        Text(
                            text = notice,
                            color = Color(0xFFFFE49E),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        )
                    }
                }

                // Center stage: adaptive optical dial with safe scroll on compact screens / large font
                BoxWithConstraints(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    val dialSize = if (maxHeight < 340.dp) 184.dp else 248.dp
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OpticalLensDial(
                            mode = mode,
                            progress = dialProgress,
                            lit = lit,
                            switchOn = switchOn,
                            accent = if (mode == FlashlightMode.SCREEN) softColor else accent,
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
                            fontWeight = FontWeight.Bold,
                            fontSize = 26.sp,
                            letterSpacing = 2.sp,
                            color = if (lit) accent else Color.White,
                        )
                        Text(
                            text = statusHeadline(mode, switchOn, lit, currentLux, thresholdLux, crankCharge, brokenHealth, morseStep, hasAudioPerm),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedText,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 24.dp),
                        )
                    }
                }

                // Floating glass control dock
                GlassDock(modifier = Modifier.padding(horizontal = 16.dp)) {
                    when (mode) {
                        FlashlightMode.SOLAR -> GlassSlider(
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
                            color = MutedText,
                        )

                        FlashlightMode.BROKEN -> Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("已拍打修复 $slapCount 次", color = MutedText, style = MaterialTheme.typography.bodySmall)
                            FilledTonalButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    brokenHealth = 1f
                                    slapCount++
                                },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = accent.copy(alpha = 0.24f),
                                    contentColor = Color.White,
                                ),
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) { Text("模拟拍两下") }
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
                                    placeholder = { Text("例如 SOS", color = MutedText) },
                                    isError = hasUnsupported,
                                    supportingText = {
                                        Text(
                                            text = if (hasUnsupported) "仅支持英文 A–Z、数字 0–9 与空格，其他字符将被忽略" else "支持英文 A–Z、数字 0–9 与空格",
                                            color = if (hasUnsupported) Color(0xFFFFB74D) else MutedText,
                                        )
                                    },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = accent,
                                        unfocusedBorderColor = Color.White.copy(alpha = 0.22f),
                                        focusedLabelColor = accent,
                                        unfocusedLabelColor = MutedText,
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White,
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
                                            Surface(shape = CircleShape, color = accent.copy(alpha = 0.20f)) {
                                                Text(
                                                    preset,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = 12.sp,
                                                    color = Color.White,
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        FlashlightMode.STROBE -> GlassSlider(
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
                                    containerColor = accent.copy(alpha = 0.26f),
                                    contentColor = Color.White,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp),
                            ) { Text("授予麦克风权限（仅测音量不录音）") }
                        } else {
                            GlassSlider(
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
                                                if (selected) 3.dp else 1.dp,
                                                if (selected) Color.White else Color.White.copy(alpha = 0.35f),
                                            ),
                                            modifier = Modifier.size(32.dp),
                                        ) {}
                                    }
                                }
                            }
                            FilledTonalButton(
                                onClick = { switchOn = true; softFullscreen = true },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = accent.copy(alpha = 0.24f),
                                    contentColor = Color.White,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp),
                            ) { Text("展开全屏柔光补光") }
                        }
                    }

                    if (mode != FlashlightMode.SCREEN && torch.maxStrengthLevel > 1) {
                        GlassSlider(
                            label = "硬件亮度",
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

                // Thumb-friendly bottom mode rail (48dp minimum touch targets)
                LazyRow(
                    state = modeListState,
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    itemsIndexed(FlashlightMode.entries) { _, item ->
                        val selected = item == mode
                        Surface(
                            shape = CircleShape,
                            color = if (selected) item.accent.copy(alpha = 0.26f) else GlassTint,
                            border = BorderStroke(
                                1.dp,
                                if (selected) item.accent.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.14f),
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(CircleShape)
                                .selectable(selected = selected, role = Role.Tab) {
                                    if (mode != item) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        torch.forceOff()
                                        isLit = false
                                        switchOn = false
                                        errorMessage = null
                                        softFullscreen = false
                                        brokenHealth = 1f
                                        mode = item
                                    }
                                },
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp)) {
                                Text(
                                    text = item.title,
                                    color = if (selected) Color.White else MutedText,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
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
private fun AuroraBackdrop(accent: Color, secondary: Color, lit: Boolean, reduceMotion: Boolean) {
    val drift = if (reduceMotion) {
        0.6f
    } else {
        rememberInfiniteTransition(label = "aurora").animateFloat(
            initialValue = 0f,
            targetValue = (2 * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(15000, easing = LinearEasing)),
            label = "drift",
        ).value
    }
    val litAlpha by animateFloatAsState(
        targetValue = if (lit) 0.42f else 0.15f,
        animationSpec = tween(if (reduceMotion) 0 else 450),
        label = "litAlpha",
    )

    Canvas(Modifier.fillMaxSize().background(DeepInk)) {
        val w = size.width
        val h = size.height
        val c1 = Offset(w * (0.5f + 0.14f * cos(drift)), h * (0.36f + 0.05f * sin(drift)))
        val c2 = Offset(w * (0.78f + 0.09f * sin(drift)), h * (0.74f + 0.06f * cos(drift)))
        drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = litAlpha), Color.Transparent), c1, w * 0.9f), w * 0.9f, c1)
        drawCircle(Brush.radialGradient(listOf(secondary.copy(alpha = 0.18f), Color.Transparent), c2, w * 0.8f), w * 0.8f, c2)
    }
}

@Composable
private fun StatusPill(label: String, color: Color, glow: Boolean) {
    Surface(
        shape = CircleShape,
        color = Color(0xFF0E1626).copy(alpha = 0.82f),
        border = BorderStroke(1.dp, color.copy(alpha = if (glow) 0.65f else 0.35f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(color))
            Text(label, fontFamily = FontFamily.Monospace, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = color)
        }
    }
}

@Composable
private fun OpticalLensDial(
    mode: FlashlightMode,
    progress: Float,
    lit: Boolean,
    switchOn: Boolean,
    accent: Color,
    dialSize: Dp,
    reduceMotion: Boolean,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduceMotion) 0.94f else 1f,
        animationSpec = tween(110),
        label = "scale",
    )
    val animProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(if (reduceMotion) 0 else 140),
        label = "dialProg",
    )
    val pulse = if (reduceMotion || !lit) {
        1f
    } else {
        rememberInfiniteTransition(label = "pulse").animateFloat(
            initialValue = 1f,
            targetValue = 1.07f,
            animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "pulse",
        ).value
    }

    val lensSize = dialSize * 0.68f
    val stateLabel = when {
        lit -> "已点亮"
        switchOn -> "待机运行中"
        else -> "已关闭"
    }

    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(dialSize + 8.dp)) {
        if (lit) {
            Box(
                Modifier
                    .size(dialSize)
                    .scale(pulse)
                    .clip(CircleShape)
                    .background(Brush.radialGradient(listOf(accent.copy(alpha = 0.42f), Color.Transparent))),
            )
        }

        // Precision 36-tick optical gauge + dynamic progress arc
        Canvas(Modifier.size(dialSize - 4.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerR = size.minDimension / 2f
            val innerR = outerR - 8.dp.toPx()
            for (i in 0 until 36) {
                val rad = Math.toRadians(i * 10.0 - 90.0)
                val major = i % 3 == 0
                val r0 = if (major) innerR - 4.dp.toPx() else innerR
                drawLine(
                    color = Color.White.copy(alpha = if (major) 0.32f else 0.14f),
                    start = Offset(center.x + (r0 * cos(rad)).toFloat(), center.y + (r0 * sin(rad)).toFloat()),
                    end = Offset(center.x + (outerR * cos(rad)).toFloat(), center.y + (outerR * sin(rad)).toFloat()),
                    strokeWidth = if (major) 2.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
            val arcInset = 16.dp.toPx()
            val arcSize = Size(size.width - arcInset * 2, size.height - arcInset * 2)
            drawArc(
                color = Color.White.copy(alpha = 0.12f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(arcInset, arcInset),
                size = arcSize,
                style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round),
            )
            if (animProgress > 0.005f) {
                drawArc(
                    brush = Brush.sweepGradient(listOf(accent.copy(alpha = 0.45f), accent)),
                    startAngle = -90f,
                    sweepAngle = 360f * animProgress,
                    useCenter = false,
                    topLeft = Offset(arcInset, arcInset),
                    size = arcSize,
                    style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }

        // Frosted optical glass lens button with complete accessibility semantics
        Surface(
            shape = CircleShape,
            color = if (lit) accent.copy(alpha = 0.22f) else GlassTint,
            border = BorderStroke(
                2.dp,
                if (lit) Brush.linearGradient(listOf(accent, accent.copy(alpha = 0.40f))) else GlassRim,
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
                        brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.Transparent)),
                        startAngle = 200f,
                        sweepAngle = 140f,
                        useCenter = false,
                        topLeft = Offset(10.dp.toPx(), 10.dp.toPx()),
                        size = Size(size.width - 20.dp.toPx(), size.height - 20.dp.toPx()),
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
                if (mode == FlashlightMode.SCREEN) {
                    Box(
                        Modifier
                            .size(lensSize * 0.52f)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = if (lit) 0.95f else 0.38f)),
                    )
                } else {
                    Image(
                        painter = painterResource(if (lit) R.drawable.ic_bulb_on else R.drawable.ic_bulb_off),
                        contentDescription = null,
                        modifier = Modifier.size(lensSize * 0.58f),
                    )
                }
            }
        }
    }
}

@Composable
private fun GlassDock(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = GlassTint,
        border = BorderStroke(1.dp, GlassRim),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            content()
        }
    }
}

@Composable
private fun GlassSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accent: Color,
    steps: Int = 0,
    onValueChange: (Float) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = MutedText, style = MaterialTheme.typography.bodySmall)
            Text(valueText, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = accent, fontSize = 13.sp)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = Color.White.copy(alpha = 0.14f),
            ),
        )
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
        !switchOn -> "点击透镜，开启达闻西光能奇迹"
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
