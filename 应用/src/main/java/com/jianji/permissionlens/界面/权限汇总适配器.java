package com.jianji.permissionlens.界面;

import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import com.jianji.permissionlens.R;
import com.jianji.permissionlens.工具.时间格式;
import com.jianji.permissionlens.模型.权限汇总;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** 权限汇总适配器：点一项进到二级页看明细。 */
public class 权限汇总适配器 extends RecyclerView.Adapter<权限汇总适配器.条目> {

    public interface 点击回调 {
        void 点击(权限汇总 项);
    }

    private final List<权限汇总> 数据 = new ArrayList<>();
    private final 点击回调 回调;

    public 权限汇总适配器() {
        this(null);
    }

    public 权限汇总适配器(点击回调 回调) {
        this.回调 = 回调;
        setHasStableIds(true);
    }

    public void 提交(List<权限汇总> 列表) {
        final List<权限汇总> 新数据 = 列表 == null ? new ArrayList<>() : new ArrayList<>(列表);
        final List<权限汇总> 旧数据 = new ArrayList<>(数据);
        DiffUtil.DiffResult 差异 = DiffUtil.calculateDiff(new DiffUtil.Callback() {
            @Override
            public int getOldListSize() {
                return 旧数据.size();
            }

            @Override
            public int getNewListSize() {
                return 新数据.size();
            }

            @Override
            public boolean areItemsTheSame(int 旧位置, int 新位置) {
                return Objects.equals(旧数据.get(旧位置).权限名, 新数据.get(新位置).权限名);
            }

            @Override
            public boolean areContentsTheSame(int 旧位置, int 新位置) {
                权限汇总 甲 = 旧数据.get(旧位置);
                权限汇总 乙 = 新数据.get(新位置);
                return 甲.总次数 == 乙.总次数
                        && 甲.前台次数 == 乙.前台次数
                        && 甲.后台次数 == 乙.后台次数
                        && 甲.最近时间 == 乙.最近时间
                        && Objects.equals(甲.中文名, 乙.中文名)
                        && Objects.equals(甲.说明, 乙.说明)
                        && Objects.equals(甲.头部应用, 乙.头部应用);
            }
        }, false);
        数据.clear();
        数据.addAll(新数据);
        差异.dispatchUpdatesTo(this);
    }

    public int 数量() {
        return 数据.size();
    }

    @Override
    public long getItemId(int 位置) {
        String 权限名 = 数据.get(位置).权限名;
        return 权限名 == null ? 位置 : 权限名.hashCode();
    }

    @NonNull
    @Override
    public 条目 onCreateViewHolder(@NonNull ViewGroup 父, int 类型) {
        View 视图 = LayoutInflater.from(父.getContext()).inflate(R.layout.item_perm_summary, 父, false);
        return new 条目(视图);
    }

    @Override
    public void onBindViewHolder(@NonNull 条目 持有, int 位置) {
        权限汇总 项 = 数据.get(位置);
        持有.名称.setText(项.中文名);
        持有.次数.setText(项.总次数 + " 次");

        StringBuilder 元信息 = new StringBuilder();
        元信息.append("今日 ").append(项.今日次数).append(" 次");
        元信息.append(" · 前台 ").append(项.前台次数).append(" / 后台 ").append(项.后台次数);
        if (项.最近时间 > 0) {
            元信息.append(" · 最近 ").append(时间格式.相对(项.最近时间));
        }
        持有.元信息.setText(元信息.toString());
        持有.应用.setText("主要来源：" + 项.头部应用);

        StringBuilder 原始 = new StringBuilder(项.权限名);
        String 说明 = 项.说明;
        if (TextUtils.isEmpty(说明)) {
            说明 = "系统自定义权限，暂无中文说明";
        }
        原始.append(" · ").append(说明);
        持有.原始.setText(原始.toString());

        持有.itemView.setOnClickListener(视图 -> {
            if (回调 != null) {
                回调.点击(项);
            }
        });
    }

    @Override
    public int getItemCount() {
        return 数据.size();
    }

    static class 条目 extends RecyclerView.ViewHolder {
        final TextView 名称;
        final TextView 次数;
        final TextView 元信息;
        final TextView 应用;
        final TextView 原始;

        条目(@NonNull View 视图) {
            super(视图);
            名称 = 视图.findViewById(R.id.sum_name);
            次数 = 视图.findViewById(R.id.sum_count);
            元信息 = 视图.findViewById(R.id.sum_meta);
            应用 = 视图.findViewById(R.id.sum_apps);
            原始 = 视图.findViewById(R.id.sum_raw);
        }
    }
}
