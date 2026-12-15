package com.huake.erp.business.vo.resp.inq;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 销售询价单推荐产品选项VO
 *
 * @author 杨海生
 * @since 2026-01-14
 */
@Data
@ApiModel(value = "InqSaleRecommendProductOptionVo", description = "销售询价单推荐产品选项VO")
public class InqSaleRecommendProductOptionVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("推荐产品ID")
    private Long id;

    @ApiModelProperty("产品ID")
    private Long pdId;

    @ApiModelProperty("产品名称")
    private String pdCnName;

    @ApiModelProperty("产品编码")
    private String pdCode;

    @ApiModelProperty("产品规格")
    private String specsCnName;

    @ApiModelProperty("报价信息列表")
    private List<InqSaleQuotationOptionVo> quotationList;
}
