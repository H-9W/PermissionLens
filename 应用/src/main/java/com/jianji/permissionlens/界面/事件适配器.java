package com.jianji.permissionlens.界面;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.jianji.permissionlens.R;
import com.jianji.permissionlens.采集.双重校准器;
import com.jianji.permissionlens.工具.界面工具;
import com.jianji.permissionlens.工具.图标缓存;
import com.jianji.permissionlens.工具.时间格式;
import com.jianji.permissionlens.模型.权限事件;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 权限使用时间轴适配器。 */
public class 事件适配器 extends RecyclerView.Adapter<事件适配器.条目> {

    public interface 点击监听 {
        void 点击(权限事件 事件);
    }

    private final List<权限事件> 数据 = new ArrayList<>();
    private final Map<String, String> 名称表 = new HashMap<>();
    private final 点击监听 监听;
    private final int 上限;

    public 事件适配器(点击监听 监听, int 上限) {
        this.监听 = 监听;
        this.上限 = 上限;
    }

    public void 设置名称表(Map<String, String> 表) {
        名称表.clear();
        if (表 != null) {
            名称表.putAll(表);
        }
        notifyDataSetChanged();
    }

    public void 提交(List<权限事件> 列表) {
        数据.clear();
        if (列表 != null) {
            数据.addAll(列表);
        }
        notifyDataSetChanged();
    }

    public void 头部插入(List<权限事件> 列表) {
        if (列表 == null || 列表.isEmpty()) {
            return;
        }
        数据.addAll(0, 列表);
        notifyItemRangeInserted(0, 列表.size());
        int 超出 = 数据.size() - 上限;
        if (超出 > 0) {
            int 起点 = 数据.size() - 超出;
            for (int 序号 = 0; 序号 < 超出; 序号++) {
                数据.remove(数据.size() - 1);
            }
            notifyItemRangeRemoved(起点, 超出);
        }
    }

    public List<权限事件> 数据() {
        return 数据;
    }

    @NonNull
    @Override
    public 条目 onCreateViewHolder(@NonNull ViewGroup 父, int 类型) {
        View 视图 = LayoutInflater.from(父.getContext()).inflate(R.layout.item_event, 父, false);
        return new 条目(视图);
    }

    @Override
    public void onBindViewHolder(@NonNull 条目 持有, int 位置) {
        权限事件 事件 = 数据.get(位置);
        绑定行(持有.根, 事件, 名称表);
        持有.根.setOnClickListener(视图 -> {
            if (监听 != null) {
                监听.点击(事件);
            }
        });
    }

    @Override
    public int getItemCount() {
        return 数据.size();
    }

    /** 供详情页复用同一套展示样式。 */
    public static void 绑定行(View 视图, 权限事件 事件, Map<String, String> 名称表) {
        TextView 时间 = 视图.findViewById(R.id.event_time);
        TextView 应用 = 视图.findViewById(R.id.event_app);
        TextView 权限 = 视图.findViewById(R.id.event_perm);
        TextView 标签 = 视图.findViewById(R.id.event_tag);
        TextView 结果 = 视图.findViewById(R.id.event_result);
        ImageView 图标 = 视图.findViewById(R.id.event_icon);

        时间.setText(时间格式.时钟(事件.时间));

        String 名称 = 名称表 == null ? null : 名称表.get(事件.包名);
        if (名称 == null || 名称.isEmpty()) {
            名称 = 事件.包名;
        }
        应用.setText(名称);
        权限.setText(事件.权限中文);
        标签.setText(事件.前后台文案());
        标签.setBackground(圆角标签(视图.getContext(), 事件.前后台文案()));

        String 结果文本 = 事件.结果 == null || 事件.结果.isEmpty() ? "未知" : 事件.结果;
        结果.setText(结果文本);
        if ("允许".equals(结果文本)) {
            结果.setTextColor(Color.parseColor("#1B7F4B"));
        } else if ("拒绝".equals(结果文本)) {
            结果.setTextColor(Color.parseColor("#B3261E"));
        } else {
            结果.setTextColor(Color.parseColor("#6B7280"));
        }

        图标缓存.异步取(视图.getContext(), 事件.包名, 图标);

        TextView 校准 = 视图.findViewById(R.id.event_calib);
        if (校准 != null) {
            绑校准标(校准, 事件.校准);
        }
    }

    /** 双路核对标：一致不打扰（只有补正与存疑才显示），存疑用琥珀色提醒。 */
    private static void 绑校准标(TextView 视图, String 校准) {
        if (校准 == null || 校准.isEmpty() || 双重校准器.一致.equals(校准)) {
            视图.setVisibility(View.GONE);
            return;
        }
        视图.setVisibility(View.VISIBLE);
        视图.setText(校准);
        if (双重校准器.存疑.equals(校准)) {
            视图.setBackgroundResource(R.drawable.bg_calib_warn);
            视图.setTextColor(Color.parseColor("#8A5A0B"));
        } else {
            视图.setBackgroundResource(R.drawable.bg_calib_tag);
            视图.setTextColor(Color.parseColor("#0B7A5D"));
        }
    }

    private static GradientDrawable 圆角标签(Context 上下文, String 前后台) {
        GradientDrawable 背景 = new GradientDrawable();
        背景.setCornerRadius(界面工具.转像素(上下文, 10));
        if ("前台".equals(前后台)) {
            背景.setColor(Color.parseColor("#DFF3E4"));
        } else if ("后台".equals(前后台)) {
            背景.setColor(Color.parseColor("#FFEFD5"));
        } else {
            背景.setColor(Color.parseColor("#ECEFF1"));
        }
        return 背景;
    }

    static class 条目 extends RecyclerView.ViewHolder {
        final View 根;

        条目(@NonNull View 视图) {
            super(视图);
            根 = 视图;
        }
    }
}
