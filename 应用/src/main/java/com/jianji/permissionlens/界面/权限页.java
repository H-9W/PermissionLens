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
import com.jianji.permissionlens.工具.偏好;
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
    private long 上次采集完成时刻;
    private long 上次采集用时;
    private ExecutorService 后台;
    private final List<权限汇总> 最近结果 = new ArrayList<>();
    private int 当前排序;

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
        初始化排序(视图.findViewById(R.id.perms_chips));
        轻事件总线.订阅(this);
        刷新();
    }

    /** 排序只改顺序、不重查数据库：点一下立刻生效。 */
    private void 初始化排序(滑动分段条 组) {
        if (组 == null) {
            return;
        }
        String[] 名称 = {"按次数", "最近使用", "名称"};
        组.设置项(名称);
        组.设置回调(索引 -> {
            当前排序 = 索引;
            提交排序结果();
        });
        组.设选中(0, false);
    }

    private void 提交排序结果() {
        List<权限汇总> 排序后 = new ArrayList<>(最近结果);
        排序后.sort((甲, 乙) -> {
            if (当前排序 == 1) {
                int 时间比 = Long.compare(乙.最近时间, 甲.最近时间);
                if (时间比 != 0) {
                    return 时间比;
                }
                return 噪音在后(甲, 乙);
            }
            if (当前排序 == 2) {
                String 甲名 = 甲.中文名 == null ? "" : 甲.中文名;
                String 乙名 = 乙.中文名 == null ? "" : 乙.中文名;
                int 名称比 = 甲名.compareTo(乙名);
                if (名称比 != 0) {
                    return 名称比;
                }
                return 噪音在后(甲, 乙);
            }
            int 噪音比 = 噪音在后(甲, 乙);
            if (噪音比 != 0) {
                return 噪音比;
            }
            return Integer.compare(乙.总次数, 甲.总次数);
        });
        适配器.提交(排序后);
        空状态.setVisibility(排序后.isEmpty() ? View.VISIBLE : View.GONE);
    }

    /** 系统噪音项一律排在同档的非噪音项后面。 */
    private int 噪音在后(权限汇总 甲, 权限汇总 乙) {
        if (甲.系统噪音 == 乙.系统噪音) {
            return 0;
        }
        return 甲.系统噪音 ? 1 : -1;
    }

    private void 刷新() {
        if (!isAdded()) {
            return;
        }
        if (正在刷新) {
            // 上一轮还在算，等它结束再补一次，保证最后一次数据一定显示出来
            安排刷新();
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
                最近结果.clear();
                最近结果.addAll(结果);
                提交排序结果();
                副标题.setText(结果.isEmpty()
                        ? "按权限查看谁在用、用了多少次"
                        : ("按权限汇总 · 共 " + 结果.size() + " 项 · " + 更新时间文案()));
                TextView 项数 = 副标题.getRootView().findViewById(R.id.perms_stat_kinds);
                TextView 调用 = 副标题.getRootView().findViewById(R.id.perms_stat_calls);
                TextView 敏感 = 副标题.getRootView().findViewById(R.id.perms_stat_sensitive);
                int 总数 = 0;
                int 敏感数 = 0;
                for (com.jianji.permissionlens.模型.权限汇总 项 : 结果) {
                    总数 += 项.总次数;
                    if (项.敏感级别 > 1) {
                        敏感数++;
                    }
                }
                if (项数 != null) {
                    项数.setText(String.valueOf(结果.size()));
                }
                if (调用 != null) {
                    调用.setText(String.valueOf(总数));
                }
                if (敏感 != null) {
                    敏感.setText(String.valueOf(敏感数));
                }
            });
        });
    }

    /** 和「实时」页用同一个采集时间，两页显示的时刻不会各说各话。 */
    private String 更新时间文案() {
        long 时刻 = 上次采集完成时刻 > 0 ? 上次采集完成时刻 : 上次刷新时间;
        String 文本 = "更新于 " + new java.text.SimpleDateFormat("HH:mm:ss",
                java.util.Locale.US).format(new java.util.Date(时刻));
        long 设定 = Math.max(1000L, 偏好.刷新间隔() * 1000L);
        if (上次采集用时 > 设定 + 200L) {
            文本 += "（一轮约 " + String.format(java.util.Locale.US, "%.0f",
                    上次采集用时 / 1000.0) + " 秒）";
        }
        return 文本;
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
        // 页面没显示就不算：省下来的 CPU 留给采集，两个页面才不会互相拖慢
        if (!页面可见() || 待刷新) {
            return;
        }
        待刷新 = true;
        主线程.postDelayed(() -> {
            待刷新 = false;
            if (isAdded() && 页面可见()) {
                刷新();
            }
        }, 600);
    }

    private boolean 页面可见() {
        return 列表 != null && 列表.isShown() && isResumed();
    }

    @Override
    public void 收到(String 主题, Object 数据) {
        if (轻事件总线.采集完成.equals(主题) && 数据 instanceof long[]) {
            long[] 信息 = (long[]) 数据;
            上次采集完成时刻 = 信息[0];
            if (信息.length > 1) {
                上次采集用时 = 信息[1];
            }
            安排刷新();
            return;
        }
        if (轻事件总线.有新事件.equals(主题)
                || 轻事件总线.请求刷新.equals(主题)
                || 轻事件总线.应用清单已更新.equals(主题)) {
            安排刷新();
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        // 不再按 8 秒节流：切回来就按当前数据重算一次，和「实时」页同一时刻的数据
        if (适配器 != null && System.currentTimeMillis() - 上次刷新时间 > 1200) {
            刷新();
        }
    }

    @Override
    public void 页面显示() {
        if (适配器 != null && System.currentTimeMillis() - 上次刷新时间 > 1000) {
            刷新();
        }
    }    @Override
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

