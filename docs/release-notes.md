## 权限鉴视 1.3.3 · 底栏重做、设置页重排、关于页变原生

1.3.2 修的是更新链路，1.3.3 修的是手感与观感。四件事：把底栏重做成悬浮胶囊、把四页那一排排小胶囊统一成同一款、重排设置页、把关于页从一张网页换成原生页。`versionCode 18` / `versionName "1.3.3"`，覆盖安装即可升级。

### 底栏：几何不再硬等分

1. **胶囊位置直接读页签自身几何**：不再按「整宽 / 4」硬等分，而是读四个页签子视图的 `getLeft` / `getWidth` / `getTop` / `getBottom`；左右各内缩 6dp、上下按底栏自身高度各收 3dp。
2. **连续索引记录位置**：`位置` 可以取 2.5，表示停在第 3、4 段之间，拖动时胶囊跟手连续，不会跳格。
3. **效果**：胶囊中心压在图标与文字正中，不再比选中块偏左 6dp；最左段与最右段留白对称，不再「左边贴边、右边空一大块」。

### 性能：只画该画的那一条

4. **玻璃与阴影全部自绘，去掉 `elevation`**（`ViewOutlineProvider` 一并删掉）；拖动与吸附只 `invalidate` 胶囊所在矩形（旧位置 ∪ 新位置），删掉页签上的 `selectableItemBackgroundBorderless`。
5. **原来每帧重画整块 984×210 的玻璃并让系统重算阴影**，现在一帧只画一条 200px 宽的带子：拖动 janky 降到 **0.8%–2%**，p99 **13–24ms**。

### 手势与切页：一份动画、不撞帧

6. **`ACTION_DOWN` 全接管**，`MOVE` 只判 4dp 就把胶囊中心对到手指，`UP` 未拖动算点击；底栏自己不再起吸附动画，改由 `主界面.选中()` 统一发起（90ms、`DecelerateInterpolator(2.2f)`），不再「松手之后又抖一下」。
7. **切页不用 `hide/show`**（视图变 GONE 会让整棵树重测），四页都留在布局里用 `INVISIBLE` 挡住；切页事务排到下一帧，`预热其余页面` 每 400ms 建一页，`页面显示()` 再延后 120ms 查库。

### 分段条统一

8. **`滑动分段条.java` 重写成与底栏同一套**：白色胶囊 + 实心浅绿选中块 + 按下即跟手 + 90ms 吸附 + 只换颜色不换字重。应用页筛选、实时页筛选、权限页排序、设置页的优先通道 / 刷新间隔 / 记录保留天数全部换成它。

### 设置页：终于有分区感

9. **`res/layout/page_settings.xml` 重排**：卡片改纯白 24dp 圆角不描边，卡内行不再套白底小卡（改用 `bg_row_flat` + 1dp 分隔线）。
10. **授权通道四个按钮改 2×2 等宽网格**，行内状态改浅绿胶囊，标题右侧加「已通 N/4」胶囊。
11. **检查更新从一行入口升级成面板**：当前版本 / 状态胶囊 / 进度条 / 主按钮。

### 关于页：从网页换原生

12. **`界面/关于页.java`** 不再用 `WebView` 加载 `assets/about.html`：版本卡、检查更新卡（当前版本 / 上次检查 / 进度条 / 检查更新按钮 / 去 GitHub 看发布）、这一版改了什么、版本历史、隐私、仓库入口全部原生排版；下载中用 800ms 轮询把百分比喂给进度条。

### 冷启动与系统栏

13. **`工具/界面工具.java` 的 `开启沉浸式()` 补旧 flag**（`LAYOUT_STABLE | LAYOUT_FULLSCREEN | LAYOUT_HIDE_NAVIGATION`）。
14. **`themes.xml` 补 `enforceNavigationBarContrast=false`、`enforceStatusBarContrast=false`、`windowSplashScreenBackground=页面背景`**，主界面与关于页锁竖屏。
15. **效果**：冷启动第一帧就是页面底色 + 图标，不再先闪一帧白；手势条后面画的是页面自己，不是系统垫的白底。

### 实测（Redmi 24069RA21C · Android 16 · Root 通道 · 1220×2712）

<table>
<tr><th align="left">项目</th><th align="right">数值</th></tr>
<tr><td>拖动 janky</td><td align="right">0.8%–2%（p99 13–24ms）</td></tr>
<tr><td>点击到吸附到位</td><td align="right">90ms（单份 animator）</td></tr>
<tr><td>应用清单 / 高风险</td><td align="right">456 个 · 16 个</td></tr>
<tr><td>APK</td><td align="right">5,971,819 字节（5.7 MB）</td></tr>
<tr><td>源码</td><td align="right">73 个 Java 文件 / 13,377 行 · 87 个 XML / 4,757 行</td></tr>
</table>

### 安装

```bash
adb install -r PermissionLens-1.3.3.apk
# 或：adb push PermissionLens-1.3.3.apk /data/local/tmp/q.apk && adb shell pm install -r /data/local/tmp/q.apk
```

debug 签名，Android 8.0（API 26）以上；已安装旧版可直接覆盖，数据库不需要迁移。

### 校验

```
SHA-256: 7CFE03D8125FBBDA46501DC86CF00AE26090F28944F78947BB4D1D894094B3E8
```

### 已知限制

- 底栏手感相关的数据来自真机 `dumpsys gfxinfo` 采样，不同机型、不同系统版本会浮动。
- 应用内更新只覆盖 debug 签名的安装包；换自有 keystore 后需要改走手动安装。
- 本轮截图里「交给系统安装器 / 安装成功 / 发现新版本」三张取自 1.3.2 的安装链路，与 1.3.3 界面一致。
