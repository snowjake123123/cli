package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 费用报销单关联借款单Vo
 *
 * @author lw
 * @version 1.0
 * @since 2025-12-18
 */
@Getter
@Setter
@ToString
@ApiModel("费用报销单关联借款单Vo")
public class FmsExpenseToBorrowRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 2141281508551490267L;

    @ApiModelProperty("费用报销申请单id")
    private Long applyId;

    @ApiModelProperty("关联借款单id")
    private Long billId;

    @ApiModelProperty("关联借款单单据号")
    private String billCode;

    @ApiModelProperty("关联借款单金额")
    private BigDecimal borrowAmount;

    @ApiModelProperty("关联借款单余额")
    private BigDecimal borrowBalance;

}
