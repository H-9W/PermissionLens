package com.jianji.permissionlens.界面;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.jianji.permissionlens.R;
import com.jianji.permissionlens.工具.权限词典;
import com.jianji.permissionlens.工具.时间格式;
import com.jianji.permissionlens.工具.图标缓存;
import com.jianji.permissionlens.模型.权限应用用量;

import java.util.ArrayList;
import java.util.List;

/** 权限详情页的列表：一条头部（权限说明与统计）+ 每个用过它的应用一行。 */
public class 权限详情适配器 extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    public static class 汇总 {
        public String 中文名 = "";
        public String 权限名 = "";
        public String 说明 = "";
        public boolean 已加载;
        public int 总次数;
        public int 应用数;
        public int 前台次数;
        public int 后台次数;
        public long 最早;
        public long 最晚;
    }

    public interface 点击 {
        void 应用(权限应用用量 项);
    }

    private final 汇总 头部 = new 汇总();
    private final List<权限应用用量> 数据 = new ArrayList<>();
    private 点击 监听;

    public void 设置点击(点击 监听) {
        this.监听 = 监听;
    }

    public void 提交(汇总 汇, List<权限应用用量> 列表) {
        头部.中文名 = 汇.中文名;
        头部.权限名 = 汇.权限名;
        头部.说明 = 汇.说明;
        头部.已加载 = 汇.已加载;
        头部.总次数 = 汇.总次数;
        头部.应用数 = 汇.应用数;
        头部.前台次数 = 汇.前台次数;
        头部.后台次数 = 汇.后台次数;
        头部.最早 = 汇.最早;
        头部.最晚 = 汇.最晚;
        数据.clear();
        if (列表 != null) {
            数据.addAll(列表);
        }
        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int 位置) {
        if (位置 == 0) {
            return 0;
        }
        return 数据.isEmpty() ? 2 : 1;
    }

    @Override
    public int getItemCount() {
        if (数据.isEmpty()) {
            return 头部.已加载 ? 2 : 1;
        }
        return 1 + 数据.size();
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup 父容器, int 类型) {
        LayoutInflater 布局器 = LayoutInflater.from(父容器.getContext());
        if (类型 == 0) {
            return new 头部持有(布局器.inflate(R.layout.item_perm_detail_header, 父容器, false));
        }
        if (类型 == 2) {
            return new 空持有(布局器.inflate(R.layout.item_detail_empty, 父容器, false));
        }
        return new 应用持有(布局器.inflate(R.layout.item_perm_app, 父容器, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder 持有, int 位置) {
        if (持有 instanceof 头部持有) {
            ((头部持有) 持有).绑定(头部);
            return;
        }
        if (持有 instanceof 空持有) {
            ((TextView) 持有.itemView).setText(
                    "这个权限暂时没有使用记录。开启实时监控后，有人用了就会出现在这里。");
            return;
        }
        权限应用用量 项 = 数据.get(位置 - 1);
        应用持有 行 = (应用持有) 持有;
        行.名称.setText(项.名称);
        行.元信息.setText("前台 " + 项.前台次数 + " 次 · 后台 " + 项.后台次数 + " 次");
        行.时间.setText("第一次 " + 时间格式.相对(项.最早时间)
                + " · 最近 " + 时间格式.相对(项.最晚时间));
        行.次数.setText(项.次数 + " 次");
        图标缓存.异步取(行.图标.getContext(), 项.包名, 行.图标);
        行.itemView.setOnClickListener(视图 -> {
            if (监听 != null) {
                监听.应用(项);
            }
        });
    }

    static class 头部持有 extends RecyclerView.ViewHolder {
        final TextView 标题;
        final TextView 原始;
        final TextView 说明;
        final TextView 总数;
        final TextView 应用数;
        final TextView 前后台;
        final TextView 时间;
        final TextView 副标题;

        头部持有(View 视图) {
            super(视图);
            标题 = 视图.findViewById(R.id.perm_head_title);
            原始 = 视图.findViewById(R.id.perm_head_raw);
            说明 = 视图.findViewById(R.id.perm_head_desc);
            总数 = 视图.findViewById(R.id.perm_stat_total);
            应用数 = 视图.findViewById(R.id.perm_stat_apps);
            前后台 = 视图.findViewById(R.id.perm_stat_split);
            时间 = 视图.findViewById(R.id.perm_stat_time);
            副标题 = 视图.findViewById(R.id.perm_detail_subtitle);
        }

        void 绑定(汇总 汇) {
            标题.setText(汇.中文名);
            原始.setText(汇.权限名);
            说明.setText(权限词典.说明文案(汇.说明));
            if (!汇.已加载) {
                总数.setText("—");
                应用数.setText("—");
                前后台.setText("正在统计…");
                时间.setText("");
                副标题.setText("正在整理这个权限的使用记录");
                return;
            }
            总数.setText(String.valueOf(汇.总次数));
            应用数.setText(String.valueOf(汇.应用数));
            前后台.setText("前台 " + 汇.前台次数 + " 次 · 后台 " + 汇.后台次数 + " 次");
            if (汇.最晚 > 0) {
                时间.setText("第一次 " + 时间格式.显示(汇.最早)
                        + "（" + 时间格式.相对(汇.最早) + "）\n最近一次 "
                        + 时间格式.显示(汇.最晚) + "（" + 时间格式.相对(汇.最晚) + "）");
            } else {
                时间.setText("还没有使用记录");
            }
            副标题.setText(汇.应用数 == 0
                    ? "还没有应用用过这个权限"
                    : "按使用次数从多到少排列，点一个应用可以看它的全部权限");
        }
    }

    static class 应用持有 extends RecyclerView.ViewHolder {
        final ImageView 图标;
        final TextView 名称;
        final TextView 元信息;
        final TextView 时间;
        final TextView 次数;

        应用持有(View 视图) {
            super(视图);
            图标 = 视图.findViewById(R.id.perm_app_icon);
            名称 = 视图.findViewById(R.id.perm_app_name);
            元信息 = 视图.findViewById(R.id.perm_app_meta);
            时间 = 视图.findViewById(R.id.perm_app_time);
            次数 = 视图.findViewById(R.id.perm_app_count);
        }
    }

    static class 空持有 extends RecyclerView.ViewHolder {
        空持有(View 视图) {
            super(视图);
        }
    }
}
