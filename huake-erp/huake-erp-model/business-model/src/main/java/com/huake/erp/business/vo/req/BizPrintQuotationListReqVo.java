package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotEmpty;
import java.util.List;

/**
 * 销售报价表打印入参
 *
 * @author 杨海生
 * @since 2026-01-19
 **/
@Setter
@Getter
public class BizPrintQuotationListReqVo extends BizPrintBatchReqVo {

    @NotEmpty(message = "{NotEmpty.BizPrintQuotationListReqVo.list}")
    @ApiModelProperty("报价信息")
    private List<InquiryProductItem> list;

    @ApiModelProperty("产品排序方向：asc-正序（默认） desc-倒序，与详情页产品列表当前排序一致")
    private String createTimeSort;

    /**
     * 询价产品项
     */
    @Setter
    @Getter
    public static class InquiryProductItem {

        @ApiModelProperty("询价产品id/推荐产品id")
        private Long inquiryProductId;

        @ApiModelProperty("报价信息id列表")
        private List<QuotationItem> quotationList;

        @ApiModelProperty("推荐产品列表")
        private List<InquiryProductItem> recommendList;
    }

    /**
     * 报价信息项
     */
    @Setter
    @Getter
    public static class QuotationItem {

        @ApiModelProperty("报价信息id")
        private Long id;
    }

}
