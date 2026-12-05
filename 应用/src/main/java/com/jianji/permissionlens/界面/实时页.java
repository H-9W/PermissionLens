package com.jianji.permissionlens.界面;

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

import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.jianji.permissionlens.R;
import com.jianji.permissionlens.工具.偏好;
import com.jianji.permissionlens.工具.权限词典;
import com.jianji.permissionlens.工具.轻事件总线;
import com.jianji.permissionlens.壳层.通道网关;
import com.jianji.permissionlens.模型.权限事件;
import com.jianji.permissionlens.服务.监控服务;
import com.jianji.permissionlens.存储.应用数据器;
import com.jianji.permissionlens.存储.事件数据器;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** 实时页：权限使用时间轴。 */
public class 实时页 extends Fragment implements 轻事件总线.监听器, 主界面.可刷新, 主界面.可回到顶部 {

    private 事件适配器 适配器;
    private RecyclerView 列表;
    private final List<权限事件> 缓存事件 = new ArrayList<>();
    private final Set<String> 已见指纹 = new HashSet<>();
    private final Map<String, String> 名称表 = new HashMap<>();
    private final Handler 主线程 = new Handler(Looper.getMainLooper());

    private TextView 状态文本;
    private TextView 空状态;
    private MaterialButton 暂停按钮;
    private boolean 已暂停;
    private int 当前筛选;
    private ExecutorService 后台;
    private boolean 已加载;
    private boolean 加载中;
    private long 上次加载时间;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater 布局器, @Nullable ViewGroup 父容器,
                             @Nullable Bundle 状态) {
        return 布局器.inflate(R.layout.page_live, 父容器, false);
    }

    @Override
    public void onViewCreated(@NonNull View 视图, @Nullable Bundle 状态) {
        后台 = Executors.newSingleThreadExecutor();
        适配器 = new 事件适配器(事件 -> {
            android.content.ClipboardManager 剪贴板 = (android.content.ClipboardManager)
                    requireContext().getSystemService(android.content.Context.CLIPBOARD_SERVICE);
            if (剪贴板 != null && 事件.原始行 != null && !事件.原始行.isEmpty()) {
                剪贴板.setPrimaryClip(android.content.ClipData.newPlainText("权限记录", 事件.原始行));
                工具提示("已复制原始记录");
            }
        }, 400);

        RecyclerView 列表 = 视图.findViewById(R.id.live_list);
        列表.setLayoutManager(new LinearLayoutManager(requireContext()));
        列表.setAdapter(适配器);
        // 固定高度 + 关条目动画：新记录直接出现，不会逐条弹动导致卡顿
        列表.setHasFixedSize(true);
        列表.setItemAnimator(null);
        this.列表 = 列表;

        状态文本 = 视图.findViewById(R.id.live_status);
        空状态 = 视图.findViewById(R.id.live_empty);
        暂停按钮 = 视图.findViewById(R.id.live_toggle);
        暂停按钮.setOnClickListener(视图对象 -> {
            if (!监控服务.是否运行中()) {
                // 没开监控时，这个按钮直接帮忙启动，避免“点了没反应”
                监控服务.启动(requireContext());
                偏好.设监控中(true);
                工具提示("已开始监控，稍等几秒就会出现记录");
                主线程.postDelayed(this::刷新状态, 600);
                return;
            }
            已暂停 = !已暂停;
            暂停按钮.setText(已暂停 ? "继续" : "暂停");
            刷新状态();
        });
        空状态.setOnClickListener(视图对象 -> {
            if (!监控服务.是否运行中()) {
                监控服务.启动(requireContext());
                偏好.设监控中(true);
                工具提示("已开始监控");
                主线程.postDelayed(this::刷新状态, 600);
            } else {
                工具提示("监控已开启，有新的权限使用就会显示在这里");
            }
        });

        初始化筛选(视图.findViewById(R.id.live_chips));
        轻事件总线.订阅(this);
        加载历史();
    }

    private void 初始化筛选(ChipGroup 组) {
        String[] 名称 = {"全部", "前台", "后台", "被拒绝", "含噪音"};
        for (int 序号 = 0; 序号 < 名称.length; 序号++) {
            final int 索引 = 序号;
            Chip 芯片 = new Chip(requireContext());
            芯片.setText(名称[序号]);
            芯片.setCheckable(true);
            芯片.setChecked(序号 == 0);
            芯片.setOnClickListener(视图 -> {
                if (!芯片.isChecked()) {
                    芯片.setChecked(true);
                }
                当前筛选 = 索引;
                适配器.提交(过滤(缓存事件));
                更新空状态();
            });
            组.addView(芯片);
        }
    }

    private void 加载历史() {
        if (加载中 || 后台 == null) {
            return;
        }
        加载中 = true;
        上次加载时间 = System.currentTimeMillis();
        后台.execute(() -> {
            List<权限事件> 列表;
            Map<String, String> 名称;
            try {
                列表 = 事件数据器.查询最新(250);
                名称 = 应用数据器.名称表();
            } catch (Throwable 异常) {
                列表 = new ArrayList<>();
                名称 = new HashMap<>();
            }
            final List<权限事件> 结果 = 列表;
            final Map<String, String> 名称结果 = 名称;
            加载中 = false;
            if (!isAdded()) {
                return;
            }
            requireActivity().runOnUiThread(() -> {
                名称表.clear();
                名称表.putAll(名称结果);
                缓存事件.clear();
                已见指纹.clear();
                for (权限事件 事件 : 结果) {
                    缓存事件.add(事件);
                    已见指纹.add(事件.指纹());
                }
                已加载 = true;
                适配器.设置名称表(名称表);
                适配器.提交(过滤(缓存事件));
                更新空状态();
                刷新状态();
            });
        });
    }

    private List<权限事件> 过滤(List<权限事件> 列表) {
        List<权限事件> 结果 = new ArrayList<>();
        for (权限事件 事件 : 列表) {
            boolean 噪音 = 权限词典.是否噪音操作(事件.操作名);
            if (当前筛选 == 4) {
                if (!噪音) {
                    continue;
                }
            } else if (噪音 && !偏好.显示噪音()) {
                continue;
            }
            if (当前筛选 == 1 && !(事件.前后台已判定 && 事件.前台)) {
                continue;
            }
            if (当前筛选 == 2 && !(事件.前后台已判定 && !事件.前台)) {
                continue;
            }
            if (当前筛选 == 3 && !"拒绝".equals(事件.结果)) {
                continue;
            }
            结果.add(事件);
        }
        return 结果;
    }

    private void 更新空状态() {
        if (空状态 == null || 适配器 == null) {
            return;
        }
        空状态.setVisibility(适配器.getItemCount() == 0 ? View.VISIBLE : View.GONE);
    }

    private void 刷新状态() {
        if (状态文本 == null) {
            return;
        }
        boolean 运行 = 监控服务.是否运行中();
        String 通道 = 通道网关.状态文本();
        String 状态 = 运行 ? "监控中 · 每 " + 偏好.刷新间隔() + " 秒刷新" : "未开始监控";
        状态文本.setText(通道 + " · " + 状态 + (已暂停 ? " · 已暂停" : "")
                + " · " + 缓存事件.size() + " 条");
        if (暂停按钮 != null) {
            暂停按钮.setText(运行 ? (已暂停 ? "继续" : "暂停") : "开始监控");
        }
        if (空状态 != null && 空状态.getVisibility() == View.VISIBLE) {
            空状态.setText(运行
                    ? "已经开始监控\n有新的权限使用记录时会自动出现在这里"
                    : "还没有权限使用记录\n点这里或右上角「开始监控」");
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        刷新状态();
        // 只在第一次进入或数据为空且距上次加载超过 5 秒时才查库，避免每次切页都重新读一遍
        boolean 需要加载 = !已加载 || (缓存事件.isEmpty()
                && System.currentTimeMillis() - 上次加载时间 > 5000);
        if (需要加载) {
            加载历史();
        }
    }

    @Override
    public void 收到(String 主题, Object 数据) {
        if (轻事件总线.通道状态变化.equals(主题)) {
            刷新状态();
            return;
        }
        if (!轻事件总线.有新事件.equals(主题) || 已暂停) {
            return;
        }
        if (!(数据 instanceof List)) {
            return;
        }
        @SuppressWarnings("unchecked")
        List<权限事件> 新事件 = (List<权限事件>) 数据;
        List<权限事件> 待展示 = new ArrayList<>();
        List<权限事件> 已过滤 = 过滤(新事件);
        for (权限事件 事件 : 已过滤) {
            if (已见指纹.add(事件.指纹())) {
                待展示.add(事件);
            }
        }
        if (待展示.isEmpty()) {
            刷新状态();
            return;
        }
        待展示.sort((甲, 乙) -> Long.compare(乙.时间, 甲.时间));
        缓存事件.addAll(0, 待展示);
        while (缓存事件.size() > 400) {
            缓存事件.remove(缓存事件.size() - 1);
        }
        适配器.头部插入(待展示);
        更新空状态();
        刷新状态();
    }

    @Override
    public void 页面显示() {
        刷新状态();
        if (!已加载 || System.currentTimeMillis() - 上次加载时间 > 30000) {
            加载历史();
        }
    }

    @Override
    public void 回到顶部() {
        if (列表 != null) {
            列表.scrollToPosition(0);
        }
    }

    private void 工具提示(String 文本) {
        if (isAdded()) {
            android.widget.Toast.makeText(requireContext(), 文本, android.widget.Toast.LENGTH_SHORT).show();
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
