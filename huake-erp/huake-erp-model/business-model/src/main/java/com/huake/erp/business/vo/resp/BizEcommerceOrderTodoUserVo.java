package com.huake.erp.business.vo.resp;

import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 电商订单待审核人查询对象
 *
 * @author 杨海生
 * @since 2026-04-24
 */
@Getter
@Setter
public class BizEcommerceOrderTodoUserVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 订单id
     */
    private Long orderId;

    /**
     * 待审核人
     */
    private String todoUser;
}
