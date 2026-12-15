package com.huake.erp.fms.vo.req;

import com.huake.erp.fms.entity.FmsExpenseApply;
import com.huake.erp.fms.entity.FmsExpenseApplyTravel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotEmpty;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 差旅报销单参数
 *
 * @author xiaokang
 * @since 2023-06-10
 */

@Setter
@Getter
@ToString
@EqualsAndHashCode
@ApiModel(value = "FmsTravelExpenseApplyVo", description = "差旅报销单参数")
public class FmsTravelExpenseApplyVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -3533725314338855846L;

    @ApiModelProperty(value = "差旅报销单")
    private FmsExpenseApply base;

    @ApiModelProperty(value = "行程明细")
    @NotEmpty(message = "{NotEmpty.FmsTravelExpenseApplyVo.travelList}")
    private List<FmsExpenseApplyTravel> travelList;

    @ApiModelProperty(value = "借款抵扣明细")
    private List<FmsLoanRepaymentRecordVo> expenseApplyLoanList;

}
