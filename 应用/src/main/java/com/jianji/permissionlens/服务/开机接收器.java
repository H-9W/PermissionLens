package com.jianji.permissionlens.服务;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.jianji.permissionlens.工具.偏好;

/** 开机自启：仅在用户主动开启时拉起监控服务。 */
public class 开机接收器 extends BroadcastReceiver {

    @Override
    public void onReceive(Context 上下文, Intent 意图) {
        if (意图 == null || !Intent.ACTION_BOOT_COMPLETED.equals(意图.getAction())) {
            return;
        }
        偏好.初始化(上下文);
        if (!偏好.开机自启()) {
            return;
        }
        try {
            监控服务.启动(上下文);
        } catch (Throwable 忽略) {
            // Android 12 以后后台启动前台服务可能被拦截，交给用户手动开启
        }
    }
}
