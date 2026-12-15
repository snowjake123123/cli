package com.huake.erp.business.vo.req.file;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.format.DateTimeFormat;
import com.alibaba.excel.annotation.format.NumberFormat;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 出口订单基础信息导入
 *
 * @author heyangyang
 * @since 2023-10-06
 */
@Getter
@Setter
public class BizExportOrderBaseImportVo implements Serializable {

    /**
     * 单据编号
     */
    @ExcelProperty(index = 0)
    @Size(max = 64, message = "{Size.BizExportOrderBaseImportVo.code}")
    @NotBlank(message = "{NotBlank.BizExportOrderBaseImportVo.code}")
    private String code;

    /**
     * 单据日期
     */
    @ExcelProperty(index = 1)
    @NotNull(message = "{NotNull.BizExportOrderBaseImportVo.documentDate}")
    @DateTimeFormat("yyyy/MM/dd")
    private Date documentDate;

    /**
     * 销售类型(需要转换数据 销售类型 1 样品单 2 新签订单 3 复购订单 4 赠品单)
     */
    @ExcelProperty(index = 2)
    @NotBlank(message = "{NotBlank.BizExportOrderBaseImportVo.saleTypeName}")
    private String saleTypeName;

    /**
     * 客户名称
     */
    @ExcelProperty(index = 3)
    @NotBlank(message = "{NotBlank.BizExportOrderBaseImportVo.customerName}")
    private String customerName;

    /**
     * 联系人
     */
    @ExcelProperty(index = 4)
    @NotBlank(message = "{NotBlank.BizExportOrderBaseImportVo.contactName}")
    @Size(max = 64, message = "{Size.BizExportOrderBaseImportVo.contactName}")
    private String contactName;

    /**
     * 联系电话
     */
    @ExcelProperty(index = 5)
    @NotBlank(message = "{NotBlank.BizExportOrderBaseImportVo.contactPhone}")
    private String contactPhone;

    /**
     * 客户订单号
     */
    @ExcelProperty(index = 6)
    @Size(max = 64, message = "{Size.BizExportOrderBaseImportVo.customerOrderNumber}")
    private String customerOrderNumber;

    /**
     * 订单有效期
     */
    @ExcelProperty(index = 7)
    @NotNull(message = "{NotNull.BizExportOrderBaseImportVo.orderValidityPeriod}")
    @DateTimeFormat("yyyy/MM/dd")
    private Date orderValidityPeriod;

    /**
     * 币别
     */
    @ExcelProperty(index = 8)
    @NotBlank(message = "{NotBlank.BizExportOrderBaseImportVo.currencyName}")
    private String currencyName;

    /**
     * 销售方式(需要转换数据 1 赊销 2 现销 3 受托代销 4分期收款 5 委托代销)
     */
    // @ExcelProperty(index = 9)
    // private String saleMethodName;

    /**
     * 销售公司
     */
    @ExcelProperty(index = 10)
    private String orgName;

    /**
     * 销售部门
     */
    @ExcelProperty(index = 11)
    private String deptName;

    /**
     * 制单人
     */
    @ExcelProperty(index = 12)
    private String createName;

    /**
     * 贸易术语(需要转换数据 0:EXW 1:FCA 2:CPT 3:CIP 4:DAT 5:DAP 6:DDP 7:FAS 8:FOB 9:CFR 10:CIF)
     */
    @ExcelProperty(index = 13)
    private String tradeTermName;

    /**
     * 目的国
     */
    @ExcelProperty(index = 14)
    private String destinationCountryName;

    /**
     * 目的港口
     */
    @ExcelProperty(index = 15)
    private String destinationPortName;

    /**
     * 装运港口
     */
    @ExcelProperty(index = 16)
    private String portShipmentName;

    /**
     * 是否报关(需要转换数据 0 否 1 是)
     */
    @ExcelProperty(index = 17)
    private String declareCustomsName;

    /**
     * 是否商检(需要转换数据 0 否 1 是)
     */
    @ExcelProperty(index = 18)
    private String commodityInspectionName;

    /**
     * 交货日期
     */
    @ExcelProperty(index = 19)
    @DateTimeFormat("yyyy/MM/dd")
    private Date deliveryDate;

    /**
     * 订单条款
     */
    @ExcelProperty(index = 20)
    private String clauseName;

    /**
     * 条款内容
     */
    @ExcelProperty(index = 21)
    private String clauseContent;

    /**
     * 补充条款
     */
    @ExcelProperty(index = 22)
    private String replenishClauseContent;

    /**
     * 结算方式
     */
    @ExcelProperty(index = 23)
    private String settlementMethodName;

    /**
     * 是否含税(需要转换数据 0：否，1：是)
     */
    @ExcelProperty(index = 24)
    private String taxName;

    /**
     * 收款条件(需要转换数据 0 按订单收款 1 指定日期收款 2 按照账期收款)
     */
    @ExcelProperty(index = 25)
    private String collectionTermName;

    /**
     * 退税方式(需要转换数据 0 商贸 1 生产 2 不退税)
     */
    @ExcelProperty(index = 26)
    private String taxRefundMethodName;

    /**
     * 收款账户
     */
    @ExcelProperty(index = 27)
    private String collectionAccountName;

    /**
     * 账户名称
     */
    @ExcelProperty(index = 28)
    private String accountName;

    /**
     * 银行名称
     */
    @ExcelProperty(index = 29)
    private String bankName;

    /**
     * 银行账号
     */
    @ExcelProperty(index = 30)
    private String bankAccount;

    /**
     * SWIFT码
     */
    @ExcelProperty(index = 31)
    private String swiftAccount;

    /**
     * 银行地址
     */
    @ExcelProperty(index = 32)
    private String bankAddress;

    /**
     * 信用证号
     */
    @ExcelProperty(index = 33)
    private String creditCode;

    /**
     * 开证日期
     */
    @ExcelProperty(index = 34)
    @DateTimeFormat("yyyy/MM/dd")
    private Date creditDate;

    /**
     * 信用证有效期
     */
    @ExcelProperty(index = 35)
    @DateTimeFormat("yyyy/MM/dd")
    private Date validityCreditDate;

    /**
     * 信用证金额
     */
    @ExcelProperty(index = 36)
    @NumberFormat("0.00")
    private BigDecimal creditAmount;

    /**
     * 装运日期
     */
    @ExcelProperty(index = 37)
    @DateTimeFormat("yyyy/MM/dd")
    private Date shipmentDate;

    /**
     * 交单期限
     */
    @ExcelProperty(index = 38)
    private Integer collectionPeriod;

    /**
     * 期限描述
     */
    @ExcelProperty(index = 39)
    private String termDescription;

    /**
     * 正唛描述
     */
    @ExcelProperty(index = 40)
    private String frontMarkDescription;

    /**
     * 侧唛描述
     */
    @ExcelProperty(index = 41)
    private String sideMarkDescription;

    /**
     * 订单备注
     */
    @ExcelProperty(index = 42)
    private String remark;
}
