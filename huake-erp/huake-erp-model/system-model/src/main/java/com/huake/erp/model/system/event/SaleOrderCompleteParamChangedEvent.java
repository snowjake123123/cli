package com.huake.erp.model.system.event;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 销售订单完成条件参数变更事件。
 *
 * <p>系统参数保存成功后发布，业务侧监听并按新条件重算存量销售订单的完成状态。</p>
 *
 * @author 杨海生
 * @since 2026-09-01
 */
@Getter
@AllArgsConstructor
public class SaleOrderCompleteParamChangedEvent implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 组织ID。
     */
    private final Long orgId;
    /**
     * 租户ID。
     */
    private final Long tenantId;
    /**
     * 变更前的参数值。
     */
    private final String oldValue;
    /**
     * 变更后的参数值。
     */
    private final String newValue;
}
