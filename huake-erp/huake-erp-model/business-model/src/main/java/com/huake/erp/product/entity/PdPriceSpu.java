package com.huake.erp.product.entity;


import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 产品指导价信息表(PdPriceSpu)实体类
 *
 * @author kimi
 * @since 2023-02-06
 */
@Setter
@Getter
@ToString
@TableName(value = "pd_price_spu")
@ApiModel(value = "PdPriceSpu", description = "产品指导价信息表-实体类")
public class PdPriceSpu implements Serializable {
    private static final long serialVersionUID = -73290297010372418L;
    /**
     * 价格id
     */
    @ApiModelProperty("价格id")
    @TableId(type = IdType.ASSIGN_ID)
    private Long priceId;
    /**
     * 产品id
     */
    @ApiModelProperty("产品id")
    private Long pdId;
    /**
     * 产品价格类型 0:样品 1:小批量 2：大批量
     */
    @ApiModelProperty("产品价格类型 0:样品 1:小批量 2：大批量")
    private String priceType;
    /**
     * 计量单位
     */
    @ApiModelProperty("计量单位")
    private String meterUnitName;
    /**
     * 最大数量
     */
    @ApiModelProperty("最大数量")
    private String maxCount;
    /**
     * 最小数量
     */
    @ApiModelProperty("最小数量")
    private String minCount;
    /**
     * 销售单价(CNY)
     */
    @ApiModelProperty("销售单价(CNY)")
    private BigDecimal saleUnitPrice;
    /**
     * 备注
     */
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
    /**
     * 创建人姓名
     */
    @ApiModelProperty("创建人姓名")
    @TableField(exist = false)
    private String createName;
}

