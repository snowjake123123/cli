package com.huake.erp.model.edm.vo.marketing.exhibition.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 展会标签保存明细入参。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Data
@ApiModel("展会标签保存明细入参")
public class MarketingExhibitionTagSaveItemReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 7921494363578669320L;

    @ApiModelProperty("标签ID，编辑必填")
    private Long tagId;

    @ApiModelProperty("标签名称")
    private String tagName;

    @ApiModelProperty("标签颜色")
    private String color;
}
