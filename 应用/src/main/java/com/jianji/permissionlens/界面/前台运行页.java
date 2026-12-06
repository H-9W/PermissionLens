package com.jianji.permissionlens.界面;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.jianji.permissionlens.R;
import com.jianji.permissionlens.存储.事件数据器;
import com.jianji.permissionlens.模型.权限事件;
import com.jianji.permissionlens.工具.界面工具;
import com.jianji.permissionlens.工具.时间格式;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 前台运行页：从实时页「前台」卡片进来，按应用归并前台权限调用。 */
public class 前台运行页 extends AppCompatActivity {

    private static final int 取记录条数 = 1200;

    @Override
    protected void onCreate(Bundle 状态) {
        super.onCreate(状态);
        界面工具.开启沉浸式(this);
        setContentView(R.layout.activity_foreground);

        MaterialToolbar 工具栏 = findViewById(R.id.foreground_toolbar);
        工具栏.setNavigationOnClickListener(视图 -> finish());
        界面工具.留出系统栏(工具栏, true, false, 界面工具.转像素(this, 4));

        RecyclerView 列表 = findViewById(R.id.foreground_list);
        列表.setLayoutManager(new LinearLayoutManager(this));
        列表.setHasFixedSize(true);
        列表.setItemAnimator(null);
        界面工具.留出系统栏(列表, false, true, 界面工具.转像素(this, 12));

        前台运行适配器 适配器 = new 前台运行适配器();
        适配器.设置回调(this::打开应用);
        列表.setAdapter(适配器);

        载入(适配器);
    }

    /** 读记录 → 按包名归并 → 次数多的排前面。 */
    private void 载入(前台运行适配器 适配器) {
        List<权限事件> 记录 = 事件数据器.查询最新(取记录条数);
        Map<String, 前台运行适配器.应用行> 表 = new HashMap<>();
        int 次数总计 = 0;
        long 最近 = 0;
        for (权限事件 事件 : 记录) {
            if (!事件.前后台已判定 || !事件.前台 || 事件.包名.equals(getPackageName())) {
                continue;
            }
            前台运行适配器.应用行 行 = 表.get(事件.包名);
            if (行 == null) {
                行 = new 前台运行适配器.应用行();
                行.包名 = 事件.包名;
                行.名称 = 应用名(事件.包名);
                行.最近 = 事件.时间;
                行.权限 = 事件.权限中文.isEmpty() ? "权限" : 事件.权限中文;
                表.put(事件.包名, 行);
            }
            行.次数++;
            if (事件.时间 >= 行.最近) {
                行.最近 = 事件.时间;
                行.权限 = 事件.权限中文.isEmpty() ? "权限" : 事件.权限中文;
            }
            次数总计++;
            if (事件.时间 > 最近) {
                最近 = 事件.时间;
            }
        }

        List<前台运行适配器.应用行> 排序 = new ArrayList<>(表.values());
        Collections.sort(排序, (甲, 乙) -> {
            if (甲.次数 != 乙.次数) {
                return 乙.次数 - 甲.次数;
            }
            return Long.compare(乙.最近, 甲.最近);
        });

        适配器.应用数 = 排序.size();
        适配器.调用次数 = 次数总计;
        适配器.提交(排序.size(), 次数总计, 最近, 排序);
    }

    private String 应用名(String 包名) {
        try {
            PackageManager 管理器 = getPackageManager();
            return 管理器.getApplicationLabel(
                    管理器.getApplicationInfo(包名, 0)).toString();
        } catch (Throwable 忽略) {
            return 包名;
        }
    }

    private void 打开应用(String 包名, String 名称) {
        Intent 意图 = new Intent(this, 应用详情页.class);
        意图.putExtra("包名", 包名);
        意图.putExtra("名称", 名称);
        startActivity(意图);
    }
}

