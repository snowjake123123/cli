package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 调拨入库产品分页行：按调拨出库实际货源明细拆行
 *
 * @author sunxk
 * @since 2026-08-10
 */
@Getter
@Setter
@ToString
@ApiModel(value = "WmsTransferInProductRespVo", description = "调拨入库产品分页行")
public class WmsTransferInProductRespVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("ERP 调拨出库实际货源明细 ID，对应 wms_transfer_out_product_detail.id；用于打开当前行落位弹窗")
    private Long sourceTransferDetailId;

    @ApiModelProperty("产品 ID")
    private Long pdId;

    @ApiModelProperty("产品编码")
    private String productCode;

    @ApiModelProperty("产品名称")
    private String productName;

    @ApiModelProperty("SKU ID")
    private Long skuPdId;

    @ApiModelProperty("SKU 编码")
    private String skuCode;

    @ApiModelProperty("规格；沿用 ERP 当前 SKU 规格字段")
    private String specification;

    @ApiModelProperty("基础计量单位 ID")
    private Long meterUnitId;

    @ApiModelProperty("计量单位中文名")
    private String meterUnitName;

    @ApiModelProperty("计量单位英文名")
    private String meterUnitNameEn;

    @ApiModelProperty("计量单位符号")
    private String meterUnitSymbol;

    @ApiModelProperty("原调拨出库实际出库仓库 ID")
    private Long sourceWarehouseId;

    @ApiModelProperty("原调拨出库实际出库仓库名称")
    private String sourceWarehouseName;

    @ApiModelProperty("调拨单确定的目的仓库 ID，页面只读")
    private Long destinationWarehouseId;

    @ApiModelProperty("调拨单确定的目的仓库名称，页面只读")
    private String destinationWarehouseName;

    @ApiModelProperty("原实际出库系统批次号；未启用批次时为空")
    private String systemBatchNo;

    @ApiModelProperty("原实际出库外部批次号；未维护时为空")
    private String externalBatchNo;

    @ApiModelProperty("原系统批次来源值：1 采购、2 生产、3 委外、4 其他、5 期初、6 退货")
    private Integer systemBatchType;

    @ApiModelProperty("原系统批次来源国际化名称")
    private String batchSource;

    @ApiModelProperty("按查询日与失效日期计算的剩余有效天数")
    private Integer remainingDays;

    @ApiModelProperty("效期状态：1 正常、2 已过期、3 未知；SKU 未启用效期时按全局规则返回空")
    private Integer expiryStatus;

    @ApiModelProperty("效期状态国际化名称")
    private String expiryStatusName;

    @ApiModelProperty("当前来源明细形成的调拨在途数量")
    private BigDecimal formedQty;

    @ApiModelProperty("该来源明细已有效调入目的仓的累计数量")
    private BigDecimal receivedQty;

    @ApiModelProperty("非入库冲减数量；本期调拨无逆向，正常新数据固定为 0")
    private BigDecimal releasedQty;

    @ApiModelProperty("当前仍待调入数量")
    private BigDecimal remainingQty;

    @ApiModelProperty("ERP 当前已保存目的仓落位草稿数量合计")
    private BigDecimal savedPlacementQty;

    @ApiModelProperty("max(remainingQty-savedPlacementQty,0)")
    private BigDecimal pendingPlacementQty;

    @ApiModelProperty("savedPlacementQty=remainingQty 且来源、仓位仍有效时为 true")
    private Boolean placementCompleteFlag;

    @ApiModelProperty("老前端产品行 ID，等于 sourceTransferDetailId")
    private Long id;

    @ApiModelProperty("老前端产品编码，等于 productCode")
    private String pdCode;

    @ApiModelProperty("老前端产品名称，等于 productName")
    private String pdCnName;

    @ApiModelProperty("老前端产品型号")
    private String pdCnModel;

    @ApiModelProperty("老前端规格名称，等于 specification")
    private String specsCnName;

    @ApiModelProperty("老前端 SKU 编码，等于 skuCode")
    private String skuPdCode;

    @ApiModelProperty("老前端可用数量，等于 remainingQty")
    private BigDecimal availableCount;

    @ApiModelProperty("老前端计划调拨数量，等于 formedQty")
    private BigDecimal planTransferCount;

    @ApiModelProperty("老前端已落位数量，等于 savedPlacementQty")
    private BigDecimal realTransferCount;

    @ApiModelProperty("老前端调入仓库名称，等于 destinationWarehouseName")
    private String inWarehouseName;

}
