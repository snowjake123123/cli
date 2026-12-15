package com.huake.erp.model.edm.vo.marketing.exhibition.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 展会标签保存返参。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Data
@ApiModel("展会标签保存返参")
public class MarketingExhibitionTagSaveRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -3301413715894861302L;

    @ApiModelProperty("已保存标签")
    private List<MarketingExhibitionTagRespVo> savedTags;

    @ApiModelProperty("删除数量")
    private Integer deletedCount;

    @ApiModelProperty("已使用删除项")
    private List<MarketingExhibitionTagDeleteCheckItemRespVo> usedDeleteItems;
}
