package com.huake.erp.pm.entity;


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
 * @author jiangzc
 * @since 2025-08-22
 */
@Setter
@Getter
@ToString
@TableName(value = "pm_outsourcing_packing_parcel_group_relation")
@ApiModel(value = "PmOutsourcingPackingParcelGroupRelation", description = "委外拣配单产品与包裹组关联表-实体类")
public class PmOutsourcingPackingParcelGroupRelation implements Serializable {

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
    @ApiModelProperty("拣配包装单物料关联id")
    private Long packingMaterialId;
    /**
     * 打包数量
     */
    @ApiModelProperty("打包数量")
    private BigDecimal packingNum;

}
