## 权限鉴视 1.2.1 · 底栏能滑，切页不卡

这一版修的是 1.2 的两处硬伤：底栏和页面上那排筛选，改成真正透明、能跟着手滑的悬浮条；切页时整页截屏再模糊造成的大卡顿，把根因直接删掉，顺带把几处对不齐的排版重排。`versionCode 12` / `versionName 1.2.1`，覆盖安装即可升级，数据库与历史记录全部保留。

### 底栏真透明，还能拖

1. **只留一层极淡的白。** `bg_nav_glass.xml` 从 `#CCFFFFFF` 收到 `#12FFFFFF`，配 1dp `#2EFFFFFF` 描边和 30dp 圆角，列表从下面滑过去看得见。
2. **胶囊画在画布上。** 新增 `滑动底栏.java`，选中的椭圆用 `onDraw` + `drawRoundRect` 直接画，不再是一个子 View（它一旦是子 View 就会把底栏高度撑开，把整页内容顶飞）。
3. **按住能拖。** `onInterceptTouchEvent` 里按 `getScaledTouchSlop` 判断，横向位移超过阈值才拦截；拖动中胶囊跟着手指在四个页签之间移动，松手按最近一格吸附并回调切页；轻点仍是原来那样直接切。

### 六组筛选换成等分分段条

4. **新增 `滑动分段条.java` + `bg_slider_pill.xml`**（`#2412A17B` 填充、1dp `#3312A17B` 描边）。
5. **四处页面、六组芯片全部替换。** 实时页的「全部 / 前台 / 后台 / 被拒绝 / 含噪音」、应用页的「全部 / 第三方 / 系统 / 敏感 / 有记录」、权限页的「按次数 / 最近使用 / 名称」、设置页的「自动 / Root / Shizuku」与「秒」「天」，都改成每格 `weight=1` 等分铺满整行，不再是宽度不齐、右侧留白。
6. **同样能滑。** 胶囊跟手移动、松手吸附，拖动时文字实时高亮最近一格。

### 卡顿的根因删掉了

7. **不再截屏模糊。** 1.2 每次切页都把整页缩成 1/5 截图、裁出导航那条再上 `RenderEffect` 高斯模糊；这一版整套 `模糊底` / `玻璃线程` / `玻璃任务` / `更新玻璃()` 连同每页 `postDelayed 380ms` 的重复触发一起删掉，`activity_main.xml` 去掉 `nav_blur`。
8. **胶囊直绘。** 少一层 View、少一轮 `requestLayout`，切页与滚动不再一顿一顿。

### 排版重对

9. **并排两块等高。** 实时页前台 / 后台卡片加 `layout_gravity="fill_vertical"`、外层 `baselineAligned=false`，不再一高一矮。
10. **统计与列表同一条竖线。** 应用页、权限页顶部统计卡内边距统一 16dp，三段文字按 start / 居中 / end 对齐，和搜索框、列表项左边线对齐。

### 1.2 的功能都在

前台 / 后台分家各进二级页、四个页面顶部统计、检测四项与手机适配五行清单、玻璃导航的留白与避让，全部保留。

### 实测（小米 · HyperOS · Android 16 · Root 通道）

<table>
<tr><th align="left">项目</th><th align="right">数值</th></tr>
<tr><td>应用清单</td><td align="right">456 个（第三方 94 · 有记录 33）</td></tr>
<tr><td>权限项 / 总调用 / 敏感项</td><td align="right">48 项 · 6,259 次 · 22 项</td></tr>
<tr><td>实时记录</td><td align="right">273 条，一轮约 1–2 秒</td></tr>
<tr><td>前台 / 后台</td><td align="right">7 个应用 91 次前台调用 · 196 个后台进程</td></tr>
<tr><td>APK</td><td align="right">5,820,325 字节（5.6 MB）</td></tr>
</table>

### 安装

```bash
adb install -r PermissionLens-1.2.1.apk
# 或：adb push PermissionLens-1.2.1.apk /data/local/tmp/q.apk && adb shell pm install -r /data/local/tmp/q.apk
```

debug 签名，Android 8.0（API 26）以上；已安装旧版可直接覆盖，数据不动。

### 校验

```
SHA-256: 80BC7C4794E2EB31DC09C6560C30051133C29D78BFA50D20202848A13B73D688
```

### 已知限制

- 底栏与分段条的拖动依赖横向滑动阈值，个别 ROM 的手势导航会在屏幕边缘抢事件，改用轻点即可。
- 「后台运行」只读进程存活，与权限调用是两套数据。
- 修改系统权限有风险，请自行确认操作；本项目按现状提供，不对设备异常负责。
