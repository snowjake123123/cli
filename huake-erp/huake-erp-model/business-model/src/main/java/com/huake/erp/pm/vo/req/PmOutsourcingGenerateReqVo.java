package com.huake.erp.pm.vo.req;

import io.swagger.annotations.ApiModelProperty;
import io.swagger.annotations.ApiOperation;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 委外拣配生成出库校验
 *
 * @author heyangyang
 * @since 2025-08-27
 */

@Getter
@Setter
@ApiOperation("委外拣配生成出库校验")
public class PmOutsourcingGenerateReqVo implements Serializable {

    @ApiModelProperty("原订单id")
    private Long orderId;

    @ApiModelProperty("目标订单id")
    private Long targetOrderId;

}
