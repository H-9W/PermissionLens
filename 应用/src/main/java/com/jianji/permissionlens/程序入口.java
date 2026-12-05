package com.jianji.permissionlens;

import android.app.Application;

import com.jianji.permissionlens.采集.应用扫描器;
import com.jianji.permissionlens.工具.偏好;
import com.jianji.permissionlens.工具.轻事件总线;
import com.jianji.permissionlens.壳层.通道网关;
import com.jianji.permissionlens.模型.应用信息;
import com.jianji.permissionlens.服务.通知工厂;
import com.jianji.permissionlens.存储.应用数据器;
import com.jianji.permissionlens.存储.数据库助手;

import java.util.List;

/**
 * 程序入口：全局初始化。
 * 中文命名在此一并验证：类名、包名目录、文件名均为中文。
 */
public class 程序入口 extends Application {

    private static 程序入口 单例;

    public static 程序入口 取() {
        return 单例;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        单例 = this;
        偏好.初始化(this);
        数据库助手.初始化(this);
        通知工厂.创建渠道(this);
        try {
            通道网关.初始化(this);
        } catch (Throwable 忽略) {
            // 未安装 Shizuku 或 su 不可用时不影响启动
        }
        首次扫描应用();
    }

    /** 首次启动时在后台扫描全部应用，不依赖 Root / Shizuku。 */
    private void 首次扫描应用() {
        new Thread(() -> {
            try {
                if (应用数据器.计数() > 5) {
                    return;
                }
                List<应用信息> 列表 = 应用扫描器.扫描(this);
                if (!列表.isEmpty()) {
                    应用数据器.批量保存(列表);
                    轻事件总线.发布(轻事件总线.应用清单已更新, 列表.size());
                }
            } catch (Throwable 忽略) {
                // 扫描失败不影响启动
            }
        }, "首次应用扫描").start();
    }
}
