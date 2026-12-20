package com.chatskin.app

import android.app.Activity
import android.content.SharedPreferences
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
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
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("cfg", MODE_PRIVATE)
        setContent { App(prefs, filesDir) }
    }
}

data class Persona(
    val name: String,
    val status: String,
    val douyinId: String,
    val text: String,
    val img: ImageBitmap?,
    val silhouette: Boolean,
    val myImg: ImageBitmap?,
)

fun barBackground(dark: Boolean): Color = if (dark) Color(0xFF1C1C1E) else Color(0xFFF2F2F7)

// ---------------- 主界面 ----------------

@Composable
fun App(prefs: SharedPreferences, files: File) {
    val view = LocalView.current
    val activity = view.context as Activity

    var base by remember { mutableStateOf(prefs.getString("base", "") ?: "") }
    var skinPref by remember { mutableStateOf(prefs.getString("skin", "auto") ?: "auto") }
    var darkPref by remember { mutableStateOf(prefs.getString("dark", "auto") ?: "auto") }
    var barVisible by remember { mutableStateOf(prefs.getBoolean("bar", true)) }
    var state by remember { mutableStateOf<ChatState?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var showSettings by remember { mutableStateOf(base.isBlank()) }
    var showProfile by remember { mutableStateOf(false) }
    var input by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var profileVer by remember { mutableStateOf(0) }
    var pickSlot by remember { mutableStateOf("") }
    var chatRect by remember { mutableStateOf<Rect?>(null) }
    val scope = rememberCoroutineScope()

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null && pickSlot.isNotEmpty()) {
            Avatars.save(activity, files, pickSlot, uri)
            profileVer += 1
        }
    }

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
    val ver = profileVer

    val persona = remember(skinName, ver, st?.contactName, st?.contactStatus, st?.avatar, st?.typing) {
        val name = prefs.getString("name_$skinName", "").orEmpty()
            .ifBlank { st?.contactName.orEmpty().ifBlank { defaultName(skinName) } }
        val text = prefs.getString("emoji_$skinName", "").orEmpty()
            .ifBlank { st?.avatar.orEmpty() }
        val img = Avatars.load(files, "c_$skinName")
        val status = if (st?.typing == true) "正在输入…"
        else prefs.getString("status_$skinName", "").orEmpty()
            .ifBlank { st?.contactStatus.orEmpty().ifBlank { defaultStatus(skinName) } }
        Persona(
            name = name,
            status = status,
            douyinId = prefs.getString("douyin_id_$skinName", "").orEmpty(),
            text = text,
            img = img,
            silhouette = skinName == "imessage" && img == null && text.isBlank(),
            myImg = Avatars.load(files, "m_$skinName"),
        )
    }

    SideEffect {
        val window = activity.window
        window.statusBarColor = skin.header.toArgb()
        window.navigationBarColor = if (barVisible) barBackground(dark).toArgb() else skin.bar.toArgb()
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = skin.header.luminance() > 0.5f
        controller.isAppearanceLightNavigationBars =
            (if (barVisible) barBackground(dark) else skin.bar).luminance() > 0.5f
    }

    MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
        Column(Modifier.fillMaxSize().background(skin.bg)) {
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .onGloballyPositioned { chatRect = it.boundsInWindow() },
            ) {
                Header(
                    skin = skin,
                    p = persona,
                    modifier = Modifier.pointerInput(Unit) {
                        detectTapGestures(
                            onTap = { showProfile = true },
                            onLongPress = { showSettings = true },
                        )
                    },
                )

                if (skinName == "douyin") {
                    DouyinProfileCard(persona)
                }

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
                                        skin.timePrefix + m.time,
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                        textAlign = TextAlign.Center,
                                        fontSize = 11.sp,
                                        color = Color(0xFF8E8E93),
                                    )
                                }
                                MessageRow(skin, persona, m)
                                if (i == msgs.size - 1 && m.from == "me" && skin.receipt.isNotBlank()) {
                                    Text(
                                        skin.receipt,
                                        modifier = Modifier.fillMaxWidth().padding(top = 2.dp, end = 4.dp),
                                        textAlign = TextAlign.End,
                                        fontSize = 11.sp,
                                        color = Color(0xFF8E8E93),
                                    )
                                }
                            }
                        }
                        if (typing) {
                            item(key = "typing") {
                                MessageRow(skin, persona, Msg(-1, "char", "• • •", ""))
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
            }

            InputBar(skin, dark, input, { input = it }, sending) {
                val text = input.trim()
                if (text.isNotEmpty() && base.isNotBlank() && !sending) {
                    sending = true
                    scope.launch {
                        try {
                            withContext(Dispatchers.IO) { Api.send(base, text) }
                            input = ""
                            state = withContext(Dispatchers.IO) { Api.getState(base) }
                            error = null
                        } catch (e: Exception) {
                            error = e.message ?: "发送失败，请检查服务器连接"
                            Toast.makeText(activity, "发送失败：${error}", Toast.LENGTH_LONG).show()
                        } finally {
                            sending = false
                        }
                    }
                } else if (base.isBlank()) {
                    Toast.makeText(activity, "请先在设置中填写服务器地址", Toast.LENGTH_SHORT).show()
                    showSettings = true
                }
            }

            if (barVisible) {
                SkinBar(
                    skinId = skinName,
                    dark = dark,
                    onPick = { id ->
                        skinPref = id
                        prefs.edit().putString("skin", id).apply()
                    },
                    onShot = {
                        val r = chatRect
                        val ok = r != null && Shot.capture(activity, r)
                        Toast.makeText(
                            activity,
                            if (ok) "已保存到相册（Pictures/ChatSkin）" else "截图失败",
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
                    onDark = {
                        darkPref = if (dark) "light" else "dark"
                        prefs.edit().putString("dark", darkPref).apply()
                    },
                    onHide = {
                        barVisible = false
                        prefs.edit().putBoolean("bar", false).apply()
                    },
                )
            }
        }

        if (showProfile) {
            ProfileDialog(
                skinId = skinName,
                prefs = prefs,
                files = files,
                ver = profileVer,
                onPick = { slot ->
                    pickSlot = slot
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onClear = { slot ->
                    Avatars.clear(files, slot)
                    profileVer += 1
                },
                onSave = { n, e, status, douyinId ->
                    prefs.edit()
                        .putString("name_$skinName", n.trim())
                        .putString("emoji_$skinName", e.trim())
                        .putString("status_$skinName", status.trim())
                        .putString("douyin_id_$skinName", douyinId.trim())
                        .apply()
                    profileVer += 1
                    showProfile = false
                },
                onDismiss = { showProfile = false },
            )
        }

        if (showSettings) {
            SettingsDialog(
                base = base,
                skinPref = skinPref,
                currentSkin = skinName,
                darkPref = darkPref,
                barVisible = barVisible,
                onSave = { b, s, d, bar ->
                    base = b.trim()
                    skinPref = s
                    darkPref = d
                    barVisible = bar
                    prefs.edit()
                        .putString("base", base)
                        .putString("skin", s)
                        .putString("dark", d)
                        .putBoolean("bar", bar)
                        .apply()
                    showSettings = false
                },
                onDismiss = { showSettings = false },
            )
        }
    }
}

// ---------------- 头像 ----------------

@Composable
fun AvatarView(
    d: Dp,
    img: ImageBitmap?,
    text: String,
    silhouette: Boolean = false,
    bg: Color = Color(0xFFC7C7CC),
) {
    val m = Modifier.size(d).clip(CircleShape)
    when {
        img != null -> Image(
            bitmap = img,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = m,
        )

        silhouette -> Canvas(m.background(Color(0xFFB9B9BF))) {
            val w = this.size.width
            drawCircle(Color.White, radius = w * 0.17f, center = Offset(w / 2f, w * 0.38f))
            drawCircle(Color.White, radius = w * 0.32f, center = Offset(w / 2f, w * 0.98f))
        }

        else -> Box(m.background(bg), contentAlignment = Alignment.Center) {
            Text(text, fontSize = (d.value * 0.46f).sp, color = Color.White)
        }
    }
}

// ---------------- 顶部栏 ----------------

@Composable
fun Header(skin: Skin, p: Persona, modifier: Modifier = Modifier) {
    val letter = p.text.ifBlank { p.name.take(1) }
    val gray = Color(0xFF8E8E93)

    when (skin.id) {
        "imessage" -> Row(
            modifier.fillMaxWidth().background(skin.header).padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("‹", fontSize = 34.sp, color = Color(0xFF007AFF), modifier = Modifier.width(36.dp))
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                AvatarView(44.dp, p.img, letter, p.silhouette)
                Text(
                    p.name + " ›",
                    fontSize = 11.sp,
                    color = skin.headerText,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            Text("📹", fontSize = 20.sp, modifier = Modifier.width(36.dp), textAlign = TextAlign.End)
        }

        "wechat" -> Row(
            modifier.fillMaxWidth().background(skin.header).padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("‹", fontSize = 30.sp, color = skin.headerText, modifier = Modifier.width(32.dp))
            Text(
                p.name,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
                color = skin.headerText,
            )
            Text(
                "···",
                fontSize = 20.sp,
                color = skin.headerText,
                modifier = Modifier.width(32.dp),
                textAlign = TextAlign.End,
            )
        }

        "douyin" -> Row(
            modifier.fillMaxWidth().background(skin.header).padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("‹", fontSize = 30.sp, color = skin.headerText, modifier = Modifier.width(30.dp))
            AvatarView(36.dp, p.img, letter)
            Spacer(Modifier.width(10.dp))
            Text(p.name, modifier = Modifier.weight(1f), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = skin.headerText, maxLines = 1)
            Text("关注", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFFE2C55), modifier = Modifier.padding(horizontal = 10.dp))
            Text("•••", fontSize = 18.sp, color = skin.headerText)
        }

        "instagram" -> Row(
            modifier.fillMaxWidth().background(skin.header).padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("‹", fontSize = 32.sp, color = skin.headerText, modifier = Modifier.width(28.dp))
            AvatarView(34.dp, p.img, letter)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(p.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = skin.headerText)
                if (p.status.isNotBlank()) Text(p.status, fontSize = 12.sp, color = gray)
            }
            Text("📞  📹", fontSize = 18.sp)
        }

        else -> Row(
            modifier.fillMaxWidth().background(skin.header).padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("←", fontSize = 22.sp, color = skin.headerText, modifier = Modifier.width(30.dp))
            AvatarView(38.dp, p.img, letter)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(p.name, fontSize = 17.sp, fontWeight = FontWeight.Medium, color = skin.headerText)
                if (p.status.isNotBlank()) {
                    Text(p.status, fontSize = 12.sp, color = skin.headerText.copy(alpha = 0.75f))
                }
            }
            Text("⋮", fontSize = 22.sp, color = skin.headerText)
        }
    }
}

@Composable
fun DouyinProfileCard(p: Persona) {
    Column(
        Modifier.fillMaxWidth().background(Color(0xFFF8F8F8)).padding(horizontal = 22.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AvatarView(88.dp, p.img, p.text.ifBlank { p.name.take(1) }, bg = Color(0xFFE6E6E6))
        Text(p.name, modifier = Modifier.padding(top = 10.dp), fontSize = 20.sp, fontWeight = FontWeight.Medium, color = Color(0xFF161823))
        Text("抖音号：${p.douyinId.ifBlank { "未设置" }}", modifier = Modifier.padding(top = 4.dp), fontSize = 12.sp, color = Color(0xFF8A8A8A))
        if (p.status.isNotBlank()) {
            Text(p.status, modifier = Modifier.padding(top = 12.dp), fontSize = 13.sp, color = Color(0xFF555555), textAlign = TextAlign.Center)
        }
        Text(
            "为保障用户沟通安全，请遵守法律法规和社区规范",
            modifier = Modifier.padding(top = 18.dp),
            fontSize = 11.sp,
            color = Color(0xFF999999),
            textAlign = TextAlign.Center,
        )
    }
}

// ---------------- 消息气泡 ----------------

@Composable
fun MessageRow(skin: Skin, p: Persona, m: Msg) {
    val mine = m.from == "me"
    val letter = p.text.ifBlank { p.name.take(1) }
    val shape = RoundedCornerShape(skin.radius)
    val brush = skin.meBrush
    val textColor = if (mine) skin.meText else skin.otherText

    var bubble = Modifier.widthIn(max = 270.dp).clip(shape)
    bubble = if (mine && brush != null) {
        bubble.background(brush)
    } else {
        bubble.background(if (mine) skin.me else skin.other)
    }

    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top,
    ) {
        if (!mine && skin.otherAvatar) {
            AvatarView(38.dp, p.img, letter)
            Spacer(Modifier.width(8.dp))
        }
        Box(bubble.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Column(horizontalAlignment = Alignment.End) {
                Text(m.text, fontSize = 16.sp, color = textColor)
                if (skin.timeInBubble && m.time.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(m.time, fontSize = 11.sp, color = textColor.copy(alpha = 0.55f))
                        if (mine && skin.ticks) {
                            Text(
                                " ✓✓",
                                fontSize = 11.sp,
                                color = if (skin.id == "whatsapp") Color(0xFF53BDEB) else Color(0xFF4FAE4E),
                            )
                        }
                    }
                }
            }
        }
        if (mine && skin.myAvatar) {
            Spacer(Modifier.width(8.dp))
            AvatarView(38.dp, p.myImg, "我", bg = Color(0xFF8E8E93))
        }
    }
}

// ---------------- 输入栏 ----------------

@Composable
fun InputBar(skin: Skin, dark: Boolean, value: String, onChange: (String) -> Unit, sending: Boolean = false, onSend: () -> Unit) {
    val gray = Color(0xFF8E8E93)
    val bordered = skin.id == "imessage" || skin.id == "instagram" || skin.id == "douyin"
    val borderColor = if (dark) Color(0xFF3A3A3C) else Color(0xFFD1D1D6)
    val pill = RoundedCornerShape(if (skin.id == "wechat") 6.dp else 20.dp)

    val left: String
    val right: String
    val leftInside: Boolean
    when (skin.id) {
        "imessage" -> { left = "＋"; right = "🎤"; leftInside = false }
        "wechat" -> { left = "◉"; right = "☺  ＋"; leftInside = false }
        "douyin" -> { left = ""; right = "☺  ＋"; leftInside = false }
        "whatsapp" -> { left = "☺"; right = "📎  📷"; leftInside = true }
        "telegram" -> { left = "📎"; right = "🎤"; leftInside = true }
        else -> { left = "📷"; right = "🎤  🖼"; leftInside = true }
    }

    Row(
        Modifier.fillMaxWidth().background(skin.bar).padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!leftInside && left.isNotEmpty()) {
            Text(left, fontSize = 22.sp, color = gray, modifier = Modifier.padding(end = 8.dp))
        }
        Row(
            Modifier
                .weight(1f)
                .heightIn(min = 38.dp)
                .clip(pill)
                .background(skin.inputBg)
                .then(if (bordered) Modifier.border(1.dp, borderColor, pill) else Modifier)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leftInside) {
                Text(left, fontSize = 18.sp, color = gray, modifier = Modifier.padding(end = 8.dp))
            }
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty() && skin.hint.isNotEmpty()) {
                    Text(skin.hint, fontSize = 15.sp, color = gray)
                }
                BasicTextField(
                    value = value,
                    onValueChange = onChange,
                    singleLine = true,
                    textStyle = TextStyle(color = skin.otherText, fontSize = 15.sp),
                    cursorBrush = SolidColor(skin.otherText),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (value.isBlank()) {
                Text(right, fontSize = 17.sp, color = gray)
            } else {
                Text(
                    if (sending) "发送中…" else "发送",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (sending) gray else sendColor(skin.id),
                    modifier = Modifier.clickable(enabled = !sending, onClick = onSend).padding(start = 8.dp),
                )
            }
        }
    }
}

// ---------------- 底部切换栏 ----------------

private data class Tab(val id: String, val label: String, val letter: String, val color: Color)

private val TABS = listOf(
    Tab("imessage", "iMessage", "iM", Color(0xFF1E90FF)),
    Tab("douyin", "抖音", "抖", Color(0xFF161823)),
    Tab("wechat", "微信", "微", Color(0xFF07C160)),
    Tab("whatsapp", "WhatsApp", "WA", Color(0xFF25D366)),
    Tab("telegram", "Telegram", "TG", Color(0xFF2AABEE)),
    Tab("instagram", "Instagram", "IG", Color(0xFFC13584)),
)

@Composable
fun SkinBar(
    skinId: String,
    dark: Boolean,
    onPick: (String) -> Unit,
    onShot: () -> Unit,
    onDark: () -> Unit,
    onHide: () -> Unit,
) {
    val bg = barBackground(dark)
    val fg = if (dark) Color.White else Color.Black
    val tabShape = RoundedCornerShape(9.dp)

    Column(
        Modifier
            .fillMaxWidth()
            .background(bg)
            .border(
                1.dp,
                if (dark) Color(0xFF3A3A3C) else Color(0xFFE2DDE5),
                RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
            )
    ) {
        Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            TABS.forEach { t ->
                val sel = t.id == skinId
                Column(
                    Modifier.weight(1f).clickable { onPick(t.id) }.padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier
                            .size(30.dp)
                            .clip(tabShape)
                            .background(t.color)
                            .then(if (sel) Modifier.border(2.dp, fg, tabShape) else Modifier.alpha(0.6f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(t.letter, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        t.label,
                        fontSize = 10.sp,
                        color = fg,
                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            TextButton(onClick = onShot) { Text("📷 截图", color = fg, fontSize = 13.sp) }
            TextButton(onClick = onDark) { Text(if (dark) "☀ 浅色" else "🌙 深色", color = fg, fontSize = 13.sp) }
            TextButton(onClick = onHide) { Text("⌄ 收起", color = fg, fontSize = 13.sp) }
        }
    }
}

// ---------------- 编辑名称和头像 ----------------

@Composable
fun ProfileDialog(
    skinId: String,
    prefs: SharedPreferences,
    files: File,
    ver: Int,
    onPick: (String) -> Unit,
    onClear: (String) -> Unit,
    onSave: (String, String, String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(prefs.getString("name_$skinId", "") ?: "") }
    var emoji by remember { mutableStateOf(prefs.getString("emoji_$skinId", "") ?: "") }
    var status by remember { mutableStateOf(prefs.getString("status_$skinId", "") ?: "") }
    var douyinId by remember { mutableStateOf(prefs.getString("douyin_id_$skinId", "") ?: "") }
    val hasC = remember(ver) { Avatars.exists(files, "c_$skinId") }
    val hasM = remember(ver) { Avatars.exists(files, "m_$skinId") }
    val showMine = skinFor(skinId, false).myAvatar

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = { onSave(name, emoji, status, douyinId) }) { Text("保存") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
        title = { Text("编辑资料") },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("名称") },
                    placeholder = { Text(defaultName(skinId)) },
                    singleLine = true,
                )
                if (skinId == "imessage") {
                    Text(
                        "iMessage 没存联系人时只显示号码，想填什么都行。",
                        fontSize = 12.sp,
                        color = Color(0xFF8E8E93),
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                OutlinedTextField(
                    value = emoji,
                    onValueChange = { emoji = it },
                    label = { Text("头像文字或 emoji") },
                    singleLine = true,
                    modifier = Modifier.padding(top = 8.dp),
                )
                if (skinId == "douyin") {
                    OutlinedTextField(
                        value = douyinId,
                        onValueChange = { douyinId = it },
                        label = { Text("抖音号 / ID") },
                        placeholder = { Text("例如：Rooy02_") },
                        singleLine = true,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    OutlinedTextField(
                        value = status,
                        onValueChange = { status = it },
                        label = { Text("个性签名") },
                        placeholder = { Text("写一句介绍自己…") },
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { onPick("c_$skinId") }) { Text(if (hasC) "换对方头像图片" else "选对方头像图片") }
                    if (hasC) TextButton(onClick = { onClear("c_$skinId") }) { Text("清除") }
                }
                if (showMine) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { onPick("m_$skinId") }) { Text(if (hasM) "换我的头像图片" else "选我的头像图片") }
                        if (hasM) TextButton(onClick = { onClear("m_$skinId") }) { Text("清除") }
                    }
                }
            }
        },
    )
}

// ---------------- 设置 ----------------

@Composable
fun SettingsDialog(
    base: String,
    skinPref: String,
    currentSkin: String,
    darkPref: String,
    barVisible: Boolean,
    onSave: (String, String, String, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var b by remember { mutableStateOf(base) }
    var s by remember { mutableStateOf(skinPref) }
    var d by remember { mutableStateOf(darkPref) }
    var bar by remember { mutableStateOf(barVisible) }

    val darks = listOf("auto" to "跟随 AI", "light" to "浅色", "dark" to "深色")

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = { onSave(b, s, d, bar) }) { Text("保存") } },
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
                Row {
                    TextButton(onClick = { s = "auto" }) {
                        Text(if (s == "auto") "●跟随 AI" else "跟随 AI", fontSize = 13.sp)
                    }
                    TextButton(onClick = { s = currentSkin }) {
                        Text(if (s != "auto") "●手动（底部栏选）" else "手动（底部栏选）", fontSize = 13.sp)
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
                Text("底部切换栏", Modifier.padding(top = 4.dp), fontWeight = FontWeight.Medium)
                Row {
                    TextButton(onClick = { bar = true }) { Text(if (bar) "●显示" else "显示", fontSize = 13.sp) }
                    TextButton(onClick = { bar = false }) { Text(if (!bar) "●隐藏（拍摄用）" else "隐藏（拍摄用）", fontSize = 13.sp) }
                }
                Text(
                    "点顶部栏：改名称和头像；长按顶部栏：打开本设置。",
                    fontSize = 12.sp,
                    color = Color(0xFF8E8E93),
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        },
    )
}
