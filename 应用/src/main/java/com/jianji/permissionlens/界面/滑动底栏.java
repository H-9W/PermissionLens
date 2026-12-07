package com.jianji.permissionlens.界面;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;

import androidx.core.content.ContextCompat;

import com.jianji.permissionlens.R;
import com.jianji.permissionlens.工具.界面工具;

import java.util.Arrays;

/**
 * 悬浮底栏：白色胶囊 + 实心选中块，手势从 ACTION_DOWN 就由自己接管。
 *
 * 1.3.3 重写第二版，三件事：
 * · 位置一律按子项的真实 bounds 算（不再 getWidth()/项数 硬等分），胶囊中心必然压在
 *   图标与文字的正中间，不会被 padding 推偏，也不会左紧右松；
 * · 拖动时胶囊中心严格对准手指，松手 130ms 吸附；点击只由底栏判定，回调给界面；
 * · 去掉 elevation 阴影改自绘，动画与拖动只重画胶囊那一小块，整块玻璃不再每帧重刷。
 */
public class 滑动底栏 extends FrameLayout {

    public interface 选中回调 {
        void 选中(int 下标);
    }

    private 选中回调 回调;
    private int 当前;
    private int 段数 = 4;
    private boolean 拖动;
    private float 按下X;
    private float 按下Y;
    private int 按下段;
    /** 连续索引：2.5 表示胶囊正好停在第 3 段中间。拖动与动画都只改这个数。 */
    private float 位置;
    private final int 阈值;

    private float[] 段左 = new float[6];
    private float[] 段宽 = new float[6];
    private float[] 段上 = new float[6];
    private float[] 段下 = new float[6];

    private final Paint 填充 = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint 描边 = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint 玻璃 = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint 玻璃边 = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF 胶囊 = new RectF();
    private final RectF 阴影 = new RectF();
    private float 圆角;
    private int 内左右;
    private int 内上下;
    private final Paint 投影外 = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint 投影内 = new Paint(Paint.ANTI_ALIAS_FLAG);
    private ValueAnimator 当前动画;

    public 滑动底栏(Context 上下文) {
        this(上下文, null);
    }

    public 滑动底栏(Context 上下文, AttributeSet 属性) {
        super(上下文, 属性);
        阈值 = ViewConfiguration.get(上下文).getScaledTouchSlop();
        填充.setColor(ContextCompat.getColor(上下文, R.color.导航胶囊));
        描边.setStyle(Paint.Style.STROKE);
        描边.setStrokeWidth(界面工具.转像素(上下文, 1));
        描边.setColor(0x1F12A17B);
        // 玻璃自己画：走 android:background 时这层在 ColorOS 上会被吃成完全透明
        玻璃.setColor(0xFFFFFFFF);
        玻璃边.setStyle(Paint.Style.STROKE);
        玻璃边.setStrokeWidth(界面工具.转像素(上下文, 1));
        玻璃边.setColor(0x14000000);
        圆角 = 界面工具.转像素(上下文, 34);
        内左右 = 界面工具.转像素(上下文, 6);
        内上下 = 界面工具.转像素(上下文, 3);
        投影外.setColor(0x0A000000);
        投影内.setColor(0x0D000000);
        setWillNotDraw(false);
        setClipToPadding(false);
        setClipToOutline(false);
    }

    public void 设置回调(选中回调 值) {
        回调 = 值;
    }

    public void 设置项数(int 值) {
        段数 = Math.max(1, 值);
        requestLayout();
        post(this::测量);
    }

    public void 设选中(int 下标, boolean 动画) {
        当前 = 夹住(下标);
        if (段宽[0] <= 0) {
            requestLayout();
            post(this::测量);
            return;
        }
        if (动画) {
            停动画();
            ValueAnimator 值 = ValueAnimator.ofFloat(位置, 当前);
            // 130ms：比上一版的 160ms 更短，点一下就到位，看着才「跟手」
            值.setDuration(90);
            值.setInterpolator(new DecelerateInterpolator(2.2f));
            值.addUpdateListener(a -> 改位置((float) a.getAnimatedValue()));
            值.start();
            当前动画 = 值;
        } else {
            停动画();
            改位置(当前);
        }
    }

    private int 夹住(int 值) {
        return Math.max(0, Math.min(值, Math.max(0, 段数 - 1)));
    }

    private void 停动画() {
        if (当前动画 != null) {
            当前动画.cancel();
            当前动画 = null;
        }
    }

    /** 从子项的真实位置读几何：胶囊必然与图标文字同宽同心。 */
    private void 测量() {
        View 容器 = getChildAt(0);
        if (容器 == null) {
            return;
        }
        int 数量;
        if (容器 instanceof ViewGroup) {
            数量 = ((ViewGroup) 容器).getChildCount();
        } else {
            数量 = 1;
        }
        if (数量 <= 0) {
            return;
        }
        if (段左.length < 数量) {
            段左 = new float[数量];
            段宽 = new float[数量];
            段上 = new float[数量];
            段下 = new float[数量];
        }
        段数 = 数量;
        if (容器 instanceof ViewGroup) {
            ViewGroup 组 = (ViewGroup) 容器;
            for (int i = 0; i < 数量; i++) {
                View 子 = 组.getChildAt(i);
                段左[i] = 容器.getLeft() + 子.getLeft();
                段宽[i] = 子.getWidth();
                段上[i] = 容器.getTop() + 子.getTop();
                段下[i] = 容器.getTop() + 子.getBottom();
            }
        } else {
            段左[0] = 容器.getLeft();
            段宽[0] = 容器.getWidth();
            段上[0] = 容器.getTop();
            段下[0] = 容器.getBottom();
        }
        // 布局只负责几何，不打断正在跑的吸附动画
        位置 = Math.min(位置, 段数 - 1);
        invalidate();
    }

    @Override
    protected void onLayout(boolean 变了, int 左, int 上, int 右, int 下) {
        super.onLayout(变了, 左, 上, 右, 下);
        测量();
    }
    private float 段起点() {
        return 段左[0];
    }

    private float 格宽() {
        return Math.max(1f, 段宽[0]);
    }

    private float 左界(float p) {
        int 小 = (int) Math.floor(p);
        int 大 = Math.min(小 + 1, 段数 - 1);
        float 分 = p - 小;
        float 基 = 段左[夹住(小)];
        float 末 = 段左[大];
        return 基 + (末 - 基) * 分;
    }

    /** 左右各内缩。上下不用子项的 bounds：子项是 wrap_content 且顶部对齐，用它会让胶囊整体上移、下方空出一条。 */
    private void 算胶囊(float p, RectF 入) {
        int 小 = 夹住((int) Math.floor(p));
        float p2 = Math.max(0f, Math.min(p, 段数 - 1));
        float 高 = getHeight();
        入.set(左界(p2) + 内左右,
                内上下,
                左界(p2) + 段宽[小] - 内左右,
                高 - 内上下);
    }

    /** 只重画胶囊那一块（旧位置 ∪ 新位置），整块玻璃与阴影不跟着每帧重刷。 */
    private void 改位置(float p) {
        float 旧 = 位置;
        float 新 = Math.max(0f, Math.min(p, Math.max(0, 段数 - 1)));
        if (旧 == 新) {
            位置 = 新;
            return;
        }
        位置 = 新;
        RectF 旧框 = new RectF();
        算胶囊(旧, 旧框);
        RectF 新框 = new RectF();
        算胶囊(新, 新框);
        int 左 = (int) Math.min(旧框.left, 新框.left) - 2;
        int 右 = (int) Math.max(旧框.right, 新框.right) + 2;
        invalidate(Math.max(0, 左), 0, Math.min(getWidth(), 右), getHeight());
    }

    private int 最近段() {
        return 夹住((int) Math.round(位置));
    }

    @Override
    protected void onDraw(Canvas 画布) {
        super.onDraw(画布);
        float 圆 = Math.min(圆角, Math.min(getWidth(), getHeight()) / 2f);
        // 浮起来的错觉：先铺两层极淡的投影，再压玻璃。比 elevation 便宜，也不会每帧重算阴影
        阴影.set(0, 界面工具.转像素(getContext(), 1), getWidth(),
                getHeight() - 界面工具.转像素(getContext(), 1));
        画布.drawRoundRect(阴影, 圆, 圆, 投影外);
        阴影.set(0, 0, getWidth(), getHeight() - 界面工具.转像素(getContext(), 3));
        画布.drawRoundRect(阴影, 圆, 圆, 投影内);
        画布.drawRoundRect(0, 0, getWidth(), getHeight(), 圆, 圆, 玻璃);
        画布.drawRoundRect(0.5f, 0.5f, getWidth() - 0.5f, getHeight() - 0.5f, 圆, 圆, 玻璃边);
        if (段宽[0] <= 0) {
            return;
        }
        算胶囊(位置, 胶囊);
        float 半径 = Math.min(胶囊.height() / 2f, 界面工具.转像素(getContext(), 22));
        画布.drawRoundRect(胶囊, 半径, 半径, 填充);
        画布.drawRoundRect(胶囊, 半径, 半径, 描边);
    }

    /** 手指 x 换算成连续索引：胶囊中心与手指重合。 */    private float 位置来自X(float x) {
        float 起点 = 段起点() + 格宽() / 2f;
        return Math.max(0f, Math.min((x - 起点) / 格宽(), Math.max(0, 段数 - 1)));
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent 事件) {
        switch (事件.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                按下X = 事件.getX();
                按下Y = 事件.getY();
                按下段 = 段宽[0] > 0 ? 夹住((int) Math.floor(位置来自X(按下X) + 0.5f)) : 当前;
                拖动 = false;
                停动画();
                ViewParent 父 = getParent();
                if (父 != null) {
                    父.requestDisallowInterceptTouchEvent(true);
                }
                // 按下就接管：不再等横移超过 8dp 才抢，省掉「先滑一段才有反应」
                return true;
            default:
                return false;
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent 事件) {
        switch (事件.getActionMasked()) {
            case MotionEvent.ACTION_MOVE:
                if (!拖动) {
                    if (Math.abs(事件.getX() - 按下X) > Math.min(阈值, 界面工具.转像素(getContext(), 2)) || Math.abs(事件.getY() - 按下Y) > 界面工具.转像素(getContext(), 12)) {
                        拖动 = true;
                    }
                }
                if (拖动) {
                    改位置(位置来自X(事件.getX()));
                }
                return true;
            case MotionEvent.ACTION_UP:
                if (!拖动) {
                    // 原地抬手 = 点击：只通知界面，胶囊的动画由界面统一发起，避免两份动画互相抢
                    if (回调 != null) {
                        回调.选中(按下段);
                    }
                    return true;
                }
                拖动 = false;
                if (回调 != null) {
                    回调.选中(最近段());
                } else {
                    设选中(最近段(), true);
                }
                return true;
            case MotionEvent.ACTION_CANCEL:
                拖动 = false;
                设选中(当前, true);
                return true;
            default:
                return true;
        }
    }
}
