package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.NetworkDataInfo
import com.example.model.TabLimits
import com.example.model.ViewLayoutMode
import com.example.ui.theme.JxAmberBevel
import com.example.ui.theme.JxAmberDeep
import com.example.ui.theme.JxAmberPrimary
import com.example.ui.theme.JxAzureBright
import com.example.ui.theme.JxAzurePrimary
import com.example.ui.theme.JxCrimsonBright
import com.example.ui.theme.JxCrimsonPrimary
import com.example.ui.theme.JxDialogGlass
import com.example.ui.theme.JxGoldLight
import com.example.ui.theme.JxGoldPrimary
import com.example.ui.theme.JxIvoryText
import com.example.ui.theme.JxJadeBevel
import com.example.ui.theme.JxJadeBright
import com.example.ui.theme.JxJadeDeep
import com.example.ui.theme.JxJadePrimary
import com.example.ui.theme.JxMutedText
import com.example.ui.theme.JxSurfaceGlass
import java.util.Locale

private val SheetBg = JxSurfaceGlass
private val ChipIdleFill = Color(0xFF1A2621)
private val ChipIdleBorder = Color(0xFF33473F)
private val ChipIdleText = JxMutedText
private val ChipSelectedFill = JxJadePrimary
private val ChipSelectedBorder = JxGoldLight
private val Grabber = JxGoldPrimary.copy(alpha = 0.6f)
private val TextMuted = JxMutedText
private val TextStrong = JxIvoryText

@Composable
fun ControlSheet(
    isOpen: Boolean,
    tabIndex: Int,
    tabLabel: String,
    layoutMode: ViewLayoutMode,
    fps: Int,
    networkData: NetworkDataInfo,
    onOpenTab: () -> Unit,
    onReloadTab: () -> Unit,
    onStopTab: () -> Unit,
    onChangeLayoutMode: (ViewLayoutMode) -> Unit,
    onToggleFps: () -> Unit,
    onActivateSleepMode: () -> Unit,
    onOpenSidebar: () -> Unit,
    onResetNetworkStats: () -> Unit,
    onSyncAutoMode: (String) -> Unit,
    isAutoPilotOn: Boolean,
    onOpenAutoConfig: () -> Unit,
    tabCount: Int,
    maxTabCount: Int,
    isLowRam: Boolean,
    tabCountWarnShown: Boolean,
    hasBusyTabsInRange: (Int, Int) -> Boolean,
    onSetTabCount: (Int) -> Unit,
    onMarkTabCountWarned: () -> Unit,
    appVersionName: String,
    onDismiss: () -> Unit,
    onInteract: () -> Unit,
    hasDndPolicyAccess: Boolean = false,
    onOpenSleepWakeSetup: () -> Unit = {},
    isHideMap: Boolean = false,
    onToggleHideMap: () -> Unit = {},
    isHideGame: Boolean = false,
    onToggleHideGame: () -> Unit = {},
    isPcMode: Boolean = false,
    onTogglePcMode: () -> Unit = {},
    isUltraLightTab: Boolean = false,
    onToggleUltraLightTab: () -> Unit = {},
    isTestChannel: Boolean = false,
    updateStatusLabel: String = "🔄 Cập nhật",
    onCheckUpdate: () -> Unit = {},
    gameLogs: List<String> = emptyList(),
    onClearGameLogs: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.screenWidthDp > configuration.screenHeightDp
    val isTablet = configuration.smallestScreenWidthDp >= 600
    val maxSheetHeight = configuration.screenHeightDp.dp * when {
        isTablet -> 0.56f
        isLandscape -> 0.72f
        else -> 0.48f
    }

    var lastSyncMode by remember { mutableStateOf<String?>(null) }
    var pendingGrow by remember { mutableStateOf<Int?>(null) }
    var pendingShrink by remember { mutableStateOf<Int?>(null) }
    var showLogDialog by remember { mutableStateOf(false) }
    var filterCurrentTabOnly by remember { mutableStateOf(true) }

    val dismissThresholdPx = with(LocalDensity.current) { 40.dp.toPx() }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    val panelOffset by animateFloatAsState(
        targetValue = dragOffset,
        animationSpec = if (isDragging) snap() else tween(140, easing = FastOutSlowInEasing),
        label = "control_sheet_drag"
    )

    LaunchedEffect(isOpen) {
        if (!isOpen) {
            dragOffset = 0f
            isDragging = false
        }
    }

    if (showLogDialog) {
        val ctx = androidx.compose.ui.platform.LocalContext.current
        val tabPrefix = "[Tab ${tabIndex + 1}]"
        val visibleLogs: List<String> = remember(gameLogs, filterCurrentTabOnly, tabPrefix) {
            if (filterCurrentTabOnly) gameLogs.filter { it.contains(tabPrefix) } else gameLogs
        }
        AlertDialog(
            onDismissRequest = { showLogDialog = false },
            containerColor = JxDialogGlass,
            titleContentColor = JxGoldLight,
            textContentColor = TextStrong,
            title = {
                ApplyTranslucentDialogWindow(0.28f)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "📜 Nhật ký Auto (${visibleLogs.size} dòng)",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SegmentButton(
                            label = "Tab ${tabIndex + 1}",
                            selected = filterCurrentTabOnly,
                            modifier = Modifier.weight(1f).height(30.dp),
                            onClick = { filterCurrentTabOnly = true }
                        )
                        SegmentButton(
                            label = "Tất cả",
                            selected = !filterCurrentTabOnly,
                            modifier = Modifier.weight(1f).height(30.dp),
                            onClick = { filterCurrentTabOnly = false }
                        )
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp, max = 340.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color(0xCC060B09))
                        .border(1.dp, JxGoldPrimary.copy(alpha = 0.4f), RoundedCornerShape(7.dp))
                        .verticalScroll(rememberScrollState())
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (visibleLogs.isEmpty()) {
                        Text(
                            text = "Chưa có nhật ký hoạt động nào.",
                            color = TextMuted,
                            fontSize = 10.5.sp
                        )
                    } else {
                        visibleLogs.forEach { line: String ->
                            val lineColor = when {
                                line.contains("[Loi", ignoreCase = true) || line.contains("chua dung duoc", ignoreCase = true) -> JxCrimsonBright
                                line.contains("[QHT]", ignoreCase = true) -> JxGoldLight
                                line.contains("Leo Thap", ignoreCase = true) || line.contains("Leo Tháp", ignoreCase = true) -> JxAzureBright
                                else -> TextStrong
                            }
                            Text(
                                text = line,
                                color = lineColor,
                                fontSize = 10.sp,
                                lineHeight = 13.sp
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = {
                        val content = visibleLogs.joinToString("\n")
                        if (content.isNotEmpty()) {
                            val cm = ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                            cm?.setPrimaryClip(android.content.ClipData.newPlainText("vlm_logs", content))
                            android.widget.Toast.makeText(ctx, "Đã sao chép ${visibleLogs.size} dòng nhật ký", android.widget.Toast.LENGTH_SHORT).show()
                        }
                    }) {
                        Text("Sao chép", color = JxGoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    TextButton(onClick = { onClearGameLogs() }) {
                        Text("Xóa", color = JxCrimsonBright, fontSize = 11.sp)
                    }
                    TextButton(onClick = { showLogDialog = false }) {
                        Text("Đóng", color = JxIvoryText, fontSize = 11.sp)
                    }
                }
            }
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = isOpen,
            enter = fadeIn(animationSpec = tween(150)),
            exit = fadeOut(animationSpec = tween(150))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF040806).copy(alpha = 0.34f))
                    .clickable(interactionSource = null, indication = null) {
                        onInteract()
                        onDismiss()
                    }
                    .testTag("control_sheet_scrim")
            )
        }

        AnimatedVisibility(
            visible = isOpen,
            enter = slideInVertically(
                animationSpec = tween(180, easing = FastOutSlowInEasing),
                initialOffsetY = { it }
            ),
            exit = slideOutVertically(
                animationSpec = tween(140, easing = FastOutLinearInEasing),
                targetOffsetY = { it }
            ),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Surface(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .graphicsLayer { translationY = panelOffset }
                    .testTag("control_sheet"),
                color = SheetBg,
                shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
                border = BorderStroke(
                    1.dp,
                    Brush.horizontalGradient(
                        listOf(JxGoldPrimary.copy(alpha = 0.35f), JxGoldLight.copy(alpha = 0.8f), JxGoldPrimary.copy(alpha = 0.35f))
                    )
                ),
                shadowElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .jxGlassReflection(1.15f)
                        .heightIn(max = maxSheetHeight)
                        .verticalScroll(rememberScrollState())
                        .navigationBarsPadding()
                        .padding(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(isOpen) {
                                detectVerticalDragGestures(
                                    onDragStart = { isDragging = true },
                                    onDragEnd = {
                                        isDragging = false
                                        if (dragOffset > dismissThresholdPx) {
                                            dragOffset = 0f
                                            onInteract()
                                            onDismiss()
                                        } else {
                                            dragOffset = 0f
                                        }
                                    },
                                    onDragCancel = {
                                        isDragging = false
                                        dragOffset = 0f
                                    },
                                    onVerticalDrag = { _, dragAmount ->
                                        dragOffset = (dragOffset + dragAmount).coerceAtLeast(0f)
                                    }
                                )
                            }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(30.dp)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(Grabber)
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "⚔️ Điều khiển nhanh",
                                    color = JxGoldLight,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Tab ${tabIndex + 1}: $tabLabel",
                                    color = TextMuted,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            JxButton3D(
                                onClick = {
                                    onInteract()
                                    onDismiss()
                                },
                                topColor = Color(0xFF283A33),
                                bottomColor = Color(0xFF141E1A),
                                bevelColor = Color(0xFF070C0A),
                                borderHighlight = JxGoldPrimary.copy(alpha = 0.6f),
                                cornerRadius = 7.dp,
                                depth = 2.dp,
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier
                                    .size(36.dp)
                                    .semantics { contentDescription = "Đóng bảng điều khiển" }
                                    .testTag("sheet_close_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = null,
                                    tint = JxGoldLight,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SheetButton(
                            label = "▶ Mở",
                            fill = JxJadePrimary,
                            contentColor = JxIvoryText,
                            borderColor = JxGoldLight,
                            fontSize = 10.5.sp,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sheet_open_tab"),
                            onClick = {
                                onInteract()
                                onOpenTab()
                            }
                        )
                        SheetIconButton(
                            icon = Icons.Default.Refresh,
                            contentDescription = "Tải lại tab",
                            fill = JxAzurePrimary,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sheet_reload_tab"),
                            onClick = {
                                onInteract()
                                onReloadTab()
                            }
                        )
                        SheetIconButton(
                            icon = Icons.Default.Stop,
                            contentDescription = "Dừng tab",
                            fill = JxCrimsonPrimary,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sheet_stop_tab"),
                            onClick = {
                                onInteract()
                                onStopTab()
                            }
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SegmentButton(
                            label = "⊞ 4 Dọc",
                            selected = layoutMode == ViewLayoutMode.FOUR_COLUMNS,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sheet_view_four"),
                            onClick = {
                                onInteract()
                                onChangeLayoutMode(ViewLayoutMode.FOUR_COLUMNS)
                            }
                        )
                        SegmentButton(
                            label = "⊞ 2x2",
                            selected = layoutMode == ViewLayoutMode.TWO_BY_TWO,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sheet_view_grid"),
                            onClick = {
                                onInteract()
                                onChangeLayoutMode(ViewLayoutMode.TWO_BY_TWO)
                            }
                        )
                        SegmentButton(
                            label = "🔲 1 Tab",
                            selected = layoutMode == ViewLayoutMode.SINGLE_TAB,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sheet_view_single"),
                            onClick = {
                                onInteract()
                                onChangeLayoutMode(ViewLayoutMode.SINGLE_TAB)
                            }
                        )
                    }

                    TabCountStepper(
                        tabCount = tabCount,
                        maxTabCount = maxTabCount,
                        isLowRam = isLowRam,
                        onRequestIncrease = {
                            onInteract()
                            val next = tabCount + 1
                            if (next <= maxTabCount) {
                                if (next > TabLimits.RECOMMENDED_MAX && !tabCountWarnShown) {
                                    pendingGrow = next
                                } else {
                                    onSetTabCount(next)
                                }
                            }
                        },
                        onRequestDecrease = {
                            onInteract()
                            val next = tabCount - 1
                            if (next >= TabLimits.MIN) {
                                if (hasBusyTabsInRange(next, tabCount)) {
                                    pendingShrink = next
                                } else {
                                    onSetTabCount(next)
                                }
                            }
                        }
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SheetButton(
                            label = "⚡ ${fps}FPS",
                            fill = if (fps == 30) JxAmberPrimary else ChipIdleFill,
                            contentColor = if (fps == 30) JxGoldLight else TextStrong,
                            borderColor = if (fps == 30) JxGoldLight else JxGoldPrimary.copy(alpha = 0.4f),
                            fontSize = 10.5.sp,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sheet_fps_toggle"),
                            onClick = {
                                onInteract()
                                onToggleFps()
                            }
                        )
                        SheetButton(
                            label = if (hasDndPolicyAccess) "🌙 Treo máy · 🔕" else "🌙 Treo máy",
                            fill = Color(0xFF3730A3),
                            contentColor = JxIvoryText,
                            borderColor = JxGoldLight.copy(alpha = 0.7f),
                            fontSize = 10.5.sp,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sheet_sleep_button"),
                            onClick = {
                                onInteract()
                                onActivateSleepMode()
                            }
                        )
                        val cdWakeSettings = stringResource(R.string.cd_sleep_wake_settings)
                        JxButton3D(
                            onClick = {
                                onInteract()
                                onOpenSleepWakeSetup()
                            },
                            topColor = if (hasDndPolicyAccess) JxJadePrimary else JxAmberPrimary,
                            bottomColor = if (hasDndPolicyAccess) JxJadeDeep else JxAmberDeep,
                            bevelColor = if (hasDndPolicyAccess) JxJadeBevel else JxAmberBevel,
                            borderHighlight = JxGoldLight,
                            cornerRadius = 7.dp,
                            depth = 2.5.dp,
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier
                                .width(40.dp)
                                .height(40.dp)
                                .semantics { contentDescription = cdWakeSettings }
                                .testTag("sheet_sleep_settings_button")
                        ) {
                            Text(
                                text = if (hasDndPolicyAccess) "🔕" else "⚙️",
                                fontSize = 14.sp,
                                maxLines = 1
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(36.dp)
                            .testTag("sheet_render_opt_row"),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SegmentButton(
                            label = if (isHideMap) "🗺️ Xoá hiển thị bản đồ: ĐANG BẬT" else "🗺️ Xoá hiển thị bản đồ",
                            selected = isHideMap,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp)
                                .testTag("sheet_hide_map_toggle"),
                            onClick = {
                                onInteract()
                                onToggleHideMap()
                            }
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(36.dp)
                            .testTag("sheet_hide_game_row"),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SegmentButton(
                            label = if (isHideGame) "👁️ Ẩn game: ĐANG BẬT" else "👁️ Ẩn game",
                            selected = isHideGame,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp)
                                .testTag("sheet_hide_game_toggle"),
                            onClick = {
                                onInteract()
                                onToggleHideGame()
                            }
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(36.dp)
                            .testTag("sheet_pc_mode_row"),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val pcLabel = if (isPcMode) {
                            "🖥️ PC: ĐANG BẬT (Toàn màn hình 70%)"
                        } else {
                            "🖥️ PC (Toàn màn hình 70%)"
                        }
                        SegmentButton(
                            label = pcLabel,
                            selected = isPcMode,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp)
                                .testTag("sheet_pc_mode_toggle"),
                            onClick = {
                                onInteract()
                                onTogglePcMode()
                            }
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(36.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(JxJadeDeep.copy(alpha = 0.75f))
                                .border(1.dp, JxJadeBright.copy(alpha = 0.5f), RoundedCornerShape(7.dp))
                                .jxGlassReflection(0.7f)
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = "📶 ${networkData.totalBytesFormatted} (↓${networkData.downloadSpeedFormatted})",
                                color = JxJadeBright,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        JxButton3D(
                            onClick = {
                                onInteract()
                                onResetNetworkStats()
                            },
                            topColor = JxJadePrimary,
                            bottomColor = JxJadeDeep,
                            bevelColor = JxJadeBevel,
                            borderHighlight = JxGoldLight.copy(alpha = 0.65f),
                            cornerRadius = 7.dp,
                            depth = 2.5.dp,
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier
                                .height(36.dp)
                                .semantics { contentDescription = "Reset mạng" }
                                .testTag("sheet_network_reset")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                tint = JxGoldLight,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Reset",
                                color = JxIvoryText,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Text(
                        text = "ĐỒNG BỘ AUTO CẢ $tabCount TAB",
                        color = JxGoldPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(36.dp)
                            .testTag("sheet_sync_mode_row"),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SegmentButton(
                            label = "📜 Nhiệm Vụ",
                            selected = lastSyncMode == "Nhiệm Vụ",
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sheet_sync_quest"),
                            onClick = {
                                onInteract()
                                lastSyncMode = "Nhiệm Vụ"
                                onSyncAutoMode("Nhiệm Vụ")
                            }
                        )
                        SegmentButton(
                            label = "⚔️ Phó Bản",
                            selected = lastSyncMode == "Phó Bản",
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sheet_sync_dungeon"),
                            onClick = {
                                onInteract()
                                lastSyncMode = "Phó Bản"
                                onSyncAutoMode("Phó Bản")
                            }
                        )
                        SegmentButton(
                            label = "🔥 Luyện Công",
                            selected = lastSyncMode == "Luyện Công",
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sheet_sync_grind"),
                            onClick = {
                                onInteract()
                                lastSyncMode = "Luyện Công"
                                onSyncAutoMode("Luyện Công")
                            }
                        )
                    }

                    SheetButton(
                        label = if (isAutoPilotOn) {
                            "🤖 Tự động (Tab ${tabIndex + 1}) · 🟢 ĐANG BẬT"
                        } else {
                            "🤖 Tự động (Tab ${tabIndex + 1}) · ⚪ Đang tắt"
                        },
                        fill = if (isAutoPilotOn) JxJadePrimary else JxAmberPrimary,
                        contentColor = JxGoldLight,
                        borderColor = JxGoldLight,
                        fontSize = 10.5.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .testTag("sheet_auto_config"),
                        onClick = {
                            onInteract()
                            onOpenAutoConfig()
                        }
                    )

                    SheetButton(
                        label = if (isUltraLightTab) {
                            "⚡ Siêu nhẹ (Tab ${tabIndex + 1}) · 🟢 ĐANG BẬT"
                        } else {
                            "⚡ Siêu nhẹ (Tab ${tabIndex + 1}) · ⚪ Đang tắt"
                        },
                        fill = if (isUltraLightTab) JxAzurePrimary else ChipIdleFill,
                        contentColor = if (isUltraLightTab) JxGoldLight else TextStrong,
                        borderColor = if (isUltraLightTab) JxGoldLight else ChipIdleBorder,
                        fontSize = 10.5.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                            .testTag("sheet_ultra_light_tab"),
                        onClick = {
                            onInteract()
                            onToggleUltraLightTab()
                        }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SheetButton(
                            label = "☰ Bảng điều khiển",
                            fill = ChipIdleFill,
                            contentColor = TextStrong,
                            borderColor = JxGoldPrimary.copy(alpha = 0.45f),
                            fontSize = 10.5.sp,
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .testTag("sheet_sidebar_button"),
                            onClick = {
                                onInteract()
                                onOpenSidebar()
                            }
                        )
                        SheetButton(
                            label = if (gameLogs.isEmpty()) "📜 Nhật ký" else "📜 Nhật ký (${gameLogs.size})",
                            fill = Color(0xFF2B210B),
                            contentColor = JxGoldLight,
                            borderColor = JxGoldPrimary,
                            fontSize = 10.5.sp,
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .testTag("sheet_logs_button"),
                            onClick = {
                                onInteract()
                                showLogDialog = true
                            }
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(36.dp)
                            .testTag("sheet_version_row"),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(Color(0xB80A110E))
                                .border(1.dp, JxGoldPrimary.copy(alpha = 0.4f), RoundedCornerShape(7.dp))
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            val chTag = if (isTestChannel) " [TEST]" else " [CHÍNH]"
                            Text(
                                text = "📦 v$appVersionName$chTag",
                                color = if (isTestChannel) JxGoldLight else TextMuted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        SheetButton(
                            label = updateStatusLabel,
                            fill = JxAzurePrimary,
                            contentColor = JxGoldLight,
                            borderColor = JxGoldLight.copy(alpha = 0.7f),
                            fontSize = 10.sp,
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("sheet_check_update_button"),
                            onClick = {
                                onInteract()
                                onCheckUpdate()
                            }
                        )
                    }
                }
            }
        }
    }

    pendingGrow?.let { next ->
        AlertDialog(
            onDismissRequest = { pendingGrow = null },
            containerColor = JxDialogGlass,
            textContentColor = TextStrong,
            text = {
                ApplyTranslucentDialogWindow(0.28f)
                Text(
                    text = stringResource(
                        R.string.tab_count_confirm_grow,
                        next,
                        String.format(Locale.US, "%.1f", next * 0.3),
                        next * 50
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingGrow = null
                        onInteract()
                        onMarkTabCountWarned()
                        onSetTabCount(next)
                    },
                    modifier = Modifier.testTag("tab_count_grow_ok")
                ) {
                    Text(text = stringResource(R.string.tab_count_confirm_ok), color = JxGoldLight, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingGrow = null }) {
                    Text(text = stringResource(R.string.tab_count_confirm_cancel), color = TextMuted)
                }
            }
        )
    }

    pendingShrink?.let { next ->
        AlertDialog(
            onDismissRequest = { pendingShrink = null },
            containerColor = JxDialogGlass,
            textContentColor = TextStrong,
            text = {
                ApplyTranslucentDialogWindow(0.28f)
                Text(
                    text = stringResource(
                        R.string.tab_count_confirm_shrink,
                        next,
                        next + 1,
                        tabCount
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingShrink = null
                        onInteract()
                        onSetTabCount(next)
                    },
                    modifier = Modifier.testTag("tab_count_shrink_ok")
                ) {
                    Text(text = stringResource(R.string.tab_count_confirm_ok), color = JxGoldLight, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingShrink = null }) {
                    Text(text = stringResource(R.string.tab_count_confirm_cancel), color = TextMuted)
                }
            }
        )
    }
}

@Composable
private fun TabCountStepper(
    tabCount: Int,
    maxTabCount: Int,
    isLowRam: Boolean,
    onRequestIncrease: () -> Unit,
    onRequestDecrease: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .testTag("sheet_tab_count_row"),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.tab_count_label),
                color = TextMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                modifier = Modifier.weight(1f)
            )

            StepButton(
                label = "−",
                enabled = tabCount > TabLimits.MIN,
                contentDescription = stringResource(R.string.cd_tab_count_decrease),
                testTag = "sheet_tab_count_minus",
                onClick = onRequestDecrease
            )

            Text(
                text = tabCount.toString(),
                color = JxGoldLight,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .width(26.dp)
                    .testTag("sheet_tab_count_value")
            )

            StepButton(
                label = "+",
                enabled = tabCount < maxTabCount,
                contentDescription = stringResource(R.string.cd_tab_count_increase),
                testTag = "sheet_tab_count_plus",
                onClick = onRequestIncrease
            )
        }

        if (tabCount > TabLimits.RECOMMENDED_MAX) {
            Text(
                text = stringResource(R.string.tab_count_warn_inline),
                color = JxGoldLight,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.testTag("sheet_tab_count_warning")
            )
        }

        if (isLowRam && tabCount >= maxTabCount) {
            Text(
                text = stringResource(R.string.tab_count_low_ram_block),
                color = JxCrimsonBright,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.testTag("sheet_tab_count_low_ram")
            )
        }
    }
}

@Composable
private fun StepButton(
    label: String,
    enabled: Boolean,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit
) {
    JxButton3D(
        onClick = onClick,
        enabled = enabled,
        topColor = Color(0xFF23342D),
        bottomColor = Color(0xFF121C18),
        bevelColor = Color(0xFF060B09),
        borderHighlight = JxGoldPrimary.copy(alpha = 0.65f),
        cornerRadius = 7.dp,
        depth = 2.5.dp,
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier
            .width(44.dp)
            .height(40.dp)
            .semantics { this.contentDescription = contentDescription }
            .testTag(testTag)
    ) {
        Text(
            text = label,
            color = if (enabled) JxGoldLight else Color(0xFF475569),
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun SheetButton(
    label: String,
    fill: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    borderColor: Color? = null,
    fontSize: TextUnit = 10.5.sp,
    onClick: () -> Unit
) {
    val bottom = Color(
        red = (fill.red * 0.62f).coerceIn(0f, 1f),
        green = (fill.green * 0.62f).coerceIn(0f, 1f),
        blue = (fill.blue * 0.62f).coerceIn(0f, 1f),
        alpha = 1f
    )
    val bevel = Color(
        red = (fill.red * 0.34f).coerceIn(0f, 1f),
        green = (fill.green * 0.34f).coerceIn(0f, 1f),
        blue = (fill.blue * 0.34f).coerceIn(0f, 1f),
        alpha = 1f
    )
    JxButton3D(
        onClick = onClick,
        topColor = fill,
        bottomColor = bottom,
        bevelColor = bevel,
        borderHighlight = borderColor ?: JxGoldPrimary.copy(alpha = 0.55f),
        cornerRadius = 7.dp,
        depth = 2.5.dp,
        contentPadding = PaddingValues(horizontal = 4.dp),
        modifier = modifier
    ) {
        Text(
            text = label,
            color = contentColor,
            fontSize = fontSize,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SheetIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    fill: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bottom = Color(
        red = (fill.red * 0.62f).coerceIn(0f, 1f),
        green = (fill.green * 0.62f).coerceIn(0f, 1f),
        blue = (fill.blue * 0.62f).coerceIn(0f, 1f),
        alpha = 1f
    )
    val bevel = Color(
        red = (fill.red * 0.34f).coerceIn(0f, 1f),
        green = (fill.green * 0.34f).coerceIn(0f, 1f),
        blue = (fill.blue * 0.34f).coerceIn(0f, 1f),
        alpha = 1f
    )
    JxButton3D(
        onClick = onClick,
        topColor = fill,
        bottomColor = bottom,
        bevelColor = bevel,
        borderHighlight = JxGoldLight.copy(alpha = 0.65f),
        cornerRadius = 7.dp,
        depth = 2.5.dp,
        contentPadding = PaddingValues(0.dp),
        modifier = modifier.semantics { this.contentDescription = contentDescription }
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = JxIvoryText,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun SegmentButton(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    JxButton3D(
        onClick = onClick,
        topColor = if (selected) ChipSelectedFill else ChipIdleFill,
        bottomColor = if (selected) JxJadeDeep else Color(0xFF0E1512),
        bevelColor = if (selected) JxJadeBevel else Color(0xFF050807),
        borderHighlight = if (selected) ChipSelectedBorder else ChipIdleBorder,
        cornerRadius = 7.dp,
        depth = 2.5.dp,
        contentPadding = PaddingValues(horizontal = 3.dp),
        modifier = modifier.semantics { this.selected = selected }
    ) {
        Text(
            text = label,
            color = if (selected) JxGoldLight else ChipIdleText,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}