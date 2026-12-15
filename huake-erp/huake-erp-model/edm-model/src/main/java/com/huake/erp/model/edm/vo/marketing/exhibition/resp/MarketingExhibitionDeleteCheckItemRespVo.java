package com.huake.erp.model.edm.vo.marketing.exhibition.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 展会删除检查明细返参。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Data
@ApiModel("展会删除检查明细返参")
public class MarketingExhibitionDeleteCheckItemRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 6268490580798978365L;

    @ApiModelProperty("展会ID")
    private Long exhibitionId;

    @ApiModelProperty("展会名称")
    private String exhibitionName;

    @ApiModelProperty("是否允许删除")
    private Boolean allowDelete;

    @ApiModelProperty("错误码")
    private Integer errorCode;

    @ApiModelProperty("错误消息")
    private String errorMsg;

    @ApiModelProperty("关注数")
    private Long favoriteCount;

    @ApiModelProperty("参展计划数")
    private Long planCount;
}
