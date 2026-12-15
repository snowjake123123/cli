package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.business.vo.req.pd.snapshot.BizCommonSkuSnapshotVo;
import com.huake.erp.print.annotation.NoFormatBigDecimal;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.math.BigDecimal;

/**
 * 工厂发货单产品信息实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-13
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("工厂发货单产品信息实体类")
@TableName("biz_factory_invoice_product")
public class BizFactoryInvoiceProduct extends BizCommonSkuSnapshotVo {

    @Serial
    private static final long serialVersionUID = -6070528795487416453L;

    @TableId(value = "receipt_product_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id,新增忽略")
    private Long receiptProductId;

    @TableField("notice_id")
    @ApiModelProperty("工厂发货单订单id")
    private Long noticeId;

    @NotNull(message = "{NotNull.BizFactoryInvoiceProduct.purchaseNum}")
    @TableField("purchase_num")
    @ApiModelProperty("采购数量")
    private BigDecimal purchaseNum;

    @ApiModelProperty("未入库数量")
    @TableField(exist = false)
    private BigDecimal unEntryNum;

    @ApiModelProperty("销售数量")
    @TableField(exist = false)
    @NoFormatBigDecimal
    private BigDecimal saleNum;

    @ApiModelProperty("预计到货数量")
    private BigDecimal expectNum;

    @TableField("tenant_id")
    @ApiModelProperty("租户号")
    private Long tenantId;

    @ApiModelProperty("销售单Id")
    private Long saleId;

    @ApiModelProperty("销售单编码")
    private String saleCode;

    @ApiModelProperty("销售类型")
    private Integer saleType;

    @ApiModelProperty("销售单制单人名称")
    private String saleCreateName;

    @ApiModelProperty(name = "产品包装快照id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long packageSnapshotId;

    @ApiModelProperty(value = "产品包装主键id")
    @TableField(exist = false)
    private Long pdPackageId;

    @ApiModelProperty(value = "包装方式")
    @TableField(exist = false)
    private String packageModes;

    @ApiModelProperty(value = "包装数量")
    @TableField(exist = false)
    private BigDecimal packageCount;

    @ApiModelProperty(value = "包装单位")
    @TableField(exist = false)
    private String packageUnit;

    @ApiModelProperty("来源单据id")
    @TableField(exist = false)
    private Long sourceOrderId;

    @ApiModelProperty("来源单据编码")
    @TableField(exist = false)
    private String sourceOrderCode;


}
