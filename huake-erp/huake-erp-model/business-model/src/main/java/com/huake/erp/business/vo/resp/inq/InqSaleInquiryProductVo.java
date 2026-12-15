package com.huake.erp.business.vo.resp.inq;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.print.annotation.ExcelMergeByLineNum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 销售询价单产品打印VO
 * 一个产品有多个报价时，会展开为多行，产品字段相同，报价字段不同
 *
 * @author 杨海生
 * @since 2026-01-17
 */
@Data
@ApiModel(value = "InqSaleInquiryExportVo", description = "销售询价单产品打印VO")
public class InqSaleInquiryProductVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    // ========== 行号（同一产品的多个报价行号相同） ==========

    @ExcelMergeByLineNum
    @ApiModelProperty(value = "行号")
    private Integer lineNum;

    // ========== 产品信息（需要合并的字段） ==========

    @ExcelMergeByLineNum
    @ApiModelProperty(value = "产品编码")
    private String pdCode;

    @ExcelMergeByLineNum
    @ApiModelProperty(value = "产品图片")
    private String productImg;

    @ExcelMergeByLineNum
    @ApiModelProperty(value = "客户图片")
    private String customerImg;

    @ExcelMergeByLineNum
    @ApiModelProperty(value = "产品中文名称")
    private String pdCnName;

    @ExcelMergeByLineNum
    @ApiModelProperty(value = "产品英文名称")
    private String pdEnName;

    @ExcelMergeByLineNum
    @ApiModelProperty(value = "产品中文型号")
    private String pdCnModel;

    @ExcelMergeByLineNum
    @ApiModelProperty(value = "产品英文型号")
    private String pdEnModel;

    @ExcelMergeByLineNum
    @ApiModelProperty(value = "产品中文规格")
    private String specsCnName;

    @ExcelMergeByLineNum
    @ApiModelProperty(value = "产品英文规格")
    private String specsEnName;

    @ExcelMergeByLineNum
    @ApiModelProperty(value = "销售备注")
    private String saleRemark;

    @ApiModelProperty(value = "是否报价（0：未报价，1：已报价，2：已失效）")
    private Integer isQuoted;

    @ApiModelProperty(value = "是否报价名称")
    private String isQuotedName;

    @ApiModelProperty(value = "是否已询价")
    private Boolean isInquired;

    @ApiModelProperty(value = "是否已询价名称")
    private String isInquiredName;

    @ApiModelProperty(value = "计量单位中文名称")
    private String meterUnitName;

    @ApiModelProperty(value = "计量单位英文名称")
    private String meterUnitEnName;

    // ========== 报价信息 ==========

    @ApiModelProperty(value = "单价")
    private String unitPrice;

    @ApiModelProperty(value = "数量")
    private String pdNumber;

    @ApiModelProperty(value = "包装方式")
    private String packageModes;

    @ApiModelProperty(value = "包装尺寸")
    private String packageSize;

    @ApiModelProperty(value = "长度")
    private String length;

    @ApiModelProperty(value = "宽度")
    private String width;

    @ApiModelProperty(value = "高度")
    private String height;

    @ApiModelProperty(value = "单位毛重")
    private String grossWeightUnitName;

    @ApiModelProperty(value = "长度单位符号")
    private String lengthUnitSymbol;

    @ApiModelProperty(value = "毛重单位符号")
    private String grossWeightUnitSymbol;

    @ApiModelProperty(value = "计量单位符号")
    private String meterUnitSymbol;

    @ApiModelProperty(value = "报价有效期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date quotationValidity;

    @ApiModelProperty(value = "币别名称")
    private String currencyName;

    // ========== 关联字段 ==========

    @ApiModelProperty(value = "产品ID")
    private Long pdId;

    @ApiModelProperty(value = "询价产品ID")
    private Long inquiryProductId;

    @ApiModelProperty(value = "销售指导价")
    private String saleGuidancePrice;

    @ApiModelProperty(value = "产品内装数量")
    private String productInteriorQuantity;

    @ApiModelProperty(value = "包装毛重")
    private String packageGrossWeight;
}
