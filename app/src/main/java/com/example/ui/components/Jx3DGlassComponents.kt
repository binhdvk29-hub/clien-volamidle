package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import com.example.ui.theme.JxCardGlass
import com.example.ui.theme.JxGoldLight
import com.example.ui.theme.JxGoldPrimary
import com.example.ui.theme.JxJadeBevel
import com.example.ui.theme.JxJadeDeep
import com.example.ui.theme.JxJadePrimary

@Composable
fun ApplyTranslucentDialogWindow(dimAmount: Float = 0.28f) {
    val view = LocalView.current
    SideEffect {
        runCatching {
            (view.parent as? DialogWindowProvider)?.window?.setDimAmount(dimAmount)
        }
    }
}

fun Modifier.jxGlassReflection(alphaScale: Float = 1f): Modifier = this.drawWithContent {
    drawContent()
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.09f * alphaScale),
                Color.Transparent,
                JxGoldLight.copy(alpha = 0.05f * alphaScale)
            )
        )
    )
}

@Composable
fun JxGlassCard(
    modifier: Modifier = Modifier,
    containerColor: Color = JxCardGlass,
    borderColor: Color = JxGoldPrimary.copy(alpha = 0.48f),
    cornerRadius: Dp = 8.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier,
        shape = shape,
        color = containerColor,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    borderColor,
                    borderColor.copy(alpha = 0.28f),
                    Color.White.copy(alpha = 0.22f)
                )
            )
        ),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.jxGlassReflection(1f),
            content = content
        )
    }
}

@Composable
fun JxButton3D(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    topColor: Color = JxJadePrimary,
    bottomColor: Color = JxJadeDeep,
    bevelColor: Color = JxJadeBevel,
    borderHighlight: Color = JxGoldLight.copy(alpha = 0.68f),
    borderShadow: Color = Color.Black.copy(alpha = 0.72f),
    cornerRadius: Dp = 7.dp,
    depth: Dp = 3.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val activePress = isPressed && enabled
    val pressOffset = if (activePress) depth * 0.75f else 0.dp

    val effTop = if (enabled) topColor else Color(0xFF1E2924)
    val effBottom = if (enabled) bottomColor else Color(0xFF121815)
    val effBevel = if (enabled) bevelColor else Color(0xFF0A0E0C)
    val effHi = if (enabled) borderHighlight else Color(0xFF33413B)
    val effLo = if (enabled) borderShadow else Color(0xFF0A0E0C)

    Row(
        modifier = modifier
            .then(
                if (activePress) {
                    Modifier.graphicsLayer {
                        scaleX = 0.98f
                        scaleY = 0.98f
                    }
                } else {
                    Modifier
                }
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .drawBehind {
                val depthPx = depth.toPx().coerceAtMost(size.height * 0.35f)
                val pressPx = pressOffset.toPx().coerceAtMost(depthPx)
                val rPx = cornerRadius.toPx()
                val cr = CornerRadius(rPx, rPx)
                val faceH = (size.height - depthPx).coerceAtLeast(1f)

                // 1. De khoi noi 3D phia duoi
                if (depthPx > 0.5f) {
                    drawRoundRect(
                        color = effBevel,
                        topLeft = Offset(0f, depthPx),
                        size = Size(size.width, faceH),
                        cornerRadius = cr
                    )
                }

                // 2. Mat nut gradient
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(effTop, effBottom),
                        startY = pressPx,
                        endY = pressPx + faceH
                    ),
                    topLeft = Offset(0f, pressPx),
                    size = Size(size.width, faceH),
                    cornerRadius = cr
                )

                // 3. Dai phan quang guong nua tren
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (enabled) 0.24f else 0.05f),
                            Color.Transparent
                        ),
                        startY = pressPx,
                        endY = pressPx + faceH * 0.55f
                    ),
                    topLeft = Offset(0f, pressPx),
                    size = Size(size.width, faceH * 0.55f),
                    cornerRadius = cr
                )

                // 4. Vien vat 2 chieu sang-toi
                val strokePx = 1.dp.toPx()
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(effHi, effLo),
                        startY = pressPx,
                        endY = pressPx + faceH
                    ),
                    topLeft = Offset(strokePx / 2f, pressPx + strokePx / 2f),
                    size = Size(
                        (size.width - strokePx).coerceAtLeast(1f),
                        (faceH - strokePx).coerceAtLeast(1f)
                    ),
                    cornerRadius = cr,
                    style = Stroke(width = strokePx)
                )
            }
            .padding(top = 0.dp, bottom = depth)
            .offset(y = pressOffset)
            .padding(contentPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        content = content
    )
}