package com.huake.erp.business.vo.req.purchase;

import com.huake.erp.business.entity.purchase.BizPurchaseOrderChange;
import com.huake.erp.business.vo.req.BizPurchaseOrderVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 采购变更单编辑 入参VO
 *
 * @author xiaokang
 * @since 2026-02-27
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode
@ApiModel("采购变更单编辑 入参VO")
public class BizPurchaseOrderChangeEditVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("采购变更新单信息")
    private BizPurchaseOrderChange orderChangeBase;

    @ApiModelProperty("采购订单信息")
    private BizPurchaseOrderVo purchaseOrderVo;

}
