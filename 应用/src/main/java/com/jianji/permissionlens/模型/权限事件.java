package com.jianji.permissionlens.模型;

/** 一条权限使用记录。 */
public class 权限事件 {

    public long 时间;
    public int 用户编号;
    public String 包名 = "";
    public String 操作名 = "";
    public String 权限名 = "";
    public String 权限中文 = "";
    /** 是否前台使用。 */
    public boolean 前台;
    /** 是否已判定前后台；未判定时界面显示“未知”。 */
    public boolean 前后台已判定 = true;
    /** 允许 / 拒绝 / 未知。 */
    public String 结果 = "允许";
    /** 权限服务历史 / 状态差分。 */
    public String 来源 = "权限服务历史";
    public String 原始行 = "";
    /**
     * 双重监控的核对结果：一致 / 已校准 / 存疑 / 空（那个时间段没有前台记录可对照）。
     * 只有主通道与第二路说法打架时才标「存疑」，不悄悄改掉原始判断。
     */
    public String 校准 = "";

    public String 指纹() {
        return 包名 + "|" + 操作名 + "|" + 时间 + "|" + 结果 + "|" + 前台;
    }

    public String 前后台文案() {
        if (!前后台已判定) {
            return "未标记";
        }
        return 前台 ? "前台" : "后台";
    }
}
