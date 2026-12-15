package com.huake.erp.bp.vo.req;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 供货商档案导出
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-10-12
 */
@Getter
@Setter
public class BpSupplierExportVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 3036383747672713337L;

    @ExcelIgnore
    private String supplierId;

    @ExcelProperty(value = "供货商编码", index = 0)
    private String supplierCode;

    @ExcelProperty(value = "供货商名称", index = 1)
    private String supplierName;

    @ExcelProperty(value = "供货商简称", index = 2)
    private String supplierShortName;

    @ExcelProperty(value = "分管人", index = 3)
    private String chargeUserName;

    @ExcelProperty(value = "供货商分类名称", index = 4)
    private String categoryName;

    @ExcelProperty(value = "供货商等级", index = 5)
    private String levelName;

    @ExcelProperty(value = "创建人", index = 6)
    private String createName;

    @ExcelProperty(value = "创建日期", index = 7)
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private String createTime;

    @ExcelProperty(value = "地理区域", index = 8)
    private String region;

    @ExcelProperty(value = "国家", index = 9)
    private String countryName;

    @ExcelProperty(value = "省/州", index = 10)
    private String provinceName;

    @ExcelProperty(value = "城市", index = 11)
    private String cityName;

    @ExcelProperty(value = "经营地址", index = 12)
    private String businessAddress;

    @ExcelProperty(value = "生产地址", index = 13)
    private String productionAddress;

    @ExcelProperty(value = "邮政编码", index = 14)
    private String postCode;

    @ExcelProperty(value = "公司网址", index = 15)
    private String supplierWebsite;

    @ExcelProperty(value = "公司总机", index = 16)
    private String telephone;

    @ExcelProperty(value = "统一社会信用代码", index = 17)
    private String certificatesNo;

    @ExcelProperty(value = "法人代表", index = 18)
    private String legalPerson;

    @ExcelProperty(value = "成立日期", index = 19)
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private String establishDate;

    @ExcelProperty(value = "注册资本", index = 20)
    private String registeredCapital;

    @ExcelProperty(value = "经营类型", index = 21)
    private String operateTypeName;

    @ExcelProperty(value = "经营范围", index = 22)
    private String businessScope;

    @ExcelProperty(value = "公司简介", index = 23)
    private String companyProfile;

    @ExcelProperty(value = "主营产品", index = 24)
    private String mainProduct;

}
