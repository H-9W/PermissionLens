package com.jianji.permissionlens.界面;

import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.jianji.permissionlens.R;
import com.jianji.permissionlens.工具.图标缓存;
import com.jianji.permissionlens.工具.权限词典;
import com.jianji.permissionlens.工具.时间格式;
import com.jianji.permissionlens.模型.权限事件;
import com.jianji.permissionlens.模型.权限条目;
import com.jianji.permissionlens.模型.应用信息;
import com.jianji.permissionlens.模型.风险画像;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 应用详情页适配器：整页只用一条 RecyclerView 承载，
 * 头部、分节、分组、权限行、记录行都是一种条目类型，滚动时只绑定屏幕内的行。
 */
public class 详情适配器 extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    public interface 权限点击 {
        void 点击(权限条目 条目);
    }

    public interface 记录点击 {
        void 点击(权限事件 事件);
    }

    private static final int 类型_头部 = 0;
    private static final int 类型_分节 = 1;
    private static final int 类型_分组 = 2;
    private static final int 类型_权限 = 3;
    private static final int 类型_展开 = 4;
    private static final int 类型_记录 = 5;
    private static final int 类型_空 = 6;

    private final List<项> 项列表 = new ArrayList<>();
    private final 权限点击 权限回调;
    private final 记录点击 记录回调;
    private Map<String, String> 名称表;

    public 详情适配器(权限点击 权限回调, 记录点击 记录回调) {
        this.权限回调 = 权限回调;
        this.记录回调 = 记录回调;
    }

    public void 设置名称表(Map<String, String> 表) {
        名称表 = 表;
    }

    public void 重建(应用信息 应用, String 包名, String 显示名, List<权限条目> 权限,
                     boolean 已展开, int 首屏上限, List<权限事件> 记录) {
        项列表.clear();
        项列表.add(项.头部(应用, 显示名));
        项列表.get(0).副文本 = 包名;

        int 总数 = 权限 == null ? 0 : 权限.size();
        int 已授予 = 0;
        if (权限 != null) {
            for (权限条目 条目 : 权限) {
                if (条目.已授予) {
                    已授予++;
                }
            }
        }
        项列表.get(0).数值 = 已授予;
        项列表.get(0).副数值 = 总数;

        项列表.add(项.分节("权限清单",
                "“仅前台”表示只有应用在前台时才允许使用该权限"));
        if (权限 == null || 权限.isEmpty()) {
            项列表.add(项.空("暂时没有读到这台机器的权限清单。如果一直为空，请到设置页确认 Root 或 Shizuku 已经授权。"));
        } else {
            boolean 需要折叠 = !已展开 && 总数 > 首屏上限;
            int 上限 = 需要折叠 ? 首屏上限 : 总数;
            String 当前分组 = "";
            for (int 序号 = 0; 序号 < 上限; 序号++) {
                权限条目 条目 = 权限.get(序号);
                String 分组 = 条目.分组 == null || 条目.分组.isEmpty() ? "其他" : 条目.分组;
                if (!分组.equals(当前分组)) {
                    当前分组 = 分组;
                    项列表.add(项.分组(分组));
                }
                项列表.add(项.权限(条目));
            }
            if (需要折叠) {
                项列表.add(项.展开("显示全部 " + 总数 + " 项权限", 总数));
            }
        }

        项列表.add(项.分节("最近使用记录", null));
        if (记录 == null || 记录.isEmpty()) {
            项列表.add(项.空("暂无使用记录。开启实时监控后，这里会显示前台/后台的每次权限调用。"));
        } else {
            for (权限事件 事件 : 记录) {
                项列表.add(项.记录(事件));
            }
        }
        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int 位置) {
        return 项列表.get(位置).类型;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup 父, int 类型) {
        LayoutInflater 布局器 = LayoutInflater.from(父.getContext());
        switch (类型) {
            case 类型_头部:
                return new 头部持有(布局器.inflate(R.layout.item_detail_header, 父, false));
            case 类型_分节:
                return new 分节持有(布局器.inflate(R.layout.item_detail_section, 父, false));
            case 类型_分组:
                return new 分组持有(布局器.inflate(R.layout.item_detail_group, 父, false));
            case 类型_展开:
                return new 展开持有(布局器.inflate(R.layout.item_detail_expand, 父, false));
            case 类型_记录:
                return new 记录持有(布局器.inflate(R.layout.item_event, 父, false));
            case 类型_空:
                return new 空持有(布局器.inflate(R.layout.item_detail_empty, 父, false));
            default:
                return new 权限持有(布局器.inflate(R.layout.item_detail_perm, 父, false));
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder 持有, int 位置) {
        项 条目 = 项列表.get(位置);
        if (持有 instanceof 头部持有) {
            绑定头部((头部持有) 持有, 条目);
        } else if (持有 instanceof 分节持有) {
            分节持有 行 = (分节持有) 持有;
            行.标题.setText(条目.文本);
            if (TextUtils.isEmpty(条目.副文本)) {
                行.说明.setVisibility(View.GONE);
            } else {
                行.说明.setVisibility(View.VISIBLE);
                行.说明.setText(条目.副文本);
            }
        } else if (持有 instanceof 分组持有) {
            ((分组持有) 持有).标题.setText(条目.文本);
        } else if (持有 instanceof 展开持有) {
            展开持有 行 = (展开持有) 持有;
            行.按钮.setText(条目.文本);
            行.按钮.setOnClickListener(视图 -> {
                if (展开回调 != null) {
                    展开回调.展开();
                }
            });
        } else if (持有 instanceof 记录持有) {
            权限事件 事件 = 条目.事件;
            事件适配器.绑定行(持有.itemView, 事件, 名称表);
            持有.itemView.setOnClickListener(视图 -> {
                if (记录回调 != null) {
                    记录回调.点击(事件);
                }
            });
        } else if (持有 instanceof 空持有) {
            ((空持有) 持有).文本.setText(条目.文本);
        } else {
            绑定权限((权限持有) 持有, 条目.权限);
        }
    }

    private void 绑定头部(头部持有 行, 项 条目) {
        应用信息 应用 = 条目.应用;
        String 显示名 = TextUtils.isEmpty(条目.文本) ? (应用 == null ? "" : 应用.名称) : 条目.文本;
        行.名称.setText(显示名);
        行.包名.setText(TextUtils.isEmpty(条目.副文本) ? "" : 条目.副文本);
        图标缓存.异步取(行.图标.getContext(), 应用 == null ? null : 应用.包名, 行.图标);

        boolean 系统应用 = 应用 != null && 应用.系统应用;
        行.类型徽标.setBackgroundResource(R.drawable.bg_pill);
        行.类型徽标.setTextColor(ContextCompat.getColor(行.类型徽标.getContext(), R.color.文本次级));
        行.类型徽标.setText(系统应用 ? "系统应用" : "第三方应用");
        if (条目.副数值 <= 0) {
            // 一条权限都没读到时别显示“已授予 0 / 0”，那会让人以为应用真的什么权限都没有
            行.权限徽标.setBackgroundResource(R.drawable.bg_pill);
            行.权限徽标.setTextColor(ContextCompat.getColor(行.权限徽标.getContext(), R.color.文本次级));
            行.权限徽标.setText("权限未读取");
        } else {
            行.权限徽标.setBackgroundResource(R.drawable.bg_count);
            行.权限徽标.setTextColor(ContextCompat.getColor(行.权限徽标.getContext(), R.color.品牌色深));
            行.权限徽标.setText("已授予 " + 条目.数值 + " / " + 条目.副数值);
        }

        StringBuilder 信息 = new StringBuilder();
        if (应用 != null && !TextUtils.isEmpty(应用.名称)) {
            信息.append("版本 ").append(应用.版本文案())
                    .append(" · 目标 SDK ").append(应用.目标版本).append('\n');
            信息.append("UID ").append(应用.用户编号)
                    .append(应用.已启用 ? " · 已启用" : " · 已停用");
            if (应用.最近使用时间 > 0) {
                信息.append('\n').append("最近使用 ").append(时间格式.显示(应用.最近使用时间))
                        .append("（").append(时间格式.相对(应用.最近使用时间)).append("）");
            }
        } else {
            信息.append("本地暂无扫描记录，权限清单来自系统实时读取");
        }
        行.元信息.setText(信息.toString());

        风险画像 风险 = 应用 == null ? null : 应用.风险;
        if (风险 != null && 风险.有数据() && 风险.需要关注()) {
            行.风险徽标.setVisibility(View.VISIBLE);
            行.风险徽标.setText("风险 " + 风险.分数 + " · " + 风险.档位名());
            行.风险徽标.setTextColor(应用适配器.档位颜色(行.风险徽标.getContext(), 风险.档位));
            StringBuilder 理由 = new StringBuilder("为什么是 " + 风险.分数 + " 分：");
            for (int 索引 = 0; 索引 < 风险.理由.size(); 索引++) {
                if (索引 > 0) {
                    理由.append("；");
                }
                理由.append(风险.理由.get(索引));
            }
            理由.append("\n这是排序用的尺子，不是“这个应用在偷数据”的结论。");
            行.风险理由.setVisibility(View.VISIBLE);
            行.风险理由.setText(理由.toString());
        } else {
            行.风险徽标.setVisibility(View.GONE);
            行.风险理由.setVisibility(View.GONE);
        }
    }

    private void 绑定权限(权限持有 行, 权限条目 条目) {
        String 中文 = TextUtils.isEmpty(条目.中文名) ? 权限词典.权限中文(条目.权限名) : 条目.中文名;
        行.名称.setText(中文);
        String 说明文案 = TextUtils.isEmpty(条目.说明)
                ? 权限词典.精简权限名(条目.权限名)
                : 权限词典.说明文案(条目.说明);
        // 系统自带权限的说明和下面的“系统授予权限”重复，干脆不占一行，行高更整齐
        if ("系统自带权限".equals(说明文案)) {
            行.说明.setVisibility(View.GONE);
        } else {
            行.说明.setVisibility(View.VISIBLE);
            行.说明.setText(说明文案);
        }

        StringBuilder 附注 = new StringBuilder(条目.来源 == null ? "" : 条目.来源);
        if (!TextUtils.isEmpty(条目.操作模式)) {
            if (附注.length() > 0) {
                附注.append(" · ");
            }
            附注.append("操作 ").append(操作模式文案(条目.操作模式));
        }
        if (条目.最近使用时间 > 0) {
            if (附注.length() > 0) {
                附注.append(" · ");
            }
            附注.append("最近 ").append(时间格式.相对(条目.最近使用时间));
        }
        行.元信息.setText(附注.toString());

        行.状态.setText(条目.状态文案());
        设置状态样式(行.状态, 条目.状态码());

        if (条目.可管控()) {
            行.管控.setVisibility(View.VISIBLE);
            行.管控.setOnClickListener(视图 -> {
                if (权限回调 != null) {
                    权限回调.点击(条目);
                }
            });
        } else {
            行.管控.setVisibility(View.GONE);
        }
    }

    private void 设置状态样式(TextView 徽标, int 状态码) {
        switch (状态码) {
            case 权限条目.状态_已授予:
                徽标.setBackgroundResource(R.drawable.bg_status_granted);
                徽标.setTextColor(ContextCompat.getColor(徽标.getContext(), R.color.状态_允许));
                break;
            case 权限条目.状态_仅前台:
                徽标.setBackgroundResource(R.drawable.bg_status_foreground);
                徽标.setTextColor(ContextCompat.getColor(徽标.getContext(), R.color.状态_仅前台));
                break;
            case 权限条目.状态_已拒绝:
                徽标.setBackgroundResource(R.drawable.bg_status_denied);
                徽标.setTextColor(ContextCompat.getColor(徽标.getContext(), R.color.状态_拒绝));
                break;
            case 权限条目.状态_系统固定:
                徽标.setBackgroundResource(R.drawable.bg_status_system);
                徽标.setTextColor(ContextCompat.getColor(徽标.getContext(), R.color.状态_系统固定));
                break;
            default:
                徽标.setBackgroundResource(R.drawable.bg_status_neutral);
                徽标.setTextColor(ContextCompat.getColor(徽标.getContext(), R.color.状态_未申请));
        }
    }

    private String 操作模式文案(String 模式) {
        switch (模式) {
            case "allow":
                return "允许";
            case "foreground":
                return "仅前台";
            case "ignore":
                return "拒绝";
            case "default":
                return "默认";
            default:
                return 模式;
        }
    }

    @Override
    public int getItemCount() {
        return 项列表.size();
    }

    /** 展开回调由页面注入，避免适配器再持有页面引用。 */
    public interface 展开监听 {
        void 展开();
    }

    private 展开监听 展开回调;

    public void 设置展开监听(展开监听 监听) {
        展开回调 = 监听;
    }

    private static class 项 {
        int 类型;
        应用信息 应用;
        String 文本;
        String 副文本;
        权限条目 权限;
        权限事件 事件;
        int 数值;
        int 副数值;

        static 项 头部(应用信息 应用, String 显示名) {
            项 项 = new 项();
            项.类型 = 类型_头部;
            项.应用 = 应用;
            项.文本 = 显示名;
            return 项;
        }

        static 项 分节(String 标题, String 说明) {
            项 项 = new 项();
            项.类型 = 类型_分节;
            项.文本 = 标题;
            项.副文本 = 说明;
            return 项;
        }

        static 项 分组(String 名称) {
            项 项 = new 项();
            项.类型 = 类型_分组;
            项.文本 = 名称;
            return 项;
        }

        static 项 权限(权限条目 条目) {
            项 项 = new 项();
            项.类型 = 类型_权限;
            项.权限 = 条目;
            return 项;
        }

        static 项 展开(String 文案, int 总数) {
            项 项 = new 项();
            项.类型 = 类型_展开;
            项.文本 = 文案;
            项.数值 = 总数;
            return 项;
        }

        static 项 记录(权限事件 事件) {
            项 项 = new 项();
            项.类型 = 类型_记录;
            项.事件 = 事件;
            return 项;
        }

        static 项 空(String 文案) {
            项 项 = new 项();
            项.类型 = 类型_空;
            项.文本 = 文案;
            return 项;
        }
    }

    private static class 头部持有 extends RecyclerView.ViewHolder {
        final ImageView 图标;
        final TextView 名称;
        final TextView 包名;
        final TextView 类型徽标;
        final TextView 权限徽标;
        final TextView 风险徽标;
        final TextView 风险理由;
        final TextView 元信息;

        头部持有(View 视图) {
            super(视图);
            图标 = 视图.findViewById(R.id.detail_icon);
            名称 = 视图.findViewById(R.id.detail_name);
            包名 = 视图.findViewById(R.id.detail_pkg);
            类型徽标 = 视图.findViewById(R.id.detail_badge_type);
            权限徽标 = 视图.findViewById(R.id.detail_badge_perm);
            风险徽标 = 视图.findViewById(R.id.detail_badge_risk);
            风险理由 = 视图.findViewById(R.id.detail_risk_reason);
            元信息 = 视图.findViewById(R.id.detail_meta);
        }
    }

    private static class 分节持有 extends RecyclerView.ViewHolder {
        final TextView 标题;
        final TextView 说明;

        分节持有(View 视图) {
            super(视图);
            标题 = 视图.findViewById(R.id.section_title);
            说明 = 视图.findViewById(R.id.section_hint);
        }
    }

    private static class 分组持有 extends RecyclerView.ViewHolder {
        final TextView 标题;

        分组持有(View 视图) {
            super(视图);
            标题 = 视图.findViewById(R.id.group_title);
        }
    }

    private static class 权限持有 extends RecyclerView.ViewHolder {
        final TextView 名称;
        final TextView 说明;
        final TextView 元信息;
        final TextView 状态;
        final TextView 管控;

        权限持有(View 视图) {
            super(视图);
            名称 = 视图.findViewById(R.id.perm_name);
            说明 = 视图.findViewById(R.id.perm_desc);
            元信息 = 视图.findViewById(R.id.perm_meta);
            状态 = 视图.findViewById(R.id.perm_status);
            管控 = 视图.findViewById(R.id.perm_control);
        }
    }

    private static class 展开持有 extends RecyclerView.ViewHolder {
        final TextView 按钮;

        展开持有(View 视图) {
            super(视图);
            按钮 = (TextView) 视图;
        }
    }

    private static class 记录持有 extends RecyclerView.ViewHolder {
        记录持有(View 视图) {
            super(视图);
        }
    }

    private static class 空持有 extends RecyclerView.ViewHolder {
        final TextView 文本;

        空持有(View 视图) {
            super(视图);
            文本 = (TextView) 视图;
        }
    }
}
