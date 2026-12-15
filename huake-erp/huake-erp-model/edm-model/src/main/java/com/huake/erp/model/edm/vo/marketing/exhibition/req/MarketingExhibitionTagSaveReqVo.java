package com.huake.erp.model.edm.vo.marketing.exhibition.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 展会标签批量保存入参。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Data
@ApiModel("展会标签批量保存入参")
public class MarketingExhibitionTagSaveReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 2621496989847977127L;

    @ApiModelProperty("待新增或编辑的标签")
    private List<MarketingExhibitionTagSaveItemReqVo> tags;

    @ApiModelProperty("待删除标签ID集合")
    private List<Long> deleteTagIds;
}
