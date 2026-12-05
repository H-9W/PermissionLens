package com.jianji.permissionlens.界面;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.jianji.permissionlens.R;
import com.jianji.permissionlens.工具.界面工具;
import com.jianji.permissionlens.工具.权限词典;
import com.jianji.permissionlens.模型.权限应用用量;
import com.jianji.permissionlens.存储.事件数据器;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 权限详情页（二级页）：某个权限到底被谁用过。
 *
 * 打开时先用标题、说明和上一次的统计把首屏画出来，再去库里补最新数字，
 * 不会出现“白屏等一会儿才出内容”。列表只有一条 RecyclerView，滚动时不重排全部行。
 */
public class 权限详情页 extends AppCompatActivity {

    public static final String 参数_权限名 = "权限名";
    public static final String 参数_中文名 = "中文名";
    public static final String 参数_说明 = "说明";

    private static final long 缓存有效期 = 30_000L;
    private static final Map<String, 缓存项> 缓存表 = new HashMap<>();

    private static class 缓存项 {
        final List<权限应用用量> 列表;
        final long 时刻;

        缓存项(List<权限应用用量> 列表, long 时刻) {
            this.列表 = 列表;
            this.时刻 = 时刻;
        }
    }

    private String 权限名 = "";
    private String 中文名 = "";
    private String 说明 = "";
    private 权限详情适配器 适配器;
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

        RecyclerView 列表 = findViewById(R.id.perm_detail_list);
        列表.setLayoutManager(new LinearLayoutManager(this));
        列表.setHasFixedSize(true);
        列表.setItemAnimator(null);
        界面工具.留出系统栏(列表, false, true, 界面工具.转像素(this, 12));

        适配器 = new 权限详情适配器();
        适配器.设置点击(项 -> {
            Intent 意图 = new Intent(this, 应用详情页.class);
            意图.putExtra(应用详情页.参数_包名, 项.包名);
            意图.putExtra("名称", 项.名称);
            startActivity(意图);
        });
        列表.setAdapter(适配器);

        // 第一帧：标题、说明、上次的统计先出来
        权限详情适配器.汇总 首屏 = new 权限详情适配器.汇总();
        首屏.中文名 = 中文名;
        首屏.权限名 = 权限名;
        首屏.说明 = TextUtils.isEmpty(说明) ? "系统自定义权限，暂无中文说明" : 说明;
        缓存项 旧 = 取缓存(权限名);
        if (旧 != null) {
            填入统计(首屏, 旧.列表);
            首屏.已加载 = true;
            适配器.提交(首屏, 旧.列表);
        } else {
            适配器.提交(首屏, null);
        }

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
            写缓存(当前权限名, 列表);
            final List<权限应用用量> 结果 = 列表;
            if (isFinishing() || isDestroyed()) {
                return;
            }
            runOnUiThread(() -> {
                权限详情适配器.汇总 汇总 = new 权限详情适配器.汇总();
                汇总.中文名 = 中文名;
                汇总.权限名 = 权限名;
                汇总.说明 = TextUtils.isEmpty(说明) ? "系统自定义权限，暂无中文说明" : 说明;
                填入统计(汇总, 结果);
                汇总.已加载 = true;
                适配器.提交(汇总, 结果);
            });
        });
    }

    private static void 填入统计(权限详情适配器.汇总 汇总, List<权限应用用量> 列表) {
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
        汇总.总次数 = 总次数;
        汇总.应用数 = 列表.size();
        汇总.前台次数 = 前台;
        汇总.后台次数 = 后台次数;
        汇总.最早 = 列表.isEmpty() || 最早 == Long.MAX_VALUE ? 0 : 最早;
        汇总.最晚 = 最晚;
    }

    private static synchronized 缓存项 取缓存(String 权限名) {
        缓存项 项 = 缓存表.get(权限名);
        if (项 == null || System.currentTimeMillis() - 项.时刻 > 缓存有效期) {
            return null;
        }
        return 项;
    }

    private static synchronized void 写缓存(String 权限名, List<权限应用用量> 列表) {
        缓存表.put(权限名, new 缓存项(new ArrayList<>(列表), System.currentTimeMillis()));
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
