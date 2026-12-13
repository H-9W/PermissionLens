<p align="center">
  <img src="docs/banner.png" alt="权限鉴视 · PermissionLens">
</p>

<h1 align="center">
  <img src="docs/logo.svg" width="54" align="middle" alt="PermissionLens"> 权限鉴视 · PermissionLens
</h1>

<p align="center"><b>看清每个应用在前台 / 后台用过什么权限，并当场改掉。</b></p>
<p align="center"><sub>纯 Java · Material 3 · Root / Shizuku 双通道 · 只在更新时联网</sub></p>

<p align="center">
<a href="https://github.com/H-9W/PermissionLens/releases/latest"><img src="docs/badges/version.svg" height="26" alt="版本"></a>
<img src="docs/badges/platform.svg" height="26" alt="平台">
<img src="docs/badges/language.svg" height="26" alt="语言">
<img src="docs/badges/material3.svg" height="26" alt="界面">
<img src="docs/badges/size.svg" height="26" alt="体积">
<br>
<img src="docs/badges/channel.svg" height="26" alt="通道">
<img src="docs/badges/code.svg" height="26" alt="代码">
<img src="docs/badges/network.svg" height="26" alt="网络">
<img src="docs/badges/storage.svg" height="26" alt="数据">
<img src="docs/badges/license.svg" height="26" alt="许可">
</p>

<p align="center">
<a href="https://github.com/H-9W/PermissionLens/releases/latest"><img src="docs/badges/download.svg" height="44" alt="下载最新版 APK"></a>
</p>

---

<table>
<tr>
<td align="center"><sub>源码</sub><br><b>76</b> 个 Java 文件<br><sub>15,464 行</sub></td>
<td align="center"><sub>资源</sub><br><b>89</b> 个 XML<br><sub>5,484 行</sub></td>
<td align="center"><sub>权限词典</sub><br><b>82</b> 条权限<br><sub>10 个分组</sub></td>
<td align="center"><sub>AppOps</sub><br><b>61</b> 个操作<br><sub>中文释义</sub></td>
<td align="center"><sub>数据表</sub><br><b>4</b> 张<br><sub>5 个索引</sub></td>
<td align="center"><sub>联网用途</sub><br><b>1</b><br><sub>仅检查更新</sub></td>
</tr>
</table>

<div align="center"><sub>
<a href="#界面预览">界面预览</a> ·
<a href="#解决什么问题">为什么需要</a> ·
<a href="#核心能力">核心能力</a> ·
<a href="#1-4-1-做了什么">1.4.1 做了什么</a> · <a href="#1-4-做了什么">1.4 做了什么</a> · <a href="#1-3-4-做了什么">1.3.4 做了什么</a> · <a href="#1-3-3-做了什么">1.3.3 做了什么</a> ·
<a href="#1-3-1-做了什么">1.3.1 做了什么</a> ·
<a href="#1-3-做了什么">1.3 做了什么</a> ·
<a href="#1-2-3-做了什么">1.2.3 做了什么</a> ·
<a href="#1-2-2-做了什么">1.2.2 做了什么</a> ·
<a href="#1-2-1-做了什么">1.2.1 做了什么</a> ·
<a href="#1-2-做了什么">1.2 做了什么</a> ·
<a href="#1-1-4-做了什么">1.1.4 做了什么</a> ·<br>
<a href="#1-1-3-做了什么">1.1.3 做了什么</a> ·
<a href="#更早的版本做了什么">更早版本</a> ·
<a href="#架构与数据流">架构</a> ·
<a href="#本地数据模型">数据模型</a> ·
<a href="#双通道与降级">双通道</a> ·
<a href="#改权限时到底执行了什么">命令对照</a> ·
<a href="#快速开始">快速开始</a> ·
<a href="#常见问题">常见问题</a> ·
<a href="#自行构建">构建</a> ·
<a href="#版本与下载">版本与下载</a> ·
<a href="#版本历史">版本历史</a>
</sub></div>

---

## 界面预览

以下全部是真机截图，取自两台机器：**1.3.3 第二版界面的全部图（01 / 02 / 03 / 13–16）与更新链路三张（10–12）来自 PELM00 · Android 13 · ColorOS · 1080×2400**，其余（应用详情、导出、旧版更新行）来自 v1.3.1 时的 Redmi 24069RA21C（Android 16 · Root 通道 · 456 个应用 · 1220×2712）。

> **1.4 还没有截图**：1.3.4 与 1.4 打包时设备都不在（`adb devices` 为空），所以下面仍是 1.3.3 的界面；其中 15「关于页」上的版本文案也是 1.3.3 的，应用里已经换成 1.4.1。1.4 新增的「管控历史」页同样没有图。 1.4.1 只是这一页的修正版，界面没有新增像素（管控历史页顶部多一行「只看…」）。

<table>
<tr>
<td align="center" width="33%"><img src="docs/screenshots/01-apps.png" width="300"><br><b>应用</b><br><sub>按风险排序 · 456 个应用 · 16 个高风险</sub></td>
<td align="center" width="33%"><img src="docs/screenshots/07-detail-risk.png" width="300"><br><b>应用详情</b><br><sub>风险 62 · 极高 · 三条依据逐条列出</sub></td>
<td align="center" width="33%"><img src="docs/screenshots/02-live.png" width="300"><br><b>实时</b><br><sub>监控中 · 每 1 秒 · 双路核对 9 条 89%</sub></td>
</tr>
<tr>
<td align="center"><img src="docs/screenshots/03-permissions.png" width="300"><br><b>权限</b><br><sub>49 项 · 9,646 次调用 · 22 项敏感 · 噪音降权</sub></td>
<td align="center"><img src="docs/screenshots/05-export.png" width="300"><br><b>导出页</b><br><sub>1000 条 · 31 个应用 · 476 次拒绝</sub></td>
<td align="center"><img src="docs/screenshots/16-splash.png" width="300"><br><b>冷启动第一帧（1.3.3）</b><br><sub>窗口就是页面底色 + 图标，没有白底</sub></td>
</tr>
<tr>
<td align="center"><img src="docs/screenshots/13-settings-new.png" width="300"><br><b>设置 · 重排后（1.3.3）</b><br><sub>纯白卡片不描边 · 卡里不再套白行 · 按钮两列等宽</sub></td>
<td align="center"><img src="docs/screenshots/14-settings-update.png" width="300"><br><b>设置 · 检查更新（1.3.3）</b><br><sub>当前版本 · 状态胶囊 · 进度条 · 主按钮</sub></td>
<td align="center"><img src="docs/screenshots/15-about.png" width="300"><br><b>关于页（1.3.3）</b><br><sub>原生排版 · 检查更新是一整块卡 · 版本历史按版本列</sub></td>
</tr>
<tr>
<td align="center"><img src="docs/screenshots/12-skip-buttons.png" width="300"><br><b>发现新版本</b><br><sub>下载并安装 / 稍后 / 跳过这个版本，三个按钮各管一件事</sub></td>
<td align="center"><img src="docs/screenshots/10-install-ready.png" width="300"><br><b>交给系统安装器</b><br><sub>版本 1.3.2 · 5.7 MB · 来自「权限鉴视」</sub></td>
<td align="center"><img src="docs/screenshots/11-install-success.png" width="300"><br><b>安装成功</b><br><sub>应用内下载 → 授权一次 → 装成新版本（真机全链路）</sub></td>
</tr>
</table>

> 导出从设置页「数据」卡整行进去，二级页看规模与操作，三级页直接在应用里读上次的 HTML 报告；设置页里还有一张 **GitHub 仓库** 卡片，点一下交给浏览器打开 [github.com/H-9W/PermissionLens](https://github.com/H-9W/PermissionLens)。应用内的版本历史只写当前版本，翻旧账交给 [CHANGELOG.md](CHANGELOG.md)。

## 解决什么问题

系统自带的权限管理只回答「**授没授权**」，不回答「**谁在什么时间、前台还是后台、真的用过**」。这份 AppOps 记录一直存在系统里，只是只有开发者用 `adb` 才看得见，而且是一坨原始文本。

<table>
<tr>
<th align="left">你想知道</th>
<th align="center">系统设置</th>
<th align="center">adb / appops 命令</th>
<th align="center">权限鉴视</th>
</tr>
<tr><td>这个应用有没有这项权限</td><td align="center">✅</td><td align="center">✅</td><td align="center">✅</td></tr>
<tr><td>它<b>什么时候</b>真的调用过</td><td align="center">❌</td><td align="center">⚠️ 自己读 dumpsys 原文</td><td align="center">✅ 中文时间轴</td></tr>
<tr><td>那次调用是<b>前台还是后台</b></td><td align="center">❌</td><td align="center">⚠️ 只有 top / fg / bg 标记</td><td align="center">✅ 直接标注「后台 · 拒绝」</td></tr>
<tr><td>在别的应用里<b>实时盯着</b></td><td align="center">❌</td><td align="center">❌</td><td align="center">✅ 悬浮窗跟随当前应用</td></tr>
<tr><td>现在还有<b>多少应用在后台活着</b></td><td align="center">⚠️ 只看单个应用</td><td align="center">⚠️ 要自己数进程</td><td align="center">✅ 独立整页清单</td></tr>
<tr><td>一条条改成<b>仅前台</b>或<b>拒绝</b></td><td align="center">⚠️ 只有整体授权开关</td><td align="center">✅ 但要记命令与操作名</td><td align="center">✅ 底部弹窗四档</td></tr>
<tr><td>按权限维度统计谁用得最多</td><td align="center">❌</td><td align="center">⚠️ 需要自己写脚本解析</td><td align="center">✅ 权限汇总页</td></tr>
<tr><td>前后台判断错乱、记录漏了</td><td align="center">❌ 无从得知</td><td align="center">❌ 只能整库重来</td><td align="center">✅ 一键校准并出报告</td></tr>
</table>

## 核心能力

<table>
<tr>
<th align="center">·</th>
<th align="left">能力</th>
<th align="left">入口</th>
<th align="left">说明</th>
</tr>
<tr>
<td align="center"><img src="docs/icons/apps.svg" width="22"></td>
<td><b>全量应用清单</b></td>
<td>应用页</td>
<td>系统应用与第三方一起列出，支持名称 / 包名搜索，标注「已授予 40/82 项」</td>
</tr>
<tr>
<td align="center"><img src="docs/icons/live.svg" width="22"></td>
<td><b>实时权限时间轴</b></td>
<td>实时页</td>
<td>逐条时间、应用、权限、前后台、允许或拒绝；间隔 1/2/3/5/10 秒，可暂停，点条目复制原始记录</td>
</tr>
<tr>
<td align="center"><img src="docs/icons/channel.svg" width="22"></td>
<td><b>增量刷新</b></td>
<td>实时 / 权限 / 应用三页</td>
<td>只把变化的行刷一遍，不再整列表重建；滚动时不掉帧，慢的时候老老实实写「一轮约 X 秒」</td>
</tr>
<tr>
<td align="center"><img src="docs/icons/summary.svg" width="22"></td>
<td><b>新记录不顶走当前位置</b></td>
<td>实时页</td>
<td>正在翻旧记录时，顶部出现「有 N 条新记录，点这里查看」胶囊；点一下才回最新，不打断阅读</td>
</tr>
<tr>
<td align="center"><img src="docs/icons/detail.svg" width="22"></td>
<td><b>应用权限详情</b></td>
<td>应用页 → 任意一行</td>
<td>整页单列表，打开即可滚；中文权限名 + 用途 + 来源 + 最近使用 + 状态徽标</td>
</tr>
<tr>
<td align="center"><img src="docs/icons/control.svg" width="22"></td>
<td><b>一键管控</b></td>
<td>详情页 →「管控」</td>
<td>允许 / 仅前台允许 / 拒绝 / 恢复系统默认，四档写入并记录管控日志</td>
</tr>
<tr>
<td align="center"><img src="docs/icons/control.svg" width="22"></td>
<td><b>批量管控</b></td>
<td>应用详情 →「更多」</td>
<td>一次把能改的权限全改成仅前台或全改成拒绝，逐条写入、显示进度，结束给成功与失败条数</td>
</tr>
<tr>
<td align="center"><img src="docs/icons/summary.svg" width="22"></td>
<td><b>管控历史</b></td>
<td>设置页 → 数据 →「管控历史」</td>
<td>每一次改动都留一条：时间、应用、权限、改成什么、成没成；失败的那条点开能看系统原话</td>
</tr>
<tr>
<td align="center"><img src="docs/icons/summary.svg" width="22"></td>
<td><b>权限维度汇总与排序</b></td>
<td>权限页</td>
<td>每项权限共多少次、今日多少次、前台后台各多少、主要来源应用；可按次数 / 最近使用 / 名称排序</td>
</tr>
<tr>
<td align="center"><img src="docs/icons/detail.svg" width="22"></td>
<td><b>权限详情</b></td>
<td>权限页 → 任意一项</td>
<td>先出标题与说明，统计随后补齐；哪些应用用过、各几次、前后台分布，点应用可跳到它的全部权限</td>
</tr>
<tr>
<td align="center"><img src="docs/icons/summary.svg" width="22"></td>
<td><b>后台运行盘点</b></td>
<td>实时页 →「后台运行」</td>
<td>独立整页，第三方与系统分段列出，标出进程个数；只说明「在运行」，不代表用过权限</td>
</tr>
<tr>
<td align="center"><img src="docs/icons/overlay.svg" width="22"></td>
<td><b>半透明浮窗与常驻通知</b></td>
<td>设置页</td>
<td>半透明卡片透出下层内容，展开 5 秒自动收成小球，可拖动贴边；只显示当前应用最近一次敏感调用</td>
</tr>
<tr>
<td align="center"><img src="docs/icons/calibrate.svg" width="22"></td>
<td><b>一键校准数据</b></td>
<td>设置页 → 数据</td>
<td>全量重读系统记录、修正前后台判断偏差、补回漏记条目，结束时报告「原来 / 现在」条数与修好处数</td>
</tr>
<tr>
<td align="center"><img src="docs/icons/shield.svg" width="22"></td>
<td><b>手机适配指引</b></td>
<td>设置页 → 手机适配</td>
<td>按当前 ROM 给出自启动、关闭电池优化、应用列表权限、悬浮窗四个入口，能直达就直达，不能直达写明手动路径</td>
</tr>
<tr>
<td align="center"><img src="docs/icons/summary.svg" width="22"></td>
<td><b>HTML 网页报告</b></td>
<td>设置页 → 数据</td>
<td>导出一只独立网页：统计、表格、表头吸顶，浏览器打开就能看，也能直接打印</td>
</tr>
<tr>
<td align="center"><img src="docs/icons/channel.svg" width="22"></td>
<td><b>CSV 表格导出</b></td>
<td>设置页 → 数据</td>
<td>写到「下载 / 权限鉴视」，字段与界面一致，方便自己再算一遍</td>
</tr>
<tr>
<td align="center"><img src="docs/icons/shield.svg" width="22"></td>
<td><b>仓库存档入口</b></td>
<td>设置页 → GitHub 仓库</td>
<td>卡片直接跳 <code>github.com/H-9W/PermissionLens</code>，源码、问题、历史版本都在那儿</td>
</tr>
</table>

## 1.4.1 做了什么

1.4 补上了「改完之后的回执」，1.4.1 收拾的是回执自己的毛病——三处都能指出是哪一行，也都能在真机上撞到：

<table>
<tr>
<th align="left">问题</th>
<th align="left">怎么改的</th>
<th align="left">能感觉到的地方</th>
</tr>
<tr>
<td><b>管控日志只写不清</b></td>
<td><code>管控日志数据器</code> 补 <code>清理(早于毫秒)</code>，跟使用记录用同一套保留天数——监控服务每小时的清理、设置页改保留天数、一键校准，三处一起调</td>
<td>以前「保留 7 天」只管使用记录；批量管控一次能写几十条，这张表只涨不落。现在过期的一起走</td>
</tr>
<tr>
<td><b>从应用详情进「管控历史」，看到的却是全机记录</b></td>
<td>菜单带上包名，<code>管控日志数据器.查询最新(包名, 限制)</code> 直接在 SQL 里筛；页顶多一行「只看「应用名」 · 查看全部 ›」</td>
<td>点哪个应用就只看那个应用；点这一行回到全机，不用退出去重进</td>
</tr>
<tr>
<td><b>按包名筛不能靠内存挑</b></td>
<td>筛选写成 <code>WHERE 包名=?</code>，不是先取最新 500 条再在内存里过滤</td>
<td>全机记录一多，老应用的审计不会被挤出窗口，不会看着像「一次都没管过」</td>
</tr>
<tr>
<td><b>批量开到一半停不下来</b></td>
<td>进度框加「停止」（<code>volatile 请求停止</code>），循环逐条检查；收尾按「已处理 / 总数」汇总</td>
<td>几十项最坏要跑几分钟，以前只能等它跑完或者杀掉进程；现在停下也留痕，没轮到的权限原样不动</td>
</tr>
</table>

**界面没有新增像素**：只在管控历史页顶部多了一行「只看…」，其余全是行为修正。

**还是没验到**：1.4.1 和 1.4、1.3.4 一样没上真机——打包时 `adb devices` 仍为空。三版的共同缺口是同一件事：批量写入的实际耗时、新加那一行在 1080×2400 上的位置、切页帧数。设备接上就补。

## 1.4 做了什么

1.3.x 一直在修「看得见的手感」，这一版补的是另一条线：**改完之后的回执**。

「一键管控」一直写得进系统，但结果只有一句 Toast：成没成、改的是哪一项、失败时系统到底回了什么，关掉弹窗就散了。设置页那句「管控 N 次」甚至点不动——日志一直在写，没有人能读。这一版把这段路接通，顺带把「一条一条点」变成「一次改一批」。

<table>
<tr>
<th align="left">版本</th>
<th align="left">改了什么</th>
<th align="left">能感觉到的地方</th>
</tr>
<tr>
<td><b>1.4</b></td>
<td>新增「管控历史」页（<code>界面/管控历史页.java</code> + <code>activity_control_log.xml</code>）：读 <code>管控日志表</code>，一行一条，可按全部 / 成功 / 失败筛</td>
<td>每一行是时间、应用、哪项权限、改成什么、成功还是失败；点开是完整底细——成功后留的是真正执行的那条命令，失败后留的是系统原话</td>
</tr>
<tr>
<td><b>1.4</b></td>
<td>设置页「数据」卡里加了入口：摘要下面一行「管控历史」，副标题随时说「已记 N 次，其中 M 次没成」</td>
<td>以前只知道改过 N 次，现在知道哪几次没成、为什么没成</td>
</tr>
<tr>
<td><b>1.4</b></td>
<td>应用详情页右上角「更多」：<b>全部改为仅前台</b> / <b>全部改为拒绝</b>。只挑「能管控、状态还不对、当前系统真能执行」的项，逐条写入并显示 <code>i / N · 成功 X</code></td>
<td>几十项权限不用再一项项点；结束弹成功与失败条数，失败的给第一条原因，其余去管控历史看。系统应用批量拒绝会先警示「可能让拨号、短信、输入法不能用」</td>
</tr>
<tr>
<td><b>1.4</b></td>
<td>命令只在一处拼：新增 <code>工具/管控命令</code>，单条弹窗与批量共用；<code>管控日志数据器</code> 补 <code>失败计数()</code> 与 <code>清空()</code></td>
<td>两条路径不会写出不一样的命令；「清空全部记录」终于真的连管控日志一起清（弹窗一直这么写，1.3.x 的代码只删了使用记录）</td>
</tr>
</table>

这一版**没有动界面骨架**：底栏、四个页签、已有的卡片刻度都没变；新增的只有一个二级页和设置页卡里的一行。

**没验到的**：这一版和 1.3.4 一样没能在真机上跑——打包时手机不在（`adb devices` 为空，重连无效）。编译、`apksigner verify`、`aapt2` 核对都过了，但「批量写四十项要多久」「管控历史长列表滑起来跟不跟手」还没有真机数字。设备接上就补这一组。

## 1.3.4 做了什么

1.3.3 把底栏修到能摸、把手感做到满帧，剩下的是**点页签切过去那一帧**：真机上最慢的 5% 还有 150ms，看着就是「点下去了，画面过一会儿才跟上」。这一版只动这一件事，界面一个像素没改。

<table>
<tr>
<th align="left">版本</th>
<th align="left">改了什么</th>
<th align="left">能感觉到的地方</th>
</tr>
<tr>
<td><b>1.3.4</b></td>
<td><code>界面/主界面.java</code> 的 <code>执行显示()</code> 不再每次切页都 <code>beginTransaction</code> / <code>show</code> / <code>commitNowAllowingStateLoss</code>：四个页面都在同一个容器里，切页只改视图的 <code>VISIBLE / INVISIBLE</code>；只有某一页第一次出现时才提交一次 <code>add</code></td>
<td>点页签不再「先算一遍再看」：那一帧只剩「换谁可见」加「胶囊起步」。事务不进 <code>FragmentManager</code>，<code>onHiddenChanged</code> 与整容器的重新布局也就不再跟着每次点击跑一遍</td>
</tr>
<tr>
<td><b>1.3.4</b></td>
<td>切页后的数据刷新再往后挪：<code>页面容器.postDelayed(刷新, 250)</code>；判断改成看视图 <code>VISIBLE</code>（不再用 <code>Fragment.isHidden()</code>），页面已经切走就不刷</td>
<td>「切过去之后列表再跳一下」被推到画面落定之后；快速来回点不会给后台多压一次查库</td>
</tr>
<tr>
<td><b>1.3.4</b></td>
<td>保留排查开关 <code>临时关闭刷新</code>（当前 <code>false</code>）：关掉它能单独量出「切页本身」的成本，以后要再调不用临时改代码</td>
<td>对照实验随时能做：1.3.3 上关掉刷新，切页 p99 从 150ms 掉到 61ms，才定下这次改动方向</td>
</tr>
<tr>
<td><b>1.3.4</b></td>
<td>版本推进：<code>versionCode 19</code> / <code>versionName "1.3.4"</code>；关于页「这一版改了什么」与版本历史换成 1.3.4 条目</td>
<td>设置页、关于页、页脚都显示 1.3.4</td>
</tr>
</table>

这一版没动界面，所以下面 `## 界面预览` 里的图仍是 1.3.3 那一批。

**这一版没在真机上复测帧数**：打包时手机掉线（`adb devices` 为空）。改动方向来自 1.3.3 上的对照实验（关掉切页后的刷新，p99 从 150ms 掉到 61ms）；`临时关闭刷新` 开关留着，设备接上就能补这组数。

## 1.3.3 做了什么

这一版办四件事：**把底栏重做成「电量检测系统」那种悬浮胶囊**、**把四页里那一排排小胶囊统一成同一款**、**重排设置页**、**把关于页从一张网页换成原生页并把检查更新做成一块完整的卡**。上一版（1.3.2）修的是更新链路，这一版修的是手感与观感——用户提了不止一次的「底栏卡、不跟手、冷启动先出一块白」，这次都落到代码和实测数据上。

<table>
<tr>
<th align="left">版本</th>
<th align="left">改了什么</th>
<th align="left">能感觉到的地方</th>
</tr>
<tr>
<td><b>1.3.3</b></td>
<td><code>滑动底栏.java</code> 整个重写第二版：几何不再按「整宽 / 4」硬等分，而是直接读四个页签子视图的 <code>getLeft</code>/<code>getWidth</code>/<code>getTop</code>/<code>getBottom</code>；胶囊用连续索引 <code>位置</code> 记录（2.5 = 停在第 3、4 段之间），左右各内缩 6dp，上下按底栏自身高度各收 3dp（不取子项，子项是 wrap_content 且顶部对齐，用它胶囊会整体上移）</td>
<td>胶囊中心压在图标与文字的正中，不再比选中块偏左 6dp；最左段与最右段的留白对称，不会再出现「左边贴边、右边空一大块」</td>
</tr>
<tr>
<td><b>1.3.3</b></td>
<td>玻璃与阴影全部自绘、去掉 <code>elevation</code>（<code>ViewOutlineProvider</code> 也随之删掉），拖动与吸附只 <code>invalidate</code> 胶囊所在的矩形（旧位置 ∪ 新位置）；页签上那层 <code>selectableItemBackgroundBorderless</code> 也删了</td>
<td>原来每帧都要重画整块 984×210 的玻璃、让系统重算一次阴影，拖动时手指的每个事件都在付这笔钱；现在一帧只画一条 200px 宽的带子。拖动的 janky 降到 <b>0.8%–2%</b>，p99 13–24ms</td>
</tr>
<tr>
<td><b>1.3.3</b></td>
<td>手势：<code>ACTION_DOWN</code> 就 <code>return true</code> 全接管，<code>MOVE</code> 只判 4dp 就把胶囊中心对到手指，<code>UP</code> 未拖动算点击；底栏自己不再发起吸附动画，只回调，动画统一由 <code>主界面.选中()</code> 发起（90ms、<code>DecelerateInterpolator(2.2f)</code>）</td>
<td>上一版一次点击会起两份 animator（底栏一份、界面一份），两个都在改同一个位置，手感就是「松手之后又抖一下」；现在只有一份，点下去 90ms 到位</td>
</tr>
<tr>
<td><b>1.3.3</b></td>
<td>切页：不再用 <code>hide/show</code>（视图变 GONE，切回来整棵树重新测量），改成四页都留在布局里、用 <code>INVISIBLE</code> 挡住；切页事务排到下一帧、<code>预热其余页面</code> 改成每 400ms 建一页、<code>页面显示()</code> 再延后 120ms 查库；各页「在不在前台」改成看视图的 VISIBLE</td>
<td>点击那一帧只留给胶囊起步，数据刷新再往后挪 250ms、避开切页那一帧。上一版三页塞进同一个事务，某一帧连 inflate 三个页面，用户正好在这半秒点页签就会撞上</td>
</tr>
<tr>
<td><b>1.3.3</b></td>
<td><code>滑动分段条.java</code> 重写成与底栏同一套：白色胶囊 + 实心浅绿选中块 + 按下即跟手 + 90ms 吸附 + 只换颜色不换字重。应用页筛选、实时页筛选、权限页排序、设置页的<b>优先通道 / 刷新间隔 / 记录保留天数</b>全部换成它</td>
<td>这些「一排小胶囊」不再各长各的：宽度等分、选中块压住正中、手指按下就跟着走，和底部导航是同一只手感</td>
</tr>
<tr>
<td><b>1.3.3</b></td>
<td><code>res/layout/page_settings.xml</code> 重排：卡片改纯白 24dp 圆角不描边，卡内行不再套白底小卡（改用 <code>bg_row_flat</code> + 1dp 分隔线），授权通道的四个按钮改成 2×2 等宽网格，行内状态改成浅绿胶囊；授权通道标题右侧加「已通 N/4」胶囊；检查更新从一行入口升级成面板（当前版本 / 状态胶囊 / 进度条 / 主按钮）</td>
<td>设置页终于有「分区」的感觉：一眼看出哪段通了、哪段没通，按下去的是同样宽的按钮，不再是一条条长短不齐的药丸</td>
</tr>
<tr>
<td><b>1.3.3</b></td>
<td><code>界面/关于页.java</code> 从 <code>WebView</code> 加载 <code>assets/about.html</code> 改成原生页：版本卡、检查更新卡（当前版本 / 上次检查 / 进度条 / 检查更新按钮 / 去 GitHub 看发布）、这一版改了什么、版本历史、隐私、仓库入口；下载中用 800ms 轮询把 <code>下载进度文案()</code> 的百分比喂给进度条</td>
<td>关于页不再是「一张网页」，检查、下载、安装都能在这一页里看到状态；版本历史按版本列，不再翻旧账</td>
</tr>
<tr>
<td><b>1.3.3</b></td>
<td><code>工具/界面工具.java</code> 的 <code>开启沉浸式()</code> 补一层旧 flag（<code>LAYOUT_STABLE | LAYOUT_FULLSCREEN | LAYOUT_HIDE_NAVIGATION</code>）；<code>themes.xml</code> 补 <code>enforceNavigationBarContrast=false</code>、<code>enforceStatusBarContrast=false</code> 与 <code>windowSplashScreenBackground=页面背景</code>；主界面与关于页锁竖屏；版本推进 <code>versionCode 18</code> / <code>versionName "1.3.3"</code></td>
<td>冷启动第一帧就是页面底色 + 图标，不再先闪一帧白；手势条后面画的是页面自己，不是系统垫的白底</td>
</tr>
</table>

这一段是量出来的：在 PELM00（Android 13 · ColorOS · 1080×2400）上，用 `dumpsys gfxinfo` 跑同一套动作——

| 动作 | 上一版 1.3.3（第一稿） | 这一版 |
|---|---|---|
| 拖动底栏（3 次往返，连测三轮） | janky 1.42%–2.81% / p99 31–34ms | **janky 0.80% / 2.05% / 0.00%**（125 / 146 / 126 帧）**/ p99 15 / 24 / 13ms** |
| 连点 6 次页签 | janky 15.08% / **p99 200ms** | janky 17.28% / p99 150ms（把切页后的刷新临时关掉为 **61ms**） |

同一台机器上，作为对照把「电量检测系统」的四个页签也连点 8 次：**291 帧里 124 帧 janky（42.61%）**，p50 23ms / p95 40ms。也就是说这台机器在 ColorOS 上本来就不是满帧环境，我们这一版的拖动（p50 8–9ms、三轮里两轮 p99 在 25ms 内）比它顺得多；切页那一下还剩一道尖峰，关掉刷新对照能看出约一半来自「切过去之后再查库刷列表」，所以把这次刷新再往后挪到 250ms，先让画面落定。

冷启动用连拍验证：`am force-stop` 后立刻 `am start` 连拍四张，第一帧是**整屏页面底色 + 图标**（`16-splash.png`），第二帧首屏已经落位、底栏是白色胶囊，中间没有出现白底。

**没验到的**：拖动只能靠 `input swipe` 走一遍（坐标 [200→890] @ y=2209）来量帧，`input motionevent` 分步注入会被系统识别成桌面长按；真机上的「手指贴不贴」需要你自己摸一次才算数。

## 1.3.2 做了什么

1.3.1 把「检查 → 下载 → 安装」从仓库搬进了应用里，链路是通的，但真机跑起来还有几处硌手：下载到一半切走页面就看不见进度、断网或取消之后缓存里留着半个 APK、装没装成只能靠文件名猜。1.3.2 不加新功能，只把这些毛边收掉——同一条链路的第二次打磨。

<table>
<tr>
<th align="left">版本</th>
<th align="left">改了什么</th>
<th align="left">能感觉到的地方</th>
</tr>
<tr>
<td><b>1.3.2</b></td>
<td><code>工具/偏好.java</code> 新增 <code>待安装版本</code>：下载完成时把版本名和包路径一起记下，<code>更新提示.核对安装结果()</code> 读它来判断「装上了没有」，不再从 <code>权限鉴视-&lt;版本&gt;.apk</code> 的文件名里抠版本；确认装成功后连包带缓存一起清</td>
<td>装完不会再把旧包留在缓存里，也不会因为文件名不规范误判成「还没装」</td>
</tr>
<tr>
<td><b>1.3.2</b></td>
<td>下载进度从「某一次界面」改成静态状态：<code>更新提示</code> 新增 <code>下载目标 / 下载已 / 下载总 / 进度框 / 进度框所属</code> 五个字段与 <code>下载进度文案()</code>、<code>下载版本()</code>、<code>恢复下载界面()</code>、<code>收起进度框()</code></td>
<td>下载中切到别的页面再回来，进度框会重新摆出来接着走；关掉之后状态也不会变成一个既看不见又取消不掉的哑状态</td>
</tr>
<tr>
<td><b>1.3.2</b></td>
<td><code>界面/设置页.java</code> 的 <code>续装已下载的包()</code> 在下载中把那一行副标题写成「正在下载 42%」、右侧写「下载中」，每 800ms 刷一次，下载结束自动停；点这一行也会把进度框摆回来</td>
<td>不盯着弹窗也能知道下到哪儿了，从别的页面回设置页就是当前进度</td>
</tr>
<tr>
<td><b>1.3.2</b></td>
<td>「已下未装」变成可点：没给「安装未知应用」授权、或在系统安装器里取消之后，那一行变成「新版本已下载，点这里安装」/「去安装」，点一下直接续装；<code>执行检查更新()</code> 里也先看有没有待装包，有就先装、不重新查</td>
<td>不用再「检查一次 → 下一遍 → 再装」，已经下好的包点一下就进安装器</td>
</tr>
<tr>
<td><b>1.3.2</b></td>
<td><code>更新/更新下载器.java</code> 的 <code>下载()</code> 在失败或被取消时删掉 <code>*.part</code>；原来只在 <code>.part</code> 改成正式名之前不做收尾，断网会留下半个文件</td>
<td>缓存目录不再堆半截 APK，取消就是真的取消</td>
</tr>
<tr>
<td><b>1.3.2</b></td>
<td>检查失败的弹窗从单个「知道了」改成「重试」+「知道了」，<code>重试</code> 直接再跑一次检查</td>
<td>网络恢复后一次点击就能重来，不用退出去再进设置页</td>
</tr>
<tr>
<td><b>1.3.2</b></td>
<td>发现新版本的弹窗把两个意思拆开：<code>NegativeButton</code> 从「以后再说」（等于永久跳过）改成「稍后」——下次启动还会问；「跳过这个版本」单独做 <code>NeutralButton</code>，只对这一版沉默</td>
<td>「这次先不装」和「以后别再提这一版」不再是同一个按钮</td>
</tr>
<tr>
<td><b>1.3.2</b></td>
<td><code>界面/主界面.java</code> 新增 <code>onDestroy()</code> 调用 <code>更新提示.收起进度框()</code>：下载线程可以继续在后台跑，但进度框跟着界面一起收</td>
<td>退出应用不会留下一个跟着已销毁 Activity 的窗口</td>
</tr>
<tr>
<td><b>1.3.2</b></td>
<td>下载失败的弹窗从单个「知道了」改成「重试」+「稍后」，「重试」直接拿这一版的下载地址再下一次，不用退回设置页再点一遍「检查更新」</td>
<td>断网、CDN 抽风这类一次性失败，点一下就续上</td>
</tr>
<tr>
<td><b>1.3.2</b></td>
<td>两处防守：拿不到 `Content-Length` 时进度条改成不确定态转圈（原来停在 0 不动，看着像卡死）；`当前版本名()` 读不到时直接提示「版本信息不完整，先重装」而不是拿着空版本号去比 —— 空串按 `0` 比会永远显示「有新版本」</td>
<td>不常见但遇到时会把人带偏的两种情况，现在各有各的说法</td>
</tr>
<tr>
<td><b>1.3.2</b></td>
<td>版本推进：<code>versionCode 17</code> / <code>versionName "1.3.2"</code></td>
<td>设置页、关于页都显示 1.3.2</td>
</tr>
</table>

这一段是真机跑完的（1.3.1 期间一直没能闭环的「下载 → 安装」，这次补上了）：在 PELM00（Android 13 · ColorOS）上先装 1.3.1 当旧版，对着一张本地模拟的 v1.3.2 发布走完整条链——设置页那行写「当前 1.3.1」并查出 1.3.2 → 弹窗问要不要装 → 应用内下载 5.7 MB → 首次缺授权时弹「还差最后一步」，点「去允许」跳系统页开开关 → 回来自动把安装器拉起，安装页明确写着「版本：1.3.2　大小：5.7 MB　来自"权限鉴视"」→ 安装成功。装完 `dumpsys package` 是 `versionCode=17 / versionName=1.3.2`，且缓存里的包与 `待安装包`、`待安装版本` 被自动清空（约定兑现）。随后用模拟的 v1.3.3 验证两个按钮：点「稍后」后 `跳过的版本` 没被写入、再查同一版仍然会弹；点「跳过这个版本」才把 `1.3.3` 写进偏好。

## 1.3.1 做了什么

1.3 让「先看谁」有了答案，1.3.1 处理的是另一件一直绕不过去的事：**装上去之后怎么更新**。以前只能靠人记得去 GitHub 翻 Releases，仓库一多就忘。这一版把整条链路搬进了应用里——自己查、自己下、自己装。

代价是**第一次**要为「联网」这件事改口径：清单里加了 `INTERNET` 与 `REQUEST_INSTALL_PACKAGES`。这是坦白写进 README 的让步，不是偷偷加的：联网只发生在检查发布和下载更新包这两个动作上，不采集、不上报、不带任何本地记录出设备。

<table>
<tr>
<th align="left">版本</th>
<th align="left">改了什么</th>
<th align="left">能感觉到的地方</th>
</tr>
<tr>
<td><b>1.3.1</b></td>
<td>新增 <code>更新/更新检查器.java</code>：<code>HttpURLConnection</code> 读 <code>api.github.com/repos/H-9W/PermissionLens/releases/latest</code>，用系统自带的 <code>org.json</code> 取 <code>tag_name</code>、<code>assets[].browser_download_url</code>、<code>body</code>；版本按 <code>.</code> 分段比数字（<code>1.3 &lt; 1.3.1 &lt; 1.4</code>，缺段按 0），连不上就静默降级</td>
<td>打开发布页不用手动比对版本号，点一下就知道有没有新版</td>
</tr>
<tr>
<td><b>1.3.1</b></td>
<td>新增 <code>更新/更新下载器.java</code>：后台线程下到 <code>cacheDir/更新/</code>，先写 <code>.part</code> 再改名，手动跟 5 次重定向（GitHub 的资源地址会跳到 <code>objects.githubusercontent.com</code>），每 200ms 回调一次进度；下完校验长度，中断不会留下半个包</td>
<td>下载在应用里进行，有百分比、有体积、能取消，不跳浏览器也不跳仓库</td>
</tr>
<tr>
<td><b>1.3.1</b></td>
<td>新增 <code>更新/更新安装器.java</code>：下好的包在私有缓存里，经 <code>FileProvider</code> 换成 <code>content://</code> 再走 <code>ACTION_VIEW</code> + <code>application/vnd.android.package-archive</code>；缺「安装未知应用」时先引导去系统开关页，回来 <code>onResume</code> 自动接着装，且只引导这一次</td>
<td>点「下载并安装」之后不用再做别的；Android 强制的那一步系统确认仍然会有，但不会每版重来</td>
</tr>
<tr>
<td><b>1.3.1</b></td>
<td>设置页新增整行 <code>set_update_card</code>（复用 <code>样式_列表项</code>）：主标题「检查更新」，副标题写「当前 1.3.1 · 点一下取最新发布」，右侧状态在「去检查 / 正在检查… / 发现有新版本」之间切换；主界面冷启动 2.5 秒后自动检查一次，12 小时最多一次，点过「以后再说」的版本不再打扰</td>
<td>不需要主动想起来这件事；有新版时才会弹出询问，失败不吵人</td>
</tr>
<tr>
<td><b>1.3.1</b></td>
<td>隐私口径改写：<code>AndroidManifest.xml</code> 新增 <code>INTERNET</code>、<code>REQUEST_INSTALL_PACKAGES</code>；<code>network_security_config.xml</code> 只对 <code>127.0.0.1</code> / <code>localhost</code> 放开明文（留给排障入口 <code>--es updateBase</code>），正式地址仍然强制 HTTPS</td>
<td>README、关于页、使用说明里「不申请网络权限」统一改成「只在检查/下载更新时联网」</td>
</tr>
<tr>
<td><b>1.3.1</b></td>
<td>修 1.3 的口径不一致：应用列表的「已授予 x / y」原来读 <code>应用表</code> 的扫描快照、详情页读 <code>权限表</code>，同一个应用两处数字不同；新增 <code>权限数据器.计数表()</code> 一条 <code>GROUP BY 包名</code> 批量查询，列表改用与详情相同的口径</td>
<td>列表和详情现在对得上，不再出现「67 / 143」与「61 / 143」并存</td>
</tr>
<tr>
<td><b>1.3.1</b></td>
<td>修风险分的后台口径：原来 <code>后台 = 总数 - SUM(前台)</code>，把 <code>前后台已判定=0</code> 的早期记录也算成了后台，占比虚高；改成只统计已判定的行（<code>后台 = SUM(前后台已判定=1 AND 前台=0)</code>，分母同口径），<code>风险评分器.评分()</code> 多一个 <code>近七日可判定</code> 参数</td>
<td>分数更贴近实际：未判定的记录不再把应用往「极高」推</td>
</tr>
<tr>
<td><b>1.3.1</b></td>
<td>修应用行排版：风险分与「第三方 / 系统」徽标原来各占名称行、右对齐，长应用名被挤成省略号；改成右侧一列竖排（风险分在上、徽标在下），名称行独占整宽</td>
<td>「Google Play 服务」这类长名字能完整显示</td>
</tr>
<tr>
<td><b>1.3.1</b></td>
<td>版本推进：<code>versionCode 16</code> / <code>versionName "1.3.1"</code></td>
<td>设置页、关于页都显示 1.3.1</td>
</tr>
</table>

## 1.3 做了什么

1.2.x 解决的是「记录看不清」和「系统噪音霸榜」。但一千多条记录摊进列表之后，真正没解决的问题变成了：**先看谁**。1.3 换了一个更直接的问题——给每个应用算一个 0–100 的风险分，规则写死在代码里、理由逐条摆在界面上，列表按分数从高往低排。

这个分数刻意不做成黑箱，也不假装是安全结论：它只回答「这个应用拿着多少高危权限、最近多久在后台动一次、被拦了还试不试」，四条规则、四句话，你对不上账就可以不看。

<table>
<tr>
<th align="left">版本</th>
<th align="left">改了什么</th>
<th align="left">能感觉到的地方</th>
</tr>
<tr>
<td><b>1.3</b></td>
<td>新增 <code>工具/风险评分器.java</code> 与 <code>模型/风险画像.java</code>：0–100 分，由四类证据加权 —— 已授予的 3 级权限每项 +10（上限 40）、后台调用占比 ≥60% 且后台 ≥20 次 +20（≥30% 且 ≥10 次 +12，≥5 次 +6）、近 7 天被系统拒绝 ≥10 次 +12（≥3 次 +6）、72 小时没进前台但最近 24 小时仍有 ≥10 次调用 +12；系统应用整体按 55% 折算</td>
<td>分数有出处：每个加分的理由都会以一句中文列出来，界面上能逐条对账</td>
</tr>
<tr>
<td><b>1.3</b></td>
<td>新增 <code>存储/风险数据器.java</code>：两次全表聚合（<code>权限表</code> 里已授予的 3 级权限、<code>事件表</code> 近 7 天的总数 / 后台 / 拒绝 / 近 24 小时数），在后台线程算完直接挂到 <code>应用信息.风险</code>，不额外建表、不写库</td>
<td>456 个应用一次算完，列表打开就是带分数的，不需要等第二次加载</td>
</tr>
<tr>
<td><b>1.3</b></td>
<td>应用页改成按风险降序（同分按名称），筛选从五档变六档，多一档「<b>高风险</b>」；顶部第三格统计从「有记录」换成「<b>高风险 N</b>」；行内只在「高 / 极高」时显示分数，中低风险不占屏幕</td>
<td>打开列表第一位就是最该看的那个；这台机器 456 个应用里 16 个进了高风险档</td>
</tr>
<tr>
<td><b>1.3</b></td>
<td>应用详情页头部新增「风险 62 · 极高」胶囊与一段浅暖底说明：<code>为什么是 62 分：已授予 3 项高危权限（读取图片、麦克风、相机）；近 7 天 54 次调用里有 54 次在后台；近 7 天被系统拒绝 14 次仍在尝试</code>，并在末尾写明这是排序的尺子、不是「这个应用在偷数据」的结论</td>
<td>点进去不用猜：分怎么来的、为什么被标红，全写在名字下面</td>
</tr>
<tr>
<td><b>1.3</b></td>
<td>新增排障入口 <code>--es open 包名</code>：主界面收到后延时进入该应用的详情页（详情页本身 <code>exported=false</code>，外部 <code>am start</code> 起不来）</td>
<td>自动化验收与排障可以直接落到某个应用的详情页，不用点列表</td>
</tr>
<tr>
<td><b>1.3</b></td>
<td>版本推进：<code>versionCode 15</code> / <code>versionName "1.3"</code></td>
<td>设置页、关于页都显示 1.3</td>
</tr>
</table>

## 1.2.3 做了什么

1.2.3 是一次「把 1.2.2 的降噪欠账结清」的小版本：实时页那条自采集过滤其实一直没生效，权限页也还没有「噪音」这个概念。这一版把两者都补上，顺带把换来的一台 Android 16 机器（1220×2712、456 个应用）当作第二个验收口。

<table>
<tr>
<th align="left">版本</th>
<th align="left">改了什么</th>
<th align="left">能感觉到的地方</th>
</tr>
<tr>
<td><b>1.2.3</b></td>
<td>实时页噪音过滤修正：原判定是 <code>"查看应用使用情况".equals(事件.操作名)</code>，而卡片第二行显示的是权限中文、<code>操作名</code> 实际是 <code>GET_USAGE_STATS</code>，这个比较永远不成立。改成 <code>事件.权限名.contains("USAGE_STATS")</code>，并保留 <code>权限词典.是否噪音操作(事件.操作名)</code> 作为第二重判断</td>
<td>实时页不再被「Android 系统 · 查看应用使用情况」这类自己查自己的记录刷屏，1.2.2 里写了但没生效的过滤这次真的生效了</td>
</tr>
<tr>
<td><b>1.2.3</b></td>
<td>权限词典补 <code>噪音权限表</code>（<code>操作()</code> 注册时若标了噪音且有权限名就登记）与 <code>是否噪音权限()</code>：先查噪音权限表，再遍历 <code>操作权限表</code> 确认该权限下所有操作都是噪音；<code>GET_USAGE_STATS</code> 的噪音位由 <code>false</code> 改 <code>true</code>；另补 <code>START_FOREGROUND</code> 这个 Android 12+ 的别名（原来只登记了旧名 <code>START_FOREGROUND_SERVICE</code>）</td>
<td>「后台保活、发通知、查用量、放Toast」这类系统自己运转的权限终于能被识别出来，而不是一律淹没在敏感级别里</td>
</tr>
<tr>
<td><b>1.2.3</b></td>
<td>权限汇总新增 <code>系统噪音</code> 字段，<code>事件数据器.汇总()</code> 遍历时赋值，排序链在「敏感级别」之后、「次数」之前插入一级降权；权限页三种排序（按次数 / 最近使用 / 名称）都接 <code>噪音在后()</code> 作次级键</td>
<td>权限页第一屏回到真正的敏感项，Toast Window（1034 次）、Run Any In Background（740 次）这类数字很大但无关紧要的条目不再霸榜</td>
</tr>
<tr>
<td><b>1.2.3</b></td>
<td>权限列表标题加后缀：<code>项.系统噪音 ? 中文名 + " · 系统噪音"</code>，排序可以往后放，但用户往下翻时得知道为什么它在这儿</td>
<td>被降权的条目名字后面直接标「· 系统噪音」，不用猜</td>
</tr>
<tr>
<td><b>1.2.3</b></td>
<td>统计剔除自采集的范围扩大：<code>汇总()</code> 的「主要来源」跳过本应用，<code>权限应用用量()</code> 整包跳过本应用（原来只跳 USAGE_STATS 那一种）</td>
<td>权限页「主要来源」不再出现「权限鉴视 ×1848」，第一项 1900 多次的小米私有权限项下面写的是电量检测系统、Android 系统这些真实来源</td>
</tr>
<tr>
<td><b>1.2.3</b></td>
<td>页面入口加纯 ASCII 键：<code>onCreate</code> 与 <code>onNewIntent</code> 在中文 <code>页序号</code> 缺失时回退读 <code>getIntExtra("page", -1)</code>，值 1 应用 / 2 实时 / 3 权限 / 4 设置</td>
<td>新机器上 <code>adb shell am start --ei 页序号 3</code> 的键会被转坏、冷启动永远停在应用页；换成 <code>--ei page 3</code> 就稳定了，自动化截图与排障都靠它</td>
</tr>
<tr>
<td><b>1.2.3</b></td>
<td>版本推进：<code>versionCode 14</code> / <code>versionName "1.2.3"</code></td>
<td>设置页、关于页都显示 1.2.3</td>
</tr>
</table>

## 1.2.2 做了什么

1.2.2 是把 1.2.1 那套「排得太松、看着碍事」的版式推翻重排，同时补上三件实事：**双路监控交叉校准**、**三级导出结构**、**Root 常驻会话（授权一次不再反复弹窗）**。

<table>
<tr>
<th align="left">版本</th>
<th align="left">改了什么</th>
<th align="left">能感觉到的地方</th>
</tr>
<tr>
<td><b>1.2.2</b></td>
<td>排版整体重排：页头标题 30 → 26sp，副标题挪到与标题同一行（11.5sp、<code>marginStart 12dp</code>、单行省略、<code>weight=1</code>）；统计卡一律「数字 + 标签同一行、三段等分、卡高约 52dp」；间距收成令牌（<code>页头上距 10dp</code>、<code>页头副标距 5dp</code>、<code>区块间距 10dp</code>）；分段条统一 <code>@dimen/分段条高</code>（40dp），主按钮 46dp；<code>page_apps.xml</code>、<code>page_perms.xml</code>、<code>page_settings.xml</code>、<code>page_live.xml</code> 四个布局全部按这套重写，<code>item_event.xml</code> 时间列 46 → 56dp、字号 9.5sp</td>
<td>一屏能看更多，页头不再占掉两指高的空白，数字和标签不再各占一行</td>
</tr>
<tr>
<td><b>1.2.2</b></td>
<td>监控升级为<b>双路</b>：主通道仍读 <code>dumpsys appops</code>，第二路读 <code>dumpsys activity recents</code> 拼出前台时间线，逐条比对当时到底谁在前台；新增 <code>前台时间线读取器.java</code>（优先 <code>inactive for 49s</code> 相对时长反推时刻，<code>lastActiveTime</code> 只在达到时间戳量级时才认）、<code>双重校准器.java</code>（同应用且主通道未标前台 → 补正为「已校准」；不同应用且主通道标前台 → 只标「存疑」不改原判；时间线无覆盖 → 空着不动数据），事件表新增 <code>校准</code> 列，比对窗口上限 30 分钟</td>
<td>实时页多出一行「双路核对 N 条 · 一致率 82% · 补正 3 · 存疑 1」，每张卡片右下角标「一致 / 已校准 / 存疑」；前台判断不再只靠一路，错判会被另一路抓出来</td>
</tr>
<tr>
<td><b>1.2.2</b></td>
<td>导出改成三级结构：设置页「数据」卡新增整行入口 <code>set_export_entry</code>（副标题直接写「上次导出 … · N 条」）→ 二级 <code>导出页</code>（规模四格、一句说明、「导出 HTML 报告」主按钮、「查看上次导出的报告」次按钮、红字「清除本次数据」、两张说明卡）→ 三级 <code>报告内容页</code>（WebView 读私有副本，不联网、不外跳）</td>
<td>导出这件事不再挤在设置页里跟开关抢地方；上次导出的报告在应用里也能直接回看，删掉下载目录里的文件也不影响</td>
</tr>
<tr>
<td><b>1.2.2</b></td>
<td>报告表格重新排：<code>table-layout:fixed</code> + <code>colgroup</code> 固定列宽（104/190/140/70/70/170/80/80px），时间列改成日期单独一行、<code>nowrap</code> + 省略号，应用与权限两列允许折行，底部提示「表格可左右滑动看全部列」</td>
<td>手机上不再把 <code>2026-12-06 22:23:03</code> 拆成三行，一列一列对得齐</td>
</tr>
<tr>
<td><b>1.2.2</b></td>
<td>实时页全部重做：总览卡「监控中 · 每 1 秒 + 当前时刻」一行，下接「前台应用 / 后台进程 / 条记录」三段数字，「双路核对」独立一行，再下是「前台明细」「后台清单」两个入口与「有 N 条新记录」胶囊；列表项新增校准标签；<code>实时页.过滤</code> 硬排除「查看应用使用情况」这条本应用自采集噪音</td>
<td>一屏看全「现在什么状态、有没有新记录、哪条被双路改了」，不再被自己采集自己的记录刷屏</td>
</tr>
<tr>
<td><b>1.2.2</b></td>
<td><b>Root 常驻会话</b>：新增 <code>常驻根会话.java</code>，<code>ProcessBuilder("su")</code> 只起一个长驻 shell（<code>redirectErrorStream</code>、独立守护读线程、自增序号完成标记 <code>__PL_END_n:$?</code>、超时或异常才重建），<code>根权限通道.执行</code> 不再每条命令都 <code>su -c</code> 新建进程</td>
<td>Root 管理器只在第一次问一次授权，之后监控每秒一轮都不再弹窗；之前是每秒一个新进程、每秒弹一次</td>
</tr>
<tr>
<td><b>1.2.2</b></td>
<td>统计剔除自采集：<code>事件数据器</code> 在汇总与单权限明细里跳过「本应用 + USAGE_STATS」的记录，<code>监控服务</code> 入库前也直接丢掉</td>
<td>权限页的「主要来源」不再出现「权限鉴视 ×9000+」这种自己查自己留下的数字</td>
</tr>
<tr>
<td><b>1.2.2</b></td>
<td>真机验收修掉的一串细节：<code>ic_back.xml</code> 描边从白色 <code>#FFFFFF</code> 改 <code>#0C1116</code>（七个二级页共用，浅底上原本几乎看不见）；四个列表与设置页 <code>ScrollView</code> 的 <code>paddingBottom</code> 统一 96dp（最后一行不再被悬浮导航压住）；<code>文本_统计数字</code> 加 <code>autoSizeTextType=uniform</code>（13–19sp，大数字不再把「敏感项」挤没）；应用页副标题只留「多久前用过」，不再拼接长句导致溢出</td>
<td>返回箭头看得见、最后一行点得到、统计数字不被截断</td>
</tr>
<tr>
<td><b>1.2.2</b></td>
<td>版本与文案：<code>versionCode 13</code> / <code>versionName "1.2.2"</code>，关于页版本胶囊、首屏五条换成 1.2.2 增量</td>
<td>设置页与关于页都显示 1.2.2</td>
</tr>
</table>

## 1.2.1 做了什么

1.2.1 修的是 1.2 的两处硬伤：底栏和页面上那排筛选改成**真正透明、能跟着手滑**的悬浮条；切页时整页截屏再模糊造成的大卡顿，直接连锅端掉，顺带把几处对不齐的排版重新排过。

<table>
<tr>
<th align="left">版本</th>
<th align="left">改了什么</th>
<th align="left">能感觉到的地方</th>
</tr>
<tr>
<td><b>1.2.1</b></td>
<td>底栏改成真透明 + 可滑动：<code>bg_nav_glass.xml</code> 从 <code>#CCFFFFFF</code> 收到 <code>#12FFFFFF</code>（1dp <code>#2EFFFFFF</code> 描边、30dp 圆角）；新增 <code>滑动底栏.java</code>，选中胶囊直接画在画布上（<code>onDraw</code> 里 <code>drawRoundRect</code>），不再作为子 View 存在；<code>onInterceptTouchEvent</code> 里按 <code>getScaledTouchSlop</code> 判断，横向拖动超过阈值才拦截，松手按最近一格吸附并回调切页</td>
<td>底栏不再是一块固定在那儿的实心玻璃，列表从底下滑过去看得见；按住底栏左右拖，胶囊跟手指在四个页签间移动，松手停在哪页就切到哪页</td>
</tr>
<tr>
<td><b>1.2.1</b></td>
<td>页面筛选统一换成悬浮分段条：新增 <code>滑动分段条.java</code> + <code>bg_slider_pill.xml</code>（<code>#2412A17B</code> + 1dp <code>#3312A17B</code> 描边），<code>page_live.xml</code>、<code>page_apps.xml</code>、<code>page_perms.xml</code>、<code>page_settings.xml</code> 里 6 处 <code>ChipGroup</code> 全部替换；文字等分 <code>weight=1</code> 铺满整行，胶囊同样跟手、松手吸附</td>
<td>应用的「全部 / 第三方 / 系统 / 敏感 / 有记录」、权限的「按次数 / 最近使用 / 名称」、设置里的「自动 / Root / Shizuku」与「秒」「天」几组，都变成能滑的透明分段条，也不再一半空着</td>
</tr>
<tr>
<td><b>1.2.1</b></td>
<td>卡顿治理：删掉 <code>主界面</code> 里整套截屏模糊（<code>模糊底</code> / <code>玻璃线程</code> / <code>玻璃任务</code> / <code>更新玻璃()</code> 与每页 <code>postDelayed 380ms</code> 的重复触发），<code>activity_main.xml</code> 去掉 <code>nav_blur</code>；胶囊改画布直绘，不再多一层 View 与反复 <code>requestLayout</code></td>
<td>切页、滑列表不再一顿一顿；滚动时也没有一直在后台截图的线程</td>
</tr>
<tr>
<td><b>1.2.1</b></td>
<td>排版重对：<code>page_live.xml</code> 前台 / 后台两块加 <code>layout_gravity="fill_vertical"</code> 与外层 <code>baselineAligned=false</code>，两块等高；应用页、权限页顶部统计卡内边距统一 16dp，与搜索框、列表项左边线对齐，三段文字按 start / 居中 / end 对齐</td>
<td>并排两块不再一高一矮；统计数字与下面的列表、搜索图标在同一条竖线上</td>
</tr>
<tr>
<td><b>1.2.1</b></td>
<td>版本与文案：<code>versionCode 12</code> / <code>versionName "1.2.1"</code>，关于页版本胶囊、首屏五条与版本历史换成 1.2.1 增量</td>
<td>设置页与关于页都显示 1.2.1</td>
</tr>
</table>

## 1.2 做了什么

1.2 是界面这一层的大改：底栏浮起来做成玻璃，实时页把前台和后台拆成两个入口，各自进二级页；权限、应用、实时、设置四页都补了统计或清单，检测与手机适配从“一排按钮”改成“一行一项、点哪项去哪”。

<table>
<tr>
<th align="left">版本</th>
<th align="left">改了什么</th>
<th align="left">能感觉到的地方</th>
</tr>
<tr>
<td><b>1.2</b></td>
<td>悬浮玻璃导航：新增 <code>bg_nav_glass.xml</code>（<code>#CCFFFFFF</code> + 1dp <code>#66FFFFFF</code> 描边 + 30dp 圆角），<code>activity_main.xml</code> 改成“内容铺满 + 导航浮层”，导航层左右 14dp、底 10dp、海拔 14dp；导航底下加 <code>nav_blur</code>，切页后把内容区 1/5 缩放截图、裁出导航那条区域，用 <code>RenderEffect.createBlurEffect(14f,14f)</code> 上高斯模糊</td>
<td>底栏不再是一条实心横条，而是浮在列表上的玻璃；列表内容模糊地透出来，滑到哪都跟着</td>
</tr>
<tr>
<td><b>1.2</b></td>
<td>实时页前台/后台分家：<code>page_live.xml</code> 把原来的单张后台卡换成并排两块；前台块显示前台应用数与调用次数（从最近记录里按“前台”归并），后台块显示进程总数与第三方/系统拆分；新增 <code>前台运行页.java</code> + <code>activity_foreground.xml</code> + <code>前台运行适配器.java</code> + <code>item_fg_header.xml</code> + <code>item_fg_app.xml</code>，按应用一行显示次数与最近一次权限，点应用进应用详情</td>
<td>点“前台”看前台谁在用权限，点“后台”看谁还活着，两个问题分开回答，不再挤在一页</td>
</tr>
<tr>
<td><b>1.2</b></td>
<td>权限页与应用页先看规模：权限页顶部加“权限项 / 总调用 / 敏感项”，应用页顶部加“全部应用 / 第三方 / 有记录”，都是三段等分的白卡，数字用主色、品牌绿、强调橙区分</td>
<td>进来先知道有多少，再往下看芯片和明细</td>
</tr>
<tr>
<td><b>1.2</b></td>
<td>检测改成清单：授权通道卡里 Root、Shizuku、用量访问、通知四项各一行，行首一个状态点（绿=通了、灰=还没通），右侧一句状态；用量访问与通知两行整行可点，直接进系统对应页面；顶部总述收成一行</td>
<td>不用逐个点按钮试，扫一眼就知道缺哪项授权</td>
</tr>
<tr>
<td><b>1.2</b></td>
<td>手机适配改成清单：电池优化、悬浮窗、应用列表、通知、自启动/后台限制各一行，写清“没通会怎样”，点整行跳对应的系统页；原来的四个按钮去掉，状态点由 <code>系统适配</code> 与 <code>Settings.canDrawOverlays</code> 实时判定</td>
<td>适配这件事从“按四个按钮”变成“看五行灯”，少点几次也不容易漏</td>
</tr>
<tr>
<td><b>1.2</b></td>
<td>版本与文案：<code>versionCode 11</code> / <code>versionName "1.2"</code>，关于页版本胶囊与版本历史换成 1.2 增量</td>
<td>设置页与关于页都显示 1.2</td>
</tr>
</table>

## 1.1.4 做了什么

1.1.4 是把 1.1.3 那次「换骨」收回来的修正版：配色、圆角、字级回到 1.1 那套熟悉的观感，胶囊两边的圆角补满，弹窗统一到新样式。

<table>
<tr>
<th align="left">版本</th>
<th align="left">改了什么</th>
<th align="left">能感觉到的地方</th>
</tr>
<tr>
<td><b>1.1.4</b></td>
<td>观感回到 1.1：品牌色回 <code>#12A17B</code>（深 <code>#0B7A5D</code>、浅 <code>#E4F5EE</code>），页面底 <code>#F4F5F7</code>，描边 <code>#E7E9ED</code>，主/次/弱文字回 <code>#0C1116</code> / <code>#5E6672</code> / <code>#8B929C</code>；字级回 30 / 16 / 14 / 12 / 11sp、标题字距 -0.02；页边距 20dp、卡片圆角 24dp、列表行 18dp、间距 10dp</td>
<td>跟 1.1 的观感接上，不再像换了个应用</td>
</tr>
<tr>
<td><b>1.1.4</b></td>
<td>胶囊不再被削平：底栏选中胶囊的圆角从写死的 13dp 改为 <code>@dimen/胶囊圆角</code>（100dp），筛选芯片的圆角按高度给到 16.5dp（33dp 高的一半），压扁的椭圆回到完整胶囊</td>
<td>该圆的地方是圆的，边角不再像被切掉一块</td>
</tr>
<tr>
<td><b>1.1.4</b></td>
<td>弹窗统一：新增 <code>主题_对话框</code> / <code>形状_对话框</code>（白底、24dp 圆角、品牌绿按钮、无海拔染色），导出报告、一键校准、清空记录、应用详情的提示全部套用</td>
<td>弹窗跟四个页面同一套语言，不再是 Material 默认的紫灰底</td>
</tr>
<tr>
<td><b>1.1.4</b></td>
<td>保留 1.1.3 的功能：GitHub 卡片、HTML 报告导出（只留 CSV 与 HTML）、开关行说明、机型三项检查、浮窗吸边、三字筛选标签</td>
<td>功能不回退</td>
</tr>
</table>

## 1.1.3 做了什么

1.1.3 是「界面统一重排」的一版：不新增页面结构，把配色、字号、圆角、间距定成一套新规矩，四个页面一起对齐；顺带补了源码入口与网页报告。

<table>
<tr>
<th align="left">版本</th>
<th align="left">改了什么</th>
<th align="left">能感觉到的地方</th>
</tr>
<tr>
<td><b>1.1.3</b></td>
<td>整套视觉重定：品牌色换成更沉的玉绿 <code>#0F9D7A</code>（深 <code>#076753</code>、浅 <code>#E7F5F0</code>），页面底色提亮到 <code>#F6F7F9</code>，卡片靠 <code>#E9EDF1</code> 描边与留白分层；字号由 30/16/14/12/11sp 收到 28/15.5/13.5/11.5/10.5sp，标题字距收到 -0.03</td>
<td>浅色底上对比更稳，一页读下来有主次，不再一片同样大小</td>
</tr>
<tr>
<td><b>1.1.3</b></td>
<td>圆角与留白统一走尺寸令牌：页边距 18dp、卡片圆角 22dp、列表行 16dp、卡片间距 12dp、新增 <code>胶囊圆角</code>；卡片与列表的 drawable 改为引用令牌，不再是各处写死的 24dp / 18dp</td>
<td>以后改一处，四个页面一起变，不会一页圆一页方</td>
</tr>
<tr>
<td><b>1.1.3</b></td>
<td>设置页新增 GitHub 卡片，点一下交给浏览器打开 <code>https://github.com/H-9W/PermissionLens</code>；关于页同样可跳，外链一律出 WebView</td>
<td>看源码、提问题有个正经入口，不用再翻说明找地址</td>
</tr>
<tr>
<td><b>1.1.3</b></td>
<td>导出从 JSON 改成 HTML 报告：新增 <code>report_template.html</code> 模板，统计应用 / 权限 / 后台 / 拒绝数，带吸顶表头与允许 / 拒绝胶囊，可打印；<b>只保留 CSV 与 HTML</b>，JSON 与 org.json 依赖一起删掉</td>
<td>报告双击就能看，也能直接打印留档</td>
</tr>
<tr>
<td><b>1.1.3</b></td>
<td>五个监控开关改成「一行一开关 + 一句说明」，整行可点；通知被系统关掉、电池优化没允许时当场提示</td>
<td>不用猜每个开关到底管什么</td>
</tr>
<tr>
<td><b>1.1.3</b></td>
<td>手机适配区改成机型一行（厂商 · 型号 · Android 版本 · HyperOS / ColorOS / OriginOS / HarmonyOS），电池优化 / 悬浮窗 / 通知逐项打勾</td>
<td>哪一项没放行，一眼看得见</td>
</tr>
<tr>
<td><b>1.1.3</b></td>
<td>悬浮窗重做：顶行加品牌色圆点与相对时间，被拒绝时圆点转红；松手吸到最近的左右边（220ms 动画），位置存进 <code>悬浮窗位置.xml</code>；收敛改用实测宽高</td>
<td>浮窗不再随手一扔就找不着，下次还在原地</td>
</tr>
<tr>
<td><b>1.1.3</b></td>
<td>应用页筛选标签改三个字：<code>全部 / 第三方 / 系统 / 敏感 / 有记录</code>；芯片内边距 10dp、高 33dp、字 12.5sp，去掉横向滚动，五个一排放得下</td>
<td>不用左右滑着找筛选条件</td>
</tr>
</table>

## 更早的版本做了什么

每个版本单独一行，旧行不改不合并。

<table>
<tr>
<th align="left">版本</th>
<th align="left">改了什么</th>
<th align="left">能感觉到的地方</th>
</tr>
<tr>
<td><b>1.1.2</b></td>
<td>权限卡不再一行挤三段：原始权限名去掉人人都一样的 <code>android.permission.</code> 前缀，长名字不再截成 <code>PACKA…</code>；第二行信息允许折两行，「最近 X 分钟前」不会被切掉</td>
<td>一眼能认出是哪条权限，不再靠猜</td>
</tr>
<tr>
<td><b>1.1.2</b></td>
<td>管控弹窗按新样式重做：纯白面板、灰色分组块、绿色单选圈、实心绿色「确认修改」胶囊按钮；没有中文名也没有单独说明的权限统一写「系统自带权限」，应用详情里直接省掉说明这一行</td>
<td>弹窗和四个页面对得上，行高更齐、一屏看得更多</td>
</tr>
<tr>
<td><b>1.1.1</b></td>
<td>权限名不再整行大写（<code>ACCESS DOWNLOAD MANAGER</code> → Access Download Manager），下载管理、GPS 定位、设备识别码等常见权限补了中文名；时间只到分钟；顶部徽标改成「已授予 40 / 42」</td>
<td>读得懂、算得清、不喊叫</td>
</tr>
<tr>
<td><b>1.1.1</b></td>
<td>修掉一个闪退：从通知或外部入口直开设置页时，页面没建好就去读开关状态会退回桌面；版本号改为直接读安装包</td>
<td>直开设置不再崩，界面版本号永远和安装包一致</td>
</tr>
<tr>
<td><b>1.1</b></td>
<td>应用详情改整页单列表、三页只刷变化的行、权限详情先出标题、后台运行独立整页、新记录改成「有 N 条新记录」胶囊、权限页三种排序、底栏与整套界面重做</td>
<td>从「能用」变成「顺手」</td>
</tr>
</table>

1.1 相对 1.0.3 的帧率实测（PELM00 · Android 13 · 1080×2400 · 每页滑动 10 秒）：

<table>
<tr>
<th align="left">页面</th>
<th align="right">掉帧率 1.0.3 → 1.1</th>
<th align="right">帧耗时中位数</th>
<th align="left">说明</th>
</tr>
<tr><td><b>应用</b></td><td align="right">31.47% → <b>9.18%</b></td><td align="right">34 ms → 20 ms</td><td>379 个应用长列表（测于 1.1 的 OPPO 机）</td></tr>
<tr><td><b>实时</b></td><td align="right">36.05% → <b>7.11%</b></td><td align="right">34 ms → 19 ms</td><td>每秒一轮刷新，只提交变化的行</td></tr>
<tr><td><b>应用详情</b></td><td align="right">25.74% → <b>0.70%</b></td><td align="right">32 ms → 8 ms</td><td>整页单列表，只绑定屏内行</td></tr>
<tr><td><b>权限详情</b></td><td align="right">滚动 3.90%</td><td align="right">热启动 181 ms · 冷启动 260 ms</td><td>标题先出、统计后补</td></tr>
</table>

更多细节见 [CHANGELOG.md](CHANGELOG.md) 与 [使用说明.md](使用说明.md)。


## 架构与数据流

五层结构，界面与服务通过轻事件总线通信，采集只读系统命令，写入本地 SQLite。没有任何自建守护进程，也不需要联网（除了检查更新那一下）。

<img src="docs/diagrams/architecture.svg" width="100%" alt="分层架构">

一次采集到上屏的完整链路：

```mermaid
flowchart LR
    A["dumpsys appops<br/>全量状态转储"] --> B["历史解析器<br/>4 条正则剥离"]
    B --> C{"事件指纹<br/>是否已入库"}
    C -- 新事件 --> D[("权限鉴视.db<br/>事件表")]
    C -- 重复 --> E["丢弃"]
    A --> S["快照采集器<br/>一轮只读一次系统"]
    S --> F["实时页<br/>时间轴 + 后台运行"]
    S --> G["权限页<br/>汇总 + 排序"]
    D --> F
    D --> G
    D --> H["通知 / 悬浮窗<br/>只报当前应用"]
    F --> I["只刷变化的行"]
    G --> I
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
<tr><td>界面</td><td>AppCompat + Material Components</td><td>1.7.0 / 1.12.0 · Material 3 DayNight · 自定义绿色主色</td></tr>
<tr><td>列表</td><td>RecyclerView</td><td>1.1.0 · 固定尺寸、只刷变化行、关闭条目动画</td></tr>
<tr><td>高权限</td><td>Root / Shizuku</td><td>dev.rikka.shizuku 13.1.5</td></tr>
<tr><td>存储</td><td>SQLite</td><td>4 张表 · 5 个索引 · 指纹幂等插入</td></tr>
<tr><td>SDK</td><td>compileSdk 36 / minSdk 26 / targetSdk 35</td><td>Android 8.0 及以上</td></tr>
</table>

## 本地数据模型

所有记录只落本地 `权限鉴视.db`，卸载即删。事件表靠「指纹」唯一键去重，同一轮采集跑两遍不会写两遍。

<img src="docs/diagrams/schema.svg" width="100%" alt="本地数据模型">

<table>
<tr>
<th align="left">表</th>
<th align="left">主键</th>
<th align="left">写入时机</th>
<th align="right">实测规模</th>
</tr>
<tr><td><b>应用表</b></td><td><code>包名</code></td><td>应用页刷新时扫 <code>pm list packages -U -f</code>，再补 PackageManager 详情</td><td align="right">456 行</td></tr>
<tr><td><b>权限表</b></td><td><code>(包名, 权限名)</code></td><td>点开某个应用时合并 <code>dumpsys package</code> 与 <code>appops get</code></td><td align="right">按需增长</td></tr>
<tr><td><b>事件表</b></td><td><code>编号</code> · <code>指纹</code> 唯一</td><td>每轮采集解析出新的 AppOps 调用记录后插入</td><td align="right">按使用增长</td></tr>
<tr><td><b>管控日志表</b></td><td><code>编号</code></td><td>每次在界面里改权限都写一条，记动作与结果</td><td align="right">按操作增长</td></tr>
</table>

## 双通道与降级

应用本身能装、能开、能看界面；要读**全量应用清单**和**实时权限记录**，需要一个高权限通道。两者任选其一，也可以都开。

```mermaid
flowchart TD
    S["启动 / 点检测授权"] --> R{"Root 可用?<br/>id 含 uid=0"}
    R -- 是 --> RR["根权限通道<br/>常驻 su 会话 · uid=0"]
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
<td><code>su</code> 常驻会话 · uid=0</td>
<td>全量清单、AppOps 状态、授权与撤销</td>
<td>KernelSU（实测）/ Magisk，并在管理器里放行本应用（选「始终允许」后不再弹窗）</td>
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

实测过的机型与系统：

<table>
<tr>
<th align="left">系统</th>
<th align="center">状态</th>
<th align="left">说明</th>
</tr>
<tr><td>ColorOS（OPPO / 一加 / realme）</td><td align="center">✅ 实测</td><td>Root 通道，380 应用；1.2.2 的界面截图与双路校准数据取自这台（PELM00 / Android 13）</td></tr>
<tr><td>HyperOS + Android 16 + KernelSU（小米 / Redmi）</td><td align="center">✅ 实测</td><td>Root 通道，456 应用 / 94 个第三方 / 41 个有记录；1.2.3 的界面截图与降噪验证取自这台（24069RA21C / Android 16 / 1220×2712）。这台系统的 <code>adb shell input tap|swipe</code> 会被 <code>INJECT_EVENTS</code> 权限挡掉，自动化切页只能用 <code>--ei page N</code></td></tr>
<tr><td>OriginOS（vivo / iQOO）</td><td align="center">⚠️ 未验证</td><td>适配入口已内置，跳转路径可能随版本变化</td></tr>
<tr><td>原生 Android 12–16</td><td align="center">⚠️ 未验证</td><td>无厂商改动，理论上最省事，欢迎回报结果</td></tr>
</table>

> 探测失败会自动重探并换通道重试一次，连接状态变化实时广播到界面；无悬浮窗权限时开关自动回弹并跳转系统授权页。

## 权限状态与判定

<table>
<tr>
<th align="center">状态</th>
<th align="left">含义</th>
<th align="center">可管控</th>
<th align="left">来源</th>
</tr>
<tr><td align="center">🟢 <b>已授予</b></td><td>运行时权限已授予</td><td align="center">是</td><td><code>runtime permissions: granted=true</code></td></tr>
<tr><td align="center">🟠 <b>仅前台</b></td><td>AppOps 为 <code>foreground</code>，切后台后禁止使用</td><td align="center">是</td><td><code>appops get</code> 的模式位</td></tr>
<tr><td align="center">🔴 <b>已拒绝</b></td><td>已撤销或被用户拒绝</td><td align="center">是</td><td><code>granted=false</code> / AppOps <code>ignore</code></td></tr>
<tr><td align="center">🔵 <b>系统固定</b></td><td>签名 / 特权权限被系统策略固定，不可改</td><td align="center">否</td><td><code>protectionLevel</code> 非危险位</td></tr>
<tr><td align="center">⚪ <b>未申请</b></td><td>应用未声明该权限</td><td align="center">否</td><td>清单里没有 <code>uses-permission</code></td></tr>
</table>

可管控条件：已声明 **且** 危险权限（`protectionLevel` 基础位 = 1）**且** 非系统固定。签名 / 特权权限一律显示「系统固定」，不给入口。

## 改权限时到底执行了什么

界面上的每一次点击都对应一条系统命令。命令先过「命令守卫」再进通道，包名与操作名都做正则白名单校验，防止拼接注入。

<table>
<tr>
<th align="left">界面动作</th>
<th align="left">实际执行</th>
<th align="left">为什么这么写</th>
</tr>
<tr>
<td><b>允许</b></td>
<td><code>pm grant &lt;包名&gt; &lt;权限&gt;</code><br><code>appops set &lt;包名&gt; &lt;操作&gt; allow</code></td>
<td>运行时权限与 AppOps 两层一起放行，只改一层会出现「显示允许但实际被拦」</td>
</tr>
<tr>
<td><b>仅前台</b></td>
<td><code>appops set &lt;包名&gt; &lt;操作&gt; foreground</code></td>
<td>切到后台立刻失效，是影响面最小的一档</td>
</tr>
<tr>
<td><b>拒绝</b></td>
<td><code>pm revoke &lt;包名&gt; &lt;权限&gt;</code><br><code>appops set &lt;包名&gt; &lt;操作&gt; ignore</code></td>
<td>撤销后再显式置为拒绝，避免被系统「自动恢复」抹掉</td>
</tr>
<tr>
<td><b>恢复默认</b></td>
<td><code>appops set &lt;包名&gt; &lt;操作&gt; default</code></td>
<td>交还系统默认策略，不留下手动痕迹</td>
</tr>
<tr>
<td><b>读单应用状态</b></td>
<td><code>dumpsys package &lt;包名&gt;</code><br><code>appops get &lt;包名&gt;</code></td>
<td>两份结果合并，运行时授予状态与 AppOps 模式都要</td>
</tr>
<tr>
<td><b>读全量事件</b></td>
<td><code>dumpsys appops</code></td>
<td>一次转储，用 4 条正则剥出时间、操作、前后台、结果</td>
</tr>
<tr>
<td><b>读当前前台</b></td>
<td>使用情况统计优先<br><code>dumpsys activity activities &#124; grep ResumedActivity</code></td>
<td>前者快且准，后者兜底；都取不到就不猜</td>
</tr>
<tr>
<td><b>读全量应用</b></td>
<td><code>pm list packages -U -f</code></td>
<td>带 APK 路径与 uid，方便再补图标和详情</td>
</tr>
<tr>
<td><b>读后台进程</b></td>
<td><code>ps -A -o PID,NAME</code></td>
<td>只数进程存活，不涉及权限记录；按第三方 / 系统分段</td>
</tr>
</table>

## 快速开始

**① 装上应用** —— 到 [Releases](https://github.com/H-9W/PermissionLens/releases/latest) 下载 `PermissionLens-1.4.1.apk`（debug 签名，Android 8.0+）：

```bash
adb install -r PermissionLens-1.4.1.apk
```

被系统拦截时（HyperOS 提示「安装被用户取消」）用 Root 安装：

```bash
adb push PermissionLens-1.4.1.apk /data/local/tmp/q.apk
adb shell su -c "pm install -r /data/local/tmp/q.apk"
```

**② 给一个通道** —— Root 管理器里把「权限鉴视」加进超级用户，弹窗时选「**始终允许**」；或安装 Shizuku 后在「设置 → 请求 Shizuku 授权」里放行。状态显示「**已连接：Root / Shizuku**」即可。应用只起一个常驻 su 会话，所以授权问一次就够，之后每分钟的采集都不会再弹。

**③ 打开监控** —— 「设置 → 开始实时监控」，然后回「实时」页按时间看；想改权限就进「应用」页点开某个应用，在权限右侧点「管控」。

**④ 数据不对就校准** —— 「设置 → 数据 → 一键校准数据」，会全量重读一遍，并告诉你补回了多少条、修好了多少处前后台判断。

完整步骤见 [使用说明.md](使用说明.md)，实现细节见 [设计说明.md](设计说明.md)，逐版变更见 [CHANGELOG.md](CHANGELOG.md)。

## 常见问题

<details>
<summary><b>没有 Root 也没有 Shizuku，能用吗？</b></summary>

能装、能开、能搜。但读不到全量应用清单和实时记录，实时页会提示你去开监控。想要完整能力，Root 或 Shizuku 必须有其一。
</details>

<details>
<summary><b>为什么只看到几十个应用，系统说装了三百多个？</b></summary>

小米 / 红米这类 ROM 默认限制第三方应用枚举已安装应用。到「设置 → 手机适配 → 应用列表权限」放行，或者直接给 Root。
</details>

<details>
<summary><b>实时页一直是空的？</b></summary>

三件事依次确认：通道是否「已连接」；「设置 → 开始实时监控」是否打开；系统里最近是否真的有过权限调用。`dumpsys appops` 是状态转储，没有记录过就没有条目。
</details>

<details>
<summary><b>Root 管理器一直在弹授权，怎么让它别弹？</b></summary>

1.2.2 起 Root 通道只起**一个**常驻 su 会话，之后的采集都往同一个 shell 里写，不再每条命令新起一个 su 进程。所以正常情况只在第一次问一次：在 KernelSU / Magisk 弹窗里选「**始终允许**」，之后就不会再出现。如果还在反复弹，说明会话被系统回收后重建了（后台被清、开了省电模式），把本应用加进电池优化白名单即可；也可以在设置页改用 Shizuku 通道，授权一次长期有效。
</details>

<details>
<summary><b>1.1 之后滚动真的不卡了吗？</b></summary>

卡顿的根源是整列表重建，不是数据量。1.1 起只刷变化的行，456 个应用、几百条实时记录来回滑都不再掉帧。慢的时候界面会如实写「一轮约 X 秒」，而不是假装很快。
</details>

<details>
<summary><b>刷新间隔写 1 秒，为什么记录不是一秒一条？</b></summary>

1 秒是**两轮采集的间隔**，一轮本身要跑一次 `dumpsys`，所以真实节奏是「一轮完成 → 等 1 秒 → 下一轮」。慢的时候按实际耗时算。
</details>

<details>
<summary><b>「后台运行」和下面的权限记录是一回事吗？</b></summary>

不是。后台运行只说明**进程还活着**，权限记录说明**真的调用过权限**。一个应用可以一直在后台而不碰任何敏感权限，也可以瞬间用完就退出。
</details>

<details>
<summary><b>一键校准会删掉我的记录吗？</b></summary>

不会。它只做补写与修正：把系统里有、本地缺的补回来，把前后台判断错的改对，原有记录不动。跑完会给出「整理前 / 整理后」条数对比。
</details>

<details>
<summary><b>数据存在哪？怎么彻底删掉？</b></summary>

只在应用私有目录的 `权限鉴视.db`。卸载应用即全部删除；想留档就在「设置 → 数据 → 导出」，CSV 与 HTML 报告会写到「下载 / 权限鉴视」。
</details>

<details>
<summary><b>会不会偷偷联网？</b></summary>

只在检查更新与下载新版本时联网：一次 `GET api.github.com/repos/H-9W/PermissionLens/releases/latest`，和一次指向 GitHub 资源地址的 APK 下载。请求里只有固定的 User-Agent，没有任何本地记录；下载的包直接进应用缓存并交给系统安装器。没有统计 SDK、没有崩溃上报，也没有第二个接口。清单里能看到 `INTERNET` 与 `REQUEST_INSTALL_PACKAGES` 这两条，不需要的话可以在自行构建时删掉——代价是更新只能手动装。
</details>

<details>
<summary><b>改了权限，应用会不会崩？</b></summary>

可能。把应用依赖的权限改成拒绝，它大概率会报错或功能缺失 —— 这是权限管控的正常代价。不确定就先选「仅前台」，影响面最小；出问题回「管控」选「恢复默认」。
</details>

<details>
<summary><b>APK 为什么是 debug 签名？</b></summary>

项目没有上架应用商店的打算，debug 签名便于自行构建与覆盖安装。介意的话可以自己生成 release keystore 重新签名，代码不需要改。
</details>

<details>
<summary><b>支持 Android 16 吗？</b></summary>

支持。compileSdk 36、targetSdk 35，HyperOS（Android 16）与 ColorOS 上均实测可用；低到 Android 8.0 也能装。
</details>

## 性能与体积

<table>
<tr>
<th align="left">项目</th>
<th align="left">数值</th>
<th align="left">说明</th>
</tr>
<tr><td>APK</td><td>5,984,339 字节（5.7 MB）</td><td>debug 构建，含全部词典与图标缓存逻辑</td></tr>
<tr><td>Java 代码</td><td>76 个文件 / 15,464 行</td><td>类名、方法名、字段名全中文</td></tr>
<tr><td>资源</td><td>89 个 XML / 5,484 行</td><td>布局、主题、drawable、菜单</td></tr>
<tr><td>列表刷新</td><td>只刷变化行</td><td>应用详情整页单列表，屏外行不参与绑定</td></tr>
<tr><td>全量校准</td><td>6 秒 / 456 应用</td><td>HyperOS 16 + Root 实测</td></tr>
<tr><td>事件索引</td><td>5 个</td><td>时间、包名、权限名及两组组合索引</td></tr>
<tr><td>常驻组件</td><td>1 个前台服务</td><td>无守护进程、无定时轮询任务</td></tr>
<tr><td>网络请求</td><td>仅更新时</td><td>只在检查 / 下载新版本时访问 GitHub</td></tr>
</table>

## 隐私与安全

<table>
<tr>
<th align="left">项目</th>
<th align="left">做法</th>
</tr>
<tr><td>网络</td><td>申请 <code>INTERNET</code> 权限，但只用于检查更新与下载 APK；正式地址强制 HTTPS，只有本机回环地址允许明文（排障用）</td></tr>
<tr><td>数据</td><td>只写本地 <code>权限鉴视.db</code>，卸载即删</td></tr>
<tr><td>收集</td><td>不收集设备标识、不上报崩溃、不内置统计 SDK</td></tr>
<tr><td>命令</td><td>所有拼接命令先过命令守卫：包名 <code>^[A-Za-z0-9._]{1,200}$</code>、操作名 <code>^[A-Z][A-Z0-9_()]{0,64}$</code></td></tr>
<tr><td>导出</td><td>写到 <code>下载/权限鉴视/</code>（Android 10 以下写应用外部目录）</td></tr>
</table>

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
│   │   │   ├── 界面/      主界面、四个页签、出口页（导出/报告）、应用详情、权限详情、管控历史、后台运行页、适配器、管控底部弹窗
│   │   │   ├── 服务/      前台监控服务、通知工厂、悬浮窗管理器、开机接收器
│   │   │   ├── 采集/      应用扫描器、权限状态读取器、权限操作读取器、历史解析器、
│   │   │   │               前台追踪器、前台时间线读取器、快照采集器、双重校准器、后台运行读取器、校准器
│   │   │   ├── 壳层/      Root / Shizuku 通道、常驻根会话、通道网关、进程执行器、命令守卫
│   │   │   ├── 存储/      SQLite 助手 + 应用 / 权限 / 事件 / 管控日志四个数据器
│   │   │   ├── 模型/      应用信息、权限条目、权限事件、权限汇总、权限记录
│   │   │   └── 工具/      偏好、图标缓存、系统适配、表格导出、中文词典、界面工具
│   │   └── res/           布局、drawable、Material 3 主题、底部导航菜单
│   └── build.gradle
├── docs/
│   ├── banner.png         仓库头图
│   ├── logo.svg           标志
│   ├── icon.png           应用图标 512×512
│   ├── badges/            11 枚自托管 SVG 徽章
│   ├── icons/             10 枚功能图标（24 网格描边风格）
│   ├── diagrams/          分层架构、权限词典分布、数据模型
│   ├── screenshots/       12 张真机截图（10–12 为安装链路，13–16 为 1.3.3 的设置页/更新面板/关于页/冷启动；1.4 新增的管控历史页与关于页新文案还没有真机截图；1.4.1 同样欠着这组图）
├── gradle/wrapper/        Gradle 8.14.3
├── CHANGELOG.md           逐版变更
├── 设计说明.md             架构、数据来源、界面规范、降级策略
├── 使用说明.md             安装、授权、四个页签、常见问题
├── build.gradle
├── settings.gradle
└── gradle.properties
```

> 代码是**全中文命名**的：类名、方法名、字段名、布局文件、drawable、数据库表名列名都用中文（包名与资源目录名除外，那是构建系统硬约束）。看源码不需要查词汇表。

## 版本与下载

每发一版追加一行，旧行不改。

<table>
<tr>
<th align="left">版本</th>
<th align="left">APK</th>
<th align="right">体积</th>
<th align="left">SHA-256（前 16 位）</th>
<th align="center">下载</th>
</tr>
<tr>
<td><b>v1.4.1</b><br><sub>versionCode 21 · 当前</sub></td>
<td><code>PermissionLens-1.4.1.apk</code></td>
<td align="right">5,984,339</td>
<td><code>020C24C6198C9CC6</code></td>
<td align="center"><a href="https://github.com/H-9W/PermissionLens/releases/download/v1.4.1/PermissionLens-1.4.1.apk">下载</a></td>
</tr>
<tr>
<td><b>v1.4</b><br><sub>versionCode 20</sub></td>
<td><code>PermissionLens-1.4.apk</code></td>
<td align="right">5,984,339</td>
<td><code>3FE791CF36C0FC63</code></td>
<td align="center"><a href="https://github.com/H-9W/PermissionLens/releases/download/v1.4/PermissionLens-1.4.apk">下载</a></td>
</tr>
<tr>
<td><b>v1.3.4</b><br><sub>versionCode 19</sub></td>
<td><code>PermissionLens-1.3.4.apk</code></td>
<td align="right">5,967,723</td>
<td><code>55EC42B98A3E729E</code></td>
<td align="center"><a href="https://github.com/H-9W/PermissionLens/releases/download/v1.3.4/PermissionLens-1.3.4.apk">下载</a></td>
</tr>
<tr>
<td><b>v1.3.3</b><br><sub>versionCode 18</sub></td>
<td><code>PermissionLens-1.3.3.apk</code></td>
<td align="right">5,971,819</td>
<td><code>7CFE03D8125FBBDA</code></td>
<td align="center"><a href="https://github.com/H-9W/PermissionLens/releases/download/v1.3.3/PermissionLens-1.3.3.apk">下载</a></td>
</tr>
<tr>
<td><b>v1.3.2</b><br><sub>versionCode 17</sub></td>
<td><code>PermissionLens-1.3.2.apk</code></td>
<td align="right">5,955,135</td>
<td><code>CCD7B90DA54E5947</code></td>
<td align="center"><a href="https://github.com/H-9W/PermissionLens/releases/download/v1.3.2/PermissionLens-1.3.2.apk">下载</a></td>
</tr>
<tr>
<td><b>v1.3.1</b><br><sub>versionCode 16</sub></td>
<td><code>PermissionLens-1.3.1.apk</code></td>
<td align="right">6,918,176</td>
<td><code>EFBDA7A53C919B8E</code></td>
<td align="center"><a href="https://github.com/H-9W/PermissionLens/releases/download/v1.3.1/PermissionLens-1.3.1.apk">下载</a></td>
</tr>
<tr>
<td><b>v1.3</b><br><sub>versionCode 15</sub></td>
<td><code>PermissionLens-1.3.apk</code></td>
<td align="right">6,994,002</td>
<td><code>B45CFE0BEDB12539</code></td>
<td align="center"><a href="https://github.com/H-9W/PermissionLens/releases/download/v1.3/PermissionLens-1.3.apk">下载</a></td>
</tr>
<tr>
<td><b>v1.2.3</b><br><sub>versionCode 14</sub></td>
<td><code>PermissionLens-1.2.3.apk</code></td>
<td align="right">5,939,408</td>
<td><code>364B9C832F118871</code></td>
<td align="center"><a href="https://github.com/H-9W/PermissionLens/releases/download/v1.2.3/PermissionLens-1.2.3.apk">下载</a></td>
</tr>
<tr>
<td><b>v1.2.2</b><br><sub>versionCode 13</sub></td>
<td><code>PermissionLens-1.2.2.apk</code></td>
<td align="right">6,908,531</td>
<td><code>9FEBC7B75B9F70CF</code></td>
<td align="center"><a href="https://github.com/H-9W/PermissionLens/releases/download/v1.2.2/PermissionLens-1.2.2.apk">下载</a></td>
</tr>
<tr>
<td><b>v1.2.1</b><br><sub>versionCode 12</sub></td>
<td><code>PermissionLens-1.2.1.apk</code></td>
<td align="right">5,820,325</td>
<td><code>80BC7C4794E2EB31</code></td>
<td align="center"><a href="https://github.com/H-9W/PermissionLens/releases/download/v1.2.1/PermissionLens-1.2.1.apk">下载</a></td>
</tr>
<tr>
<td><b>v1.2</b><br><sub>versionCode 11</sub></td>
<td><code>PermissionLens-1.2.apk</code></td>
<td align="right">6,855,700</td>
<td><code>4134B8213380259B</code></td>
<td align="center"><a href="https://github.com/H-9W/PermissionLens/releases/download/v1.2/PermissionLens-1.2.apk">下载</a></td>
</tr>
<tr>
<td><b>v1.1.4</b><br><sub>versionCode 10</sub></td>
<td><code>PermissionLens-1.2.1.apk</code></td>
<td align="right">5,805,398</td>
<td><code>FE1C8BE46666 552F</code></td>
<td align="center"><a href="https://github.com/H-9W/PermissionLens/releases/download/v1.1.4/PermissionLens-1.2.1.apk">下载</a></td>
</tr>
<tr>
<td><b>v1.1.2</b><br><sub>versionCode 7</sub></td>
<td><code>PermissionLens-1.1.2.apk</code></td>
<td align="right">6,829,170</td>
<td><code>2474864679226710</code></td>
<td align="center"><a href="https://github.com/H-9W/PermissionLens/releases/download/v1.1.2/PermissionLens-1.1.2.apk">下载</a></td>
</tr>
<tr>
<td><b>v1.1</b><br><sub>versionCode 5</sub></td>
<td><code>PermissionLens-1.1.apk</code></td>
<td align="right">6,816,483</td>
<td><code>7B1BBD9B548E74F4</code></td>
<td align="center"><a href="https://github.com/H-9W/PermissionLens/releases/download/v1.1/PermissionLens-1.1.apk">下载</a></td>
</tr>
<tr>
<td><b>v1.0.3</b><br><sub>versionCode 4</sub></td>
<td><code>PermissionLens-1.0.3.apk</code></td>
<td align="right">5,808,954</td>
<td><code>91988AF9D026FC5C</code></td>
<td align="center"><a href="https://github.com/H-9W/PermissionLens/releases/download/v1.0.3/PermissionLens-1.0.3.apk">下载</a></td>
</tr>
<tr>
<td><b>v1.0.2</b><br><sub>versionCode 3</sub></td>
<td><code>PermissionLens-1.0.2.apk</code></td>
<td align="right">5,790,526</td>
<td><code>6AFDC1A5983B6D29</code></td>
<td align="center"><a href="https://github.com/H-9W/PermissionLens/releases/download/v1.0.2/PermissionLens-1.0.2.apk">下载</a></td>
</tr>
<tr>
<td><b>v1.0.1</b><br><sub>versionCode 2</sub></td>
<td><code>PermissionLens-1.0.1.apk</code></td>
<td align="right">5,721,195</td>
<td><code>FEB40D5466F60687</code></td>
<td align="center"><a href="https://github.com/H-9W/PermissionLens/releases/download/v1.0.1/PermissionLens-1.0.1.apk">下载</a></td>
</tr>
<tr>
<td><b>v1.0</b><br><sub>versionCode 1</sub></td>
<td><code>PermissionLens-1.0.apk</code></td>
<td align="right">6,769,827</td>
<td><code>87EB784C1845D4CA</code></td>
<td align="center"><a href="https://github.com/H-9W/PermissionLens/releases/download/v1.0/PermissionLens-1.0.apk">下载</a></td>
</tr>
</table>

## 版本历史

<table>
<tr>
<th align="left">版本</th>
<th align="left">变更</th>
</tr>
<tr>
<td><b>v1.4.1</b><br><sub>当前版本</sub><br><sub>versionCode 21</sub></td>
<td>1.4 的收口版，不加功能，修三处「回执自己」的毛病。<b>管控日志跟着保留期清理</b>：<code>管控日志数据器</code> 补 <code>清理(早于毫秒)</code>，与使用记录共用一套天数，监控服务每小时的清理、设置页改天数、一键校准三处同时调用——此前这张表只涨不落，批量管控一次写几十条，「保留 7 天」根本管不到它。<b>管控历史按应用收窄</b>：从应用详情右上角进来时带包名，<code>查询最新(包名, 限制)</code> 在 SQL 里 <code>WHERE 包名=?</code>（不是先取 500 条再内存过滤，否则全机记录一多，老应用会被挤出窗口、看着像一次都没管过），页顶多一行「只看「应用名」· 查看全部 ›」，点一下回全机。<b>批量可中途停止</b>：进度框加「停止」，<code>volatile 请求停止</code> 逐条检查，已写进去的照样记日志、没轮到的权限原样不动，收尾按「已处理 X / N、成功、失败」汇总，标题写「已停止」。界面未新增像素。versionCode 20 → 21。</td>
</tr>
<tr>
<td><b>v1.4</b><br><sub>versionCode 20</sub></td>
<td>把「当场改掉」补成闭环。<b>管控历史</b>成页：读 <code>管控日志表</code>，一行一条（时间、应用、哪项权限、改成什么、成没成），可按全部 / 成功 / 失败筛，点开看系统原话——成功了留的是真正执行的那条命令，失败了留的是系统返回的摘要；设置页「数据」卡里加入口，副标题随时说「已记 N 次，其中 M 次没成」。<b>批量管控</b>：应用详情右上角「更多」里「全部改为仅前台 / 全部改为拒绝」，只挑能管控、状态还不对、当前系统真能执行的项，逐条写入并显示 <code>i / N · 成功 X</code>，结束弹成功与失败条数；系统应用批量拒绝先警示可能影响拨号、短信、输入法。命令统一收到新的 <code>工具/管控命令</code>，单条弹窗与批量不再各拼一套。顺手修：「清空全部记录」此前只删使用记录，弹窗却写着连管控日志一起删；这次补上 <code>管控日志数据器.清空()</code>。界面骨架未动。versionCode 19 → 20。</td>
</tr>
<tr>
<td><b>v1.3.4</b><br><sub>versionCode 19</sub></td>
<td>只修「点页签切过去那一帧」：切页不再每次走 <code>FragmentManager</code>（原来是 <code>beginTransaction</code> + <code>show</code> + <code>commitNowAllowingStateLoss</code>，<code>onHiddenChanged</code> 与整容器重新布局都跟着点击跑一遍）；四个页面本来就都在容器里，改成切页只改 <code>VISIBLE / INVISIBLE</code>，只有某页第一次出现才 <code>add</code> 一次。切页后的查库刷新再延到 250ms 之后，判断从 <code>Fragment.isHidden()</code> 改成看视图 <code>VISIBLE</code>，切走就不刷。保留 <code>临时关闭刷新</code> 开关做对照：1.3.3 上关掉它，切页 p99 从 150ms 掉到 61ms，这次改动方向就是这么定下来的。界面未改，versionCode 18 → 19。</td>
</tr>
<tr>
<td><b>v1.3.3</b><br><sub>versionCode 18</sub></td>
<td>三件事：底栏重做成「电量检测系统」那种悬浮胶囊（手势从按下的瞬间就接管、胶囊贴手指、松手 160ms 吸附），顺手修掉 1.3.2 里被 insets 吃成 43dp 的底栏高度、把玻璃改成自绘（原来走 background 在 ColorOS 上被吃成透明）；切页去掉 <code>setTypeface(BOLD)</code> 的字重重排、只刷旧新两项颜色、把另外三页预热，<code>gfxinfo</code> 的 janky 从 23.53% 降到 15.38%、p90 从 73ms 降到 53ms；冷启动补 <code>enforceNavigationBarContrast=false</code> 与 <code>windowSplashScreenBackground</code>、布局铺到手势条底下，第一帧就是页面底色。界面侧重排设置页（纯白卡片不描边、卡内不再套白行、按钮两列等宽、授权通道「已通 N/4」胶囊、检查更新升级成带进度条的面板），关于页从 WebView 换成原生页并把检查更新做成一块完整的卡。versionCode 17 → 18。</td>
</tr>
<tr>
<td><b>v1.3.2</b><br><sub>versionCode 17</sub></td>
<td>1.3.1 那条在线更新的第二次打磨，不加新功能：下载进度从「某一次界面」改成静态状态（<code>下载目标 / 下载已 / 下载总 / 进度框</code>），切页面回来能重新摆出进度框，设置页那行每 800ms 跟着写「正在下载 42%」；下载完成时把版本名记进 <code>待安装版本</code>，「装上了没有」不再从文件名猜；失败或取消时删掉 <code>*.part</code>，缓存里不留半个 APK；「已下未装」那一行变成可点的「点这里安装 / 去安装」，点一下直接续装而不是重新检查重下；检查失败给「重试」；发现新版本的弹窗把「稍后」与「跳过这个版本」拆成两个按钮；主界面销毁时收起进度框。versionCode 16 → 17。</td>
</tr>
<tr>
<td><b>v1.3.1</b><br><sub>versionCode 16</sub></td>
<td>装进应用内的在线更新：设置页「检查更新」整行入口 + 启动 12 小时节流检查，读 GitHub 的 <code>releases/latest</code>、按版本段比数字，有新版就询问，选择更新后在应用里下载（进度、体积、可取消、跟重定向、先写 <code>.part</code>）、经 <code>FileProvider</code> 交给系统安装器，全程不跳浏览器与仓库；「安装未知应用」只引导一次，回来自动续装。为此新增 <code>INTERNET</code> 与 <code>REQUEST_INSTALL_PACKAGES</code>，隐私口径改为「只在检查/下载更新时联网」，正式地址仍强制 HTTPS。同版修三处：列表的「已授予 x / y」改用 <code>权限表</code> 的实时口径，与详情页对齐；风险分的后台占比只统计已判定的前后台记录，不再把早期未判定记录算成后台；应用行长名称改由右侧竖排徽标让出整宽。versionCode 15 → 16。</td>
</tr>
<tr>
<td><b>v1.3</b><br><sub>versionCode 15</sub></td>
<td>给每个应用算一个 0–100 的风险分（高危权限、后台占比、被拒重试、影子活跃四类证据，系统应用 55% 折算），规则写在 <code>风险评分器</code> 里、理由逐条显示；应用页改为按风险降序、筛选新增「高风险」档、第三格统计换成「高风险 N」，行内只在高低两档显示分数；详情页加风险胶囊与依据说明；新增 <code>--es open 包名</code> 排障入口；versionCode 14 → 15。</td>
</tr>
<tr>
<td><b>v1.2.3</b><br><sub>versionCode 14</sub></td>
<td>修掉 1.2.2 那条形同虚设的实时页过滤（原来拿中文名比操作名，条件恒假，现按 <code>USAGE_STATS</code> 权限名判）；权限词典新增噪音权限表与 <code>是否噪音权限()</code>，<code>GET_USAGE_STATS</code> 归入噪音、补 <code>START_FOREGROUND</code> 别名；权限页新增「系统噪音」降权排序与「· 系统噪音」标记（只排序不改计数）；统计里彻底跳过本应用，「主要来源」不再出现自己；页面入口补纯 ASCII 的 <code>--ei page N</code> 键；在 Android 16 / HyperOS 3 的 Redmi 机器上验收；versionCode 13 → 14。</td>
</tr>
<tr>
<td><b>v1.2.2</b><br><sub>versionCode 13</sub></td>
<td>四个页签整体重排（页头副标题与标题同行、统计数字与标签同一行三段等分、间距与分段条统一到尺寸令牌）；监控升为双路，第二路读 <code>dumpsys activity recents</code> 前台时间线，与 <code>appops</code> 逐条交叉校准并写入「一致 / 已校准 / 存疑」；导出拆成设置入口 → 导出页 → 报告内容页三级，报告表格固定列宽不再把时间拆成三行；实时页重做总览与双路核对行；Root 改常驻 su 会话，授权一次不再每秒弹窗；统计剔除本应用自采集噪音。</td>
</tr>
<tr>
<td><b>v1.2.1</b><br><sub>versionCode 12</sub></td>
<td>底栏从「高斯模糊 + 固定玻璃」改成真透明可滑动：<code>#12FFFFFF</code> 底、细描边、30dp 圆角，胶囊由画布直绘并跟手移动、松手吸附切页；四处页面的 6 组筛选芯片换成 <code>滑动分段条</code>，等分铺满整行、同样能滑；删掉整页截屏模糊线程，卡顿根因去掉；实时页并排两块等高，应用页与权限页统计卡内边距统一 16dp 与列表对齐；versionCode 12 / versionName 1.2.1。</td>
</tr>
<tr>
<td><b>v1.1.4</b><br><sub>versionCode 10</sub></td>
<td>观感回到 1.1：品牌绿、底色、描边、文字色、字号、页边距、卡片圆角回到 1.1 的数值；底栏与筛选芯片圆角按高度给满，不再被削平；导出报告、一键校准、清空记录弹窗统一成白底 24dp 圆角品牌绿按钮；1.1.3 的 GitHub 卡片、HTML 报告、开关说明、机型三项检查、浮窗吸边、三字筛选全部保留。</td>
</tr>
<tr>
<td><b>v1.1.3</b><br><sub>versionCode 8</sub></td>
<td>整套视觉重定（品牌绿换玉绿、字号统一收小一档、页边距 18dp / 卡片圆角 22dp / 行圆角 16dp）；设置页新增 GitHub 仓库卡片；导出改为独立 HTML 网页报告并去掉 JSON；五个监控开关各配一句说明、整行可点；手机适配把机型与三项检查写在一屏；悬浮窗顶行加圆点与时间、被拒绝变红、松手吸边并记住位置；应用页筛选改成全部 / 第三方 / 系统 / 敏感 / 有记录。</td>
</tr>
<tr>
<td><b>v1.1.2</b><br><sub>versionCode 7</sub></td>
<td>权限卡不再一行挤三段：原始权限名去掉 <code>android.permission.</code> 前缀，长名字不再被截断，第二行信息允许折两行；没有中文名也没有单独说明的权限统一写「系统自带权限」，应用详情里省掉说明那一行；管控弹窗按新样式重做 —— 纯白面板、灰色分组块、绿色单选圈、实心绿色「确认修改」胶囊按钮。</td>
</tr>
<tr>
<td><b>v1.1.1</b><br><sub>versionCode 6</sub></td>
<td>没有中文名的权限不再整行大写（<code>ACCESS DOWNLOAD MANAGER</code> → Access Download Manager），下载管理 / GPS 定位 / 设备识别码等常见权限补中文名；时间只显示到分钟；顶部徽标改为「已授予 40 / 42」；修掉从通知或外部入口直开设置页的闪退；版本号改为直接读安装包。</td>
</tr>
<tr>
<td><b>v1.1</b><br><sub>versionCode 5</sub></td>
<td>全面治「卡」：应用详情改整页单列表，只处理屏内行；实时 / 权限 / 应用三页只更新变化的行；权限详情页先出标题与统计随后补；后台运行改为独立整页，第三方与系统分段；翻旧记录不再被顶走，顶部出现「有 N 条新记录，点这里查看」；权限页新增按次数 / 最近使用 / 名称排序；底栏与整套界面重做（配色、圆角、字号、图标、浅绿选中胶囊）。</td>
</tr>
<tr>
<td><b>v1.0.3</b><br><sub>versionCode 4</sub></td>
<td>「实时」与「权限」共用同一次采集、同一个更新时间；实时页新增「后台运行」卡片；设置 → 数据新增「一键校准数据」；「手机适配」四个入口真正能打开；悬浮窗过渡改为平滑动画；Root 与 Shizuku 一轮只读一次系统，失败自动换通道重试。</td>
</tr>
<tr>
<td><b>v1.0.2</b><br><sub>versionCode 3</sub></td>
<td>悬浮窗改为半透明卡片，展开 5 秒收球、可拖动贴边；「权限」页每一项可点开看来源应用、次数与前后台分布；只给英文名的系统权限补中文含义。</td>
</tr>
<tr>
<td><b>v1.0.1</b><br><sub>versionCode 2</sub></td>
<td>悬浮窗与通知只跟随当前前台应用；当前应用本轮无记录时回查最近一条并标注「最近一次」；启动时恢复上次开启的监控与浮窗。</td>
</tr>
<tr>
<td><b>v1.0</b><br><sub>versionCode 1</sub></td>
<td>首个正式版：四个页签、权限清单与一键管控、实时时间轴、权限汇总、悬浮窗与常驻通知、CSV 导出、手机适配指引。</td>
</tr>
</table>

逐版细节（含每版实测数据）见 [CHANGELOG.md](CHANGELOG.md)。

## 已知限制

- HyperOS / MIUI 会限制第三方应用枚举已安装应用，需要 Root 或系统「获取应用列表」授权，否则只能读到少量应用。
- 部分厂商把权限策略上收到安全中心，`appops` 写入会被忽略，界面会显示失败原因。
- `dumpsys appops` 是状态转储，只有系统实际记录过的操作才有条目；纯系统噪音操作默认折叠（可在设置里打开）。
- 「后台运行」只读进程存活状态，与权限调用是两套数据，不要混着看。
- 修改系统权限有风险，**请自行确认你在做什么**。本项目按现状提供，不对设备变砖、应用异常、数据丢失负责。

## 路线图

<table>
<tr>
<th align="left">方向</th>
<th align="left">状态</th>
<th align="left">说明</th>
</tr>
<tr><td>按天聚合的趋势图</td><td>计划中</td><td>把每天各权限的调用次数画成折线，看长期变化</td></tr>
<tr><td>管控规则批量应用</td><td>计划中</td><td>一次性把某个应用的所有后台权限改成「仅前台」</td></tr>
<tr><td>release 签名与体积优化</td><td>计划中</td><td>R8 压缩 + 自有 keystore，目标 3 MB 以内</td></tr>
<tr><td>详情页骨架屏</td><td>计划中</td><td>统计补齐前先用占位条，避免数字跳动</td></tr>
<tr><td>英文界面</td><td>暂不做</td><td>代码与文案以中文为先，英文只在 README 提供摘要</td></tr>
</table>

## 贡献

- 发现机型适配问题，请附 ROM 名称、Android 版本、通道类型（Root / Shizuku）与相关页面截图。
- 提 PR 请保持全中文命名风格；新增权限或操作请同时补进 `工具/权限词典.java`。
- 不接受把数据上报到远端、加入统计 SDK、把联网用在「检查更新 / 下载安装包」以外的任何用途。

## 许可证

[MIT](LICENSE)

---

<details>
<summary><b>English</b></summary>

**PermissionLens** is a pure-Java Android app that turns the system's hidden AppOps log into something readable: *which app*, *when*, *foreground or background*, *which permission*, *granted or denied* — and lets you flip each permission to **allow / foreground-only / deny / default** with one tap.

<table>
<tr><th align="left">What</th><th align="left">How</th></tr>
<tr><td>Version</td><td>v1.3 — every app now gets a 0–100 risk score built from four transparent rules: granted level-3 permissions (+10 each, capped at 40), the share of calls made in the background (up to +20), retries after being denied (up to +12), and staying active in the background after 72h without a foreground visit (+12); system apps are scaled to 55%. The Apps tab sorts by score, adds a “高风险” filter and shows the score only for the high / very-high tiers; the detail header shows the score plus a per-rule breakdown, explicitly labelled as a ranking aid rather than a security verdict; a new <code>--es open &lt;pkg&gt;</code> entry point jumps straight to an app detail page for automated checks</td></tr>
<tr><td>UI</td><td>Material 3, edge-to-edge, custom green seed color, four tabs: Apps · Live · Permissions · Settings</td></tr>
<tr><td>Privilege</td><td>Root (<code>uid=0</code>) or Shizuku (<code>uid=2000</code>); without either, a limited read-only mode</td></tr>
<tr><td>Data</td><td>Parses <code>pm list packages</code>, <code>dumpsys package</code>, <code>appops get</code>, <code>dumpsys appops</code>, <code>dumpsys activity recents</code>, <code>ps -A</code> — no daemon, no network</td></tr>
<tr><td>Storage</td><td>Four SQLite tables deduplicated by an event fingerprint; one-tap calibration re-reads everything and fixes wrong foreground / background flags</td></tr>
<tr><td>Privacy</td><td><code>INTERNET</code> is used once per update check to read GitHub Releases and to download the APK; nothing else leaves the device, all records stay in a local database</td></tr>
<tr><td>Source</td><td>76 Java files / 15,464 lines, fully Chinese-identified classes / methods / layouts / DB columns, no Kotlin or Compose</td></tr>
</table>

Build: AGP 8.10.0 · Gradle 8.14.3 · JDK 17 · minSdk 26 · targetSdk 35. Download the latest APK (5.7 MB, v1.3.3) from [Releases](https://github.com/H-9W/PermissionLens/releases/latest).

</details>









