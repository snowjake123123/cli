package com.huake.erp.business.service;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Date;

/**
 * 电商订单动作 24 完成步骤的冻结上下文。
 *
 * @author 杨海生
 * @since 2026-08-26
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class EcommerceOrderReservationContext {

    /**
     * 电商订单 ID。
     */
    private Long orderId;

    /**
     * 电商订单编码。
     */
    private String orderCode;

    /**
     * 电商订单类型。
     */
    private Integer orderType;

    /**
     * 客户 ID。
     */
    private Long customerId;

    /**
     * 本次生成的电商出库单 ID。
     */
    private Long outboundBillId;

    /**
     * 本次生成的电商出库单编码。
     */
    private String outboundBillCode;

    /**
     * 动作 24 成功后回写的审批状态。
     */
    private Integer flowStatus;

    /**
     * 本次提交事件的持久化业务时间。
     */
    private Date submitDate;

    /**
     * 原提交人，异步完成后仍以该人员登记 CRM 下单事实。
     */
    private Long submitterId;
}
