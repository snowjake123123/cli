package com.huake.erp.model.workflow.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 部署-节点路由(PcsDeTransition)表实体类
 *
 * @author wangkai
 * @since 2023-02-23
 */

@Setter
@Getter
@ToString
@TableName(value = "pcs_de_transition")
@ApiModel(value = "PcsDeTransition", description = "流程中心-部署-节点路由 实体类")
public class PcsDeTransition implements Serializable {
    private static final long serialVersionUID = 122200689312013615L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "id")
    private Long id;

    @ApiModelProperty(value = "流程实例ID")
    private Long instId;

    @ApiModelProperty(value = "bpmn 节点id")
    private String bpmnId;

    @ApiModelProperty(value = "节点ID")
    private Long sourceTaskId;

    @ApiModelProperty(value = "目标节点ID")
    private Long targetTaskId;

    @ApiModelProperty(value = "显示文本")
    private String displayName;
}
