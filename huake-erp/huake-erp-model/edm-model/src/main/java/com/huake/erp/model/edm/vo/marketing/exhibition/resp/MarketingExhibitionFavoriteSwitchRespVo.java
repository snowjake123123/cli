package com.huake.erp.model.edm.vo.marketing.exhibition.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 展会星标切换返参。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Data
@ApiModel("展会星标切换返参")
public class MarketingExhibitionFavoriteSwitchRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 4608202865193726434L;

    @ApiModelProperty("展会ID")
    private Long exhibitionId;

    @ApiModelProperty("星标标识")
    private Boolean favoriteFlag;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("星标时间")
    private Date favoriteTime;
}
