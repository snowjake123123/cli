package com.huake.erp.model.edm.vo.marketing.exhibition.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 展会基础信息保存入参。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Data
@ApiModel("展会基础信息保存入参")
public class MarketingExhibitionSaveReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -4452686983225823321L;

    @ApiModelProperty("展会ID，编辑必填")
    private Long exhibitionId;

    @ApiModelProperty("版本，编辑必填")
    private Integer version;

    @ApiModelProperty("展会名称")
    private String exhibitionName;

    @ApiModelProperty("展会简称")
    private String shortName;

    @ApiModelProperty("别名，英文逗号分隔")
    private String aliasNames;

    @ApiModelProperty("英文名")
    private String englishName;

    @ApiModelProperty("展会类别选项ID集合")
    private List<Long> categoryOptionIds;

    @ApiModelProperty("频次选项ID")
    private Long frequencyOptionId;

    @ApiModelProperty("官网")
    private String officialWebsite;

    @ApiModelProperty("展会简介")
    private String introduction;
}
