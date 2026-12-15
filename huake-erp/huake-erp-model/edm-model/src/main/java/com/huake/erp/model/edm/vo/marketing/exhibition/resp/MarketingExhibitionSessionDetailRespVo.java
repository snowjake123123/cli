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
 * 展会届次详情返参。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Data
@ApiModel(value = "MarketingExhibitionSessionDetailRespVo", description = "展会届次详情返参")
public class MarketingExhibitionSessionDetailRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -5254607625616629806L;

    @ApiModelProperty("届次ID")
    private Long sessionId;

    @ApiModelProperty("展会ID")
    private Long exhibitionId;

    @ApiModelProperty("展会名称")
    private String exhibitionName;

    @ApiModelProperty("届数")
    private String sessionNo;

    @ApiModelProperty("年份")
    private Integer year;

    @ApiModelProperty("季节")
    private Integer season;

    @ApiModelProperty("期数选项ID")
    private Long periodOptionId;

    @ApiModelProperty("期数名称")
    private String periodName;

    @ApiModelProperty("届次展示名称")
    private String sessionName;

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("开始时间")
    private Date startTime;

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("结束时间")
    private Date endTime;

    /**
     * 所属国家
     */
    @ApiModelProperty("所属国家 id")
    private Long countryId;

    /**
     * 所属国家
     */
    @ApiModelProperty("所属国家名称")
    private String countryName;

    /**
     * 所属国家英文名称
     */
    @ApiModelProperty("所属国家英文名称")
    private String countryNameEn;

    /**
     * 所属省份|所在州
     */
    @ApiModelProperty("所属省份|所在州 id")
    private Long provinceId;

    /**
     * 所属省份|所在州 名称
     */
    @ApiModelProperty("所属省份|所在州 名称")
    private String provinceName;

    /**
     * 所属省份|所在州英文名称
     */
    @ApiModelProperty("所属省份|所在州英文名称")
    private String provinceNameEn;

    /**
     * 所在城市
     */
    @ApiModelProperty("所在城市 id")
    private Long cityId;

    /**
     * 所在城市
     */
    @ApiModelProperty("所在城市 名称")
    private String cityName;

    /**
     * 所在城市英文名称
     */
    @ApiModelProperty("所在城市英文名称")
    private String cityNameEn;

    @ApiModelProperty("展馆")
    private String venue;

    @ApiModelProperty("详细地址")
    private String address;

    @ApiModelProperty("主办方列表")
    private List<MarketingExhibitionSessionPartnerRespVo> organizers;

    @ApiModelProperty("承办方列表")
    private List<MarketingExhibitionSessionPartnerRespVo> undertakers;

    @ApiModelProperty("版本")
    private Integer version;
}
