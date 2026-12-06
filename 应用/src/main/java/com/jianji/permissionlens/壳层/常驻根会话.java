package com.jianji.permissionlens.壳层;

import android.util.Log;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;

/**
 * 常驻的 root shell。
 *
 * 以前每条命令都新起一个 su 进程，Root 管理器会把每次新进程都当成一次新的授权申请，
 * 监控每秒跑一轮，弹窗就每秒冒一次，根本没法用。
 * 这里只起一个 su 会话一直挂着，之后所有命令都往同一个 shell 里写，
 * 授权只在第一次问一次，后面不再弹；进程死掉才重建。
 */
public class 常驻根会话 {

    private static volatile 常驻根会话 单例;

    private static final String 标记前缀 = "__PL_END_";

    private Process 进程;
    private BufferedWriter 写;
    private BufferedReader 读;
    /** 写命令、等结果都在这一把锁里串行，同一时刻只有一条命令在跑。 */
    private final Object 锁 = new Object();
    private final Object 缓冲锁 = new Object();
    private final StringBuilder 缓冲 = new StringBuilder(1 << 20);

    private volatile String 完成标记 = "";
    private volatile boolean 读取结束;
    private volatile boolean 已就绪;
    private volatile boolean 授权超时;
    private int 序号;
    private long 启动时刻;

    private 常驻根会话() {
    }

    public static 常驻根会话 获取() {
        常驻根会话 现有 = 单例;
        if (现有 == null) {
            synchronized (常驻根会话.class) {
                现有 = 单例;
                if (现有 == null) {
                    现有 = new 常驻根会话();
                    单例 = 现有;
                }
            }
        }
        return 现有;
    }

    public boolean 在运行() {
        Process 当前 = 进程;
        return 已就绪 && 当前 != null && 当前.isAlive();
    }

    /** 首次授权是否超时（还没在 Root 管理器点允许）。 */
    public boolean 首次授权超时() {
        return 授权超时;
    }

    /**
     * 在常驻会话里执行一条（可以多行的）命令。
     * 命令里不要自带 echo 标记，返回码由本类另外打一行带序号的标记读回来。
     */
    public 执行结果 执行(String 命令, int 超时毫秒) {
        if (命令 == null || 命令.trim().isEmpty()) {
            执行结果 空 = new 执行结果();
            空.返回码 = 0;
            空.标准输出 = "";
            空.错误输出 = "";
            return 空;
        }
        synchronized (锁) {
            long 开始 = System.currentTimeMillis();
            long 截止;
            if (进程 == null || !进程.isAlive()) {
                启动(超时毫秒);
            }
            if (进程 == null || !进程.isAlive()) {
                执行结果 失败 = new 执行结果();
                失败.返回码 = -1;
                失败.错误输出 = "root 会话没有起来";
                失败.耗时毫秒 = System.currentTimeMillis() - 开始;
                return 失败;
            }
            try {
                序号++;
                String 本次 = 标记前缀 + 序号 + ":";
                synchronized (缓冲锁) {
                    缓冲.setLength(0);
                }
                完成标记 = "";
                写.write(命令);
                写.newLine();
                // 单独一行打返回码，命令自身的输出不会和这行撞上（序号自增）
                写.write("echo " + 本次 + "$?");
                写.newLine();
                写.flush();

                // 计时的起点放在“命令已经写出去之后”，别让首次授权的等待挤掉命令的时间
                截止 = System.currentTimeMillis() + Math.max(1500, 超时毫秒);
                while (System.currentTimeMillis() < 截止) {
                    String 标记 = 完成标记;
                    if (标记 != null && 标记.startsWith(本次)) {
                        break;
                    }
                    if (读取结束) {
                        break;
                    }
                    try {
                        Thread.sleep(4);
                    } catch (InterruptedException 忽略) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }

                String 标记值 = 完成标记;
                boolean 收到 = 标记值 != null && 标记值.startsWith(本次);
                String 原文;
                synchronized (缓冲锁) {
                    原文 = 缓冲.toString();
                }
                int 标记位置 = 原文.lastIndexOf(本次);
                if (标记位置 >= 0) {
                    原文 = 原文.substring(0, 标记位置);
                }
                // 去掉命令里最后那个换行，避免每段输出前面多一行空行
                if (原文.endsWith("\n")) {
                    原文 = 原文.substring(0, 原文.length() - 1);
                }

                执行结果 结果 = new 执行结果();
                结果.标准输出 = 原文;
                结果.错误输出 = "";
                结果.耗时毫秒 = System.currentTimeMillis() - 开始;
                if (收到) {
                    String 码 = 标记值.substring(本次.length()).trim();
                    try {
                        结果.返回码 = Integer.parseInt(码);
                    } catch (NumberFormatException 忽略) {
                        结果.返回码 = 0;
                    }
                } else {
                    结果.返回码 = -1;
                    结果.已超时 = true;
                    结果.错误输出 = "命令超时";
                    关闭();
                }
                return 结果;
            } catch (Throwable 异常) {
                执行结果 结果 = new 执行结果();
                结果.返回码 = -1;
                String 说明 = 异常.getMessage() == null ? 异常.getClass().getSimpleName() : 异常.getMessage();
                结果.错误输出 = 说明;
                结果.耗时毫秒 = System.currentTimeMillis() - 开始;
                关闭();
                return 结果;
            }
        }
    }

    private void 启动(int 超时毫秒) {
        关闭();
        try {
            ProcessBuilder 构建 = new ProcessBuilder("su");
            // 错误输出并进标准输出，读线程只盯一路，管道不会被写满卡死
            构建.redirectErrorStream(true);
            进程 = 构建.start();
            Log.d("常驻根会话", "启动 su 会话 pid=" + String.valueOf(进程));
            写 = new BufferedWriter(new OutputStreamWriter(进程.getOutputStream(), StandardCharsets.UTF_8));
            读 = new BufferedReader(new InputStreamReader(进程.getInputStream(), StandardCharsets.UTF_8));
            读取结束 = false;
            已就绪 = false;
            授权超时 = false;
            启动时刻 = System.currentTimeMillis();
            String 前缀 = 标记前缀;
            final int 探测序号 = -1;
            Thread 读线程 = new Thread(() -> {
                try {
                    String 行;
                    while ((行 = 读.readLine()) != null) {
                        synchronized (缓冲锁) {
                            if (缓冲.length() > (8 << 20)) {
                                // 极端情况下别把内存吃光
                                缓冲.setLength(0);
                            }
                            缓冲.append(行).append('\n');
                        }
                        if (行.startsWith(前缀)) {
                            完成标记 = 行.trim();
                            已就绪 = true;
                        }
                    }
                } catch (Throwable 忽略) {
                    // 进程被结束时会走到这里，交给下一次重建
                } finally {
                    读取结束 = true;
                }
            }, "常驻根会话读取");
            读线程.setDaemon(true);
            读线程.start();

            // 先探一次，等首次授权弹窗点完；探通才把会话算作可用
            写.write("echo " + 标记前缀 + 探测序号 + ":$?");
            写.newLine();
            写.flush();
            long 截止 = 启动时刻 + Math.max(3000, 超时毫秒);
            while (System.currentTimeMillis() < 截止) {
                String 标记 = 完成标记;
                if (标记 != null && 标记.startsWith(前缀 + 探测序号 + ":")) {
                    已就绪 = true;
                    break;
                }
                if (读取结束) {
                    break;
                }
                try {
                    Thread.sleep(5);
                } catch (InterruptedException 忽略) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
            if (!已就绪) {
                授权超时 = true;
                Log.w("常驻根会话", "首次授权没等到，会话作废");
                关闭();
            } else {
                Log.d("常驻根会话", "会话就绪");
            }
        } catch (Throwable 异常) {
            Log.w("常驻根会话", "会话启动异常：" + 异常);
            关闭();
        }
    }

    public void 关闭() {
        Process 当前 = 进程;
        进程 = null;
        写 = null;
        读 = null;
        已就绪 = false;
        if (当前 != null) {
            Log.d("常驻根会话", "关闭 su 会话 pid=" + String.valueOf(当前) + " 新起线程=" + Thread.currentThread().getName());
            try {
                当前.destroy();
            } catch (Throwable 忽略) {
                // 已经没了
            }
            try {
                当前.waitFor();
            } catch (Throwable 忽略) {
                // 等不到就算了
            }
        }
    }

    public void 重置() {
        synchronized (锁) {
            关闭();
        }
    }
}
