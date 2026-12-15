package com.huake.erp.wms.entity;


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
 * 拣配包装单产品与包裹关联表(WmsPackingParcelGroupRelation)实体类
 *
 * @author jiangzc
 * @since 2023-05-05
 */
@Setter
@Getter
@ToString
@TableName(value = "wms_packing_parcel_group_relation")
@ApiModel(value = "WmsPackingParcelGroupRelation", description = "拣配包装单产品与包裹组关联表-实体类")
public class WmsPackingParcelGroupRelation implements Serializable {

    @Serial
    private static final long serialVersionUID = -52707804724762626L;
    /**
     * 包裹组id
     */
    @ApiModelProperty("包裹组id")
    private Long parcelGroupId;
    /**
     * 拣配包装单产品关联id
     */
    @ApiModelProperty("拣配包装单产品关联id")
    private Long packingProductId;
    /**
     * 打包数量
     */
    @ApiModelProperty("打包数量")
    private BigDecimal packingNum;

    /**
     * 初始数量
     */
    @ApiModelProperty("初始数量(工厂直发使用校验数据使用的)")
    private BigDecimal initNum;

}
