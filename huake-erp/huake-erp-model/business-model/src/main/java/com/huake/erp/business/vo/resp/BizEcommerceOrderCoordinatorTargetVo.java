package com.huake.erp.business.vo.resp;

import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 电商订单协作人批量调整目标
 *
 * @author 杨海生
 * @since 2026-04-23
 */
@Getter
@Setter
public class BizEcommerceOrderCoordinatorTargetVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 订单id
     */
    private Long orderId;

    /**
     * 单据编号
     */
    private String orderCode;
}
