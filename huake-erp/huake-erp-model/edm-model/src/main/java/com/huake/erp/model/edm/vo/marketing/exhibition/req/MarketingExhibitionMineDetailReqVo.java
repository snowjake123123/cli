package com.huake.erp.model.edm.vo.marketing.exhibition.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 我的展会详情入参。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Data
@ApiModel("我的展会详情入参")
public class MarketingExhibitionMineDetailReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -2049216574560688979L;

    @ApiModelProperty("展会ID")
    private Long exhibitionId;

    @ApiModelProperty("届次ID")
    private Long sessionId;
}
