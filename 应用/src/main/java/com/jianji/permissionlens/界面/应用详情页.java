package com.jianji.permissionlens.界面;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.jianji.permissionlens.R;
import com.jianji.permissionlens.采集.应用扫描器;
import com.jianji.permissionlens.采集.权限操作读取器;
import com.jianji.permissionlens.采集.权限状态读取器;
import com.jianji.permissionlens.工具.界面工具;
import com.jianji.permissionlens.工具.图标缓存;
import com.jianji.permissionlens.工具.权限词典;
import com.jianji.permissionlens.工具.时间格式;
import com.jianji.permissionlens.模型.权限事件;
import com.jianji.permissionlens.模型.权限条目;
import com.jianji.permissionlens.模型.应用信息;
import com.jianji.permissionlens.存储.应用数据器;
import com.jianji.permissionlens.存储.事件数据器;
import com.jianji.permissionlens.存储.权限数据器;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** 应用详情页：权限清单 + 实时管控 + 最近记录。 */
public class 应用详情页 extends AppCompatActivity implements 管控底部弹窗.回调 {

    public static final String 参数_包名 = "包名";

    private String 包名 = "";
    private 应用信息 应用;
    private final List<权限条目> 权限列表 = new ArrayList<>();
    private final Map<String, String> 名称表 = new HashMap<>();

    private ImageView 图标视图;
    private TextView 名称文本;
    private TextView 包名文本;
    private TextView 类型徽标;
    private TextView 权限徽标;
    private TextView 元信息文本;
    private LinearLayout 权限容器;
    private LinearLayout 事件容器;
    private ExecutorService 后台;
    private boolean 正在刷新;
    private boolean 已展开全部权限;
    private long 上次刷新时间;
    private static final int 首屏权限数 = 60;

    /**
     * 刚看过的应用先拿内存里的权限清单顶上，点进去马上就有内容，
     * 不用等数据库和系统状态读完。最多留 12 个应用，避免占内存。
     */
    private static final java.util.LinkedHashMap<String, List<权限条目>> 权限缓存 =
            new java.util.LinkedHashMap<String, List<权限条目>>(16, 0.75f, true) {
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

        Toolbar 工具栏 = findViewById(R.id.detail_toolbar);
        工具栏.setNavigationOnClickListener(视图 -> finish());
        // 标题栏单独让出状态栏高度，否则会被状态栏压住
        界面工具.留出系统栏(工具栏, true, false, 界面工具.转像素(this, 4));

        图标视图 = findViewById(R.id.detail_icon);
        名称文本 = findViewById(R.id.detail_name);
        包名文本 = findViewById(R.id.detail_pkg);
        类型徽标 = findViewById(R.id.detail_badge_type);
        权限徽标 = findViewById(R.id.detail_badge_perm);
        元信息文本 = findViewById(R.id.detail_meta);
        权限容器 = findViewById(R.id.detail_perm_container);
        事件容器 = findViewById(R.id.detail_event_container);
        // 正文只让出底部手势条，顶部已经由标题栏承担，避免重复留白
        界面工具.留出系统栏(findViewById(R.id.detail_scroll), false, true,
                界面工具.转像素(this, 12));

        后台 = Executors.newSingleThreadExecutor();

        // 先把名字填上、把上次看过的清单顶上，页面瞬间有内容，再慢慢补最新状态
        String 传入名称 = getIntent() == null ? "" : getIntent().getStringExtra("名称");
        if (!TextUtils.isEmpty(传入名称)) {
            名称文本.setText(传入名称);
        }
        包名文本.setText(包名);
        List<权限条目> 缓存清单;
        synchronized (权限缓存) {
            缓存清单 = 权限缓存.get(包名);
        }
        if (缓存清单 != null && !缓存清单.isEmpty()) {
            权限列表.clear();
            权限列表.addAll(缓存清单);
            权限徽标.setText("权限 " + 已授予数(权限列表) + "/" + 权限列表.size());
            渲染权限(权限列表);
        }
        刷新();
    }

    private int 已授予数(List<权限条目> 权限) {
        int 已授予 = 0;
        for (权限条目 条目 : 权限) {
            if (条目.已授予) {
                已授予++;
            }
        }
        return 已授予;
    }

    private void 刷新() {
        if (后台 == null || 后台.isShutdown()) {
            return;
        }
        if (正在刷新) {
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
            final 应用信息 结果应用 = 当前应用;
            final List<权限条目> 结果权限 = 权限;
            final List<权限事件> 结果事件 = 事件;
            if (isFinishing()) {
                正在刷新 = false;
                return;
            }
            runOnUiThread(() -> {
                应用 = 结果应用;
                权限列表.clear();
                权限列表.addAll(结果权限);
                // 按分组排一下，避免同一个分组标题在清单里重复出现
                权限列表.sort((甲, 乙) -> {
                    String 甲组 = 甲.分组 == null ? "" : 甲.分组;
                    String 乙组 = 乙.分组 == null ? "" : 乙.分组;
                    return 甲组.compareTo(乙组);
                });
                渲染头部(结果应用);
                渲染权限(权限列表);
                渲染记录(结果事件);
                正在刷新 = false;
            });

            // 第二阶段：把系统里的真实授权状态补上（有缓存，通常几十毫秒）
            if (!权限.isEmpty()) {
                List<权限条目> 最新 = 合并实时状态(权限);
                synchronized (权限缓存) {
                    权限缓存.put(包名, new ArrayList<>(最新));
                }
                if (isFinishing()) {
                    return;
                }
                runOnUiThread(() -> {
                    if (isFinishing() || 权限列表.isEmpty()) {
                        return;
                    }
                    权限列表.clear();
                    权限列表.addAll(最新);
                    权限列表.sort((甲, 乙) -> {
                        String 甲组 = 甲.分组 == null ? "" : 甲.分组;
                        String 乙组 = 乙.分组 == null ? "" : 乙.分组;
                        return 甲组.compareTo(乙组);
                    });
                    权限徽标.setText("权限 " + 已授予数(权限列表) + "/" + 权限列表.size());
                    渲染权限(权限列表);
                });
            }
        });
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

    private void 渲染头部(应用信息 当前应用) {
        String 显示名 = 包名;
        if (当前应用 != null && !TextUtils.isEmpty(当前应用.名称)) {
            显示名 = 当前应用.名称;
        }
        if (当前应用 == null) {
            try {
                android.content.pm.PackageInfo 包信息 =
                        getPackageManager().getPackageInfo(包名, 0);
                显示名 = getPackageManager().getApplicationLabel(包信息.applicationInfo).toString();
            } catch (Throwable 忽略) {
                // 保留包名
            }
        }
        名称文本.setText(显示名);
        包名文本.setText(包名);
        图标缓存.异步取(this, 包名, 图标视图);
        名称表.clear();
        名称表.put(包名, 显示名);

        int 总数 = 权限列表.size();
        int 授予数 = 0;
        for (权限条目 条目 : 权限列表) {
            if (条目.已授予) {
                授予数++;
            }
        }
        权限徽标.setText("权限 " + 授予数 + "/" + 总数);

        StringBuilder 信息 = new StringBuilder();
        if (当前应用 != null && !TextUtils.isEmpty(当前应用.名称)) {
            信息.append(当前应用.身份文案()).append('\n');
            信息.append("版本 ").append(当前应用.版本文案())
                    .append(" · 目标 SDK ").append(当前应用.目标版本).append('\n');
            信息.append("UID ").append(当前应用.用户编号)
                    .append(当前应用.已启用 ? " · 已启用" : " · 已停用").append('\n');
            if (当前应用.最近使用时间 > 0) {
                信息.append("最近使用 ").append(时间格式.显示(当前应用.最近使用时间))
                        .append("（").append(时间格式.相对(当前应用.最近使用时间)).append("）");
            }
        } else {
            信息.append("本地暂无扫描记录，权限清单来自系统实时读取");
        }
        元信息文本.setText(信息.toString());

        设置类型徽标(类型徽标, 当前应用 != null && 当前应用.系统应用);
    }

    private void 设置类型徽标(TextView 徽标, boolean 系统应用) {
        GradientDrawable 背景 = new GradientDrawable();
        背景.setCornerRadius(界面工具.转像素(this, 10));
        背景.setColor(系统应用 ? Color.parseColor("#E6E9F5") : Color.parseColor("#E0F2F1"));
        徽标.setBackground(背景);
        徽标.setText(系统应用 ? "系统应用" : "第三方应用");
        徽标.setTextColor(Color.parseColor("#1F2A37"));
    }

    private void 渲染权限(List<权限条目> 权限) {
        权限容器.removeAllViews();
        LayoutInflater 布局器 = LayoutInflater.from(this);
        // 权限多的应用一次性塞几百行会明显卡顿，先渲染一屏，剩下的点按钮再展开
        boolean 需要折叠 = !已展开全部权限 && 权限.size() > 首屏权限数;
        int 上限 = 需要折叠 ? 首屏权限数 : 权限.size();
        String 当前分组 = "";
        for (int 序号 = 0; 序号 < 上限; 序号++) {
            权限条目 条目 = 权限.get(序号);
            String 分组 = 条目.分组 == null || 条目.分组.isEmpty() ? "其他" : 条目.分组;
            if (!分组.equals(当前分组)) {
                当前分组 = 分组;
                TextView 标题 = new TextView(this);
                标题.setText(分组);
                标题.setTextSize(13f);
                标题.setTextColor(getColor(R.color.文本次级));
                标题.setPadding(0, 界面工具.转像素(this, 14), 0, 界面工具.转像素(this, 2));
                权限容器.addView(标题);
            }
            View 行 = 布局器.inflate(R.layout.item_perm, 权限容器, false);
            TextView 名称 = 行.findViewById(R.id.perm_name);
            TextView 说明 = 行.findViewById(R.id.perm_desc);
            TextView 元信息 = 行.findViewById(R.id.perm_meta);
            TextView 状态 = 行.findViewById(R.id.perm_status);
            View 管控 = 行.findViewById(R.id.perm_control);

            String 中文 = TextUtils.isEmpty(条目.中文名) ? 权限词典.权限中文(条目.权限名) : 条目.中文名;
            名称.setText(中文);
            说明.setText(TextUtils.isEmpty(条目.说明) ? 条目.权限名 : 条目.说明);

            StringBuilder 附注 = new StringBuilder(条目.来源);
            if (!TextUtils.isEmpty(条目.操作模式)) {
                附注.append(" · 操作 ").append(操作模式文案(条目.操作模式));
            }
            if (条目.最近使用时间 > 0) {
                附注.append(" · 最近 ").append(时间格式.相对(条目.最近使用时间));
            }
            元信息.setText(附注.toString());

            状态.setText(条目.状态文案());
            设置状态徽标(状态, 条目.状态码());

            if (条目.可管控()) {
                管控.setVisibility(View.VISIBLE);
                管控.setOnClickListener(视图 -> 打开管控(条目));
            } else {
                管控.setVisibility(View.GONE);
            }
            权限容器.addView(行);
        }
        if (需要折叠) {
            com.google.android.material.button.MaterialButton 展开按钮 =
                    new com.google.android.material.button.MaterialButton(this);
            展开按钮.setText("显示全部 " + 权限.size() + " 项权限");
            展开按钮.setTextSize(13f);
            展开按钮.setOnClickListener(视图 -> {
                已展开全部权限 = true;
                渲染权限(权限);
            });
            权限容器.addView(展开按钮);
        }
        if (权限.isEmpty()) {
            TextView 空 = new TextView(this);
            空.setText("暂未读取到权限清单，请先在设置页授权 Root 或 Shizuku。");
            空.setTextSize(13f);
            空.setTextColor(getColor(R.color.文本次级));
            权限容器.addView(空);
        }
    }

    private String 操作模式文案(String 模式) {
        switch (模式) {
            case "allow":
                return "允许";
            case "foreground":
                return "仅前台";
            case "ignore":
                return "拒绝";
            case "default":
                return "默认";
            default:
                return 模式;
        }
    }

    private void 设置状态徽标(TextView 徽标, int 状态码) {
        GradientDrawable 背景 = new GradientDrawable();
        背景.setCornerRadius(界面工具.转像素(this, 10));
        int 填充;
        int 文字;
        switch (状态码) {
            case 权限条目.状态_已授予:
                填充 = Color.parseColor("#DFF3E4");
                文字 = Color.parseColor("#1B7F4B");
                break;
            case 权限条目.状态_仅前台:
                填充 = Color.parseColor("#FFF1DC");
                文字 = Color.parseColor("#8A5300");
                break;
            case 权限条目.状态_已拒绝:
                填充 = Color.parseColor("#FBE0DE");
                文字 = Color.parseColor("#B3261E");
                break;
            case 权限条目.状态_系统固定:
                填充 = Color.parseColor("#E6E9F5");
                文字 = Color.parseColor("#2A3A6B");
                break;
            default:
                填充 = Color.parseColor("#ECEFF1");
                文字 = Color.parseColor("#4A5568");
        }
        背景.setColor(填充);
        徽标.setBackground(背景);
        徽标.setTextColor(文字);
    }

    private void 渲染记录(List<权限事件> 事件) {
        事件容器.removeAllViews();
        LayoutInflater 布局器 = LayoutInflater.from(this);
        if (名称表.isEmpty()) {
            名称表.put(包名, 应用 == null ? 包名 : 应用.名称);
        }
        for (权限事件 项 : 事件) {
            View 行 = 布局器.inflate(R.layout.item_event, 事件容器, false);
            事件适配器.绑定行(行, 项, 名称表);
            行.setOnClickListener(视图 -> 显示原始记录(项));
            事件容器.addView(行);
        }
        if (事件.isEmpty()) {
            TextView 空 = new TextView(this);
            空.setText("暂无使用记录。开启实时监控后，这里会显示前台/后台的每次权限调用。");
            空.setTextSize(13f);
            空.setTextColor(getColor(R.color.文本次级));
            事件容器.addView(空);
        }
    }

    private void 显示原始记录(权限事件 事件) {
        String 正文 = "时间：" + 时间格式.显示(事件.时间) + "\n"
                + "应用：" + (TextUtils.isEmpty(事件.包名) ? 包名 : 事件.包名) + "\n"
                + "操作：" + 事件.权限中文 + "（" + 事件.操作名 + "）\n"
                + "位置：" + 事件.前后台文案() + "\n"
                + "结果：" + 事件.结果 + "\n"
                + "来源：" + 事件.来源 + "\n\n"
                + "原始记录：\n" + (TextUtils.isEmpty(事件.原始行) ? "—" : 事件.原始行);
        new MaterialAlertDialogBuilder(this)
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
