package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 调拨出库单产品仓库仓位批次保存明细。
 *
 * @author 杨海生
 * @since 2026-08-23
 */
@Getter
@Setter
@ApiModel(value = "WmsTransferOutWarehouseSaveItemReqVo", description = "调拨出库单产品仓库仓位批次保存明细")
public class WmsTransferOutWarehouseSaveItemReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 仓位 ID，未启用仓位管理时传 0。
     */
    @ApiModelProperty("仓位 ID，未启用仓位管理时传 0")
    private Long positionId;

    /**
     * 系统批次号。
     */
    @ApiModelProperty("系统批次号")
    private String systemBatchNo;

    /**
     * 外部批次号。
     */
    @ApiModelProperty("外部批次号")
    private String externalBatchNo;

    /**
     * 本批次调拨出库数量。
     */
    @ApiModelProperty(value = "调拨出库数", required = true)
    private BigDecimal transferCount;
}
