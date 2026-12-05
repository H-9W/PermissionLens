package com.jianji.permissionlens.工具;

import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;

import com.jianji.permissionlens.模型.权限事件;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** 把使用记录导出为 CSV 或 JSON。 */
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

    public static String 导出JSON(Context 上下文, List<权限事件> 列表) throws IOException {
        JSONArray 数组 = new JSONArray();
        for (权限事件 事件 : 列表) {
            JSONObject 项 = new JSONObject();
            try {
                项.put("时间", 时间格式.显示日期(事件.时间));
                项.put("应用包名", 事件.包名);
                项.put("权限", 事件.权限中文);
                项.put("权限常量", 事件.权限名);
                项.put("操作", 事件.操作名);
                项.put("前后台", 事件.前后台文案());
                项.put("结果", 事件.结果);
                项.put("来源", 事件.来源);
            } catch (Throwable 忽略) {
                // 单条序列化失败跳过
            }
            数组.put(项);
        }
        String 文本;
        try {
            文本 = 数组.toString(2);
        } catch (Throwable 异常) {
            文本 = 数组.toString();
        }
        return 写入(上下文, "权限使用记录.json", "application/json", 文本);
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
