package com.jianji.permissionlens.工具;

import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;

import com.jianji.permissionlens.模型.权限事件;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** 把使用记录导出为 CSV 或 HTML 报告。 */
public class 表格导出 {

    /** 报告里那份内容在应用私有目录留一份，导出页的三级页直接读它，不依赖“下载”目录是否还在。 */
    private static final String 私有报告名 = "最近导出的报告.html";
    public static final String 下载文件名 = "权限使用记录.html";

    public static class 摘要 {
        public int 记录数;
        public int 应用数;
        public int 权限项数;
        public int 后台数;
        public int 拒绝数;
        public long 起;
        public long 止;

        public String 范围文本() {
            if (记录数 == 0 || 起 <= 0 || 止 <= 0) {
                return "暂无记录";
            }
            return 时间格式.显示日期(起) + " 至 " + 时间格式.显示日期(止);
        }
    }

    private 表格导出() {
    }

    public static String 导出CSV(Context 上下文, List<权限事件> 列表) throws IOException {
        StringBuilder 内容 = new StringBuilder();
        内容.append("时间,应用包名,权限,前后台,结果,操作,来源,双路核对\n");
        for (权限事件 事件 : 列表) {
            内容.append(转义(时间格式.显示日期(事件.时间))).append(',')
                    .append(转义(事件.包名)).append(',')
                    .append(转义(事件.权限中文)).append(',')
                    .append(转义(事件.前后台文案())).append(',')
                    .append(转义(事件.结果)).append(',')
                    .append(转义(事件.操作名)).append(',')
                    .append(转义(事件.来源)).append(',')
                    .append(转义(事件.校准)).append('\n');
        }
        return 写入(上下文, "权限使用记录.csv", "text/csv", 内容.toString());
    }

    /** 生成一只网页版报告：双击就能看，表格能横向滑，也能直接打印。 */
    public static String 导出HTML(Context 上下文, List<权限事件> 列表) throws IOException {
        String 成品 = 生成HTML(上下文, 列表);
        String 位置 = 写入(上下文, 下载文件名, "text/html", 成品);
        保存私有副本(上下文, 成品);
        摘要 摘要 = 统计(列表);
        偏好.记上次导出(System.currentTimeMillis(), 摘要.记录数, 摘要.起, 摘要.止);
        return 位置;
    }

    /** 只生成内容，不落盘：导出页要先给用户看一遍。 */
    public static String 生成HTML(Context 上下文, List<权限事件> 列表) throws IOException {
        PackageManager 管理器 = 上下文.getPackageManager();
        Map<String, String> 名字表 = new HashMap<>();
        摘要 摘要 = 统计(列表);
        StringBuilder 行 = new StringBuilder(列表.size() * 220);
        for (权限事件 事件 : 列表) {
            String 应用名 = 应用名(管理器, 名字表, 事件.包名);
            boolean 后台 = "后台".equals(事件.前后台文案());
            boolean 拒绝 = 事件.结果 != null && 事件.结果.contains("拒绝");

            // 时间列分两行：上行只放日期，下行放时分秒，避免同一列里重复两遍时间
            行.append("            <tr><td>").append(网页转义(日期部分(事件.时间)));
            if (事件.时间 > 0) {
                行.append("<span class=\"pkg\">").append(网页转义(时间格式.时钟(事件.时间))).append("</span>");
            }
            行.append("</td><td class=\"app\">").append(网页转义(应用名));
            行.append("<span class=\"pkg\">").append(网页转义(事件.包名)).append("</span></td>");
            行.append("<td class=\"perm\">").append(网页转义(事件.权限中文)).append("</td>");
            行.append("<td class=\"").append(后台 ? "bg" : "fg").append("\">")
                    .append(网页转义(事件.前后台文案())).append("</td>");
            行.append("<td><span class=\"pill ").append(拒绝 ? "deny" : "allow").append("\">")
                    .append(网页转义(事件.结果 == null ? "未知" : 事件.结果)).append("</span></td>");
            行.append("<td>").append(网页转义(事件.操作名)).append("</td>");
            行.append("<td>").append(网页转义(事件.来源)).append("</td>");
            行.append("<td>").append(网页转义(事件.校准 == null || 事件.校准.isEmpty()
                    ? "—" : 事件.校准)).append("</td></tr>\n");
        }

        String 生成时间 = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA).format(new Date());
        String 模板 = 读模板(上下文);
        return 模板
                .replace("{{GENERATED}}", 网页转义(生成时间))
                .replace("{{COUNT}}", String.valueOf(摘要.记录数))
                .replace("{{APPS}}", String.valueOf(摘要.应用数))
                .replace("{{PERMS}}", String.valueOf(摘要.权限项数))
                .replace("{{BACK}}", String.valueOf(摘要.后台数))
                .replace("{{DENIED}}", String.valueOf(摘要.拒绝数))
                .replace("{{RANGE}}", 网页转义(摘要.范围文本()))
                .replace("{{ROWS}}", 行.toString());
    }

    public static 摘要 统计(List<权限事件> 列表) {
        摘要 摘要 = new 摘要();
        if (列表 == null || 列表.isEmpty()) {
            return 摘要;
        }
        摘要.记录数 = 列表.size();
        java.util.Set<String> 应用集 = new java.util.HashSet<>();
        java.util.Set<String> 权限集 = new java.util.HashSet<>();
        long 最早 = Long.MAX_VALUE;
        long 最晚 = 0;
        for (权限事件 事件 : 列表) {
            应用集.add(事件.包名);
            权限集.add(事件.权限中文);
            if ("后台".equals(事件.前后台文案())) {
                摘要.后台数++;
            }
            if (事件.结果 != null && 事件.结果.contains("拒绝")) {
                摘要.拒绝数++;
            }
            if (事件.时间 > 0) {
                最早 = Math.min(最早, 事件.时间);
                最晚 = Math.max(最晚, 事件.时间);
            }
        }
        摘要.应用数 = 应用集.size();
        摘要.权限项数 = 权限集.size();
        摘要.起 = 最早 == Long.MAX_VALUE ? 0 : 最早;
        摘要.止 = 最晚;
        return 摘要;
    }

    /** 上次报告还在不在。 */
    public static boolean 有上次报告(Context 上下文) {
        File 文件 = new File(上下文.getFilesDir(), 私有报告名);
        return 文件.exists() && 文件.length() > 0;
    }

    public static String 读取上次报告(Context 上下文) {
        File 文件 = new File(上下文.getFilesDir(), 私有报告名);
        if (!文件.exists()) {
            return "";
        }
        try (InputStream 输入 = new java.io.FileInputStream(文件);
             ByteArrayOutputStream 缓冲 = new ByteArrayOutputStream()) {
            byte[] 块 = new byte[8192];
            int 长度;
            while ((长度 = 输入.read(块)) > 0) {
                缓冲.write(块, 0, 长度);
            }
            return 缓冲.toString("UTF-8");
        } catch (Throwable 异常) {
            return "";
        }
    }

    /**
     * 清除本次导出的东西：私有副本、下载目录里那份、以及“上次导出”的记录。
     * 返回删掉的文件个数，0 表示本来就没有。
     */
    public static int 删除本次导出(Context 上下文) {
        int 删除数 = 0;
        File 私有 = new File(上下文.getFilesDir(), 私有报告名);
        if (私有.exists() && 私有.delete()) {
            删除数++;
        }
        删除数 += 删除下载报告(上下文);
        偏好.清上次导出();
        return 删除数;
    }

    /** 删掉「下载/权限鉴视/权限使用记录.html」。删不掉（不是本应用建的）时静默跳过。 */
    public static int 删除下载报告(Context 上下文) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            File 目录 = new File(上下文.getExternalFilesDir(null), "导出");
            File 目标 = new File(目录, 下载文件名);
            return 目标.exists() && 目标.delete() ? 1 : 0;
        }
        try {
            ContentResolver 解析器 = 上下文.getContentResolver();
            Uri 集合 = MediaStore.Downloads.EXTERNAL_CONTENT_URI;
            String 条件 = MediaStore.MediaColumns.DISPLAY_NAME + "=? AND "
                    + MediaStore.MediaColumns.RELATIVE_PATH + " LIKE ?";
            String[] 参数 = {下载文件名, Environment.DIRECTORY_DOWNLOADS + "/权限鉴视%"};
            int 删除数 = 0;
            try (Cursor 游标 = 解析器.query(集合, new String[]{MediaStore.MediaColumns._ID},
                    条件, 参数, null)) {
                if (游标 != null) {
                    while (游标.moveToNext()) {
                        long 编号 = 游标.getLong(0);
                        Uri 项 = ContentUris.withAppendedId(集合, 编号);
                        try {
                            if (解析器.delete(项, null, null) > 0) {
                                删除数++;
                            }
                        } catch (Throwable 忽略) {
                            // 系统不让删就算了，私有副本已经删掉
                        }
                    }
                }
            }
            return 删除数;
        } catch (Throwable 异常) {
            return 0;
        }
    }

    private static void 保存私有副本(Context 上下文, String 内容) {
        try (FileOutputStream 输出 = new FileOutputStream(
                new File(上下文.getFilesDir(), 私有报告名))) {
            输出.write(内容.getBytes(StandardCharsets.UTF_8));
        } catch (Throwable 忽略) {
            // 私有副本只是给三级页预览用，写不进去不影响导出的那份
        }
    }

    /** 只要日期那一段（yyyy-MM-dd），时分秒另起一行，一列里不重复。 */
    private static String 日期部分(long 时间) {
        if (时间 <= 0) {
            return "—";
        }
        String 完整 = 时间格式.显示日期(时间);
        return 完整.length() >= 10 ? 完整.substring(0, 10) : 完整;
    }

    private static String 应用名(PackageManager 管理器, Map<String, String> 缓存, String 包名) {
        if (包名 == null || 包名.isEmpty()) {
            return "未知应用";
        }
        String 已有 = 缓存.get(包名);
        if (已有 != null) {
            return 已有;
        }
        String 名 = 包名;
        try {
            ApplicationInfo 信息 = 管理器.getApplicationInfo(包名, 0);
            名 = 管理器.getApplicationLabel(信息).toString();
        } catch (Throwable 忽略) {
            // 拿不到名字就退回包名
        }
        缓存.put(包名, 名);
        return 名;
    }

    private static String 网页转义(String 文本) {
        if (文本 == null) {
            return "";
        }
        return 文本.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }

    private static String 读模板(Context 上下文) throws IOException {
        try (InputStream 输入 = 上下文.getAssets().open("report_template.html");
             ByteArrayOutputStream 缓冲 = new ByteArrayOutputStream()) {
            byte[] 块 = new byte[8192];
            int 长度;
            while ((长度 = 输入.read(块)) > 0) {
                缓冲.write(块, 0, 长度);
            }
            return 缓冲.toString("UTF-8");
        }
    }

    private static String 转义(String 文本) {
        if (文本 == null) {
            return "";
        }
        String 值 = 文本.replace("\"", "\"\"");
        if (值.contains(",") || 值.contains("\n")) {
            return "\"" + 值 + "\"";
        }
        return 值;
    }

    private static String 写入(Context 上下文, String 文件名, String 类型, String 内容) throws IOException {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContentValues 值 = new ContentValues();
            值.put(MediaStore.MediaColumns.DISPLAY_NAME, 文件名);
            值.put(MediaStore.MediaColumns.MIME_TYPE, 类型);
            值.put(MediaStore.MediaColumns.RELATIVE_PATH,
                    Environment.DIRECTORY_DOWNLOADS + "/权限鉴视");
            // 同名文件已存在时先删掉旧的，避免“下载”里堆出一串 (1)(2)
            删除下载报告(上下文);
            Uri 地址 = 上下文.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, 值);
            if (地址 == null) {
                throw new IOException("无法创建导出文件");
            }
            try (OutputStream 输出 = 上下文.getContentResolver().openOutputStream(地址)) {
                if (输出 == null) {
                    throw new IOException("无法写入导出文件");
                }
                输出.write(内容.getBytes(StandardCharsets.UTF_8));
            }
            return "下载/权限鉴视/" + 文件名;
        }
        File 目录 = new File(上下文.getExternalFilesDir(null), "导出");
        if (!目录.exists() && !目录.mkdirs()) {
            throw new IOException("无法创建导出目录");
        }
        File 目标 = new File(目录, 文件名);
        try (FileOutputStream 输出 = new FileOutputStream(目标)) {
            输出.write(内容.getBytes(StandardCharsets.UTF_8));
        }
        return 目标.getAbsolutePath();
    }
}
