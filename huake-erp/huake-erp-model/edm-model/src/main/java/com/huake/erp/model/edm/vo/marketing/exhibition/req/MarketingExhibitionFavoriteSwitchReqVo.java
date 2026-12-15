package com.huake.erp.model.edm.vo.marketing.exhibition.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 展会星标切换入参。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Data
@ApiModel("展会星标切换入参")
public class MarketingExhibitionFavoriteSwitchReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -3047159884823288207L;

    @ApiModelProperty("展会ID")
    private Long exhibitionId;

    @ApiModelProperty("星标标识")
    private Boolean favoriteFlag;
}
