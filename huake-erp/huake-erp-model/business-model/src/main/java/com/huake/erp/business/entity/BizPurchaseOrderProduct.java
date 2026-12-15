package com.huake.erp.business.entity;

import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.business.vo.req.pd.snapshot.BizCommonSkuSnapshotVo;
import com.huake.erp.common.entity.BizLabelRelation;
import com.huake.erp.model.base.validation.SubmitGroup;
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
import java.util.ArrayList;
import java.util.List;

/**
 * 采购订单相关产品信息实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-13
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("采购订单相关产品信息实体类")
@TableName("biz_purchase_order_product")
public class BizPurchaseOrderProduct extends BizCommonSkuSnapshotVo {
    @Serial
    private static final long serialVersionUID = -6070528795487416453L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id,新增忽略")
    private Long id;

    @TableField("purchase_id")
    @ApiModelProperty("采购订单id")
    private Long purchaseId;

    @ApiModelProperty("销售数量")
    @TableField("sale_num")
    @NoFormatBigDecimal
    private BigDecimal saleNum;

    @ApiModelProperty("销售单价")
    private BigDecimal salePrice;

    @TableField("purchase_num")
    @ApiModelProperty("采购数量")
    @NoFormatBigDecimal
    private BigDecimal purchaseNum;

    @TableField("giveaway_num")
    @ApiModelProperty("赠品数量")
    @NoFormatBigDecimal
    private BigDecimal giveawayNum;

    @NotNull(groups = {SubmitGroup.class}, message = "{NotNull.BizPurchaseOrderProduct.unitPrice}")
    @TableField("unit_price")
    @ApiModelProperty("单价")
    private BigDecimal unitPrice;

    @TableField("order_price")
    @ApiModelProperty("订单金额")
    private BigDecimal orderPrice;

    @ApiModelProperty(value = "增值税率")
    private BigDecimal valueAddedTax;

    @ApiModelProperty(value = "税额")
    private BigDecimal baseCurrencyTaxAmount;

    @ApiModelProperty(value = "本位币金额")
    @TableField(value = "base_currency_product_amount", updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal baseCurrencyProductAmount;

    @ApiModelProperty(value = "本位币单价")
    @TableField(value = "base_currency_unit_price", updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal baseCurrencyUnitPrice;

    @TableField("delivery_cycle")
    @ApiModelProperty("交货周期(天)")
    private Integer deliveryCycle;

    @TableField("actual_in_storage")
    @ApiModelProperty("实际入库")
    private BigDecimal actualInStorage;

    @TableField("remark")
    @ApiModelProperty("备注")
    private String remark;

    @TableField("tenant_id")
    @ApiModelProperty("租户号")
    private Long tenantId;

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

    @TableField(exist = false)
    @ApiModelProperty(value = "包装件数")
    private Integer packageNum;

    @TableField(exist = false)
    @ApiModelProperty("标签")
    private List<BizLabelRelation> labels = new ArrayList<>();

    public String getCodeName() {
        return (CharSequenceUtil.isBlank(getPdCode()) ? "" : getPdCode()) + " " + getPdCnName();
    }

    public String getPurchaseSkuPdId() {
        return "" + getPurchaseId() + getSkuPdId();
    }
}
