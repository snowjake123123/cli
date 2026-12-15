package com.huake.erp.pm.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 退料入库可选来源批次。
 *
 * @author kimi0614
 * @since 2026-08-13
 */
@Getter
@Setter
@ApiModel("PmProductionReturnableBatchRespVo")
public class PmProductionReturnableBatchRespVo {

    /**
     * WMS可退来源批次稳定键
     */
    @ApiModelProperty("WMS可退来源批次稳定键")
    private String sourceReturnableBatchKey;

    /**
     * 来源物料行ID
     */
    @ApiModelProperty("来源物料行ID")
    private Long sourceMaterialLineId;

    /**
     * 产品ID
     */
    @ApiModelProperty("产品ID")
    private Long pdId;

    /**
     * SKU产品ID
     */
    @ApiModelProperty("SKU产品ID")
    private Long skuPdId;

    /**
     * 原实际出库仓库类型
     */
    @ApiModelProperty("原实际出库仓库类型")
    private Integer sourceWarehouseType;

    /**
     * 原实际出库仓库名称，多个用逗号分隔
     */
    @ApiModelProperty("原实际出库仓库名称，多个用逗号分隔")
    private String sourceWarehouseNames;

    /**
     * 原系统批次号
     */
    @ApiModelProperty("原系统批次号")
    private String sourceSystemBatchNo;

    /**
     * 原系统批次类型
     */
    @ApiModelProperty("原系统批次类型")
    private Integer sourceSystemBatchType;

    /**
     * 原外部批次号
     */
    @ApiModelProperty("原外部批次号")
    private String sourceExternalBatchNo;

    /**
     * 原生产日期
     */
    @ApiModelProperty("原生产日期")
    private LocalDate sourceProductionDate;

    /**
     * 原失效日期
     */
    @ApiModelProperty("原失效日期")
    private LocalDate sourceExpiryDate;

    /**
     * 净实际出库数量
     */
    @ApiModelProperty("净实际出库数量")
    private BigDecimal actualShipmentQuantity;

    /**
     * 有效已退数量，含WMS已生效和ERP审批中单据
     */
    @ApiModelProperty("有效已退数量，含WMS已生效和ERP审批中单据")
    private BigDecimal returnedQuantity;

    /**
     * 当前可退数量
     */
    @ApiModelProperty("当前可退数量")
    private BigDecimal returnableQuantity;
}
