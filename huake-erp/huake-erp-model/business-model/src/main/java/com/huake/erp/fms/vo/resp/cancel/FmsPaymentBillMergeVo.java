package com.huake.erp.fms.vo.resp.cancel;

import com.huake.erp.fms.entity.FmsPaymentBillBase;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 付款单合并单据的vo
 *
 * @author lwk
 * @date 2024/11/19
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("付款单合并单据的vo")
public class FmsPaymentBillMergeVo extends FmsPaymentBillBase {
    /**
     * 合并后付款单id
     */
    @ApiModelProperty("合并后付款单id")
    private Long mergeBillId;
}
