package com.jianji.permissionlens.界面;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import com.jianji.permissionlens.R;
import com.jianji.permissionlens.工具.界面工具;
import com.jianji.permissionlens.工具.图标缓存;
import com.jianji.permissionlens.工具.时间格式;
import com.jianji.permissionlens.模型.应用信息;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** 应用列表适配器。用 DiffUtil 局部刷新，滚动和筛选都不会整屏闪。 */
public class 应用适配器 extends RecyclerView.Adapter<应用适配器.条目> {

    public interface 点击监听 {
        void 点击(应用信息 应用);
    }

    private final List<应用信息> 数据 = new ArrayList<>();
    private final 点击监听 监听;

    public 应用适配器(点击监听 监听) {
        this.监听 = 监听;
        setHasStableIds(true);
    }

    public void 提交(List<应用信息> 列表) {
        List<应用信息> 新数据 = 列表 == null ? new ArrayList<>() : new ArrayList<>(列表);
        DiffUtil.DiffResult 差异 = DiffUtil.calculateDiff(new DiffUtil.Callback() {
            @Override
            public int getOldListSize() {
                return 数据.size();
            }

            @Override
            public int getNewListSize() {
                return 新数据.size();
            }

            @Override
            public boolean areItemsTheSame(int 旧位置, int 新位置) {
                return Objects.equals(数据.get(旧位置).包名, 新数据.get(新位置).包名);
            }

            @Override
            public boolean areContentsTheSame(int 旧位置, int 新位置) {
                应用信息 甲 = 数据.get(旧位置);
                应用信息 乙 = 新数据.get(新位置);
                return Objects.equals(甲.名称, 乙.名称)
                        && 甲.系统应用 == 乙.系统应用
                        && 甲.权限总数 == 乙.权限总数
                        && 甲.已授予数 == 乙.已授予数
                        && 甲.最近使用时间 == 乙.最近使用时间
                        && Objects.equals(甲.最近使用摘要, 乙.最近使用摘要);
            }
        }, true);
        数据.clear();
        数据.addAll(新数据);
        差异.dispatchUpdatesTo(this);
    }

    public int 数量() {
        return 数据.size();
    }

    @Override
    public long getItemId(int 位置) {
        String 包名 = 数据.get(位置).包名;
        return 包名 == null ? 位置 : 包名.hashCode();
    }

    @NonNull
    @Override
    public 条目 onCreateViewHolder(@NonNull ViewGroup 父, int 类型) {
        View 视图 = LayoutInflater.from(父.getContext()).inflate(R.layout.item_app, 父, false);
        return new 条目(视图);
    }

    @Override
    public void onBindViewHolder(@NonNull 条目 持有, int 位置) {
        应用信息 应用 = 数据.get(位置);
        持有.名称.setText(应用.名称 == null || 应用.名称.isEmpty() ? 应用.包名 : 应用.名称);
        持有.包名.setText(应用.包名);

        StringBuilder 说明 = new StringBuilder();
        说明.append(应用.身份文案());
        if (应用.权限总数 > 0) {
            说明.append(" · 已授予 ").append(应用.已授予数).append("/").append(应用.权限总数).append(" 项");
        }
        if (应用.最近使用时间 > 0) {
            说明.append(" · ").append(时间格式.相对(应用.最近使用时间)).append("用过 ")
                    .append(应用.最近使用摘要);
        }
        持有.说明.setText(说明.toString());

        图标缓存.异步取(持有.图标.getContext(), 应用.包名, 持有.图标);

        GradientDrawable 背景 = new GradientDrawable();
        背景.setCornerRadius(界面工具.转像素(持有.徽标.getContext(), 20));
        背景.setColor(应用.系统应用 ? Color.parseColor("#E8EAF6") : Color.parseColor("#E0F2F1"));
        持有.徽标.setBackground(背景);
        持有.徽标.setText(应用.系统应用 ? "系统" : "第三方");
        持有.徽标.setTextColor(Color.parseColor("#1F2A37"));

        持有.根.setOnClickListener(视图 -> {
            if (监听 != null) {
                监听.点击(应用);
            }
        });
    }

    @Override
    public int getItemCount() {
        return 数据.size();
    }

    static class 条目 extends RecyclerView.ViewHolder {
        final View 根;
        final ImageView 图标;
        final TextView 名称;
        final TextView 包名;
        final TextView 说明;
        final TextView 徽标;

        条目(@NonNull View 视图) {
            super(视图);
            根 = 视图;
            图标 = 视图.findViewById(R.id.item_app_icon);
            名称 = 视图.findViewById(R.id.item_app_name);
            包名 = 视图.findViewById(R.id.item_app_pkg);
            说明 = 视图.findViewById(R.id.item_app_meta);
            徽标 = 视图.findViewById(R.id.item_app_badge);
        }
    }
}
