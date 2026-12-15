package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * @author jiangzc
 * @since 2022-11-25
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName(value = "sys_batch_number_rule")
@ApiModel(value = "SysBatchNumberRule", description = "批号规则实体")
public class SysBatchNumberRule extends BaseModel {


    private static final long serialVersionUID = -7207301338622024078L;
    /**
     * 编码规则主键id
     */
    @ApiModelProperty("编码规则主键id")
    @TableId(value = "batch_id", type = IdType.ASSIGN_ID)
    private Long batchId;

    /**
     * 备注
     */
    @ApiModelProperty("备注")
    @TableField(value = "remarks")
    private String remarks;

    /**
     * 段落
     */
    @ApiModelProperty("段落")
    @TableField(value = "section")
    private Integer section;

    /**
     * 分隔符
     */
    @ApiModelProperty("分隔符")
    @TableField(value = "delimiter_character")
    private String delimiterCharacter;

    /**
     * 分段1类型
     */
    @ApiModelProperty("分段1类型")
    @TableField(value = "section_one_type")
    private String sectionOneType;

    /**
     * 分段1值
     */
    @ApiModelProperty("分段1值")
    @TableField(value = "section_one_value")
    private String sectionOneValue;


    /**
     * 分段2类型
     */
    @ApiModelProperty("分段2类型")
    @TableField(value = "section_two_type")
    private String sectionTwoType;

    /**
     * 分段2值
     */
    @ApiModelProperty("分段2值")
    @TableField(value = "section_two_value")
    private String sectionTwoValue;

    /**
     * 分段3类型
     */
    @ApiModelProperty("分段3类型")
    @TableField(value = "section_three_type")
    private String sectionThreeType;

    /**
     * 分段3值
     */
    @ApiModelProperty("分段3值")
    @TableField(value = "section_three_value")
    private String sectionThreeValue;

    /**
     * 分段4类型
     */
    @ApiModelProperty("分段4类型")
    @TableField(value = "section_four_type")
    private String sectionFourType;

    /**
     * 分段4值
     */
    @ApiModelProperty("分段4值")
    @TableField(value = "section_four_value")
    private String sectionFourValue;

    /**
     * 编码规则预览值
     */
    @ApiModelProperty("编码规则预览值")
    @TableField(value = "code_preview")
    private String codePreview;

    /**
     * 编码规则状态 0启用 1禁用
     */
    @ApiModelProperty("编码规则状态")
    @TableField(value = "code_status")
    private Integer codeStatus;

}
