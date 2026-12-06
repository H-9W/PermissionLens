package com.jianji.permissionlens.服务;

import android.content.Context;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;

import com.jianji.permissionlens.R;

/** 系统悬浮窗：半透明卡片，显示当前应用的权限使用，可拖拽，安静 5 秒自动收成小球。 */
public class 悬浮窗管理器 {

    /** 展开后多久自动收起，避免一直挡着屏幕。 */
    private static final long 自动收起毫秒 = 5000L;

    private final Context 上下文;
    private final WindowManager 窗口管理;
    private final Handler 主线程 = new Handler(Looper.getMainLooper());
    private final Runnable 自动收起任务 = this::折叠;
    private View 根视图;
    private View 卡片;
    private View 小球;
    private TextView 应用文本;
    private TextView 权限文本;
    private TextView 标签文本;
    private TextView 时间文本;
    private View 圆点;
    private WindowManager.LayoutParams 参数;
    private boolean 已添加;
    private boolean 折叠;

    /** 位置存在这里，下次打开还在原地。 */
    private static final String 位置存档 = "悬浮窗位置";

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
            时间文本 = 根视图.findViewById(R.id.overlay_time);
            圆点 = 根视图.findViewById(R.id.overlay_dot);
            应用文本.setText("等待权限事件");
            权限文本.setText("—");
            标签文本.setText("监控中");
            if (时间文本 != null) {
                时间文本.setText("刚刚");
            }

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
            // 上次挪到哪儿就还放哪儿，第一次打开才用默认位置
            android.content.SharedPreferences 存档 =
                    上下文.getSharedPreferences(位置存档, Context.MODE_PRIVATE);
            if (存档.contains("x") && 存档.contains("y")) {
                参数.x = 存档.getInt("x", 界面边距());
                参数.y = 存档.getInt("y", 默认高度());
            } else {
                参数.x = 界面边距();
                // 往下放一点：避开状态栏、页面大标题和搜索框，别一上来就压住文字
                参数.y = 默认高度();
            }

            窗口管理.addView(根视图, 参数);
            已添加 = true;
            // 进场动效：从略小、略低的位置轻轻浮上来，不再“啪”地一下出现
            卡片.setAlpha(0f);
            卡片.setScaleX(0.9f);
            卡片.setScaleY(0.9f);
            卡片.setTranslationY(10 * 上下文.getResources().getDisplayMetrics().density);
            卡片.animate()
                    .alpha(1f).scaleX(1f).scaleY(1f).translationY(0f)
                    .setDuration(240)
                    .setInterpolator(new android.view.animation.DecelerateInterpolator())
                    .start();
            小球.setVisibility(View.GONE);
            // 卡片先亮 5 秒打个招呼，然后自动收成小球，不长期占屏
            重置自动收起();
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

    private int 默认高度() {
        return Math.round(上下文.getResources().getDisplayMetrics().heightPixels * 0.28f);
    }

    /** 卡片实际多宽多高，缩放、字重变了也能算对，不再拿写死的数字去顶。 */
    private int 当前宽() {
        if (根视图 == null) {
            return Math.round(222 * 上下文.getResources().getDisplayMetrics().density);
        }
        int 宽 = 根视图.getWidth();
        if (宽 <= 0) {
            根视图.measure(View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
            宽 = 根视图.getMeasuredWidth();
        }
        return 宽 > 0 ? 宽 : Math.round(222 * 上下文.getResources().getDisplayMetrics().density);
    }

    private int 当前高() {
        if (根视图 == null) {
            return Math.round(110 * 上下文.getResources().getDisplayMetrics().density);
        }
        int 高 = 根视图.getHeight();
        if (高 <= 0) {
            根视图.measure(View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
            高 = 根视图.getMeasuredHeight();
        }
        return 高 > 0 ? 高 : Math.round(110 * 上下文.getResources().getDisplayMetrics().density);
    }

    /** 松手后吸到最近的左右边，停稳了再把位置记下来。 */
    private void 吸边() {
        if (参数 == null || 窗口管理 == null || 根视图 == null) {
            return;
        }
        int 屏宽 = 上下文.getResources().getDisplayMetrics().widthPixels;
        int 边距 = 界面边距();
        int 宽 = 当前宽();
        int 左边 = 边距;
        int 右边 = Math.max(边距, 屏宽 - 宽 - 边距);
        int 目标 = (参数.x + 宽 / 2) < 屏宽 / 2 ? 左边 : 右边;
        int 最大Y = Math.max(边距, 上下文.getResources().getDisplayMetrics().heightPixels - 当前高() - 边距);
        int 目标Y = Math.max(边距, Math.min(参数.y, 最大Y));
        int 起点X = 参数.x;
        int 起点Y = 参数.y;
        android.animation.ValueAnimator 动画 = android.animation.ValueAnimator.ofFloat(0f, 1f);
        动画.setDuration(220);
        动画.setInterpolator(new android.view.animation.DecelerateInterpolator());
        动画.addUpdateListener(值 -> {
            参数.x = Math.round(起点X + (目标 - 起点X) * 值.getAnimatedFraction());
            参数.y = Math.round(起点Y + (目标Y - 起点Y) * 值.getAnimatedFraction());
            try {
                窗口管理.updateViewLayout(根视图, 参数);
            } catch (Throwable 忽略) {
                // 视图已被移除时忽略
            }
        });
        动画.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator 动画对象) {
                保存位置();
            }
        });
        动画.start();
    }

    private void 保存位置() {
        if (参数 == null) {
            return;
        }
        try {
            上下文.getSharedPreferences(位置存档, Context.MODE_PRIVATE).edit()
                    .putInt("x", 参数.x)
                    .putInt("y", 参数.y)
                    .apply();
        } catch (Throwable 忽略) {
            // 存不上就算了，位置不是关键功能
        }
    }

    /** 一句“刚刚 / 3 分钟前”，比一串时间戳好读。 */
    private static String 相对时间(long 毫秒) {
        long 差 = System.currentTimeMillis() - 毫秒;
        if (差 < 60_000L) {
            return "刚刚";
        }
        if (差 < 3_600_000L) {
            return (差 / 60_000L) + " 分钟前";
        }
        if (差 < 86_400_000L) {
            return (差 / 3_600_000L) + " 小时前";
        }
        return (差 / 86_400_000L) + " 天前";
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
            boolean 内容变了 = false;
            if (权限文本 != null && !权限名.equals(String.valueOf(权限文本.getText()))) {
                内容变了 = true;
            }
            if (应用文本 != null) {
                应用文本.setText(应用名);
            }
            if (权限文本 != null) {
                权限文本.setText(权限名);
            }
            if (标签文本 != null) {
                标签文本.setText(标签);
            }
            if (时间文本 != null) {
                时间文本.setText(相对时间(System.currentTimeMillis()));
            }
            if (圆点 != null) {
                int 颜色 = 标签 != null && 标签.contains("拒绝")
                        ? 上下文.getColor(R.color.状态_拒绝)
                        : 上下文.getColor(R.color.品牌色);
                圆点.getBackground().setTint(颜色);
            }
            if (内容变了 && !折叠 && 权限文本 != null) {
                // 内容换了才做一次轻微的淡入，避免每一轮刷新都闪
                权限文本.setAlpha(0.35f);
                权限文本.setTranslationX(4 * 上下文.getResources().getDisplayMetrics().density);
                权限文本.animate().alpha(1f).translationX(0f)
                        .setDuration(180)
                        .setInterpolator(new android.view.animation.DecelerateInterpolator())
                        .start();
            }
            // 注意：内容更新不重置收起计时。否则监控每 3 秒刷一次，卡片永远收不起来，
            // 又会变成挡住整个屏幕。只有用户点开/拖动时才重新计时。
        });
    }

    private void 重置自动收起() {
        主线程.removeCallbacks(自动收起任务);
        主线程.postDelayed(自动收起任务, 自动收起毫秒);
    }

    private void 折叠() {
        if (卡片 == null || 小球 == null) {
            return;
        }
        主线程.removeCallbacks(自动收起任务);
        折叠 = true;
        float 密度 = 上下文.getResources().getDisplayMetrics().density;
        // 卡片先轻轻缩小淡出，再换成小球，动作是连贯的
        卡片.animate()
                .alpha(0f)
                .scaleX(0.72f)
                .scaleY(0.72f)
                .translationY(6 * 密度)
                .setDuration(150)
                .setInterpolator(new android.view.animation.AccelerateInterpolator())
                .withEndAction(() -> {
                    if (!折叠) {
                        return;
                    }
                    卡片.setVisibility(View.GONE);
                    卡片.setAlpha(1f);
                    卡片.setScaleX(1f);
                    卡片.setScaleY(1f);
                    卡片.setTranslationY(0f);
                })
                .start();
        小球.setVisibility(View.VISIBLE);
        小球.setAlpha(0f);
        小球.setScaleX(0.5f);
        小球.setScaleY(0.5f);
        小球.animate()
                .alpha(0.95f)
                .scaleX(1f)
                .scaleY(1f)
                .setStartDelay(90)
                .setDuration(260)
                .setInterpolator(new android.view.animation.OvershootInterpolator(1.6f))
                .start();
    }

    private void 展开() {
        if (卡片 == null || 小球 == null) {
            return;
        }
        折叠 = false;
        float 密度 = 上下文.getResources().getDisplayMetrics().density;
        小球.animate()
                .alpha(0f)
                .scaleX(0.6f)
                .scaleY(0.6f)
                .setDuration(130)
                .withEndAction(() -> {
                    if (折叠) {
                        return;
                    }
                    小球.setVisibility(View.GONE);
                    小球.setAlpha(0.95f);
                    小球.setScaleX(1f);
                    小球.setScaleY(1f);
                })
                .start();
        卡片.setVisibility(View.VISIBLE);
        // 小球被拖到屏幕边角时，展开的卡片可能有一半跑到屏幕外，这里先把它挪回可视范围
        收敛到屏幕内();
        卡片.setAlpha(0f);
        卡片.setScaleX(0.86f);
        卡片.setScaleY(0.86f);
        卡片.setTranslationY(8 * 密度);
        卡片.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .translationY(0f)
                .setStartDelay(60)
                .setDuration(220)
                .setInterpolator(new android.view.animation.DecelerateInterpolator())
                .start();
        重置自动收起();
    }

    /** 保证整张卡片都在屏幕里，不会被右边或下边切掉。 */
    private void 收敛到屏幕内() {
        if (参数 == null || 窗口管理 == null || 根视图 == null) {
            return;
        }
        float 密度 = 上下文.getResources().getDisplayMetrics().density;
        int 屏宽 = 上下文.getResources().getDisplayMetrics().widthPixels;
        int 屏高 = 上下文.getResources().getDisplayMetrics().heightPixels;
        int 卡宽 = 当前宽();
        int 卡高 = 当前高();
        int 边距 = 界面边距();
        int 最大X = Math.max(边距, 屏宽 - 卡宽 - 边距);
        int 最大Y = Math.max(边距, 屏高 - 卡高 - 边距);
        boolean 需要挪 = false;
        if (参数.x > 最大X) {
            参数.x = 最大X;
            需要挪 = true;
        }
        if (参数.x < 边距) {
            参数.x = 边距;
            需要挪 = true;
        }
        if (参数.y > 最大Y) {
            参数.y = 最大Y;
            需要挪 = true;
        }
        if (需要挪) {
            try {
                窗口管理.updateViewLayout(根视图, 参数);
            } catch (Throwable 忽略) {
                // 视图已被移除时忽略
            }
        }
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
                // 手指按着的时候别自动收起；同时轻轻放大一点，给出“抓住了”的反馈
                主线程.removeCallbacks(自动收起任务);
                if (视图 == 卡片) {
                    卡片.animate().scaleX(1.02f).scaleY(1.02f).setDuration(90).start();
                } else {
                    小球.animate().scaleX(1.12f).scaleY(1.12f).setDuration(90).start();
                }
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
                if (视图 == 卡片) {
                    卡片.animate().scaleX(1f).scaleY(1f).setDuration(120).start();
                } else {
                    小球.animate().scaleX(1f).scaleY(1f).setDuration(120).start();
                }
                if (!移动过) {
                    if (视图 == 卡片 && !折叠) {
                        折叠();
                    } else if (视图 == 小球 && 折叠) {
                        展开();
                    }
                } else {
                    吸边();
                    if (!折叠) {
                        重置自动收起();
                    }
                }
                return true;
            default:
                return false;
        }
    }

    public void 移除() {
        主线程.removeCallbacks(自动收起任务);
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

