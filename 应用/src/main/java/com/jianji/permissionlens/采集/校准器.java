package com.jianji.permissionlens.采集;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;

import com.jianji.permissionlens.工具.偏好;
import com.jianji.permissionlens.壳层.通道网关;
import com.jianji.permissionlens.壳层.执行结果;
import com.jianji.permissionlens.模型.应用信息;
import com.jianji.permissionlens.存储.应用数据器;
import com.jianji.permissionlens.存储.数据库助手;
import com.jianji.permissionlens.存储.事件数据器;
import com.jianji.permissionlens.存储.管控日志数据器;
import com.jianji.permissionlens.存储.权限数据器;

import java.util.List;
import java.util.Map;

/**
 * 一键校准：把“手上已有的数据”全部丢掉，重新从系统要一遍。
 *
 * 顺序是固定的：先重新确认通道、重新扫应用、重新读全部权限使用记录，
 * 再修掉旧记录里不成立的条目和中英文对不上的地方，最后重建统计与数据库索引。
 * 校准结束后界面会给出“原来多少条、现在多少条”的对比，用户能直接看到数据是不是对上了。
 */
public class 校准器 {

    public static class 结果 {
        public int 应用数;
        public int 读到记录;
        public int 新增记录;
        public int 修正中文;
        public int 修正前后台;
        public int 删除异常;
        public int 校准前记录数;
        public int 校准后记录数;
        public String 通道名 = "";
        public boolean 读到系统数据;
        public boolean 有错误;
        public String 错误 = "";
        public long 耗时毫秒;
        /** 双重监控的第二路：前台时间线 */
        public int 前台窗口数;
        public int 核对覆盖;
        public int 核对一致;
        public int 核对补正;
        public int 核对存疑;

        /** 双路核对的一句话，没有对照时返回空串。 */
        public String 双路简报() {
            if (核对覆盖 <= 0) {
                return "";
            }
            StringBuilder 文本 = new StringBuilder();
            文本.append("第二路（前台时间线 ").append(前台窗口数).append(" 段）对了 ")
                    .append(核对覆盖).append(" 条：一致 ").append(核对一致);
            if (核对补正 > 0) {
                文本.append("，补正前台 ").append(核对补正);
            }
            if (核对存疑 > 0) {
                文本.append("，存疑 ").append(核对存疑);
            }
            文本.append("。");
            return 文本.toString();
        }

        /** 给用户看的一句话，不出现技术词。 */
        public String 说明() {
            if (有错误) {
                return 校准失败说明();
            }
            StringBuilder 文本 = new StringBuilder();
            if (!读到系统数据) {
                文本.append("没读到系统记录（").append(通道名.isEmpty() ? "没有授权" : 通道名)
                        .append("），已按本机已有的数据重新整理。\n\n");
            }
            文本.append("应用 ").append(应用数).append(" 个，系统里读到 ").append(读到记录).append(" 条记录。\n");
            文本.append("整理前 ").append(校准前记录数).append(" 条，整理后 ").append(校准后记录数).append(" 条");
            if (新增记录 > 0) {
                文本.append("（补回 ").append(新增记录).append(" 条）");
            }
            文本.append("。\n");
            文本.append(双路简报().isEmpty() ? "" : 双路简报() + "\n");
            if (校准后记录数 - 校准前记录数 != 新增记录 && !有错误) {
                文本.append("校准这会儿监控还在正常记录，所以条数会有几条浮动，属于正常。\n");
            }
            if (修正中文 > 0 || 修正前后台 > 0 || 删除异常 > 0) {
                文本.append("\n顺手修好了：");
                StringBuilder 修好 = new StringBuilder();
                if (修正中文 > 0) {
                    修好.append("中文说明 ").append(修正中文).append(" 处");
                }
                if (修正前后台 > 0) {
                    if (修好.length() > 0) {
                        修好.append("、");
                    }
                    修好.append("前台/后台判断 ").append(修正前后台).append(" 处");
                }
                if (删除异常 > 0) {
                    if (修好.length() > 0) {
                        修好.append("、");
                    }
                    修好.append("不成立的旧记录 ").append(删除异常).append(" 条");
                }
                文本.append(修好).append("。");
            }
            文本.append("\n用时 ").append(Math.max(1, 耗时毫秒 / 1000)).append(" 秒。");
            return 文本.toString();
        }

        private String 校准失败说明() {
            return "这次校准没完成：" + (错误 == null || 错误.isEmpty() ? "系统没有返回数据" : 错误)
                    + "\n请先确认 Root 或 Shizuku 已授权，再点一次。";
        }
    }

    private 校准器() {
    }

    public static 结果 执行(Context 上下文) {
        long 开始 = System.currentTimeMillis();
        结果 结果 = new 结果();
        try {
            // 1. 通道重新确认：清掉 Root / 权限读取的旧缓存
            通道网关.根通道().清除缓存();
            权限状态读取器.清除缓存();
            权限操作读取器.清除缓存();
            通道网关.刷新();
            结果.通道名 = 通道网关.状态文本();

            // 2. 应用重新扫描（只保留系统真实存在的应用）
            List<应用信息> 应用列表 = 应用扫描器.扫描(上下文);
            if (!应用列表.isEmpty()) {
                应用数据器.批量保存(应用列表);
            }
            结果.应用数 = 应用列表.size();

            // 3. 系统记录全量重读：从“记录保留天数”的起点开始
            int 保留天数 = Math.max(1, 偏好.保留天数());
            long 起点 = System.currentTimeMillis() - (long) 保留天数 * 86_400_000L;
            结果.校准前记录数 = 事件数据器.计数();

            执行结果 输出 = 通道网关.执行("dumpsys appops", 60_000);
            结果.读到系统数据 = 输出.成功() && 输出.标准输出 != null
                    && !输出.标准输出.trim().isEmpty();
            if (结果.读到系统数据) {
                历史解析器.结果 解析 = 历史解析器.解析(输出.标准输出, 起点);
                结果.读到记录 = 解析.记录行数;

                // 第二路：前台时间线，先逐条核对再入库，补上的前台判断会一起写进库里
                try {
                    执行结果 任务输出 = 通道网关.执行("dumpsys activity recents", 20_000);
                    if (任务输出.成功() && 任务输出.标准输出 != null) {
                        List<前台时间线读取器.窗口> 时间线 =
                                前台时间线读取器.解析成窗口(任务输出.标准输出,
                                        System.currentTimeMillis());
                        结果.前台窗口数 = 时间线.size();
                        双重校准器.结果 核对 = 双重校准器.比对(解析.事件列表, 时间线);
                        结果.核对覆盖 = 核对.覆盖条数;
                        结果.核对一致 = 核对.一致条数;
                        结果.核对补正 = 核对.更正条数;
                        结果.核对存疑 = 核对.存疑条数;
                    }
                } catch (Throwable 忽略) {
                    // 第二路读不到就只按主通道校准
                }

                结果.新增记录 = 事件数据器.批量插入(解析.事件列表);
                Map<String, Map<String, String>> 操作表 = 解析.各应用操作模式;
                for (Map.Entry<String, Map<String, String>> 项 : 操作表.entrySet()) {
                    try {
                        权限数据器.刷新操作状态(项.getKey(), 项.getValue());
                    } catch (Throwable 忽略) {
                        // 单个应用写失败不影响整体校准
                    }
                }
            } else {
                结果.错误 = 输出.错误输出 != null && !输出.错误输出.trim().isEmpty()
                        ? 输出.错误输出.trim() : 输出.摘要();
            }

            // 4. 旧数据修正
            结果.删除异常 = 事件数据器.修正异常记录();
            结果.修正中文 = 事件数据器.修正权限中文();
            结果.修正前后台 = 事件数据器.修正前后台();

            // 5. 统计重建：让数据库重新整理索引与统计信息，之后查询更快
            try {
                SQLiteDatabase 库 = 数据库助手.取().getWritableDatabase();
                库.execSQL("ANALYZE");
            } catch (Throwable 忽略) {
                // 整理失败不影响数据本身
            }

            结果.校准后记录数 = 事件数据器.计数();
            趋向保留期清理(结果);
        } catch (Throwable 异常) {
            结果.有错误 = true;
            结果.错误 = 异常.getMessage() == null ? 异常.getClass().getSimpleName() : 异常.getMessage();
            结果.校准后记录数 = 事件数据器.计数();
        }
        结果.耗时毫秒 = System.currentTimeMillis() - 开始;
        return 结果;
    }

    private static void 趋向保留期清理(结果 结果) {
        try {
            int 保留天数 = Math.max(1, 偏好.保留天数());
            long 最早 = System.currentTimeMillis() - (long) 保留天数 * 86_400_000L;
            事件数据器.清理(最早);
            管控日志数据器.清理(最早);
            结果.校准后记录数 = 事件数据器.计数();
        } catch (Throwable 忽略) {
            // 清理失败不影响校准结果
        }
    }
}
