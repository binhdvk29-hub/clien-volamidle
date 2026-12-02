package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CharacterStats
import com.example.model.TabLifecycleState
import com.example.ui.theme.JxAmberBright
import com.example.ui.theme.JxCrimsonBright
import com.example.ui.theme.JxGoldLight
import com.example.ui.theme.JxGoldPrimary
import com.example.ui.theme.JxJadeBevel
import com.example.ui.theme.JxJadeBright
import com.example.ui.theme.JxJadeDeep
import com.example.ui.theme.JxJadePrimary
import com.example.ui.theme.JxMutedText
import com.example.webview.GameTabManager

private val StripBg = Color(0xFF09100D)
private val StripBorder = Color(0x6EE6C67A)
private val CellIdleTop = Color(0xFF1A2621)
private val CellIdleBottom = Color(0xFF0E1512)
private val CellIdleBevel = Color(0xFF050908)
private val CellIdleBorder = Color(0xFF2D3E37)
private val CellSelectedTop = JxJadePrimary
private val CellSelectedBottom = JxJadeDeep
private val CellSelectedBevel = JxJadeBevel
private val CellSelectedBorder = JxGoldLight
private val IconTint = JxGoldLight
private val IconTintActive = JxJadeBright

@Composable
fun GameStatusStrip(
    tabManager: GameTabManager,
    tabCount: Int,
    characterStatsList: List<CharacterStats>,
    selectedTabIndex: Int,
    isDownloading: Boolean,
    onSelectTab: (Int) -> Unit,
    onOpenSidebar: () -> Unit,
    onOpenControlSheet: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val configuration = LocalConfiguration.current
    val isWideScreen = configuration.screenWidthDp >= 600
    val density = LocalDensity.current
    val rawFontScale = density.fontScale
    val heightScale = rawFontScale.coerceIn(1f, 2f)
    val stripHeight = 32.dp + ((heightScale - 1f) * 12f).dp

    val labelDensity = Density(
        density = density.density,
        fontScale = rawFontScale.coerceAtMost(1.3f)
    )

    val safeCount = tabCount.coerceAtLeast(0)
    val safeSelected = if (safeCount == 0) 0 else selectedTabIndex.coerceIn(0, safeCount - 1)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .testTag("game_status_strip"),
        color = StripBg,
        border = BorderStroke(1.dp, StripBorder)
    ) {
        CompositionLocalProvider(LocalDensity provides labelDensity) {
            if (safeCount <= 4) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(stripHeight)
                        .background(Brush.verticalGradient(listOf(Color(0xFF131D19), Color(0xFF080D0B))))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MenuCell(
                        tabManager = tabManager,
                        onOpenSidebar = onOpenSidebar,
                        modifier = Modifier
                            .width(44.dp)
                            .fillMaxHeight()
                    )

                    for (i in 0 until safeCount) {
                        val stats = characterStatsList.getOrElse(i) { CharacterStats(tabIndex = i) }
                        val isSelected = safeSelected == i
                        val chipModifier = if (isSelected) {
                            Modifier
                                .weight(1f)
                                .widthIn(min = 44.dp)
                                .fillMaxHeight()
                        } else {
                            Modifier
                                .width(44.dp)
                                .fillMaxHeight()
                        }

                        TabChip(
                            tabIndex = i,
                            stats = stats,
                            isSelected = isSelected,
                            tabManager = tabManager,
                            onSelectTab = onSelectTab,
                            onOpenControlSheet = onOpenControlSheet,
                            modifier = chipModifier
                        )
                    }

                    OverflowCell(
                        tabManager = tabManager,
                        selectedTabIndex = safeSelected,
                        isDownloading = isDownloading,
                        onOpenControlSheet = onOpenControlSheet,
                        modifier = Modifier
                            .width(44.dp)
                            .fillMaxHeight()
                    )
                }
            } else {
                val listState = rememberLazyListState()
                LaunchedEffect(safeSelected, safeCount) {
                    listState.animateScrollToItem(safeSelected)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(stripHeight)
                        .background(Brush.verticalGradient(listOf(Color(0xFF131D19), Color(0xFF080D0B))))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MenuCell(
                        tabManager = tabManager,
                        onOpenSidebar = onOpenSidebar,
                        modifier = Modifier
                            .width(44.dp)
                            .fillMaxHeight()
                    )

                    LazyRow(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        state = listState,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(count = safeCount) { i ->
                            val stats = characterStatsList.getOrElse(i) {
                                CharacterStats(tabIndex = i)
                            }
                            val isSelected = safeSelected == i
                            TabChip(
                                tabIndex = i,
                                stats = stats,
                                isSelected = isSelected,
                                tabManager = tabManager,
                                onSelectTab = onSelectTab,
                                onOpenControlSheet = onOpenControlSheet,
                                modifier = Modifier
                                    .width(if (isSelected) (if (isWideScreen) 116.dp else 82.dp) else 44.dp)
                                    .fillMaxHeight()
                            )
                        }
                    }

                    OverflowCell(
                        tabManager = tabManager,
                        selectedTabIndex = safeSelected,
                        isDownloading = isDownloading,
                        onOpenControlSheet = onOpenControlSheet,
                        modifier = Modifier
                            .width(44.dp)
                            .fillMaxHeight()
                    )
                }
            }
        }
    }
}

@Composable
private fun MenuCell(
    tabManager: GameTabManager,
    onOpenSidebar: () -> Unit,
    modifier: Modifier
) {
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier = modifier
            .clickable(
                role = Role.Button,
                onClick = {
                    tabManager.markUiInteraction()
                    onOpenSidebar()
                }
            )
            .semantics { contentDescription = "Mở bảng điều khiển" }
            .testTag("strip_sidebar_button")
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(top = 2.dp)
                .clip(shape)
                .background(CellIdleBevel)
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(bottom = 2.dp)
                .clip(shape)
                .background(Brush.verticalGradient(listOf(CellIdleTop, CellIdleBottom)))
                .border(1.dp, JxGoldPrimary.copy(alpha = 0.45f), shape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Menu,
                contentDescription = null,
                tint = IconTint,
                modifier = Modifier.size(17.dp)
            )
        }
    }
}

@Composable
private fun TabChip(
    tabIndex: Int,
    stats: CharacterStats,
    isSelected: Boolean,
    tabManager: GameTabManager,
    onSelectTab: (Int) -> Unit,
    onOpenControlSheet: (Int) -> Unit,
    modifier: Modifier
) {
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier = modifier
            .selectable(
                selected = isSelected,
                role = Role.Tab,
                onClick = {
                    tabManager.markUiInteraction(tabIndex)
                    if (isSelected) onOpenControlSheet(tabIndex) else onSelectTab(tabIndex)
                }
            )
            .semantics {
                contentDescription = "Tab ${tabIndex + 1}"
                stateDescription = buildString {
                    append(
                        when (stats.state) {
                            TabLifecycleState.IN_GAME -> "đang chơi"
                            TabLifecycleState.LOGGING_IN -> "đang vào game"
                            TabLifecycleState.IDLE -> "chờ mở"
                            TabLifecycleState.OFFLINE -> "đã dừng"
                        }
                    )
                    if (stats.characterName.isNotBlank() &&
                        stats.characterName != "Chưa mở tab"
                    ) {
                        append(", ")
                        append(stats.characterName)
                    }
                }
            }
            .testTag("strip_tab_chip_$tabIndex")
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(top = 2.dp)
                .clip(shape)
                .background(if (isSelected) CellSelectedBevel else CellIdleBevel)
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(bottom = 2.dp)
                .clip(shape)
                .background(
                    brush = Brush.verticalGradient(
                        colors = if (isSelected) listOf(CellSelectedTop, CellSelectedBottom) else listOf(CellIdleTop, CellIdleBottom)
                    )
                )
                .drawWithContent {
                    drawContent()
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.White.copy(alpha = if (isSelected) 0.24f else 0.08f), Color.Transparent),
                            endY = size.height * 0.55f
                        )
                    )
                }
                .border(
                    width = 1.dp,
                    color = if (isSelected) CellSelectedBorder else CellIdleBorder,
                    shape = shape
                ),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 4.dp)
            ) {
                StatusDot(state = stats.state)
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = if (isSelected) {
                        "Tab ${tabIndex + 1}" + if (stats.characterName.isNotBlank() &&
                            stats.characterName != "Chưa mở tab"
                        ) {
                            ": ${stats.characterName}"
                        } else {
                            ""
                        }
                    } else {
                        "T${tabIndex + 1}"
                    },
                    color = if (isSelected) JxGoldLight else JxMutedText,
                    fontSize = 9.5.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun OverflowCell(
    tabManager: GameTabManager,
    selectedTabIndex: Int,
    isDownloading: Boolean,
    onOpenControlSheet: (Int) -> Unit,
    modifier: Modifier
) {
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier = modifier
            .clickable(
                role = Role.Button,
                onClick = {
                    tabManager.markUiInteraction(selectedTabIndex)
                    onOpenControlSheet(selectedTabIndex)
                }
            )
            .semantics { contentDescription = "Mở bảng điều khiển nhanh" }
            .testTag("strip_overflow_button")
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(top = 2.dp)
                .clip(shape)
                .background(CellIdleBevel)
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(bottom = 2.dp)
                .clip(shape)
                .background(Brush.verticalGradient(listOf(CellIdleTop, CellIdleBottom)))
                .border(1.dp, JxGoldPrimary.copy(alpha = 0.45f), shape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.MoreHoriz,
                contentDescription = null,
                tint = if (isDownloading) IconTintActive else IconTint,
                modifier = Modifier.size(17.dp)
            )
        }
    }
}

@Composable
private fun StatusDot(state: TabLifecycleState) {
    Canvas(modifier = Modifier.size(7.dp)) {
        val radius = size.minDimension / 2f
        when (state) {
            TabLifecycleState.IN_GAME -> {
                drawCircle(color = JxJadeBright, radius = radius)
            }
            TabLifecycleState.LOGGING_IN -> {
                val stroke = 2.dp.toPx()
                drawCircle(
                    color = JxAmberBright,
                    radius = (radius - stroke / 2f).coerceAtLeast(0.5f),
                    style = Stroke(width = stroke)
                )
            }
            TabLifecycleState.IDLE -> {
                drawCircle(color = JxMutedText.copy(alpha = 0.6f), radius = radius)
            }
            TabLifecycleState.OFFLINE -> {
                drawCircle(color = JxCrimsonBright, radius = radius)
                drawLine(
                    color = StripBg,
                    start = Offset(size.width * 0.18f, size.height * 0.82f),
                    end = Offset(size.width * 0.82f, size.height * 0.18f),
                    strokeWidth = 1.dp.toPx(),
                    cap = StrokeCap.Butt
                )
            }
        }
    }
}

internal fun hasDownloadTraffic(downloadSpeedFormatted: String): Boolean =
    (downloadSpeedFormatted.substringBefore(' ').toFloatOrNull() ?: 0f) > 0f