package com.huake.erp.business.vo.resp.inq;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.ToString;

/**
 * 采购推荐产品响应
 *
 * @author kimi
 * @since 2026-01-07
 **/
@Data
@ToString(callSuper = true)
@ApiModel(value = "InqPurInquiryProductSpuRecommendDetailRespVO", description = "采购推荐产品响应")
public class InqPurInquiryProductSpuRecommendDetailRespVO extends InqPurInquiryProductSpuBaseVo {

    @ApiModelProperty(value = "主键id")
    private Long id;
    
    @ApiModelProperty(value = "采购/销售询价单id")
    private Long inquiryId;

    @ApiModelProperty(value = "原始推荐产品id（销售询价推荐产品关联采购询价单推荐产品）")
    private Long originalId;

    @ApiModelProperty(value = "是否报价（0：未报价，1：已报价）")
    private Integer isQuoted;

    @Override
    public Long getId() {
        return id;
    }
}
