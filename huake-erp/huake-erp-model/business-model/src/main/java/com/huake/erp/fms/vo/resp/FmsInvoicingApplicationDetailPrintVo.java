package com.huake.erp.fms.vo.resp;

import com.huake.erp.model.base.model.PrintModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 开票申请详情
 *
 * @author heyangyang
 * @since 2023-06-12
 */
@Getter
@Setter
@ApiModel(value = "开票申请详情")
public class FmsInvoicingApplicationDetailPrintVo extends PrintModel {

    /**
     * 开票基础信息
     */
    @ApiModelProperty(value = "开票基础信息")
    private FmsInvoicingApplicationBasePrint base;

    @ApiModelProperty(value = "开票信息")
    private FmsInvoicingApplicationInvoicePrint invoiceInfo;

    @ApiModelProperty(value = "开票内容")
    private List<FmsInvoiceApplicationSourceCardPrintVo> sourceCardList;
}
