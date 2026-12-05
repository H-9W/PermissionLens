package com.jianji.permissionlens.服务;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.core.app.NotificationCompat;

import com.jianji.permissionlens.R;
import com.jianji.permissionlens.界面.主界面;

/** 常驻通知：显示监控状态与最近一次权限使用。 */
public class 通知工厂 {

    public static final int 通知编号 = 1001;
    public static final String 渠道编号 = "权限监控";

    private 通知工厂() {
    }

    public static void 创建渠道(Context 上下文) {
        if (Build.VERSION.SDK_INT < 26) {
            return;
        }
        NotificationManager 管理 = 上下文.getSystemService(NotificationManager.class);
        if (管理 == null) {
            return;
        }
        if (管理.getNotificationChannel(渠道编号) != null) {
            return;
        }
        NotificationChannel 渠道 = new NotificationChannel(渠道编号, "权限使用监控",
                NotificationManager.IMPORTANCE_LOW);
        渠道.setDescription("常驻通知，显示正在监控与最近一次权限使用");
        渠道.setShowBadge(false);
        渠道.setLockscreenVisibility(Notification.VISIBILITY_SECRET);
        管理.createNotificationChannel(渠道);
    }

    public static Notification 构建(Context 上下文, String 标题, String 内容) {
        创建渠道(上下文);
        Intent 意图 = new Intent(上下文, 主界面.class);
        意图.putExtra("页面", "实时");
        意图.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent 待处理 = PendingIntent.getActivity(上下文, 1001, 意图,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        return new NotificationCompat.Builder(上下文, 渠道编号)
                .setSmallIcon(R.drawable.ic_stat_shield)
                .setContentTitle(标题)
                .setContentText(内容)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(内容))
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setContentIntent(待处理)
                .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
                .build();
    }

    public static void 更新(Context 上下文, Notification 通知) {
        NotificationManager 管理 = (NotificationManager) 上下文.getSystemService(Context.NOTIFICATION_SERVICE);
        if (管理 != null) {
            管理.notify(通知编号, 通知);
        }
    }
}
