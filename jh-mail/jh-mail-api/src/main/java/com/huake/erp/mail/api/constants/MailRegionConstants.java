package com.huake.erp.mail.api.constants;

/**
 * 邮件服务区域路由常量
 *
 * @author 杨海生
 * @since 2025-7-28
 */
public final class MailRegionConstants {

    /**
     * 邮件区域请求头名称
     */
    public static final String MAIL_REGION_HEADER = "X-Mail-Region";

    /**
     * 国内区域标识
     */
    public static final String DOMESTIC_REGION = "domestic";

    /**
     * 国外区域标识
     */
    public static final String OVERSEAS_REGION = "overseas";

    private MailRegionConstants() {
        // 工具类，禁止实例化
    }
}