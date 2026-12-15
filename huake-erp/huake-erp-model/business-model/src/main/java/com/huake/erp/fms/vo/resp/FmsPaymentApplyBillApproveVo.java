package com.huake.erp.fms.vo.resp;

import lombok.Getter;
import lombok.Setter;
import org.apache.commons.lang3.StringUtils;

import java.io.Serializable;

/**
 * 付款申请单审批人信息
 *
 * @author heyangyang
 * @since 2024-08-06
 */
@Getter
@Setter
public class FmsPaymentApplyBillApproveVo implements Serializable {

    /**
     * 审批人id
     */
    private String signature1;

    /**
     * 审批人名称
     */
    private String displayName1 = StringUtils.EMPTY;

    /**
     * 审批人id
     */
    private String signature2;

    /**
     * 审批人名称
     */
    private String displayName2 = StringUtils.EMPTY;

    /**
     * 审批人id
     */
    private String signature3;

    /**
     * 审批人名称
     */
    private String displayName3 = StringUtils.EMPTY;

}
