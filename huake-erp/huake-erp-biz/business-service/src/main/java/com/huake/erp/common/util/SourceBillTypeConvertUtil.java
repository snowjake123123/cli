package com.huake.erp.common.util;

import com.huake.erp.model.base.constants.ModuleConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;

/**
 * 类型转换工具类
 *
 * @author heyangyang
 * @since 2025-11-28
 */

public class SourceBillTypeConvertUtil {

    /**
     * 根据单据类型获取模块名称
     *
     * @param sourceBillTypeEnum 单据类型
     * @return 模块名称
     */
    public static String getModuleNameByBizSourceBillTypeEnum(BizSourceBillTypeEnum sourceBillTypeEnum) {
        return switch (sourceBillTypeEnum) {
            case CUSTOMER -> ModuleConstants.CUSTOMER;
            case SUPPLIER -> ModuleConstants.SUPPLIER;
            case CARRIER -> ModuleConstants.CARRIER;
            case CORRESPONDENT -> ModuleConstants.DEALING_COMPANY;
            default -> ModuleConstants.SYSTEM;
        };
    }

    /**
     * 根据模块名称获取单据类型
     *
     * @param moduleName 模块名称
     * @return 单据类型
     */
    public static BizSourceBillTypeEnum getBizSourceBillTypeEnumByModuleName(String moduleName) {
        return switch (moduleName) {
            case ModuleConstants.CUSTOMER -> BizSourceBillTypeEnum.CUSTOMER;
            case ModuleConstants.SUPPLIER -> BizSourceBillTypeEnum.SUPPLIER;
            case ModuleConstants.CARRIER -> BizSourceBillTypeEnum.CARRIER;
            case ModuleConstants.DEALING_COMPANY -> BizSourceBillTypeEnum.CORRESPONDENT;
            default -> BizSourceBillTypeEnum.NONE;
        };
    }

}
