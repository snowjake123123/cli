package com.huake.erp.business.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 销售订单查询范围
 *
 * @author wangkai
 * @since 2023-05-05
 */
@Getter
@AllArgsConstructor
public enum BizSalePermissionScopeEnum {

    ALL(0, "全部"),
    ONLY_CREATE_BY(1, "仅自己"),
    TEAM(2, "团队");

    private final Integer value;

    private final String desc;

}
