package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.business.entity.purchase.BizPurInquirySkuLadderPrice;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * <p>
 * 询价结果表
 * </p>
 *
 * @author lwk
 * @since 2025-07-09
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("biz_inquiry_result")
@ApiModel(value = "BizInquiryResult对象", description = "询价结果表")
public class BizInquiryResult implements Serializable {

    @Serial
    private static final long serialVersionUID = -4386408017033915772L;

    @ApiModelProperty(value = "主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty(value = "销售询价单ID")
    private Long saleInquiryId;

    @ApiModelProperty(value = "销售询价单编码")
    private String saleInquiryCode;

    @ApiModelProperty(value = "采购询价单ID")
    private Long purInquiryId;

    @ApiModelProperty(value = "采购询价单编码")
    private String purInquiryCode;

    @ApiModelProperty(value = "产品ID")
    private Long pdId;

    @ApiModelProperty(value = "产品skuID")
    private Long skuPdId;

    @ApiModelProperty(value = "产品编码")
    private String pdCode;

    @ApiModelProperty(value = "产品中文名称")
    private String pdCnName;

    @ApiModelProperty(value = "产品中文规格")
    private String specsCnName;

    @ApiModelProperty(value = "产品中文型号")
    private String pdCnModel;

    @ApiModelProperty("计量单位名称")
    private String meterUnitName;

    @ApiModelProperty(value = "供货商ID")
    private String supplierId;

    @ApiModelProperty(value = "供货商编码")
    private String supplierCode;

    @ApiModelProperty("产品数量")
    private String pdNumber;

    @ApiModelProperty(value = "产品备注(从采购询价单来)")
    private String pdRemark;

    @ApiModelProperty(value = "采购询价人")
    private Long purPreparedBy;

    @ApiModelProperty(value = "销售询价人")
    private Long salePreparedBy;

    @ApiModelProperty("销售询价人名称")
    @TableField(exist = false)
    private String salePreparedName;

    @ApiModelProperty("采购询价人名称")
    @TableField(exist = false)
    private String purPreparedName;

    @ApiModelProperty("销售指导价")
    private BigDecimal saleGuidancePrice;

    @ApiModelProperty("销售询价单询价产品主键ID")
    private Long saleInquiryProductId;

    @ApiModelProperty("采购询价单spu产品ID")
    private Long purInquiryProductSpuId;

    @ApiModelProperty("采购询价单sku产品ID")
    private Long purInquiryProductSkuId;

    @ApiModelProperty("租户id")
    private Long tenantId;

    @ApiModelProperty("报价时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Date quotationTime;

    @ApiModelProperty("阶梯报价")
    @TableField(exist = false)
    private List<BizPurInquirySkuLadderPrice> ladderPriceList;

    @ApiModelProperty("缩略图")
    @TableField(exist = false)
    private String pdMainPath;

    /**
     * 获取报价单主键主键
     *
     * @return 报价单主键主键
     */
    public String getPrimaryQuotationId() {
        return saleInquiryProductId + ":" + supplierId;
    }

}