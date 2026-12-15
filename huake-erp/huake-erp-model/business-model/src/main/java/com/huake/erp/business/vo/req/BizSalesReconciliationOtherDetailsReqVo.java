package com.huake.erp.business.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;

/**
 * @author jiangzc
 * @since 2025-04-21
 */

@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "销售对账明细相关入参")
public class BizSalesReconciliationOtherDetailsReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = -8593635800265687800L;

    @ApiModelProperty("销售订单id")
    private Long orderId;

    @ApiModelProperty("销售订单类型")
    private Integer orderType;

}
