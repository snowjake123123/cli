package com.huake.erp.model.edm.vo.marketing.exhibition.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 展会标签删除检查返参。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Data
@ApiModel("展会标签删除检查返参")
public class MarketingExhibitionTagDeleteCheckRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 517882189440874041L;

    @ApiModelProperty("检查明细")
    private List<MarketingExhibitionTagDeleteCheckItemRespVo> items;

    @ApiModelProperty("是否存在已使用标签")
    private Boolean hasUsed;
}
