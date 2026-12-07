package com.jianji.permissionlens.工具;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 权限与 AppOps 操作的中文词典。
 * 采用代码内置常量表：不依赖中文文件名的资源，任何 ROM 上都能稳定加载。
 */
public class 权限词典 {

    private static final Map<String, String> 权限中文表 = new HashMap<>();
    private static final Map<String, String> 权限说明表 = new HashMap<>();
    private static final Map<String, String> 权限分组表 = new HashMap<>();
    private static final Map<String, Integer> 权限敏感表 = new HashMap<>();
    private static final Map<String, String> 操作中文表 = new HashMap<>();
    private static final Map<String, String> 操作权限表 = new HashMap<>();
    private static final Map<String, Integer> 操作敏感表 = new HashMap<>();
    private static final Set<String> 噪音操作表 = new HashSet<>();
    /** 由「噪音操作」反推出来的权限名集合，用来判断某个权限本身是不是系统噪音。 */
    private static final Set<String> 噪音权限表 = new HashSet<>();
    private static final Map<String, String> 权限操作表 = new HashMap<>();
    private static final Map<String, String> 英文词表 = new HashMap<>();
    /** 只有这些真缩写保留全大写，其他词一律首字母大写，避免出现 “RUN ANY IN Background”。 */
    private static final Set<String> 常见缩写 = new HashSet<>();

    private 权限词典() {
    }

    private static void 权限(String 名, String 中文, String 分组, int 敏感, String 说明) {
        权限中文表.put(名, 中文);
        权限分组表.put(名, 分组);
        权限敏感表.put(名, 敏感);
        权限说明表.put(名, 说明);
    }

    private static void 操作(String 名, String 中文, String 权限名, int 敏感, boolean 噪音) {
        操作中文表.put(名, 中文);
        操作敏感表.put(名, 敏感);
        if (噪音) {
            噪音操作表.add(名);
        }
        if (权限名 != null && !权限名.isEmpty()) {
            操作权限表.put(名, 权限名);
            if (!权限操作表.containsKey(权限名)) {
                权限操作表.put(权限名, 名);
            }
            if (噪音) {
                噪音权限表.add(权限名);
            }
        }
    }

    static {
        权限("android.permission.CAMERA", "相机", "相机与麦克风", 3, "拍摄照片和录制视频");
        权限("android.permission.RECORD_AUDIO", "麦克风", "相机与麦克风", 3, "录制音频、通话录音");
        权限("android.permission.CAPTURE_AUDIO_OUTPUT", "录制系统音频", "相机与麦克风", 3, "录制系统内部播放的声音");
        权限("android.permission.MODIFY_AUDIO_SETTINGS", "修改音频设置", "相机与麦克风", 1, "调整音量、音频路由");
        权限("android.permission.ACCESS_FINE_LOCATION", "精确位置", "位置", 3, "获取 GPS 级别的精确位置");
        权限("android.permission.ACCESS_COARSE_LOCATION", "大致位置", "位置", 3, "获取基站或 Wi-Fi 级别的大致位置");
        权限("android.permission.ACCESS_BACKGROUND_LOCATION", "后台位置", "位置", 3, "应用退到后台后仍持续获取位置");
        权限("android.permission.ACCESS_MEDIA_LOCATION", "照片位置信息", "位置", 2, "读取照片中记录的拍摄位置");
        权限("android.permission.READ_CONTACTS", "读取通讯录", "通讯录与通话", 3, "读取联系人姓名、电话");
        权限("android.permission.WRITE_CONTACTS", "修改通讯录", "通讯录与通话", 3, "新增、修改、删除联系人");
        权限("android.permission.READ_CALL_LOG", "读取通话记录", "通讯录与通话", 3, "读取呼入呼出记录");
        权限("android.permission.WRITE_CALL_LOG", "修改通话记录", "通讯录与通话", 3, "写入或删除通话记录");
        权限("android.permission.CALL_PHONE", "拨打电话", "通讯录与通话", 3, "直接拨出电话，不经拨号界面确认");
        权限("android.permission.ANSWER_PHONE_CALLS", "接听电话", "通讯录与通话", 2, "自动接听来电");
        权限("android.permission.READ_PHONE_STATE", "读取电话状态", "通讯录与通话", 2, "读取运营商、网络类型、通话状态");
        权限("android.permission.READ_PHONE_NUMBERS", "读取本机号码", "通讯录与通话", 2, "读取本机手机号与 SIM 信息");
        权限("android.permission.PROCESS_OUTGOING_CALLS", "监听拨出电话", "通讯录与通话", 3, "拦截或改写拨出号码");
        权限("android.permission.ADD_VOICEMAIL", "添加语音信箱", "通讯录与通话", 1, "向系统语音信箱写入留言");
        权限("android.permission.USE_SIP", "使用网络通话", "通讯录与通话", 1, "通过 SIP 协议拨打网络电话");
        权限("android.permission.ACCEPT_HANDOVER", "接续通话", "通讯录与通话", 1, "把通话从其他设备接续过来");
        权限("android.permission.READ_SMS", "读取短信", "短信", 3, "读取已收发的短信内容");
        权限("android.permission.SEND_SMS", "发送短信", "短信", 3, "直接发送短信，可能产生费用");
        权限("android.permission.RECEIVE_SMS", "接收短信", "短信", 3, "监听新到的短信");
        权限("android.permission.RECEIVE_MMS", "接收彩信", "短信", 2, "监听新到的彩信");
        权限("android.permission.RECEIVE_WAP_PUSH", "接收 WAP 推送", "短信", 1, "接收运营商 WAP 推送消息");
        权限("android.permission.READ_CELL_BROADCASTS", "读取小区广播", "短信", 1, "读取运营商小区广播");
        权限("android.permission.READ_CALENDAR", "读取日历", "日历", 2, "读取日程安排");
        权限("android.permission.WRITE_CALENDAR", "修改日历", "日历", 2, "新增、修改、删除日程");
        权限("android.permission.READ_EXTERNAL_STORAGE", "读取外部存储", "存储与媒体", 2, "读取共享存储中的文件");
        权限("android.permission.WRITE_EXTERNAL_STORAGE", "写入外部存储", "存储与媒体", 2, "向共享存储写入或修改文件");
        权限("android.permission.MANAGE_EXTERNAL_STORAGE", "管理全部文件", "存储与媒体", 3, "访问所有文件，包括其他应用目录");
        权限("android.permission.READ_MEDIA_IMAGES", "读取图片", "存储与媒体", 3, "读取相册中的图片");
        权限("android.permission.READ_MEDIA_VIDEO", "读取视频", "存储与媒体", 2, "读取相册中的视频");
        权限("android.permission.READ_MEDIA_AUDIO", "读取音频", "存储与媒体", 2, "读取设备中的音乐与录音");
        权限("android.permission.READ_MEDIA_VISUAL_USER_SELECTED", "读取所选图片视频", "存储与媒体", 2, "仅读取用户主动选中的图片和视频");
        权限("android.permission.BODY_SENSORS", "身体传感器", "身体传感器与活动", 2, "读取心率等身体相关传感器");
        权限("android.permission.ACTIVITY_RECOGNITION", "识别身体活动", "身体传感器与活动", 2, "识别走路、跑步、骑行等状态");
        权限("android.permission.HIGH_SAMPLING_RATE_SENSORS", "高频传感器", "身体传感器与活动", 2, "以高采样率读取运动传感器");
        权限("android.permission.READ_HEART_RATE", "读取心率", "身体传感器与活动", 2, "读取心率数据");
        权限("android.permission.READ_OXYGEN_SATURATION", "读取血氧", "身体传感器与活动", 2, "读取血氧饱和度");
        权限("android.permission.READ_SKIN_TEMPERATURE", "读取皮肤温度", "身体传感器与活动", 2, "读取皮肤温度");
        权限("android.permission.READ_WRITE_HEALTH_DATA", "读写健康数据", "身体传感器与活动", 3, "读写健康记录");
        权限("android.permission.BLUETOOTH_SCAN", "扫描蓝牙设备", "附近设备与网络", 2, "扫描周边蓝牙设备，可用于推断位置");
        权限("android.permission.BLUETOOTH_CONNECT", "连接蓝牙设备", "附近设备与网络", 2, "连接已配对的蓝牙设备");
        权限("android.permission.BLUETOOTH_ADVERTISE", "广播蓝牙", "附近设备与网络", 1, "向外广播本机蓝牙身份");
        权限("android.permission.NEARBY_WIFI_DEVICES", "附近无线设备", "附近设备与网络", 2, "发现周边 Wi-Fi 设备");
        权限("android.permission.UWB_RANGING", "超宽带测距", "附近设备与网络", 2, "用超宽带测量设备间距离");
        权限("android.permission.ACCESS_WIFI_STATE", "查看无线网络", "附近设备与网络", 1, "读取 Wi-Fi 连接信息");
        权限("android.permission.CHANGE_WIFI_STATE", "更改无线网络", "附近设备与网络", 1, "开启、关闭或切换 Wi-Fi");
        权限("android.permission.ACCESS_NETWORK_STATE", "查看网络状态", "附近设备与网络", 1, "读取网络连接状态");
        权限("android.permission.INTERNET", "访问网络", "附近设备与网络", 1, "建立网络连接、上传下载数据");
        权限("android.permission.POST_NOTIFICATIONS", "发送通知", "通知与界面", 1, "向通知栏推送消息");
        权限("android.permission.SYSTEM_ALERT_WINDOW", "显示悬浮窗", "通知与界面", 2, "在其他应用之上叠加窗口");
        权限("android.permission.VIBRATE", "振动", "通知与界面", 1, "控制振动马达");
        权限("android.permission.WAKE_LOCK", "保持唤醒", "后台与系统", 1, "阻止设备进入休眠");
        权限("android.permission.RECEIVE_BOOT_COMPLETED", "开机自启", "后台与系统", 1, "开机后自动运行");
        权限("android.permission.FOREGROUND_SERVICE", "前台服务", "后台与系统", 1, "以常驻通知方式长期运行");
        权限("android.permission.FOREGROUND_SERVICE_CAMERA", "前台服务使用相机", "后台与系统", 2, "在后台以服务方式持续使用相机");
        权限("android.permission.FOREGROUND_SERVICE_MICROPHONE", "前台服务使用麦克风", "后台与系统", 2, "在后台以服务方式持续录音");
        权限("android.permission.FOREGROUND_SERVICE_LOCATION", "前台服务使用位置", "后台与系统", 2, "在后台以服务方式持续定位");
        权限("android.permission.FOREGROUND_SERVICE_DATA_SYNC", "前台服务同步数据", "后台与系统", 1, "在后台同步数据");
        权限("android.permission.FOREGROUND_SERVICE_SPECIAL_USE", "前台服务特殊用途", "后台与系统", 1, "声明特殊用途的前台服务");
        权限("android.permission.QUERY_ALL_PACKAGES", "查询全部应用", "后台与系统", 2, "读取本机安装的全部应用列表");
        权限("android.permission.PACKAGE_USAGE_STATS", "查看应用使用情况", "后台与系统", 2, "读取各应用的使用时长与启动情况");
        权限("android.permission.REQUEST_INSTALL_PACKAGES", "请求安装应用", "后台与系统", 2, "调起安装包安装流程");
        权限("android.permission.GET_ACCOUNTS", "读取账户", "后台与系统", 2, "读取设备上的账号列表");
        权限("android.permission.READ_LOGS", "读取系统日志", "后台与系统", 3, "读取系统与应用运行日志");
        权限("android.permission.DUMP", "转储系统信息", "后台与系统", 3, "导出系统服务内部状态");
        权限("android.permission.WRITE_SECURE_SETTINGS", "修改安全设置", "后台与系统", 3, "修改系统级安全配置");
        权限("android.permission.READ_FRAME_BUFFER", "读取屏幕画面", "后台与系统", 3, "截取屏幕内容");
        权限("android.permission.SCHEDULE_EXACT_ALARM", "设置精确闹钟", "后台与系统", 1, "在精确时刻唤醒应用");
        权限("android.permission.USE_EXACT_ALARM", "使用精确闹钟", "后台与系统", 1, "精确闹钟的默认授权");
        权限("android.permission.USE_FULL_SCREEN_INTENT", "全屏通知", "通知与界面", 1, "以来电样式全屏弹出通知");
        权限("android.permission.TURN_SCREEN_ON", "点亮屏幕", "通知与界面", 1, "在通知到达时点亮屏幕");
        权限("android.permission.DISABLE_KEYGUARD", "解除锁屏", "通知与界面", 2, "关闭或绕过锁屏");
        权限("android.permission.USE_BIOMETRIC", "生物识别", "通知与界面", 2, "调用指纹或人脸验证");
        权限("android.permission.USE_FINGERPRINT", "指纹识别", "通知与界面", 2, "调用指纹验证");
        权限("android.permission.HIDE_OVERLAY_WINDOWS", "隐藏悬浮窗", "通知与界面", 1, "阻止其他应用在本应用上叠加窗口");
        权限("android.permission.DETECT_SCREEN_CAPTURE", "检测截屏", "通知与界面", 1, "感知本应用画面被截取");
        权限("android.permission.DETECT_SCREEN_RECORDING", "检测录屏", "通知与界面", 1, "感知本应用画面被录制");
        权限("android.permission.EXPAND_STATUS_BAR", "展开状态栏", "通知与界面", 1, "展开或收起通知栏");
        权限("android.permission.SET_WALLPAPER", "设置壁纸", "通知与界面", 1, "更换桌面壁纸");
        权限("android.permission.ACCESS_DOWNLOAD_MANAGER", "下载管理", "后台与系统", 1, "通过系统下载管理器下载文件");
        权限("android.permission.ACCESS_COARSE_UPDATES", "更新大致位置", "位置", 2, "在后台持续刷新基站或 Wi-Fi 位置");
        权限("android.permission.ACCESS_GPS", "使用 GPS 定位", "位置", 3, "直接读取 GPS 定位结果");
        权限("android.permission.CHANGE_NETWORK_STATE", "更改网络状态", "附近设备与网络", 1, "开启、关闭或切换移动数据");
        权限("android.permission.WRITE_SETTINGS", "修改系统设置", "后台与系统", 2, "修改亮度、铃声等系统设置");
        权限("android.permission.MODIFY_PHONE_STATE", "修改电话状态", "通讯录与通话", 3, "切换通话状态、开关飞行模式");
        权限("android.permission.READ_PRIVILEGED_PHONE_STATE", "读取设备识别码", "通讯录与通话", 3, "读取 IMEI、序列号等设备标识");
        权限("android.permission.ACTIVITY_RECOGNITION", "识别活动状态", "身体与健康", 2, "判断走路、跑步、骑行等状态");
        权限("android.permission.BODY_SENSORS", "身体传感器", "身体与健康", 3, "读取心率等身体传感器数据");

        操作("CAMERA", "使用相机", "android.permission.CAMERA", 3, false);
        操作("RECORD_AUDIO", "使用麦克风", "android.permission.RECORD_AUDIO", 3, false);
        操作("FINE_LOCATION", "获取精确位置", "android.permission.ACCESS_FINE_LOCATION", 3, false);
        操作("COARSE_LOCATION", "获取大致位置", "android.permission.ACCESS_COARSE_LOCATION", 3, false);
        操作("MONITOR_LOCATION", "持续监听位置", "android.permission.ACCESS_FINE_LOCATION", 3, false);
        操作("MONITOR_HIGH_POWER_LOCATION", "高功耗定位", "android.permission.ACCESS_FINE_LOCATION", 3, false);
        操作("GPS", "使用 GPS", "android.permission.ACCESS_FINE_LOCATION", 3, false);
        操作("READ_CONTACTS", "读取通讯录", "android.permission.READ_CONTACTS", 3, false);
        操作("WRITE_CONTACTS", "修改通讯录", "android.permission.WRITE_CONTACTS", 3, false);
        操作("READ_CALL_LOG", "读取通话记录", "android.permission.READ_CALL_LOG", 3, false);
        操作("WRITE_CALL_LOG", "修改通话记录", "android.permission.WRITE_CALL_LOG", 3, false);
        操作("CALL_PHONE", "拨打电话", "android.permission.CALL_PHONE", 3, false);
        操作("READ_SMS", "读取短信", "android.permission.READ_SMS", 3, false);
        操作("SEND_SMS", "发送短信", "android.permission.SEND_SMS", 3, false);
        操作("RECEIVE_SMS", "接收短信", "android.permission.RECEIVE_SMS", 3, false);
        操作("RECEIVE_MMS", "接收彩信", "android.permission.RECEIVE_MMS", 2, false);
        操作("READ_CALENDAR", "读取日历", "android.permission.READ_CALENDAR", 2, false);
        操作("WRITE_CALENDAR", "修改日历", "android.permission.WRITE_CALENDAR", 2, false);
        操作("READ_EXTERNAL_STORAGE", "读取存储", "android.permission.READ_EXTERNAL_STORAGE", 2, false);
        操作("WRITE_EXTERNAL_STORAGE", "写入存储", "android.permission.WRITE_EXTERNAL_STORAGE", 2, false);
        操作("READ_MEDIA_IMAGES", "读取图片", "android.permission.READ_MEDIA_IMAGES", 3, false);
        操作("READ_MEDIA_VIDEO", "读取视频", "android.permission.READ_MEDIA_VIDEO", 2, false);
        操作("READ_MEDIA_AUDIO", "读取音频", "android.permission.READ_MEDIA_AUDIO", 2, false);
        操作("READ_MEDIA_VISUAL_USER_SELECTED", "读取所选图片视频",
                "android.permission.READ_MEDIA_VISUAL_USER_SELECTED", 2, false);
        操作("ACCESS_MEDIA_LOCATION", "读取照片位置", "android.permission.ACCESS_MEDIA_LOCATION", 2, false);
        操作("POST_NOTIFICATION", "发送通知", "android.permission.POST_NOTIFICATIONS", 1, true);
        操作("SYSTEM_ALERT_WINDOW", "显示悬浮窗", "android.permission.SYSTEM_ALERT_WINDOW", 2, false);
        操作("RUN_IN_BACKGROUND", "后台运行", null, 1, true);
        操作("RUN_ANY_IN_BACKGROUND", "任意后台运行", null, 1, true);
        操作("START_FOREGROUND_SERVICE", "启动前台服务", "android.permission.FOREGROUND_SERVICE", 1, true);
        // Android 12 起同一个操作换了这个名字，两台机器上都能见到，别名一起登记
        操作("START_FOREGROUND", "启动前台服务", "android.permission.FOREGROUND_SERVICE", 1, true);
        操作("WAKE_LOCK", "保持唤醒", "android.permission.WAKE_LOCK", 1, true);
        操作("VIBRATE", "使用振动", "android.permission.VIBRATE", 1, true);
        操作("READ_CLIPBOARD", "读取剪贴板", null, 3, false);
        操作("WRITE_CLIPBOARD", "写入剪贴板", null, 2, false);
        操作("GET_ACCOUNTS", "读取账户", "android.permission.GET_ACCOUNTS", 2, false);
        操作("GET_USAGE_STATS", "查看应用使用情况", "android.permission.PACKAGE_USAGE_STATS", 2, true);
        操作("USE_BIOMETRIC", "生物识别", "android.permission.USE_BIOMETRIC", 2, false);
        操作("USE_FINGERPRINT", "指纹识别", "android.permission.USE_FINGERPRINT", 2, false);
        操作("ACTIVITY_RECOGNITION", "识别身体活动", "android.permission.ACTIVITY_RECOGNITION", 2, false);
        操作("BODY_SENSORS", "身体传感器", "android.permission.BODY_SENSORS", 2, false);
        操作("READ_HEART_RATE", "读取心率", "android.permission.READ_HEART_RATE", 2, false);
        操作("READ_OXYGEN_SATURATION", "读取血氧", "android.permission.READ_OXYGEN_SATURATION", 2, false);
        操作("READ_SKIN_TEMPERATURE", "读取皮肤温度", "android.permission.READ_SKIN_TEMPERATURE", 2, false);
        操作("READ_WRITE_HEALTH_DATA", "读写健康数据", "android.permission.READ_WRITE_HEALTH_DATA", 3, false);
        操作("BLUETOOTH_SCAN", "扫描蓝牙", "android.permission.BLUETOOTH_SCAN", 2, false);
        操作("BLUETOOTH_CONNECT", "连接蓝牙", "android.permission.BLUETOOTH_CONNECT", 2, false);
        操作("NEARBY_WIFI_DEVICES", "附近无线设备", "android.permission.NEARBY_WIFI_DEVICES", 2, false);
        操作("UWB_RANGING", "超宽带测距", "android.permission.UWB_RANGING", 2, false);
        操作("READ_PHONE_STATE", "读取电话状态", "android.permission.READ_PHONE_STATE", 2, false);
        操作("READ_PHONE_NUMBERS", "读取本机号码", "android.permission.READ_PHONE_NUMBERS", 2, false);
        操作("ANSWER_PHONE_CALLS", "接听电话", "android.permission.ANSWER_PHONE_CALLS", 2, false);
        操作("ADD_VOICEMAIL", "添加语音信箱", "android.permission.ADD_VOICEMAIL", 1, false);
        操作("PROCESS_OUTGOING_CALLS", "监听拨出电话", "android.permission.PROCESS_OUTGOING_CALLS", 3, false);
        操作("USE_SIP", "使用网络通话", "android.permission.USE_SIP", 1, false);
        操作("ACCEPT_HANDOVER", "接续通话", "android.permission.ACCEPT_HANDOVER", 1, false);
        操作("TOAST_WINDOW", "弹出提示窗", null, 1, true);
        操作("PLAY_AUDIO", "播放音频", null, 1, true);
        操作("CONTROL_AUDIO", "控制音频", null, 1, true);
        操作("AUDIO_MEDIA_VOLUME", "调节媒体音量", null, 1, true);
        操作("USE_FULL_SCREEN_INTENT", "全屏通知", "android.permission.USE_FULL_SCREEN_INTENT", 1, true);
        操作("TURN_SCREEN_ON", "点亮屏幕", "android.permission.TURN_SCREEN_ON", 1, true);
        操作("INSTALL_PACKAGES", "安装应用", null, 2, false);
        操作("DELETE_PACKAGES", "卸载应用", null, 2, false);
        操作("REQUEST_INSTALL_PACKAGES", "请求安装应用", "android.permission.REQUEST_INSTALL_PACKAGES", 2, false);
        操作("SCHEDULE_EXACT_ALARM", "设置精确闹钟", "android.permission.SCHEDULE_EXACT_ALARM", 1, false);
        操作("PROJECT_MEDIA", "投屏", null, 2, false);
        操作("USE_ICC_AUTH_WITH_DEVICE_IDENTIFIER", "用 SIM 卡核验设备",
                "android.permission.READ_PHONE_STATE", 3, false);
        操作("READ_DEVICE_IDENTIFIERS", "读取设备识别码",
                "android.permission.READ_PHONE_STATE", 3, false);
        操作("MANAGE_ONGOING_CALLS", "管理通话状态", "android.permission.MANAGE_ONGOING_CALLS", 2, false);
        操作("GET_INSTALLED_APPS", "读取已安装应用列表", "android.permission.QUERY_ALL_PACKAGES", 2, false);
        操作("QUERY_ALL_PACKAGES", "读取已安装应用列表", "android.permission.QUERY_ALL_PACKAGES", 2, false);
        操作("BOOT_COMPLETED", "开机自动运行", "android.permission.RECEIVE_BOOT_COMPLETED", 1, true);
        操作("MONITOR_INPUT", "监听按键", null, 2, false);
        操作("READ_CELL_BROADCASTS", "读取小区广播", null, 1, true);

        英文词表.put("READ", "读取");
        英文词表.put("WRITE", "写入");
        英文词表.put("ACCESS", "访问");
        英文词表.put("FINE", "精确");
        英文词表.put("COARSE", "大致");
        英文词表.put("BACKGROUND", "后台");
        英文词表.put("LOCATION", "位置");
        英文词表.put("CAMERA", "相机");
        英文词表.put("RECORD", "录制");
        英文词表.put("AUDIO", "音频");
        英文词表.put("MICROPHONE", "麦克风");
        英文词表.put("CONTACTS", "通讯录");
        英文词表.put("CALENDAR", "日历");
        英文词表.put("CALL", "通话");
        英文词表.put("PHONE", "电话");
        英文词表.put("SMS", "短信");
        英文词表.put("MMS", "彩信");
        英文词表.put("STORAGE", "存储");
        英文词表.put("EXTERNAL", "外部");
        英文词表.put("MEDIA", "媒体");
        英文词表.put("IMAGES", "图片");
        英文词表.put("VIDEO", "视频");
        英文词表.put("NOTIFICATION", "通知");
        英文词表.put("POST", "发送");
        英文词表.put("BLUETOOTH", "蓝牙");
        英文词表.put("CONNECT", "连接");
        英文词表.put("SCAN", "扫描");
        英文词表.put("BODY", "身体");
        英文词表.put("SENSORS", "传感器");
        英文词表.put("ACTIVITY", "活动");
        英文词表.put("RECOGNITION", "识别");
        英文词表.put("SYSTEM", "系统");
        英文词表.put("ALERT", "警告");
        英文词表.put("WINDOW", "窗口");
        英文词表.put("OVERLAY", "悬浮窗");
        英文词表.put("RUN", "运行");
        英文词表.put("ANY", "任意");
        英文词表.put("FOREGROUND", "前台");
        英文词表.put("SERVICE", "服务");
        英文词表.put("WAKE", "唤醒");
        英文词表.put("LOCK", "锁定");
        英文词表.put("VIBRATE", "振动");
        英文词表.put("CLIPBOARD", "剪贴板");
        英文词表.put("INSTALL", "安装");
        英文词表.put("PACKAGES", "应用包");
        英文词表.put("QUERY", "查询");
        英文词表.put("ALL", "全部");
        英文词表.put("NEARBY", "附近");
        英文词表.put("AUTHENTICATE", "验证");
        英文词表.put("ACCOUNTS", "账户");
        英文词表.put("ACCOUNT", "账户");
        英文词表.put("BADGE", "角标");
        英文词表.put("ICON", "图标");
        英文词表.put("SERVICE", "服务");
        英文词表.put("DEVICES", "设备");
        英文词表.put("WIFI", "无线网络");
        英文词表.put("NETWORK", "网络");
        英文词表.put("CHANGE", "更改");
        英文词表.put("MODIFY", "修改");
        英文词表.put("SETTINGS", "设置");
        英文词表.put("ACCOUNTS", "账户");
        英文词表.put("ANSWER", "接听");
        英文词表.put("HANDOVER", "接续");
        英文词表.put("UWB", "超宽带");
        英文词表.put("RANGING", "测距");
        英文词表.put("HEALTH", "健康");
        英文词表.put("DATA", "数据");
        英文词表.put("HEART", "心脏");
        英文词表.put("RATE", "速率");
        英文词表.put("OXYGEN", "血氧");
        英文词表.put("SATURATION", "饱和度");
        英文词表.put("SKIN", "皮肤");
        英文词表.put("TEMPERATURE", "温度");
        英文词表.put("EXACT", "精确");
        英文词表.put("ALARM", "闹钟");
        英文词表.put("USAGE", "使用情况");
        英文词表.put("STATS", "统计");
        英文词表.put("PERMISSION", "权限");
        英文词表.put("MANAGE", "管理");
        英文词表.put("SECURE", "安全");
        英文词表.put("FRAME", "画面");
        英文词表.put("BUFFER", "缓冲");
        英文词表.put("CAPTURE", "捕获");
        英文词表.put("OUTPUT", "输出");
        英文词表.put("INPUT", "输入");

        常见缩写.add("GPS");
        常见缩写.add("SMS");
        常见缩写.add("MMS");
        常见缩写.add("NFC");
        常见缩写.add("USB");
        常见缩写.add("UID");
        常见缩写.add("SDK");
        常见缩写.add("SIM");
        常见缩写.add("IP");
        常见缩写.add("UI");
        常见缩写.add("APK");
        常见缩写.add("OS");
        常见缩写.add("AI");
        常见缩写.add("VPN");
        常见缩写.add("PIN");
        常见缩写.add("MAC");
        常见缩写.add("URL");
        常见缩写.add("URI");
        常见缩写.add("WIFI");
        常见缩写.add("LTE");
    }

    private static String 查英文词(String 段) {
        String 译 = 英文词表.get(段);
        if (译 != null) {
            return 译;
        }
        return 英文词表.get(段.toUpperCase(Locale.US));
    }

    /** 从权限名或操作名推测中文，保证界面不出现空白名称。 */
    public static String 猜测中文(String 原始) {
        if (原始 == null || 原始.isEmpty()) {
            return "未知权限";
        }
        if (原始.startsWith("MIUIOP(") || 原始.startsWith("MIUIOP （")) {
            return "小米私有权限项";
        }
        String 名 = 原始;
        int 点位置 = 名.lastIndexOf('.');
        if (点位置 >= 0) {
            名 = 名.substring(点位置 + 1);
        }
        名 = 名.replace('(', ' ').replace(')', ' ').trim();
        StringBuilder 结果 = new StringBuilder();
        boolean 全部认识 = true;
        for (String 段 : 名.split("_")) {
            if (段.isEmpty()) {
                continue;
            }
            String 译 = 查英文词(段);
            if (译 != null) {
                结果.append(译);
            } else {
                全部认识 = false;
                if (结果.length() > 0) {
                    结果.append(' ');
                }
                结果.append(段);
            }
        }
        String 文本 = 结果.toString().trim();
        if (!全部认识) {
            // 有单词不认识时不做半英半中的拼接，直接给可读的原名，避免“BADGE ICON”变成奇怪的混排
            return 可读英文(名);
        }
        return 文本.isEmpty() ? 原始 : 文本;
    }

    /**
     * 把 ACCESS_DOWNLOAD_MANAGER 这类全大写权限名改成 “Access Download Manager”，
     * 全大写在列表里像在吼人，也不好看。只有 GPS、SMS、NFC 这类真缩写保持原样。
     */
    private static String 可读英文(String 名) {
        StringBuilder 结果 = new StringBuilder();
        for (String 段 : 名.split("[_\\s]+")) {
            if (段.isEmpty()) {
                continue;
            }
            if (结果.length() > 0) {
                结果.append(' ');
            }
            if (常见缩写.contains(段)) {
                结果.append(段);
            } else {
                结果.append(段.substring(0, 1).toUpperCase(Locale.US))
                        .append(段.substring(1).toLowerCase(Locale.US));
            }
        }
        return 结果.length() == 0 ? 名 : 结果.toString();
    }

    public static String 权限中文(String 权限名) {
        String 中文 = 权限中文表.get(权限名);
        return 中文 != null ? 中文 : 猜测中文(权限名);
    }

    /**
     * 展示原始权限名时去掉 android.permission. 这种人人都一样的前缀，
     * 卡片里就能放下 PACKAGE_USAGE_STATS，而不是被截成 “android.permission.PACKA…” 。
     */
    public static String 精简权限名(String 权限名) {
        if (权限名 == null || 权限名.isEmpty()) {
            return "";
        }
        String 结果 = 权限名;
        if (结果.startsWith("android.permission.")) {
            结果 = 结果.substring("android.permission.".length());
        } else if (结果.startsWith("android.permission")) {
            结果 = 结果.substring("android.permission".length());
        }
        return 结果.startsWith(".") ? 结果.substring(1) : 结果;
    }

    public static String 权限说明(String 权限名) {
        String 说明 = 权限说明表.get(权限名);
        return 说明 != null ? 说明 : "";
    }

    /**
     * 统一说明的写法：早期版本把没有中文名的权限写成“系统权限，暂无中文说明”并存进了数据库，
     * 这里在展示时改回简短说法，老数据不用等重新扫描也不会满屏重复那句话。
     */
    public static String 说明文案(String 说明) {
        if (说明 == null || 说明.isEmpty()) {
            return "系统自带权限";
        }
        if ("系统权限，暂无中文说明".equals(说明) || "系统自定义权限，暂无中文说明".equals(说明)) {
            return "系统自带权限";
        }
        return 说明;
    }

    public static String 权限分组(String 权限名) {
        String 分组 = 权限分组表.get(权限名);
        return 分组 != null ? 分组 : "其他";
    }

    public static int 权限敏感(String 权限名) {
        Integer 敏感 = 权限敏感表.get(权限名);
        return 敏感 != null ? 敏感 : 1;
    }

    public static String 操作中文(String 操作名) {
        String 中文 = 操作中文表.get(操作名);
        return 中文 != null ? 中文 : 猜测中文(操作名);
    }

    public static int 操作敏感(String 操作名) {
        Integer 敏感 = 操作敏感表.get(操作名);
        return 敏感 != null ? 敏感 : 1;
    }

    public static String 操作对应权限(String 操作名) {
        String 权限名 = 操作权限表.get(操作名);
        return 权限名 != null ? 权限名 : "";
    }

    public static String 权限对应操作(String 权限名) {
        String 操作名 = 权限操作表.get(权限名);
        return 操作名 != null ? 操作名 : "";
    }

    public static boolean 是否噪音操作(String 操作名) {
        return 噪音操作表.contains(操作名);
    }

    /** 这个权限是不是「系统自己的运转噪音」——整项都由噪音操作构成时才返回 true。 */
    public static boolean 是否噪音权限(String 权限名) {
        if (权限名 == null || 权限名.isEmpty()) {
            return false;
        }
        if (噪音权限表.contains(权限名)) {
            return true;
        }
        // 没有对应系统权限的操作（TOAST_WINDOW、RUN_ANY_IN_BACKGROUND 之类），
        // 解析时直接把操作名当权限名用，这里也要按操作名认一次
        if (噪音操作表.contains(权限名)) {
            return true;
        }
        // 同一权限下可能注册了多个操作，只有当它们全部是噪音时才算噪音权限
        boolean 见过 = false;
        for (Map.Entry<String, String> 项 : 操作权限表.entrySet()) {
            if (!权限名.equals(项.getValue())) {
                continue;
            }
            见过 = true;
            if (!噪音操作表.contains(项.getKey())) {
                return false;
            }
        }
        return 见过;
    }
}
