package com.huake.erp.hr.entity;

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

import java.io.Serial;
import java.util.Date;

/**
 * 面谈自动生成记录表（幂等审计）
 *
 * @author 杨海生
 * @since 2026-09-05
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName("hr_talk_generate_record")
@ApiModel(value = "HrTalkGenerateRecord对象", description = "面谈自动生成记录表")
public class HrTalkGenerateRecord extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    /**
     * 规则id
     */
    @TableField("rule_id")
    @ApiModelProperty("规则id")
    private Long ruleId;

    /**
     * 触发申请单id（幂等键成员）
     */
    @TableField("apply_id")
    @ApiModelProperty("触发申请单id(幂等键成员)")
    private String applyId;

    /**
     * 员工档案id（入职申请档案未生成时为空）
     */
    @TableField("employee_id")
    @ApiModelProperty("员工档案id(入职申请档案未生成时为空)")
    private Long employeeId;

    /**
     * 员工姓名冗余
     */
    @TableField("employee_name")
    @ApiModelProperty("员工姓名冗余")
    private String employeeName;

    /**
     * 业务触发日期：入职为本次审批完成档案处理日期，其余为提交成功日期。
     */
    @TableField("base_date")
    @ApiModelProperty("面谈业务触发日期")
    private Date baseDate;

    /**
     * 本次业务触发时刻，上海时区、精确到秒；兼容列名submit_time，入职存审批完成档案处理时间。
     */
    @TableField("submit_time")
    @ApiModelProperty("本次面谈业务触发时刻")
    private Date submitTime;

    /**
     * 判定结果：1 已生成，2 已有同场景未完成自动任务，3 已有同场景未完成手动任务，
     * 4 无主谈人，5 无档案，6 无有效部门，7 范围不匹配，8 双方同一人，9 已消耗生成机会；同一规则与申请的同次提交最多尝试一次。
     */
    @TableField("result")
    @ApiModelProperty("判定结果: 1 已生成 2 未完成自动任务阻断 3 未完成手动任务阻断 4 无主谈人 5 无档案 6 无有效部门 7 范围不匹配 8 双方同人 9 已消耗生成机会")
    private Integer result;

    /**
     * 本次提交成功生成关联任务id（仅result=1，其他提交不覆盖该记录）
     */
    @TableField("task_id")
    @ApiModelProperty("生成时关联任务id(仅result=1)")
    private Long taskId;

    /**
     * 组织id
     */
    @TableField("org_id")
    @ApiModelProperty("组织ID")
    private Long orgId;
}
