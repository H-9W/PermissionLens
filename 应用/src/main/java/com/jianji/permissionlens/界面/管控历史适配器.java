package com.jianji.permissionlens.界面;

import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.jianji.permissionlens.R;
import com.jianji.permissionlens.工具.图标缓存;
import com.jianji.permissionlens.工具.管控命令;
import com.jianji.permissionlens.工具.权限词典;
import com.jianji.permissionlens.工具.时间格式;
import com.jianji.permissionlens.模型.管控记录;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 管控历史列表：一条一行，时间 / 应用 / 权限 / 动作 / 结果。 */
public class 管控历史适配器 extends RecyclerView.Adapter<管控历史适配器.持有> {

    public interface 点击 {
        void 点击(管控记录 记录);
    }

    private final List<管控记录> 列表 = new ArrayList<>();
    private final Map<String, String> 名称表 = new HashMap<>();
    private final 点击 回调;

    public 管控历史适配器(点击 回调) {
        this.回调 = 回调;
    }

    public void 提交(List<管控记录> 数据, Map<String, String> 名称) {
        列表.clear();
        if (数据 != null) {
            列表.addAll(数据);
        }
        名称表.clear();
        if (名称 != null) {
            名称表.putAll(名称);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public 持有 onCreateViewHolder(@NonNull ViewGroup 父, int 类型) {
        View 行 = LayoutInflater.from(父.getContext()).inflate(R.layout.item_control_log, 父, false);
        return new 持有(行);
    }

    @Override
    public void onBindViewHolder(@NonNull 持有 行, int 位置) {
        管控记录 记录 = 列表.get(位置);
        行.日期.setText(时间格式.月日(记录.时间));
        行.时刻.setText(时间格式.时分(记录.时间));
        图标缓存.异步取(行.itemView.getContext(), 记录.包名, 行.图标);

        String 名称 = 名称表.get(记录.包名);
        行.应用.setText(TextUtils.isEmpty(名称) ? 记录.包名 : 名称);

        String 权限中文 = 权限词典.权限中文(记录.目标);
        行.权限.setText(TextUtils.isEmpty(权限中文) ? 记录.目标 : 权限中文);

        StringBuilder 动作 = new StringBuilder(管控命令.动作文案(记录.动作));
        if (!记录.成功) {
            String 原因 = 一行(记录.说明);
            if (!原因.isEmpty()) {
                动作.append(" · ").append(原因);
            }
        }
        行.动作.setText(动作.toString());

        int 文字色 = ContextCompat.getColor(行.itemView.getContext(),
                记录.成功 ? R.color.状态_允许 : R.color.状态_拒绝);
        行.结果.setText(记录.成功 ? "成功" : "失败");
        行.结果.setTextColor(文字色);
        行.结果.setBackgroundResource(记录.成功
                ? R.drawable.bg_status_granted : R.drawable.bg_status_denied);

        行.itemView.setOnClickListener(视图 -> {
            if (回调 != null) {
                回调.点击(记录);
            }
        });
    }

    @Override
    public int getItemCount() {
        return 列表.size();
    }

    /** 说明里常带换行和整条命令，列表行只留一句能看懂的原因。 */
    private static String 一行(String 文本) {
        if (TextUtils.isEmpty(文本)) {
            return "";
        }
        String 干净 = 文本.replace('\n', ' ').replace('\r', ' ').trim();
        return 干净.length() > 46 ? 干净.substring(0, 46) + "…" : 干净;
    }

    static class 持有 extends RecyclerView.ViewHolder {
        final TextView 日期;
        final TextView 时刻;
        final ImageView 图标;
        final TextView 应用;
        final TextView 权限;
        final TextView 动作;
        final TextView 结果;

        持有(View 行) {
            super(行);
            日期 = 行.findViewById(R.id.ctl_date);
            时刻 = 行.findViewById(R.id.ctl_time);
            图标 = 行.findViewById(R.id.ctl_icon);
            应用 = 行.findViewById(R.id.ctl_app);
            权限 = 行.findViewById(R.id.ctl_perm);
            动作 = 行.findViewById(R.id.ctl_action);
            结果 = 行.findViewById(R.id.ctl_result);
        }
    }
}
