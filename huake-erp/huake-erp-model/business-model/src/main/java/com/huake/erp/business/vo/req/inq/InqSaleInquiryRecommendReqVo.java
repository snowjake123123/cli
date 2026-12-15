package com.huake.erp.business.vo.req.inq;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 推荐产品
 *
 * @author heyangyang
 * @since 2026-05-13
 */

@Getter
@Setter
@ToString
@ApiModel(value = "InqSaleInquiryRecommendReqVo", description = "销售询价产品推荐请求VO")
public class InqSaleInquiryRecommendReqVo implements Serializable {

    /**
     * 当前推荐卡主键，必须属于请求普通卡。
     */
    @ApiModelProperty("推荐卡主键")
    private Long id;

    /**
     * 推荐卡下的销售成交单价变更；沿用既有JSON字段名。
     */
    @ApiModelProperty("推荐卡报价集合")
    private List<InqSaleInquiryProductQuotationReqVo> procutQuotationList;

}
