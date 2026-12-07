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
import com.jianji.permissionlens.R;
import com.jianji.permissionlens.工具.偏好;
import com.jianji.permissionlens.工具.权限词典;
import com.jianji.permissionlens.工具.轻事件总线;
import com.jianji.permissionlens.壳层.通道网关;
import com.jianji.permissionlens.模型.权限事件;
import com.jianji.permissionlens.服务.监控服务;
import com.jianji.permissionlens.存储.应用数据器;
import com.jianji.permissionlens.存储.事件数据器;
import com.jianji.permissionlens.采集.双重校准器;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 实时页：页头 + 一张总览卡 + 分段条 + 时间轴。
 *
 * 总览卡里同时给出四件事：监控状态、前台应用数 / 后台进程数 / 本页记录数、
 * 两路核对的一致率，以及「有 N 条新记录」的入口。屏幕剩下的都留给记录本身。
 */
public class 实时页 extends Fragment implements 轻事件总线.监听器, 主界面.可刷新, 主界面.可回到顶部 {

    private 事件适配器 适配器;
    private RecyclerView 列表;
    private final List<权限事件> 缓存事件 = new ArrayList<>();
    private final Set<String> 已见指纹 = new HashSet<>();
    private final Map<String, String> 名称表 = new HashMap<>();
    private final Handler 主线程 = new Handler(Looper.getMainLooper());

    private TextView 状态文本;
    private TextView 空状态;
    private TextView 状态标题;
    private TextView 更新时间;
    private TextView 校准文本;
    private TextView 后台数字;
    private TextView 前台数字;
    private TextView 总数数字;
    private TextView 新记录徽标;
    private com.jianji.permissionlens.采集.后台运行读取器.结果 后台结果;
    private MaterialButton 暂停按钮;
    private boolean 已暂停;
    private int 当前筛选;
    private ExecutorService 后台;
    private boolean 已加载;
    private boolean 加载中;
    private long 上次加载时间;
    private long 上次采集完成时刻;
    private long 上次采集用时;
    private final List<权限事件> 待插入 = new ArrayList<>();
    private String 上次状态文本 = "";
    private boolean 用户已下滑;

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
        // 只有用户自己往下翻过，才把新记录攒起来；停在顶部时直接插入，
        // 这样刚进页面永远不会冒出「有新记录」挡住第一行。
        列表.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(RecyclerView 视图, int 横, int 纵) {
                RecyclerView.LayoutManager 管理器 = 视图.getLayoutManager();
                if (!(管理器 instanceof LinearLayoutManager)) {
                    return;
                }
                boolean 下滑 = ((LinearLayoutManager) 管理器)
                        .findFirstVisibleItemPosition() > 0;
                用户已下滑 = 下滑;
                if (!下滑 && !待插入.isEmpty()) {
                    刷新待插入();
                }
            }
        });
        this.列表 = 列表;

        状态文本 = 视图.findViewById(R.id.live_status);
        状态标题 = 视图.findViewById(R.id.live_state_title);
        更新时间 = 视图.findViewById(R.id.live_update);
        校准文本 = 视图.findViewById(R.id.live_calib);
        空状态 = 视图.findViewById(R.id.live_empty);

        新记录徽标 = 视图.findViewById(R.id.live_new_badge);
        if (新记录徽标 != null) {
            新记录徽标.setOnClickListener(视图对象 -> {
                if (列表 != null) {
                    列表.scrollToPosition(0);
                }
                用户已下滑 = false;
                刷新待插入();
            });
        }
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

        后台数字 = 视图.findViewById(R.id.live_bg_number);
        前台数字 = 视图.findViewById(R.id.live_front_number);
        总数数字 = 视图.findViewById(R.id.live_total_number);
        View 前台入口 = 视图.findViewById(R.id.live_front_entry);
        if (前台入口 != null) {
            前台入口.setOnClickListener(视图对象 -> 显示前台明细());
        }
        View 后台入口 = 视图.findViewById(R.id.live_bg_entry);
        if (后台入口 != null) {
            后台入口.setOnClickListener(视图对象 -> 显示后台明细());
        }
        // 刚打开页面时，先用上一轮的结果把卡片填上，不用等下一轮采集
        com.jianji.permissionlens.采集.后台运行读取器.结果 已有结果 =
                com.jianji.permissionlens.采集.后台运行读取器.最近结果();
        if (已有结果 == null) {
            if (后台数字 != null) {
                后台数字.setText("—");
            }
        } else {
            显示后台(已有结果);
        }
        刷新双路();
        轻事件总线.订阅(this);
        加载历史();
    }

    private void 初始化筛选(滑动分段条 组) {
        String[] 名称 = {"全部", "前台", "后台", "被拒绝", "含噪音"};
        组.设置项(名称);
        组.设置回调(索引 -> {
            当前筛选 = 索引;
            适配器.提交(过滤(缓存事件));
            刷新前台计数();
            刷新总数();
            更新空状态();
        });
        组.设选中(0, false);
    }

    private void 加载历史() {
        if (加载中 || 后台 == null) {
            return;
        }
        加载中 = true;
        // 重新读库会把这些记录一起读回来，先清掉待插入，避免同一条出现两次
        待插入.clear();
        更新新记录徽标();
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
                待插入.clear();
                用户已下滑 = false;
                更新新记录徽标();
                适配器.设置名称表(名称表);
                适配器.提交(过滤(缓存事件));
                刷新前台计数();
                刷新总数();
                更新空状态();
                刷新状态();
            });
        });
    }

    private List<权限事件> 过滤(List<权限事件> 列表) {
        List<权限事件> 结果 = new ArrayList<>();
        for (权限事件 事件 : 列表) {
            // “查看应用使用情况”是本应用每轮读 appops 留下的痕迹，不挡掉会把真实记录淹掉。
            // 注意这里必须按权限名判断：操作名是 GET_USAGE_STATS，中文名只在“权限中文”字段里。
            boolean 噪音 = 权限词典.是否噪音操作(事件.操作名)
                    || (事件.权限名 != null && 事件.权限名.contains("USAGE_STATS"));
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
        boolean 运行 = 监控服务.是否运行中();
        long 设定 = Math.max(1000L, 偏好.刷新间隔() * 1000L);
        String 节奏 = "每 " + 偏好.刷新间隔() + " 秒";
        if (上次采集用时 > 设定 + 200L) {
            // 读系统记录本身要花时间时，如实说出来，不假装是 1 秒
            节奏 += "（一轮约 " + String.format(java.util.Locale.US, "%.0f",
                    上次采集用时 / 1000.0) + " 秒）";
        }

        if (状态标题 != null) {
            String 标题;
            if (!运行) {
                标题 = "监控未开始";
            } else if (已暂停) {
                标题 = "已暂停 · " + 节奏;
            } else {
                标题 = "监控中 · " + 节奏;
            }
            if (!标题.equals(状态标题.getText().toString())) {
                状态标题.setText(标题);
            }
        }
        if (更新时间 != null) {
            String 时刻 = 上次采集完成时刻 > 0
                    ? new java.text.SimpleDateFormat("HH:mm:ss",
                    java.util.Locale.US).format(new java.util.Date(上次采集完成时刻))
                    : "";
            更新时间.setText(时刻);
        }
        if (状态文本 != null) {
            String 通道 = 通道网关.状态文本();
            String 全文 = 通道 + " · " + 缓存事件.size() + " 条记录";
            if (!全文.equals(上次状态文本)) {
                上次状态文本 = 全文;
                状态文本.setText(全文);
            }
        }
        if (暂停按钮 != null) {
            暂停按钮.setText(运行 ? (已暂停 ? "继续" : "暂停") : "开始监控");
        }
        if (空状态 != null && 空状态.getVisibility() == View.VISIBLE) {
            空状态.setText(运行
                    ? "已经开始监控\n有新的权限使用记录时会自动出现在这里"
                    : "还没有权限使用记录\n点这里或右上角「开始监控」");
        }
        刷新双路();
    }

    /** 双路核对：两路各说各话时，把“一致 / 补正 / 存疑”摊开给用户看。 */
    private void 刷新双路() {
        if (校准文本 == null) {
            return;
        }
        双重校准器.结果 结果 = 双重校准器.最近();
        if (结果 == null) {
            校准文本.setText("双路核对：等待下一轮采集");
            return;
        }
        if (!结果.有对照()) {
            校准文本.setText("双路核对：这一轮只有主通道，等前台时间线对齐");
            return;
        }
        校准文本.setText("双路核对 " + 结果.覆盖条数 + " 条 · " + 结果.数字简报());
    }

    /** 后台进程卡片：一眼看到“还有谁在后台活着”，点开看全部。 */
    private void 显示后台(com.jianji.permissionlens.采集.后台运行读取器.结果 结果) {
        if (结果 == null || 后台数字 == null) {
            return;
        }
        后台结果 = 结果;
        后台数字.setText(String.valueOf(结果.第三方数量() + 结果.系统数量()));
    }

    /** 前台数字：近段记录里有几次是在前台发生的，去重后算应用个数。 */
    private void 刷新前台计数() {
        if (前台数字 == null) {
            return;
        }
        java.util.Set<String> 包名集合 = new java.util.HashSet<>();
        for (权限事件 事件 : 缓存事件) {
            if (事件.前后台已判定 && 事件.前台) {
                包名集合.add(事件.包名);
            }
        }
        前台数字.setText(String.valueOf(包名集合.size()));
    }

    private void 刷新总数() {
        if (总数数字 != null) {
            总数数字.setText(String.valueOf(缓存事件.size()));
        }
    }

    private void 显示前台明细() {
        if (!isAdded()) {
            return;
        }
        startActivity(new android.content.Intent(requireContext(), 前台运行页.class));
    }

    private void 显示后台明细() {
        if (!isAdded()) {
            return;
        }
        // 不再用弹窗：弹窗盖住列表、内容又长，改成独立的二级页面
        startActivity(new android.content.Intent(requireContext(), 后台运行页.class));
    }

    @Override
    public void onResume() {
        super.onResume();
        刷新状态();
        // 切回页面超过 1 秒就重新读一次，保证和「权限」页看的是同一时刻的数据
        boolean 需要加载 = !已加载 || System.currentTimeMillis() - 上次加载时间 > 1000;
        if (需要加载) {
            加载历史();
        }
        刷新待插入();
    }

    @Override
    public void 收到(String 主题, Object 数据) {
        // 主界面用 INVISIBLE 挡页面：不可见就别刷新列表，切回来时「页面显示」会补齐
        View 视图 = getView();
        if (视图 == null || 视图.getVisibility() != View.VISIBLE) {
            return;
        }
        if (轻事件总线.通道状态变化.equals(主题)) {
            刷新状态();
            return;
        }
        if (轻事件总线.采集完成.equals(主题) && 数据 instanceof long[]) {
            long[] 信息 = (long[]) 数据;
            上次采集完成时刻 = 信息[0];
            if (信息.length > 1) {
                上次采集用时 = 信息[1];
            }
            刷新状态();
            return;
        }
        if (轻事件总线.后台检测完成.equals(主题)) {
            if (数据 instanceof com.jianji.permissionlens.采集.后台运行读取器.结果) {
                显示后台((com.jianji.permissionlens.采集.后台运行读取器.结果) 数据);
            }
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
        刷新前台计数();
        刷新总数();
        // 用户正在翻旧记录时才攒着，卡片里出现一条提示，免得每来一条就把位置顶下去。
        if (用户已下滑) {
            待插入.addAll(0, 待展示);
            while (待插入.size() > 100) {
                待插入.remove(待插入.size() - 1);
            }
            更新新记录徽标();
            刷新状态();
            return;
        }
        适配器.头部插入(待展示);
        更新空状态();
        刷新状态();
    }

    private void 更新新记录徽标() {
        if (新记录徽标 == null) {
            return;
        }
        if (待插入.isEmpty()) {
            新记录徽标.setVisibility(View.GONE);
        } else {
            新记录徽标.setText("有 " + 待插入.size() + " 条新记录 · 点这里查看");
            新记录徽标.setVisibility(View.VISIBLE);
        }
    }

    private void 刷新待插入() {
        if (待插入.isEmpty() || 适配器 == null) {
            更新新记录徽标();
            return;
        }
        适配器.头部插入(new ArrayList<>(待插入));
        int 条数 = 待插入.size();
        待插入.clear();
        更新新记录徽标();
        更新空状态();
        刷新状态();
        工具提示("已显示 " + 条数 + " 条新记录");
    }

    @Override
    public void 页面显示() {
        刷新状态();
        if (!已加载 || System.currentTimeMillis() - 上次加载时间 > 1000) {
            加载历史();
        }
        刷新待插入();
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
