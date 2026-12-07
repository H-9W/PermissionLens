package com.jianji.permissionlens.工具;

import android.app.Activity;
import android.content.Context;
import android.content.res.Configuration;
import android.os.Build;
import android.view.View;
import android.view.Window;
import android.widget.Toast;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

/** 界面小工具：尺寸换算、系统栏内边距、提示。 */
public class 界面工具 {

    private 界面工具() {
    }

    public static int 转像素(Context 上下文, float dp) {
        return Math.round(上下文.getResources().getDisplayMetrics().density * dp);
    }

    /** 开启沉浸式：内容延伸到状态栏与手势条下方，由各页面自己补内边距。 */
    public static void 开启沉浸式(Activity 界面) {
        if (界面 == null) {
            return;
        }
        Window 窗口 = 界面.getWindow();
        WindowCompat.setDecorFitsSystemWindows(窗口, false);
        // ColorOS 上只靠 setDecorFitsSystemWindows 有时窗口还是被手势条截掉一截，
        // 那一条会被系统自己刷成浅白，看着就是“进应用先出来一块白”。
        // 这里再用旧 flag 把布局强制铺到导航栏底下，手势条区域画的就是页面底色。
        try {
            窗口.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        } catch (Throwable 忽略) {
            // 个别系统不认，忽略
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                窗口.setStatusBarContrastEnforced(false);
                窗口.setNavigationBarContrastEnforced(false);
            }
        } catch (Throwable 忽略) {
            // 个别系统不支持，忽略即可
        }
        WindowInsetsControllerCompat 控制器 = WindowCompat.getInsetsController(窗口, 窗口.getDecorView());
        if (控制器 != null) {
            boolean 深色 = 是深色(界面);
            控制器.setAppearanceLightStatusBars(!深色);
            控制器.setAppearanceLightNavigationBars(!深色);
        }
    }

    private static boolean 是深色(Context 上下文) {
        int 模式 = 上下文.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK;
        return 模式 == Configuration.UI_MODE_NIGHT_YES;
    }

    /**
     * 为状态栏与手势导航条留出空间。同一个视图只注册一次监听，重复调用以最后一次为准。
     *
     * @param 附加底部 额外的底部留白（像素），用于给手势条再垫一点距离
     */
    public static void 留出系统栏(final View 视图, final boolean 留顶部,
                               final boolean 留底部, final int 附加底部) {
        if (视图 == null) {
            return;
        }
        final int 原始左 = 视图.getPaddingLeft();
        final int 原始顶 = 视图.getPaddingTop();
        final int 原始右 = 视图.getPaddingRight();
        final int 原始底 = 视图.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(视图, (目标, 内建) -> {
            Insets 系统栏 = 内建.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            目标.setPadding(原始左,
                    原始顶 + (留顶部 ? 系统栏.top : 0),
                    原始右,
                    原始底 + (留底部 ? 系统栏.bottom : 0) + (留底部 ? 附加底部 : 0));
            return 内建;
        });
        ViewCompat.requestApplyInsets(视图);
    }

    /** 兼容旧调用。 */
    public static void 适配系统栏(View 根视图, boolean 留顶部, boolean 留底部) {
        留出系统栏(根视图, 留顶部, 留底部, 0);
    }

    public static void 提示(Context 上下文, String 文本) {
        if (上下文 == null) {
            return;
        }
        Toast.makeText(上下文, 文本, Toast.LENGTH_SHORT).show();
    }
}
