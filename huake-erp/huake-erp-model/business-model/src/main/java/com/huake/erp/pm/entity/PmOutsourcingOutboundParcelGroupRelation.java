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
import java.math.BigDecimal;

/**
 * 委外出库单产品与包裹组关联表
 *
 * @author heyangyang
 * @since 2025-08-26
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("pm_outsourcing_outbound_parcel_group_relation")
@ApiModel(value = "PmOutsourcingOutboundParcelGroupRelation对象", description = "委外出库单产品与包裹组关联表")
public class PmOutsourcingOutboundParcelGroupRelation implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
    * 包裹组id
    */
    @ApiModelProperty(value = "包裹组id")
    @TableId(value = "parcel_group_id", type = IdType.ASSIGN_ID)
    private Long parcelGroupId;

    /**
    * 委外出库单产品关联id
    */
    @ApiModelProperty(value = "委外出库单产品关联id")
    private Long materialId;

    /**
    * 打包数量
    */
    @ApiModelProperty(value = "打包数量")
    private BigDecimal packingNum;


}
