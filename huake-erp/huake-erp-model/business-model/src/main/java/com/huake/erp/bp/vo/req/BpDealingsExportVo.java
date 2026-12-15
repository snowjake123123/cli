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
public class BpDealingsExportVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 8388979391236949123L;

    @ExcelIgnore
    private String dealingsId;

    @ExcelProperty(value = "服务商编码", index = 0)
    private String dealingsCode;

    @ExcelProperty(value = "服务商名称", index = 1)
    private String dealingsName;

    @ExcelProperty(value = "服务商简称", index = 2)
    private String dealingsShortName;

    @ExcelProperty(value = "分管人", index = 3)
    private String chargeUserName;

    @ExcelProperty(value = "服务商分类", index = 4)
    private String categoryName;

    @ExcelProperty(value = "服务商等级", index = 5)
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
    private String dealingsWebsite;

    @ExcelProperty(value = "法人代表", index = 15)
    private String legalPerson;

    @ExcelProperty(value = "统一社会信用代码", index = 16)
    private String certificatesNo;

    @ExcelProperty(value = "成立日期", index = 17)
    private String establishDate;

    @ExcelProperty(value = "注册资本", index = 18)
    private String registeredCapital;

    @ExcelProperty(value = "经营范围", index = 19)
    private String businessScope;

}
