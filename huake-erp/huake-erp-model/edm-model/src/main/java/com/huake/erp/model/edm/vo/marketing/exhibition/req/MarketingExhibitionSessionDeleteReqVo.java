package com.huake.erp.model.edm.vo.marketing.exhibition.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 展会届次删除入参。
 *
 * @author 杨海生
 * @since 2026-07-22
 */
@Data
@ApiModel("展会届次删除入参")
public class MarketingExhibitionSessionDeleteReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -165047544277968021L;

    @ApiModelProperty("展会ID")
    private Long exhibitionId;

    @ApiModelProperty("届次ID")
    private Long sessionId;
}
