/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.lightning.panes

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal object Glyphs {
    const val SOUND = "M4 9v6h4l5 4V5L8 9zM16 9a4 4 0 0 1 0 6M18.5 6.5a8 8 0 0 1 0 11"
    const val MUTE = "M4 9v6h4l5 4V5L8 9zM17 9l5 6M22 9l-5 6"
    const val VIBRATE = "M9 4h6v16H9zM5 8v8M2 10v4M19 8v8M22 10v4"
    const val BELL = "M6 16V11a6 6 0 0 1 12 0v5l2 2H4zM10 21h4"
    const val NOTE =
        "M9 18V5l11-2v12M9 18a3 2.5 0 1 1-3-2.5 3 2.5 0 0 1 3 2.5z" +
            "M20 15a3 2.5 0 1 1-3-2.5 3 2.5 0 0 1 3 2.5z"
    const val ALARM = "M12 5a8 8 0 1 0 0 16 8 8 0 0 0 0-16zM12 9v4l3 2M3 5l3-3M21 5l-3-3"
    const val GEAR =
        "M12 9a3 3 0 1 0 0 6 3 3 0 0 0 0-6zM12 2l1 3 3-1 1 3 3 1-1 3 2 1-2 2 1 3-3 1-1 3-3-1" +
            "-1 3-1-3-3 1-1-3-3-1 1-3-2-2 2-1-1-3 3-1 1-3 3 1z"
    const val SUN =
        "M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8zM12 2v2M12 20v2M2 12h2M20 12h2M5 5l1.5 1.5" +
            "M17.5 17.5L19 19M19 5l-1.5 1.5M6.5 17.5L5 19"
    const val SEARCH = "M11 4a7 7 0 1 0 0 14 7 7 0 0 0 0-14zM16 16l5 5"
    const val BACK = "M15 5l-7 7 7 7"
}

@Composable
internal fun Glyph(path: String, size: Dp, color: Color) {
    val shape = remember(path) { PathParser().parsePathString(path).toPath() }
    Canvas(Modifier.size(size)) {
        scale(this.size.width / 24f, Offset.Zero) {
            drawPath(
                shape,
                color,
                style = Stroke(1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}

@Composable
internal fun GlyphButton(path: String, label: String, color: Color, onClick: () -> Unit) {
    Box(
        Modifier.size(36.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Glyph(path, 24.dp, color)
    }
}

@Composable
internal fun Track(
    value: Float,
    label: String,
    track: Color,
    fill: Color,
    modifier: Modifier,
    change: (Float) -> Unit,
) {
    val current by rememberUpdatedState(change)
    Canvas(
        modifier
            .semantics {
                contentDescription = label
                progressBarRangeInfo = ProgressBarRangeInfo(value, 0f..1f)
                setProgress {
                    current(it.coerceIn(0f, 1f))
                    true
                }
            }
            .pointerInput(Unit) {
                detectTapGestures { current((it.x / size.width).coerceIn(0f, 1f)) }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { input, _ ->
                    input.consume()
                    current((input.position.x / size.width).coerceIn(0f, 1f))
                }
            }
    ) {
        val middle = size.height / 2
        val line = 4.dp.toPx()
        val round = CornerRadius(line / 2)
        drawRoundRect(track, Offset(0f, middle - line / 2), Size(size.width, line), round)
        drawRoundRect(fill, Offset(0f, middle - line / 2), Size(size.width * value, line), round)
        drawCircle(fill, 9.dp.toPx(), Offset(size.width * value, middle))
    }
}

@Composable
internal fun Toggle(on: Boolean, accent: Color, modifier: Modifier, width: Dp, height: Dp) {
    Canvas(modifier.size(width, height)) {
        val radius = size.height / 2
        drawRoundRect(if (on) accent else Color(0xFF77777D), cornerRadius = CornerRadius(radius))
        drawCircle(
            Color.White,
            radius - 2.dp.toPx(),
            Offset(if (on) size.width - radius else radius, radius),
        )
    }
}
