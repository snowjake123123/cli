package com.huake.erp.product.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 产品详细信息表
 *
 * @author heyangyang
 * @since 2023-02-06
 */
@Getter
@Setter
@TableName(value = "pd_info_detail")
@ApiModel(value = "PdInfoDetail对象", description = "产品详细信息表")
public class PdInfoDetail implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 产品id
     */
    @ApiModelProperty(value = "产品id")
    @TableId(value = "pd_id", type = IdType.ASSIGN_ID)
    private Long pdId;

    /**
     * 海关中文名称
     */
    @ApiModelProperty(value = "海关中文名称")
    private String customsCnName;

    /**
     * 海关英文名称
     */
    @ApiModelProperty(value = "海关英文名称")
    private String customsEnName;

    /**
     * 海关编码
     */
    @ApiModelProperty(value = "海关编码")
    private String customsCode;

    /**
     * 增值税率 -调用辅助资料
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty(value = "增值税率，-调用辅助资料")
    private BigDecimal valueAddedTax;

    /**
     * 退税率 -调用辅助资料
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty(value = "退税率，-调用辅助资料")
    private BigDecimal taxRefundRate;

    /**
     * 原产国家
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty(value = "原产国家")
    private Long countryId;

    /**
     * 原产地 手动输入
     */
    @ApiModelProperty(value = "原产地，手动输入")
    private String placeOrigin;
    /**
     * 计量单位
     */
    @ApiModelProperty(value = "计量单位")
    private String meterUnitName;

    @ApiModelProperty(value = "计量单位ID")
    private Long meterUnitId;

    @ApiModelProperty(value = "计量单位英文名称")
    private String meterUnitEnName;

    @ApiModelProperty(value = "计量单位符号")
    private String meterUnitSymbol;

    /**
     * 海关计量单位
     */
    @ApiModelProperty(value = "海关计量单位")
    private String customsUnitName;

    @ApiModelProperty(value = "海关编码ID")
    private Long hsId;

    /**
     * 备注
     */
    @ApiModelProperty(value = "备注")
    private String remark;

    @ApiModelProperty("租户id")
    @TableField(fill = FieldFill.INSERT)
    private Long tenantId;
}
