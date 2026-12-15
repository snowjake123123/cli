package com.huake.erp.fms.vo.resp.cancel;

import com.huake.erp.fms.entity.FmsApplyBillRelationOrder;
import com.huake.erp.fms.entity.FmsExpenseApplyItem;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 付款单修改/提交校验作废对象
 *
 * @author lwk
 * @date 2024/11/19
 */
@Data
@ApiModel("付款单修改或提交校验作废对象")
public class FmsBillCheckCancelVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 4156171929895815969L;

    @ApiModelProperty("扣减后总额")
    private BigDecimal totalAmount;

    @ApiModelProperty("扣减的付款申请单的关联单据信息ID集合（主键，不是关联单据id）")
    private List<FmsApplyBillRelationOrder> deductionPayApplyRelationInfos;

    @ApiModelProperty("扣减的费用报销单的费用项信息ID集合（主键，不是关联单据id）")
    private List<FmsExpenseApplyItem> deductionExpenseItemInfos;

    /**
     * 作废的关联订单集合(采购/物流)
     */
    @ApiModelProperty("作废的关联订单集合")
    private List<FmsPaymentBillCancelAmountVo> cancelRelationBills;

    /**
     * 关闭的关联订单集合(采购/物流)
     */
    @ApiModelProperty("关闭的关联订单集合")
    private List<FmsPaymentBillCancelAmountVo> closeRelationBills;
}
