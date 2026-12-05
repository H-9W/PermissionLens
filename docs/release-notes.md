## 权限鉴视 1.0.2 · 正式版

这一版加了三个东西，都跟「看得更清楚、不挡视线」有关。`versionCode 3` / `versionName 1.0.2`。

### 新增

1. **悬浮窗改成半透明** —— 能透出下面应用的内容，不再糊住屏幕。展开 5 秒自动收成一个小圆球，点一下再展开，也能拖着放到顺手的位置、贴边收敛。
2. **「权限」页能点开了** —— 点任意一项（比如精确位置）进到下一页：哪些应用用过、各用了几次、第一次和最近一次是什么时候、前台还是后台。再点某个应用，直接看它的全部权限。
3. **英文权限名旁边有中文了** —— 有些系统权限只给英文名，现在下面会跟一句中文说明，告诉你它到底能干什么。

### 顺手改的

- 换到别的应用时，浮窗 2 秒内跟上，不再停留在上一个应用。
- 点开应用详情更快：先用手上的记录把页面画出来，再补系统里的最新状态。

### 安装

```bash
adb install -r PermissionLens-1.0.2.apk
```

被系统拦截时（HyperOS 提示「安装被用户取消」）可用 Root 安装：

```bash
adb push PermissionLens-1.0.2.apk /data/local/tmp/q.apk
adb shell su -c "pm install -r /data/local/tmp/q.apk"
```

- 包名 `com.jianji.permissionlens`，覆盖安装即可升级，数据库与历史记录保留
- Android 8.0+（minSdk 26 / targetSdk 35 / compileSdk 36），debug 签名
- 仍需 Root 或 Shizuku 之一，才能读全量应用清单与实时权限记录

### 校验

```
文件：PermissionLens-1.0.2.apk（5,790,526 字节）
SHA-256: 6AFDC1A5983B6D299CA009335A166EE1D0556C2A2167DAD1FA20BFFEED5FF354
```

```bash
# Windows
certutil -hashfile PermissionLens-1.0.2.apk SHA256
# macOS / Linux
shasum -a 256 PermissionLens-1.0.2.apk
```

### 已知限制

- HyperOS / MIUI 会限制第三方应用枚举已安装应用，需要 Root 或系统「获取应用列表」授权。
- 部分厂商把权限策略上收到安全中心，`appops` 写入会被忽略，界面会显示失败原因。
- `dumpsys appops` 是状态转储，只有系统实际记录过的操作才有条目；纯系统噪音操作默认折叠。

完整说明见仓库内 `使用说明.md`（版本历史一节）与 `设计说明.md`。
