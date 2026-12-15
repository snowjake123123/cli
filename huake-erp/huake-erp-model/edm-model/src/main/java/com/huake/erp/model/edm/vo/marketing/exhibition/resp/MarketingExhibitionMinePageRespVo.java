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
 * 我的展会分页返参。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Data
@ApiModel("我的展会分页返参")
public class MarketingExhibitionMinePageRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 4712130613516395800L;

    @ApiModelProperty("展会ID")
    private Long exhibitionId;

    @ApiModelProperty("最新届次ID")
    private Long latestSessionId;

    @ApiModelProperty("最新届次名称")
    private String latestSessionName;

    @ApiModelProperty("最新届次年份")
    private Integer latestSessionYear;

    @ApiModelProperty("最新届次届数")
    private String latestSessionNo;

    @ApiModelProperty("最新届次季节名称")
    private String latestSessionSeasonName;

    @ApiModelProperty("最新届次期数名称")
    private String latestSessionPeriodName;

    @ApiModelProperty("展会名称")
    private String exhibitionName;

    @ApiModelProperty("展会简称")
    private String shortName;

    @ApiModelProperty("英文名")
    private String englishName;

    @ApiModelProperty("类别列表")
    private List<MarketingExhibitionOptionRespVo> categories;

    @ApiModelProperty("频次")
    private MarketingExhibitionOptionRespVo frequency;

    @ApiModelProperty("展会状态")
    private Integer exhibitionStatus;

    @ApiModelProperty("展会状态名称")
    private String exhibitionStatusName;

    @ApiModelProperty("当前用户是否星标")
    private Boolean favoriteFlag;

    @ApiModelProperty("标签列表")
    private List<MarketingExhibitionTagRespVo> tags;

    @ApiModelProperty("数据来源")
    private Integer sourceType;

    @ApiModelProperty("数据来源名称")
    private String sourceName;

    @ApiModelProperty(value = "当前选中届次ID", hidden = true)
    private Long selectedSessionId;

    @ApiModelProperty(value = "更新时间", hidden = true)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date updateTime;

    @ApiModelProperty(value = "版本", hidden = true)
    private Integer version;

    @ApiModelProperty("最新届次所属国家名称")
    private String countryName;

    @ApiModelProperty("最新届次所属省份或所在州名称")
    private String provinceName;

    @ApiModelProperty("最新届次所在城市名称")
    private String cityName;
}
