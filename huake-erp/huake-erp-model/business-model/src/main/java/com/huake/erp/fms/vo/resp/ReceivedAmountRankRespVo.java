package com.huake.erp.fms.vo.resp;

import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import com.huake.erp.model.base.constants.NumberConstants;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * @author huixiao.song
 * @date 2024-09-25
 * @desc 到账业绩排行榜
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@ApiModel("到账业绩排行榜")
public class ReceivedAmountRankRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 4297003284752179940L;

    @ApiModelProperty("认领人id")
    private Long claimantId;

    @ApiModelProperty("认领人姓名")
    private String claimantName;

    @ApiModelProperty("部门ID")
    private Long deptId;

    @ApiModelProperty("部门名称")
    private String deptName;

    @ApiModelProperty("到账总金额")
    private BigDecimal receivedAmount = BigDecimal.ZERO;

    @ApiModelProperty("结汇总金额")
    private BigDecimal arrivalAmount = BigDecimal.ZERO;

    @ApiModelProperty("出口总金额")
    private BigDecimal exportAmount = BigDecimal.ZERO;

    @ApiModelProperty("内销总金额")
    private BigDecimal domesticAmount = BigDecimal.ZERO;

    @ApiModelProperty("跨境总金额")
    private BigDecimal crossBorderAmount = BigDecimal.ZERO;

    @ApiModelProperty("在线订单总金额")
    private BigDecimal onlineAmount = BigDecimal.ZERO;

    @ApiModelProperty("售后金额")
    private BigDecimal afterSalesAmount = BigDecimal.ZERO;

    @ApiModelProperty(value = "出口单数")
    private Integer totalNumberOfExport = NumberConstants.ZERO;

    @ApiModelProperty(value = "内销单数")
    private Integer totalNumberOfDomestic = NumberConstants.ZERO;

    @ApiModelProperty(value = "跨境单数")
    private Integer totalNumberOfCrossBorder = NumberConstants.ZERO;

    @ApiModelProperty(value = "在线订单数")
    private Integer totalNumberOfOnline = NumberConstants.ZERO;

    @ApiModelProperty(value = "售后单数")
    private Integer totalNumberOfAfterSales = NumberConstants.ZERO;

    @ApiModelProperty(value = "总认领单数")
    private Integer totalNumberOfClaim = NumberConstants.ZERO;

    @ApiModelProperty("实收总金额同比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal realIncomeAmountYoY = BigDecimal.ZERO;

    @ApiModelProperty("实收总金额环比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal realIncomeAmountMoM = BigDecimal.ZERO;

    @ApiModelProperty(value = "客户资产")
    private BigDecimal customerAssets = BigDecimal.ZERO;
}
