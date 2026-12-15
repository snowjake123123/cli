package com.huake.erp.hr.entity.scheme;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 方案内容信息实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-08-06
 */
@Getter
@Setter
@ToString
@TableName("perf_scheme_content")
@ApiModel("方案内容信息实体类")
public class PerfSchemeContent implements Serializable {
    @Serial
    private static final long serialVersionUID = 4464361169133381809L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long id;

    @TableField("scheme_id")
    @ApiModelProperty("方案id")
    private Long schemeId;

    @NotNull(message = "{NotNull.PerfSchemeContent.type}")
    @TableField("type")
    @ApiModelProperty("内容类型")
    private Integer type;

    @NotBlank(message = "{NotBlank.PerfSchemeContent.item}")
    @TableField("item")
    @ApiModelProperty("考核项目")
    private String item;

    @NotNull(message = "{NotNull.PerfSchemeContent.ruleValue}")
    @TableField("rule_value")
    @ApiModelProperty("权重/分值")
    private BigDecimal ruleValue;

    @NotNull(message = "{NotNull.PerfSchemeContent.property}")
    @TableField("property")
    @ApiModelProperty("指标性质")
    private Integer property;

    @Valid
    @TableField(exist = false)
    @ApiModelProperty("评估标准")
    private List<PerfSchemeEvaluativeCriteria> evaluativeCriteria;

    @TableField("by_law")
    @ApiModelProperty("考核细则")
    private String byLaw;

    @TableField("appraisal_notes")
    @ApiModelProperty("评估说明")
    private String appraisalNotes;

    @ApiModelProperty("排序")
    private Integer sort;

}
