package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 出差申请批量绑定差旅报销单入参。
 *
 * <p>expenseIds 为本次追加的报销单；不删除原有关联，空列表不变更，重复关联幂等。</p>
 *
 * @author xiaokang
 * @since 2026-10-08
 */
@Getter
@Setter
public class HrAttTravelExpenseBindReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 5210387649257138061L;

    @NotNull(message = "{NotNull.HrAttTravelExpenseBindReqVo.applyId}")
    @ApiModelProperty("出差申请ID")
    private Long applyId;

    @NotNull(message = "{NotNull.HrAttTravelExpenseBindReqVo.expenseIds}")
    @ApiModelProperty("本次追加的报销单ID集合（fms_expense_apply.apply_id）；保留原有关联，空列表不变更")
    private List<Long> expenseIds;
}
