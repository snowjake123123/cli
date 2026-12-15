package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * @author jiangzc
 * @since 2025-12-29
 */
@Getter
@Setter
public class FmsOtherReceiptParticularsRespVo implements Serializable {

    @ApiModelProperty("收款明细 源单编号")
    private String sourceBillCode;

    @ApiModelProperty("收款明细 源单创建人")
    private String sourceCreatorName;

    @ApiModelProperty("收款明细 源单类型")
    private String sourceBillType;

    @ApiModelProperty("收款明细 费用项目")
    private String expenseItemName;

    @ApiModelProperty("收款明细 收款金额")
    private String amount;

}
