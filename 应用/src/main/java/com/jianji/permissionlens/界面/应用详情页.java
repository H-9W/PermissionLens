package com.jianji.permissionlens.界面;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;

import androidx.annotation.Nullable;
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
import com.jianji.permissionlens.工具.时间格式;
import com.jianji.permissionlens.模型.权限事件;
import com.jianji.permissionlens.模型.权限条目;
import com.jianji.permissionlens.模型.应用信息;
import com.jianji.permissionlens.存储.应用数据器;
import com.jianji.permissionlens.存储.事件数据器;
import com.jianji.permissionlens.存储.权限数据器;
import com.jianji.permissionlens.存储.风险数据器;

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

