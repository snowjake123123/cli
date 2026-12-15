package com.huake.erp.model.edm.vo.marketing.exhibition.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 展会标签返参。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Data
@ApiModel("展会标签返参")
public class MarketingExhibitionTagRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -3079973575770615053L;

    @ApiModelProperty(value = "展会ID", hidden = true)
    private Long exhibitionId;

    @ApiModelProperty("标签ID")
    private Long tagId;

    @ApiModelProperty("标签名称")
    private String tagName;

    @ApiModelProperty("标签颜色")
    private String color;

    @ApiModelProperty("系统标识：0否 1是")
    private Integer systemFlag;

    @ApiModelProperty("是否已选择")
    private Boolean selectedFlag;
}
