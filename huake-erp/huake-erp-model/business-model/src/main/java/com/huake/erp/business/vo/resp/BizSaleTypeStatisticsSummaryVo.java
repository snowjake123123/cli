package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * @author jiangzc
 * @since 2023-12-20
 */

@Setter
@Getter
@ToString
@ApiModel("销售订单类型分析报表统计响应VO")
public class BizSaleTypeStatisticsSummaryVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -2074669442219490686L;

    @ApiModelProperty(value = "订单ID", example = "123456")
    private Long orderId;

    @ApiModelProperty(value = "销售部门ID", example = "7890")
    private Long deptId;

    @ApiModelProperty(value = "销售部门名称", example = "Sales Department A")
    private String deptName;

    @ApiModelProperty(value = "制单人ID", example = "1")
    private Long createBy;

    @ApiModelProperty(value = "制单人姓名", example = "John Doe")
    private String createName;

    @ApiModelProperty(value = "订单类型", example = "12")
    private Integer orderType;

    @ApiModelProperty(value = "客户名称", example = "Customer XYZ")
    private Long customerId;

    @ApiModelProperty(value = "客户名称", example = "Customer XYZ")
    private String customerName;

    @ApiModelProperty(value = "客户类型")
    private String customerSourceName;

    @ApiModelProperty(value = "销售类型: 1 样品单 2 新签订单 3 复购订单 4 赠品单", example = "1")
    private Integer saleType;

    @ApiModelProperty(value = "币别英文名称", example = "USD")
    private String currencyType;

    @ApiModelProperty(value = "订单金额（原币别）", example = "100.50")
    private BigDecimal totalOrderAmount;

    @ApiModelProperty(value = "提交时间")
    private Date submitDate;

    @ApiModelProperty(value = "订单本位币金额", example = "100.50")
    private BigDecimal baseCurrencyTotalOrderAmount;

    @ApiModelProperty(value = "订单对应已完成的收款认领单的结汇金额", example = "100.50")
    private BigDecimal exchangeSettlementAmount = BigDecimal.ZERO;

    @ApiModelProperty(value = "产品总数", example = "5")
    private BigDecimal totalCount;

    @ApiModelProperty(value = "赠品数量", example = "2")
    private BigDecimal totalGiveawayCount;

}
