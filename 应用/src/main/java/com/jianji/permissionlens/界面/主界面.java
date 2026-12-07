package com.jianji.permissionlens.界面;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;

import com.jianji.permissionlens.R;
import com.jianji.permissionlens.工具.偏好;
import com.jianji.permissionlens.工具.界面工具;
import com.jianji.permissionlens.服务.监控服务;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 主界面：四个页签的容器。
 *
 * 底栏是自绘的：图标下面紧挨着文字，选中时只给图标垫一层浅绿胶囊。
 * 没有用 BottomNavigationView，是因为它自带的指示器会把图标和文字顶得很开。
 */
public class 主界面 extends AppCompatActivity {

    private static final int 页_应用 = 1;
    private static final int 页_实时 = 2;
    private static final int 页_权限 = 3;
    private static final int 页_设置 = 4;

    private final Map<Integer, Fragment> 页面缓存 = new LinkedHashMap<>();
    private Fragment 当前页面;
    private 滑动底栏 底栏;
    private View 页面容器;
    private int 当前编号;

    private final int[] 页签编号 = {页_应用, 页_实时, 页_权限, 页_设置};
    private final int[] 页签容器 = {R.id.tab_apps, R.id.tab_live, R.id.tab_perms, R.id.tab_settings};
    private final int[] 页签图标框 = {R.id.tab_apps_box, R.id.tab_live_box,
            R.id.tab_perms_box, R.id.tab_settings_box};
    private final int[] 页签图标 = {R.id.tab_apps_icon, R.id.tab_live_icon,
            R.id.tab_perms_icon, R.id.tab_settings_icon};
    private final int[] 页签文字 = {R.id.tab_apps_text, R.id.tab_live_text,
            R.id.tab_perms_text, R.id.tab_settings_text};
    private int 选中色值;
    private int 普通色值;
    private int 选中序号 = -1;

    /** 页面可实现该接口，在被切换显示出来时收到一次回调。 */
    public interface 可回到顶部 {
        void 回到顶部();
    }

    /** 页面可实现该接口，在重新显示时刷新一次（自行做节流）。 */
    public interface 可刷新 {
        void 页面显示();
    }

    @Override
    protected void onCreate(Bundle 状态) {
        super.onCreate(状态);
        // 不跟随系统取色：这一版的绿色是设计的一部分，不能被壁纸颜色改掉
        界面工具.开启沉浸式(this);
        setContentView(R.layout.activity_main);

        底栏 = findViewById(R.id.bottom_nav);
        底栏.设置项数(页签编号.length);
        底栏.设置回调(下标 -> {
            int 编号 = 页签编号[Math.max(0, Math.min(下标, 页签编号.length - 1))];
            if (编号 != 当前编号) {
                选中(编号);
                显示页面(编号);
            } else {
                // 点的是当前页：回到顶部（1.3.2 起这层语义交给底栏，子 View 不再吃手势）
                回到顶部(编号);
            }
        });
        选中色值 = getColor(R.color.品牌色);
        普通色值 = getColor(R.color.导航未选中);

        // 导航栏浮在内容上：内容区只让出状态栏，再补一段底部留白，别让最后一行被导航压住。
        // 底栏是固定尺寸（56dp 项 + 上下各 7dp + 34dp 呼吸位），首帧前就能算出来，
        // 留白并进 insets 回调一起设，不再在 post 里二次改 padding（那是冷启动第一下抖动的来源）
        页面容器 = findViewById(R.id.page_container);
        int 底 = 界面工具.转像素(this, 56 + 14 + 12 + 34);
        界面工具.留出系统栏(页面容器, true, false, 底);
        // 底栏不能用 padding 让手势条：padding 会把 wrap_content 的高度吃掉（实测只剩 43dp，
        // 文字被裁掉一截）。这里改成加在 margin 上，底栏该多高就多高，只是整体往上抬。
        View 导航层 = findViewById(R.id.nav_layer);
        final int 底距 = 界面工具.转像素(this, 12);
        ViewCompat.setOnApplyWindowInsetsListener(导航层, (视图, 内建) -> {
            ViewGroup.MarginLayoutParams 参数 =
                    (ViewGroup.MarginLayoutParams) 视图.getLayoutParams();
            int 手势条 = 内建.getInsets(WindowInsetsCompat.Type.systemBars()).bottom;
            if (参数.bottomMargin != 底距 + 手势条) {
                参数.bottomMargin = 底距 + 手势条;
                视图.setLayoutParams(参数);
            }
            return 内建;
        });
        ViewCompat.requestApplyInsets(导航层);

        // 系统重建界面时会自动把上次的页面加回来，先接管它们，避免再建一份导致两页重叠
        接管已恢复页面();
        初始化页签();

        // 命令行/外部指定优先于“上次停在哪儿”，否则冷启动恢复的页面会把指定吞掉
        int 初始页面 = 当前编号 != 0 ? 当前编号 : 页_应用;
        Intent 意图 = getIntent();
        if (意图 != null) {
            String 指定 = 意图.getStringExtra("页面");
            if ("实时".equals(指定)) {
                初始页面 = 页_实时;
            } else if ("权限".equals(指定)) {
                初始页面 = 页_权限;
            } else if ("设置".equals(指定)) {
                初始页面 = 页_设置;
            } else if ("应用".equals(指定)) {
                初始页面 = 页_应用;
            }
            // 中文经 adb shell 传递容易被转码弄坏，再留一个纯数字入口（1 应用 / 2 实时 / 3 权限 / 4 设置）
            int 序号 = 意图.getIntExtra("页序号", -1);
            if (序号 < 页_应用 || 序号 > 页_设置) {
                // 键名本身也可能被转坏（实测 Android 17 上中文键就丢了），所以再认一个纯 ASCII 键
                序号 = 意图.getIntExtra("page", -1);
            }
            if (序号 >= 页_应用 && 序号 <= 页_设置) {
                初始页面 = 序号;
            }
        }
        选中(初始页面);
        if (当前页面 == null || 当前编号 != 初始页面) {
            显示页面(初始页面);
        } else {
            统一可见性(当前页面);
        }
        申请通知权限();
        恢复监控();
        预热其余页面();
        启动自动检查更新(意图);
        打开直达详情(意图);
    }

    /**
     * 首屏画完、列表落地之后再建另外三页，建好就藏起来。
     *
     * 以前每次切页都要 inflate 一个几百行的布局：那一帧 UI 线程被占住，
     * 手感就是“点了半天才动”。预热放到 700ms 之后，用户第一次切页时只剩 show/hide。
     */
    private void 预热其余页面() {
        View 根 = findViewById(R.id.main_root);
        if (根 == null) {
            return;
        }
        预热一个(根, 700);
    }

    /**
     * 一次只建一页，建完隔 400ms 再建下一页。
     * 三页塞进同一个事务（上一版就是这么干的）会在某一帧里连 inflate 三个页面，
     * 用户正好在这半秒里点页签，就会撞上那一帧，看起来像「点了没动」。
     */
    private void 预热一个(View 根, long 延迟) {
        根.postDelayed(() -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            int 待建 = -1;
            for (int 编号 = 页_应用; 编号 <= 页_设置; 编号++) {
                if (!页面缓存.containsKey(编号)) {
                    待建 = 编号;
                    break;
                }
            }
            if (待建 < 0) {
                return;
            }
            Fragment 页 = 创建页面(待建);
            页面缓存.put(待建, 页);
            FragmentTransaction 事务 = getSupportFragmentManager().beginTransaction();
            事务.setReorderingAllowed(true);
            事务.add(R.id.page_container, 页, String.valueOf(待建));
            事务.commitNowAllowingStateLoss();
            if (页 != 当前页面) {
                View 视图 = 页.getView();
                if (视图 != null) {
                    // 同一帧内就挡住，避免预热出来的页面闪一下
                    视图.setVisibility(View.INVISIBLE);
                }
            }
            预热一个(根, 400);
        }, 延迟);
    }

    @Override
    protected void onDestroy() {
        // 下载可以继续在后台跑，但进度框必须跟着这个界面一起收掉
        更新提示.收起进度框();
        super.onDestroy();
    }

    /**
     * 启动时自己去看一眼有没有新版（12 小时最多一次，失败不打扰）。
     * 排障入口：--es update 1 立刻检查一次；--es updateBase <地址> 换成别的接口地址。
     */
    private void 启动自动检查更新(Intent 意图) {
        boolean 强制 = false;
        if (意图 != null) {
            String 覆盖 = 意图.getStringExtra("updateBase");
            if (覆盖 != null && !覆盖.isEmpty()) {
                更新提示.设地址覆盖(覆盖);
            }
            String 马上 = 意图.getStringExtra("update");
            强制 = "1".equals(马上) || "true".equalsIgnoreCase(马上);
        }
        long 上次 = 偏好.上次查更新();
        final boolean 强制检查 = 强制;
        if (!强制 && 上次 > 0 && System.currentTimeMillis() - 上次 < 12L * 3600L * 1000L) {
            return;
        }
        View 根 = findViewById(R.id.main_root);
        if (根 == null) {
            return;
        }
        // 等首屏和列表都落下来再联网，冷启动不该被一次请求拖慢
        根.postDelayed(() -> {
            if (!isFinishing() && !isDestroyed()) {
                更新提示.检查(this, !强制检查, null);
            }
        }, 2500);
    }

    /**
     * 排障与自动化验收用：--es open 包名 直接进某个应用的详情页。
     * 详情页本身是 exported=false，外部的 am start 起不来，只能由主界面转一手。
     */
    private void 打开直达详情(Intent 意图) {
        if (意图 == null) {
            return;
        }
        String 包名 = 意图.getStringExtra("open");
        if (包名 == null || 包名.isEmpty()) {
            return;
        }
        View 根 = findViewById(R.id.main_root);
        if (根 == null) {
            return;
        }
        根.postDelayed(() -> {
            Intent 目标 = new Intent(主界面.this, 应用详情页.class);
            目标.putExtra("包名", 包名);
            startActivity(目标);
        }, 900);
    }

    private void 初始化页签() {
        // 触摸走底栏统一处理；这里只留可点击语义给无障碍（TalkBack 触发的是 performClick）
        for (int 序号 = 0; 序号 < 页签编号.length; 序号++) {
            final int 编号 = 页签编号[序号];
            findViewById(页签容器[序号]).setOnClickListener(视图 -> {
                if (编号 == 当前编号) {
                    回到顶部(编号);
                    return;
                }
                选中(编号);
                显示页面(编号);
            });
        }
    }

    private void 回到顶部(int 编号) {
        Fragment 页面 = 页面缓存.get(编号);
        if (页面 instanceof 可回到顶部) {
            ((可回到顶部) 页面).回到顶部();
        }
    }

    /**
     * 只改底栏本身：选中项图标变绿、垫胶囊，其余恢复灰色。
     * 1.3.3 起不再切字重——setTypeface(BOLD) 会让文字重新测量、整行重排，
     * gfxinfo 里那 23% 的 janky 大多出在这句上；也只在旧/新两项上刷色。
     */
    private void 选中(int 编号) {
        int 目标 = -1;
        for (int 序号 = 0; 序号 < 页签编号.length; 序号++) {
            if (页签编号[序号] == 编号) {
                目标 = 序号;
                break;
            }
        }
        if (目标 < 0) {
            return;
        }
        int 旧 = 选中序号;
        if (旧 >= 0 && 旧 != 目标) {
            ((ImageView) findViewById(页签图标[旧])).setColorFilter(普通色值);
            ((TextView) findViewById(页签文字[旧])).setTextColor(普通色值);
        }
        if (旧 != 目标) {
            ((ImageView) findViewById(页签图标[目标])).setColorFilter(选中色值);
            ((TextView) findViewById(页签文字[目标])).setTextColor(选中色值);
        }
        if (底栏 != null) {
            // 胶囊只有这一处发起动画：底栏自己不再动手，否则两份 animator 会互相抢位置，
            // 看起来就是「拖动松手后又抖一下」
            底栏.设选中(目标, true);
        }
        选中序号 = 目标;
    }

    /** 上次开着监控/悬浮窗，更新或重启后自动把服务拉回来，别让开关显示开着却什么都不动。 */
    private void 恢复监控() {
        if (!偏好.监控中() && !偏好.悬浮窗开关()) {
            return;
        }
        // 等首屏画完再拉起，避免启动瞬间抢资源
        findViewById(R.id.main_root).postDelayed(() -> {
            if (!监控服务.是否运行中()) {
                监控服务.启动(主界面.this);
            }
        }, 800);
    }

    /** 把系统自动恢复回来的页面收进缓存，并直接作为当前页面。 */
    private void 接管已恢复页面() {
        for (Fragment 页面 : getSupportFragmentManager().getFragments()) {
            if (页面 == null || 页面.getTag() == null) {
                continue;
            }
            int 编号;
            try {
                编号 = Integer.parseInt(页面.getTag());
            } catch (NumberFormatException 忽略) {
                continue;
            }
            if (编号 < 页_应用 || 编号 > 页_设置) {
                continue;
            }
            页面缓存.put(编号, 页面);
            View 视图 = 页面.getView();
            if (当前编号 == 0 || (视图 != null && 视图.getVisibility() == View.VISIBLE)) {
                当前编号 = 编号;
            }
        }
    }

    private Fragment 创建页面(int 编号) {
        if (编号 == 页_实时) {
            return new 实时页();
        }
        if (编号 == 页_权限) {
            return new 权限页();
        }
        if (编号 == 页_设置) {
            return new 设置页();
        }
        return new 应用页();
    }

    /** 把一次切页排到下一帧：点击那一帧只留给胶囊起步，事务与测量放到下一帧做。 */
    private int 待显示编号 = -1;
    private boolean 已排队;
    /** 排查用开关：true 时切页不触发查库刷新，只为量出「切页本身」的成本。 */
    private static final boolean 临时关闭刷新 = false;

    private void 显示页面(int 编号) {
        if (当前页面 == null) {
            // 首屏没有「下一帧」可等，直接来
            执行显示(编号);
            return;
        }
        if (编号 == 当前编号 && 页面缓存.get(编号) == 当前页面) {
            return;
        }
        待显示编号 = 编号;
        if (已排队) {
            return;
        }
        已排队 = true;
        页面容器.post(() -> {
            已排队 = false;
            int 目标编号 = 待显示编号;
            待显示编号 = -1;
            if (目标编号 >= 0) {
                执行显示(目标编号);
            }
        });
    }

    private void 执行显示(int 编号) {
        Fragment 目标 = 页面缓存.get(编号);
        if (目标 == null) {
            目标 = 创建页面(编号);
            页面缓存.put(编号, 目标);
        }
        if (编号 == 当前编号 && 目标 == 当前页面) {
            return;
        }

        FragmentTransaction 事务 = getSupportFragmentManager().beginTransaction();
        事务.setReorderingAllowed(true);
        if (目标.getId() == View.NO_ID || 目标.getFragmentManager() == null) {
            事务.add(R.id.page_container, 目标, String.valueOf(编号));
        }
        // 不 hide：hide 把视图设成 GONE，子视图会从布局里摘掉，切回来时整页重新测量。
        // 四页都留在布局里，只用 INVISIBLE 挡住绘制——切页不从布局开始，只从绘制开始。
        for (Fragment 页面 : 页面缓存.values()) {
            if (页面 == 目标) {
                continue;
            }
            if (页面.isAdded() && 页面.isHidden()) {
                事务.show(页面);
            }
        }
        事务.show(目标);
        // 同步提交：不允许事务排队，杜绝“两个页面同时可见”的中间状态
        事务.commitNowAllowingStateLoss();

        boolean 首次显示 = 当前页面 != 目标;
        当前页面 = 目标;
        当前编号 = 编号;
        统一可见性(目标);

        if (首次显示 && 目标 instanceof 可刷新 && !临时关闭刷新) {
            // 先把画面摆出来，再查库：数据刷新放到两帧之后，别和切页抢同一帧
            final Fragment 新页 = 目标;
            Runnable 刷新 = () -> {
                if (新页.isAdded() && !新页.isHidden() && 新页 == 当前页面) {
                    ((可刷新) 新页).页面显示();
                }
            };
            页面容器.postDelayed(刷新, 250);
        }
    }

    /**
     * 只让目标页面绘制；其余用 INVISIBLE 挡住。
     * INVISIBLE 的页面仍占位、尺寸不变，父容器切页时不必重新测量整棵树；
     * 各页判断「在不在前台」都改成看视图的 VISIBLE，不再看 Fragment 的 isVisible。
     */
    private void 统一可见性(Fragment 目标) {
        for (Fragment 页面 : 页面缓存.values()) {
            View 视图 = 页面.getView();
            if (视图 == null) {
                continue;
            }
            int 要的 = 页面 == 目标 ? View.VISIBLE : View.INVISIBLE;
            if (视图.getVisibility() != 要的) {
                视图.setVisibility(要的);
            }
        }
    }

    @Override
    public void onBackPressed() {
        // 非首页时，返回键回首页，而不是直接退出
        if (当前编号 != 页_应用 && 当前编号 != 0) {
            选中(页_应用);
            显示页面(页_应用);
            return;
        }
        super.onBackPressed();
    }

    @Override
    protected void onNewIntent(Intent 意图) {
        super.onNewIntent(意图);
        if (意图 == null) {
            return;
        }
        String 指定 = 意图.getStringExtra("页面");
        int 编号 = 0;
        if ("实时".equals(指定)) {
            编号 = 页_实时;
        } else if ("权限".equals(指定)) {
            编号 = 页_权限;
        } else if ("设置".equals(指定)) {
            编号 = 页_设置;
        } else if ("应用".equals(指定)) {
            编号 = 页_应用;
        }
        int 序号 = 意图.getIntExtra("页序号", -1);
        if (序号 < 页_应用 || 序号 > 页_设置) {
            序号 = 意图.getIntExtra("page", -1);
        }
        if (序号 >= 页_应用 && 序号 <= 页_设置) {
            编号 = 序号;
        }
        if (编号 != 0) {
            选中(编号);
            显示页面(编号);
        }
    }

    private void 申请通知权限() {
        if (Build.VERSION.SDK_INT < 33) {
            return;
        }
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 2001);
        }
    }

    @Override
    public void onRequestPermissionsResult(int 请求码, @NonNull String[] 权限, @NonNull int[] 结果) {
        super.onRequestPermissionsResult(请求码, 权限, 结果);
        // 拒绝通知权限不影响使用，仅少了常驻摘要
    }


}



