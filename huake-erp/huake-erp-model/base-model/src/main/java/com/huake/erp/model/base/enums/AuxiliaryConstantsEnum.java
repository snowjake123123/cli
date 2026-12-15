package com.huake.erp.model.base.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 辅助资料或基础资料枚举类
 *
 * @author xiaokang
 * @since 2024-08-06
 */
@Getter
@AllArgsConstructor
public enum AuxiliaryConstantsEnum {

    SETTLEMENT_METHOD_MANUFACTURER("厂家结算", "MANUFACTURER"),
    SETTLEMENT_METHOD_CUSTOMER("客户结算", "CUSTOMER");

    private final String cnName;

    private final String enName;


}
