package com.huake.erp.model.edm.vo.marketing.exhibition.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 展会漏斗返参。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Data
@ApiModel("展会漏斗返参")
public class MarketingExhibitionFunnelRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -6231735430756433111L;

    @ApiModelProperty("候选值ID")
    private Long valueId;

    @ApiModelProperty("候选值名称")
    private String valueName;
}
