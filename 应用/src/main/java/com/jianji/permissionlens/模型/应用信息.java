package com.jianji.permissionlens.模型;

import android.graphics.drawable.Drawable;

import java.util.ArrayList;
import java.util.List;

/** 一个已安装应用的信息。 */
public class 应用信息 {

    public String 包名 = "";
    public String 名称 = "";
    public int 用户编号;
    public long 版本号;
    public String 版本名 = "";
    public boolean 系统应用;
    public boolean 已启用 = true;
    public long 安装时间;
    public long 更新时间;
    public int 目标版本;
    public int 权限总数;
    public int 已授予数;
    public long 最近使用时间;
    public String 最近使用摘要 = "";
    public Drawable 图标;
    public List<权限条目> 权限清单 = new ArrayList<>();
    /** 加载后由 风险数据器 填进来；没算过时为空。 */
    public 风险画像 风险;

    public String 身份文案() {
        return 系统应用 ? "系统应用" : "第三方应用";
    }

    public String 版本文案() {
        return 版本名 + "（" + 版本号 + "）";
    }

    public String 用户编号文案() {
        return 用户编号 <= 0 ? "—" : String.valueOf(用户编号);
    }
}
