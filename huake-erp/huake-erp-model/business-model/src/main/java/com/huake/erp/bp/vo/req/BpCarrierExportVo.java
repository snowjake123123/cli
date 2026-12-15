package com.huake.erp.bp.vo.req;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-10-13
 */
@Getter
@Setter
@ToString
public class BpCarrierExportVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 3219074051741250985L;

    @ExcelIgnore
    private String carrierId;

    @ExcelProperty(value = "承运商编码", index = 0)
    private String carrierCode;

    @ExcelProperty(value = "承运商名称", index = 1)
    private String carrierName;

    @ExcelProperty(value = "承运商简称", index = 2)
    private String carrierShortName;

    @ExcelProperty(value = "分管人", index = 3)
    private String chargeUserName;

    @ExcelProperty(value = "承运商分类", index = 4)
    private String categoryName;

    @ExcelProperty(value = "承运商等级", index = 5)
    private String levelName;

    @ExcelProperty(value = "创建人", index = 6)
    private String createName;

    @ExcelProperty(value = "创建日期", index = 7)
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

    @ExcelProperty(value = "邮政编码", index = 13)
    private String postCode;

    @ExcelProperty(value = "公司网址", index = 14)
    private String carrierWebsite;

    @ExcelProperty(value = "法人代表", index = 15)
    private String legalPerson;

    @ExcelProperty(value = "统一社会信用代码", index = 16)
    private String certificatesNo;

    @ExcelProperty(value = "成立日期", index = 17)
    private String establishDate;

    @ExcelProperty(value = "注册资本", index = 18)
    private String registeredCapital;

    @ExcelProperty(value = "客服总机", index = 19)
    private String serviceTelephone;

    @ExcelProperty(value = "经营范围", index = 20)
    private String businessScope;

    @ExcelProperty(value = "备注", index = 21)
    private String remarks;

}
