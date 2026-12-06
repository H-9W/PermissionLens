package com.jianji.permissionlens.工具;

import android.content.Context;
import android.content.res.ColorStateList;

import androidx.core.content.ContextCompat;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.jianji.permissionlens.R;

/**
 * 统一筛选芯片的样子：圆角胶囊、选中变品牌绿、不显示勾。
 *
 * Material 的 Chip 在部分 ROM 上不认 color state list，选中状态不换色，
 * 这里直接按当前是否选中上色，点一次刷一组，效果稳定。
 */
public class 芯片工具 {

    private 芯片工具() {
    }

    public static Chip 建(Context 上下文, String 文本) {
        Chip 芯片 = new Chip(上下文);
        芯片.setText(文本);
        芯片.setCheckable(true);
        芯片.setCheckedIconVisible(false);
        芯片.setChipCornerRadius(界面工具.转像素(上下文, 16.5f));
        芯片.setChipStrokeWidth(0);
        芯片.setChipMinHeight(界面工具.转像素(上下文, 33));
        芯片.setEnsureMinTouchTargetSize(false);
        芯片.setTextSize(12.5f);
        芯片.setChipStartPadding(界面工具.转像素(上下文, 10));
        芯片.setChipEndPadding(界面工具.转像素(上下文, 10));
        应用状态(芯片);
        return 芯片;
    }

    public static void 应用状态(Chip 芯片) {
        if (芯片 == null) {
            return;
        }
        Context 上下文 = 芯片.getContext();
        int 背景 = 芯片.isChecked()
                ? ContextCompat.getColor(上下文, R.color.品牌色)
                : 0xFFF4F5F7;
        int 文字 = 芯片.isChecked()
                ? ContextCompat.getColor(上下文, R.color.文本反白)
                : ContextCompat.getColor(上下文, R.color.文本主);
        芯片.setChipBackgroundColor(ColorStateList.valueOf(背景));
        芯片.setTextColor(文字);
    }

    public static void 刷新组(ChipGroup 组) {
        if (组 == null) {
            return;
        }
        for (int 序号 = 0; 序号 < 组.getChildCount(); 序号++) {
            if (组.getChildAt(序号) instanceof Chip) {
                应用状态((Chip) 组.getChildAt(序号));
            }
        }
    }

    /** 单选：只让第 N 个选中，并立刻把颜色刷对。 */
    public static void 设选中(ChipGroup 组, int 索引) {
        if (组 == null) {
            return;
        }
        for (int 序号 = 0; 序号 < 组.getChildCount(); 序号++) {
            if (组.getChildAt(序号) instanceof Chip) {
                ((Chip) 组.getChildAt(序号)).setChecked(序号 == 索引);
            }
        }
        刷新组(组);
    }
}


