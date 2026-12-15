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

import javax.validation.constraints.NotBlank;
import java.io.Serial;
import java.io.Serializable;

/**
 * 绩效方案评估标准关联信息表
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-10-18
 */
@Getter
@Setter
@ToString
@TableName("perf_scheme_evaluative_criteria")
@ApiModel("绩效方案评估标准关联信息表")
public class PerfSchemeEvaluativeCriteria implements Serializable {

    @Serial
    private static final long serialVersionUID = -211075729028816605L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键")
    private Long id;

    @TableField("scheme_id")
    @ApiModelProperty("方案id")
    private Long schemeId;

    @TableField("content_id")
    @ApiModelProperty("方案内容id")
    private Long contentId;

    @NotBlank(message = "{NotBlank.PerfSchemeEvaluativeCriteria.criterion}")
    @TableField("criterion")
    @ApiModelProperty("评估标准")
    private String criterion;

}
