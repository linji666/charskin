package com.chatskin.app

import android.app.Activity
import android.content.SharedPreferences
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("cfg", MODE_PRIVATE)
        setContent { App(prefs) }
    }
}

// ---------------- 皮肤 ----------------

data class Skin(
    val layout: String,
    val bg: Color,
    val header: Color,
    val headerText: Color,
    val me: Color,
    val meText: Color,
    val other: Color,
    val otherText: Color,
    val radius: Dp,
    val inputBg: Color,
    val hint: String,
    val showAvatars: Boolean,
    val showTime: Boolean,
    val timeInBubble: Boolean,
)

fun skinFor(name: String, dark: Boolean): Skin = when (name) {
    "douyin" -> if (dark) Skin(
        "douyin", Color(0xFF161823), Color(0xFF161823), Color.White,
        Color(0xFFFE2C55), Color.White, Color(0xFF2A2B36), Color.White,
        16.dp, Color(0xFF2A2B36), "发送消息…", true, true, false,
    ) else Skin(
        "douyin", Color(0xFFF8F8F8), Color.White, Color(0xFF161823),
        Color(0xFFFE2C55), Color.White, Color.White, Color(0xFF161823),
        16.dp, Color(0xFFF1F1F2), "发送消息…", true, true, false,
    )

    "wechat" -> if (dark) Skin(
        "wechat", Color(0xFF111111), Color(0xFF191919), Color.White,
        Color(0xFF3EB575), Color.Black, Color(0xFF2C2C2C), Color.White,
        6.dp, Color(0xFF2C2C2C), "", true, true, false,
    ) else Skin(
        "wechat", Color(0xFFEDEDED), Color(0xFFEDEDED), Color.Black,
        Color(0xFF95EC69), Color.Black, Color.White, Color.Black,
        6.dp, Color.White, "", true, true, false,
    )

    "whatsapp" -> if (dark) Skin(
        "whatsapp", Color(0xFF0B141A), Color(0xFF1F2C34), Color.White,
        Color(0xFF005C4B), Color.White, Color(0xFF202C33), Color.White,
        10.dp, Color(0xFF202C33), "消息", false, false, true,
    ) else Skin(
        "whatsapp", Color(0xFFECE5DD), Color(0xFF075E54), Color.White,
        Color(0xFFDCF8C6), Color.Black, Color.White, Color.Black,
        10.dp, Color.White, "消息", false, false, true,
    )

    "telegram" -> if (dark) Skin(
        "telegram", Color(0xFF0E1621), Color(0xFF17212B), Color.White,
        Color(0xFF2B5278), Color.White, Color(0xFF182533), Color.White,
        14.dp, Color(0xFF17212B), "消息", false, false, true,
    ) else Skin(
        "telegram", Color(0xFFC9D9C3), Color(0xFF517DA2), Color.White,
        Color(0xFFEFFDDE), Color.Black, Color.White, Color.Black,
        14.dp, Color.White, "消息", false, false, true,
    )

    // 默认：iMessage 风格
    else -> if (dark) Skin(
        "imessage", Color.Black, Color(0xFF1C1C1E), Color.White,
        Color(0xFF0A84FF), Color.White, Color(0xFF26252A), Color.White,
        18.dp, Color(0xFF1C1C1E), "iMessage", false, true, false,
    ) else Skin(
        "imessage", Color.White, Color(0xFFF6F6F6), Color.Black,
        Color(0xFF007AFF), Color.White, Color(0xFFE9E9EB), Color.Black,
        18.dp, Color(0xFFF6F6F6), "iMessage", false, true, false,
    )
}

// ---------------- 主界面 ----------------

@Composable
fun App(prefs: SharedPreferences) {
    var base by remember { mutableStateOf(prefs.getString("base", "") ?: "") }
    var skinPref by remember { mutableStateOf(prefs.getString("skin", "auto") ?: "auto") }
    var darkPref by remember { mutableStateOf(prefs.getString("dark", "auto") ?: "auto") }
    var state by remember { mutableStateOf<ChatState?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var showSettings by remember { mutableStateOf(base.isBlank()) }
    var input by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    LaunchedEffect(base) {
        while (true) {
            if (base.isNotBlank()) {
                try {
                    state = withContext(Dispatchers.IO) { Api.getState(base) }
                    error = null
                } catch (e: Exception) {
                    error = e.message ?: "连接失败"
                }
            }
            delay(1000)
        }
    }

    val st = state
    val skinName = if (skinPref == "auto") (st?.skin ?: "imessage") else skinPref
    val dark = when (darkPref) {
        "light" -> false
        "dark" -> true
        else -> st?.dark ?: false
    }
    val skin = skinFor(skinName, dark)

    val view = LocalView.current
    SideEffect {
        val window = (view.context as Activity).window
        window.statusBarColor = skin.header.toArgb()
        window.navigationBarColor = skin.bg.toArgb()
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = skin.header.luminance() > 0.5f
        controller.isAppearanceLightNavigationBars = skin.bg.luminance() > 0.5f
    }

    MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
        Column(Modifier.fillMaxSize().background(skin.bg)) {
            Header(
                skin = skin,
                state = st,
                modifier = Modifier.pointerInput(Unit) {
                    detectTapGestures(onLongPress = { showSettings = true })
                },
            )

            val msgs = st?.messages ?: emptyList()
            val typing = st?.typing == true
            val listState = rememberLazyListState()
            LaunchedEffect(msgs.size, typing) {
                val n = msgs.size + (if (typing) 1 else 0)
                if (n > 0) listState.scrollToItem(n - 1)
            }

            Box(Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    itemsIndexed(msgs, key = { _, m -> m.id }) { i, m ->
                        Column(Modifier.fillMaxWidth()) {
                            val showTime = skin.showTime && (i == 0 || msgs[i - 1].time != m.time)
                            if (showTime && m.time.isNotBlank()) {
                                Text(
                                    m.time,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                    textAlign = TextAlign.Center,
                                    fontSize = 11.sp,
                                    color = Color(0xFF8E8E93),
                                )
                            }
                            MessageRow(skin, st, m)
                        }
                    }
                    if (typing) {
                        item(key = "typing") {
                            MessageRow(skin, st, Msg(-1, "char", "• • •", ""))
                        }
                    }
                }
                if (st == null && base.isNotBlank()) {
                    Text(
                        (error?.let { "连不上服务器：$it\n" } ?: "连接中…\n") + "长按顶部栏打开设置",
                        modifier = Modifier.align(Alignment.Center).padding(24.dp),
                        textAlign = TextAlign.Center,
                        color = Color(0xFF8E8E93),
                    )
                }
            }

            InputBar(skin, input, { input = it }) {
                val text = input.trim()
                if (text.isNotEmpty() && base.isNotBlank()) {
                    input = ""
                    scope.launch(Dispatchers.IO) {
                        try {
                            Api.send(base, text)
                        } catch (_: Exception) {
                        }
                    }
                }
            }
        }

        if (showSettings) {
            SettingsDialog(
                base = base,
                skinPref = skinPref,
                darkPref = darkPref,
                onSave = { b, s, d ->
                    base = b.trim()
                    skinPref = s
                    darkPref = d
                    prefs.edit().putString("base", base).putString("skin", s).putString("dark", d).apply()
                    showSettings = false
                },
                onDismiss = { showSettings = false },
            )
        }
    }
}

// ---------------- 顶部栏 ----------------

@Composable
fun Avatar(text: String, size: Dp, bg: Color = Color(0xFFD1D1D6)) {
    Box(
        Modifier.size(size).clip(CircleShape).background(bg),
        contentAlignment = Alignment.Center,
    ) {
        Text(text.ifBlank { "?" }, fontSize = (size.value * 0.5f).sp, color = Color.White)
    }
}

@Composable
fun Header(skin: Skin, state: ChatState?, modifier: Modifier = Modifier) {
    val name = state?.contactName ?: "…"
    val status = if (state?.typing == true) "正在输入…" else (state?.contactStatus ?: "")
    val avatar = state?.avatar?.ifBlank { name.take(1) } ?: "?"
    val back = if (skin.layout == "whatsapp" || skin.layout == "telegram") "←" else "‹"

    when (skin.layout) {
        "imessage" -> Row(
            modifier.fillMaxWidth().background(skin.header).padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("‹", fontSize = 34.sp, color = Color(0xFF007AFF), modifier = Modifier.width(32.dp))
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Avatar(avatar, 42.dp)
                Text(name, fontSize = 11.sp, color = skin.headerText, modifier = Modifier.padding(top = 2.dp))
            }
            Spacer(Modifier.width(32.dp))
        }

        "wechat" -> Row(
            modifier.fillMaxWidth().background(skin.header).padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("‹", fontSize = 30.sp, color = skin.headerText, modifier = Modifier.width(32.dp))
            Text(
                name, Modifier.weight(1f), textAlign = TextAlign.Center,
                fontSize = 17.sp, fontWeight = FontWeight.Medium, color = skin.headerText,
            )
            Text("···", fontSize = 20.sp, color = skin.headerText, modifier = Modifier.width(32.dp), textAlign = TextAlign.End)
        }

        "douyin" -> Row(
            modifier.fillMaxWidth().background(skin.header).padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("‹", fontSize = 30.sp, color = skin.headerText, modifier = Modifier.width(30.dp))
            Avatar(avatar, 36.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(name, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = skin.headerText)
                if (status.isNotBlank()) Text(status, fontSize = 11.sp, color = Color(0xFF8E8E93))
            }
            Text("⋯", fontSize = 22.sp, color = skin.headerText)
        }

        else -> Row( // whatsapp / telegram
            modifier.fillMaxWidth().background(skin.header).padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(back, fontSize = 22.sp, color = skin.headerText, modifier = Modifier.width(30.dp))
            Avatar(avatar, 38.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(name, fontSize = 17.sp, fontWeight = FontWeight.Medium, color = skin.headerText)
                if (status.isNotBlank()) Text(status, fontSize = 12.sp, color = skin.headerText.copy(alpha = 0.75f))
            }
        }
    }
}

// ---------------- 消息气泡 ----------------

@Composable
fun MessageRow(skin: Skin, state: ChatState?, m: Msg) {
    val mine = m.from == "me"
    val name = state?.contactName ?: ""
    val avatar = state?.avatar?.ifBlank { name.take(1) } ?: "?"
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top,
    ) {
        if (!mine && skin.showAvatars) {
            Avatar(avatar, 38.dp)
            Spacer(Modifier.width(8.dp))
        }
        Box(
            Modifier
                .widthIn(max = 270.dp)
                .clip(RoundedCornerShape(skin.radius))
                .background(if (mine) skin.me else skin.other)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Column(horizontalAlignment = Alignment.End) {
                Text(m.text, fontSize = 16.sp, color = if (mine) skin.meText else skin.otherText)
                if (skin.timeInBubble && m.time.isNotBlank()) {
                    Text(
                        m.time, fontSize = 10.sp,
                        color = (if (mine) skin.meText else skin.otherText).copy(alpha = 0.55f),
                    )
                }
            }
        }
        if (mine && skin.showAvatars) {
            Spacer(Modifier.width(8.dp))
            Avatar("我", 38.dp, Color(0xFF8E8E93))
        }
    }
}

// ---------------- 输入栏 ----------------

@Composable
fun InputBar(skin: Skin, value: String, onChange: (String) -> Unit, onSend: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(skin.header).padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextField(
            value = value,
            onValueChange = onChange,
            modifier = Modifier.weight(1f),
            placeholder = { Text(skin.hint, color = Color(0xFF8E8E93)) },
            singleLine = true,
            shape = RoundedCornerShape(if (skin.layout == "wechat") 6.dp else 22.dp),
            colors = TextFieldDefaults.colors(
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                focusedContainerColor = skin.inputBg,
                unfocusedContainerColor = skin.inputBg,
                focusedTextColor = skin.otherText,
                unfocusedTextColor = skin.otherText,
            ),
        )
        TextButton(onClick = onSend) {
            Text("发送", color = if (skin.layout == "imessage") Color(0xFF007AFF) else skin.me.let {
                if (it.luminance() > 0.7f) Color(0xFF07C160) else it
            })
        }
    }
}

// ---------------- 设置 ----------------

@Composable
fun SettingsDialog(
    base: String,
    skinPref: String,
    darkPref: String,
    onSave: (String, String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    var b by remember { mutableStateOf(base) }
    var s by remember { mutableStateOf(skinPref) }
    var d by remember { mutableStateOf(darkPref) }

    val skins = listOf(
        "auto" to "跟随 AI", "imessage" to "iMessage", "douyin" to "抖音私信",
        "wechat" to "微信", "whatsapp" to "WhatsApp", "telegram" to "Telegram",
    )
    val darks = listOf("auto" to "跟随 AI", "light" to "浅色", "dark" to "深色")

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = { onSave(b, s, d) }) { Text("保存") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
        title = { Text("设置") },
        text = {
            Column {
                OutlinedTextField(
                    value = b,
                    onValueChange = { b = it },
                    label = { Text("服务器地址") },
                    placeholder = { Text("https://xxx.onrender.com/t/你的TOKEN") },
                    singleLine = true,
                )
                Text("皮肤", Modifier.padding(top = 12.dp), fontWeight = FontWeight.Medium)
                skins.chunked(3).forEach { row ->
                    Row {
                        row.forEach { (k, label) ->
                            TextButton(onClick = { s = k }) {
                                Text(if (s == k) "●$label" else label, fontSize = 13.sp)
                            }
                        }
                    }
                }
                Text("明暗", Modifier.padding(top = 4.dp), fontWeight = FontWeight.Medium)
                Row {
                    darks.forEach { (k, label) ->
                        TextButton(onClick = { d = k }) {
                            Text(if (d == k) "●$label" else label, fontSize = 13.sp)
                        }
                    }
                }
            }
        },
    )
}
