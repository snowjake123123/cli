package com.huake.erp.business.vo.req;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.huake.erp.model.base.constants.NumberConstants;
import io.swagger.annotations.ApiModel;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.DecimalMax;
import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * 采购订单导入-产品信息
 *
 * @author kimi
 * @since 2023-10-12
 **/
@Getter
@Setter
@ApiModel(description = "采购订单-产品信息")
public class BizPurchaseProductImportVo {

    @ExcelProperty(value = "单据编号", index = 0)
    @Size(max = NumberConstants.THIRTY, message = "{Size.BizPurchaseProductImportVo.orderCode}")
    @NotBlank(message = "{NotBlank.BizPurchaseProductImportVo.orderCode}")
    private String orderCode;

    @ExcelProperty(value = "产品编码", index = 1)
    @Size(max = NumberConstants.THIRTY, message = "{Size.BizPurchaseProductImportVo.pdCode}")
    @NotBlank(message = "{NotBlank.BizPurchaseProductImportVo.pdCode}")
    private String pdCode;
    @ExcelIgnore
    private Long pdId;

    @ExcelIgnore
    private Long skuPdId;

    @ExcelProperty(value = "sku编码", index = 2)
    @Size(max = NumberConstants.THIRTY, message = "{Size.BizPurchaseProductImportVo.skuPdCode}")
    @NotBlank(message = "{NotBlank.BizPurchaseProductImportVo.skuPdCode}")
    private String skuPdCode;

    @ExcelProperty(value = "中文名称", index = 3)
    @Size(max = NumberConstants.FIFTY, message = "{Size.BizPurchaseProductImportVo.pdCnName}")
    @NotBlank(message = "{NotBlank.BizPurchaseProductImportVo.pdCnName}")
    private String pdCnName;

    @ExcelProperty(value = "中文型号", index = 4)
    @Size(max = NumberConstants.ONE_HUNDRED, message = "{Size.BizPurchaseProductImportVo.pdCnModel}")
    @NotBlank(message = "{NotBlank.BizPurchaseProductImportVo.pdCnModel}")
    private String pdCnModel;

    @ExcelProperty(value = "中文规格", index = 5)
    @NotBlank(message = "{NotBlank.BizPurchaseProductImportVo.specsCnName}")
    private String specsCnName;

    @ExcelProperty(value = "采购数量", index = 6)
    @Min(value = 0, message = "{Min.BizPurchaseProductImportVo.purchaseNum}")
    @Max(value = 99999, message = "{Max.BizPurchaseProductImportVo.purchaseNum}")
    @NotNull(message = "{NotNull.BizPurchaseProductImportVo.purchaseNum}")
    private BigDecimal purchaseNum;

    @ExcelProperty(value = "计量单位", index = 7)
    @Size(max = NumberConstants.FIFTEEN, message = "{Size.BizPurchaseProductImportVo.meterUnitName}")
    @NotBlank(message = "{NotBlank.BizPurchaseProductImportVo.meterUnitName}")
    private String meterUnitName;

    @ExcelProperty(value = "单价", index = 8)
    @DecimalMin(value = NumberConstants.STR_MIN_AMOUNT, message = "单价不能小于{value}")
    @DecimalMax(value = NumberConstants.STR_MAX_AMOUNT, message = "单价不能超过{value}")
    @NotNull(message = "{NotNull.BizPurchaseProductImportVo.unitPrice}")
    private BigDecimal unitPrice;

    @ExcelProperty(value = "金额", index = 9)
    @DecimalMax(value = NumberConstants.STR_MAX_AMOUNT, message = "金额不能超过{value}")
    @DecimalMin(value = NumberConstants.STR_MIN_AMOUNT, message = "金额不能小于{value}")
    @NotNull(message = "{NotNull.BizPurchaseProductImportVo.orderPrice}")
    private BigDecimal orderPrice;

    @ExcelIgnore
    private String countryId;

    @ExcelProperty(value = "币别", index = 10)
    @Size(max = NumberConstants.TEN, message = "{Size.BizPurchaseProductImportVo.currencyName}")
    @NotBlank(message = "{NotBlank.BizPurchaseProductImportVo.currencyName}")
    private String currencyName;
    @ExcelIgnore
    private Long currencyId;
    @ExcelProperty(value = "厂家货号", index = 11)
    @Size(max = NumberConstants.FIFTY, message = "{Size.BizPurchaseProductImportVo.factoryId}")
    private String factoryId;

    @ExcelProperty(value = "交货周期", index = 12)
    @Size(max = 5, message = "{Size.BizPurchaseProductImportVo.deliveryCycleStr}")
    private String deliveryCycleStr;
    @ExcelIgnore
    private Integer deliveryCycle;
}
