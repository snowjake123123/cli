package com.huake.erp.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.huake.erp.hr.vo.req.rule.PerfExaminationRuleData;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 考核规则快照表
 *
 * @author heyangyang
 * @since 2024-08-20
 */
@Getter
@Setter
@TableName(value = "perf_examination_rule_snapshot", autoResultMap = true)
@ApiModel(value = "PerfExaminationRuleSnapshot对象", description = "考核规则快照表")
public class PerfExaminationRuleSnapshot implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 考核规则id
     */
    @ApiModelProperty(value = "考核规则id")
    @TableId(value = "rule_snapshot_id", type = IdType.ASSIGN_ID)
    private Long ruleSnapshotId;

    /**
     * 规则数据
     */
    @ApiModelProperty(value = "规则数据")
    @TableField(value = "rule_data", typeHandler = JacksonTypeHandler.class)
    private PerfExaminationRuleData ruleData;

}
