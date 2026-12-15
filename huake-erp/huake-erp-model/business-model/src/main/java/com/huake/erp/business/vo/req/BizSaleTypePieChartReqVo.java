package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 销售订单类型分析报表入参
 *
 * @author jiangzc
 * @since 2023-12-20
 **/
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "BizSaleTypePieChartReqVo", description = "销售类型饼图入参")
@Data
public class BizSaleTypePieChartReqVo extends BizSaleTypeReportStatisticReqVo {

    @ApiModelProperty(value = "查看方式：0-按数量 1-按金额")
    private Integer tableType;

    @ApiModelProperty(value = "排序方式：desc/asc")
    private String sortStr = "desc";

}
