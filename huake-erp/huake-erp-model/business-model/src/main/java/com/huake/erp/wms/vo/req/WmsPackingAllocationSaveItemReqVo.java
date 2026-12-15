package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * 拣配包装手工分配保存行。
 *
 * @author kimi0614
 * @since 2026-08-13
 */
@Getter
@Setter
@ApiModel("拣配包装手工分配保存行")
public class WmsPackingAllocationSaveItemReqVo {

    @Size(max = 64)
    @ApiModelProperty("行键（前端回传，无业务含义）")
    private String lineKey;

    @NotNull
    @ApiModelProperty(value = "SKU 产品 ID", required = true)
    private Long skuPdId;

    @NotNull
    @ApiModelProperty(value = "仓库 ID", required = true)
    private Long warehouseId;

    @ApiModelProperty("仓位 ID（未启用仓位管理时为空或 0）")
    private Long positionId;

    @ApiModelProperty("系统批次号")
    private String systemBatchNo;

    @ApiModelProperty("外部批次号")
    private String externalBatchNo;

    @NotNull
    @DecimalMin(value = "0", inclusive = false)
    @ApiModelProperty(value = "本次分配数量", required = true)
    private BigDecimal allocationQty;

    @Size(max = 200)
    @ApiModelProperty("备注")
    private String remark;
}
