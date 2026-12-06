package com.jianji.permissionlens.界面;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.jianji.permissionlens.R;
import com.jianji.permissionlens.工具.偏好;
import com.jianji.permissionlens.工具.界面工具;
import com.jianji.permissionlens.工具.表格导出;
import com.jianji.permissionlens.工具.时间格式;
import com.jianji.permissionlens.模型.权限事件;
import com.jianji.permissionlens.存储.事件数据器;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 导出页（二级）：先把这次能导出的东西摊开给人看，再给三个动作——
 * 导出 HTML、看上次那份、清除本次的数据。报告正文在三级页里看。
 */
public class 导出页 extends AppCompatActivity {

    /** 一次导出最近这么多条：再多网页也会很长，手机上看不完。 */
    private static final int 取记录条数 = 1000;

    private TextView 范围文本;
    private TextView 条数文本;
    private TextView 应用文本;
    private TextView 拒绝文本;
    private TextView 说明文本;
    private TextView 上次提示;
    private TextView 清除提示;
    private MaterialButton 导出按钮;
    private MaterialButton 上次按钮;

    private final List<权限事件> 记录 = new ArrayList<>();
    private 表格导出.摘要 本次摘要 = new 表格导出.摘要();
    private ExecutorService 后台;

    @Override
    protected void onCreate(Bundle 状态) {
        super.onCreate(状态);
        界面工具.开启沉浸式(this);
        setContentView(R.layout.activity_export);

        MaterialToolbar 工具栏 = findViewById(R.id.export_toolbar);
        工具栏.setNavigationOnClickListener(视图 -> finish());
        界面工具.留出系统栏(工具栏, true, false, 界面工具.转像素(this, 4));

        范围文本 = findViewById(R.id.export_range);
        条数文本 = findViewById(R.id.export_count);
        应用文本 = findViewById(R.id.export_apps);
        拒绝文本 = findViewById(R.id.export_denied);
        说明文本 = findViewById(R.id.export_summary);
        上次提示 = findViewById(R.id.export_last_hint);
        清除提示 = findViewById(R.id.export_clear_hint);
        导出按钮 = findViewById(R.id.export_do);
        上次按钮 = findViewById(R.id.export_last);

        导出按钮.setOnClickListener(视图 -> 执行导出());
        上次按钮.setOnClickListener(视图 -> 打开上次报告());
        findViewById(R.id.export_clear).setOnClickListener(视图 -> 确认清除());

        后台 = Executors.newSingleThreadExecutor();
        载入();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 从三级页回来时，上次导出的时间和按钮状态需要重新对一遍
        if (后台 != null) {
            刷新上次();
        }
    }

    /** 读最近这批记录，把规模先摆出来。 */
    private void 载入() {
        范围文本.setText("正在整理记录…");
        后台.execute(() -> {
            List<权限事件> 列表;
            try {
                列表 = 事件数据器.查询最新(取记录条数);
            } catch (Throwable 异常) {
                列表 = new ArrayList<>();
            }
            final List<权限事件> 最终列表 = 列表;
            final 表格导出.摘要 最终摘要 = 表格导出.统计(列表);
            runOnUiThread(() -> {
                if (isFinishing()) {
                    return;
                }
                记录.clear();
                记录.addAll(最终列表);
                本次摘要 = 最终摘要;
                渲染();
            });
        });
    }

    private void 渲染() {
        boolean 空 = 本次摘要.记录数 == 0;
        条数文本.setText(String.valueOf(本次摘要.记录数));
        应用文本.setText(String.valueOf(本次摘要.应用数));
        拒绝文本.setText(String.valueOf(本次摘要.拒绝数));
        范围文本.setText(空
                ? "还没有记录可导出，先开启监控攒一会儿"
                : "最近 " + 本次摘要.记录数 + " 条 · " + 本次摘要.范围文本());
        说明文本.setText(空
                ? "报告里有时间、应用、权限、前后台、结果与双路核对。现在库里还没有记录，导出来会是一张空表。"
                : "涉及 " + 本次摘要.应用数 + " 个应用、" + 本次摘要.权限项数 + " 项权限，其中后台调用 "
                + 本次摘要.后台数 + " 次，被拒绝 " + 本次摘要.拒绝数 + " 次。");
        导出按钮.setEnabled(!空);
        刷新上次();
        刷新清除提示();
    }

    private void 刷新上次() {
        boolean 有 = 表格导出.有上次报告(this);
        上次按钮.setEnabled(有);
        上次按钮.setAlpha(有 ? 1f : 0.5f);
        if (!有) {
            上次提示.setText("还没有导出过");
            return;
        }
        long 时刻 = 偏好.上次导出时刻();
        int 条数 = 偏好.上次导出条数();
        上次提示.setText("上次导出：" + (时刻 > 0 ? 时间格式.显示日期(时刻) : "时间未知")
                + " · " + 条数 + " 条");
    }

    private void 刷新清除提示() {
        boolean 有上次 = 偏好.上次导出起() > 0 && 偏好.上次导出止() > 0;
        String 范围 = 有上次
                ? 时间格式.显示日期(偏好.上次导出起()) + " 至 " + 时间格式.显示日期(偏好.上次导出止())
                : 本次摘要.记录数 > 0 ? 本次摘要.范围文本() : "空范围";
        清除提示.setText("删除本次导出的 HTML，以及 " + 范围 + " 的 "
                + (有上次 ? String.valueOf(偏好.上次导出条数()) : String.valueOf(本次摘要.记录数))
                + " 条记录");
    }

    private void 执行导出() {
        if (本次摘要.记录数 == 0) {
            界面工具.提示(this, "没有记录可导出");
            return;
        }
        导出按钮.setEnabled(false);
        导出按钮.setText("正在生成…");
        final List<权限事件> 快照 = new ArrayList<>(记录);
        后台.execute(() -> {
            String 位置 = null;
            String 错误 = null;
            try {
                位置 = 表格导出.导出HTML(this, 快照);
            } catch (Throwable 异常) {
                错误 = 异常.getMessage() == null ? 异常.getClass().getSimpleName() : 异常.getMessage();
            }
            final String 最终位置 = 位置;
            final String 最终错误 = 错误;
            runOnUiThread(() -> {
                if (isFinishing()) {
                    return;
                }
                导出按钮.setEnabled(true);
                导出按钮.setText("导出 HTML 报告");
                if (最终位置 != null) {
                    刷新上次();
                    刷新清除提示();
                    new MaterialAlertDialogBuilder(this, R.style.主题_对话框)
                            .setTitle("导出完成")
                            .setMessage("报告已保存到：\n" + 最终位置
                                    + "\n\n要现在打开看看吗？")
                            .setNegativeButton("稍后", null)
                            .setPositiveButton("查看报告", (弹窗, 按钮) -> 打开上次报告())
                            .show();
                } else {
                    界面工具.提示(this, "导出失败：" + (最终错误 == null ? "未知原因" : 最终错误));
                }
            });
        });
    }

    private void 打开上次报告() {
        if (!表格导出.有上次报告(this)) {
            界面工具.提示(this, "还没有导出过报告");
            return;
        }
        startActivity(new Intent(this, 报告内容页.class));
    }

    /** 清除本次数据：HTML 与本次范围内的记录一起删，删之前把范围写清楚。 */
    private void 确认清除() {
        boolean 有上次 = 偏好.上次导出起() > 0 && 偏好.上次导出止() > 0;
        final long 起 = 有上次 ? 偏好.上次导出起() : 本次摘要.起;
        final long 止 = 有上次 ? 偏好.上次导出止() : 本次摘要.止;
        final int 条数 = 有上次 ? 偏好.上次导出条数() : 本次摘要.记录数;
        String 范围 = (起 > 0 && 止 > 0)
                ? 时间格式.显示日期(起) + " 至 " + 时间格式.显示日期(止)
                : "本次范围";
        new MaterialAlertDialogBuilder(this, R.style.主题_对话框)
                .setTitle("清除本次数据？")
                .setMessage("将删除本次导出的 HTML 文件，以及 " + 范围 + " 的 " + 条数
                        + " 条记录。\n\n清完不能恢复，监控会继续记录之后的调用。")
                .setNegativeButton("取消", null)
                .setPositiveButton("清除", (弹窗, 按钮) -> 执行清除(起, 止))
                .show();
    }

    private void 执行清除(long 起, long 止) {
        后台.execute(() -> {
            int 删除文件 = 表格导出.删除本次导出(this);
            int 删除记录 = 0;
            if (起 > 0 && 止 > 0) {
                try {
                    删除记录 = 事件数据器.删除区间(起, 止);
                } catch (Throwable 忽略) {
                    // 记录没删干净也要把文件清掉的结果告诉用户
                }
            }
            final int 最终文件 = 删除文件;
            final int 最终记录 = 删除记录;
            runOnUiThread(() -> {
                if (isFinishing()) {
                    return;
                }
                界面工具.提示(this, "已清除 " + 最终文件 + " 份文件、" + 最终记录 + " 条记录");
                载入();
            });
        });
    }

    @Override
    protected void onDestroy() {
        if (后台 != null) {
            后台.shutdownNow();
            后台 = null;
        }
        super.onDestroy();
    }
}
