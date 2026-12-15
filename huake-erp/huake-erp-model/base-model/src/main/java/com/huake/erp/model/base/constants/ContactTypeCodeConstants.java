package com.huake.erp.model.base.constants;

import cn.hutool.core.collection.CollUtil;

import java.util.List;

/**
 * 联系方式枚举
 *
 * @author kimi
 * @since 2023-09-08
 **/
public final class ContactTypeCodeConstants {
    /**
     * 联系电话
     */
    public static final String PHONE = "PHONE";
    /**
     * 固定座机
     */
    public static final String LANDLINE_PHONE = "LANDLINE_PHONE";
    /**
     * 工作电话
     */
    public static final String WORK_PHONE = "WORK_PHONE";
    /**
     * 微信
     */
    public static final String WECHAT = "WECHAT";
    /**
     * whatsapp
     */
    public static final String WHATSAPP = "WHATSAPP";
    /**
     * 贸易通TradeManager
     */
    public static final String TRADE_MANAGER = "TRADE_MANAGER";
    /**
     * 钉钉
     */
    public static final String DING_TALK = "DING_TALK";
    /**
     * qq号
     */
    public static final String QQ = "QQ";
    /**
     * Skype
     */
    public static final String SKYPE = "SKYPE";
    /**
     * 阿里千牛
     */
    public static final String ALI_THOUSANDS_OF_COWS = "ALI_THOUSANDS_OF_COWS";
    /**
     * Facebook
     */
    public static final String FACEBOOK = "FACEBOOK";
    /**
     * 抖音国内
     */
    public static final String DOU_YIN = "DOU_YIN";
    /**
     * 抖音国际版Tiktok
     */
    public static final String TIK_TOK = "TIK_TOK";
    /**
     * linkedin
     */
    public static final String LINKEDIN = "LINKEDIN";
    /**
     * 推特
     */
    public static final String TWITTER = "TWITTER";
    /**
     * 槟趣
     */
    public static final String PINTEREST = "PINTEREST";
    /**
     * 照片墙
     */
    public static final String INSTAGRAM = "INSTAGRAM";
    /**
     * 油管YouTobe
     */
    public static final String YOU_TOBE = "YOU_TOBE";
    public static final List<String> IS_NEED_CHECK_UNIQUE = CollUtil.toList(PHONE, LANDLINE_PHONE, WORK_PHONE, WHATSAPP, WECHAT, TRADE_MANAGER);
    public static final List<String> PHONE_TYPE = CollUtil.toList(PHONE, LANDLINE_PHONE, WORK_PHONE);


    private ContactTypeCodeConstants() {
    }

}
