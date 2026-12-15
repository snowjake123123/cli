package com.huake.erp.business.vo.resp.inq;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 销售询价单生成报价单产品选项响应VO
 *
 * @author 杨海生
 * @since 2026-01-14
 */
@Data
@ApiModel(value = "InqSaleQuotationProductOptionRespVo", description = "销售询价单生成报价单产品选项响应VO")
public class InqSaleQuotationProductOptionRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("询价单ID")
    private Long inquiryId;

    @ApiModelProperty(value = "销售询价单询价产品id/推荐产品id")
    private Long inquiryProductId;

    @ApiModelProperty("产品ID")
    private Long pdId;

    @ApiModelProperty("产品名称")
    private String pdCnName;

    @ApiModelProperty("产品编码")
    private String pdCode;

    @ApiModelProperty("产品中文型号")
    private String pdCnModel;

    @ApiModelProperty("产品规格")
    private String specsCnName;

    @ApiModelProperty("币别ID")
    private Long currencyId;

    @ApiModelProperty("币别名称")
    private String currencyName;

    @ApiModelProperty("报价信息列表")
    private List<InqSaleQuotationOptionVo> quotationList;

    @ApiModelProperty("推荐产品列表")
    private List<InqSaleQuotationProductOptionRespVo> recommendList;
}
