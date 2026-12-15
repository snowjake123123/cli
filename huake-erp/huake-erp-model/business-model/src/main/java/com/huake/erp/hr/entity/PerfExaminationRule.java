package com.huake.erp.hr.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.huake.erp.hr.vo.req.rule.PerfExaminationRuleData;
import com.huake.erp.model.base.vo.BaseVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;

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
@TableName(value = "perf_examination_rule", autoResultMap = true)
@ApiModel(value = "PerfExaminationRule对象", description = "考核规则表")
public class PerfExaminationRule extends BaseVo {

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

    /**
     * 组织id
     */
    @ApiModelProperty(value = "组织id")
    @TableField("org_id")
    private Long orgId;

    /**
     * 更新人
     */
    @ApiModelProperty(value = "更新人")
    @TableField("update_by")
    private Long updateBy;

    /**
     * 更新时间
     */
    @ApiModelProperty(value = "更新时间")
    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private Date updateTime;


}
