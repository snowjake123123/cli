package com.huake.erp.common.util;

import org.apache.commons.lang3.StringUtils;

/**
 * 沟通文档关联处理类
 *
 * @author heyangyang
 * @since 2025-11-24
 */

public class ArchiveChatRelationUtil {

    /**
     * 处理whatsapp号码处理
     *
     * @param whatsappNumber whatsapp号码
     * @return 处理后的whatsapp号码
     */
    public static String preprocessWhatsAppNumber(String whatsappNumber) {
        if (StringUtils.isBlank(whatsappNumber)) {
            return StringUtils.EMPTY;
        }
        return whatsappNumber.replaceAll("[+\\-\\s]", "");
    }

    /**
     * 判断whatsapp号码是否相等
     *
     * @param whatsappNumber1 whatsapp号码1
     * @param whatsappNumber2 whatsapp号码2
     * @return 是否相等
     */

    public static boolean isWhatsAppEqual(String whatsappNumber1, String whatsappNumber2) {
        if (StringUtils.isBlank(whatsappNumber1) || StringUtils.isBlank(whatsappNumber2)) {
            return false;
        }
        return preprocessWhatsAppNumber(whatsappNumber1).equals(preprocessWhatsAppNumber(whatsappNumber2));
    }

}
