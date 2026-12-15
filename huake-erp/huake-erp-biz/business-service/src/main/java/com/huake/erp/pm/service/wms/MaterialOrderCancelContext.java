package com.huake.erp.pm.service.wms;

import lombok.Getter;
import lombok.Setter;

import java.util.List;
import java.util.Map;

/**
 * 生产、委外整链作废的冻结范围，按单据类型保存本次下游身份。
 *
 * @author kimi0614
 * @since 2026-11-03
 */
@Getter
@Setter
public class MaterialOrderCancelContext {

    /**
     * 原生产或委外订单 ID。
     */
    private Long orderId;

    /**
     * 原订单类型：7 生产、112 委外。
     */
    private Integer orderType;

    /**
     * 作废操作名称，沿用原下游结算单据处理参数。
     */
    private String operateName;

    /**
     * 本次冻结的原订单和下游单据 ID，键为业务单据类型。
     */
    private Map<Integer, List<Long>> bills;
}
