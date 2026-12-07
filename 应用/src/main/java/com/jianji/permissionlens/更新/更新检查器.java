package com.jianji.permissionlens.更新;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * 检查 GitHub 上的最新 Release。
 *
 * 只做两件事：拿 releases/latest 的 JSON、和本机 versionName 比一下数字。
 * 不读别的接口、不上报任何东西；URL 默认写死官方仓库，排障时可以覆盖（见 {@link #默认地址}）。
 */
public class 更新检查器 {

    /** 正式地址。 */
    public static final String 默认地址 = "https://api.github.com/repos/H-9W/PermissionLens/releases/latest";

    private 更新检查器() {
    }

    /** 同步检查，调用方必须在后台线程里跑。失败直接抛异常，由界面给出人话提示。 */
    public static 更新信息 检查(String 当前版本名, String 地址) throws Exception {
        String 实际地址 = (地址 == null || 地址.trim().isEmpty()) ? 默认地址 : 地址.trim();
        String 文本 = 读取(实际地址);
        更新信息 信息 = 解析(文本);
        if (!信息.版本名.isEmpty() && 比较版本(当前版本名, 信息.版本名) < 0) {
            信息.有新版本 = true;
        }
        return 信息;
    }

    private static String 读取(String 地址) throws Exception {
        HttpURLConnection 连接 = (HttpURLConnection) new URL(地址).openConnection();
        连接.setRequestMethod("GET");
        连接.setConnectTimeout(6000);
        连接.setReadTimeout(10000);
        // GitHub 的接口不带 User-Agent 会被拒；这里只给一个固定的应用名
        连接.setRequestProperty("User-Agent", "PermissionLens-update-check");
        连接.setRequestProperty("Accept", "application/vnd.github+json");
        连接.setInstanceFollowRedirects(true);
        try {
            int 状态 = 连接.getResponseCode();
            if (状态 != 200) {
                throw new java.io.IOException("GitHub 返回 " + 状态);
            }
            try (InputStream 输入 = 连接.getInputStream()) {
                return 读全(输入);
            }
        } finally {
            连接.disconnect();
        }
    }

    static String 读全(InputStream 输入) throws Exception {
        ByteArrayOutputStream 输出 = new ByteArrayOutputStream();
        byte[] 缓冲 = new byte[8192];
        int 长度;
        while ((长度 = 输入.read(缓冲)) > 0) {
            输出.write(缓冲, 0, 长度);
        }
        return new String(输出.toByteArray(), StandardCharsets.UTF_8);
    }

    static 更新信息 解析(String 文本) throws Exception {
        JSONObject 根 = new JSONObject(文本);
        更新信息 信息 = new 更新信息();
        String 标签 = 根.optString("tag_name", "");
        信息.标签 = 标签;
        信息.版本名 = 标签.startsWith("v") || 标签.startsWith("V") ? 标签.substring(1) : 标签;
        信息.页面地址 = 根.optString("html_url", "");
        信息.说明 = 根.optString("body", "");
        String 时间 = 根.optString("published_at", "");
        if (!时间.isEmpty()) {
            信息.发布时间 = 解析时间(时间);
        }
        JSONArray 附件 = 根.optJSONArray("assets");
        if (附件 != null) {
            for (int 索引 = 0; 索引 < 附件.length(); 索引++) {
                JSONObject 项 = 附件.optJSONObject(索引);
                if (项 == null) {
                    continue;
                }
                String 名称 = 项.optString("name", "").toLowerCase(Locale.US);
                if (名称.endsWith(".apk")) {
                    信息.下载地址 = 项.optString("browser_download_url", "");
                    信息.体积 = 项.optLong("size", 0);
                    break;
                }
            }
        }
        return 信息;
    }

    /** 2026-12-08T10:00:00Z 这种格式，只认到日期，解析失败就当没有。 */
    private static long 解析时间(String 文本) {
        try {
            java.text.SimpleDateFormat 格式 =
                    new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
            格式.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
            return 格式.parse(文本).getTime();
        } catch (Throwable 忽略) {
            return 0;
        }
    }

    /** 逐段比数字，缺的段按 0 算：1.3 < 1.3.1 < 1.4。 */
    public static int 比较版本(String 当前, String 最新) {
        int[] 甲 = 拆段(当前);
        int[] 乙 = 拆段(最新);
        int 长度 = Math.max(甲.length, 乙.length);
        for (int 索引 = 0; 索引 < 长度; 索引++) {
            int 左 = 索引 < 甲.length ? 甲[索引] : 0;
            int 右 = 索引 < 乙.length ? 乙[索引] : 0;
            if (左 != 右) {
                return 左 < 右 ? -1 : 1;
            }
        }
        return 0;
    }

    private static int[] 拆段(String 版本) {
        if (版本 == null) {
            return new int[]{0};
        }
        String 干净 = 版本.trim();
        if (干净.startsWith("v") || 干净.startsWith("V")) {
            干净 = 干净.substring(1);
        }
        // 只取数字和点，避免 “1.3.1-beta” 这类后缀把比较弄乱
        StringBuilder 结果 = new StringBuilder();
        for (int 索引 = 0; 索引 < 干净.length(); 索引++) {
            char 字 = 干净.charAt(索引);
            if ((字 >= '0' && 字 <= '9') || 字 == '.') {
                结果.append(字);
            } else {
                break;
            }
        }
        String[] 段 = 结果.toString().split("\\.");
        int[] 数字 = new int[段.length];
        for (int 索引 = 0; 索引 < 段.length; 索引++) {
            数字[索引] = 段[索引].isEmpty() ? 0 : Integer.parseInt(段[索引]);
        }
        return 数字;
    }
}

