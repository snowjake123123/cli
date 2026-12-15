package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 销售订单分页获取数据
 *
 * @author heyangyang
 * @since 2023-05-30
 */
@Setter
@Getter
@ToString
@ApiModel("销售订单产品信息(供货计划单已提交的数据)")
public class BizSupplyPlanSaleProductVo implements Serializable {

    @ApiModelProperty(value = "组织id")
    private Long orgId;

    @ApiModelProperty(value = "供货计划单id", hidden = true)
    private Long supplyPlanId;

    @ApiModelProperty(value = "销售订单id集合")
    private List<Long> orderIdList;

    @ApiModelProperty(value = "销售订单类型 12-内销 13-出口", notes = "为空表示不限")
    private Integer saleType;

    @ApiModelProperty(value = "供货类型：0:采购，1:生产 2：委外")
    private Integer supplierType;

    @ApiModelProperty(value = "生产方式", hidden = true)
    List<Integer> stockUpList;
}
