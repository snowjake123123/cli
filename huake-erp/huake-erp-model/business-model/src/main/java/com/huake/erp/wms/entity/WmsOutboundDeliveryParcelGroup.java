package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 出库单包裹组信息表
 *
 * @author heyangyang
 * @since 2025-04-07
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("wms_outbound_delivery_parcel_group")
@ApiModel(value = "WmsOutboundDeliveryParcelGroup对象", description = "出库单包裹组信息表")
public class WmsOutboundDeliveryParcelGroup implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
    * 主键id
    */
    @ApiModelProperty(value = "主键id")
    @TableId(value = "parcel_group_id", type = IdType.ASSIGN_ID)
    private Long parcelGroupId;

    /**
    * 包裹编码
    */
    @ApiModelProperty(value = "包裹编码")
    @TableField("parcel_group_code")
    private String parcelGroupCode;

    /**
    * 相同包裹数
    */
    @ApiModelProperty(value = "相同包裹数")
    @TableField("parcel_group_copy_num")
    private Integer parcelGroupCopyNum;

    /**
    * 包装单位
    */
    @ApiModelProperty(value = "包装单位")
    @TableField("parcel_group_unit_name")
    private String parcelGroupUnitName;

    /**
    * 长
    */
    @ApiModelProperty(value = "长")
    @TableField("length")
    private BigDecimal length;

    /**
    * 宽
    */
    @ApiModelProperty(value = "宽")
    @TableField("width")
    private BigDecimal width;

    /**
    * 高
    */
    @ApiModelProperty(value = "高")
    @TableField("height")
    private BigDecimal height;

    /**
    * 体积
    */
    @ApiModelProperty(value = "体积")
    @TableField("volume")
    private BigDecimal volume;

    /**
    * 净重
    */
    @ApiModelProperty(value = "净重")
    @TableField("net_weight")
    private BigDecimal netWeight;

    /**
    * 排序
    */
    @ApiModelProperty(value = "排序")
    @TableField("sort")
    private Integer sort;

    /**
    * 毛重
    */
    @ApiModelProperty(value = "毛重")
    @TableField("gross_weight")
    private BigDecimal grossWeight;

    /**
    * 租户号
    */
    @ApiModelProperty(value = "租户号")
    @TableField("tenant_id")
    private Long tenantId;


}
