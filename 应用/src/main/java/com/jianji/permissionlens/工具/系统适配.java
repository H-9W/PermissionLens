package com.jianji.permissionlens.工具;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.PowerManager;
import android.provider.Settings;

/**
 * 国内厂商适配：小米 / Redmi、OPPO / 一加 / realme、vivo / iQOO 对后台、自启动、
 * 悬浮窗、应用列表的限制各不相同，这里统一给出可点击的入口。
 *
 * 1.0.3 起所有入口都先确认目标页面真的存在再打开，并准备多套备选（同厂商不同系统版本、
 * 系统标准页、应用信息页），任何一步失败都不会闪退，也会如实告诉用户“打开的是哪一页”。
 */
public class 系统适配 {

    public static final int 厂商_其他 = 0;
    public static final int 厂商_小米 = 1;
    public static final int 厂商_OPPO = 2;
    public static final int 厂商_vivo = 3;
    public static final int 厂商_华为 = 4;

    /** 打开结果：0 没打开；1 打开了厂商自己的开关页；2 只能退到系统「应用信息」页。 */
    public static final int 打开_失败 = 0;
    public static final int 打开_厂商页 = 1;
    public static final int 打开_应用详情 = 2;

    private 系统适配() {
    }

    public static int 厂商() {
        String 标识 = ((Build.MANUFACTURER == null ? "" : Build.MANUFACTURER) + " "
                + (Build.BRAND == null ? "" : Build.BRAND)).toLowerCase();
        if (标识.contains("xiaomi") || 标识.contains("redmi") || 标识.contains("poco")) {
            return 厂商_小米;
        }
        if (标识.contains("oppo") || 标识.contains("oneplus") || 标识.contains("realme")
                || 标识.contains("oplus")) {
            return 厂商_OPPO;
        }
        if (标识.contains("vivo") || 标识.contains("iqoo")) {
            return 厂商_vivo;
        }
        if (标识.contains("huawei") || 标识.contains("honor")) {
            return 厂商_华为;
        }
        return 厂商_其他;
    }

    public static String 厂商名() {
        String 名 = Build.MANUFACTURER == null ? "本机" : Build.MANUFACTURER;
        switch (厂商()) {
            case 厂商_小米:
                return "小米 / Redmi（" + 名 + "）";
            case 厂商_OPPO:
                return "OPPO / 一加 / realme（" + 名 + "）";
            case 厂商_vivo:
                return "vivo / iQOO（" + 名 + "）";
            case 厂商_华为:
                return "华为 / 荣耀（" + 名 + "）";
            default:
                return 名;
        }
    }

    /** 给用户看的一句话说明，不用专业词。 */
    public static String 适配说明() {
        switch (厂商()) {
            case 厂商_小米:
                return "小米 / Redmi 需要额外允许两件事：\n"
                        + "1.「自启动」和「后台运行」——不然锁屏或清后台后监控会停；\n"
                        + "2. 应用管理里本应用的「获取应用列表」——不开只能读到很少的应用。";
            case 厂商_OPPO:
                return "OPPO / 一加 / realme 需要允许：\n"
                        + "1.「自启动」和「允许后台运行」；\n"
                        + "2. 电池设置里把本应用设为「不优化」，否则息屏后会被系统清掉。";
            case 厂商_vivo:
                return "vivo / iQOO 需要允许：\n"
                        + "1.「自启动」和「后台高耗电」；\n"
                        + "2. 电池里把本应用加入「白名单」，否则后台监控会被中断。";
            case 厂商_华为:
                return "华为 / 荣耀需要允许：\n"
                        + "1.「应用启动管理」里改成手动管理并全部打开；\n"
                        + "2. 电池优化里选择「不允许」。";
            default:
                return "如果发现监控会自动停，请到系统设置里允许本应用自启动、后台运行，并关闭电池优化。";
        }
    }

    /** 一行机型说明：谁家的、什么型号、哪个安卓、哪个系统皮肤。 */
    public static String 机型说明() {
        String 型号 = Build.MODEL == null ? "" : Build.MODEL;
        String 系统 = "";
        String 标识 = ((Build.DISPLAY == null ? "" : Build.DISPLAY) + " "
                + (Build.VERSION.INCREMENTAL == null ? "" : Build.VERSION.INCREMENTAL)).toLowerCase();
        if (标识.contains("hyperos")) {
            系统 = "HyperOS";
        } else if (标识.contains("coloros") || 标识.contains("oplus")) {
            系统 = "ColorOS";
        } else if (标识.contains("origin")) {
            系统 = "OriginOS";
        } else if (标识.contains("harmony")) {
            系统 = "HarmonyOS";
        } else if (标识.contains("magicos")) {
            系统 = "MagicOS";
        } else if (标识.contains("miui")) {
            系统 = "MIUI";
        }
        StringBuilder 文本 = new StringBuilder();
        文本.append(厂商名());
        if (!型号.isEmpty() && !型号.equalsIgnoreCase(Build.MANUFACTURER)) {
            文本.append(" · ").append(型号);
        }
        文本.append("\nAndroid ").append(Build.VERSION.RELEASE);
        if (!系统.isEmpty()) {
            文本.append(" · ").append(系统);
        }
        return 文本.toString();
    }

    /** 通知权限有没有开，常驻通知开关要用它给一句实话。 */
    public static boolean 通知已开启(Context 上下文) {
        try {
            android.app.NotificationManager 管理器 = (android.app.NotificationManager)
                    上下文.getSystemService(Context.NOTIFICATION_SERVICE);
            return 管理器 != null && 管理器.areNotificationsEnabled();
        } catch (Throwable 忽略) {
            return false;
        }
    }

    /** 退到应用信息页时的提示语，告诉用户具体点哪一项。 */
    public static String 应用详情提示(String 目标) {
        switch (厂商()) {
            case 厂商_OPPO:
                return "已打开本应用的「应用信息」，点里面的「耗电管理」把「允许后台运行」打开"
                        + "，" + 目标 + "就生效了";
            case 厂商_小米:
                return "已打开本应用的「应用信息」，点「省电策略」选「无限制」，再在系统管家里允许自启动";
            case 厂商_vivo:
                return "已打开本应用的「应用信息」，点「电池」选「允许后台高耗电」";
            case 厂商_华为:
                return "已打开本应用的「应用信息」，点「耗电详情」关闭「智能限制」";
            default:
                return "已打开本应用的「应用信息」，请在这里允许后台运行";
        }
    }

    // ---------------------------------------------------------------- 自启动

    public static int 打开自启动(Context 上下文) {
        if (上下文 == null) {
            return 打开_失败;
        }
        switch (厂商()) {
            case 厂商_小米:
                if (启动组件(上下文, "com.miui.securitycenter",
                        "com.miui.permcenter.autostart.AutoStartManagementActivity")) {
                    return 打开_厂商页;
                }
                if (启动动作(上下文, "miui.intent.action.OP_AUTO_START")) {
                    return 打开_厂商页;
                }
                break;
            case 厂商_OPPO:
                // ColorOS 12+ / 13 把自启动放进了「电池」应用里
                if (启动组件(上下文, "com.oplus.battery",
                        "com.oplus.startupapp.view.StartupAppListActivity")) {
                    return 打开_厂商页;
                }
                if (启动动作(上下文, "com.oplus.battery.permission.startup.StartupAppListActivity")) {
                    return 打开_厂商页;
                }
                if (启动组件(上下文, "com.oplus.battery",
                        "com.oplus.startupapp.view.OptimizationAutoStartActivity")) {
                    return 打开_厂商页;
                }
                if (启动动作(上下文, "safe.intent.action.OPT_AUTO_APP_ACTIVITY")) {
                    return 打开_厂商页;
                }
                // 老 ColorOS
                if (启动组件(上下文, "com.coloros.safecenter",
                        "com.coloros.safecenter.permission.startup.StartupAppListActivity")) {
                    return 打开_厂商页;
                }
                if (启动组件(上下文, "com.coloros.safecenter",
                        "com.coloros.safecenter.startupapp.StartupAppListActivity")) {
                    return 打开_厂商页;
                }
                if (启动组件(上下文, "com.oppo.safe",
                        "com.oppo.safe.permission.startup.StartupAppListActivity")) {
                    return 打开_厂商页;
                }
                break;
            case 厂商_vivo:
                if (启动组件(上下文, "com.vivo.permissionmanager",
                        "com.vivo.permissionmanager.activity.BgStartUpManagerActivity")) {
                    return 打开_厂商页;
                }
                if (启动组件(上下文, "com.iqoo.secure",
                        "com.iqoo.secure.ui.phoneoptimize.BgStartUpManager")) {
                    return 打开_厂商页;
                }
                break;
            case 厂商_华为:
                if (启动组件(上下文, "com.huawei.systemmanager",
                        "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity")) {
                    return 打开_厂商页;
                }
                if (启动组件(上下文, "com.hihonor.systemmanager",
                        "com.hihonor.systemmanager.startupmgr.ui.StartupNormalAppListActivity")) {
                    return 打开_厂商页;
                }
                break;
            default:
                break;
        }
        // 厂商入口被系统加了保护（例如 ColorOS 的 StartupAppListActivity 只允许系统自己打开）
        // 时不要硬开，退到「应用信息」页，那里一定有耗电/后台开关
        return 退到应用详情(上下文);
    }

    // ------------------------------------------------------- 电池优化 / 后台限制

    public static int 打开后台限制(Context 上下文) {
        if (上下文 == null) {
            return 打开_失败;
        }
        switch (厂商()) {
            case 厂商_小米:
                if (启动组件(上下文, "com.miui.powerkeeper",
                        "com.miui.powerkeeper.ui.HiddenAppsConfigActivity")) {
                    return 打开_厂商页;
                }
                break;
            case 厂商_OPPO:
                if (启动组件(上下文, "com.oplus.battery",
                        "com.oplus.powermanager.fuelgaue.PowerInspectIgnoreActivity")) {
                    return 打开_厂商页;
                }
                if (启动组件(上下文, "com.coloros.oppoguardelf",
                        "com.coloros.powermanager.fuelgaue.PowerUsageModelActivity")) {
                    return 打开_厂商页;
                }
                break;
            case 厂商_vivo:
                if (启动组件(上下文, "com.vivo.abe",
                        "com.vivo.applicationbehaviorengine.ui.ExcessivePowerManagerActivity")) {
                    return 打开_厂商页;
                }
                break;
            case 厂商_华为:
                if (启动组件(上下文, "com.huawei.systemmanager",
                        "com.huawei.systemmanager.power.ui.HwPowerManagerActivity")) {
                    return 打开_厂商页;
                }
                break;
            default:
                break;
        }
        // 系统自带的「电池优化」列表，所有安卓都有，能直接看到本应用
        if (启动组件(上下文, "com.android.settings",
                "com.android.settings.Settings$HighPowerApplicationsActivity")) {
            return 打开_厂商页;
        }
        if (请求忽略电池优化(上下文)) {
            return 打开_厂商页;
        }
        return 退到应用详情(上下文);
    }

    /** 是否已经被系统放进“不优化”名单。 */
    public static boolean 已忽略电池优化(Context 上下文) {
        try {
            PowerManager 电源 = (PowerManager) 上下文.getSystemService(Context.POWER_SERVICE);
            return 电源 != null && 电源.isIgnoringBatteryOptimizations(上下文.getPackageName());
        } catch (Throwable 忽略) {
            return false;
        }
    }

    // ------------------------------------------------------------ 应用列表

    /** 小米的「获取应用列表」开关，其他厂商没有这一项。 */
    public static int 打开应用列表权限(Context 上下文) {
        if (上下文 == null) {
            return 打开_失败;
        }
        if (厂商() == 厂商_小米) {
            Intent 意图 = new Intent("miui.intent.action.APP_PERM_EDITOR");
            意图.setComponent(new ComponentName("com.miui.securitycenter",
                    "com.miui.permcenter.permissions.PermissionsEditorActivity"));
            意图.putExtra("extra_pkgname", 上下文.getPackageName());
            if (启动意图(上下文, 意图)) {
                return 打开_厂商页;
            }
        }
        return 退到应用详情(上下文);
    }

    public static int 打开悬浮窗设置(Context 上下文) {
        if (上下文 == null) {
            return 打开_失败;
        }
        Intent 意图 = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + 上下文.getPackageName()));
        if (启动意图(上下文, 意图)) {
            return 打开_厂商页;
        }
        return 退到应用详情(上下文);
    }

    public static boolean 打开应用详情(Context 上下文) {
        Intent 意图 = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:" + 上下文.getPackageName()));
        return 启动意图(上下文, 意图);
    }

    private static int 退到应用详情(Context 上下文) {
        return 打开应用详情(上下文) ? 打开_应用详情 : 打开_失败;
    }

    public static boolean 请求忽略电池优化(Context 上下文) {
        // 需要清单里声明 REQUEST_IGNORE_BATTERY_OPTIMIZATIONS，否则会抛 SecurityException
        Intent 意图 = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                Uri.parse("package:" + 上下文.getPackageName()));
        if (启动意图(上下文, 意图)) {
            return true;
        }
        return 启动意图(上下文, new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
    }

    // ------------------------------------------------------------ 底层启动

    private static boolean 启动组件(Context 上下文, String 包, String 类) {
        Intent 意图 = new Intent();
        意图.setComponent(new ComponentName(包, 类));
        return 启动意图(上下文, 意图);
    }

    private static boolean 启动动作(Context 上下文, String 动作) {
        Intent 意图 = new Intent(动作);
        意图.addCategory(Intent.CATEGORY_DEFAULT);
        return 启动意图(上下文, 意图);
    }

    /**
     * 统一的打开入口：先确认目标页面存在（解析不到就不硬开，避免 ActivityNotFound 闪退），
     * 再带上 NEW_TASK，最后把任何异常吞掉并返回 false，让界面给出可读提示。
     */
    private static boolean 启动意图(Context 上下文, Intent 意图) {
        if (上下文 == null || 意图 == null) {
            return false;
        }
        意图.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            if (意图.getComponent() != null) {
                if (上下文.getPackageManager().resolveActivity(意图, 0) == null) {
                    return false;
                }
            } else if (意图.resolveActivity(上下文.getPackageManager()) == null) {
                return false;
            }
            上下文.startActivity(意图);
            return true;
        } catch (Throwable 异常) {
            // SecurityException：页面存在但被厂商加了权限保护；其他异常同理，一律当作没打开
            return false;
        }
    }
}
