package com.jianji.permissionlens.采集;

import com.jianji.permissionlens.工具.权限词典;
import com.jianji.permissionlens.工具.时间格式;
import com.jianji.permissionlens.模型.权限事件;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 解析 dumpsys appops 的状态转储，抽出每次权限使用的时间、前台/后台标记与允许/拒绝结果。
 * 输出格式随 Android 版本与厂商 ROM 变化，解析器只依赖稳定字段，缺字段时降级为“未知”。
 */
public class 历史解析器 {

    public static class 结果 {
        public List<权限事件> 事件列表 = new ArrayList<>();
        public Map<String, Map<String, String>> 各应用操作模式 = new HashMap<>();
        public int 应用数量;
        public int 记录行数;
    }

    private static final Pattern UID行 = Pattern.compile("^\\s{2}Uid ([^:]+):");
    private static final Pattern 包行 = Pattern.compile("^\\s{2,6}Package ([A-Za-z0-9._]+):");
    private static final Pattern 操作行 = Pattern.compile(
            "^\\s{4,8}([A-Z][A-Z0-9_]*(?:\\(\\d+\\))?) \\(([a-z]+)\\):");
    private static final Pattern 记录行 = Pattern.compile(
            "^\\s{6,}(Access|Reject|Ignore):\\s*\\[([^\\]]+)\\]\\s*"
                    + "(\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}\\.\\d{3})");

    private 历史解析器() {
    }

    public static 结果 解析(String 文本, long 起点时间) {
        结果 解析结果 = new 结果();
        if (文本 == null || 文本.isEmpty()) {
            return 解析结果;
        }
        String 当前包 = null;
        String 当前操作 = null;
        int 当前编号 = 0;
        for (String 行 : 文本.split("\n")) {
            Matcher 包匹配 = 包行.matcher(行);
            if (包匹配.find()) {
                当前包 = 包匹配.group(1);
                当前操作 = null;
                解析结果.应用数量++;
                continue;
            }
            Matcher 编号匹配 = UID行.matcher(行);
            if (编号匹配.find()) {
                当前编号 = 解析编号(编号匹配.group(1));
                当前包 = null;
                当前操作 = null;
                continue;
            }
            Matcher 操作匹配 = 操作行.matcher(行);
            if (操作匹配.find() && 当前包 != null) {
                当前操作 = 操作匹配.group(1);
                Map<String, String> 操作表 = 解析结果.各应用操作模式.get(当前包);
                if (操作表 == null) {
                    操作表 = new HashMap<>();
                    解析结果.各应用操作模式.put(当前包, 操作表);
                }
                操作表.put(当前操作, 操作匹配.group(2));
                continue;
            }
            Matcher 记录匹配 = 记录行.matcher(行);
            if (!记录匹配.find() || 当前包 == null || 当前操作 == null) {
                continue;
            }
            long 时间 = 时间格式.解析系统时间(记录匹配.group(3));
            if (时间 <= 0 || 时间 < 起点时间) {
                continue;
            }
            权限事件 事件 = 生成事件(当前包, 当前编号, 当前操作, 记录匹配, 时间, 行);
            if (事件 != null) {
                解析结果.事件列表.add(事件);
                解析结果.记录行数++;
            }
        }
        return 解析结果;
    }

    private static 权限事件 生成事件(String 包名, int 编号, String 操作名, Matcher 匹配,
                                long 时间, String 原始行) {
        if (包名 == null || 包名.isEmpty() || 操作名 == null) {
            return null;
        }
        权限事件 事件 = new 权限事件();
        事件.时间 = 时间;
        事件.用户编号 = 编号;
        事件.包名 = 包名;
        事件.操作名 = 操作名;
        String 权限名 = 权限词典.操作对应权限(操作名);
        事件.权限名 = 权限名.isEmpty() ? 操作名 : 权限名;
        事件.权限中文 = 权限词典.操作中文(操作名);

        String 标记 = 匹配.group(2).toLowerCase();
        if (标记.contains("top") || 标记.contains("fg")) {
            事件.前台 = true;
            事件.前后台已判定 = true;
        } else if (标记.contains("bg") || 标记.contains("cch") || 标记.contains("svc")
                || 标记.contains("pers") || 标记.contains("uid")) {
            // pers = 常驻进程，cch = 缓存进程，都按后台算；国内 ROM 常用这些标记
            事件.前台 = false;
            事件.前后台已判定 = true;
        } else {
            事件.前台 = false;
            事件.前后台已判定 = false;
        }

        String 动作 = 匹配.group(1);
        if ("Access".equals(动作)) {
            事件.结果 = "允许";
        } else if ("Reject".equals(动作)) {
            事件.结果 = "拒绝";
        } else {
            事件.结果 = "忽略";
        }
        事件.来源 = "权限服务历史";
        事件.原始行 = 原始行 == null ? "" : 原始行.trim();
        return 事件;
    }

    private static int 解析编号(String 文本) {
        if (文本 == null) {
            return 0;
        }
        String 内容 = 文本.trim();
        try {
            if (内容.startsWith("u") && 内容.contains("a")) {
                String[] 段 = 内容.split("a");
                if (段.length == 2 && 段[0].length() == 2) {
                    return 10000 + Integer.parseInt(段[1]);
                }
                return 0;
            }
            return Integer.parseInt(内容);
        } catch (Throwable 忽略) {
            return 0;
        }
    }
}
