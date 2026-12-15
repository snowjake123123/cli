package com.huake.erp.co.vo.req.report;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 工作报告中心-模板字段定义参数
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoWrTemplateFieldVo", description = "工作报告中心-模板字段定义参数")
public class CoWrTemplateFieldVo implements Serializable {

    @ApiModelProperty("字段ID")
    private Long fieldId;

    @ApiModelProperty("字段标识")
    private String fieldKey;

    @ApiModelProperty("字段名称（≤30；同模板内不可重复）")
    private String fieldLabel;

    @ApiModelProperty("字段类型 1富文本 2文本 3数值 4百分比 5日期 6图片 7评分")
    private Integer fieldType;

    @ApiModelProperty("是否必填 0否 1是")
    private Boolean requiredFlag;

    @ApiModelProperty("排序号")
    private Integer sortNo;

    @ApiModelProperty("选项JSON")
    private String optionsJson;

    @ApiModelProperty("单位（≤20）")
    private String unit;

    @ApiModelProperty("最大长度（文本/富文本）")
    private Integer maxLength;

    @ApiModelProperty("小数位（≤4）")
    private Integer decimalPlaces;

    @ApiModelProperty("评分上限")
    private Integer scoreMax;

    @ApiModelProperty("评分下限")
    private Integer scoreMin;

    @ApiModelProperty("百分比上限")
    private Integer percentMax;
}
