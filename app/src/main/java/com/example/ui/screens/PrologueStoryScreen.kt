package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.GameCatalog
import com.example.game.ProloguePage
import com.example.ui.components.rememberAsyncDrawableBitmap
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.delay

/**
 * High-contrast black-and-white newspaper / graphic-novel visual story played page-by-page
 * for both the opening Origin Prologue and every individual chapter briefing (CH 1..20).
 */
@Composable
fun PrologueStoryScreen(
    pages: List<ProloguePage> = GameCatalog.prologuePages,
    ctaLabel: String = "BEGIN JOURNEY",
    headerBadge: String? = null,
    onPageTurn: () -> Unit,
    onFinish: () -> Unit
) {
    val safePages = pages.ifEmpty { GameCatalog.prologuePages }
    var pageIndex by remember(safePages) { mutableIntStateOf(0) }
    val currentPage = safePages[pageIndex.coerceIn(0, safePages.lastIndex)]
    val isLast = pageIndex == safePages.lastIndex

    BackHandler {
        if (pageIndex > 0) {
            pageIndex--
            onPageTurn()
        } else {
            onFinish()
        }
    }

    // Pure grayscale ink color matrix for dramatic monochrome cohesion
    val bwFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }

    // Typewriter reveal per page
    var revealedChars by remember(pageIndex) { mutableIntStateOf(0) }
    var textDone by remember(pageIndex) { mutableStateOf(false) }
    LaunchedEffect(pageIndex) {
        revealedChars = 0
        textDone = false
        val len = currentPage.narration.length
        while (revealedChars < len) {
            revealedChars = (revealedChars + 3).coerceAtMost(len)
            delay(18L)
        }
        textDone = true
    }

    // Slow moody cinema drift + subtle silver film grain & rain streaks
    val infinite = rememberInfiniteTransition(label = "prologue_drift")
    val drift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(12000, easing = LinearEasing), RepeatMode.Reverse),
        label = "drift"
    )
    val grainClock by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "grain"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF050505))
            .clickable {
                if (!textDone) {
                    revealedChars = currentPage.narration.length
                    textDone = true
                }
            }
    ) {
        // Full-bleed monochrome ink illustration with page slide/fade transition
        AnimatedContent(
            targetState = currentPage,
            transitionSpec = {
                (fadeIn(tween(420)) + slideInHorizontally(tween(420)) { it / 12 }) togetherWith
                    (fadeOut(tween(320)) + slideOutHorizontally(tween(320)) { -it / 12 })
            },
            label = "prologue_page"
        ) { page ->
            val context = LocalContext.current
            val storyBmp by rememberAsyncDrawableBitmap(context.resources, page.imageRes, maxLongEdge = 1080)
            val bmp = storyBmp
            if (bmp != null) {
                Image(
                    bitmap = bmp,
                    contentDescription = page.title,
                    contentScale = ContentScale.Crop,
                    colorFilter = bwFilter,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val s = 1.03f + drift * 0.06f
                            scaleX = s
                            scaleY = s
                            translationX = (drift - 0.5f) * -22f
                        }
                )
            } else {
                Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0A0A0A)))
            }
        }

        // Atmospheric film scratches, grain specks & soft vignette
        Canvas(modifier = Modifier.fillMaxSize()) {
            for (i in 0..22) {
                val fx = (((i * 0.193f) + grainClock * 0.08f) % 1f) * size.width
                val fy = (((i * 0.311f) + grainClock * 0.92f) % 1f) * size.height
                drawLine(
                    color = Color(0x16FFFFFF),
                    start = Offset(fx, fy),
                    end = Offset(fx - 4f, fy + 26f),
                    strokeWidth = 1f
                )
            }
            for (i in 0..34) {
                val gx = (((i * 0.137f) + grainClock * 0.71f) % 1f) * size.width
                val gy = (((i * 0.271f) + grainClock * 0.43f) % 1f) * size.height
                drawCircle(
                    color = if (i % 2 == 0) Color(0x12FFFFFF) else Color(0x18000000),
                    radius = 1.2f + (i % 3) * 0.6f,
                    center = Offset(gx, gy)
                )
            }
            // Subtle aged newspaper fold creases & print registration marks
            drawLine(
                color = Color(0x14FFFFFF),
                start = Offset(0f, size.height * 0.5f),
                end = Offset(size.width, size.height * 0.5f),
                strokeWidth = 1.5f
            )
            drawLine(
                color = Color(0x1C000000),
                start = Offset(0f, size.height * 0.5f + 2f),
                end = Offset(size.width, size.height * 0.5f + 2f),
                strokeWidth = 2f
            )
            drawLine(
                color = Color(0x0EFFFFFF),
                start = Offset(size.width * 0.5f, 0f),
                end = Offset(size.width * 0.5f, size.height),
                strokeWidth = 1f
            )
            val mark = 16f
            val inset = 22f
            // Double editorial hairlines under top masthead area
            drawLine(Color(0x28FFFFFF), Offset(inset * 1.4f, inset * 3.1f), Offset(size.width - inset * 1.4f, inset * 3.1f), 1f)
            drawLine(Color(0x18FFFFFF), Offset(inset * 1.4f, inset * 3.1f + 4f), Offset(size.width - inset * 1.4f, inset * 3.1f + 4f), 0.7f)
            // Corner print crop marks
            drawLine(Color(0x38FFFFFF), Offset(inset, inset), Offset(inset + mark, inset), 1.2f)
            drawLine(Color(0x38FFFFFF), Offset(inset, inset), Offset(inset, inset + mark), 1.2f)
            drawLine(Color(0x38FFFFFF), Offset(size.width - inset, inset), Offset(size.width - inset - mark, inset), 1.2f)
            drawLine(Color(0x38FFFFFF), Offset(size.width - inset, inset), Offset(size.width - inset, inset + mark), 1.2f)
            drawLine(Color(0x38FFFFFF), Offset(inset, size.height - inset), Offset(inset + mark, size.height - inset), 1.2f)
            drawLine(Color(0x38FFFFFF), Offset(inset, size.height - inset), Offset(inset, size.height - inset - mark), 1.2f)
            drawLine(Color(0x38FFFFFF), Offset(size.width - inset, size.height - inset), Offset(size.width - inset - mark, size.height - inset), 1.2f)
            drawLine(Color(0x38FFFFFF), Offset(size.width - inset, size.height - inset), Offset(size.width - inset, size.height - inset - mark), 1.2f)
        }

        // Heavy dark editorial ink vignette for crisp white typography readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0xBB000000),
                        0.28f to Color(0x1A000000),
                        0.60f to Color(0x44000000),
                        1.0f to Color(0xF5000000)
                    )
                )
        )

        // Framed graphic-novel border line
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(14.dp)
                .border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(8.dp))
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            // Top bar: Chapter Stamp + Page Counter + Skip
            Row(
                modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .background(Color(0xB8000000), RoundedCornerShape(4.dp))
                        .border(0.8.dp, Color(0x66FFFFFF), RoundedCornerShape(4.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(Color.White))
                    Text(
                        text = headerBadge ?: currentPage.chapterStamp,
                        fontFamily = MonoFontFamily,
                        fontSize = 10.sp,
                        letterSpacing = 1.4.sp,
                        color = Color(0xFFE6E6E6),
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "PAGE ${currentPage.pageNumber} OF ${safePages.size}",
                        fontFamily = MonoFontFamily,
                        fontSize = 10.sp,
                        color = Color(0xFFBDBDBD),
                        letterSpacing = 1.2.sp
                    )
                    Text(
                        text = "SKIP",
                        fontFamily = MonoFontFamily,
                        fontSize = 11.sp,
                        color = Color(0xFFD6D6D6),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .border(0.8.dp, Color(0x66FFFFFF), RoundedCornerShape(4.dp))
                            .clickable(onClick = onFinish)
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("prologue_skip_button")
                    )
                }
            }

            // Bottom narrative panel & page controls
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xC8080808), RoundedCornerShape(8.dp))
                        .border(0.8.dp, Color(0x44FFFFFF), RoundedCornerShape(8.dp))
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = currentPage.title.uppercase(),
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 21.sp,
                        letterSpacing = 2.4.sp,
                        color = Color.White
                    )
                    Text(
                        text = currentPage.narration.take(revealedChars),
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        fontStyle = FontStyle.Italic,
                        color = Color(0xFFE0E0E0)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Page indicator pips
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        safePages.forEachIndexed { idx, _ ->
                            Box(
                                modifier = Modifier
                                    .width(if (idx == pageIndex) 26.dp else 8.dp)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(if (idx == pageIndex) Color.White else Color(0x55FFFFFF))
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (pageIndex > 0) {
                            OutlinedButton(
                                onClick = {
                                    pageIndex--
                                    onPageTurn()
                                },
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x99FFFFFF)),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("PREV", color = Color.White, fontFamily = MonoFontFamily, fontSize = 12.sp)
                            }
                        }

                        Button(
                            onClick = {
                                if (!textDone) {
                                    revealedChars = currentPage.narration.length
                                    textDone = true
                                } else if (isLast) {
                                    onFinish()
                                } else {
                                    pageIndex++
                                    onPageTurn()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.height(48.dp).testTag("prologue_next_button")
                        ) {
                            Text(
                                text = when {
                                    !textDone -> "READ ALL"
                                    isLast -> ctaLabel
                                    else -> "NEXT PAGE"
                                },
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                letterSpacing = 1.6.sp
                            )
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}
