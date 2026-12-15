package com.huake.erp.fms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 还款单基础信息PO
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-06-13
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("还款单基础信息PO")
@TableName("fms_repayment_bill_base")
public class FmsRepaymentBillBase extends BaseModel {

    @Serial
    private static final long serialVersionUID = -6192661301511015138L;

    @TableId(value = "bill_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("单据id")
    private Long billId;

    @TableField("bill_code")
    @ApiModelProperty("单据编号")
    private String billCode;

    @TableField("bill_date")
    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @TableField("bill_status")
    @ApiModelProperty("单据状态")
    private Integer billStatus;

    @TableField("flow_state")
    @ApiModelProperty("审核状态")
    private Integer flowState;

    @TableField("instance_id")
    @ApiModelProperty("流程实例ID")
    private Long instanceId;


    @TableField("dept_id")
    @ApiModelProperty("还款人部门id")
    private Long deptId;

    @TableField("dept_name")
    @ApiModelProperty("还款人部门名称")
    private String deptName;

    @TableField("settlement_mode_id")
    @ApiModelProperty("结算方式Id")
    private Long settlementModeId;

    @TableField("settlement_mode")
    @ApiModelProperty("结算方式")
    private String settlementMode;
    /**
     * 结算方式-缩写
     */
    @ApiModelProperty(value = "结算方式-缩写")
    @TableField("abbreviation")
    private String abbreviation;

    @TableField("total_repayment")
    @ApiModelProperty("还款总额")
    private BigDecimal totalRepayment;

    @TableField("remark")
    @ApiModelProperty("备注")
    private String remark;

    @TableField("create_name")
    @ApiModelProperty("创建人名称（还款人）")
    private String createName;

    @TableField("org_id")
    @ApiModelProperty("组织id")
    private Long orgId;

}
