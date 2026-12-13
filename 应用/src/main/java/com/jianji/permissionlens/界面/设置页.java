package com.jianji.permissionlens.界面;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.button.MaterialButton;
import com.jianji.permissionlens.R;
import com.jianji.permissionlens.采集.应用扫描器;
import com.jianji.permissionlens.采集.校准器;
import com.jianji.permissionlens.壳层.通道网关;
import com.jianji.permissionlens.工具.偏好;
import com.jianji.permissionlens.工具.表格导出;
import com.jianji.permissionlens.工具.界面工具;
import com.jianji.permissionlens.工具.轻事件总线;
import com.jianji.permissionlens.工具.系统适配;
import com.jianji.permissionlens.模型.应用信息;
import com.jianji.permissionlens.模型.权限事件;
import com.jianji.permissionlens.服务.监控服务;
import com.jianji.permissionlens.存储.应用数据器;
import com.jianji.permissionlens.存储.事件数据器;
import com.jianji.permissionlens.存储.管控日志数据器;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** 设置页：授权通道、监控开关、数据管理。 */
public class 设置页 extends Fragment implements 轻事件总线.监听器, 主界面.可刷新 {

    private MaterialSwitch 监控开关;
    private MaterialSwitch 悬浮窗开关;
    private MaterialSwitch 通知开关;
    private MaterialSwitch 噪音开关;
    private MaterialSwitch 开机开关;
    private TextView 通道文本;
    private TextView 数据文本;
    private TextView 更新状态文本;
    private TextView 更新说明文本;
    private android.widget.ProgressBar 更新进度;
    private MaterialButton 更新按钮;
    /** 下载中让那行副标题跟着进度走；下载一结束就停。 */
    private final Runnable 进度轮询 = new Runnable() {
        @Override
        public void run() {
            if (!isAdded() || getView() == null) {
                return;
            }
            续装已下载的包();
        }
    };
    private 滑动分段条 优先组;
    private 滑动分段条 间隔组;
    private 滑动分段条 保留组;
    private boolean 同步中;
    private boolean 校准中;
    private long 上次通道刷新;
    private ExecutorService 后台;
    private final Handler 主线程 = new Handler(Looper.getMainLooper());

    private final ActivityResultLauncher<Intent> 悬浮窗授权 =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), 结果 -> {
                同步开关();
                if (偏好.悬浮窗开关()) {
                    // 刚拿到权限：立刻让服务把浮窗显示出来
                    if (!监控服务.是否运行中()) {
                        监控服务.启动(requireContext());
                    }
                    监控服务.刷新悬浮窗(requireContext());
                    主线程.postDelayed(this::校验悬浮窗, 1200);
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater 布局器, @Nullable ViewGroup 父容器,
                             @Nullable Bundle 状态) {
        return 布局器.inflate(R.layout.page_settings, 父容器, false);
    }

    @Override
    public void onViewCreated(@NonNull View 视图, @Nullable Bundle 状态) {
        后台 = Executors.newSingleThreadExecutor();
        监控开关 = 绑定开关行(视图, R.id.row_monitor, "开始实时监控", "把每一次权限调用都记下来");
        悬浮窗开关 = 绑定开关行(视图, R.id.row_overlay, "显示悬浮窗", "屏幕上常挂一张卡片，随时看最近一次调用");
        通知开关 = 绑定开关行(视图, R.id.row_notice, "状态栏常驻通知", "通知栏留一条，知道它还在跑");
        噪音开关 = 绑定开关行(视图, R.id.row_noise, "显示系统噪音操作", "系统自己的查询也先列出来，方便对照");
        开机开关 = 绑定开关行(视图, R.id.row_boot, "开机自动开始监控", "重启手机后自己接着记，不用再手动开");
        通道文本 = 视图.findViewById(R.id.set_channel_status);
        数据文本 = 视图.findViewById(R.id.set_data_summary);
        优先组 = 视图.findViewById(R.id.set_priority);
        间隔组 = 视图.findViewById(R.id.set_interval);
        保留组 = 视图.findViewById(R.id.set_retention);

        初始化优先组();
        初始化间隔组();
        初始化保留组();
        绑定按钮(视图);
        绑定开关();
        初始化仓库(视图);
        初始化更新(视图);
        初始化关于(视图);
        初始化版本历史(视图);
        轻事件总线.订阅(this);
        同步开关();
        刷新通道状态();
        刷新数据摘要();
    }

    private void 绑定按钮(View 视图) {
        MaterialButton 检测 = 视图.findViewById(R.id.set_detect);
        检测.setOnClickListener(按钮 -> {
            界面工具.提示(requireContext(), "正在重新检测授权…");
            // 清掉 Root 的旧缓存，刚在 Root 管理器里点了允许也能立刻识别
            通道网关.根通道().清除缓存();
            刷新通道状态();
        });

        MaterialButton 请求 = 视图.findViewById(R.id.set_shizuku);
        请求.setOnClickListener(按钮 -> {
            if (!com.jianji.permissionlens.壳层.Shizuku通道.已安装(requireContext())) {
                界面工具.提示(requireContext(), "未安装 Shizuku，请先安装并启动 Shizuku 服务");
                return;
            }
            boolean 已发送 = 通道网关.请求舒米库授权();
            if (已发送) {
                界面工具.提示(requireContext(), "已发送授权请求，请在 Shizuku 弹窗里点允许");
            } else {
                界面工具.提示(requireContext(), "Shizuku 服务没有运行，请先在 Shizuku 里启动服务");
            }
            主线程.postDelayed(this::刷新通道状态, 800);
        });

        MaterialButton 用量 = 视图.findViewById(R.id.set_usage);
        用量.setOnClickListener(按钮 -> {
            try {
                startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS));
            } catch (Throwable 异常) {
                界面工具.提示(requireContext(), "无法打开用量访问设置：" + 异常.getMessage());
            }
        });

        MaterialButton 重扫 = 视图.findViewById(R.id.set_rescan);
        重扫.setOnClickListener(按钮 -> 重新扫描());

        View 用量行 = 视图.findViewById(R.id.check_row_usage);
        if (用量行 != null) {
            用量行.setOnClickListener(按钮 -> {
                try {
                    startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS));
                } catch (Throwable 异常) {
                    界面工具.提示(requireContext(), "无法打开用量访问设置：" + 异常.getMessage());
                }
            });
        }
        View 通知行 = 视图.findViewById(R.id.check_row_notice);
        if (通知行 != null) {
            通知行.setOnClickListener(按钮 -> {
                try {
                    startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, requireContext().getPackageName()));
                } catch (Throwable 异常) {
                    界面工具.提示(requireContext(), "无法打开通知设置：" + 异常.getMessage());
                }
            });
        }

        MaterialButton 校准 = 视图.findViewById(R.id.set_calibrate);
        if (校准 != null) {
            校准.setOnClickListener(按钮 -> 执行校准(校准));
        }

        MaterialButton 导出CSV = 视图.findViewById(R.id.set_export_csv);
        if (导出CSV != null) {
            导出CSV.setOnClickListener(按钮 -> 导出记录());
        }

        // HTML 导出连同「看上次」「清本次」一起收进了导出页，这里只留一个入口
        View 导出入口 = 视图.findViewById(R.id.set_export_entry);
        if (导出入口 != null) {
            导出入口.setOnClickListener(按钮 ->
                    startActivity(new Intent(requireContext(), 导出页.class)));
        }

        // 1.4：管控日志以前只写不读，这里给它一个入口
        View 管控入口 = 视图.findViewById(R.id.set_log_entry);
        if (管控入口 != null) {
            管控入口.setOnClickListener(按钮 ->
                    startActivity(new Intent(requireContext(), 管控历史页.class)));
        }

        MaterialButton 清空 = 视图.findViewById(R.id.set_clear);
        if (清空 != null) {
            清空.setOnClickListener(按钮 -> 确认清空());
        }

        绑定厂商适配(视图);
    }

    private void 绑定厂商适配(View 视图) {
        TextView 状态 = 视图.findViewById(R.id.set_vendor_status);
        TextView 说明 = 视图.findViewById(R.id.set_vendor_hint);
        if (说明 != null) {
            说明.setText(系统适配.适配说明());
        }
        if (状态 != null) {
            刷新厂商状态();
        }
        View 自启动 = 视图.findViewById(R.id.set_autostart);
        自启动.setOnClickListener(按钮 -> {
            int 结果 = 系统适配.打开自启动(requireContext());
            if (结果 == 系统适配.打开_应用详情) {
                界面工具.提示(requireContext(), 系统适配.应用详情提示("自启动"));
            } else if (结果 == 系统适配.打开_失败) {
                界面工具.提示(requireContext(), "这台手机没有可打开的自启动页，请到系统设置里手动允许后台运行");
            }
        });
        View 电池 = 视图.findViewById(R.id.set_battery);
        电池.setOnClickListener(按钮 -> {
            int 结果 = 系统适配.打开后台限制(requireContext());
            if (结果 == 系统适配.打开_应用详情) {
                界面工具.提示(requireContext(), 系统适配.应用详情提示("关闭电池优化"));
            } else if (结果 == 系统适配.打开_失败) {
                界面工具.提示(requireContext(), "没能打开电池设置，请手动到系统「电池」里允许本应用后台运行");
            }
            if (状态 != null) {
                主线程.postDelayed(() -> {
                    if (isAdded() && 状态 != null) {
                        刷新厂商状态();
                    }
                }, 1800);
            }
        });
        View 应用列表 = 视图.findViewById(R.id.set_applist);
        应用列表.setOnClickListener(按钮 -> {
            int 结果 = 系统适配.打开应用列表权限(requireContext());
            if (结果 == 系统适配.打开_应用详情) {
                界面工具.提示(requireContext(), "已打开应用信息页；小米 / Redmi 请在「权限」里允许「获取应用列表」");
            } else if (结果 == 系统适配.打开_失败) {
                界面工具.提示(requireContext(), "没能打开设置，请手动到应用管理里允许「获取应用列表」");
            }
        });
        View 悬浮窗 = 视图.findViewById(R.id.set_overlay_perm);
        悬浮窗.setOnClickListener(按钮 -> {
            int 结果 = 系统适配.打开悬浮窗设置(requireContext());
            if (结果 == 系统适配.打开_失败) {
                界面工具.提示(requireContext(), "没能打开悬浮窗设置，请到系统设置里允许「显示在其他应用上层」");
            }
        });
    }

    /** 一行开关：左边标题加一句说明，整行点了就切开关。 */
    private MaterialSwitch 绑定开关行(View 视图, int 行编号, String 标题, String 说明) {
        View 行 = 视图.findViewById(行编号);
        if (行 == null) {
            return null;
        }
        MaterialSwitch 开关 = 行.findViewById(R.id.switch_row_toggle);
        TextView 标题格 = 行.findViewById(R.id.switch_row_title);
        TextView 说明格 = 行.findViewById(R.id.switch_row_desc);
        if (标题格 != null) {
            标题格.setText(标题);
        }
        if (说明格 != null) {
            说明格.setText(说明);
        }
        if (开关 != null) {
            开关.setClickable(false);
            行.setOnClickListener(点击 -> 开关.toggle());
        }
        return 开关;
    }

    /** GitHub 卡片：点一下把仓库交给浏览器打开。 */
    private void 初始化仓库(View 视图) {
        View 卡片 = 视图.findViewById(R.id.set_github_card);
        if (卡片 != null) {
            卡片.setOnClickListener(点击 -> 打开仓库());
        }
    }

    private void 打开仓库() {
        try {
            Intent 意图 = new Intent(Intent.ACTION_VIEW,
                    Uri.parse("https://github.com/H-9W/PermissionLens"));
            意图.addCategory(Intent.CATEGORY_BROWSABLE);
            startActivity(意图);
        } catch (Throwable 异常) {
            界面工具.提示(requireContext(), "手机上没有能打开网页的应用，可以自己搜 “PermissionLens GitHub”");
        }
    }

    /** 机型说明一句话，下面四条清单各自亮灯：绿色=已就绪，灰色=还没弄。 */
    private void 刷新厂商状态() {
        if (!isAdded() || getView() == null) {
            return;
        }
        TextView 概述 = getView().findViewById(R.id.set_vendor_status);
        if (概述 != null) {
            概述.setText(系统适配.机型说明());
        }
        更新适配行(R.id.vendor_dot_battery, R.id.vendor_state_battery,
                系统适配.已忽略电池优化(requireContext()),
                "已允许后台常驻", "系统仍可能清掉后台，点这一行去关掉电池优化");
        更新适配行(R.id.vendor_dot_overlay, R.id.vendor_state_overlay,
                Settings.canDrawOverlays(requireContext()),
                "已允许显示在其他应用上层", "还没允许，悬浮窗开了也显示不出来");
        更新适配行(R.id.vendor_dot_notice, R.id.vendor_state_notice,
                系统适配.通知已开启(requireContext()),
                "已开启，常驻通知能看到监控在跑", "通知被系统关了，常驻通知不会出现");
    }

    private void 更新适配行(int 圆点编号, int 文字编号, boolean 正常, String 好话, String 差话) {
        View 圆点 = getView() == null ? null : getView().findViewById(圆点编号);
        if (圆点 != null) {
            圆点.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                    requireContext().getColor(正常 ? R.color.状态_允许 : R.color.卡片描边)));
        }
        TextView 文字 = getView() == null ? null : getView().findViewById(文字编号);
        if (文字 != null) {
            文字.setText(正常 ? 好话 : 差话);
            文字.setTextColor(requireContext().getColor(正常 ? R.color.文本主 : R.color.文本弱));
        }
    }

    /** 一键校准：全部重新读一遍，然后用一句话告诉用户“原来多少条、现在多少条”。 */
    private void 执行校准(MaterialButton 按钮) {
        if (!isAdded() || 校准中) {
            return;
        }
        校准中 = true;
        按钮.setEnabled(false);
        MaterialAlertDialogBuilder 对话框 = new MaterialAlertDialogBuilder(requireContext(), R.style.主题_对话框)
                .setTitle("正在校准")
                .setMessage("正在重新读取系统里的权限记录，请稍候…\n期间不要关闭应用。")
                .setCancelable(false);
        androidx.appcompat.app.AlertDialog 进度 = 对话框.show();
        后台.execute(() -> {
            校准器.结果 结果;
            try {
                结果 = 校准器.执行(requireContext());
            } catch (Throwable 异常) {
                结果 = new 校准器.结果();
                结果.有错误 = true;
                结果.错误 = 异常.getMessage();
            }
            final 校准器.结果 最终结果 = 结果;
            if (!isAdded()) {
                return;
            }
            主线程.post(() -> {
                校准中 = false;
                按钮.setEnabled(true);
                try {
                    进度.dismiss();
                } catch (Throwable 忽略) {
                    // 页面已经关掉时忽略
                }
                if (!isAdded()) {
                    return;
                }
                new MaterialAlertDialogBuilder(requireContext(), R.style.主题_对话框)
                        .setTitle(最终结果.有错误 ? "校准未完成" : "校准完成")
                        .setMessage(最终结果.说明())
                        .setPositiveButton("知道了", null)
                        .show();
                刷新数据摘要();
                // 让「实时」「权限」两页立刻按新数据重画
                轻事件总线.发布(轻事件总线.采集完成,
                        new long[]{System.currentTimeMillis(), 最终结果.耗时毫秒});
                轻事件总线.发布(轻事件总线.应用清单已更新, 最终结果.应用数);
            });
        });
    }

    private void 绑定开关() {
        监控开关.setOnCheckedChangeListener((按钮, 选中) -> {
            if (同步中) {
                return;
            }
            if (选中) {
                // 不再因为没有缓存到授权就拦下来：服务会自己等通道就绪，用户刚授权也能开
                监控服务.启动(requireContext());
                偏好.设监控中(true);
                通道网关.后台探测();
                界面工具.提示(requireContext(), "已开始实时监控，稍等几秒就有记录");
            } else {
                监控服务.停止(requireContext());
                界面工具.提示(requireContext(), "已停止实时监控");
            }
            刷新数据摘要();
        });

        悬浮窗开关.setOnCheckedChangeListener((按钮, 选中) -> {
            if (同步中) {
                return;
            }
            if (选中 && !Settings.canDrawOverlays(requireContext())) {
                偏好.设悬浮窗开关(false);
                同步中 = true;
                按钮.setChecked(false);
                同步中 = false;
                界面工具.提示(requireContext(), "请先允许「显示在其他应用上层」，允许后回来再打开这个开关");
                悬浮窗授权.launch(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + requireContext().getPackageName())));
                return;
            }
            偏好.设悬浮窗开关(选中);
            轻事件总线.发布(轻事件总线.设置变化, 选中);
            if (选中) {
                // 浮窗要靠监控服务常驻才有内容，没开监控时顺手开上
                boolean 刚启动 = !监控服务.是否运行中();
                if (刚启动) {
                    监控服务.启动(requireContext());
                    偏好.设监控中(true);
                }
                监控服务.刷新悬浮窗(requireContext());
                界面工具.提示(requireContext(), 刚启动
                        ? "悬浮窗已开启，监控同时开始，几秒后浮窗就会出现"
                        : "悬浮窗已开启，稍后出现在屏幕上方");
                主线程.postDelayed(this::校验悬浮窗, 1500);
            } else {
                监控服务.刷新悬浮窗(requireContext());
                界面工具.提示(requireContext(), "悬浮窗已关闭");
            }
        });

        通知开关.setOnCheckedChangeListener((按钮, 选中) -> {
            if (同步中) {
                return;
            }
            偏好.设通知开关(选中);
            // 不重启服务，只让正在跑的服务换个通知文案，少一次卡顿
            轻事件总线.发布(轻事件总线.设置变化, 选中);
            if (选中 && !系统适配.通知已开启(requireContext())) {
                界面工具.提示(requireContext(), "系统把本应用的通知关掉了，常驻通知不会出现；到系统设置里允许一次通知");
            }
        });

        噪音开关.setOnCheckedChangeListener((按钮, 选中) -> {
            if (同步中) {
                return;
            }
            偏好.设显示噪音(选中);
        });

        开机开关.setOnCheckedChangeListener((按钮, 选中) -> {
            if (同步中) {
                return;
            }
            偏好.设开机自启(选中);
        });
    }

    private void 初始化优先组() {
        String[] 选项 = {"自动", "Root", "Shizuku"};
        String 当前 = 偏好.通道优先();
        int 当前索引 = 0;
        for (int 序号 = 0; 序号 < 选项.length; 序号++) {
            if (选项[序号].equals(当前)) {
                当前索引 = 序号;
            }
        }
        优先组.设置项(选项);
        优先组.设置回调(索引 -> {
            String 项 = 选项[索引];
            偏好.设通道优先(项);
            通道网关.根通道().清除缓存();
            通道网关.后台探测();
            刷新通道状态();
        });
        优先组.设选中(当前索引, false);
    }

    private void 初始化间隔组() {
        int[] 选项 = {1, 2, 3, 5, 10};
        int 当前 = 偏好.刷新间隔();
        int 当前索引 = 0;
        for (int 序号 = 0; 序号 < 选项.length; 序号++) {
            if (选项[序号] == 当前) {
                当前索引 = 序号;
            }
        }
        String[] 文字 = new String[选项.length];
        for (int 序号 = 0; 序号 < 选项.length; 序号++) {
            文字[序号] = 选项[序号] + " 秒";
        }
        间隔组.设置项(文字);
        间隔组.设置回调(索引 -> {
            int 项 = 选项[索引];
            偏好.设刷新间隔(项);
            // 通知正在运行的服务立刻按新间隔重排，不需要重启服务
            轻事件总线.发布(轻事件总线.设置变化, 项);
            轻事件总线.发布(轻事件总线.请求刷新, 项);
            if (监控服务.是否运行中()) {
                监控服务.立即刷新(requireContext());
            }
            界面工具.提示(requireContext(), "刷新间隔已改为 " + 项 + " 秒");
        });
        间隔组.设选中(当前索引, false);
    }

    private void 初始化保留组() {
        int[] 选项 = {1, 3, 7, 15, 30};
        int 当前 = 偏好.保留天数();
        int 当前索引 = 0;
        for (int 序号 = 0; 序号 < 选项.length; 序号++) {
            if (选项[序号] == 当前) {
                当前索引 = 序号;
            }
        }
        String[] 文字 = new String[选项.length];
        for (int 序号 = 0; 序号 < 选项.length; 序号++) {
            文字[序号] = 选项[序号] + " 天";
        }
        保留组.设置项(文字);
        保留组.设置回调(索引 -> {
            int 项 = 选项[索引];
            偏好.设保留天数(项);
            long 最早 = System.currentTimeMillis() - (long) 项 * 86_400_000L;
            事件数据器.清理(最早);
            管控日志数据器.清理(最早);
            刷新数据摘要();
            界面工具.提示(requireContext(), "保留期已设为 " + 项 + " 天，过期记录已清理");
        });
        保留组.设选中(当前索引, false);
    }

    private void 初始化更新(View 视图) {
        更新说明文本 = 视图.findViewById(R.id.set_update_hint);
        更新状态文本 = 视图.findViewById(R.id.set_update_state);
        更新进度 = 视图.findViewById(R.id.set_update_progress);
        更新按钮 = 视图.findViewById(R.id.set_update_action);
        TextView 版本元 = 视图.findViewById(R.id.set_update_meta);
        if (版本元 != null) {
            版本元.setText("当前 " + 更新提示.当前版本名(requireContext())
                    + " · 安装包来自 GitHub Release");
        }
        if (更新说明文本 != null) {
            更新说明文本.setText("点一下取最新发布，有新版在这里下好再装");
        }
        View 卡片 = 视图.findViewById(R.id.set_update_card);
        if (卡片 != null) {
            卡片.setOnClickListener(对象 -> 执行检查更新());
        }
        if (更新按钮 != null) {
            更新按钮.setOnClickListener(对象 -> 执行检查更新());
        }
        TextView 页脚 = 视图.findViewById(R.id.set_footer);
        if (页脚 != null) {
            页脚.setText("权限鉴视 " + 更新提示.当前版本名(requireContext()) + " · 数据只留在本机");
        }
    }

    /** 进度条只在下的时候出现；文案里的百分比抠出来喂给它。 */
    private void 同步进度(String 文案) {
        if (更新进度 == null) {
            return;
        }
        if (文案 == null || !文案.contains("下载")) {
            更新进度.setVisibility(View.GONE);
            return;
        }
        int 百分 = -1;
        try {
            java.util.regex.Matcher 匹配 = java.util.regex.Pattern
                    .compile("(\\d+)\\s*%").matcher(文案);
            if (匹配.find()) {
                百分 = Integer.parseInt(匹配.group(1));
            }
        } catch (Throwable 忽略) {
            百分 = -1;
        }
        更新进度.setVisibility(View.VISIBLE);
        if (百分 >= 0) {
            更新进度.setIndeterminate(false);
            更新进度.setProgress(Math.min(100, 百分));
        } else {
            更新进度.setIndeterminate(true);
        }
    }

    private void 执行检查更新() {
        if (!isAdded()) {
            return;
        }
        if (更新提示.正在下载()) {
            // 进度框可能因为切页面被关掉了，这里重新摆回来
            if (!更新提示.恢复下载界面(requireActivity())) {
                界面工具.提示(requireContext(), "新版本正在下载，稍等一下");
            }
            return;
        }
        // 已经下好、只差最后一步：这一行就当成「点这里安装」
        if (!偏好.待安装包().isEmpty()) {
            更新提示.核对安装结果(requireContext());
            if (!偏好.待安装包().isEmpty()) {
                更新提示.继续安装(requireActivity());
                return;
            }
        }
        if (更新提示.正在检查()) {
            界面工具.提示(requireContext(), "正在检查，稍等一下");
            return;
        }
        写更新状态("正在检查…", false);
        更新提示.检查(requireActivity(), false, this::写更新状态);
    }

    /** 设置页只负责把状态写回那行副标题，别的都交给 更新提示。 */
    private void 写更新状态(String 文案, boolean 有新版) {
        if (!isAdded() || 更新说明文本 == null) {
            return;
        }
        更新说明文本.setText(文案);
        if (更新状态文本 != null) {
            更新状态文本.setText(有新版 ? "有新版本" : "去检查");
            更新状态文本.setTextColor(androidx.core.content.ContextCompat.getColor(
                    requireContext(), 有新版 ? R.color.强调色 : R.color.文本弱));
        }
        if (更新按钮 != null) {
            更新按钮.setText(有新版 ? "下载并安装" : "检查更新");
        }
        同步进度(文案);
    }

    /** 从「安装未知应用」页回来时，把已经下好的包接着装上。 */
    private void 续装已下载的包() {
        if (!isAdded()) {
            return;
        }
        // 下载正在跑：把那行改成进度，顺手把进度框摆回来
        if (更新提示.正在下载()) {
            String 文案 = 更新提示.下载进度文案();
            写更新状态(文案, true);
            if (更新状态文本 != null) {
                更新状态文本.setText("下载中");
            }
            if (更新按钮 != null) {
                更新按钮.setText("查看下载进度");
            }
            同步进度(文案);
            更新提示.恢复下载界面(requireActivity());
            // 边下边长：每 800ms 把百分比刷到那一行上
            主线程.removeCallbacks(进度轮询);
            主线程.postDelayed(进度轮询, 800);
            return;
        }
        主线程.removeCallbacks(进度轮询);
        更新提示.核对安装结果(requireContext());
        if (偏好.待安装包().isEmpty()) {
            // 没有待装包就回到「去检查」的初始文案，别一直停在旧状态
            if (更新说明文本 != null && !更新提示.正在检查()) {
                更新说明文本.setText("点一下取最新发布，有新版在这里下好再装");
                if (更新状态文本 != null) {
                    更新状态文本.setText("去检查");
                    更新状态文本.setTextColor(androidx.core.content.ContextCompat.getColor(
                            requireContext(), R.color.文本弱));
                }
                if (更新按钮 != null) {
                    更新按钮.setText("检查更新");
                }
                同步进度("");
            }
            return;
        }
        if (更新提示.已发起安装() || !com.jianji.permissionlens.更新.更新安装器.可安装(requireContext())) {
            // 授权还没开：这一行变成「点这里安装」，点下去会引导去开开关
            写更新状态("新版本已下载，点这里安装", true);
            if (更新状态文本 != null) {
                更新状态文本.setText("去安装");
            }
            if (更新按钮 != null) {
                更新按钮.setText("立即安装");
            }
            return;
        }
        写更新状态("新版本已下载，正在打开安装器…", true);
        if (更新状态文本 != null) {
            更新状态文本.setText("安装中");
        }
        更新提示.继续安装(requireActivity());
    }

    private void 初始化关于(View 视图) {
        TextView 关于 = 视图.findViewById(R.id.set_about);
        if (关于 != null) {
            关于.setText("权限鉴视 " + 版本名());
        }
        View 卡片 = 视图.findViewById(R.id.set_about_card);
        if (卡片 != null) {
            卡片.setOnClickListener(视图对象 -> {
                try {
                    startActivity(new Intent(requireContext(), 关于页.class));
                } catch (Throwable 异常) {
                    界面工具.提示(requireContext(), "打不开说明页，请稍后再试");
                }
            });
        }
    }

    /** 直接从安装包读版本号，避免界面里写死的版本和实际安装的对不上。 */
    private String 版本名() {
        try {
            return requireContext().getPackageManager()
                    .getPackageInfo(requireContext().getPackageName(), 0).versionName;
        } catch (Throwable 异常) {
            return "";
        }
    }

    /** 说明和版本历史都搬到了独立的 HTML 页面，这里不再重复排版。 */
    private void 初始化版本历史(View 视图) {
        // 保留空实现，兼容旧布局里的占位控件
    }

    /** 打开开关后检查一下浮窗到底有没有出来，没出来就说清楚原因。 */
    private void 校验悬浮窗() {
        if (!isAdded()) {
            return;
        }
        if (!偏好.悬浮窗开关()) {
            return;
        }
        if (!Settings.canDrawOverlays(requireContext())) {
            偏好.设悬浮窗开关(false);
            同步开关();
            界面工具.提示(requireContext(), "系统没有允许「显示在其他应用上层」，悬浮窗无法显示");
            return;
        }
        if (!监控服务.是否运行中()) {
            界面工具.提示(requireContext(), "后台服务被系统清掉了，悬浮窗显示不了：到「手机适配」里打开自启动和后台运行");
        }
    }

    private void 同步开关() {
        // 直接从通知或外部入口跳进设置页时，视图还没创建好，这里要能安全跳过
        if (监控开关 == null || 悬浮窗开关 == null || 通知开关 == null
                || 噪音开关 == null || 开机开关 == null) {
            return;
        }
        同步中 = true;
        监控开关.setChecked(监控服务.是否运行中() || 偏好.监控中());
        悬浮窗开关.setChecked(偏好.悬浮窗开关());
        通知开关.setChecked(偏好.通知开关());
        噪音开关.setChecked(偏好.显示噪音());
        开机开关.setChecked(偏好.开机自启());
        同步中 = false;
    }

    private void 刷新通道状态() {
        if (!isAdded() || 后台 == null || 后台.isShutdown()) {
            return;
        }
        上次通道刷新 = System.currentTimeMillis();
        通道文本.setText("正在检测 Root / Shizuku…");
        后台.execute(() -> {
            String 状态;
            boolean 根可用 = false;
            boolean 舒米库可用 = false;
            try {
                通道网关.刷新();
                状态 = 通道网关.状态文本();
                // 明细已经在下面四行自检里，这里只留一句话总述
                int 换行 = 状态.indexOf('\n');
                if (换行 > 0) {
                    状态 = 状态.substring(0, 换行);
                }
                if (!通道网关.可用()) {
                    状态 += "\n提示：需在 Root 管理器里把「权限鉴视」加入超级用户；"
                            + "HyperOS / MIUI 还要允许“获取应用列表”。";
                }
                根可用 = 通道网关.根通道().是否可用();
                舒米库可用 = 通道网关.舒米库通道().是否可用();
            } catch (Throwable 异常) {
                状态 = "检测失败：" + 异常.getMessage();
            }
            final String 结果 = 状态;
            final boolean 根结果 = 根可用;
            final boolean 舒结果 = 舒米库可用;
            final boolean 用量结果 = 用量已授权();
            final boolean 通知结果 = isAdded() && 系统适配.通知已开启(requireContext());
            if (!isAdded()) {
                return;
            }
            主线程.post(() -> {
                if (通道文本 != null) {
                    通道文本.setText(结果);
                }
                // 标题右侧的状态胶囊：四项里通了几项，一眼就知道还差什么
                View 徽标 = getView() == null ? null : getView().findViewById(R.id.set_channel_badge);
                if (徽标 instanceof TextView) {
                    int 通 = (根结果 ? 1 : 0) + (舒结果 ? 1 : 0) + (用量结果 ? 1 : 0) + (通知结果 ? 1 : 0);
                    TextView 胶囊 = (TextView) 徽标;
                    胶囊.setText(通 >= 4 ? "全部就绪" : ("已通 " + 通 + "/4"));
                    android.content.Context 上下文 = getContext();
                    if (上下文 != null) {
                        胶囊.setTextColor(androidx.core.content.ContextCompat.getColor(上下文,
                                通 > 0 ? R.color.品牌色深 : R.color.文本次级));
                    }
                }
                更新自检(R.id.check_dot_root, R.id.check_state_root, 根结果,
                        "已授权", "未授权");
                TextView 根说明 = getView() == null ? null : getView().findViewById(R.id.check_root_note);
                if (根说明 != null) {
                    根说明.setText(根结果
                            ? "Root 会话常驻复用：授权一次，之后不再每轮弹窗"
                            : "在 Root 管理器里选「始终允许」，本应用就不会再反复弹窗");
                }
                更新自检(R.id.check_dot_shizuku, R.id.check_state_shizuku, 舒结果,
                        "已连接", "未连接");
                更新自检(R.id.check_dot_usage, R.id.check_state_usage, 用量结果,
                        "已允许", "未允许，点这一行去开");
                更新自检(R.id.check_dot_notice, R.id.check_state_notice, 通知结果,
                        "已开启", "未开启，点这一行去开");
                同步开关();
            });
        });
    }

    /** 自检行：绿点亮=通了，灰点=还没通。 */
    private void 更新自检(int 圆点编号, int 文字编号, boolean 通了, String 通文案, String 未通文案) {
        if (getView() == null) {
            return;
        }
        View 圆点 = getView().findViewById(圆点编号);
        if (圆点 != null) {
            圆点.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                    requireContext().getColor(通了 ? R.color.状态_允许 : R.color.卡片描边)));
        }
        TextView 文字 = getView().findViewById(文字编号);
        if (文字 != null) {
            文字.setText(通了 ? 通文案 : 未通文案);
            文字.setTextColor(requireContext().getColor(通了 ? R.color.状态_允许 : R.color.文本弱));
        }
    }

    /** 用量访问（PACKAGE_USAGE_STATS）是否已允许。 */
    private boolean 用量已授权() {
        try {
            android.app.AppOpsManager 管理 = (android.app.AppOpsManager)
                    requireContext().getSystemService(android.content.Context.APP_OPS_SERVICE);
            int 模式 = 管理.checkOpNoThrow(android.app.AppOpsManager.OPSTR_GET_USAGE_STATS,
                    android.os.Process.myUid(), requireContext().getPackageName());
            return 模式 == android.app.AppOpsManager.MODE_ALLOWED;
        } catch (Throwable 忽略) {
            return false;
        }
    }

    private void 刷新数据摘要() {        if (!isAdded()) {
            return;
        }
        后台.execute(() -> {
            String 摘要;
            String 管控提示;
            try {
                int 管控次数 = 管控日志数据器.计数();
                int 失败次数 = 管控日志数据器.失败计数();
                摘要 = "应用 " + 应用数据器.计数() + " 个 · 已授予权限 " + 应用数据器.已授予总数()
                        + " 项 · 使用记录 " + 事件数据器.计数() + " 条 · 管控 " + 管控次数 + " 次";
                if (管控次数 == 0) {
                    管控提示 = "每次改权限都留一条：谁、哪项、成没成";
                } else if (失败次数 == 0) {
                    管控提示 = "已记 " + 管控次数 + " 次，全都写进去了 · 点开看每一次";
                } else {
                    管控提示 = "已记 " + 管控次数 + " 次，其中 " + 失败次数 + " 次没成 · 点开看原因";
                }
            } catch (Throwable 异常) {
                摘要 = "数据统计失败：" + 异常.getMessage();
                管控提示 = "每次改权限都留一条：谁、哪项、成没成";
            }
            final String 结果 = 摘要;
            final String 提示 = 管控提示;
            if (!isAdded()) {
                return;
            }
            主线程.post(() -> {
                if (数据文本 != null) {
                    数据文本.setText(结果);
                }
                TextView 管控行 = getView() == null ? null : getView().findViewById(R.id.set_log_hint);
                if (管控行 != null) {
                    管控行.setText(提示);
                }
                刷新导出提示();
            });
        });
    }

    /** 导出入口下面那行小字：导出过一次就说明上次是什么时候、多少条。 */
    private void 刷新导出提示() {
        if (!isAdded()) {
            return;
        }
        TextView 提示 = getView() == null ? null : getView().findViewById(R.id.set_export_hint);
        if (提示 == null) {
            return;
        }
        if (!表格导出.有上次报告(requireContext())) {
            提示.setText("生成 HTML 报告，也能回看上次那份");
            return;
        }
        long 时刻 = 偏好.上次导出时刻();
        提示.setText("上次导出 " + (时刻 > 0 ? com.jianji.permissionlens.工具.时间格式.显示日期(时刻) : "")
                + " · " + 偏好.上次导出条数() + " 条");
    }

    private void 重新扫描() {
        if (!isAdded()) {
            return;
        }
        界面工具.提示(requireContext(), "正在扫描应用，请稍候…");
        后台.execute(() -> {
            List<应用信息> 列表;
            try {
                列表 = 应用扫描器.扫描(requireContext());
                应用数据器.批量保存(列表);
            } catch (Throwable 异常) {
                if (!isAdded()) {
                    return;
                }
                主线程.post(() -> 界面工具.提示(requireContext(), "扫描失败：" + 异常.getMessage()));
                return;
            }
            if (!isAdded()) {
                return;
            }
            主线程.post(() -> {
                界面工具.提示(requireContext(), "扫描完成，共 " + 列表.size() + " 个应用");
                轻事件总线.发布(轻事件总线.应用清单已更新, 列表.size());
                刷新数据摘要();
            });
        });
    }

    /** 只导 CSV：HTML 报告（含回看上次、清本次）都在导出页里做。 */
    private void 导出记录() {
        if (!isAdded()) {
            return;
        }
        界面工具.提示(requireContext(), "正在导出 CSV…");
        后台.execute(() -> {
            String 路径 = null;
            String 错误 = null;
            try {
                List<权限事件> 列表 = 事件数据器.查询最新(20000);
                if (列表.isEmpty()) {
                    错误 = "暂无记录可导出";
                } else {
                    路径 = 表格导出.导出CSV(requireContext(), 列表);
                }
            } catch (Throwable 异常) {
                错误 = 异常.getMessage();
            }
            final String 导出路径 = 路径;
            final String 错误文案 = 错误;
            if (!isAdded()) {
                return;
            }
            主线程.post(() -> {
                if (导出路径 != null) {
                    new MaterialAlertDialogBuilder(requireContext(), R.style.主题_对话框)
                            .setTitle("导出完成")
                            .setMessage("文件已保存到：\n" + 导出路径)
                            .setPositiveButton("知道了", null)
                            .show();
                } else {
                    界面工具.提示(requireContext(), "导出失败：" + 错误文案);
                }
            });
        });
    }

    private void 确认清空() {
        new MaterialAlertDialogBuilder(requireContext(), R.style.主题_对话框)
                .setTitle("清空全部记录？")
                .setMessage("将删除所有权限使用记录与管控日志，应用与权限清单保留。此操作无法撤销。")
                .setNegativeButton("取消", null)
                .setPositiveButton("清空", (对话框, 位置) -> {
                    事件数据器.清空();
                    // 1.4 修：文案一直写着「与管控日志」，代码之前只删了使用记录
                    管控日志数据器.清空();
                    刷新数据摘要();
                    界面工具.提示(requireContext(), "已清空全部记录");
                })
                .show();
    }

    private void 重启监控() {
        // 先记住“本来就该在跑”，否则停止时会把偏好写成 false，重启逻辑就再也不启动了
        final boolean 应运行 = 偏好.监控中() || 监控服务.是否运行中();
        if (!应运行) {
            return;
        }
        监控服务.停止(requireContext());
        // 等旧实例真的走完 onDestroy 再开，避免刚停就启动导致两个循环叠在一起
        主线程.postDelayed(() -> {
            if (isAdded() && 应运行) {
                监控服务.启动(requireContext());
            }
        }, 1500);
    }

    @Override
    public void 收到(String 主题, Object 数据) {
        if (轻事件总线.通道状态变化.equals(主题)) {
            主线程.post(() -> {
                if (!isAdded()) {
                    return;
                }
                同步开关();
                if (通道文本 != null && 通道网关.可用()) {
                    // 已经连上时立刻更新文案，不必再等一次探测；明细交给下面四行自检
                    String 摘要 = 通道网关.状态文本();
                    int 换行 = 摘要.indexOf('\n');
                    if (换行 > 0) {
                        摘要 = 摘要.substring(0, 换行);
                    }
                    通道文本.setText(摘要);
                }
            });
            return;
        }
        if (轻事件总线.监控状态变化.equals(主题)) {
            主线程.post(() -> {
                if (isAdded()) {
                    同步开关();
                }
            });
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        // 被切走的页面不做后台刷新，等真正显示出来再算（页面显示会再调一次）
        if (getView() == null || getView().getVisibility() != android.view.View.VISIBLE) {
            return;
        }
        同步开关();
        刷新数据摘要();
        // 从「安装未知应用」的系统页回来：授权一到位就把下好的包接着装
        主线程.postDelayed(this::续装已下载的包, 400);
        if (System.currentTimeMillis() - 上次通道刷新 > 5000) {
            刷新通道状态();
        }
    }

    @Override
    public void 页面显示() {
        if (getView() == null) {
            return;
        }
        同步开关();
        刷新数据摘要();
        if (System.currentTimeMillis() - 上次通道刷新 > 5000) {
            刷新通道状态();
        }
    }

    @Override
    public void onDestroyView() {
        轻事件总线.取消(this);
        主线程.removeCallbacksAndMessages(null);
        if (后台 != null) {
            后台.shutdownNow();
            后台 = null;
        }
        super.onDestroyView();
    }
}





