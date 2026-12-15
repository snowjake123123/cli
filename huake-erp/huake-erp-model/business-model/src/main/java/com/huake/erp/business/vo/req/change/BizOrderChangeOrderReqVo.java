package com.huake.erp.business.vo.req.change;

import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * @author heyangyang
 * @since 2026-03-11
 */

@Getter
@Setter
public class BizOrderChangeOrderReqVo implements Serializable {

    private Long sourceOrderId;

    private Integer sourceOrderType;

    private List<BizChangeOrderProductReqVo> orderChangeOrderDetailList;

}
