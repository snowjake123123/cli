package com.huake.erp.fms.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * @author jiangzc
 * @since 2026-09-01
 */

@Getter
@Setter
@ApiModel(value = "FmsInputRelatedOrderFunnelQueryVo", description = "进项发票相关单据动态漏斗")
public class FmsInputRelatedOrderFunnelQueryVo extends PageVO {

    @ApiModelProperty("当前选中的单据类型：3采购订单/24物流结算单/26付款申请单/44费用报销单/45差旅报销单")
    private Integer relOrderType;

    @ApiModelProperty("业务伙伴id")
    private Long businessPartnerId;

    @ApiModelProperty("业务伙伴类型：1供货商 2承运商 3收款账户名 4无")
    private Integer businessPartnerType;

    @ApiModelProperty("业务伙伴名称（费用/差旅报销单按收款账户名匹配时使用）")
    private String businessPartnerName;

    @ApiModelProperty("已选中的单据id列表")
    private List<Long> selectedRelOrderIds;

    @ApiModelProperty("组织id")
    private Long orgId;
}
