package com.huake.erp.pm.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.util.Date;

/**
 * 生产领料单基础信息表
 *
 * @author heyangyang
 * @since 2025-07-21
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName("pm_production_requisition")
@ApiModel(value = "PmProductionRequisition对象", description = "生产领料单基础信息表")
public class PmProductionRequisition extends BaseModel {

    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @ApiModelProperty(value = "主键id")
    @TableId(value = "requisition_id", type = IdType.ASSIGN_ID)
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.PmProductionRequisition.requisitionId}")
    private Long requisitionId;

    /**
     * 单据编号
     */
    @ApiModelProperty(value = "单据编号")
    @TableField("bill_code")
    private String billCode;

    /**
     * 单据日期
     */
    @ApiModelProperty(value = "单据日期")
    @TableField("bill_date")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    /**
     * 单据状态 -1 关闭中 -1 冻结中 1 未完成 2 执行中 3 已完成 4 已关闭 5 已作废
     */
    @ApiModelProperty(value = "单据状态 -1 关闭中 -1 冻结中 1 未完成 2 执行中 3 已完成 4 已关闭 5 已作废")
    @TableField("bill_status")
    private Integer billStatus;

    /**
     * 生产任务单id
     */
    @ApiModelProperty(value = "生产任务单id")
    @TableField("source_order_id")
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.PmProductionRequisition.sourceOrderId}")
    private Long sourceOrderId;

    /**
     * 订单冻结状态
     */
    @ApiModelProperty(value = "订单冻结状态")
    @TableField("order_freeze_status")
    private Boolean orderFreezeStatus;

    /**
     * 领料类型 0 普通领料 1 生产补料
     */
    @ApiModelProperty(value = "领料类型 0 普通领料 1 生产补料")
    @TableField("requisition_type")
    private Integer requisitionType;


    @ApiModelProperty(value = "领料状态: 0 为领料 1 部分领料 2 已领料")
    @TableField("requisition_status")
    private Integer requisitionStatus;

    /**
     * 生产部门id
     */
    @ApiModelProperty(value = "领料部门id")
    @TableField("picker_dept_id")
    private Long pickerDeptId;

    /**
     * 生产部门
     */
    @ApiModelProperty(value = "领料部门")
    @TableField("picker_dept_name")
    private String pickerDeptName;

    /**
     * 审核流程id
     */
    @ApiModelProperty(value = "审核流程id")
    @TableField("instance_id")
    private Long instanceId;

    /**
     * 审核状态
     */
    @ApiModelProperty(value = "审核状态：0 待审核 1 审核通过 2 审核驳回 3 异常关闭 4 未提交 5 已取消 6 空")
    @TableField("flow_state")
    private Integer flowState;

    /**
     * 备注
     */
    @ApiModelProperty(value = "备注")
    @TableField("remarks")
    private String remarks;

    /**
     * 制单人
     */
    @ApiModelProperty(value = "制单人")
    @TableField("prepared_by")
    private Long preparedBy;

    /**
     * 制单人名称
     */
    @ApiModelProperty(value = "制单人名称")
    @TableField("prepared_name")
    private String preparedName;

    /**
     * 制单人名称
     */
    @ApiModelProperty(value = "协作人")
    @TableField(value = "cooperation_by", updateStrategy = FieldStrategy.ALWAYS)
    private Long cooperationBy;


    /**
     * 领料人
     */
    @ApiModelProperty(value = "领料人")
    @TableField("picker_by")
    private Long pickerBy;

    /**
     * 所属组织id
     */
    @ApiModelProperty(value = "所属组织id")
    @TableField("org_id")
    private Long orgId;


}
