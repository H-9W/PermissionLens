## 权限鉴视 1.0.1 · 正式版

这一版只修两个问题，其他与 1.0 一致。`versionCode 2` / `versionName 1.0.1`。

### 修了什么

1. **悬浮窗显示的应用和你正在用的应用对不上。**
   以前浮窗会冒出电话服务、系统界面这类记录，跟你在看的东西没关系。现在先看清你正在打开哪个应用，只显示这个应用的权限使用；换到别的应用后，最多等一个刷新间隔（默认 3 秒）就跟着换。这个应用暂时没用权限时，会显示它最近一次用的是什么、什么时候。

2. **装完新版本后监控莫名变成关闭。**
   以前开关看着是开着的，后台其实已经停了。现在重新打开应用会把监控和浮窗自动恢复，不用再手动开一遍。

### 安装

```bash
adb install -r PermissionLens-1.0.1.apk
```

被系统拦截时（HyperOS 提示「安装被用户取消」）可用 Root 安装：

```bash
adb push PermissionLens-1.0.1.apk /data/local/tmp/q.apk
adb shell su -c "pm install -r /data/local/tmp/q.apk"
```

- 包名 `com.jianji.permissionlens`，覆盖安装可直接升级，数据库与记录保留
- Android 8.0+（minSdk 26 / targetSdk 35 / compileSdk 36），debug 签名
- 仍需 Root 或 Shizuku 之一才能读全量应用清单与实时权限记录

### 校验

```
文件：PermissionLens-1.0.1.apk（5,721,195 字节）
SHA-256: FEB40D5466F60687A01903B42E54D59E7C6E455D5760BB772F6830BB3FDFE8A8
```

```bash
# Windows
certutil -hashfile PermissionLens-1.0.1.apk SHA256
# macOS / Linux
shasum -a 256 PermissionLens-1.0.1.apk
```

### 已知限制

- HyperOS / MIUI 会限制第三方应用枚举已安装应用，需要 Root 或系统「获取应用列表」授权。
- 部分厂商把权限策略上收到安全中心，`appops` 写入会被忽略，界面会显示失败原因。
- `dumpsys appops` 是状态转储，只有系统实际记录过的操作才有条目；纯系统噪音操作默认折叠。

完整说明见仓库内 `使用说明.md`（版本历史一节）与 `设计说明.md`。
