package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.ChapterProgressEntity
import com.example.game.BiomeStyle
import com.example.game.CargoType
import com.example.game.ChapterDefinition
import com.example.game.GameCatalog
import com.example.game.LoreEntry
import com.example.game.RivalProfile
import com.example.game.StoryLoreCatalog
import com.example.game.WeatherPreset
import com.example.ui.components.rememberAsyncDrawableBitmap
import com.example.ui.theme.CastIronGlass
import com.example.ui.theme.DevanagariFontFamily
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.GoldenMarigold
import com.example.ui.theme.GoldenMarigoldBright
import com.example.ui.theme.HazardRed
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.MonsoonSlateDeep
import com.example.ui.theme.MonsoonTealBright
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.SandstoneDusk
import com.example.ui.theme.SandstoneMist
import com.example.ui.theme.SmokedTeak
import com.example.ui.theme.TarnishedBrass
import com.example.ui.theme.TerracottaSandstone
import java.util.Locale
import kotlin.math.sin

@Composable
fun StorySelectScreen(
    progressList: List<ChapterProgressEntity>,
    rupees: Int,
    onBack: () -> Unit,
    onStartChapter: (ChapterDefinition) -> Unit
) {
    BackHandler { onBack() }
    var showLoreJournal by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(MonsoonSlateDeep, SandstoneDusk))
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(vertical = 12.dp)
        ) {
            // Top Header
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("story_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = ParchmentCream)
                    }
                    Column {
                        Text(
                            text = "THE MONSOON RUN",
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            color = ParchmentCream,
                            letterSpacing = 2.sp
                        )
                        Text(
                            text = "${GameCatalog.chapters.size} famous & haunted Indian chapters",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SandstoneMist
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = { showLoreJournal = true },
                        shape = RoundedCornerShape(12.dp),
                        color = CastIronGlass,
                        border = BorderStroke(1.dp, TarnishedBrass),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("open_lore_journal_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoStories,
                                contentDescription = "Open Field Lore Journal",
                                tint = GoldenMarigoldBright,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "LORE",
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = ParchmentCream
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .background(CastIronGlass, RoundedCornerShape(12.dp))
                            .border(1.dp, TarnishedBrass, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = "₹$rupees",
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = GoldenMarigoldBright
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Horizontal Chapter Cards
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(GameCatalog.chapters, key = { it.id }) { chapter ->
                    val progress = progressList.firstOrNull { it.chapterId == chapter.id }
                    val unlocked = progress?.unlocked ?: (chapter.id == 1)
                    val bestStars = progress?.bestStars ?: 0
                    ChapterCard(
                        chapter = chapter,
                        unlocked = unlocked,
                        bestStars = bestStars,
                        onStart = { onStartChapter(chapter) }
                    )
                }
            }
        }

        if (showLoreJournal) {
            LoreJournalDialog(
                progressList = progressList,
                onDismiss = { showLoreJournal = false }
            )
        }
    }
}

@Composable
private fun ChapterCard(
    chapter: ChapterDefinition,
    unlocked: Boolean,
    bestStars: Int,
    onStart: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SmokedTeak,
        border = androidx.compose.foundation.BorderStroke(
            width = if (unlocked) 1.5.dp else 1.dp,
            color = if (unlocked) TarnishedBrass else Color(0x44666666)
        ),
        modifier = Modifier
            .width(308.dp)
            .fillMaxHeight()
            .padding(bottom = 8.dp)
            .testTag("chapter_card_${chapter.id}")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Illustrated Banner Header
            Box(modifier = Modifier.fillMaxWidth().height(112.dp)) {
                val context = LocalContext.current
                val cardBmp by rememberAsyncDrawableBitmap(context.resources, chapter.backdropRes, maxLongEdge = 640)
                val bmp = cardBmp
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = chapter.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize().background(chapter.biome.skyTop))
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0x33000000), if (unlocked) Color(0xCC1C1814) else Color(0xEE121518))
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp)
                        .align(Alignment.TopCenter),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .background(CastIronGlass, RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "CH ${chapter.id} • ${chapter.altitudeLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldenMarigoldBright
                            )
                        }
                        if (chapter.isHaunted) {
                            Box(
                                modifier = Modifier
                                    .background(Color(0xCC3B1648), RoundedCornerShape(8.dp))
                                    .border(0.8.dp, Color(0xFFD18CFF), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 7.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "HAUNTED",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFF3DCFF),
                                    letterSpacing = 0.8.sp
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        repeat(3) { i ->
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = if (i < bestStars) GoldenMarigoldBright else Color(0x55FFFFFF),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                Column(modifier = Modifier.align(Alignment.BottomStart).padding(10.dp)) {
                    Text(
                        text = chapter.hindiTitle,
                        fontFamily = DevanagariFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        color = GoldenMarigoldBright
                    )
                    Text(
                        text = chapter.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = ParchmentCream
                    )
                    val distKm = remember(chapter.lengthMeters) {
                        String.format(Locale.US, "%.1f", chapter.lengthMeters / 1000f)
                    }
                    val durationSuffix = if (chapter.estimatedMinutesLabel.isNotBlank()) " (${chapter.estimatedMinutesLabel})" else ""
                    Text(
                        text = "${chapter.region} • $distKm km$durationSuffix",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SandstoneMist,
                        fontSize = 11.sp
                    )
                }
                if (!unlocked) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .background(Color(0xBB000000), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.Lock, contentDescription = "Locked", tint = SandstoneMist, modifier = Modifier.size(16.dp))
                            Text("COMPLETE CH ${chapter.id - 1}", style = MaterialTheme.typography.labelSmall, color = SandstoneMist)
                        }
                    }
                }
            }

            // Details & Mini Elevation Sparkline
            val rival = remember(chapter.rivalId) { StoryLoreCatalog.getRival(chapter.rivalId) }
            Column(
                modifier = Modifier.weight(1f).padding(12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TagChip(chapter.terrainProfile.label, if (chapter.isHaunted) Color(0xFFD18CFF) else ParchmentCream)
                        TagChip(chapter.weather.shortLabel, MonsoonTealBright)
                        TagChip(chapter.cargo.shortLabel, GoldenMarigold)
                        TagChip(rival.name.substringBefore(" "), Color(rival.accentHex))
                        TagChip("₹${chapter.basePayout}+", TerracottaSandstone)
                    }
                    // Tiny elevation silhouette preview
                    Canvas(modifier = Modifier.fillMaxWidth().height(28.dp)) {
                        val path = Path()
                        val steps = 28
                        for (i in 0..steps) {
                            val t = i / steps.toFloat()
                            val elev = sin(t * Math.PI * 2.5 + chapter.seed).toFloat() * 0.35f +
                                sin(t * Math.PI * 6.0).toFloat() * 0.14f + 0.5f
                            val x = t * size.width
                            val y = size.height * (1f - elev.coerceIn(0.1f, 0.9f))
                            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        drawPath(path, color = GoldenMarigold.copy(alpha = 0.8f), style = Stroke(width = 2.5f))
                        drawLine(
                            color = Color(0x33FFFFFF),
                            start = Offset(0f, size.height),
                            end = Offset(size.width, size.height),
                            strokeWidth = 1f
                        )
                    }
                    if (chapter.storyTitle.isNotBlank()) {
                        Text(
                            text = "\"${chapter.storyTitle}\"",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = GoldenMarigoldBright
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0x36000000), RoundedCornerShape(6.dp))
                            .border(0.8.dp, MonsoonTealBright.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 7.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "MISSION: ${chapter.missionObjectiveLabel}",
                            fontFamily = MonoFontFamily,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = MonsoonTealBright,
                            maxLines = 1
                        )
                    }
                    Text(
                        text = chapter.storyOpening.ifBlank { "\"${chapter.coDriverNote}\"" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = SandstoneMist,
                        fontSize = 10.sp,
                        lineHeight = 13.sp,
                        maxLines = 2
                    )
                }

                Button(
                    onClick = onStart,
                    enabled = unlocked,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldenMarigold,
                        contentColor = SandstoneDusk,
                        disabledContainerColor = Color(0x44444444),
                        disabledContentColor = SandstoneMist
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("start_chapter_${chapter.id}")
                ) {
                    Icon(
                        imageVector = if (unlocked) Icons.Filled.PlayArrow else Icons.Filled.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (unlocked) "DEPART" else "LOCKED", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun TagChip(text: String, color: Color) {
    Box(
        modifier = Modifier
            .background(color.copy(alpha = 0.18f), RoundedCornerShape(6.dp))
            .border(0.8.dp, color.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 3.dp)
    ) {
        Text(text = text, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = color, maxLines = 1)
    }
}

@Composable
private fun LoreJournalDialog(
    progressList: List<ChapterProgressEntity>,
    onDismiss: () -> Unit
) {
    val allEntries = remember { StoryLoreCatalog.loreEntries() }
    val hauntedEntries = remember(allEntries) { allEntries.filter { it.isHaunted } }
    val unlockedIds = remember(progressList) {
        progressList
            .filter { it.unlocked || it.bestStars > 0 }
            .map { it.chapterId }
            .toSet() + 1
    }
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabLabels = listOf(
        "Routes & Folklore (${unlockedIds.size}/${allEntries.size})",
        "Rival Drivers (${StoryLoreCatalog.rivals.size})",
        "Haunted Files (${hauntedEntries.size})"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xB8090B0E))
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SmokedTeak,
                border = BorderStroke(1.5.dp, TarnishedBrass),
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .testTag("lore_journal_dialog")
            ) {
                Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoStories,
                                contentDescription = null,
                                tint = GoldenMarigoldBright,
                                modifier = Modifier.size(22.dp)
                            )
                            Column {
                                Text(
                                    text = "FIELD LORE JOURNAL",
                                    fontFamily = DisplayFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = ParchmentCream,
                                    letterSpacing = 1.5.sp
                                )
                                Text(
                                    text = "Highway folklore, rival dossiers & haunted route advisories",
                                    fontSize = 11.sp,
                                    color = SandstoneMist
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("close_lore_journal_button")
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Close Lore Journal", tint = ParchmentCream)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Tabs
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        tabLabels.forEachIndexed { idx, label ->
                            val selected = selectedTab == idx
                            val accent = if (idx == 2) Color(0xFFD18CFF) else GoldenMarigold
                            Box(
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) accent.copy(alpha = 0.28f) else CastIronGlass)
                                    .border(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) accent else TarnishedBrass.copy(alpha = 0.5f),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable { selectedTab = idx }
                                    .padding(horizontal = 14.dp)
                                    .testTag("lore_tab_$idx"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = if (selected) ParchmentCream else SandstoneMist,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Scrollable Body
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        when (selectedTab) {
                            0 -> allEntries.forEach { entry ->
                                val isUnlocked = unlockedIds.contains(entry.chapterId)
                                LoreEntryCard(entry = entry, unlocked = isUnlocked)
                            }
                            1 -> StoryLoreCatalog.rivals.forEach { rival ->
                                RivalProfileCard(rival = rival)
                            }
                            else -> {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xCC2A1233),
                                    border = BorderStroke(1.dp, Color(0xFFD18CFF).copy(alpha = 0.7f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Filled.Warning, contentDescription = null, tint = Color(0xFFF3DCFF), modifier = Modifier.size(18.dp))
                                        Text(
                                            text = "SURVIVAL TIP: Keep FOG+ lit to suppress haunted headlamp flicker, and blast the HORN when apparitions cross to clear them (+₹220 bravery bonus).",
                                            fontSize = 11.sp,
                                            color = Color(0xFFF3DCFF),
                                            lineHeight = 14.sp
                                        )
                                    }
                                }
                                hauntedEntries.forEach { entry ->
                                    val isUnlocked = unlockedIds.contains(entry.chapterId)
                                    LoreEntryCard(entry = entry, unlocked = isUnlocked, highlightHaunted = true)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LoreEntryCard(
    entry: LoreEntry,
    unlocked: Boolean,
    highlightHaunted: Boolean = false
) {
    val borderColor = when {
        highlightHaunted || entry.isHaunted -> Color(0xFFD18CFF).copy(alpha = if (unlocked) 0.75f else 0.35f)
        unlocked -> TarnishedBrass.copy(alpha = 0.75f)
        else -> Color(0x44666666)
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (highlightHaunted || entry.isHaunted) Color(0xCC1E1426) else CastIronGlass,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "CH ${entry.chapterId}",
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = if (entry.isHaunted) Color(0xFFE4B8FF) else GoldenMarigoldBright
                    )
                    Text(
                        text = if (unlocked) entry.title else "Sealed Dispatch No. ${entry.chapterId}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = if (unlocked) ParchmentCream else SandstoneMist
                    )
                }
                if (entry.isHaunted) {
                    TagChip("HAUNTED", Color(0xFFD18CFF))
                } else if (!unlocked) {
                    Icon(Icons.Filled.Lock, contentDescription = "Locked", tint = SandstoneMist, modifier = Modifier.size(14.dp))
                }
            }
            Text(
                text = "${entry.region} • Rival: ${entry.rivalName}",
                fontSize = 10.sp,
                color = MonsoonTealBright,
                fontWeight = FontWeight.SemiBold
            )
            if (unlocked) {
                Text(
                    text = entry.body,
                    fontSize = 11.sp,
                    color = ParchmentCream.copy(alpha = 0.92f),
                    lineHeight = 15.sp
                )
                if (entry.sideStory.isNotBlank()) {
                    Text(
                        text = "Side Story: ${entry.sideStory}",
                        fontSize = 10.sp,
                        color = GoldenMarigoldBright,
                        lineHeight = 14.sp
                    )
                }
            } else {
                Text(
                    text = "Unlock Chapter ${entry.chapterId} in Story Mode to unseal this dispatch and highway folklore dossier.",
                    fontSize = 11.sp,
                    color = SandstoneMist.copy(alpha = 0.75f)
                )
            }
        }
    }
}

@Composable
private fun RivalProfileCard(rival: RivalProfile) {
    val accent = Color(rival.accentHex)
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = CastIronGlass,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.75f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = rival.name,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = ParchmentCream
                    )
                    Text(
                        text = rival.hindiName,
                        fontFamily = DevanagariFontFamily,
                        fontSize = 11.sp,
                        color = accent
                    )
                }
                TagChip(rival.callSign, accent)
            }
            Text(
                text = "${rival.role} • ${rival.truckName} • ${rival.homeHighway}",
                fontSize = 10.sp,
                color = SandstoneMist,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = rival.bio,
                fontSize = 11.sp,
                color = ParchmentCream.copy(alpha = 0.92f),
                lineHeight = 15.sp
            )
            Text(
                text = "\"${rival.signatureQuote}\"",
                fontSize = 11.sp,
                color = GoldenMarigoldBright,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun FreeDriveSetupScreen(
    rupees: Int,
    onBack: () -> Unit,
    onLaunch: (BiomeStyle, WeatherPreset, CargoType) -> Unit
) {
    BackHandler { onBack() }

    var selectedBiome by remember { mutableStateOf(BiomeStyle.SANDSTONE) }
    var selectedWeather by remember { mutableStateOf(WeatherPreset.GOLDEN_HOUR) }
    var selectedCargo by remember { mutableStateOf(CargoType.BRASS_SPICES) }
    val estPayout = (1600 * selectedCargo.payoutMultiplier * selectedWeather.payoutMultiplier).toInt()

    Box(modifier = Modifier.fillMaxSize().background(MonsoonSlateDeep)) {
        val context = LocalContext.current
        val bgRes = remember(selectedBiome) { GameCatalog.backdropForBiome(selectedBiome) }
        val bgBmp by rememberAsyncDrawableBitmap(context.resources, bgRes, maxLongEdge = 1080)
        val bmp = bgBmp
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = selectedBiome.label,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.horizontalGradient(listOf(Color(0xEA0E1318), Color(0xBB0E1318))))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("free_drive_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = ParchmentCream)
                    }
                    Column {
                        Text(
                            text = "FREE DRIVE & CONTRACTS",
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 21.sp,
                            color = ParchmentCream,
                            letterSpacing = 1.6.sp
                        )
                        Text("Pick your mountain pass, weather mood & cargo risk", style = MaterialTheme.typography.bodyMedium, color = SandstoneMist)
                    }
                }
                Box(
                    modifier = Modifier
                        .background(CastIronGlass, RoundedCornerShape(12.dp))
                        .border(1.dp, TarnishedBrass, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("₹$rupees", fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, color = GoldenMarigoldBright)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Left selectors
                Column(
                    modifier = Modifier.weight(1.45f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SelectorSectionTitle(Icons.Filled.Terrain, "ROUTE BIOME")
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BiomeStyle.entries.forEach { biome ->
                            SelectPill(
                                label = biome.label,
                                selected = selectedBiome == biome,
                                accent = GoldenMarigold,
                                testTag = "biome_${biome.id}",
                                onClick = { selectedBiome = biome }
                            )
                        }
                    }

                    SelectorSectionTitle(Icons.Filled.Cloud, "WEATHER & ATMOSPHERE")
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WeatherPreset.entries.forEach { w ->
                            SelectPill(
                                label = "${w.shortLabel} (${w.payoutMultiplier}x)",
                                selected = selectedWeather == w,
                                accent = MonsoonTealBright,
                                testTag = "weather_${w.id}",
                                onClick = { selectedWeather = w }
                            )
                        }
                    }

                    SelectorSectionTitle(Icons.Filled.LocalShipping, "TRADE CARGO CONTRACT")
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CargoType.entries.forEach { cargo ->
                            SelectPill(
                                label = "${cargo.label} (${cargo.payoutMultiplier}x)",
                                selected = selectedCargo == cargo,
                                accent = TerracottaSandstone,
                                testTag = "cargo_${cargo.id}",
                                onClick = { selectedCargo = cargo }
                            )
                        }
                    }
                }

                // Right Contract Summary Card
                Column(
                    modifier = Modifier
                        .weight(0.9f)
                        .fillMaxHeight()
                        .background(CastIronGlass, RoundedCornerShape(18.dp))
                        .border(1.5.dp, TarnishedBrass, RoundedCornerShape(18.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("DISPATCH MANIFEST", style = MaterialTheme.typography.labelSmall, color = GoldenMarigoldBright, letterSpacing = 1.4.sp)
                        Text(selectedBiome.label, style = MaterialTheme.typography.headlineSmall, color = ParchmentCream)
                        Text(selectedBiome.regionTag, fontSize = 10.sp, color = MonsoonTealBright, fontWeight = FontWeight.Bold)
                        ManifestRow("Weather", selectedWeather.label)
                        ManifestRow("Temp Shift", if (selectedWeather.tempDeltaC >= 0) "+${selectedWeather.tempDeltaC.toInt()}°C" else "${selectedWeather.tempDeltaC.toInt()}°C")
                        if (selectedWeather.windGustMs >= 6f) {
                            ManifestRow("Crosswind", "${selectedWeather.windGustMs.toInt()} m/s gusts", com.example.ui.theme.WarningAmber)
                        }
                        if (selectedWeather.hailIntensity > 0.2f || selectedWeather.dustIntensity > 0.4f) {
                            val hazardTag = if (selectedWeather.hailIntensity > 0.2f) "HAIL & ICE" else "DUST BLINDOUT"
                            ManifestRow("Alert", hazardTag, HazardRed)
                        }
                        ManifestRow("Cargo", selectedCargo.label)
                        ManifestRow("Load Mass", "${(selectedCargo.crateMass * 1200).toInt()} kg")
                        ManifestRow("Fragility", when {
                            selectedCargo.fragility >= 1.3f -> "VERY HIGH"
                            selectedCargo.fragility >= 1.05f -> "MODERATE"
                            else -> "STURDY"
                        })
                        if (selectedCargo.heatSensitivity > 0.25f) {
                            ManifestRow("Spoil Risk", "HEAT SENSITIVE", com.example.ui.theme.WarningAmber)
                        }
                        if (selectedCargo.waterSensitivity >= 0.45f) {
                            ManifestRow("Rain Risk", "WATER SENSITIVE", MonsoonTealBright)
                        }
                        if (selectedCargo.windCatch >= 0.35f) {
                            ManifestRow("Aero Risk", "HIGH WIND CATCH", com.example.ui.theme.WarningAmber)
                        }
                        Text(selectedCargo.perkNote, fontSize = 10.sp, color = GoldenMarigoldBright, fontWeight = FontWeight.Medium)
                        ManifestRow("Distance", "1,600m")
                        Spacer(modifier = Modifier.height(2.dp))
                        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(TarnishedBrass.copy(alpha = 0.5f)))
                        ManifestRow("Est. Payout", "₹$estPayout+", GoldenMarigoldBright)
                    }

                    Button(
                        onClick = { onLaunch(selectedBiome, selectedWeather, selectedCargo) },
                        colors = ButtonDefaults.buttonColors(containerColor = GoldenMarigold, contentColor = SandstoneDusk),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("launch_free_drive_button")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ROLL OUT", style = MaterialTheme.typography.labelLarge, letterSpacing = 1.4.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectorSectionTitle(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(icon, contentDescription = null, tint = GoldenMarigold, modifier = Modifier.size(16.dp))
        Text(text, style = MaterialTheme.typography.labelSmall, color = SandstoneMist, letterSpacing = 1.2.sp)
    }
}

@Composable
private fun SelectPill(
    label: String,
    selected: Boolean,
    accent: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) accent.copy(alpha = 0.28f) else CastIronGlass)
            .border(if (selected) 1.5.dp else 1.dp, if (selected) accent else TarnishedBrass.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) ParchmentCream else SandstoneMist,
            maxLines = 1
        )
    }
}

@Composable
private fun ManifestRow(label: String, value: String, valueColor: Color = ParchmentCream) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = SandstoneMist)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = valueColor)
    }
}
