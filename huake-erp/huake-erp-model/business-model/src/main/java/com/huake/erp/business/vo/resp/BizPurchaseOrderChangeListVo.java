package com.huake.erp.business.vo.resp;

import com.huake.erp.business.entity.purchase.BizPurchaseOrderChange;
import io.swagger.annotations.ApiModel;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 采购变更单列表响应 VO
 *
 * @author 杨海生
 * @since 2026-2-27
 */
@Getter
@Setter
@ToString
@ApiModel("采购变更单列表响应")
public class BizPurchaseOrderChangeListVo extends BizPurchaseOrderChange {

    @Serial
    private static final long serialVersionUID = 1L;

}
