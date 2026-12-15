package com.huake.erp.fms.declaration.vo.req;

import com.alibaba.excel.annotation.ExcelProperty;
import com.huake.erp.business.vo.req.RowIndex;
import lombok.Data;
import lombok.EqualsAndHashCode;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

/**
 * 退税申报单导入Excel VO。
 * <p>按表头列名匹配（不按列索引），兼容出口退税官方 24 列申报表与 13 列简版模板。</p>
 * <p>表头行：第 1 行（index=0），数据从第 2 行开始（index=1）</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class TaxRefundDeclarationImportExcelVo extends RowIndex {

    /**
     * 申报年月（模板列1），6位数字如202608，与申报批次拼接为申报批次号
     */
    @ExcelProperty(value = "申报年月")
    @NotBlank(message = "{NotBlank.TaxRefundDeclarationImportExcelVo.yearMonth}")
    @Pattern(regexp = "\\d{6}", message = "{Pattern.TaxRefundDeclarationImportExcelVo.yearMonth}")
    private String yearMonth;

    /**
     * 申报批次（模板列2），1-3位数字如001
     */
    @ExcelProperty(value = "申报批次")
    @NotBlank(message = "{NotBlank.TaxRefundDeclarationImportExcelVo.batchSeq}")
    @Pattern(regexp = "\\d{1,3}", message = "{Pattern.TaxRefundDeclarationImportExcelVo.batchSeq}")
    private String batchSeq;

    /**
     * 出口发票号（模板列3），非必填
     */
    @ExcelProperty(value = "出口发票号")
    @Size(max = 30, message = "{Size.TaxRefundDeclarationImportExcelVo.exportInvoiceNo}")
    private String exportInvoiceNo;

    /**
     * 退税额（模板列4），数字2位小数且大于0，同批次汇总为预估退税总额
     */
    @ExcelProperty(value = "退税额")
    @NotBlank(message = "{NotBlank.TaxRefundDeclarationImportExcelVo.refundAmount}")
    private String refundAmount;

    /**
     * 出口货物报关单号（模板列5），官方格式为18位报关单号+商品项号，需在系统内已存在
     */
    @ExcelProperty(value = "出口货物报关单号")
    @NotBlank(message = "{NotBlank.TaxRefundDeclarationImportExcelVo.customsNo}")
    @Size(max = 32, message = "{Size.TaxRefundDeclarationImportExcelVo.customsNo}")
    private String customsNo;

    /**
     * 代理出口货物证明号（模板列6），非必填
     */
    @ExcelProperty(value = "代理出口货物证明号")
    @Size(max = 32, message = "{Size.TaxRefundDeclarationImportExcelVo.agencyExportCertNo}")
    private String agencyExportCertNo;

    /**
     * 出口日期（模板列7），兼容yyyy-MM-dd和Excel默认的yyyy/MM/dd格式，非法格式阻断
     */
    @ExcelProperty(value = "出口日期")
    @NotBlank(message = "{NotBlank.TaxRefundDeclarationImportExcelVo.exportDate}")
    private String exportDate;

    /**
     * 出口商品代码（模板列8），HS编码，申报状态聚合键
     */
    @ExcelProperty(value = "出口商品代码")
    @NotBlank(message = "{NotBlank.TaxRefundDeclarationImportExcelVo.hsCode}")
    @Size(max = 12, message = "{Size.TaxRefundDeclarationImportExcelVo.hsCode}")
    private String hsCode;

    /**
     * 出口商品名称（模板列9）
     */
    @ExcelProperty(value = "出口商品名称")
    @NotBlank(message = "{NotBlank.TaxRefundDeclarationImportExcelVo.productName}")
    @Size(max = 100, message = "{Size.TaxRefundDeclarationImportExcelVo.productName}")
    private String productName;

    /**
     * 计量单位（模板列10）
     */
    @ExcelProperty(value = "计量单位")
    @NotBlank(message = "{NotBlank.TaxRefundDeclarationImportExcelVo.unit}")
    @Size(max = 10, message = "{Size.TaxRefundDeclarationImportExcelVo.unit}")
    private String unit;

    /**
     * 出口数量（模板列11），数字4位小数且大于0
     */
    @ExcelProperty(value = "出口数量")
    @NotBlank(message = "{NotBlank.TaxRefundDeclarationImportExcelVo.exportQuantity}")
    private String exportQuantity;

    /**
     * 美元离岸价（模板列12），数字2位小数且大于0
     */
    @ExcelProperty(value = "美元离岸价")
    @NotBlank(message = "{NotBlank.TaxRefundDeclarationImportExcelVo.usdFobAmount}")
    private String usdFobAmount;

    /**
     * 是否暂不办理（模板列13），是/否，暂不办理行保留记录但不参与退税计算
     */
    @ExcelProperty(value = "是否暂不办理")
    private String suspendFlag;
}
