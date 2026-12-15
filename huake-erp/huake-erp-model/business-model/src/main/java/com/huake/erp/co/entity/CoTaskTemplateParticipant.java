package com.huake.erp.co.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 任务模板参与部门关联表
 *
 * @author lw
 * @date 2024/10/29
 */
@Data
@TableName("co_task_template_participant")
@ApiModel(value = "CoTaskParticipantsDept对象", description = "任务参与部门关联表")
public class CoTaskTemplateParticipant implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("id")
    private Long id;

    /**
     * 任务模板id
     */
    @ApiModelProperty("任务模板id")
    private Long templateId;

    /**
     * 参与人id（员工/岗位/部门id）
     */
    @ApiModelProperty("参与人id（员工/岗位/部门id）")
    private Long userId;

    /**
     * 参与人/或者负责人名称
     */
    @ApiModelProperty("参与人名称")
    @TableField(exist = false)
    private String userName;

    /**
     * 负责人类型 0：员工 1：岗位 2：部门
     */
    @ApiModelProperty("负责人类型 0：员工 1：岗位 2：部门")
    private Integer mainType;

    /**
     * 参与人类型 0：参与人 1：抄送人 2：负责人
     */
    @ApiModelProperty("参与人类型 0：参与人 1：抄送人 2：负责人")
    private Integer type;

    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty("租户id")
    private Long tenantId;
}
