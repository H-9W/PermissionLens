package com.jianji.permissionlens.服务;

import android.app.Notification;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;

import androidx.annotation.Nullable;

import com.jianji.permissionlens.工具.偏好;
import com.jianji.permissionlens.工具.权限词典;
import com.jianji.permissionlens.工具.轻事件总线;
import com.jianji.permissionlens.模型.应用信息;
import com.jianji.permissionlens.模型.权限事件;
import com.jianji.permissionlens.采集.历史解析器;
import com.jianji.permissionlens.采集.前台时间线读取器;
import com.jianji.permissionlens.采集.前台追踪器;
import com.jianji.permissionlens.采集.双重校准器;
import com.jianji.permissionlens.采集.应用扫描器;
import com.jianji.permissionlens.采集.后台运行读取器;
import com.jianji.permissionlens.采集.快照采集器;
import com.jianji.permissionlens.壳层.执行结果;
import com.jianji.permissionlens.壳层.通道网关;
import com.jianji.permissionlens.存储.应用数据器;
import com.jianji.permissionlens.存储.事件数据器;
import com.jianji.permissionlens.存储.管控日志数据器;
import com.jianji.permissionlens.存储.权限数据器;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/** 实时监控服务：周期拉取系统权限使用记录，入库并通知界面。 */
public class 监控服务 extends Service {

    public static final String 动作_开始 = "com.jianji.permissionlens.开始监控";
    public static final String 动作_停止 = "com.jianji.permissionlens.停止监控";
    public static final String 动作_刷新 = "com.jianji.permissionlens.立即刷新";
    public static final String 动作_悬浮窗 = "com.jianji.permissionlens.刷新悬浮窗";
    private static final long 首次回填毫秒 = 24L * 3600 * 1000;
    private static final long 应用刷新间隔毫秒 = 30L * 60 * 1000;

    private static volatile boolean 运行中;

    private final Handler 主线程 = new Handler(Looper.getMainLooper());
    /** 采集专用线程：永远只跑“读系统记录”这一件事，不被别的活插队。 */
    private final ExecutorService 采集线程 = Executors.newSingleThreadExecutor();
    /** 辅助线程：看前台应用、按需刷新等轻活，和采集分开，免得拖慢刷新节奏。 */
    private final ExecutorService 辅助线程 = Executors.newSingleThreadExecutor();
    private final AtomicBoolean 采集中 = new AtomicBoolean(false);
    private final 轻事件总线.监听器 设置监听 = (主题, 数据) -> {
        if (轻事件总线.设置变化.equals(主题)) {
            主线程.post(this::应用悬浮窗设置);
            重新排期();
        }
    };
    private volatile boolean 已停止;
    private volatile String 当前前台包名 = "";
    private String 空闲缓存包名 = "";
    private long 空闲缓存时刻;
    private 权限事件 空闲缓存事件;
    private long 上次解析时间;
    private long 上次应用刷新时间;
    private long 上次清理时间;
    private long 上次通知时间;
    private long 下次采集时刻;
    private 悬浮窗管理器 悬浮窗;
    private Notification 当前通知;
    private boolean 前台检查已启动;
    private String 上次前台查询结果 = "";
    private long 上次前台查询时刻;
    private volatile long 上次采集开始时刻;
    private volatile long 上次采集用时毫秒;
    private long 本轮开始时刻;
    private long 上次后台检测时刻;
    private long 上次后台推送时刻;
    private String 上次后台签名 = "";
    private Map<String, String> 名称缓存;
    private Map<String, Boolean> 系统缓存;
    private long 名称缓存时刻;

    public static void 启动(Context 上下文) {
        Intent 意图 = new Intent(上下文, 监控服务.class);
        意图.setAction(动作_开始);
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                上下文.startForegroundService(意图);
            } else {
                上下文.startService(意图);
            }
        } catch (Throwable 忽略) {
            // 后台启动受限时，等用户下次打开应用再开
        }
    }

    public static void 停止(Context 上下文) {
        Intent 意图 = new Intent(上下文, 监控服务.class);
        意图.setAction(动作_停止);
        try {
            上下文.startService(意图);
        } catch (Throwable 忽略) {
            // 服务已停止时忽略
        }
    }

    /** 马上采集一次（不清空已有记录）。 */
    public static void 立即刷新(Context 上下文) {
        Intent 意图 = new Intent(上下文, 监控服务.class);
        意图.setAction(动作_刷新);
        try {
            上下文.startService(意图);
        } catch (Throwable 忽略) {
            // 服务未启动时忽略
        }
    }

    /** 设置里的悬浮窗开关变化时调用：让正在运行的服务立刻显示或收起悬浮窗。 */
    public static void 刷新悬浮窗(Context 上下文) {
        Intent 意图 = new Intent(上下文, 监控服务.class);
        意图.setAction(动作_悬浮窗);
        try {
            上下文.startService(意图);
        } catch (Throwable 忽略) {
            // 服务没在运行时忽略，下次启动会按设置自动显示
        }
    }

    public static boolean 是否运行中() {
        return 运行中;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        偏好.初始化(this);
        运行中 = true;
        偏好.设监控中(true);
        进入前台();
        应用悬浮窗设置();
        轻事件总线.订阅(设置监听);
        轻事件总线.发布(轻事件总线.监控状态变化, true);
        // 启动后先等 1 秒，让界面先把首屏画出来，避免启动瞬间抢 CPU
        主线程.postDelayed(循环任务, 1000);
    }

    @Override
    public int onStartCommand(@Nullable Intent 意图, int 标志, int 启动编号) {
        if (意图 != null && 动作_停止.equals(意图.getAction())) {
            停止自身();
            return START_NOT_STICKY;
        }
        if (意图 != null && 动作_刷新.equals(意图.getAction())) {
            重新排期();
            主线程.post(循环任务);
        }
        if (意图 != null && 动作_悬浮窗.equals(意图.getAction())) {
            应用悬浮窗设置();
            return 已停止 ? START_NOT_STICKY : START_STICKY;
        }
        偏好.设监控中(true);
        // 停止过程中又被启动（例如用户连续切换开关）时，把循环重新拉起来，避免“开了却不刷新”
        if (已停止) {
            已停止 = false;
            运行中 = true;
            进入前台();
            应用悬浮窗设置();
            轻事件总线.发布(轻事件总线.监控状态变化, true);
            主线程.removeCallbacks(循环任务);
            主线程.post(循环任务);
        }
        运行中 = true;
        return START_STICKY;
    }

    private void 进入前台() {
        当前通知 = 通知工厂.构建(this, "权限鉴视正在监控", "正在读取权限使用记录…");
        try {
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(通知工厂.通知编号, 当前通知, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            } else {
                startForeground(通知工厂.通知编号, 当前通知);
            }
        } catch (Throwable 异常) {
            // 通知权限被拒或 ROM 限制时不要崩，退化为普通服务
        }
    }

    /** 按当前开关决定：该显示就显示，该收起就收起。开关改了不用重启服务也能立刻生效。 */
    private void 应用悬浮窗设置() {
        if (已停止) {
            return;
        }
        try {
            if (偏好.悬浮窗开关()) {
                if (悬浮窗 == null) {
                    悬浮窗 = new 悬浮窗管理器(this);
                }
                if (!悬浮窗.显示()) {
                    // 权限被系统回收或视图异常时重建一次
                    悬浮窗.移除();
                    悬浮窗 = new 悬浮窗管理器(this);
                    悬浮窗.显示();
                }
                启动前台检查();
            } else if (悬浮窗 != null) {
                悬浮窗.移除();
                悬浮窗 = null;
                停止前台检查();
            }
        } catch (Throwable 忽略) {
            // 悬浮窗异常不能影响监控本身
        }
    }

    /**
     * 每隔两秒轻量看一眼用户是不是换了应用。
     *
     * 以前只在采集循环里更新前台应用，刷新间隔被调到 15 秒时，浮窗会在旧应用上停很久，
     * 看起来就像“显示别的应用”。现在单独用 2 秒的节奏跟一下，换应用基本立刻跟上，
     * 而且这活儿放在后台线程做，不占主线程。
     */
    private final Runnable 前台检查任务 = new Runnable() {
        @Override
        public void run() {
            if (已停止 || 悬浮窗 == null || !偏好.悬浮窗开关()) {
                前台检查已启动 = false;
                return;
            }
            检查前台变化();
            主线程.postDelayed(this, 2000);
        }
    };

    private void 启动前台检查() {
        if (前台检查已启动) {
            return;
        }
        前台检查已启动 = true;
        主线程.removeCallbacks(前台检查任务);
        主线程.postDelayed(前台检查任务, 2000);
    }

    private void 停止前台检查() {
        前台检查已启动 = false;
        主线程.removeCallbacks(前台检查任务);
    }

    private void 检查前台变化() {
        // 采集正在进行时先让路，别和 dumpsys 抢通道
        if (采集中.get()) {
            return;
        }
        辅助线程.execute(() -> {
            try {
                String 包名 = 取当前前台包名();
                if (包名.isEmpty() || 包名.equals(当前前台包名)) {
                    return;
                }
                当前前台包名 = 包名;
                // 换应用了就马上把浮窗切过去，不等下一轮采集
                主线程.post(this::悬浮窗空闲);
            } catch (Throwable 忽略) {
                // 读不到前台应用时保持原样，下一轮再试
            }
        });
    }

    private final Runnable 循环任务 = new Runnable() {
        @Override
        public void run() {
            if (已停止) {
                return;
            }
            采一轮();
            排期下一次();
        }
    };

    /** 按当前设置重新排期，改完刷新间隔马上生效。 */
    private void 重新排期() {
        主线程.removeCallbacks(循环任务);
        if (!已停止) {
            主线程.post(循环任务);
        }
    }

    private void 排期下一次() {
        long 设定间隔 = Math.max(1000L, 偏好.刷新间隔() * 1000L);
        // 按“固定节奏”补差：本轮花了多久，就只补剩下的时间。
        // 这样设 1 秒就是稳稳的 1 秒一次，而不是“1 秒 + 读完的耗时”越拖越慢。
        long 本轮耗时 = 本轮开始时刻 > 0
                ? System.currentTimeMillis() - 本轮开始时刻 : 0;
        long 实际间隔 = Math.max(300L, 设定间隔 - 本轮耗时);
        下次采集时刻 = SystemClock.elapsedRealtime() + 实际间隔;
        主线程.removeCallbacks(循环任务);
        if (!已停止) {
            主线程.postDelayed(循环任务, 实际间隔);
        }
    }

    private void 采一轮() {
        if (!采集中.compareAndSet(false, true)) {
            return;
        }
        本轮开始时刻 = System.currentTimeMillis();
        采集线程.execute(() -> {
            try {
                执行采集();
            } catch (Throwable 异常) {
                刷新通知("读取出错了：" + 异常.getMessage());
            } finally {
                采集中.set(false);
            }
        });
    }

    private void 执行采集() {
        上次采集开始时刻 = System.currentTimeMillis();
        if (!通道网关.可用()) {
            // 让网关在后台重新探测一次，用户刚授权时下一轮就能恢复，不需要重装/重启
            通道网关.后台探测();
            刷新通知("等待授权：在设置里授予 Root 或 Shizuku 后会自动开始");
            return;
        }
        刷新应用清单();

        // 一次 shell 拿回三段数据：当前前台应用、全部权限记录、正在运行的进程。
        // 同一个快照里的数据，两个页面看到的时间与内容才能对得上。
        快照采集器.快照 快照 = 快照采集器.采集(30_000);
        if (!快照.成功) {
            刷新通知("读取失败：" + 快照.错误);
            轻事件总线.发布(轻事件总线.采集完成,
                    new long[]{System.currentTimeMillis(), 快照.耗时毫秒});
            return;
        }

        String 前台 = 快照采集器.解析前台包名(快照.前台输出, getPackageName());
        if (!前台.isEmpty()) {
            当前前台包名 = 前台;
        } else if (当前前台包名.isEmpty()) {
            当前前台包名 = 取当前前台包名();
        }

        long 现在 = System.currentTimeMillis();
        long 起点;
        if (偏好.已回填() && 偏好.上次解析时间() > 0) {
            起点 = Math.max(偏好.上次解析时间() - 2000L, 现在 - 12L * 3600 * 1000);
        } else {
            起点 = 现在 - 首次回填毫秒;
        }

        历史解析器.结果 解析结果 = 历史解析器.解析(快照.权限输出, 起点);
        for (Map.Entry<String, Map<String, String>> 项 : 解析结果.各应用操作模式.entrySet()) {
            try {
                权限数据器.刷新操作状态(项.getKey(), 项.getValue());
            } catch (Throwable 忽略) {
                // 单个应用状态更新失败不影响整体
            }
        }

        // 第二路：最近任务里的前台时间线，和主通道逐条对照后再入库。
        // 两路来自同一次系统快照，时间基准一致，比对才有意义。
        try {
            List<前台时间线读取器.窗口> 时间线 = 前台时间线读取器.解析成窗口(快照.任务输出, 现在);
            双重校准器.比对(解析结果.事件列表, 时间线);
        } catch (Throwable 忽略) {
            // 第二路读不到时按主通道记录，监控不能因为校准失败停掉
        }

        if (!解析结果.事件列表.isEmpty()) {
            剔除自采集(解析结果.事件列表);
            int 新增 = 事件数据器.批量插入(解析结果.事件列表);
            if (新增 > 0) {
                List<权限事件> 重点事件 = 筛选重点(解析结果.事件列表);
                更新应用摘要(重点事件);
                轻事件总线.发布(轻事件总线.有新事件, 解析结果.事件列表);
            }
        }

        检查后台运行(快照.进程输出, 现在);

        偏好.设上次解析时间(现在);
        偏好.设已回填(true);
        清理过期();
        刷新通知摘要(解析结果.事件列表);

        上次采集用时毫秒 = System.currentTimeMillis() - 上次采集开始时刻;
        if (上次采集用时毫秒 > 5000) {
            // 只有明显变慢时才留一行日志，方便排查“为什么刷新变慢了”
            android.util.Log.i("权限鉴视", "采集偏慢 用时=" + 上次采集用时毫秒
                    + "ms 事件=" + 解析结果.事件列表.size() + " 条");
        }
        轻事件总线.发布(轻事件总线.采集完成,
                new long[]{System.currentTimeMillis(), 上次采集用时毫秒});
    }

    /** 监控自己每轮都要查一次用量，这类事件是自采集噪音，入库前直接丢掉。 */
    private void 剔除自采集(List<权限事件> 列表) {
        String 自身 = getPackageName();
        Iterator<权限事件> 迭代 = 列表.iterator();
        while (迭代.hasNext()) {
            权限事件 事件 = 迭代.next();
            if (事件 == null) {
                迭代.remove();
                continue;
            }
            if (自身.equals(事件.包名) && 事件.权限名 != null && 事件.权限名.contains("USAGE_STATS")) {
                迭代.remove();
            }
        }
    }

    /** 后台运行检测：是否还有别的应用在后台活着，系统应用和第三方分开报。 */
    private void 检查后台运行(String 进程输出, long 现在) {
        if (进程输出 == null || 进程输出.trim().isEmpty()) {
            return;
        }
        // 两秒内的重复快照直接跳过，避免 1 秒间隔时反复解析同一份进程表
        if (现在 - 上次后台检测时刻 < 1200L) {
            return;
        }
        上次后台检测时刻 = 现在;
        try {
            // 名称表/系统标记一分钟取一次就够，避免每秒采集时反复查库，拖慢别的页面
            if (名称缓存 == null || 现在 - 名称缓存时刻 > 60_000L) {
                名称缓存 = 应用数据器.名称表();
                系统缓存 = 应用数据器.系统应用表();
                名称缓存时刻 = 现在;
            }
            后台运行读取器.结果 结果 = 后台运行读取器.解析(进程输出,
                    名称缓存, 系统缓存, getPackageName(), 当前前台包名);
            StringBuilder 签名 = new StringBuilder();
            签名.append(结果.第三方数量()).append('/').append(结果.系统数量());
            for (int 序号 = 0; 序号 < Math.min(6, 结果.第三方.size()); 序号++) {
                签名.append('/').append(结果.第三方.get(序号).包名);
            }
            后台运行读取器.记住(结果);
            // 内容变了立刻推；没变也每 10 秒推一次，保证刚打开的页面能马上看到数字
            if (!签名.toString().equals(上次后台签名)
                    || 现在 - 上次后台推送时刻 > 10_000L) {
                上次后台签名 = 签名.toString();
                上次后台推送时刻 = 现在;
                轻事件总线.发布(轻事件总线.后台检测完成, 结果);
            }
        } catch (Throwable 忽略) {
            // 进程表解析失败不影响权限记录
        }
    }

    private List<权限事件> 筛选重点(List<权限事件> 列表) {
        List<权限事件> 结果 = new ArrayList<>();
        for (权限事件 事件 : 列表) {
            if (权限词典.操作敏感(事件.操作名) >= 2) {
                结果.add(事件);
                if (结果.size() >= 20) {
                    break;
                }
            }
        }
        return 结果;
    }

    private void 更新应用摘要(List<权限事件> 列表) {
        if (列表.isEmpty()) {
            return;
        }
        Map<String, 权限事件> 最新 = new HashMap<>();
        for (权限事件 事件 : 列表) {
            权限事件 已有 = 最新.get(事件.包名);
            if (已有 == null || 事件.时间 > 已有.时间) {
                最新.put(事件.包名, 事件);
            }
        }
        boolean 有变化 = false;
        for (Map.Entry<String, 权限事件> 项 : 最新.entrySet()) {
            权限事件 事件 = 项.getValue();
            try {
                String 摘要 = 事件.权限中文 + "（" + 事件.前后台文案() + "）";
                应用数据器.更新最近使用(事件.包名, 事件.时间, 摘要);
                有变化 = true;
            } catch (Throwable 忽略) {
                // 忽略单条更新失败
            }
        }
        if (有变化) {
            轻事件总线.发布(轻事件总线.应用清单已更新, 最新.size());
        }
    }

    private void 刷新应用清单() {
        long 现在 = System.currentTimeMillis();
        boolean 需要刷新 = 现在 - 上次应用刷新时间 > 应用刷新间隔毫秒;
        if (!需要刷新) {
            return;
        }
        上次应用刷新时间 = 现在;
        try {
            List<应用信息> 列表 = 应用扫描器.扫描(this);
            if (!列表.isEmpty()) {
                应用数据器.批量保存(列表);
                轻事件总线.发布(轻事件总线.应用清单已更新, 列表.size());
            }
        } catch (Throwable 忽略) {
            // 扫描失败保留旧数据
        }
    }

    private void 清理过期() {
        long 现在 = System.currentTimeMillis();
        if (现在 - 上次清理时间 < 3600_000L) {
            return;
        }
        上次清理时间 = 现在;
        int 天数 = Math.max(1, 偏好.保留天数());
        long 最早 = 现在 - 天数 * 86_400_000L;
        事件数据器.清理(最早);
        // 1.4.1：审计日志跟着同一套保留期走，否则批量管控会让它无限长
        管控日志数据器.清理(最早);
    }

    private void 刷新通知(String 内容) {
        当前通知 = 通知工厂.构建(this, "权限鉴视正在监控", 内容);
        try {
            通知工厂.更新(this, 当前通知);
        } catch (Throwable 忽略) {
            // 通知被禁用时忽略
        }
    }

    private void 刷新通知摘要(List<权限事件> 新事件) {
        权限事件 最佳 = 挑选当前应用的事件(新事件);
        if (最佳 == null) {
            刷新通知("监控中 · 刷新间隔 " + 偏好.刷新间隔() + " 秒");
            悬浮窗空闲();
            return;
        }
        String 名称 = 取应用名称(最佳.包名);
        String 内容 = 名称 + " · " + 最佳.权限中文 + " · " + 最佳.前后台文案()
                + " · " + 时间文本(最佳.时间);
        刷新通知(内容);
        悬浮窗更新(名称, 最佳);
    }

    /**
     * 只挑“用户当前正在使用的应用”的敏感记录。
     *
     * 原来取的是整份记录里最新的一条，而系统进程（电话服务、系统界面、Android 系统）
     * 的记录几乎每轮都在刷，于是用户在 A 应用里，浮窗却在报 B 应用，完全对不上。
     * 现在先拿到真正的前台应用包名，只挑这个包名的事件；拿不到前台包名时，
     * 只挑明确标为前台的记录，并且排掉系统和自身进程。
     */
    private 权限事件 挑选当前应用的事件(List<权限事件> 事件列表) {
        String 前台 = 当前前台包名;
        权限事件 最佳 = null;
        for (权限事件 事件 : 事件列表) {
            if (事件.前后台已判定 == false) {
                continue;
            }
            if (权限词典.操作敏感(事件.操作名) < 2) {
                continue;
            }
            if (是系统噪音包名(事件.包名)) {
                continue;
            }
            if (!前台.isEmpty()) {
                if (!前台.equals(事件.包名)) {
                    continue;
                }
            } else if (!事件.前台) {
                continue;
            }
            if (最佳 == null || 事件.时间 > 最佳.时间) {
                最佳 = 事件;
            }
        }
        return 最佳;
    }

    /** 这些包名不是用户“正在用的应用”，浮窗和通知里不该出现。 */
    private boolean 是系统噪音包名(String 包名) {
        if (包名 == null || 包名.isEmpty()) {
            return true;
        }
        if ("android".equals(包名)
                || 包名.equals(getPackageName())
                || 包名.startsWith("com.android.systemui")
                || 包名.startsWith("com.android.phone")
                || 包名.startsWith("com.android.server.telecom")
                || 包名.startsWith("com.android.providers")) {
            return true;
        }
        return false;
    }

    /** 当前前台应用没有新记录时，显示它最近一次真实用过的权限，而不是随便找一条别人的。 */
    private void 悬浮窗空闲() {
        if (悬浮窗 == null) {
            return;
        }
        try {
            String 包名 = 当前前台包名;
            if (包名.isEmpty()) {
                悬浮窗.更新("等待权限使用", "—", "监控中");
                return;
            }
            权限事件 最近 = 取最近敏感记录(包名);
            if (最近 == null) {
                悬浮窗.更新(取应用名称(包名), "本应用暂无敏感权限使用", "当前应用");
                return;
            }
            悬浮窗.更新(取应用名称(包名), 最近.权限中文,
                    "最近一次 " + 时间文本(最近.时间) + " · " + 最近.前后台文案());
        } catch (Throwable 忽略) {
            // 浮窗异常忽略
        }
    }

    private 权限事件 取最近敏感记录(String 包名) {
        long 现在 = System.currentTimeMillis();
        if (包名.equals(空闲缓存包名) && 现在 - 空闲缓存时刻 < 10_000L) {
            return 空闲缓存事件;
        }
        权限事件 命中 = null;
        try {
            for (权限事件 事件 : 事件数据器.查询应用(包名, 5)) {
                if (权限词典.操作敏感(事件.操作名) >= 2) {
                    命中 = 事件;
                    break;
                }
            }
        } catch (Throwable 忽略) {
            命中 = null;
        }
        空闲缓存包名 = 包名;
        空闲缓存时刻 = 现在;
        空闲缓存事件 = 命中;
        return 命中;
    }

    /** 取当前前台应用包名：先试系统的使用记录，没有授权时用 root 读当前 Activity。 */
    private String 取当前前台包名() {
        // 两秒内的结果直接复用，避免反复跑 dumpsys 拖慢采集
        long 现在 = System.currentTimeMillis();
        if (!上次前台查询结果.isEmpty() && 现在 - 上次前台查询时刻 < 1500L) {
            return 上次前台查询结果;
        }
        String 结果包名 = 查询前台包名();
        上次前台查询结果 = 结果包名;
        上次前台查询时刻 = 现在;
        return 结果包名;
    }

    private String 查询前台包名() {
        try {
            if (前台追踪器.有查看权限(this)) {
                String 包名 = 前台追踪器.当前前台包名(this);
                if (包名 != null && !包名.isEmpty() && !包名.equals(getPackageName())) {
                    return 包名;
                }
            }
        } catch (Throwable 忽略) {
            // 读不到就换 root
        }
        try {
            执行结果 结果 = 通道网关.执行(
                    "dumpsys activity activities | grep ResumedActivity", 8000);
            if (结果.成功() && 结果.标准输出 != null) {
                java.util.regex.Matcher 匹配 = java.util.regex.Pattern
                        .compile("(?:u\\d+\\s+)?([A-Za-z0-9_]+(?:\\.[A-Za-z0-9_]+)+)/")
                        .matcher(结果.标准输出);
                while (匹配.find()) {
                    String 候选 = 匹配.group(1);
                    if (!候选.equals(getPackageName())) {
                        return 候选;
                    }
                }
            }
        } catch (Throwable 忽略) {
            // 都没有就留空，浮窗退化为只显示前台标记的记录
        }
        return "";
    }

    private void 悬浮窗更新(String 应用名, 权限事件 事件) {
        if (悬浮窗 == null) {
            return;
        }
        try {
            悬浮窗.更新(应用名, 事件.权限中文, 事件.前后台文案(), 事件.结果);
        } catch (Throwable 忽略) {
            // 悬浮窗被系统回收时忽略
        }
    }

    private String 取应用名称(String 包名) {
        try {
            应用信息 应用 = 应用数据器.取(包名);
            if (应用.名称 != null && !应用.名称.isEmpty()) {
                return 应用.名称;
            }
        } catch (Throwable 忽略) {
            // 回退到系统标签
        }
        try {
            android.content.pm.PackageManager 包管理 = getPackageManager();
            android.content.pm.ApplicationInfo 信息 = 包管理.getApplicationInfo(包名, 0);
            CharSequence 标签 = 包管理.getApplicationLabel(信息);
            if (标签 != null && 标签.length() > 0) {
                return 标签.toString();
            }
        } catch (Throwable 忽略) {
            // 回退到包名
        }
        return 包名;
    }

    private String 时间文本(long 毫秒) {
        return new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date(毫秒));
    }

    private void 停止自身() {
        已停止 = true;
        运行中 = false;
        偏好.设监控中(false);
        停止前台检查();
        if (悬浮窗 != null) {
            悬浮窗.移除();
            悬浮窗 = null;
        }
        主线程.removeCallbacksAndMessages(null);
        try {
            stopForeground(STOP_FOREGROUND_REMOVE);
        } catch (Throwable 忽略) {
            // 忽略
        }
        stopSelf();
        轻事件总线.发布(轻事件总线.监控状态变化, false);
    }

    @Override
    public void onDestroy() {
        已停止 = true;
        运行中 = false;
        停止前台检查();
        // 不在这里把“监控中”改成 false：被系统清掉时用户其实还开着，
        // 保留标记，下次打开应用会自动恢复；只有用户主动停止才写 false。
        轻事件总线.取消(设置监听);
        if (悬浮窗 != null) {
            悬浮窗.移除();
            悬浮窗 = null;
        }
        主线程.removeCallbacksAndMessages(null);
        采集线程.shutdownNow();
        辅助线程.shutdownNow();
        super.onDestroy();
        轻事件总线.发布(轻事件总线.监控状态变化, false);
    }

    @Nullable
    @Override
    public IBinder onBind(Intent 意图) {
        return null;
    }
}
