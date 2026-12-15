package com.huake.erp.hr.vo.req.rule;

import com.baomidou.mybatisplus.annotation.TableField;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 绩效设置基础规则设置
 *
 * @author heyangyang
 * @since 2024-08-05
 */
@Setter
@Getter
@ToString
public class AssessmentRuleSetting implements Serializable {

    @Serial
    private static final long serialVersionUID = -5256711562701844542L;

    /**
     * 考核规则类型 0 按权重  1 按分值
     */
    @ApiModelProperty(value = "考核规则类型 0 按权重  1 按分值")
    @TableField("rule_type")
    private Integer ruleType;

    /**
     * 是否允许大于100分
     */
    @ApiModelProperty(value = "是否允许大于100分")
    @TableField("is_greater_than_one_hundred")
    private Boolean greaterThanOneHundred;

}
