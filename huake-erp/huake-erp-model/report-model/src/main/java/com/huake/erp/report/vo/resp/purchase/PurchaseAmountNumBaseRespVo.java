package com.huake.erp.report.vo.resp.purchase;

import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 采购订单执行分析报表数据响应实体类(订单数量占比基础)
 *
 * @author lw
 * @version 1.0
 * @since 2025-04-08
 */
@Getter
@Setter
@ToString
@ApiModel("采购订单执行分析报表数据响应实体类(订单数量占比基础)")
public class PurchaseAmountNumBaseRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 275355478478478478L;

    @ApiModelProperty("订单金额")
    private BigDecimal orderAmount;

    @ApiModelProperty("金额占比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal orderAmountPercent;

    @ApiModelProperty("订单数量")
    private BigDecimal orderNum;

    @ApiModelProperty("数量占比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal orderNumPercent;
}
