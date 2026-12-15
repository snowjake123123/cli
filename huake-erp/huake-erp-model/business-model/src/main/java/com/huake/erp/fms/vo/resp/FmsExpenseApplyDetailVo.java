package com.huake.erp.fms.vo.resp;

import com.huake.erp.fms.entity.FmsExpenseApply;
import com.huake.erp.fms.entity.FmsExpenseApplyItem;
import com.huake.erp.fms.vo.req.FmsLoanRepaymentRecordVo;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotEmpty;
import java.io.Serial;
import java.util.List;

/**
 * @author xiaokang
 * @since 2023-06-10
 */

@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "FmsExpenseApplyDetailVo", description = "费用报销申请单详情")
public class FmsExpenseApplyDetailVo extends PrintModel {

    @Serial
    private static final long serialVersionUID = -3533725314338855846L;

    @ApiModelProperty(value = "费用基本信息")
    private FmsExpenseApply base;

    @ApiModelProperty(value = "费用明细")
    @NotEmpty(message = "{NotEmpty.FmsExpenseApplyDetailVo.expenseApplyItems}")
    private List<FmsExpenseApplyItem> expenseApplyItems;

    @ApiModelProperty(value = "借款抵扣明细")
    private FmsLoanRepaymentRecordVo expenseApplyLoan;

    @ApiModelProperty("关联付款单水单")
    private List<BizFileResp> fileResps;

}