package com.huake.erp.business.entity.purchase;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 采购询价单询价产品供货商sku信息
 *
 * @author xiaokang
 * @since 2025-02-17
 */
@Getter
@Setter
@ToString
@ApiModel("采购询价单询价产品SKU信息")
@TableName("biz_pur_inquiry_product_sku")
public class BizPurInquiryProductSku implements Serializable {

    @Serial
    private static final long serialVersionUID = -8302042787622687724L;

    @ApiModelProperty("主键id")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("采购询价单id")
    @TableField("inquiry_id")
    private Long inquiryId;

    @ApiModelProperty("采购询价单询价产品SPU ID")
    @TableField("spu_id")
    private Long spuId;

    @TableField("supplier_id")
    @ApiModelProperty("供货商id")
    private String supplierId;

    @TableField("supplier_code")
    @ApiModelProperty("供货商编码")
    private String supplierCode;

    @TableField("supplier_name")
    @ApiModelProperty("供货商名称")
    private String supplierName;

    @ApiModelProperty("产品信息id")
    @TableField("sku_pd_id")
    private Long skuPdId;

    @ApiModelProperty("产品编码")
    @TableField("sku_pd_code")
    private String skuPdCode;

    @ApiModelProperty("单价")
    @TableField("unit_price")
    private BigDecimal unitPrice;

    @ApiModelProperty("合计总价")
    @TableField("total_price")
    private BigDecimal totalPrice;

    @ApiModelProperty("销售指导价")
    private BigDecimal saleGuidancePrice;

    @ApiModelProperty("毛利率")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal grossMargin;

    @ApiModelProperty("交货周期(天)")
    @TableField("delivery_cycle")
    private Integer deliveryCycle;

    @ApiModelProperty("备注")
    @TableField("pd_remark")
    private String pdRemark;

    @TableField("is_sync")
    @ApiModelProperty("是否同步至产品档案")
    private Boolean isSync;

    @ApiModelProperty("租户id")
    @TableField("tenant_id")
    private Long tenantId;

    @TableField(exist = false)
    @ApiModelProperty("是否存在文件")
    private Boolean isExistFile;

    @ApiModelProperty("阶梯报价")
    @TableField(exist = false)
    private List<BizPurInquirySkuLadderPrice> ladderPriceList;

}
