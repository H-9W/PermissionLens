package com.jianji.permissionlens.界面;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.jianji.permissionlens.R;
import com.jianji.permissionlens.采集.后台运行读取器;
import com.jianji.permissionlens.工具.界面工具;

/** 后台运行页：从实时页卡片点进来，看第三方和系统各有哪些应用还活着。 */
public class 后台运行页 extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle 状态) {
        super.onCreate(状态);
        界面工具.开启沉浸式(this);
        setContentView(R.layout.activity_background);

        Toolbar 工具栏 = findViewById(R.id.background_toolbar);
        工具栏.setNavigationOnClickListener(视图 -> finish());
        界面工具.留出系统栏(工具栏, true, false, 界面工具.转像素(this, 4));

        RecyclerView 列表 = findViewById(R.id.background_list);
        列表.setLayoutManager(new LinearLayoutManager(this));
        列表.setHasFixedSize(true);
        列表.setItemAnimator(null);
        界面工具.留出系统栏(列表, false, true, 界面工具.转像素(this, 12));

        后台运行适配器 适配器 = new 后台运行适配器();
        列表.setAdapter(适配器);
        适配器.提交(后台运行读取器.最近结果());
    }
}
