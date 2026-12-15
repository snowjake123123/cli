package com.huake.erp.pm.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 委外出库单包裹组与包裹关联表
 *
 * @author heyangyang
 * @since 2025-08-26
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("pm_outsourcing_outbound_parcel")
@ApiModel(value = "PmOutsourcingOutboundParcel对象", description = "委外出库单包裹组与包裹关联表")
public class PmOutsourcingOutboundParcel implements Serializable {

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
    private Long parcelGroupId;

    /**
    * 包装编码
    */
    @ApiModelProperty(value = "包装编码")
    private String parcelCode;


}
