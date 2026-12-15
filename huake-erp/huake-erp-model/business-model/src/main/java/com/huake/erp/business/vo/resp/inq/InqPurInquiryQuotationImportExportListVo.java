package com.huake.erp.business.vo.resp.inq;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.business.vo.req.RowIndex;
import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.Size;
import java.io.Serial;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 采购询价单产品报价信息导入导出表
 *
 * @author kimi
 * @since 2026-01-20
 */
@Data
@ApiModel(value = "InqPurInquiryQuotationImportExportListVo", description = "采购询价单产品报价信息导入导出表")
public class InqPurInquiryQuotationImportExportListVo extends RowIndex {
    @Serial
    private static final long serialVersionUID = 1L;
    
    @ApiModelProperty(value = "询价单产品ID")
    @ExcelIgnore
    private Long inquiryProductId;
    
    @ApiModelProperty(value = "询价产品id")
    @ExcelProperty(value = "ID", index = 0)
    private String inquiryProductIdStr;
    
    @ApiModelProperty(value = "产品编码")
    @ExcelProperty(value = "产品编码", index = 1)
    private String pdCode;
    @ExcelIgnore
    private Long pdId;

    @ApiModelProperty(value = "产品名称（限长50）")
    @ExcelProperty(value = "产品名称", index = 2)
    @Size(max = 50, message = "{Size.InqPurInquiryQuotationImportExportListVo.pdCnName}")
    private String pdCnName;

    @ApiModelProperty(value = "产品中文型号（限长50）")
    @ExcelProperty(value = "产品型号", index = 3)
    @Size(max = 255, message = "{Size.InqPurInquiryQuotationImportExportListVo.pdCnModel}")
    private String pdCnModel;

    @ApiModelProperty(value = "产品中文规格")
    @ExcelProperty(value = "产品规格", index = 4)
    @Size(max = 3000, message = "{Size.InqPurInquiryQuotationImportExportListVo.specsCnName}")
    private String specsCnName;
    
    @ApiModelProperty(value = "计量单位中文名称")
    @ExcelProperty(value = "计量单位", index = 5)
    @Size(max = 15, message = "{Size.InqPurInquiryQuotationImportExportListVo.meterUnitName}")
    private String meterUnitName;
    @ExcelIgnore
    private Integer pdIsQuoted;
    
    @ApiModelProperty(value = "工厂货号")
    @ExcelProperty(value = "工厂货号", index = 6)
    @Size(max = 50, message = "{Size.InqPurInquiryQuotationImportExportListVo.factoryProductNo}")
    private String factoryProductNo;

    @ExcelIgnore
    private Long quotationId;
    
    @ApiModelProperty(value = "sku产品id")
    @ExcelIgnore
    private Long skuPdId;

    @ApiModelProperty(value = "SKU编码")
    @ExcelIgnore
    private String skuPdCode;

    @ApiModelProperty(value = "供货商id")
    @ExcelIgnore
    private Long supplierId;

    @ApiModelProperty(value = "供货商编码")
    @ExcelIgnore
    private String supplierCode;

    @ApiModelProperty(value = "供货商名称")
    @ExcelProperty(value = "供货商名称", index = 7)
    @Size(max = 100, message = "{Size.InqPurInquiryQuotationImportExportListVo.supplierName}")
    private String supplierName;
    
    @ApiModelProperty(value = "产品数量")
    @ExcelProperty(value = "数量", index = 8)
    @Size(max = 20, message = "{Size.InqPurInquiryQuotationImportExportListVo.pdNumber}")
    private String pdNumberStr;
    
    @ApiModelProperty(value = "数量")
    @ExcelIgnore
    private BigDecimal pdNumber;
    
    @ApiModelProperty(value = "报价单位")
    @ExcelProperty(value = "报价单位", index = 9)
    @Size(max = 15, message = "{Size.InqPurInquiryQuotationImportExportListVo.meterUnitName}")
    private String quotaMeterUnitName;

    @ApiModelProperty(value = "供货商报价")
    @ExcelProperty(value = "供货商报价", index = 10)
    @Size(max = 50, message = "{Size.InqPurInquiryQuotationImportExportListVo.purchaseGuidancePriceStr}")
    private String purchaseGuidancePriceStr;
    
    @ApiModelProperty(value = "毛利率")
    @ExcelProperty(value = "毛利率", index = 11)
    @Size(max = 20, message = "{Size.InqPurInquiryQuotationImportExportListVo.grossMarginStr}")
    private String grossMarginStr;
    @ExcelIgnore
    @BigDecimalCustomize(scale = 4)
    private BigDecimal grossMargin;
    @ExcelIgnore
    private BigDecimal purchaseGuidancePrice;
    
    @ApiModelProperty(value = "销售指导价")
    @ExcelProperty(value = "销售指导价", index = 12)
    @Size(max = 50, message = "{Size.InqPurInquiryQuotationImportExportListVo.saleGuidancePriceStr}")
    private String saleGuidancePriceStr;
    @ExcelIgnore
    private BigDecimal saleGuidancePrice;

    @ApiModelProperty(value = "报价有效期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ExcelIgnore
    private Date quotationValidity;
    
    @ApiModelProperty(value = "报价有效期(天)")
    @ExcelProperty(value = "报价有效期（天）", index = 13)
    @Size(max = 8, message = "{Size.InqPurInquiryQuotationImportExportListVo.quotationValidityDateCountStr}")
    private String quotationValidityDateCountStr;

    @ApiModelProperty(value = "交货周期(天)")
    @ExcelProperty(value = "交货周期（天）", index = 14)
    @Size(max = 8, message = "{Size.InqPurInquiryQuotationImportExportListVo.deliveryCycleStr}")
    private String deliveryCycleStr;
    @ExcelIgnore
    private Integer deliveryCycle;


    @ApiModelProperty(value = "采购备注")
    @ExcelProperty(value = "备注", index = 15)
    @Size(max = 300, message = "{Size.InqPurInquiryQuotationImportExportListVo.purchaseRemark}")
    private String purchaseRemark;
    @ExcelIgnore
    private Long purchaseQuoterId;
    @ExcelProperty(value = "采购报价人", index = 16)
    private String purchaseQuoterName;
    @ExcelIgnore
    private Integer quotationIsQuoted;

}
