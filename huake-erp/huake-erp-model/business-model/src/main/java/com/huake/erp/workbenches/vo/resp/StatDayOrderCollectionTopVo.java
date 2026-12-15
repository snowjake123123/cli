package com.huake.erp.workbenches.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2023-07-17
 */

@Setter
@Getter
@ToString(callSuper = true)
@ApiModel(value = "StatDayOrderCollectionTopVo", description = "每日战报数据返回")
public class StatDayOrderCollectionTopVo {

    @ApiModelProperty(value = "部门id")
    private Long deptId;

    @ApiModelProperty(value = "部门名称")
    private String deptName;

    @ApiModelProperty(value = "用户id")
    private Long userId;

    @ApiModelProperty(value = "用户名称")
    private String userName;

    @ApiModelProperty(value = "用户英文名称")
    private String userEnName;

    @ApiModelProperty(value = "出口总数")
    private Integer totalNumberOfExport = 0;

    @ApiModelProperty(value = "出口总额")
    private BigDecimal totalExportAmount = BigDecimal.ZERO;

    @ApiModelProperty(value = "内销总数")
    private Integer totalNumberOfDomestic = 0;

    @ApiModelProperty(value = "内销总额")
    private BigDecimal totalDomesticAmount = BigDecimal.ZERO;

    @ApiModelProperty(value = "新签总数")
    private Integer totalNumberOfNewSignatures = 0;

    @ApiModelProperty(value = "新签总额")
    private BigDecimal newSigningAmount = BigDecimal.ZERO;

    @ApiModelProperty(value = "复购总数")
    private Integer totalNumberOfRepurchases = 0;

    @ApiModelProperty(value = "复购总额")
    private BigDecimal totalRepurchaseAmount = BigDecimal.ZERO;

    @ApiModelProperty(value = "签单总数")
    private Integer orderCount = 0;

    @ApiModelProperty(value = "到账金额(人民币)")
    private BigDecimal arrivalAmount = BigDecimal.ZERO;
}
