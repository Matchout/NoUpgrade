# 固定签名与覆盖安装

已配置过的仓库可直接运行工作流。切勿为日常升级重新生成密钥。

## 首次配置


1. 下载 [NoUpgrade-signing.html](../tools/NoUpgrade-signing.html)（在 GitHub 文件页选择 Download raw file），在可信设备的 Chrome 或 Edge 中离线打开。只生成一次。
2. 下载私钥备份并放入加密存储，另存证书 SHA-256。备份是未加密的 PKCS#8 私钥与 X.509 证书，分别使用 Base64 编码，以冒号分隔。不要提交、分享或截图密钥。
3. 在仓库 Settings → Secrets and variables → Actions → New repository secret 新建 `NOUPGRADE_SIGNING`，粘贴完整备份内容。清空剪贴板并关闭生成页。恢复时使用同一份备份。
4. 在 Actions 手动运行 main 分支工作流，核对构建摘要中的证书 SHA-256 与备份时记录的一致，再下载 APK。首次从临时签名切换需卸载旧版。后续保留原密钥、包名，并使用更高的 versionCode 即可覆盖。

手动构建缺少签名时会失败。PR 仅以一次性测试密钥验证 APK，不上传产物。本地 assembleRelease 生成未签名 APK。请只在可信代码上运行签名工作流。
