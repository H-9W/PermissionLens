package com.jianji.permissionlens.界面;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.jianji.permissionlens.R;
import com.jianji.permissionlens.工具.界面工具;

import java.util.ArrayList;
import java.util.List;

/**
 * 悬浮式滑动分段条：底是透明的，选中胶囊自己画在画布上，跟着手指走，松手吸附到最近一格。
 * 替掉原来一排 ChipGroup：宽度等分铺满，不会出现排不满、对不齐。
 */
public class 滑动分段条 extends FrameLayout {

    public interface 选中回调 {
        void 选中(int 下标);
    }

    private final LinearLayout 条;
    private final List<TextView> 项 = new ArrayList<>();
    private 选中回调 回调;
    private int 当前;
    private int 段宽;
    private boolean 拖动;
    private float 按下X;
    private float 按下Y;
    private float 指示X;
    private float 起点X;
    private int 预览中 = -1;
    private final int 阈值;

    private final Paint 填充 = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint 描边 = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF 胶囊 = new RectF();
    private ValueAnimator 当前动画;

    public 滑动分段条(Context 上下文) {
        this(上下文, null);
    }

    public 滑动分段条(Context 上下文, AttributeSet 属性) {
        super(上下文, 属性);
        阈值 = ViewConfiguration.get(上下文).getScaledTouchSlop();
        setClipToPadding(false);
        setWillNotDraw(false);

        填充.setColor(0x2412A17B);
        描边.setStyle(Paint.Style.STROKE);
        描边.setStrokeWidth(界面工具.转像素(上下文, 1));
        描边.setColor(0x3312A17B);

        条 = new LinearLayout(上下文);
        条.setOrientation(LinearLayout.HORIZONTAL);
        条.setBaselineAligned(false);
        addView(条, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
    }

    public void 设置回调(选中回调 值) {
        回调 = 值;
    }

    public void 设置项(String[] 名称) {
        条.removeAllViews();
        项.clear();
        for (int 序号 = 0; 序号 < 名称.length; 序号++) {
            final int 索引 = 序号;
            TextView 文字 = new TextView(getContext());
            文字.setText(名称[序号]);
            文字.setGravity(Gravity.CENTER);
            文字.setTextSize(12.5f);
            文字.setIncludeFontPadding(false);
            文字.setSingleLine(true);
            文字.setEllipsize(TextUtils.TruncateAt.END);
            文字.setClickable(true);
            文字.setFocusable(true);
            文字.setOnClickListener(视图 -> 选(索引, true));
            条.addView(文字, new LinearLayout.LayoutParams(0, LayoutParams.MATCH_PARENT, 1));
            项.add(文字);
        }
        if (当前 >= 项.size()) {
            当前 = 0;
        }
        requestLayout();
        刷新文字();
        post(this::对齐);
    }

    public void 设选中(int 下标, boolean 动画) {
        if (项.isEmpty()) {
            return;
        }
        int 目标 = Math.max(0, Math.min(下标, 项.size() - 1));
        当前 = 目标;
        刷新文字();
        移动指示(动画);
    }

    public int 取当前() {
        return 当前;
    }

    private void 选(int 下标, boolean 通知) {
        if (项.isEmpty()) {
            return;
        }
        int 目标 = Math.max(0, Math.min(下标, 项.size() - 1));
        boolean 变了 = 目标 != 当前;
        当前 = 目标;
        刷新文字();
        移动指示(true);
        if (通知 && 变了 && 回调 != null) {
            回调.选中(目标);
        }
    }

    private void 对齐() {
        if (项.isEmpty() || getWidth() <= 0) {
            return;
        }
        int 段 = (getWidth() - getPaddingLeft() - getPaddingRight()) / 项.size();
        if (段 <= 0) {
            return;
        }
        段宽 = 段;
        停动画();
        指示X = 段宽 * 当前;
        invalidate();
    }

    private void 移动指示(boolean 动画) {
        if (项.isEmpty()) {
            return;
        }
        if (段宽 <= 0) {
            对齐();
            return;
        }
        停动画();
        float 目标X = 段宽 * 当前;
        if (动画) {
            ValueAnimator 值 = ValueAnimator.ofFloat(指示X, 目标X);
            值.setDuration(180);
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

    private void 刷新文字() {
        for (int 序号 = 0; 序号 < 项.size(); 序号++) {
            刷一格(项.get(序号), 序号 == 当前);
        }
    }

    private void 刷一格(TextView 文字, boolean 选中) {
        文字.setTextColor(ContextCompat.getColor(getContext(),
                选中 ? R.color.品牌色深 : R.color.文本次级));
        文字.setTypeface(android.graphics.Typeface.DEFAULT,
                选中 ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
        文字.setAlpha(选中 ? 1f : 0.86f);
    }

    @Override
    protected void onSizeChanged(int 宽, int 高, int 旧宽, int 旧高) {
        super.onSizeChanged(宽, 高, 旧宽, 旧高);
        对齐();
    }

    @Override
    protected void onDraw(Canvas 画布) {
        super.onDraw(画布);
        if (段宽 <= 0 || 项.isEmpty()) {
            return;
        }
        int 间距 = 界面工具.转像素(getContext(), 3);
        int 上 = 间距;
        int 下 = getHeight() - 间距;
        if (下 - 上 < 2) {
            return;
        }
        int 左 = getPaddingLeft();
        float 左X = 左 + Math.max(0, Math.min(指示X, 段宽 * (项.size() - 1)));
        胶囊.set(左X + 间距, 上, 左X + 段宽 - 间距, 下);
        float 半径 = 胶囊.height() / 2f;
        画布.drawRoundRect(胶囊, 半径, 半径, 填充);
        画布.drawRoundRect(胶囊, 半径, 半径, 描边);
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent 事件) {
        if (项.isEmpty()) {
            return false;
        }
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
        if (项.isEmpty() || 段宽 <= 0) {
            return false;
        }
        switch (事件.getActionMasked()) {
            case MotionEvent.ACTION_MOVE:
                if (!拖动) {
                    return false;
                }
                float 最大 = 段宽 * (项.size() - 1);
                指示X = Math.max(0, Math.min(起点X + (事件.getX() - 按下X), 最大));
                invalidate();
                预览高亮();
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (!拖动) {
                    return false;
                }
                int 落点 = Math.round(指示X / (float) 段宽);
                拖动 = false;
                选(落点, true);
                return true;
            default:
                return super.onTouchEvent(事件);
        }
    }

    /** 拖动过程中先把文字高亮到最近的一格，松手才真正切换。 */
    private void 预览高亮() {
        if (段宽 <= 0) {
            return;
        }
        int 最近 = Math.max(0, Math.min(Math.round(指示X / (float) 段宽), 项.size() - 1));
        if (最近 == 预览中) {
            return;
        }
        预览中 = 最近;
        for (int 序号 = 0; 序号 < 项.size(); 序号++) {
            刷一格(项.get(序号), 序号 == 最近);
        }
    }
}


