package com.chatskin.app

import org.json.JSONObject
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
            val body = conn.inputStream.bufferedReader().readText()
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
            conn.inputStream.close()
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
