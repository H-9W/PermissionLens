package com.jianji.permissionlens.界面;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.google.android.material.button.MaterialButton;
import com.jianji.permissionlens.R;
import com.jianji.permissionlens.工具.偏好;
import com.jianji.permissionlens.工具.界面工具;

/**
 * 关于页：原生排版，检查更新是这一页里的一块面板。
 *
 * 1.3.3 之前这里是 WebView 加载 assets/about.html；现在改成原生，
 * 检查、下载、进度、安装都在卡里直接跑，不再把状态交给网页。
 */
public class 关于页 extends AppCompatActivity {

    private static final String 仓库地址 = "https://github.com/H-9W/PermissionLens";

    private TextView 版本胶囊;
    private TextView 当前文本;
    private TextView 上次文本;
    private TextView 说明文本;
    private ProgressBar 进度条;
    private MaterialButton 主按钮;

    private final Handler 主线程 = new Handler(Looper.getMainLooper());
    private final Runnable 进度轮询 = new Runnable() {
        @Override
        public void run() {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            同步进度(更新提示.下载进度文案());
            if (更新提示.正在下载()) {
                主线程.postDelayed(this, 800);
            }
        }
    };

    @Override
    protected void onCreate(Bundle 状态) {
        super.onCreate(状态);
        界面工具.开启沉浸式(this);
        setContentView(R.layout.activity_about);

        Toolbar 工具栏 = findViewById(R.id.about_toolbar);
        工具栏.setNavigationOnClickListener(视图 -> finish());
        // 内容在滚动容器里：顶部让状态栏，底部让手势条，再多留一点呼吸
        界面工具.留出系统栏(findViewById(R.id.about_root), true, true, 界面工具.转像素(this, 12));

        版本胶囊 = findViewById(R.id.about_version_badge);
        当前文本 = findViewById(R.id.about_current);
        上次文本 = findViewById(R.id.about_last_check);
        说明文本 = findViewById(R.id.about_update_hint);
        进度条 = findViewById(R.id.about_update_progress);
        主按钮 = findViewById(R.id.about_update_action);

        String 版本 = 更新提示.当前版本名(this);
        TextView 版本行 = findViewById(R.id.about_version);
        if (版本行 != null) {
            版本行.setText("v" + 版本 + " · 2026-12-07");
        }
        if (当前文本 != null) {
            当前文本.setText("当前版本 v" + 版本);
        }
        刷新上次检查();

        if (主按钮 != null) {
            主按钮.setOnClickListener(视图 -> 点更新());
        }
        View 更新卡 = findViewById(R.id.about_update_card);
        if (更新卡 != null) {
            更新卡.setOnClickListener(视图 -> 点更新());
        }
        View 仓库 = findViewById(R.id.about_github);
        if (仓库 != null) {
            仓库.setOnClickListener(视图 -> 打开(仓库地址));
        }
        View 发布页 = findViewById(R.id.about_release_page);
        if (发布页 != null) {
            发布页.setOnClickListener(视图 -> 打开(仓库地址 + "/releases/latest"));
        }
        if (版本胶囊 != null) {
            版本胶囊.setText("待检查");
            版本胶囊.setTextColor(getColor(R.color.文本次级));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        刷新上次检查();
        // 从系统安装页/授权页回来，状态可能已经变了
        同步进度(更新提示.下载进度文案());
        主线程.removeCallbacks(进度轮询);
        if (更新提示.正在下载()) {
            主线程.postDelayed(进度轮询, 800);
        }
    }

    @Override
    protected void onDestroy() {
        主线程.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    private void 刷新上次检查() {
        if (上次文本 == null) {
            return;
        }
        上次文本.setText(多久前(偏好.上次查更新()));
    }

    private String 多久前(long 时刻) {
        if (时刻 <= 0) {
            return "还没检查过";
        }
        long 差 = System.currentTimeMillis() - 时刻;
        if (差 < 0) {
            return "刚刚检查过";
        }
        if (差 < 60_000L) {
            return "刚刚检查过";
        }
        if (差 < 3_600_000L) {
            return (差 / 60_000L) + " 分钟前检查过";
        }
        if (差 < 86_400_000L) {
            return (差 / 3_600_000L) + " 小时前检查过";
        }
        return (差 / 86_400_000L) + " 天前检查过";
    }

    /** 和设置页同一套判断：下载中→把进度框摆回来；下好了→接着装；否则联网查一次。 */
    private void 点更新() {
        if (更新提示.正在下载()) {
            if (!更新提示.恢复下载界面(this)) {
                界面工具.提示(this, "新版本正在下载，稍等一下");
            }
            return;
        }
        if (!偏好.待安装包().isEmpty()) {
            更新提示.核对安装结果(this);
            if (!偏好.待安装包().isEmpty()) {
                更新提示.继续安装(this);
                return;
            }
        }
        if (更新提示.正在检查()) {
            界面工具.提示(this, "正在检查，稍等一下");
            return;
        }
        写状态("正在检查…", false);
        更新提示.检查(this, false, this::写状态);
    }

    private void 写状态(String 文案, boolean 有新版) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        if (说明文本 != null) {
            说明文本.setText(文案);
        }
        if (版本胶囊 != null) {
            版本胶囊.setText(有新版 ? "有新版本" : "已是最新");
            版本胶囊.setTextColor(getColor(有新版 ? R.color.强调色 : R.color.品牌色深));
        }
        if (主按钮 != null) {
            主按钮.setText(有新版 ? "下载并安装" : "检查更新");
        }
        刷新上次检查();
        同步进度(文案);
    }

    /** 进度条只在下载时出现；百分比从文案里抠。 */
    private void 同步进度(String 文案) {
        if (进度条 == null) {
            return;
        }
        if (文案 == null || !文案.contains("下载")) {
            进度条.setVisibility(View.GONE);
            return;
        }
        int 百分 = -1;
        try {
            java.util.regex.Matcher 匹配 = java.util.regex.Pattern
                    .compile("(\\d+)\\s*%").matcher(文案);
            if (匹配.find()) {
                百分 = Integer.parseInt(匹配.group(1));
            }
        } catch (Throwable 忽略) {
            百分 = -1;
        }
        进度条.setVisibility(View.VISIBLE);
        if (百分 >= 0) {
            进度条.setIndeterminate(false);
            进度条.setProgress(Math.min(100, 百分));
        } else {
            进度条.setIndeterminate(true);
        }
        if (主按钮 != null && 更新提示.正在下载()) {
            主按钮.setText("查看下载进度");
        }
    }

    private void 打开(String 地址) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(地址)));
        } catch (Throwable 异常) {
            界面工具.提示(this, "手机上没有能打开网页的应用");
        }
    }
}
