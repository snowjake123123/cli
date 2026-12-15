package com.huake.erp.business.vo.req;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.format.DateTimeFormat;
import com.huake.erp.model.base.constants.NumberConstants;
import io.swagger.annotations.ApiModel;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serializable;
import java.util.Date;

/**
 * 采购订单导入-基础信息
 *
 * @author kimi
 * @since 2023-10-12
 **/
@Getter
@Setter
@ApiModel(description = "采购订单信息")
public class BizPurchaseBaseImportVo implements Serializable {

    @ExcelProperty(value = "单据编码", index = 0)
    @Size(max = NumberConstants.THIRTY, message = "{Size.BizPurchaseBaseImportVo.orderCode}")
    private String orderCode;


    @DateTimeFormat("yyyy-MM-dd")
    @ExcelProperty(value = "单据日期", index = 1)
    @NotNull(message = "{NotNull.BizPurchaseBaseImportVo.orderDate}")
    private Date orderDate;
    @ExcelIgnore
    private Integer purchaseType;
    @ExcelProperty(value = "采购类型", index = 2)
    @NotBlank(message = "{NotBlank.BizPurchaseBaseImportVo.purchaseTypeName}")
    @Size(max = NumberConstants.TEN, message = "{Size.BizPurchaseBaseImportVo.purchaseTypeName}")
    private String purchaseTypeName;


    @ExcelProperty(value = "供货商", index = 3)
    @NotBlank(message = "{NotBlank.BizPurchaseBaseImportVo.supplierCode}")
    @Size(max = NumberConstants.TWENTY, message = "{Size.BizPurchaseBaseImportVo.supplierCode}")
    private String supplierCode;
    @ExcelIgnore
    private Long supplierId;
    @ExcelIgnore
    private String supplierName;

    @ExcelProperty(value = "国家", index = 10)
    @Size(max = NumberConstants.FIFTY, message = "{Size.BizPurchaseBaseImportVo.countryName}")
    private String countryName;
    @ExcelIgnore
    private Long countryId;

    @ExcelProperty(value = "币别", index = 11)
    @Size(max = NumberConstants.EIGHT, message = "{Size.BizPurchaseBaseImportVo.currencyName}")
    @NotBlank(message = "{NotBlank.BizPurchaseBaseImportVo.currencyName}")
    private String currencyName;
    @ExcelIgnore
    private Long currencyId;

    @ExcelProperty(value = "源单编号", index = 8)
    @Size(max = NumberConstants.THIRTY, message = "{Size.BizPurchaseBaseImportVo.sourceOrderCode}")
    private String sourceOrderCode;
    @ExcelIgnore
    private Integer sourceType;
    @Size(max = NumberConstants.TWENTY, message = "{Size.BizPurchaseBaseImportVo.sourceTypeName}")
    @ExcelProperty(value = "销售类型", index = 7)
    private String sourceTypeName;

    @ExcelIgnore
    private Long sourceOrderId;
    @ExcelIgnore
    private String sourceOrderBy;
    @ExcelProperty(value = "源制单人", index = 9)
    @Size(max = NumberConstants.THIRTY, message = "{Size.BizPurchaseBaseImportVo.sourcePreparedCode}")
    private String sourcePreparedCode;
    @ExcelProperty(value = "备注", index = 14)
    @Size(max = NumberConstants.ONE_HUNDRED, message = "{Size.BizPurchaseBaseImportVo.remark}")
    private String remark;
    @ExcelProperty(value = "是否含税", index = 13)
    @Size(max = NumberConstants.ONE, message = "{Size.BizPurchaseBaseImportVo.isTaxStr}")
    @NotBlank(message = "{NotBlank.BizPurchaseBaseImportVo.isTaxStr}")
    private String isTaxStr;
    @ExcelIgnore
    private Boolean isTax;

    @ExcelProperty(value = "制单人", index = 12)
    @Size(max = NumberConstants.THIRTY, message = "{Size.BizPurchaseBaseImportVo.createCode}")
    @NotBlank(message = "{NotBlank.BizPurchaseBaseImportVo.createCode}")
    private String createCode;
    @ExcelIgnore
    private String createName;
    @ExcelIgnore
    private Long createBy;
    @ExcelProperty(value = "联系电话", index = 5)
    @Size(max = NumberConstants.THIRTY, message = "{Size.BizPurchaseBaseImportVo.contactNum}")
    private String contactNum;

    @ExcelProperty(value = "联系人", index = 4)
    @Size(max = NumberConstants.FIFTY, message = "{Size.BizPurchaseBaseImportVo.contactName}")
    private String contactName;
    @ExcelIgnore
    private String contactId;

    @ExcelProperty(value = "销售编号", index = 6)
    @Size(max = NumberConstants.THIRTY, message = "{Size.BizPurchaseBaseImportVo.saleOrderCode}")
    private String saleOrderCode;
}
