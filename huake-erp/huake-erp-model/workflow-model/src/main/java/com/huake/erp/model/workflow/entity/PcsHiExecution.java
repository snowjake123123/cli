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
 * 历史-流程执行实例表实体类
 *
 * @author wangkai
 * @since 2023-02-23
 */

@Setter
@Getter
@ToString
@TableName(value = "pcs_hi_execution")
@ApiModel(value = "PcsHiExecution", description = "流程中心-历史-流程执行实例 实体类")
public class PcsHiExecution implements Serializable {
    @Serial
    private static final long serialVersionUID = 842917833974969144L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "id")
    private Long id;

    @ApiModelProperty(value = "业务表单ID")
    private Long formId;

    @ApiModelProperty(value = "单据编号")
    private String formCode;

    @ApiModelProperty(value = "单据名称")
    private String billName;

    @ApiModelProperty(value = "单据类型")
    private Integer billType;

    @ApiModelProperty(value = "源单据类型")
    private Integer sourceBillType;

    @ApiModelProperty(value = "单据日期")
    private Date billDate;

    @ApiModelProperty(value = "流程实例ID")
    private Long instId;

    @ApiModelProperty(value = "开始时间")
    private Date startTime;

    @ApiModelProperty(value = "最新更新时间")
    private Date updateTime;

    @ApiModelProperty(value = "结束时间")
    private Date endTime;

    @ApiModelProperty(value = "发起人ID")
    private Long userId;

    @ApiModelProperty(value = "发起人名称")
    private String userName;

    @ApiModelProperty(value = "制单人ID")
    private Long createBy;

    @ApiModelProperty(value = "制单人名称")
    private String createName;

    @ApiModelProperty(value = "部门ID(单据中的部门)")
    private Long deptId;

    @ApiModelProperty(value = "部门名称(单据中的部门)")
    private String deptName;

    @ApiModelProperty(value = "是否有效")
    private Boolean isEnabled;

    @ApiModelProperty(value = "流转状态，0-审核中，1-审核通过，2-审核驳回，3-异常关闭")
    private Integer flowState;

    @ApiModelProperty(value = "组织ID")
    private Long orgId;
}
