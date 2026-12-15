package com.huake.erp.common.vo;

import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 订单ID、订单类型Vo
 *
 * @author xiaokang
 * @since 2026-04-22
 */
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class OrderIdAndOrderTypeVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 4050503496900597226L;

    @ApiModelProperty("单据ID")
    private Long orderId;

    @ApiModelProperty("单据类型")
    private Integer orderType;
}
