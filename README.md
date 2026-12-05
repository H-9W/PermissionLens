![PermissionLens](docs/banner.png)

<div align="center">

# 权限鉴视 · PermissionLens

**看清每个应用在前台 / 后台用过什么权限，并当场改掉。**

<a href="https://github.com/H-9W/PermissionLens/releases/latest"><img src="docs/badges/version.svg" height="26" alt="版本"></a>
<img src="docs/badges/platform.svg" height="26" alt="平台">
<img src="docs/badges/language.svg" height="26" alt="语言">
<img src="docs/badges/material3.svg" height="26" alt="界面">
<img src="docs/badges/network.svg" height="26" alt="网络">
<img src="docs/badges/storage.svg" height="26" alt="数据">
<img src="docs/badges/license.svg" height="26" alt="许可">

<br>

<a href="https://github.com/H-9W/PermissionLens/releases/latest"><img src="docs/badges/download.svg" height="42" alt="下载最新版 APK"></a>

</div>

---

<table>
<tr>
<td align="center"><sub>源码</sub><br><b>50</b> 个 Java 文件<br><sub>7,897 行</sub></td>
<td align="center"><sub>资源</sub><br><b>30</b> 个 XML<br><sub>1,642 行</sub></td>
<td align="center"><sub>权限词典</sub><br><b>82</b> 条权限<br><sub>10 个分组</sub></td>
<td align="center"><sub>AppOps</sub><br><b>61</b> 个操作<br><sub>中文释义</sub></td>
<td align="center"><sub>数据表</sub><br><b>4</b> 张<br><sub>SQLite</sub></td>
<td align="center"><sub>联网请求</sub><br><b>0</b><br><sub>无 INTERNET 权限</sub></td>
</tr>
</table>

<div align="center"><sub>
<a href="#界面预览">界面预览</a> ·
<a href="#解决什么问题">解决什么问题</a> ·
<a href="#核心能力">核心能力</a> ·
<a href="#架构与数据流">架构</a> ·
<a href="#双通道与降级">双通道</a> ·
<a href="#权限状态">权限状态</a> ·
<a href="#快速开始">快速开始</a> ·
<a href="#自行构建">构建</a> ·
<a href="#项目结构">项目结构</a> ·
<a href="#版本历史">版本历史</a>
</sub></div>

---

## 界面预览

<table>
<tr>
<td align="center" width="50%"><img src="docs/screenshots/01-apps.png" width="330"><br><b>应用列表</b><br><sub>379 个应用 · 搜索 · 全部 / 用户 / 系统 / 敏感权限筛选</sub></td>
<td align="center" width="50%"><img src="docs/screenshots/04-timeline.png" width="330"><br><b>实时时间轴</b><br><sub>顶部「后台运行」卡片 · 第三方 7 个 / 系统 112 个 · 一秒一刷</sub></td>
</tr>
<tr>
<td align="center"><img src="docs/screenshots/06-app-detail.png" width="330"><br><b>应用详情</b><br><sub>权限分组 · 中文说明 · 最近使用 · 状态徽标</sub></td>
<td align="center"><img src="docs/screenshots/16-permission-detail.png" width="330"><br><b>权限详情</b><br><sub>精确位置 54 次 · 14 个应用用过 · 前台 33 / 后台 21</sub></td>
</tr>
<tr>
<td align="center"><img src="docs/screenshots/05-permission-summary.png" width="330"><br><b>权限汇总</b><br><sub>与实时页共用一次采集 · 同一个更新时间 16:31</sub></td>
<td align="center"><img src="docs/screenshots/11-overlay.png" width="330"><br><b>半透明浮窗</b><br><sub>进场 / 展开 / 切内容平滑过渡 · 5 秒自动收球</sub></td>
</tr>
</table>

<details>
<summary><b>展开其余 10 张界面截图</b></summary>

<table>
<tr>
<td align="center"><img src="docs/screenshots/17-calibration.png" width="200"><br><sub>一键校准报告</sub></td>
<td align="center"><img src="docs/screenshots/02-settings.png" width="200"><br><sub>设置页</sub></td>
<td align="center"><img src="docs/screenshots/03-settings-top.png" width="200"><br><sub>授权通道</sub></td>
<td align="center"><img src="docs/screenshots/07-device-guide.png" width="200"><br><sub>手机适配指引</sub></td>
</tr>
<tr>
<td align="center"><img src="docs/screenshots/18-autostart.png" width="200"><br><sub>自启动管理</sub></td>
<td align="center"><img src="docs/screenshots/19-battery.png" width="200"><br><sub>关闭电池优化</sub></td>
<td align="center"><img src="docs/screenshots/08-quick-switch.png" width="200"><br><sub>快速切页</sub></td>
<td align="center"><img src="docs/screenshots/13-changelog.png" width="200"><br><sub>版本历史</sub></td>
</tr>
<tr>
<td align="center"><img src="docs/screenshots/09-control-sheet.png" width="200"><br><sub>一键管控</sub></td>
<td align="center"><img src="docs/screenshots/10-control-applied.png" width="200"><br><sub>管控生效</sub></td>
<td align="center" colspan="2"><sub>真机截图：OPPO · ColorOS · Root 通道 · 379 个应用 / 7,486 条记录</sub></td>
</tr>
</table>

</details>

## 解决什么问题

系统自带的权限管理只回答「**授没授权**」，不回答「**谁在什么时间、前台还是后台、真的用过**」。这份 AppOps 记录一直存在系统里，只是只有开发者用 `adb` 才看得见，而且是一坨原始文本。

<table>
<tr>
<th align="left">你想知道</th>
<th align="center">系统设置</th>
<th align="center">adb / appops 命令</th>
<th align="center">权限鉴视</th>
</tr>
<tr>
<td>这个应用有没有这项权限</td>
<td align="center">✅</td>
<td align="center">✅</td>
<td align="center">✅</td>
</tr>
<tr>
<td>它<b>什么时候</b>真的调用过</td>
<td align="center">❌</td>
<td align="center">⚠️ 自己读 dumpsys 原文</td>
<td align="center">✅ 中文时间轴</td>
</tr>
<tr>
<td>那次调用是<b>前台还是后台</b></td>
<td align="center">❌</td>
<td align="center">⚠️ 只有 top / fg / bg 标记</td>
<td align="center">✅ 直接标注「后台 · 拒绝」</td>
</tr>
<tr>
<td>在别的应用里<b>实时盯着</b></td>
<td align="center">❌</td>
<td align="center">❌</td>
<td align="center">✅ 悬浮窗跟随当前应用</td>
</tr>
<tr>
<td>一条条改成<b>仅前台</b>或<b>拒绝</b></td>
<td align="center">⚠️ 只有整体授权开关</td>
<td align="center">✅ 但要记命令与操作名</td>
<td align="center">✅ 底部弹窗四档</td>
</tr>
<tr>
<td>按权限维度统计谁用得最多</td>
<td align="center">❌</td>
<td align="center">⚠️ 需要自己写脚本解析</td>
<td align="center">✅ 权限汇总页</td>
</tr>
</table>

## 核心能力

<table>
<tr>
<th align="left">能力</th>
<th align="left">入口</th>
<th align="left">说明</th>
<th align="center">需要通道</th>
</tr>
<tr>
<td><b>全量应用清单</b></td>
<td>应用页</td>
<td>系统应用与第三方应用一起列出，支持名称 / 包名搜索</td>
<td align="center">是</td>
</tr>
<tr>
<td><b>实时权限时间轴</b></td>
<td>实时页</td>
<td>逐条时间、应用、权限、前后台、允许或拒绝；间隔 1/2/3/5/10 秒可调，可暂停，点条目复制原始记录</td>
<td align="center">是</td>
</tr>
<tr>
<td><b>一次采集两页共用</b></td>
<td>实时页 / 权限页</td>
<td>两页读同一份采集快照、显示同一个更新时间，不再出现一页快一页慢</td>
<td align="center">是</td>
</tr>
<tr>
<td><b>后台运行盘点</b></td>
<td>实时页顶部卡片</td>
<td>当前有多少第三方 / 系统应用还在后台活着，点开看是哪些；只说明「在运行」，不代表用过权限</td>
<td align="center">是</td>
</tr>
<tr>
<td><b>应用权限详情</b></td>
<td>应用页 → 任意一行</td>
<td>按分组排列的权限清单，中文权限名 + 用途 + 来源 + 最近使用 + 状态徽标</td>
<td align="center">是</td>
</tr>
<tr>
<td><b>一键管控</b></td>
<td>详情页 →「管控」</td>
<td>允许 / 仅前台允许 / 拒绝 / 恢复系统默认，四档写入并记录管控日志</td>
<td align="center">是</td>
</tr>
<tr>
<td><b>权限维度汇总</b></td>
<td>权限页</td>
<td>每项权限共多少次、今日多少次、前台后台各多少、主要来源应用与中文含义</td>
<td align="center">是</td>
</tr>
<tr>
<td><b>权限详情</b></td>
<td>权限页 → 任意一项</td>
<td>这项权限被哪些应用用过、各用几次、第一次与最近一次、前后台分布；点应用可跳到它的全部权限</td>
<td align="center">是</td>
</tr>
<tr>
<td><b>半透明浮窗与常驻通知</b></td>
<td>设置页</td>
<td>半透明卡片透出下层内容，展开 5 秒自动收成小球，可拖动贴边；只显示当前应用最近一次敏感调用</td>
<td align="center">否</td>
</tr>
<tr>
<td><b>记录导出</b></td>
<td>设置页 → 数据</td>
<td>CSV / JSON 写到「下载 / 权限鉴视」</td>
<td align="center">否</td>
</tr>
<tr>
<td><b>一键校准数据</b></td>
<td>设置页 → 数据</td>
<td>全量重读系统记录、修正前台 / 后台判断偏差、补回漏记条目，结束时报告「原来 / 现在」条数与修好处数</td>
<td align="center">是</td>
</tr>
<tr>
<td><b>手机适配指引</b></td>
<td>设置页 → 手机适配</td>
<td>按当前 ROM 给出自启动、关闭电池优化、应用列表权限、悬浮窗四个入口，能直达就直达，不能直达就写明手动路径</td>
<td align="center">否</td>
</tr>
</table>

## 架构与数据流

五层结构，界面与服务通过轻事件总线通信，采集只读系统命令，写入本地 SQLite。没有任何自建守护进程，也不需要联网。

<img src="docs/diagrams/architecture.svg" width="100%" alt="分层架构">

一次采集到上屏的完整链路：

```mermaid
flowchart LR
    A["dumpsys appops<br/>全量状态转储"] --> B["历史解析器<br/>4 条正则剥离"]
    B --> C{"事件指纹<br/>是否已入库"}
    C -- 新事件 --> D[("权限鉴视.db<br/>事件表")]
    C -- 重复 --> E["丢弃"]
    A --> S["快照采集器<br/>一轮只读一次系统"]
    S --> F
    S --> G
    D --> F["实时页<br/>时间轴 + 后台运行"]
    D --> G["权限页<br/>汇总"]
    D --> H["通知 / 悬浮窗<br/>只报当前应用"]
```

内置词典覆盖 82 条权限、61 个 AppOps 操作，全部编译期内置，不依赖中文资源文件名，任何 ROM 上都能加载：

<img src="docs/diagrams/dictionary.svg" width="100%" alt="权限词典分组分布">

<table>
<tr>
<th align="left">模块</th>
<th align="left">技术</th>
<th align="left">版本 / 说明</th>
</tr>
<tr><td>语言与构建</td><td>Java / Gradle</td><td>Java 17 · Gradle 8.14.3 · AGP 8.10.0</td></tr>
<tr><td>界面</td><td>AppCompat + Material Components</td><td>1.7.0 / 1.12.0 · Material 3 DayNight · 动态取色</td></tr>
<tr><td>列表</td><td>RecyclerView</td><td>1.1.0 · 固定尺寸、关闭条目动画</td></tr>
<tr><td>高权限</td><td>Root / Shizuku</td><td>dev.rikka.shizuku 13.1.5</td></tr>
<tr><td>存储</td><td>SQLite</td><td>4 张表 · 事件靠唯一指纹幂等插入</td></tr>
<tr><td>SDK</td><td>compileSdk 36 / minSdk 26 / targetSdk 35</td><td>Android 8.0 及以上</td></tr>
</table>

## 双通道与降级

应用本身能装、能开、能看界面；要读**全量应用清单**和**实时权限记录**，需要一个高权限通道。两者任选其一，也可以都开。

```mermaid
flowchart TD
    S["启动 / 点检测授权"] --> R{"Root 可用?<br/>id 含 uid=0"}
    R -- 是 --> RR["根权限通道<br/>su -c · uid=0"]
    R -- 否 --> SH{"Shizuku 可用?<br/>pingBinder 可连"}
    SH -- 是 --> SS["Shizuku 通道<br/>shell · uid=2000"]
    SH -- 否 --> L["受限模式<br/>仅本机 PackageManager"]
    RR --> OK["全量清单 + 实时记录 + 管控"]
    SS --> OK
```

<table>
<tr>
<th align="left">通道</th>
<th align="left">身份</th>
<th align="left">能拿到什么</th>
<th align="left">前提</th>
</tr>
<tr>
<td><b>Root</b></td>
<td><code>su -c</code> · uid=0</td>
<td>全量清单、AppOps 状态、授权与撤销</td>
<td>KernelSU（实测）/ Magisk，并在管理器里放行本应用</td>
</tr>
<tr>
<td><b>Shizuku</b></td>
<td>shell · uid=2000</td>
<td>同上（受 shell 权限边界约束）</td>
<td>Shizuku 服务已启动（无线调试或 Root 拉起）并在应用内授权</td>
</tr>
<tr>
<td><b>受限模式</b></td>
<td>本应用</td>
<td>界面可浏览、可搜索，仅能读到 PackageManager 允许的部分</td>
<td>无需任何授权，实时页会提示去设置开启监控</td>
</tr>
</table>

> 探测失败会自动重探并换通道重试一次，连接状态变化实时广播到界面；无悬浮窗权限时开关自动回弹并跳转系统授权页。

## 权限状态

<table>
<tr>
<th align="center">状态</th>
<th align="left">含义</th>
<th align="center">可管控</th>
<th align="left">来源</th>
</tr>
<tr><td align="center">🟢 <b>已授予</b></td><td>运行时权限已授予</td><td align="center">是</td><td><code>pm grant</code> / <code>runtime permissions: granted=true</code></td></tr>
<tr><td align="center">🟠 <b>仅前台</b></td><td>AppOps 为 <code>foreground</code>，切后台后禁止使用</td><td align="center">是</td><td><code>appops set … foreground</code></td></tr>
<tr><td align="center">🔴 <b>已拒绝</b></td><td>已撤销或被用户拒绝</td><td align="center">是</td><td><code>pm revoke</code> / <code>appops set … ignore</code></td></tr>
<tr><td align="center">🔵 <b>系统固定</b></td><td>签名 / 特权权限被系统策略固定，不可改</td><td align="center">否</td><td><code>protectionLevel</code> 非危险位</td></tr>
<tr><td align="center">⚪ <b>未申请</b></td><td>应用未声明该权限</td><td align="center">否</td><td>清单里没有 <code>uses-permission</code></td></tr>
</table>

可管控条件：已声明 **且** 危险权限（`protectionLevel` 基础位 = 1）**且** 非系统固定。签名 / 特权权限一律显示「系统固定」，不给入口。

## 快速开始

**① 装上应用** —— 到 [Releases](https://github.com/H-9W/PermissionLens/releases/latest) 下载 `PermissionLens-1.0.3.apk`（debug 签名，Android 8.0+）：

```bash
adb install -r PermissionLens-1.0.3.apk
```

被系统拦截时（HyperOS 提示「安装被用户取消」）用 Root 安装：

```bash
adb push PermissionLens-1.0.3.apk /data/local/tmp/q.apk
adb shell su -c "pm install -r /data/local/tmp/q.apk"
```

**② 给一个通道** —— Root 管理器里把「权限鉴视」加进超级用户；或安装 Shizuku 后在「设置 → 请求 Shizuku 授权」里放行。状态显示「**已连接：Root / Shizuku**」即可。

**③ 打开监控** —— 「设置 → 开始实时监控」，然后回「实时」页按时间看；想改权限就进「应用」页点开某个应用，在权限右侧点「管控」。

完整步骤与常见问题见 [使用说明.md](使用说明.md)，架构与实现细节见 [设计说明.md](设计说明.md)。

## 自行构建

```powershell
# 依赖：JDK 17、Android SDK（compileSdk 36）
# local.properties 写 sdk.dir=<你的 Android SDK 路径>
.\gradlew.bat assembleDebug
# 产物：应用/build/outputs/apk/debug/应用-debug.apk
```

工程目录含中文路径，`gradle.properties` 已设 `android.overridePathCheck=true`；放到 ASCII 路径下构建同样可行。全部源码 UTF-8，`JavaCompile` 任务显式指定编码。

## 项目结构

```text
权限鉴视/
├── 应用/
│   ├── src/main/
│   │   ├── java/com/jianji/permissionlens/
│   │   │   ├── 界面/      主界面、四个页签、应用详情、适配器、管控底部弹窗
│   │   │   ├── 服务/      前台监控服务、通知工厂、悬浮窗管理器、开机接收器
│   │   │   ├── 采集/      应用扫描器、权限状态读取器、权限操作读取器、历史解析器、前台追踪器、快照采集器、后台运行读取器、校准器
│   │   │   ├── 壳层/      Root / Shizuku 通道、通道网关、进程执行器、命令守卫
│   │   │   ├── 存储/      SQLite 助手 + 应用 / 权限 / 事件 / 管控日志四个数据器
│   │   │   ├── 模型/      应用信息、权限条目、权限事件、权限汇总、管控记录
│   │   │   └── 工具/      偏好、图标缓存、系统适配、表格导出、中文词典、界面工具
│   │   └── res/           布局、drawable、Material 3 主题、底部导航菜单
│   └── build.gradle
├── docs/                  头图、徽章、示意图、界面截图
├── gradle/wrapper/        Gradle 8.14.3
├── 设计说明.md             架构、数据来源、界面规范、降级策略
├── 使用说明.md             安装、授权、四个页签、常见问题
├── build.gradle
├── settings.gradle
└── gradle.properties
```

> 代码是**全中文命名**的：类名、方法名、字段名、布局文件、drawable、数据库表名列名都用中文（包名与资源目录名除外，那是构建系统硬约束）。看源码不需要查词汇表。

## 隐私与安全

<table>
<tr>
<th align="left">项目</th>
<th align="left">做法</th>
</tr>
<tr><td>网络</td><td>不申请 <code>INTERNET</code> 权限，应用没有联网能力</td></tr>
<tr><td>数据</td><td>只写本地 <code>权限鉴视.db</code>，卸载即删</td></tr>
<tr><td>收集</td><td>不收集设备标识、不上报崩溃、不内置统计 SDK</td></tr>
<tr><td>命令</td><td>所有拼接命令先过命令守卫：包名 <code>^[A-Za-z0-9._]{1,200}$</code>、操作名 <code>^[A-Z][A-Z0-9_()]{0,64}$</code></td></tr>
<tr><td>导出</td><td>写到 <code>下载/权限鉴视/</code>（Android 10 以下写应用外部目录）</td></tr>
</table>

## 版本历史

<table>
<tr>
<th align="left">版本</th>
<th align="left">日期</th>
<th align="left">变更</th>
</tr>
<tr>
<td><b>v1.0.3</b><br><sub>当前版本</sub></td>
<td>2026-12-05</td>
<td>「实时」与「权限」共用同一次采集、显示同一个更新时间；实时页新增「后台运行」卡片，列出第三方 / 系统还有多少应用在后台活着（只说明在运行，不代表用过权限）；设置 → 数据新增「一键校准数据」，全量重读、修正前后台判断、补回漏记并报告原来 / 现在条数；「手机适配」四个入口真正能打开（自启动、关闭电池优化、应用列表、悬浮窗，直达或写明手动路径）；悬浮窗进场 / 收起 / 展开 / 切内容改为平滑过渡；Root 与 Shizuku 一轮只读一次系统，失败自动换通道重试。<sub>versionCode 4</sub></td>
</tr>
<tr>
<td><b>v1.0.2</b></td>
<td>2026-12-05</td>
<td>悬浮窗改为半透明卡片，展开 5 秒自动收成小球，可拖动贴边；「权限」页每一项可点开，看哪些应用用过、各用几次、第一次与最近一次、前后台分布；只给英文名的系统权限补中文含义；切换应用后浮窗 2 秒内跟上；应用详情先用本地记录画出页面，再补系统最新状态。<sub>versionCode 3</sub></td>
</tr>
<tr>
<td><b>v1.0.1</b></td>
<td>2026-12-05</td>
<td>悬浮窗与通知只跟随当前前台应用（<code>取当前前台包名()</code>：使用情况统计优先，回退 <code>dumpsys activity activities | grep ResumedActivity</code>，过滤系统进程与自身）；当前应用本轮无记录时回查最近一条并标注「最近一次」；启动时自动恢复上次开启的监控与浮窗，<code>监控服务.onDestroy</code> 不再把「监控中」写成 false。<sub>versionCode 2</sub></td>
</tr>
<tr>
<td><b>v1.0</b></td>
<td>2026-12-05</td>
<td>首个正式版：四个页签、权限清单与一键管控、实时时间轴、权限汇总、悬浮窗与常驻通知、CSV / JSON 导出、手机适配指引。<sub>versionCode 1</sub></td>
</tr>
</table>

## 已知限制

- HyperOS / MIUI 会限制第三方应用枚举已安装应用，需要 Root 或系统「获取应用列表」授权，否则只能读到少量应用。
- 部分厂商把权限策略上收到安全中心，`appops` 写入会被忽略，界面会显示失败原因。
- `dumpsys appops` 是状态转储，只有系统实际记录过的操作才有条目；纯系统噪音操作默认折叠（可在设置里打开）。
- 修改系统权限有风险，**请自行确认你在做什么**。本项目按现状提供，不对设备变砖、应用异常、数据丢失负责。

## 许可证

[MIT](LICENSE)

---

<details>
<summary><b>English</b></summary>

**PermissionLens** is a pure-Java Android app that turns the system's hidden AppOps log into something readable: *which app*, *when*, *foreground or background*, *which permission*, *granted or denied* — and lets you flip each permission to **allow / foreground-only / deny / default** with one tap.

<table>
<tr><th align="left">What</th><th align="left">How</th></tr>
<tr><td>UI</td><td>Material 3, edge-to-edge, dynamic color (Android 12+), four tabs: Apps · Live · Permissions · Settings</td></tr>
<tr><td>Privilege</td><td>Root (<code>uid=0</code>) or Shizuku (<code>uid=2000</code>); without either, a limited read-only mode</td></tr>
<tr><td>Data</td><td>Parses <code>pm</code>, <code>dumpsys package</code>, <code>appops get</code>, <code>dumpsys appops</code> — no daemon, no network</td></tr>
<tr><td>Privacy</td><td>No <code>INTERNET</code> permission at all; everything stays in a local SQLite database</td></tr>
<tr><td>Source</td><td>Fully Chinese-identified classes / methods / layouts / DB columns, Java only, no Kotlin or Compose</td></tr>
</table>

Build: AGP 8.10.0 · Gradle 8.14.3 · JDK 17 · minSdk 26 · targetSdk 35. Download the latest APK from [Releases](https://github.com/H-9W/PermissionLens/releases/latest).

</details>
