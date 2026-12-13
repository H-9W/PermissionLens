package com.jianji.permissionlens.界面;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.jianji.permissionlens.R;
import com.jianji.permissionlens.工具.界面工具;
import com.jianji.permissionlens.工具.管控命令;
import com.jianji.permissionlens.工具.权限词典;
import com.jianji.permissionlens.工具.时间格式;
import com.jianji.permissionlens.模型.管控记录;
import com.jianji.permissionlens.存储.管控日志数据器;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 管控历史：把「改过什么、成没成」摊在桌面上。
 *
 * 1.3.x 之前，管控日志只写不读——设置页只显示「管控 N 次」，
 * 改失败之后除了那一条 Toast 就再也找不回来。这一页补上这条回路。
 */
public class 管控历史页 extends AppCompatActivity {

    /** 从应用详情页的「管控历史」进来时带上包名，这一页就只看这个应用。 */
    public static final String 参数_包名 = "只看包名";
    public static final String 参数_名称 = "只看名称";

    private static final int 最多读取 = 500;

    private 管控历史适配器 适配器;
    private 滑动分段条 筛选条;
    private TextView 汇总文本;
    private TextView 空文本;
    private View 作用域行;
    private TextView 作用域文本;

    private final List<管控记录> 全部 = new ArrayList<>();
    private final Map<String, String> 名称表 = new HashMap<>();
    private final ExecutorService 后台 = Executors.newSingleThreadExecutor();

    private String 作用域包名 = "";
    private String 作用域名称 = "";

    private int 当前筛选 = 0; // 0 全部 · 1 成功 · 2 失败
    private boolean 正在加载;
    private boolean 刚创建 = true;

    @Override
    protected void onCreate(Bundle 状态) {
        super.onCreate(状态);
        界面工具.开启沉浸式(this);
        setContentView(R.layout.activity_control_log);

        作用域包名 = 取文本(getIntent(), 参数_包名);
        作用域名称 = 取文本(getIntent(), 参数_名称);

        Toolbar 工具栏 = findViewById(R.id.log_toolbar);
        工具栏.setNavigationOnClickListener(视图 -> finish());
        界面工具.留出系统栏(工具栏, true, false, 界面工具.转像素(this, 4));

        汇总文本 = findViewById(R.id.log_summary);
        空文本 = findViewById(R.id.log_empty);
        作用域行 = findViewById(R.id.log_scope);
        作用域文本 = findViewById(R.id.log_scope_text);
        作用域行.setOnClickListener(视图 -> {
            作用域包名 = "";
            作用域名称 = "";
            刷新作用域();
            加载();
        });
        刷新作用域();

        RecyclerView 列表 = findViewById(R.id.log_list);
        列表.setLayoutManager(new LinearLayoutManager(this));
        列表.setHasFixedSize(true);
        列表.setItemAnimator(null);
        列表.setItemViewCacheSize(16);
        界面工具.留出系统栏(列表, false, true, 界面工具.转像素(this, 12));
        适配器 = new 管控历史适配器(this::打开详情);
        列表.setAdapter(适配器);

        筛选条 = findViewById(R.id.log_filter);
        筛选条.设置项(new String[]{"全部", "成功", "失败"});
        筛选条.设置回调(下标 -> {
            当前筛选 = 下标;
            应用筛选();
        });
        筛选条.设选中(0, false);

        加载();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 第一次进来 onCreate 已经读过；之后再回来（比如去详情页批量改完）一律重读，
        // 哪怕刚才一条都没有——否则「先空着进来、改完再回来」会一直停在空态
        if (刚创建) {
            刚创建 = false;
            return;
        }
        加载();
    }

    private void 加载() {
        if (正在加载) {
            return;
        }
        正在加载 = true;
        后台.execute(() -> {
            List<管控记录> 记录列表;
            try {
                // 1.4.1：从应用详情点「管控历史」，看到的却是全机记录——这里按包名直接查
                记录列表 = 管控日志数据器.查询最新(作用域包名, 最多读取);
            } catch (Throwable 异常) {
                记录列表 = new ArrayList<>();
            }
            Map<String, String> 名称 = new HashMap<>();
            for (管控记录 记录 : 记录列表) {
                if (!名称.containsKey(记录.包名)) {
                    名称.put(记录.包名, 查名称(记录.包名));
                }
            }
            final List<管控记录> 结果记录 = 记录列表;
            final Map<String, String> 结果名称 = 名称;
            if (isFinishing() || isDestroyed()) {
                正在加载 = false;
                return;
            }
            runOnUiThread(() -> {
                正在加载 = false;
                全部.clear();
                全部.addAll(结果记录);
                名称表.clear();
                名称表.putAll(结果名称);
                应用筛选();
            });
        });
    }

    private String 查名称(String 包名) {
        if (TextUtils.isEmpty(包名)) {
            return "";
        }
        try {
            com.jianji.permissionlens.模型.应用信息 应用 =
                    com.jianji.permissionlens.存储.应用数据器.取(包名);
            if (应用 != null && !TextUtils.isEmpty(应用.名称)) {
                return 应用.名称;
            }
        } catch (Throwable 忽略) {
            // 库里没有就退回去问系统
        }
        try {
            PackageManager 管理器 = getPackageManager();
            return 管理器.getApplicationLabel(管理器.getApplicationInfo(包名, 0)).toString();
        } catch (Throwable 忽略) {
            return 包名;
        }
    }

    private void 应用筛选() {
        int 成功数 = 0;
        for (管控记录 记录 : 全部) {
            if (记录.成功) {
                成功数++;
            }
        }
        int 失败数 = 全部.size() - 成功数;
        汇总文本.setText("共 " + 全部.size() + " 次 · 成功 " + 成功数 + " · 失败 " + 失败数);

        List<管控记录> 子集 = new ArrayList<>();
        for (管控记录 记录 : 全部) {
            if (当前筛选 == 0 || (当前筛选 == 1 && 记录.成功) || (当前筛选 == 2 && !记录.成功)) {
                子集.add(记录);
            }
        }
        适配器.提交(子集, 名称表);

        boolean 空 = 子集.isEmpty();
        空文本.setVisibility(空 ? View.VISIBLE : View.GONE);
        if (空) {
            if (全部.isEmpty()) {
                if (TextUtils.isEmpty(作用域包名)) {
                    空文本.setText("还没有管控记录。\n在应用详情里把某项权限改成「仅前台」或「拒绝」，这里就会记账。");
                } else {
                    空文本.setText("「" + 当前应用名() + "」还没有管控记录。\n在它的详情页右上角 ⋮ 里可以一次改一类权限。");
                }
            } else if (当前筛选 == 1) {
                空文本.setText("这 " + 全部.size() + " 次管控全部没成功。\n切到「失败」看看系统回了什么。");
            } else {
                空文本.setText("没有失败的记录。\n这是好事：写进系统的每一次都生效了。");
            }
        }
    }

    private void 刷新作用域() {
        boolean 有 = !TextUtils.isEmpty(作用域包名);
        作用域行.setVisibility(有 ? View.VISIBLE : View.GONE);
        if (有) {
            作用域文本.setText("只看「" + 当前应用名() + "」");
            汇总文本.setTextSize(20f);
            ((TextView) findViewById(R.id.log_note)).setText("这个应用改过的每一项都在这；点上面一行可以看全机记录。");
        } else {
            汇总文本.setTextSize(24f);
            ((TextView) findViewById(R.id.log_note)).setText("每次改权限都会留一条：谁、哪项、改成什么、成没成。记录只存在本机。");
        }
    }

    private String 当前应用名() {
        if (!TextUtils.isEmpty(作用域名称)) {
            return 作用域名称;
        }
        String 查到的 = 查名称(作用域包名);
        return TextUtils.isEmpty(查到的) ? 作用域包名 : 查到的;
    }

    private static String 取文本(Intent 意图, String 键) {
        if (意图 == null) {
            return "";
        }
        String 值 = 意图.getStringExtra(键);
        return 值 == null ? "" : 值;
    }

    private void 打开详情(管控记录 记录) {
        String 查到的名称 = 名称表.get(记录.包名);
        final String 名称 = TextUtils.isEmpty(查到的名称) ? 记录.包名 : 查到的名称;
        String 权限中文 = 权限词典.权限中文(记录.目标);
        StringBuilder 正文 = new StringBuilder();
        正文.append("时间：").append(时间格式.显示日期(记录.时间)).append('\n');
        正文.append("应用：").append(名称).append('\n');
        正文.append("包名：").append(记录.包名).append('\n');
        正文.append("权限：").append(TextUtils.isEmpty(权限中文) ? 记录.目标 : 权限中文)
                .append("（").append(记录.目标).append("）\n");
        正文.append("改成：").append(管控命令.动作文案(记录.动作)).append('\n');
        正文.append("结果：").append(记录.成功 ? "成功" : "失败");
        if (!TextUtils.isEmpty(记录.说明)) {
            正文.append("\n\n").append(记录.说明);
        }
        new MaterialAlertDialogBuilder(this, R.style.主题_对话框)
                .setTitle(记录.成功 ? "这次管控的底细" : "这次为什么没成")
                .setMessage(正文.toString())
                .setNegativeButton("关闭", null)
                .setPositiveButton("打开应用", (对话框, 位置) -> {
                    Intent 意图 = new Intent(this, 应用详情页.class);
                    意图.putExtra(应用详情页.参数_包名, 记录.包名);
                    意图.putExtra("名称", 名称);
                    startActivity(意图);
                })
                .show();
    }

    @Override
    protected void onDestroy() {
        后台.shutdownNow();
        super.onDestroy();
    }
}
