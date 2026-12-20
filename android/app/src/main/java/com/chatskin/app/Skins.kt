package com.chatskin.app

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

data class Skin(
    val id: String,
    val bg: Color,
    val bar: Color,
    val header: Color,
    val headerText: Color,
    val me: Color,
    val meText: Color,
    val meBrush: Brush?,
    val other: Color,
    val otherText: Color,
    val radius: Dp,
    val inputBg: Color,
    val hint: String,
    val otherAvatar: Boolean,
    val myAvatar: Boolean,
    val showTime: Boolean,
    val timePrefix: String,
    val timeInBubble: Boolean,
    val ticks: Boolean,
    val receipt: String,
)

val SKIN_IDS = listOf("imessage", "douyin", "wechat", "whatsapp", "telegram", "instagram")

private fun <T> pick(dark: Boolean, d: T, l: T): T = if (dark) d else l
private fun c(v: Long) = Color(v)

fun defaultName(id: String): String = if (id == "imessage") "+86 138 0013 8000" else "宝宝"

fun defaultStatus(id: String): String = when (id) {
    "whatsapp", "telegram" -> "在线"
    "instagram" -> "活跃中"
    else -> ""
}

fun sendColor(id: String): Color = when (id) {
    "imessage" -> c(0xFF007AFF)
    "wechat" -> c(0xFF07C160)
    "whatsapp" -> c(0xFF00A884)
    "telegram" -> c(0xFF2AABEE)
    "douyin" -> c(0xFFFE2C55)
    else -> c(0xFF0095F6)
}

fun skinFor(id: String, d: Boolean): Skin = when (id) {
    "douyin" -> Skin(
        id = "douyin",
        bg = pick(d, c(0xFF161823), c(0xFFF8F8F8)),
        bar = pick(d, c(0xFF161823), c(0xFFF8F8F8)),
        header = pick(d, c(0xFF161823), c(0xFFFFFFFF)),
        headerText = pick(d, c(0xFFFFFFFF), c(0xFF161823)),
        me = c(0xFFFE2C55), meText = c(0xFFFFFFFF), meBrush = null,
        other = pick(d, c(0xFF2A2B36), c(0xFFFFFFFF)),
        otherText = pick(d, c(0xFFFFFFFF), c(0xFF161823)),
        radius = 16.dp,
        inputBg = pick(d, c(0xFF2A2B36), c(0xFFEFEFF1)),
        hint = "发送消息…",
        otherAvatar = true, myAvatar = true,
        showTime = true, timePrefix = "", timeInBubble = false, ticks = false, receipt = "",
    )

    "wechat" -> Skin(
        id = "wechat",
        bg = pick(d, c(0xFF111111), c(0xFFEDEDED)),
        bar = pick(d, c(0xFF191919), c(0xFFF7F7F7)),
        header = pick(d, c(0xFF191919), c(0xFFEDEDED)),
        headerText = pick(d, c(0xFFFFFFFF), c(0xFF000000)),
        me = pick(d, c(0xFF3EB575), c(0xFF95EC69)), meText = c(0xFF000000), meBrush = null,
        other = pick(d, c(0xFF2C2C2C), c(0xFFFFFFFF)),
        otherText = pick(d, c(0xFFFFFFFF), c(0xFF000000)),
        radius = 6.dp,
        inputBg = pick(d, c(0xFF2C2C2C), c(0xFFFFFFFF)),
        hint = "",
        otherAvatar = true, myAvatar = true,
        showTime = true, timePrefix = "", timeInBubble = false, ticks = false, receipt = "",
    )

    "whatsapp" -> Skin(
        id = "whatsapp",
        bg = pick(d, c(0xFF0B141A), c(0xFFECE5DD)),
        bar = pick(d, c(0xFF0B141A), c(0xFFECE5DD)),
        header = pick(d, c(0xFF1F2C34), c(0xFF075E54)),
        headerText = c(0xFFFFFFFF),
        me = pick(d, c(0xFF005C4B), c(0xFFDCF8C6)),
        meText = pick(d, c(0xFFFFFFFF), c(0xFF000000)), meBrush = null,
        other = pick(d, c(0xFF202C33), c(0xFFFFFFFF)),
        otherText = pick(d, c(0xFFFFFFFF), c(0xFF000000)),
        radius = 10.dp,
        inputBg = pick(d, c(0xFF202C33), c(0xFFFFFFFF)),
        hint = "消息",
        otherAvatar = false, myAvatar = false,
        showTime = false, timePrefix = "", timeInBubble = true, ticks = true, receipt = "",
    )

    "telegram" -> Skin(
        id = "telegram",
        bg = pick(d, c(0xFF0E1621), c(0xFFC9D9C3)),
        bar = pick(d, c(0xFF17212B), c(0xFFFFFFFF)),
        header = pick(d, c(0xFF17212B), c(0xFF517DA2)),
        headerText = c(0xFFFFFFFF),
        me = pick(d, c(0xFF2B5278), c(0xFFEFFDDE)),
        meText = pick(d, c(0xFFFFFFFF), c(0xFF000000)), meBrush = null,
        other = pick(d, c(0xFF182533), c(0xFFFFFFFF)),
        otherText = pick(d, c(0xFFFFFFFF), c(0xFF000000)),
        radius = 14.dp,
        inputBg = pick(d, c(0xFF17212B), c(0xFFFFFFFF)),
        hint = "消息",
        otherAvatar = false, myAvatar = false,
        showTime = false, timePrefix = "", timeInBubble = true, ticks = true, receipt = "",
    )

    "instagram" -> Skin(
        id = "instagram",
        bg = pick(d, c(0xFF000000), c(0xFFFFFFFF)),
        bar = pick(d, c(0xFF000000), c(0xFFFFFFFF)),
        header = pick(d, c(0xFF000000), c(0xFFFFFFFF)),
        headerText = pick(d, c(0xFFFFFFFF), c(0xFF000000)),
        me = c(0xFF5B5BFF), meText = c(0xFFFFFFFF),
        meBrush = Brush.linearGradient(listOf(c(0xFF8A3FFC), c(0xFF3F7BFF))),
        other = pick(d, c(0xFF262626), c(0xFFEFEFEF)),
        otherText = pick(d, c(0xFFFFFFFF), c(0xFF000000)),
        radius = 22.dp,
        inputBg = pick(d, c(0xFF000000), c(0xFFFFFFFF)),
        hint = "发消息…",
        otherAvatar = true, myAvatar = false,
        showTime = true, timePrefix = "今天 ", timeInBubble = false, ticks = false, receipt = "已读",
    )

    else -> Skin(
        id = "imessage",
        bg = pick(d, c(0xFF000000), c(0xFFFFFFFF)),
        bar = pick(d, c(0xFF000000), c(0xFFFFFFFF)),
        header = pick(d, c(0xFF1C1C1E), c(0xFFF6F6F6)),
        headerText = pick(d, c(0xFFFFFFFF), c(0xFF000000)),
        me = pick(d, c(0xFF0A84FF), c(0xFF007AFF)), meText = c(0xFFFFFFFF), meBrush = null,
        other = pick(d, c(0xFF26252A), c(0xFFE9E9EB)),
        otherText = pick(d, c(0xFFFFFFFF), c(0xFF000000)),
        radius = 18.dp,
        inputBg = pick(d, c(0xFF000000), c(0xFFFFFFFF)),
        hint = "iMessage 信息",
        otherAvatar = false, myAvatar = false,
        showTime = true, timePrefix = "今天 ", timeInBubble = false, ticks = false, receipt = "已送达",
    )
}
