package com.danu.ttfollow.data

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.File

data class BotAccount(
    val username: String,
    val sessionId: String,
    val ttwid: String,
    val deviceId: String,
    val userAgent: String,
    var lastFollowTime: Long = 0L,
    var followCountToday: Int = 0,
    var lastResetDay: Int = 0
)

object AccountStore {
    private lateinit var prefs: SharedPreferences
    private val gson = Gson()

    fun init(ctx: Context) {
        prefs = ctx.getSharedPreferences("tt_follow_bot", Context.MODE_PRIVATE)
    }

    fun load(): MutableList<BotAccount> {
        val f = File("/sdcard/Download/accounts.json")
        if (f.exists()) {
            return try {
                val raw = f.readText()
                val type = object : TypeToken<MutableList<BotAccount>>() {}.type
                gson.fromJson(raw, type) ?: mutableListOf()
            } catch (e: Exception) { mutableListOf() }
        }
        val raw = prefs.getString("accounts", "[]") ?: "[]"
        val type = object : TypeToken<MutableList<BotAccount>>() {}.type
        return gson.fromJson(raw, type) ?: mutableListOf()
    }

    fun save(list: List<BotAccount>) {
        prefs.edit().putString("accounts", gson.toJson(list)).apply()
    }

    fun add(acc: BotAccount) {
        val l = load(); l.removeAll { it.username == acc.username }; l.add(acc); save(l)
    }

    fun clear() { prefs.edit().remove("accounts").apply() }
}
