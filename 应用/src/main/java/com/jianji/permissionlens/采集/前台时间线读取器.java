package com.jianji.permissionlens.采集;

import com.jianji.permissionlens.工具.时间格式;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 第二路监控：从「最近任务」里读出每个应用最后一次到前台的时间，
 * 拼成一条前台时间线，用来给权限记录的前台/后台判断做交叉校准。
 *
 * 这一路只读任务栈，不碰权限记录本身，所以和主通道（dumpsys appops）是两份独立的数据，
 * 两份对不上时才知道哪条记录值得怀疑。
 */
public class 前台时间线读取器 {

    /** 一个前台窗口：从某一刻起，这个包名在前台，直到下一次切换。 */
    public static class 窗口 {
        public String 包名 = "";
        public long 起;
        public long 止;

        public boolean 含(long 时间) {
            return 时间 >= 起 && 时间 < 止;
        }
    }

    /** 单条前台活动：某个应用最后一次来到前台的时间。 */
    public static class 活动 {
        public String 包名 = "";
        public long 时间;
    }

    /** 单个窗口最长按 30 分钟算：再长的时间线太粗，参考价值不如不判。 */
    private static final long 最长窗口 = 30 * 60_000L;

    private static final Pattern 任务头 = Pattern.compile("Recent #\\d+");
    private static final Pattern 包名 = Pattern.compile(
            "(?:realActivity|baseIntent|origActivity|affinity)=([A-Za-z0-9_]+(?:\\.[A-Za-z0-9_]+)+)");
    private static final Pattern 包名带类 = Pattern.compile(
            "cmp=([A-Za-z0-9_]+(?:\\.[A-Za-z0-9_]+)+)/");
    private static final Pattern 活跃毫秒 = Pattern.compile("lastActiveTime=(\\d+)");
    private static final Pattern 活跃文本 = Pattern.compile(
            "lastActiveTime=(\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2})");
    /** 系统额外给的相对时间，如 (inactive for 49s)：这是最可靠的一路，直接拿它反推时刻。 */
    private static final Pattern 闲置时长 = Pattern.compile("inactive for (\\d+(?:d|h|m|s|ms))");

    private 前台时间线读取器() {
    }

    public static List<活动> 解析(String 文本) {
        return 解析(文本, System.currentTimeMillis());
    }

    /**
     * 解析 recents 转储，按时间升序返回前台活动。
     * <p>
     * 注意：这里的 lastActiveTime 在部分机型上是「开机以来的毫秒」，不是时间戳，
     * 直接当时间用会把时间线整体挪到 1970 年。所以优先用系统同时给出的
     * “inactive for 49s” 反推时刻，只有在它缺席时才看 lastActiveTime 像不像时间戳。
     */
    public static List<活动> 解析(String 文本, long 现在) {
        List<活动> 结果 = new ArrayList<>();
        if (文本 == null || 文本.isEmpty()) {
            return 结果;
        }
        String 当前包 = "";
        long 当前时间 = 0;
        for (String 行 : 文本.split("\n")) {
            if (任务头.matcher(行).find()) {
                收下(结果, 当前包, 当前时间);
                当前包 = "";
                当前时间 = 0;
                continue;
            }
            if (当前包.isEmpty()) {
                Matcher 匹配 = 包名.matcher(行);
                if (!匹配.find()) {
                    匹配 = 包名带类.matcher(行);
                }
                if (匹配.find()) {
                    String 候选 = 匹配.group(1);
                    if (!是系统外壳(候选)) {
                        当前包 = 候选;
                    }
                }
            }
            if (当前时间 <= 0) {
                Matcher 闲置 = 闲置时长.matcher(行);
                if (闲置.find()) {
                    long 相对 = 时间格式.解析相对时长(闲置.group(1));
                    当前时间 = Math.max(0, 现在 - Math.abs(相对));
                } else {
                    Matcher 毫秒 = 活跃毫秒.matcher(行);
                    if (毫秒.find()) {
                        当前时间 = 识别时刻(毫秒.group(1));
                    } else {
                        Matcher 可读 = 活跃文本.matcher(行);
                        if (可读.find()) {
                            当前时间 = 时间格式.解析系统时间(可读.group(1));
                        }
                    }
                }
            }
        }
        收下(结果, 当前包, 当前时间);
        结果.sort(Comparator.comparingLong(项 -> 项.时间));
        return 去除重复(结果);
    }

    /** 同一个应用可能有多个任务块，只留时间最晚的那次。 */
    private static List<活动> 去除重复(List<活动> 列表) {
        List<活动> 结果 = new ArrayList<>();
        for (活动 项 : 列表) {
            boolean 已有 = false;
            for (int 位置 = 0; 位置 < 结果.size(); 位置++) {
                if (结果.get(位置).包名.equals(项.包名)) {
                    if (项.时间 > 结果.get(位置).时间) {
                        结果.set(位置, 项);
                    }
                    已有 = true;
                    break;
                }
            }
            if (!已有) {
                结果.add(项);
            }
        }
        结果.sort(Comparator.comparingLong(项 -> 项.时间));
        return 结果;
    }

    /** 把“最后一次活跃时间”列表变成首尾相接的前台窗口。 */
    public static List<窗口> 生成窗口(List<活动> 活动列表, long 现在) {
        List<窗口> 窗口列表 = new ArrayList<>();
        if (活动列表 == null || 活动列表.isEmpty()) {
            return 窗口列表;
        }
        for (int 序号 = 0; 序号 < 活动列表.size(); 序号++) {
            活动 当前 = 活动列表.get(序号);
            if (当前.时间 <= 0 || 当前.包名.isEmpty()) {
                continue;
            }
            long 止 = 序号 + 1 < 活动列表.size() ? 活动列表.get(序号 + 1).时间 : 现在;
            if (止 <= 当前.时间) {
                止 = 当前.时间 + 1;
            }
            if (止 - 当前.时间 > 最长窗口) {
                止 = 当前.时间 + 最长窗口;
            }
            窗口 窗口 = new 窗口();
            窗口.包名 = 当前.包名;
            窗口.起 = 当前.时间;
            窗口.止 = 止;
            窗口列表.add(窗口);
        }
        窗口列表.sort(Comparator.comparingLong(项 -> 项.起));
        return 窗口列表;
    }

    public static List<窗口> 解析成窗口(String 文本, long 现在) {
        return 生成窗口(解析(文本), 现在);
    }

    /** 找出某一刻正在前台的包名，没有覆盖时返回空串。 */
    public static String 此刻前台(List<窗口> 窗口列表, long 时间) {
        if (窗口列表 == null || 窗口列表.isEmpty()) {
            return "";
        }
        int 左 = 0;
        int 右 = 窗口列表.size() - 1;
        while (左 <= 右) {
            int 中 = (左 + 右) >>> 1;
            窗口 项 = 窗口列表.get(中);
            if (时间 < 项.起) {
                右 = 中 - 1;
            } else if (时间 >= 项.止) {
                左 = 中 + 1;
            } else {
                return 项.包名;
            }
        }
        return "";
    }

    private static void 收下(List<活动> 结果, String 包, long 时间) {
        if (包 == null || 包.isEmpty() || 时间 <= 0) {
            return;
        }
        活动 项 = new 活动();
        项.包名 = 包;
        项.时间 = 时间;
        结果.add(项);
    }

    private static boolean 是系统外壳(String 包名) {
        return 包名.startsWith("com.android.systemui")
                || 包名.equals("android")
                || 包名.startsWith("com.miui.home")
                || 包名.startsWith("com.android.launcher");
    }

    /**
     * 把 lastActiveTime 的数字认成时间戳：秒级的乘 1000；
     * 小于 2020 年的数一律不认（那是开机时长，不是时刻）。
     */
    private static long 识别时刻(String 文本) {
        try {
            long 值 = Long.parseLong(文本);
            if (值 >= 1_600_000_000_000L) {
                return 值;
            }
            if (值 >= 1_600_000_000L) {
                return 值 * 1000L;
            }
            return 0;
        } catch (Throwable 忽略) {
            return 0;
        }
    }
}
