package com.jianji.permissionlens.存储;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.jianji.permissionlens.模型.权限条目;
import com.jianji.permissionlens.工具.权限词典;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** 应用权限状态的读写。 */
public class 权限数据器 {

    private 权限数据器() {
    }

    public static void 保存(String 包名, List<权限条目> 列表) {
        SQLiteDatabase 库 = 数据库助手.取().getWritableDatabase();
        库.beginTransaction();
        try {
            保存到库(库, 包名, 列表);
            库.setTransactionSuccessful();
        } finally {
            库.endTransaction();
        }
    }

    /** 在外部事务内保存，避免嵌套事务。 */
    public static void 保存到库(SQLiteDatabase 库, String 包名, List<权限条目> 列表) {
        库.delete("权限表", "包名=?", new String[]{包名});
        for (权限条目 条目 : 列表) {
            条目.中文名 = 权限词典.权限中文(条目.权限名);
            ContentValues 值 = new ContentValues();
            值.put("包名", 包名);
            值.put("权限名", 条目.权限名);
            值.put("中文名", 条目.中文名);
            值.put("分组", 条目.分组);
            值.put("说明", 条目.说明);
            值.put("敏感级别", 条目.敏感级别);
            值.put("已声明", 条目.已声明 ? 1 : 0);
            值.put("已授予", 条目.已授予 ? 1 : 0);
            值.put("仅前台", 条目.仅前台 ? 1 : 0);
            值.put("系统固定", 条目.系统固定 ? 1 : 0);
            值.put("允许管控", 条目.允许管控 ? 1 : 0);
            值.put("最近使用时间", 条目.最近使用时间);
            值.put("操作模式", 条目.操作模式);
            值.put("操作名", 条目.操作名);
            值.put("来源", 条目.来源);
            库.insertWithOnConflict("权限表", null, 值, SQLiteDatabase.CONFLICT_REPLACE);
        }
    }

    public static List<权限条目> 读取(String 包名) {
        List<权限条目> 列表 = new ArrayList<>();
        SQLiteDatabase 库 = 数据库助手.取().getReadableDatabase();
        Cursor 游标 = 库.rawQuery("SELECT 权限名,中文名,分组,说明,敏感级别,已声明,已授予,仅前台,系统固定,"
                + "最近使用时间,操作模式,操作名,来源,允许管控 FROM 权限表 WHERE 包名=? "
                + "ORDER BY 敏感级别 DESC, 中文名",
                new String[]{包名});
        try {
            while (游标.moveToNext()) {
                权限条目 条目 = new 权限条目();
                条目.权限名 = 文本(游标, 0);
                条目.中文名 = 文本(游标, 1);
                条目.分组 = 文本(游标, 2);
                条目.说明 = 文本(游标, 3);
                条目.敏感级别 = 游标.getInt(4);
                条目.已声明 = 游标.getInt(5) == 1;
                条目.已授予 = 游标.getInt(6) == 1;
                条目.仅前台 = 游标.getInt(7) == 1;
                条目.系统固定 = 游标.getInt(8) == 1;
                条目.最近使用时间 = 游标.getLong(9);
                条目.操作模式 = 文本(游标, 10);
                条目.操作名 = 文本(游标, 11);
                条目.来源 = 文本(游标, 12);
                条目.允许管控 = 游标.getInt(13) == 1;
                列表.add(条目);
            }
        } finally {
            游标.close();
        }
        return 列表;
    }

    /** 用 appops 的模式批量刷新权限状态。 */
    public static void 刷新操作状态(String 包名, Map<String, String> 操作模式表) {
        if (操作模式表 == null || 操作模式表.isEmpty()) {
            return;
        }
        SQLiteDatabase 库 = 数据库助手.取().getWritableDatabase();
        库.beginTransaction();
        try {
            for (Map.Entry<String, String> 项 : 操作模式表.entrySet()) {
                String 操作名 = 项.getKey();
                String 模式 = 项.getValue();
                String 权限名 = 权限词典.操作对应权限(操作名);
                if (权限名 == null || 权限名.isEmpty()) {
                    continue;
                }
                ContentValues 值 = new ContentValues();
                值.put("操作模式", 模式);
                值.put("仅前台", "foreground".equals(模式) ? 1 : 0);
                值.put("来源", "AppOps");
                库.update("权限表", 值, "包名=? AND 权限名=?", new String[]{包名, 权限名});
            }
            库.setTransactionSuccessful();
        } finally {
            库.endTransaction();
        }
    }

    private static String 文本(Cursor 游标, int 列) {
        String 值 = 游标.getString(列);
        return 值 == null ? "" : 值;
    }

    public static int 已授予计数(String 包名) {
        SQLiteDatabase 库 = 数据库助手.取().getReadableDatabase();
        Cursor 游标 = 库.rawQuery("SELECT COUNT(*) FROM 权限表 WHERE 包名=? AND 已授予=1",
                new String[]{包名});
        try {
            if (游标.moveToFirst()) {
                return 游标.getInt(0);
            }
        } finally {
            游标.close();
        }
        return 0;
    }

    /**
     * 一次查出每个包的「已授予 / 总数」，供列表使用。
     *
     * 列表原来显示的是应用表里的扫描快照，详情页读的是权限表，两边会差几个数；
     * 统一走这一条 GROUP BY，同一个应用在列表和详情里就是同一个数字。
     */
    public static java.util.Map<String, int[]> 计数表() {
        java.util.Map<String, int[]> 表 = new java.util.HashMap<>();
        SQLiteDatabase 库 = 数据库助手.取().getReadableDatabase();
        Cursor 游标 = 库.rawQuery(
                "SELECT 包名, SUM(已授予), COUNT(*) FROM 权限表 GROUP BY 包名", null);
        try {
            while (游标.moveToNext()) {
                String 包名 = 游标.getString(0);
                if (包名 == null || 包名.isEmpty()) {
                    continue;
                }
                表.put(包名, new int[]{游标.getInt(1), 游标.getInt(2)});
            }
        } finally {
            游标.close();
        }
        return 表;
    }

    /** 已授予高敏感权限的应用包名集合，用于列表筛选。 */
    public static java.util.Set<String> 敏感包名集合() {
        java.util.Set<String> 集合 = new java.util.HashSet<>();
        SQLiteDatabase 库 = 数据库助手.取().getReadableDatabase();
        Cursor 游标 = 库.rawQuery("SELECT DISTINCT 包名 FROM 权限表 WHERE 已授予=1 AND 敏感级别>=3", null);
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
