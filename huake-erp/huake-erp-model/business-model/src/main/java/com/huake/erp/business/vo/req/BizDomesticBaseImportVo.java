package com.huake.erp.business.vo.req;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

/**
 * 内销订单基础信息导入
 *
 * @author jiangzc
 * @since 2023-09-25
 */
@Getter
@Setter
public class BizDomesticBaseImportVo implements Serializable {

    //基础信息相关

    @ExcelIgnore
    private Long orderId;

    @ExcelProperty(value = "单据编码", index = 0)
    private String orderCode;

    @ExcelIgnore
    private Date orderTime;

    @ExcelProperty(value = "单据日期", index = 1)
    private String orderTimeStr;

    @ExcelIgnore
    private Integer saleType;

    @ExcelProperty(value = "销售类型", index = 2)
    private String saleTypeStr;

    @ExcelIgnore
    private Long customerId;

    @ExcelProperty(value = "客户编码", index = 3)
    private String customerCode;

    @ExcelIgnore
    private String customerName;

    @ExcelIgnore
    private Long customerUserId;

    @ExcelProperty(value = "联系人", index = 4)
    private String customerUser;

    @ExcelProperty(value = "联系电话", index = 5)
    private String customerNumber;

    @ExcelProperty(value = "客户订单号", index = 6)
    private String customerOrderNumber;

    @ExcelIgnore
    private Date validityPeriod;

    @ExcelProperty(value = "订单有效期", index = 7)
    private String validityPeriodStr;

/*    @ExcelProperty(value = "销售方式", index = 8)
    private String saleMode;*/

    @ExcelIgnore
    private Long saleCompanyId;

    @ExcelProperty(value = "销售公司", index = 9)
    private String saleCompany;

    @ExcelIgnore
    private Long saleDepartmentId;

    @ExcelIgnore
    private String saleDepartment;

    @ExcelProperty(value = "销售公司编码", index = 10)
    private String saleDepartmentCode;

    @ExcelIgnore
    private Long preparedBy;

    @ExcelProperty(value = "制单人", index = 11)
    private String preparedName;

    @ExcelIgnore
    private Date deliveryDate;

    @ExcelProperty(value = "交货日期", index = 12)
    private String deliveryDateStr;

    //交易信息

    @ExcelIgnore
    private Long clauseId;

    @ExcelIgnore
    private String clauseName;

    @ExcelProperty(value = "订单条款编码", index = 13)
    private String clauseCode;

    @ExcelProperty(value = "条款内容", index = 14)
    private String clauseContent;

    @ExcelProperty(value = "补充条款", index = 15)
    private String replenishClauseContent;

    //财务信息

    @ExcelIgnore
    private Long settlementMethodId;

    @ExcelProperty(value = "结算方式", index = 16)
    private String settlementMethodName;

    @ExcelIgnore
    private Boolean isInvoice;

    @ExcelProperty(value = "是否开票", index = 17)
    private String invoiceStr;

    @ExcelIgnore
    private Boolean isTax;

    @ExcelProperty(value = "是否含税", index = 18)
    private String taxStr;

    @ExcelIgnore
    private Integer collectionTerm;

    @ExcelProperty(value = "收款条件", index = 19)
    private String collectionTermStr;

    @ExcelIgnore
    private Long collectionAccountId;

    @ExcelProperty(value = "收款账户", index = 20)
    private String collectionAccountName;

    @ExcelProperty(value = "账户名称", index = 21)
    private String accountName;

    @ExcelProperty(value = "银行名称", index = 22)
    private String bankName;

    @ExcelProperty(value = "银行账号", index = 23)
    private String bankAccount;

    @ExcelProperty(value = "银行地址", index = 24)
    private String bankAddress;

    //唛头信息

    @ExcelProperty(value = "正唛描述", index = 25)
    private String frontMarkDescription;

    @ExcelProperty(value = "侧唛描述", index = 26)
    private String sideMarkDescription;

    @ExcelProperty(value = "订单备注", index = 27)
    private String remark;

}
