## 权限鉴视 1.3.1 · 应用内自己查更新、自己装

1.3 让「先看谁」有了答案，1.3.1 处理的是另一件一直绕不过去的事：装上去之后怎么更新。以前只能靠人记得去 GitHub 翻 Releases。这一版把整条链路搬进应用里——自己查、自己下、自己装。`versionCode 16` / `versionName "1.3.1"`，覆盖安装即可升级。

> **先说清楚代价**：这一版第一次为「联网」改了口径，清单里新增 `INTERNET` 与 `REQUEST_INSTALL_PACKAGES`。联网只发生在「检查发布」和「下载更新包」两个动作上；不采集、不上报，也不带任何本地记录出设备。不需要的话，可以在自行构建时删掉这两条权限，代价是更新只能手动装。

### 检查：一次固定的 GET

1. **新增 `更新/更新检查器.java`**：`HttpURLConnection` 读 `api.github.com/repos/H-9W/PermissionLens/releases/latest`，用系统自带的 `org.json` 取 `tag_name`、`assets[].browser_download_url`、`body`。
2. **版本按段比数字**：`1.3 < 1.3.1 < 1.4`，缺段按 0；连不上就静默降级，不弹错误。
3. **入口在设置页**：新增整行「检查更新」，副标题写「当前 1.3.1 · 点一下取最新发布」，右侧状态在「去检查 / 正在检查… / 发现有新版本」之间切换。
4. **启动时自动查一次**：冷启动 2.5 秒后检查，12 小时最多一次；点过「以后再说」的版本不再打扰。

### 下载：不跳浏览器

5. **新增 `更新/更新下载器.java`**：后台线程下到 `cacheDir/更新/`，先写 `.part` 再改名，中断不会留下半个包。
6. **手动跟 5 次重定向**（GitHub 的资源地址会跳到 `objects.githubusercontent.com`），每 200ms 回调一次进度；下完校验长度。
7. **有百分比、有体积、能取消。**

### 安装：只引导一次

8. **新增 `更新/更新安装器.java`**：下好的包在私有缓存里，经 `FileProvider` 换成 `content://` 再走 `ACTION_VIEW` + `application/vnd.android.package-archive`。
9. **缺「安装未知应用」**时先引导去系统开关页，回来 `onResume` 自动接着装，且只引导这一次；Android 强制的那一步系统确认仍然会有。

### 隐私口径同步改写

10. **如实写进文档**：`AndroidManifest.xml` 新增 `INTERNET`、`REQUEST_INSTALL_PACKAGES`；README、关于页、使用说明里原来的「不申请网络权限」统一改成「只在检查 / 下载更新时联网」。
11. **正式地址强制 HTTPS**：`network_security_config.xml` 只对 `127.0.0.1` / `localhost` 放开明文，留给排障入口 `--es updateBase`。

### 顺手修掉的三处

12. **「已授予 x / y」对不上**：列表原来读 `应用表` 的扫描快照、详情页读 `权限表`，同一应用两处数字不同；新增 `权限数据器.计数表()` 一条 `GROUP BY 包名` 批量查询，列表改用与详情相同的口径，不再出现「67 / 143」与「61 / 143」并存。
13. **风险分的后台占比虚高**：原来 `后台 = 总数 - SUM(前台)`，把 `前后台已判定=0` 的早期记录也算成后台；改成只统计已判定的行，`风险评分器.评分()` 多一个「近七日可判定」参数，未判定记录不再把应用往「极高」推。
14. **长应用名被挤成省略号**：风险分与「第三方 / 系统」徽标原来各占名称行、右对齐；改成右侧一列竖排（分数在上、徽标在下），名称行独占整宽，「Google Play 服务」这类长名字能完整显示。

### 实测（Redmi 24069RA21C · Android 16 · Root 通道 · 1220×2712）

<table>
<tr><th align="left">项目</th><th align="right">数值</th></tr>
<tr><td>检查更新</td><td align="right">真实 GitHub 接口 · 返回「已是最新 1.3.1」</td></tr>
<tr><td>应用清单 / 高风险</td><td align="right">456 个 · 16 个</td></tr>
<tr><td>APK</td><td align="right">6,918,176 字节（6.6 MB）</td></tr>
</table>

### 安装

```bash
adb install -r PermissionLens-1.3.1.apk
# 或：adb push PermissionLens-1.3.1.apk /data/local/tmp/q.apk && adb shell pm install -r /data/local/tmp/q.apk
```

debug 签名，Android 8.0（API 26）以上；已安装旧版可直接覆盖，数据库不需要迁移。

### 校验

```
SHA-256: EFBDA7A53C919B8E9A8F162D94054F57FFF53B122C1B9D8E8FF4DE700485FF75
```

### 已知限制

- 检查更新走 `api.github.com`，网络不通或 GitHub 不可达时只会在设置页那一行显示失败，不打扰使用。
- GitHub API 有速率限制，检查失败属于正常现象，12 小时后会再试。
- 应用内更新只覆盖 debug 签名的安装包；用自有 keystore 重新签名后，需要在应用里改下载地址或改走手动安装。
