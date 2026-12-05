package com.jianji.permissionlens.工具;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;

/**
 * 国内厂商适配：小米 / Redmi、OPPO / 一加 / realme、vivo / iQOO 对后台、自启动、
 * 悬浮窗、应用列表的限制各不相同，这里统一给出可点击的入口。
 */
public class 系统适配 {

    public static final int 厂商_其他 = 0;
    public static final int 厂商_小米 = 1;
    public static final int 厂商_OPPO = 2;
    public static final int 厂商_vivo = 3;
    public static final int 厂商_华为 = 4;

    private 系统适配() {
    }

    public static int 厂商() {
        String 标识 = ((Build.MANUFACTURER == null ? "" : Build.MANUFACTURER) + " "
                + (Build.BRAND == null ? "" : Build.BRAND)).toLowerCase();
        if (标识.contains("xiaomi") || 标识.contains("redmi") || 标识.contains("poco")) {
            return 厂商_小米;
        }
        if (标识.contains("oppo") || 标识.contains("oneplus") || 标识.contains("realme")) {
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

    public static boolean 打开自启动(Context 上下文) {
        if (上下文 == null) {
            return false;
        }
        switch (厂商()) {
            case 厂商_小米:
                if (启动(上下文, "com.miui.securitycenter",
                        "com.miui.permcenter.autostart.AutoStartManagementActivity")) {
                    return true;
                }
                break;
            case 厂商_OPPO:
                if (启动(上下文, "com.coloros.safecenter",
                        "com.coloros.safecenter.permission.startup.StartupAppListActivity")) {
                    return true;
                }
                if (启动(上下文, "com.coloros.safecenter",
                        "com.coloros.safecenter.startupapp.StartupAppListActivity")) {
                    return true;
                }
                if (启动(上下文, "com.oppo.safe",
                        "com.oppo.safe.permission.startup.StartupAppListActivity")) {
                    return true;
                }
                break;
            case 厂商_vivo:
                if (启动(上下文, "com.vivo.permissionmanager",
                        "com.vivo.permissionmanager.activity.BgStartUpManagerActivity")) {
                    return true;
                }
                if (启动(上下文, "com.iqoo.secure",
                        "com.iqoo.secure.ui.phoneoptimize.BgStartUpManager")) {
                    return true;
                }
                break;
            case 厂商_华为:
                if (启动(上下文, "com.huawei.systemmanager",
                        "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity")) {
                    return true;
                }
                break;
            default:
                break;
        }
        return 打开应用详情(上下文);
    }

    public static boolean 打开后台限制(Context 上下文) {
        if (上下文 == null) {
            return false;
        }
        switch (厂商()) {
            case 厂商_小米:
                if (启动(上下文, "com.miui.powerkeeper",
                        "com.miui.powerkeeper.ui.HiddenAppsConfigActivity")) {
                    return true;
                }
                break;
            case 厂商_OPPO:
                if (启动(上下文, "com.coloros.oppoguardelf",
                        "com.coloros.powermanager.fuelgaue.PowerUsageModelActivity")) {
                    return true;
                }
                if (启动(上下文, "com.coloros.oppoguardelf",
                        "com.coloros.oppoguardelf.PowerSaveActivity")) {
                    return true;
                }
                break;
            case 厂商_vivo:
                if (启动(上下文, "com.vivo.abe",
                        "com.vivo.applicationbehaviorengine.ui.ExcessivePowerManagerActivity")) {
                    return true;
                }
                break;
            case 厂商_华为:
                if (启动(上下文, "com.huawei.systemmanager",
                        "com.huawei.systemmanager.power.ui.HwPowerManagerActivity")) {
                    return true;
                }
                break;
            default:
                break;
        }
        return 请求忽略电池优化(上下文);
    }

    /** 小米的「获取应用列表」开关，其他厂商没有这一项。 */
    public static boolean 打开应用列表权限(Context 上下文) {
        if (上下文 == null) {
            return false;
        }
        if (厂商() == 厂商_小米) {
            Intent 意图 = new Intent("miui.intent.action.APP_PERM_EDITOR");
            意图.setComponent(new ComponentName("com.miui.securitycenter",
                    "com.miui.permcenter.permissions.PermissionsEditorActivity"));
            意图.putExtra("extra_pkgname", 上下文.getPackageName());
            try {
                上下文.startActivity(意图);
                return true;
            } catch (Throwable 忽略) {
                // 走通用入口
            }
        }
        return 打开应用详情(上下文);
    }

    public static boolean 打开悬浮窗设置(Context 上下文) {
        if (上下文 == null) {
            return false;
        }
        try {
            上下文.startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + 上下文.getPackageName())));
            return true;
        } catch (Throwable 异常) {
            return 打开应用详情(上下文);
        }
    }

    public static boolean 打开应用详情(Context 上下文) {
        try {
            上下文.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + 上下文.getPackageName())));
            return true;
        } catch (Throwable 异常) {
            return false;
        }
    }

    public static boolean 请求忽略电池优化(Context 上下文) {
        try {
            Intent 意图 = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:" + 上下文.getPackageName()));
            上下文.startActivity(意图);
            return true;
        } catch (Throwable 异常) {
            try {
                上下文.startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
                return true;
            } catch (Throwable 忽略) {
                return false;
            }
        }
    }

    private static boolean 启动(Context 上下文, String 包, String 类) {
        try {
            Intent 意图 = new Intent();
            意图.setComponent(new ComponentName(包, 类));
            意图.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            上下文.startActivity(意图);
            return true;
        } catch (Throwable 异常) {
            return false;
        }
    }
}
