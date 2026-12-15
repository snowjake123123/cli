package com.huake.erp.business.vo.resp.inq;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 卡片数据获取
 *
 * @author heyangyang
 * @since 2026-01-12
 */

@Getter
@Setter
public class InqSaleInquiryProductNumberDataRespVo implements Serializable {

    @ApiModelProperty(value = "询价单产品id")
    private Long inquiryProductId;

    @ApiModelProperty(value = "报价信息是否报价（0：未报价，1：已报价，2：已失效）")
    private Integer isQuoted;

    @ApiModelProperty(value = "推荐产品是否报价（0：未报价，1：已报价，2：已失效）")
    private Integer recommendProductIsQuoted;

    @ApiModelProperty(value = "是否已询价（0：未询价，1：已询价）")
    private Boolean isInquired;

    @ApiModelProperty(value = "推荐产品id")
    private Long recommendProductId;
}
