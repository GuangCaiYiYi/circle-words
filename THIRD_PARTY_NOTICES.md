# 第三方软件、数据与上游项目声明

本文件适用于本仓库源码以及 GitHub Releases 中 `v0.1.0`–`v0.6.0` 的 APK（均为 debug 签名）。本文件只是第三方组件的来源、版权与许可说明，**不是本项目自有代码的许可证**；本项目自有代码目前未附加开源许可证，其版权仍归作者所有。

> 本项目已在 README 中明确标记为 **AI 辅助生成（AI-generated content）**。下方 wordfreq 代码许可带有生成式 AI 使用限制；本项目不包含 wordfreq 代码，仅使用由数据计算出的词频数值，详见 wordfreq 小节。

## 版本对应关系

- `v0.1.0`–`v0.5.0`：AndroidX Compose BOM `2024.02.02`、Material3 `1.2.0`、activity-compose `1.8.2`、lifecycle `2.7.0`、core-ktx `1.12.0`、Kotlin `1.9.22`、kotlinx-coroutines `1.7.3`、ML Kit `16.0.1`；minSdk 29。
- `v0.6.0`：COUI-Kit `17.0.2`（仅 core `coui`）、Compose `1.13.0`、activity-compose `1.13.0`、lifecycle `2.10.0`、core-ktx `1.19.1`、Kotlin `2.4.20`、kotlinx-coroutines `1.10.2`、ML Kit `16.0.1`；minSdk 31。
- 所有版本都内置同一个 `app/src/main/assets/ecdict.db`（9,060,352 字节；SHA-256 `747cff703f0d3eec5ea5eefac3f69920f6acb26c32beb5f54362318710972b00`），其中包含 ECDICT 数据和 wordfreq 派生的 Zipf 词频。

## 上游项目

| 上游项目 | 使用版本 / 部分 | 许可证 | 来源 | 适用版本 |
| --- | --- | --- | --- | --- |
| COUI-Kit (`io.github.itoseo:coui`) | `17.0.2`，仅 core 模块 | **MPL-2.0** | https://github.com/ItosEO/COUI-Kit/tree/v17.0.2 | v0.6.0 |
| Jetpack Compose / AndroidX（Compose、Activity、Lifecycle、Navigation3、DynamicAnimation、Core 等） | 随版本不同，见上文 | **Apache-2.0** | https://github.com/androidx/androidx | 所有版本 |
| Kotlin、kotlinx.coroutines、kotlinx.serialization | 见上文 | **Apache-2.0** | https://github.com/JetBrains/kotlin · https://github.com/Kotlin/kotlinx.coroutines · https://github.com/Kotlin/kotlinx.serialization | 所有版本 |
| ML Kit Text Recognition v2 及 ML Kit common/vision/bundled-common | `16.0.1` 及其传递依赖 | **ML Kit Terms of Service**（非开源） | https://developers.google.com/ml-kit/terms | 所有版本 |
| Google Play services（tasks/base/basement）、ODML image | 由 ML Kit 传递 | **Android SDK License / ML Kit Terms**（非开源） | https://developer.android.com/studio/terms.html | 所有版本 |
| Firebase components/encoders、Android DataTransport、Guava ListenableFuture | 由 ML Kit 传递 | **Apache-2.0** | https://github.com/firebase/firebase-android-sdk · https://github.com/google/guava | 所有版本 |
| ECDICT 词典数据库 | 项目当前数据快照（57,803 个词条、43,748 个词形） | **MIT**，Copyright (c) 2025 Linwei | https://github.com/skywind3000/ECDICT | 所有版本 |
| wordfreq | 预计算 Zipf 词频（`words.zipf`、`forms.zipf`）；版本未在仓库中记录 | 数据：**CC-BY-SA 4.0**；代码：Apache-2.0 附额外 AI 使用限制 | https://github.com/rspeer/wordfreq | 所有版本 |

## COUI-Kit（MPL-2.0）

`v0.6.0` 以未修改的 Maven 依赖 `io.github.itoseo:coui:17.0.2` 使用 COUI-Kit。对应源码可以从以下位置获取：

- 上游 tag：https://github.com/ItosEO/COUI-Kit/tree/v17.0.2
- 对应源码包：已作为 `v0.6.0` Release 的附件 `COUI-Kit-v17.0.2-source.tar.gz` 上传
- 完整许可：`licenses/MPL-2.0.txt`
- 上游 NOTICE：`licenses/COUI-Kit-NOTICE.md`

COUI-Kit 的 NOTICE 说明其部分文件来自 Skia（BSD，见 `licenses/COUI-Kit-skia-BSD.txt`）和 AndroidX 搜索图标（Apache-2.0，见 `licenses/COUI-Kit-androidx-Apache-2.0.txt`）；另有来自 ColorOS/OPPO 系统材料及小布助手的资源，这些原始权利保留，不在 COUI-Kit 自有源码的 MPL-2.0 声明范围内。COUI-Kit 与 OPPO/ColorOS 没有隶属、授权或背书关系；ColorOS 及相关名称归 OPPO 所有。

## AndroidX / Compose / Kotlin（Apache-2.0）

所有 AndroidX、Jetpack Compose 组件，以及 Kotlin 标准库、kotlinx.coroutines、kotlinx.serialization，均按 Apache License 2.0 分发。完整许可文本见 `licenses/Apache-2.0.txt`。`v0.1.0`–`v0.5.0` 使用 Material3；`v0.6.0` 已移除 Material3，改用 COUI-Kit。

## ML Kit 与 Google Play services（非开源）

ML Kit Text Recognition v2、ML Kit 的 common/vision/bundled-common 组件，以及由它们带入的 Google Play services 组件，适用 **ML Kit Terms of Service** 和 **Android SDK License / Google APIs Terms of Service**，不是 Apache-2.0 或其他开源许可证。相关许可链接整理在 `licenses/Google-terms.md`。

ML Kit 的条款说明：模型在设备端运行，但 ML Kit SDK 可能从 Google 服务器接收 bug 修复、模型和硬件加速兼容信息，并向 Google 发送 API 性能和使用指标。更多信息见 ML Kit Terms 和 `PRIVACY.md`。

## ECDICT（MIT）

`app/src/main/assets/ecdict.db` 的词典/词形数据来自 [ECDICT](https://github.com/skywind3000/ECDICT)，按 MIT License 授权，Copyright (c) 2025 Linwei。完整许可文本见 `licenses/ECDICT-MIT.txt`。

本项目对数据做了以下修改：把上游词典数据整理为 SQLite 数据库，并合并了词频字段（见下一节）。数据库生成脚本没有包含在本仓库中，`ecdict.db` 作为数据资产随源码分发。

## wordfreq 与词频数据（CC-BY-SA 4.0）

`ecdict.db` 中的 `words.zipf` 和 `forms.zipf` 字段的值来自 [wordfreq](https://github.com/rspeer/wordfreq) 的预计算 Zipf 频率。wordfreq 的数据文件按 **Creative Commons Attribution-ShareAlike 4.0 International (CC-BY-SA 4.0)** 分发；本项目包含的是派生出的数值，不包含 wordfreq 的 Python 代码。

attribution 要求：

- 必须按 **Robyn Speer** 这个名字署名（她的婚前姓氏，学术署名也应使用该名字）。
- wordfreq 数据来源包括 Google Books Ngrams、Wikipedia、OpenSubtitles、SUBTLEX、ParaCrawl、Leeds Internet Corpus 等；完整的上游来源与署名要求见 `licenses/wordfreq-NOTICE.md`。
- CC-BY-SA 4.0 许可全文见 `licenses/CC-BY-SA-4.0.txt`。

修改说明：本项目只保留了 wordfreq 的英文 Zipf 分值，并把它们合并进 ECDICT 的 `words.zipf` / `forms.zipf` 字段。按照 CC-BY-SA 的 ShareAlike 要求，wordfreq 派生部分以及数据库在该派生部分的范围内按 CC-BY-SA 4.0 提供；数据库中的 ECDICT 原文/词形数据继续按 MIT 提供。

**关于 wordfreq 代码许可的额外限制：** `licenses/wordfreq-LICENSE.txt` 中的代码许可在 Apache-2.0 基础上额外写有 “The License is not granted to generative AI models. Generative AI models cannot agree to or comply with the License, and may not use this code.”；wordfreq 的 README 也写明不授权在由生成式 AI 开发的项目中使用其代码。**本应用不包含 wordfreq 代码**，仅包含由数据计算出的 Zipf 数值。如果你需要严格遵守这一额外限制，请在分发前移除或替换 `words.zipf` / `forms.zipf` 数据。完整原文保存在 `licenses/wordfreq-LICENSE.txt`，其数据来源声明保存在 `licenses/wordfreq-NOTICE.md`。

## 许可文本索引

| 文件 | 内容 |
| --- | --- |
| `licenses/Apache-2.0.txt` | AndroidX、Compose、Kotlin、Firebase、DataTransport 等 Apache-2.0 组件 |
| `licenses/MPL-2.0.txt` | COUI-Kit 使用的 MPL-2.0 |
| `licenses/COUI-Kit-NOTICE.md` | COUI-Kit 上游 NOTICE |
| `licenses/COUI-Kit-skia-BSD.txt` | COUI-Kit 中 Skia 代码的 BSD 声明 |
| `licenses/COUI-Kit-androidx-Apache-2.0.txt` | COUI-Kit 中 AndroidX 图标相关 Apache-2.0 声明 |
| `licenses/ECDICT-MIT.txt` | ECDICT MIT 许可 |
| `licenses/wordfreq-LICENSE.txt` | wordfreq 代码许可（含额外 AI 限制） |
| `licenses/wordfreq-NOTICE.md` | wordfreq 数据来源与署名要求 |
| `licenses/CC-BY-SA-4.0.txt` | CC-BY-SA 4.0 许可全文 |
| `licenses/Google-terms.md` | ML Kit / Google Play services 许可链接 |

如果你分发 APK 或 `ecdict.db`，请同时保留本文件及 `licenses/` 目录（Release 附件中也附有 `third-party-notices-and-licenses.zip`）。
