package com.huake.erp.model.edm.vo.marketing.exhibition.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 展会下拉分页返参。
 *
 * @author 杨海生
 * @since 2026-07-09
 */
@Data
@ApiModel("展会下拉分页返参")
public class MarketingExhibitionSelectRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 6926498871867670313L;

    @ApiModelProperty("展会ID")
    private Long exhibitionId;

    @ApiModelProperty("展会名称")
    private String exhibitionName;
}
