package com.huake.erp.fms.vo.req;

import com.huake.erp.fms.entity.FmsExpenseApply;
import com.huake.erp.fms.entity.FmsExpenseApplyItem;
import com.huake.erp.model.system.vo.req.BizFileReq;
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
@ApiModel(value = "FmsExpenseApplyVo", description = "费用报销申请单新增修改入参")
public class FmsExpenseApplyVo extends FmsExpenseApply {

    @Serial
    private static final long serialVersionUID = -3533725314338855846L;

    @ApiModelProperty(value = "费用明细")
    @NotEmpty(message = "{NotEmpty.FmsExpenseApplyVo.expenseApplyItems}")
    private List<FmsExpenseApplyItem> expenseApplyItems;

    @ApiModelProperty(value = "借款抵扣明细")
    private FmsLoanRepaymentRecordVo expenseApplyLoan;

    @ApiModelProperty("附件信息")
    private List<BizFileReq> fileReq;

}
