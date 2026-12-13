package com.jianji.permissionlens.界面;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.MenuItem;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.jianji.permissionlens.R;
import com.jianji.permissionlens.采集.应用扫描器;
import com.jianji.permissionlens.采集.权限操作读取器;
import com.jianji.permissionlens.采集.权限状态读取器;
import com.jianji.permissionlens.工具.界面工具;
import com.jianji.permissionlens.工具.权限词典;
import com.jianji.permissionlens.工具.管控命令;
import com.jianji.permissionlens.工具.时间格式;
import com.jianji.permissionlens.壳层.执行结果;
import com.jianji.permissionlens.壳层.通道网关;
import com.jianji.permissionlens.模型.权限事件;
import com.jianji.permissionlens.模型.权限条目;
import com.jianji.permissionlens.模型.应用信息;
import com.jianji.permissionlens.存储.应用数据器;
import com.jianji.permissionlens.存储.事件数据器;
import com.jianji.permissionlens.存储.权限数据器;
import com.jianji.permissionlens.存储.风险数据器;
import com.jianji.permissionlens.存储.管控日志数据器;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 应用详情页：权限清单 + 实时管控 + 最近记录。
 *
 * 1.1 把原来「ScrollView 里套 RecyclerView」的结构换成一条 RecyclerView：
 * 头部、分节、权限行、记录行都是列表条目，只测量屏幕内的行，
 * 打开和滚动不再因为几百行同时候选而卡住。
 *
 * 1.4 在右上角「更多」里补了批量管控（全部仅前台 / 全部拒绝）与管控历史入口：
 * 一条条点太慢，但批量写系统是有代价的动作，所以只放在菜单里，不摆在列表上。
 */
public class 应用详情页 extends AppCompatActivity implements 管控底部弹窗.回调 {

    public static final String 参数_包名 = "包名";

    private String 包名 = "";
    private String 传入名称 = "";
    private 应用信息 应用;
    private final List<权限条目> 权限列表 = new ArrayList<>();
    private final Map<String, String> 名称表 = new HashMap<>();
    private final List<权限事件> 记录列表 = new ArrayList<>();

    private 详情适配器 适配器;
    private RecyclerView 列表;
    private ExecutorService 后台;
    private boolean 正在刷新;
    private boolean 批量中;
    /** 1.4.1：批量跑到一半按「停止」，后台循环靠它收尾。 */
    private volatile boolean 请求停止;
    private boolean 已展开全部权限;
    private long 上次刷新时间;
    private static final int 首屏权限数 = 60;

    /**
     * 刚看过的应用先拿内存里的权限清单顶上，点进去马上就有内容，
     * 不用等数据库和系统状态读完。最多留 12 个应用，避免占内存。
     */
    private static final LinkedHashMap<String, List<权限条目>> 权限缓存 =
            new LinkedHashMap<String, List<权限条目>>(16, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, List<权限条目>> 最旧) {
                    return size() > 12;
                }
            };

    @Override
    protected void onCreate(Bundle 状态) {
        super.onCreate(状态);
        界面工具.开启沉浸式(this);
        setContentView(R.layout.activity_app_detail);
        包名 = getIntent() == null ? "" : getIntent().getStringExtra(参数_包名);
        if (TextUtils.isEmpty(包名)) {
            finish();
            return;
        }
        传入名称 = getIntent() == null ? "" : getIntent().getStringExtra("名称");

        Toolbar 工具栏 = findViewById(R.id.detail_toolbar);
        工具栏.setNavigationOnClickListener(视图 -> finish());
        界面工具.留出系统栏(工具栏, true, false, 界面工具.转像素(this, 4));
        // 这一页没有 setSupportActionBar（标题交给 Toolbar 自己），菜单得直接挂在 Toolbar 上
        工具栏.inflateMenu(R.menu.app_detail_menu);
        工具栏.setOnMenuItemClickListener(this::处理菜单);

        列表 = findViewById(R.id.detail_list);
        列表.setLayoutManager(new LinearLayoutManager(this));
        // 整页条目高度固定、不做条目动画，滚动更跟手
        列表.setHasFixedSize(true);
        列表.setItemAnimator(null);
        列表.setItemViewCacheSize(16);
        适配器 = new 详情适配器(this::打开管控, this::显示原始记录);
        适配器.设置展开监听(() -> {
            已展开全部权限 = true;
            提交界面();
        });
        列表.setAdapter(适配器);

        后台 = Executors.newSingleThreadExecutor();

        // 先把名字和上次看过的清单顶上，页面瞬间有内容
        List<权限条目> 缓存清单;
        synchronized (权限缓存) {
            缓存清单 = 权限缓存.get(包名);
        }
        if (缓存清单 != null && !缓存清单.isEmpty()) {
            权限列表.clear();
            权限列表.addAll(缓存清单);
        }
        提交界面();
        刷新();
    }

    /** 把当前内存里的数据一次性交给适配器，列表只重绑屏幕内的行。 */
    private void 提交界面() {
        if (适配器 == null) {
            return;
        }
        名称表.clear();
        String 显示名 = 显示名称();
        名称表.put(包名, 显示名);
        适配器.设置名称表(名称表);
        适配器.重建(应用, 包名, 显示名, 权限列表, 已展开全部权限, 首屏权限数, 记录列表);
    }

    private String 显示名称() {
        if (应用 != null && !TextUtils.isEmpty(应用.名称)) {
            return 应用.名称;
        }
        if (!TextUtils.isEmpty(传入名称)) {
            return 传入名称;
        }
        try {
            android.content.pm.PackageInfo 包信息 = getPackageManager().getPackageInfo(包名, 0);
            return getPackageManager().getApplicationLabel(包信息.applicationInfo).toString();
        } catch (Throwable 忽略) {
            return 包名;
        }
    }

    private void 刷新() {
        if (后台 == null || 后台.isShutdown() || 正在刷新) {
            return;
        }
        正在刷新 = true;
        上次刷新时间 = System.currentTimeMillis();
        后台.execute(() -> {
            应用信息 当前应用 = null;
            List<权限条目> 权限 = new ArrayList<>();
            List<权限事件> 事件 = new ArrayList<>();
            try {
                当前应用 = 应用数据器.取(包名);
            } catch (Throwable 忽略) {
                // 无记录时后面再补
            }
            try {
                synchronized (权限缓存) {
                    List<权限条目> 缓存清单 = 权限缓存.get(包名);
                    if (缓存清单 != null) {
                        权限 = new ArrayList<>(缓存清单);
                    }
                }
                if (权限.isEmpty()) {
                    权限 = 权限数据器.读取(包名);
                }
                if (权限.isEmpty()) {
                    权限 = 从扫描补全(当前应用);
                }
            } catch (Throwable 忽略) {
                // 未授权时保留本地数据
            }
            try {
                事件 = 事件数据器.查询应用(包名, 20);
            } catch (Throwable 忽略) {
                // 无记录时留空
            }
            try {
                if (当前应用 != null) {
                    当前应用.风险 = 风险数据器.单个(当前应用);
                }
            } catch (Throwable 忽略) {
                // 算不出来就不显示风险胶囊，其余照常
            }
            final 应用信息 结果应用 = 当前应用;
            final List<权限条目> 结果权限 = 排序(权限);
            final List<权限事件> 结果事件 = 事件;
            if (isFinishing() || isDestroyed()) {
                正在刷新 = false;
                return;
            }
            runOnUiThread(() -> {
                应用 = 结果应用;
                权限列表.clear();
                权限列表.addAll(结果权限);
                记录列表.clear();
                记录列表.addAll(结果事件);
                提交界面();
            });

            // 第二阶段：把系统里的真实授权状态补上（有缓存，通常几十毫秒）
            if (!结果权限.isEmpty()) {
                List<权限条目> 最新 = 排序(合并实时状态(结果权限));
                synchronized (权限缓存) {
                    权限缓存.put(包名, new ArrayList<>(最新));
                }
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                runOnUiThread(() -> {
                    权限列表.clear();
                    权限列表.addAll(最新);
                    提交界面();
                    正在刷新 = false;
                });
            } else {
                runOnUiThread(() -> 正在刷新 = false);
            }
        });
    }

    private List<权限条目> 排序(List<权限条目> 权限) {
        List<权限条目> 副本 = new ArrayList<>(权限);
        // 按分组排一下，避免同一个分组标题在清单里重复出现
        副本.sort((甲, 乙) -> {
            String 甲组 = 甲.分组 == null ? "" : 甲.分组;
            String 乙组 = 乙.分组 == null ? "" : 乙.分组;
            return 甲组.compareTo(乙组);
        });
        return 副本;
    }

    /** 从未扫描过该应用时，只读这一个包，别为此扫全机。 */
    private List<权限条目> 从扫描补全(应用信息 当前应用) {
        if (当前应用 == null) {
            return new ArrayList<>();
        }
        try {
            应用信息 单个 = 应用扫描器.扫描单个(this, 包名);
            if (单个 != null) {
                权限数据器.保存(包名, 单个.权限清单);
                return 单个.权限清单;
            }
        } catch (Throwable 忽略) {
            // 忽略读取失败
        }
        return new ArrayList<>();
    }

    /** 合并 dumpsys package 与 appops get 的实时状态并落库。 */
    private List<权限条目> 合并实时状态(List<权限条目> 原始) {
        if (原始.isEmpty()) {
            return 原始;
        }
        Map<String, 权限状态读取器.运行状态> 运行状态 = 权限状态读取器.读取(包名);
        Map<String, 权限操作读取器.操作状态> 操作状态 = 权限操作读取器.读取(包名);
        for (权限条目 条目 : 原始) {
            权限状态读取器.运行状态 状态 = 运行状态.get(条目.权限名);
            if (状态 != null) {
                条目.已授予 = 状态.已授予;
                if (状态.用户固定) {
                    条目.系统固定 = true;
                }
            }
            String 操作 = 条目.操作名;
            if (TextUtils.isEmpty(操作)) {
                操作 = 权限词典.权限对应操作(条目.权限名);
            }
            if (!TextUtils.isEmpty(操作)) {
                条目.操作名 = 操作;
                权限操作读取器.操作状态 模式 = 操作状态.get(操作);
                if (模式 != null) {
                    条目.操作模式 = 模式.模式;
                    条目.仅前台 = "foreground".equals(模式.模式);
                    if (模式.最近使用时间 > 0) {
                        条目.最近使用时间 = 模式.最近使用时间;
                    }
                }
            }
        }
        权限数据器.保存(包名, 原始);
        return 原始;
    }

    private void 显示原始记录(权限事件 事件) {
        String 正文 = "时间：" + 时间格式.显示(事件.时间) + "\n"
                + "应用：" + (TextUtils.isEmpty(事件.包名) ? 包名 : 事件.包名) + "\n"
                + "操作：" + 事件.权限中文 + "（" + 事件.操作名 + "）\n"
                + "位置：" + 事件.前后台文案() + "\n"
                + "结果：" + 事件.结果 + "\n"
                + "来源：" + 事件.来源 + "\n\n"
                + "原始记录：\n" + (TextUtils.isEmpty(事件.原始行) ? "—" : 事件.原始行);
        new MaterialAlertDialogBuilder(this, R.style.主题_对话框)
                .setTitle("权限使用详情")
                .setMessage(正文)
                .setPositiveButton("知道了", null)
                .show();
    }

    private void 打开管控(权限条目 条目) {
        管控底部弹窗 弹窗 = 管控底部弹窗.创建(
                应用 == null || TextUtils.isEmpty(应用.名称) ? 包名 : 应用.名称, 包名, 条目);
        弹窗.设置回调(this);
        弹窗.show(getSupportFragmentManager(), "权限管控");
    }

    /** 1.4：批量管控与管控历史都收在右上角，列表结构一点没动。 */
    private boolean 处理菜单(MenuItem 项) {
        int 编号 = 项.getItemId();
        if (编号 == R.id.menu_batch_foreground) {
            确认批量(管控命令.仅前台);
            return true;
        }
        if (编号 == R.id.menu_batch_deny) {
            确认批量(管控命令.拒绝);
            return true;
        }
        if (编号 == R.id.menu_control_log) {
            打开管控历史();
            return true;
        }
        return false;
    }

    /** 1.4.1：从这一页进去的「管控历史」只看这个应用，不要塞给他全机记录。 */
    private void 打开管控历史() {
        Intent 意图 = new Intent(this, 管控历史页.class);
        意图.putExtra(管控历史页.参数_包名, 包名);
        if (应用 != null && !TextUtils.isEmpty(应用.名称)) {
            意图.putExtra(管控历史页.参数_名称, 应用.名称);
        }
        startActivity(意图);
    }

    /** 候选：能管控、状态还不对、并且这一档在当前系统上真能执行。 */
    private List<权限条目> 批量候选(String 键) {
        List<权限条目> 候选 = new ArrayList<>();
        for (权限条目 条目 : 权限列表) {
            if (条目 == null || !条目.可管控()) {
                continue;
            }
            int 状态 = 条目.状态码();
            if (管控命令.仅前台.equals(键) && 状态 == 权限条目.状态_仅前台) {
                continue;
            }
            if (管控命令.拒绝.equals(键) && 状态 == 权限条目.状态_已拒绝) {
                continue;
            }
            if (!管控命令.可行(包名, 条目.权限名, 条目.操作名, 键, 条目.允许管控)) {
                continue;
            }
            候选.add(条目);
        }
        return 候选;
    }

    private void 确认批量(String 键) {
        if (批量中) {
            界面工具.提示(this, "上一批还在写入，等它跑完");
            return;
        }
        if (!通道网关.可用()) {
            界面工具.提示(this, "请先授予 Root 或 Shizuku 权限");
            return;
        }
        final List<权限条目> 候选 = 批量候选(键);
        if (候选.isEmpty()) {
            界面工具.提示(this, "没有需要改的权限");
            return;
        }
        String 动作 = 管控命令.动作文案(键);
        StringBuilder 正文 = new StringBuilder();
        if (应用 != null && 应用.系统应用 && 管控命令.拒绝.equals(键)) {
            // 对系统应用批量拒绝是真的会让手机缺功能（拨号、短信、输入法），先把话说在前面
            正文.append("这是系统应用。批量拒绝可能让拨号、短信、输入法这类系统功能直接不能用，"
                    + "出问题只能逐条改回来。\n\n");
        }
        正文.append("逐条通过 Root / Shizuku 写进系统，可能需要几十秒，期间请别退出这一页；"
                + "真跑久了可以按「停止」，已经写进去的会保留。\n\n");
        正文.append("批量改动不能一键撤回；想反悔只能逐条改回来。每一次（成功或失败）都会记进「管控历史」。");
        new MaterialAlertDialogBuilder(this, R.style.主题_对话框)
                .setTitle("把 " + 候选.size() + " 项权限" + 动作 + "？")
                .setMessage(正文.toString())
                .setNegativeButton("取消", null)
                .setPositiveButton(应用 != null && 应用.系统应用 ? "我知道，继续" : "开始",
                        (对话框, 位置) -> 执行批量(键, 候选))
                .show();
    }

    private void 执行批量(final String 键, final List<权限条目> 候选) {
        批量中 = true;
        请求停止 = false;
        final int 总数 = 候选.size();
        final AlertDialog 进度 = new MaterialAlertDialogBuilder(this, R.style.主题_对话框)
                .setTitle("正在逐条写入")
                .setMessage("0 / " + 总数)
                .setCancelable(false)
                .setNegativeButton("停止", null)
                .create();
        进度.setOnShowListener(忽略 -> {
            // 1.4.1：40 项最坏能跑上几分钟，中间总得有个刹车——
            // 已经写进去的照样留痕，没轮到的原样不动。
            if (进度.getButton(AlertDialog.BUTTON_NEGATIVE) != null) {
                进度.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener(视图 -> {
                    请求停止 = true;
                    视图.setEnabled(false);
                    进度.setMessage("正在停下…已经写进去的会保留");
                });
            }
        });
        进度.show();

        后台.execute(() -> {
            int 成功数 = 0;
            int 已处理 = 0;
            String 首个失败 = "";
            for (int 序号 = 0; 序号 < 总数; 序号++) {
                if (isFinishing() || isDestroyed() || 请求停止) {
                    break;
                }
                权限条目 条目 = 候选.get(序号);
                String 命令 = 管控命令.组装(包名, 条目.权限名, 条目.操作名, 键, 条目.允许管控);
                boolean 成功 = false;
                String 说明;
                if (命令.isEmpty()) {
                    说明 = "该权限在当前系统上无法批量修改";
                } else {
                    执行结果 结果 = 通道网关.执行(命令, 12000);
                    成功 = 结果.成功();
                    说明 = 成功 ? ("批量 · 已执行：" + 命令) : 结果.摘要();
                }
                已处理++;
                if (成功) {
                    成功数++;
                } else if (首个失败.isEmpty()) {
                    String 名称 = TextUtils.isEmpty(条目.中文名) ? 条目.权限名 : 条目.中文名;
                    首个失败 = 名称 + " — " + 说明;
                }
                try {
                    管控日志数据器.记录(包名, 条目.权限名, 键, 成功, 说明);
                } catch (Throwable 忽略) {
                    // 审计写不进去不影响已经写入系统的结果
                }
                final String 文案 = 已处理 + " / " + 总数 + " · 成功 " + 成功数;
                runOnUiThread(() -> {
                    if (!请求停止 && 进度.isShowing()) {
                        进度.setMessage(文案);
                    }
                });
            }

            final boolean 停止过 = 请求停止;
            final int 最终处理 = 已处理;

            // 批量写完，旧状态一次性作废：不清的话详情页会拿缓存里的旧清单顶上
            权限状态读取器.清除缓存();
            权限操作读取器.清除缓存();
            synchronized (权限缓存) {
                权限缓存.remove(包名);
            }

            final int 最终成功 = 成功数;
            final String 失败原因 = 首个失败;
            runOnUiThread(() -> {
                批量中 = false;
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                if (进度.isShowing()) {
                    进度.dismiss();
                }
                刷新();
                汇总批量(最终处理, 总数, 最终成功, 失败原因, 停止过);
            });
        });
    }

    private void 汇总批量(int 已处理, int 总数, int 成功, String 首个失败原因, boolean 停止过) {
        int 失败 = 已处理 - 成功;
        int 没动 = 总数 - 已处理;
        StringBuilder 正文 = new StringBuilder();
        if (停止过) {
            正文.append("已处理 ").append(已处理).append(" / ").append(总数).append(" 项：成功 ")
                    .append(成功).append("，失败 ").append(失败).append("。");
            正文.append("\n\n剩下的 ").append(没动).append(" 项没动，权限保持原样。");
        } else {
            正文.append("成功 ").append(成功).append(" 项，失败 ").append(失败).append(" 项。");
        }
        if (失败 > 0) {
            正文.append("\n\n第一条失败：").append(首个失败原因);
            正文.append("\n\n每一条的原因都在「管控历史」里，点开可以看系统原话。");
        } else if (!停止过) {
            正文.append("\n\n每一次都写进了「管控历史」，随时能回头核对。");
        }
        String 标题;
        if (停止过) {
            标题 = 失败 == 0 ? "已停止，改了 " + 成功 + " 项" : "已停止，有失败";
        } else {
            标题 = 失败 == 0 ? "改完了" : "改完了，但有失败";
        }
        new MaterialAlertDialogBuilder(this, R.style.主题_对话框)
                .setTitle(标题)
                .setMessage(正文.toString())
                .setNegativeButton("关闭", null)
                .setPositiveButton("看管控历史", (对话框, 位置) -> 打开管控历史())
                .show();
    }

    @Override
    public void 已修改(String 包名, String 权限名, boolean 成功, String 说明) {
        // 刚改完，旧状态和旧清单都不能再用
        权限状态读取器.清除缓存();
        权限操作读取器.清除缓存();
        synchronized (权限缓存) {
            权限缓存.remove(包名);
        }
        刷新();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 管控弹窗关闭后也会走 onResume，这里做节流，避免连续触发两次重查
        if (后台 != null && !后台.isShutdown() && 应用 != null
                && System.currentTimeMillis() - 上次刷新时间 > 1500) {
            刷新();
        }
    }

    @Override
    protected void onDestroy() {
        if (后台 != null) {
            后台.shutdownNow();
            后台 = null;
        }
        super.onDestroy();
    }
}

