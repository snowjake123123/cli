package com.huake.erp.hr.vo.req.scheme;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 绩效方案详细信息实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-08-06
 */
@Getter
@Setter
@ToString
@ApiModel("绩效方案基本信息实体类")
public class PerfSchemeBaseVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 7128890549604968701L;

    @ApiModelProperty("方案编号")
    private String code;

    @ApiModelProperty("方案状态")
    private Integer status;

    @NotBlank(message = "{NotBlank.PerfSchemeBaseVo.name}")
    @ApiModelProperty("方案名称")
    private String name;

    @NotNull(message = "{NotNull.PerfSchemeBaseVo.type}")
    @ApiModelProperty("考核类型")
    private Integer type;

    @ApiModelProperty("流程id")
    private Long instanceId;

    @ApiModelProperty("审批状态")
    private Integer flowStatus;

    @NotNull(message = "{NotNull.PerfSchemeBaseVo.cycleType}")
    @ApiModelProperty("考核周期类型 0 月度 1 第一季度 2 第二季度 3 第三季度 4 第四季度 5 年度")
    private Integer cycleType;

    @NotNull(message = "{NotNull.PerfSchemeBaseVo.cycleTime}")
    @ApiModelProperty("考核周期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date cycleTime;

    @ApiModelProperty("评估日期，写入时由后端根据考核周期确定")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date evaluateTime;

    @ApiModelProperty("评估期限（新增时保存设置中信息）")
    private Integer evaluationPeriod;

    @ApiModelProperty("总权重/分值类型")
    private Integer ruleValueType;

    @ApiModelProperty("总权重/分值")
    private BigDecimal ruleValue;

    @ApiModelProperty(value = "是否立即分发", hidden = true)
    private Boolean isImmediateDistribution = Boolean.FALSE;

    @ApiModelProperty("是否已分发")
    private Boolean distribute;

}
