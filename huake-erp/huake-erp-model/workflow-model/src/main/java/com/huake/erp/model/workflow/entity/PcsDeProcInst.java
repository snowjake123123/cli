package com.huake.erp.model.workflow.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 部署-流程实例 实体类
 *
 * @author wangkai
 * @since 2023-02-23
 */

@Setter
@Getter
@ToString
@TableName(value = "pcs_de_proc_inst")
@ApiModel(value = "PcsDeProcInst", description = "流程中心-部署-流程实例 实体类")
public class PcsDeProcInst implements Serializable {

    @Serial
    private static final long serialVersionUID = -65120423811892761L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "id")
    private Long id;

    @ApiModelProperty(value = "流程模型ID")
    private Long modelId;

    @ApiModelProperty(value = "流程实例版本号/部署版本号")
    private Integer version;

    @ApiModelProperty(value = "流程名称")
    private String name;

    @ApiModelProperty(value = "描述")
    private String description;

    @ApiModelProperty(value = "触发器ID，流程通过的自动执行任务，多个以,分割")
    private String agreeTrigger;

    @ApiModelProperty(value = "触发器ID，流程驳回的自动执行任务，多个以,分割")
    private String rejectTrigger;

    @ApiModelProperty(value = "触发器ID，流程拒绝的自动执行任务，多个以,分割")
    private String returnTrigger;

    @ApiModelProperty(value = "触发器ID，取消流程的自动执行任务，多个以,分割")
    private String cancelTrigger;

    @ApiModelProperty(value = "创建人")
    @JsonIgnore
    private Long createBy;

    @ApiModelProperty(value = "部署时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty(value = "是否启用，0启用，1禁用")
    private Boolean isEnabled;

    @ApiModelProperty(value = "组织ID")
    private Long orgId;
}
