package com.jianji.permissionlens.存储;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.jianji.permissionlens.模型.应用信息;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 应用信息的读写。 */
public class 应用数据器 {

    private 应用数据器() {
    }

    public static void 批量保存(List<应用信息> 列表) {
        if (列表 == null || 列表.isEmpty()) {
            return;
        }
        SQLiteDatabase 库 = 数据库助手.取().getWritableDatabase();
        库.beginTransaction();
        try {
            Set<String> 待删除 = 现有包名集合(库);
            long 采集时间 = System.currentTimeMillis();
            for (应用信息 应用 : 列表) {
                待删除.remove(应用.包名);
                保存一个(库, 应用, 采集时间);
                if (应用.权限清单 != null && !应用.权限清单.isEmpty()) {
                    权限数据器.保存到库(库, 应用.包名, 应用.权限清单);
                }
            }
            for (String 包名 : 待删除) {
                库.delete("应用表", "包名=?", new String[]{包名});
                库.delete("权限表", "包名=?", new String[]{包名});
            }
            库.setTransactionSuccessful();
        } finally {
            库.endTransaction();
        }
    }

    private static Set<String> 现有包名集合(SQLiteDatabase 库) {
        Set<String> 集合 = new HashSet<>();
        Cursor 游标 = 库.rawQuery("SELECT 包名 FROM 应用表", null);
        try {
            while (游标.moveToNext()) {
                集合.add(游标.getString(0));
            }
        } finally {
            游标.close();
        }
        return 集合;
    }

    private static void 保存一个(SQLiteDatabase 库, 应用信息 应用, long 采集时间) {
        ContentValues 值 = new ContentValues();
        值.put("包名", 应用.包名);
        值.put("名称", 应用.名称);
        值.put("用户编号", 应用.用户编号);
        值.put("版本号", 应用.版本号);
        值.put("版本名", 应用.版本名);
        值.put("系统应用", 应用.系统应用 ? 1 : 0);
        值.put("已启用", 应用.已启用 ? 1 : 0);
        值.put("安装时间", 应用.安装时间);
        值.put("更新时间", 应用.更新时间);
        值.put("目标版本", 应用.目标版本);
        值.put("权限总数", 应用.权限总数);
        值.put("已授予数", 应用.已授予数);
        值.put("采集时间", 采集时间);

        long 结果 = 库.insertWithOnConflict("应用表", null, 值, SQLiteDatabase.CONFLICT_IGNORE);
        if (结果 == -1) {
            // 已存在则只更新基础字段，保留最近使用信息
            库.update("应用表", 值, "包名=?", new String[]{应用.包名});
        }
    }

    public static List<应用信息> 查询全部() {
        List<应用信息> 列表 = new ArrayList<>();
        SQLiteDatabase 库 = 数据库助手.取().getReadableDatabase();
        Cursor 游标 = 库.rawQuery("SELECT 包名,名称,用户编号,版本号,版本名,系统应用,已启用,"
                + "安装时间,更新时间,目标版本,权限总数,已授予数,最近使用时间,最近使用摘要 "
                + "FROM 应用表 ORDER BY 系统应用 ASC, 名称 COLLATE NOCASE ASC", null);
        try {
            while (游标.moveToNext()) {
                列表.add(读取一行(游标));
            }
        } finally {
            游标.close();
        }
        return 列表;
    }

    private static 应用信息 读取一行(Cursor 游标) {
        应用信息 应用 = new 应用信息();
        应用.包名 = 游标.getString(0);
        应用.名称 = 游标.getString(1);
        应用.用户编号 = 游标.getInt(2);
        应用.版本号 = 游标.getLong(3);
        应用.版本名 = 游标.getString(4);
        应用.系统应用 = 游标.getInt(5) == 1;
        应用.已启用 = 游标.getInt(6) == 1;
        应用.安装时间 = 游标.getLong(7);
        应用.更新时间 = 游标.getLong(8);
        应用.目标版本 = 游标.getInt(9);
        应用.权限总数 = 游标.getInt(10);
        应用.已授予数 = 游标.getInt(11);
        应用.最近使用时间 = 游标.getLong(12);
        应用.最近使用摘要 = 游标.getString(13) == null ? "" : 游标.getString(13);
        return 应用;
    }

    public static 应用信息 取(String 包名) {
        应用信息 应用 = new 应用信息();
        应用.包名 = 包名;
        SQLiteDatabase 库 = 数据库助手.取().getReadableDatabase();
        Cursor 游标 = 库.rawQuery("SELECT 名称,用户编号,版本号,版本名,系统应用,已启用,安装时间,更新时间,"
                + "目标版本,权限总数,已授予数,最近使用时间,最近使用摘要 FROM 应用表 WHERE 包名=?",
                new String[]{包名});
        try {
            if (游标.moveToFirst()) {
                应用.名称 = 游标.getString(0);
                应用.用户编号 = 游标.getInt(1);
                应用.版本号 = 游标.getLong(2);
                应用.版本名 = 游标.getString(3);
                应用.系统应用 = 游标.getInt(4) == 1;
                应用.已启用 = 游标.getInt(5) == 1;
                应用.安装时间 = 游标.getLong(6);
                应用.更新时间 = 游标.getLong(7);
                应用.目标版本 = 游标.getInt(8);
                应用.权限总数 = 游标.getInt(9);
                应用.已授予数 = 游标.getInt(10);
                应用.最近使用时间 = 游标.getLong(11);
                应用.最近使用摘要 = 游标.getString(12) == null ? "" : 游标.getString(12);
            }
        } finally {
            游标.close();
        }
        return 应用;
    }

    public static void 更新最近使用(String 包名, long 时间, String 摘要) {
        SQLiteDatabase 库 = 数据库助手.取().getWritableDatabase();
        Cursor 游标 = 库.rawQuery("SELECT 最近使用时间 FROM 应用表 WHERE 包名=?", new String[]{包名});
        long 旧时间 = 0;
        try {
            if (游标.moveToFirst()) {
                旧时间 = 游标.getLong(0);
            }
        } finally {
            游标.close();
        }
        if (时间 <= 旧时间) {
            return;
        }
        ContentValues 值 = new ContentValues();
        值.put("最近使用时间", 时间);
        值.put("最近使用摘要", 摘要);
        库.update("应用表", 值, "包名=?", new String[]{包名});
    }

    public static int 计数() {
        SQLiteDatabase 库 = 数据库助手.取().getReadableDatabase();
        Cursor 游标 = 库.rawQuery("SELECT COUNT(*) FROM 应用表", null);
        try {
            if (游标.moveToFirst()) {
                return 游标.getInt(0);
            }
        } finally {
            游标.close();
        }
        return 0;
    }

    public static int 已授予总数() {
        SQLiteDatabase 库 = 数据库助手.取().getReadableDatabase();
        Cursor 游标 = 库.rawQuery("SELECT SUM(已授予数) FROM 应用表", null);
        try {
            if (游标.moveToFirst()) {
                return 游标.getInt(0);
            }
        } finally {
            游标.close();
        }
        return 0;
    }

    /** 包名到应用名称的映射，供时间轴显示。 */
    public static java.util.Map<String, String> 名称表() {
        java.util.Map<String, String> 表 = new java.util.HashMap<>();
        SQLiteDatabase 库 = 数据库助手.取().getReadableDatabase();
        Cursor 游标 = 库.rawQuery("SELECT 包名, 名称 FROM 应用表", null);
        try {
            while (游标.moveToNext()) {
                String 名称 = 游标.getString(1);
                表.put(游标.getString(0), 名称 == null ? "" : 名称);
            }
        } finally {
            游标.close();
        }
        return 表;
    }

    /** 包名到“是否系统应用”的映射，供后台运行检测分类。 */
    public static java.util.Map<String, Boolean> 系统应用表() {
        java.util.Map<String, Boolean> 表 = new java.util.HashMap<>();
        SQLiteDatabase 库 = 数据库助手.取().getReadableDatabase();
        Cursor 游标 = 库.rawQuery("SELECT 包名, 系统应用 FROM 应用表", null);
        try {
            while (游标.moveToNext()) {
                表.put(游标.getString(0), 游标.getInt(1) == 1);
            }
        } finally {
            游标.close();
        }
        return 表;
    }

    /** 最近使用时间大于零的包名集合。 */
    public static java.util.Set<String> 有使用记录包名集合() {
        java.util.Set<String> 集合 = new java.util.HashSet<>();
        SQLiteDatabase 库 = 数据库助手.取().getReadableDatabase();
        Cursor 游标 = 库.rawQuery("SELECT 包名 FROM 应用表 WHERE 最近使用时间 > 0", null);
        try {
            while (游标.moveToNext()) {
                集合.add(游标.getString(0));
            }
        } finally {
            游标.close();
        }
        return 集合;
    }
}
