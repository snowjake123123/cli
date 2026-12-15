package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 销售询价单询价产品单价信息实体类
 *
 * @author jiangzc
 * @since 2024-08-07
 */
@Getter
@Setter
@ToString
@ApiModel("销售询价单询价产品单价信息实体类")
@TableName("biz_sale_inquiry_product_pricing")
public class BizSaleInquiryProductPricing implements Serializable {

    @Serial
    private static final long serialVersionUID = -2120457653611113306L;

    @ApiModelProperty(value = "主键id")
    @TableId
    private Long id;

    @ApiModelProperty(value = "询价单id")
    @TableField("inquiry_id")
    private Long inquiryId;

    @ApiModelProperty(value = "产品id")
    @TableField("pd_id")
    private Long pdId;

    @ApiModelProperty(value = "产品编码")
    @TableField("pd_code")
    private String pdCode;

    @ApiModelProperty(value = "产品中文名称")
    @TableField("pd_cn_name")
    private String pdCnName;
    /**
     * 产品价格类型 0:样品 1:小批量 2：大批量
     */
    @ApiModelProperty("产品价格类型 0:样品 1:小批量 2：大批量")
    private Integer priceType;

    @ApiModelProperty(value = "最小值")
    @TableField("min_quantity")
    private BigDecimal minQuantity;

    @ApiModelProperty(value = "最大值")
    @TableField("max_quantity")
    private BigDecimal maxQuantity;

    @ApiModelProperty(value = "计量单位名称")
    @TableField("meter_unit_name")
    private String meterUnitName;

    @ApiModelProperty(value = "销售单价（CNY）")
    @TableField("unit_price_cny")
    private BigDecimal unitPriceCny;

    @ApiModelProperty(value = "备注")
    @TableField("remarks")
    private String remarks;

    @ApiModelProperty(value = "租户id")
    @TableField("tenant_id")
    private Long tenantId;

}
