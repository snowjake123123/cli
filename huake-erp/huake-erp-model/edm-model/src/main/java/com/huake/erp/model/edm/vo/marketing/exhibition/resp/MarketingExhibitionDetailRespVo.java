package com.huake.erp.model.edm.vo.marketing.exhibition.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 展会目录详情返参。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Data
@ApiModel("展会目录详情返参")
public class MarketingExhibitionDetailRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -6658404842806168789L;

    @ApiModelProperty("展会ID")
    private Long exhibitionId;

    @ApiModelProperty("展会名称")
    private String exhibitionName;

    @ApiModelProperty("展会状态")
    private Integer exhibitionStatus;

    @ApiModelProperty("展会状态名称")
    private String exhibitionStatusName;

    @ApiModelProperty("当前用户是否星标")
    private Boolean favoriteFlag;

    @ApiModelProperty("标签列表")
    private List<MarketingExhibitionTagRespVo> tags;

    @ApiModelProperty("展会简称")
    private String shortName;

    @ApiModelProperty("别名")
    private String aliasNames;

    @ApiModelProperty("英文名")
    private String englishName;

    @ApiModelProperty("类别列表")
    private List<MarketingExhibitionOptionRespVo> categories;

    @ApiModelProperty("频次")
    private MarketingExhibitionOptionRespVo frequency;

    @ApiModelProperty("数据来源")
    private Integer sourceType;

    @ApiModelProperty("数据来源名称")
    private String sourceTypeName;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("更新时间")
    private Date updateTime;

    @ApiModelProperty("官网")
    private String officialWebsite;

    @ApiModelProperty("展会简介")
    private String introduction;

    @ApiModelProperty("当前届次")
    private MarketingExhibitionSessionDetailRespVo selectedSession;

    @ApiModelProperty("版本")
    private Integer version;
}
