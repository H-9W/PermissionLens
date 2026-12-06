package com.jianji.permissionlens.界面;

import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.webkit.WebSettings;
import android.webkit.WebView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.jianji.permissionlens.R;
import com.jianji.permissionlens.工具.界面工具;
import com.jianji.permissionlens.工具.表格导出;

/**
 * 报告内容页（三级）：把上次那份报告原样显示出来。
 * 只读不写，导出动作仍在二级页。
 */
public class 报告内容页 extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle 状态) {
        super.onCreate(状态);
        界面工具.开启沉浸式(this);
        setContentView(R.layout.activity_report);

        MaterialToolbar 工具栏 = findViewById(R.id.report_toolbar);
        工具栏.setNavigationOnClickListener(视图 -> finish());
        界面工具.留出系统栏(工具栏, true, false, 界面工具.转像素(this, 4));
        界面工具.留出系统栏(findViewById(R.id.report_body), false, true, 0);

        WebView 网页 = findViewById(R.id.report_web);
        View 空提示 = findViewById(R.id.report_empty);

        String 内容;
        try {
            内容 = 表格导出.读取上次报告(this);
        } catch (Throwable 异常) {
            内容 = null;
        }

        if (内容 == null || 内容.trim().isEmpty()) {
            网页.setVisibility(View.GONE);
            空提示.setVisibility(View.VISIBLE);
            return;
        }

        空提示.setVisibility(View.GONE);
        网页.setVisibility(View.VISIBLE);
        网页.setBackgroundColor(Color.WHITE);
        网页.setOverScrollMode(View.OVER_SCROLL_NEVER);

        WebSettings 设置 = 网页.getSettings();
        设置.setJavaScriptEnabled(false);
        设置.setTextZoom(100);
        设置.setSupportZoom(true);
        设置.setBuiltInZoomControls(true);
        设置.setDisplayZoomControls(false);
        设置.setLoadWithOverviewMode(true);
        设置.setUseWideViewPort(true);
        设置.setDefaultTextEncodingName("utf-8");
        设置.setAllowFileAccess(false);
        设置.setBlockNetworkLoads(true);

        网页.loadDataWithBaseURL(null, 内容, "text/html", "utf-8", null);
    }
}
