# 版本记录

> 本项目在 README 中标记为 **AI 辅助生成**：代码、界面与文档由 AI 编程助手生成，作者提出需求、做出选择并负责测试与发布。
>
> 当前仓库 `main` 源码对应 **v0.6.0**。`v0.1.0`–`v0.5.0` 只保留了 APK，早期版本的源码快照没有保留。

## 下载

所有发布包在 [GitHub Releases](https://github.com/GuangCaiYiYi/circle-words/releases)。

| 版本 | 构建日期 | 主要变化 | APK |
| --- | --- | --- | --- |
| [v0.1.0](https://github.com/GuangCaiYiYi/circle-words/releases/tag/v0.1.0) | 2026-12-27 | 初始 MVP：单图 OCR、离线选词、红圈标签、底部词表、保存/分享 | [APK](https://github.com/GuangCaiYiYi/circle-words/releases/download/v0.1.0/CircleWords-v0.1.0-debug.apk) |
| [v0.2.0](https://github.com/GuangCaiYiYi/circle-words/releases/tag/v0.2.0) | 2026-12-27 | 可见功能同 v0.1.0；拆出 `WordPicker` 选词策略接口，为 AI 接入预留 | [APK](https://github.com/GuangCaiYiYi/circle-words/releases/download/v0.2.0/CircleWords-v0.2.0-debug.apk) |
| [v0.3.0](https://github.com/GuangCaiYiYi/circle-words/releases/tag/v0.3.0) | 2026-12-27 | 批量最多 20 张、队列 ↑↓、结果竖排、按序保存/分享、词汇水平、固定署名 | [APK](https://github.com/GuangCaiYiYi/circle-words/releases/download/v0.3.0/CircleWords-v0.3.0-debug.apk) |
| [v0.4.0](https://github.com/GuangCaiYiYi/circle-words/releases/tag/v0.4.0) | 2026-12-27 | 每张 1~30 词（默认 12）；“用原图重新生成” | [APK](https://github.com/GuangCaiYiYi/circle-words/releases/download/v0.4.0/CircleWords-v0.4.0-debug.apk) |
| [v0.5.0](https://github.com/GuangCaiYiYi/circle-words/releases/tag/v0.5.0) | 2026-12-27 | 仿 COUI 凝光界面（未引入库），已废弃 | [APK](https://github.com/GuangCaiYiYi/circle-words/releases/download/v0.5.0/CircleWords-v0.5.0-debug.apk) |
| [v0.6.0](https://github.com/GuangCaiYiYi/circle-words/releases/tag/v0.6.0) | 2026-12-27 | 正式接入 COUI-Kit 17.0.2；相册多选 + 拍照；minSdk 31 | [APK](https://github.com/GuangCaiYiYi/circle-words/releases/download/v0.6.0/CircleWords-v0.6.0-debug.apk) |

各版本的详细说明、SHA-256、minSdk 和上游许可信息见 `docs/releases/` 中的同名文件。

## 许可

- 第三方组件、数据来源与修改说明：[THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)
- 完整许可文本与 COUI-Kit NOTICE：[licenses/](licenses/)
- 隐私说明：[PRIVACY.md](PRIVACY.md)
- `v0.6.0` 的 COUI-Kit 对应源码包作为该版本 Release 附件提供（`COUI-Kit-v17.0.2-source.tar.gz`）。

本项目自有代码目前未附加开源许可证；第三方组件的许可不代表本项目自有代码的许可。
