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
import java.util.Date;

/**
 * 历史-流程待办节点表实体类
 *
 * @author wangkai
 * @since 2023-02-23
 */

@Setter
@Getter
@ToString
@TableName(value = "pcs_hi_task")
@ApiModel(value = "PcsHiTask", description = "流程中心-历史-流程待办节点 实体类")
public class PcsHiTask implements Serializable {
    private static final long serialVersionUID = 849502658050946524L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "id")
    private Long id;

    @ApiModelProperty(value = "业务表单ID")
    private String formId;

    @ApiModelProperty(value = "流程实例ID")
    private Long instId;

    @ApiModelProperty(value = "节点实例ID")
    private Long taskId;

    @ApiModelProperty(value = "流程运行实例ID")
    private Long executionId;

    @ApiModelProperty(value = "节点状态，0-未完成，1-已完成")
    private Integer taskState;

    @ApiModelProperty(value = "节点状态，0-未完成，1-已完成")
    private String displayName;

    @ApiModelProperty(value = "审核结果 0-待处理，1-审核通过，2-审核驳回")
    private Integer approveResult;

    @ApiModelProperty(value = "是否可用，false-不可用，true-可用")
    private Boolean isEnabled;

    @ApiModelProperty(value = "创建时间")
    private Date createTime;

    @ApiModelProperty(value = "完成时间")
    private Date approveTime;

    @ApiModelProperty(value = " 是否被系统自动异常转交")
    private Boolean isAutoTransfer;

}
