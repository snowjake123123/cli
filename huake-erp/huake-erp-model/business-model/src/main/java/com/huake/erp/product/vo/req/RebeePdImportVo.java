package com.huake.erp.product.vo.req;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.huake.erp.business.vo.req.RowIndex;
import com.huake.erp.model.base.constants.NumberConstants;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * 产品档案导入
 *
 * @author jiangzc
 * @since 2023-08-10
 */
@Getter
@Setter
public class RebeePdImportVo extends RowIndex {

    @ExcelProperty(value = "产品图片", index = 0)
    private String pdImage;

    @ExcelProperty(value = "其他图片", index = 1)
    private String otherImage;

    @ExcelProperty(value = "产品编码", index = 2)
    @Size(max = NumberConstants.SIXTY, message = "{Size.RebeePdImportVo.pdCode}")
    private String pdCode;

    @ExcelIgnore
    private Boolean hasMainSupplier = Boolean.FALSE;

    @ExcelProperty(value = "客户货号", index = 3)
    private String customerPdCode;

    @ExcelProperty(value = "中文名", index = 4)
    @Size(max = NumberConstants.ONE_HUNDRED, message = "{Size.RebeePdImportVo.pdCnName}")
    private String pdCnName;

    @ExcelProperty(value = "中文描述", index = 5)
    private String pdCnDesc;

    @ExcelProperty(value = "英文名", index = 6)
    @Size(max = NumberConstants.ONE_HUNDRED, message = "{Size.RebeePdImportVo.pdEnName}")
    private String pdEnName;

    @ExcelProperty(value = "英文描述", index = 7)
    private String pdEnDesc;

    @ExcelProperty(value = "中文型号", index = 8)
    private String pdCnModel;

    @ExcelProperty(value = "英文型号", index = 9)
    private String pdEnModel;

    @ExcelProperty(value = "中文规格", index = 10)
    private String specsCnName;

    @ExcelProperty(value = "英文规格", index = 11)
    private String specsEnName;

    @ExcelProperty(value = "海关编码", index = 12)
    @Size(max = 255, message = "{Size.RebeePdImportVo.customsCode}")
    private String customsCode;

    @ExcelProperty(value = "海关商品(中文)", index = 13)
    @Size(max = 255, message = "{Size.RebeePdImportVo.customsPdCn}")
    private String customsPdCn;

    @ExcelProperty(value = "海关商品(英文)", index = 14)
    @Size(max = 255, message = "{Size.RebeePdImportVo.customsPdEn}")
    private String customsPdEn;

    @ExcelProperty(value = "产品简称", index = 15)
    private String pdShortName;

    @ExcelIgnore
    private Long categoryId;

    @ExcelProperty(value = "产品类别", index = 16)
    private String categoryName;

    @ExcelIgnore
    private BigDecimal taxRefundRateValue;

    @ExcelProperty(value = "退税率", index = 17)
    private String taxRefundRate;

    @ExcelIgnore
    private Long pdOwnershipId;

    @ExcelProperty(value = "产品所属", index = 18)
    private String pdOwnershipName;

    @ExcelProperty(value = "产品来源", index = 19)
    private String pdSource;

    @ExcelProperty(value = "申报品名", index = 20)
    private String pdDeclaredName;

    @ExcelProperty(value = "申报要素", index = 21)
    private String pdDeclarationElement;

    @ExcelProperty(value = "计量单位", index = 22)
    private String meterUnitName;

    @ExcelProperty(value = "备注", index = 23)
    private String remark;

    @ExcelProperty(value = "中文简介", index = 24)
    private String pdCnIntroduction;

    @ExcelProperty(value = "英文简介", index = 25)
    private String pdEnIntroduction;

    @ExcelProperty(value = "预计出成率(%)", index = 26)
    private String pdEstimatedYield;

    @ExcelProperty(value = "固定成本", index = 27)
    private String pdFixedCost;

    @ExcelProperty(value = "业务成本", index = 28)
    private String pdBusinessCost;

    @ExcelProperty(value = "产品尺寸", index = 29)
    private String pdSize;

    @ExcelProperty(value = "原厂价格", index = 30)
    private String pdOriginalPrice;

    @ExcelProperty(value = "开票品名", index = 31)
    private String pdInvoicingName;

    @ExcelProperty(value = "每个毛重", index = 32)
    private String pdUnitGrossWeight;

    @ExcelProperty(value = "每个净重", index = 33)
    private String pdUnitNetWeight;

    @ExcelProperty(value = "每个体积", index = 34)
    private String pdUnitVolume;

    @ExcelProperty(value = "每个箱数", index = 35)
    private String pdUnitContianCartonNum;

    @ExcelProperty(value = "每箱数量", index = 36)
    private String pdUnitCartonNum;

    @ExcelProperty(value = "每箱尺寸", index = 37)
    private String pdUnitCartonSize;

    @ExcelProperty(value = "每箱毛重", index = 38)
    private String pdUnitCartonGrossWeight;

    @ExcelProperty(value = "每箱净重", index = 39)
    private String pdUnitCartonNetWeight;

    @ExcelProperty(value = "每箱体积", index = 40)
    private String pdUnitCartonVolume;

    @ExcelProperty(value = "包装描述", index = 41)
    private String pdPackageDesc;

    @ExcelProperty(value = "长度单位", index = 42)
    private String lengthUnit;

    @ExcelProperty(value = "重量单位", index = 43)
    private String weightUnit;

    @ExcelProperty(value = "包装单位", index = 44)
    private String packageUnit;

    @ExcelProperty(value = "包装数量", index = 45)
    private String packageNum;

    @ExcelProperty(value = "体积小计", index = 46)
    private String volumeSubtotal;

    @ExcelProperty(value = "毛重小计", index = 47)
    private String grossWeightSubtotal;

    @ExcelProperty(value = "净重小计", index = 48)
    private String netWeightSubtotal;

    @ExcelProperty(value = "销售价格RMB", index = 49)
    private String sellingPriceRMB;

    @ExcelProperty(value = "销售价格USD", index = 50)
    private String sellingPriceUSD;

    //供货商相关信息

    @ExcelIgnore
    private Long supplierId;

    @ExcelProperty(value = "供应商", index = 51)
    @Size(max = 100, message = "{Size.RebeePdImportVo.supplierName}")
    private String supplierName;

    @ExcelProperty(value = "是否是主供应商", index = 52)
    private String isMainSupplier;

    @ExcelProperty(value = "采购价格(RMB)", index = 53)
    private String purchasePriceRMB;

    @ExcelProperty(value = "采购价格(USD)", index = 54)
    private String purchasePriceUSD;

    @ExcelProperty(value = "工厂货号", index = 55)
    private String factoryItemNum;

    @ExcelProperty(value = "是否含税", index = 56)
    private String isTax;

    @ExcelProperty(value = "增值税(%)", index = 57)
    private String addedTaxRate;

    @ExcelProperty(value = "境内货源地", index = 58)
    private String pdDomesticSource;

    @ExcelIgnore
    private Long createBy;

    @ExcelProperty(value = "创建人", index = 59)
    private String createName;
}
