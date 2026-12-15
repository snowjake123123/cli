package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;


/**
 * @author jiangzc
 * @since 2024-12-25
 */
@Data
@ApiModel(description = "报关单证 包装信息")
@TableName("wms_declaration_documents_parcel_group")
public class WmsDeclarationDocumentsParcelGroup implements Serializable {

    @Serial
    private static final long serialVersionUID = 3283762107150815787L;


    @TableId(value = "parcel_group_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long parcelGroupId;

    @ApiModelProperty(value = "单证id")
    private Long documentId;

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

    @ApiModelProperty(value = "产品合并状态")
    private Boolean productMergedStatus;
}
