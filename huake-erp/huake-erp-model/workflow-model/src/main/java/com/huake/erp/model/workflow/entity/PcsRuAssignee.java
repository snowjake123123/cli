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
 * 运行-流程待办用户任务表实体类
 *
 * @author wangkai
 * @since 2023-02-23
 */

@Setter
@Getter
@ToString
@TableName(value = "pcs_ru_assignee")
@ApiModel(value = "PcsRuAssignee", description = "流程中心-运行-流程待办用户任务 实体类")
public class PcsRuAssignee implements Serializable {

    @Serial
    private static final long serialVersionUID = -32055971170286748L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "id")
    private Long id;

    @ApiModelProperty(value = "业务表单ID")
    private Long formId;

    @ApiModelProperty(value = "流程实例ID")
    private Long instId;

    @ApiModelProperty(value = "节点实例ID")
    private Long taskId;

    @ApiModelProperty(value = "流程运行实例ID")
    private Long executionId;

    @ApiModelProperty(value = "待办节点ID")
    private Long rTaskId;

    @ApiModelProperty(value = "审核人ID")
    private Long userId;

    @ApiModelProperty(value = "审核人名称")
    private String userName;

    @ApiModelProperty(value = "审核结果 0-待处理，1-审核通过，2-审核驳回")
    private Integer approveResult;

    @ApiModelProperty(value = "是否有效")
    private Boolean isEnabled;

    @ApiModelProperty(value = "审核意见")
    private String comment;

    @ApiModelProperty(value = "创建时间")
    private Date createTime;

    @ApiModelProperty(value = "审核时间")
    private Date approveTime;

    @ApiModelProperty(value = "转交对象id")
    private Long transferUserId;

    @ApiModelProperty(value = "转交对象")
    private String transferUser;

    @ApiModelProperty(value = " 是否被系统自动异常转交")
    private Boolean isAutoTransfer;
}
