package com.jianji.permissionlens.模型;

/** 单个应用的一条权限状态。 */
public class 权限条目 {

    public static final int 状态_未申请 = 0;
    public static final int 状态_已授予 = 1;
    public static final int 状态_仅前台 = 2;
    public static final int 状态_已拒绝 = 3;
    public static final int 状态_系统固定 = 4;

    public String 权限名 = "";
    public String 中文名 = "";
    public String 分组 = "其他";
    public String 说明 = "";
    public int 敏感级别 = 1;
    public boolean 已声明;
    public boolean 已授予;
    public boolean 仅前台;
    public boolean 系统固定;
    /** 是否为可在运行时授予或撤销的危险权限。 */
    public boolean 允许管控;
    public long 最近使用时间;
    /** allow / foreground / ignore / default，空表示未取到。 */
    public String 操作模式 = "";
    /** 对应的 AppOps 操作名，空表示无对应操作。 */
    public String 操作名 = "";
    public String 来源 = "运行时权限";

    public int 状态码() {
        if (!已声明) {
            return 状态_未申请;
        }
        if (系统固定) {
            return 状态_系统固定;
        }
        if (仅前台) {
            return 状态_仅前台;
        }
        if (已授予) {
            return 状态_已授予;
        }
        return 状态_已拒绝;
    }

    public String 状态文案() {
        switch (状态码()) {
            case 状态_已授予:
                return "已授予";
            case 状态_仅前台:
                return "仅前台";
            case 状态_已拒绝:
                return "已拒绝";
            case 状态_系统固定:
                return "系统固定";
            default:
                return "未申请";
        }
    }

    public boolean 可管控() {
        return 已声明 && 允许管控 && !系统固定;
    }
}
