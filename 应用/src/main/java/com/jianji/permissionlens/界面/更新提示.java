package com.jianji.permissionlens.界面;

import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageInfo;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.jianji.permissionlens.R;
import com.jianji.permissionlens.工具.偏好;
import com.jianji.permissionlens.更新.更新信息;
import com.jianji.permissionlens.更新.更新下载器;
import com.jianji.permissionlens.更新.更新安装器;
import com.jianji.permissionlens.更新.更新检查器;

import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 在线更新的全部界面流程：查一下 → 问一句 → 在应用里下载 → 交给系统装。
 *
 * 三步都在本应用里完成，不跳浏览器、不引导用户去仓库翻包。
 * 唯一需要离开一次的地方是「安装未知应用」的系统开关，那是 Android 8 以后装 APK 的硬性前提，
 * 授权一次之后每个版本都不再问。
 */
public class 更新提示 {

    public interface 状态监听 {
        /** 给设置页那行副标题用；有新版时 有新版 为 true。 */
        void 状态(String 文案, boolean 有新版);
    }

    private static final ExecutorService 后台 = Executors.newSingleThreadExecutor();
    private static final Handler 主线程 = new Handler(Looper.getMainLooper());
    private static volatile boolean 检查中;
    private static volatile boolean 下载中;
    /** 这一次启动里有没有已经拉过安装器：拉过就不再重复弹，免得从授权页回来时来回跳。 */
    private static volatile boolean 安装已发起;
    private static final AtomicBoolean 取消下载 = new AtomicBoolean(false);

    /** 排障用：把接口地址换成别的地方（默认官方仓库，正常途径不会改）。 */
    private static volatile String 地址覆盖;

    private 更新提示() {
    }

    public static boolean 正在检查() {
        return 检查中;
    }

    public static boolean 正在下载() {
        return 下载中;
    }

    public static boolean 已发起安装() {
        return 安装已发起;
    }

    /**
     * 从系统页面回来时对一次账：装成功了就把缓存清掉，
     * 没装成（还停在授权页）就保留着等下一次。
     */
    public static void 核对安装结果(Context 上下文) {
        String 路径 = 偏好.待安装包();
        if (路径 == null || 路径.isEmpty()) {
            安装已发起 = false;
            return;
        }
        File 包 = new File(路径);
        if (!包.exists() || 包.length() == 0) {
            偏好.设待安装包("");
            安装已发起 = false;
            return;
        }
        String 已装 = 当前版本名(上下文);
        String 目标 = 文件名里的版本(包.getName());
        if (!目标.isEmpty() && 更新检查器.比较版本(已装, 目标) >= 0) {
            // 已经装上新版本了，缓存里那个包没用了
            更新安装器.清理(包);
            偏好.设待安装包("");
            安装已发起 = false;
        }
    }

    private static String 文件名里的版本(String 文件名) {
        if (文件名 == null || !文件名.contains("-")) {
            return "";
        }
        String 段 = 文件名.substring(文件名.indexOf('-') + 1);
        return 段.endsWith(".apk") ? 段.substring(0, 段.length() - 4) : 段;
    }

    public static void 设地址覆盖(String 地址) {
        地址覆盖 = (地址 == null || 地址.trim().isEmpty()) ? null : 地址.trim();
    }

    public static String 当前版本名(Context 上下文) {
        try {
            PackageInfo 信息 = 上下文.getPackageManager()
                    .getPackageInfo(上下文.getPackageName(), 0);
            return 信息.versionName == null ? "" : 信息.versionName;
        } catch (Throwable 异常) {
            return "";
        }
    }

    /**
     * 查一次。自动模式（启动时）失败静默、且用户点过「以后再说」的版本不再打扰；
     * 手动模式一定会给一个结果。
     */
    public static void 检查(Activity 界面, boolean 自动, 状态监听 监听) {
        if (界面 == null || 界面.isDestroyed()) {
            return;
        }
        if (检查中 || 下载中) {
            if (!自动 && 监听 != null) {
                监听.状态(下载中 ? "正在下载，稍等一下" : "正在检查…", false);
            }
            return;
        }
        检查中 = true;
        if (!自动 && 监听 != null) {
            监听.状态("正在检查…", false);
        }
        final Activity 界面引用 = 界面;
        final boolean 自动模式 = 自动;
        final 状态监听 回调 = 监听;
        final String 当前 = 当前版本名(界面);
        后台.execute(() -> {
            更新信息 读到 = null;
            String 错误 = null;
            try {
                读到 = 更新检查器.检查(当前, 地址覆盖);
            } catch (Throwable 异常) {
                错误 = 异常.getMessage() == null ? "网络不可用" : 异常.getMessage();
            }
            final 更新信息 结果 = 读到;
            final String 失败 = 错误;
            主线程.post(() -> 收结果(界面引用, 自动模式, 回调, 当前, 结果, 失败));
        });
    }

    /** 检查结果回到主线程之后的处理。拆成单独方法，免得嵌套 lambda 太长。 */
    private static void 收结果(Activity 界面, boolean 自动, 状态监听 监听,
                               String 当前, 更新信息 结果, String 失败) {
        检查中 = false;
        if (界面.isDestroyed() || 界面.isFinishing()) {
            return;
        }
        if (结果 != null) {
            偏好.设上次查更新(System.currentTimeMillis());
        }
        if (失败 != null || 结果 == null) {
            if (监听 != null) {
                监听.状态("检查更新失败，点这里重试", false);
            }
            if (!自动) {
                提示检查失败(界面);
            }
            return;
        }
        if (监听 != null) {
            监听.状态(结果.有新版本 ? "发现新版本 " + 结果.版本名 : "已是最新版本 " + 当前,
                    结果.有新版本);
        }
        if (结果.有新版本) {
            if (自动 && 结果.版本名.equals(偏好.跳过的版本())) {
                return;
            }
            询问是否更新(界面, 结果);
            return;
        }
        if (!自动) {
            // 已经是最新时，把上次没装成留下的残留一起清掉
            更新安装器.清理(新包所在(界面, 结果));
            更新安装器.清空缓存(界面);
            new MaterialAlertDialogBuilder(界面, R.style.主题_对话框)
                    .setTitle("已是最新版本")
                    .setMessage("当前安装的是 " + 当前 + "，GitHub 上没有更新的发布。")
                    .setPositiveButton("知道了", null)
                    .show();
        }
    }

    private static void 提示检查失败(Activity 界面) {
        new MaterialAlertDialogBuilder(界面, R.style.主题_对话框)
                .setTitle("没连上 GitHub")
                .setMessage("检查更新需要访问 api.github.com。\n"
                        + "请确认手机能正常上网（有些网络会屏蔽 GitHub），然后再点一次。\n"
                        + "本应用除了这一步之外不联网。")
                .setPositiveButton("知道了", null)
                .show();
    }

    private static void 询问是否更新(Activity 界面, 更新信息 信息) {
         String 正文 = 信息.摘要();
        String 说明 = 短说明(信息.说明);
        if (!说明.isEmpty()) {
            正文 += "\n\n" + 说明;
        }
        if (信息.下载地址.isEmpty()) {
            正文 += "\n\n这次发布没有附 APK 安装包，需要到仓库页面手动下载。";
        }
        MaterialAlertDialogBuilder 对话框 = new MaterialAlertDialogBuilder(界面, R.style.主题_对话框)
                .setTitle("发现新版本 " + 信息.版本名)
                .setMessage(正文)
                .setNegativeButton("以后再说", (对话, 序号) -> 偏好.设跳过版本(信息.版本名));
        if (!信息.下载地址.isEmpty()) {
            对话框.setPositiveButton("下载并安装", (对话, 序号) -> 开始下载(界面, 信息));
        } else {
            对话框.setPositiveButton("知道了", null);
        }
        对话框.show();
    }

    /** 发布说明只取开头一段，剩下的留给仓库页面，弹窗里不该出现一屏 Markdown。 */
    private static String 短说明(String 原文) {
        if (原文 == null || 原文.trim().isEmpty()) {
            return "";
        }
        String 干净 = 原文.replace("\r", "")
                .replaceAll("(?m)^#{1,6}\\s*", "")
                .replaceAll("\\*\\*|`", "")
                .replaceAll("(?m)^[-*]\\s+", "· ")
                .trim();
        if (干净.length() > 320) {
            干净 = 干净.substring(0, 320) + "…";
        }
        return 干净;
    }

    private static File 新包所在(Context 上下文, 更新信息 信息) {
        return 更新下载器.目标文件(上下文, 信息);
    }

    /** 应用内下载：进度条 + 取消，下完直接进安装。 */
    public static void 开始下载(Activity 界面, 更新信息 信息) {
        if (界面 == null || 界面.isDestroyed() || 下载中) {
            return;
        }
        下载中 = true;
        取消下载.set(false);
        View 视图 = LayoutInflater.from(界面).inflate(R.layout.dialog_update_progress, null);
        TextView 百分比 = 视图.findViewById(R.id.dlg_update_percent);
        ProgressBar 进度条 = 视图.findViewById(R.id.dlg_update_bar);
        TextView 体积 = 视图.findViewById(R.id.dlg_update_size);
        AlertDialog 对话框 = new MaterialAlertDialogBuilder(界面, R.style.主题_对话框)
                .setTitle("正在下载 " + 信息.版本名)
                .setView(视图)
                .setNegativeButton("取消", (对话, 序号) -> {
                    取消下载.set(true);
                    下载中 = false;
                })
                .setCancelable(false)
                .create();
        对话框.show();

        后台.execute(() -> {
            File 包 = null;
            String 错误 = null;
            try {
                包 = 更新下载器.下载(界面.getApplicationContext(), 信息, (已, 总) -> {
                    if (取消下载.get()) {
                        throw new RuntimeException("用户取消");
                    }
                    主线程.post(() -> {
                        if (界面.isDestroyed() || !对话框.isShowing()) {
                            return;
                        }
                        if (总 > 0) {
                            int 百分比值 = (int) (已 * 100 / 总);
                            进度条.setProgress(百分比值);
                            百分比.setText(百分比值 + "%");
                            体积.setText(体积文案(已) + " / " + 体积文案(总));
                        } else {
                            百分比.setText("下载中…");
                            体积.setText(体积文案(已));
                        }
                    });
                });
            } catch (Throwable 异常) {
                错误 = 异常.getMessage() == null ? "下载失败" : 异常.getMessage();
            }
            final File 结果 = 包;
            final String 失败 = 错误;
            主线程.post(() -> {
                下载中 = false;
                try {
                    对话框.dismiss();
                } catch (Throwable 忽略) {
                }
                if (界面.isDestroyed() || 界面.isFinishing()) {
                    return;
                }
                if (失败 != null || 结果 == null) {
                    if (!取消下载.get()) {
                        new MaterialAlertDialogBuilder(界面, R.style.主题_对话框)
                                .setTitle("下载没有完成")
                                .setMessage("原因：" + (失败 == null ? "未知" : 失败)
                                        + "\n可以等网络稳定后再点一次「检查更新」。")
                                .setPositiveButton("知道了", null)
                                .show();
                    }
                    return;
                }
                偏好.设待安装包(结果.getAbsolutePath());
                继续安装(界面);
            });
        });
    }

    /**
     * 拿到已经下好的包就装。缺「安装未知应用」授权时引导一次，
     * 用户回到本应用后会自动接着装（见 设置页.onResume）。
     */
    public static void 继续安装(Activity 界面) {
        String 路径 = 偏好.待安装包();
        if (路径 == null || 路径.isEmpty()) {
            return;
        }
        File 包 = new File(路径);
        if (!包.exists() || 包.length() == 0) {
            偏好.设待安装包("");
            return;
        }
        if (!更新安装器.可安装(界面)) {
            new MaterialAlertDialogBuilder(界面, R.style.主题_对话框)
                    .setTitle("还差最后一步")
                    .setMessage("Android 要求先允许「权限鉴视」安装应用。\n"
                            + "点「去允许」把开关打开，回来就会自动装上——只这一次，以后每个版本都不用再点。")
                    .setNegativeButton("稍后", null)
                    .setPositiveButton("去允许", (对话, 序号) -> 更新安装器.去授权(界面))
                    .show();
            return;
        }
        if (!更新安装器.安装(界面, 包)) {
            new MaterialAlertDialogBuilder(界面, R.style.主题_对话框)
                    .setTitle("没能打开安装器")
                    .setMessage("系统里没有能处理 APK 的应用，或是被安全策略拦住了。安装包已保存在应用缓存里：\n" + 路径)
                    .setPositiveButton("知道了", null)
                    .show();
            return;
        }
        // 安装器已经接管。路径先留着：用户取消安装、或从授权页回来时还要靠它续装
        安装已发起 = true;
    }

    static String 体积文案(long 字节) {
        if (字节 >= 1024L * 1024L) {
            return String.format(java.util.Locale.CHINA, "%.1f MB", 字节 / (1024.0 * 1024.0));
        }
        return String.format(java.util.Locale.CHINA, "%.0f KB", 字节 / 1024.0);
    }
}
