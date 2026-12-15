package com.huake.erp.business.entity.inq;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 询价单报价历史记录表(InqQuotationHistory)实体类
 *
 * @author 杨海生
 * @since 2026-01-10
 */
@Data
@TableName("biz_inq_quotation_history")
@ApiModel(value = "InqQuotationHistory对象", description = "询价单报价历史记录表")
public class InqQuotationHistory implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "主键ID")
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty(value = "询价单ID")
    private Long inquiryId;

    @ApiModelProperty(value = "询价产品ID")
    private Long inquiryProductId;

    @ApiModelProperty(value = "报价行ID")
    private Long quotationId;

    @ApiModelProperty(value = "供货商ID")
    private Long supplierId;

    @ApiModelProperty(value = "供货商名称")
    private String supplierName;

    @ApiModelProperty(value = "供货商编码")
    private String supplierCode;

    @ApiModelProperty(value = "报价数量")
    private BigDecimal quantity;

    @ApiModelProperty(value = "数量单位")
    private String unitName;

    @ApiModelProperty(value = "单价")
    private BigDecimal unitPrice;

    @ApiModelProperty(value = "销售指导价")
    private BigDecimal saleGuidePrice;

    @ApiModelProperty(value = "采购指导价")
    private BigDecimal purchaseGuidePrice;

    @ApiModelProperty(value = "报价有效期")
    private LocalDate validDate;

    @ApiModelProperty(value = "交货周期（天）")
    private Integer deliveryCycle;

    @ApiModelProperty(value = "备注")
    private String remark;

    @ApiModelProperty(value = "报价人ID")
    private Long quoterId;

    @ApiModelProperty(value = "报价人名称")
    private String quoterName;

    @ApiModelProperty(value = "报价时间")
    private LocalDateTime quoteTime;

    @ApiModelProperty(value = "是否最新报价：0-否，1-是")
    private Boolean isLatest;

    @ApiModelProperty(value = "组织ID")
    private Long orgId;

    @ApiModelProperty(value = "租户ID")
    private Long tenantId;

    @ApiModelProperty(value = "创建时间")
    private LocalDateTime createTime;
}
