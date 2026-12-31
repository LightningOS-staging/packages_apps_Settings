/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.lightning.panes

import android.os.Bundle
import android.os.UserHandle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.android.settings.R
import kotlin.math.roundToInt
import lineageos.providers.LineageSettings

private val Blue = Color(0xFF3E91FF)
private val Accents =
    listOf(
        Color(0xFFFFFFFF),
        Color(0xFF3E91FF),
        Color(0xFF9B7BFF),
        Color(0xFF3FCF8E),
        Color(0xFFFFB35C),
    )
private val Widths = listOf(30, 12, 52, 44, 88)
private val Defaults =
    mapOf(
        "shape" to 0,
        "texture" to 0,
        "height" to 50,
        "corner" to 70,
        "color" to 0,
        "effect" to 0,
        "theme" to 0,
        "opacity" to 55,
        "position" to 55,
        "number" to 0,
        "button" to 0,
        "tools" to 7,
    )

class LightningVolumeCustomiseActivity : ComponentActivity() {

    private val values = mutableStateMapOf<String, Int>()
    private var side by mutableIntStateOf(1)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        Defaults.forEach { (name, value) ->
            values[name] =
                Settings.System.getInt(contentResolver, "lightning_volume_$name", value)
        }
        side =
            if (LineageSettings.Secure.getIntForUser(contentResolver,
                    LineageSettings.Secure.VOLUME_PANEL_ON_LEFT, 0, UserHandle.USER_CURRENT) != 0
            ) 0 else 1
        setContent { Screen() }
    }

    private fun value(name: String) = values[name] ?: 0

    private fun put(name: String, value: Int) {
        values[name] = value
        Settings.System.putInt(contentResolver, "lightning_volume_$name", value)
    }

    @Composable
    private fun Screen() {
        var tab by remember { mutableIntStateOf(0) }
        Column(
            Modifier.fillMaxSize().background(Color.Black).statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                Modifier.padding(start = 10.dp, top = 8.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlyphButton(Glyphs.BACK, stringResource(R.string.lightning_panes_back),
                    Color.White, ::finish)
                Text(stringResource(R.string.lightning_volume_custom_title), color = Color.White,
                    fontSize = 21.sp, fontWeight = FontWeight.Bold)
            }
            Preview()
            Column(
                Modifier.weight(1f).padding(top = 10.dp).verticalScroll(rememberScrollState())
            ) {
                when (tab) {
                    0 -> {
                        Choice(R.string.lightning_volume_custom_shape, "shape",
                            listOf(R.string.lightning_volume_custom_pill,
                                R.string.lightning_volume_custom_thin,
                                R.string.lightning_volume_custom_wide,
                                R.string.lightning_volume_custom_block,
                                R.string.lightning_volume_custom_knob))
                        Choice(R.string.lightning_volume_custom_texture, "texture",
                            listOf(R.string.lightning_volume_custom_solid,
                                R.string.lightning_volume_custom_glass,
                                R.string.lightning_volume_custom_mesh))
                        Slide(R.string.lightning_volume_custom_height, "height")
                        Slide(R.string.lightning_volume_custom_corner, "corner")
                    }
                    1 -> {
                        Swatches()
                        Choice(R.string.lightning_volume_custom_effect, "effect",
                            listOf(R.string.lightning_volume_custom_plain,
                                R.string.lightning_volume_custom_gradient,
                                R.string.lightning_volume_custom_moving))
                        Choice(R.string.lightning_volume_custom_background, "theme",
                            listOf(R.string.lightning_volume_custom_dark,
                                R.string.lightning_volume_custom_light,
                                R.string.lightning_volume_custom_tinted))
                        Slide(R.string.lightning_volume_custom_opacity, "opacity")
                    }
                    else -> {
                        Sides()
                        Slide(R.string.lightning_volume_custom_position, "position")
                        Section(R.string.lightning_volume_custom_show) {
                            Switch(R.string.lightning_volume_custom_number, value("number") != 0) {
                                put("number", 1 - value("number"))
                            }
                            Switch(R.string.lightning_volume_custom_floating,
                                value("button") != 0) {
                                put("button", 1 - value("button"))
                            }
                        }
                        Section(R.string.lightning_volume_custom_tools) {
                            listOf(R.string.lightning_volume_custom_output,
                                R.string.lightning_volume_custom_captions,
                                R.string.lightning_volume_custom_equaliser
                            ).forEachIndexed { index, label ->
                                Switch(label, value("tools") and (1 shl index) != 0) {
                                    put("tools", value("tools") xor (1 shl index))
                                }
                            }
                        }
                    }
                }
            }
            Row(
                Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(R.string.lightning_volume_custom_tab_shape,
                    R.string.lightning_volume_custom_tab_color,
                    R.string.lightning_volume_custom_tab_layout
                ).forEachIndexed { index, label ->
                    Chip(label, tab == index, Modifier.weight(1f)) { tab = index }
                }
            }
        }
    }

    @Composable
    private fun Section(title: Int, content: @Composable () -> Unit) {
        Column(
            Modifier.padding(start = 10.dp, end = 10.dp, bottom = 8.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFF17171A))
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Text(stringResource(title), Modifier.padding(bottom = 8.dp), color = Color.White,
                fontSize = 13.sp)
            content()
        }
    }

    @Composable
    private fun Chip(label: Int, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
        Box(
            modifier.height(34.dp).clip(RoundedCornerShape(17.dp))
                .background(if (on) Blue else Color(0xFF2A2A2F))
                .clickable(role = Role.Button, onClick = onClick)
                .semantics { selected = on },
            contentAlignment = Alignment.Center,
        ) {
            Text(stringResource(label), color = Color.White, fontSize = 12.sp, maxLines = 1)
        }
    }

    @Composable
    private fun Choice(title: Int, name: String, labels: List<Int>) {
        Section(title) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                labels.forEachIndexed { index, label ->
                    Chip(label, value(name) == index, Modifier.weight(1f)) { put(name, index) }
                }
            }
        }
    }

    @Composable
    private fun Sides() {
        Section(R.string.lightning_volume_custom_side) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(R.string.lightning_volume_custom_left,
                    R.string.lightning_volume_custom_right).forEachIndexed { index, label ->
                    Chip(label, side == index, Modifier.weight(1f)) {
                        side = index
                        LineageSettings.Secure.putIntForUser(contentResolver,
                            LineageSettings.Secure.VOLUME_PANEL_ON_LEFT,
                            if (index == 0) 1 else 0, UserHandle.USER_CURRENT)
                    }
                }
            }
        }
    }

    @Composable
    private fun Slide(title: Int, name: String) {
        Section(title) {
            Track(value(name) / 100f, stringResource(title), Color(0xFF333333), Blue,
                Modifier.fillMaxWidth().height(22.dp)) {
                put(name, (it * 100).roundToInt().coerceAtLeast(if (name == "opacity") 15 else 0))
            }
        }
    }

    @Composable
    private fun Switch(title: Int, on: Boolean, toggle: () -> Unit) {
        Row(
            Modifier.fillMaxWidth().height(34.dp)
                .clickable(role = Role.Switch, onClick = toggle)
                .semantics { toggleableState = ToggleableState(on) },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(title), Modifier.weight(1f), color = Color.White, fontSize = 13.sp)
            Toggle(on, Blue, Modifier, 40.dp, 22.dp)
        }
    }

    @Composable
    private fun Swatches() {
        Section(R.string.lightning_volume_custom_color) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Accents.forEachIndexed { index, color ->
                    Box(
                        Modifier.size(34.dp).clip(CircleShape).background(color)
                            .border(3.dp,
                                if (value("color") == index) Blue else Color.Transparent,
                                CircleShape)
                            .clickable(role = Role.RadioButton) { put("color", index) }
                            .semantics { selected = value("color") == index }
                    )
                }
            }
        }
    }

    @Composable
    private fun Preview() {
        val shape = value("shape")
        val corner = value("corner") / 100f
        val width = Widths[shape]
        val length =
            if (shape == 4) width else ((130 + value("height") * 1.2f) * .6f).roundToInt()
        var volume by remember { mutableFloatStateOf(.55f) }
        BoxWithConstraints(
            Modifier.padding(horizontal = 10.dp).fillMaxWidth().height(184.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF355C9A), Color(0xFF7A3B63))))
        ) {
            val x = if (side == 1) maxWidth - (14 + width).dp else 14.dp
            val pane = if (shape == 3) 16 else (corner * (width + 12) / 2).roundToInt()
            Box(
                Modifier.offset(x - 6.dp, ((184 - length) / 2 - 6).dp)
                    .size((width + 12).dp, (length + 12).dp)
                    .clip(RoundedCornerShape(pane.dp))
                    .background(Color(30, 30, 48).copy(alpha = value("opacity") / 100f))
            )
            Slider(Modifier.offset(x, ((184 - length) / 2).dp), width, length, volume) {
                volume = it
            }
        }
    }

    @Composable
    private fun Slider(
        modifier: Modifier,
        width: Int,
        length: Int,
        level: Float,
        change: (Float) -> Unit,
    ) {
        val shape = value("shape")
        val color = Accents[value("color").coerceIn(0, 4)]
        val effect = value("effect")
        val transition = rememberInfiniteTransition(label = "Flow")
        val shift by
            transition.animateFloat(0f, 1f,
                infiniteRepeatable(tween(2000, easing = LinearEasing)), label = "Flow")
        val input =
            modifier
                .pointerInput(Unit) {
                    detectVerticalDragGestures { drag, _ ->
                        drag.consume()
                        change((1f - drag.position.y / size.height).coerceIn(0f, 1f))
                    }
                }
        if (shape == 4) {
            Box(input.size(width.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    drawArc(Color.White.copy(alpha = .2f), 135f, 270f, true)
                    drawArc(color, 135f, 270f * level, true)
                }
                Inner(width, level)
            }
            return
        }
        val radius =
            if (shape == 3) minOf(10, width / 4)
            else (value("corner") / 100f * width / 2).roundToInt()
        Box(
            input.size(width.dp, length.dp).clip(RoundedCornerShape(radius.dp))
                .background(Color.White.copy(alpha = .18f))
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val filled = size.height * level
                val top = Offset(0f, size.height - filled)
                val area = Size(size.width, filled)
                if (filled > 0f) {
                    if (effect == 0) {
                        drawRect(color, top, area)
                    } else {
                        val span = if (effect == 2) filled * 3 else filled
                        val start = size.height + span * if (effect == 2) shift else 0f
                        drawRect(
                            Brush.verticalGradient(
                                listOf(color, Color(0xFFFFD36B), Color(0xFFFF6FA8), color),
                                start - span, start, TileMode.Repeated),
                            top, area)
                    }
                }
                texture(value("texture"), radius.dp.toPx())
            }
            if (width >= 24) {
                Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp)) {
                    Glyph(Glyphs.NOTE, minOf(20, width - 8).dp,
                        if (level > .12f) Color(0xFF1B1F33) else Color.White)
                }
                if (value("number") != 0) {
                    Text("${(level * 15).roundToInt()}",
                        Modifier.align(Alignment.TopCenter).padding(top = 6.dp),
                        color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    @Composable
    private fun BoxScope.Inner(width: Int, level: Float) {
        Box(
            Modifier.align(Alignment.Center).size((width - 18).dp).clip(CircleShape)
                .background(Color(0xFF1B1F33)),
            contentAlignment = Alignment.Center,
        ) {
            if (value("number") != 0) {
                Text("${(level * 15).roundToInt()}", color = Color.White, fontSize = 15.sp)
            } else {
                Glyph(Glyphs.NOTE, 24.dp, Color.White)
            }
        }
    }

    private fun DrawScope.texture(texture: Int, radius: Float) {
        if (texture == 1) {
            drawRoundRect(Color.White.copy(alpha = .55f), cornerRadius = CornerRadius(radius),
                style = Stroke(2.dp.toPx()))
            drawRect(Brush.horizontalGradient(
                listOf(Color.White.copy(alpha = .35f), Color.Transparent), 0f, 10.dp.toPx()))
        } else if (texture == 2) {
            val step = 7.dp.toPx()
            var y = step / 2
            while (y < size.height) {
                var x = step / 2
                while (x < size.width) {
                    drawCircle(Color.White.copy(alpha = .55f), 1.3.dp.toPx(), Offset(x, y))
                    x += step
                }
                y += step
            }
        }
    }
}
