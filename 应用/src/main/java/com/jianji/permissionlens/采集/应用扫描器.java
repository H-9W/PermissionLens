package com.jianji.permissionlens.采集;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.PermissionInfo;
import android.os.Build;

import com.jianji.permissionlens.工具.权限词典;
import com.jianji.permissionlens.模型.应用信息;
import com.jianji.permissionlens.模型.权限条目;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 扫描设备上全部应用及其已声明的权限。 */
public class 应用扫描器 {

    private static final Map<String, Integer> 保护级别缓存 = new HashMap<>();

    private 应用扫描器() {
    }

    public static List<应用信息> 扫描(Context 上下文) {
        List<应用信息> 列表 = new ArrayList<>();
        PackageManager 管理器 = 上下文.getPackageManager();
        List<PackageInfo> 包列表;
        try {
            包列表 = 管理器.getInstalledPackages(PackageManager.GET_PERMISSIONS);
        } catch (Throwable 异常) {
            包列表 = null;
        }
        if (包列表 != null && 包列表.size() >= 5) {
            for (PackageInfo 包 : 包列表) {
                尝试加入(管理器, 包, 列表);
            }
        } else {
            // 部分 ROM（HyperOS 等）会限制应用列表，退回用 shell 枚举
            列表 = 命令行扫描(上下文, 管理器);
            if (列表.isEmpty() && 包列表 != null) {
                for (PackageInfo 包 : 包列表) {
                    尝试加入(管理器, 包, 列表);
                }
            }
        }
        列表.sort((甲, 乙) -> {
            if (甲.系统应用 != 乙.系统应用) {
                return 甲.系统应用 ? 1 : -1;
            }
            return 甲.名称.compareToIgnoreCase(乙.名称);
        });
        return 列表;
    }

    /**
     * 只读一个应用的信息。
     *
     * 应用详情页以前读不到权限时会调用整机扫描（几百个应用，还可能要跑 shell），
     * 点进去要等好几秒。改成只查这一个包，几十毫秒就够。
     */
    public static 应用信息 扫描单个(Context 上下文, String 包名) {
        if (包名 == null || 包名.isEmpty()) {
            return null;
        }
        try {
            PackageManager 管理器 = 上下文.getPackageManager();
            PackageInfo 包 = 管理器.getPackageInfo(包名, PackageManager.GET_PERMISSIONS);
            if (包 == null || 包.applicationInfo == null) {
                return null;
            }
            return 组装应用(管理器, 包, 包.applicationInfo);
        } catch (Throwable 忽略) {
            return null;
        }
    }

    private static void 尝试加入(PackageManager 管理器, PackageInfo 包, List<应用信息> 列表) {        try {
            ApplicationInfo 程序 = 包.applicationInfo;
            if (程序 == null) {
                return;
            }
            应用信息 应用 = 组装应用(管理器, 包, 程序);
            if (!应用.包名.isEmpty()) {
                列表.add(应用);
            }
        } catch (Throwable 忽略) {
            // 个别应用信息读取失败不影响整体扫描
        }
    }

    private static 应用信息 组装应用(PackageManager 管理器, PackageInfo 包, ApplicationInfo 程序) {
        应用信息 应用 = new 应用信息();
        应用.包名 = 包.packageName == null ? "" : 包.packageName;
        应用.名称 = 取名称(管理器, 程序, 应用.包名);
        应用.用户编号 = 程序.uid;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            应用.版本号 = 包.getLongVersionCode();
        } else {
            应用.版本号 = 包.versionCode;
        }
        应用.版本名 = 包.versionName == null ? "" : 包.versionName;
        应用.系统应用 = (程序.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
        应用.已启用 = 程序.enabled;
        应用.安装时间 = 包.firstInstallTime;
        应用.更新时间 = 包.lastUpdateTime;
        应用.目标版本 = 程序.targetSdkVersion;
        应用.权限清单 = 组装权限(管理器, 包);
        应用.权限总数 = 应用.权限清单.size();
        int 已授予 = 0;
        for (权限条目 条目 : 应用.权限清单) {
            if (条目.已授予) {
                已授予++;
            }
        }
        应用.已授予数 = 已授予;
        return 应用;
    }

    /** 用 pm list packages 枚举，再用 PackageManager 逐个取详情。 */
    private static List<应用信息> 命令行扫描(Context 上下文, PackageManager 管理器) {
        List<应用信息> 列表 = new ArrayList<>();
        com.jianji.permissionlens.壳层.执行结果 结果 =
                com.jianji.permissionlens.壳层.通道网关.执行("pm list packages -U -f", 25000);
        if (!结果.成功() || 结果.标准输出.isEmpty()) {
            return 列表;
        }
        java.util.regex.Pattern 行模式 = java.util.regex.Pattern.compile(
                "^package:(.*)=(\\S+)\\s+uid:(\\d+)");
        for (String 行 : 结果.标准输出.split("\n")) {
            java.util.regex.Matcher 匹配 = 行模式.matcher(行.trim());
            if (!匹配.find()) {
                continue;
            }
            String 路径 = 匹配.group(1);
            String 包名 = 匹配.group(2);
            int 编号;
            try {
                编号 = Integer.parseInt(匹配.group(3));
            } catch (Throwable 忽略) {
                编号 = 0;
            }
            应用信息 应用 = null;
            try {
                PackageInfo 包信息 = 管理器.getPackageInfo(包名, PackageManager.GET_PERMISSIONS);
                if (包信息 != null && 包信息.applicationInfo != null) {
                    应用 = 组装应用(管理器, 包信息, 包信息.applicationInfo);
                }
            } catch (Throwable 忽略) {
                应用 = null;
            }
            if (应用 == null) {
                应用 = new 应用信息();
                应用.包名 = 包名;
                应用.名称 = 包名;
            }
            应用.用户编号 = 编号;
            if (路径 != null) {
                boolean 系统路径 = 路径.startsWith("/system/") || 路径.startsWith("/product/")
                        || 路径.startsWith("/vendor/") || 路径.startsWith("/odm/")
                        || 路径.startsWith("/system_ext/") || 路径.startsWith("/system/priv-app");
                if (系统路径) {
                    应用.系统应用 = true;
                }
            }
            if (!应用.包名.isEmpty()) {
                列表.add(应用);
            }
        }
        return 列表;
    }

    private static String 取名称(PackageManager 管理器, ApplicationInfo 程序, String 包名) {
        try {
            CharSequence 标签 = 管理器.getApplicationLabel(程序);
            if (标签 != null && 标签.length() > 0) {
                return 标签.toString();
            }
        } catch (Throwable 忽略) {
            // 取不到就用包名
        }
        return 包名;
    }

    private static List<权限条目> 组装权限(PackageManager 管理器, PackageInfo 包) {
        List<权限条目> 列表 = new ArrayList<>();
        String[] 权限数组 = 包.requestedPermissions;
        if (权限数组 == null) {
            return 列表;
        }
        int[] 标志数组 = 包.requestedPermissionsFlags;
        for (int 序号 = 0; 序号 < 权限数组.length; 序号++) {
            String 权限名 = 权限数组[序号];
            if (权限名 == null || 权限名.isEmpty()) {
                continue;
            }
            boolean 已授予 = 标志数组 != null && 序号 < 标志数组.length
                    && (标志数组[序号] & PackageInfo.REQUESTED_PERMISSION_GRANTED) != 0;
            int 级别 = 取保护级别(管理器, 权限名);
            int 基础级别 = 级别 < 0 ? -1 : (级别 & 0xf);
            boolean 危险权限 = 基础级别 == 1;
            boolean 签名权限 = 基础级别 == 2 || 基础级别 == 3;

            权限条目 条目 = new 权限条目();
            条目.权限名 = 权限名;
            条目.中文名 = 权限词典.权限中文(权限名);
            条目.分组 = 权限词典.权限分组(权限名);
            String 说明 = 权限词典.权限说明(权限名);
            // 词典里没有的权限也要给一句人话，别只留一串英文
            条目.说明 = 说明 == null || 说明.isEmpty() ? "系统权限，暂无中文说明" : 说明;
            条目.敏感级别 = 权限词典.权限敏感(权限名);
            条目.已声明 = true;
            条目.已授予 = 已授予;
            条目.允许管控 = 危险权限;
            条目.系统固定 = 已授予 && 签名权限;
            条目.操作名 = 权限词典.权限对应操作(权限名);
            条目.来源 = 危险权限 ? "运行时权限" : "系统授予权限";
            列表.add(条目);
        }
        return 列表;
    }

    private static int 取保护级别(PackageManager 管理器, String 权限名) {
        Integer 缓存 = 保护级别缓存.get(权限名);
        if (缓存 != null) {
            return 缓存;
        }
        int 级别 = -1;
        try {
            PermissionInfo 信息 = 管理器.getPermissionInfo(权限名, 0);
            级别 = 信息.protectionLevel;
        } catch (Throwable 忽略) {
            级别 = -1;
        }
        保护级别缓存.put(权限名, 级别);
        return 级别;
    }
}
