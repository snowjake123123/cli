package com.huake.erp.qlprint;

/**
 * 久火云印（ql-print）接入协议的常量：请求头、服务间接口路径、单据数据上限。
 * 协议的权威说明在久火云印 server/auth/signature.js 和接入手册；接入方只从这里取，不各自再写一份。
 *
 * @author kian
 * @since 2026-11-06
 */
public final class QlPrintProtocol {

    /** 接入方编码 */
    public static final String H_APP = "X-QP-App";
    /** 毫秒时间戳 */
    public static final String H_TIMESTAMP = "X-QP-Timestamp";
    /** 随机串 */
    public static final String H_NONCE = "X-QP-Nonce";
    /** 签名 */
    public static final String H_SIGNATURE = "X-QP-Signature";

    /** 时间相差超过 5 分钟拒绝 */
    public static final long MAX_SKEW_MS = 5 * 60 * 1000L;
    /** 随机串防重放的保留时间（秒）：要不短于时间窗口的两倍 */
    public static final long NONCE_TTL_SECONDS = 10 * 60L;

    /** 久火云印服务间接口前缀（集群内访问） */
    public static final String INTERNAL = "/internal/v1";
    /** 注册单据目录、字段字典 */
    public static final String CATALOG = INTERNAL + "/catalog";
    /** 签发进入久火云印页面的票据（业务系统用户） */
    public static final String TICKETS = INTERNAL + "/tickets";
    /** 签发平台票据（管理后台维护预置模板） */
    public static final String PLATFORM_TICKETS = INTERNAL + "/platform-tickets";
    /** 建打印会话 */
    public static final String PRINT_SESSIONS = INTERNAL + "/print-sessions";

    /** 一张单据的打印数据上限：与久火云印 MAX_DATA_MB 的默认值一致（50MB） */
    public static final long MAX_DATA_BYTES = 50L * 1024 * 1024;

    private QlPrintProtocol() {
    }
}
