package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * 出差申请解绑差旅报销单入参（单条）。
 *
 * @author xiaokang
 * @since 2026-10-08
 */
@Getter
@Setter
public class HrAttTravelExpenseUnbindReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 5210387649257138062L;

    @NotNull(message = "{NotNull.HrAttTravelExpenseUnbindReqVo.applyId}")
    @ApiModelProperty("出差申请ID")
    private Long applyId;

    @NotNull(message = "{NotNull.HrAttTravelExpenseUnbindReqVo.expenseId}")
    @ApiModelProperty("报销单ID（fms_expense_apply.apply_id）")
    private Long expenseId;
}
