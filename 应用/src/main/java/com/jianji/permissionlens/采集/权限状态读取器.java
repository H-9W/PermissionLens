package com.jianji.permissionlens.采集;

import com.jianji.permissionlens.壳层.命令守卫;
import com.jianji.permissionlens.壳层.执行结果;
import com.jianji.permissionlens.壳层.通道网关;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 从 dumpsys package 中读取运行时权限的精确授予状态与标志位。 */
public class 权限状态读取器 {

    private static final Pattern 权限行 = Pattern.compile(
            "^\\s*([A-Za-z0-9._]+): granted=(true|false)(?:, flags=\\[([^\\]]*)\\])?");

    /** 10 秒内重复打开同一个应用时直接复用，别为了一份状态反复跑 dumpsys。 */
    private static final long 缓存有效期毫秒 = 10_000L;
    private static final Map<String, 缓存项> 缓存表 = new HashMap<>();

    private static class 缓存项 {
        final Map<String, 运行状态> 值;
        final long 时刻;

        缓存项(Map<String, 运行状态> 值) {
            this.值 = 值;
            this.时刻 = System.currentTimeMillis();
        }
    }

    private 权限状态读取器() {
    }

    public static class 运行状态 {
        public boolean 已授予;
        public String 标志 = "";
        public boolean 一次性;
        public boolean 用户固定;
    }

    public static Map<String, 运行状态> 读取(String 包名) {
        Map<String, 运行状态> 空表 = new HashMap<>();
        if (!命令守卫.合法包名(包名)) {
            return 空表;
        }
        synchronized (缓存表) {
            缓存项 旧 = 缓存表.get(包名);
            if (旧 != null && System.currentTimeMillis() - 旧.时刻 < 缓存有效期毫秒) {
                return 旧.值;
            }
        }
        执行结果 结果 = 通道网关.执行("dumpsys package " + 包名, 15000);
        if (!结果.成功() || 结果.标准输出.isEmpty()) {
            return 空表;
        }
        Map<String, 运行状态> 解析结果 = 解析(结果.标准输出);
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

    public static Map<String, 运行状态> 解析(String 文本) {
        Map<String, 运行状态> 状态表 = new HashMap<>();
        if (文本 == null) {
            return 状态表;
        }
        boolean 在权限段内 = false;
        for (String 行 : 文本.split("\n")) {
            String 去空白 = 行.trim();
            if (去空白.equals("runtime permissions:") || 去空白.equals("install permissions:")
                    || 去空白.equals("declared permissions:")) {
                在权限段内 = 去空白.equals("runtime permissions:") || 去空白.equals("install permissions:");
                continue;
            }
            if (去空白.startsWith("disabledComponents:") || 去空白.startsWith("enabledComponents:")
                    || 去空白.startsWith("User ") || 去空白.startsWith("Packages:")) {
                在权限段内 = false;
                continue;
            }
            if (!在权限段内) {
                continue;
            }
            Matcher 匹配 = 权限行.matcher(行);
            if (!匹配.find()) {
                continue;
            }
            运行状态 状态 = new 运行状态();
            状态.已授予 = "true".equals(匹配.group(2));
            String 标志 = 匹配.group(3);
            状态.标志 = 标志 == null ? "" : 标志.trim();
            状态.一次性 = 状态.标志.contains("ONE_TIME");
            状态.用户固定 = 状态.标志.contains("USER_FIXED") || 状态.标志.contains("POLICY_FIXED");
            状态表.put(匹配.group(1), 状态);
        }
        return 状态表;
    }
}
