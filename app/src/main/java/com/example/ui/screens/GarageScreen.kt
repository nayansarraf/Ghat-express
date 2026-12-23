package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.PlayerProfileEntity
import com.example.data.local.TruckConditionEntity
import com.example.game.CargoCrate
import com.example.game.CargoType
import com.example.game.GameCatalog
import com.example.game.PaintLivery
import com.example.game.TruckSpec
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import com.example.ui.components.drawIndianTruckRig
import com.example.ui.components.rememberAsyncFileBitmap
import com.example.ui.theme.CastIronGlass
import com.example.ui.theme.DevanagariFontFamily
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.GoldenMarigold
import com.example.ui.theme.GoldenMarigoldBright
import com.example.ui.theme.HazardRed
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.MonsoonSlateDeep
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.SandstoneDusk
import com.example.ui.theme.SandstoneMist
import com.example.ui.theme.SmokedTeak
import com.example.ui.theme.SuccessJade
import com.example.ui.theme.TarnishedBrass
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sin

private fun TruckSpec.toFactoryPaint(): PaintLivery = PaintLivery(
    id = "factory_$id",
    name = "$name Factory",
    bodyColor = showroomBodyColor,
    trimColor = showroomTrimColor,
    secondaryTrim = showroomAccentColor
)

@Composable
fun GarageScreen(
    profile: PlayerProfileEntity,
    upgrades: Map<String, Int>,
    condition: TruckConditionEntity,
    onBack: () -> Unit,
    onSelectOrUnlockTruck: (String) -> Unit,
    onBuyUpgrade: (String) -> Unit,
    onServiceTruck: (action: String, cost: Int) -> Unit,
    onSelectPaint: (String) -> Unit,
    onSelectSlogan: (String) -> Unit,
    onToggleGarland: () -> Unit,
    onToggleLotusTrim: () -> Unit,
    onToggleEscort: () -> Unit,
    onHonkPreview: () -> Unit
) {
    BackHandler { onBack() }

    var activeTab by remember { mutableIntStateOf(0) } // 0 = Fleet, 1 = Upgrades, 2 = Care, 3 = Art
    var hornWavePreview by remember { mutableFloatStateOf(0f) }
    var previewedTruckId by remember(profile.selectedTruckId) { mutableStateOf(profile.selectedTruckId) }
    var useFactoryPaint by remember(previewedTruckId) {
        mutableStateOf(previewedTruckId != profile.selectedTruckId)
    }
    val scope = rememberCoroutineScope()

    val activeTruck = GameCatalog.getTruck(profile.selectedTruckId)
    val previewedTruck = GameCatalog.getTruck(previewedTruckId)
    val previewIndex = GameCatalog.trucks.indexOfFirst { it.id == previewedTruck.id }.coerceAtLeast(0)
    val unlockedSet = remember(profile.unlockedTrucksCsv) {
        profile.unlockedTrucksCsv.split(",").filter { it.isNotBlank() }.toSet()
    }
    val isPreviewUnlocked = previewedTruck.id in unlockedSet
    val isPreviewActive = previewedTruck.id == profile.selectedTruckId
    val canAffordPreview = profile.rupees >= previewedTruck.unlockCost

    val previewCrates = remember(previewedTruck.id) {
        val cols = previewedTruck.crateColumns
        val start = previewedTruck.bedStartOffset + 0.48f
        val step = ((previewedTruck.bedLength - 0.96f) / (cols - 1).coerceAtLeast(1)).coerceAtLeast(0.76f)
        List(previewedTruck.maxCrates) { i ->
            val col = i % cols
            val row = i / cols
            CargoCrate(i + 1, if (cols == 1) start else start + col * step, row * 0.72f)
        }
    }

    val customBackdrop by rememberAsyncFileBitmap(profile.activeBackdropPath, maxLongEdge = 1280)

    val infinite = rememberInfiniteTransition(label = "garage_idle")
    val idlePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(tween(3600, easing = LinearEasing), RepeatMode.Restart),
        label = "idle"
    )
    val customPaint = GameCatalog.getPaint(profile.selectedPaintId)
    val displayPaint = if (useFactoryPaint) previewedTruck.toFactoryPaint() else customPaint
    val allTrucks = GameCatalog.trucks

    Box(Modifier.fillMaxSize().background(MonsoonSlateDeep)) {
        val cb = customBackdrop
        if (cb != null) {
            Image(bitmap = cb, contentDescription = "Pinned garage backdrop", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Image(painterResource(R.drawable.img_garage_shed), contentDescription = "Rajasthani sandstone garage", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
        Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Color(0x550E1318), Color(0xCE0E1318)))))

        Column(
            modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = ParchmentCream) }
                    Column {
                        Text("FLEET & SHOWROOM BAY", fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = ParchmentCream, letterSpacing = 1.6.sp)
                        Text("${previewedTruck.name} (${previewedTruck.hindiName}) • ${previewedTruck.bodyStyle.badge} • ${previewedTruck.axleOffsets.size}-axle • ${previewedTruck.maxCrates} crates", fontFamily = DevanagariFontFamily, fontSize = 11.sp, color = SandstoneMist)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.background(GoldenMarigold.copy(alpha = 0.14f), RoundedCornerShape(10.dp)).border(1.dp, TarnishedBrass.copy(alpha = 0.6f), RoundedCornerShape(10.dp)).padding(horizontal = 10.dp, vertical = 5.dp)) {
                        Text("EARLY DEMO • Made in India", fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = GoldenMarigoldBright, letterSpacing = 0.7.sp)
                    }
                    Box(Modifier.background(CastIronGlass, RoundedCornerShape(12.dp)).border(1.dp, TarnishedBrass, RoundedCornerShape(12.dp)).padding(horizontal = 14.dp, vertical = 7.dp)) {
                        Text("₹${profile.rupees}", fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, color = GoldenMarigoldBright, fontSize = 15.sp)
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                // Live Animated Showroom Stage (previews ANY of the 14 Indian rigs before buying!)
                Box(
                    modifier = Modifier.weight(1.18f).fillMaxHeight().clip(RoundedCornerShape(18.dp))
                        .background(Brush.verticalGradient(listOf(Color(0x33161C22), Color(0x77101418))))
                        .border(1.dp, if (isPreviewActive) GoldenMarigold.copy(alpha = 0.7f) else TarnishedBrass.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                        .clickable {
                            onHonkPreview()
                            scope.launch {
                                for (i in 1..22) { hornWavePreview = i / 22f; delay(22) }
                                hornWavePreview = 0f
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        val rigSpan = (previewedTruck.bedLength + previewedTruck.cabLength + 3.4f)
                        val scale = (size.width / rigSpan).coerceIn(22f, 44f)
                        // Subtle showroom turntable pedestal line
                        val floorY = size.height * 0.57f + (previewedTruck.wheelRadius * 2f + 0.62f) * scale
                        drawLine(
                            brush = Brush.horizontalGradient(listOf(Color.Transparent, TarnishedBrass.copy(alpha = 0.65f), Color.Transparent)),
                            start = Offset(size.width * 0.08f, floorY),
                            end = Offset(size.width * 0.92f, floorY),
                            strokeWidth = 2.5f
                        )
                        drawIndianTruckRig(
                            centerX = size.width * 0.50f,
                            centerY = size.height * 0.57f,
                            scale = scale,
                            truck = previewedTruck,
                            angleRad = sin(idlePhase) * 0.010f,
                            wheelCompressions = List(previewedTruck.axleOffsets.size) { 0.08f + sin(idlePhase * 2f + it) * 0.025f },
                            wheelAngle = 0f,
                            garlandSwingRad = sin(idlePhase) * 0.16f,
                            paint = displayPaint,
                            cargo = CargoType.BRASS_SPICES,
                            crates = previewCrates,
                            strapIntegrity = 1f,
                            garlandEnabled = profile.garlandEnabled,
                            lotusTrimEnabled = profile.lotusTrimEnabled,
                            headlampOn = true,
                            hornLevel = upgrades["lamps"] ?: 1,
                            hornWave = hornWavePreview,
                            braking = false,
                            wiperPhase = 0f,
                            rainIntensity = 0f,
                            rustLevel = if (isPreviewActive) condition.rustLevel else 0f,
                            tireHealth = if (isPreviewActive) condition.tireHealth else 1f,
                            slogan = profile.selectedSlogan,
                            hullHealth = if (isPreviewActive) condition.hullHealth else 1f,
                            driverHealth = 1f
                        )
                    }

                    // Top bar: Status badge + Origin + Factory/My Paint toggle
                    Row(
                        modifier = Modifier.align(Alignment.TopStart).fillMaxWidth().padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .background(CastIronGlass, RoundedCornerShape(10.dp))
                                .border(1.dp, TarnishedBrass.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                when {
                                    isPreviewActive -> "ACTIVE RIG"
                                    isPreviewUnlocked -> "OWNED"
                                    else -> "PREVIEW"
                                },
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    isPreviewActive -> GoldenMarigoldBright
                                    isPreviewUnlocked -> SuccessJade
                                    else -> WarningAmber
                                }
                            )
                            Text(previewedTruck.bodyStyle.badge.uppercase(), fontSize = 9.sp, fontWeight = FontWeight.Bold, color = ParchmentCream)
                            Text("${previewIndex + 1}/${allTrucks.size}", fontSize = 9.sp, fontFamily = MonoFontFamily, color = SandstoneMist)
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            // Toggle between Factory Showroom Paint and player's Custom Livery
                            Box(
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(CastIronGlass)
                                    .border(1.dp, TarnishedBrass.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                                    .clickable { useFactoryPaint = !useFactoryPaint }
                                    .padding(horizontal = 12.dp)
                                    .testTag("toggle_paint_preview"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    if (useFactoryPaint) "FACTORY PAINT" else "MY LIVERY",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = GoldenMarigoldBright
                                )
                            }
                        }
                    }

                    // Prev / Next Showroom Arrows (48dp accessible touch targets)
                    IconButton(
                        onClick = {
                            val prev = (previewIndex - 1 + allTrucks.size) % allTrucks.size
                            previewedTruckId = allTrucks[prev].id
                        },
                        modifier = Modifier.align(Alignment.CenterStart).padding(start = 6.dp)
                            .background(CastIronGlass, CircleShape)
                            .border(1.dp, TarnishedBrass.copy(alpha = 0.55f), CircleShape)
                            .testTag("preview_prev_truck")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Previous vehicle", tint = ParchmentCream)
                    }
                    IconButton(
                        onClick = {
                            val next = (previewIndex + 1) % allTrucks.size
                            previewedTruckId = allTrucks[next].id
                        },
                        modifier = Modifier.align(Alignment.CenterEnd).padding(end = 6.dp)
                            .background(CastIronGlass, CircleShape)
                            .border(1.dp, TarnishedBrass.copy(alpha = 0.55f), CircleShape)
                            .testTag("preview_next_truck")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Next vehicle", tint = ParchmentCream)
                    }

                    // Bottom Showroom Spec Summary + Explicit Action Button (Preview BEFORE buying!)
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(10.dp)
                            .background(CastIronGlass, RoundedCornerShape(14.dp))
                            .border(1.dp, TarnishedBrass.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Filled.Campaign, null, tint = GoldenMarigoldBright, modifier = Modifier.size(14.dp))
                                Text(
                                    "${previewedTruck.regionOrigin} • 0–60: ${"%.1f".format(previewedTruck.zeroToSixtySec)}s • ${previewedTruck.topSpeedKmh.toInt()} km/h • ${previewedTruck.payoutBonusMultiplier}x PAYOUT",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ParchmentCream
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                MiniSpecBar("LOAD", (previewedTruck.maxCrates / 16f).coerceIn(0.15f, 1f), Modifier.weight(1f))
                                MiniSpecBar("ACC", ((24f - previewedTruck.zeroToSixtySec) / 18.5f).coerceIn(0.15f, 1f), Modifier.weight(1f))
                                MiniSpecBar("PWR", (previewedTruck.baseTorque / 2.3f).coerceIn(0.2f, 1f), Modifier.weight(1f))
                                MiniSpecBar("ARM", (previewedTruck.chassisArmor / 2.4f).coerceIn(0.2f, 1f), Modifier.weight(1f))
                                MiniSpecBar("MIL", (previewedTruck.fuelEfficiency / 1.32f).coerceIn(0.2f, 1f), Modifier.weight(1f))
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Button(
                            onClick = {
                                if (isPreviewActive) {
                                    onHonkPreview()
                                    scope.launch {
                                        for (i in 1..22) { hornWavePreview = i / 22f; delay(22) }
                                        hornWavePreview = 0f
                                    }
                                } else {
                                    onSelectOrUnlockTruck(previewedTruck.id)
                                }
                            },
                            enabled = isPreviewActive || isPreviewUnlocked || canAffordPreview,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = when {
                                    isPreviewActive -> Color(0xFF4FA872)
                                    isPreviewUnlocked -> SuccessJade
                                    else -> GoldenMarigold
                                },
                                contentColor = SandstoneDusk
                            ),
                            modifier = Modifier.height(48.dp).testTag("showcase_action_${previewedTruck.id}")
                        ) {
                            if (!isPreviewUnlocked) {
                                Icon(Icons.Filled.Lock, null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                            }
                            Text(
                                when {
                                    isPreviewActive -> "ACTIVE"
                                    isPreviewUnlocked -> "DRIVE RIG"
                                    canAffordPreview -> "BUY ₹${previewedTruck.unlockCost}"
                                    else -> "₹${previewedTruck.unlockCost}"
                                },
                                fontFamily = MonoFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Right Tabs: Fleet | Upgrades | Livery
                Column(
                    modifier = Modifier.weight(1.1f).fillMaxHeight().background(CastIronGlass, RoundedCornerShape(18.dp)).border(1.dp, TarnishedBrass.copy(alpha = 0.7f), RoundedCornerShape(18.dp)).padding(12.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        GarageTab("FLEET", Icons.Filled.LocalShipping, activeTab == 0, Modifier.weight(1f)) { activeTab = 0 }
                        GarageTab("TUNING", Icons.Filled.Build, activeTab == 1, Modifier.weight(1f)) { activeTab = 1 }
                        GarageTab("CARE", Icons.Filled.CleaningServices, activeTab == 2, Modifier.weight(1f)) { activeTab = 2 }
                        GarageTab("ART", Icons.Filled.Palette, activeTab == 3, Modifier.weight(1f)) { activeTab = 3 }
                    }
                    Spacer(Modifier.height(10.dp))

                    when (activeTab) {
                        0 -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(allTrucks, key = { it.id }) { spec ->
                                val isUnlocked = spec.id in unlockedSet
                                val isActive = spec.id == profile.selectedTruckId
                                val isPreviewed = spec.id == previewedTruckId
                                val thumbPaint = remember(spec.id) { spec.toFactoryPaint() }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            when {
                                                isPreviewed -> GoldenMarigold.copy(alpha = 0.24f)
                                                isActive -> SuccessJade.copy(alpha = 0.14f)
                                                else -> SmokedTeak
                                            }
                                        )
                                        .border(
                                            if (isPreviewed) 1.8.dp else 1.dp,
                                            if (isPreviewed) GoldenMarigoldBright else TarnishedBrass.copy(alpha = 0.42f),
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable { previewedTruckId = spec.id }
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                        .testTag("fleet_${spec.id}"),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Live miniature silhouette thumbnail — every vehicle visibly distinct at a glance!
                                    Box(
                                        modifier = Modifier
                                            .width(84.dp)
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0xFF14191F))
                                            .border(1.dp, TarnishedBrass.copy(alpha = 0.35f), RoundedCornerShape(8.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Canvas(Modifier.fillMaxSize()) {
                                            val s = (size.width / (spec.bedLength + spec.cabLength + 2.4f)).coerceIn(7f, 13f)
                                            drawIndianTruckRig(
                                                centerX = size.width * 0.50f,
                                                centerY = size.height * 0.58f,
                                                scale = s,
                                                truck = spec,
                                                angleRad = 0f,
                                                wheelCompressions = List(spec.axleOffsets.size) { 0.06f },
                                                wheelAngle = 0f,
                                                garlandSwingRad = 0f,
                                                paint = thumbPaint,
                                                cargo = CargoType.BRASS_SPICES,
                                                crates = emptyList(),
                                                strapIntegrity = 1f,
                                                garlandEnabled = false,
                                                lotusTrimEnabled = true,
                                                headlampOn = false,
                                                hornLevel = 1,
                                                hornWave = 0f,
                                                braking = false,
                                                wiperPhase = 0f,
                                                rainIntensity = 0f,
                                                isThumbnail = true
                                            )
                                        }
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Text("${spec.name} • ${spec.hindiName}", fontFamily = DevanagariFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = ParchmentCream, maxLines = 1)
                                        Text("${spec.bodyStyle.badge} • ${spec.axleOffsets.size}A • ${spec.maxCrates} Crates", color = GoldenMarigoldBright, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold)
                                        Text(spec.regionOrigin, style = MaterialTheme.typography.bodyMedium, color = SandstoneMist, fontSize = 9.5.sp, maxLines = 1)
                                    }
                                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(
                                                    when {
                                                        isActive -> Color(0xFF4FA872)
                                                        isUnlocked -> SuccessJade.copy(alpha = 0.25f)
                                                        else -> Color(0xFF282018)
                                                    }
                                                )
                                                .border(
                                                    1.dp,
                                                    if (isActive || isUnlocked) SuccessJade.copy(alpha = 0.7f) else GoldenMarigold.copy(alpha = 0.6f),
                                                    RoundedCornerShape(8.dp)
                                                )
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                if (!isUnlocked) Icon(Icons.Filled.Lock, null, tint = GoldenMarigoldBright, modifier = Modifier.size(11.dp))
                                                Text(
                                                    when {
                                                        isActive -> "ACTIVE"
                                                        isUnlocked -> "OWNED"
                                                        else -> "₹${spec.unlockCost}"
                                                    },
                                                    fontFamily = MonoFontFamily,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isActive) SandstoneDusk else ParchmentCream
                                                )
                                            }
                                        }
                                        if (isPreviewed) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Icon(Icons.Filled.Visibility, null, tint = GoldenMarigoldBright, modifier = Modifier.size(12.dp))
                                                Text("VIEWING", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = GoldenMarigoldBright)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        1 -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(GameCatalog.upgrades, key = { it.key }) { def ->
                                val lvl = upgrades[def.key] ?: 1
                                val cost = def.costForNextLevel(lvl)
                                val isMax = lvl >= def.maxLevel
                                Row(
                                    modifier = Modifier.fillMaxWidth().background(SmokedTeak, RoundedCornerShape(12.dp)).border(1.dp, TarnishedBrass.copy(alpha = 0.45f), RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 9.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(def.title, style = MaterialTheme.typography.titleSmall, color = ParchmentCream, fontWeight = FontWeight.Bold)
                                            Text(def.effectPerLevel, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = SuccessJade)
                                        }
                                        Text(def.subtitle, style = MaterialTheme.typography.bodyMedium, color = SandstoneMist, fontSize = 10.5.sp)
                                        Spacer(Modifier.height(4.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            repeat(def.maxLevel) { i ->
                                                Box(Modifier.width(18.dp).height(5.dp).clip(RoundedCornerShape(3.dp)).background(if (i < lvl) GoldenMarigold else Color(0x44FFFFFF)))
                                            }
                                        }
                                    }
                                    Button(
                                        onClick = { onBuyUpgrade(def.key) },
                                        enabled = !isMax && profile.rupees >= cost,
                                        colors = ButtonDefaults.buttonColors(containerColor = GoldenMarigold, contentColor = SandstoneDusk),
                                        modifier = Modifier.height(48.dp)
                                    ) { Text(if (isMax) "MAX" else "₹$cost", fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp) }
                                }
                            }
                        }

                        2 -> {
                            val tierScale = activeTruck.massFactor.coerceIn(0.85f, 2.05f)
                            val hullBill = (320f * tierScale).toInt().let { (it / 20) * 20 }.coerceIn(320, 1400)
                            val washBill = (220f * tierScale).toInt().let { (it / 20) * 20 }.coerceIn(220, 860)
                            val tireBill = (340f * tierScale).toInt().let { (it / 20) * 20 }.coerceIn(340, 1360)
                            val coolantBill = (240f * tierScale).toInt().let { (it / 20) * 20 }.coerceIn(240, 920)
                            val oilBill = (280f * tierScale).toInt().let { (it / 20) * 20 }.coerceIn(280, 1100)
                            val overhaulBill = ((hullBill + washBill + tireBill + coolantBill + oilBill) * 0.72f)
                                .toInt().let { (it / 20) * 20 }.coerceIn(980, 3800)
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                item {
                                    Text("WORKSHOP TELEMETRY • ${activeTruck.name.uppercase()} (${String.format("%.1f", tierScale)}× TIER)", style = MaterialTheme.typography.labelSmall, color = GoldenMarigoldBright)
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "Armor ${(activeTruck.chassisArmor * 100).toInt()}% • Drag Cd ${activeTruck.aeroDragCd} • Cooling ${(activeTruck.coolingCapacity * 100).toInt()}% • Rust Shield ${(activeTruck.rustResistance * 100).toInt()}%",
                                        color = SandstoneMist,
                                        fontSize = 10.5.sp
                                    )
                                }
                                item {
                                    MaintenanceRow(
                                        title = "Hull Body Dent & Paint",
                                        subtitle = "Straightens bumper, removes cab cracks & restores armor",
                                        health = condition.hullHealth,
                                        actionLabel = if (condition.hullHealth > 0.96f) "SOLID" else "₹$hullBill",
                                        enabled = condition.hullHealth <= 0.96f && profile.rupees >= hullBill,
                                        onAction = { onServiceTruck("hull", hullBill) }
                                    )
                                }
                                item {
                                    MaintenanceRow(
                                        title = "Chassis Rust Wash",
                                        subtitle = "Removes monsoon oxidation & aerodynamic drag",
                                        health = 1f - condition.rustLevel,
                                        actionLabel = if (condition.rustLevel < 0.04f) "CLEAN" else "₹$washBill",
                                        enabled = condition.rustLevel >= 0.04f && profile.rupees >= washBill,
                                        onAction = { onServiceTruck("wash", washBill) }
                                    )
                                }
                                item {
                                    MaintenanceRow(
                                        title = "Tire Tread & Patch",
                                        subtitle = "Restores wet grip & prevents mud punctures",
                                        health = condition.tireHealth,
                                        actionLabel = if (condition.tireHealth > 0.96f) "NEW" else "₹$tireBill",
                                        enabled = condition.tireHealth <= 0.96f && profile.rupees >= tireBill,
                                        onAction = { onServiceTruck("tires", tireBill) }
                                    )
                                }
                                item {
                                    MaintenanceRow(
                                        title = "Radiator Coolant Flush",
                                        subtitle = "Prevents boiling on high passes like Spiti & Ladakh",
                                        health = condition.coolantHealth,
                                        actionLabel = if (condition.coolantHealth > 0.96f) "FRESH" else "₹$coolantBill",
                                        enabled = condition.coolantHealth <= 0.96f && profile.rupees >= coolantBill,
                                        onAction = { onServiceTruck("coolant", coolantBill) }
                                    )
                                }
                                item {
                                    MaintenanceRow(
                                        title = "Engine Oil & Injector Clean",
                                        subtitle = "Boosts climb torque & cuts dark diesel soot",
                                        health = condition.engineOilHealth,
                                        actionLabel = if (condition.engineOilHealth > 0.96f) "CLEAN" else "₹$oilBill",
                                        enabled = condition.engineOilHealth <= 0.96f && profile.rupees >= oilBill,
                                        onAction = { onServiceTruck("oil", oilBill) }
                                    )
                                }
                                item {
                                    val needsAny = condition.hullHealth < 0.96f || condition.rustLevel > 0.04f ||
                                        condition.tireHealth < 0.96f || condition.coolantHealth < 0.96f || condition.engineOilHealth < 0.96f
                                    Button(
                                        onClick = { onServiceTruck("all", overhaulBill) },
                                        enabled = profile.rupees >= overhaulBill && needsAny,
                                        colors = ButtonDefaults.buttonColors(containerColor = GoldenMarigold, contentColor = SandstoneDusk),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("garage_full_service_button")
                                    ) {
                                        Text("FULL BHARAT OVERHAUL (₹$overhaulBill • 28% OFF)", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                    }
                                }
                            }
                        }

                        else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                Text("PAINT LIVERY (${GameCatalog.paints.size})", style = MaterialTheme.typography.labelSmall, color = GoldenMarigoldBright)
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    GameCatalog.paints.forEach { p ->
                                        val sel = profile.selectedPaintId == p.id
                                        Box(
                                            modifier = Modifier.size(48.dp).clip(CircleShape).background(p.bodyColor)
                                                .border(if (sel) 3.dp else 1.5.dp, if (sel) GoldenMarigoldBright else TarnishedBrass, CircleShape)
                                                .clickable {
                                                    useFactoryPaint = false
                                                    onSelectPaint(p.id)
                                                },
                                            contentAlignment = Alignment.Center
                                        ) { if (sel) Icon(Icons.Filled.Check, p.name, tint = ParchmentCream, modifier = Modifier.size(20.dp)) }
                                    }
                                }
                            }
                            item {
                                Text("PAINTED SLOGAN BOARD (WITH REAL PERKS)", style = MaterialTheme.typography.labelSmall, color = GoldenMarigoldBright)
                                Spacer(Modifier.height(4.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    GameCatalog.sloganPerks.forEach { sp ->
                                        val sel = profile.selectedSlogan == sp.text
                                        Row(
                                            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                                .background(if (sel) GoldenMarigold.copy(alpha = 0.25f) else SmokedTeak)
                                                .border(1.dp, if (sel) GoldenMarigold else TarnishedBrass.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                                .clickable { onSelectSlogan(sp.text) }.padding(horizontal = 12.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(Modifier.weight(1f)) {
                                                Text(sp.text, fontFamily = DevanagariFontFamily, color = ParchmentCream, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                Text(sp.perkLabel, color = SuccessJade, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold)
                                            }
                                            if (sel) Icon(Icons.Filled.Check, null, tint = GoldenMarigoldBright, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                            item {
                                GarageSwitchRow("Marigold Bumper Toran", profile.garlandEnabled, onToggleGarland)
                                Spacer(Modifier.height(6.dp))
                                GarageSwitchRow("Lotus & Diamond Truck Art", profile.lotusTrimEnabled, onToggleLotusTrim)
                                Spacer(Modifier.height(6.dp))
                                GarageSwitchRow("Escort Convoy Van", profile.escortConvoyEnabled, onToggleEscort)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GarageTab(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier = modifier.height(48.dp).clip(RoundedCornerShape(10.dp))
            .background(if (selected) GoldenMarigold.copy(alpha = 0.25f) else SmokedTeak)
            .border(1.dp, if (selected) GoldenMarigold else TarnishedBrass.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center
    ) {
        Icon(icon, null, tint = if (selected) GoldenMarigoldBright else SandstoneMist, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = if (selected) ParchmentCream else SandstoneMist)
    }
}

@Composable
private fun GarageSwitchRow(label: String, checked: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(SmokedTeak, RoundedCornerShape(10.dp)).border(1.dp, TarnishedBrass.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
            .clickable(onClick = onToggle).padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = ParchmentCream)
        Switch(checked = checked, onCheckedChange = { onToggle() }, colors = SwitchDefaults.colors(checkedThumbColor = SandstoneDusk, checkedTrackColor = GoldenMarigold))
    }
}

@Composable
private fun MaintenanceRow(
    title: String,
    subtitle: String,
    health: Float,
    actionLabel: String,
    enabled: Boolean,
    onAction: () -> Unit
) {
    val barCol = when {
        health >= 0.72f -> SuccessJade
        health >= 0.42f -> WarningAmber
        else -> HazardRed
    }
    Row(
        modifier = Modifier.fillMaxWidth().background(SmokedTeak, RoundedCornerShape(12.dp))
            .border(1.dp, TarnishedBrass.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = ParchmentCream, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = SandstoneMist, fontSize = 10.sp)
            Spacer(Modifier.height(5.dp))
            Box(Modifier.fillMaxWidth(0.92f).height(6.dp).clip(RoundedCornerShape(3.dp)).background(Color(0x55000000))) {
                Box(Modifier.fillMaxWidth(health.coerceIn(0f, 1f)).height(6.dp).background(barCol))
            }
        }
        Spacer(Modifier.width(8.dp))
        Button(
            onClick = onAction,
            enabled = enabled,
            colors = ButtonDefaults.buttonColors(containerColor = GoldenMarigold, contentColor = SandstoneDusk),
            modifier = Modifier.height(48.dp)
        ) {
            Text(actionLabel, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp)
        }
    }
}

@Composable
private fun MiniSpecBar(label: String, fraction: Float, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = SandstoneMist, letterSpacing = 0.6.sp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color(0x44FFFFFF))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .height(4.dp)
                    .background(GoldenMarigoldBright)
            )
        }
    }
}

