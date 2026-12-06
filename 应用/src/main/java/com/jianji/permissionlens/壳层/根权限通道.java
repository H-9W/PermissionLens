package com.jianji.permissionlens.壳层;

import java.io.File;

/** 根权限通道：通过 su 以 uid=0 执行命令。 */
public class 根权限通道 implements 通道接口 {

    private static final long 成功缓存毫秒 = 10 * 60_000L;
    private static final long 失败缓存毫秒 = 2_000L;
    private static final String[] 绝对路径 = {
            "/system/bin/su", "/system/xbin/su", "/sbin/su", "/debug_ramdisk/su", "/su/bin/su"
    };

    private volatile Boolean 可用缓存;
    private volatile long 上次检测时间;
    private volatile long 上次检测耗时;
    private volatile boolean 上次检测超时;

    @Override
    public String 名称() {
        return "Root";
    }

    @Override
    public synchronized boolean 是否可用() {
        Boolean 缓存 = 可用缓存;
        long 有效期 = (缓存 != null && 缓存) ? 成功缓存毫秒 : 失败缓存毫秒;
        if (缓存 != null && System.currentTimeMillis() - 上次检测时间 < 有效期) {
            return 缓存;
        }
        执行结果 结果 = 执行("id", 8000);
        boolean 可用 = 结果.成功()
                && 结果.标准输出 != null
                && 结果.标准输出.contains("uid=0");
        if (!可用 && 结果.已超时) {
            // 超时常见于授权弹窗还没点，再给一次机会，避免把“等待授权”误判成“没有授权”
            结果 = 执行("id", 8000);
            可用 = 结果.成功()
                    && 结果.标准输出 != null
                    && 结果.标准输出.contains("uid=0");
        }
        上次检测超时 = 结果.已超时;
        可用缓存 = 可用;
        上次检测时间 = System.currentTimeMillis();
        上次检测耗时 = 结果.耗时毫秒;
        return 可用;
    }

    /** 只读缓存，不做任何探测，供界面即时判断用。 */
    public boolean 缓存可用() {
        return 可用缓存 != null && 可用缓存;
    }

    @Override
    public 执行结果 执行(String 命令, int 超时毫秒) {
        // 先走常驻会话：一个 su 进程一直挂着，授权只问一次，之后不再弹窗。
        // 注意不要先用 在运行() 判断再决定走不走会话，那样第一次会白白新起一个 su 进程，又弹一次授权。
        常驻根会话 会话 = 常驻根会话.获取();
        执行结果 会话结果 = 会话.执行(命令, Math.max(超时毫秒, 12_000));
        if (!需要重建会话(会话结果)) {
            return 会话结果;
        }
        会话.重置();
        执行结果 重试 = 会话.执行(命令, Math.max(超时毫秒, 16_000));
        if (!需要重建会话(重试)) {
            return 重试;
        }
        // 会话确实建不起来（例如没有 su 可执行文件），才退回一次性调用
        执行结果 结果 = 进程执行器.执行(new String[]{"su", "-c", 命令}, 超时毫秒);
        if (!需要换路径重试(结果)) {
            return 结果;
        }
        for (String 路径 : 绝对路径) {
            if (!new File(路径).exists()) {
                continue;
            }
            执行结果 备用 = 进程执行器.执行(new String[]{路径, "-c", 命令}, 超时毫秒);
            if (!需要换路径重试(备用)) {
                return 备用;
            }
        }
        return 重试;
    }

    /** 会话本身坏了（超时、进程没了）才重建；命令返回非零是正常结果，不用重来。 */
    private boolean 需要重建会话(执行结果 结果) {
        if (结果 == null) {
            return true;
        }
        if (结果.已超时) {
            return true;
        }
        String 错误 = 结果.错误输出 == null ? "" : 结果.错误输出;
        return 结果.返回码 == -1
                || 错误.contains("root 会话没有起来")
                || 错误.contains("Broken pipe");
    }

    /** su 不存在时才换路径重试；被拒绝（Permission denied）属于真实结果。 */
    private boolean 需要换路径重试(执行结果 结果) {
        if (结果 == null) {
            return true;
        }
        if (结果.成功()) {
            return false;
        }
        String 错误 = 结果.错误输出 == null ? "" : 结果.错误输出;
        return 结果.返回码 == 127
                || 错误.contains("No such file")
                || 错误.contains("not found")
                || 错误.contains("Cannot run program");
    }

    @Override
    public String 状态说明() {
        if (缓存可用()) {
            return "已获得 Root 权限";
        }
        if (!存在su文件()) {
            return "设备上没有 su，无法使用 Root（可改用 Shizuku）";
        }
        if (上次检测超时) {
            return "还在等 Root 管理器授权：弹窗里请选「始终允许」，之后本应用不会再弹";
        }
        if (可用缓存 != null && !可用缓存) {
            return "su 存在但没有拿到 root（可能在 Root 管理器里被拒绝）";
        }
        return "尚未检测，点“检测授权”即可";
    }

    public static boolean 存在su文件() {
        try {
            if (new File("/system/bin/su").exists() || new File("/system/xbin/su").exists()) {
                return true;
            }
            for (String 路径 : 绝对路径) {
                if (new File(路径).exists()) {
                    return true;
                }
            }
        } catch (Throwable 忽略) {
            // 读取失败按不存在处理
        }
        return false;
    }

    public long 上次耗时() {
        return 上次检测耗时;
    }

    public void 清除缓存() {
        可用缓存 = null;
        上次检测时间 = 0;
    }

    /** 记录一次外部已知的成功（例如命令刚执行成功），减少重复探测。 */
    public void 标记可用() {
        可用缓存 = true;
        上次检测时间 = System.currentTimeMillis();
    }
}
