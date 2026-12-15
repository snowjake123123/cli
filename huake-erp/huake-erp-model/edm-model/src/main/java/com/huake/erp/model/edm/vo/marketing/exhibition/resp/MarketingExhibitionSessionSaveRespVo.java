package com.huake.erp.model.edm.vo.marketing.exhibition.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 展会届次保存返参。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Data
@ApiModel("展会届次保存返参")
public class MarketingExhibitionSessionSaveRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 2487304888618548408L;

    @ApiModelProperty("届次ID")
    private Long sessionId;

    @ApiModelProperty("展会ID")
    private Long exhibitionId;

    @ApiModelProperty("届次版本")
    private Integer version;

    @ApiModelProperty("展会版本")
    private Integer exhibitionVersion;
}
