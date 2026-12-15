package com.huake.erp.bp.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 供应链运维统计报表(顶部数据)
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-06-26
 */
@Setter
@Getter
@ToString
@ApiModel("供应链运维统计报表(顶部数据)")
public class SupplyChainReportStatisticTopVo implements Serializable {

    @ApiModelProperty("新增产品总数")
    private Long newPdTotal = 0L;

    @ApiModelProperty("新增主营行业总数")
    private Long newIndustryTotal = 0L;

    @ApiModelProperty("新增供应商总数")
    private Long newSupplierTotal = 0L;

    @ApiModelProperty("面谈跟进总数")
    private Long interviewFollowUpTotal = 0L;

    @ApiModelProperty("发件总数量")
    private Long shipmentTotal = 0L;

    @ApiModelProperty("未建档总数量")
    private Integer undocumentedTotal = 0;

}
