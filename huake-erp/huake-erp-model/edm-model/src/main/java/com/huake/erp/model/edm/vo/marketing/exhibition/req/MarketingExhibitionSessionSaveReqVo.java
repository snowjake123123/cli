package com.huake.erp.model.edm.vo.marketing.exhibition.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 展会届次保存入参。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Data
@ApiModel("展会届次保存入参")
public class MarketingExhibitionSessionSaveReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 5370438204886638559L;

    @ApiModelProperty("届次ID，编辑必填")
    private Long sessionId;

    @ApiModelProperty("展会ID")
    private Long exhibitionId;

    @ApiModelProperty("版本，编辑必填")
    private Integer version;

    @ApiModelProperty("届数")
    private String sessionNo;

    @ApiModelProperty("年份")
    private Integer year;

    @ApiModelProperty("季节：1春季 2夏季 3秋季 4冬季")
    private Integer season;

    @ApiModelProperty("期数选项ID")
    private Long periodOptionId;

    @ApiModelProperty("期数名称")
    private String periodName;

    @ApiModelProperty("届次展示名称")
    private String sessionName;

    @ApiModelProperty("数据来源：1用户创建 2平台创建")
    private Integer sourceType;

    @ApiModelProperty("开始时间")
    private Date startTime;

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
    private List<MarketingExhibitionSessionPartnerReqVo> organizers;

    @ApiModelProperty("承办方列表")
    private List<MarketingExhibitionSessionPartnerReqVo> undertakers;
}
