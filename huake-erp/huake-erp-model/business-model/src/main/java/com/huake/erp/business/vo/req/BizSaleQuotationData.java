package com.huake.erp.business.vo.req;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 销售报价单导入数据实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-09-26
 */
@Getter
@Setter
@ToString
public class BizSaleQuotationData implements Serializable {
    @Serial
    private static final long serialVersionUID = 4225474420792015474L;

    @ExcelProperty("单据编号")
    private String sheetCode;

    @ExcelProperty("单据日期")
    private String sheetTime;

    /**
     * 报价类型
     */
    @ExcelIgnore
    private Integer quotationType;

    @ExcelProperty("报价类型")
    private String quotationTypeName;

    /**
     * 客户id
     */
    @ExcelIgnore
    private Long customerId;

    @ExcelProperty("客户编号")
    private String customerCode;

    @ExcelIgnore
    private String customerName;

    @ExcelProperty("联系人")
    private String contactCode;

    /**
     * 联系人姓名
     */
    @ExcelIgnore
    private String contactName;

    @ExcelProperty("联系电话")
    private String contactNum;

    @ExcelIgnore
    private String currencyId;

    @ExcelProperty("币别")
    private String currencyName;

    @ExcelProperty("报价单位")
    private String quotationUnit;

    @ExcelProperty("报价部门")
    private String quotationDeptName;

    @ExcelProperty("报价人")
    private String createName;

    @ExcelProperty("报价有效期")
    private String quotationValidity;

    @ExcelProperty("结算方式")
    private String clearingFormName;

    @ExcelProperty("贸易术语")
    private String tradTermName;

    @ExcelProperty("运输方式")
    private String shippingTypeName;

    @ExcelProperty("交货日期")
    private String deliveryDate;

    @ExcelProperty("原产地")
    private String sourceArea;

    @ExcelProperty("装运港口")
    private String shippingPortName;

    @ExcelProperty("目的港口")
    private String unloadingPortName;

    @ExcelProperty("订单备注")
    private String remark;


}
