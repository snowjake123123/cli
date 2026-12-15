package com.huake.erp.business.entity.purchase;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 采购询价单产品sku阶梯报价
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-07-15
 */
@Setter
@Getter
@ToString
@TableName(value = "biz_pur_inquiry_sku_ladder_price")
@ApiModel("采购询价单产品sku阶梯报价")
public class BizPurInquirySkuLadderPrice implements Serializable {
    @Serial
    private static final long serialVersionUID = -5800037620851343509L;

    @ApiModelProperty("主键ID")
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("采购询价单ID")
    private Long purInquiryId;

    @ApiModelProperty("产品id")
    private Long skuPdId;

    @ApiModelProperty("产品价格类型 0:样品 1:小批量 2：大批量")
    private String priceType;

    @ApiModelProperty("计量单位")
    private String meterUnitName;

    @ApiModelProperty("最大数量")
    private String maxCount;

    @ApiModelProperty("最小数量")
    private String minCount;

    @ApiModelProperty("采购单价(CNY)")
    private BigDecimal purchaseUnitPrice;

    @ApiModelProperty("销售单价(CNY)")
    private BigDecimal saleUnitPrice;

    @ApiModelProperty("毛利率")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal grossMargin;

    @ApiModelProperty("备注")
    private String remarks;

    @ApiModelProperty(value = "租户id", hidden = true)
    @TableField(fill = FieldFill.INSERT)
    private Long tenantId;

    @ApiModelProperty(value = "创建人", hidden = true)
    @TableField(fill = FieldFill.INSERT)
    private Long createBy;

    @ApiModelProperty(value = "创建时间", hidden = true)
    @TableField(fill = FieldFill.INSERT)
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty(value = "更新人", hidden = true)
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updateBy;

    @ApiModelProperty(value = "更新时间", hidden = true)
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Date updateTime;

    @ApiModelProperty("创建人姓名")
    @TableField(exist = false)
    private String createName;

    /**
     * 数据迁移专用唯一key确定报价信息
     *
     * @return 数据迁移专用唯一key确定报价信息
     */
    public String getPrimaryLadderKey() {
        return this.getPurInquiryId() + ":" + this.getSkuPdId();
    }


}
