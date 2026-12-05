package com.jianji.permissionlens.服务;

import android.content.Context;
import android.graphics.PixelFormat;
import android.os.Build;
import android.provider.Settings;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;

import com.jianji.permissionlens.R;

/** 系统悬浮窗：显示最近一次权限使用，可拖拽、可折叠成小球。 */
public class 悬浮窗管理器 {

    private final Context 上下文;
    private final WindowManager 窗口管理;
    private View 根视图;
    private View 卡片;
    private View 小球;
    private TextView 应用文本;
    private TextView 权限文本;
    private TextView 标签文本;
    private WindowManager.LayoutParams 参数;
    private boolean 已添加;
    private boolean 折叠;

    private float 按下X;
    private float 按下Y;
    private int 起始X;
    private int 起始Y;
    private boolean 移动过;

    public 悬浮窗管理器(Context 上下文) {
        this.上下文 = 上下文.getApplicationContext();
        窗口管理 = (WindowManager) this.上下文.getSystemService(Context.WINDOW_SERVICE);
    }

    public boolean 可以显示() {
        return Settings.canDrawOverlays(上下文);
    }

    public boolean 显示() {
        if (已添加) {
            return true;
        }
        if (!可以显示() || 窗口管理 == null) {
            return false;
        }
        try {
            // 服务本身的 Context 没有 Material3 主题，直接用会解析不到属性导致崩溃
            android.view.ContextThemeWrapper 带主题 =
                    new android.view.ContextThemeWrapper(上下文, R.style.主题_权限鉴视);
            根视图 = LayoutInflater.from(带主题).inflate(R.layout.overlay_card, null);
            卡片 = 根视图.findViewById(R.id.overlay_card_panel);
            小球 = 根视图.findViewById(R.id.overlay_ball);
            应用文本 = 根视图.findViewById(R.id.overlay_app);
            权限文本 = 根视图.findViewById(R.id.overlay_perm);
            标签文本 = 根视图.findViewById(R.id.overlay_tag);
            应用文本.setText("等待权限事件");
            权限文本.setText("—");
            标签文本.setText("监控中");

            卡片.setOnTouchListener(this::处理触摸);
            小球.setOnTouchListener(this::处理触摸);
            小球.setOnClickListener(视图 -> 展开());

            参数 = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                            ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                            : WindowManager.LayoutParams.TYPE_PHONE,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                            | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                    PixelFormat.TRANSLUCENT);
            参数.gravity = Gravity.TOP | Gravity.START;
            参数.x = 界面边距();
            // 往下放一点，别压住状态栏和页面标题
            参数.y = 界面边距() * 8;

            窗口管理.addView(根视图, 参数);
            已添加 = true;
            return true;
        } catch (Throwable 异常) {
            根视图 = null;
            已添加 = false;
            return false;
        }
    }

    private int 界面边距() {
        return Math.round(12 * 上下文.getResources().getDisplayMetrics().density);
    }

    public void 更新(String 应用名, String 权限名, String 前后台, String 结果) {
        更新三行(应用名, 权限名, 前后台 + " · " + 结果);
    }

    /** 直接指定第三行文字，例如“当前应用”“监控中”。 */
    public void 更新(String 应用名, String 权限名, String 标签) {
        更新三行(应用名, 权限名, 标签);
    }

    private void 更新三行(String 应用名, String 权限名, String 标签) {
        if (!已添加 || 根视图 == null) {
            return;
        }
        根视图.post(() -> {
            if (应用文本 != null) {
                应用文本.setText(应用名);
            }
            if (权限文本 != null) {
                权限文本.setText(权限名);
            }
            if (标签文本 != null) {
                标签文本.setText(标签);
            }
        });
    }

    private void 折叠() {
        if (卡片 == null || 小球 == null) {
            return;
        }
        折叠 = true;
        卡片.setVisibility(View.GONE);
        小球.setVisibility(View.VISIBLE);
        小球.setScaleX(0.8f);
        小球.setScaleY(0.8f);
        小球.animate().scaleX(1f).scaleY(1f).setDuration(180).start();
    }

    private void 展开() {
        if (卡片 == null || 小球 == null) {
            return;
        }
        折叠 = false;
        小球.setVisibility(View.GONE);
        卡片.setVisibility(View.VISIBLE);
        卡片.setAlpha(0f);
        卡片.setTranslationY(界面边距());
        卡片.animate().alpha(1f).translationY(0f).setDuration(180).start();
    }

    private boolean 处理触摸(View 视图, MotionEvent 事件) {
        if (参数 == null) {
            return false;
        }
        switch (事件.getAction()) {
            case MotionEvent.ACTION_DOWN:
                按下X = 事件.getRawX();
                按下Y = 事件.getRawY();
                起始X = 参数.x;
                起始Y = 参数.y;
                移动过 = false;
                return true;
            case MotionEvent.ACTION_MOVE:
                int 偏移X = (int) (事件.getRawX() - 按下X);
                int 偏移Y = (int) (事件.getRawY() - 按下Y);
                if (Math.abs(偏移X) > 8 || Math.abs(偏移Y) > 8) {
                    移动过 = true;
                }
                参数.x = 起始X + 偏移X;
                参数.y = 起始Y + 偏移Y;
                try {
                    窗口管理.updateViewLayout(根视图, 参数);
                } catch (Throwable 忽略) {
                    // 视图已被移除时忽略
                }
                return true;
            case MotionEvent.ACTION_UP:
                if (!移动过) {
                    if (视图 == 卡片 && !折叠) {
                        折叠();
                    } else if (视图 == 小球 && 折叠) {
                        展开();
                    }
                }
                return true;
            default:
                return false;
        }
    }

    public void 移除() {
        if (!已添加 || 根视图 == null || 窗口管理 == null) {
            return;
        }
        try {
            窗口管理.removeView(根视图);
        } catch (Throwable 忽略) {
            // 已被系统移除时忽略
        }
        根视图 = null;
        已添加 = false;
    }
}
