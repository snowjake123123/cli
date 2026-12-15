package com.huake.erp.hr.entity.scheme;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 绩效方案基本信息实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-08-06
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("perf_scheme_base")
@ApiModel("绩效方案基本信息实体类")
public class PerfSchemeBase extends BaseModel {

    @Serial
    private static final long serialVersionUID = -8554764576597665581L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("方案id")
    private Long id;

    @TableField("code")
    @ApiModelProperty("方案编号")
    private String code;

    @TableField("status")
    @ApiModelProperty("方案状态")
    private Integer status;

    @TableField("name")
    @ApiModelProperty("方案名称")
    private String name;

    @TableField("type")
    @ApiModelProperty("考核类型")
    private Integer type;

    @TableField("instance_id")
    @ApiModelProperty("流程id")
    private Long instanceId;

    @TableField("flow_status")
    @ApiModelProperty("审批状态")
    private Integer flowStatus;

    @TableField("cycle_type")
    @ApiModelProperty("考核周期类型 0 月度 1 第一季度 2 第二季度 3 第三季度 4 第四季度 5 年度")
    private Integer cycleType;

    @TableField(value = "cycle_time", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("考核周期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date cycleTime;

    @TableField("cycle_time_str")
    @ApiModelProperty("格式化后的考核周期")
    private String cycleTimeStr;

    @TableField(value = "evaluate_time", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("评估时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date evaluateTime;

    @TableField("evaluation_period")
    @ApiModelProperty("评估期限（新增时保存设置中信息）")
    private Integer evaluationPeriod;

    @TableField("rule_value")
    @ApiModelProperty("总权重/分值")
    private BigDecimal ruleValue;

    @TableField("rule_value_type")
    @ApiModelProperty("总权重/分值类型")
    private Integer ruleValueType;

    @TableField("is_late")
    @ApiModelProperty("提交时间是否晚于截止时间(评估时间-系统的设置的自然日)")
    private Boolean late;

    @TableField("deduction_score")
    @ApiModelProperty("考核方案逾期提交扣减(分)")
    private BigDecimal deductionScore;

    @TableField("org_id")
    @ApiModelProperty("组织id")
    private Long orgId;

    @TableField("create_name")
    @ApiModelProperty("创建人姓名")
    private String createName;

    @TableField("is_distribute")
    @ApiModelProperty("是否分发")
    private Boolean distribute;

}
