package com.huake.erp.fms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 进项发票确认核销-修改的发票存根（核销明细有增删）
 * （对应销项 FmsOutputInvoiceStubConfirmUpdateVo）
 *
 * @author jiangzc
 * @since 2026-08-29
 */
@Getter
@Setter
@ApiModel("进项发票确认核销-修改的发票存根")
public class FmsInputInvoiceStubConfirmUpdateVo implements Serializable {

    @ApiModelProperty("发票存根id")
    private Long invoiceStubId;

    @ApiModelProperty("价税合计")
    private BigDecimal totalAmount;

    @ApiModelProperty("已核销金额")
    private BigDecimal writtenOffAmount;

    @ApiModelProperty("未核销金额")
    private BigDecimal unwrittenOffAmount;

    @ApiModelProperty("新增的核销明细")
    private List<FmsInvoiceStubWriteOffInputConfirmItemVo> addWriteOffItemList;

    @ApiModelProperty("删除的核销明细id（生成负向冲销流水并对冲原记录）")
    private List<Long> delWriteOffDetailIds;
}
