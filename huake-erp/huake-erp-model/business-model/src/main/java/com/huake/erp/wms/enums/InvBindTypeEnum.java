package com.huake.erp.wms.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 拣配包装单 检验状态枚举
 *
 * @author heyangyang
 * @since 2026-04-30
 */
@Getter
@AllArgsConstructor
public enum InvBindTypeEnum {

    DIRECTOR_BIND(0, "直发绑定"),
    INVENTORY_BIND(1, "库存绑定"),
    PRODUCTION_UNBIND(2, "采购、委外、生产绑定");

    private Integer value;

    private String desc;

}
