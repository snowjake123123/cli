package com.huake.erp.pm.vo.resp;

import com.huake.erp.business.entity.BizOrderTransPlan;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 委外订单运输方案信息
 *
 * @author heyangyang
 * @since 2025-08-12
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "PmOutsourcingOrderTransPlanCardRespVo", description = "委外订单运输方案信息")
public class PmOutsourcingOrderTransPlanCardRespVo extends BizOrderTransPlan implements Serializable {

    @ApiModelProperty(value = "是否可以修改")
    private Boolean isSaleOrderModifiable;


}
