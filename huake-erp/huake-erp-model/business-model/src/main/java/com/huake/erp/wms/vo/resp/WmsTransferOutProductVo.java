package com.huake.erp.wms.vo.resp;

import com.huake.erp.wms.entity.WmsTransferOutProduct;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;

/**
 * 库存调拨出库单产品信息
 *
 * @author sunxk
 * @since 2023-05-24
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "WmsTransferOutProductVo", description = "库存调拨出库单产品信息")
public class WmsTransferOutProductVo extends WmsTransferOutProduct {


    @Serial
    private static final long serialVersionUID = 6058361245071695827L;

    @ApiModelProperty("产品编码")
    private String pdCode;

    @ApiModelProperty("产品sku编号")
    private String skuPdCode;

    @ApiModelProperty("产品中文名称")
    private String pdCnName;

    @ApiModelProperty(value = "产品中文型号")
    private String pdCnModel;

    @ApiModelProperty("产品中文规格")
    private String specsCnName;

    @ApiModelProperty("计量单位名称")
    private String meterUnitName;

    @ApiModelProperty(value = "可用库存（调出仓库最大可使用量，已扣除分配、拣货等占用；包含过期批次——调拨出库可出过期库存）")
    private BigDecimal availableCount;

    @ApiModelProperty("调出仓库名称")
    private String outWarehouseName;

    @ApiModelProperty("调入仓库名称")
    private String inWarehouseName;

}

