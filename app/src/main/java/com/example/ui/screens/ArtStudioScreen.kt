package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.ArtCreationEntity
import com.example.data.repository.PosterEditParams
import com.example.data.repository.PosterFilter
import com.example.data.repository.PosterStamp
import java.util.Locale
import com.example.ui.components.rememberAsyncFileBitmap
import com.example.ui.theme.CastIronGlass
import com.example.ui.theme.DevanagariFontFamily
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.GoldenMarigold
import com.example.ui.theme.GoldenMarigoldBright
import com.example.ui.theme.HazardRed
import com.example.ui.theme.MonsoonSlateDeep
import com.example.ui.theme.MonsoonTealBright
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.SandstoneDusk
import com.example.ui.theme.SandstoneMist
import com.example.ui.theme.SmokedTeak
import com.example.ui.theme.SuccessJade
import com.example.ui.theme.TarnishedBrass
import kotlin.math.cos
import kotlin.math.sin

private val AspectRatios = listOf("1:1", "2:3", "3:2", "3:4", "4:3", "9:16", "16:9", "21:9")
private val ExportSizes = listOf("1K", "2K", "4K")

@Composable
fun ArtStudioScreen(
    params: PosterEditParams,
    previewBitmap: Bitmap?,
    saving: Boolean,
    notice: String?,
    bundledScenes: List<Pair<String, Int>>,
    gallery: List<ArtCreationEntity>,
    reelItem: ArtCreationEntity?,
    onBack: () -> Unit,
    onUpdateParams: ((PosterEditParams) -> PosterEditParams) -> Unit,
    onPhotoPicked: (Uri) -> Unit,
    onSavePoster: () -> Unit,
    onPinGarageBackdrop: (ArtCreationEntity) -> Unit,
    onPinHubBackdrop: (ArtCreationEntity) -> Unit,
    onDeleteCreation: (ArtCreationEntity) -> Unit,
    onOpenReel: (ArtCreationEntity) -> Unit,
    onCloseReel: () -> Unit,
    onDismissNotice: () -> Unit
) {
    BackHandler {
        if (reelItem != null) onCloseReel() else onBack()
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onPhotoPicked(uri) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(MonsoonSlateDeep, SandstoneDusk)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("studio_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = ParchmentCream)
                    }
                    Column {
                        Text(
                            text = "PRINT STUDIO",
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = ParchmentCream,
                            letterSpacing = 2.sp
                        )
                        Text(
                            text = "Heritage truck-art grading, Hindi ribbon banners & cinema reels",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SandstoneMist,
                            fontSize = 11.sp
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .background(GoldenMarigold.copy(alpha = 0.16f), RoundedCornerShape(10.dp))
                        .border(1.dp, TarnishedBrass, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Filled.Verified, contentDescription = null, tint = GoldenMarigoldBright, modifier = Modifier.size(14.dp))
                        Text(
                            text = "BHARAT PARIVAHAN • STUDIO",
                            color = ParchmentCream,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp
                        )
                    }
                }
            }

            if (notice != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CastIronGlass, RoundedCornerShape(10.dp))
                        .border(1.dp, GoldenMarigold, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(notice, color = GoldenMarigoldBright, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                    IconButton(onClick = onDismissNotice) {
                        Icon(Icons.Filled.Close, contentDescription = "Dismiss notice", tint = SandstoneMist, modifier = Modifier.size(16.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // LEFT: Controls pane
                Column(
                    modifier = Modifier
                        .weight(1.02f)
                        .fillMaxHeight()
                        .background(CastIronGlass, RoundedCornerShape(16.dp))
                        .border(1.dp, TarnishedBrass, RoundedCornerShape(16.dp))
                        .padding(10.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StudioLabel("SCENE SOURCE")
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        bundledScenes.forEach { (label, resId) ->
                            StudioPill(
                                text = label,
                                selected = params.sourceBitmap == null && params.sourceResId == resId,
                                accent = GoldenMarigold,
                                testTag = "scene_${label.lowercase().replace(" ", "_")}",
                                onClick = {
                                    onUpdateParams { it.copy(sourceResId = resId, sourceBitmap = null) }
                                }
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (params.sourceBitmap != null) MonsoonTealBright else TarnishedBrass
                            ),
                            modifier = Modifier.height(48.dp).testTag("studio_pick_photo_button")
                        ) {
                            Icon(Icons.Filled.AddPhotoAlternate, contentDescription = "Pick photo", tint = GoldenMarigoldBright, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (params.sourceBitmap != null) "CHANGE PHOTO" else "PICK PHOTO", fontSize = 10.sp, color = ParchmentCream)
                        }
                    }

                    StudioLabel("TRUCK-ART FILTER")
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PosterFilter.entries.forEach { filter ->
                            StudioPill(
                                text = filter.label,
                                selected = params.filter == filter,
                                accent = GoldenMarigoldBright,
                                testTag = "filter_${filter.id}",
                                onClick = { onUpdateParams { it.copy(filter = filter) } }
                            )
                        }
                    }

                    StudioLabel("HERITAGE STAMP SEAL")
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PosterStamp.entries.forEach { st ->
                            StudioPill(
                                text = st.label,
                                selected = params.stamp == st,
                                accent = MonsoonTealBright,
                                testTag = "stamp_${st.id}",
                                onClick = { onUpdateParams { it.copy(stamp = st) } }
                            )
                        }
                    }

                    // Sliders
                    StudioSlider(
                        label = "WARMTH",
                        value = params.warmth,
                        valueRange = -0.5f..0.8f,
                        onValueChange = { v -> onUpdateParams { it.copy(warmth = v) } }
                    )
                    StudioSlider(
                        label = "CONTRAST",
                        value = params.contrast,
                        valueRange = 0.7f..1.5f,
                        onValueChange = { v -> onUpdateParams { it.copy(contrast = v) } }
                    )
                    StudioSlider(
                        label = "SATURATION",
                        value = params.saturation,
                        valueRange = 0f..1.8f,
                        onValueChange = { v -> onUpdateParams { it.copy(saturation = v) } }
                    )
                    StudioSlider(
                        label = "BRIGHTNESS",
                        value = params.brightness,
                        valueRange = -40f..40f,
                        onValueChange = { v -> onUpdateParams { it.copy(brightness = v) } }
                    )
                    StudioSlider(
                        label = "MIST HAZE",
                        value = params.mistHaze,
                        valueRange = 0f..0.6f,
                        onValueChange = { v -> onUpdateParams { it.copy(mistHaze = v) } }
                    )
                    StudioSlider(
                        label = "VIGNETTE",
                        value = params.vignetteStrength,
                        valueRange = 0f..1f,
                        onValueChange = { v -> onUpdateParams { it.copy(vignetteStrength = v) } }
                    )

                    StudioLabel("HINDI / ENGLISH RIBBON SLOGAN")
                    OutlinedTextField(
                        value = params.sloganText,
                        onValueChange = { txt -> onUpdateParams { it.copy(sloganText = txt.take(36)) } },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = ParchmentCream,
                            fontFamily = DevanagariFontFamily
                        ),
                        placeholder = { Text("HORN OK PLEASE • शुभ लाभ", color = SandstoneMist.copy(alpha = 0.7f)) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldenMarigold,
                            unfocusedBorderColor = TarnishedBrass.copy(alpha = 0.6f),
                            focusedTextColor = ParchmentCream,
                            unfocusedTextColor = ParchmentCream
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("studio_slogan_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Marigold & Brass Frame", color = ParchmentCream, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Text("Hand-painted truck-art corner blossoms", color = SandstoneMist, fontSize = 10.sp)
                        }
                        Switch(
                            checked = params.marigoldFrame,
                            onCheckedChange = { checked -> onUpdateParams { it.copy(marigoldFrame = checked) } },
                            colors = SwitchDefaults.colors(checkedThumbColor = GoldenMarigoldBright, checkedTrackColor = GoldenMarigold.copy(alpha = 0.45f)),
                            modifier = Modifier.testTag("studio_marigold_frame_switch")
                        )
                    }

                    StudioLabel("ASPECT RATIO")
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AspectRatios.forEach { ratio ->
                            StudioPill(
                                text = ratio,
                                selected = params.aspectRatio == ratio,
                                accent = MonsoonTealBright,
                                testTag = "ratio_${ratio.replace(":", "_")}",
                                onClick = { onUpdateParams { it.copy(aspectRatio = ratio) } }
                            )
                        }
                    }

                    StudioLabel("EXPORT SIZE")
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ExportSizes.forEach { sz ->
                            StudioPill(
                                text = sz,
                                selected = params.imageSize == sz,
                                accent = GoldenMarigold,
                                testTag = "size_$sz",
                                onClick = { onUpdateParams { it.copy(imageSize = sz) } }
                            )
                        }
                    }

                    Button(
                        onClick = onSavePoster,
                        enabled = !saving,
                        colors = ButtonDefaults.buttonColors(containerColor = GoldenMarigold, contentColor = SandstoneDusk),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("studio_save_poster_button")
                    ) {
                        if (saving) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = SandstoneDusk, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("RENDERING...", style = MaterialTheme.typography.labelLarge)
                        } else {
                            Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("SAVE POSTER (${params.aspectRatio} • ${params.imageSize})", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                // RIGHT: Live Preview + Gallery Strip
                Column(
                    modifier = Modifier.weight(1.18f).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .background(Color(0xCC0D1116), RoundedCornerShape(16.dp))
                            .border(1.2.dp, TarnishedBrass, RoundedCornerShape(16.dp))
                            .padding(8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (previewBitmap != null) {
                            Image(
                                bitmap = previewBitmap.asImageBitmap(),
                                contentDescription = "Live poster preview",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp))
                            )
                        } else {
                            CircularProgressIndicator(color = GoldenMarigold)
                        }

                        // Floating quick badge
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .background(CastIronGlass, RoundedCornerShape(8.dp))
                                .border(0.8.dp, GoldenMarigold, RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                "${params.filter.label.uppercase()} • ${params.aspectRatio} • ${params.imageSize}",
                                color = GoldenMarigoldBright,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (gallery.isNotEmpty()) {
                            Button(
                                onClick = { onOpenReel(gallery.first()) },
                                colors = ButtonDefaults.buttonColors(containerColor = CastIronGlass, contentColor = GoldenMarigoldBright),
                                shape = RoundedCornerShape(10.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, GoldenMarigold),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .height(48.dp)
                                    .testTag("studio_play_latest_reel_button")
                            ) {
                                Icon(Icons.Filled.Movie, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("PLAY REEL", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Gallery strip
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(124.dp)
                            .background(CastIronGlass, RoundedCornerShape(14.dp))
                            .border(1.dp, TarnishedBrass.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StudioLabel("SAVED POSTERS (${gallery.size})")
                            Text("Pin to Garage, Hub, or launch Cinema Reel", fontSize = 9.sp, color = SandstoneMist)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        if (gallery.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("Save your first poster to pin it or play a motion reel.", color = SandstoneMist, fontSize = 11.sp)
                            }
                        } else {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(gallery, key = { it.id }) { item ->
                                    GalleryPosterCard(
                                        item = item,
                                        onPlayReel = { onOpenReel(item) },
                                        onPinGarage = { onPinGarageBackdrop(item) },
                                        onPinHub = { onPinHubBackdrop(item) },
                                        onDelete = { onDeleteCreation(item) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (reelItem != null) {
            CinemaMotionReelOverlay(item = reelItem, onClose = onCloseReel)
        }
    }
}

@Composable
private fun GalleryPosterCard(
    item: ArtCreationEntity,
    onPlayReel: () -> Unit,
    onPinGarage: () -> Unit,
    onPinHub: () -> Unit,
    onDelete: () -> Unit
) {
    val thumb by rememberAsyncFileBitmap(item.filePath, maxLongEdge = 240)
    Row(
        modifier = Modifier
            .height(88.dp)
            .background(SmokedTeak, RoundedCornerShape(10.dp))
            .border(
                1.dp,
                if (item.isPinnedBackdrop || item.isPinnedHubBackdrop) GoldenMarigoldBright else TarnishedBrass.copy(alpha = 0.5f),
                RoundedCornerShape(10.dp)
            )
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .width(68.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF1A1F26))
                .clickable(onClick = onPlayReel)
                .testTag("gallery_reel_${item.id}")
        ) {
            thumb?.let { t ->
                Image(
                    bitmap = t,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(26.dp)
                    .background(Color(0xAA000000), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Movie, contentDescription = "Play Reel", tint = GoldenMarigoldBright, modifier = Modifier.size(14.dp))
            }
        }

        Column(verticalArrangement = Arrangement.SpaceBetween, modifier = Modifier.width(152.dp).fillMaxHeight()) {
            Column(modifier = Modifier.padding(start = 4.dp, top = 2.dp)) {
                Text(
                    item.title,
                    color = ParchmentCream,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${item.aspectRatio} • ${item.imageSize}",
                    color = SandstoneMist,
                    fontSize = 9.sp,
                    maxLines = 1
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onPinGarage, modifier = Modifier.testTag("pin_garage_${item.id}")) {
                    Icon(
                        Icons.Filled.PushPin,
                        contentDescription = "Pin as Garage backdrop",
                        tint = if (item.isPinnedBackdrop) GoldenMarigoldBright else SandstoneMist,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onPinHub, modifier = Modifier.testTag("pin_hub_${item.id}")) {
                    Icon(
                        Icons.Filled.Home,
                        contentDescription = "Pin as Intro Hub backdrop",
                        tint = if (item.isPinnedHubBackdrop) MonsoonTealBright else SandstoneMist,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_poster_${item.id}")) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = "Delete poster",
                        tint = HazardRed,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CinemaMotionReelOverlay(item: ArtCreationEntity, onClose: () -> Unit) {
    val bmp by rememberAsyncFileBitmap(item.filePath, maxLongEdge = 1280)
    var playing by remember { mutableStateOf(true) }
    var landscape by remember { mutableStateOf(true) }
    var showRain by remember { mutableStateOf(true) }
    var showPetals by remember { mutableStateOf(true) }
    var showLightning by remember { mutableStateOf(true) }

    val inf = rememberInfiniteTransition(label = "reel")
    val pan by inf.animateFloat(
        initialValue = -0.06f,
        targetValue = 0.06f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Reverse),
        label = "pan"
    )
    val zoom by inf.animateFloat(
        initialValue = 1.04f,
        targetValue = 1.22f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Reverse),
        label = "zoom"
    )
    val fxTick by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "fx"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF0070A0D))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "CINEMA MOTION REEL",
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = GoldenMarigoldBright,
                        fontSize = 18.sp,
                        letterSpacing = 2.sp
                    )
                    Text("${item.title} • ${item.filterPreset} • Cinema Edition", color = SandstoneMist, fontSize = 11.sp)
                }
                IconButton(onClick = onClose, modifier = Modifier.testTag("reel_close_button")) {
                    Icon(Icons.Filled.Close, contentDescription = "Close reel", tint = ParchmentCream)
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 8.dp)
                    .aspectRatio(if (landscape) 16f / 9f else 9f / 16f)
                    .clip(RoundedCornerShape(16.dp))
                    .border(2.dp, TarnishedBrass, RoundedCornerShape(16.dp))
                    .background(Color.Black)
            ) {
                bmp?.let { img ->
                    Image(
                        bitmap = img,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                if (playing) {
                                    scaleX = zoom
                                    scaleY = zoom
                                    translationX = size.width * pan
                                } else {
                                    scaleX = 1.06f
                                    scaleY = 1.06f
                                }
                            }
                    )
                }

                // Cinema Reel VFX: Rain, floating golden dust/marigold petals, lightning flash
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (playing && showRain) {
                        for (i in 0..42) {
                            val x = ((i * 89 + fxTick * 380f) % (size.width + 60f)) - 30f
                            val y = ((i * 53 + fxTick * 720f) % (size.height + 60f)) - 30f
                            drawLine(
                                color = Color(0x66BBD6E8),
                                start = Offset(x, y),
                                end = Offset(x - 10f, y + 26f),
                                strokeWidth = 1.6f
                            )
                        }
                    }
                    if (playing && showPetals) {
                        for (i in 0..18) {
                            val px = ((i * 97 + sin(fxTick * 6.28f + i) * 32f + fxTick * 120f) % size.width).let {
                                if (it < 0f) it + size.width else it
                            }
                            val py = ((i * 61 + fxTick * 210f) % size.height)
                            val rot = (fxTick * 6.28f + i)
                            drawOval(
                                color = if (i % 3 == 0) GoldenMarigoldBright else Color(0xFFE05A2B),
                                topLeft = Offset(px, py),
                                size = androidx.compose.ui.geometry.Size(
                                    7f + cos(rot) * 3f,
                                    5f
                                )
                            )
                        }
                    }
                    if (playing && showLightning && fxTick > 0.90f && fxTick < 0.94f) {
                        drawRect(Color(0x55FFF8E1))
                    }
                }

                // Letterbox title ribbon
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC0D1116))))
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(
                        item.sloganOverlay.ifBlank { item.title },
                        color = ParchmentCream,
                        fontFamily = DevanagariFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                Button(
                    onClick = { playing = !playing },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldenMarigold, contentColor = SandstoneDusk),
                    modifier = Modifier.height(48.dp).testTag("reel_play_pause_button")
                ) {
                    Icon(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (playing) "PAUSE" else "PLAY")
                }
                StudioPill(if (landscape) "16:9" else "9:16", true, MonsoonTealBright, "reel_ratio_toggle") {
                    landscape = !landscape
                }
                StudioPill("RAIN", showRain, MonsoonTealBright, "reel_rain_toggle") {
                    showRain = !showRain
                }
                StudioPill("PETALS", showPetals, GoldenMarigoldBright, "reel_petals_toggle") {
                    showPetals = !showPetals
                }
                StudioPill("LIGHTNING", showLightning, GoldenMarigold, "reel_lightning_toggle") {
                    showLightning = !showLightning
                }
            }
        }
    }
}

@Composable
private fun StudioLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = GoldenMarigold,
        letterSpacing = 1.2.sp,
        fontSize = 10.sp
    )
}

@Composable
private fun StudioSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = SandstoneMist, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
            Text(String.format(Locale.US, "%.2f", value), color = ParchmentCream, fontSize = 10.sp)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = GoldenMarigoldBright,
                activeTrackColor = GoldenMarigold,
                inactiveTrackColor = SmokedTeak
            ),
            modifier = Modifier.height(28.dp)
        )
    }
}

@Composable
private fun StudioPill(
    text: String,
    selected: Boolean,
    accent: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) accent.copy(alpha = 0.28f) else SmokedTeak)
            .border(if (selected) 1.5.dp else 1.dp, if (selected) accent else TarnishedBrass.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = if (selected) ParchmentCream else SandstoneMist,
            maxLines = 1
        )
    }
}
