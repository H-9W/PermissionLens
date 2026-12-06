package com.jianji.permissionlens.界面;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;

import androidx.core.content.ContextCompat;

import com.jianji.permissionlens.R;
import com.jianji.permissionlens.工具.界面工具;

/**
 * 悬浮底栏：底真正的透明（只有一层极淡的玻璃），选中胶囊自己画在画布上，
 * 跟着手指在四个页签之间滑动，松手吸附到最近一页并切页。
 *
 * 胶囊不作为一个子 View 存在，避免它反过来把底栏高度撑开（本次卡顿/页面被顶飞的根因）。
 */
public class 滑动底栏 extends FrameLayout {

    public interface 选中回调 {
        void 选中(int 下标);
    }

    private 选中回调 回调;
    private int 当前;
    private int 项数 = 4;
    private int 段宽;
    private boolean 拖动;
    private float 按下X;
    private float 按下Y;
    private float 指示X;
    private float 起点X;
    private final int 阈值;

    private final Paint 填充 = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint 描边 = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF 胶囊 = new RectF();
    private ValueAnimator 当前动画;

    public 滑动底栏(Context 上下文) {
        this(上下文, null);
    }

    public 滑动底栏(Context 上下文, AttributeSet 属性) {
        super(上下文, 属性);
        阈值 = ViewConfiguration.get(上下文).getScaledTouchSlop();
        填充.setColor(ContextCompat.getColor(上下文, R.color.品牌色浅));
        描边.setStyle(Paint.Style.STROKE);
        描边.setStrokeWidth(界面工具.转像素(上下文, 1));
        描边.setColor(0x3312A17B);
        setWillNotDraw(false);
        setClipToPadding(false);
    }

    public void 设置回调(选中回调 值) {
        回调 = 值;
    }

    public void 设置项数(int 值) {
        项数 = Math.max(1, 值);
        requestLayout();
        post(this::对齐);
    }

    public void 设选中(int 下标, boolean 动画) {
        int 目标 = Math.max(0, Math.min(下标, 项数 - 1));
        当前 = 目标;
        if (段宽 <= 0) {
            对齐();
            return;
        }
        停动画();
        float 目标X = 段宽 * 当前;
        if (动画) {
            ValueAnimator 值 = ValueAnimator.ofFloat(指示X, 目标X);
            值.setDuration(200);
            值.setInterpolator(new DecelerateInterpolator());
            值.addUpdateListener(a -> {
                指示X = (float) a.getAnimatedValue();
                invalidate();
            });
            值.start();
            当前动画 = 值;
        } else {
            指示X = 目标X;
            invalidate();
        }
    }

    private void 停动画() {
        if (当前动画 != null) {
            当前动画.cancel();
            当前动画 = null;
        }
    }

    private void 对齐() {
        if (getWidth() <= 0) {
            return;
        }
        int 段 = (getWidth() - getPaddingLeft() - getPaddingRight()) / 项数;
        if (段 <= 0) {
            return;
        }
        段宽 = 段;
        停动画();
        指示X = 段宽 * 当前;
        invalidate();
    }

    @Override
    protected void onSizeChanged(int 宽, int 高, int 旧宽, int 旧高) {
        super.onSizeChanged(宽, 高, 旧宽, 旧高);
        对齐();
    }

    @Override
    protected void onDraw(Canvas 画布) {
        super.onDraw(画布);
        if (段宽 <= 0) {
            return;
        }
        int 间距 = 界面工具.转像素(getContext(), 4);
        int 左 = getPaddingLeft();
        int 上 = 间距;
        int 右 = getWidth() - getPaddingRight();
        int 下 = getHeight() - 间距;
        if (下 - 上 < 2) {
            return;
        }
        float 左X = 左 + Math.max(0, Math.min(指示X, 段宽 * (项数 - 1)));
        胶囊.set(左X + 间距, 上, 左X + 段宽 - 间距, 下);
        float 半径 = 胶囊.height() / 2f;
        画布.drawRoundRect(胶囊, 半径, 半径, 填充);
        画布.drawRoundRect(胶囊, 半径, 半径, 描边);
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent 事件) {
        switch (事件.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                按下X = 事件.getX();
                按下Y = 事件.getY();
                起点X = 指示X;
                拖动 = false;
                return false;
            case MotionEvent.ACTION_MOVE:
                float 横移 = 事件.getX() - 按下X;
                float 竖移 = 事件.getY() - 按下Y;
                if (Math.abs(横移) > 阈值 && Math.abs(横移) > Math.abs(竖移)) {
                    拖动 = true;
                    停动画();
                    getParent().requestDisallowInterceptTouchEvent(true);
                    return true;
                }
                return false;
            default:
                return false;
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent 事件) {
        if (段宽 <= 0) {
            return false;
        }
        switch (事件.getActionMasked()) {
            case MotionEvent.ACTION_MOVE:
                if (!拖动) {
                    return false;
                }
                float 最大 = 段宽 * (项数 - 1);
                指示X = Math.max(0, Math.min(起点X + (事件.getX() - 按下X), 最大));
                invalidate();
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (!拖动) {
                    return false;
                }
                拖动 = false;
                int 落点 = Math.round(指示X / (float) 段宽);
                int 目标页 = Math.max(0, Math.min(落点, 项数 - 1));
                boolean 变了 = 目标页 != 当前;
                当前 = 目标页;
                if (变了 && 回调 != null) {
                    回调.选中(当前);
                } else {
                    设选中(当前, true);
                }
                return true;
            default:
                return super.onTouchEvent(事件);
        }
    }
}

