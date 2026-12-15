package com.huake.erp.business.entity.inq;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.annotation.FieldChangeLog;
import com.huake.erp.model.base.annotation.FieldConfig;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 销售询价单询价产品数量单位表(InqSaleInquiryPdCount)实体类
 *
 * @author kimi
 * @since 2026-01-09
 */
@Data
@TableName("biz_inq_sale_inquiry_pd_count")
@ApiModel(value = "InqSaleInquiryPdCount对象", description = "销售询价单询价产品数量单位表")
@FieldChangeLog(masterEntityName = "InqSaleInquiry", masterEntityIdField = "inquiryId", detailIdentifierField = "count", detailIdentifierFieldEnum = "field.InqSaleInquiryPdCount.count")
public class InqSaleInquiryPdCount implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "主键id")
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty(value = "询价单id")
    private Long inquiryId;

    @ApiModelProperty(value = "询价产品id")
    private Long inquiryProductId;

    @ApiModelProperty(value = "数量")
    @FieldConfig(fieldLabel = "数量", fieldLabelI18n = "field.product.count")
    private BigDecimal count;

    @ApiModelProperty(value = "组织id")
    private Long orgId;

    @ApiModelProperty(value = "租户id")
    private Long tenantId;
}
