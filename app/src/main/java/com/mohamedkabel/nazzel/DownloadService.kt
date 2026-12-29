package com.mohamedkabel.nazzel

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class DownloadService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val url = intent?.getStringExtra(EXTRA_URL)
        val modeName = intent?.getStringExtra(EXTRA_MODE) ?: Downloader.Mode.VIDEO.name
        val height = intent?.getIntExtra(EXTRA_HEIGHT, 0) ?: 0
        if (url.isNullOrBlank()) {
            stopSelf()
            return START_NOT_STICKY
        }

        startAsForeground(buildNotification(0f, getString(R.string.status_engine), true))
        DownloadState.start()
        DownloadState.status(getString(R.string.status_engine))

        job?.cancel()
        job = scope.launch {
            var lastNotify = 0L
            try {
                val outcome = Downloader.run(
                    ctx = this@DownloadService,
                    url = url,
                    mode = Downloader.Mode.valueOf(modeName),
                    maxHeight = height,
                    onStatus = { text ->
                        DownloadState.status(text)
                        notify(buildNotification(0f, text, true))
                    },
                    onProgress = { percent, line ->
                        DownloadState.progress(percent, line)
                        val now = System.currentTimeMillis()
                        if (now - lastNotify > 800) {
                            lastNotify = now
                            notify(buildNotification(percent, getString(R.string.status_downloading), false))
                        }
                    }
                )

                val saved = outcome.saved.joinToString("\n")
                HistoryStore.add(
                    this@DownloadService,
                    HistoryItem(
                        url = url,
                        title = outcome.title,
                        kind = modeName,
                        path = outcome.saved.firstOrNull().orEmpty(),
                        time = System.currentTimeMillis()
                    )
                )
                DownloadState.finish(saved)
                notify(buildDone(getString(R.string.saved_done), saved))
            } catch (canceled: CancellationException) {
                DownloadState.fail(getString(R.string.canceled))
            } catch (t: Throwable) {
                val message = friendlyError(t)
                DownloadState.fail(message)
                notify(buildDone(getString(R.string.failed), message))
            } finally {
                ServiceCompat.stopForeground(this@DownloadService, ServiceCompat.STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun friendlyError(t: Throwable): String {
        val raw = (t.message ?: "").trim()
        val low = raw.lowercase()
        return when {
            low.contains("sign in") || low.contains("login") || low.contains("logged-in") ||
                low.contains("cookies") || low.contains("rate-limit") ->
                "الموقع طالب تسجيل دخول أو حظر التحميل من غير حساب. جرّب لينك تاني أو محتوى عام."
            low.contains("unsupported url") -> "اللينك ده مش مدعوم."
            low.contains("private") || low.contains("unavailable") || low.contains("removed") ||
                low.contains("not available") -> "المحتوى مش متاح (خاص أو محذوف)."
            low.contains("http error 404") -> "الصفحة مش موجودة (404)."
            low.contains("not available in your country") || low.contains("geo-restrict") ||
                low.contains("geo restrict") || low.contains("blocked in your country") ||
                low.contains("not available in this country") ->
                "المحتوى ده نفسه مش متاح في البلد اللي انت متصل منها. الموقع هو اللي بيحظره، مش التطبيق."
            low.contains("requested format is not available") ->
                "الجودة اللي اخترتها مش متاحة للينك ده. جرّب «أفضل جودة»."
            low.contains("timed out") || low.contains("timeout") || low.contains("unable to resolve host") ||
                low.contains("failed to connect") || low.contains("network") -> "مشكلة في الاتصال بالإنترنت."
            raw.isBlank() -> "فشل التحميل (${t.javaClass.simpleName})."
            else -> raw.take(400)
        }
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.channel_name),
            NotificationManager.IMPORTANCE_LOW
        )
        channel.setShowBadge(false)
        manager?.createNotificationChannel(channel)
    }

    private fun buildNotification(percent: Float, text: String, indeterminate: Boolean): Notification {
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(text)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
        if (indeterminate) {
            builder.setProgress(0, 0, true)
        } else {
            builder.setProgress(100, percent.toInt().coerceIn(0, 100), false)
        }
        return builder.build()
    }

    private fun buildDone(title: String, text: String): Notification =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

    private fun startAsForeground(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(NOTIF_ID, notification)
        }
    }

    private fun notify(notification: Notification) {
        try {
            NotificationManagerCompat.from(this).notify(NOTIF_ID, notification)
        } catch (ignored: SecurityException) {
        }
    }

    companion object {
        private const val CHANNEL_ID = "downloads"
        private const val NOTIF_ID = 4211

        const val EXTRA_URL = "url"
        const val EXTRA_MODE = "mode"
        const val EXTRA_HEIGHT = "height"

        fun intent(ctx: Context, url: String, mode: String, height: Int): Intent =
            Intent(ctx, DownloadService::class.java)
                .putExtra(EXTRA_URL, url)
                .putExtra(EXTRA_MODE, mode)
                .putExtra(EXTRA_HEIGHT, height)
    }
}
