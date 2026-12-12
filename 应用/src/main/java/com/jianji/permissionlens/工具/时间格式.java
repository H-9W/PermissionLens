package com.jianji.permissionlens.工具;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 时间显示与系统时间文本解析。 */
public class 时间格式 {

    private static final SimpleDateFormat 完整时间 = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US);
    private static final SimpleDateFormat 显示时间 = new SimpleDateFormat("MM-dd HH:mm", Locale.US);
    private static final SimpleDateFormat 日期时间 = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);
    private static final SimpleDateFormat 时钟格式 = new SimpleDateFormat("HH:mm:ss", Locale.US);
    private static final SimpleDateFormat 月日格式 = new SimpleDateFormat("MM-dd", Locale.US);
    private static final SimpleDateFormat 时分格式 = new SimpleDateFormat("HH:mm", Locale.US);
    private static final Pattern 时长片段 = Pattern.compile("(\\d+)(ms|d|h|m|s)");

    private 时间格式() {
    }

    public static synchronized String 显示(long 毫秒) {
        if (毫秒 <= 0) {
            return "—";
        }
        return 显示时间.format(new Date(毫秒));
    }

    public static synchronized String 显示日期(long 毫秒) {
        if (毫秒 <= 0) {
            return "—";
        }
        return 日期时间.format(new Date(毫秒));
    }

    /** 只显示时分秒，用于时间轴首列。 */
    public static synchronized String 时钟(long 毫秒) {
        if (毫秒 <= 0) {
            return "—";
        }
        return 时钟格式.format(new Date(毫秒));
    }

    /** 管控历史左列的月日，例如 12-12。 */
    public static synchronized String 月日(long 毫秒) {
        if (毫秒 <= 0) {
            return "—";
        }
        return 月日格式.format(new Date(毫秒));
    }

    /** 管控历史左列的时分，例如 08:41。 */
    public static synchronized String 时分(long 毫秒) {
        if (毫秒 <= 0) {
            return "—";
        }
        return 时分格式.format(new Date(毫秒));
    }

    public static synchronized long 解析系统时间(String 文本) {
        if (文本 == null || 文本.trim().isEmpty()) {
            return 0;
        }
        try {
            return 完整时间.parse(文本.trim()).getTime();
        } catch (Exception 异常) {
            return 0;
        }
    }

    public static String 相对(long 毫秒) {
        if (毫秒 <= 0) {
            return "—";
        }
        long 差 = System.currentTimeMillis() - 毫秒;
        if (差 < 0) {
            差 = 0;
        }
        if (差 < 60_000L) {
            return "刚刚";
        }
        if (差 < 3_600_000L) {
            return (差 / 60_000L) + " 分钟前";
        }
        if (差 < 86_400_000L) {
            return (差 / 3_600_000L) + " 小时前";
        }
        return (差 / 86_400_000L) + " 天前";
    }

    /** 解析 appops 的相对时长，如 +1h2m3s456ms、-29d16h57m28s626ms，返回毫秒（可为负）。 */
    public static long 解析相对时长(String 文本) {
        if (文本 == null || 文本.trim().isEmpty()) {
            return 0;
        }
        String 内容 = 文本.trim();
        boolean 为负 = 内容.startsWith("-");
        if (内容.startsWith("+") || 内容.startsWith("-")) {
            内容 = 内容.substring(1);
        }
        long 总计 = 0;
        Matcher 匹配 = 时长片段.matcher(内容);
        while (匹配.find()) {
            long 数值 = 0;
            try {
                数值 = Long.parseLong(匹配.group(1));
            } catch (NumberFormatException 忽略) {
                数值 = 0;
            }
            String 单位 = 匹配.group(2);
            switch (单位) {
                case "d":
                    总计 += 数值 * 86_400_000L;
                    break;
                case "h":
                    总计 += 数值 * 3_600_000L;
                    break;
                case "m":
                    总计 += 数值 * 60_000L;
                    break;
                case "s":
                    总计 += 数值 * 1_000L;
                    break;
                case "ms":
                    总计 += 数值;
                    break;
                default:
                    break;
            }
        }
        return 为负 ? -总计 : 总计;
    }

    /** 把毫秒时长转成中文可读，如 1 小时 2 分 3 秒。 */
    public static String 时长中文(long 毫秒) {
        long 秒 = Math.max(0, 毫秒 / 1000L);
        if (秒 < 60) {
            return 秒 + " 秒";
        }
        long 分 = 秒 / 60;
        long 剩秒 = 秒 % 60;
        if (分 < 60) {
            return 剩秒 == 0 ? (分 + " 分") : (分 + " 分 " + 剩秒 + " 秒");
        }
        long 时 = 分 / 60;
        long 剩分 = 分 % 60;
        return 剩分 == 0 ? (时 + " 小时") : (时 + " 小时 " + 剩分 + " 分");
    }
}
