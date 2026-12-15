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
 * 仓库余额
 *
 * @author wangkai
 * @since 2023-10-12
 */
@Setter
@Getter
@ToString
@ApiModel(value = "SysWarehouseInvCount", description = "仓库余额")
public class SysWarehouseInvCount implements Serializable {
    @Serial
    private static final long serialVersionUID = 9118678145406470450L;

    /**
     * 仓库id
     */
    @ApiModelProperty("仓库id")
    private String whsId;

    /**
     * 仓库名称
     */
    @ApiModelProperty("仓库名称")
    private String whsName;

    /**
     * 仓库类型 1-标准 2-赠品 3-次品
     *
     * @see com.huake.erp.model.system.enums.WarehouseTypeEnum
     */
    @ApiModelProperty("仓库类型 1-标准 2-赠品 3-次品")
    private Integer whsType;

    /**
     * 库存余额数量
     */
    @ApiModelProperty("库存余额数量")
    private BigDecimal invCount;
}
