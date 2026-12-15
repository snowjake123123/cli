package com.huake.erp.fms.vo.resp;

import com.huake.erp.fms.entity.FmsApplyBillRelationOrder;
import com.huake.erp.fms.entity.FmsPaymentApplyBillBase;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 付款申请单与关联订单的vo
 *
 * @author xiaokang
 * @since 2024-08-05
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("付款申请单vo")
public class FmsPaymentApplyRelationVo extends FmsPaymentApplyBillBase {

    @Serial
    private static final long serialVersionUID = -2358757587193825515L;

    @ApiModelProperty("付款申请单关联订单信息集合")
    private List<FmsApplyBillRelationOrder> relationBillList;

}
