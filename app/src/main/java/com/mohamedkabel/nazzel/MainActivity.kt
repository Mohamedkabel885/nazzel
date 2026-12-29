package com.mohamedkabel.nazzel

import android.Manifest
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.mohamedkabel.nazzel.databinding.ActivityMainBinding
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var b: ActivityMainBinding
    private lateinit var adapter: HistoryAdapter

    private val qualities = listOf(
        0 to "أفضل جودة متاحة",
        1080 to "1080p (Full HD)",
        720 to "720p (HD)",
        480 to "480p",
        360 to "360p"
    )

    private val notifPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityMainBinding.inflate(layoutInflater)
        setContentView(b.root)
        window.decorView.layoutDirection = View.LAYOUT_DIRECTION_RTL

        b.spinnerQuality.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            qualities.map { it.second }
        )

        adapter = HistoryAdapter(
            onOpen = { item ->
                b.inputUrl.setText(item.url)
                b.inputUrl.setSelection(b.inputUrl.text?.length ?: 0)
                updatePlatform()
                toast(getString(R.string.link_ready))
            },
            onDelete = { item ->
                HistoryStore.remove(this, item)
                refreshHistory()
            }
        )
        b.listHistory.layoutManager = LinearLayoutManager(this)
        b.listHistory.adapter = adapter

        b.btnPaste.setOnClickListener { pasteFromClipboard() }
        b.btnVideo.setOnClickListener { startDownload(Downloader.Mode.VIDEO) }
        b.btnAudio.setOnClickListener { startDownload(Downloader.Mode.AUDIO) }
        b.btnImages.setOnClickListener { startDownload(Downloader.Mode.IMAGES) }

        b.inputUrl.doAfterTextChanged { updatePlatform() }

        val lastUrl = getSharedPreferences("nazzel", MODE_PRIVATE).getString("last_url", null)
        if (!lastUrl.isNullOrBlank()) b.inputUrl.setText(lastUrl)
        updatePlatform()
        refreshHistory()

        handleIntent(intent)
        observeState()
        askNotificationPermission()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        val shared = when (intent.action) {
            Intent.ACTION_SEND -> intent.getStringExtra(Intent.EXTRA_TEXT)
            Intent.ACTION_VIEW -> intent.dataString
            else -> null
        }
        val url = LinkDetect.firstUrl(shared) ?: return
        b.inputUrl.setText(url)
        b.inputUrl.setSelection(b.inputUrl.text?.length ?: 0)
        updatePlatform()
    }

    private fun pasteFromClipboard() {
        val manager = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = manager.primaryClip
        val text = if (clip != null && clip.itemCount > 0) clip.getItemAt(0).coerceToText(this)?.toString() else null
        val url = LinkDetect.firstUrl(text) ?: text?.trim()
        if (url.isNullOrBlank()) {
            toast(getString(R.string.clipboard_empty))
            return
        }
        b.inputUrl.setText(url)
        b.inputUrl.setSelection(b.inputUrl.text?.length ?: 0)
        updatePlatform()
    }

    private fun updatePlatform() {
        val raw = b.inputUrl.text?.toString().orEmpty()
        val url = LinkDetect.firstUrl(raw) ?: raw.trim()
        if (url.isBlank()) {
            b.txtPlatform.text = getString(R.string.no_link)
            return
        }
        val platform = LinkDetect.platform(url)
        b.txtPlatform.text = getString(R.string.platform_label, platform.label)
    }

    private fun startDownload(mode: Downloader.Mode) {
        val raw = b.inputUrl.text?.toString().orEmpty()
        val url = LinkDetect.firstUrl(raw) ?: raw.trim()
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            toast(getString(R.string.need_link))
            return
        }
        getSharedPreferences("nazzel", MODE_PRIVATE).edit().putString("last_url", url).apply()
        val height = if (mode == Downloader.Mode.VIDEO) {
            qualities.getOrElse(b.spinnerQuality.selectedItemPosition) { qualities[0] }.first
        } else {
            0
        }
        DownloadState.reset()
        ContextCompat.startForegroundService(
            this,
            DownloadService.intent(this, url, mode.name, height)
        )
    }

    private fun observeState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                DownloadState.state.collect { render(it) }
            }
        }
    }

    private fun render(p: DownloadProgress) {
        val busy = p.running
        b.btnVideo.isEnabled = !busy
        b.btnAudio.isEnabled = !busy
        b.btnImages.isEnabled = !busy
        b.btnPaste.isEnabled = !busy
        b.btnClear.isEnabled = !busy

        when {
            p.running -> {
                b.progressBox.visibility = View.VISIBLE
                b.progress.isIndeterminate = p.percent <= 0f
                if (p.percent > 0f) b.progress.progress = p.percent.toInt()
                b.txtStatus.text = p.status.ifBlank { getString(R.string.status_downloading) }
                b.txtDetail.text = p.detail
                b.txtPath.text = ""
            }
            p.error != null -> {
                b.progressBox.visibility = View.VISIBLE
                b.progress.isIndeterminate = false
                b.progress.progress = 0
                b.txtStatus.text = getString(R.string.failed)
                b.txtDetail.text = p.error
                b.txtPath.text = ""
            }
            p.savedPath != null -> {
                b.progressBox.visibility = View.VISIBLE
                b.progress.isIndeterminate = false
                b.progress.progress = 100
                b.txtStatus.text = getString(R.string.saved_done)
                b.txtDetail.text = ""
                b.txtPath.text = p.savedPath
                refreshHistory()
            }
            else -> b.progressBox.visibility = View.GONE
        }
    }

    private fun refreshHistory() {
        val list = HistoryStore.load(this)
        adapter.submit(list)
        b.txtHistoryEmpty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun toast(text: String) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show()
    }
}
