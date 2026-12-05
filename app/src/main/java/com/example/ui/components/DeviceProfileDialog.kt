package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.JxCardGlass
import com.example.ui.theme.JxDialogGlass
import com.example.ui.theme.JxGoldLight
import com.example.ui.theme.JxGoldPrimary
import com.example.ui.theme.JxIvoryText
import com.example.ui.theme.JxJadeBevel
import com.example.ui.theme.JxJadeBright
import com.example.ui.theme.JxJadeDeep
import com.example.ui.theme.JxJadePrimary
import com.example.ui.theme.JxMutedText
import com.example.ui.theme.JxSubText
import com.example.webview.DeviceOptimizationMode
import com.example.webview.DeviceProfiler

@Composable
fun DeviceProfileDialog(
    currentMode: DeviceOptimizationMode,
    detectedDefault: DeviceOptimizationMode,
    isMandatory: Boolean,
    onConfirm: (DeviceOptimizationMode) -> Unit,
    onDismiss: () -> Unit
) {
    var selected by remember(currentMode) { mutableStateOf(currentMode) }
    val activeSpec = DeviceProfiler.specFor(selected)

    AlertDialog(
        onDismissRequest = { if (!isMandatory) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = !isMandatory,
            dismissOnClickOutside = !isMandatory
        ),
        containerColor = JxDialogGlass,
        modifier = Modifier.testTag("device_profile_dialog"),
        title = {
            ApplyTranslucentDialogWindow(0.26f)
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "CHỌN DÒNG MÁY ĐANG SỬ DỤNG",
                    color = JxGoldLight,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "App sẽ nạp bộ tối ưu phần cứng riêng cho từng dòng máy (lõi Auto & tốc độ 1.0x vẫn giữ đồng nhất).",
                    color = JxSubText,
                    fontSize = 10.5.sp,
                    lineHeight = 14.5.sp
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DeviceOptimizationMode.entries.forEach { option ->
                    val isSelected = selected == option
                    val isRecommended = detectedDefault == option
                    val spec = DeviceProfiler.specFor(option)
                    val icon = when (option) {
                        DeviceOptimizationMode.MOBILE_TABLET -> "📱"
                        DeviceOptimizationMode.CLOUD_PHONE -> "☁️"
                        DeviceOptimizationMode.EMULATOR -> "🖥️"
                    }

                    Surface(
                        color = if (isSelected) Color(0xCC123328) else JxCardGlass,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) JxGoldLight else JxGoldPrimary.copy(alpha = 0.28f)
                        ),
                        shape = RoundedCornerShape(9.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(9.dp))
                            .clickable { selected = option }
                            .testTag("device_profile_option_${option.prefKey}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$icon ${option.title}",
                                    color = if (isSelected) JxGoldLight else JxIvoryText,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isRecommended) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(Color(0xFF065F46))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "✨ Gợi ý",
                                            color = JxJadeBright,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                } else if (isSelected) {
                                    Text(
                                        text = "✓ Đã chọn",
                                        color = JxJadeBright,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Text(
                                text = option.summary,
                                color = JxSubText,
                                fontSize = 10.5.sp,
                                lineHeight = 14.5.sp
                            )

                            Text(
                                text = "Mở tab: ${spec.tabStaggerMs / 1000.0}s | Dọn DOM: ${spec.gcTickMs / 1000}s | Hạ 30FPS từ >=${spec.autoFpsThresholdTabCount} tab",
                                color = if (isSelected) JxJadeBright else JxMutedText,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Đang chọn: ${activeSpec.mode.title} · Có thể đổi lại bất cứ lúc nào trong Bảng điều khiển (Sidebar).",
                    color = JxSubText,
                    fontSize = 9.5.sp,
                    lineHeight = 13.5.sp
                )
            }
        },
        confirmButton = {
            JxButton3D(
                onClick = { onConfirm(selected) },
                topColor = JxJadePrimary,
                bottomColor = JxJadeDeep,
                bevelColor = JxJadeBevel,
                borderHighlight = JxGoldLight,
                cornerRadius = 7.dp,
                depth = 3.dp,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                modifier = Modifier.testTag("device_profile_confirm_btn")
            ) {
                Text(
                    text = "Xác nhận & Áp dụng",
                    color = JxIvoryText,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = if (!isMandatory) {
            {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("device_profile_dismiss_btn")
                ) {
                    Text(
                        text = "Để sau",
                        color = JxMutedText,
                        fontSize = 11.sp
                    )
                }
            }
        } else {
            null
        }
    )
}
