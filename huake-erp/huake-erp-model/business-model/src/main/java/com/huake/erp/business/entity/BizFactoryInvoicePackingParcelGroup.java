package com.huake.erp.business.entity;


import com.baomidou.mybatisplus.annotation.IdType;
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
 * 工厂发货单包裹信息表(BizFactoryInvoicePackingParcelGroup)实体类
 *
 * @author kimi
 * @since 2024-07-02
 **/
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "biz_factory_invoice_packing_parcel_group")
@ApiModel(value = "BizFactoryInvoicePackingParcelGroup", description = "工厂发货单包裹信息表-实体类")
public class BizFactoryInvoicePackingParcelGroup implements Serializable {

    @Serial
    private static final long serialVersionUID = -81327940217501012L;
    /**
     * 主键id
     */
    @TableId(value = "parcel_group_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long parcelGroupId;
    /**
     * 包裹编码
     */
    @ApiModelProperty("包裹编码")
    private String parcelGroupCode;
    /**
     * 包装单位
     */
    @ApiModelProperty("包装单位")
    private String parcelGroupUnitName;

    @ApiModelProperty("相同包裹数")
    private Integer parcelGroupCopyNum;

    /**
     * 长
     */
    @ApiModelProperty("长")
    private BigDecimal length;
    /**
     * 宽
     */
    @ApiModelProperty("宽")
    private BigDecimal width;
    /**
     * 高
     */
    @ApiModelProperty("高")
    private BigDecimal height;
    /**
     * 体积
     */
    @ApiModelProperty("体积")
    private BigDecimal volume;
    /**
     * 净重
     */
    @ApiModelProperty("净重")
    private BigDecimal netWeight;
    /**
     * 毛重
     */
    @ApiModelProperty("毛重")
    private BigDecimal grossWeight;

    @ApiModelProperty("排序")
    private Integer sort;
    /**
     * 租户号
     */
    @ApiModelProperty("租户号")
    private Long tenantId;

}
