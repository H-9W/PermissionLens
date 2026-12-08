## 权限鉴视 1.3.4 · 点页签那一帧不再等

1.3.3 把底栏修到能摸、把手感做到满帧，剩下的是点页签切过去那一帧：真机上最慢的 5% 还有 150ms，看着就是「点下去了，画面过一会儿才跟上」。这一版只动这一件事，**界面一个像素没改**。`versionCode 19` / `versionName "1.3.4"`，覆盖安装即可升级。

### 切页不再走 Fragment 事务

1. **`界面/主界面.java` 的 `执行显示()`** 不再每次切页都 `beginTransaction` / `show` / `commitNowAllowingStateLoss`：四个页面都在同一个容器里，切页只改视图的 `VISIBLE / INVISIBLE`；只有某一页第一次出现时才提交一次 `add`。
2. **效果**：那一帧只剩「换谁可见」加「胶囊起步」。事务不进 `FragmentManager`，`onHiddenChanged` 与整容器的重新布局也就不再跟着每次点击跑一遍。

### 数据刷新让到画面之后

3. **切页后刷新再往后挪 250ms**：`页面容器.postDelayed(刷新, 250)`；判断改成看视图 `VISIBLE`（不再用 `Fragment.isHidden()`），页面已经切走就不刷。
4. **效果**：「切过去之后列表再跳一下」被推到画面落定之后；快速来回点不会给后台多压一次查库。

### 留了一个可复现的对照开关

5. **保留排查开关 `临时关闭刷新`（当前 `false`）**：关掉它能单独量出「切页本身」的成本，以后要再调不用临时改代码。
6. **这次的方向就是靠它定下来的**：1.3.3 上关掉刷新，切页 p99 从 **150ms** 掉到 **61ms**，说明成本主要在刷新而不是切换本身，于是把刷新整段挪走，而不是去优化事务。

### 实测（Redmi 24069RA21C · Android 16 · Root 通道 · 1220×2712）

<table>
<tr><th align="left">项目</th><th align="right">数值</th></tr>
<tr><td>切页 p99（1.3.3，关刷新对照）</td><td align="right">150ms → 61ms</td></tr>
<tr><td>切页刷新时机（1.3.4）</td><td align="right">挪到画面落定后 250ms，点击那一帧不再包含查库</td></tr>
<tr><td>应用清单 / 高风险</td><td align="right">456 个 · 16 个</td></tr>
<tr><td>APK</td><td align="right">5,967,723 字节（5.7 MB）</td></tr>
<tr><td>源码</td><td align="right">73 个 Java 文件 / 13,373 行 · 87 个 XML / 4,706 行</td></tr>
</table>

### 界面

这一版没动界面，README「界面预览」里的图仍是 1.3.3 那一批（底栏胶囊、设置页重排、关于页原生、冷启动第一帧）。

### 安装

```bash
adb install -r PermissionLens-1.3.4.apk
# 或：adb push PermissionLens-1.3.4.apk /data/local/tmp/q.apk && adb shell pm install -r /data/local/tmp/q.apk
```

debug 签名，Android 8.0（API 26）以上；已安装旧版可直接覆盖，数据库不需要迁移。

### 校验

```
SHA-256: 55EC42B98A3E729E7C6097834EA3CD056E3A3AD9EA73E2025BEC5ABE9040F251
```

### 已知限制

- 帧数据来自真机 `dumpsys gfxinfo` 采样，不同机型、系统版本会浮动；这批数字只在同一台机器上可比。
- 应用内更新只覆盖 debug 签名的安装包；换自有 keystore 后需要改走手动安装。
