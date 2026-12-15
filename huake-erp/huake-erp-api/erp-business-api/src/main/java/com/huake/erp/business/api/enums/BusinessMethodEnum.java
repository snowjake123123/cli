package com.huake.erp.business.api.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;
import com.huake.erp.business.api.constants.BusinessConstants;

import static com.huake.erp.business.api.constants.BusinessConstants.BUSINESS_TAG_ATT_CONFIG;
import static com.huake.erp.business.api.constants.BusinessConstants.BUSINESS_TGA_CRM_MAIL_RELATION;
import static com.huake.erp.business.api.constants.BusinessConstants.BUSINESS_TGA_CUSTOMER;

@Getter
@AllArgsConstructor
public enum BusinessMethodEnum {
    HANDLE_CRM_MAIL_RELATION("handleCrmMailRelation", "处理客户邮件", BUSINESS_TGA_CRM_MAIL_RELATION),
    HANDLE_CRM_FOLLOWUP_INDEX("handleCrmFollowupIndex", "同步客户待跟进索引", BUSINESS_TGA_CUSTOMER),
    HANDLE_CUSTOMER_MERGE("handleCustomerMerge", "处理客户合并", BUSINESS_TGA_CUSTOMER),
    HANDLE_ATT_CONFIG_RECALC("handleAttConfigRecalc", "考勤配置生效重算", BUSINESS_TAG_ATT_CONFIG),
    HANDLE_ATT_OPERATION_LOG("handleAttOperationLog", "考勤设置操作日志", BUSINESS_TAG_ATT_CONFIG),
    HANDLE_ATT_IMPORT("handleAttImport", "考勤历史导入", BusinessConstants.BUSINESS_TAG_ATT_IMPORT);
    private final String methodName;

    /**
     * 方法描述
     */
    private final String description;

    /**
     * 所属标签
     */
    private final String tag;

    /**
     * 根据方法名获取枚举
     *
     * @param methodName 方法名
     * @return 系统方法枚举
     */
    public static BusinessMethodEnum getByMethodName(String methodName) {
        return getByEnumName(methodName);
    }

    /**
     * 根据方法名获取枚举
     *
     * @param enumName 枚举名
     * @return 系统方法枚举
     */
    public static BusinessMethodEnum getByEnumName(String enumName) {
        for (BusinessMethodEnum methodEnum : values()) {
            if (methodEnum.name().equals(enumName)) {
                return methodEnum;
            }
        }
        return null;
    }

    /**
     * 根据标签获取方法列表
     *
     * @param tag 标签名
     * @return 方法枚举数组
     */
    public static BusinessMethodEnum[] getByTag(String tag) {
        return java.util.Arrays.stream(values())
                .filter(method -> method.getTag().equals(tag))
                .toArray(BusinessMethodEnum[]::new);
    }
}
