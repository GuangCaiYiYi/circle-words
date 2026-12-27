package com.dsh.circlewords

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

data class ResultItem(
    val preview: Bitmap,
    val file: File,
    val wordCount: Int
)

data class PendingPhoto(
    val id: Long,
    val uri: Uri,
    val thumb: Bitmap? = null
)

class MainViewModel : ViewModel() {
    data class UiState(
        val loading: Boolean = false,
        val status: String = "选择一张或多张英语试卷或文章照片",
        val results: List<ResultItem> = emptyList(),
        val pending: List<PendingPhoto> = emptyList(),
        val level: VocabLevel = VocabLevel.JUNIOR,
        val wordsPerPhoto: Int = 12,
        val canRegenerate: Boolean = false,
        val error: String? = null,
        val wordCount: Int = 0,
        val progressDone: Int = 0,
        val progressTotal: Int = 0
    )

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()
    private var engine: WordEngine? = null
    // AI 接入点：后续换成 AiWordPicker 即可；失败时回退 engine.rulePick(candidates)。
    private var picker: WordPicker = RuleWordPicker
    private var nextPendingId = 0L
    private var lastBatchUris: List<Uri> = emptyList()

    fun setLevel(level: VocabLevel) {
        if (_state.value.loading) return
        if (_state.value.level == level) return
        _state.update { it.copy(level = level) }
    }

    fun setWordCount(count: Int) {
        if (_state.value.loading) return
        val clamped = count.coerceIn(MIN_WORDS, MAX_WORDS)
        if (_state.value.wordsPerPhoto == clamped) return
        _state.update { it.copy(wordsPerPhoto = clamped) }
    }

    fun addPhotos(context: Context, uris: List<Uri>) {
        if (_state.value.loading || uris.isEmpty()) return
        val current = _state.value.pending
        val room = MAX_PHOTOS - current.size
        if (room <= 0) {
            _state.update {
                it.copy(status = "最多添加 $MAX_PHOTOS 张，请先开始处理或删除已选照片")
            }
            return
        }
        val accepted = uris.take(room)
        val rejected = uris.size - accepted.size
        val newItems = accepted.map { PendingPhoto(nextPendingId++, it) }
        _state.update { state ->
            state.copy(
                pending = state.pending + newItems,
                status = if (rejected > 0) {
                    "已选 ${state.pending.size + accepted.size} 张（最多 $MAX_PHOTOS 张，后面 $rejected 张未加入）"
                } else {
                    "已选 ${state.pending.size + accepted.size} 张，可调整顺序后开始处理"
                }
            )
        }
        viewModelScope.launch {
            val appContext = context.applicationContext
            withContext(Dispatchers.IO) {
                for (item in newItems) {
                    val thumb = try {
                        ImageIo.loadThumbnail(appContext, item.uri)
                    } catch (_: Exception) {
                        null
                    }
                    if (thumb != null) {
                        _state.update { state ->
                            state.copy(
                                pending = state.pending.map { p ->
                                    if (p.id == item.id) p.copy(thumb = thumb) else p
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    fun movePending(index: Int, delta: Int) {
        val pending = _state.value.pending.toMutableList()
        val target = index + delta
        if (index !in pending.indices || target !in pending.indices) return
        val item = pending.removeAt(index)
        pending.add(target, item)
        _state.update { it.copy(pending = pending) }
    }

    fun removePending(index: Int) {
        val pending = _state.value.pending.toMutableList()
        if (index !in pending.indices) return
        pending.removeAt(index)
        _state.update { state ->
            state.copy(
                pending = pending,
                status = if (pending.isEmpty()) {
                    if (state.results.isEmpty()) "选择一张或多张英语试卷或文章照片" else state.status
                } else {
                    "已选 ${pending.size} 张，可调整顺序后开始处理"
                }
            )
        }
    }

    fun processPending(context: Context) {
        if (_state.value.loading) return
        val pending = _state.value.pending
        if (pending.isEmpty()) return
        processImages(context, pending.map { it.uri })
    }

    fun regenerate(context: Context) {
        if (_state.value.loading) return
        if (lastBatchUris.isEmpty()) return
        processImages(context, lastBatchUris)
    }

    fun processImages(context: Context, uris: List<Uri>) {
        if (_state.value.loading) return
        if (uris.isEmpty()) return
        val level = _state.value.level
        val wordsPerPhoto = _state.value.wordsPerPhoto
        lastBatchUris = uris
        _state.value = UiState(
            loading = true,
            status = "准备处理 ${uris.size} 张照片…",
            level = level,
            wordsPerPhoto = wordsPerPhoto,
            progressTotal = uris.size
        )
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    val appContext = context.applicationContext
                    val wordEngine = engine ?: WordEngine(appContext).also { engine = it }
                    ImageIo.clearBatchCache(appContext)
                    val results = ArrayList<ResultItem>()
                    var totalWords = 0
                    var failures = 0
                    var lastError: String? = null
                    for ((index, uri) in uris.withIndex()) {
                        try {
                            val item = processOne(
                                appContext,
                                uri,
                                wordEngine,
                                index,
                                level,
                                wordsPerPhoto
                            )
                            results.add(item)
                            totalWords += item.wordCount
                        } catch (e: Exception) {
                            failures++
                            lastError = e.message ?: e.javaClass.simpleName
                        }
                        val done = index + 1
                        _state.update {
                            it.copy(
                                status = "正在处理 $done/${uris.size}…",
                                progressDone = done
                            )
                        }
                    }
                    ProcessBatchResult(results, totalWords, failures, lastError)
                }
                val success = result.results.size
                _state.value = UiState(
                    loading = false,
                    status = when {
                        success == 0 -> "处理失败，请换几张更清晰的照片"
                        result.failures > 0 ->
                            "已处理 $success/${uris.size} 张，共圈出 ${result.wordCount} 个词（${level.label}，${result.failures} 张失败）"
                        else ->
                            "已处理 $success 张，共圈出 ${result.wordCount} 个词（${level.label} · 离线规则版）"
                    },
                    results = result.results,
                    level = level,
                    wordsPerPhoto = wordsPerPhoto,
                    canRegenerate = lastBatchUris.isNotEmpty(),
                    error = result.lastError,
                    wordCount = result.wordCount,
                    progressDone = uris.size,
                    progressTotal = uris.size
                )
            } catch (e: Exception) {
                _state.value = UiState(
                    loading = false,
                    status = "处理失败",
                    level = level,
                    wordsPerPhoto = wordsPerPhoto,
                    canRegenerate = lastBatchUris.isNotEmpty(),
                    error = e.message ?: e.javaClass.simpleName
                )
            }
        }
    }

    private suspend fun processOne(
        context: Context,
        uri: Uri,
        wordEngine: WordEngine,
        index: Int,
        level: VocabLevel,
        wordCount: Int
    ): ResultItem {
        val bitmap = ImageIo.loadBitmap(context, uri)
        var output: Bitmap? = null
        try {
            val tokens = OcrEngine.recognize(bitmap)
            val candidates = wordEngine.applyLevel(
                wordEngine.collectCandidates(tokens),
                level
            )
            val picks = picker.pick(wordEngine, candidates, wordCount)
            output = if (picks.isEmpty()) {
                bitmap
            } else {
                Renderer.render(bitmap, picks, tokens.map { it.box })
            }
            val file = ImageIo.saveTempImage(
                context,
                output,
                String.format(Locale.US, "result_%03d.jpg", index + 1)
            )
            val preview = ImageIo.makePreview(output)
            return ResultItem(preview, file, picks.size)
        } finally {
            if (output != null && output !== bitmap) output.recycle()
            bitmap.recycle()
        }
    }

    private data class ProcessBatchResult(
        val results: List<ResultItem>,
        val wordCount: Int,
        val failures: Int,
        val lastError: String?
    )

    override fun onCleared() {
        engine?.close()
        engine = null
        super.onCleared()
    }

    companion object {
        private const val MAX_PHOTOS = 20
        private const val MIN_WORDS = 1
        private const val MAX_WORDS = 30
    }
}
