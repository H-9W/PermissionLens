package com.jianji.permissionlens.模型;

/** 权限维度的聚合结果，用于“权限”页。 */
public class 权限汇总 {

    public String 权限名 = "";
    public String 中文名 = "";
    public String 说明 = "";
    public String 分组 = "其他";
    public int 敏感级别 = 1;
    public int 总次数;
    public int 今日次数;
    public int 前台次数;
    public int 后台次数;
    public long 最近时间;
    public String 头部应用 = "";
    /** 整项都由系统自己的运转操作构成（保活、通知、播放音频、查用量等），排序时往后放。 */
    public boolean 系统噪音;

    public String 次数文案() {
        if (总次数 <= 0) {
            return "暂无记录";
        }
        return "共 " + 总次数 + " 次 · 今日 " + 今日次数 + " 次";
    }
}
