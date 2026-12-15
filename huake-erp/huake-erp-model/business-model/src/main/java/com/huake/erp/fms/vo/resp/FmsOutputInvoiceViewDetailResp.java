package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.ArrayList;
import java.util.List;

/**
 * 销项发票详情反参
 *
 * @author jiangzc
 * @since 2023-06-19
 */
@Setter
@Getter
@ToString
@ApiModel("销项发票详情反参")
public class FmsOutputInvoiceViewDetailResp {

    @ApiModelProperty("基础信息")
    private FmsOutputInvoiceViewBaseVo base;

    @ApiModelProperty("开票内容")
    private FmsOutputInvoiceRelCardViewVo relCards = new FmsOutputInvoiceRelCardViewVo();

    @ApiModelProperty("收款记录列表")
    private List<FmsOutputInvoiceReceiveRecordVo> receiveRecordList = new ArrayList<>();

    @ApiModelProperty("发票存根列表")
    private List<FmsOutputInvoiceStubViewVo> invoiceStubList = new ArrayList<>();
}
