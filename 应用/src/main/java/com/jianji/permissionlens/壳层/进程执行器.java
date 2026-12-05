package com.jianji.permissionlens.壳层;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

/** 进程执行器：并发读取标准输出与错误输出，支持超时。 */
public class 进程执行器 {

    private 进程执行器() {
    }

    public static 执行结果 执行(String[] 命令, int 超时毫秒) {
        long 开始 = System.currentTimeMillis();
        try {
            Process 进程 = new ProcessBuilder(命令).start();
            return 执行(进程, 超时毫秒, 开始);
        } catch (Throwable 异常) {
            String 原因 = 异常.getMessage();
            return 执行结果.失败("无法启动命令" + (原因 == null ? "" : "：" + 原因),
                    System.currentTimeMillis() - 开始);
        }
    }

    public static 执行结果 执行(Process 进程, int 超时毫秒) {
        return 执行(进程, 超时毫秒, System.currentTimeMillis());
    }

    public static 执行结果 执行(Process 进程, int 超时毫秒, long 开始时间) {
        if (进程 == null) {
            return 执行结果.失败("进程为空", 0);
        }
        ByteArrayOutputStream 标准流 = new ByteArrayOutputStream();
        ByteArrayOutputStream 错误流 = new ByteArrayOutputStream();
        Thread 读标准 = new Thread(() -> 复制(进程.getInputStream(), 标准流), "读取标准输出");
        Thread 读错误 = new Thread(() -> 复制(进程.getErrorStream(), 错误流), "读取错误输出");
        读标准.setDaemon(true);
        读错误.setDaemon(true);
        读标准.start();
        读错误.start();

        boolean 已结束 = false;
        try {
            已结束 = 进程.waitFor(Math.max(500, 超时毫秒), TimeUnit.MILLISECONDS);
        } catch (InterruptedException 异常) {
            Thread.currentThread().interrupt();
        }
        if (!已结束) {
            try {
                进程.destroyForcibly();
            } catch (Throwable 忽略) {
                // 忽略销毁异常
            }
        }
        try {
            读标准.join(800);
            读错误.join(800);
        } catch (InterruptedException 异常) {
            Thread.currentThread().interrupt();
        }

        执行结果 结果 = new 执行结果();
        结果.标准输出 = new String(标准流.toByteArray(), StandardCharsets.UTF_8);
        结果.错误输出 = new String(错误流.toByteArray(), StandardCharsets.UTF_8);
        结果.已超时 = !已结束;
        结果.返回码 = 已结束 ? 退出码(进程) : -1;
        结果.耗时毫秒 = System.currentTimeMillis() - 开始时间;
        return 结果;
    }

    private static int 退出码(Process 进程) {
        try {
            return 进程.exitValue();
        } catch (Throwable 异常) {
            return -1;
        }
    }

    private static void 复制(InputStream 输入, ByteArrayOutputStream 输出) {
        byte[] 缓冲 = new byte[8192];
        try {
            int 长度;
            while ((长度 = 输入.read(缓冲)) > 0) {
                输出.write(缓冲, 0, 长度);
            }
        } catch (IOException 忽略) {
            // 进程结束时流关闭属于正常情况
        } finally {
            try {
                输入.close();
            } catch (IOException 忽略) {
                // 忽略关闭异常
            }
        }
    }
}
