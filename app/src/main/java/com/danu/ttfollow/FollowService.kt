package com.danu.ttfollow

import android.app.*
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.danu.ttfollow.api.ApiClient
import com.danu.ttfollow.api.TikTokApi
import com.danu.ttfollow.data.AccountStore
import com.danu.ttfollow.data.BotAccount
import kotlinx.coroutines.*
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.random.Random

class FollowService : Service() {
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val running = AtomicBoolean(false)
    private lateinit var api: TikTokApi
    private val logs = mutableListOf<String>()

    companion object {
        var isRunning = false
        var logSink: ((String) -> Unit)? = null
        fun start(ctx: Context, userId: String, secUid: String, count: Int) {
            val i = Intent(ctx, FollowService::class.java)
                .putExtra("user_id", userId)
                .putExtra("sec_user_id", secUid)
                .putExtra("count", count)
            if (Build.VERSION.SDK_INT >= 26) ctx.startForegroundService(i) else ctx.startService(i)
        }
        fun stop(ctx: Context) { ctx.stopService(Intent(ctx, FollowService::class.java)) }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(1, buildNotif("Running..."))
        if (running.get()) return START_STICKY
        running.set(true); isRunning = true
        api = ApiClient.create()
        val userId = intent?.getStringExtra("user_id") ?: ""
        val secUid = intent?.getStringExtra("sec_user_id") ?: ""
        val count = intent?.getIntExtra("count", 100) ?: 100
        scope.launch { runPool(userId, secUid, count) }
        return START_STICKY
    }

    private suspend fun runPool(userId: String, secUid: String, total: Int) {
        val accounts = AccountStore.load().toMutableList()
        if (accounts.isEmpty()) {
            log("❌ Tidak ada akun bot. Bikin /sdcard/Download/accounts.json")
            stopSelf(); running.set(false); isRunning = false; return
        }
        val per = (total / accounts.size).coerceAtLeast(1)
        val jobs = accounts.map { acc -> scope.launch { doFollows(acc, userId, secUid, per) } }
        jobs.joinAll()
        log("✅ Selesai. Total target: $total")
        stopSelf(); running.set(false); isRunning = false
    }

    private suspend fun doFollows(acc: BotAccount, userId: String, secUid: String, target: Int) {
        var done = 0; var fails = 0
        val today = java.time.LocalDate.now().dayOfYear
        if (acc.lastResetDay != today) { acc.followCountToday = 0; acc.lastResetDay = today }
        while (done < target && running.get()) {
            if (acc.followCountToday >= 80) { log("⚠️ ${acc.username}: quota 80/hari"); break }
            val dev = Signer.randomDeviceId()
            val ms = Signer.randomMsToken()
            val qs = "aid=1233&device_id=$dev&iid=$dev&device_platform=android&os=android&version_code=350804"
            val body = "user_id=$userId&sec_user_id=$secUid&type=1&from=0&from_pre=0&aweme_id="
            val xb = Signer.xBogus(qs + body)
            val xg = Signer.xGnarly(qs, body, acc.userAgent)
            try {
                val r = api.follow(deviceId = dev, iid = dev, xBogus = xb, xGnarly = xg,
                    msToken = ms, userId = userId, secUserId = secUid)
                if (r.status_code == 0) {
                    done++; acc.followCountToday++
                    log("✔ ${acc.username} → follow #$done"); fails = 0
                } else if (r.status_code == 10000) {
                    log("⚠ ${acc.username}: captcha (10000)"); fails++
                } else if (r.status_code == 2154) {
                    log("⛔ ${acc.username}: rate limit (2154) — backoff 5m"); delay(300_000L)
                } else {
                    log("✖ ${acc.username}: ${r.status_code} ${r.status_msg}"); fails++
                }
            } catch (e: Exception) {
                log("✖ ${acc.username}: ${e.message}"); fails++
            }
            AccountStore.save(AccountStore.load().also { l ->
                val i = l.indexOfFirst { it.username == acc.username }
                if (i >= 0) l[i] = acc
            })
            val base = if (fails > 2) 120_000L else 30_000L
            val wait = base + Random.nextLong(0, 30_000L)
            log("… ${acc.username} tunggu ${wait/1000}s")
            delay(wait)
        }
    }

    private fun log(m: String) { logs.add(m); logSink?.invoke(m) }

    private fun buildNotif(t: String): Notification {
        val ch = "tt_follow_bot"
        if (Build.VERSION.SDK_INT >= 26) {
            val c = NotificationChannel(ch, "TT Follow Bot", NotificationManager.IMPORTANCE_LOW)
            (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(c)
        }
        return NotificationCompat.Builder(this, ch)
            .setContentTitle("TT Follow Bot").setContentText(t)
            .setSmallIcon(android.R.drawable.ic_menu_compass).setOngoing(true).build()
    }

    override fun onDestroy() { running.set(false); isRunning = false; scope.cancel(); super.onDestroy() }
    override fun onBind(intent: Intent?): IBinder? = null
}
