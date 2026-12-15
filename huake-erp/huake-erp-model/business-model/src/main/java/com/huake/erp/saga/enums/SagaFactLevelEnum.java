package com.huake.erp.saga.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Saga 步骤业务事实等级。
 *
 * <p>事实等级决定失败后是否允许自动补偿。库存不可回滚事实一旦成功，后续只允许重试
 * ERP 完成或进入修复，不能由底座生成反向库存请求。</p>
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Getter
@AllArgsConstructor
public enum SagaFactLevelEnum {

    /** 可逆库存占用。 */
    REVERSIBLE_RESERVATION("REVERSIBLE_RESERVATION"),

    /** 可逆库存分配。 */
    REVERSIBLE_ALLOCATION("REVERSIBLE_ALLOCATION"),

    /** 已形成拣货事实。 */
    PICKED("PICKED"),

    /** 已形成不可回滚库存事实。 */
    IRREVERSIBLE_INVENTORY("IRREVERSIBLE_INVENTORY"),

    /** ERP 本地业务事务。 */
    ERP_LOCAL("ERP_LOCAL"),

    /** 非库存的参与服务同步事实。 */
    REMOTE_SYNC("REMOTE_SYNC");

    private final String value;

    /**
     * 判断是否为不可自动补偿的库存事实。
     *
     * @param value 落库值
     * @return 是否已跨关键事实
     */
    public static boolean isIrreversible(String value) {
        return PICKED.value.equals(value) || IRREVERSIBLE_INVENTORY.value.equals(value);
    }
}
