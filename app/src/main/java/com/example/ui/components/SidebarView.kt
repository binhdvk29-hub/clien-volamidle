package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CharacterStats
import com.example.model.TabLifecycleState
import com.example.ui.theme.JxAmberBright
import com.example.ui.theme.JxAzureBevel
import com.example.ui.theme.JxAzureBright
import com.example.ui.theme.JxAzureDeep
import com.example.ui.theme.JxAzurePrimary
import com.example.ui.theme.JxCardGlass
import com.example.ui.theme.JxCrimsonBevel
import com.example.ui.theme.JxCrimsonBright
import com.example.ui.theme.JxCrimsonDeep
import com.example.ui.theme.JxCrimsonPrimary
import com.example.ui.theme.JxGoldLight
import com.example.ui.theme.JxGoldPrimary
import com.example.ui.theme.JxIvoryText
import com.example.ui.theme.JxJadeBevel
import com.example.ui.theme.JxJadeBright
import com.example.ui.theme.JxJadeDeep
import com.example.ui.theme.JxJadePrimary
import com.example.ui.theme.JxMutedText
import com.example.ui.theme.JxSubText
import com.example.ui.theme.JxSurfaceGlass
import com.example.webview.DeviceOptimizationMode
import com.example.webview.DeviceProfiler

@Composable
fun SidebarView(
    isMasterAutoRunning: Boolean,
    tabCount: Int,
    characterStatsList: List<CharacterStats>,
    selectedTabIndex: Int,
    onSelectTab: (Int) -> Unit,
    onLoginAll: () -> Unit,
    onStopAll: () -> Unit,
    onEditAccount: (Int) -> Unit,
    onToggleSidebar: () -> Unit,
    modifier: Modifier = Modifier.width(265.dp),
    getAccount: ((Int) -> com.example.model.AccountConfig)? = null,
    isBlackScreenSynced: Boolean = false,
    onSyncBlackScreen: (Boolean) -> Unit = {},
    isHideMapSynced: Boolean = false,
    onSyncHideMap: (Boolean) -> Unit = {},
    isHideGameSynced: Boolean = false,
    onSyncHideGame: (Boolean) -> Unit = {},
    isPcMode: Boolean = false,
    isLandscape: Boolean = false,
    onTogglePcMode: () -> Unit = {},
    deviceOptimizationMode: DeviceOptimizationMode = DeviceProfiler.currentMode(),
    onOpenDeviceProfilePicker: () -> Unit = {},
    onSyncSellExcess: () -> Unit = {},
    onExportBackup: () -> Unit = {},
    onImportBackup: () -> Unit = {}
) {
    Surface(
        modifier = modifier
            .fillMaxHeight()
            .testTag("control_sidebar"),
        color = JxSurfaceGlass,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                listOf(JxGoldLight.copy(alpha = 0.65f), JxGoldPrimary.copy(alpha = 0.25f))
            )
        ),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .jxGlassReflection(1.1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "⚔️ BẢNG ĐIỀU KHIỂN",
                    color = JxGoldLight,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.6.sp
                )
                JxButton3D(
                    onClick = onToggleSidebar,
                    topColor = Color(0xFF1F3029),
                    bottomColor = Color(0xFF101815),
                    bevelColor = Color(0xFF050807),
                    borderHighlight = JxGoldPrimary.copy(alpha = 0.6f),
                    cornerRadius = 6.dp,
                    depth = 2.dp,
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier
                        .size(28.dp)
                        .testTag("toggle_sidebar_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.ChevronLeft,
                        contentDescription = "Ẩn bảng",
                        tint = JxGoldLight,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("master_control_row"),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                JxButton3D(
                    onClick = onLoginAll,
                    topColor = JxJadePrimary,
                    bottomColor = JxJadeDeep,
                    bevelColor = JxJadeBevel,
                    borderHighlight = JxGoldLight.copy(alpha = 0.8f),
                    cornerRadius = 7.dp,
                    depth = 3.dp,
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .testTag("master_login_all_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Đăng nhập",
                        tint = JxGoldLight,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "ĐĂNG NHẬP HẾT",
                        color = JxIvoryText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }

                JxButton3D(
                    onClick = onStopAll,
                    topColor = JxCrimsonPrimary,
                    bottomColor = JxCrimsonDeep,
                    bevelColor = JxCrimsonBevel,
                    borderHighlight = JxGoldLight.copy(alpha = 0.65f),
                    cornerRadius = 7.dp,
                    depth = 3.dp,
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .testTag("master_stop_all_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Stop,
                        contentDescription = "Dừng",
                        tint = JxIvoryText,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "DỪNG TẤT CẢ",
                        color = JxIvoryText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "DANH SÁCH NHÂN VẬT ($tabCount TAB)",
                color = JxGoldPrimary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))

            Column(
                verticalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                for (tabIdx in 0 until tabCount) {
                    val stats = characterStatsList.getOrElse(tabIdx) { CharacterStats(tabIndex = tabIdx) }
                    val isSelected = selectedTabIndex == tabIdx
                    val account = getAccount?.invoke(tabIdx)

                    CharacterCard(
                        tabIndex = tabIdx,
                        stats = stats,
                        account = account,
                        isSelected = isSelected,
                        onSelect = { onSelectTab(tabIdx) },
                        onEditAccount = { onEditAccount(tabIdx) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = JxGoldPrimary.copy(alpha = 0.25f), thickness = 1.dp)
            Spacer(modifier = Modifier.height(8.dp))

            val activeStats = characterStatsList.getOrElse(selectedTabIndex) { CharacterStats(tabIndex = selectedTabIndex) }
            Text(
                text = "THÔNG SỐ TAB ${selectedTabIndex + 1}: ${activeStats.characterName}",
                color = JxGoldLight,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))

            JxGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("inventory_quest_panel"),
                containerColor = Color(0xB80A110E),
                borderColor = JxGoldPrimary.copy(alpha = 0.42f),
                cornerRadius = 7.dp
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val knbDisplay = if (activeStats.tasksCompleted.isNotBlank()) {
                        activeStats.tasksCompleted
                    } else {
                        "0 / 1000"
                    }
                    StatRow(label = "🧧 Đại Hồng Bao", value = activeStats.daiHongBao, valueColor = JxCrimsonBright)
                    StatRow(label = "🧧 Hồng Bao", value = activeStats.hongBao, valueColor = Color(0xFFFCA5A5))
                    StatRow(label = "👹 Boss HK đã hạ", value = activeStats.bossHoangKim, valueColor = JxGoldLight)
                    if (activeStats.bossTuan.isNotBlank()) {
                        StatRow(label = "🐉 Boss Tuần", value = activeStats.bossTuan, valueColor = JxAmberBright)
                    }
                    if (activeStats.lienDau.isNotBlank()) {
                        StatRow(label = "🏆 Liên Đấu", value = activeStats.lienDau, valueColor = JxGoldLight)
                    }
                    StatRow(label = "📜 Dã Tẩu", value = activeStats.daTauQuest, valueColor = JxJadeBright)
                    StatRow(label = "💎 KNB", value = knbDisplay, valueColor = JxAzureBright)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = JxGoldPrimary.copy(alpha = 0.25f), thickness = 1.dp)
            Spacer(modifier = Modifier.height(8.dp))

            JxButton3D(
                onClick = onOpenDeviceProfilePicker,
                topColor = Color(0xFF162A24),
                bottomColor = Color(0xFF0C1714),
                bevelColor = Color(0xFF050A08),
                borderHighlight = JxGoldPrimary.copy(alpha = 0.65f),
                cornerRadius = 7.dp,
                depth = 2.5.dp,
                contentPadding = PaddingValues(horizontal = 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .testTag("sidebar_device_profile_button")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "⚙️ Dòng máy: ${deviceOptimizationMode.shortBadge}",
                        color = JxGoldLight,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "Đổi",
                        color = JxJadeBright,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            SyncedToggleCheckboxRow(
                label = "Màn hình đen",
                checked = isBlackScreenSynced,
                tabCount = tabCount,
                testTag = "sync_black_screen_checkbox",
                onToggle = { onSyncBlackScreen(!isBlackScreenSynced) }
            )

            Spacer(modifier = Modifier.height(6.dp))

            SyncedToggleCheckboxRow(
                label = "🗺️ Xoá hiển thị bản đồ",
                checked = isHideMapSynced,
                tabCount = tabCount,
                testTag = "sync_hide_map_checkbox",
                onToggle = { onSyncHideMap(!isHideMapSynced) }
            )

            Spacer(modifier = Modifier.height(6.dp))

            SyncedToggleCheckboxRow(
                label = "👁️ Ẩn game",
                checked = isHideGameSynced,
                tabCount = tabCount,
                testTag = "sync_hide_game_checkbox",
                onToggle = { onSyncHideGame(!isHideGameSynced) }
            )

            Spacer(modifier = Modifier.height(6.dp))

            SyncedToggleCheckboxRow(
                label = "🖥️ PC (Toàn màn hình 70%)",
                checked = isPcMode,
                tabCount = tabCount,
                testTag = "sync_pc_mode_checkbox",
                onToggle = { onTogglePcMode() }
            )

            Spacer(modifier = Modifier.height(6.dp))

            JxButton3D(
                onClick = onSyncSellExcess,
                topColor = Color(0xFF1A352C),
                bottomColor = Color(0xFF0E1E19),
                bevelColor = Color(0xFF060E0B),
                borderHighlight = JxGoldLight.copy(alpha = 0.72f),
                cornerRadius = 7.dp,
                depth = 3.dp,
                contentPadding = PaddingValues(horizontal = 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .testTag("sync_sell_excess_button")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "🧹 Bán đồ thừa",
                        color = JxIvoryText,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Text(
                        text = "Đồng bộ $tabCount Tab",
                        color = JxGoldLight,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("account_backup_restore_row"),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                JxButton3D(
                    onClick = onExportBackup,
                    topColor = JxAzurePrimary,
                    bottomColor = JxAzureDeep,
                    bevelColor = JxAzureBevel,
                    borderHighlight = JxGoldLight.copy(alpha = 0.65f),
                    cornerRadius = 7.dp,
                    depth = 3.dp,
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .testTag("export_accounts_backup_button")
                ) {
                    Text(
                        text = "💾 Lưu file TK",
                        color = JxIvoryText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                JxButton3D(
                    onClick = onImportBackup,
                    topColor = JxJadePrimary,
                    bottomColor = JxJadeDeep,
                    bevelColor = JxJadeBevel,
                    borderHighlight = JxGoldLight.copy(alpha = 0.65f),
                    cornerRadius = 7.dp,
                    depth = 3.dp,
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .testTag("import_accounts_backup_button")
                ) {
                    Text(
                        text = "📥 Nạp lại TK",
                        color = JxIvoryText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
fun CharacterCard(
    tabIndex: Int,
    stats: CharacterStats,
    account: com.example.model.AccountConfig?,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onEditAccount: () -> Unit
) {
    JxGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .height(76.dp)
            .clickable { onSelect() }
            .testTag("char_card_tab_$tabIndex"),
        containerColor = if (isSelected) Color(0xCC162922) else JxCardGlass,
        borderColor = if (isSelected) JxGoldLight else JxGoldPrimary.copy(alpha = 0.26f),
        cornerRadius = 7.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 7.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    val dotColor = when (stats.state) {
                        TabLifecycleState.IN_GAME -> JxJadeBright
                        TabLifecycleState.LOGGING_IN -> JxAmberBright
                        TabLifecycleState.IDLE -> JxMutedText
                        TabLifecycleState.OFFLINE -> JxCrimsonBright
                    }

                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Tab ${tabIndex + 1}: ${stats.characterName}",
                        color = if (isSelected) JxGoldLight else JxIvoryText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = when (stats.state) {
                        TabLifecycleState.IN_GAME -> "🟢 Online"
                        TabLifecycleState.LOGGING_IN -> "🟡 Đang vào"
                        TabLifecycleState.IDLE -> "⚪ Chờ mở"
                        TabLifecycleState.OFFLINE -> "🔴 Đã dừng"
                    },
                    color = when (stats.state) {
                        TabLifecycleState.IN_GAME -> JxJadeBright
                        TabLifecycleState.LOGGING_IN -> JxAmberBright
                        TabLifecycleState.IDLE -> JxMutedText
                        TabLifecycleState.OFFLINE -> JxCrimsonBright
                    },
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            }

            Text(
                text = "Phái: ${stats.sect} | Cấp ${stats.level} - ${stats.expPercent}",
                color = JxSubText,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stats.lastStatus,
                    color = JxMutedText,
                    fontSize = 8.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                val accountLabel = if (account != null && account.username.isNotBlank()) "🔑 ${account.username} (Đổi)" else "🔑 TK (Đổi)"
                JxButton3D(
                    onClick = onEditAccount,
                    topColor = Color(0xFF283A33),
                    bottomColor = Color(0xFF16221D),
                    bevelColor = Color(0xFF0A100D),
                    borderHighlight = JxGoldPrimary.copy(alpha = 0.6f),
                    cornerRadius = 5.dp,
                    depth = 2.dp,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 1.dp),
                    modifier = Modifier
                        .height(21.dp)
                        .testTag("edit_account_tab_$tabIndex")
                ) {
                    Text(
                        text = accountLabel,
                        color = JxGoldLight,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun SyncedToggleCheckboxRow(
    label: String,
    checked: Boolean,
    tabCount: Int,
    testTag: String,
    onToggle: () -> Unit
) {
    JxButton3D(
        onClick = onToggle,
        topColor = if (checked) JxJadePrimary else Color(0xFF192420),
        bottomColor = if (checked) JxJadeDeep else Color(0xFF0E1512),
        bevelColor = if (checked) JxJadeBevel else Color(0xFF050807),
        borderHighlight = if (checked) JxGoldLight else JxGoldPrimary.copy(alpha = 0.35f),
        cornerRadius = 7.dp,
        depth = 2.5.dp,
        contentPadding = PaddingValues(horizontal = 8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (checked) JxGoldLight else Color(0xFF0B110E))
                        .border(
                            width = 1.dp,
                            color = if (checked) JxGoldPrimary else JxMutedText,
                            shape = RoundedCornerShape(4.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (checked) {
                        Text(
                            text = "✓",
                            color = Color(0xFF08140F),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = label,
                    color = if (checked) JxGoldLight else JxIvoryText,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (checked) {
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "🟢 Đang bật ($tabCount Tab)",
                    color = JxJadeBright,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun StatRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = JxSubText,
            fontSize = 10.sp,
            maxLines = 1
        )
        Text(
            text = value,
            color = valueColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}