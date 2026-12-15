package com.huake.erp.business.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Date;

/**
 * @author jiangzc
 * @since 2024-10-31
 */
@Getter
@Setter
public class BizRefundApplyInfosForSaleProfitDTO {

    @ApiModelProperty(value = "退款申请单/付款申请单id")
    private Long billId;

    @ApiModelProperty(value = "退款申请单/付款申请单 编码")
    private String billCode;

    @ApiModelProperty(value = "货币名称")
    private String currencyName;

    @ApiModelProperty(value = "提交日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date submitDate;

    @ApiModelProperty(value = "销售订单id")
    private Long relationId;

    @ApiModelProperty(value = "销售订单编码")
    private String relationCode;

    @ApiModelProperty(value = "销售订单类型")
    private String relationBillType;

    @ApiModelProperty(value = "申请金额")
    private BigDecimal relationAmount;

    @ApiModelProperty(value = "销售对应本位币金额")
    private BigDecimal actualStandardCurrencyAmount;
}
