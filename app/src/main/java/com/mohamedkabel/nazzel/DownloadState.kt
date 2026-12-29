package com.mohamedkabel.nazzel

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class DownloadProgress(
    val running: Boolean = false,
    val percent: Float = 0f,
    val status: String = "",
    val detail: String = "",
    val savedPath: String? = null,
    val error: String? = null,
    val startedAt: Long = 0L
)

object DownloadState {

    private val _state = MutableStateFlow(DownloadProgress())
    val state: StateFlow<DownloadProgress> = _state.asStateFlow()

    fun start() {
        _state.value = DownloadProgress(running = true, startedAt = System.currentTimeMillis())
    }

    fun status(text: String) {
        _state.value = _state.value.copy(status = text)
    }

    fun progress(percent: Float, detail: String) {
        _state.value = _state.value.copy(percent = percent, detail = detail)
    }

    fun finish(saved: String) {
        _state.value = _state.value.copy(
            running = false,
            percent = 100f,
            status = "",
            detail = "",
            error = null,
            savedPath = saved
        )
    }

    fun fail(message: String) {
        _state.value = _state.value.copy(running = false, error = message, savedPath = null)
    }

    fun reset() {
        _state.value = DownloadProgress()
    }
}
