package com.jianji.permissionlens.模型;

import java.util.ArrayList;
import java.util.List;

/**
 * 一个应用的权限风险画像。
 *
 * 只说“这个应用拿到了多少高危权限、多久在后台动一次、被拦了还试不试”，
 * 不代表它在偷数据，也不要当成安全结论用。规则全部写在 {@link com.jianji.permissionlens.工具.风险评分器} 里。
 */
public class 风险画像 {

    public static final int 档_未评估 = 0;
    public static final int 档_低 = 1;
    public static final int 档_中 = 2;
    public static final int 档_高 = 3;
    public static final int 档_极高 = 4;

    /** 0–100，越大越值得看一眼。 */
    public int 分数;
    public int 档位 = 档_未评估;
    /** 每一条都是命中的具体规则，按权重从大到小排列。 */
    public final List<String> 理由 = new ArrayList<>();

    public String 档位名() {
        switch (档位) {
            case 档_极高:
                return "极高";
            case 档_高:
                return "高";
            case 档_中:
                return "中";
            case 档_低:
                return "低";
            default:
                return "未评估";
        }
    }

    /** 列表里只给“高”和“极高”开分数，中低风险不往屏幕上塞数字。 */
    public boolean 需要关注() {
        return 档位 >= 档_高;
    }

    public boolean 有数据() {
        return 档位 != 档_未评估;
    }

    public String 分数文案() {
        return 档位 == 档_未评估 ? "—" : 分数 + " 分";
    }
}
