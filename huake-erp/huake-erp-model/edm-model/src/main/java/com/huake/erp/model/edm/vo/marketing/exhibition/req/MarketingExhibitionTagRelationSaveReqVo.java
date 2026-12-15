package com.huake.erp.model.edm.vo.marketing.exhibition.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 展会标签关系保存入参。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Data
@ApiModel("展会标签关系保存入参")
public class MarketingExhibitionTagRelationSaveReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 8674333992806090736L;

    @ApiModelProperty("展会ID")
    private Long exhibitionId;

    @ApiModelProperty("当前组织标签ID集合")
    private List<Long> tagIds;
}
