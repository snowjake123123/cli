package com.huake.erp.asset.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 资产领用单
 *
 * @author heyangyang
 * @since 2026-10-25
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName("asset_receive_order")
@ApiModel(value = "AssetReceiveOrder对象", description = "资产领用单")
public class AssetReceiveOrder extends BaseModel {

    private static final long serialVersionUID = 1L;

    /**
    * 主键（雪花）
    */
    @ApiModelProperty(value = "主键（雪花）")
    @TableId(value = "receive_order_id", type = IdType.ASSIGN_ID)
    private Long receiveOrderId;

    /**
    * 领用单号 ZCLY-日期-流水
    */
    @ApiModelProperty(value = "领用单号 ZCLY-日期-流水")
    @TableField("bill_code")
    private String billCode;

    /**
    * 单据日期
    */
    @ApiModelProperty(value = "单据日期")
    @TableField("bill_date")
    private Date billDate;

    /**
    * 制单人id
    */
    @ApiModelProperty(value = "制单人id")
    @TableField("prepared_by")
    private Long preparedBy;

    /**
    * 制单人姓名
    */
    @ApiModelProperty(value = "制单人姓名")
    @TableField("prepared_name")
    private String preparedName;

    /**
    * 制单人部门
    */
    @ApiModelProperty(value = "制单人部门")
    @TableField("prepared_dept_id")
    private Long preparedDeptId;

    /**
    * 制单人部门名称
    */
    @ApiModelProperty(value = "制单人部门名称")
    @TableField("prepared_dept_name")
    private String preparedDeptName;

    /**
    * 领用人id
    */
    @ApiModelProperty(value = "领用人id")
    @TableField("receive_user_id")
    private Long receiveUserId;

    /**
    * 领用人姓名
    */
    @ApiModelProperty(value = "领用人姓名")
    @TableField("receive_user_name")
    private String receiveUserName;

    /**
    * 领用人部门
    */
    @ApiModelProperty(value = "领用人部门")
    @TableField("receive_dept_id")
    private Long receiveDeptId;

    /**
    * 领用人部门名称
    */
    @ApiModelProperty(value = "领用人部门名称")
    @TableField("receive_dept_name")
    private String receiveDeptName;

    /**
    * 领用日期（审核通过写入档案领用日期）
    */
    @ApiModelProperty(value = "领用日期（审核通过写入档案领用日期）")
    @TableField("receive_date")
    private Date receiveDate;

    /**
    * 使用人id（可与领用人不同；未填则档案使用人置空）
    */
    @ApiModelProperty(value = "使用人id（可与领用人不同；未填则档案使用人置空）")
    @TableField("use_user_id")
    private Long useUserId;

    /**
    * 使用人姓名
    */
    @ApiModelProperty(value = "使用人姓名")
    @TableField("use_user_name")
    private String useUserName;

    /**
    * 使用人部门
    */
    @ApiModelProperty(value = "使用人部门")
    @TableField("use_dept_id")
    private Long useDeptId;

    /**
    * 使用人部门名称
    */
    @ApiModelProperty(value = "使用人部门名称")
    @TableField("use_dept_name")
    private String useDeptName;

    /**
    * 预计归还日期（提交校验 ≥领用日期）
    */
    @ApiModelProperty(value = "预计归还日期（提交校验 ≥领用日期）")
    @TableField("expect_return_date")
    private Date expectReturnDate;

    /**
    * 领用原因（非必填，≤200字）
    */
    @ApiModelProperty(value = "领用原因（非必填，≤200字）")
    @TableField("receive_reason")
    private String receiveReason;

    /**
    * 归还状态 0未归还 1部分归还 2全部归还（AssetReturnStatusEnum，归还单回写，人工不可改）
    */
    @ApiModelProperty(value = "归还状态 0未归还 1部分归还 2全部归还")
    @TableField("return_status")
    private Integer returnStatus;

    @TableField("remark")
    private String remark;

    /**
    * 审批流模型id
    */
    @ApiModelProperty(value = "审批流模型id")
    @TableField("instance_id")
    private Long instanceId;

    /**
    * 审批状态（PcsFlowStateEnum）
    */
    @ApiModelProperty(value = "审批状态（PcsFlowStateEnum）")
    @TableField("flow_status")
    private Integer flowStatus;

    /**
    * 组织id
    */
    @ApiModelProperty(value = "组织id")
    @TableField("org_id")
    private Long orgId;


}
