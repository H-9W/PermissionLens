package com.jianji.permissionlens.壳层;

/** 授权通道抽象：根权限、Shizuku 与后续可能的其他通道。 */
public interface 通道接口 {

    /** 通道名称，用于界面展示。 */
    String 名称();

    /** 当前是否可用（含授权检测，内部做缓存）。 */
    boolean 是否可用();

    /** 执行一条 shell 命令。 */
    执行结果 执行(String 命令, int 超时毫秒);

    /** 供界面展示的状态说明。 */
    String 状态说明();
}
