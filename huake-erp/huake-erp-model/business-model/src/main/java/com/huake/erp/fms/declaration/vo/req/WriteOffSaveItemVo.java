package com.huake.erp.fms.declaration.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 关联收款单弹框-确定核销明细行。
 */
@Getter
@Setter
public class WriteOffSaveItemVo {

    @ApiModelProperty("其他收款单主表 ID")
    private Long receiptId;

    @ApiModelProperty("本次核销金额")
    private BigDecimal writeOffAmount;
}
