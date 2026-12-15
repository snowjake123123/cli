package com.huake.erp.co.entity.report;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;

/**
 * 工作报告中心-模板字段定义
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@TableName("co_wr_template_field")
@ApiModel(value = "CoWrTemplateField对象", description = "工作报告中心-模板字段定义")
@Setter
@Getter
public class CoWrTemplateField extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 字段ID
     */
    @TableId(value = "field_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("字段ID")
    private Long fieldId;

    /**
     * 模板ID
     */
    @ApiModelProperty("模板ID")
    private Long templateId;

    /**
     * 组织ID
     */
    @ApiModelProperty("组织ID")
    private Long orgId;

    /**
     * 所属模板版本
     */
    @ApiModelProperty("所属模板版本")
    private Integer version;

    /**
     * 字段标识
     */
    @ApiModelProperty("字段标识")
    private String fieldKey;

    /**
     * 字段名称（≤30；同模板内不可重复）
     */
    @ApiModelProperty("字段名称")
    private String fieldLabel;

    /**
     * 字段类型：1富文本 2文本 3数值 4百分比 5日期 6图片 7评分
     */
    @ApiModelProperty("字段类型 1富文本 2文本 3数值 4百分比 5日期 6图片 7评分")
    private Integer fieldType;

    /**
     * 是否必填：0否 1是
     */
    @TableField("required_flag")
    @ApiModelProperty("是否必填 0否 1是")
    private Boolean requiredFlag;

    /**
     * 排序号
     */
    @ApiModelProperty("排序号")
    private Integer sortNo;

    /**
     * 选项JSON（单选/多选存量兼容）
     */
    @ApiModelProperty("选项JSON")
    private String optionsJson;

    /**
     * 单位（≤20）
     */
    @ApiModelProperty("单位")
    private String unit;

    /**
     * 最大长度（文本/富文本）
     */
    @ApiModelProperty("最大长度")
    private Integer maxLength;

    /**
     * 小数位（≤4）
     */
    @ApiModelProperty("小数位")
    private Integer decimalPlaces;

    /**
     * 评分上限
     */
    @ApiModelProperty("评分上限")
    private Integer scoreMax;

    /**
     * 评分下限
     */
    @ApiModelProperty("评分下限")
    private Integer scoreMin;

    /**
     * 百分比上限
     */
    @ApiModelProperty("百分比上限")
    private Integer percentMax;
}
