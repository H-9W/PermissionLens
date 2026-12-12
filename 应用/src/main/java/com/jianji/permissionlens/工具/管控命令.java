package com.jianji.permissionlens.工具;

import com.jianji.permissionlens.壳层.命令守卫;

/**
 * 把「允许 / 仅前台 / 拒绝 / 默认」翻译成真正要写进系统的命令。
 *
 * 1.4 起单条管控（底部弹窗）与批量管控（详情页右上角）都走这一处：
 * 两条路径如果各自拼命令，早晚会拼出不一样的东西，而这类差异很难在界面上看出来。
 */
public class 管控命令 {

    public static final String 允许 = "允许";
    public static final String 仅前台 = "仅前台";
    public static final String 拒绝 = "拒绝";
    public static final String 默认 = "默认";

    private 管控命令() {
    }

    /**
     * @param 允许管控 该权限能不能走 pm grant / revoke（危险权限才行）
     * @return 要执行的命令；无法执行时返回空串
     */
    public static String 组装(String 包名, String 权限名, String 操作名, String 键, boolean 允许管控) {
        if (!命令守卫.合法包名(包名) || !命令守卫.合法权限(权限名)) {
            return "";
        }
        String 前缀 = "appops set " + 包名 + " " + 操作名;
        boolean 有操作 = 命令守卫.合法操作(操作名);
        if (允许.equals(键) && 允许管控) {
            return 有操作
                    ? "pm grant " + 包名 + " " + 权限名 + "; " + 前缀 + " allow"
                    : "pm grant " + 包名 + " " + 权限名;
        }
        if (拒绝.equals(键) && 允许管控) {
            return 有操作
                    ? "pm revoke " + 包名 + " " + 权限名 + "; " + 前缀 + " ignore"
                    : "pm revoke " + 包名 + " " + 权限名;
        }
        if (仅前台.equals(键) && 有操作) {
            return 前缀 + " foreground";
        }
        if (默认.equals(键) && 有操作) {
            return 前缀 + " default";
        }
        return "";
    }

    /** 这一档在当前权限上到底能不能执行。 */
    public static boolean 可行(String 包名, String 权限名, String 操作名, String 键, boolean 允许管控) {
        return !组装(包名, 权限名, 操作名, 键, 允许管控).isEmpty();
    }

    /** 记录里显示的动作名：多两个字，读日志时不用再想「允许」是谁允许。 */
    public static String 动作文案(String 键) {
        if (允许.equals(键)) {
            return "改为允许";
        }
        if (仅前台.equals(键)) {
            return "改为仅前台";
        }
        if (拒绝.equals(键)) {
            return "改为拒绝";
        }
        if (默认.equals(键)) {
            return "恢复默认";
        }
        return 键 == null ? "" : 键;
    }
}
