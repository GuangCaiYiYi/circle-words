# 圈词翻译（Circle Words）Android MVP

批量英语试卷/文章照片：ML Kit OCR → 离线词典选词 → 红圈 + 圈旁中文短标签 → 底部“重点词与翻译”词表 → 保存/分享。

> **AI 生成说明 / AI-generated content**：本项目的代码、界面和文档由 AI 编程助手（DeepSeek Harness）辅助生成；作者提出需求、做出产品选择并负责测试与发布。AI 生成内容可能包含错误，使用前请自行核查。

## 下载、版本与许可

- **Releases**：https://github.com/GuangCaiYiYi/circle-words/releases （`v0.1.0`–`v0.6.0` 的 APK）
- **版本说明**：[`CHANGELOG.md`](CHANGELOG.md)（每个版本的详细说明在 `docs/releases/`）
- **当前源码**：对应 `v0.6.0`。`v0.1.0`–`v0.5.0` 只保留了 APK 存档，早期版本的源码快照没有保留。
- **上游项目与第三方许可**：[`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md)，完整许可文本在 [`licenses/`](licenses/)
- **隐私说明**：[`PRIVACY.md`](PRIVACY.md)

## 版本

- `v0.1.0`：初始 MVP（单图 OCR、离线选词、红圈标签、底部词表、保存/分享）。
- `v0.2.0`：功能与 v0.1.0 相同，拆出了选词策略接口，便于后续接 AI。
- `v0.3.0`：批量多图：一次最多选 20 张；选完先进队列，可用 ↑↓ 调整顺序，再开始处理；结果竖排显示；保存/分享按顺序输出高清图；词汇水平下拉（初中/高中/四级/六级）；界面底部固定显示“本软件由光彩熠熠丶DSH制作”。
- `v0.4.0`：新增选词数量 1~30（默认 12）；新增“用原图重新生成”，保存最近一批原图 URI，按当前水平和数量重跑。
- `v0.5.0`：仿制凝光界面，已废弃（用户不接受仿制效果）。
- `v0.6.0`：从 v0.4 功能基础重新接入 **COUI-Kit 17.0.2**（非仿制，不再使用 Material3 控件）；界面改用 COUI 的 `CouiTheme`、`Scaffold`、`TopAppBar`、`Group`、`Item`、`Button`、`Menu` 等组件，获得原库的凝光材质与交互；照片导入拆成“从相册选择（最多 20 张多选）”和“拍照”两个入口；相机照片经 FileProvider 写入应用缓存后加入待处理队列。

## 技术栈

- Kotlin + Jetpack Compose + **COUI-Kit 17.0.2（`io.github.itoseo:coui`）**；界面不再依赖 Material3
- ML Kit Text Recognition v2（Latin，模型打进 APK，离线可用）
- 离线 ECDICT 词典（`app/src/main/assets/ecdict.db`，57,803 个词条 + 43,748 个词形）
- 词频：把 `wordfreq` 的 zipf 分数预写入 DB 的 `words.zipf` 和 `forms.zipf`
- minSdk 31 / targetSdk 37 / compileSdk 37.1
- 构建工具链：AGP 9.4.1 / Kotlin 2.4.20 / Gradle 9.6.0 / JDK 25 / Compose 1.13.0

## 上游项目与许可

- **COUI-Kit 17.0.2**（MPL-2.0）：https://github.com/ItosEO/COUI-Kit/tree/v17.0.2
- **Jetpack Compose / AndroidX**（Apache-2.0）、**Kotlin / kotlinx.coroutines**（Apache-2.0）
- **ML Kit Text Recognition v2**（ML Kit Terms of Service，非开源）及由它带入的 Google Play services 组件
- **ECDICT**（MIT，Copyright © 2025 Linwei）：https://github.com/skywind3000/ECDICT
- **wordfreq**（词频数据 CC-BY-SA 4.0；代码另附 AI 使用限制）：https://github.com/rspeer/wordfreq

完整版权声明、修改说明、许可链接和许可全文见 [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md) 与 [`licenses/`](licenses/)。`v0.6.0` 的 COUI-Kit 对应源码包也作为 Release 附件提供。

## 批量多图

- “从相册选择”用系统多选照片入口一次选多张（`PickMultipleVisualMedia(20)`）；“拍照”用系统相机拍一张（`TakePicture`），照片写入 `cacheDir/camera/` 并通过 FileProvider 交给相机。两种来源都先进入“已选照片”队列。
- Android 系统多选返回顺序可能不等于点击顺序，所以队列里可以点 ↑↓ 调整；点“开始处理”后的顺序就是最终竖排顺序。
- 每张单独 OCR、选词、画圈、生成自己的底部词表。
- 最终每张结果保存为 `cacheDir/batch/result_XXX.jpg` 高清文件，界面只显示缩到 800px 宽的预览，避免多图占用过多内存。
- “保存全部到相册 / 分享全部”按结果顺序输出高清 JPG；保存到 `Pictures/圈词翻译`，文件名带序号。
- 界面底部固定显示署名：`本软件由光彩熠熠丶DSH制作`（不写入保存的图片）。

## 词汇水平

- `初中（中考）`：保持现有初中难度规则（`zipf <= 5.2`，中考标签加权）。
- `高中（高考）`：优先高考（`gk`）词表里的词；不够 12 个时用相邻难度补齐。
- `四级（CET-4）`：优先四级（`cet4`）词表；不够补齐。
- `六级（CET-6）`：优先六级（`cet6`）词表；不够补齐。
- 水平在点击“开始处理”时生效；若已有结果再切换水平，结果会保留，重新处理后才按新水平出图。

## 选词数量与重新生成

- 每张图选词数量用界面上的 `- / +` 调整，范围 1~30，默认 12。
- 数量在点击“开始处理”时生效；实际选出的词可能少于目标值（候选词不够时）。
- ViewModel 保存最近一次处理的原始照片 URI（`lastBatchUris`），不保存处理后的图片 URI。
- “用原图重新生成”会用最近的原始照片、当前词汇水平和当前选词数量重新 OCR/选词/渲染。

## 选词规则（初中标准）

- `zipf <= 5.2`；越小越生僻；过常见词先筛掉
- 长度至少 4 个字母；纯字母、词典里能查到（含词形变化）
- 跳过星期、月份、常见地名，以及 4 字母且无考试标签的疑似噪声
- 标签加权：`zk 0.3 / gk 0.45 / cet4 0.2 / cet6 0.45 / ky 0.2 / toefl 0.12 / ielts 0.12 / gre 0.2`
- 按“词频生僻度 + BNC/FRQ 排名 + 词长 + 考试标签”打分
- 同一个词（按词条 base）只保留一个；默认取 12 个，可在界面上 1~30 调整
- 短标签取词典第一义（≤6 字）；底部释义取第一词性前 3 个义项 + 第二词性前 2 个义项

## 为 AI 预留的接口

`WordEngine.kt`：

- `WordEngine.collectCandidates(tokens)`：只做 OCR 清洗、词典过滤、打分、去重，返回 `List<WordCandidate>`。每个候选带 `display`、`base`、`box`、`lineText`（所在行上下文）、`entry`（词典信息）、`score`。
- `WordPicker`：选词策略接口：`suspend fun pick(engine, candidates, wordCount): List<Pick>`。
- `RuleWordPicker`：目前默认的离线规则实现，直接调用 `engine.rulePick(candidates, wordCount)`。

接 AI 时：

1. 实现 `AiWordPicker : WordPicker`。
2. 在 `pick()` 里把 `candidates` 的 `display / lineText / entry.zh / tag / zipf / score` 做成提示词，调用在线或本地模型。
3. 解析模型返回的单词 + 短标签 + 完整释义，构造 `Pick`。
4. 网络失败或模型返回不合法时，回退 `engine.rulePick(candidates, wordCount)`。
5. 在 `MainViewModel` 把 `private var picker: WordPicker = RuleWordPicker` 换成 AI 实现。
6. 如果使用网络 API，需要加网络库/API Key 配置；当前 ML Kit 已经给 APK 合并了 INTERNET 权限，但没有网络请求代码。

渲染器 `Renderer.render()` 会自动按位置排序，不依赖 picker 的返回顺序；底部词表按位置排列。

## 构建

手机是 Android arm64，Android SDK 的官方 build-tools 是 x86_64，所以用 qemu 跑官方 aapt2（已升级到 build-tools 37.0.0）：

```sh
# 已装：JDK25、Android SDK 37.1、build-tools 37.0.0、Gradle 9.6.0
# 已装 qemu-user-static，x86_64 libc/libgcc 在 /opt/x86_64-sysroot
# /opt/qemu-aapt2/aapt2 是包装脚本；gradle.properties 用
# android.aapt2FromMavenOverride=/opt/qemu-aapt2/aapt2 指向它

export JAVA_HOME=/usr/lib/jvm/java-25-openjdk-arm64
export ANDROID_HOME=/opt/android-sdk
export ANDROID_SDK_ROOT=/opt/android-sdk
export PATH="$JAVA_HOME/bin:/opt/gradle-9.6.0/bin:$PATH"
gradle --no-daemon :app:assembleDebug
```

输出：`app/build/outputs/apk/debug/app-debug.apk`。

## 已知限制（MVP）

- 纯离线词典版：不会做语境消歧，多义词可能取到词典第一义（例如 `mobile` 可能显示“移动的”）。
- 自动转正按 EXIF 方向；没有 EXIF 的侧拍/倒置截图不会自动转。
- 应用现在 minSdk 31（Android 12+），因为 COUI-Kit 的 AAR 要求 minSdk 31；请用 Android 12 或更高版本的手机安装。
- 拍照调用系统相机，不申请相机权限；相机拍的原图保留在应用缓存中，清理应用缓存会丢失这些原图，但已处理结果不受影响。
- 目前是 debug 签名；APK 里带有 ML Kit 合并的 INTERNET / ACCESS_NETWORK_STATE 权限，但应用自身没有联网逻辑。
- 初次使用会把 9MB 的 `ecdict.db` 从 assets 复制到私有目录。
