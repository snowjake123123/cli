package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 出差申请可关联差旅报销单行数据。
 *
 * <p>字段口径与 {@code HrAttTravelExpense} 快照字段对齐，便于前端选中后直接回显。</p>
 *
 * @author xiaokang
 * @since 2026-10-08
 */
@Getter
@Setter
public class HrAttTravelExpensePageRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 6540937218564920734L;

    @ApiModelProperty("报销单ID（fms_expense_apply.apply_id）")
    private Long expenseId;

    @ApiModelProperty("报销单号")
    private String expenseCode;

    @ApiModelProperty("单据状态 1未完成 2执行中 3已完成")
    private Integer expenseStatus;

    @ApiModelProperty("是否已结算 1是 0否（付款状态为已付款时视为已结算）")
    private Integer settledFlag;

    @ApiModelProperty("付款状态 1已付款 2部分付款 3未付款")
    private Integer paymentStatus;

    @ApiModelProperty("审核状态")
    private Integer approvalStatus;

    @ApiModelProperty("报销总金额")
    private BigDecimal applyAmount;

    @ApiModelProperty("报销事由")
    private String applyReason;

    @ApiModelProperty("报销人")
    private String createName;

    @ApiModelProperty("报销部门")
    private String deptName;

    @ApiModelProperty("单据创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;
}
