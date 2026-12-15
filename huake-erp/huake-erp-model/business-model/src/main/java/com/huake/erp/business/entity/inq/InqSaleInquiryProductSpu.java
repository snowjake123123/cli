package com.huake.erp.business.entity.inq;

import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.annotation.FieldChangeLog;
import com.huake.erp.model.base.annotation.FieldConfig;
import com.huake.erp.model.base.annotation.FieldType;
import com.huake.erp.model.base.enums.YesNoEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 销售询价单询价产品SPU信息表(InqSaleInquiryProductSpu)实体类
 *
 * @author kimi
 * @since 2026-01-09
 */
@Data
@TableName("biz_inq_sale_inquiry_product_spu")
@ApiModel(value = "InqSaleInquiryProductSpu对象", description = "销售询价单询价产品SPU信息表")
@FieldChangeLog(masterEntityName = "InqSaleInquiry", masterEntityIdField = "saleInquiryId", detailIdentifierField = "pdCnName", detailIdentifierFieldEnum = "field.InqSaleInquiryProductSpu.pdCnName")
public class InqSaleInquiryProductSpu implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "主键id")
    @TableId(type = IdType.ASSIGN_ID)
    private Long inquiryProductId;

    @ApiModelProperty(value = "销售询价单id")
    private Long saleInquiryId;

    @ApiModelProperty(value = "采购询价单id")
    private Long purInquiryId;

    @ApiModelProperty(value = "产品id（已建档产品ID，未建档则为空）")
    private Long pdId;

    @ApiModelProperty(value = "产品编码")
    @FieldConfig(fieldLabel = "产品编码", fieldLabelI18n = "field.InqSaleInquiryProductSpu.pdCode")
    private String pdCode;

    @ApiModelProperty(value = "产品名称（限长50）")
    @FieldConfig(fieldLabel = "产品名称", fieldLabelI18n = "field.InqSaleInquiryProductSpu.pdCnName")
    private String pdCnName;

    @ApiModelProperty(value = "产品中文型号（限长50）")
    @FieldConfig(fieldLabel = "中文型号", fieldLabelI18n = "field.InqSaleInquiryProductSpu.pdCnModel")
    private String pdCnModel;

    @ApiModelProperty(value = "产品中文规格")
    @FieldConfig(fieldLabel = "中文规格", fieldLabelI18n = "field.InqSaleInquiryProductSpu.specsCnName")
    private String specsCnName;

    @ApiModelProperty(value = "计量单位中文名称")
    private String meterUnitName;

    @ApiModelProperty(value = "计量单位英文名称")
    private String meterUnitEnName;

    @ApiModelProperty("单位符号")
    private String meterUnitSymbol;

    @ApiModelProperty(value = "销售备注（限长300）")
    @FieldConfig(fieldLabel = "销售备注", fieldLabelI18n = "field.InqSaleInquiryProductSpu.saleRemark")
    private String saleRemark;

    @ApiModelProperty(value = "是否报价（0：未报价，1：已报价，2：已失效）")
    @FieldConfig(fieldLabel = "报价状态", fieldLabelI18n = "field.InqSaleInquiryProductSpu.isQuoted", fieldType = FieldType.ENUM, enumType = "InquiryProductQuotationStatus")
    private Integer isQuoted;

    @ApiModelProperty(value = "是否已询价（0：未询价，1：已询价）")
    private Boolean isInquired;

    /**
     * 是否包含合并成果：0否、1是；没有报价也保留成果。
     */
    @ApiModelProperty(value = "合并成果标记：0否、1是")
    @TableField(updateStrategy = FieldStrategy.NEVER)
    private Integer mergeFlag = YesNoEnum.NO.getValue();

    /**
     * 合并后销售是否实际编辑或发起询价：0否、1是，置一后不重置。
     */
    @ApiModelProperty(value = "销售干预标记：0否、1是")
    @TableField(updateStrategy = FieldStrategy.NEVER)
    private Integer saleIntervened = YesNoEnum.NO.getValue();

    @ApiModelProperty(value = "创建时间")
    private Date createTime;

    @ApiModelProperty(value = "组织id")
    private Long orgId;

    @ApiModelProperty(value = "租户id")
    private Long tenantId;

    public String getCodeName() {
        return (CharSequenceUtil.isBlank(getPdCode()) ? "" : getPdCode()) + " " + getPdCnName();
    }
}
