package com.huake.erp.business.vo.resp;

import com.huake.erp.user.vo.resp.SysUserListVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

/**
 * 销售订单统计响应VO
 *
 * @author kimi
 * @since 2023-12-26
 **/
@Setter
@Getter
@ToString
@ApiModel(value = "BizSaleStatisticsRespVo", description = "销售订单统计响应VO")
public class BizSaleStatisticsRespVo {
    @ApiModelProperty("销售订单统计表数据")
    private List<BizSaleStatisticsPageVo> records;

    @ApiModelProperty("销售订单统计制单人")
    private Set<SysUserListVo> creators;

    @ApiModelProperty("总条数")
    private Long total;

    @ApiModelProperty("销售总额")
    private BigDecimal saleAmount;

    @ApiModelProperty("内销总额")
    private BigDecimal domesticAmount;

    @ApiModelProperty("出口总额")
    private BigDecimal exportAmount;

    @ApiModelProperty("报价总额")
    private BigDecimal quoteAmount;

    @ApiModelProperty("订单总数")
    private Long orderCount;

    @ApiModelProperty("内销总数")
    private Long domesticCount;

    @ApiModelProperty("出口总数")
    private Long exportCount;

    @ApiModelProperty("报价总数")
    private Long quoteCount;
}
