package com.huake.erp.mail.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 邮件签名变量枚举
 *
 * @author xiaokang
 * @since 2023-09-21
 */
@Getter
@AllArgsConstructor
public enum MailSignVariableEnum {

    /*员工档案*/
    USER_NAME_CN("中文姓名", "${USER_NAME_CN}", 0),
    USER_NAME_EN("英文姓名", "${USER_NAME_EN}", 1),
    USER_POST_CN("岗位中文名称", "${USER_POST_CN}", 0),
    USER_POST_EN("岗位英文名称", "${USER_POST_EN}", 1),
    PHONE_NUMBER("工作电话", "${PHONE_NUMBER}", 0),
    CONTACT_NUMBER("联系电话", "${CONTACT_NUMBER}", 0),
    WHATSAPP("WHATSAPP", "${WHATSAPP}", 0),
    WECHAT("WECHAT", "${WECHAT}", 0),
    SKYPE("SKYPE", "${SKYPE}", 0),
    QQ("QQ", "${QQ}", 0),
    FACEBOOK("FACEBOOK", "${FACEBOOK}", 0),
    LINKEDIN("LINKEDIN", "${LINKEDIN}", 0),
    TWITTER("TWITTER", "${TWITTER}", 0),


    /*公司*/
    ORG_NAME("公司名称", "${ORG_NAME}", 0),
    ORG_NAME_EN("公司英文名称", "${ORG_NAME_EN}", 1),
    WEBSITE("公司网址", "${WEBSITE}", 0),
    ADDRESS_CN("公司中文地址", "${COMPANY_CN}", 0),
    ADDRESS_EN("公司英文地址", "${ADDRESS_EN}", 1),
    POST_CODE("公司邮箱编码", "${post_code}", 0),

    BRAND_NAME_CN("品牌中文名称", "${BRAND_NAME_CN}", 0),
    /*品牌*/
    BRAND_SITE("品牌网址", "${BRAND_SITE}", 0),
    BRAND_NAME_EN("品牌英文名称", "${BRAND_NAME_EN}", 1),
    BRAND_LOGO_ID("品牌LOGO", "${BRAND_LOGO_ID}", 0),
    TELEPHONE("品牌固定电话", "${TELEPHONE}", 0),
    BUSINESS_ADDRESS("品牌经营地址", "${BUSINESS_ADDRESS}", 0),
    BUSINESS_ADDRESS_EN("品牌经营英文地址", "${BUSINESS_ADDRESS_EN}", 1),
    BRAND_POST_CODE("品牌邮政编码", "${BRAND_POST_CODE}", 0);

    private static final List<String> STATUS_ENUM_VALUE_LIST =
            Arrays.stream(MailSignVariableEnum.values()).map(MailSignVariableEnum::getVariableName).toList();

    private static final Map<String, MailSignVariableEnum> KEY_MAP = Arrays.stream(values()).
            collect(Collectors.toMap(MailSignVariableEnum::getVariableName, Function.identity()));

    private final String variableName;

    private final String variableField;

    private final Integer variableLang;


    /**
     * 检查枚举合法性
     *
     * @return #{@link Boolean}
     */
    public static Boolean checkValue(String value) {
        return STATUS_ENUM_VALUE_LIST.contains(value);
    }


    /**
     * 获得 MailSignVariableEnum
     *
     * @return #{@link MailMarkTypeEnum}
     */
    public static MailSignVariableEnum parseValue(String key) {
        return KEY_MAP.get(key);
    }

}
