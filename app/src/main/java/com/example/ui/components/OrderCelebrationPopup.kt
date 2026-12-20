package com.example.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Build
import android.util.Log
import com.example.R
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.BazaarDeepPurple
import com.example.ui.theme.BazaarGoldStar
import com.example.ui.theme.BazaarMagenta
import com.example.ui.theme.BazaarRatingGreen
import com.example.ui.theme.BazaarRoyalPurple
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

data class OrderCelebrationInfo(
    val summaryTitle: String,
    val itemCount: Long,
    val orderCount: Int,
    val totalAmount: Double,
    val paymentMethodLabel: String
)

private val CoinLightHighlight = Color(0xFFFFF8C4)
private val CoinBrightGold = Color(0xFFFFD84D)
private val CoinRichGold = Color(0xFFF5A700)
private val CoinDeepGold = Color(0xFFB86B00)
private val CoinEdgeBronze = Color(0xFF8C4E00)

private data class CoinParticle(
    val isBurst: Boolean,
    val originXFraction: Float,
    val originYFraction: Float,
    val velocityX: Float,
    val velocityY: Float,
    val radiusDp: Float,
    val delaySec: Float,
    val spinSpeed: Float,
    val spinPhase: Float,
    val swayAmp: Float,
    val swayFreq: Float,
    val tiltDeg: Float,
    val depthAlpha: Float,
    val showStar: Boolean
)

private data class SparkleParticle(
    val originXFraction: Float,
    val originYFraction: Float,
    val velocityX: Float,
    val velocityY: Float,
    val sizeDp: Float,
    val delaySec: Float,
    val color: Color,
    val isRibbon: Boolean,
    val rotationSpeed: Float,
    val phase: Float
)

private fun generateCoinParticles(seed: Int): List<CoinParticle> {
    val rng = Random(seed)
    val burstCoins = List(30) { index ->
        val angle = (-PI + (index / 30.0) * (2.0 * PI) + (rng.nextFloat() - 0.5f) * 0.28).toFloat()
        val speed = 0.30f + rng.nextFloat() * 0.55f
        CoinParticle(
            isBurst = true,
            originXFraction = 0.5f + (rng.nextFloat() - 0.5f) * 0.12f,
            originYFraction = 0.38f + (rng.nextFloat() - 0.5f) * 0.08f,
            velocityX = cos(angle) * speed * 0.85f,
            velocityY = (sin(angle) * speed) - 0.62f,
            radiusDp = 11f + rng.nextFloat() * 14f,
            delaySec = rng.nextFloat() * 0.18f,
            spinSpeed = 5.5f + rng.nextFloat() * 6.5f,
            spinPhase = rng.nextFloat() * (2f * PI.toFloat()),
            swayAmp = 0.015f + rng.nextFloat() * 0.025f,
            swayFreq = 2.0f + rng.nextFloat() * 2.5f,
            tiltDeg = (rng.nextFloat() - 0.5f) * 34f,
            depthAlpha = 0.82f + rng.nextFloat() * 0.18f,
            showStar = rng.nextBoolean()
        )
    }
    val rainCoins = List(38) {
        CoinParticle(
            isBurst = false,
            originXFraction = 0.04f + rng.nextFloat() * 0.92f,
            originYFraction = -0.06f - rng.nextFloat() * 0.22f,
            velocityX = (rng.nextFloat() - 0.5f) * 0.06f,
            velocityY = 0.24f + rng.nextFloat() * 0.28f,
            radiusDp = 9f + rng.nextFloat() * 15f,
            delaySec = 0.05f + rng.nextFloat() * 1.65f,
            spinSpeed = 4.2f + rng.nextFloat() * 6.0f,
            spinPhase = rng.nextFloat() * (2f * PI.toFloat()),
            swayAmp = 0.018f + rng.nextFloat() * 0.035f,
            swayFreq = 1.8f + rng.nextFloat() * 2.2f,
            tiltDeg = (rng.nextFloat() - 0.5f) * 40f,
            depthAlpha = 0.72f + rng.nextFloat() * 0.28f,
            showStar = rng.nextInt(3) != 0
        )
    }
    return burstCoins + rainCoins
}

private fun generateSparkleParticles(seed: Int): List<SparkleParticle> {
    val rng = Random(seed + 7919)
    val palette = listOf(
        CoinLightHighlight,
        CoinBrightGold,
        Color(0xFFFF6EC7),
        Color(0xFF7BFFB5),
        Color(0xFFCFA7FF),
        Color.White
    )
    return List(36) { index ->
        val angle = ((index / 36f) * 2f * PI.toFloat()) + (rng.nextFloat() - 0.5f) * 0.25f
        val speed = 0.20f + rng.nextFloat() * 0.50f
        SparkleParticle(
            originXFraction = if (index < 20) 0.5f else 0.05f + rng.nextFloat() * 0.90f,
            originYFraction = if (index < 20) 0.36f else -0.05f - rng.nextFloat() * 0.15f,
            velocityX = if (index < 20) cos(angle) * speed * 0.8f else (rng.nextFloat() - 0.5f) * 0.08f,
            velocityY = if (index < 20) sin(angle) * speed * 0.75f - 0.15f else 0.20f + rng.nextFloat() * 0.22f,
            sizeDp = 5f + rng.nextFloat() * 8f,
            delaySec = rng.nextFloat() * 1.1f,
            color = palette[index % palette.size],
            isRibbon = index % 3 == 0,
            rotationSpeed = (rng.nextFloat() - 0.5f) * 240f,
            phase = rng.nextFloat() * (2f * PI.toFloat())
        )
    }
}

/**
 * Dedicated audio player for NB Shop's unique golden coin celebration sound.
 * Uses bundled stereo WAV (`R.raw.order_coins_chime`) via MediaPlayer for rich, rock-solid playback
 * across phones & emulators, plus a preloaded SoundPool (`R.raw.coin_drop_clink`) for staggered
 * metallic falling-coin clinks and instant fallback.
 */
private class CoinCelebrationAudioPlayer(private val context: Context) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var mediaPlayer: MediaPlayer? = null
    private var focusRequest: AudioFocusRequest? = null
    private var coinClinkSoundId: Int = 0
    @Volatile
    private var clinkLoaded: Boolean = false
    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(6)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()
        .also { pool ->
            pool.setOnLoadCompleteListener { _, sampleId, status ->
                if (sampleId == coinClinkSoundId && status == 0) {
                    clinkLoaded = true
                }
            }
            coinClinkSoundId = try {
                pool.load(context, R.raw.coin_drop_clink, 1)
            } catch (t: Throwable) {
                Log.w("CoinCelebrationAudio", "Failed loading coin clink", t)
                0
            }
        }

    fun isMediaVolumeMuted(): Boolean = try {
        (audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 1) == 0
    } catch (_: Throwable) {
        false
    }

    private fun requestFocus() {
        try {
            val mgr = audioManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = focusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setOnAudioFocusChangeListener { }
                    .build()
                    .also { focusRequest = it }
                mgr.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                mgr.requestAudioFocus(null, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            }
        } catch (t: Throwable) {
            Log.w("CoinCelebrationAudio", "Audio focus request skipped", t)
        }
    }

    private fun abandonFocus() {
        try {
            val mgr = audioManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest?.let { mgr.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                mgr.abandonAudioFocus(null)
            }
        } catch (_: Throwable) {
            // Safe ignore
        }
    }

    fun playMainCelebrationChime() {
        stopMainPlayer()
        requestFocus()
        var started = false
        try {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setVolume(1.0f, 1.0f)
                setOnCompletionListener { mp ->
                    try {
                        mp.release()
                    } catch (_: Throwable) {
                    }
                    if (mediaPlayer === mp) {
                        mediaPlayer = null
                    }
                }
                setOnErrorListener { mp, what, extra ->
                    Log.w("CoinCelebrationAudio", "MediaPlayer error what=$what extra=$extra")
                    try {
                        mp.release()
                    } catch (_: Throwable) {
                    }
                    if (mediaPlayer === mp) {
                        mediaPlayer = null
                    }
                    playSingleCoinClink(leftVol = 1.0f, rightVol = 1.0f, pitch = 1.0f)
                    true
                }
            }
            val afd = context.resources.openRawResourceFd(R.raw.order_coins_chime)
            afd.use {
                player.setDataSource(it.fileDescriptor, it.startOffset, it.length)
            }
            player.prepare()
            player.start()
            mediaPlayer = player
            started = true
        } catch (t: Throwable) {
            Log.w("CoinCelebrationAudio", "MediaPlayer playback failed, falling back to SoundPool", t)
        }
        if (!started) {
            playSingleCoinClink(leftVol = 1.0f, rightVol = 1.0f, pitch = 0.96f)
        }
    }

    fun playSingleCoinClink(leftVol: Float = 0.72f, rightVol: Float = 0.72f, pitch: Float = 1.0f) {
        if (!clinkLoaded || coinClinkSoundId == 0) return
        try {
            soundPool.play(
                coinClinkSoundId,
                leftVol.coerceIn(0f, 1f),
                rightVol.coerceIn(0f, 1f),
                1,
                0,
                pitch.coerceIn(0.6f, 1.6f)
            )
        } catch (t: Throwable) {
            Log.w("CoinCelebrationAudio", "SoundPool clink failed", t)
        }
    }

    private fun stopMainPlayer() {
        try {
            mediaPlayer?.let { mp ->
                if (mp.isPlaying) {
                    mp.stop()
                }
                mp.release()
            }
        } catch (_: Throwable) {
            // Safe cleanup
        } finally {
            mediaPlayer = null
        }
    }

    fun release() {
        stopMainPlayer()
        try {
            soundPool.release()
        } catch (_: Throwable) {
            // Safe cleanup
        }
        abandonFocus()
    }
}

private fun DrawScope.drawGoldenCoin(
    center: Offset,
    radiusPx: Float,
    flipFactor: Float,
    tiltDeg: Float,
    alpha: Float,
    showStar: Boolean
) {
    if (alpha <= 0.02f || radiusPx <= 1f) return
    val scaleX = abs(flipFactor).coerceAtLeast(0.14f)
    val isFront = flipFactor >= 0f
    val thicknessPx = (1f - scaleX) * radiusPx * 0.24f

    withTransform({
        translate(left = center.x, top = center.y)
        rotate(degrees = tiltDeg)
    }) {
        // Subtle soft golden glow halo behind foreground coins
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    CoinBrightGold.copy(alpha = alpha * 0.34f),
                    Color.Transparent
                ),
                center = Offset.Zero,
                radius = radiusPx * 1.48f
            ),
            radius = radiusPx * 1.48f
        )

        // 3D metallic edge thickness
        if (thicknessPx > 0.6f) {
            val edgeOffset = if (isFront) thicknessPx else -thicknessPx
            drawOval(
                color = CoinEdgeBronze.copy(alpha = alpha * 0.95f),
                topLeft = Offset(edgeOffset - radiusPx * scaleX, -radiusPx),
                size = Size(radiusPx * scaleX * 2f, radiusPx * 2f)
            )
        }

        // Main coin face with metallic gold radial gradient
        val faceBrush = Brush.radialGradient(
            colors = listOf(
                CoinLightHighlight.copy(alpha = alpha),
                CoinBrightGold.copy(alpha = alpha),
                CoinRichGold.copy(alpha = alpha),
                CoinDeepGold.copy(alpha = alpha)
            ),
            center = Offset(-radiusPx * 0.25f * scaleX, -radiusPx * 0.30f),
            radius = radiusPx * 1.35f
        )
        drawOval(
            brush = faceBrush,
            topLeft = Offset(-radiusPx * scaleX, -radiusPx),
            size = Size(radiusPx * scaleX * 2f, radiusPx * 2f)
        )

        // Outer metallic rim stroke
        drawOval(
            color = CoinEdgeBronze.copy(alpha = alpha * 0.85f),
            topLeft = Offset(-radiusPx * scaleX, -radiusPx),
            size = Size(radiusPx * scaleX * 2f, radiusPx * 2f),
            style = Stroke(width = max(1.2f, radiusPx * 0.11f))
        )

        // Inner embossed ring
        if (scaleX > 0.28f) {
            val innerRx = radiusPx * 0.72f * scaleX
            val innerRy = radiusPx * 0.72f
            drawOval(
                color = CoinLightHighlight.copy(alpha = alpha * 0.65f),
                topLeft = Offset(-innerRx, -innerRy),
                size = Size(innerRx * 2f, innerRy * 2f),
                style = Stroke(width = max(1f, radiusPx * 0.08f))
            )

            // Center embossed motif (star or diamond emblem)
            val m = radiusPx * 0.36f
            if (showStar) {
                val starPath = Path().apply {
                    moveTo(0f, -m)
                    lineTo(m * 0.30f * scaleX, -m * 0.28f)
                    lineTo(m * scaleX, 0f)
                    lineTo(m * 0.30f * scaleX, m * 0.28f)
                    lineTo(0f, m)
                    lineTo(-m * 0.30f * scaleX, m * 0.28f)
                    lineTo(-m * scaleX, 0f)
                    lineTo(-m * 0.30f * scaleX, -m * 0.28f)
                    close()
                }
                drawPath(
                    path = starPath,
                    color = CoinLightHighlight.copy(alpha = alpha * 0.88f)
                )
            } else {
                // Crisp rupee-inspired horizontal bars + stem emblem
                val strokeW = max(1.4f, radiusPx * 0.11f)
                val barColor = CoinEdgeBronze.copy(alpha = alpha * 0.72f)
                drawLine(
                    color = barColor,
                    start = Offset(-m * 0.65f * scaleX, -m * 0.42f),
                    end = Offset(m * 0.65f * scaleX, -m * 0.42f),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = barColor,
                    start = Offset(-m * 0.65f * scaleX, -m * 0.05f),
                    end = Offset(m * 0.58f * scaleX, -m * 0.05f),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = barColor,
                    start = Offset(-m * 0.42f * scaleX, -m * 0.05f),
                    end = Offset(m * 0.45f * scaleX, m * 0.68f),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
            }
        }

        // Specular shine highlight glint
        drawCircle(
            color = Color.White.copy(alpha = alpha * 0.70f),
            radius = radiusPx * 0.18f * scaleX.coerceAtLeast(0.4f),
            center = Offset(-radiusPx * 0.32f * scaleX, -radiusPx * 0.35f)
        )
    }
}

private fun DrawScope.drawSparkleStar(
    center: Offset,
    radiusPx: Float,
    color: Color,
    rotationDeg: Float,
    alpha: Float
) {
    if (alpha <= 0.02f) return
    withTransform({
        translate(left = center.x, top = center.y)
        rotate(degrees = rotationDeg)
    }) {
        val inner = radiusPx * 0.30f
        val path = Path().apply {
            moveTo(0f, -radiusPx)
            lineTo(inner, -inner)
            lineTo(radiusPx, 0f)
            lineTo(inner, inner)
            lineTo(0f, radiusPx)
            lineTo(-inner, inner)
            lineTo(-radiusPx, 0f)
            lineTo(-inner, -inner)
            close()
        }
        drawPath(path = path, color = color.copy(alpha = alpha))
    }
}

@Composable
fun OrderConfirmedCoinsPopup(
    info: OrderCelebrationInfo,
    onViewOrders: () -> Unit,
    onContinueShopping: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val audioPlayer = remember(context) { CoinCelebrationAudioPlayer(context.applicationContext) }
    var replayTrigger by remember { mutableIntStateOf(0) }
    val isMuted = remember(audioPlayer, replayTrigger) { audioPlayer.isMediaVolumeMuted() }
    val coins = remember(info, replayTrigger) { generateCoinParticles(info.hashCode() + replayTrigger * 31) }
    val sparkles = remember(info, replayTrigger) { generateSparkleParticles(info.hashCode() + replayTrigger * 37) }

    var elapsedSec by remember(replayTrigger) { mutableFloatStateOf(0f) }
    val cardScale = remember { Animatable(0.72f) }
    val cardAlpha = remember { Animatable(0f) }
    val sealScale = remember { Animatable(0.3f) }

    val pulseTransition = rememberInfiniteTransition(label = "celebration_pulse")
    val haloScale by pulseTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_scale"
    )
    val badgeShimmer by pulseTransition.animateFloat(
        initialValue = -0.04f,
        targetValue = 0.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "badge_shimmer"
    )

    // Pop-in spring entrance for card and seal
    LaunchedEffect(info) {
        cardAlpha.animateTo(1f, animationSpec = tween(220))
    }
    LaunchedEffect(info) {
        cardScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow
            )
        )
    }
    LaunchedEffect(info, replayTrigger) {
        sealScale.snapTo(0.38f)
        delay(80L)
        sealScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.48f,
                stiffness = 280f
            )
        )
    }

    // Play bundled stereo golden coin shower chime + follow-up staggered falling coin clinks
    LaunchedEffect(info, replayTrigger) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        audioPlayer.playMainCelebrationChime()
        // Sync subtle individual metallic coin rings as trailing coins finish showering
        val trailingClinks = listOf(
            Triple(2750L, 0.58f to 0.36f, 0.92f),
            Triple(420L, 0.34f to 0.56f, 1.14f),
            Triple(510L, 0.46f to 0.46f, 1.24f),
            Triple(640L, 0.28f to 0.42f, 0.86f),
            Triple(720L, 0.38f to 0.24f, 1.06f)
        )
        for ((waitMs, stereoVol, pitch) in trailingClinks) {
            delay(waitMs)
            if (!isActive) break
            audioPlayer.playSingleCoinClink(
                leftVol = stereoVol.first,
                rightVol = stereoVol.second,
                pitch = pitch
            )
        }
    }

    // 60fps particle animation clock (loops gently after 4.6s so golden coins keep showering subtly)
    LaunchedEffect(info, replayTrigger) {
        elapsedSec = 0f
        var startNanos = -1L
        while (isActive) {
            withFrameNanos { frameNanos ->
                if (startNanos < 0L) startNanos = frameNanos
                val raw = (frameNanos - startNanos) / 1_000_000_000f
                elapsedSec = if (raw <= 4.4f) raw else 1.4f + ((raw - 4.4f) % 3.0f)
            }
        }
    }

    DisposableEffect(audioPlayer) {
        onDispose {
            audioPlayer.release()
        }
    }

    val formattedAmount = remember(info.totalAmount) {
        "₹" + String.format(Locale.US, "%,.0f", info.totalAmount)
    }

    Dialog(
        onDismissRequest = onViewOrders,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xD91A0D33),
                            Color(0xE6220B3D),
                            Color(0xE0140A29)
                        )
                    )
                )
                .testTag("order_confirmed_coins_popup"),
            contentAlignment = Alignment.Center
        ) {
            // Back layer: ambient radial burst glow behind the celebration card
            Canvas(modifier = Modifier.fillMaxSize()) {
                val glowRadius = size.minDimension * 0.65f * haloScale
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            CoinBrightGold.copy(alpha = 0.28f),
                            BazaarMagenta.copy(alpha = 0.16f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.36f),
                        radius = glowRadius
                    ),
                    radius = glowRadius,
                    center = Offset(size.width * 0.5f, size.height * 0.36f)
                )
            }

            // Center Celebration Card
            Surface(
                modifier = Modifier
                    .padding(horizontal = 22.dp)
                    .widthIn(max = 390.dp)
                    .fillMaxWidth()
                    .scale(cardScale.value)
                    .alpha(cardAlpha.value),
                shape = RoundedCornerShape(30.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = 2.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            CoinLightHighlight,
                            CoinBrightGold,
                            BazaarMagenta,
                            BazaarRoyalPurple
                        )
                    )
                ),
                shadowElevation = 20.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Header brand chip + replay sound button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = BazaarRoyalPurple.copy(alpha = 0.10f),
                            border = BorderStroke(1.dp, BazaarRoyalPurple.copy(alpha = 0.25f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ShoppingBag,
                                    contentDescription = null,
                                    tint = BazaarRoyalPurple,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "NB Shop",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = BazaarRoyalPurple
                                )
                            }
                        }

                        IconButton(
                            onClick = { replayTrigger += 1 },
                            modifier = Modifier
                                .testTag("replay_order_sound_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(CoinBrightGold.copy(alpha = 0.22f))
                                    .border(1.dp, CoinRichGold.copy(alpha = 0.6f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VolumeUp,
                                    contentDescription = "Replay confirmation sound and coins",
                                    tint = CoinDeepGold,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Pulsing Golden Ring + Verified Checkmark Seal
                    Box(
                        modifier = Modifier.size(104.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(98.dp)
                                .scale(haloScale)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            CoinBrightGold.copy(alpha = 0.42f),
                                            CoinRichGold.copy(alpha = 0.08f)
                                        )
                                    )
                                )
                        )
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .scale(sealScale.value)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            Color(0xFF1EA853),
                                            BazaarRatingGreen
                                        )
                                    )
                                )
                                .border(3.5.dp, CoinBrightGold, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Order confirmed checkmark",
                                tint = Color.White,
                                modifier = Modifier.size(44.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Golden Celebration Coins Ribbon (tap to replay coins + sound!)
                    Surface(
                        onClick = { replayTrigger += 1 },
                        shape = RoundedCornerShape(50),
                        color = Color(0xFFFFF6D6),
                        border = BorderStroke(1.2.dp, CoinRichGold.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .scale(1f + badgeShimmer * 0.5f)
                            .testTag("golden_coin_banner_replay")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MonetizationOn,
                                contentDescription = null,
                                tint = CoinRichGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Golden Coin Celebration!",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF8C4E00)
                            )
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = BazaarMagenta,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }

                    if (isMuted) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Media volume muted hai — volume badhayein coins ki awaaz ke liye",
                            style = MaterialTheme.typography.labelSmall,
                            color = CoinDeepGold,
                            textAlign = TextAlign.Center
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Order Confirmed!",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.4).sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "Aapka NB Shop order confirm ho gaya hai!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Order Summary Card
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = info.summaryTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = BazaarRoyalPurple.copy(alpha = 0.12f)
                                ) {
                                    Text(
                                        text = if (info.orderCount > 1) {
                                            "${info.orderCount} Orders · ${info.itemCount} Qty"
                                        } else {
                                            "Qty ${info.itemCount}"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = BazaarRoyalPurple,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = BazaarRatingGreen.copy(alpha = 0.13f)
                                ) {
                                    Text(
                                        text = info.paymentMethodLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = BazaarRatingGreen,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Order Total",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = formattedAmount,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = BazaarDeepPurple
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Primary & Secondary CTAs (both >= 48.dp)
                    Button(
                        onClick = onViewOrders,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("order_popup_view_orders_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BazaarRoyalPurple,
                            contentColor = Color.White
                        )
                    ) {
                        Text(
                            text = "View My Orders",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = onContinueShopping,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("order_popup_continue_shopping_button"),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.2.dp, BazaarMagenta.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = "Continue Shopping",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = BazaarMagenta
                        )
                    }
                }
            }

            // Foreground Layer: 68 animated glossy golden coins + 36 sparkles bursting & raining over the screen
            Canvas(modifier = Modifier.fillMaxSize()) {
                val width = size.width
                val height = size.height
                val densityScale = density

                // Sparkles & confetti ribbons
                sparkles.forEach { sp ->
                    val t = elapsedSec - sp.delaySec
                    if (t < 0f) return@forEach
                    val xNorm = sp.originXFraction + sp.velocityX * t + sin(t * 3.5f + sp.phase) * 0.015f
                    val yNorm = sp.originYFraction + sp.velocityY * t + 0.14f * t * t
                    if (yNorm > 1.08f || xNorm < -0.1f || xNorm > 1.1f) return@forEach
                    val fadeIn = (t / 0.12f).coerceIn(0f, 1f)
                    val fadeOut = (1f - ((yNorm - 0.80f) / 0.25f)).coerceIn(0f, 1f)
                    val twinkle = 0.65f + 0.35f * sin(t * 10f + sp.phase)
                    val alpha = fadeIn * fadeOut * twinkle
                    val cx = xNorm * width
                    val cy = yNorm * height
                    val sizePx = sp.sizeDp * densityScale
                    if (sp.isRibbon) {
                        withTransform({
                            translate(left = cx, top = cy)
                            rotate(degrees = t * sp.rotationSpeed)
                        }) {
                            drawRoundRect(
                                color = sp.color.copy(alpha = alpha),
                                topLeft = Offset(-sizePx * 0.32f, -sizePx * 0.8f),
                                size = Size(sizePx * 0.64f, sizePx * 1.6f)
                            )
                        }
                    } else {
                        drawSparkleStar(
                            center = Offset(cx, cy),
                            radiusPx = sizePx,
                            color = sp.color,
                            rotationDeg = t * sp.rotationSpeed * 0.5f,
                            alpha = alpha
                        )
                    }
                }

                // Golden Coins (Burst fountain + cascading shower)
                coins.forEach { coin ->
                    val t = elapsedSec - coin.delaySec
                    if (t < 0f) return@forEach

                    val xNorm: Float
                    val yNorm: Float
                    val alpha: Float

                    if (coin.isBurst) {
                        val drag = (1f - exp(-1.1f * t)) / 1.1f
                        xNorm = coin.originXFraction + coin.velocityX * drag +
                            sin(t * coin.swayFreq + coin.spinPhase) * coin.swayAmp
                        yNorm = coin.originYFraction + coin.velocityY * drag + 0.85f * t * t
                        if (yNorm > 1.12f || xNorm < -0.15f || xNorm > 1.15f) return@forEach
                        val fadeIn = (t / 0.08f).coerceIn(0f, 1f)
                        val fadeOut = (1f - ((yNorm - 0.82f) / 0.28f)).coerceIn(0f, 1f)
                        alpha = fadeIn * fadeOut * coin.depthAlpha
                    } else {
                        xNorm = coin.originXFraction + coin.velocityX * t +
                            sin(t * coin.swayFreq + coin.spinPhase) * coin.swayAmp
                        yNorm = coin.originYFraction + coin.velocityY * t + 0.14f * t * t
                        if (yNorm > 1.10f) return@forEach
                        val fadeIn = ((yNorm + 0.08f) / 0.14f).coerceIn(0f, 1f)
                        val fadeOut = (1f - ((yNorm - 0.85f) / 0.25f)).coerceIn(0f, 1f)
                        alpha = fadeIn * fadeOut * coin.depthAlpha
                    }

                    val flipFactor = cos(t * coin.spinSpeed + coin.spinPhase)
                    drawGoldenCoin(
                        center = Offset(xNorm * width, yNorm * height),
                        radiusPx = coin.radiusDp * densityScale,
                        flipFactor = flipFactor,
                        tiltDeg = coin.tiltDeg + sin(t * 2.5f + coin.spinPhase) * 14f,
                        alpha = alpha,
                        showStar = coin.showStar
                    )
                }
            }
        }
    }
}

// Keep BazaarGoldStar referenced cleanly in celebration styling if needed
@Suppress("unused")
private val CelebrationGoldAccent = BazaarGoldStar
