package com.jianji.permissionlens.工具;

import android.content.Context;
import android.content.SharedPreferences;

/** 本地设置存储，全部为中文键名语义。 */
public class 偏好 {

    private static final String 文件名 = "权限鉴视设置";
    private static SharedPreferences 存储;

    private 偏好() {
    }

    public static void 初始化(Context 上下文) {
        if (存储 == null) {
            存储 = 上下文.getApplicationContext().getSharedPreferences(文件名, Context.MODE_PRIVATE);
        }
    }

    private static SharedPreferences 取() {
        return 存储;
    }

    public static int 刷新间隔() {
        return 取().getInt("刷新间隔秒", 3);
    }

    public static void 设刷新间隔(int 秒) {
        取().edit().putInt("刷新间隔秒", 秒).apply();
    }

    public static boolean 显示噪音() {
        return 取().getBoolean("显示系统噪音", false);
    }

    public static void 设显示噪音(boolean 显示) {
        取().edit().putBoolean("显示系统噪音", 显示).apply();
    }

    public static boolean 悬浮窗开关() {
        return 取().getBoolean("悬浮窗开启", false);
    }

    public static void 设悬浮窗开关(boolean 开启) {
        取().edit().putBoolean("悬浮窗开启", 开启).apply();
    }

    public static boolean 通知开关() {
        return 取().getBoolean("状态栏通知", true);
    }

    public static void 设通知开关(boolean 开启) {
        取().edit().putBoolean("状态栏通知", 开启).apply();
    }

    public static boolean 开机自启() {
        return 取().getBoolean("开机自启", false);
    }

    public static void 设开机自启(boolean 开启) {
        取().edit().putBoolean("开机自启", 开启).apply();
    }

    public static boolean 监控中() {
        return 取().getBoolean("监控运行中", false);
    }

    public static void 设监控中(boolean 运行) {
        取().edit().putBoolean("监控运行中", 运行).apply();
    }

    public static int 保留天数() {
        return 取().getInt("记录保留天数", 7);
    }

    public static void 设保留天数(int 天数) {
        取().edit().putInt("记录保留天数", 天数).apply();
    }

    public static boolean 已回填() {
        return 取().getBoolean("已完成首次回填", false);
    }

    public static void 设已回填(boolean 完成) {
        取().edit().putBoolean("已完成首次回填", 完成).apply();
    }

    public static String 通道优先() {
        return 取().getString("通道优先", "自动");
    }

    public static void 设通道优先(String 优先) {
        取().edit().putString("通道优先", 优先).apply();
    }

    public static long 上次解析时间() {
        return 取().getLong("上次解析时间", 0L);
    }

    public static void 设上次解析时间(long 毫秒) {
        取().edit().putLong("上次解析时间", 毫秒).apply();
    }

    // ── 在线更新：节流、以及「以后再说」过的版本 ──

    public static long 上次查更新() {
        return 取().getLong("上次查更新", 0L);
    }

    public static void 设上次查更新(long 毫秒) {
        取().edit().putLong("上次查更新", 毫秒).apply();
    }

    public static String 跳过的版本() {
        return 取().getString("跳过的版本", "");
    }

    public static void 设跳过版本(String 版本) {
        取().edit().putString("跳过的版本", 版本).apply();
    }

    /** 授权回来之后接着装：记下已经下好的那个包。 */
    public static String 待安装包() {
        return 取().getString("待安装包", "");
    }

    public static void 设待安装包(String 路径) {
        取().edit().putString("待安装包", 路径 == null ? "" : 路径).apply();
    }

    /** 已经下好待装的是哪一版；用它判断装成功没有，比从文件名里抠版本可靠。 */
    public static String 待安装版本() {
        return 取().getString("待安装版本", "");
    }

    public static void 设待安装版本(String 版本) {
        取().edit().putString("待安装版本", 版本 == null ? "" : 版本).apply();
    }

    // ── 导出：记住上一次那份报告，导出页才能“查看上次导出的报告” ──

    public static long 上次导出时刻() {
        return 取().getLong("上次导出时刻", 0L);
    }

    public static int 上次导出条数() {
        return 取().getInt("上次导出条数", 0);
    }

    public static long 上次导出起() {
        return 取().getLong("上次导出起", 0L);
    }

    public static long 上次导出止() {
        return 取().getLong("上次导出止", 0L);
    }

    public static void 记上次导出(long 时刻, int 条数, long 起, long 止) {
        取().edit()
                .putLong("上次导出时刻", 时刻)
                .putInt("上次导出条数", 条数)
                .putLong("上次导出起", 起)
                .putLong("上次导出止", 止)
                .apply();
    }

    public static void 清上次导出() {
        取().edit()
                .putLong("上次导出时刻", 0L)
                .putInt("上次导出条数", 0)
                .putLong("上次导出起", 0L)
                .putLong("上次导出止", 0L)
                .apply();
    }
}
