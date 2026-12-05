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
    private ChipGroup 优先组;
    private ChipGroup 间隔组;
    private ChipGroup 保留组;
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
        监控开关 = 视图.findViewById(R.id.set_monitor);
        悬浮窗开关 = 视图.findViewById(R.id.set_overlay);
        通知开关 = 视图.findViewById(R.id.set_notice);
        噪音开关 = 视图.findViewById(R.id.set_noise);
        开机开关 = 视图.findViewById(R.id.set_boot);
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

        MaterialButton 校准 = 视图.findViewById(R.id.set_calibrate);
        if (校准 != null) {
            校准.setOnClickListener(按钮 -> 执行校准(校准));
        }

        MaterialButton 导出CSV = 视图.findViewById(R.id.set_export_csv);
        导出CSV.setOnClickListener(按钮 -> 导出记录(true));

        MaterialButton 导出JSON = 视图.findViewById(R.id.set_export_json);
        导出JSON.setOnClickListener(按钮 -> 导出记录(false));

        MaterialButton 清空 = 视图.findViewById(R.id.set_clear);
        清空.setOnClickListener(按钮 -> 确认清空());

        绑定厂商适配(视图);
    }

    private void 绑定厂商适配(View 视图) {
        TextView 状态 = 视图.findViewById(R.id.set_vendor_status);
        TextView 说明 = 视图.findViewById(R.id.set_vendor_hint);
        if (说明 != null) {
            说明.setText(系统适配.适配说明());
        }
        if (状态 != null) {
            刷新厂商状态(状态);
        }
        MaterialButton 自启动 = 视图.findViewById(R.id.set_autostart);
        自启动.setOnClickListener(按钮 -> {
            int 结果 = 系统适配.打开自启动(requireContext());
            if (结果 == 系统适配.打开_应用详情) {
                界面工具.提示(requireContext(), 系统适配.应用详情提示("自启动"));
            } else if (结果 == 系统适配.打开_失败) {
                界面工具.提示(requireContext(), "这台手机没有可打开的自启动页，请到系统设置里手动允许后台运行");
            }
        });
        MaterialButton 电池 = 视图.findViewById(R.id.set_battery);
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
                        刷新厂商状态(状态);
                    }
                }, 1800);
            }
        });
        MaterialButton 应用列表 = 视图.findViewById(R.id.set_applist);
        应用列表.setOnClickListener(按钮 -> {
            int 结果 = 系统适配.打开应用列表权限(requireContext());
            if (结果 == 系统适配.打开_应用详情) {
                界面工具.提示(requireContext(), "已打开应用信息页；小米 / Redmi 请在「权限」里允许「获取应用列表」");
            } else if (结果 == 系统适配.打开_失败) {
                界面工具.提示(requireContext(), "没能打开设置，请手动到应用管理里允许「获取应用列表」");
            }
        });
        MaterialButton 悬浮窗 = 视图.findViewById(R.id.set_overlay_perm);
        悬浮窗.setOnClickListener(按钮 -> {
            int 结果 = 系统适配.打开悬浮窗设置(requireContext());
            if (结果 == 系统适配.打开_失败) {
                界面工具.提示(requireContext(), "没能打开悬浮窗设置，请到系统设置里允许「显示在其他应用上层」");
            }
        });
    }

    private void 刷新厂商状态(TextView 状态) {
        boolean 已豁免 = 系统适配.已忽略电池优化(requireContext());
        状态.setText("当前手机：" + 系统适配.厂商名() + "\n"
                + (已豁免 ? "电池优化：已经允许本应用后台运行 ✓"
                : "电池优化：系统仍可能清掉后台，建议点「关闭电池优化」允许一次"));
    }

    /** 一键校准：全部重新读一遍，然后用一句话告诉用户“原来多少条、现在多少条”。 */
    private void 执行校准(MaterialButton 按钮) {
        if (!isAdded() || 校准中) {
            return;
        }
        校准中 = true;
        按钮.setEnabled(false);
        MaterialAlertDialogBuilder 对话框 = new MaterialAlertDialogBuilder(requireContext())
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
                new MaterialAlertDialogBuilder(requireContext())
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
        for (String 项 : 选项) {
            Chip 芯片 = new Chip(requireContext());
            芯片.setText(项);
            芯片.setCheckable(true);
            芯片.setChecked(项.equals(当前));
            芯片.setOnClickListener(视图 -> {
                if (!芯片.isChecked()) {
                    芯片.setChecked(true);
                }
                偏好.设通道优先(项);
                通道网关.根通道().清除缓存();
                通道网关.后台探测();
                刷新通道状态();
            });
            优先组.addView(芯片);
        }
    }

    private void 初始化间隔组() {
        int[] 选项 = {1, 2, 3, 5, 10};
        int 当前 = 偏好.刷新间隔();
        for (int 项 : 选项) {
            Chip 芯片 = new Chip(requireContext());
            芯片.setText(项 + " 秒");
            芯片.setCheckable(true);
            芯片.setChecked(项 == 当前);
            芯片.setOnClickListener(视图 -> {
                if (!芯片.isChecked()) {
                    芯片.setChecked(true);
                }
                偏好.设刷新间隔(项);
                // 通知正在运行的服务立刻按新间隔重排，不需要重启服务
                轻事件总线.发布(轻事件总线.设置变化, 项);
                轻事件总线.发布(轻事件总线.请求刷新, 项);
                if (监控服务.是否运行中()) {
                    监控服务.立即刷新(requireContext());
                }
                界面工具.提示(requireContext(), "刷新间隔已改为 " + 项 + " 秒");
            });
            间隔组.addView(芯片);
        }
    }

    private void 初始化保留组() {
        int[] 选项 = {1, 3, 7, 15, 30};
        int 当前 = 偏好.保留天数();
        for (int 项 : 选项) {
            Chip 芯片 = new Chip(requireContext());
            芯片.setText(项 + " 天");
            芯片.setCheckable(true);
            芯片.setChecked(项 == 当前);
            芯片.setOnClickListener(视图 -> {
                if (!芯片.isChecked()) {
                    芯片.setChecked(true);
                }
                偏好.设保留天数(项);
                事件数据器.清理(System.currentTimeMillis() - (long) 项 * 86_400_000L);
                刷新数据摘要();
                界面工具.提示(requireContext(), "保留期已设为 " + 项 + " 天，过期记录已清理");
            });
            保留组.addView(芯片);
        }
    }

    private void 初始化关于(View 视图) {
        TextView 关于 = 视图.findViewById(R.id.set_about);
        关于.setText("权限鉴视 1.0.3\n\n"
                + "它是干什么的？\n"
                + "手机上每个应用都会用到相机、麦克风、位置、通讯录这些权限。"
                + "这个工具帮你把这些使用情况看清楚：哪个应用、在什么时候、在前台还是后台、用了哪个权限、"
                + "是允许了还是被拒绝了。看到不放心的，可以直接在这里改掉。\n\n"
                + "怎么用？\n"
                + "1. 先在「设置」里给一次权限（Root 或 Shizuku 任选一个），这样才读得到系统记录；\n"
                + "2. 打开「开始实时监控」，之后就会自动记录；\n"
                + "3. 回到「应用」看每个应用用了什么，点进去能一条条改；\n"
                + "4. 「实时」按时间倒序排列，最新的在最上面。\n\n"
                + "关于隐私\n"
                + "所有记录只存在你自己的手机里，这个应用不联网，也不会上传任何东西。"
                + "导出的表格保存在手机的「下载 / 权限鉴视」文件夹。卸载应用，记录会一起删掉。\n\n"
                + "看不到全部应用？\n"
                + "在小米 / Redmi 上，需要到应用管理里允许「获取应用列表」；"
                + "其他手机如果只显示很少应用，通常是还没授权 Root 或 Shizuku。\n\n"
                + "监控自己停了？\n"
                + "多是系统为了省电清掉了后台。到「手机适配」里把自启动和后台运行打开，再关闭电池优化就好。");
    }

    /** 版本历史：最新一版在最上面，全部用大白话，不出现技术名词。 */
    private void 初始化版本历史(View 视图) {
        TextView 历史 = 视图.findViewById(R.id.set_version_history);
        if (历史 == null) {
            return;
        }
        历史.setText("版本 1.0.3（当前版本）\n\n"
                + "这一版只做一件事：让你看到的每个数字都对得上，点哪里都有反应。\n\n"
                + "1.「实时」和「权限」不再一个快一个慢。\n"
                + "   以前设了 1 秒刷新，「权限」页可能慢好几秒，看着像两份数据。"
                + "现在两页用的是同一次读到的数据，标题下面写着同一个更新时间，可以直接对着看。\n\n"
                + "2.「实时」页多了「后台运行」。\n"
                + "   顶部卡片会告诉你，现在还有几个第三方应用、几个系统应用在后台活着，点开能看是哪些。"
                + "它只说明这些应用还在运行，不代表它们用了权限。\n\n"
                + "3. 数据可以自己校准了。\n"
                + "   设置 → 数据 → 「一键校准数据」：把系统里的记录全部重新读一遍，"
                + "再修掉对不上的旧记录，最后告诉你原来多少条、现在多少条。\n\n"
                + "4.「手机适配」里的按钮真的能打开了。\n"
                + "   自启动、关闭电池优化、应用列表、悬浮窗，以前点了没反应甚至闪退，"
                + "现在会直接跳到手机里对应的开关；手机确实没有这一项时，也会明确告诉你去哪里手动开。\n\n"
                + "5. 悬浮窗更顺手了。\n"
                + "   出现、收起、换内容都有平滑过渡，不再硬蹦；展开 5 秒自动收成小球，点一下再展开。\n\n"
                + "6. Root 和 Shizuku 都更稳。\n"
                + "   一轮只读一次系统，哪条通道通就用哪条，读失败会自动换另一条再试，"
                + "不会因为一次失败就说“没授权”。");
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
            try {
                通道网关.刷新();
                状态 = 通道网关.状态文本() + "\n"
                        + "Root：" + 通道网关.根通道().状态说明() + "\n"
                        + "Shizuku：" + 通道网关.舒米库通道().状态说明();
                if (!通道网关.可用()) {
                    状态 += "\n\n提示：Root 需在本机 Root 管理器（KernelSU / Magisk）里把「权限鉴视」加入超级用户；"
                            + "HyperOS / MIUI 还需在“应用管理 → 权限”里允许“获取应用列表”，否则只能读到部分应用。";
                }
            } catch (Throwable 异常) {
                状态 = "检测失败：" + 异常.getMessage();
            }
            final String 结果 = 状态;
            if (!isAdded()) {
                return;
            }
            主线程.post(() -> {
                if (通道文本 != null) {
                    通道文本.setText(结果);
                }
                同步开关();
            });
        });
    }

    private void 刷新数据摘要() {
        if (!isAdded()) {
            return;
        }
        后台.execute(() -> {
            String 摘要;
            try {
                摘要 = "应用 " + 应用数据器.计数() + " 个 · 已授予权限 " + 应用数据器.已授予总数()
                        + " 项 · 使用记录 " + 事件数据器.计数() + " 条 · 管控 " + 管控日志数据器.计数() + " 次";
            } catch (Throwable 异常) {
                摘要 = "数据统计失败：" + 异常.getMessage();
            }
            final String 结果 = 摘要;
            if (!isAdded()) {
                return;
            }
            主线程.post(() -> {
                if (数据文本 != null) {
                    数据文本.setText(结果);
                }
            });
        });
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

    private void 导出记录(boolean 导出CSV) {
        if (!isAdded()) {
            return;
        }
        界面工具.提示(requireContext(), "正在导出…");
        后台.execute(() -> {
            String 路径 = null;
            String 错误 = null;
            try {
                List<权限事件> 列表 = 事件数据器.查询最新(20000);
                if (列表.isEmpty()) {
                    错误 = "暂无记录可导出";
                } else {
                    路径 = 导出CSV ? 表格导出.导出CSV(requireContext(), 列表)
                            : 表格导出.导出JSON(requireContext(), 列表);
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
                    new MaterialAlertDialogBuilder(requireContext())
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
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("清空全部记录？")
                .setMessage("将删除所有权限使用记录与管控日志，应用与权限清单保留。此操作无法撤销。")
                .setNegativeButton("取消", null)
                .setPositiveButton("清空", (对话框, 位置) -> {
                    事件数据器.清空();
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
                    // 已经连上时立刻更新文案，不必再等一次探测
                    通道文本.setText(通道网关.状态文本() + "\n"
                            + "Root：" + 通道网关.根通道().状态说明() + "\n"
                            + "Shizuku：" + 通道网关.舒米库通道().状态说明());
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
        同步开关();
        刷新数据摘要();
        if (System.currentTimeMillis() - 上次通道刷新 > 5000) {
            刷新通道状态();
        }
    }

    @Override
    public void 页面显示() {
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
