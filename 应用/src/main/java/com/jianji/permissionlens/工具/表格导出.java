package com.jianji.permissionlens.工具;

import android.content.ContentValues;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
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

    private 表格导出() {
    }

    public static String 导出CSV(Context 上下文, List<权限事件> 列表) throws IOException {
        StringBuilder 内容 = new StringBuilder();
        内容.append("时间,应用包名,权限,前后台,结果,操作,来源\n");
        for (权限事件 事件 : 列表) {
            内容.append(转义(时间格式.显示日期(事件.时间))).append(',')
                    .append(转义(事件.包名)).append(',')
                    .append(转义(事件.权限中文)).append(',')
                    .append(转义(事件.前后台文案())).append(',')
                    .append(转义(事件.结果)).append(',')
                    .append(转义(事件.操作名)).append(',')
                    .append(转义(事件.来源)).append('\n');
        }
        return 写入(上下文, "权限使用记录.csv", "text/csv", 内容.toString());
    }

    /** 生成一只网页版报告：双击就能看，表格能横向滑，也能直接打印。 */
    public static String 导出HTML(Context 上下文, List<权限事件> 列表) throws IOException {
        PackageManager 管理器 = 上下文.getPackageManager();
        Map<String, String> 名字表 = new HashMap<>();
        int 后台数 = 0;
        int 拒绝数 = 0;
        java.util.Set<String> 应用集 = new java.util.HashSet<>();
        java.util.Set<String> 权限集 = new java.util.HashSet<>();

        StringBuilder 行 = new StringBuilder(列表.size() * 220);
        for (权限事件 事件 : 列表) {
            String 应用名 = 应用名(管理器, 名字表, 事件.包名);
            boolean 后台 = "后台".equals(事件.前后台文案());
            if (后台) {
                后台数++;
            }
            boolean 拒绝 = 事件.结果 != null && 事件.结果.contains("拒绝");
            if (拒绝) {
                拒绝数++;
            }
            应用集.add(事件.包名);
            权限集.add(事件.权限中文);

            行.append("            <tr><td>").append(网页转义(时间格式.显示日期(事件.时间)));
            if (事件.时间 > 0) {
                行.append("<span class=\"pkg\">").append(网页转义(时间格式.时钟(事件.时间))).append("</span>");
            }
            行.append("</td><td>").append(网页转义(应用名));
            行.append("<span class=\"pkg\">").append(网页转义(事件.包名)).append("</span></td>");
            行.append("<td>").append(网页转义(事件.权限中文)).append("</td>");
            行.append("<td class=\"").append(后台 ? "bg" : "fg").append("\">")
                    .append(网页转义(事件.前后台文案())).append("</td>");
            行.append("<td><span class=\"pill ").append(拒绝 ? "deny" : "allow").append("\">")
                    .append(网页转义(事件.结果 == null ? "未知" : 事件.结果)).append("</span></td>");
            行.append("<td>").append(网页转义(事件.操作名)).append("</td>");
            行.append("<td>").append(网页转义(事件.来源)).append("</td></tr>\n");
        }

        String 生成时间 = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA).format(new Date());
        String 范围 = "共 " + 列表.size() + " 条";
        if (!列表.isEmpty()) {
            权限事件 首 = 列表.get(列表.size() - 1);
            权限事件 末 = 列表.get(0);
            范围 = 时间格式.显示日期(首.时间) + " 至 " + 时间格式.显示日期(末.时间);
        }

        String 模板 = 读模板(上下文);
        String 成品 = 模板
                .replace("{{GENERATED}}", 网页转义(生成时间))
                .replace("{{COUNT}}", String.valueOf(列表.size()))
                .replace("{{APPS}}", String.valueOf(应用集.size()))
                .replace("{{PERMS}}", String.valueOf(权限集.size()))
                .replace("{{BACK}}", String.valueOf(后台数))
                .replace("{{DENIED}}", String.valueOf(拒绝数))
                .replace("{{RANGE}}", 网页转义(范围))
                .replace("{{ROWS}}", 行.toString());
        return 写入(上下文, "权限使用记录.html", "text/html", 成品);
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
