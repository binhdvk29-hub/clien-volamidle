package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.JxAmberBevel
import com.example.ui.theme.JxAmberDeep
import com.example.ui.theme.JxAmberPrimary
import com.example.ui.theme.JxDialogGlass
import com.example.ui.theme.JxGoldLight
import com.example.ui.theme.JxGoldPrimary
import com.example.ui.theme.JxIvoryText
import com.example.ui.theme.JxJadeBright
import com.example.ui.theme.JxJadeDeep
import com.example.ui.theme.JxSubText

@Composable
fun SleepWakeSetupDialog(
    hasDndPolicyAccess: Boolean,
    isAlreadyInSleepMode: Boolean,
    onOpenDndSettings: () -> Unit,
    onOpenDisplaySettings: () -> Unit,
    onConfirmSleepMode: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = JxDialogGlass,
        title = {
            ApplyTranslucentDialogWindow(0.28f)
            Text(
                text = stringResource(R.string.sleep_wake_dialog_title),
                color = JxGoldLight,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    color = if (hasDndPolicyAccess) JxJadeDeep.copy(alpha = 0.8f) else JxAmberDeep.copy(alpha = 0.8f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(
                            if (hasDndPolicyAccess) {
                                R.string.sleep_wake_status_dnd_granted
                            } else {
                                R.string.sleep_wake_status_dnd_missing
                            }
                        ),
                        color = if (hasDndPolicyAccess) JxJadeBright else JxGoldLight,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp,
                        modifier = Modifier
                            .padding(10.dp)
                            .testTag("sleep_wake_dnd_status_text")
                    )
                }

                Text(
                    text = stringResource(R.string.sleep_wake_lift_note),
                    color = JxSubText,
                    fontSize = 11.sp,
                    lineHeight = 15.5.sp
                )

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    JxButton3D(
                        onClick = onOpenDndSettings,
                        topColor = if (hasDndPolicyAccess) Color(0xFF21312B) else JxAmberPrimary,
                        bottomColor = if (hasDndPolicyAccess) Color(0xFF111A16) else JxAmberDeep,
                        bevelColor = if (hasDndPolicyAccess) Color(0xFF060A08) else JxAmberBevel,
                        borderHighlight = JxGoldLight.copy(alpha = 0.7f),
                        cornerRadius = 7.dp,
                        depth = 2.5.dp,
                        contentPadding = PaddingValues(horizontal = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 38.dp)
                            .testTag("sleep_wake_dnd_settings_btn")
                    ) {
                        Text(
                            text = stringResource(
                                if (hasDndPolicyAccess) {
                                    R.string.sleep_wake_btn_dnd_settings
                                } else {
                                    R.string.sleep_wake_btn_grant_dnd
                                }
                            ),
                            color = JxIvoryText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    JxButton3D(
                        onClick = onOpenDisplaySettings,
                        topColor = Color(0xFF21312B),
                        bottomColor = Color(0xFF111A16),
                        bevelColor = Color(0xFF060A08),
                        borderHighlight = JxGoldPrimary.copy(alpha = 0.55f),
                        cornerRadius = 7.dp,
                        depth = 2.5.dp,
                        contentPadding = PaddingValues(horizontal = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 38.dp)
                            .testTag("sleep_wake_display_settings_btn")
                    ) {
                        Text(
                            text = stringResource(R.string.sleep_wake_btn_display_settings),
                            color = JxGoldLight,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (!isAlreadyInSleepMode) {
                JxButton3D(
                    onClick = onConfirmSleepMode,
                    topColor = Color(0xFF4338CA),
                    bottomColor = Color(0xFF28217A),
                    bevelColor = Color(0xFF141047),
                    borderHighlight = JxGoldLight,
                    cornerRadius = 7.dp,
                    depth = 2.5.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier
                        .height(36.dp)
                        .testTag("sleep_wake_enter_sleep_btn")
                ) {
                    Text(
                        text = stringResource(R.string.sleep_wake_btn_enter_sleep),
                        color = JxIvoryText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("sleep_wake_close_btn")
                ) {
                    Text(
                        text = stringResource(R.string.sleep_wake_btn_close),
                        color = JxGoldLight,
                        fontSize = 11.5.sp
                    )
                }
            }
        },
        dismissButton = {
            if (!isAlreadyInSleepMode) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("sleep_wake_close_btn")
                ) {
                    Text(
                        text = stringResource(R.string.sleep_wake_btn_close),
                        color = JxSubText,
                        fontSize = 11.5.sp
                    )
                }
            }
        }
    )
}