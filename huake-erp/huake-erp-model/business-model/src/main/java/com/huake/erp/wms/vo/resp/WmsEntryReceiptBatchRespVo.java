package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 父入库单实际实收批次信息，供质检拆分生成的次品/赠品入库单录入仓位时选择批次
 *
 * @author 杨海生
 * @since 2026-08-18
 */
@Getter
@Setter
@ApiModel(value = "父入库实收批次信息", description = "父入库单实际实收批次信息")
public class WmsEntryReceiptBatchRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("父实收批次稳定键，录入仓位时写入 sourceReceiptBatchKey")
    private String receiptBatchKey;

    @ApiModelProperty("父入库单产品行 ID")
    private Long parentProductLineId;

    @ApiModelProperty("产品id")
    private Long pdId;

    @ApiModelProperty("SKU产品id")
    private Long skuPdId;

    @ApiModelProperty("仓库id")
    private Long warehouseId;

    @ApiModelProperty("仓位id")
    private Long positionId;

    @ApiModelProperty("系统批次号，录入仓位时写入 systemBatchNo")
    private String systemBatchNo;

    @ApiModelProperty("外部批次号")
    private String externalBatchNo;

    @ApiModelProperty("生产日期")
    private LocalDate productionDate;

    @ApiModelProperty("失效日期")
    private LocalDate expiryDate;

    @ApiModelProperty("原实收数量")
    private BigDecimal receiptQty;

    @ApiModelProperty("已冲销数量")
    private BigDecimal reversedQty;

    @ApiModelProperty("当前可入库数量（可逆数量）")
    private BigDecimal reversibleQty;

    @ApiModelProperty("当前保护数量")
    private BigDecimal guardedQty;

    @ApiModelProperty("不可冲销原因")
    private List<String> blockingReasons;

}
