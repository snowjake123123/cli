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

/**
 * 拣配包装单包裹组信息表(WmsPackingGroupParcel)实体类
 *
 * @author jiangzc
 * @since 2023-04-28
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "wms_packing_parcel")
@ApiModel(value = "WmsPackingParcel", description = "拣配包装单包裹组信息表-实体类")
public class WmsPackingParcel implements Serializable {

    @Serial
    private static final long serialVersionUID = 4969263291124734700L;

    @TableId(value = "parcel_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long parcelId;

    @ApiModelProperty("包裹组id")
    private Long parcelGroupId;

    @ApiModelProperty("包裹编码")
    private String parcelCode;


}
