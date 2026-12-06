package com.jianji.permissionlens.采集;

import com.jianji.permissionlens.壳层.通道网关;
import com.jianji.permissionlens.壳层.执行结果;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 一次进 shell，把“当前前台应用、全部权限使用记录、正在运行的进程、最近任务”一起拿回来。
 *
 * 以前一轮采集要开两三次 su/shizuku，光启动 shell 就要好几百毫秒，
 * 刷新间隔设成 1 秒时根本追不上，两个页面看到的时间还会不一样。
 * 现在四段输出来自同一次系统快照，页面上的时间和内容自然对得上；
 * 第四段「最近任务」就是双重监控的第二路，用来给权限记录做交叉校准。
 */
public class 快照采集器 {

    private static final String 标记_前台 = "__PPL_FG__";
    private static final String 标记_权限 = "__PPL_OP__";
    private static final String 标记_进程 = "__PPL_PS__";
    private static final String 标记_任务 = "__PPL_RC__";

    public static class 快照 {
        public boolean 成功;
        public long 耗时毫秒;
        public String 前台输出 = "";
        public String 权限输出 = "";
        public String 进程输出 = "";
        public String 任务输出 = "";
        public String 错误 = "";
    }

    private 快照采集器() {
    }

    public static 快照 采集(int 超时毫秒) {
        快照 快照 = new 快照();
        long 开始 = System.currentTimeMillis();
        String 脚本 = "echo " + 标记_前台 + "\n"
                + "dumpsys activity activities | grep ResumedActivity\n"
                + "echo " + 标记_权限 + "\n"
                + "dumpsys appops\n"
                + "echo " + 标记_进程 + "\n"
                + "ps -A -o PID,NAME\n"
                + "echo " + 标记_任务 + "\n"
                + "dumpsys activity recents\n";
        执行结果 结果 = 通道网关.执行(脚本, 超时毫秒);
        快照.耗时毫秒 = System.currentTimeMillis() - 开始;
        快照.成功 = 结果.成功() && 结果.标准输出 != null
                && 结果.标准输出.contains(标记_权限);
        if (!快照.成功) {
            快照.错误 = 结果.错误输出 == null || 结果.错误输出.trim().isEmpty()
                    ? 结果.摘要() : 结果.错误输出.trim();
            return 快照;
        }
        String 文本 = 结果.标准输出;
        int 前台位置 = 文本.indexOf(标记_前台);
        int 权限位置 = 文本.indexOf(标记_权限);
        int 进程位置 = 文本.indexOf(标记_进程);
        int 任务位置 = 文本.indexOf(标记_任务);
        if (前台位置 >= 0 && 权限位置 > 前台位置) {
            快照.前台输出 = 文本.substring(前台位置 + 标记_前台.length(), 权限位置);
        }
        if (权限位置 >= 0) {
            快照.权限输出 = 进程位置 > 权限位置
                    ? 文本.substring(权限位置 + 标记_权限.length(), 进程位置)
                    : 文本.substring(权限位置 + 标记_权限.length());
        }
        if (进程位置 >= 0) {
            快照.进程输出 = 任务位置 > 进程位置
                    ? 文本.substring(进程位置 + 标记_进程.length(), 任务位置)
                    : 文本.substring(进程位置 + 标记_进程.length());
        }
        if (任务位置 >= 0) {
            快照.任务输出 = 文本.substring(任务位置 + 标记_任务.length());
        }
        return 快照;
    }

    /** 从 ResumedActivity 那一行里取出前台应用的包名。 */
    public static String 解析前台包名(String 输出, String 自身包名) {
        if (输出 == null || 输出.isEmpty()) {
            return "";
        }
        Matcher 匹配 = Pattern.compile("(?:u\\d+\\s+)?([A-Za-z0-9_]+(?:\\.[A-Za-z0-9_]+)+)/")
                .matcher(输出);
        while (匹配.find()) {
            String 候选 = 匹配.group(1);
            if (候选.equals(自身包名)) {
                continue;
            }
            if (候选.startsWith("com.android.systemui")) {
                continue;
            }
            return 候选;
        }
        return "";
    }
}
