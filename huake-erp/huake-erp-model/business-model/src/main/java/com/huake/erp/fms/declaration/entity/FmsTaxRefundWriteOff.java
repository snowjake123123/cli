package com.huake.erp.fms.declaration.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 财务退税申报批次核销流水表。
 * 不可变流水，只增不改不删，记录"申报批次 × 其他收款单"的每次核销动作。
 *
 * @author sunxk
 * @since 2026-09-11
 */
@Getter
@Setter
@TableName("fms_tax_refund_write_off")
public class FmsTaxRefundWriteOff extends BaseModel {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("申报批次主表ID")
    private Long batchId;

    @ApiModelProperty("申报批次号快照")
    private String batchNo;

    @ApiModelProperty("其他收款单主表ID")
    private Long receiptId;

    @ApiModelProperty("其他收款单编号快照")
    private String receiptNo;

    @ApiModelProperty("本次核销金额")
    private BigDecimal writeOffAmount;

    @ApiModelProperty("核销时间")
    private Date writeOffTime;

    @ApiModelProperty("核销操作人ID")
    private Long writeOffBy;

    @ApiModelProperty("幂等请求号")
    private String sourceRequestNo;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("乐观锁版本号")
    private Integer version;
}
