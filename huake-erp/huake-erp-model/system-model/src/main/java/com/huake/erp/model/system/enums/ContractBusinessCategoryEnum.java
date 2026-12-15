package com.huake.erp.model.system.enums;

import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 固定业务合同分类，与来源单据类型对应。
 *
 * @author sunxk
 * @since 2026-10-28
 */
@Getter
@AllArgsConstructor
public enum ContractBusinessCategoryEnum {
    SALE("CONTRACT_SALE", "001", "销售合同", "Sales contract"),
    PURCHASE("CONTRACT_PURCHASE", "002", "采购合同", "Purchase contract"),
    OUTSOURCING("CONTRACT_OUTSOURCING", "003", "委外合同", "Outsourcing contract");

    /** 业务分类编码格式，年月取分类创建时间。 */
    public static final String CODE_PREFIX = "YWHT";
    public static final String CODE_PATTERN = "^" + CODE_PREFIX + "-[0-9]{4}-00[1-3]$";

    private final String code;
    private final String sequence;
    private final String name;
    private final String enName;

    /** 识别当前分类的年月编码，兼容不同月份初始化的组织。 */
    public String getCodePattern() {
        return "^" + CODE_PREFIX + "-[0-9]{4}-" + sequence + "$";
    }

    /**
     * 根据来源白名单获取固定分类；不支持的来源返回空。
     */
    public static ContractBusinessCategoryEnum fromBillType(Integer billType) {
        if (BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(billType) || BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(billType)) {
            return SALE;
        }
        if (BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(billType)) {
            return PURCHASE;
        }
        if (BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue().equals(billType)) {
            return OUTSOURCING;
        }
        return null;
    }
}
