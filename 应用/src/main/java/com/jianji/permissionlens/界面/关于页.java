package com.jianji.permissionlens.界面;

import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.jianji.permissionlens.R;
import com.jianji.permissionlens.工具.界面工具;

/**
 * 关于页：使用说明与版本历史用一张本地 HTML 排版。
 *
 * 这样做的原因很直接：说明文字很长，用原生控件排版要堆很多层布局，
 * 每次打开设置页都要测量一遍；换成 HTML 之后，说明是独立页面，
 * 样式也更接近现在手机系统的那套设计语言。页面在本地 assets 里，不联网。
 */
public class 关于页 extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle 状态) {
        super.onCreate(状态);
        界面工具.开启沉浸式(this);
        setContentView(R.layout.activity_about);

        Toolbar 工具栏 = findViewById(R.id.about_toolbar);
        工具栏.setNavigationOnClickListener(视图 -> finish());
        界面工具.留出系统栏(工具栏, true, false, 界面工具.转像素(this, 4));

        WebView 网页 = findViewById(R.id.about_web);
        网页.setBackgroundColor(Color.parseColor("#F4F5F7"));
        WebSettings 设置 = 网页.getSettings();
        设置.setJavaScriptEnabled(false);
        设置.setAllowFileAccess(true);
        设置.setDomStorageEnabled(false);
        设置.setTextZoom(100);
        网页.setOverScrollMode(View.OVER_SCROLL_NEVER);
        网页.setWebViewClient(new WebViewClient());
        网页.loadUrl("file:///android_asset/about.html");

        View 底部 = findViewById(R.id.about_root);
        界面工具.留出系统栏(底部, false, true, 界面工具.转像素(this, 12));
    }

    @Override
    protected void onDestroy() {
        WebView 网页 = findViewById(R.id.about_web);
        if (网页 != null) {
            网页.destroy();
        }
        super.onDestroy();
    }
}
