package com.huake.erp.business.vo.resp.inq;

import com.huake.erp.business.entity.inq.InqPurInquiryProductSpuRecommend;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * 推荐产品返回数据
 *
 * @author heyangyang
 * @since 2026-01-15
 */

@Getter
@Setter
public class InqSaleInquiryRecommendRespVo extends InqPurInquiryProductSpuRecommend implements Serializable {

    @ApiModelProperty("报价产品集合")
    private List<InqSaleInquiryProductQuotationRespVo> procutQuotationList;


    @ApiModelProperty("产品图片")
    private String pdMainPath;

}
