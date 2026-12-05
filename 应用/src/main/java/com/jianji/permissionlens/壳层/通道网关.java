package com.jianji.permissionlens.壳层;

import android.content.Context;

import com.jianji.permissionlens.工具.偏好;
import com.jianji.permissionlens.工具.轻事件总线;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** 通道网关：统一选择、探测、回退，并广播状态变化。 */
public class 通道网关 {

    private static final 根权限通道 根通道 = new 根权限通道();
    private static final Shizuku通道 舒米库通道 = new Shizuku通道();
    private static final ExecutorService 探测线程 = Executors.newSingleThreadExecutor();

    private static volatile 通道接口 当前通道;
    private static volatile 通道接口 上次成功通道;
    private static volatile String 状态文本 = "尚未检测";
    private static volatile String 上次广播状态 = "";
    private static volatile int 连续失败次数;
    private static volatile long 上次刷新时间;
    private static Context 上下文;
    private static boolean 已注册监听;
    private static volatile boolean 正在探测;

    private 通道网关() {
    }

    public static void 初始化(Context 应用上下文) {
        上下文 = 应用上下文.getApplicationContext();
        舒米库通道.绑定上下文(上下文);
        偏好.初始化(上下文);
        if (!已注册监听) {
            注册Shizuku监听();
            已注册监听 = true;
        }
        // 注意：这里绝对不能在主线程探测 su，否则启动时会卡住并让人误以为没有授权
        后台探测();
    }

    private static void 注册Shizuku监听() {
        try {
            rikka.shizuku.Shizuku.addBinderReceivedListenerSticky(() -> {
                if (根通道.缓存可用()) {
                    return;
                }
                后台探测();
            });
            rikka.shizuku.Shizuku.addBinderDeadListener(() -> {
                if (当前通道 == 舒米库通道) {
                    当前通道 = null;
                }
                后台探测();
            });
            rikka.shizuku.Shizuku.addRequestPermissionResultListener((请求码, 结果) -> 后台探测());
        } catch (Throwable 忽略) {
            // 未安装 Shizuku 时注册失败属于正常情况
        }
    }

    /** 后台重新探测，界面不会卡。 */
    public static void 后台探测() {
        if (正在探测) {
            return;
        }
        // 短时间内重复触发（例如页面连续 onResume）直接复用上一次结果，别反复起 su
        if (System.currentTimeMillis() - 上次刷新时间 < 800 && 当前通道 != null) {
            return;
        }
        正在探测 = true;
        探测线程.execute(() -> {
            try {
                刷新();
            } catch (Throwable 忽略) {
                // 探测异常不应影响主流程
            } finally {
                正在探测 = false;
            }
        });
    }

    /** 重新探测并按优先级选择通道。这是阻塞调用，只应在后台线程用。 */
    public static synchronized 通道接口 刷新() {
        通道接口 选中 = null;
        String 优先 = 偏好.通道优先();
        boolean 先根 = !"Shizuku".equals(优先);
        if (先根) {
            if (根通道.是否可用()) {
                选中 = 根通道;
            } else if (舒米库通道.是否可用()) {
                选中 = 舒米库通道;
            }
        } else {
            if (舒米库通道.是否可用()) {
                选中 = 舒米库通道;
            } else if (根通道.是否可用()) {
                选中 = 根通道;
            }
        }

        if (选中 != null) {
            上次成功通道 = 选中;
            连续失败次数 = 0;
            当前通道 = 选中;
            状态文本 = "已连接：" + 选中.名称();
        } else {
            连续失败次数++;
            // 刚授权成功过的通道，偶发一次探测失败不立刻翻脸，避免“明明授权了却显示不可用”
            if (上次成功通道 != null && 连续失败次数 <= 2) {
                当前通道 = 上次成功通道;
                状态文本 = "已连接：" + 上次成功通道.名称();
            } else {
                当前通道 = null;
                状态文本 = 未授权说明();
            }
        }
        上次刷新时间 = System.currentTimeMillis();
        // 状态没变就不要反复广播，否则每个页面都会被无意义地重画一遍
        String 新状态 = 状态文本;
        if (!新状态.equals(上次广播状态)) {
            上次广播状态 = 新状态;
            轻事件总线.发布(轻事件总线.通道状态变化, 新状态);
        }
        return 当前通道;
    }

    /** 给界面用的具体原因说明，不触发探测。 */
    private static String 未授权说明() {
        if (!根通道.存在su文件()) {
            if (!Shizuku通道.已安装(上下文)) {
                return "没有 Root，也没有安装 Shizuku";
            }
            if (当前通道 == null && 舒米库通道.是否可用()) {
                return "已连接：Shizuku";
            }
            return "没有 Root，Shizuku 还没连上";
        }
        return "Root 未授权，Shizuku 也不可用";
    }

    public static 通道接口 当前() {
        通道接口 通道 = 当前通道;
        if (通道 != null) {
            return 通道;
        }
        return null;
    }

    /** 阻塞获取通道：只有后台任务才应该调用。 */
    public static 通道接口 确保通道() {
        通道接口 通道 = 当前通道;
        if (通道 != null) {
            return 通道;
        }
        return 刷新();
    }

    public static boolean 可用() {
        return 当前() != null;
    }

    public static String 状态文本() {
        return 状态文本;
    }

    public static long 上次刷新时间() {
        return 上次刷新时间;
    }

    public static 根权限通道 根通道() {
        return 根通道;
    }

    /** @return 是否真的把授权请求发给了 Shizuku */
    public static boolean 请求舒米库授权() {
        return Shizuku通道.请求授权();
    }

    public static Shizuku通道 舒米库通道() {
        return 舒米库通道;
    }

    public static Context 上下文() {
        return 上下文;
    }

    /** 执行命令；失败时自动重探通道并换通道重试一次。 */
    public static 执行结果 执行(String 命令, int 超时毫秒) {
        通道接口 通道 = 确保通道();
        if (通道 == null) {
            return 执行结果.失败("还没拿到 Root 或 Shizuku 授权，无法读取系统数据", 0);
        }
        执行结果 结果 = 通道.执行(命令, 超时毫秒);
        if (结果.成功()) {
            if (通道 == 根通道) {
                根通道.标记可用();
            }
            return 结果;
        }
        // 命令本身失败（比如应用不存在）不需要换通道；只有“没权限/通道挂了”才重试
        if (!是通道问题(结果)) {
            return 结果;
        }
        根通道().清除缓存();
        通道接口 备用 = 刷新();
        if (备用 != null && 备用 != 通道) {
            结果 = 备用.执行(命令, 超时毫秒);
        }
        return 结果;
    }

    private static boolean 是通道问题(执行结果 结果) {
        String 错误 = (结果.错误输出 == null ? "" : 结果.错误输出).toLowerCase();
        return 结果.已超时
                || 结果.返回码 == 127
                || 错误.contains("permission denied")
                || 错误.contains("not allowed")
                || 错误.contains("not authorized")
                || 错误.contains("没有运行")
                || 错误.contains("还没有给")
                || 错误.contains("连接不上");
    }
}
