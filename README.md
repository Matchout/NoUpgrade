# NoUpgrade

面向 com.android.updater 主进程的 LSPosed API 102 模块。沿用系统更新 9.7.5 的私有方法映射，其他版本可能不兼容。没有桌面入口、配置广播或探针模式。升级后旧版配置值不再生效。

## 使用与恢复

1. 安装签名一致的 APK，在 LSPosed 启用模块，作用域选择系统更新。
2. 重启系统更新进程，查看 UpdaterBlock 日志。出现 [CORE] incomplete protection 或 MISS 时，请检查宿主版本和缺失方法。注册成功也不能保证覆盖所有更新路径。
3. 如需恢复正常更新，停用模块并重启系统更新进程，再手动恢复自动更新开关。模块会尝试把 Settings.Secure 中的 auto_download 和 auto_update 写为 0，停用不会还原原值。定期检查系统安全更新。

## 拦截范围

- 下载、安装、重启分别检查。仅在同 UID、无 Binder 事务且能识别系统更新点击回调的同步入口内放行。下载还要求同一个 UpdateInfo 对象。WLAN 偏好不授予权限。
- 调用栈是启发式判断，程序模拟点击也可能被识别为手动操作。异步、跨进程、重建对象或混淆后的手动操作可能被拦截。手动操作受阻时可按上面的步骤暂时停用。
- 仅覆盖已匹配的主进程方法。其他进程、已安排的系统任务和厂商不同版本的路径不在保证范围内。

## 构建与验证

使用 JDK 21 运行 `bash tests/run.sh`。Android 工程使用 Gradle 9.5.0、SDK 37.0 和 Build Tools 37.0.0，本地可运行 `gradle :app:assembleDebug`。

## 一次性配置固定签名

1. 下载 [NoUpgrade-signing.html](tools/NoUpgrade-signing.html)（在 GitHub 文件页选择 Download raw file），在可信设备的 Chrome 或 Edge 中离线打开。只生成一次。
2. 下载私钥备份并放入加密存储，另存证书 SHA-256。备份是未加密的 PKCS#8 私钥与 X.509 证书，分别使用 Base64 编码，以冒号分隔。不要提交、分享或截图密钥。
3. 在仓库 Settings → Secrets and variables → Actions → New repository secret 新建 `NOUPGRADE_SIGNING`，粘贴完整备份内容。清空剪贴板并关闭生成页。恢复时使用同一份备份。
4. 在 Actions 手动运行 main 分支工作流，核对构建摘要中的证书 SHA-256 与备份时记录的一致，再下载 APK。首次从临时签名切换需卸载旧版。后续保留原密钥、包名，并使用更高的 versionCode 即可覆盖。

手动构建缺少签名时会失败。PR 仅以一次性测试密钥验证 APK，不上传产物。本地 assembleRelease 生成未签名 APK。请只在可信代码上运行签名工作流。

实机回归请在测试设备上核对模块加载、自动更新开关、手动检查更新、后台 Wi-Fi 下载和停用恢复。安装与重启路径仅在可恢复的测试设备上验证。策略单测不覆盖真实 ROM 的方法签名和调用链。
