package com.huake.erp.pm.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * 委外发料单下游单据仓库仓位查询入参。
 *
 * @author 杨海生
 * @since 2026-08-27
 */
@Getter
@Setter
@ApiModel(value = "PmOutsourcingIssueBillWarehouseReqVo", description = "委外发料单下游单据仓库仓位查询入参")
public class PmOutsourcingIssueBillWarehouseReqVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 下游单据订单 ID。
     */
    @NotNull(message = "{NotNull.PmOutsourcingIssueBillWarehouseReqVo.billId}")
    @ApiModelProperty(value = "下游单据订单ID", required = true)
    private Long billId;

    /**
     * 产品 ID。
     */
    @NotNull(message = "{NotNull.PmOutsourcingIssueBillWarehouseReqVo.skuPdId}")
    @ApiModelProperty(value = "产品ID", required = true)
    private Long skuPdId;
}
