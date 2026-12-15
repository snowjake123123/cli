package com.huake.erp.fms.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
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
 * 借款单还款记录表(FmsLoanRepaymentRecord)实体类
 *
 * @author sunxk
 * @since 2023-06-10
 */

@Getter
@Setter
@ToString(callSuper = true)
@TableName(value = "fms_loan_repayment_record")
@ApiModel(value = "FmsLoanRepaymentRecord", description = "借款单还款记录表")
public class FmsLoanRepaymentRecord extends BaseModel {

    @Serial
    private static final long serialVersionUID = -64851217719664141L;


    @ApiModelProperty("id")
    @TableId
    private Long id;

    @ApiModelProperty("使用对象类型 枚举维护")
    private Integer objType;

    @ApiModelProperty("使用对象id")
    private Long objId;

    @ApiModelProperty("使用对象id")
    private String objCode;

    @ApiModelProperty("借款单id")
    private Long loanId;

    @ApiModelProperty("抵扣金额")
    private BigDecimal deductionAmount = BigDecimal.ZERO;

    @ApiModelProperty("是否扣减 默认 未扣减")
    private Boolean isDeduction = false;

    @ApiModelProperty("备注")
    private String remarks;

    @ApiModelProperty("创建人名称")
    private String createName;

    @ApiModelProperty("所属组织id")
    private Long orgId;

    @TableField(exist = false)
    private Integer deleteFlag;

    @TableField(exist = false)
    private Long updateBy;

    @TableField(exist = false)
    private Date updateTime;


}

