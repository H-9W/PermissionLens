package com.jianji.permissionlens.壳层;

import java.util.regex.Pattern;

/** 命令守卫：所有进入 shell 的参数先做格式校验，避免拼接注入。 */
public class 命令守卫 {

    private static final Pattern 包名格式 = Pattern.compile("^[A-Za-z0-9._]{1,200}$");
    private static final Pattern 操作格式 = Pattern.compile("^[A-Z][A-Z0-9_()]{0,64}$");
    private static final Pattern 权限格式 = Pattern.compile("^[A-Za-z0-9._]{1,150}$");

    private 命令守卫() {
    }

    public static boolean 合法包名(String 包名) {
        return 包名 != null && 包名格式.matcher(包名).matches();
    }

    public static boolean 合法操作(String 操作名) {
        return 操作名 != null && 操作格式.matcher(操作名).matches();
    }

    public static boolean 合法权限(String 权限名) {
        return 权限名 != null && 权限格式.matcher(权限名).matches();
    }

    /** 单引号包裹，内部单引号按 shell 规则转义。 */
    public static String 引用(String 文本) {
        if (文本 == null) {
            return "''";
        }
        return "'" + 文本.replace("'", "'\\''") + "'";
    }
}
