package com.jianji.permissionlens.采集;

import android.app.AppOpsManager;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.os.Process;

/** 前台应用追踪：优先使用系统的使用情况统计，没有授权时返回空。 */
public class 前台追踪器 {

    private 前台追踪器() {
    }

    public static boolean 有查看权限(Context 上下文) {
        try {
            AppOpsManager 操作管理 = (AppOpsManager) 上下文.getSystemService(Context.APP_OPS_SERVICE);
            if (操作管理 == null) {
                return false;
            }
            int 模式 = 操作管理.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(), 上下文.getPackageName());
            return 模式 == AppOpsManager.MODE_ALLOWED;
        } catch (Throwable 异常) {
            return false;
        }
    }

    public static String 当前前台包名(Context 上下文) {
        try {
            UsageStatsManager 使用管理 = (UsageStatsManager) 上下文.getSystemService(Context.USAGE_STATS_SERVICE);
            if (使用管理 == null) {
                return "";
            }
            long 现在 = System.currentTimeMillis();
            UsageEvents 事件流 = 使用管理.queryEvents(现在 - 10 * 60_000L, 现在);
            if (事件流 == null) {
                return "";
            }
            UsageEvents.Event 事件 = new UsageEvents.Event();
            String 最新包名 = "";
            String 已退到后台 = "";
            while (事件流.hasNextEvent()) {
                事件流.getNextEvent(事件);
                int 类型 = 事件.getEventType();
                String 包名 = 事件.getPackageName();
                if (包名 == null || 包名.isEmpty()) {
                    continue;
                }
                if (类型 == UsageEvents.Event.MOVE_TO_FOREGROUND) {
                    最新包名 = 包名;
                    已退到后台 = "";
                } else if (类型 == UsageEvents.Event.MOVE_TO_BACKGROUND) {
                    // 只有“当前这个应用自己退到后台”才算退出，别的应用退后台不影响
                    if (包名.equals(最新包名)) {
                        已退到后台 = 包名;
                    }
                }
            }
            if (!最新包名.isEmpty() && 最新包名.equals(已退到后台)) {
                // 它已经退到后台了：找最近 60 秒里还有活动记录的应用兜底
                return 最近活跃应用(使用管理, 现在);
            }
            if (!最新包名.isEmpty()) {
                return 最新包名;
            }
            return 最近活跃应用(使用管理, 现在);
        } catch (Throwable 异常) {
            return "";
        }
    }

    /** 事件流里没抓到前台切换时的兜底：取最近一分钟内最后被使用过的应用。 */
    private static String 最近活跃应用(UsageStatsManager 使用管理, long 现在) {
        try {
            java.util.List<android.app.usage.UsageStats> 列表 =
                    使用管理.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, 现在 - 60_000L, 现在);
            if (列表 == null) {
                return "";
            }
            String 命中 = "";
            long 最近 = 0;
            for (android.app.usage.UsageStats 统计 : 列表) {
                if (统计.getLastTimeUsed() > 最近) {
                    最近 = 统计.getLastTimeUsed();
                    命中 = 统计.getPackageName();
                }
            }
            return 命中 == null ? "" : 命中;
        } catch (Throwable 忽略) {
            return "";
        }
    }
}
