package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 采购变更单详情信息响应实体类
 *
 * @author 杨海生
 * @since 2026-3-2
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("采购订单信息响应实体类")
public class BizPurchaseOrderChangeRespVo extends BizPurchaseOrderRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -4172730031046179407L;

    @ApiModelProperty("采购变更单基本信息")
    private BizPurchaseOrderBaseChangeVo orderChangeBase;


}
