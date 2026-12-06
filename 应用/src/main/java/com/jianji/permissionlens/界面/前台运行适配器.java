package com.jianji.permissionlens.界面;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.jianji.permissionlens.R;
import com.jianji.permissionlens.工具.时间格式;
import com.jianji.permissionlens.工具.图标缓存;

import java.util.ArrayList;
import java.util.List;

/** 前台运行页：一个应用一行，右侧是本段记录里的调用次数。 */
public class 前台运行适配器 extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    public interface 点击回调 {
        void 点应用(String 包名, String 名称);
    }

    public static class 应用行 {
        public String 包名;
        public String 名称;
        public int 次数;
        public String 权限;
        public long 最近;
    }

    private static class 条目 {
        int 类型;
        String 文本;
        应用行 应用;
    }

    private final List<条目> 数据 = new ArrayList<>();
    private 点击回调 回调;

    public void 设置回调(点击回调 值) {
        回调 = 值;
    }

    public void 提交(int 应用数, int 调用次数, long 最近时刻, List<应用行> 列表) {
        数据.clear();
        条目 头部 = new 条目();
        头部.类型 = 0;
        头部.文本 = 最近时刻 <= 0 ? "" : 时间格式.显示(最近时刻);
        数据.add(头部);

        if (列表 == null || 列表.isEmpty()) {
            条目 空 = new 条目();
            空.类型 = 2;
            空.文本 = "这段时间还没有前台调用记录。\n让应用在前台用一次相机或定位，再回来看看。";
            数据.add(空);
            notifyDataSetChanged();
            return;
        }
        for (应用行 应用 : 列表) {
            条目 行 = new 条目();
            行.类型 = 1;
            行.应用 = 应用;
            数据.add(行);
        }
        notifyDataSetChanged();
    }

    /** 头部要显示的两个数：应用个数与调用次数。 */
    public int 应用数;
    public int 调用次数;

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
            return new 头部持有(布局器.inflate(R.layout.item_fg_header, 父容器, false));
        }
        if (类型 == 2) {
            return new 空持有(布局器.inflate(R.layout.item_detail_empty, 父容器, false));
        }
        return new 应用持有(布局器.inflate(R.layout.item_fg_app, 父容器, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder 持有, int 位置) {
        条目 行 = 数据.get(位置);
        if (持有 instanceof 头部持有) {
            ((头部持有) 持有).绑定(应用数, 调用次数, 行.文本);
            return;
        }
        if (持有 instanceof 空持有) {
            ((TextView) 持有.itemView).setText(行.文本);
            return;
        }
        应用持有 应用行 = (应用持有) 持有;
        应用行.名称.setText(行.应用.名称);
        应用行.详情.setText("最近 " + 行.应用.权限 + " · " + 时间格式.相对(行.应用.最近));
        应用行.次数.setText(行.应用.次数 + " 次");
        图标缓存.异步取(应用行.图标.getContext(), 行.应用.包名, 应用行.图标);
        应用行.itemView.setOnClickListener(视图 -> {
            if (回调 != null) {
                回调.点应用(行.应用.包名, 行.应用.名称);
            }
        });
    }

    static class 头部持有 extends RecyclerView.ViewHolder {
        final TextView 应用数;
        final TextView 调用次数;
        final TextView 时间;

        头部持有(View 视图) {
            super(视图);
            应用数 = 视图.findViewById(R.id.fg_app_count);
            调用次数 = 视图.findViewById(R.id.fg_call_count);
            时间 = 视图.findViewById(R.id.fg_time);
        }

        void 绑定(int 个应用, int 次调用, String 时间文本) {
            应用数.setText(String.valueOf(个应用));
            调用次数.setText(String.valueOf(次调用));
            时间.setText(时间文本.isEmpty() ? "还没读到记录" : "最近一条 " + 时间文本);
        }
    }

    static class 应用持有 extends RecyclerView.ViewHolder {
        final ImageView 图标;
        final TextView 名称;
        final TextView 详情;
        final TextView 次数;

        应用持有(View 视图) {
            super(视图);
            图标 = 视图.findViewById(R.id.fg_app_icon);
            名称 = 视图.findViewById(R.id.fg_app_name);
            详情 = 视图.findViewById(R.id.fg_app_detail);
            次数 = 视图.findViewById(R.id.fg_app_count);
        }
    }

    static class 空持有 extends RecyclerView.ViewHolder {
        空持有(View 视图) {
            super(视图);
        }
    }
}

