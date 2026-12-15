package com.huake.erp.wms.entity;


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
 * 拣配包装单包裹组信息表(WmsPackingGroupParcel)实体类
 *
 * @author jiangzc
 * @since 2023-04-28
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "wms_packing_parcel_group")
@ApiModel(value = "WmsPackingParcelGroup", description = "拣配包装单包裹组信息表-实体类")
public class WmsPackingParcelGroup implements Serializable {

    @Serial
    private static final long serialVersionUID = -8852008961195088296L;

    @TableId(value = "parcel_group_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long parcelGroupId;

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

    @ApiModelProperty("是否工厂直发")
    private Boolean isFactoryDirect;

    @ApiModelProperty("排序")
    private Integer sort;

    @ApiModelProperty("租户号")
    private Long tenantId;

}
