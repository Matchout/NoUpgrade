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

## 项目导航

| 任务 | 入口 |
| --- | --- |
| 调整下载、安装和重启策略 | [UpdatePolicy.java](app/src/main/java/com/example/updaterblock/UpdatePolicy.java) |
| 适配新版系统更新 | [Hook 映射及回归测试](docs/maintenance.md) |
| 配置固定签名或恢复备份 | [签名指南](docs/signing.md) |
| 构建可覆盖安装的 APK | [Actions 工作流](https://github.com/Matchout/NoUpgrade/actions/workflows/main.yml) |

## 开发与构建

使用 JDK 21 运行 `bash tests/run.sh`。Android 工程使用 Gradle 9.5.0、SDK 37.0 和 Build Tools 37.0.0，本地可运行 `gradle :app:assembleDebug`。

正式包由 Actions 手动构建。下载构建产物后解压安装 `app-release.apk`。首次从随机签名版本切换时需要卸载旧版。
