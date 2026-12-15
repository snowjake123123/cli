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

/**
 * 包裹组与包裹关联表
 *
 * @author heyangyang
 * @since 2025-04-07
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("wms_outbound_delivery_parcel")
@ApiModel(value = "WmsOutboundDeliveryParcel对象", description = "包裹组与包裹关联表")
public class WmsOutboundDeliveryParcel implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
    * 主键id
    */
    @ApiModelProperty(value = "主键id")
    @TableId(value = "parcel_id", type = IdType.ASSIGN_ID)
    private Long parcelId;

    /**
    * 包裹组id
    */
    @ApiModelProperty(value = "包裹组id")
    @TableField("parcel_group_id")
    private Long parcelGroupId;

    /**
    * 包装编码
    */
    @ApiModelProperty(value = "包装编码")
    @TableField("parcel_code")
    private String parcelCode;


}
