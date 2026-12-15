package com.huake.erp.wms.vo.resp;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.huake.erp.business.vo.req.pd.snapshot.BizCommonSkuSnapshotVo;
import com.huake.erp.wms.entity.WmsInvoiceProductSku;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 数据迁移处理类
 *
 * @author heyangyang
 * @since 2026-04-27
 */

@Getter
@Setter
public class WmsInvoiceProductMigrationVo extends BizCommonSkuSnapshotVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 780519292076599725L;

    @TableId(value = "invoice_product_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "id")
    private Long invoiceProductId;

    @ApiModelProperty(value = "发货单id")
    private Long invoiceId;

    @ApiModelProperty(value = "原发货单id")
    private Long sourceInvoiceId;

    @ApiModelProperty(value = "spu快照ID")
    private Long spuSnapshotId;

    @ApiModelProperty(value = "sku快照ID")
    private Long skuSnapshotId;

    @ApiModelProperty(value = "销售订单id")
    private Long saleId;

    @ApiModelProperty(value = "销售订单编号")
    private String saleCode;

    @ApiModelProperty(value = "销售订单类型")
    private Integer saleType;

    @ApiModelProperty("销售订单制单人")
    private Long salePreparedBy;

    /**
     * 源制单人名称
     */
    @ApiModelProperty("销售订单制单人")
    private String salePreparedName;

    @ApiModelProperty(value = "订单数量")
    private BigDecimal orderNum;

    @ApiModelProperty(value = "备货数量/冻结数量")
    private BigDecimal freezeCount;

    @ApiModelProperty(value = "备货直发数量/冻结直发数量")
    @TableField(exist = false)
    private BigDecimal freezeDirectDeliveryNum;

    @ApiModelProperty(value = "备货非直发数量/冻结非直发数量")
    @TableField(exist = false)
    private BigDecimal freezeNonDirectDeliveryNum;

    @ApiModelProperty(value = "可用库存")
    @TableField(exist = false)
    private BigDecimal availableCount;

    @ApiModelProperty(value = "已发数量")
    private BigDecimal sentCount;

    @ApiModelProperty(value = "应发数量")
    private BigDecimal shouldBeCount;

    @ApiModelProperty(value = "计划发货数量")
    private BigDecimal plannedShipmentCount;

    @ApiModelProperty(value = "工厂直发数量")
    @TableField(value = "direct_delivery_num")
    private BigDecimal directDeliveryNum;

    @ApiModelProperty(value = "非工厂直发数量")
    @TableField(value = "non_direct_delivery_num")
    private BigDecimal nonDirectDeliveryNum;

    @ApiModelProperty(value = "单价")
    private BigDecimal price;

    @ApiModelProperty(value = "金额：单价 * 应发数量")
    private BigDecimal amount;

    @ApiModelProperty("金额-本位币")
    private BigDecimal bcAmount;

    @ApiModelProperty("备货方式 0-库存 1-采购 2-生产 3-库存+采购 4-库存+生产")
    private Integer stockUp;

    @ApiModelProperty(value = "组织id")
    private Long orgId;

    @ApiModelProperty(name = "产品包装快照id")
    @TableField(exist = false)
    private Long packageSnapshotId;

    @ApiModelProperty(value = "产品包装主键id")
    @TableField(exist = false)
    private Long pdPackageId;

    @ApiModelProperty(value = "包装方式")
    @TableField(exist = false)
    private String packageModes;

    @ApiModelProperty(value = "包装方式英文")
    @TableField(exist = false)
    private String packageEnModes;

    @ApiModelProperty(value = "备货状态 0-未备货 1-部分备货 2-备货完成")
    @TableField(exist = false)
    private Integer stockStatus;

    @ApiModelProperty(value = "产品sku列表")
    private List<WmsInvoiceProductSku> skuList;

    public String groupBySalePd() {
        return "" + saleId + super.getSkuPdId();
    }

    public String sourceInvoiceIdPdId() {
        return sourceInvoiceId + "_" + getSpuSnapshotId();
    }

}
