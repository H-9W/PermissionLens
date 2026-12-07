package com.jianji.permissionlens.更新;

import android.content.Context;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** 把新版本的 APK 下到应用私有缓存里，下载完再交给系统安装器。 */
public class 更新下载器 {

    public interface 进度回调 {
        /** 长度未知时 总 为 -1。 */
        void 进度(long 已下载, long 总长度);
    }

    private 更新下载器() {
    }

    public static File 目标文件(Context 上下文, 更新信息 信息) {
        File 目录 = new File(上下文.getCacheDir(), "更新");
        if (!目录.exists() && !目录.mkdirs()) {
            return null;
        }
        String 名字 = "权限鉴视-" + (信息.版本名.isEmpty() ? "latest" : 信息.版本名) + ".apk";
        return new File(目录, 名字);
    }

    /**
     * 同步下载，调用方放在后台线程。返回下载好的文件；失败抛异常。
     * 先写 .part 再改名，避免中断留下半个 APK 被当成完整包。
     */
    public static File 下载(Context 上下文, 更新信息 信息, 进度回调 回调) throws Exception {
        if (信息 == null || 信息.下载地址 == null || 信息.下载地址.isEmpty()) {
            throw new IOException("发布里没有 APK 附件");
        }
        File 目标 = 目标文件(上下文, 信息);
        if (目标 == null) {
            throw new IOException("缓存目录不可写");
        }
        if (目标.exists() && 目标.length() > 0 && 信息.体积 > 0 && 目标.length() == 信息.体积) {
            // 上次已经下完但没装成，直接复用
            if (回调 != null) {
                回调.进度(目标.length(), 目标.length());
            }
            return 目标;
        }
        File 临时 = new File(目标.getAbsolutePath() + ".part");
        try {
            下载到(信息.下载地址, 临时, 回调);
        } catch (Exception 异常) {
            // 下到一半断了（取消 / 断网）：把残留删掉，别在缓存里留半个 APK
            if (临时.exists()) {
                临时.delete();
            }
            throw 异常;
        }
        if (目标.exists() && !目标.delete()) {
            throw new IOException("旧文件删不掉");
        }
        if (!临时.renameTo(目标)) {
            throw new IOException("下载完的文件改名失败");
        }
        return 目标;
    }

    private static void 下载到(String 地址, File 文件, 进度回调 回调) throws Exception {
        String 当前 = 地址;
        for (int 重定向 = 0; 重定向 < 5; 重定向++) {
            HttpURLConnection 连接 = (HttpURLConnection) new URL(当前).openConnection();
            连接.setConnectTimeout(8000);
            连接.setReadTimeout(15000);
            连接.setRequestProperty("User-Agent", "PermissionLens-update-check");
            连接.setInstanceFollowRedirects(false);
            try {
                int 状态 = 连接.getResponseCode();
                if (状态 == 301 || 状态 == 302 || 状态 == 303 || 状态 == 307 || 状态 == 308) {
                    String 下一个 = 连接.getHeaderField("Location");
                    if (下一个 == null || 下一个.isEmpty()) {
                        throw new IOException("重定向没有目标地址");
                    }
                    当前 = 下一个.startsWith("http") ? 下一个 : new URL(new URL(当前), 下一个).toString();
                    continue;
                }
                if (状态 != 200) {
                    throw new IOException("下载失败（HTTP " + 状态 + "）");
                }
                long 总 = 连接.getContentLengthLong();
                写文件(连接.getInputStream(), 文件, 总, 回调);
                return;
            } finally {
                连接.disconnect();
            }
        }
        throw new IOException("重定向次数过多");
    }

    private static void 写文件(InputStream 输入, File 文件, long 总, 进度回调 回调) throws Exception {
        try (FileOutputStream 输出 = new FileOutputStream(文件)) {
            byte[] 缓冲 = new byte[16 * 1024];
            long 已下载 = 0;
            int 长度;
            long 上次通知 = 0;
            while ((长度 = 输入.read(缓冲)) > 0) {
                输出.write(缓冲, 0, 长度);
                已下载 += 长度;
                long 现在 = System.currentTimeMillis();
                // 每 200ms 通知一次，别让主线程被百分比刷爆
                if (回调 != null && (现在 - 上次通知 > 200 || 已下载 >= 总)) {
                    上次通知 = 现在;
                    回调.进度(已下载, 总);
                }
            }
            输出.flush();
            if (总 > 0 && 已下载 < 总) {
                throw new IOException("下载不完整");
            }
        }
    }

    static class IOException extends Exception {
        IOException(String 消息) {
            super(消息);
        }
    }
}
