package com.huake.erp.model.system.entity;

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

/**
 * 审核签名表
 *
 * @author heyangyang
 * @since 2024-06-10
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName("sys_print_signature_set_up")
@ApiModel(value = "SysPrintSignatureSetUp对象", description = "审核签名表")
public class SysPrintSignatureSetUp extends BaseModel {

    private static final long serialVersionUID = 1L;

    /**
    * 签名设置id
    */
    @ApiModelProperty(value = "签名设置id")
    @TableId(value = "signature_set_up_id", type = IdType.ASSIGN_ID)
    private Long signatureSetUpId;

    /**
    * 所属单据id
    */
    @ApiModelProperty(value = "所属单据id")
    @TableField("bill_id")
    private Long billId;

    /**
    * 用戶id
    */
    @ApiModelProperty(value = "用戶id")
    @TableField("user_id")
    private Long userId;

    /**
    * 签名类别 1 审批经理 2 部门主管 3 财务主管 4 复核财务 5 审核出纳
    */
    @ApiModelProperty(value = "签名类别 1 审批经理 2 部门主管 3 财务主管 4 复核财务 5 审核出纳")
    @TableField("signature_type")
    private Integer signatureType;

    /**
    * 签名用户id
    */
    @ApiModelProperty(value = "签名用户id")
    @TableField("signature_user_id")
    private Long signatureUserId;

    /**
    * 组织ID
    */
    @ApiModelProperty(value = "组织ID")
    @TableField("org_id")
    private Long orgId;


}
