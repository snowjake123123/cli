package com.huake.erp.fms.vo.req;

import com.huake.erp.fms.entity.FmsExpenseApply;
import com.huake.erp.fms.entity.FmsExpenseApplyItem;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 费用报销申请单修改入参
 *
 * @author xiaokang
 * @since 2023-06-10
 */

@Setter
@Getter
@ToString
@EqualsAndHashCode
@ApiModel(value = "FmsExpenseApplyEditVo", description = "费用报销申请单修改入参")
public class FmsExpenseApplyEditVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -3533725314338855846L;

    @ApiModelProperty(value = "费用报销申请单信息")
    private FmsExpenseApply expenseApply;

    @ApiModelProperty(value = "新增费用明细")
    private List<FmsExpenseApplyItem> addItems;

    @ApiModelProperty(value = "编辑费用明细")
    private List<FmsExpenseApplyItem> editItems;

    @ApiModelProperty(value = "删除费用明细id")
    private List<Long> deleteItems;

    @ApiModelProperty(value = "借款抵扣明细")
    private FmsLoanRepaymentRecordVo expenseApplyLoan;
}