package com.jianji.permissionlens.采集;

import com.jianji.permissionlens.壳层.命令守卫;
import com.jianji.permissionlens.壳层.执行结果;
import com.jianji.permissionlens.壳层.通道网关;
import com.jianji.permissionlens.工具.时间格式;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 读取单个应用的 AppOps 模式（允许 / 仅前台 / 拒绝 / 默认）与最近使用时间。 */
public class 权限操作读取器 {

    private static final Pattern 操作行 = Pattern.compile(
            "^\\s*([A-Z][A-Z0-9_]*)(?:\\(\\d+\\))?: (allow|deny|ignore|default|foreground)"
                    + "(?:;\\s*(.*))?$");
    private static final Pattern 时长 = Pattern.compile("time=(\\S+)");

    /** 10 秒内复用同一份 AppOps 状态，避免反复执行 shell 命令。 */
    private static final long 缓存有效期毫秒 = 10_000L;
    private static final Map<String, 缓存项> 缓存表 = new HashMap<>();

    private static class 缓存项 {
        final Map<String, 操作状态> 值;
        final long 时刻;

        缓存项(Map<String, 操作状态> 值) {
            this.值 = 值;
            this.时刻 = System.currentTimeMillis();
        }
    }

    private 权限操作读取器() {
    }

    public static class 操作状态 {
        public String 模式 = "default";
        public long 最近使用时间;
    }

    public static Map<String, 操作状态> 读取(String 包名) {
        Map<String, 操作状态> 空表 = new HashMap<>();
        if (!命令守卫.合法包名(包名)) {
            return 空表;
        }
        synchronized (缓存表) {
            缓存项 旧 = 缓存表.get(包名);
            if (旧 != null && System.currentTimeMillis() - 旧.时刻 < 缓存有效期毫秒) {
                return 旧.值;
            }
        }
        执行结果 结果 = 通道网关.执行("appops get " + 包名, 12000);
        if (!结果.成功() || 结果.标准输出.isEmpty()) {
            return 空表;
        }
        Map<String, 操作状态> 解析结果 = 解析(结果.标准输出);
        synchronized (缓存表) {
            缓存表.put(包名, new 缓存项(解析结果));
        }
        return 解析结果;
    }

    /** 管控改了权限之后调用，保证下一次读到的是新状态。 */
    public static void 清除缓存() {
        synchronized (缓存表) {
            缓存表.clear();
        }
    }

    public static Map<String, 操作状态> 解析(String 文本) {
        Map<String, 操作状态> 状态表 = new HashMap<>();
        if (文本 == null) {
            return 状态表;
        }
        for (String 行 : 文本.split("\n")) {
            String 去空白 = 行.trim();
            if (!去空白.isEmpty() && 去空白.startsWith("Uid mode:")) {
                去空白 = 去空白.substring("Uid mode:".length()).trim();
            }
            Matcher 匹配 = 操作行.matcher(去空白);
            if (!匹配.matches()) {
                continue;
            }
            操作状态 状态 = new 操作状态();
            状态.模式 = 匹配.group(2);
            String 剩余 = 匹配.group(3);
            if (剩余 != null) {
                Matcher 时长匹配 = 时长.matcher(剩余);
                if (时长匹配.find()) {
                    long 毫秒 = 时间格式.解析相对时长(时长匹配.group(1));
                    状态.最近使用时间 = System.currentTimeMillis() - Math.abs(毫秒);
                }
            }
            状态表.put(匹配.group(1), 状态);
        }
        return 状态表;
    }
}
