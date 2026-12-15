package com.huake.erp.model.edm.vo.marketing.exhibition.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 展会基础信息保存返参。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Data
@ApiModel("展会基础信息保存返参")
public class MarketingExhibitionSaveRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 9080345130326154292L;

    @ApiModelProperty("展会ID")
    private Long exhibitionId;

    @ApiModelProperty("版本")
    private Integer version;

    @ApiModelProperty("重复标识")
    private Boolean duplicateFlag;
}
