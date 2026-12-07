package com.jianji.permissionlens.存储;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.jianji.permissionlens.模型.权限事件;
import com.jianji.permissionlens.模型.权限汇总;
import com.jianji.permissionlens.模型.权限应用用量;
import com.jianji.permissionlens.工具.权限词典;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 权限使用记录的读写与聚合。 */
public class 事件数据器 {

    private 事件数据器() {
    }

    public static int 批量插入(List<权限事件> 列表) {
        if (列表 == null || 列表.isEmpty()) {
            return 0;
        }
        SQLiteDatabase 库 = 数据库助手.取().getWritableDatabase();
        库.beginTransaction();
        int 新增条数 = 0;
        try {
            for (权限事件 事件 : 列表) {
                ContentValues 值 = new ContentValues();
                值.put("时间", 事件.时间);
                值.put("用户编号", 事件.用户编号);
                值.put("包名", 事件.包名);
                值.put("操作名", 事件.操作名);
                值.put("权限名", 事件.权限名);
                值.put("权限中文", 事件.权限中文);
                值.put("前台", 事件.前台 ? 1 : 0);
                值.put("前后台已判定", 事件.前后台已判定 ? 1 : 0);
                值.put("结果", 事件.结果);
                值.put("来源", 事件.来源);
                值.put("原始行", 事件.原始行);
                值.put("校准", 事件.校准);
                值.put("指纹", 事件.指纹());
                long 编号 = 库.insertWithOnConflict("事件表", null, 值, SQLiteDatabase.CONFLICT_IGNORE);
                if (编号 != -1) {
                    新增条数++;
                }
            }
            库.setTransactionSuccessful();
        } finally {
            库.endTransaction();
        }
        return 新增条数;
    }

    public static List<权限事件> 查询最新(int 限制) {
        return 查询("SELECT 时间,用户编号,包名,操作名,权限名,权限中文,前台,前后台已判定,结果,来源,原始行,校准 "
                + "FROM 事件表 ORDER BY 时间 DESC LIMIT " + Math.max(1, 限制), null);
    }

    public static List<权限事件> 查询应用(String 包名, int 限制) {
        return 查询("SELECT 时间,用户编号,包名,操作名,权限名,权限中文,前台,前后台已判定,结果,来源,原始行,校准 "
                + "FROM 事件表 WHERE 包名=? ORDER BY 时间 DESC LIMIT " + Math.max(1, 限制),
                new String[]{包名});
    }

    private static List<权限事件> 查询(String 语句, String[] 参数) {
        List<权限事件> 列表 = new ArrayList<>();
        SQLiteDatabase 库 = 数据库助手.取().getReadableDatabase();
        Cursor 游标 = 库.rawQuery(语句, 参数);
        try {
            while (游标.moveToNext()) {
                权限事件 事件 = new 权限事件();
                事件.时间 = 游标.getLong(0);
                事件.用户编号 = 游标.getInt(1);
                事件.包名 = 文本(游标, 2);
                事件.操作名 = 文本(游标, 3);
                事件.权限名 = 文本(游标, 4);
                事件.权限中文 = 文本(游标, 5);
                // 旧记录可能存的是英文操作名，读出来时按最新词典重新翻译一遍
                if (事件.权限中文.isEmpty() || 事件.权限中文.equals(事件.操作名)) {
                    String 新中文 = 权限词典.操作中文(事件.操作名);
                    if (!新中文.isEmpty() && !新中文.equals(事件.操作名)) {
                        事件.权限中文 = 新中文;
                    }
                }
                事件.前台 = 游标.getInt(6) == 1;
                事件.前后台已判定 = 游标.getInt(7) == 1;
                事件.结果 = 文本(游标, 8);
                事件.来源 = 文本(游标, 9);
                事件.原始行 = 文本(游标, 10);
                事件.校准 = 文本(游标, 11);
                列表.add(事件);
            }
        } finally {
            游标.close();
        }
        return 列表;
    }

    public static int 计数() {
        SQLiteDatabase 库 = 数据库助手.取().getReadableDatabase();
        Cursor 游标 = 库.rawQuery("SELECT COUNT(*) FROM 事件表", null);
        try {
            if (游标.moveToFirst()) {
                return 游标.getInt(0);
            }
        } finally {
            游标.close();
        }
        return 0;
    }

    public static int 清理(long 早于毫秒) {
        SQLiteDatabase 库 = 数据库助手.取().getWritableDatabase();
        return 库.delete("事件表", "时间<?", new String[]{String.valueOf(早于毫秒)});
    }

    public static void 清空() {
        SQLiteDatabase 库 = 数据库助手.取().getWritableDatabase();
        库.delete("事件表", null, null);
    }

    /** 删掉某个时间区间里的记录（含两端），给「清除本次数据」用。 */
    public static int 删除区间(long 起毫秒, long 止毫秒) {
        SQLiteDatabase 库 = 数据库助手.取().getWritableDatabase();
        return 库.delete("事件表", "时间>=? AND 时间<=?",
                new String[]{String.valueOf(起毫秒), String.valueOf(止毫秒)});
    }

    /** 最新一条记录的时间，没有任何记录时返回 0。 */
    public static long 最新时间() {
        SQLiteDatabase 库 = 数据库助手.取().getReadableDatabase();
        Cursor 游标 = 库.rawQuery("SELECT MAX(时间) FROM 事件表", null);
        try {
            if (游标.moveToFirst()) {
                return 游标.getLong(0);
            }
        } finally {
            游标.close();
        }
        return 0;
    }

    /** 最早一条记录的时间，没有任何记录时返回 0。 */
    public static long 最早时间() {
        SQLiteDatabase 库 = 数据库助手.取().getReadableDatabase();
        Cursor 游标 = 库.rawQuery("SELECT MIN(时间) FROM 事件表", null);
        try {
            if (游标.moveToFirst()) {
                return 游标.getLong(0);
            }
        } finally {
            游标.close();
        }
        return 0;
    }

    /** 校准用：把存成英文操作名的中文列，按最新词典重译一遍。 */
    public static int 修正权限中文() {
        SQLiteDatabase 库 = 数据库助手.取().getWritableDatabase();
        List<String> 待修 = new ArrayList<>();
        Cursor 游标 = 库.rawQuery("SELECT DISTINCT 操作名 FROM 事件表 "
                + "WHERE 权限中文 IS NULL OR 权限中文='' OR 权限中文=操作名", null);
        try {
            while (游标.moveToNext()) {
                待修.add(文本(游标, 0));
            }
        } finally {
            游标.close();
        }
        int 条数 = 0;
        for (String 操作名 : 待修) {
            String 中文 = 权限词典.操作中文(操作名);
            if (中文.isEmpty() || 中文.equals(操作名)) {
                continue;
            }
            ContentValues 值 = new ContentValues();
            值.put("权限中文", 中文);
            条数 += 库.update("事件表", 值, "操作名=?", new String[]{操作名});
        }
        return 条数;
    }

    /** 校准用：删掉明显不成立的记录（没有包名/权限名、结果不认识、时间无效）。 */
    public static int 修正异常记录() {
        SQLiteDatabase 库 = 数据库助手.取().getWritableDatabase();
        return 库.delete("事件表", "包名 IS NULL OR 包名='' OR 权限名 IS NULL OR 权限名='' "
                + "OR 时间 IS NULL OR 时间<=0 "
                + "OR (结果<>'允许' AND 结果<>'拒绝' AND 结果<>'忽略')", null);
    }

    /** 校准用：早期记录没判定前后台，从原始行里的标记重新判定一次。 */
    public static int 修正前后台() {
        SQLiteDatabase 库 = 数据库助手.取().getWritableDatabase();
        java.util.regex.Pattern 方括号 = java.util.regex.Pattern.compile("\\[([^\\]]+)\\]");
        int 修正条数 = 0;
        库.beginTransaction();
        try {
            Cursor 游标 = 库.rawQuery("SELECT 编号, 原始行 FROM 事件表 "
                    + "WHERE 前后台已判定=0 OR 前后台已判定 IS NULL LIMIT 20000", null);
            List<long[]> 前台编号 = new ArrayList<>();
            List<long[]> 后台编号 = new ArrayList<>();
            try {
                while (游标.moveToNext()) {
                    long 编号 = 游标.getLong(0);
                    String 原始 = 文本(游标, 1).toLowerCase();
                    java.util.regex.Matcher 匹配 = 方括号.matcher(原始);
                    if (!匹配.find()) {
                        continue;
                    }
                    String 标记 = 匹配.group(1);
                    if (标记.contains("top") || 标记.contains("fg")) {
                        前台编号.add(new long[]{编号});
                    } else if (标记.contains("bg") || 标记.contains("cch")
                            || 标记.contains("svc") || 标记.contains("pers")
                            || 标记.contains("uid")) {
                        后台编号.add(new long[]{编号});
                    }
                }
            } finally {
                游标.close();
            }
            for (long[] 项 : 前台编号) {
                ContentValues 值 = new ContentValues();
                值.put("前台", 1);
                值.put("前后台已判定", 1);
                修正条数 += 库.update("事件表", 值, "编号=?", new String[]{String.valueOf(项[0])});
            }
            for (long[] 项 : 后台编号) {
                ContentValues 值 = new ContentValues();
                值.put("前台", 0);
                值.put("前后台已判定", 1);
                修正条数 += 库.update("事件表", 值, "编号=?", new String[]{String.valueOf(项[0])});
            }
            库.setTransactionSuccessful();
        } finally {
            库.endTransaction();
        }
        return 修正条数;
    }

    /**
     * 一次分组查询算出所有统计，避免三次全表扫描（数据量大时权限页会明显变卡）。
     */
    public static List<权限汇总> 汇总() {
        long 今日零点 = 今日零点();
        SQLiteDatabase 库 = 数据库助手.取().getReadableDatabase();
        Map<String, 权限汇总> 汇总表 = new LinkedHashMap<>();
        Map<String, List<应用次数>> 应用统计 = new HashMap<>();

        Cursor 游标 = 库.rawQuery("SELECT 权限名, 包名, COUNT(*), MAX(时间), SUM(前台),"
                        + " SUM(CASE WHEN 时间>=? THEN 1 ELSE 0 END) "
                        + "FROM 事件表 GROUP BY 权限名, 包名",
                new String[]{String.valueOf(今日零点)});
        try {
            while (游标.moveToNext()) {
                String 权限名 = 文本(游标, 0);
                String 包名 = 文本(游标, 1);
                int 次数 = 游标.getInt(2);
                long 最近 = 游标.getLong(3);
                int 前台 = 游标.getInt(4);
                int 今日 = 游标.getInt(5);

                // 本应用自己每轮采集都要查一次用量，这类记录是监控本身留下的噪音，不进统计
                if (是本应用自采集(包名, 权限名)) {
                    continue;
                }

                权限汇总 项 = 汇总表.get(权限名);
                if (项 == null) {
                    项 = new 权限汇总();
                    项.权限名 = 权限名;
                    项.中文名 = 权限词典.权限中文(权限名);
                    String 说明 = 权限词典.权限说明(权限名);
                    项.说明 = 说明 == null || 说明.isEmpty() ? "系统自带权限" : 说明;
                    项.分组 = 权限词典.权限分组(权限名);
                    项.敏感级别 = 权限词典.权限敏感(权限名);
                    项.最近时间 = 最近;
                    汇总表.put(权限名, 项);
                }
                项.总次数 += 次数;
                项.前台次数 += 前台;
                项.今日次数 += 今日;
                if (最近 > 项.最近时间) {
                    项.最近时间 = 最近;
                }

                List<应用次数> 候选 = 应用统计.get(权限名);
                if (候选 == null) {
                    候选 = new ArrayList<>();
                    应用统计.put(权限名, 候选);
                }
                候选.add(new 应用次数(包名, 次数));
            }
        } finally {
            游标.close();
        }

        for (权限汇总 项 : 汇总表.values()) {
            项.后台次数 = Math.max(0, 项.总次数 - 项.前台次数);
        }

        Map<String, String> 名称表 = 应用名称表();
        String 自身 = 本应用包名;
        for (Map.Entry<String, 权限汇总> 项 : 汇总表.entrySet()) {
            项.getValue().系统噪音 = 权限词典.是否噪音权限(项.getKey());
            List<应用次数> 候选 = 应用统计.get(项.getKey());
            if (候选 != null && !候选.isEmpty()) {
                候选.sort((甲, 乙) -> Integer.compare(乙.次数, 甲.次数));
            }
            List<String> 名称列表 = new ArrayList<>();
            if (候选 != null) {
                for (应用次数 统计 : 候选) {
                    if (名称列表.size() >= 3) {
                        break;
                    }
                    // 自己是观察者，出现在“主要来源”里只会显得监控在刷自己的数据
                    if (自身 != null && 自身.equals(统计.包名)) {
                        continue;
                    }
                    String 名称 = 名称表.get(统计.包名);
                    if (名称 == null || 名称.isEmpty()) {
                        名称 = 统计.包名;
                    }
                    名称列表.add(名称 + " ×" + 统计.次数);
                }
            }
            项.getValue().头部应用 = 名称列表.isEmpty() ? "—" : 连接(名称列表, "、");
        }

        List<权限汇总> 结果 = new ArrayList<>(汇总表.values());
        结果.sort((甲, 乙) -> {
            if (甲.敏感级别 != 乙.敏感级别) {
                return 乙.敏感级别 - 甲.敏感级别;
            }
            // 系统自己的运转噪音（保活、通知、查用量、放音频）次数再大也往后放，别长期霸榜
            if (甲.系统噪音 != 乙.系统噪音) {
                return 甲.系统噪音 ? 1 : -1;
            }
            return 乙.总次数 - 甲.总次数;
        });
        return 结果;
    }

    /** 单个权限的应用明细：哪些应用用过、各几次、第一次和最近一次分别是什么时候。 */
    public static List<权限应用用量> 权限应用用量(String 权限名) {
        List<权限应用用量> 结果 = new ArrayList<>();
        if (权限名 == null || 权限名.isEmpty()) {
            return 结果;
        }
        Map<String, String> 名称表 = 应用名称表();
        SQLiteDatabase 库 = 数据库助手.取().getReadableDatabase();
        Cursor 游标 = 库.rawQuery("SELECT 包名, COUNT(*), MIN(时间), MAX(时间), SUM(前台) "
                        + "FROM 事件表 WHERE 权限名=? GROUP BY 包名 ORDER BY COUNT(*) DESC",
                new String[]{权限名});
        try {
            while (游标.moveToNext()) {
                String 包名 = 文本(游标, 0);
                // 监控自己不算“谁在用它”，否则明细里全是自己的采集动作
                if (本应用包名.equals(包名) || 是本应用自采集(包名, 权限名)) {
                    continue;
                }
                权限应用用量 项 = new 权限应用用量();
                项.包名 = 包名;
                项.次数 = 游标.getInt(1);
                项.最早时间 = 游标.getLong(2);
                项.最晚时间 = 游标.getLong(3);
                项.前台次数 = 游标.getInt(4);
                项.后台次数 = Math.max(0, 项.次数 - 项.前台次数);
                String 名称 = 名称表.get(项.包名);
                项.名称 = (名称 == null || 名称.isEmpty()) ? 项.包名 : 名称;
                结果.add(项);
            }
        } finally {
            游标.close();
        }
        return 结果;
    }

    /** 本应用每轮采集都会查一次用量，这类记录是监控自身留下的噪音，不该算进权限统计。 */
    private static final String 本应用包名 = "com.jianji.permissionlens";

    private static boolean 是本应用自采集(String 包名, String 权限名) {
        if (包名 == null || 权限名 == null) {
            return false;
        }
        return 本应用包名.equals(包名) && 权限名.contains("USAGE_STATS");
    }

    private static class 应用次数 {
        final String 包名;
        final int 次数;

        应用次数(String 包名, int 次数) {
            this.包名 = 包名;
            this.次数 = 次数;
        }
    }

    private static Map<String, String> 名称缓存;
    private static long 名称缓存时刻;

    private static Map<String, String> 应用名称表() {
        long 现在 = System.currentTimeMillis();
        if (名称缓存 != null && 现在 - 名称缓存时刻 < 10_000L) {
            return 名称缓存;
        }
        Map<String, String> 名称表 = new HashMap<>();
        SQLiteDatabase 库 = 数据库助手.取().getReadableDatabase();
        Cursor 游标 = 库.rawQuery("SELECT 包名, 名称 FROM 应用表", null);
        try {
            while (游标.moveToNext()) {
                名称表.put(文本(游标, 0), 文本(游标, 1));
            }
        } finally {
            游标.close();
        }
        名称缓存 = 名称表;
        名称缓存时刻 = 现在;
        return 名称表;
    }

    public static long 今日零点() {
        Calendar 日历 = Calendar.getInstance();
        日历.set(Calendar.HOUR_OF_DAY, 0);
        日历.set(Calendar.MINUTE, 0);
        日历.set(Calendar.SECOND, 0);
        日历.set(Calendar.MILLISECOND, 0);
        return 日历.getTimeInMillis();
    }

    private static String 连接(List<String> 列表, String 分隔) {
        StringBuilder 结果 = new StringBuilder();
        for (String 项 : 列表) {
            if (结果.length() > 0) {
                结果.append(分隔);
            }
            结果.append(项);
        }
        return 结果.toString();
    }

    private static String 文本(Cursor 游标, int 列) {
        String 值 = 游标.getString(列);
        return 值 == null ? "" : 值;
    }
}

