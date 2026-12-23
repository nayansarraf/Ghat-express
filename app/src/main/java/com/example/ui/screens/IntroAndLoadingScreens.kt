package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.BiomeStyle
import com.example.game.CargoType
import com.example.game.GameCatalog
import com.example.game.WeatherPreset
import com.example.ui.components.rememberAsyncDrawableBitmap
import com.example.ui.theme.CastIronGlass
import com.example.ui.theme.DevanagariFontFamily
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.GoldenMarigold
import com.example.ui.theme.GoldenMarigoldBright
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.MonsoonSlateDeep
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.SandstoneDusk
import com.example.ui.theme.SandstoneMist
import com.example.ui.theme.TarnishedBrass
import com.example.ui.theme.TerracottaSandstone
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class RouteLoadRequest(
    val title: String,
    val subtitle: String,
    val biome: BiomeStyle,
    val weather: WeatherPreset,
    val cargo: CargoType,
    val altitudeLabel: String
)

private val LoadingGreetings = listOf(
    "शुभ यात्रा • Safe Journey",
    "सफर सुखद हो • Clear Roads Ahead",
    "धीरे चलें, सुरक्षित पहुँचें",
    "भारत निर्मित • PROUDLY MADE IN INDIA"
)

private val ScienceTips = listOf(
    "Use LOW gear & Retarder on steep descents — friction brakes overheat and fade!",
    "Lugging high gear uphill wastes diesel, blows soot, and boils radiator coolant.",
    "Monsoon rain & mud oxidize exposed steel. Wash off rust at Mistry Yards!",
    "High passes like Spiti have thinner air — engines breathe softer and water boils sooner.",
    "Hot cutting chai at Sharma Ji Dhaba restores driver focus and sharpens reactions.",
    "Turn on BEAM and WIPERS in dense fog or rain to reduce eye strain and stay alert.",
    "Wheelspin in mud wears out rubber treads. Lock your DIFF to save tires and grip!",
    "Early air-horn blasts startle cattle and signal autos to pull aside safely."
)

/**
 * Staged 3-Act Cinematic Launch Intro:
 * Act 1 (0–2.1s): Engraved rotating brass Bharat Parivahan seal & golden glint.
 * Act 2 (2.1–4.4s): Golden-hour ghat vista reveal, drifting mist, petals & headlamp sweep.
 * Act 3 (4.4s+): Embossed GHAT EXPRESS title lockup & breathing START JOURNEY CTA.
 */
@Composable
fun CinematicIntroScreen(
    onEnterHub: () -> Unit,
    onPlayEntryChime: () -> Unit
) {
    val timeline = remember { Animatable(0f) }
    val inf = rememberInfiniteTransition(label = "intro_loop")
    val sealSpin by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(22000, easing = LinearEasing)), label = "spin")
    val ambientTick by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Restart), label = "amb")
    val pulse by inf.animateFloat(0.92f, 1.04f, infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "pulse")

    LaunchedEffect(Unit) {
        onPlayEntryChime()
        timeline.animateTo(1f, animationSpec = tween(durationMillis = 5200, easing = LinearEasing))
    }

    val t = timeline.value
    val stage1Alpha = when {
        t < 0.08f -> t / 0.08f
        t < 0.36f -> 1f
        t < 0.48f -> (0.48f - t) / 0.12f
        else -> 0f
    }.coerceIn(0f, 1f)

    val stage2Alpha = ((t - 0.34f) / 0.22f).coerceIn(0f, 1f)
    val titleAlpha = ((t - 0.62f) / 0.22f).coerceIn(0f, 1f)
    val ctaVisible = t >= 0.78f

    val context = LocalContext.current
    val logoBitmap by rememberAsyncDrawableBitmap(context.resources, R.drawable.ic_ghat_logo_v3, maxLongEdge = 320)
    val vistaBitmap by rememberAsyncDrawableBitmap(context.resources, R.drawable.img_vista_sandstone, maxLongEdge = 1280)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MonsoonSlateDeep)
    ) {
        // ACT 2 & 3: Panoramic golden-hour ghat viaduct vista (pre-decoded asynchronously off main thread)
        val vb = vistaBitmap
        if (stage2Alpha > 0.01f && vb != null) {
            Image(
                bitmap = vb,
                contentDescription = "Ghat Express golden hour vista",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(stage2Alpha)
                    .graphicsLayer {
                        val s = 1.14f - (stage2Alpha * 0.08f) + sin(ambientTick * PI * 2).toFloat() * 0.018f
                        scaleX = s
                        scaleY = s
                        translationX = (ambientTick - 0.5f) * -36f
                    }
            )

            // Sweeping headlamp cones, drifting valley mist & marigold petals
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(stage2Alpha)
            ) {
                if (size.width <= 1f || size.height <= 1f) return@Canvas
                // Warm layered sun glow (guarded radius, crisp atmospheric falloff)
                val sunR = (size.height * 0.65f).coerceAtLeast(1f)
                val sunC = Offset(size.width * 0.78f, size.height * 0.24f)
                drawCircle(Color(0x18FFD278), sunR, sunC)
                drawCircle(Color(0x28FFD278), sunR * 0.56f, sunC)

                // Sweeping convoy headlamp beam across misty viaduct
                val beamAngle = sin(ambientTick * PI * 2).toFloat() * 0.08f
                val beamOrigin = Offset(size.width * 0.14f, size.height * 0.78f)
                val beamPath = Path().apply {
                    moveTo(beamOrigin.x, beamOrigin.y)
                    lineTo(size.width * (0.85f + beamAngle), size.height * 0.34f)
                    lineTo(size.width * (0.98f + beamAngle), size.height * 0.72f)
                    close()
                }
                drawPath(
                    beamPath,
                    Brush.linearGradient(
                        listOf(Color(0x44FFE6A8), Color(0x10FFE6A8), Color.Transparent),
                        start = beamOrigin,
                        end = Offset(size.width * 0.9f, size.height * 0.55f)
                    )
                )

                // Soft drifting valley mist banks
                val mistR = (size.width * 0.26f).coerceAtLeast(1f)
                for (i in 0..3) {
                    val mx = ((ambientTick * 1.15f + i * 0.28f) % 1.4f - 0.2f) * size.width
                    val my = size.height * (0.68f + (i % 2) * 0.08f)
                    drawCircle(Color(0x16F6E8CE), mistR, Offset(mx, my))
                    drawCircle(Color(0x12F6E8CE), mistR * 0.56f, Offset(mx, my))
                }

                // Floating marigold petals & golden dust motes
                for (i in 0..22) {
                    val px = ((i * 0.173f + ambientTick * (0.09f + (i % 3) * 0.03f)) % 1f) * size.width
                    val py = ((i * 0.241f - ambientTick * (0.07f + (i % 2) * 0.04f) + 1f) % 1f) * size.height
                    val col = when (i % 3) {
                        0 -> Color(0xFFE05A2B)
                        1 -> GoldenMarigoldBright
                        else -> Color(0xFFF6E8CE)
                    }
                    drawCircle(col.copy(alpha = 0.55f), 2.5f + (i % 3) * 1.4f, Offset(px, py))
                }
            }

            // Atmospheric letterbox vignette
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xAA0C1116), Color(0x220C1116), Color(0x220C1116), Color(0xDC0C1116))
                        )
                    )
            )
        }

        // ACT 1: Studio Emblem Reveal (Bharat Parivahan)
        if (stage1Alpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF0E1217))
                    .alpha(stage1Alpha),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(modifier = Modifier.size(116.dp), contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val r = (size.minDimension * 0.45f).coerceAtLeast(1f)
                            val c = Offset(size.width / 2f, size.height / 2f)
                            val glowR = (r * 1.3f).coerceAtLeast(1f)
                            drawCircle(Color(0x18F5B841), glowR, c)
                            drawCircle(Color(0x22F5B841), glowR * 0.65f, c)
                            rotate(sealSpin, c) {
                                drawCircle(TarnishedBrass, r, c, style = Stroke(3.dp.toPx()))
                                for (i in 0 until 12) {
                                    val ang = i * 30.0 * PI / 180.0
                                    val p1 = Offset(c.x + cos(ang).toFloat() * r * 0.72f, c.y + sin(ang).toFloat() * r * 0.72f)
                                    val p2 = Offset(c.x + cos(ang).toFloat() * r * 0.94f, c.y + sin(ang).toFloat() * r * 0.94f)
                                    drawLine(GoldenMarigoldBright, p1, p2, strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                                }
                            }
                            drawCircle(GoldenMarigold, r * 0.56f, c, style = Stroke(2.dp.toPx()))
                        }
                        logoBitmap?.let { crest ->
                            Image(
                                bitmap = crest,
                                contentDescription = "Ghat Express Made in India crest",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(92.dp)
                                    .clip(CircleShape)
                                    .border(2.dp, GoldenMarigoldBright, CircleShape)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "भारत परिवहन",
                        fontFamily = DevanagariFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp,
                        color = GoldenMarigoldBright,
                        letterSpacing = 3.sp
                    )
                    Text(
                        text = "BHARAT PARIVAHAN • EST. 1968",
                        fontFamily = DisplayFontFamily,
                        fontSize = 13.sp,
                        color = SandstoneMist,
                        letterSpacing = 4.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    // Subtle golden glint sweep bar
                    Box(
                        modifier = Modifier
                            .width(180.dp)
                            .height(2.dp)
                            .clip(RoundedCornerShape(1.dp))
                            .background(TarnishedBrass.copy(alpha = 0.25f))
                    ) {
                        val glint = ((t / 0.4f).coerceIn(0f, 1f))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(glint)
                                .height(2.dp)
                                .background(Brush.horizontalGradient(listOf(TerracottaSandstone, GoldenMarigoldBright)))
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "PRESENTS",
                        fontSize = 10.sp,
                        color = SandstoneMist.copy(alpha = 0.72f),
                        letterSpacing = 4.sp
                    )
                }
            }
        }

        // ACT 3: Grand Title Lockup & Ready CTA
        if (titleAlpha > 0.01f) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .alpha(titleAlpha)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier
                        .background(CastIronGlass, RoundedCornerShape(20.dp))
                        .border(1.dp, TarnishedBrass, RoundedCornerShape(20.dp))
                        .padding(horizontal = 16.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(
                        modifier = Modifier.width(14.dp).height(10.dp).clip(RoundedCornerShape(2.dp)),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(Modifier.fillMaxWidth().height(3.dp).background(Color(0xFFFF9933)))
                        Box(Modifier.fillMaxWidth().height(4.dp).background(Color(0xFFFFFFFF)))
                        Box(Modifier.fillMaxWidth().height(3.dp).background(Color(0xFF138808)))
                    }
                    Text(
                        text = "भारत निर्मित • PROUDLY MADE IN INDIA",
                        fontFamily = DevanagariFontFamily,
                        color = GoldenMarigoldBright,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.4.sp
                    )
                    Box(
                        modifier = Modifier
                            .background(GoldenMarigold.copy(alpha = 0.22f), RoundedCornerShape(10.dp))
                            .border(1.dp, GoldenMarigoldBright.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "EARLY DEMO",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = GoldenMarigoldBright,
                            letterSpacing = 1.1.sp
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "घाट एक्सप्रेस",
                    fontFamily = DevanagariFontFamily,
                    color = GoldenMarigoldBright,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "GHAT EXPRESS",
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 54.sp,
                    letterSpacing = 6.sp,
                    color = ParchmentCream,
                    textAlign = TextAlign.Center
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(Modifier.width(44.dp).height(1.5.dp).background(GoldenMarigold))
                    Text(
                        text = "HIGHWAY & MOUNTAIN TRANSPORT SIMULATOR",
                        color = SandstoneMist,
                        fontSize = 11.sp,
                        letterSpacing = 2.6.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Box(Modifier.width(44.dp).height(1.5.dp).background(GoldenMarigold))
                }
                Spacer(modifier = Modifier.height(26.dp))

                AnimatedVisibility(visible = ctaVisible, enter = fadeIn(tween(500)), exit = fadeOut()) {
                    Button(
                        onClick = onEnterHub,
                        colors = ButtonDefaults.buttonColors(containerColor = GoldenMarigold, contentColor = SandstoneDusk),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .height(56.dp)
                            .width(248.dp)
                            .graphicsLayer {
                                scaleX = pulse
                                scaleY = pulse
                            }
                            .testTag("intro_start_journey_button")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "START JOURNEY",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp
                        )
                    }
                }
            }
        }

        // Discreet Skip button during Acts 1–2
        if (!ctaVisible) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(18.dp)
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(CastIronGlass)
                    .border(1.dp, TarnishedBrass.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                    .clickable(onClick = onEnterHub)
                    .padding(horizontal = 16.dp)
                    .testTag("intro_skip_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("SKIP", color = ParchmentCream, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Skip intro", tint = GoldenMarigoldBright, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

/**
 * Themed Highway Loading Screen shown before every Story Chapter or Free Drive run.
 */
@Composable
fun HighwayLoadingScreen(
    request: RouteLoadRequest,
    progress: Float,
    statusLabel: String
) {
    var tipIndex by remember(request.title) {
        mutableIntStateOf((System.currentTimeMillis() / 1000L).toInt().mod(ScienceTips.size))
    }
    var greetingIndex by remember(request.title) {
        mutableIntStateOf((System.currentTimeMillis() / 500L).toInt().mod(LoadingGreetings.size))
    }
    val inf = rememberInfiniteTransition(label = "load_truck")
    val wheelRot by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(700, easing = LinearEasing)), label = "wheel")
    val bumpPhase by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(900, easing = LinearEasing)), label = "bump")

    LaunchedEffect(request.title) {
        while (true) {
            delay(1800L)
            tipIndex = (tipIndex + 1) % ScienceTips.size
            greetingIndex = (greetingIndex + 1) % LoadingGreetings.size
        }
    }

    val context = LocalContext.current
    val backdropBitmap by rememberAsyncDrawableBitmap(
        resources = context.resources,
        resId = GameCatalog.backdropForBiome(request.biome),
        maxLongEdge = 1080
    )

    Box(modifier = Modifier.fillMaxSize().background(MonsoonSlateDeep)) {
        backdropBitmap?.let { bmp ->
            Image(
                bitmap = bmp,
                contentDescription = request.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 1.06f
                        scaleY = 1.06f
                    }
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xD80B1016), Color(0xBB0E1318), Color(0xF00B1016))
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 36.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top route header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = LoadingGreetings[greetingIndex],
                        fontFamily = DevanagariFontFamily,
                        color = GoldenMarigoldBright,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = request.title.uppercase(),
                        fontFamily = DisplayFontFamily,
                        color = ParchmentCream,
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp,
                        letterSpacing = 2.4.sp
                    )
                    Text(
                        text = "${request.subtitle} • ${request.altitudeLabel} • ${request.weather.shortLabel} • ${request.cargo.label}",
                        color = SandstoneMist,
                        fontSize = 12.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .background(CastIronGlass, RoundedCornerShape(12.dp))
                        .border(1.dp, TarnishedBrass, RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "${(progress * 100).toInt()}%",
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = GoldenMarigoldBright
                    )
                }
            }

            // Center animated cruising truck silhouette along elevation curve
            Canvas(modifier = Modifier.fillMaxWidth().height(92.dp)) {
                val roadY = size.height * 0.78f
                val path = Path()
                for (i in 0..48) {
                    val t = i / 48f
                    val x = t * size.width
                    val y = roadY - sin(t * PI * 3.0 + bumpPhase * 0.5).toFloat() * 8f
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path, TarnishedBrass.copy(alpha = 0.65f), style = Stroke(3.dp.toPx()))

                // Truck cruising proportionally across the highway bar
                val tx = size.width * (0.08f + progress.coerceIn(0f, 1f) * 0.80f)
                val ty = roadY - sin((tx / size.width) * PI * 3.0 + bumpPhase * 0.5).toFloat() * 8f
                val bounce = sin(bumpPhase * PI * 2.0).toFloat() * 2f

                // Warm headlight beam
                val cone = Path().apply {
                    moveTo(tx + 44f, ty - 22f + bounce)
                    lineTo(tx + 170f, ty - 44f)
                    lineTo(tx + 170f, ty + 2f)
                    close()
                }
                drawPath(cone, Brush.horizontalGradient(listOf(Color(0x55FFE699), Color.Transparent), tx + 44f, tx + 170f))

                // Exhaust puff dots
                for (p in 0..3) {
                    val ex = tx - 52f - ((bumpPhase * 42f + p * 16f) % 62f)
                    val ey = ty - 40f - p * 4f
                    drawCircle(Color(0x66D6C7B2), 3f + p * 2.2f, Offset(ex, ey))
                }

                // Cargo bed + painted cab silhouette
                drawRect(Color(0xFFC44536), Offset(tx - 46f, ty - 42f + bounce), Size(64f, 28f))
                drawRect(GoldenMarigold, Offset(tx - 46f, ty - 46f + bounce), Size(64f, 5f))
                drawRect(Color(0xFFE89D3C), Offset(tx + 20f, ty - 38f + bounce), Size(26f, 24f))
                drawRect(Color(0xFF9AC5DC), Offset(tx + 30f, ty - 34f + bounce), Size(13f, 10f))
                drawRect(Color(0xFF1F242B), Offset(tx - 48f, ty - 14f + bounce), Size(96f, 6f))

                // Spinning wheels
                listOf(tx - 32f, tx - 14f, tx + 32f).forEach { wx ->
                    val center = Offset(wx, ty - 7f)
                    drawCircle(Color(0xFF15181C), 9.5f, center)
                    rotate(wheelRot, center) {
                        drawLine(GoldenMarigoldBright, Offset(wx - 5f, ty - 7f), Offset(wx + 5f, ty - 7f), 2f)
                        drawLine(GoldenMarigoldBright, Offset(wx, ty - 12f), Offset(wx, ty - 2f), 2f)
                    }
                }
            }

            // Bottom brass milestone progress bar + practical science tip
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color(0x88151A20))
                        .border(1.dp, TarnishedBrass, RoundedCornerShape(5.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress.coerceIn(0.02f, 1f))
                            .height(10.dp)
                            .background(Brush.horizontalGradient(listOf(TerracottaSandstone, GoldenMarigold, GoldenMarigoldBright)))
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = statusLabel.uppercase(),
                        fontFamily = MonoFontFamily,
                        color = GoldenMarigold,
                        fontSize = 11.sp,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "TIP: ${ScienceTips[tipIndex]}",
                        color = ParchmentCream.copy(alpha = 0.9f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(start = 18.dp)
                    )
                }
            }
        }
    }
}
