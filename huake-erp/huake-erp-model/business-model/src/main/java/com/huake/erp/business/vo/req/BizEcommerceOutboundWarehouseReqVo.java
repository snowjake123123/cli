package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * 电商出库单仓库仓位查询入参
 *
 * @author 杨海生
 * @since 2026-04-27
 */
@Getter
@Setter
@ToString
@ApiModel("电商出库单仓库仓位查询入参")
public class BizEcommerceOutboundWarehouseReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @NotNull(message = "{NotNull.Common.id}")
    @ApiModelProperty("电商出库单id")
    private Long billId;

    @NotNull(message = "{NotNull.Common.id}")
    @ApiModelProperty("产品行id")
    private Long outboundProductId;
}
