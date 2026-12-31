/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.lightning.panes

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.UiModeManager
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.hardware.display.ColorDisplayManager
import android.hardware.display.DisplayManager
import android.media.AudioManager
import android.media.RingtoneManager
import android.media.audiofx.AudioEffect
import android.net.ConnectivityManager
import android.net.Uri
import android.net.wifi.WifiManager
import android.nfc.NfcAdapter
import android.os.Bundle
import android.os.Vibrator
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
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
import com.android.settingslib.display.BrightnessUtils
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import lineageos.hardware.LineageHardwareManager

private class Colors(
    val bg: Color,
    val card: Color,
    val fg: Color,
    val sub: Color,
    val line: Color,
    val accent: Color,
)

private val Night =
    Colors(Color(0xFF000000), Color(0xFF17171A), Color(0xFFF7F7F7), Color(0xFF9A9AA0),
        Color(0xFF2B2B30), Color(0xFF3E91FF))
private val Day =
    Colors(Color(0xFFF1F1F3), Color(0xFFFFFFFF), Color(0xFF111111), Color(0xFF6E6E73),
        Color(0xFFE6E6EA), Color(0xFF0072DE))

private typealias Entry = @Composable () -> Unit

class LightningPanesActivity : ComponentActivity() {

    private var tick by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val start = intent.getStringExtra(EXTRA_PAGE) ?: "conn"
        setContent {
            var page by rememberSaveable { mutableStateOf(start) }
            LaunchedEffect(Unit) {
                while (true) {
                    delay(700)
                    tick++
                }
            }
            val colors = if (isSystemInDarkTheme()) Night else Day
            val back = { if (page == "vols") page = "sound" else finish() }
            BackHandler(onBack = back)
            val enter = remember { Animatable(0f) }
            LaunchedEffect(page) {
                enter.snapTo(0f)
                enter.animateTo(1f, tween(450, easing = CubicBezierEasing(.22f, .5f, 0f, 1f)))
            }
            val title =
                when (page) {
                    "sound" -> R.string.lightning_panes_sound
                    "vols" -> R.string.lightning_panes_volumes
                    "disp" -> R.string.lightning_panes_display
                    else -> R.string.lightning_panes_connections
                }
            Box(Modifier.fillMaxSize().background(colors.bg)) {
                Column(
                    Modifier.fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .graphicsLayer {
                            translationX = (1 - enter.value) * 60.dp.toPx()
                            alpha = enter.value
                        }
                        .verticalScroll(rememberScrollState())
                ) {
                    Row(
                        Modifier.padding(start = 14.dp, top = 40.dp, end = 14.dp, bottom = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        GlyphButton(Glyphs.BACK, stringResource(R.string.lightning_panes_back),
                            colors.fg, back)
                        Text(
                            stringResource(title),
                            Modifier.weight(1f),
                            color = colors.fg,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        GlyphButton(Glyphs.SEARCH,
                            stringResource(R.string.lightning_panes_search), colors.fg) {
                            open(Intent(Settings.ACTION_APP_SEARCH_SETTINGS)
                                .setPackage(getString(
                                    R.string.config_settingsintelligence_package_name)))
                        }
                    }
                    if (tick >= 0) {
                        when (page) {
                            "sound" -> Sound(colors) { page = "vols" }
                            "vols" -> Volumes(colors)
                            "disp" -> Display(colors)
                            else -> Connections(colors)
                        }
                    }
                    Spacer(Modifier.height(30.dp))
                }
            }
        }
    }

    private fun open(intent: Intent) {
        runCatching { startActivity(intent) }
    }

    private fun open(action: String) = open(Intent(action))

    @Composable
    private fun Card(colors: Colors, content: List<Entry>) {
        if (content.isEmpty()) return
        Column(
            Modifier.padding(start = 10.dp, end = 10.dp, bottom = 10.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(colors.card)
        ) {
            content.forEachIndexed { index, item ->
                if (index > 0) {
                    Box(Modifier.padding(horizontal = 18.dp).fillMaxWidth().height(1.dp)
                        .background(colors.line))
                }
                item()
            }
        }
    }

    @Composable
    private fun Item(
        colors: Colors,
        title: Int,
        summary: String? = null,
        accent: Boolean = false,
        checked: Boolean? = null,
        toggle: (() -> Unit)? = null,
        onClick: (() -> Unit)? = null,
    ) {
        Row(
            Modifier.fillMaxWidth()
                .heightIn(min = 52.dp)
                .clickable(onClick = onClick ?: toggle ?: {})
                .padding(start = 18.dp, end = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f).padding(vertical = 12.dp)) {
                Text(stringResource(title), color = colors.fg, fontSize = 16.sp)
                if (summary != null) {
                    Text(
                        summary,
                        Modifier.padding(top = 1.dp),
                        color = if (accent) colors.accent else colors.sub,
                        fontSize = 13.sp,
                    )
                }
            }
            if (checked != null && toggle != null) {
                Box(
                    Modifier.padding(start = 12.dp)
                        .clickable(role = Role.Switch, onClick = toggle)
                        .semantics { toggleableState = ToggleableState(checked) }
                        .padding(vertical = 8.dp)
                ) {
                    Toggle(checked, colors.accent, Modifier, 44.dp, 24.dp)
                }
            }
        }
    }

    @Composable
    private fun Seek(colors: Colors, title: Int, icon: String, value: Float,
        change: (Float) -> Unit) {
        val label = stringResource(title)
        Column(Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) {
            Text(label, color = colors.fg, fontSize = 15.sp)
            Row(
                Modifier.padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Glyph(icon, 20.dp, colors.sub)
                Track(value, label, colors.line, colors.accent,
                    Modifier.weight(1f).height(30.dp), change)
            }
        }
    }

    @Composable
    private fun Connections(colors: Colors) {
        val wifi = getSystemService(WifiManager::class.java)!!
        val bluetooth = getSystemService(BluetoothManager::class.java)?.adapter
        val nfc = remember { NfcAdapter.getDefaultAdapter(this) }
        val off = stringResource(R.string.lightning_panes_off)
        val on = stringResource(R.string.lightning_panes_on)
        val wifiOn = tick >= 0 && wifi.isWifiEnabled
        val ssid = wifi.connectionInfo?.ssid?.trim('"')?.takeUnless { it.startsWith("<") }
        val bluetoothOn = bluetooth?.isEnabled == true
        val connected = if (bluetoothOn) bluetooth!!.bondedDevices.orEmpty().count { it.isConnected } else 0
        val airplane =
            Settings.Global.getInt(contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) != 0
        val radios = mutableListOf<Entry>()
        radios.add {
            Item(colors, R.string.lightning_panes_wifi,
                if (wifiOn) ssid ?: on else off, true, wifiOn,
                { wifi.setWifiEnabled(!wifiOn) }) { open(Settings.ACTION_WIFI_SETTINGS) }
        }
        if (bluetooth != null) {
            radios.add {
                Item(colors, R.string.lightning_panes_bluetooth,
                    if (!bluetoothOn) off
                    else pluralStringResource(R.plurals.lightning_panes_devices_connected,
                        connected, connected),
                    false, bluetoothOn,
                    { if (bluetoothOn) bluetooth.disable() else bluetooth.enable() }) {
                    open(Settings.ACTION_BLUETOOTH_SETTINGS)
                }
            }
        }
        if (nfc != null) {
            val nfcOn = nfc.isEnabled
            radios.add {
                Item(colors, R.string.lightning_panes_nfc, checked = nfcOn,
                    toggle = { if (nfcOn) nfc.disable() else nfc.enable() }) {
                    open(Settings.ACTION_NFC_SETTINGS)
                }
            }
        }
        Card(colors, radios)
        Card(colors, listOf<Entry> {
            Item(colors, R.string.lightning_panes_airplane, checked = airplane, toggle = {
                getSystemService(ConnectivityManager::class.java)!!.setAirplaneMode(!airplane)
            })
        })
        Card(colors, listOf<Entry>(
            { Item(colors, R.string.lightning_panes_sim) {
                open(Settings.ACTION_MANAGE_ALL_SIM_PROFILES_SETTINGS) } },
            { Item(colors, R.string.lightning_panes_mobile) {
                open(Settings.ACTION_NETWORK_OPERATOR_SETTINGS) } },
            { Item(colors, R.string.lightning_panes_data) {
                open(Settings.ACTION_DATA_USAGE_SETTINGS) } },
            { Item(colors, R.string.lightning_panes_hotspot) {
                open("android.settings.TETHER_SETTINGS") } },
        ))
        Card(colors, listOf<Entry> {
            Item(colors, R.string.lightning_panes_more_conn) {
                open(Settings.ACTION_WIRELESS_SETTINGS) }
        })
    }

    @Composable
    private fun Sound(colors: Colors, volumes: () -> Unit) {
        val audio = getSystemService(AudioManager::class.java)!!
        val notifications = getSystemService(NotificationManager::class.java)!!
        val mode = if (tick >= 0) audio.ringerModeInternal else 0
        val muted = TemporaryMute.until(this) > System.currentTimeMillis()
        val vibrates =
            Settings.System.getInt(contentResolver, Settings.System.VIBRATE_WHEN_RINGING, 0) != 0
        val dnd =
            notifications.currentInterruptionFilter !=
                NotificationManager.INTERRUPTION_FILTER_ALL
        Card(colors, listOf<Entry>(
            {
                Column(Modifier.padding(horizontal = 18.dp, vertical = 12.dp)) {
                    Text(stringResource(R.string.lightning_panes_mode),
                        Modifier.padding(bottom = 10.dp), color = colors.fg, fontSize = 15.sp)
                    Row(Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround) {
                        listOf(
                            Triple(AudioManager.RINGER_MODE_NORMAL, Glyphs.SOUND,
                                R.string.lightning_panes_mode_sound),
                            Triple(AudioManager.RINGER_MODE_VIBRATE, Glyphs.VIBRATE,
                                R.string.lightning_panes_mode_vibrate),
                            Triple(AudioManager.RINGER_MODE_SILENT, Glyphs.MUTE,
                                R.string.lightning_panes_mode_mute),
                        ).forEach { (value, icon, label) ->
                            Column(
                                Modifier.clickable(role = Role.RadioButton) {
                                        audio.ringerModeInternal = value
                                    }
                                    .semantics { selected = mode == value },
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box(
                                    Modifier.padding(bottom = 4.dp).size(52.dp).clip(CircleShape)
                                        .background(
                                            if (mode == value) colors.accent else colors.line),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Glyph(icon, 22.dp,
                                        if (mode == value) Color.White else colors.fg)
                                }
                                Text(stringResource(label), color = colors.fg, fontSize = 12.sp)
                            }
                        }
                    }
                }
            },
            { Item(colors, R.string.lightning_panes_temp,
                stringResource(R.string.lightning_panes_temp_sum), checked = muted,
                toggle = { TemporaryMute.set(this, !muted) }) },
            { Item(colors, R.string.lightning_panes_vibrate_ring, checked = vibrates, toggle = {
                Settings.System.putInt(contentResolver,
                    Settings.System.VIBRATE_WHEN_RINGING, if (vibrates) 0 else 1)
                Settings.System.putInt(contentResolver,
                    Settings.System.RING_VIBRATION_INTENSITY,
                    if (vibrates) Vibrator.VIBRATION_INTENSITY_OFF
                    else Vibrator.VIBRATION_INTENSITY_MEDIUM)
            }) },
        ))
        Card(colors, listOf<Entry>(
            { Item(colors, R.string.lightning_panes_dnd, checked = dnd, toggle = {
                notifications.setInterruptionFilter(
                    if (dnd) NotificationManager.INTERRUPTION_FILTER_ALL
                    else NotificationManager.INTERRUPTION_FILTER_PRIORITY)
            }) { open(Settings.ACTION_ZEN_MODE_SETTINGS) } },
            { Tone(colors, R.string.lightning_panes_ringtone, RingtoneManager.TYPE_RINGTONE) },
            { Tone(colors, R.string.lightning_panes_notification_sound,
                RingtoneManager.TYPE_NOTIFICATION) },
            { Tone(colors, R.string.lightning_panes_alarm_sound, RingtoneManager.TYPE_ALARM) },
            { Item(colors, R.string.lightning_panes_volumes, onClick = volumes) },
        ))
        val vibration = {
            open(Intent(Settings.ACTION_SOUND_SETTINGS)
                .setClassName(packageName, "com.android.settings.SubSettings")
                .putExtra(":settings:show_fragment",
                    "com.android.settings.accessibility.VibrationSettings"))
        }
        Card(colors, listOf<Entry>(
            { Item(colors, R.string.lightning_panes_call_vibration, onClick = vibration) },
            { Item(colors, R.string.lightning_panes_notification_vibration, onClick = vibration) },
            { Item(colors, R.string.lightning_panes_vibration_intensity, onClick = vibration) },
        ))
        Card(colors, listOf<Entry>(
            {
                Text(stringResource(R.string.lightning_panes_advanced),
                    Modifier.padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 2.dp),
                    color = colors.sub, fontSize = 13.sp)
            },
            { Item(colors, R.string.lightning_panes_quality) {
                open(AudioEffect.ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL) } },
            { Item(colors, R.string.lightning_panes_more_sound) {
                open(Settings.ACTION_SOUND_SETTINGS) } },
        ))
    }

    @Composable
    private fun Tone(colors: Colors, title: Int, type: Int) {
        var version by remember { mutableIntStateOf(0) }
        val name =
            remember(version) {
                val uri = RingtoneManager.getActualDefaultRingtoneUri(this, type)
                uri?.let { RingtoneManager.getRingtone(this, it)?.getTitle(this) }
            }
        val picker =
            rememberLauncherForActivityResult(
                ActivityResultContracts.StartActivityForResult()
            ) { result ->
                if (result.resultCode == RESULT_OK) {
                    RingtoneManager.setActualDefaultRingtoneUri(
                        this,
                        type,
                        result.data?.getParcelableExtra(
                            RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java),
                    )
                    version++
                }
            }
        Item(colors, title, name ?: stringResource(R.string.lightning_panes_off), true) {
            picker.launch(
                Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
                    .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, type)
                    .putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI,
                        RingtoneManager.getActualDefaultRingtoneUri(this, type))
            )
        }
    }

    @Composable
    private fun Volumes(colors: Colors) {
        val audio = getSystemService(AudioManager::class.java)!!
        @Composable
        fun stream(title: Int, icon: String, type: Int) {
            val min = audio.getStreamMinVolume(type)
            val span = (audio.getStreamMaxVolume(type) - min).coerceAtLeast(1)
            var value by remember(tick) {
                mutableStateOf((audio.getStreamVolume(type) - min) / span.toFloat())
            }
            Seek(colors, title, icon, value) {
                value = it
                runCatching {
                    audio.setStreamVolume(type, min + (it * span).roundToInt(), 0)
                }
            }
        }
        Card(colors, listOf<Entry>(
            { stream(R.string.lightning_panes_ringtone, Glyphs.BELL, AudioManager.STREAM_RING) },
            { stream(R.string.lightning_panes_media, Glyphs.NOTE, AudioManager.STREAM_MUSIC) },
            { stream(R.string.lightning_panes_notifications_stream, Glyphs.BELL,
                AudioManager.STREAM_NOTIFICATION) },
            { stream(R.string.lightning_panes_system, Glyphs.GEAR, AudioManager.STREAM_SYSTEM) },
        ))
        Card(colors, listOf<Entry> {
            stream(R.string.lightning_panes_alarm, Glyphs.ALARM, AudioManager.STREAM_ALARM)
        })
        val keys =
            Settings.System.getInt(contentResolver, "lightning_volume_keys_media", 1) != 0
        Card(colors, listOf<Entry> {
            Item(colors, R.string.lightning_panes_keys,
                stringResource(R.string.lightning_panes_keys_sum), checked = keys, toggle = {
                    Settings.System.putInt(contentResolver, "lightning_volume_keys_media",
                        if (keys) 0 else 1)
                })
        })
    }

    @Composable
    private fun Display(colors: Colors) {
        val refresh = tick
        val night =
            resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
                Configuration.UI_MODE_NIGHT_YES
        Card(colors, listOf<Entry> {
            Row(Modifier.fillMaxWidth().padding(14.dp),
                horizontalArrangement = Arrangement.SpaceAround) {
                listOf(false to R.string.lightning_panes_light,
                    true to R.string.lightning_panes_dark).forEach { (dark, label) ->
                    Column(
                        Modifier.clickable(role = Role.RadioButton) {
                                getSystemService(UiModeManager::class.java)!!
                                    .setNightModeActivated(dark)
                            }
                            .semantics { selected = night == dark },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Column(
                            Modifier.padding(bottom = 6.dp)
                                .size(74.dp, 130.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (dark) Color(0xFF111111) else Color(0xFFEEEEEE))
                                .border(2.dp,
                                    if (night == dark) colors.accent else Color.Transparent,
                                    RoundedCornerShape(14.dp))
                                .padding(10.dp)
                        ) {
                            Box(Modifier.fillMaxWidth().height(14.dp)
                                .background(Color(0x88888888), RoundedCornerShape(5.dp)))
                            Spacer(Modifier.height(6.dp))
                            Box(Modifier.fillMaxWidth().height(30.dp)
                                .background(Color(0x66888888), RoundedCornerShape(7.dp)))
                        }
                        Text(stringResource(label), color = colors.fg, fontSize = 13.sp)
                    }
                }
            }
        })
        val adaptive =
            Settings.System.getInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, 0) == 1
        val hardware = remember { LineageHardwareManager.getInstance(this) }
        val extra = remember {
            hardware.isSupported(LineageHardwareManager.FEATURE_SUNLIGHT_ENHANCEMENT)
        }
        val bright = mutableListOf<Entry>()
        bright.add {
            val manager = getSystemService(DisplayManager::class.java)!!
            var value by remember(tick) {
                val info = display!!.brightnessInfo
                mutableStateOf(
                    if (info == null) 0f
                    else BrightnessUtils.convertLinearToGammaFloat(info.brightness,
                        info.brightnessMinimum, info.brightnessMaximum) /
                        BrightnessUtils.GAMMA_SPACE_MAX.toFloat())
            }
            Seek(colors, R.string.lightning_panes_brightness, Glyphs.SUN, value) {
                value = it
                display!!.brightnessInfo?.let { info ->
                    manager.setBrightness(display!!.displayId,
                        BrightnessUtils.convertGammaToLinearFloat(
                            (it * BrightnessUtils.GAMMA_SPACE_MAX).roundToInt(),
                            info.brightnessMinimum, info.brightnessMaximum))
                }
            }
        }
        bright.add {
            Item(colors, R.string.lightning_panes_adaptive, checked = adaptive, toggle = {
                Settings.System.putInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE,
                    if (adaptive) 0 else 1)
            })
        }
        if (extra) {
            bright.add {
                val on = tick >= 0 &&
                    hardware.get(LineageHardwareManager.FEATURE_SUNLIGHT_ENHANCEMENT)
                Item(colors, R.string.lightning_panes_extra,
                    stringResource(R.string.lightning_panes_extra_sum), checked = on, toggle = {
                        hardware.set(LineageHardwareManager.FEATURE_SUNLIGHT_ENHANCEMENT, !on)
                    })
            }
        }
        Card(colors, bright)
        val tint = getSystemService(ColorDisplayManager::class.java)!!
        val screen = mutableListOf<Entry>()
        if (ColorDisplayManager.isNightDisplayAvailable(this)) {
            screen.add {
                val on = tick >= 0 && tint.isNightDisplayActivated
                Item(colors, R.string.lightning_panes_eye, checked = on,
                    toggle = { tint.setNightDisplayActivated(!on) }) {
                    open(Settings.ACTION_NIGHT_DISPLAY_SETTINGS)
                }
            }
        }
        screen.add {
            val mode =
                when (if (tick >= 0) tint.colorMode else 0) {
                    ColorDisplayManager.COLOR_MODE_NATURAL -> R.string.lightning_panes_natural
                    ColorDisplayManager.COLOR_MODE_BOOSTED -> R.string.lightning_panes_boosted
                    ColorDisplayManager.COLOR_MODE_SATURATED -> R.string.lightning_panes_saturated
                    else -> R.string.lightning_panes_adaptive_colors
                }
            Item(colors, R.string.lightning_panes_screen_mode, stringResource(mode), true) {
                open("com.android.settings.COLOR_MODE_SETTINGS")
            }
        }
        screen.add {
            Item(colors, R.string.lightning_panes_smoothness,
                "${if (tick >= 0) display!!.refreshRate.roundToInt() else refresh} Hz", true) {
                open(Settings.ACTION_DISPLAY_SETTINGS)
            }
        }
        Card(colors, screen)
        val timeout =
            Settings.System.getInt(contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, 30000) /
                1000
        val gestures = Settings.Secure.getInt(contentResolver, "navigation_mode", 0) == 2
        Card(colors, listOf<Entry>(
            { Item(colors, R.string.lightning_panes_font) {
                open("android.settings.TEXT_READING_SETTINGS") } },
            { Item(colors, R.string.lightning_panes_timeout,
                pluralStringResource(R.plurals.lightning_panes_after, timeout, timeout), true) {
                open("android.settings.SCREEN_TIMEOUT_SETTINGS") } },
            { Item(colors, R.string.lightning_panes_navigation,
                stringResource(if (gestures) R.string.lightning_panes_gestures
                    else R.string.lightning_panes_buttons), true) {
                open("com.android.settings.GESTURE_NAVIGATION_SETTINGS") } },
        ))
    }

    companion object {
        const val EXTRA_PAGE = "page"
    }
}

object TemporaryMute {
    private const val KEY = "lightning_temporary_mute_until"
    private const val EXTRA_MODE = "mode"

    fun until(context: Context) = Settings.System.getLong(context.contentResolver, KEY, 0)

    fun set(context: Context, on: Boolean) {
        val audio = context.getSystemService(AudioManager::class.java)!!
        val alarms = context.getSystemService(AlarmManager::class.java)!!
        val previous =
            Settings.System.getInt(context.contentResolver, "${KEY}_mode",
                AudioManager.RINGER_MODE_NORMAL)
        val restore =
            PendingIntent.getBroadcast(
                context,
                0,
                Intent(context, TemporaryMuteReceiver::class.java)
                    .putExtra(EXTRA_MODE,
                        if (on) audio.ringerModeInternal else previous),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        if (on) {
            val end = System.currentTimeMillis() + AlarmManager.INTERVAL_HOUR
            Settings.System.putInt(context.contentResolver, "${KEY}_mode",
                audio.ringerModeInternal)
            Settings.System.putLong(context.contentResolver, KEY, end)
            audio.ringerModeInternal = AudioManager.RINGER_MODE_SILENT
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, end, restore)
        } else {
            alarms.cancel(restore)
            end(context, previous)
        }
    }

    fun end(context: Context, mode: Int) {
        Settings.System.putLong(context.contentResolver, KEY, 0)
        context.getSystemService(AudioManager::class.java)!!.ringerModeInternal = mode
    }

    fun restore(context: Context, intent: Intent) {
        end(context, intent.getIntExtra(EXTRA_MODE, AudioManager.RINGER_MODE_NORMAL))
    }
}

class TemporaryMuteReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        TemporaryMute.restore(context, intent)
    }
}
