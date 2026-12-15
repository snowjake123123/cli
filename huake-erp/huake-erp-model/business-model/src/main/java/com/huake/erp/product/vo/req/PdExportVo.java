package com.huake.erp.product.vo.req;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 产品档案导出
 *
 * @author jiangzc
 * @since 2023-10-10
 */
@Getter
@Setter
public class PdExportVo implements Serializable {

    @ExcelProperty(value = "产品编码", index = 0)
    private String pdCode;

    @ExcelProperty(value = "中文名称", index = 1)
    private String pdCnName;

    @ExcelProperty(value = "英文名称", index = 2)
    private String pdEnName;

    @ExcelIgnore
    private Long categoryId;

    @ExcelProperty(value = "产品分类", index = 3)
    private String categoryName;

    @ExcelProperty(value = "中文型号", index = 4)
    private String pdCnModel;

    @ExcelProperty(value = "英文型号", index = 5)
    private String pdEnModel;

    @ExcelProperty(value = "中文规格", index = 6)
    private String specsCnName;


    @ExcelProperty(value = "英文规格", index = 7)
    private String specsEnName;

    @ExcelIgnore
    private Long brandId;

    @ExcelProperty(value = "品牌名称", index = 8)
    private String brandName;

    @ExcelProperty(value = "海关中文名", index = 9)
    private String customsCnName;

    @ExcelIgnore
    private BigDecimal valueAddedTaxValue;

    @ExcelProperty(value = "增值税", index = 10)
    private String valueAddedTax;

    @ExcelProperty(value = "海关编码", index = 11)
    private String customsCode;

    @ExcelProperty(value = "海关英文名", index = 12)
    private String customsEnName;

    @ExcelIgnore
    private BigDecimal taxRefundRateValue;

    @ExcelProperty(value = "退税率", index = 13)
    private String taxRefundRate;

    @ExcelIgnore
    private Long countryId;

    @ExcelProperty(value = "原产国家", index = 14)
    private String countryName;

    @ExcelProperty(value = "产品产地", index = 15)
    private String placeOrigin;

    @ExcelProperty(value = "计量单位", index = 17)
    private String meterUnitName;

    @ExcelIgnore
    private Integer pdType;

    @ExcelProperty(value = "产品状态", index = 20)
    private String pdTypeName;

    @ExcelProperty(value = "产品备注", index = 21)
    private String productRemark;

    //供货商相关信息

    @ExcelIgnore
    private Long supplierId;

    @ExcelProperty(value = "供货商编码", index = 22)
    private String supplierCode;

    @ExcelIgnore
    private String supplierName;

    @ExcelProperty(value = "厂家货号", index = 23)
    private String manufacturerNo;

    @ExcelProperty(value = "生产周期", index = 24)
    private String productionCycle;

    @ExcelProperty(value = "供应商备注", index = 25)
    private String supplierRemark;

}
