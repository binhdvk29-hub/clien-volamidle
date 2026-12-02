package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.PreferencesManager
import com.example.model.AccountConfig
import com.example.ui.theme.JxCrimsonBevel
import com.example.ui.theme.JxCrimsonBright
import com.example.ui.theme.JxCrimsonDeep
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
import com.example.ui.theme.JxSubText

@Composable
fun AccountDialog(
    accountConfig: AccountConfig,
    onSave: (AccountConfig) -> Unit,
    onDelete: (AccountConfig) -> Unit,
    onDismiss: () -> Unit
) {
    var username by remember { mutableStateOf(accountConfig.username) }
    var password by remember { mutableStateOf(accountConfig.password) }
    var autoLoginEnabled by remember { mutableStateOf(accountConfig.autoLoginEnabled) }
    var customUrl by remember { mutableStateOf(accountConfig.customUrl) }
    var customUrlError by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = JxDialogGlass,
            title = {
                ApplyTranslucentDialogWindow(0.28f)
                Text(
                    text = "Xóa tài khoản tab ${accountConfig.tabIndex + 1}?",
                    color = JxCrimsonBright,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Toàn bộ thông tin đăng nhập đã lưu sẽ bị xoá; phiên đăng nhập " +
                        "trong game cũng bị đăng xuất.",
                    color = JxSubText,
                    fontSize = 11.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        onDelete(accountConfig)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = JxCrimsonBright),
                    modifier = Modifier.testTag("account_delete_confirm")
                ) {
                    Text("Xóa tài khoản", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { confirmDelete = false },
                    modifier = Modifier.testTag("account_delete_cancel")
                ) {
                    Text("Hủy", color = JxIvoryText, fontSize = 11.sp)
                }
            }
        )
        return
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        ApplyTranslucentDialogWindow(0.28f)
        Surface(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth(0.92f)
                .testTag("account_config_dialog"),
            shape = RoundedCornerShape(12.dp),
            color = JxDialogGlass,
            border = BorderStroke(
                1.dp,
                Brush.linearGradient(listOf(JxGoldLight, JxGoldPrimary.copy(alpha = 0.35f), JxGoldLight))
            ),
            shadowElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .jxGlassReflection(1.1f)
                    .padding(16.dp)
            ) {
                Text(
                    text = "🔑 CẤU HÌNH TÀI KHOẢN TAB ${accountConfig.tabIndex + 1}",
                    color = JxGoldLight,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                Spacer(modifier = Modifier.height(12.dp))

                val fieldColors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = JxGoldLight,
                    unfocusedBorderColor = JxGoldPrimary.copy(alpha = 0.45f),
                    focusedTextColor = JxIvoryText,
                    unfocusedTextColor = JxIvoryText,
                    focusedLabelColor = JxGoldLight,
                    unfocusedLabelColor = JxMutedText,
                    focusedContainerColor = Color(0x99080E0B),
                    unfocusedContainerColor = Color(0x80080E0B)
                )

                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("Tài khoản (Username)", fontSize = 11.sp) },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("account_username_input")
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Mật khẩu (Password)", fontSize = 11.sp) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("account_password_input")
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = customUrl,
                    onValueChange = {
                        customUrl = it
                        customUrlError = false
                    },
                    label = { Text("URL Tùy chỉnh (để trống dùng mặc định)", fontSize = 11.sp) },
                    singleLine = true,
                    placeholder = { Text("https://volamidle.pages.dev", color = JxMutedText, fontSize = 11.sp) },
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                if (customUrlError) {
                    Text(
                        text = "Chỉ chấp nhận HTTPS trên volamidle.pages.dev",
                        color = JxCrimsonBright,
                        fontSize = 10.sp
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(
                        checked = autoLoginEnabled,
                        onCheckedChange = { autoLoginEnabled = it },
                        colors = CheckboxDefaults.colors(
                            checkedColor = JxJadeBright,
                            uncheckedColor = JxMutedText
                        )
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Cho phép tự động đăng nhập khi bấm [Đăng nhập tất cả]",
                        color = JxSubText,
                        fontSize = 11.sp
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    JxButton3D(
                        onClick = {
                            if (accountConfig.username.isBlank() &&
                                accountConfig.password.isBlank() &&
                                accountConfig.customUrl.isBlank()
                            ) {
                                onDismiss()
                            } else {
                                confirmDelete = true
                            }
                        },
                        topColor = JxCrimsonPrimary,
                        bottomColor = JxCrimsonDeep,
                        bevelColor = JxCrimsonBevel,
                        borderHighlight = JxCrimsonBright,
                        cornerRadius = 7.dp,
                        depth = 2.5.dp,
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .height(36.dp)
                            .testTag("account_delete_button")
                    ) {
                        Text("Xóa tài khoản", color = JxIvoryText, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                    }

                    Row {
                        JxButton3D(
                            onClick = onDismiss,
                            topColor = Color(0xFF23322C),
                            bottomColor = Color(0xFF121B17),
                            bevelColor = Color(0xFF060A08),
                            borderHighlight = JxGoldPrimary.copy(alpha = 0.5f),
                            cornerRadius = 7.dp,
                            depth = 2.5.dp,
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier.height(36.dp)
                        ) {
                            Text("Hủy", color = JxSubText, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        JxButton3D(
                            onClick = {
                                val cleanUrl = customUrl.trim()
                                if (cleanUrl.isNotEmpty() && !PreferencesManager.isTrustedGameUrl(cleanUrl)) {
                                    customUrlError = true
                                } else {
                                    onSave(
                                        accountConfig.copy(
                                            username = username.trim(),
                                            password = password.trim(),
                                            autoLoginEnabled = autoLoginEnabled,
                                            customUrl = cleanUrl
                                        )
                                    )
                                }
                            },
                            topColor = JxJadePrimary,
                            bottomColor = JxJadeDeep,
                            bevelColor = JxJadeBevel,
                            borderHighlight = JxGoldLight,
                            cornerRadius = 7.dp,
                            depth = 2.5.dp,
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("save_account_button")
                        ) {
                            Text("Lưu cấu hình", color = JxGoldLight, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }
}