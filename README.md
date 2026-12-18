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

PR 构建使用临时签名。手动运行 Actions 工作流生成 APK，使用 KEYSTORE_B64、KEYSTORE_PASSWORD、KEY_ALIAS、KEY_PASSWORD 四项仓库密钥保持签名一致。没有配置密钥时使用临时签名，无法覆盖安装不同签名的旧版。

实机回归请在测试设备上核对模块加载、自动更新开关、手动检查更新、后台 Wi-Fi 下载和停用恢复。安装与重启路径仅在可恢复的测试设备上验证。策略单测不覆盖真实 ROM 的方法签名和调用链。
