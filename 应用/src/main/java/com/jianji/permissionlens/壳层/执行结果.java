package com.jianji.permissionlens.壳层;

/** 一条 shell 命令的执行结果。 */
public class 执行结果 {

    public String 标准输出 = "";
    public String 错误输出 = "";
    public int 返回码 = -1;
    public long 耗时毫秒;
    public boolean 已超时;

    public boolean 成功() {
        return 返回码 == 0;
    }

    public static 执行结果 失败(String 原因, long 耗时) {
        执行结果 结果 = new 执行结果();
        结果.错误输出 = 原因 == null ? "执行失败" : 原因;
        结果.返回码 = -1;
        结果.耗时毫秒 = 耗时;
        return 结果;
    }

    public String 摘要() {
        if (成功()) {
            return "成功";
        }
        if (已超时) {
            return "执行超时";
        }
        String 错误 = 错误输出 == null ? "" : 错误输出.trim();
        if (错误.isEmpty()) {
            return "失败（返回码 " + 返回码 + "）";
        }
        if (错误.length() > 120) {
            错误 = 错误.substring(0, 120) + "…";
        }
        return "失败：" + 错误;
    }
}
