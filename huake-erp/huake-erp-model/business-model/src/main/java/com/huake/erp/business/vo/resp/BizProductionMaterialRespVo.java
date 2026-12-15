package com.huake.erp.business.vo.resp;

import com.huake.erp.business.entity.BizProductionMaterial;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 物料信息数据返回
 *
 * @author heyangyang
 * @since 2025-07-16
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
public class BizProductionMaterialRespVo extends BizProductionMaterial implements Serializable {

    @Serial
    private static final long serialVersionUID = -1222229537252109969L;

    @ApiModelProperty("可用库存")
    private BigDecimal availableStock;

    @ApiModelProperty("入库单价")
    private BigDecimal entryUnitPrice;

    public String groupPdSkuPd() {
        return "" + super.getPdId() + super.getSkuPdId();
    }


}
