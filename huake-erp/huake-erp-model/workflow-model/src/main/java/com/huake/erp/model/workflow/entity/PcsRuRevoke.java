package com.huake.erp.model.workflow.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 运行-待办反审核任务
 *
 * @author wangkai
 * @since 2023-03-08
 */
@Setter
@Getter
@ToString
@TableName(value = "pcs_ru_revoke")
@ApiModel(value = "PcsRuRevoke", description = "运行-待办反审核任务 实体类")
public class PcsRuRevoke implements Serializable {

    @Serial
    private static final long serialVersionUID = -32055971170286748L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "id")
    private Long id;

    @ApiModelProperty(value = "流程实例ID")
    private Long instId;

    @ApiModelProperty(value = "节点实例ID")
    private Long taskId;

    @ApiModelProperty(value = "运行实例ID")
    private Long executionId;

    @ApiModelProperty(value = "反审核人ID")
    private Long userId;

    @ApiModelProperty(value = "反审核人名称")
    private String userName;

    @ApiModelProperty(value = "创建时间")
    private Date createTime;
}
