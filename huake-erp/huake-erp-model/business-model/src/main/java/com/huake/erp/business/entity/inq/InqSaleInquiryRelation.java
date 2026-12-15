package com.huake.erp.business.entity.inq;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 销售询价单关联下游单据表(InqSaleInquiryRelation)实体类
 *
 * @author kimi
 * @since 2026-01-08
 */
@Data
@TableName("biz_inq_sale_inquiry_relation")
@ApiModel(value = "InqSaleInquiryRelation对象", description = "销售询价单关联下游单据表")
public class InqSaleInquiryRelation implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "主键id")
    @TableId(type = IdType.ASSIGN_ID)
    private Long relationId;

    @ApiModelProperty(value = "销售询价单主键id")
    private Long inquiryId;

    @ApiModelProperty(value = "生成下游单据类型")
    private Integer billType;

    @ApiModelProperty(value = "生成下游单据id")
    private Long billId;

    @ApiModelProperty(value = "销售询价单的产品id")
    private Long inquiryProductQuotationId;

    @ApiModelProperty(value = "组织id")
    private Long orgId;

    @ApiModelProperty(value = "租户id")
    private Long tenantId;
}
