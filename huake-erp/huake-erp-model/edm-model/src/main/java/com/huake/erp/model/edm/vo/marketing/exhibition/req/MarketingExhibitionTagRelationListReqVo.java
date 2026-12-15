package com.huake.erp.model.edm.vo.marketing.exhibition.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 展会标签关系列表入参。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Data
@ApiModel("展会标签关系列表入参")
public class MarketingExhibitionTagRelationListReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 6779891268603496388L;

    @ApiModelProperty("展会ID")
    private Long exhibitionId;

    @ApiModelProperty("标签名称关键字")
    private String keyword;
}
