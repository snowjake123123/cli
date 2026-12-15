package com.huake.erp.pm.vo.req;

import com.huake.erp.pm.vo.resp.PmOutsourcingOrderTransPlanCardRespVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 委外订单运输方案调整
 *
 * @author heyangyang
 * @since 2025-08-12
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "PmOutsourcingOrderTransPlanCardReqVo", description = "委外订单运输方案调整")
public class PmOutsourcingOrderTransPlanCardReqVo extends PmOutsourcingOrderTransPlanCardRespVo implements Serializable {

    @ApiModelProperty(value = "委外订单id")
    private Long orderId;

}
