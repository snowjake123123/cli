package com.huake.erp.co.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * 任务参与人关联表
 *
 * @author lw
 * @date 2024/10/29
 */
@Data
@TableName("co_task_participant")
@ApiModel(value = "CoTaskParticipant对象", description = "任务参与人关联表")
public class CoTaskParticipant implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 任务参与人关联id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("任务参与人关联id")
    @NotNull(message = "{NotNull.CoTaskParticipant.id}", groups = {UpdateGroup.class})
    private Long id;

    /**
     * 任务id
     */
    @ApiModelProperty("任务id")
    private Long taskId;

    /**
     * 参与人/或者负责人id
     */
    @ApiModelProperty("参与人id")
    private Long userId;

    /**
     * 参与人/或者负责人名称
     */
    @ApiModelProperty("参与人名称")
    @TableField(exist = false)
    private String userName;

    /**
     * 参与人类型 0：参与人 1：抄送人 2负责人
     */
    @ApiModelProperty("参与人类型 0：参与人 1：抄送人 2负责人")
    private Integer type;

    /**
     * 是否已读 0未读，1已读
     */
    @ApiModelProperty("是否已读 0未读，1已读")
    @TableField(value = "is_read")
    private Boolean isRead;

    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty("租户id")
    private Long tenantId;

}
