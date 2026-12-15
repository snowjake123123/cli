package com.huake.erp.pm.vo.resp;

import com.huake.erp.pm.entity.PmOutsourcingOrderMaterial;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 物料详情数据、
 *
 * @author heyangyang
 * @since 2025-08-07
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("物料详情数据")
public class PmOutsourcingOrderMaterialDetailRespVo extends PmOutsourcingOrderMaterial implements Serializable {

    @ApiModelProperty("可用库存")
    private BigDecimal availableStock;

    @ApiModelProperty("入库单价")
    private BigDecimal entryUnitPrice;
}
