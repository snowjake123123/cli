package com.huake.erp.business.vo.resp.inq;

import com.huake.erp.business.entity.inq.InqSaleInquiryProductSpu;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 销售询价单产品信息分页数据返回
 *
 * @author heyangyang
 * @since 2026-01-12
 */

@Getter
@Setter
@ToString
@ApiModel(value = "InqSaleInquiryPageRespVo", description = "销售询价单产品列表查询返参")
public class InqSaleInquiryProductPageRespVo extends InqSaleInquiryProductSpu implements Serializable {

    @ApiModelProperty("产品图片")
    private String pdMainPath;

    @ApiModelProperty("询价数量集合")
    private List<InqSaleInquiryPdCountRespVo> inquiryPdCountList;

    @ApiModelProperty("报价产品集合")
    private List<InqSaleInquiryProductQuotationRespVo> procutQuotationList;

    @ApiModelProperty("推荐产品集合")
    private List<InqSaleInquiryRecommendRespVo> recommendQuotationList;

    @ApiModelProperty("产品图片")
    private BizFileResp pdImg;

    @ApiModelProperty("客户图片")
    private BizFileResp customerImg;

    @ApiModelProperty("产品附件")
    private List<BizFileResp> attachmentFiles;
}
