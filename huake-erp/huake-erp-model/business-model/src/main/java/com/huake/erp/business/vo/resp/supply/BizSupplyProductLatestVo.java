package com.huake.erp.business.vo.resp.supply;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 销售订单生成供货计划单的产品信息
 *
 * @author heyangyang
 * @since 2026-06-11
 */

@Getter
@Setter
public class BizSupplyProductLatestVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -8645102938105818889L;

    @ApiModelProperty("产品id")
    private Long pdId;

    @ApiModelProperty("供货计划单的产品id")
    private Long productId;

}
