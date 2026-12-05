package com.jianji.permissionlens.壳层;

import android.content.Context;
import android.content.pm.PackageManager;
import android.os.ParcelFileDescriptor;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

import moe.shizuku.server.IRemoteProcess;
import moe.shizuku.server.IShizukuService;
import rikka.shizuku.Shizuku;
import rikka.shizuku.ShizukuBinderWrapper;

/** Shizuku 通道：借助 Shizuku 服务以 shell（uid=2000）身份执行命令。 */
public class Shizuku通道 implements 通道接口 {

    public static final int 授权请求码 = 10086;

    @Override
    public String 名称() {
        return "Shizuku";
    }

    @Override
    public boolean 是否可用() {
        try {
            if (!Shizuku.pingBinder()) {
                return false;
            }
            if (Shizuku.isPreV11()) {
                return false;
            }
            return Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED;
        } catch (Throwable 异常) {
            return false;
        }
    }

    @Override
    public 执行结果 执行(String 命令, int 超时毫秒) {
        long 开始 = System.currentTimeMillis();
        try {
            if (!Shizuku.pingBinder()) {
                return 执行结果.失败("Shizuku 服务没有运行", 0);
            }
            if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                return 执行结果.失败("还没有给本应用 Shizuku 授权", 0);
            }
            IShizukuService 服务 = 取服务();
            if (服务 == null) {
                return 执行结果.失败("连接不上 Shizuku 服务，请重启 Shizuku 后重试", 0);
            }
            IRemoteProcess 进程 = 服务.newProcess(new String[]{"sh", "-c", 命令}, null, null);
            return 收取结果(进程, 超时毫秒, 开始);
        } catch (Throwable 异常) {
            String 原因 = 异常.getMessage();
            return 执行结果.失败("Shizuku 执行失败" + (原因 == null ? "" : "：" + 原因),
                    System.currentTimeMillis() - 开始);
        }
    }

    /**
     * 拿到 Shizuku 服务。
     * Shizuku.getBinder() 本身就是 IShizukuService 的 binder，直接 asInterface 即可；
     * ShizukuBinderWrapper 适合包装别的系统服务，包在服务本体上反而会失败，因此只作兜底。
     */
    private IShizukuService 取服务() {
        Throwable 最后异常 = null;
        try {
            IShizukuService 服务 = IShizukuService.Stub.asInterface(Shizuku.getBinder());
            if (服务 != null && 服务.asBinder().pingBinder()) {
                return 服务;
            }
        } catch (Throwable 异常) {
            最后异常 = 异常;
        }
        try {
            IShizukuService 服务 = IShizukuService.Stub.asInterface(
                    new ShizukuBinderWrapper(Shizuku.getBinder()));
            if (服务 != null && 服务.asBinder().pingBinder()) {
                return 服务;
            }
        } catch (Throwable 异常) {
            最后异常 = 异常;
        }
        if (最后异常 != null) {
            throw new IllegalStateException(最后异常.getMessage());
        }
        return null;
    }

    private 执行结果 收取结果(IRemoteProcess 进程, int 超时毫秒, long 开始) throws Exception {
        ByteArrayOutputStream 标准缓冲 = new ByteArrayOutputStream();
        ByteArrayOutputStream 错误缓冲 = new ByteArrayOutputStream();
        InputStream 标准流 = 流转输入(进程.getInputStream());
        InputStream 错误流 = 流转输入(进程.getErrorStream());
        Thread 读标准 = 新读线程(标准流, 标准缓冲);
        Thread 读错误 = 新读线程(错误流, 错误缓冲);
        读标准.start();
        读错误.start();

        long 截止 = 开始 + Math.max(1000, 超时毫秒);
        boolean 超时 = false;
        while (进程.alive()) {
            if (System.currentTimeMillis() >= 截止) {
                超时 = true;
                try {
                    进程.destroy();
                } catch (Throwable 忽略) {
                    // 已退出时忽略
                }
                break;
            }
            Thread.sleep(40);
        }
        读标准.join(1200);
        读错误.join(1200);

        执行结果 结果 = new 执行结果();
        结果.标准输出 = new String(标准缓冲.toByteArray(), java.nio.charset.StandardCharsets.UTF_8);
        结果.错误输出 = new String(错误缓冲.toByteArray(), java.nio.charset.StandardCharsets.UTF_8);
        结果.已超时 = 超时;
        结果.返回码 = 超时 ? -1 : 进程.exitValue();
        结果.耗时毫秒 = System.currentTimeMillis() - 开始;
        return 结果;
    }

    private InputStream 流转输入(ParcelFileDescriptor 描述符) {
        return new ParcelFileDescriptor.AutoCloseInputStream(描述符);
    }

    private Thread 新读线程(InputStream 流, ByteArrayOutputStream 缓冲) {
        Thread 线程 = new Thread(() -> {
            byte[] 块 = new byte[4096];
            try {
                int 长度;
                while ((长度 = 流.read(块)) > 0) {
                    缓冲.write(块, 0, 长度);
                }
            } catch (Throwable 忽略) {
                // 读取被中断时保留已读内容
            } finally {
                try {
                    流.close();
                } catch (Throwable 忽略) {
                    // 关闭失败忽略
                }
            }
        });
        线程.setDaemon(true);
        return 线程;
    }

    @Override
    public String 状态说明() {
        try {
            if (!已安装(上下文)) {
                return "未安装 Shizuku";
            }
            if (!Shizuku.pingBinder()) {
                return "Shizuku 服务没有运行，请先在 Shizuku 应用里启动服务";
            }
            if (Shizuku.isPreV11()) {
                return "Shizuku 版本过低，请升级到 12 以上";
            }
            if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                return "已获得 Shizuku 授权";
            }
            return "还没授权，点下面的按钮授权一次就行";
        } catch (Throwable 异常) {
            return "Shizuku 状态未知：" + 异常.getMessage();
        }
    }

    public static boolean 已安装(Context 上下文) {
        if (上下文 == null) {
            return false;
        }
        try {
            上下文.getPackageManager().getPackageInfo("moe.shizuku.privileged.api", 0);
            return true;
        } catch (Throwable 忽略) {
            return false;
        }
    }

    /** @return 是否真的弹出了授权请求 */
    public static boolean 请求授权() {
        try {
            if (!Shizuku.pingBinder()) {
                return false;
            }
            if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                return true;
            }
            Shizuku.requestPermission(授权请求码);
            return true;
        } catch (Throwable 异常) {
            return false;
        }
    }

    private Context 上下文;

    public void 绑定上下文(Context 上下文) {
        this.上下文 = 上下文;
    }
}
