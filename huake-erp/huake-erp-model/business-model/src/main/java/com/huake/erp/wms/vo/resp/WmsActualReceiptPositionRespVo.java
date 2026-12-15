package com.huake.erp.wms.vo.resp;

import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * WMS 实际入库净仓位批次明细。
 *
 * @author kimi0614
 * @since 2026-08-14
 */
@Getter
@Setter
public class WmsActualReceiptPositionRespVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 单据产品行 ID。
     */
    private Long productId;

    /**
     * 仓库 ID。
     */
    private Long warehouseId;

    /**
     * 仓位 ID。
     */
    private Long positionId;

    /**
     * WMS 入库批次稳定键。
     */
    private String receiptBatchKey;

    /**
     * 系统批次号。
     */
    private String systemBatchNo;

    /**
     * 系统批次来源类型。
     */
    private Integer systemBatchType;

    /**
     * 外部批次号。
     */
    private String externalBatchNo;

    /**
     * 生产日期。
     */
    private LocalDate productionDate;

    /**
     * 失效日期。
     */
    private LocalDate expiryDate;

    /**
     * 净入库数量。
     */
    private BigDecimal quantity;

    /**
     * 仓位编码。
     */
    private String positionCode;

    /**
     * 仓位所属区域 ID。
     */
    private Long warehouseAreaId;

    /**
     * 区域名称。
     */
    private String warehouseAreaName;

    /**
     * 仓位所属货架 ID。
     */
    private Long warehouseShelfId;

    /**
     * 货架名称。
     */
    private String warehouseShelfName;
}
