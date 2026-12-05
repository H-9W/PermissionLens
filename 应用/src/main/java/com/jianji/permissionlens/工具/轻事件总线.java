package com.jianji.permissionlens.工具;

import android.os.Handler;
import android.os.Looper;

import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 轻量事件总线：替代 LocalBroadcastManager，避免额外依赖。
 * 所有回调都切回主线程。
 */
public class 轻事件总线 {

    public static final String 有新事件 = "有新事件";
    public static final String 应用清单已更新 = "应用清单已更新";
    public static final String 通道状态变化 = "通道状态变化";
    public static final String 监控状态变化 = "监控状态变化";
    /** 设置项变化（刷新间隔、噪音显示等），供服务与页面重新读取。 */
    public static final String 设置变化 = "设置变化";
    /** 请求立刻刷新一次。 */
    public static final String 请求刷新 = "请求刷新";
    /** 一轮采集完成，附带 long[]{完成时刻, 本轮用时毫秒}，两个页面据此显示同一个更新时间。 */
    public static final String 采集完成 = "采集完成";
    /** 后台运行检测出结果，附带 {@link com.jianji.permissionlens.采集.后台运行读取器.结果}。 */
    public static final String 后台检测完成 = "后台检测完成";

    public interface 监听器 {
        void 收到(String 主题, Object 数据);
    }

    private static final CopyOnWriteArrayList<监听器> 监听列表 = new CopyOnWriteArrayList<>();
    private static final Handler 主线程 = new Handler(Looper.getMainLooper());

    public static void 订阅(监听器 监听) {
        if (监听 != null && !监听列表.contains(监听)) {
            监听列表.add(监听);
        }
    }

    public static void 取消(监听器 监听) {
        监听列表.remove(监听);
    }

    public static void 发布(String 主题, Object 数据) {
        主线程.post(() -> {
            for (监听器 监听 : 监听列表) {
                try {
                    监听.收到(主题, 数据);
                } catch (Throwable 忽略) {
                    // 单个监听器异常不影响其他监听器
                }
            }
        });
    }
}
