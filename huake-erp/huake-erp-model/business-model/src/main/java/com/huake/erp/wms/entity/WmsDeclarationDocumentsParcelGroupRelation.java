package com.huake.erp.wms.entity;


import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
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
 * 报关单证产品与包裹关联表(WmsPackingParcelGroupRelation)实体类
 *
 * @author jiangzc
 * @since 2023-05-05
 */
@Setter
@Getter
@ToString
@TableName(value = "wms_declaration_documents_parcel_group_relation")
@ApiModel(value = "WmsDeclarationDocumentsParcelGroupRelation", description = "拣配包装单产品与包裹组关联表-实体类")
public class WmsDeclarationDocumentsParcelGroupRelation implements Serializable {

    @Serial
    private static final long serialVersionUID = -6436952817741045141L;

    @ApiModelProperty("包裹组id")
    private Long parcelGroupId;

    @ApiModelProperty("报关单证产品关联id")
    private Long documentProductId;

    @ApiModelProperty("报关单证产品id")
    private Long pdId;

    @ApiModelProperty("产品海关编码")
    private String customsCode;

    @ApiModelProperty("打包数量")
    private BigDecimal packingNum;

    @ApiModelProperty("净重")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal pdNetWeight;

    @ApiModelProperty("初始数量(工厂直发使用校验数据使用的)")
    private BigDecimal initNum;

}
