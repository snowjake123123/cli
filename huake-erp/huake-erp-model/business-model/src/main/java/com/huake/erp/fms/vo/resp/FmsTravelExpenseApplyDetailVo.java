package com.huake.erp.fms.vo.resp;

import com.huake.erp.fms.entity.FmsExpenseApply;
import com.huake.erp.fms.entity.FmsExpenseApplyTravel;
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
 * 差旅报销单详情
 *
 * @author xiaokang
 * @since 2023-06-10
 */

@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "FmsTravelExpenseApplyDetailVo", description = "差旅报销单详情")
public class FmsTravelExpenseApplyDetailVo extends PrintModel {

    @Serial
    private static final long serialVersionUID = -3533725314338855846L;

    @ApiModelProperty(value = "费用明细")
    private FmsExpenseApply base;

    @ApiModelProperty(value = "行程明细")
    @NotEmpty(message = "{NotEmpty.FmsTravelExpenseApplyDetailVo.travelList}")
    private List<FmsExpenseApplyTravel> travelList;

    @ApiModelProperty(value = "借款抵扣明细列表")
    private List<FmsLoanRepaymentRecordVo> expenseApplyLoanList;

    @ApiModelProperty("关联付款单水单")
    private List<BizFileResp> fileResps;

    /**
     * 审批人信息（打印用，每行 3 个审批人，支持多行）
     */
    @ApiModelProperty("审批人信息（打印用）")
    private List<FmsTravelExpenseApprovePrintVo> approveList;

}
