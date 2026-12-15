package com.huake.erp.model.edm.vo.marketing.exhibition.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 展会标签删除检查明细返参。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Data
@ApiModel("展会标签删除检查明细返参")
public class MarketingExhibitionTagDeleteCheckItemRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -3943380726022980938L;

    @ApiModelProperty("标签ID")
    private Long tagId;

    @ApiModelProperty("标签名称")
    private String tagName;

    @ApiModelProperty("是否已使用")
    private Boolean usedFlag;

    @ApiModelProperty("使用数量")
    private Long usedCount;

    @ApiModelProperty("示例展会名称")
    private List<String> exampleExhibitionNames;
}
