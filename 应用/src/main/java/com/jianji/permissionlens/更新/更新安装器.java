package com.jianji.permissionlens.更新;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;

import androidx.core.content.FileProvider;

import java.io.File;

/**
 * 把下载好的 APK 交给系统安装器。
 *
 * Android 8 以后装别处的包要先给「安装未知应用」的授权，这一步只能由系统弹一次，
 * 授权之后长期有效，不用每个版本再问一遍。
 */
public class 更新安装器 {

    /** 当前应用有没有「安装未知应用」的权限。 */
    public static boolean 可安装(Context 上下文) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return true;
        }
        try {
            return 上下文.getPackageManager().canRequestPackageInstalls();
        } catch (Throwable 异常) {
            return false;
        }
    }

    /** 跳到本应用的「安装未知应用」开关页；跳不过去就退回全局的未知来源设置。 */
    public static void 去授权(Context 上下文) {
        try {
            Intent 意图 = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:" + 上下文.getPackageName()));
            意图.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            上下文.startActivity(意图);
            return;
        } catch (Throwable 忽略) {
            // 有些机型没有分应用开关页，退回全局页
        }
        try {
            Intent 意图 = new Intent(Settings.ACTION_SECURITY_SETTINGS);
            意图.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            上下文.startActivity(意图);
        } catch (Throwable 异常) {
            // 都打不开就只能等用户自己去系统里找
        }
    }

    /** 用 FileProvider 出 content:// 再调安装器，private 目录里的文件系统也能读。 */
    public static boolean 安装(Context 上下文, File 文件) {
        if (文件 == null || !文件.exists() || 文件.length() == 0) {
            return false;
        }
        try {
            Uri 地址 = FileProvider.getUriForFile(上下文,
                    上下文.getPackageName() + ".fileprovider", 文件);
            Intent 意图 = new Intent(Intent.ACTION_VIEW);
            意图.setDataAndType(地址, "application/vnd.android.package-archive");
            意图.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            意图.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                意图.putExtra(Intent.EXTRA_NOT_UNKNOWN_SOURCE, true);
            }
            上下文.startActivity(意图);
            return true;
        } catch (Throwable 异常) {
            return false;
        }
    }

    /** 装完之后把这个文件收掉，省得缓存里一直躺着几百兆。 */
    public static void 清理(File 文件) {
        try {
            if (文件 != null && 文件.exists()) {
                文件.delete();
            }
            File 临时 = 文件 == null ? null : new File(文件.getAbsolutePath() + ".part");
            if (临时 != null && 临时.exists()) {
                临时.delete();
            }
        } catch (Throwable 忽略) {
        }
    }

    /** 缓存里所有下载残留一起清掉：确认已是最新版时用，不留下永远用不上的包。 */
    public static void 清空缓存(Context 上下文) {
        try {
            File 目录 = new File(上下文.getCacheDir(), "更新");
            File[] 文件 = 目录.listFiles();
            if (文件 == null) {
                return;
            }
            for (File 项 : 文件) {
                项.delete();
            }
            目录.delete();
        } catch (Throwable 忽略) {
        }
    }
}
