package com.huake.erp.pm.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2025-08-22
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "pm_outsourcing_packing_parcel_group")
@ApiModel(value = "PmOutsourcingPackingParcelGroup", description = "委外拣配单包裹组信息表-实体类")
public class PmOutsourcingPackingParcelGroup implements Serializable {


    @TableId(value = "parcel_group_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long parcelGroupId;

    @ApiModelProperty("委外拣配单id")
    private Long packingId;

    @ApiModelProperty("包裹组编码")
    private String parcelGroupCode;

    @ApiModelProperty("包装组单位")
    private String parcelGroupUnitName;

    @ApiModelProperty("相同包裹数")
    private Integer parcelGroupCopyNum;

    @ApiModelProperty("长")
    private BigDecimal length;

    @ApiModelProperty("宽")
    private BigDecimal width;

    @ApiModelProperty("高")
    private BigDecimal height;

    @ApiModelProperty("体积")
    private String volume;

    @ApiModelProperty("净重")
    private BigDecimal netWeight;

    @ApiModelProperty("毛重")
    private BigDecimal grossWeight;

    @ApiModelProperty("排序")
    private Integer sort;

    @ApiModelProperty("租户号")
    private Long tenantId;

}
