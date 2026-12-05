![PermissionLens](docs/banner.png)

<div align="center">

# 权限鉴视 · PermissionLens

**看清每个应用在前台 / 后台用过什么权限，并能一键授予、仅前台、拒绝或恢复默认。**

**纯 Java · 原生 View · Material 3 · 不申请网络权限**

[![Release](https://img.shields.io/github/v/release/H-9W/PermissionLens?label=Release&color=2ea043&style=flat-square)](https://github.com/H-9W/PermissionLens/releases/latest)
[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white&style=flat-square)](#)
[![Java](https://img.shields.io/badge/Java-17-orange?logo=openjdk&logoColor=white&style=flat-square)](#)
[![Material 3](https://img.shields.io/badge/UI-Material%203-6750A4?style=flat-square)](#)
[![No Network](https://img.shields.io/badge/Network-none-critical?style=flat-square)](#隐私承诺)
[![License](https://img.shields.io/badge/License-MIT-blue?style=flat-square)](LICENSE)

[![下载最新版 APK](https://img.shields.io/badge/⬇%20下载-最新版%20APK-2ea043?style=for-the-badge&logo=android&logoColor=white)](https://github.com/H-9W/PermissionLens/releases/latest)

</div>

---

## 界面预览

<table>
<tr>
<td align="center"><img src="docs/screenshots/01-apps.png" width="230"><br><b>应用列表</b><br><sub>搜索 · 应用 / 系统 / 敏感标签筛选</sub></td>
<td align="center"><img src="docs/screenshots/04-timeline.png" width="230"><br><b>实时时间轴</b><br><sub>时间 · 应用 · 权限 · 前台/后台 · 允许/拒绝</sub></td>
<td align="center"><img src="docs/screenshots/06-app-detail.png" width="230"><br><b>应用详情</b><br><sub>权限清单 + 中文说明 + 状态徽标</sub></td>
</tr>
<tr>
<td align="center"><img src="docs/screenshots/09-control-sheet.png" width="230"><br><b>一键管控</b><br><sub>允许 / 仅前台 / 拒绝 / 恢复默认</sub></td>
<td align="center"><img src="docs/screenshots/05-permission-summary.png" width="230"><br><b>权限汇总</b><br><sub>按权限维度看调用次数与来源</sub></td>
<td align="center"><img src="docs/screenshots/11-overlay.png" width="230"><br><b>悬浮窗</b><br><sub>在其他应用里看到当前应用的权限调用</sub></td>
</tr>
</table>

<details>
<summary><b>展开全部 15 张界面截图</b></summary>

<table>
<tr>
<td align="center"><img src="docs/screenshots/02-settings.png" width="200"><br><sub>设置页</sub></td>
<td align="center"><img src="docs/screenshots/03-settings-top.png" width="200"><br><sub>授权通道</sub></td>
<td align="center"><img src="docs/screenshots/07-device-guide.png" width="200"><br><sub>手机适配指引</sub></td>
<td align="center"><img src="docs/screenshots/08-quick-switch.png" width="200"><br><sub>快速切页</sub></td>
</tr>
<tr>
<td align="center"><img src="docs/screenshots/10-control-applied.png" width="200"><br><sub>管控生效</sub></td>
<td align="center"><img src="docs/screenshots/12-overlay-only.png" width="200"><br><sub>仅开悬浮窗</sub></td>
<td align="center"><img src="docs/screenshots/13-changelog.png" width="200"><br><sub>版本历史</sub></td>
<td align="center"><img src="docs/screenshots/14-overlay-follow.png" width="200"><br><sub>浮窗跟随当前应用</sub></td>
</tr>
</table>

</details>

## 它解决什么问题

系统自带的权限管理只告诉你“**授没授权**”，不告诉你“**谁在什么时间、前台还是后台、真的用过**”。
权限鉴视把系统里那份只对开发者可见的 AppOps 记录翻译成人话：一条一条列出来，并且**允许你当场改掉**。

- 想知道某个 App 有没有在你睡着时读剪贴板、定位、相机 —— 打开「实时」页按时间翻。
- 想收紧某个 App 的相机权限、但不想完全禁掉 —— 设成「仅前台」，切后台就失效。
- 想确认某个权限到底被哪些 App 用过 —— 看「权限」页的汇总。

## 核心功能

| | |
| --- | --- |
| **全量应用清单**<br>系统应用与第三方应用一起列出，支持按名称 / 包名搜索，以及「全部 / 用户应用 / 系统应用 / 敏感权限 / 用过权限」筛选。 | **实时权限时间轴**<br>逐条显示时间、应用、权限、前后台、允许或拒绝；1/2/3/5/10 秒刷新间隔可调，可暂停，点条目可复制原始记录。 |
| **应用详情与权限清单**<br>按分组排列，中文权限名 + 用途说明 + 来源 + 最近使用时间 + 状态徽标（已授予 / 仅前台 / 已拒绝 / 系统固定 / 未申请）。 | **一键管控**<br>底部弹窗选择「允许 / 仅前台允许 / 拒绝 / 恢复系统默认」，每次改动都写本地管控日志。 |
| **权限维度汇总**<br>某项权限被调用多少次、今日多少次、前台后台各多少、主要来自哪些应用。 | **悬浮窗 + 常驻通知**<br>在别的应用里也能看到当前应用最近一次敏感调用，可拖动、点击收成小球。 |
| **记录导出**<br>CSV / JSON，写到手机「下载 / 权限鉴视」。 | **手机适配指引**<br>小米 / Redmi、OPPO / 一加、vivo / iQOO 的自启动、后台限制、应用列表权限，一键跳到对应开关。 |

## 双通道

应用本身能装、能开、能看界面；但要读**全量应用清单**和**实时权限记录**，需要一个高权限通道。两者任选其一，也可以都开。

| 通道 | 身份 | 前提 |
| --- | --- | --- |
| **Root** | `su -c`，uid=0 | KernelSU（已实测）/ Magisk |
| **Shizuku** | shell，uid=2000 | Shizuku 服务已启动（无线调试或 Root 拉起） |

自动模式先试 Root，失败再试 Shizuku；连接状态变化会实时广播到界面。

## 工作原理

全部数据来自系统自带命令，没有自建守护进程：

```bash
pm list packages -U -f     # 应用清单兜底（ROM 限制 getInstalledPackages 时）
dumpsys package <包名>      # 权限授予状态（runtime / install permissions）
appops get <包名>           # 单应用的 AppOps 模式
dumpsys appops             # 全量状态转储：每条 Access/Reject/Ignore 都带时间戳与 top/fg/bg 标记
```

监控服务作为前台服务常驻，按设定间隔单线程采集 → 解析 → 增量入库（首次回填 24 小时），事件靠唯一指纹幂等去重。

## 项目结构

```text
权限鉴视/
├── 应用/
│   ├── src/main/
│   │   ├── java/com/jianji/permissionlens/
│   │   │   ├── 界面/      主界面、四个页签、应用详情、适配器、管控底部弹窗
│   │   │   ├── 服务/      前台监控服务、通知工厂、悬浮窗管理器、开机接收器
│   │   │   ├── 采集/      应用扫描器、权限状态读取器、权限操作读取器、历史解析器
│   │   │   ├── 壳层/      Root / Shizuku 通道、通道网关、进程执行器、命令守卫
│   │   │   ├── 存储/      SQLite 助手 + 应用 / 权限 / 事件 / 管控日志四个数据器
│   │   │   ├── 模型/      应用信息、权限条目、权限事件、权限汇总、管控记录
│   │   │   └── 工具/      偏好、图标缓存、系统适配、表格导出、界面工具
│   │   └── res/           布局、drawable、Material 3 主题、底部导航菜单
│   └── build.gradle
├── docs/                  头图与界面截图
├── gradle/wrapper/        Gradle 8.14.3
├── 设计说明.md             架构、数据来源、界面规范、降级策略
├── 使用说明.md             安装、授权、四个页签、常见问题
├── build.gradle
├── settings.gradle
└── gradle.properties
```

> 这个工程的代码是**全中文命名**的：类名、方法名、字段名、布局文件、drawable、数据库表名列名都用中文（包名与资源目录名除外，那是构建系统硬约束）。看源码不需要查词汇表。

## 快速开始

**1. 装上应用** —— 到 [Releases](https://github.com/H-9W/PermissionLens/releases/latest) 下载最新 `PermissionLens-*.apk` 安装；或 `adb install -r PermissionLens-1.0.apk`。

**2. 给一个通道** —— Root 管理器里把「权限鉴视」加进超级用户；或安装 Shizuku 后点「设置 → 请求 Shizuku 授权」。状态显示「已连接：Root / Shizuku」即可。

**3. 打开监控** —— 「设置 → 开始实时监控」，然后回「实时」页按时间看记录；想改权限就进「应用」页点开某个应用，在权限右侧点「管控」。

完整步骤与常见问题见 [使用说明.md](使用说明.md)，架构与实现细节见 [设计说明.md](设计说明.md)。

## 自行构建

```powershell
# 依赖：JDK 17、Android SDK（compileSdk 36）
# local.properties 里写 sdk.dir=<你的 Android SDK 路径>
.\gradlew.bat assembleDebug
# 产物：应用/build/outputs/apk/debug/应用-debug.apk
```

AGP 8.10.0 · Gradle 8.14.3 · minSdk 26 · targetSdk 35 · 全部源码 UTF-8。

工程目录含中文路径，`gradle.properties` 已设置 `android.overridePathCheck=true`；如果放在 ASCII 路径下构建也可以。

## 隐私承诺

- **不申请 `INTERNET` 权限**，应用没有联网能力，数据不可能外传。
- 所有记录只写在本地数据库 `权限鉴视.db`，卸载即删。
- 不收集设备标识、不上报崩溃、不内置统计 SDK。

## 已知限制

- HyperOS / MIUI 会限制第三方应用枚举已安装应用，需要 Root 或系统「获取应用列表」授权，否则只能读到少量应用。
- 部分厂商把权限策略上收到安全中心，`appops` 写入会被忽略，界面会显示失败原因。
- `dumpsys appops` 是状态转储，只有系统实际记录过的操作才有条目；纯系统噪音操作默认折叠（可在设置里打开）。
- 修改系统权限有风险：**请自行确认你在做什么**。本项目按现状提供，不对设备变砖、应用异常、数据丢失负责。

## 许可证

[MIT](LICENSE)

---

<details>
<summary><b>English</b></summary>

**PermissionLens** is a pure-Java Android app that makes system AppOps data readable: it lists *which app*, *when*, *foreground or background*, *which permission*, *granted or denied* — then lets you flip each permission to **allow / foreground-only / deny / default** with one tap.

- **Material 3 UI**, edge-to-edge, dynamic color (Android 12+), four tabs: Apps · Live · Permissions · Settings.
- **Two privileged channels**: Root (`uid=0`) or Shizuku (`uid=2000`). No root → limited mode, UI still browsable.
- **Zero network**: no `INTERNET` permission; everything stays in a local SQLite database.
- **Fully Chinese-identified source** (classes, methods, layouts, DB columns), Java only, no Kotlin/Compose.
- Build: AGP 8.10.0 / Gradle 8.14.3 / JDK 17 / minSdk 26.

Download the latest APK from [Releases](https://github.com/H-9W/PermissionLens/releases/latest).

</details>
