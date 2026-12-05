package com.jianji.permissionlens.界面;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.jianji.permissionlens.R;
import com.jianji.permissionlens.采集.后台运行读取器;
import com.jianji.permissionlens.工具.时间格式;
import com.jianji.permissionlens.工具.图标缓存;

import java.util.ArrayList;
import java.util.List;

/** 后台运行页：概览 + 第三方应用 + 系统应用，各占一段。 */
public class 后台运行适配器 extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static class 条目 {
        int 类型;
        String 文本;
        后台运行读取器.应用进程 应用;
    }

    private final List<条目> 数据 = new ArrayList<>();

    public void 提交(后台运行读取器.结果 结果) {
        数据.clear();
        条目 头部 = new 条目();
        头部.类型 = 0;
        头部.文本 = 结果 == null ? "" : 时间格式.显示(结果.时刻);
        数据.add(头部);

        if (结果 == null) {
            加分组("第三方应用", null);
            加空行("还没有读到进程列表，回到实时页等一轮采集后再来。");
            notifyDataSetChanged();
            return;
        }
        加分组("第三方应用 · " + 结果.第三方数量() + " 个", 结果.第三方);
        if (结果.第三方.isEmpty()) {
            加空行("没有第三方应用在后台运行。");
        }
        加分组("系统应用 · " + 结果.系统数量() + " 个", 结果.系统);
        if (结果.系统.isEmpty()) {
            加空行("没有系统应用在后台运行。");
        }
        notifyDataSetChanged();
    }

    private void 加分组(String 标题, List<后台运行读取器.应用进程> 应用列表) {
        条目 分组 = new 条目();
        分组.类型 = 1;
        分组.文本 = 标题;
        数据.add(分组);
        if (应用列表 == null) {
            return;
        }
        for (后台运行读取器.应用进程 应用 : 应用列表) {
            条目 行 = new 条目();
            行.类型 = 2;
            行.应用 = 应用;
            数据.add(行);
        }
    }

    private void 加空行(String 文本) {
        条目 行 = new 条目();
        行.类型 = 3;
        行.文本 = 文本;
        数据.add(行);
    }

    @Override
    public int getItemViewType(int 位置) {
        return 数据.get(位置).类型;
    }

    @Override
    public int getItemCount() {
        return 数据.size();
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup 父容器, int 类型) {
        LayoutInflater 布局器 = LayoutInflater.from(父容器.getContext());
        if (类型 == 0) {
            return new 头部持有(布局器.inflate(R.layout.item_bg_header, 父容器, false));
        }
        if (类型 == 1) {
            return new 分组持有(布局器.inflate(R.layout.item_bg_section, 父容器, false));
        }
        if (类型 == 3) {
            return new 空持有(布局器.inflate(R.layout.item_detail_empty, 父容器, false));
        }
        return new 应用持有(布局器.inflate(R.layout.item_bg_app, 父容器, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder 持有, int 位置) {
        条目 行 = 数据.get(位置);
        if (持有 instanceof 头部持有) {
            ((头部持有) 持有).绑定(行.文本);
            return;
        }
        if (持有 instanceof 分组持有) {
            ((TextView) 持有.itemView).setText(行.文本);
            return;
        }
        if (持有 instanceof 空持有) {
            ((TextView) 持有.itemView).setText(行.文本);
            return;
        }
        应用持有 应用行 = (应用持有) 持有;
        应用行.名称.setText(行.应用.名称);
        应用行.说明.setText(行.应用.进程数 > 1 ? (行.应用.进程数 + " 个进程") : "运行中");
        图标缓存.异步取(应用行.图标.getContext(), 行.应用.包名, 应用行.图标);
    }

    static class 头部持有 extends RecyclerView.ViewHolder {
        final TextView 第三方;
        final TextView 系统;
        final TextView 时间;

        头部持有(View 视图) {
            super(视图);
            第三方 = 视图.findViewById(R.id.bg_third_count);
            系统 = 视图.findViewById(R.id.bg_system_count);
            时间 = 视图.findViewById(R.id.bg_time);
        }

        void 绑定(String 时间文本) {
            后台运行读取器.结果 结果 = 后台运行读取器.最近结果();
            if (结果 == null) {
                第三方.setText("0");
                系统.setText("0");
                时间.setText(时间文本);
                return;
            }
            第三方.setText(String.valueOf(结果.第三方数量()));
            系统.setText(String.valueOf(结果.系统数量()));
            时间.setText(时间文本.isEmpty() ? "还没读到进程列表" : "更新于 " + 时间文本);
        }
    }

    static class 应用持有 extends RecyclerView.ViewHolder {
        final ImageView 图标;
        final TextView 名称;
        final TextView 说明;

        应用持有(View 视图) {
            super(视图);
            图标 = 视图.findViewById(R.id.bg_app_icon);
            名称 = 视图.findViewById(R.id.bg_app_name);
            说明 = 视图.findViewById(R.id.bg_app_meta);
        }
    }

    static class 分组持有 extends RecyclerView.ViewHolder {
        分组持有(View 视图) {
            super(视图);
        }
    }

    static class 空持有 extends RecyclerView.ViewHolder {
        空持有(View 视图) {
            super(视图);
        }
    }
}
