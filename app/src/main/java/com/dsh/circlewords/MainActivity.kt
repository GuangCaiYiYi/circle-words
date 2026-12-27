package com.dsh.circlewords

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.itos.coui.button.Button as CouiButton
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Divider as CouiDivider
import com.itos.coui.layout.Group as CouiGroup
import com.itos.coui.layout.Item as CouiItem
import com.itos.coui.layout.Scaffold as CouiScaffold
import com.itos.coui.menu.CouiMenuItem
import com.itos.coui.menu.Menu as CouiMenu
import com.itos.coui.menu.couiMenuAnchor
import com.itos.coui.menu.rememberCouiMenuAnchor
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiColor
import com.itos.coui.theme.CouiTheme
import com.itos.coui.topappbar.TopAppBar as CouiTopAppBar
import kotlinx.coroutines.launch
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val dark = isSystemInDarkTheme()
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
            CouiTheme(darkTheme = dark) {
                CircleWordsApp()
            }
        }
    }
}

@Composable
private fun CircleWordsApp(vm: MainViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colorScheme = CouiTheme.colorScheme

    var levelMenuExpanded by remember { mutableStateOf(false) }
    val levelMenuAnchor = rememberCouiMenuAnchor()

    val galleryPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(20)
    ) { uris ->
        if (uris.isNotEmpty()) vm.addPhotos(context, uris)
    }

    var cameraUriString by rememberSaveable { mutableStateOf<String?>(null) }
    var cameraFilePath by rememberSaveable { mutableStateOf<String?>(null) }
    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = cameraUriString?.let { Uri.parse(it) }
        val file = cameraFilePath?.let { File(it) }
        cameraUriString = null
        cameraFilePath = null
        if (success && uri != null) {
            vm.addPhotos(context, listOf(uri))
        } else {
            file?.delete()
        }
    }

    fun launchCamera() {
        try {
            val file = ImageIo.createCameraFile(context)
            val uri = ImageIo.uriForFile(context, file)
            cameraFilePath = file.absolutePath
            cameraUriString = uri.toString()
            cameraLauncher.launch(uri)
        } catch (e: Exception) {
            cameraFilePath?.let { File(it).delete() }
            cameraFilePath = null
            cameraUriString = null
            Toast.makeText(context, "相机启动失败：${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    CouiScaffold(
        topBar = {
            CouiTopAppBar(
                title = {
                    CouiText(
                        text = "圈词翻译",
                        kind = CouiTextKind.TopBar,
                        color = colorScheme.onSurface
                    )
                }
            )
        },
        bottomBar = { CreditFooter() }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .consumeWindowInsets(padding)
        ) {
            CouiGroup(
                title = "处理设置",
                footer = "修改水平/选词数量后，点“开始处理”或“用原图重新生成”生效。"
            ) {
                CouiItem(
                    modifier = Modifier
                        .fillMaxWidth()
                        .couiMenuAnchor(levelMenuAnchor),
                    enabled = !state.loading,
                    onClick = {
                        if (!state.loading) {
                            levelMenuAnchor.open { levelMenuExpanded = true }
                        }
                    },
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CouiText(
                                text = state.level.label,
                                kind = CouiTextKind.ItemValue,
                                color = colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.width(4.dp))
                            CouiText(
                                text = "▾",
                                kind = CouiTextKind.ItemValue,
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                    }
                ) {
                    CouiText(text = "词汇水平", kind = CouiTextKind.ItemTitle)
                }
                CouiMenu(
                    expanded = levelMenuExpanded,
                    onDismissRequest = { levelMenuExpanded = false },
                    items = VocabLevel.entries.map { level ->
                        CouiMenuItem(
                            value = level,
                            text = level.label,
                            selected = level == state.level
                        )
                    },
                    onItemClick = { item ->
                        vm.setLevel(item.value)
                        levelMenuExpanded = false
                    },
                    showSelectionCheckmark = true,
                    anchor = levelMenuAnchor
                )
                CouiDivider()
                CouiItem(
                    summary = {
                        CouiText(
                            text = "范围 1~30",
                            kind = CouiTextKind.ItemSummary,
                            color = colorScheme.onSurfaceVariant
                        )
                    },
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CouiButton(
                                modifier = Modifier.size(44.dp),
                                onClick = { vm.setWordCount(state.wordsPerPhoto - 1) },
                                enabled = !state.loading && state.wordsPerPhoto > 1,
                                style = CouiButtonStyle.Transparent,
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                CouiText(text = "−", kind = CouiTextKind.Button)
                            }
                            CouiText(
                                text = state.wordsPerPhoto.toString(),
                                modifier = Modifier.width(40.dp),
                                kind = CouiTextKind.ItemValue,
                                color = colorScheme.accent,
                                textAlign = TextAlign.Center
                            )
                            CouiButton(
                                modifier = Modifier.size(44.dp),
                                onClick = { vm.setWordCount(state.wordsPerPhoto + 1) },
                                enabled = !state.loading && state.wordsPerPhoto < 30,
                                style = CouiButtonStyle.Transparent,
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                CouiText(text = "+", kind = CouiTextKind.Button)
                            }
                        }
                    }
                ) {
                    CouiText(text = "每张选词数量", kind = CouiTextKind.ItemTitle)
                }
                if (state.canRegenerate) {
                    CouiDivider()
                    CouiItem(
                        enabled = !state.loading,
                        onClick = { vm.regenerate(context) }
                    ) {
                        CouiText(text = "用原图重新生成", kind = CouiTextKind.ItemTitle)
                    }
                }
            }

            CouiGroup(title = "导入照片") {
                CouiItem(
                    summary = {
                        CouiText(
                            text = "可多选，最多 20 张",
                            kind = CouiTextKind.ItemSummary,
                            color = colorScheme.onSurfaceVariant
                        )
                    },
                    enabled = !state.loading,
                    onClick = {
                        galleryPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                ) {
                    CouiText(text = "从相册选择", kind = CouiTextKind.ItemTitle)
                }
                CouiDivider()
                CouiItem(
                    summary = {
                        CouiText(
                            text = "使用相机拍摄一张",
                            kind = CouiTextKind.ItemSummary,
                            color = colorScheme.onSurfaceVariant
                        )
                    },
                    enabled = !state.loading,
                    onClick = { launchCamera() }
                ) {
                    CouiText(text = "拍照", kind = CouiTextKind.ItemTitle)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CouiPageDefaults.horizontalMargin, vertical = 8.dp)
            ) {
                if (state.loading) {
                    val progress = if (state.progressTotal > 0) {
                        state.progressDone.toFloat() / state.progressTotal
                    } else {
                        0f
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(colorScheme.outlineVariant)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress.coerceIn(0f, 1f))
                                .height(4.dp)
                                .background(colorScheme.accent)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                }
                CouiText(
                    text = state.status,
                    kind = CouiTextKind.ItemSummary,
                    color = colorScheme.onSurfaceVariant
                )
                state.error?.let { error ->
                    Spacer(Modifier.height(4.dp))
                    CouiText(
                        text = "出错：$error",
                        kind = CouiTextKind.ItemSummary,
                        color = CouiColor.Day.RED
                    )
                }
            }

            if (state.pending.isNotEmpty()) {
                CouiGroup(
                    title = "已选照片",
                    footer = "可点 ↑ ↓ 调整顺序",
                    headerActions = {
                        CouiText(
                            text = "${state.pending.size} 张",
                            kind = CouiTextKind.ItemValue,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                ) {
                    state.pending.forEachIndexed { index, item ->
                        CouiItem(
                            icon = {
                                if (item.thumb != null) {
                                    Image(
                                        bitmap = item.thumb.asImageBitmap(),
                                        contentDescription = "第 ${index + 1} 张待处理照片",
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(12.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(colorScheme.container.copy(alpha = 0.6f))
                                    )
                                }
                            },
                            iconSize = 56.dp,
                            trailing = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CouiButton(
                                        modifier = Modifier.size(44.dp),
                                        onClick = { vm.movePending(index, -1) },
                                        enabled = index > 0,
                                        style = CouiButtonStyle.Transparent,
                                        contentPadding = PaddingValues(0.dp)
                                    ) {
                                        CouiText(text = "↑", kind = CouiTextKind.Button)
                                    }
                                    CouiButton(
                                        modifier = Modifier.size(44.dp),
                                        onClick = { vm.movePending(index, 1) },
                                        enabled = index < state.pending.lastIndex,
                                        style = CouiButtonStyle.Transparent,
                                        contentPadding = PaddingValues(0.dp)
                                    ) {
                                        CouiText(text = "↓", kind = CouiTextKind.Button)
                                    }
                                    CouiButton(
                                        modifier = Modifier.size(44.dp),
                                        onClick = { vm.removePending(index) },
                                        style = CouiButtonStyle.Transparent,
                                        contentPadding = PaddingValues(0.dp)
                                    ) {
                                        CouiText(text = "删", kind = CouiTextKind.Button)
                                    }
                                }
                            }
                        ) {
                            CouiText(text = "第 ${index + 1} 张", kind = CouiTextKind.ItemTitle)
                        }
                        if (index != state.pending.lastIndex) CouiDivider()
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = CouiPageDefaults.horizontalMargin, vertical = 8.dp)
                    ) {
                        CouiButton(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { vm.processPending(context) },
                            enabled = !state.loading,
                            style = CouiButtonStyle.Primary
                        ) {
                            CouiText(
                                text = "开始处理（${state.pending.size} 张）",
                                kind = CouiTextKind.Button
                            )
                        }
                    }
                }
            }

            if (state.results.isNotEmpty()) {
                CouiGroup(
                    title = "处理结果",
                    footer = "界面显示为压缩预览，保存/分享为高清原图",
                    headerActions = {
                        CouiText(
                            text = "${state.results.size} 张",
                            kind = CouiTextKind.ItemValue,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = CouiPageDefaults.horizontalMargin, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CouiButton(
                            modifier = Modifier.weight(1f),
                            onClick = {
                                scope.launch {
                                    try {
                                        val files = state.results.map { it.file }
                                        val saved = ImageIo.saveFilesToGallery(context, files)
                                        Toast.makeText(
                                            context,
                                            if (saved == 1) {
                                                "已保存到相册：Pictures/圈词翻译"
                                            } else {
                                                "已按顺序保存 $saved 张到相册：Pictures/圈词翻译"
                                            },
                                            Toast.LENGTH_LONG
                                        ).show()
                                    } catch (e: Exception) {
                                        Toast.makeText(
                                            context,
                                            "保存失败：${e.message}",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                            },
                            enabled = !state.loading,
                            style = CouiButtonStyle.Primary
                        ) {
                            CouiText(
                                text = if (state.results.size == 1) {
                                    "保存到相册"
                                } else {
                                    "保存全部到相册"
                                },
                                kind = CouiTextKind.Button
                            )
                        }
                        CouiButton(
                            modifier = Modifier.weight(1f),
                            onClick = {
                                scope.launch {
                                    try {
                                        val intent = ImageIo.shareFiles(
                                            context,
                                            state.results.map { it.file }
                                        )
                                        context.startActivity(
                                            Intent.createChooser(intent, "分享圈词结果")
                                        )
                                    } catch (e: Exception) {
                                        Toast.makeText(
                                            context,
                                            "分享失败：${e.message}",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                            },
                            enabled = !state.loading,
                            style = CouiButtonStyle.Secondary
                        ) {
                            CouiText(
                                text = if (state.results.size == 1) "分享" else "分享全部",
                                kind = CouiTextKind.Button
                            )
                        }
                    }
                }

                state.results.forEachIndexed { index, item ->
                    CouiGroup(
                        title = "第 ${index + 1} 张",
                        footer = "${item.wordCount} 个词"
                    ) {
                        Image(
                            bitmap = item.preview.asImageBitmap(),
                            contentDescription = "第 ${index + 1} 张圈词结果",
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    horizontal = CouiPageDefaults.horizontalMargin,
                                    vertical = 8.dp
                                )
                                .aspectRatio(
                                    item.preview.width.toFloat() / item.preview.height.toFloat()
                                )
                                .clip(RoundedCornerShape(16.dp)),
                            contentScale = ContentScale.FillWidth
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun CreditFooter() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(CouiTheme.colorScheme.background)
            .navigationBarsPadding()
    ) {
        CouiText(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            text = "本软件由光彩熠熠丶DSH制作",
            kind = CouiTextKind.GroupFooter,
            color = CouiTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
