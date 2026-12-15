package com.huake.erp.wms.vo.resp.inv;

import com.huake.erp.wms.entity.WmsInvIbdRecord;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.math.BigDecimal;

/**
 * 库存-入库记录(WmsInvIbdRecord)表实体类
 *
 * @author wangkai
 * @since 2023-09-14
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "wmsInvIbdRecordVo", description = "库存-入库记录")
public class WmsInvIbdRecordVo extends WmsInvIbdRecord {

    @Serial
    private static final long serialVersionUID = 7541366783707854750L;

    @ApiModelProperty(value = "余量")
    private BigDecimal invCount = BigDecimal.ZERO;

    @ApiModelProperty(value = "可用数量")
    private BigDecimal avlCount = BigDecimal.ZERO;

    @ApiModelProperty(value = "冻结数量")
    private BigDecimal frzCount = BigDecimal.ZERO;

    @ApiModelProperty(value = "出库数量")
    private BigDecimal obdCount = BigDecimal.ZERO;
}

