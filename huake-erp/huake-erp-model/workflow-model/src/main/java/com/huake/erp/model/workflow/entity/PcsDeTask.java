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

/**
 * 部署-流程节点(PcsDeTask)表实体类
 *
 * @author wangkai
 * @since 2023-02-23
 */

@Setter
@Getter
@ToString
@TableName(value = "pcs_de_task")
@ApiModel(value = "PcsDeTask", description = "流程中心-部署-流程节点实例 实体类")
public class PcsDeTask implements Serializable {

    @Serial
    private static final long serialVersionUID = -30692120203717434L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "id")
    private Long id;

    @ApiModelProperty(value = "流程实例ID")
    private Long instId;

    @ApiModelProperty(value = "bpmn 节点id")
    private String bpmnId;

    @ApiModelProperty(value = "事件类型，0-用户节点，1-开始节点，2-结束节点，3-网关")
    private Integer event;

    @ApiModelProperty(value = "是否提交节点 true-是 false-否")
    private Boolean isSubmit;

    @ApiModelProperty(value = "网关类型  0-无，1-排他网关，2-并行网关")
    private Integer gatewayType;

    @ApiModelProperty(value = "显示名称")
    private String displayName;

    @ApiModelProperty(value = "参与人ID，json, 长度4000")
    private String assignee;

    @ApiModelProperty(value = "参与方式，0-串签，1-会签，2-或签，3-比例签，默认0")
    private Integer assigneeType;

    @ApiModelProperty(value = "比例签的通过数值")
    private Integer proportion;

    @ApiModelProperty(value = "拦截器配置ID，审核操作前进行拦截处理")
    private Long interceptor;

    @ApiModelProperty(value = "前置触发器配置ID，进入节点时的自动执行任务")
    private String frontTrigger;

    @ApiModelProperty(value = "后置触发器配置ID，审核操作后的自动执行任务")
    private String rearTrigger;

    @ApiModelProperty(value = "到期时间，到期后未完成则自动同意")
    private Integer expireTime;

    @ApiModelProperty(value = "到期时间单位，0-天，1-小时")
    private Integer expireUnit;

    @ApiModelProperty(value = "提示信息")
    private String prompt;

    @ApiModelProperty(value = "异常处理类型  1-自动通过，2-自动拒绝，3-转交审批")
    private Integer abnormalType;

    @ApiModelProperty(value = "异常处理人  admin-审批管理员，gm-总经理，456432156789-指定用户ID")
    private String abnormalAssignee;

    @ApiModelProperty(value = "审批通过后抄送人 json, 长度4000")
    private String ccUser;
}
