package com.jianji.permissionlens.采集;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 后台运行检测：从系统进程表里认出“现在还有哪些应用在后台活着”。
 *
 * 说明一下口径，避免和“权限使用”混淆：
 * · 这里统计的是进程还活着的应用，不是它用过什么权限；
 * · 用户正在用的那个应用、以及本应用自己不算“后台”；
 * · 系统应用和第三方应用分开列，普通用户一眼能看出多出来的是谁。
 */
public class 后台运行读取器 {

    public static class 应用进程 {
        public String 包名 = "";
        public String 名称 = "";
        public int 进程数;
        public boolean 系统应用;
    }

    public static class 结果 {
        public List<应用进程> 第三方 = new ArrayList<>();
        public List<应用进程> 系统 = new ArrayList<>();
        public int 进程总数;
        public String 前台包名 = "";
        public long 时刻;
        public boolean 有效;

        public int 第三方数量() {
            return 第三方.size();
        }

        public int 系统数量() {
            return 系统.size();
        }
    }

    private static volatile 结果 最近结果;

    private 后台运行读取器() {
    }

    /** 记住最近一次结果，页面刚打开时也能立刻显示，不用等下一轮。 */
    public static void 记住(结果 结果) {
        if (结果 != null && 结果.有效) {
            最近结果 = 结果;
        }
    }

    public static 结果 最近结果() {
        return 最近结果;
    }

    public static 结果 解析(String 进程输出, Map<String, String> 名称表,
                            Map<String, Boolean> 系统表, String 自身包名, String 前台包名) {
        结果 结果 = new 结果();
        结果.时刻 = System.currentTimeMillis();
        结果.前台包名 = 前台包名 == null ? "" : 前台包名;
        if (进程输出 == null || 进程输出.isEmpty()) {
            return 结果;
        }
        Map<String, Integer> 进程计数 = new HashMap<>();
        int 有效进程 = 0;
        for (String 行 : 进程输出.split("\n")) {
            String 文本 = 行.trim();
            if (文本.isEmpty() || 文本.startsWith("PID")) {
                continue;
            }
            String[] 段 = 文本.split("\\s+");
            if (段.length < 2) {
                continue;
            }
            String 进程名 = 段[1];
            // 内核线程、shell 自身、没有包名的系统进程都不算应用
            if (进程名.startsWith("[") || !进程名.contains(".")) {
                continue;
            }
            int 冒号 = 进程名.indexOf(':');
            String 包名 = 冒号 > 0 ? 进程名.substring(0, 冒号) : 进程名;
            if (包名.isEmpty() || 包名.equals(自身包名)) {
                continue;
            }
            有效进程++;
            Integer 已有 = 进程计数.get(包名);
            进程计数.put(包名, 已有 == null ? 1 : 已有 + 1);
        }
        结果.进程总数 = 有效进程;

        for (Map.Entry<String, Integer> 项 : 进程计数.entrySet()) {
            String 包名 = 项.getKey();
            if (包名.equals(结果.前台包名)) {
                continue;
            }
            应用进程 应用 = new 应用进程();
            应用.包名 = 包名;
            应用.进程数 = 项.getValue();
            String 名称 = 名称表 == null ? null : 名称表.get(包名);
            应用.名称 = 名称 == null || 名称.isEmpty() ? 包名 : 名称;
            Boolean 系统 = 系统表 == null ? null : 系统表.get(包名);
            // 应用清单里没有的包名，基本是系统 / 厂商自带组件
            应用.系统应用 = 系统 != null ? 系统 : true;
            if (应用.系统应用) {
                结果.系统.add(应用);
            } else {
                结果.第三方.add(应用);
            }
        }
        结果.第三方.sort((甲, 乙) -> {
            if (甲.进程数 != 乙.进程数) {
                return 乙.进程数 - 甲.进程数;
            }
            return 甲.名称.compareTo(乙.名称);
        });
        结果.系统.sort((甲, 乙) -> {
            if (甲.进程数 != 乙.进程数) {
                return 乙.进程数 - 甲.进程数;
            }
            return 甲.名称.compareTo(乙.名称);
        });
        结果.有效 = true;
        return 结果;
    }
}
