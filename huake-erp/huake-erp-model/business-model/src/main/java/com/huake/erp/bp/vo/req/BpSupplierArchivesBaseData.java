package com.huake.erp.bp.vo.req;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.huake.erp.business.vo.req.RowIndex;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.Size;
import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * 供货商档案导入数据实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-09-27
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
public class BpSupplierArchivesBaseData extends RowIndex {
    @Serial
    private static final long serialVersionUID = -8992263558355193478L;

    @ExcelProperty(value = "供货商编码", index = 0)
    @Size(max = 64, message = "{Size.BpSupplierArchivesBaseData.supplierCode}")
    private String supplierCode;

    @ExcelProperty(value = "供货商名称*", index = 1)
    private String supplierName;

    @ExcelProperty(value = "供货商简称", index = 2)
    @Size(max = 255, message = "{Size.BpSupplierArchivesBaseData.supplierShortName}")
    private String supplierShortName;

    @ExcelProperty(value = "分管人*", index = 3)
    private String chargeUserName;

    /**
     * 分管人id集合
     **/
    @ExcelIgnore
    private List<Long> chargeUserIds;

    @ExcelProperty(value = "供货商分类", index = 4)
    @Size(max = 255, message = "{Size.BpSupplierArchivesBaseData.categoryName}")
    private String categoryName;

    /**
     * 分类id
     */
    @ExcelIgnore
    private String categoryId;

    @ExcelProperty(value = "供货商等级", index = 5)
    private String levelName;

    /**
     * 供货商等级
     **/
    @ExcelIgnore
    private Integer supplierLevel;

    @ExcelProperty(value = "创建人", index = 6)
    private String createName;

    /**
     * 创建人id
     */
    @ExcelIgnore
    private Long createBy;

    @ExcelProperty(value = "创建日期", index = 7)
    private String createTimeStr;

    /**
     * 创建日期
     **/
    @ExcelIgnore
    private Date createTime;

    @ExcelProperty(value = "国家", index = 8)
    private String countryName;

    @ExcelProperty(value = "省/洲", index = 9)
    private String provinceName;

    @ExcelProperty(value = "城市", index = 10)
    private String cityName;

    @ExcelProperty(value = "经营地址", index = 11)
    private String businessAddress;

    @ExcelProperty(value = "生产地址", index = 12)
    private String productionAddress;

    @ExcelProperty(value = "邮政编码", index = 13)
    private String postCode;

    @ExcelProperty(value = "公司网址", index = 14)
    @Size(max = 1000, message = "{Size.BpSupplierArchivesBaseData.supplierWebsite}")
    private String supplierWebsite;

    @ExcelProperty(value = "公司总机", index = 15)
    private String telephone;

    @ExcelProperty(value = "统一社会信用代码", index = 16)
    private String certificatesNo;

    @ExcelProperty(value = "法人代表", index = 17)
    private String legalPerson;

    @ExcelProperty(value = "成立日期", index = 18)
    private String establishDateStr;

    /**
     * 成立日期
     **/
    @ExcelIgnore
    private Date establishDate;

    @ExcelProperty(value = "联系人姓名*", index = 19)
    @Size(max = 64, message = "{Size.BpSupplierArchivesBaseData.contactName}")
    private String contactName;

    /**
     * 联系人性别 0男1女2未知
     */
    @ExcelProperty(value = "联系人性别", index = 20)
    private String sex;

    @ExcelProperty(value = "联系人电话*", index = 21)
    @Size(max = 64, message = "{Size.BpSupplierArchivesBaseData.contactTelephone}")
    private String contactTelephone;

    @ExcelProperty(value = "联系人邮箱", index = 22)
    @Size(max = 64, message = "{Size.BpSupplierArchivesBaseData.commonMail}")
    private String commonMail;

    /**
     * 是否为默认联系人
     */
    @ExcelIgnore
    private Integer isDefault;

}
