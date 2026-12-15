package com.huake.erp.co.vo.resp.report;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 工作报告中心-模板字段展示数据
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoWrTemplateFieldRespVo", description = "工作报告中心-模板字段展示数据")
public class CoWrTemplateFieldRespVo implements Serializable {

    @ApiModelProperty("字段ID")
    private Long fieldId;

    @ApiModelProperty("字段标识")
    private String fieldKey;

    @ApiModelProperty("字段名称")
    private String fieldLabel;

    @ApiModelProperty("字段类型")
    private Integer fieldType;

    @ApiModelProperty("字段类型名称")
    private String fieldTypeName;

    @ApiModelProperty("是否必填 0否 1是")
    private Boolean requiredFlag;

    @ApiModelProperty("排序号")
    private Integer sortNo;

    @ApiModelProperty("选项JSON")
    private String optionsJson;

    @ApiModelProperty("单位")
    private String unit;

    @ApiModelProperty("最大长度")
    private Integer maxLength;

    @ApiModelProperty("校验/展示格式说明")
    private String supportFormat;

    @ApiModelProperty("小数位")
    private Integer decimalPlaces;

    @ApiModelProperty("评分上限")
    private Integer scoreMax;

    @ApiModelProperty("评分下限")
    private Integer scoreMin;

    @ApiModelProperty("百分比上限")
    private Integer percentMax;
}
