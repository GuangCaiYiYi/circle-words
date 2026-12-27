# 隐私说明

本应用“圈词翻译”（`com.dsh.circlewords`）处理照片和文字时，主要逻辑在设备本地完成。

## 照片与处理

- 照片来自系统的照片选择器或系统相机。应用只访问你选中的图片；相机拍摄会通过系统相机应用写入应用缓存。
- 图片的 OCR、选词和画圈处理在设备本地进行。本应用自身没有把图片上传到开发者服务器的功能，也没有账号系统。
- 处理结果保存在应用缓存中；只有你点击“保存到相册”时，才会写入 `Pictures/圈词翻译`；分享时使用 Android 系统分享面板。

## 离线数据

- 选词使用的 ECDICT 词典和预计算词频数据随 APK 一起打包，不依赖联网查询。
- 相册/相机导入的原始照片会保留在应用缓存中，供“用原图重新生成”和一次处理使用。

## ML Kit 与 Google

- OCR 使用 Google ML Kit Text Recognition v2。ML Kit 在设备端处理图片，但按照其条款，SDK 可能向 Google 发送 API 性能和使用指标，并可能联系 Google 服务器获取 bug 修复、模型和硬件加速兼容信息。
- 应用因 ML Kit 合并了 `INTERNET` 和 `ACCESS_NETWORK_STATE` 权限；应用自身的代码没有发起网络请求。
- 相关条款：
  - ML Kit Terms of Service: https://developers.google.com/ml-kit/terms
  - Google APIs Terms of Service: https://developers.google.com/terms
  - Google 隐私政策: https://policies.google.com/privacy
  - ML Kit Android 数据披露: https://developers.google.com/ml-kit/android-data-disclosure

## 相机权限

应用使用系统相机的 `ACTION_IMAGE_CAPTURE`（`TakePicture`）并自行声明了相机 Intent 查询；应用本身没有声明 `CAMERA` 权限，也不直接访问相机硬件。

## 第三方许可

第三方组件、数据来源和许可证见 `THIRD_PARTY_NOTICES.md` 与 `licenses/`。
