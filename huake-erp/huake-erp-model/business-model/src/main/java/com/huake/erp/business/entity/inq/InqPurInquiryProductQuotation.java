package com.huake.erp.business.entity.inq;

import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import com.huake.erp.model.base.annotation.FieldChangeLog;
import com.huake.erp.model.base.annotation.FieldConfig;
import com.huake.erp.model.base.annotation.FieldType;
import com.huake.erp.product.entity.PdPackage;
import com.huake.erp.product.entity.PdPriceSku;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 采购询价单产品报价信息表(InqPurInquiryProductQuotation)实体类
 *
 * @author kimi
 * @since 2026-01-09
 */
@Data
@TableName("biz_inq_pur_inquiry_product_quotation")
@ApiModel(value = "InqPurInquiryProductQuotation对象", description = "采购询价单产品报价信息表")
@FieldChangeLog(masterEntityName = "InqPurInquirySheet", masterEntityIdField = "inquiryId")
public class InqPurInquiryProductQuotation implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "主键id")
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty(value = "采购询价单id")
    private Long inquiryId;

    @ApiModelProperty(value = "询价/推荐产品id")
    private Long pdInfoId;

    @ApiModelProperty(value = "报价产品类型（0：询价产品，1：推荐产品）")
    private Integer spuPdType;

    @ApiModelProperty(value = "产品数量")
    @FieldConfig(fieldLabel = "产品数量", fieldLabelI18n = "field.InqPurInquiryProductQuotation.pdNumber", fieldType = FieldType.BIG_DECIMAL)
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal pdNumber;

    @ApiModelProperty(value = "计量单位名称")
    @FieldConfig(fieldLabel = "计量单位", fieldLabelI18n = "field.InqPurInquiryProductQuotation.meterUnitName")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String meterUnitName;

    @ApiModelProperty(value = "是否推荐报价（0：否，1：是）")
    private Boolean isRecommendQuotation;

    @ApiModelProperty(value = "sku产品id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long skuPdId;

    @ApiModelProperty(value = "SKU编码")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String skuPdCode;

    @ApiModelProperty(value = "供货商id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long supplierId;

    @ApiModelProperty(value = "供货商编码")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String supplierCode;

    @ApiModelProperty(value = "供货商名称")
    @FieldConfig(fieldLabel = "供货商", fieldLabelI18n = "field.InqPurInquiryProductQuotation.supplierName")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String supplierName;

    @ApiModelProperty(value = "销售指导价")
    @FieldConfig(fieldLabel = "销售指导价", fieldLabelI18n = "field.InqPurInquiryProductQuotation.saleGuidancePrice", fieldType = FieldType.BIG_DECIMAL)
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal saleGuidancePrice;

    @ApiModelProperty(value = "采购指导价")
    @FieldConfig(fieldLabel = "采购指导价", fieldLabelI18n = "field.InqPurInquiryProductQuotation.purchaseGuidancePrice", fieldType = FieldType.BIG_DECIMAL)
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal purchaseGuidancePrice;

    @ApiModelProperty(value = "报价有效期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @FieldConfig(fieldLabel = "报价有效期", fieldLabelI18n = "field.InqPurInquiryProductQuotation.quotationValidity", fieldType = FieldType.DATE)
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Date quotationValidity;

    @ApiModelProperty(value = "交货周期(天)")
    @FieldConfig(fieldLabel = "交货周期", fieldLabelI18n = "field.InqPurInquiryProductQuotation.deliveryCycle", fieldType = FieldType.NUMBER)
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer deliveryCycle;

    @ApiModelProperty(value = "工厂货号")
    @FieldConfig(fieldLabel = "工厂货号", fieldLabelI18n = "field.InqPurInquiryProductQuotation.factoryProductNo")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String factoryProductNo;

    @ApiModelProperty(value = "采购报价人ID")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long purchaseQuoterId;

    @ApiModelProperty(value = "采购报价人名称")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String purchaseQuoterName;

    @ApiModelProperty(value = "采购备注")
    @FieldConfig(fieldLabel = "采购备注", fieldLabelI18n = "field.InqPurInquiryProductQuotation.purchaseRemark")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String purchaseRemark;

    @ApiModelProperty(value = "毛利率")
    @BigDecimalCustomize(scale = 2)
    @FieldConfig(fieldLabel = "毛利率", fieldLabelI18n = "field.InqPurInquiryProductQuotation.grossMargin", fieldType = FieldType.BIG_DECIMAL)
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal grossMargin;

    @ApiModelProperty(value = "打印所需的包裹id，如果没有值，则取产品档案中的第一条")
    private Long printPackageId;

    @ApiModelProperty(value = "组织id")
    private Long orgId;

    @ApiModelProperty(value = "租户id")
    private Long tenantId;

    @ApiModelProperty(value = "是否报价（0：未报价，1：已报价）")
    private Integer isQuoted;

    @ApiModelProperty(value = "单价")
    @FieldConfig(fieldLabel = "单价", fieldLabelI18n = "field.InqPurInquiryProductQuotation.unitPrice", fieldType = FieldType.BIG_DECIMAL)
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal unitPrice;

    @ApiModelProperty(value = "三点的数量")
    @TableField(exist = false)
    private Integer threePointNumber;

    @ApiModelProperty(value = "包装的数量")
    @TableField(exist = false)
    private Integer packingNumber;

    @ApiModelProperty(value = "阶梯价的数量")
    @TableField(exist = false)
    private Integer ladderPriceNumber;

    @ApiModelProperty(value = "操作标志")
    @TableField(exist = false)
    private Boolean operatorFlag = false;

    @ApiModelProperty(value = "本次保存是否因原行已被他人认领而新增为新行")
    @TableField(exist = false)
    private Boolean isForked = false;

    @ApiModelProperty(value = "是否生成下游单据(0：否，1：是) 默认否")
    @TableField(exist = false)
    private Boolean generateDownstream = false;
    @ApiModelProperty(value = "报价阶梯信息（产品档案pd_price_sku）")
    @TableField(exist = false)
    private List<PdPriceSku> ladderList;
    @ApiModelProperty(value = "报价包装信息（产品档案pd_package）")
    @TableField(exist = false)
    private List<PdPackage> packageList;
    public Boolean canQuota() {
        if (Objects.isNull(this.getSaleGuidancePrice())
                || Objects.isNull(this.getSupplierId())
                || Objects.isNull(this.getDeliveryCycle())
                || Objects.isNull(this.getQuotationValidity())
                || CharSequenceUtil.isBlank(this.getMeterUnitName())
                || Objects.isNull(this.getPdNumber())) {
            return false;
        }
        return true;
    }

}
