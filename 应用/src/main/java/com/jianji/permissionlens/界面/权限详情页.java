package com.jianji.permissionlens.界面;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.jianji.permissionlens.R;
import com.jianji.permissionlens.工具.界面工具;
import com.jianji.permissionlens.工具.图标缓存;
import com.jianji.permissionlens.工具.权限词典;
import com.jianji.permissionlens.工具.时间格式;
import com.jianji.permissionlens.模型.权限应用用量;
import com.jianji.permissionlens.存储.事件数据器;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 权限详情页（二级页）：某个权限到底被谁用过。
 *
 * 例如在「权限」页点「精确位置」，这里就列出哪些应用拿过位置、各几次、
 * 第一次和最近一次分别是什么时候、是前台还是后台。
 */
public class 权限详情页 extends AppCompatActivity {

    public static final String 参数_权限名 = "权限名";
    public static final String 参数_中文名 = "中文名";
    public static final String 参数_说明 = "说明";

    private String 权限名 = "";
    private String 中文名 = "";
    private String 说明 = "";

    private TextView 标题文本;
    private TextView 原始文本;
    private TextView 说明文本;
    private TextView 统计文本;
    private TextView 副标题;
    private LinearLayout 容器;
    private ExecutorService 后台;

    @Override
    protected void onCreate(Bundle 状态) {
        super.onCreate(状态);
        界面工具.开启沉浸式(this);
        setContentView(R.layout.activity_perm_detail);

        权限名 = 取文本(参数_权限名);
        中文名 = 取文本(参数_中文名);
        说明 = 取文本(参数_说明);
        if (TextUtils.isEmpty(权限名)) {
            finish();
            return;
        }
        if (TextUtils.isEmpty(中文名)) {
            中文名 = 权限词典.权限中文(权限名);
        }
        if (TextUtils.isEmpty(说明)) {
            说明 = 权限词典.权限说明(权限名);
        }

        Toolbar 工具栏 = findViewById(R.id.perm_detail_toolbar);
        工具栏.setNavigationOnClickListener(视图 -> finish());
        界面工具.留出系统栏(工具栏, true, false, 界面工具.转像素(this, 4));
        界面工具.留出系统栏(findViewById(R.id.perm_detail_scroll), false, true,
                界面工具.转像素(this, 12));

        标题文本 = findViewById(R.id.perm_detail_title);
        原始文本 = findViewById(R.id.perm_detail_raw);
        说明文本 = findViewById(R.id.perm_detail_desc);
        统计文本 = findViewById(R.id.perm_detail_stats);
        副标题 = findViewById(R.id.perm_detail_subtitle);
        容器 = findViewById(R.id.perm_detail_container);

        标题文本.setText(中文名);
        原始文本.setText(权限名);
        说明文本.setText(TextUtils.isEmpty(说明) ? "系统自定义权限，暂无中文说明" : 说明);

        后台 = Executors.newSingleThreadExecutor();
        加载();
    }

    private String 取文本(String 键) {
        Intent 意图 = getIntent();
        if (意图 == null) {
            return "";
        }
        String 值 = 意图.getStringExtra(键);
        return 值 == null ? "" : 值;
    }

    private void 加载() {
        final String 当前权限名 = 权限名;
        后台.execute(() -> {
            List<权限应用用量> 列表;
            try {
                列表 = 事件数据器.权限应用用量(当前权限名);
            } catch (Throwable 异常) {
                列表 = new ArrayList<>();
            }
            final List<权限应用用量> 结果 = 列表;
            if (isFinishing() || isDestroyed()) {
                return;
            }
            runOnUiThread(() -> 渲染(结果));
        });
    }

    private void 渲染(List<权限应用用量> 列表) {
        int 总次数 = 0;
        int 前台 = 0;
        int 后台次数 = 0;
        long 最早 = Long.MAX_VALUE;
        long 最晚 = 0;
        for (权限应用用量 项 : 列表) {
            总次数 += 项.次数;
            前台 += 项.前台次数;
            后台次数 += 项.后台次数;
            if (项.最早时间 > 0 && 项.最早时间 < 最早) {
                最早 = 项.最早时间;
            }
            if (项.最晚时间 > 最晚) {
                最晚 = 项.最晚时间;
            }
        }
        if (列表.isEmpty()) {
            最早 = 0;
        }

        StringBuilder 统计 = new StringBuilder();
        统计.append("一共 ").append(总次数).append(" 次 · ");
        统计.append(列表.size()).append(" 个应用用过\n");
        统计.append("前台 ").append(前台).append(" 次 · 后台 ").append(后台次数).append(" 次\n");
        if (最晚 > 0) {
            统计.append("第一次 ").append(时间格式.显示(最早))
                    .append("（").append(时间格式.相对(最早)).append("）\n");
            统计.append("最近一次 ").append(时间格式.显示(最晚))
                    .append("（").append(时间格式.相对(最晚)).append("）");
        } else {
            统计.append("还没有使用记录");
        }
        统计文本.setText(统计.toString());
        副标题.setText(列表.isEmpty()
                ? "还没有应用用过这个权限"
                : "按使用次数从多到少排列，点一个应用可以看它的全部权限");

        容器.removeAllViews();
        LayoutInflater 布局器 = LayoutInflater.from(this);
        for (权限应用用量 项 : 列表) {
            View 行 = 布局器.inflate(R.layout.item_perm_app, 容器, false);
            TextView 名称 = 行.findViewById(R.id.perm_app_name);
            TextView 元信息 = 行.findViewById(R.id.perm_app_meta);
            TextView 时间 = 行.findViewById(R.id.perm_app_time);
            TextView 次数 = 行.findViewById(R.id.perm_app_count);
            ImageView 图标 = 行.findViewById(R.id.perm_app_icon);

            名称.setText(项.名称);
            元信息.setText("前台 " + 项.前台次数 + " 次 · 后台 " + 项.后台次数 + " 次");
            时间.setText("第一次 " + 时间格式.相对(项.最早时间)
                    + " · 最近 " + 时间格式.相对(项.最晚时间));
            次数.setText(项.次数 + " 次");
            图标缓存.异步取(this, 项.包名, 图标);

            行.setOnClickListener(视图 -> {
                Intent 意图 = new Intent(this, 应用详情页.class);
                意图.putExtra(应用详情页.参数_包名, 项.包名);
                意图.putExtra("名称", 项.名称);
                startActivity(意图);
            });
            容器.addView(行);
        }

        if (列表.isEmpty()) {
            TextView 空 = new TextView(this);
            空.setText("这个权限暂时没有使用记录。开启实时监控后，有人用了就会出现在这里。");
            空.setTextSize(13f);
            空.setTextColor(getColor(R.color.文本次级));
            空.setPadding(0, 界面工具.转像素(this, 10), 0, 0);
            容器.addView(空);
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
