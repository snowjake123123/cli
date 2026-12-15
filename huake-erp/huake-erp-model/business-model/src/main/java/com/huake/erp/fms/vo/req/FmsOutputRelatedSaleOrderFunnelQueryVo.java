package com.huake.erp.fms.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * @author jiangzc
 * @since 2026-08-13
 */

@Getter
@Setter
@ApiModel(value = "FmsOutputRelatedSaleOrderFunnelQueryVo", description = "相关单据动态漏斗")
public class FmsOutputRelatedSaleOrderFunnelQueryVo extends PageVO {

    @ApiModelProperty(value = "客户ID", required = true)
    private Long customerId;

    @ApiModelProperty(value = "已选中的销售订单（需要从结果中排除掉）")
    private List<Long> selectedSaleOrderIds;
}
