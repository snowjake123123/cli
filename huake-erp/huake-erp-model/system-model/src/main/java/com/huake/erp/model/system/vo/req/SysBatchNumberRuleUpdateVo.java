package com.huake.erp.model.system.vo.req;

import com.baomidou.mybatisplus.annotation.TableField;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;

/**
 * @author jiangzc
 * @since 2022-11-26
 */

@Getter
@Setter
@ToString
@ApiModel(value = "SysBatchNumberRuleUpdateVo", description = "SysBatchNumberRuleUpdateVo对象")
public class SysBatchNumberRuleUpdateVo {

    @ApiModelProperty("批号规则id")
    @NotNull(message = "{NotNull.SysBatchNumberRuleUpdateVo.batchId}")
    private Long batchId;

    /**
     * 段落
     */
    @ApiModelProperty("段落")
    private Integer section;

    /**
     * 分隔符
     */
    @ApiModelProperty("分隔符")
    @TableField(value = "delimiter_character")
    private String delimiterCharacter;

    /**
     * 备注
     */
    @ApiModelProperty("备注")
    private String remarks;

    /**
     * 分段1类型
     */
    @ApiModelProperty("分段1类型")
    private String sectionOneType;

    /**
     * 分段1值
     */
    @ApiModelProperty("分段1值")
    private String sectionOneValue;

    /**
     * 分段2类型
     */
    @ApiModelProperty("分段2类型")
    private String sectionTwoType;

    /**
     * 分段2值
     */
    @ApiModelProperty("分段2值")
    private String sectionTwoValue;

    /**
     * 分段3类型
     */
    @ApiModelProperty("分段3类型")
    private String sectionThreeType;

    /**
     * 分段3值
     */
    @ApiModelProperty("分段3值")
    private String sectionThreeValue;

    /**
     * 分段4类型
     */
    @ApiModelProperty("分段4类型")
    private String sectionFourType;

    /**
     * 分段4值
     */
    @ApiModelProperty("分段4值")
    private String sectionFourValue;

    /**
     * 编码规则预览值
     */
    @ApiModelProperty("编码规则预览值")
    private String codePreview;
}
