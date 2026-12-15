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
 * 资产归还单
 *
 * @author heyangyang
 * @since 2026-10-25
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName("asset_return_order")
@ApiModel(value = "AssetReturnOrder对象", description = "资产归还单")
public class AssetReturnOrder extends BaseModel {

    private static final long serialVersionUID = 1L;

    /**
    * 主键（雪花）
    */
    @ApiModelProperty(value = "主键（雪花）")
    @TableId(value = "return_order_id", type = IdType.ASSIGN_ID)
    private Long returnOrderId;

    /**
    * 归还单号 ZCGH-日期-流水
    */
    @ApiModelProperty(value = "归还单号 ZCGH-日期-流水")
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
    * 归还人id（交还资产的人员）
    */
    @ApiModelProperty(value = "归还人id（交还资产的人员）")
    @TableField("return_user_id")
    private Long returnUserId;

    /**
    * 归还人姓名
    */
    @ApiModelProperty(value = "归还人姓名")
    @TableField("return_user_name")
    private String returnUserName;

    /**
    * 归还人部门
    */
    @ApiModelProperty(value = "归还人部门")
    @TableField("return_dept_id")
    private Long returnDeptId;

    /**
    * 归还人部门名称
    */
    @ApiModelProperty(value = "归还人部门名称")
    @TableField("return_dept_name")
    private String returnDeptName;

    /**
    * 归还日期
    */
    @ApiModelProperty(value = "归还日期")
    @TableField("return_date")
    private Date returnDate;

    /**
    * 接收人id（验收资产的行政管理员）
    */
    @ApiModelProperty(value = "接收人id（验收资产的行政管理员）")
    @TableField("receiver_id")
    private Long receiverId;

    /**
    * 接收人姓名
    */
    @ApiModelProperty(value = "接收人姓名")
    @TableField("receiver_name")
    private String receiverName;

    /**
    * 关联资产领用单（非必填；填写后仅可选该单未归还资产并回写归还状态）
    */
    @ApiModelProperty(value = "关联资产领用单（非必填；填写后仅可选该单未归还资产并回写归还状态）")
    @TableField("receive_order_id")
    private Long receiveOrderId;

    /**
    * 关联领用单号快照（列表展示）
    */
    @ApiModelProperty(value = "关联领用单号快照（列表展示）")
    @TableField("receive_order_code")
    private String receiveOrderCode;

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
