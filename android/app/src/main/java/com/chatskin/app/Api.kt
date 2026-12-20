package com.chatskin.app

import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class Msg(val id: Int, val from: String, val text: String, val time: String)

data class ChatState(
    val messages: List<Msg>,
    val contactName: String,
    val contactStatus: String,
    val avatar: String,
    val skin: String,
    val dark: Boolean,
    val typing: Boolean,
)

object Api {
    fun getState(base: String): ChatState {
        val conn = URL(base.trimEnd('/') + "/api/state").openConnection() as HttpURLConnection
        conn.connectTimeout = 5000
        conn.readTimeout = 5000
        try {
            val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (conn.responseCode !in 200..299) {
                throw IOException("服务器读取失败（HTTP ${conn.responseCode}）：${body.ifBlank { "无错误详情" }}")
            }
            return parse(body)
        } finally {
            conn.disconnect()
        }
    }

    fun send(base: String, text: String) {
        val conn = URL(base.trimEnd('/') + "/api/send").openConnection() as HttpURLConnection
        conn.connectTimeout = 5000
        conn.readTimeout = 5000
        conn.requestMethod = "POST"
        conn.doOutput = true
        conn.setRequestProperty("Content-Type", "application/json")
        try {
            conn.outputStream.use {
                it.write(JSONObject().put("text", text).toString().toByteArray(Charsets.UTF_8))
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                throw IOException("消息发送失败（HTTP $code）：${body.ifBlank { "服务器未返回原因" }}")
            }
            val result = body.takeIf { it.isNotBlank() }?.let { JSONObject(it) }
            if (result != null && result.has("ok") && !result.optBoolean("ok")) {
                throw IOException("服务器没有接收这条消息")
            }
        } finally {
            conn.disconnect()
        }
    }

    private fun parse(s: String): ChatState {
        val o = JSONObject(s)
        val arr = o.getJSONArray("messages")
        val list = ArrayList<Msg>()
        for (i in 0 until arr.length()) {
            val m = arr.getJSONObject(i)
            list.add(Msg(m.getInt("id"), m.getString("from"), m.getString("text"), m.optString("time", "")))
        }
        val c = o.getJSONObject("contact")
        return ChatState(
            messages = list,
            contactName = c.optString("name", "对方"),
            contactStatus = c.optString("status", ""),
            avatar = c.optString("avatar", ""),
            skin = o.optString("skin", "imessage"),
            dark = o.optBoolean("dark", false),
            typing = o.optBoolean("typing", false),
        )
    }
}
