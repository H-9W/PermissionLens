package com.jianji.permissionlens.界面;

import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.webkit.WebResourceRequest;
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
 * 页面在本地 assets 里，不联网；页面里只有 GitHub 一个外链，
 * 点它交给系统浏览器，页内不加载任何网络内容。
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
        网页.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView 视图, WebResourceRequest 请求) {
                return 交给浏览器(请求.getUrl());
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView 视图, String 地址) {
                return 交给浏览器(Uri.parse(地址));
            }
        });
        网页.loadUrl("file:///android_asset/about.html");

        View 底部 = findViewById(R.id.about_root);
        界面工具.留出系统栏(底部, false, true, 界面工具.转像素(this, 12));
    }

    /** 网页链接交给系统浏览器；页内的本地文件继续留在 WebView 里。 */
    private boolean 交给浏览器(Uri 地址) {
        if (地址 == null) {
            return false;
        }
        String 协议 = 地址.getScheme() == null ? "" : 地址.getScheme().toLowerCase();
        if (!协议.equals("http") && !协议.equals("https")) {
            return false;
        }
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, 地址));
        } catch (Throwable 异常) {
            界面工具.提示(this, "手机上没有能打开网页的应用");
        }
        return true;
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

