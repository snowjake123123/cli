package com.huake.erp.business.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * 采购退货单-选择产品-查询条件
 *
 * @author wangkai
 * @since 2023-06-10
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString
@ApiModel(value = "BizPurchaseSelectProductReq", description = "采购退货单-选择产品-查询条件")
public class BizPurchaseSelectProductReq extends PageVO {
    private static final long serialVersionUID = -1625616428557712707L;

    @ApiModelProperty(value = "采购订单ID")
    private Long purchaseId;
}
