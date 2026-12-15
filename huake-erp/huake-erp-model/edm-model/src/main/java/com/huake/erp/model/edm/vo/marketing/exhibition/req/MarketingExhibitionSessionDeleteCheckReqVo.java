package com.huake.erp.model.edm.vo.marketing.exhibition.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 展会届次删除校验入参。
 *
 * @author 杨海生
 * @since 2026-07-17
 */
@Data
@ApiModel("展会届次删除校验入参")
public class MarketingExhibitionSessionDeleteCheckReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -1799914779364105785L;

    @ApiModelProperty("展会ID")
    private Long exhibitionId;

    @ApiModelProperty("届次ID")
    private Long sessionId;
}
