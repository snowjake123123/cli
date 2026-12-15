package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.business.vo.req.pd.snapshot.BizCommonSpuSnapshotVo;
import com.huake.erp.print.annotation.NoFormatBigDecimal;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 销售报价单产品信息实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-08
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("销售报价单产品信息实体类")
@TableName("biz_sale_quotation_product")
public class BizSaleQuotationProduct extends BizCommonSpuSnapshotVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1123133841291680334L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long id;

    @TableField("quotation_id")
    @ApiModelProperty("报价单id")
    private Long quotationId;

    @TableField("spu_snapshot_id")
    @ApiModelProperty("spu快照ID")
    private Long spuSnapshotId;

    @ApiModelProperty("行号")
    @TableField("line_num")
    private Integer lineNum;

    @TableField("unit_price")
    @ApiModelProperty("产品单价")
    @NotNull(message = "{NotNull.BizSaleQuotationProduct.unitPrice}")
    private BigDecimal unitPrice;

    @TableField("pd_num")
    @ApiModelProperty("报价数量")
    @NotNull(message = "{NotNull.BizSaleQuotationProduct.pdNum}")
    @NoFormatBigDecimal
    private BigDecimal pdNum;

    @TableField("giveaway_count")
    @ApiModelProperty("赠品数量")
    @NoFormatBigDecimal
    private BigDecimal giveawayCount;

    @TableField("order_price")
    @ApiModelProperty("订单金额")
    private BigDecimal orderPrice;

    @ApiModelProperty(value = "增值税率")
    private BigDecimal valueAddedTax;

    @ApiModelProperty(value = "税额")
    private BigDecimal baseCurrencyTaxAmount;

    @ApiModelProperty(value = "本位币金额")
    private BigDecimal baseCurrencyProductAmount;

    @TableField("currency_id")
    @ApiModelProperty("币别id")
    private Long currencyId;

    @TableField("currency_name")
    @ApiModelProperty("币别名称")
    private String currencyName;

    @TableField("remark")
    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("租户id")
    private Long tenantId;

    @ApiModelProperty("中文型号及规格参数")
    @TableField(exist = false)
    private String modelAndSpecsCn;

    @ApiModelProperty("英文型号及规格参数")
    @TableField(exist = false)
    private String modelAndSpecsEn;

    @ApiModelProperty("历史产品快照id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long historySpuSnapshotId;

    @ApiModelProperty(name = "产品包装快照id")
    @TableField(value = "package_snapshot_id", updateStrategy = FieldStrategy.ALWAYS)
    private Long packageSnapshotId;

    @ApiModelProperty("产品包装id")
    @TableField(exist = false)
    private Long pdPackageId;

    @ApiModelProperty(value = "包装净重")
    @TableField(exist = false)
    private BigDecimal packageNetWeight;

    @ApiModelProperty(value = "包装毛重")
    @TableField(exist = false)
    private BigDecimal packageGrossWeight;

    @ApiModelProperty(value = "包装方式")
    @TableField(exist = false)
    private String packageModes;

    @ApiModelProperty(value = "包装数量")
    @TableField(exist = false)
    private BigDecimal packageCount;

    @ApiModelProperty(value = "包装单位")
    @TableField(exist = false)
    private String packageUnit;

    @ApiModelProperty(value = "计量单位")
    @TableField(exist = false)
    private String meterUnitName;

    @ApiModelProperty(value = "净重")
    @TableField(exist = false)
    private BigDecimal netWeight;

    @ApiModelProperty(value = "净重单位")
    @TableField(exist = false)
    private String netWeightUnit;

    @ApiModelProperty(value = "毛重")
    @TableField(exist = false)
    private BigDecimal grossWeight;

    @ApiModelProperty(value = "毛重单位")
    @TableField(exist = false)
    private String grossWeightUnit;

    @ApiModelProperty(value = "包装净重单位")
    @TableField(exist = false)
    private String packageNetWeightUnit;

    @ApiModelProperty(value = "包装毛重单位")
    @TableField(exist = false)
    private String packageGrossWeightUnit;

    @ApiModelProperty(value = "长")
    @TableField(exist = false)
    private BigDecimal length;

    @ApiModelProperty(value = "宽")
    @TableField(exist = false)
    private BigDecimal width;

    @ApiModelProperty(value = "高")
    @TableField(exist = false)
    private BigDecimal height;

    @ApiModelProperty(value = "体积")
    @TableField(exist = false)
    private BigDecimal volume;

    @ApiModelProperty(value = "长度单位")
    @TableField(exist = false)
    private String lengthUnitName;

    @ApiModelProperty(value = "体积单位")
    @TableField(exist = false)
    private String volumeUnitName;

    /**
     * 中文型号及规格参数
     *
     * @return 中文型号及规格参数
     */
    public String getModelAndSpecsCn() {
        return this.getPdCnModel() + System.lineSeparator() + this.getSpecsCnName();
    }

    /**
     * 英文型号及规格参数
     *
     * @return 英文型号及规格参数
     */
    public String getModelAndSpecsEn() {
        return this.getPdEnModel() + System.lineSeparator() + this.getSpecsEnName();
    }

}
