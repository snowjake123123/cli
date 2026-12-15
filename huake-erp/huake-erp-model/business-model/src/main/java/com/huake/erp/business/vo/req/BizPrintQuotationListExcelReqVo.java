package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 销售报价表导出Excel入参
 *
 * @author 杨海生
 * @since 2026-01-20
 **/
@Setter
@Getter
public class BizPrintQuotationListExcelReqVo {

    @NotNull(message = "{NotNull.BizPrintQuotationListExcelReqVo.templateId}")
    @ApiModelProperty("模板ID")
    private Long templateId;

    @NotNull(message = "{NotNull.BizPrintQuotationListExcelReqVo.orderId}")
    @ApiModelProperty("订单ID")
    private Long orderId;

    @NotEmpty(message = "{NotEmpty.BizPrintQuotationListExcelReqVo.list}")
    @ApiModelProperty("报价信息列表")
    private List<BizPrintQuotationListReqVo.InquiryProductItem> list;

    @ApiModelProperty("产品排序方向：asc-正序（默认） desc-倒序，与详情页产品列表当前排序一致")
    private String createTimeSort;

}

