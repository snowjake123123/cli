package com.huake.erp.business.vo.req.purchase;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * 采购订单变更通用实体类
 *
 * @author heyangyang
 * @since 2026-03-02
 */

@Getter
@Setter
@ToString
@ApiModel(value = "BizPurchaseOrderBaseAddVo", description = "采购订单变更通用实体类")
public class BizPurchaseOrderBaseAddVo implements Serializable {

    @ApiModelProperty("采购订单ID")
    @NotNull(message = "{NotNull.BizPurchaseOrderBaseAddVo.purchaseId}")
    private Long purchaseId;

    @ApiModelProperty("变更单ID")
    @NotNull(message = "{NotNull.BizPurchaseOrderBaseAddVo.versionId}")
    private Long versionId;

}
