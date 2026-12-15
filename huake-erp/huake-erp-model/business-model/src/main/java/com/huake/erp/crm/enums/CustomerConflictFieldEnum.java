package com.huake.erp.crm.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 客户冲突字段枚举
 *
 * @author lwk
 * @since 2026-02-25
 */
@Getter
@AllArgsConstructor
public enum CustomerConflictFieldEnum {

    // ==================== 客户字段 ====================
    /**
     * 客户简称
     */
    CUSTOMER_SHORT_NAME("CUSTOMER_SHORT_NAME", "客户简称", "CrmEditDataVo.customerShortName"),

    /**
     * 公司网址
     */
    WEBSITE("WEBSITE", "公司网址", "CrmEditDataVo.website"),

    /**
     * 公司总机
     */
    TELEPHONE("TELEPHONE", "公司总机", "CrmEditDataVo.telephone"),

    /**
     * 证件号码
     */
    CERTIFICATES_NO("CERTIFICATES_NO", "证件号码", "CrmEditDataVo.certificatesNo"),

    // ==================== 联系人字段 ====================
    /**
     * 联系邮箱
     */
    COMMON_MAIL("COMMON_MAIL", "联系邮箱", "ContactEditDataVo.commonMail"),

    /**
     * 备用邮箱
     */
    ALTERNATIVE_MAIL("ALTERNATIVE_MAIL", "备用邮箱", "ContactEditDataVo.alternativeMail"),

    /**
     * 联系电话
     */
    PHONE("PHONE", "联系电话", "ContactEditDataVo.mobilePhone"),

    /**
     * 固定座机
     */
    LANDLINE_PHONE("LANDLINE_PHONE", "固定座机", "ContactEditDataVo.telephone"),

    /**
     * 工作电话
     */
    WORK_PHONE("WORK_PHONE", "工作电话", "ContactEditDataVo.workPhone"),

    /**
     * WhatsApp
     */
    WHATSAPP("WHATSAPP", "WhatsApp", "ContactEditDataVo.whatapps"),

    /**
     * 微信
     */
    WECHAT("WECHAT", "微信", "ContactEditDataVo.wechat"),

    /**
     * Trademanager
     */
    TRADE_MANAGER("TRADE_MANAGER", "Trademanager", "ContactEditDataVo.tradeManager");

    /**
     * 字段编码
     */
    private final String fieldCode;

    /**
     * 字段名称
     */
    private final String fieldName;

    private final String i18nKey;


    public static final String ALL_FIELD_CODES_STR = Arrays.stream(CustomerConflictFieldEnum.values())
            .map(CustomerConflictFieldEnum::getFieldCode).collect(Collectors.joining(","));

    public static final List<String> PHONE_CODE_LIST = Stream.of(PHONE, WORK_PHONE, LANDLINE_PHONE)
            .map(CustomerConflictFieldEnum::getFieldCode)
            .collect(Collectors.toList());

    public static final List<String> CONTACT_CODE_LIST = Stream.of(COMMON_MAIL, ALTERNATIVE_MAIL, PHONE, WORK_PHONE, LANDLINE_PHONE, WHATSAPP, WECHAT, TRADE_MANAGER)
            .map(CustomerConflictFieldEnum::getFieldCode)
            .collect(Collectors.toList());

    /**
     * 根据字段编码获取枚举
     */
    public static CustomerConflictFieldEnum getByFieldCode(String fieldCode) {
        for (CustomerConflictFieldEnum fieldEnum : values()) {
            if (fieldEnum.getFieldCode().equals(fieldCode)) {
                return fieldEnum;
            }
        }
        return null;
    }
}