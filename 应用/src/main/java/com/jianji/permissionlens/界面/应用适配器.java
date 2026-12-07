package com.jianji.permissionlens.界面;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import com.jianji.permissionlens.R;
import com.jianji.permissionlens.工具.界面工具;
import com.jianji.permissionlens.工具.图标缓存;
import com.jianji.permissionlens.工具.时间格式;
import com.jianji.permissionlens.模型.应用信息;
import com.jianji.permissionlens.模型.风险画像;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 应用列表适配器。
 *
 * 1.1：差异计算挪到后台线程，主线程只做最后的局部刷新；
 * 徽标背景只建一次，滚动时不再每个条目都新建 Drawable。
 */
public class 应用适配器 extends RecyclerView.Adapter<应用适配器.条目> {

    public interface 点击监听 {
        void 点击(应用信息 应用);
    }

    private final List<应用信息> 数据 = new ArrayList<>();
    private final 点击监听 监听;
    private final ExecutorService 差异线程 = Executors.newSingleThreadExecutor();
    private final Handler 主线程 = new Handler(Looper.getMainLooper());
    private int 版本;
    private GradientDrawable 第三方背景;
    private GradientDrawable 系统背景;

    public 应用适配器(点击监听 监听) {
        this.监听 = 监听;
        setHasStableIds(true);
    }

    public void 提交(List<应用信息> 列表) {
        final List<应用信息> 新数据 = 列表 == null ? new ArrayList<>() : new ArrayList<>(列表);
        final List<应用信息> 旧数据 = new ArrayList<>(数据);
        final int 本次版本 = ++版本;
        差异线程.execute(() -> {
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
                    return Objects.equals(旧数据.get(旧位置).包名, 新数据.get(新位置).包名);
                }

                @Override
                public boolean areContentsTheSame(int 旧位置, int 新位置) {
                    应用信息 甲 = 旧数据.get(旧位置);
                    应用信息 乙 = 新数据.get(新位置);
                    return Objects.equals(甲.名称, 乙.名称)
                            && 甲.系统应用 == 乙.系统应用
                            && 甲.权限总数 == 乙.权限总数
                            && 甲.已授予数 == 乙.已授予数
                            && 甲.最近使用时间 == 乙.最近使用时间
                            && Objects.equals(甲.最近使用摘要, 乙.最近使用摘要)
                            && 分数(甲) == 分数(乙);
                }
            }, false);
            主线程.post(() -> {
                if (本次版本 != 版本) {
                    return;
                }
                数据.clear();
                数据.addAll(新数据);
                差异.dispatchUpdatesTo(this);
            });
        });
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
        // 「第三方 / 系统」右边已经有胶囊了，这里不再重复
        if (应用.权限总数 > 0) {
            说明.append("已授予 ").append(应用.已授予数).append("/").append(应用.权限总数).append(" 项");
        }
        if (应用.最近使用时间 > 0) {
            if (说明.length() > 0) {
                说明.append(" · ");
            }
            // 只报“多久前用过”，具体哪个权限留给详情页，行内不塞长句
            说明.append(时间格式.相对(应用.最近使用时间)).append("用过");
        }
        持有.说明.setText(说明.length() == 0 ? "还没有权限记录" : 说明.toString());

        图标缓存.异步取(持有.图标.getContext(), 应用.包名, 持有.图标);

        风险画像 风险 = 应用.风险;
        if (风险 != null && 风险.需要关注()) {
            持有.风险.setVisibility(View.VISIBLE);
            持有.风险.setText(风险.档位名() + " " + 风险.分数);
            持有.风险.setTextColor(档位颜色(持有.风险.getContext(), 风险.档位));
        } else {
            持有.风险.setVisibility(View.GONE);
        }

        持有.徽标.setBackground(取徽标背景(持有.徽标.getContext(), 应用.系统应用));
        持有.徽标.setText(应用.系统应用 ? "系统" : "第三方");

        持有.根.setOnClickListener(视图 -> {
            if (监听 != null) {
                监听.点击(应用);
            }
        });
    }

    /** 档位色：极高红、高橙，其余用弱文本色（列表里本来也只显示这两档）。 */
    static int 档位颜色(Context 上下文, int 档位) {
        if (档位 >= 风险画像.档_极高) {
            return ContextCompat.getColor(上下文, R.color.状态_拒绝);
        }
        if (档位 >= 风险画像.档_高) {
            return ContextCompat.getColor(上下文, R.color.状态_仅前台);
        }
        return ContextCompat.getColor(上下文, R.color.文本次级);
    }

    private static int 分数(应用信息 应用) {
        return 应用 == null || 应用.风险 == null ? -1 : 应用.风险.分数;
    }

    private GradientDrawable 取徽标背景(Context 上下文, boolean 系统应用) {
        GradientDrawable 已有 = 系统应用 ? 系统背景 : 第三方背景;
        if (已有 != null) {
            return 已有;
        }
        GradientDrawable 背景 = new GradientDrawable();
        背景.setCornerRadius(界面工具.转像素(上下文, 20));
        背景.setColor(系统应用 ? 0xFFE9EDF7 : 0xFFE2F4EE);
        if (系统应用) {
            系统背景 = 背景;
        } else {
            第三方背景 = 背景;
        }
        return 背景;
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
        final TextView 风险;

        条目(@NonNull View 视图) {
            super(视图);
            根 = 视图;
            图标 = 视图.findViewById(R.id.item_app_icon);
            名称 = 视图.findViewById(R.id.item_app_name);
            包名 = 视图.findViewById(R.id.item_app_pkg);
            说明 = 视图.findViewById(R.id.item_app_meta);
            徽标 = 视图.findViewById(R.id.item_app_badge);
            风险 = 视图.findViewById(R.id.item_app_risk);
        }
    }
}
