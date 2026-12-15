package com.huake.erp.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.huake.erp.hr.vo.req.rule.PerfExaminationRuleData;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 考核规则表
 *
 * @author heyangyang
 * @since 2024-07-23
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
@TableName(value = "perf_examination_rule_default", autoResultMap = true)
@ApiModel(value = "PerfExaminationRuleDefault对象", description = "考核默认规则表")
public class PerfExaminationRuleDefault implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 考核规则id
     */
    @ApiModelProperty(value = "考核规则id")
    @TableId(value = "rule_id", type = IdType.ASSIGN_ID)
    private Long ruleId;

    /**
     * 考核规则内容
     */
    @ApiModelProperty(value = "考核规则内容")
    @TableField(value = "rule_data", typeHandler = JacksonTypeHandler.class)
    private PerfExaminationRuleData ruleData;


}
