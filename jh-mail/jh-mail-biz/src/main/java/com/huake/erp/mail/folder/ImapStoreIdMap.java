package com.huake.erp.mail.folder;

import java.util.HashMap;
import java.util.Map;

/**
 * IMAP 存储 ID 映射
 * 客户端在登录 IMAP 服务器后，主动向服务器发送一些身份信息（客户端类型、版本、厂商等），帮助服务器识别客户端来源。
 * 如果没有发送，服务器可能会拒绝连接或者限制功能。
 *
 * @author xiaokang
 * @since 2025-09-01
 */
public class ImapStoreIdMap {

    public static final Map<String, String> STORE_MAP = new HashMap<>();

    static {
        // 填充IMAP ID信息，由key和value组成，例如name，version，vendor，support-email等。
        STORE_MAP.put("name", "JH");
        STORE_MAP.put("version", "1.0.0");
        STORE_MAP.put("vendor", "jiuhuo");
        STORE_MAP.put("support-email", "jiuhuo@jiuhuo.cn");
    }

}
