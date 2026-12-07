package com.jianji.permissionlens.存储;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.jianji.permissionlens.工具.权限词典;
import com.jianji.permissionlens.工具.风险评分器;
import com.jianji.permissionlens.模型.应用信息;
import com.jianji.permissionlens.模型.风险画像;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 按应用汇总风险画像所需的原料，并交给 风险评分器 打分。 */
public class 风险数据器 {

    private 风险数据器() {
    }

    /** 一次算完全部应用。两次查询（高危权限 + 近 7 天事件）都是全表聚合，几千行里几十毫秒。 */
    public static Map<String, 风险画像> 计算(List<应用信息> 应用列表) {
        Map<String, 风险画像> 结果 = new HashMap<>();
        if (应用列表 == null || 应用列表.isEmpty()) {
            return 结果;
        }
        long 现在 = System.currentTimeMillis();
        long 近七日起点 = 现在 - 7L * 24 * 3600_000L;
        long 近一日起点 = 现在 - 24L * 3600_000L;

        Map<String, List<String>> 高危表 = 高危权限表();
        Map<String, 事件计数> 计数表 = 事件计数(近七日起点, 近一日起点);
        for (应用信息 应用 : 应用列表) {
            List<String> 高危 = 高危表.get(应用.包名);
            事件计数 计数 = 计数表.get(应用.包名);
            if (计数 == null) {
                计数 = new 事件计数();
            }
            结果.put(应用.包名, 风险评分器.评分(应用.系统应用, 高危,
                    计数.总数, 计数.可判定, 计数.后台, 计数.拒绝, 计数.近一日, 应用.最近使用时间, 现在));
        }
        return 结果;
    }

    /** 单个应用，详情页用。 */
    public static 风险画像 单个(应用信息 应用) {
        if (应用 == null) {
            return new 风险画像();
        }
        return 计算(java.util.Collections.singletonList(应用)).get(应用.包名);
    }

    /** 把分数直接挂到每个 应用信息 上，列表直接拿去排序和绑定。 */
    public static void 算出并挂上(List<应用信息> 列表) {
        Map<String, 风险画像> 表 = 计算(列表);
        if (列表 == null) {
            return;
        }
        for (应用信息 应用 : 列表) {
            应用.风险 = 表.get(应用.包名);
        }
    }

    /** 已授予的 3 级权限，按包名分组，取中文名。 */
    private static Map<String, List<String>> 高危权限表() {
        Map<String, List<String>> 表 = new HashMap<>();
        SQLiteDatabase 库 = 数据库助手.取().getReadableDatabase();
        Cursor 游标 = 库.rawQuery("SELECT 包名, 权限名, 中文名 FROM 权限表 "
                + "WHERE 已授予=1 AND 敏感级别>=3", null);
        try {
            while (游标.moveToNext()) {
                String 包名 = 游标.getString(0);
                if (包名 == null || 包名.isEmpty()) {
                    continue;
                }
                String 中文 = 游标.getString(2);
                if (中文 == null || 中文.isEmpty()) {
                    中文 = 权限词典.权限中文(游标.getString(1));
                }
                List<String> 列表 = 表.get(包名);
                if (列表 == null) {
                    列表 = new ArrayList<>();
                    表.put(包名, 列表);
                }
                if (!列表.contains(中文)) {
                    列表.add(中文);
                }
            }
        } finally {
            游标.close();
        }
        return 表;
    }

    private static Map<String, 事件计数> 事件计数(long 近七日起点, long 近一日起点) {
        Map<String, 事件计数> 表 = new HashMap<>();
        SQLiteDatabase 库 = 数据库助手.取().getReadableDatabase();
        Cursor 游标 = 库.rawQuery("SELECT 包名, COUNT(*), "
                        + "SUM(CASE WHEN 前后台已判定=1 THEN 1 ELSE 0 END), "
                        + "SUM(CASE WHEN 前后台已判定=1 AND 前台=0 THEN 1 ELSE 0 END), "
                        + "SUM(CASE WHEN 结果='拒绝' THEN 1 ELSE 0 END), "
                        + "SUM(CASE WHEN 时间>=? THEN 1 ELSE 0 END) "
                        + "FROM 事件表 WHERE 时间>=? GROUP BY 包名",
                new String[]{String.valueOf(近一日起点), String.valueOf(近七日起点)});
        try {
            while (游标.moveToNext()) {
                String 包名 = 游标.getString(0);
                if (包名 == null || 包名.isEmpty()) {
                    continue;
                }
                事件计数 计数 = new 事件计数();
                计数.总数 = 游标.getInt(1);
                计数.可判定 = 游标.getInt(2);
                计数.后台 = 游标.getInt(3);
                计数.拒绝 = 游标.getInt(4);
                计数.近一日 = 游标.getInt(5);
                表.put(包名, 计数);
            }
        } finally {
            游标.close();
        }
        return 表;
    }

    private static class 事件计数 {
        int 总数;
        /** 前后台说得清的次数，后台占比的分母。 */
        int 可判定;
        int 后台;
        int 拒绝;
        int 近一日;
    }
}
