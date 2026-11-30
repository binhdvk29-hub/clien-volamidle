package com.example.ui.components

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material.icons.filled.WebAsset
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.NetworkDataInfo
import com.example.model.ViewLayoutMode
import com.example.ui.theme.JxAmberBevel
import com.example.ui.theme.JxAmberDeep
import com.example.ui.theme.JxAmberPrimary
import com.example.ui.theme.JxAzureBevel
import com.example.ui.theme.JxAzureDeep
import com.example.ui.theme.JxAzurePrimary
import com.example.ui.theme.JxGoldLight
import com.example.ui.theme.JxGoldPrimary
import com.example.ui.theme.JxIvoryText
import com.example.ui.theme.JxJadeBevel
import com.example.ui.theme.JxJadeBright
import com.example.ui.theme.JxJadeDeep
import com.example.ui.theme.JxJadePrimary
import com.example.ui.theme.JxMutedText

@Composable
fun HeaderBar(
    isSidebarVisible: Boolean,
    onToggleSidebar: () -> Unit,
    networkData: NetworkDataInfo,
    onResetNetworkStats: () -> Unit,
    fps: Int,
    onToggleFps: () -> Unit,
    onActivateSleepMode: () -> Unit,
    layoutMode: ViewLayoutMode,
    onChangeLayoutMode: (ViewLayoutMode) -> Unit,
    selectedTabIndex: Int = 0,
    onSelectTab: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val configuration = LocalConfiguration.current
    val isPortrait = configuration.orientation == Configuration.ORIENTATION_PORTRAIT

    var viewMenuExpanded by remember { mutableStateOf(false) }
    val headerScrollState = rememberScrollState()

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .testTag("app_header_bar"),
        color = Color(0xFF0A110E),
        border = BorderStroke(1.dp, JxGoldPrimary.copy(alpha = 0.42f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF15221D), Color(0xFF0A100D))
                    )
                )
                .jxGlassReflection(0.8f)
                .horizontalScroll(headerScrollState)
                .padding(horizontal = 8.dp)
                .testTag("header_bar_scroll_row"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!isSidebarVisible || isPortrait) {
                    JxButton3D(
                        onClick = onToggleSidebar,
                        topColor = Color(0xFF1F322B),
                        bottomColor = Color(0xFF101A16),
                        bevelColor = Color(0xFF050908),
                        borderHighlight = JxGoldPrimary.copy(alpha = 0.7f),
                        cornerRadius = 6.dp,
                        depth = 2.dp,
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier
                            .size(30.dp)
                            .testTag("expand_sidebar_button")
                    ) {
                        Icon(
                            imageVector = if (isPortrait) Icons.Default.Menu else Icons.Default.ChevronRight,
                            contentDescription = "Hiện bảng điều khiển",
                            tint = JxGoldLight,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                }

                Text(
                    text = "⚔️ VÕ LÂM IDLE",
                    color = JxGoldLight,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.6.sp,
                    maxLines = 1,
                    softWrap = false
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                NetworkTrafficBadge(
                    networkData = networkData,
                    onResetNetworkStats = onResetNetworkStats
                )

                FpsLockButton(
                    fps = fps,
                    onToggleFps = onToggleFps
                )

                SleepModeButton(
                    onActivateSleepMode = onActivateSleepMode
                )

                ViewModeButton(
                    layoutMode = layoutMode,
                    onChangeLayoutMode = onChangeLayoutMode,
                    viewMenuExpanded = viewMenuExpanded,
                    onToggleViewMenu = { viewMenuExpanded = it }
                )

                if (layoutMode == ViewLayoutMode.SINGLE_TAB) {
                    SingleTabQuickChips(
                        selectedTabIndex = selectedTabIndex,
                        onSelectTab = onSelectTab
                    )
                }
            }
        }
    }
}

@Composable
private fun NetworkTrafficBadge(
    networkData: NetworkDataInfo,
    onResetNetworkStats: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = JxJadeDeep.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, JxJadeBright.copy(alpha = 0.55f)),
        modifier = Modifier.testTag("network_traffic_badge")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .jxGlassReflection(0.7f)
                .padding(horizontal = 6.dp, vertical = 4.dp)
        ) {
            Text(
                text = "📶 ${networkData.totalBytesFormatted} (↓${networkData.downloadSpeedFormatted})",
                color = JxJadeBright,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = "Reset mạng",
                tint = JxGoldLight,
                modifier = Modifier
                    .size(13.dp)
                    .clickable { onResetNetworkStats() }
            )
        }
    }
}

@Composable
private fun FpsLockButton(
    fps: Int,
    onToggleFps: () -> Unit
) {
    val isEco = (fps == 30)
    JxButton3D(
        onClick = onToggleFps,
        topColor = if (isEco) JxAmberPrimary else Color(0xFF1F2D27),
        bottomColor = if (isEco) JxAmberDeep else Color(0xFF101815),
        bevelColor = if (isEco) JxAmberBevel else Color(0xFF050807),
        borderHighlight = if (isEco) JxGoldLight else JxGoldPrimary.copy(alpha = 0.45f),
        cornerRadius = 6.dp,
        depth = 2.dp,
        contentPadding = PaddingValues(horizontal = 7.dp, vertical = 3.dp),
        modifier = Modifier
            .height(27.dp)
            .testTag("fps_toggle_button")
    ) {
        Icon(
            imageVector = Icons.Default.Speed,
            contentDescription = "FPS",
            tint = if (isEco) JxGoldLight else JxMutedText,
            modifier = Modifier.size(12.dp)
        )
        Spacer(modifier = Modifier.width(3.dp))
        Text(
            text = "⚡ ${fps}FPS",
            color = if (isEco) JxGoldLight else JxIvoryText,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun SleepModeButton(
    onActivateSleepMode: () -> Unit
) {
    JxButton3D(
        onClick = onActivateSleepMode,
        topColor = Color(0xFF4338CA),
        bottomColor = Color(0xFF28217A),
        bevelColor = Color(0xFF141047),
        borderHighlight = JxGoldLight.copy(alpha = 0.72f),
        cornerRadius = 6.dp,
        depth = 2.dp,
        contentPadding = PaddingValues(horizontal = 7.dp, vertical = 3.dp),
        modifier = Modifier
            .height(27.dp)
            .testTag("sleep_mode_button")
    ) {
        Icon(
            imageVector = Icons.Default.Bedtime,
            contentDescription = "Treo máy",
            tint = JxGoldLight,
            modifier = Modifier.size(12.dp)
        )
        Spacer(modifier = Modifier.width(3.dp))
        Text(
            text = "🌙 Treo máy",
            color = JxIvoryText,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun ViewModeButton(
    layoutMode: ViewLayoutMode,
    onChangeLayoutMode: (ViewLayoutMode) -> Unit,
    viewMenuExpanded: Boolean,
    onToggleViewMenu: (Boolean) -> Unit
) {
    Box {
        JxButton3D(
            onClick = {
                val next = when (layoutMode) {
                    ViewLayoutMode.FOUR_COLUMNS -> ViewLayoutMode.TWO_BY_TWO
                    ViewLayoutMode.TWO_BY_TWO -> ViewLayoutMode.SINGLE_TAB
                    ViewLayoutMode.SINGLE_TAB -> ViewLayoutMode.FOUR_COLUMNS
                }
                onChangeLayoutMode(next)
            },
            topColor = JxAzurePrimary,
            bottomColor = JxAzureDeep,
            bevelColor = JxAzureBevel,
            borderHighlight = JxGoldLight.copy(alpha = 0.72f),
            cornerRadius = 6.dp,
            depth = 2.dp,
            contentPadding = PaddingValues(horizontal = 7.dp, vertical = 3.dp),
            modifier = Modifier
                .height(27.dp)
                .testTag("view_mode_toggle_button")
        ) {
            Icon(
                imageVector = when (layoutMode) {
                    ViewLayoutMode.FOUR_COLUMNS -> Icons.Default.ViewColumn
                    ViewLayoutMode.TWO_BY_TWO -> Icons.Default.GridView
                    ViewLayoutMode.SINGLE_TAB -> Icons.Default.WebAsset
                },
                contentDescription = "Chế độ hiển thị",
                tint = JxGoldLight,
                modifier = Modifier.size(12.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = when (layoutMode) {
                    ViewLayoutMode.FOUR_COLUMNS -> "VIEW: 4 Dọc"
                    ViewLayoutMode.TWO_BY_TWO -> "VIEW: Lưới 2x2"
                    ViewLayoutMode.SINGLE_TAB -> "VIEW: 1 Tab"
                },
                color = JxIvoryText,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = "▼",
                color = JxGoldLight,
                fontSize = 8.5.sp,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.clickable { onToggleViewMenu(true) }
            )
        }

        DropdownMenu(
            expanded = viewMenuExpanded,
            onDismissRequest = { onToggleViewMenu(false) },
            modifier = Modifier.background(Color(0xFF101915))
        ) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = "⊞ 4 Cột Dọc (1x4)",
                        color = if (layoutMode == ViewLayoutMode.FOUR_COLUMNS) JxGoldLight else JxIvoryText,
                        fontSize = 11.sp,
                        fontWeight = if (layoutMode == ViewLayoutMode.FOUR_COLUMNS) FontWeight.Bold else FontWeight.Normal
                    )
                },
                onClick = {
                    onChangeLayoutMode(ViewLayoutMode.FOUR_COLUMNS)
                    onToggleViewMenu(false)
                }
            )
            DropdownMenuItem(
                text = {
                    Text(
                        text = "⊞ Lưới 2x2 (4 Ngang)",
                        color = if (layoutMode == ViewLayoutMode.TWO_BY_TWO) JxGoldLight else JxIvoryText,
                        fontSize = 11.sp,
                        fontWeight = if (layoutMode == ViewLayoutMode.TWO_BY_TWO) FontWeight.Bold else FontWeight.Normal
                    )
                },
                onClick = {
                    onChangeLayoutMode(ViewLayoutMode.TWO_BY_TWO)
                    onToggleViewMenu(false)
                }
            )
            DropdownMenuItem(
                text = {
                    Text(
                        text = "🔲 1 Tab (Toàn màn hình)",
                        color = if (layoutMode == ViewLayoutMode.SINGLE_TAB) JxGoldLight else JxIvoryText,
                        fontSize = 11.sp,
                        fontWeight = if (layoutMode == ViewLayoutMode.SINGLE_TAB) FontWeight.Bold else FontWeight.Normal
                    )
                },
                onClick = {
                    onChangeLayoutMode(ViewLayoutMode.SINGLE_TAB)
                    onToggleViewMenu(false)
                }
            )
        }
    }
}

@Composable
private fun SingleTabQuickChips(
    selectedTabIndex: Int,
    onSelectTab: (Int) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        (0..3).forEach { index ->
            val sel = (selectedTabIndex == index)
            JxButton3D(
                onClick = { onSelectTab(index) },
                topColor = if (sel) JxJadePrimary else Color(0xFF1A2621),
                bottomColor = if (sel) JxJadeDeep else Color(0xFF0E1512),
                bevelColor = if (sel) JxJadeBevel else Color(0xFF050807),
                borderHighlight = if (sel) JxGoldLight else JxGoldPrimary.copy(alpha = 0.35f),
                cornerRadius = 5.dp,
                depth = 2.dp,
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                modifier = Modifier
                    .height(25.dp)
                    .testTag("header_tab_select_$index")
            ) {
                Text(
                    text = "T${index + 1}",
                    color = if (sel) JxGoldLight else JxMutedText,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}