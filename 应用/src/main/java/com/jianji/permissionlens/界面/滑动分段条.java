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
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.ViewParent;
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
 * 与底部导航同款的分段条：白色胶囊 + 实心浅绿选中块，选中文字只换色不换字重。
 *
 * 1.3.3 起它被用在应用页筛选、实时页、权限页排序、设置页的优先通道 / 刷新间隔 / 保留天数，
 * 与底栏是同一套手感：按下就接管、胶囊中心贴手指、松手 130ms 吸附、几何取自子项真实 bounds。
 */
public class 滑动分段条 extends FrameLayout {

    public interface 选中回调 {
        void 选中(int 下标);
    }

    private final LinearLayout 条;
    private final List<TextView> 项 = new ArrayList<>();
    private 选中回调 回调;
    private int 当前;
    private boolean 拖动;
    private float 按下X;
    private float 按下Y;
    /** 连续索引，拖动与动画都只改它。 */
    private float 位置;
    private int 预览中 = -1;
    private final int 阈值;

    private float[] 段左 = new float[8];
    private float[] 段宽 = new float[8];
    private float[] 段上 = new float[8];
    private float[] 段下 = new float[8];

    private final Paint 填充 = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint 描边 = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint 玻璃 = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint 玻璃边 = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF 胶囊 = new RectF();
    private int 内左右;
    private int 内上下;
    private ValueAnimator 当前动画;

    public 滑动分段条(Context 上下文) {
        this(上下文, null);
    }

    public 滑动分段条(Context 上下文, AttributeSet 属性) {
        super(上下文, 属性);
        阈值 = ViewConfiguration.get(上下文).getScaledTouchSlop();
        setClipToPadding(false);
        setWillNotDraw(false);

        填充.setColor(ContextCompat.getColor(上下文, R.color.导航胶囊));
        描边.setStyle(Paint.Style.STROKE);
        描边.setStrokeWidth(界面工具.转像素(上下文, 1));
        描边.setColor(0x1F12A17B);

        玻璃.setColor(0xFFFFFFFF);
        玻璃边.setStyle(Paint.Style.STROKE);
        玻璃边.setStrokeWidth(界面工具.转像素(上下文, 1));
        玻璃边.setColor(0x0F12A17B);

        内左右 = 界面工具.转像素(上下文, 6);
        内上下 = 界面工具.转像素(上下文, 4);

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
        预览中 = -1;
        requestLayout();
        刷新文字();
        post(this::测量);
    }

    public void 设选中(int 下标, boolean 动画) {
        if (项.isEmpty()) {
            return;
        }
        当前 = Math.max(0, Math.min(下标, 项.size() - 1));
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

    private void 测量() {
        int 数量 = 项.size();
        if (数量 <= 0) {
            return;
        }
        if (段左.length < 数量) {
            段左 = new float[数量];
            段宽 = new float[数量];
            段上 = new float[数量];
            段下 = new float[数量];
        }
        for (int i = 0; i < 数量; i++) {
            View 子 = 项.get(i);
            段左[i] = 条.getLeft() + 子.getLeft();
            段宽[i] = 子.getWidth();
            段上[i] = 条.getTop() + 子.getTop();
            段下[i] = 条.getTop() + 子.getBottom();
        }
        位置 = Math.min(位置, 数量 - 1);
        invalidate();
    }

    @Override
    protected void onLayout(boolean 变了, int 左, int 上, int 右, int 下) {
        super.onLayout(变了, 左, 上, 右, 下);
        测量();
    }

    private float 格宽() {
        return Math.max(1f, 段宽[0]);
    }

    private float 左界(float p) {
        int 小 = (int) Math.floor(p);
        int 大 = Math.min(小 + 1, 项.size() - 1);
        float 分 = p - 小;
        float 基 = 段左[Math.max(0, Math.min(小, 项.size() - 1))];
        float 末 = 段左[Math.max(0, Math.min(大, 项.size() - 1))];
        return 基 + (末 - 基) * 分;
    }

    private void 算胶囊(float p, RectF 入) {
        int 小 = Math.max(0, Math.min((int) Math.floor(p), 项.size() - 1));
        float 位 = Math.max(0f, Math.min(p, 项.size() - 1));
        入.set(左界(位) + 内左右,
                段上[小] + 内上下,
                左界(位) + 段宽[小] - 内左右,
                段下[小] - 内上下);
    }

    private void 移动指示(boolean 动画) {
        if (项.isEmpty()) {
            return;
        }
        if (段宽[0] <= 0) {
            requestLayout();
            post(this::测量);
            return;
        }
        if (动画) {
            停动画();
            ValueAnimator 值 = ValueAnimator.ofFloat(位置, 当前);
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

    private void 停动画() {
        if (当前动画 != null) {
            当前动画.cancel();
            当前动画 = null;
        }
    }

    private void 改位置(float p) {
        float 旧 = 位置;
        float 新 = Math.max(0f, Math.min(p, Math.max(0, 项.size() - 1)));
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

    /** 只换颜色，不碰字重：setTypeface 会触发文字重新测量，是切选项卡顿的源头。 */
    private void 刷新文字() {
        for (int 序号 = 0; 序号 < 项.size(); 序号++) {
            刷一格(项.get(序号), 序号 == 当前);
        }
    }

    private void 刷一格(TextView 文字, boolean 选中) {
        文字.setTextColor(ContextCompat.getColor(getContext(),
                选中 ? R.color.品牌色深 : R.color.文本次级));
        文字.setAlpha(选中 ? 1f : 0.82f);
    }

    @Override
    protected void onDraw(Canvas 画布) {
        super.onDraw(画布);
        float 圆 = Math.min(getHeight() / 2f, 界面工具.转像素(getContext(), 22));
        画布.drawRoundRect(0, 0, getWidth(), getHeight(), 圆, 圆, 玻璃);
        画布.drawRoundRect(0.5f, 0.5f, getWidth() - 0.5f, getHeight() - 0.5f, 圆, 圆, 玻璃边);
        if (项.isEmpty() || 段宽[0] <= 0) {
            return;
        }
        算胶囊(位置, 胶囊);
        float 半径 = Math.min(胶囊.height() / 2f, 界面工具.转像素(getContext(), 18));
        画布.drawRoundRect(胶囊, 半径, 半径, 填充);
        画布.drawRoundRect(胶囊, 半径, 半径, 描边);
    }

    private float 位置来自X(float x) {
        float 起点 = 段左[0] + 格宽() / 2f;
        return Math.max(0f, Math.min((x - 起点) / 格宽(), Math.max(0, 项.size() - 1)));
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
                拖动 = false;
                停动画();
                return false;
            case MotionEvent.ACTION_MOVE:
                // 4dp 就抢：跟底栏同一档，不再等 8dp
                if (Math.abs(事件.getX() - 按下X) > Math.min(阈值, 界面工具.转像素(getContext(), 4))) {
                    拖动 = true;
                    ViewParent 父 = getParent();
                    if (父 != null) {
                        父.requestDisallowInterceptTouchEvent(true);
                    }
                    return true;
                }
                return false;
            default:
                return false;
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent 事件) {
        if (项.isEmpty() || 段宽[0] <= 0) {
            return false;
        }
        switch (事件.getActionMasked()) {
            case MotionEvent.ACTION_MOVE:
                if (!拖动) {
                    return false;
                }
                改位置(位置来自X(事件.getX()));
                预览高亮();
                return true;
            case MotionEvent.ACTION_UP:
                if (!拖动) {
                    return false;
                }
                拖动 = false;
                选(最近段(), true);
                return true;
            case MotionEvent.ACTION_CANCEL:
                if (拖动) {
                    拖动 = false;
                    选(当前, false);
                }
                return true;
            default:
                return super.onTouchEvent(事件);
        }
    }

    private int 最近段() {
        return Math.max(0, Math.min((int) Math.round(位置), 项.size() - 1));
    }

    /** 拖动时先把文字高亮挪到最近一格，松手才真正切换。 */
    private void 预览高亮() {
        int 最近 = 最近段();
        if (最近 == 预览中) {
            return;
        }
        预览中 = 最近;
        for (int 序号 = 0; 序号 < 项.size(); 序号++) {
            刷一格(项.get(序号), 序号 == 最近);
        }
    }
}
