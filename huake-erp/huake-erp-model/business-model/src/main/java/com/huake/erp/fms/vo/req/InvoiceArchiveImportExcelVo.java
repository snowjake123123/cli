package com.huake.erp.fms.vo.req;

import com.alibaba.excel.annotation.ExcelProperty;
import com.huake.erp.business.vo.req.RowIndex;
import lombok.Data;
import lombok.EqualsAndHashCode;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

/**
 * 发票存根导入Excel VO
 * <p>严格对应《税务发票导入模版.xlsx》表头列顺序（index 从 0 开始），数据源为税局系统导出的《全量发票查询导出结果》-《信息汇总表》</p>
 * <p>模板表头行：第 1 行（index=0），数据从第 2 行开始（index=1）</p>
 * <p>模板中【不导入】的列（发票代码、发票号码、销方识别号、购方识别号、税收分类编码、特定业务类型、
 * 发票来源、发票票种、发票状态、发票风险等级）不做字段映射，EasyExcel 自动忽略</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class InvoiceArchiveImportExcelVo extends RowIndex {
    /**
     * 序号（模板第 0 列）
     */
    @ExcelProperty(value = "序号", index = 0)
    private String no;

    /**
     * 数电发票号码（模板第 3 列，校验发票唯一性的字段值）
     */
    @ExcelProperty(value = "*数电发票号码", index = 3)
    @NotBlank(message = "{NotBlank.InvoiceArchiveImportExcelVo.invoiceNumber}")
    @Size(max = 30, message = "{Size.InvoiceArchiveImportExcelVo.invoiceNumber}")
    private String invoiceNumber;

    /**
     * 销方名称（模板第 5 列）
     */
    @ExcelProperty(value = "销方名称", index = 5)
    @Size(max = 100, message = "{Size.InvoiceArchiveImportExcelVo.sellerName}")
    private String sellerName;

    /**
     * 购买方名称（模板第 7 列）
     */
    @ExcelProperty(value = "购买方名称", index = 7)
    @Size(max = 100, message = "{Size.InvoiceArchiveImportExcelVo.buyerName}")
    private String buyerName;

    /**
     * 开票日期（模板第 8 列，例如：2024-09-10 或者 2024/09/10）
     */
    @ExcelProperty(value = "开票日期", index = 8)
    private String invoiceDate;

    /**
     * 货物或应税劳务名称（模板第 11 列，发票票面每一项目的项目名称）
     */
    @ExcelProperty(value = "货物或应税劳务名称", index = 11)
    @Size(max = 50, message = "{Size.InvoiceArchiveImportExcelVo.itemName}")
    private String itemName;

    /**
     * 规格型号（模板第 12 列）
     */
    @ExcelProperty(value = "规格型号", index = 12)
    @Size(max = 50, message = "{Size.InvoiceArchiveImportExcelVo.specModel}")
    private String specModel;

    /**
     * 单位（模板第 13 列）
     */
    @ExcelProperty(value = "单位", index = 13)
    @Size(max = 20, message = "{Size.InvoiceArchiveImportExcelVo.unit}")
    private String unit;

    /**
     * 数量（模板第 14 列，支持导入2位小数）
     */
    @ExcelProperty(value = "数量", index = 14)
    @Size(max = 21, message = "{Size.InvoiceArchiveImportExcelVo.quantity}")
    private String quantity;

    /**
     * 单价（模板第 15 列，支持导入12位小数）
     */
    @ExcelProperty(value = "单价", index = 15)
    @Size(max = 21, message = "{Size.InvoiceArchiveImportExcelVo.unitPrice}")
    private String unitPrice;

    /**
     * 金额（不含税）（模板第 16 列，支持导入2位小数）
     */
    @ExcelProperty(value = "金额", index = 16)
    @Size(max = 31, message = "{Size.InvoiceArchiveImportExcelVo.amount}")
    private String amount;

    /**
     * 税率（模板第 17 列，支持导入2位小数）
     */
    @ExcelProperty(value = "税率", index = 17)
    @Size(max = 10, message = "{Size.InvoiceArchiveImportExcelVo.taxRate}")
    private String taxRate;

    /**
     * 税额（模板第 18 列）
     */
    @ExcelProperty(value = "税额", index = 18)
    @Size(max = 31, message = "{Size.InvoiceArchiveImportExcelVo.taxAmount}")
    private String taxAmount;

    /**
     * 价税合计（模板第 19 列，每一项目的金额+税额之和，支持导入2位小数）
     */
    @ExcelProperty(value = "价税合计", index = 19)
    @Size(max = 31, message = "{Size.InvoiceArchiveImportExcelVo.totalAmount}")
    private String totalAmount;

    /**
     * 发票票种（模板第 21 列，选项：数电发票/数电纸质发票/增值税电子专用发票/增值税电子普通发票/增值税专用发票/增值税普通发票/其他票据；
     * 非系统内票种仅提示不阻断导入，该字段导入为空）
     */
    @ExcelProperty(value = "发票票种", index = 21)
    @Size(max = 20, message = "{Size.InvoiceArchiveImportExcelVo.invoiceKind}")
    private String invoiceKind;

    /**
     * 是否正数发票（模板第 23 列，选项：1.是 2.否）
     */
    @ExcelProperty(value = "*是否正数发票", index = 23)
    @NotBlank(message = "{NotBlank.InvoiceArchiveImportExcelVo.isPositive}")
    private String isPositive;

    /**
     * 开票人（模板第 25 列）
     */
    @ExcelProperty(value = "开票人", index = 25)
    @Size(max = 10, message = "{Size.InvoiceArchiveImportExcelVo.drawer}")
    private String drawer;

    /**
     * 备注（模板第 26 列；当是否正数发票为否时，备注中的关联正数发票号码用于识别红冲关系）
     */
    @ExcelProperty(value = "备注", index = 26)
    @Size(max = 100, message = "{Size.InvoiceArchiveImportExcelVo.remark}")
    private String remark;
}
