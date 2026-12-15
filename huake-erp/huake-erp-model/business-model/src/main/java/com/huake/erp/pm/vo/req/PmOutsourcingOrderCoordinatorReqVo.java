package com.huake.erp.pm.vo.req;

import com.huake.erp.model.base.vo.BizCoordinatorReqVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 委外订单协作人调整
 *
 * @author heyangyang
 * @since 2025-08-07
 */

@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@ApiModel(value = "PmOutsourcingOrderCoordinatorReqVo", description = "委外订单协作人调整")
public class PmOutsourcingOrderCoordinatorReqVo extends BizCoordinatorReqVo implements Serializable {

    @ApiModelProperty(value = "批量查询条件")
    private PmOutsourcingOrderPageReqVo reqVo;


}
