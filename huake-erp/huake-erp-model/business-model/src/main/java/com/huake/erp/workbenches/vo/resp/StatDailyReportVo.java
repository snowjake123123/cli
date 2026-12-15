package com.huake.erp.workbenches.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.List;

/**
 * @author jiangzc
 * @since 2023-07-17
 */

@Setter
@Getter
@ToString(callSuper = true)
@ApiModel(value = "StatDailyReportVo", description = "每日战报")
public class StatDailyReportVo {


    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty("所属组织")
    private String orgName;

    @ApiModelProperty(value = "签单合计")
    private Integer signedOrderTotal = 0;

    @ApiModelProperty(value = "签单合计金额")
    private BigDecimal signedOrderTotalAmount = BigDecimal.ZERO;

    @ApiModelProperty
    private List<StatDayOrderCollectionTopVo> reports;

}
