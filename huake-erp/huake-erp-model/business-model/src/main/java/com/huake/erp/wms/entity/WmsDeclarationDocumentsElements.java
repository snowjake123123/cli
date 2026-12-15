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
 * @since 2024-12-19
 */
@Data
@ApiModel(description = "报关单证报关要素表")
@TableName("wms_declaration_documents_elements")
public class WmsDeclarationDocumentsElements {

    @ApiModelProperty(value = "主键id")
    @TableId(value = "id")
    private Long id;

    @ApiModelProperty(value = "单证id")
    @TableField("document_id")
    private Long documentId;

    @ApiModelProperty(value = "报关类型 0 自主报关 1代理报关")
    @TableField(value = "declaration_status", updateStrategy = FieldStrategy.ALWAYS)
    private Integer declarationStatus;

    @ApiModelProperty("海关备案号")
    private String customsRecordNumber;

    @ApiModelProperty(value = "生产厂家")
    @TableField("manufacturer")
    private String manufacturer;

    @ApiModelProperty(value = "集装箱号")
    @TableField("container_number")
    private String containerNumber;

    @ApiModelProperty(value = "船名航次")
    @TableField("voyage_number")
    private String voyageNumber;

    @ApiModelProperty(value = "航班号")
    @TableField("flight_number")
    private String flightNumber;

    @ApiModelProperty(value = "提运单号")
    @TableField("waybill_number")
    private String waybillNumber;

    @ApiModelProperty(value = "批准文号")
    @TableField("approval_number")
    private String approvalNumber;

    @ApiModelProperty(value = "许可证号")
    @TableField("license_number")
    private String licenseNumber;

    @ApiModelProperty(value = "征免性质")
    @TableField("exemption_nature")
    private String exemptionNature;

    @ApiModelProperty(value = "报关单页数")
    @TableField("order_pages")
    private Integer orderPages;

    @ApiModelProperty(value = "单证代码")
    @TableField(value = "document_code", updateStrategy = FieldStrategy.ALWAYS)
    private Integer documentCode;

    @ApiModelProperty(value = "单证编码")
    @TableField("document_no")
    private String documentNo;

    @ApiModelProperty(value = "包装种类")
    @TableField("packaging_type")
    private String packagingType;

    @ApiModelProperty(value = "件数")
    @TableField("item_count")
    private String itemCount;

    @ApiModelProperty(value = "随附单证及编号")
    @TableField("attached_documents")
    private String attachedDocuments;

    @ApiModelProperty(value = "净重")
    @TableField(value = "bill_net_weight", updateStrategy = FieldStrategy.ALWAYS)
    @NoFormatBigDecimal
    private BigDecimal billNetWeight;

    @ApiModelProperty(value = "毛重")
    @TableField(value = "bill_gross_weight", updateStrategy = FieldStrategy.ALWAYS)
    @NoFormatBigDecimal
    private BigDecimal billGrossWeight;

    @ApiModelProperty(value = "抛货重量")
    @TableField(value = "bill_unloaded_weight", updateStrategy = FieldStrategy.ALWAYS)
    @NoFormatBigDecimal
    private BigDecimal billUnloadedWeight;

    @ApiModelProperty(value = "租户id")
    @TableField("tenant_id")
    private Long tenantId;
}
