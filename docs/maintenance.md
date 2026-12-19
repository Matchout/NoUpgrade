# 维护与适配

## 从哪里开始

Java 源码位于 [com.example.updaterblock](../app/src/main/java/com/example/updaterblock)。所有 Hook 共用一次注册过程的类加载器和统计信息。

| 文件 | 职责 |
| --- | --- |
| MainModule.java | LSPosed 生命周期、包名与主进程检查、按顺序安装各组 Hook |
| HookRegistry.java | 从宿主加载类、注册保护模式 Hook、记录成功及缺失项 |
| CoreHooks.java | 绑定入口及实际执行方法，调用授权策略 |
| UpdatePolicy.java | 识别点击调用栈，隔离线程和操作类型，在 finally 中恢复授权 |
| SettingsHooks.java | 强制关闭自动下载，处理系统设置读写 |
| PreferenceHooks.java | 找到 V0 开关，拒绝更改和点击，安装监听器 |
| HostReflection.java | 查找宿主字段和方法，处理缺失或调用失败 |

修改入口类、目标包名或 Xposed API 时，同步核对 [Xposed 元数据](../app/src/main/resources/META-INF/xposed) 和 [APK 校验](../scripts/ci/verify_apk.py)。模块包名和签名决定能否覆盖安装。

## 系统更新 9.7.5 的映射基线

| 类 | 手动入口 | 执行点或用途 |
| --- | --- | --- |
| K | P0 | F5 下载，要求同一 UpdateInfo 实例 |
| K | c1、Z0、T | R3、O3、P3 安装，Z0 和 T 还会在入口拒绝非手动请求 |
| K | e0 | F4 重启 |
| Application、K、q0.v | — | onCreate、z0、b、s 控制自动下载 |
| F、F$a | — | j2、v3、c、e、onServiceConnected 处理开关 |

适配新版时先核对类名、参数顺序、返回值、字段 V0 和监听器 D0，再改对应 Hook。已测试版本的注册基线为核心 10 个、设置 4 个、界面 5 个。不要仅依赖总数判断拦截有效性。

## 验证清单

1. 用 JDK 21 运行 `bash tests/run.sh`。更改授权条件时为允许和拒绝两条路径补用例。反射测试覆盖父类方法、缺失属性和调用异常。
2. 提交 PR 后检查 [工作流](../.github/workflows/main.yml)。[scripts/ci](../scripts/ci) 分别准备 SDK 和 Gradle、签名、验证 APK。PR 使用 [临时密钥](../tests/test-signing.cjs)，不发布安装包。
3. 在测试设备重启系统更新进程，查看 UpdaterBlock 标记，检查 CORE、MISS 和 HOOK 汇总。设置页开关可能可以点击，离开并返回后仍应关闭。日志里的 setEnabled=false 表示反射调用失败。
4. 核对手动检查更新、后台 WLAN 下载、切换设置页以及停用后恢复。记录系统更新版本、操作时间和脱敏日志。没有可用更新时，标记实际下载、安装与重启为未验证。
5. 在可恢复的设备上验证授权生命周期，特别留意异步手动请求被拒绝。发布前按[签名指南](signing.md)核对指纹，并检查版本号递增。
