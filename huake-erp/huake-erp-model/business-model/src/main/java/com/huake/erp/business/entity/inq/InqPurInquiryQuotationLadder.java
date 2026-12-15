package com.huake.erp.business.entity.inq;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 采购询价单产品报价信息阶梯报价表(InqPurInquiryQuotationLadder)实体类
 *
 * @author kimi
 * @since 2026-01-09
 */
@Data
@TableName("biz_inq_pur_inquiry_quotation_ladder")
@ApiModel(value = "InqPurInquiryQuotationLadder对象", description = "采购询价单产品报价信息阶梯报价表")
public class InqPurInquiryQuotationLadder implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "主键ID")
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty(value = "采购询价单ID")
    private Long purInquiryId;

    @ApiModelProperty(value = "采购产品报价信息ID")
    private Long quotationPdId;

    @ApiModelProperty(value = "价格类型：0-样品，1-小批量，2-大批量")
    private Integer priceType;

    @ApiModelProperty(value = "最小数量")
    private BigDecimal minCount;

    @ApiModelProperty(value = "最大数量")
    private BigDecimal maxCount;

    @ApiModelProperty(value = "计量单位")
    private String meterUnitName;

    @ApiModelProperty(value = "采购单价")
    private BigDecimal purchaseUnitPrice;

    @ApiModelProperty(value = "销售指导价")
    private BigDecimal saleUnitPrice;

    @ApiModelProperty(value = "毛利率%")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal grossMargin;

    @ApiModelProperty(value = "报价有效期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date quotationValidity;

    @ApiModelProperty(value = "交货周期(天)")
    private Integer deliveryCycle;

    @ApiModelProperty(value = "备注")
    private String remarks; 

    @ApiModelProperty(value = "排序")
    private Integer sort;

    @ApiModelProperty(value = "组织ID")
    private Long orgId;

    @ApiModelProperty(value = "租户ID")
    private Long tenantId;

    @ApiModelProperty(value = "创建者")
    private Long createBy;

    @ApiModelProperty(value = "创建时间")
    private Date createTime;

    @ApiModelProperty(value = "更新者")
    private Long updateBy;

    @ApiModelProperty(value = "更新时间")
    private Date updateTime;
}
