package com.mohamedkabel.nazzel

import android.Manifest
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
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
    private lateinit var searchAdapter: SearchAdapter
    private var showingResults = false

    private val notifPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        b = ActivityMainBinding.inflate(layoutInflater)
        setContentView(b.root)
        window.decorView.layoutDirection = View.LAYOUT_DIRECTION_RTL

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
        searchAdapter = SearchAdapter { result ->
            b.inputUrl.setText(result.url)
            b.inputUrl.setSelection(b.inputUrl.text?.length ?: 0)
            updatePlatform()
            toast(getString(R.string.link_ready))
        }
        b.listHistory.layoutManager = LinearLayoutManager(this)
        b.listHistory.adapter = adapter

        b.btnSearch.setOnClickListener { runSearch() }
        b.inputSearch.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                runSearch()
                true
            } else {
                false
            }
        }

        b.btnPaste.setOnClickListener { pasteFromClipboard() }
        b.btnClear.setOnClickListener {
            b.inputUrl.setText("")
            updatePlatform()
        }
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

    private fun selectedHeight(): Int = when (b.chipGroup.checkedChipId) {
        R.id.chip1080 -> 1080
        R.id.chip720 -> 720
        R.id.chip480 -> 480
        R.id.chip360 -> 360
        else -> 0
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
        b.txtPlatform.text = getString(R.string.platform_label, LinkDetect.describe(url))
    }

    private fun startDownload(mode: Downloader.Mode) {
        val raw = b.inputUrl.text?.toString().orEmpty()
        val url = LinkDetect.firstUrl(raw) ?: raw.trim()
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            toast(getString(R.string.need_link))
            return
        }
        getSharedPreferences("nazzel", MODE_PRIVATE).edit().putString("last_url", url).apply()
        val height = if (mode == Downloader.Mode.VIDEO) selectedHeight() else 0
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
                b.txtPercent.text = getString(R.string.percent, p.percent.toInt().coerceIn(0, 100))
                b.txtStatus.text = p.status.ifBlank { getString(R.string.status_downloading) }
                b.txtDetail.text = p.detail
                b.txtPath.text = ""
            }
            p.error != null -> {
                b.progressBox.visibility = View.VISIBLE
                b.progress.isIndeterminate = false
                b.progress.progress = 0
                b.txtPercent.text = getString(R.string.percent, 0)
                b.txtStatus.text = getString(R.string.failed)
                b.txtDetail.text = p.error
                b.txtPath.text = ""
            }
            p.savedPath != null -> {
                b.progressBox.visibility = View.VISIBLE
                b.progress.isIndeterminate = false
                b.progress.progress = 100
                b.txtPercent.text = getString(R.string.percent, 100)
                b.txtStatus.text = getString(R.string.saved_done)
                b.txtDetail.text = ""
                b.txtPath.text = p.savedPath
                refreshHistory()
            }
            else -> b.progressBox.visibility = View.GONE
        }
    }

    private fun runSearch() {
        val query = b.inputSearch.text?.toString()?.trim().orEmpty()
        if (query.isBlank()) {
            toast(getString(R.string.search_need_query))
            return
        }
        hideKeyboard()
        b.searchStatusRow.visibility = View.VISIBLE
        b.searchProgress.visibility = View.VISIBLE
        b.txtSearchStatus.text = getString(R.string.search_searching)
        b.btnSearch.isEnabled = false

        lifecycleScope.launch {
            try {
                val results = Downloader.search(this@MainActivity, query, 20)
                b.searchProgress.visibility = View.GONE
                if (results.isEmpty()) {
                    b.txtSearchStatus.text = getString(R.string.search_empty)
                    showHistory()
                } else {
                    b.txtSearchStatus.text = getString(R.string.search_results) + " · " + results.size
                    showResults(results)
                }
            } catch (t: Throwable) {
                b.searchProgress.visibility = View.GONE
                b.txtSearchStatus.text = getString(R.string.search_error)
                showHistory()
            } finally {
                b.btnSearch.isEnabled = true
            }
        }
    }

    private fun showResults(results: List<SearchResult>) {
        showingResults = true
        searchAdapter.submit(results)
        b.listHistory.adapter = searchAdapter
        b.txtListHeader.text = getString(R.string.search_results)
        b.txtHistoryEmpty.visibility = View.GONE
    }

    private fun showHistory() {
        showingResults = false
        b.listHistory.adapter = adapter
        b.txtListHeader.text = getString(R.string.history)
        refreshHistory()
    }

    private fun hideKeyboard() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
        imm.hideSoftInputFromWindow(b.inputSearch.windowToken, 0)
        b.inputSearch.clearFocus()
    }

    private fun refreshHistory() {
        if (showingResults) return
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
