package com.huake.erp.report.vo.resp.purchase;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import io.swagger.annotations.ApiModel;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 采购对账报表导出数据实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-04-24
 */
@Getter
@Setter
@ToString
@ApiModel("采购对账报表导出数据实体类")
public class PurchaseReconciliationReportExportVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 656823856800168609L;

    @ExcelIgnore
    private String orderId;

    @ExcelProperty(value = "序号", index = 0)
    private String num;

    @ExcelProperty(value = "单据日期", index = 1)
    private String orderDate;

    @ExcelProperty(value = "采购单号", index = 2)
    private String orderCode;

    @ExcelProperty(value = "供货商名称", index = 3)
    private String supplierName;

    @ExcelProperty(value = "单据状态", index = 4)
    private String orderStatus;

    @ExcelProperty(value = "订单金额", index = 5)
    private String baseCurrencyAmount;

    @ExcelProperty(value = "制单人", index = 6)
    private String createName;

    @ExcelProperty(value = "采购部门", index = 7)
    private String deptName;

    @ExcelProperty(value = "付款状态；1：已付款，2：部分付款，3：未付款", index = 8)
    private String paymentStatus;

    @ExcelProperty(value = "已付款金额", index = 9)
    private String paidAmount;

    @ExcelProperty(value = "未付款金额", index = 10)
    private String unpaidAmount;

    @ExcelProperty(value = "入库状态 0-未入库 1-部分入库 2-已入库", index = 11)
    private String entryStatus;

    @ExcelProperty(value = "已入库金额", index = 12)
    private String entryAmount;

    @ExcelProperty(value = "发票状态 1-未收票 2-部分收票 3-已收票", index = 13)
    private String invoiceStatus;

    @ExcelProperty(value = "已收票金额", index = 14)
    private String receivedInvoiceAmount;

    @ExcelProperty(value = "未收票金额", index = 15)
    private String unreceivedInvoiceAmount;

}
