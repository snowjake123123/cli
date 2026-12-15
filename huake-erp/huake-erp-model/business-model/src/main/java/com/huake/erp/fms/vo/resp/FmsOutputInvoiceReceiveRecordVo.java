package com.huake.erp.fms.vo.resp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * @author jiangzc
 * @since 2026-08-11
 */
@Data
@ApiModel(value = "FmsOutputInvoiceReceiveRecordVo", description = "销项发票-收款记录")
public class FmsOutputInvoiceReceiveRecordVo implements Serializable {

    @ApiModelProperty(value = "收款认领单id")
    private String receiveId;

    @ApiModelProperty(value = "收款认领单号")
    private String receiveCode;

    @ApiModelProperty(value = "到账日期")
    private LocalDate receiveDate;

    @ApiModelProperty(value = "收款金额")
    private BigDecimal receiveAmount;

    @ApiModelProperty(value = "收款币别")
    private String currencyName;

    @ApiModelProperty(value = "本位币金额")
    private BigDecimal baseCurrencyAmount;

    @ApiModelProperty(value = "收款备注")
    private String receiveRemark;

    @ApiModelProperty(value = "关联销售订单ID（用于内存分组匹配，不返回前端）")
    private Long relatedOrderId;

    @ApiModelProperty(value = "源单类型（用于内存分组匹配，不返回前端）")
    private Integer sourceOrderType;
}
