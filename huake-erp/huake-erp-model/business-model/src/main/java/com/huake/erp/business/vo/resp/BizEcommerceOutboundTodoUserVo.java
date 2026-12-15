package com.huake.erp.business.vo.resp;

import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 电商出库单待审核人查询对象
 *
 * @author 杨海生
 * @since 2026-04-29
 */
@Getter
@Setter
public class BizEcommerceOutboundTodoUserVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 出库单id
     */
    private Long billId;

    /**
     * 待审核人
     */
    private String todoUser;
}
