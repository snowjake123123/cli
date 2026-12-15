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
 * 委外出库单包裹组信息表
 *
 * @author heyangyang
 * @since 2025-08-26
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("pm_outsourcing_outbound_parcel_group")
@ApiModel(value = "PmOutsourcingOutboundParcelGroup对象", description = "委外出库单包裹组信息表")
public class PmOutsourcingOutboundParcelGroup implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
    * 主键id
    */
    @ApiModelProperty(value = "主键id")
    @TableId(value = "parcel_group_id", type = IdType.ASSIGN_ID)
    private Long parcelGroupId;

    /**
    * 委外出库单ID
    */
    @ApiModelProperty(value = "委外出库单ID")
    private Long outboundId;

    /**
    * 包裹组编码
    */
    @ApiModelProperty(value = "包裹组编码")
    private String parcelGroupCode;

    /**
    * 包装组单位
    */
    @ApiModelProperty(value = "包装组单位")
    private String parcelGroupUnitName;

    /**
    * 相同包裹数
    */
    @ApiModelProperty(value = "相同包裹数")
    private Integer parcelGroupCopyNum;

    /**
    * 长
    */
    @ApiModelProperty(value = "长")
    private BigDecimal length;

    /**
    * 宽
    */
    @ApiModelProperty(value = "宽")
    private BigDecimal width;

    /**
    * 高
    */
    @ApiModelProperty(value = "高")
    private BigDecimal height;

    /**
    * 体积（单位：立方米，字符串存储）
    */
    @ApiModelProperty(value = "体积（单位：立方米，字符串存储）")
    private String volume;

    /**
    * 净重
    */
    @ApiModelProperty(value = "净重")
    private BigDecimal netWeight;

    /**
    * 毛重
    */
    @ApiModelProperty(value = "毛重")
    private BigDecimal grossWeight;

    /**
    * 排序
    */
    @ApiModelProperty(value = "排序")
    private Integer sort;


}
