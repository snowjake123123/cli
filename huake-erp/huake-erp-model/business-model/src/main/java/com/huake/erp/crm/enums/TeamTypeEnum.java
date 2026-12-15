package com.huake.erp.crm.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @author xiaokang
 * @since 2023-01-31
 */

@Getter
@AllArgsConstructor
public enum TeamTypeEnum {

    /**
     * 个人
     */
    PERSONAL(0, "个人"),

    /**
     * 团队
     */
    TERM(1, "团队");

    private final Integer type;

    private final String desc;

}
