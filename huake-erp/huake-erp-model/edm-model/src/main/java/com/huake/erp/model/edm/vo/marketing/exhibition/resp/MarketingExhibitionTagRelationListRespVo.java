package com.huake.erp.model.edm.vo.marketing.exhibition.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 展会标签关系列表返参。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Data
@ApiModel("展会标签关系列表返参")
public class MarketingExhibitionTagRelationListRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 2196233629958694576L;

    @ApiModelProperty("展会ID")
    private Long exhibitionId;

    @ApiModelProperty("当前组织已关联标签ID")
    private List<Long> selectedTagIds;

    @ApiModelProperty("可选标签列表")
    private List<MarketingExhibitionTagRelationItemRespVo> tags;
}
