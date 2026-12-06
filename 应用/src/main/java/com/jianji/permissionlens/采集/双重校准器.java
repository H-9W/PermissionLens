package com.jianji.permissionlens.采集;

import com.jianji.permissionlens.模型.权限事件;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 双重监控的比对器。
 *
 * 主通道给出「谁在什么时候用了什么权限、系统标的是前台还是后台」；
 * 校准通道给出「那个时刻到底哪个应用在前台」。两份一对照：
 * 对得上的记「一致」，主通道漏标前台的补上「已校准」，两者打架的记「存疑」，
 * 那个时间段没有前台记录可对照的记「未对照」。前台/后台的判断从此不再只信一份数据。
 */
public class 双重校准器 {

    public static class 结果 {
        public int 窗口数;
        public int 覆盖条数;
        public int 一致条数;
        public int 更正条数;
        public int 存疑条数;
        public int 无对照条数;
        public int 前台包数;
        public long 时刻;

        public int 得出结论条数() {
            return 一致条数 + 更正条数 + 存疑条数;
        }

        public double 一致率() {
            int 总 = 得出结论条数();
            return 总 <= 0 ? 0 : 一致条数 * 100.0 / 总;
        }

        public boolean 有对照() {
            return 窗口数 > 0 && 覆盖条数 > 0;
        }

        /** 给用户看的一句话。 */
        public String 简报() {
            if (无对照条数 == 0 && 覆盖条数 == 0) {
                return "两路数据都拿到了，这一段没有可比对的时间段。";
            }
            if (!有对照()) {
                return "只拿到一路数据（前台时间线为空），这轮按主通道记录，等下次再比对。";
            }
            StringBuilder 文本 = new StringBuilder();
            文本.append("两路核对 ").append(覆盖条数).append(" 条：一致 ").append(一致条数);
            if (更正条数 > 0) {
                文本.append("，补正 ").append(更正条数);
            }
            if (存疑条数 > 0) {
                文本.append("，存疑 ").append(存疑条数);
            }
            if (无对照条数 > 0) {
                文本.append("，无从对照 ").append(无对照条数);
            }
            文本.append("。");
            return 文本.toString();
        }

        /** 设置页里用的一行数字。 */
        public String 数字简报() {
            if (!有对照()) {
                return "等待两路对齐";
            }
            return String.format(java.util.Locale.US, "一致率 %.0f%% · 补正 %d · 存疑 %d",
                    一致率(), 更正条数, 存疑条数);
        }
    }

    /** 校准标签，写进记录里给界面显示。 */
    public static final String 一致 = "一致";
    public static final String 已校准 = "已校准";
    public static final String 存疑 = "存疑";
    public static final String 无对照 = "";

    private static volatile 结果 最近结果;

    private 双重校准器() {
    }

    public static 结果 最近() {
        return 最近结果;
    }

    public static void 记下(结果 值) {
        最近结果 = 值;
    }

    /** 就地给每条记录打校准标记，并返回这一轮的比对统计。 */
    public static 结果 比对(List<权限事件> 事件列表, List<前台时间线读取器.窗口> 时间线) {
        结果 统计 = new 结果();
        统计.时刻 = System.currentTimeMillis();
        if (时间线 != null) {
            统计.窗口数 = 时间线.size();
        }
        if (事件列表 == null || 事件列表.isEmpty()) {
            return 统计;
        }
        boolean 有窗口 = 时间线 != null && !时间线.isEmpty();
        Set<String> 前台包 = new HashSet<>();
        if (有窗口) {
            for (前台时间线读取器.窗口 窗口 : 时间线) {
                前台包.add(窗口.包名);
            }
        }
        统计.前台包数 = 前台包.size();

        for (权限事件 事件 : 事件列表) {
            if (事件 == null) {
                continue;
            }
            String 当时前台 = 有窗口 ? 前台时间线读取器.此刻前台(时间线, 事件.时间) : "";
            if (当时前台.isEmpty()) {
                统计.无对照条数++;
                事件.校准 = 无对照;
                continue;
            }
            统计.覆盖条数++;
            boolean 同一个应用 = 当时前台.equals(事件.包名);
            if (同一个应用) {
                if (事件.前台 && 事件.前后台已判定) {
                    统计.一致条数++;
                    事件.校准 = 一致;
                } else {
                    // 主通道说不是前台，但那会儿它就在前台：补正
                    事件.前台 = true;
                    事件.前后台已判定 = true;
                    统计.更正条数++;
                    事件.校准 = 已校准;
                }
            } else {
                if (事件.前台 && 事件.前后台已判定) {
                    // 主通道标了前台，但当时前台是别的应用：不改原判，只标存疑
                    统计.存疑条数++;
                    事件.校准 = 存疑;
                } else {
                    统计.一致条数++;
                    事件.校准 = 一致;
                }
            }
        }
        记下(统计);
        return 统计;
    }
}
