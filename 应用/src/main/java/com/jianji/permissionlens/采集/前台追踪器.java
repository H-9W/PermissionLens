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
            UsageEvents 事件流 = 使用管理.queryEvents(现在 - 5 * 60_000L, 现在);
            if (事件流 == null) {
                return "";
            }
            UsageEvents.Event 事件 = new UsageEvents.Event();
            String 最新包名 = "";
            while (事件流.hasNextEvent()) {
                事件流.getNextEvent(事件);
                int 类型 = 事件.getEventType();
                if (类型 == UsageEvents.Event.MOVE_TO_FOREGROUND || 类型 == UsageEvents.Event.MOVE_TO_BACKGROUND) {
                    if (类型 == UsageEvents.Event.MOVE_TO_FOREGROUND) {
                        最新包名 = 事件.getPackageName();
                    } else if (事件.getPackageName() != null
                            && 事件.getPackageName().equals(最新包名)) {
                        最新包名 = "";
                    }
                }
            }
            return 最新包名 == null ? "" : 最新包名;
        } catch (Throwable 异常) {
            return "";
        }
    }
}
