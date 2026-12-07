package com.jianji.permissionlens.更新;

/** GitHub Release 上读到的一条版本信息。 */
public class 更新信息 {

    /** 去掉前导 v 的版本名，如 1.3.1 */
    public String 版本名 = "";
    /** 原始 tag，如 v1.3.1 */
    public String 标签 = "";
    public String 下载地址 = "";
    public String 页面地址 = "";
    public long 体积;
    public long 发布时间;
    public String 说明 = "";
    /** 与当前安装的版本比，是不是更新的一个。 */
    public boolean 有新版本;

    /** “1.3.1 · 2026-12-08 · 6.7 MB”，弹窗标题下面那行用。 */
    public String 摘要() {
        StringBuilder 结果 = new StringBuilder();
        结果.append(版本名);
        if (发布时间 > 0) {
            结果.append(" · ").append(时间文案(发布时间));
        }
        if (体积 > 0) {
            结果.append(" · ").append(体积文案(体积));
        }
        return 结果.toString();
    }

    static String 时间文案(long 毫秒) {
        java.util.Calendar 日历 = java.util.Calendar.getInstance();
        日历.setTimeInMillis(毫秒);
        return 日历.get(java.util.Calendar.YEAR) + "-"
                + 补零(日历.get(java.util.Calendar.MONTH) + 1) + "-"
                + 补零(日历.get(java.util.Calendar.DAY_OF_MONTH));
    }

    private static String 补零(int 数值) {
        return 数值 < 10 ? "0" + 数值 : String.valueOf(数值);
    }

    static String 体积文案(long 字节) {
        if (字节 >= 1024L * 1024L) {
            return String.format(java.util.Locale.CHINA, "%.1f MB", 字节 / (1024.0 * 1024.0));
        }
        return String.format(java.util.Locale.CHINA, "%.0f KB", 字节 / 1024.0);
    }
}
