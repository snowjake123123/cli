package com.huake.erp.wms.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 物流结算单生成下游单据状态
 *
 * @author xiaokang
 * @since 2024-08-06
 */
@Getter
@AllArgsConstructor
public enum WmsSettlmentGenerateEnum {

    NOT_GENERATE(0, "未生成"),

    GENERATED_PAYMENT_APPLY(1, "生成申请单"),

    GENERATED_EXPENSE_APPLY(2, "生成费用报销单");

    private final Integer key;

    private final String desc;


}
