package com.huake.erp.report.vo.resp.purchase;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 采购订单分析报表数据响应实体类(订单金额)
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-04-07
 */
@Getter
@Setter
@ToString
@ApiModel("采购订单分析报表数据响应实体类(订单金额)")
public class PurchaseAnalysisOrderAmountRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 8472615646590066933L;

    @ApiModelProperty("各类型采购订单数据信息")
    private List<PurchaseAnalysisOrderAmountExtVo> orderAmountExtVo;

    @ApiModelProperty("采购订单总额")
    private BigDecimal totalPurchaseOrderAmount;

    @ApiModelProperty("同比")
    private String compareToYoy;

    @ApiModelProperty("环比")
    private String compareToLty;

}
