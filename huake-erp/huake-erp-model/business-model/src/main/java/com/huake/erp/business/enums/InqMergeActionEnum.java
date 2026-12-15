package com.huake.erp.business.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 手动新增单合并计划中的处理动作。
 *
 * @author kimi0614
 * @since 2026-10-28
 */
@Getter
@AllArgsConstructor
public enum InqMergeActionEnum {

    /**
     * 新增目标资料。
     */
    ADD(1),
    /**
     * 覆盖已有目标报价。
     */
    OVERWRITE(2),
    /**
     * 目标数据不变。
     */
    UNCHANGED(3),
    /**
     * 源产品卡为空并跳过。
     */
    SKIP_EMPTY(4);

    /**
     * 接口和数据库沿用的动作值。
     */
    private final Integer value;
}
