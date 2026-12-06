package com.jianji.permissionlens.界面;

import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.core.content.ContextCompat;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.button.MaterialButton;
import com.jianji.permissionlens.R;
import com.jianji.permissionlens.工具.界面工具;
import com.jianji.permissionlens.壳层.执行结果;
import com.jianji.permissionlens.壳层.命令守卫;
import com.jianji.permissionlens.壳层.通道网关;
import com.jianji.permissionlens.模型.权限条目;
import com.jianji.permissionlens.存储.管控日志数据器;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** 权限管控底部弹窗：授予、仅前台、拒绝、恢复默认。 */
public class 管控底部弹窗 extends BottomSheetDialogFragment {

    private static final String 参数_包名 = "包名";
    private static final String 参数_应用名 = "应用名";
    private static final String 参数_权限名 = "权限名";
    private static final String 参数_中文名 = "中文名";
    private static final String 参数_操作名 = "操作名";
    private static final String 参数_当前 = "当前状态";
    private static final String 参数_可管控 = "可管控";

    private static final String 键_允许 = "允许";
    private static final String 键_仅前台 = "仅前台";
    private static final String 键_拒绝 = "拒绝";
    private static final String 键_默认 = "默认";

    /** 修改完成回调。 */
    public interface 回调 {
        void 已修改(String 包名, String 权限名, boolean 成功, String 说明);
    }

    private 回调 回调接口;
    private ExecutorService 后台;
    private MaterialButton 确定按钮;
    private RadioGroup 选项组;

    private String 包名 = "";
    private String 应用名 = "";
    private String 权限名 = "";
    private String 中文名 = "";
    private String 操作名 = "";
    private boolean 允许管控;

    public static 管控底部弹窗 创建(String 应用名, String 包名, 权限条目 条目) {
        管控底部弹窗 弹窗 = new 管控底部弹窗();
        Bundle 参数 = new Bundle();
        参数.putString(参数_包名, 包名);
        参数.putString(参数_应用名, 应用名);
        参数.putString(参数_权限名, 条目.权限名);
        参数.putString(参数_中文名, 条目.中文名);
        参数.putString(参数_操作名, 条目.操作名);
        参数.putInt(参数_当前, 条目.状态码());
        参数.putBoolean(参数_可管控, 条目.允许管控);
        弹窗.setArguments(参数);
        return 弹窗;
    }

    public void 设置回调(回调 监听) {
        回调接口 = 监听;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater 布局器, @Nullable ViewGroup 父容器,
                             @Nullable Bundle 状态) {
        return 布局器.inflate(R.layout.sheet_control, 父容器, false);
    }

    @Override
    public void onViewCreated(@NonNull View 视图, @Nullable Bundle 状态) {
        super.onViewCreated(视图, 状态);
        后台 = Executors.newSingleThreadExecutor();
        Bundle 参数 = getArguments();
        if (参数 != null) {
            包名 = 参数.getString(参数_包名, "");
            应用名 = 参数.getString(参数_应用名, "");
            权限名 = 参数.getString(参数_权限名, "");
            中文名 = 参数.getString(参数_中文名, "");
            操作名 = 参数.getString(参数_操作名, "");
            允许管控 = 参数.getBoolean(参数_可管控, false);
        }

        TextView 应用文本 = 视图.findViewById(R.id.ctrl_app);
        应用文本.setText(应用名 + " · " + 包名);

        TextView 权限文本 = 视图.findViewById(R.id.ctrl_perm);
        权限文本.setText(中文名.isEmpty() ? 权限名 : 中文名);

        TextView 当前文本 = 视图.findViewById(R.id.ctrl_current);
        当前文本.setText("当前状态：" + 状态文案());

        选项组 = 视图.findViewById(R.id.ctrl_options);
        构建选项();

        TextView 提示文本 = 视图.findViewById(R.id.ctrl_warn);
        提示文本.setText("修改通过 Root / Shizuku 写入系统，立即生效。"
                + "“仅前台”要求应用处于前台才可用该权限；若系统策略固定该权限，修改可能被忽略。");

        确定按钮 = 视图.findViewById(R.id.ctrl_ok);
        确定按钮.setOnClickListener(视图对象 -> {
            int 选中 = 选项组.getCheckedRadioButtonId();
            RadioButton 按钮 = 视图.findViewById(选中);
            if (按钮 == null) {
                界面工具.提示(requireContext(), "请先选择一种管控方式");
                return;
            }
            执行修改(String.valueOf(按钮.getTag()));
        });
        视图.findViewById(R.id.ctrl_cancel).setOnClickListener(视图对象 -> dismiss());
    }

    private void 构建选项() {
        int 当前 = getArguments() == null ? 0 : getArguments().getInt(参数_当前, 0);
        添加选项(键_允许, "允许（完全授予）", "授予运行时权限，并允许该操作", 允许管控, 当前 == 权限条目.状态_已授予);
        添加选项(键_仅前台, "仅前台允许", "应用切到后台后自动禁止使用", !操作名.isEmpty(), 当前 == 权限条目.状态_仅前台);
        添加选项(键_拒绝, "拒绝（禁止使用）", "撤销运行时权限，并禁止该操作", 允许管控, 当前 == 权限条目.状态_已拒绝);
        添加选项(键_默认, "恢复系统默认", "清除本应用的管控设置，回到系统默认", !操作名.isEmpty(), false);
        if (选项组.getChildCount() == 0) {
            TextView 说明 = new TextView(requireContext());
            说明.setText("该权限由系统策略固定，无法在此修改。");
            说明.setTextSize(13f);
            选项组.addView(说明);
            确定按钮.setEnabled(false);
        }
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle 状态) {
        // 换掉默认主题，否则面板底是 Material 自动叠出来的紫灰色，跟整套界面对不上
        return new BottomSheetDialog(requireContext(), R.style.主题_底部面板);
    }

    private void 添加选项(String 键, String 标题, String 说明, boolean 可用, boolean 选中) {
        if (!可用) {
            return;
        }
        RadioButton 按钮 = new RadioButton(requireContext());
        按钮.setId(View.generateViewId());
        // 第一行是选项名（粗），第二行是解释（灰一点、小一点），不再一行同样粗细
        android.text.SpannableStringBuilder 文本 = new android.text.SpannableStringBuilder();
        文本.append(标题);
        文本.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD),
                0, 标题.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        文本.append("\n").append(说明);
        文本.setSpan(new android.text.style.ForegroundColorSpan(
                        ContextCompat.getColor(requireContext(), R.color.文本次级)),
                标题.length() + 1, 文本.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        文本.setSpan(new android.text.style.RelativeSizeSpan(0.86f),
                标题.length() + 1, 文本.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        按钮.setText(文本);
        按钮.setTextSize(14.5f);
        按钮.setTextColor(ContextCompat.getColor(requireContext(), R.color.文本主));
        按钮.setButtonTintList(AppCompatResources.getColorStateList(requireContext(), R.color.radio_tint));
        按钮.setTag(键);
        按钮.setPadding(按钮.getPaddingLeft(), 界面工具.转像素(requireContext(), 9),
                按钮.getPaddingRight(), 界面工具.转像素(requireContext(), 9));
        RadioGroup.LayoutParams 布局 = new RadioGroup.LayoutParams(
                RadioGroup.LayoutParams.MATCH_PARENT, RadioGroup.LayoutParams.WRAP_CONTENT);
        选项组.addView(按钮, 布局);
        if (选中) {
            选项组.check(按钮.getId());
        }
    }

    private String 状态文案() {
        int 当前 = getArguments() == null ? 0 : getArguments().getInt(参数_当前, 0);
        switch (当前) {
            case 权限条目.状态_已授予:
                return "已授予";
            case 权限条目.状态_仅前台:
                return "仅前台";
            case 权限条目.状态_已拒绝:
                return "已拒绝";
            case 权限条目.状态_系统固定:
                return "系统固定";
            default:
                return "未申请 / 默认";
        }
    }

    private String 组装命令(String 键) {
        if (!命令守卫.合法包名(包名) || !命令守卫.合法权限(权限名)) {
            return "";
        }
        String 前缀 = "appops set " + 包名 + " " + 操作名;
        boolean 有操作 = 命令守卫.合法操作(操作名);
        if (键_允许.equals(键) && 允许管控) {
            return 有操作
                    ? "pm grant " + 包名 + " " + 权限名 + "; " + 前缀 + " allow"
                    : "pm grant " + 包名 + " " + 权限名;
        }
        if (键_拒绝.equals(键) && 允许管控) {
            return 有操作
                    ? "pm revoke " + 包名 + " " + 权限名 + "; " + 前缀 + " ignore"
                    : "pm revoke " + 包名 + " " + 权限名;
        }
        if (键_仅前台.equals(键) && 有操作) {
            return 前缀 + " foreground";
        }
        if (键_默认.equals(键) && 有操作) {
            return 前缀 + " default";
        }
        return "";
    }

    private void 执行修改(String 键) {
        String 命令 = 组装命令(键);
        if (命令.isEmpty()) {
            界面工具.提示(requireContext(), "该选项在当前系统上不可用");
            return;
        }
        if (!通道网关.可用()) {
            界面工具.提示(requireContext(), "请先授予 Root 或 Shizuku 权限");
            return;
        }
        确定按钮.setEnabled(false);
        确定按钮.setText("正在修改…");
        后台.execute(() -> {
            执行结果 结果 = 通道网关.执行(命令, 15000);
            boolean 成功 = 结果.成功();
            String 说明 = 成功 ? ("已执行：" + 命令) : 结果.摘要();
            try {
                管控日志数据器.记录(包名, 权限名, 键, 成功, 说明);
            } catch (Throwable 忽略) {
                // 审计写入失败不影响结果
            }
            if (!isAdded()) {
                return;
            }
            requireActivity().runOnUiThread(() -> {
                界面工具.提示(requireContext(), 成功 ? ("已设为" + 键) : ("修改失败：" + 结果.摘要()));
                if (回调接口 != null) {
                    回调接口.已修改(包名, 权限名, 成功, 说明);
                }
                dismissAllowingStateLoss();
            });
        });
    }

    @Override
    public void onDestroyView() {
        if (后台 != null) {
            后台.shutdownNow();
            后台 = null;
        }
        super.onDestroyView();
    }
}
