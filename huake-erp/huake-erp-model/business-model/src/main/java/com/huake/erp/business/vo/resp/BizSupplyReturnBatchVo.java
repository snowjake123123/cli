package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 供应退货批次明细数据。
 *
 * <p>同时承载批次弹窗查询响应与保存入参；禁止携带 WMS 内部分配/余额/变动 ID。</p>
 *
 * @author kimi0614
 * @since 2026-08-14
 */
@Data
@ToString
@ApiModel(value = "BizSupplyReturnBatchVo", description = "供应退货批次明细")
public class BizSupplyReturnBatchVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "批次行ID(保存后回写)")
    private Long id;

    @ApiModelProperty(value = "退货单产品行ID，保存后回写")
    private Long productId;

    @ApiModelProperty(value = "前端产品行临时标识，用于保存时映射产品行")
    private String productKey;

    @ApiModelProperty(value = "来源订单ID")
    private Long sourceOrderId;

    @ApiModelProperty(value = "来源订单编号(生产任务单/采购订单编号)")
    private String sourceOrderCode;

    @ApiModelProperty(value = "入库单据类型 11-采购入库单 108-生产入库单")
    private Integer inboundBillType;

    @ApiModelProperty(value = "入库单据ID")
    private Long inboundBillId;

    @ApiModelProperty(value = "入库单据编号")
    private String inboundBillCode;

    @ApiModelProperty(value = "入库单据产品行ID")
    private Long inboundBillProductId;

    @ApiModelProperty(value = "SKU快照ID")
    private Long skuSnapshotId;

    @ApiModelProperty(value = "SKU产品ID")
    private Long skuPdId;

    @ApiModelProperty(value = "产品ID")
    private Long pdId;

    @ApiModelProperty(value = "仓库类型 1-标品 2-赠品 3-次品")
    private Integer warehouseType;

    @ApiModelProperty(value = "系统批次号")
    private String systemBatchNo;

    @ApiModelProperty(value = "外部批次号")
    private String externalBatchNo;

    @ApiModelProperty(value = "仓库ID(WMS现查，不持久化)")
    private Long warehouseId;

    @ApiModelProperty(value = "仓库名称(WMS现查，不持久化)")
    private String warehouseName;

    @ApiModelProperty(value = "批次入库数量")
    private BigDecimal inboundQty;

    @ApiModelProperty(value = "历史已退数量")
    private BigDecimal returnedQty;

    @ApiModelProperty(value = "可退数量")
    private BigDecimal returnableQty;

    @ApiModelProperty(value = "本次退货数量")
    private BigDecimal returnQty;

    @ApiModelProperty(value = "备注")
    private String remark;
}
