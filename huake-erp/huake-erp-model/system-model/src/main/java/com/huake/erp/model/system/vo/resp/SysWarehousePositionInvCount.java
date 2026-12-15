package com.huake.erp.model.system.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 仓位余额
 *
 * @author wangkai
 * @since 2023-10-12
 */
@Setter
@Getter
@ToString
@ApiModel(value = "SysWarehousePositionInvCount", description = "仓库余额")
public class SysWarehousePositionInvCount implements Serializable {
    @Serial
    private static final long serialVersionUID = 9118678145406470450L;

    /**
     * 仓位id
     */
    @ApiModelProperty("仓库id")
    private String whsId;

    /**
     * 仓位编码
     */
    @ApiModelProperty("仓位编码")
    private String whsCode;

    /**
     * 库存余额数量
     */
    @ApiModelProperty("库存余额数量")
    private BigDecimal invCount;
}
