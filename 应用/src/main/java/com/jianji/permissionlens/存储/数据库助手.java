package com.jianji.permissionlens.存储;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/** 本地数据库：应用、权限、使用记录、管控日志。 */
public class 数据库助手 extends SQLiteOpenHelper {

    private static final String 库名 = "权限鉴视.db";
    private static final int 版本号 = 3;
    private static 数据库助手 单例;

    private 数据库助手(Context 上下文) {
        super(上下文, 库名, null, 版本号);
    }

    public static void 初始化(Context 上下文) {
        if (单例 == null) {
            单例 = new 数据库助手(上下文.getApplicationContext());
        }
    }

    public static 数据库助手 取() {
        return 单例;
    }

    @Override
    public void onCreate(SQLiteDatabase 库) {
        库.execSQL("CREATE TABLE 应用表 ("
                + "包名 TEXT PRIMARY KEY,"
                + "名称 TEXT,"
                + "用户编号 INTEGER,"
                + "版本号 INTEGER,"
                + "版本名 TEXT,"
                + "系统应用 INTEGER,"
                + "已启用 INTEGER,"
                + "安装时间 INTEGER,"
                + "更新时间 INTEGER,"
                + "目标版本 INTEGER,"
                + "权限总数 INTEGER,"
                + "已授予数 INTEGER,"
                + "最近使用时间 INTEGER,"
                + "最近使用摘要 TEXT,"
                + "采集时间 INTEGER)");

        库.execSQL("CREATE TABLE 权限表 ("
                + "包名 TEXT,"
                + "权限名 TEXT,"
                + "中文名 TEXT,"
                + "分组 TEXT,"
                + "说明 TEXT,"
                + "敏感级别 INTEGER,"
                + "已声明 INTEGER,"
                + "已授予 INTEGER,"
                + "仅前台 INTEGER,"
                + "系统固定 INTEGER,"
                + "允许管控 INTEGER,"
                + "最近使用时间 INTEGER,"
                + "操作模式 TEXT,"
                + "操作名 TEXT,"
                + "来源 TEXT,"
                + "PRIMARY KEY (包名, 权限名))");

        库.execSQL("CREATE TABLE 事件表 ("
                + "编号 INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "时间 INTEGER,"
                + "用户编号 INTEGER,"
                + "包名 TEXT,"
                + "操作名 TEXT,"
                + "权限名 TEXT,"
                + "权限中文 TEXT,"
                + "前台 INTEGER,"
                + "前后台已判定 INTEGER,"
                + "结果 TEXT,"
                + "来源 TEXT,"
                + "原始行 TEXT,"
                + "校准 TEXT,"
                + "指纹 TEXT UNIQUE)");
        库.execSQL("CREATE INDEX 索引_事件_时间 ON 事件表(时间 DESC)");
        库.execSQL("CREATE INDEX 索引_事件_包名 ON 事件表(包名)");
        库.execSQL("CREATE INDEX 索引_事件_权限 ON 事件表(权限名)");
        库.execSQL("CREATE INDEX 索引_事件_权限包名 ON 事件表(权限名, 包名)");
        库.execSQL("CREATE INDEX 索引_事件_时间权限 ON 事件表(时间, 权限名)");

        库.execSQL("CREATE TABLE 管控日志表 ("
                + "编号 INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "时间 INTEGER,"
                + "包名 TEXT,"
                + "目标 TEXT,"
                + "动作 TEXT,"
                + "结果 INTEGER,"
                + "说明 TEXT)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase 库, int 旧版本, int 新版本) {
        // 只加列、加索引，不动已有数据
        try {
            库.execSQL("CREATE INDEX IF NOT EXISTS 索引_事件_权限包名 ON 事件表(权限名, 包名)");
            库.execSQL("CREATE INDEX IF NOT EXISTS 索引_事件_时间权限 ON 事件表(时间, 权限名)");
        } catch (Throwable 忽略) {
            // 索引已存在时忽略
        }
        if (旧版本 < 3) {
            try {
                // 双重监控的核对结果，旧记录留空表示当时还没做对照
                库.execSQL("ALTER TABLE 事件表 ADD COLUMN 校准 TEXT");
            } catch (Throwable 忽略) {
                // 列已存在时忽略
            }
        }
    }
}
