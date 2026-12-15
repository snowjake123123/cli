package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.print.annotation.NoFormatBigDecimal;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.math.BigDecimal;


/**
 * @author jiangzc
 * @since 2024-12-25
 */
@Data
@ApiModel(description = "报关单证 包装信息")
@TableName("wms_declaration_documents_parcel_group_back")
public class WmsDeclarationDocumentsParcelGroupBack {

    @ApiModelProperty(value = "主键id")
    @TableId(value = "id")
    private Long id;

    @ApiModelProperty(value = "单证id")
    @TableField("document_id")
    private Long documentId;

    @ApiModelProperty("包裹组id")
    private Long parcelGroupId;

    @ApiModelProperty("包裹组编码")
    private String parcelGroupCode;

    @ApiModelProperty("相同包裹数")
    private Integer parcelGroupCopyNum;

    @ApiModelProperty("相同包裹数（实际）")
    private Integer actualParcelGroupCopyNum;

    @ApiModelProperty("产品id")
    private Long pdId;

    @ApiModelProperty("产品中文名称")
    private String pdCnName;

    @ApiModelProperty("产品英文名称")
    private String pdEnName;

    @ApiModelProperty("产品海关编码")
    private String customsCode;

    @ApiModelProperty("包装数量")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @NoFormatBigDecimal
    private BigDecimal packingNum;

    @ApiModelProperty("净重")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @NoFormatBigDecimal
    private BigDecimal pdNetWeight;

    @ApiModelProperty("包装净重")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @NoFormatBigDecimal
    private BigDecimal netWeight;

    @ApiModelProperty("毛重")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @NoFormatBigDecimal
    private BigDecimal grossWeight;

    @ApiModelProperty("包装单位")
    private String parcelGroupUnitName;

    @ApiModelProperty("长")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @NoFormatBigDecimal
    private BigDecimal length;

    @ApiModelProperty("宽")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @NoFormatBigDecimal
    private BigDecimal width;

    @ApiModelProperty("高")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @NoFormatBigDecimal
    private BigDecimal height;

    @ApiModelProperty("体积")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @NoFormatBigDecimal
    private String volume;

    @ApiModelProperty(value = "租户id")
    private Long tenantId;
}
