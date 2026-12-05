package com.jianji.permissionlens.工具;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.util.LruCache;
import android.widget.ImageView;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** 应用图标的内存缓存，避免列表滚动时反复解码、也避免在主线程解码。 */
public class 图标缓存 {

    private static final LruCache<String, Drawable> 缓存 = new LruCache<>(200);
    private static final ExecutorService 加载线程 = Executors.newFixedThreadPool(2);

    private 图标缓存() {
    }

    public static Drawable 取(Context 上下文, String 包名) {
        if (包名 == null || 包名.isEmpty()) {
            return null;
        }
        Drawable 已有 = 缓存.get(包名);
        if (已有 != null) {
            return 已有;
        }
        try {
            Drawable 图标 = 上下文.getPackageManager().getApplicationIcon(包名);
            if (图标 != null) {
                缓存.put(包名, 图标);
            }
            return 图标;
        } catch (Throwable 异常) {
            return null;
        }
    }

    /** 只查缓存，不在主线程解码。 */
    public static Drawable 取缓存(String 包名) {
        return 包名 == null ? null : 缓存.get(包名);
    }

    /** 后台解码图标，回来后只在仍是同一个包名时才设置，避免列表复用错位。 */
    public static void 异步取(final Context 上下文, final String 包名, final ImageView 视图) {
        if (上下文 == null || 包名 == null || 视图 == null) {
            return;
        }
        Drawable 已有 = 缓存.get(包名);
        if (已有 != null) {
            视图.setImageDrawable(已有);
            return;
        }
        视图.setTag(包名);
        视图.setImageResource(android.R.drawable.sym_def_app_icon);
        final Context 应用上下文 = 上下文.getApplicationContext();
        加载线程.execute(() -> {
            Drawable 图标 = 取(应用上下文, 包名);
            if (图标 == null) {
                return;
            }
            视图.post(() -> {
                if (包名.equals(视图.getTag())) {
                    视图.setImageDrawable(图标);
                }
            });
        });
    }
}
