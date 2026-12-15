package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.ArrayList;
import java.util.List;

/**
 * 进项发票详情反参
 *
 * @author jiangzc
 * @since 2026-08-29
 */
@Setter
@Getter
@ToString
@ApiModel("进项发票详情反参")
public class FmsInputInvoiceViewDetailResp {

    @ApiModelProperty("基础信息")
    private FmsInputInvoiceViewBaseVo base;

    @ApiModelProperty("开票内容")
    private FmsInputInvoiceRelCardViewVo sourceCardList = new FmsInputInvoiceRelCardViewVo();

    @ApiModelProperty("付款记录列表")
    private List<FmsInputInvoicePaymentRecordVo> paymentRecordList = new ArrayList<>();

    @ApiModelProperty("发票存根列表")
    private List<FmsInputInvoiceStubViewVo> invoiceStubList = new ArrayList<>();
}
