package com.huake.erp.wms.vo.resp.cal;

import com.huake.erp.wms.entity.WmsInvIbdRecord;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.math.BigDecimal;

/**
 * 产品入库记录
 *
 * @author kimi
 * @since 2024-04-12
 **/
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "WmsInvIbdCalVo", description = "产品入库记录")
public class WmsInvIbdCalVo extends WmsInvIbdRecord {

    @Serial
    private static final long serialVersionUID = 7541366783707854750L;

    @ApiModelProperty(value = "统计数量")
    private BigDecimal calCount = BigDecimal.ZERO;

    @ApiModelProperty(value = "出库数量")
    private BigDecimal obdCount = BigDecimal.ZERO;
    private Long skuPdId;
    private Long saleOrderId;
    private Long entryId;
    private Integer entryOrderType;

    @ApiModelProperty("仓库类型 1-标准 2-赠品 3-次品 4-直发仓库")
    private Integer warehouseType;

    public String getKeySkuPdOrder() {
        return "" + skuPdId + saleOrderId;
    }

    public String getKeySaleSkuPd() {
        return "" + saleOrderId + skuPdId;
    }

    public String getKeyIbdEntry() {
        return "" + super.getIbdId() + entryId;
    }
}

