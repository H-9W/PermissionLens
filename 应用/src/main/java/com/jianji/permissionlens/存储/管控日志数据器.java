package com.jianji.permissionlens.存储;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.jianji.permissionlens.模型.管控记录;

import java.util.ArrayList;
import java.util.List;

/** 管控操作的审计日志。 */
public class 管控日志数据器 {

    private 管控日志数据器() {
    }

    public static void 记录(String 包名, String 目标, String 动作, boolean 成功, String 说明) {
        ContentValues 值 = new ContentValues();
        值.put("时间", System.currentTimeMillis());
        值.put("包名", 包名);
        值.put("目标", 目标);
        值.put("动作", 动作);
        值.put("结果", 成功 ? 1 : 0);
        值.put("说明", 说明);
        数据库助手.取().getWritableDatabase().insert("管控日志表", null, 值);
    }

    public static List<管控记录> 查询最新(int 限制) {
        return 查询最新("", 限制);
    }

    /**
     * 1.4.1：按包名查要在 SQL 里筛，不能先取 500 条再在内存里挑——
     * 否则全机记录一多，老应用的审计会被挤出窗口，看着像「一次都没管过」。
     */
    public static List<管控记录> 查询最新(String 包名, int 限制) {
        List<管控记录> 列表 = new ArrayList<>();
        boolean 只看一个 = 包名 != null && !包名.isEmpty();
        SQLiteDatabase 库 = 数据库助手.取().getReadableDatabase();
        Cursor 游标 = 库.rawQuery("SELECT 时间,包名,目标,动作,结果,说明 FROM 管控日志表"
                + (只看一个 ? " WHERE 包名=?" : "")
                + " ORDER BY 编号 DESC LIMIT " + Math.max(1, 限制),
                只看一个 ? new String[]{包名} : null);
        try {
            while (游标.moveToNext()) {
                管控记录 记录 = new 管控记录();
                记录.时间 = 游标.getLong(0);
                记录.包名 = 文本(游标, 1);
                记录.目标 = 文本(游标, 2);
                记录.动作 = 文本(游标, 3);
                记录.成功 = 游标.getInt(4) == 1;
                记录.说明 = 文本(游标, 5);
                列表.add(记录);
            }
        } finally {
            游标.close();
        }
        return 列表;
    }

    public static int 计数() {
        Cursor 游标 = 数据库助手.取().getReadableDatabase().rawQuery("SELECT COUNT(*) FROM 管控日志表", null);
        try {
            if (游标.moveToFirst()) {
                return 游标.getInt(0);
            }
        } finally {
            游标.close();
        }
        return 0;
    }

    /** 设置页「清空全部记录」要连审计一起清：文案写着删管控日志，就得真删。 */
    public static void 清空() {
        数据库助手.取().getWritableDatabase().delete("管控日志表", null, null);
    }

    /**
     * 与使用记录同一套保留天数。
     * 1.4.1 之前这里谁都不清：批量管控一次能写几十条，日志只涨不落，最后把「管控历史」撑成一片。
     */
    public static int 清理(long 早于毫秒) {
        return 数据库助手.取().getWritableDatabase()
                .delete("管控日志表", "时间<?", new String[]{String.valueOf(早于毫秒)});
    }

    /** 失败条数：设置页那一行要能直接说「其中有几次没成」。 */
    public static int 失败计数() {
        Cursor 游标 = 数据库助手.取().getReadableDatabase()
                .rawQuery("SELECT COUNT(*) FROM 管控日志表 WHERE 结果 = 0", null);
        try {
            if (游标.moveToFirst()) {
                return 游标.getInt(0);
            }
        } finally {
            游标.close();
        }
        return 0;
    }

    private static String 文本(Cursor 游标, int 列) {
        String 值 = 游标.getString(列);
        return 值 == null ? "" : 值;
    }
}
