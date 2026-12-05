package com.jianji.permissionlens.界面;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.jianji.permissionlens.R;
import com.jianji.permissionlens.工具.轻事件总线;
import com.jianji.permissionlens.模型.权限汇总;
import com.jianji.permissionlens.存储.事件数据器;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** 权限页：按权限聚合调用次数与来源应用。 */
public class 权限页 extends Fragment implements 轻事件总线.监听器, 主界面.可刷新, 主界面.可回到顶部 {

    private 权限汇总适配器 适配器;
    private RecyclerView 列表;
    private TextView 副标题;
    private View 空状态;
    private final Handler 主线程 = new Handler(Looper.getMainLooper());
    private boolean 待刷新;
    private boolean 正在刷新;
    private long 上次刷新时间;
    private ExecutorService 后台;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater 布局器, @Nullable ViewGroup 父容器,
                             @Nullable Bundle 状态) {
        return 布局器.inflate(R.layout.page_perms, 父容器, false);
    }

    @Override
    public void onViewCreated(@NonNull View 视图, @Nullable Bundle 状态) {
        后台 = Executors.newSingleThreadExecutor();
        适配器 = new 权限汇总适配器(this::打开明细);
        RecyclerView 列表 = 视图.findViewById(R.id.perms_list);
        列表.setLayoutManager(new LinearLayoutManager(requireContext()));
        列表.setAdapter(适配器);
        列表.setHasFixedSize(true);
        列表.setItemAnimator(null);
        this.列表 = 列表;
        副标题 = 视图.findViewById(R.id.perms_subtitle);
        空状态 = 视图.findViewById(R.id.perms_empty);
        轻事件总线.订阅(this);
        刷新();
    }

    private void 刷新() {
        if (!isAdded() || 正在刷新) {
            return;
        }
        正在刷新 = true;
        上次刷新时间 = System.currentTimeMillis();
        后台.execute(() -> {
            List<权限汇总> 汇总;
            try {
                汇总 = 事件数据器.汇总();
            } catch (Throwable 异常) {
                汇总 = new ArrayList<>();
            }
            final List<权限汇总> 结果 = 汇总;
            正在刷新 = false;
            if (!isAdded()) {
                return;
            }
            requireActivity().runOnUiThread(() -> {
                适配器.提交(结果);
                空状态.setVisibility(结果.isEmpty() ? View.VISIBLE : View.GONE);
                副标题.setText(结果.isEmpty() ? "按权限查看谁在用、用了多少次"
                        : ("按权限汇总 · 共 " + 结果.size() + " 项有记录 · 点一项看明细"));
            });
        });
    }

    /** 点某一项权限，进到二级页看是哪些应用在用、各用了几次、最早和最晚一次。 */
    private void 打开明细(权限汇总 项) {
        if (!isAdded() || 项 == null) {
            return;
        }
        Intent 意图 = new Intent(requireContext(), 权限详情页.class);
        意图.putExtra(权限详情页.参数_权限名, 项.权限名);
        意图.putExtra(权限详情页.参数_中文名, 项.中文名);
        意图.putExtra(权限详情页.参数_说明, 项.说明);
        startActivity(意图);
    }

    private void 安排刷新() {
        if (待刷新) {
            return;
        }
        待刷新 = true;
        主线程.postDelayed(() -> {
            待刷新 = false;
            if (isAdded()) {
                刷新();
            }
        }, 2500);
    }

    @Override
    public void 收到(String 主题, Object 数据) {
        if (轻事件总线.有新事件.equals(主题)) {
            安排刷新();
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        // 统计要全表聚合，切回来时不要每次都算，至少隔 8 秒
        if (适配器 != null && System.currentTimeMillis() - 上次刷新时间 > 8000) {
            刷新();
        }
    }

    @Override
    public void 页面显示() {
        if (适配器 != null && System.currentTimeMillis() - 上次刷新时间 > 8000) {
            刷新();
        }
    }

    @Override
    public void 回到顶部() {
        if (列表 != null) {
            列表.scrollToPosition(0);
        }
    }

    @Override
    public void onDestroyView() {
        轻事件总线.取消(this);
        主线程.removeCallbacksAndMessages(null);
        if (后台 != null) {
            后台.shutdownNow();
            后台 = null;
        }
        super.onDestroyView();
    }
}
