package com.huake.erp.fms.vo.resp.cancel;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 费用报销单提交校验作废对象
 *
 * @author lwk
 * @date 2025/10/28
 */
@Data
@ApiModel("费用报销单提交校验作废对象")
public class FmsExpenseApplyCheckCancelVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 2275133549481956704L;
    /**
     * 作废的关联订单集合
     */
    @ApiModelProperty("作废的关联订单集合")
    private List<FmsPaymentBillCancelAmountVo> cancelRelationBills;

    /**
     * 作废中的关联订单集合
     */
    @ApiModelProperty("作废中的关联订单集合")
    private List<FmsPaymentBillCancelAmountVo> toCancelRelationBills;

    /**
     * 未完成的关联订单集合
     */
    @ApiModelProperty("未完成的关联订单集合")
    private List<FmsPaymentBillCancelAmountVo> unCompletedRelationBills;
}
