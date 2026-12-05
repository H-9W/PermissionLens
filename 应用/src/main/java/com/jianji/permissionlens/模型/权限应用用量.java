package com.jianji.permissionlens.模型;

/** 某个权限被单个应用使用的统计，用于权限详情页。 */
public class 权限应用用量 {

    public String 包名 = "";
    public String 名称 = "";
    public int 次数;
    public int 前台次数;
    public int 后台次数;
    public long 最早时间;
    public long 最晚时间;

    public String 次数文案() {
        if (次数 <= 0) {
            return "暂无记录";
        }
        return "共 " + 次数 + " 次 · 前台 " + 前台次数 + " / 后台 " + 后台次数;
    }
}
