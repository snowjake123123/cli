package com.huake.erp.wms.vo.resp;

import com.baomidou.mybatisplus.annotation.TableField;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.List;

/**
 * 出库单产品信息VO
 *
 * @author xiaokang
 * @since 2023-09-27
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "WmsOutboundProductVo", description = "出库单产品信息VO")
public class WmsOutboundProductVo extends WmsProductCommonBase {

    @Serial
    private static final long serialVersionUID = -6814323855461119967L;

    // 出库单产品信息 start -------------------------------
    @ApiModelProperty(value = "产品主键ID")
    private Long outboundDeliveryProductId;
    // 出库单产品信息 end -------------------------------

    // 采购退货-产品信息 start ---------------
    @ApiModelProperty(value = "单据ID")
    private Long billId;

    @ApiModelProperty(value = "单据类型 42-采购退货单")
    private Integer billType;

    @ApiModelProperty(value = "产品对应的采购订单ID")
    private Long purchaseId;

    @ApiModelProperty(value = "订单数量")
    private BigDecimal orderNum;

    @ApiModelProperty(value = "入库数量")
    private BigDecimal entryCount;

    @ApiModelProperty(value = "已退货数量", notes = "销售退货单/采购退货单/生产退货单 字段")
    private BigDecimal returnedCount;

    @ApiModelProperty(value = "退货数量", notes = "销售退货单/采购退货单/生产退货单 字段")
    private BigDecimal returnsCount;

    @ApiModelProperty(value = "退货原因 - 基础资料ID", notes = "销售退货单/采购退货单/生产退货单 字段")
    private Long returnReasonId;

    @ApiModelProperty(value = "退货原因", notes = "销售退货单/采购退货单/生产退货单 字段")
    private String returnReason;

    @ApiModelProperty(value = "备注")
    private String remark;

    @ApiModelProperty(value = "单价")
    @TableField(exist = false)
    private BigDecimal unitPrice;

    @ApiModelProperty(value = "金额")
    @TableField(exist = false)
    private BigDecimal amount;

    @ApiModelProperty(value = "币别")
    @TableField(exist = false)
    private String currencyName;

    @ApiModelProperty(value = "销售订单编号")
    @TableField(exist = false)
    private String saleCode;

    @ApiModelProperty(value = "厂家货号")
    @TableField(exist = false)
    private String factoryNum;

    @ApiModelProperty(value = "交货周期（天）")
    @TableField(exist = false)
    private Integer cycle;
    //采购退货-产品信息 end--------------------------------


    // 拣配包装单字段 start -------------------------------
    @ApiModelProperty("主键id")
    private Long packingProductId;

    @ApiModelProperty("包装单id")
    private Long packingId;

    @ApiModelProperty("打包状态 0 未打包、1 部分打包 、2 已打包")
    private Integer packingStatus;

    @ApiModelProperty("包裹编号")
    private String parcelCode;

    @ApiModelProperty("仓库名称")
    private String warehouseNames;

    @ApiModelProperty("仓位信息")
    private String positionInfos;

    @ApiModelProperty("发货数量")
    private BigDecimal sendNum;

    @ApiModelProperty("合格数量")
    private BigDecimal qualifiedNum;

    @ApiModelProperty("工厂直发数量")
    private BigDecimal directDeliveryNum;

    @ApiModelProperty("非工厂直发数量")
    private BigDecimal nonDirectDeliveryNum;

    @ApiModelProperty("打包数量")
    private BigDecimal packingNum;
    /**
     * 销售订单id
     */
    @ApiModelProperty("销售订单id")
    private Long saleOrderId;

    @ApiModelProperty("销售订单编号")
    private String saleOrderCode;
    /**
     * 销售订单类型
     */
    @ApiModelProperty("销售订单类型")
    private Integer saleOrderType;

    @ApiModelProperty("收款状态")
    private Integer receiptStatus;
    /**
     * 源制单人名称
     */
    @ApiModelProperty("销售订单制单人")
    private String salePreparedName;

    @ApiModelProperty("sku信息")
    private List<WmsOutboundProductSkuInfoVo> skuInfoVos;

    // 拣配包装单字段 end -------------------------------

    // 生产退货-产品信息 start --------------------------
    @ApiModelProperty(value = "主键")
    private Long id;

    @ApiModelProperty(value = "产品对应的生产任务单ID")
    private Long productionId;


    @ApiModelProperty(value = "生产数量")
    private BigDecimal productionCount;
    // 生产退货-产品信息 end --------------------------

    @ApiModelProperty(name = "产品包装快照id")
    private Long packageSnapshotId;

    @ApiModelProperty(value = "打包包装数量")
    private BigDecimal packageCount;

    @ApiModelProperty(value = "包装单位")
    private String packageUnit;


}
