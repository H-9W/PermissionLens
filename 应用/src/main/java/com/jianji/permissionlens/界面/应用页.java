package com.jianji.permissionlens.界面;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.jianji.permissionlens.R;
import com.jianji.permissionlens.采集.应用扫描器;
import com.jianji.permissionlens.壳层.通道网关;
import com.jianji.permissionlens.工具.轻事件总线;
import com.jianji.permissionlens.模型.应用信息;
import com.jianji.permissionlens.模型.风险画像;
import com.jianji.permissionlens.存储.应用数据器;
import com.jianji.permissionlens.存储.权限数据器;
import com.jianji.permissionlens.存储.风险数据器;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** 应用页：全部应用的搜索、筛选与入口。 */
public class 应用页 extends Fragment implements 轻事件总线.监听器, 主界面.可刷新, 主界面.可回到顶部 {

    private 应用适配器 适配器;
    private RecyclerView 列表;
    private final List<应用信息> 全部数据 = new ArrayList<>();
    private final Set<String> 敏感包名 = new HashSet<>();
    private final Set<String> 有记录包名 = new HashSet<>();
    private final Handler 主线程 = new Handler(Looper.getMainLooper());

    private TextView 副标题;
    private View 空状态;
    private View 加载中;
    private String 关键字 = "";
    private int 当前筛选;
    private boolean 待刷新;
    private boolean 正在加载;
    private long 上次刷新时间;
    private ExecutorService 后台;
    private final Runnable 过滤任务 = this::应用过滤;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater 布局器, @Nullable ViewGroup 父容器,
                             @Nullable Bundle 状态) {
        return 布局器.inflate(R.layout.page_apps, 父容器, false);
    }

    @Override
    public void onViewCreated(@NonNull View 视图, @Nullable Bundle 状态) {
        后台 = Executors.newSingleThreadExecutor();
        适配器 = new 应用适配器(应用 -> {
            Intent 意图 = new Intent(requireContext(), 应用详情页.class);
            意图.putExtra("包名", 应用.包名);
            // 顺手把名字带过去，详情页首帧就能显示，不用等数据库
            意图.putExtra("名称", 应用.名称);
            startActivity(意图);
        });

        RecyclerView 列表 = 视图.findViewById(R.id.apps_list);
        列表.setLayoutManager(new LinearLayoutManager(requireContext()));
        列表.setAdapter(适配器);
        // 固定高度 + 关掉条目动画：滚动更跟手，快速滑动不会一卡一卡
        列表.setHasFixedSize(true);
        列表.setItemAnimator(null);
        this.列表 = 列表;

        副标题 = 视图.findViewById(R.id.apps_subtitle);
        空状态 = 视图.findViewById(R.id.apps_empty);
        加载中 = 视图.findViewById(R.id.apps_loading);

        EditText 搜索 = 视图.findViewById(R.id.apps_search);
        搜索.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence 文本, int 起, int 数, int 减) {
            }

            @Override
            public void onTextChanged(CharSequence 文本, int 起, int 数, int 减) {
            }

            @Override
            public void afterTextChanged(Editable 文本) {
                关键字 = 文本 == null ? "" : 文本.toString().trim();
                // 打字时每敲一下就全表过滤会发涩，等手停一下再算
                主线程.removeCallbacks(过滤任务);
                主线程.postDelayed(过滤任务, 120);
            }
        });

        初始化筛选(视图.findViewById(R.id.apps_chips));
        轻事件总线.订阅(this);
        刷新();
    }

    private void 初始化筛选(滑动分段条 组) {
        String[] 名称 = {"全部", "第三方", "系统", "高风险", "敏感", "有记录"};
        组.设置项(名称);
        组.设置回调(索引 -> {
            当前筛选 = 索引;
            应用过滤();
        });
        组.设选中(0, false);
    }

    /** 主界面现在用 INVISIBLE 挡页面，Fragment 的 isVisible() 恒为 true，得自己看视图。 */
    private boolean 在前台() {
        View 视图 = getView();
        return 视图 != null && 视图.getVisibility() == View.VISIBLE;
    }

    private void 刷新() {
        if (!isAdded() || !在前台() || 正在加载) {
            return;
        }
        正在加载 = true;
        上次刷新时间 = System.currentTimeMillis();
        boolean 首次 = 全部数据.isEmpty();
        if (首次) {
            加载中.setVisibility(View.VISIBLE);
            空状态.setVisibility(View.GONE);
        }
        后台.execute(() -> {
            List<应用信息> 应用列表;
            Set<String> 敏感;
            Set<String> 有记录;
            try {
                应用列表 = 应用数据器.查询全部();
                if (应用列表.isEmpty()) {
                    应用数据器.批量保存(应用扫描器.扫描(requireContext().getApplicationContext()));
                    应用列表 = 应用数据器.查询全部();
                }
                敏感 = 权限数据器.敏感包名集合();
                有记录 = 应用数据器.有使用记录包名集合();
                // 列表上的「已授予 x / y」改用权限表的实时口径，和详情页对齐
                Map<String, int[]> 计数 = 权限数据器.计数表();
                for (应用信息 应用 : 应用列表) {
                    int[] 项 = 计数.get(应用.包名);
                    if (项 != null && 项[1] > 0) {
                        应用.已授予数 = 项[0];
                        应用.权限总数 = 项[1];
                    }
                }
                风险数据器.算出并挂上(应用列表);
            } catch (Throwable 异常) {
                应用列表 = new ArrayList<>();
                敏感 = new HashSet<>();
                有记录 = new HashSet<>();
            }
            // 风险分高的排前面，同分按名称；没有风险数据的（无权限无记录）自然沉底
            应用列表.sort((甲, 乙) -> {
                int 甲分 = 甲.风险 == null ? -1 : 甲.风险.分数;
                int 乙分 = 乙.风险 == null ? -1 : 乙.风险.分数;
                if (甲分 != 乙分) {
                    return 乙分 - 甲分;
                }
                String 甲名 = 甲.名称 == null ? "" : 甲.名称;
                String 乙名 = 乙.名称 == null ? "" : 乙.名称;
                return 甲名.compareToIgnoreCase(乙名);
            });
            final List<应用信息> 结果 = 应用列表;
            final Set<String> 敏感结果 = 敏感;
            final Set<String> 有记录结果 = 有记录;
            正在加载 = false;
            if (!isAdded()) {
                return;
            }
            requireActivity().runOnUiThread(() -> {
                加载中.setVisibility(View.GONE);
                全部数据.clear();
                全部数据.addAll(结果);
                敏感包名.clear();
                敏感包名.addAll(敏感结果);
                有记录包名.clear();
                有记录包名.addAll(有记录结果);
                int 系统数 = 0;
                int 高风险数 = 0;
                for (应用信息 应用 : 全部数据) {
                    if (应用.系统应用) {
                        系统数++;
                    }
                    if (应用.风险 != null && 应用.风险.需要关注()) {
                        高风险数++;
                    }
                }
                String 状态 = 通道网关.状态文本();
                副标题.setText(状态
                        + (全部数据.size() < 5
                        ? "\n只读到部分应用，请到「设置」里授权 Root 或 Shizuku" : ""));
                TextView 合计数 = 加载中.getRootView().findViewById(R.id.apps_stat_total);
                TextView 三方数 = 加载中.getRootView().findViewById(R.id.apps_stat_third);
                TextView 记录数 = 加载中.getRootView().findViewById(R.id.apps_stat_recorded);
                if (合计数 != null) {
                    合计数.setText(String.valueOf(全部数据.size()));
                }
                if (三方数 != null) {
                    三方数.setText(String.valueOf(全部数据.size() - 系统数));
                }
                if (记录数 != null) {
                    记录数.setText(String.valueOf(高风险数));
                }
                应用过滤();
            });
        });
    }

    private void 应用过滤() {
        if (适配器 == null) {
            return;
        }
        List<应用信息> 结果 = new ArrayList<>();
        String 小写关键字 = 关键字.toLowerCase(Locale.US);
        for (应用信息 应用 : 全部数据) {
            if (!小写关键字.isEmpty()) {
                boolean 命中 = 应用.包名.toLowerCase(Locale.US).contains(小写关键字)
                        || (应用.名称 != null && 应用.名称.toLowerCase(Locale.US).contains(小写关键字));
                if (!命中) {
                    continue;
                }
            }
            if (当前筛选 == 1 && 应用.系统应用) {
                continue;
            }
            if (当前筛选 == 2 && !应用.系统应用) {
                continue;
            }
            if (当前筛选 == 3 && (应用.风险 == null || !应用.风险.需要关注())) {
                continue;
            }
            if (当前筛选 == 4 && !敏感包名.contains(应用.包名)) {
                continue;
            }
            if (当前筛选 == 5 && !有记录包名.contains(应用.包名)) {
                continue;
            }
            结果.add(应用);
        }
        适配器.提交(结果);
        空状态.setVisibility(结果.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void 安排刷新() {
        // 页面没显示就不刷，省下的 CPU 留给采集和正在看的页面
        if (待刷新 || !在前台()) {
            return;
        }
        待刷新 = true;
        主线程.postDelayed(() -> {
            待刷新 = false;
            // 监控在后台一直在产生记录，应用页不必每次都全量重查，至少间隔 15 秒
            if (isAdded() && System.currentTimeMillis() - 上次刷新时间 > 15000) {
                刷新();
            }
        }, 1500);
    }

    @Override
    public void 收到(String 主题, Object 数据) {
        if (轻事件总线.应用清单已更新.equals(主题)) {
            安排刷新();
            return;
        }
        if (轻事件总线.通道状态变化.equals(主题)) {
            // 通道刚连通时往往能读到更多应用，这里补一次刷新
            安排刷新();
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (适配器 != null && 全部数据.isEmpty()) {
            刷新();
        }
    }

    @Override
    public void 页面显示() {
        if (适配器 != null) {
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




