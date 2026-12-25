package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import com.example.R
import com.example.data.RouteCheckpoint
import com.example.data.local.PlayerProfileEntity
import com.example.game.GameCatalog
import com.example.ui.components.rememberAsyncDrawableBitmap
import com.example.ui.components.rememberAsyncFileBitmap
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
import kotlin.math.sin

@Composable
fun IntroHubScreen(
    profile: PlayerProfileEntity,
    completedChapters: Int,
    onContinueStory: () -> Unit,
    onOpenStory: () -> Unit,
    onOpenFreeDrive: () -> Unit,
    onOpenGarage: () -> Unit,
    onOpenArtStudio: () -> Unit,
    onOpenTutorial: () -> Unit,
    onToggleMute: () -> Unit,
    onOpenSettings: () -> Unit,
    nextChapterId: Int = 1,
    savedCheckpoint: RouteCheckpoint? = null,
    onResumeCheckpoint: () -> Unit = {}
) {
    val context = LocalContext.current
    val activeTruck = GameCatalog.getTruck(profile.selectedTruckId)
    val hubCustomBackdrop by rememberAsyncFileBitmap(profile.activeHubBackdropPath, maxLongEdge = 1280)
    val heroFallbackBackdrop by rememberAsyncDrawableBitmap(context.resources, R.drawable.img_hero_viaduct, maxLongEdge = 1280)

    val infinite = rememberInfiniteTransition(label = "intro_drift")
    val cameraDrift by infinite.animateFloat(0f, 1f, infiniteRepeatable(tween(18000, easing = LinearEasing), RepeatMode.Reverse), label = "drift")
    val mistPhase by infinite.animateFloat(0f, 1f, infiniteRepeatable(tween(11000, easing = LinearEasing), RepeatMode.Restart), label = "mist")

    Box(Modifier.fillMaxSize().background(MonsoonSlateDeep)) {
        val bgModifier = Modifier.fillMaxSize().graphicsLayer {
            val s = 1.04f + cameraDrift * 0.08f
            scaleX = s; scaleY = s
            translationX = (cameraDrift - 0.5f) * -28f
            translationY = (cameraDrift - 0.5f) * -12f
        }
        val hcb = hubCustomBackdrop
        val hfb = heroFallbackBackdrop
        when {
            hcb != null -> Image(hcb, "Custom hub poster backdrop", contentScale = ContentScale.Crop, modifier = bgModifier)
            hfb != null -> Image(hfb, "Ghat Express viaduct backdrop", contentScale = ContentScale.Crop, modifier = bgModifier)
            else -> Box(bgModifier.background(MonsoonSlateDeep))
        }

        // Mist + Marigold floating dust motes (layered circles avoid per-frame gradient allocations)
        Canvas(Modifier.fillMaxSize()) {
            if (size.width <= 1f || size.height <= 1f) return@Canvas
            val mistY = size.height * 0.72f
            val mistR = (size.width * 0.28f).coerceAtLeast(1f)
            for (i in 0..3) {
                val xC = ((mistPhase + i * 0.31f) % 1.3f - 0.15f) * size.width
                val yO = sin(mistPhase * Math.PI * 2 + i).toFloat() * 14f
                drawCircle(Color(0x16F3E6CF), mistR, Offset(xC, mistY + yO))
                drawCircle(Color(0x12F3E6CF), mistR * 0.58f, Offset(xC, mistY + yO))
            }
            for (i in 0..18) {
                val px = (((i * 0.173f) + mistPhase * (0.04f + (i % 3) * 0.02f)) % 1f) * size.width
                val py = (((i * 0.289f) - mistPhase * 0.06f + 1f) % 1f) * size.height
                drawCircle((if (i % 3 == 0) Color(0xFFE05A2B) else GoldenMarigoldBright).copy(alpha = 0.26f), 2.5f + (i % 3) * 1.4f, Offset(px, py))
            }
        }

        Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Color(0xE00E1318), Color(0x990E1318), Color(0x250E1318), Color(0xCC0E1318)))))

        val hasCheckpoint = savedCheckpoint != null && savedCheckpoint.chapterId != null
        Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 24.dp, vertical = if (hasCheckpoint) 10.dp else 14.dp)) {
            Row(Modifier.fillMaxWidth().align(Alignment.TopCenter), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.background(CastIronGlass, RoundedCornerShape(22.dp)).border(1.dp, TarnishedBrass.copy(alpha = 0.72f), RoundedCornerShape(22.dp)).padding(start = 6.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_ghat_logo_v3),
                        contentDescription = "Ghat Express emblem",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(28.dp).clip(CircleShape).border(1.dp, GoldenMarigoldBright, CircleShape)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Column(
                            modifier = Modifier.width(12.dp).height(9.dp).clip(RoundedCornerShape(2.dp)),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Box(Modifier.fillMaxWidth().height(3.dp).background(Color(0xFFFF9933)))
                            Box(Modifier.fillMaxWidth().height(3.dp).background(Color(0xFFFFFFFF)))
                            Box(Modifier.fillMaxWidth().height(3.dp).background(Color(0xFF138808)))
                        }
                        Text(stringResource(R.string.brand_permit_badge), fontFamily = DevanagariFontFamily, style = MaterialTheme.typography.labelSmall, color = ParchmentCream, letterSpacing = 1.sp)
                        Box(
                            modifier = Modifier
                                .background(GoldenMarigold.copy(alpha = 0.22f), RoundedCornerShape(10.dp))
                                .border(1.dp, GoldenMarigoldBright.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.demo_badge),
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = GoldenMarigoldBright,
                                letterSpacing = 0.9.sp
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.background(CastIronGlass, RoundedCornerShape(14.dp)).border(1.dp, TarnishedBrass.copy(alpha = 0.7f), RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 7.dp)) {
                        Text("₹${profile.rupees}", fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = GoldenMarigoldBright)
                    }
                    Surface(shape = CircleShape, color = CastIronGlass, border = androidx.compose.foundation.BorderStroke(1.dp, TarnishedBrass.copy(alpha = 0.7f))) {
                        IconButton(onClick = onToggleMute) {
                            Icon(if (profile.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff, "Toggle sound", tint = ParchmentCream)
                        }
                    }
                    Surface(shape = CircleShape, color = CastIronGlass, border = androidx.compose.foundation.BorderStroke(1.dp, TarnishedBrass.copy(alpha = 0.7f))) {
                        IconButton(onClick = onOpenSettings) { Icon(Icons.Filled.Settings, "Settings", tint = ParchmentCream) }
                    }
                }
            }

            Row(Modifier.fillMaxSize().padding(top = if (hasCheckpoint) 42.dp else 52.dp, bottom = if (hasCheckpoint) 2.dp else 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1.25f), verticalArrangement = Arrangement.Center) {
                    Text(stringResource(R.string.title_hindi), fontFamily = DevanagariFontFamily, color = GoldenMarigoldBright, fontSize = if (hasCheckpoint) 16.sp else 20.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (hasCheckpoint) "GHAT EXPRESS" else "GHAT\nEXPRESS",
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (hasCheckpoint) 32.sp else 44.sp,
                        lineHeight = if (hasCheckpoint) 34.sp else 44.sp,
                        letterSpacing = if (hasCheckpoint) 2.5.sp else 4.sp,
                        color = ParchmentCream,
                        maxLines = 2
                    )
                    Spacer(Modifier.height(if (hasCheckpoint) 4.dp else 6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.width(34.dp).height(2.dp).background(GoldenMarigold))
                        Text(stringResource(R.string.title_subtitle), style = MaterialTheme.typography.titleSmall, color = SandstoneMist, letterSpacing = 2.6.sp)
                    }
                    Spacer(Modifier.height(if (hasCheckpoint) 8.dp else 12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        HubStat("TRUCK", activeTruck.name)
                        HubStat("CHAPTERS", "$completedChapters/${GameCatalog.chapters.size}")
                        HubStat("CRATES", "${profile.totalCratesDelivered}")
                    }
                    Spacer(Modifier.height(if (hasCheckpoint) 10.dp else 20.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Button(
                                onClick = onContinueStory,
                                colors = ButtonDefaults.buttonColors(containerColor = GoldenMarigold, contentColor = SandstoneDusk),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.height(if (hasCheckpoint) 48.dp else 54.dp).testTag("play_button")
                            ) {
                                Icon(Icons.Filled.PlayArrow, null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(6.dp))
                                val playLabel = when {
                                    !profile.prologueSeen -> "START JOURNEY"
                                    nextChapterId > 1 || completedChapters > 0 -> "CONTINUE CH $nextChapterId"
                                    else -> "PLAY CH 1"
                                }
                                Text(
                                    text = playLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontSize = if (hasCheckpoint) 13.sp else 14.sp,
                                    letterSpacing = 1.sp
                                )
                            }
                            if (!profile.tutorialCompleted) {
                                Button(
                                    onClick = onOpenTutorial,
                                    colors = ButtonDefaults.buttonColors(containerColor = CastIronGlass, contentColor = GoldenMarigoldBright),
                                    border = androidx.compose.foundation.BorderStroke(1.2.dp, GoldenMarigoldBright),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.height(if (hasCheckpoint) 48.dp else 54.dp).testTag("tutorial_button")
                                ) {
                                    Icon(Icons.Filled.School, null, modifier = Modifier.size(19.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("TUTORIAL", style = MaterialTheme.typography.labelLarge, fontSize = 13.sp, letterSpacing = 1.sp)
                                }
                            }
                        }
                        if (savedCheckpoint != null && savedCheckpoint.chapterId != null) {
                            Button(
                                onClick = onResumeCheckpoint,
                                colors = ButtonDefaults.buttonColors(containerColor = CastIronGlass, contentColor = ParchmentCream),
                                border = androidx.compose.foundation.BorderStroke(1.2.dp, GoldenMarigold),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(48.dp).testTag("resume_checkpoint_button")
                            ) {
                                Icon(Icons.Filled.PlayArrow, null, tint = GoldenMarigoldBright, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "RESUME CH ${savedCheckpoint.chapterId} (${savedCheckpoint.truckX.toInt()}m)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontSize = 12.sp,
                                    letterSpacing = 0.8.sp
                                )
                            }
                        }
                    }
                }

                Column(Modifier.fillMaxHeight().width(248.dp), verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)) {
                    HubDockTile("STORY (${GameCatalog.chapters.size} GHATS)", "${GameCatalog.chapters.size} Real B&W Stories & Ghats", Icons.AutoMirrored.Filled.MenuBook, GoldenMarigold, "hub_story_button", onOpenStory)
                    HubDockTile("FREE DRIVE", "${com.example.game.BiomeStyle.entries.size} Biomes, ${com.example.game.WeatherPreset.entries.size} Weathers, ${com.example.game.CargoType.entries.size} Cargos", Icons.Filled.Explore, TerracottaSandstone, "hub_free_drive_button", onOpenFreeDrive)
                    HubDockTile("FLEET & GARAGE", "${GameCatalog.trucks.size} Trucks, 12 Tunes & ${GameCatalog.paints.size} Folk Arts", Icons.Filled.Build, GoldenMarigoldBright, "hub_garage_button", onOpenGarage)
                    HubDockTile("POSTER STUDIO", "Filters, Stamps & Frames", Icons.Filled.AutoAwesome, Color(0xFF6FB3B4), "hub_studio_button", onOpenArtStudio)
                }
            }
        }
    }
}

@Composable
private fun HubStat(label: String, value: String) {
    Column {
        Text(label, fontSize = 9.sp, color = SandstoneMist, letterSpacing = 1.sp)
        Text(value, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = ParchmentCream)
    }
}

@Composable
private fun HubDockTile(title: String, subtitle: String, icon: ImageVector, accent: Color, testTag: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().height(60.dp).clip(RoundedCornerShape(14.dp)).background(CastIronGlass).border(1.dp, TarnishedBrass.copy(alpha = 0.6f), RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(horizontal = 14.dp).testTag(testTag),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(accent.copy(alpha = 0.2f)).border(1.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = accent, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = ParchmentCream, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = SandstoneMist, fontSize = 10.sp)
        }
    }
}
