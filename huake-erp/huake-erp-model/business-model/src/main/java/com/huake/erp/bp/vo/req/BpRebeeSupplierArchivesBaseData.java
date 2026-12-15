package com.huake.erp.bp.vo.req;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.huake.erp.business.vo.req.RowIndex;
import io.swagger.annotations.ApiModel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.Size;
import java.io.Serial;

/**
 * rebee供货商档案导入数据实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-09-27
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel("rebee供货商档案导入数据实体类")
public class BpRebeeSupplierArchivesBaseData extends RowIndex {
    @Serial
    private static final long serialVersionUID = -8992263558355193478L;

    @ExcelProperty(value = "供应商编码", index = 0)
    @Size(max = 64, message = "{Size.BpRebeeSupplierArchivesBaseData.supplierCode}")
    private String supplierCode;

    @ExcelProperty(value = "供应商名称", index = 1)
    private String supplierName;

    @ExcelProperty(value = "简称", index = 2)
    @Size(max = 255, message = "{Size.BpRebeeSupplierArchivesBaseData.supplierShortName}")
    private String supplierShortName;

    @ExcelProperty(value = "所属分组", index = 3)
    @Size(max = 255, message = "{Size.BpRebeeSupplierArchivesBaseData.categoryName}")
    private String categoryName;

    @ExcelProperty(value = "供应商电话", index = 4)
    @Size(max = 32, message = "{Size.BpRebeeSupplierArchivesBaseData.telephone}")
    private String telephone;

    @ExcelProperty(value = "供应商地址", index = 6)
    @Size(max = 255, message = "{Size.BpRebeeSupplierArchivesBaseData.businessAddress}")
    private String businessAddress;

    @ExcelProperty(value = "邮编", index = 8)
    @Size(max = 32, message = "{Size.BpRebeeSupplierArchivesBaseData.postCode}")
    private String postCode;

    @ExcelProperty(value = "区域", index = 9)
    @Size(max = 64, message = "{Size.BpRebeeSupplierArchivesBaseData.region}")
    private String region;

    @ExcelProperty(value = "主营产品", index = 10)
    @Size(max = 255, message = "{Size.BpRebeeSupplierArchivesBaseData.mainProduct}")
    private String mainProduct;

    @ExcelProperty(value = "企业法人", index = 11)
    @Size(max = 64, message = "{Size.BpRebeeSupplierArchivesBaseData.legalPerson}")
    private String legalPerson;

    @ExcelProperty(value = "供应商等级", index = 12)
    private String levelName;

    @ExcelProperty(value = "供应商网站", index = 13)
    @Size(max = 255, message = "{Size.BpRebeeSupplierArchivesBaseData.supplierWebsite}")
    private String supplierWebsite;

    @ExcelProperty(value = "供应商登记号", index = 14)
    @Size(max = 64, message = "{Size.BpRebeeSupplierArchivesBaseData.certificatesNo}")
    private String certificatesNo;

    @ExcelProperty(value = "备注", index = 15)
    private String companyProfile;

    @ExcelProperty(value = "联系人姓名", index = 16)
    @Size(max = 64, message = "{Size.BpRebeeSupplierArchivesBaseData.contactName}")
    private String contactName;

    @ExcelProperty(value = "联系人Email", index = 17)
    @Size(max = 64, message = "{Size.BpRebeeSupplierArchivesBaseData.commonMail}")
    private String commonMail;

    @ExcelProperty(value = "主联系人", index = 18)
    private String minContact;

    /**
     * 是否默认
     */
    @ExcelIgnore
    private Integer isDefault;

    /**
     * 联系人性别 0男1女2未知
     */
    @ExcelProperty(value = "性别", index = 19)
    private String sex;

    @ExcelProperty(value = "联系人手机", index = 20)
    @Size(max = 64, message = "{Size.BpRebeeSupplierArchivesBaseData.phone}")
    private String phone;

    @ExcelProperty(value = "联系人电话", index = 21)
    @Size(max = 64, message = "{Size.BpRebeeSupplierArchivesBaseData.contactTelephone}")
    private String contactTelephone;

    @ExcelProperty(value = "TradeManager", index = 22)
    @Size(max = 64, message = "{Size.BpRebeeSupplierArchivesBaseData.tradeManager}")
    private String tradeManager;

    @ExcelProperty(value = "Skype", index = 23)
    @Size(max = 64, message = "{Size.BpRebeeSupplierArchivesBaseData.skype}")
    private String skype;

    @ExcelProperty(value = "QQ", index = 24)
    @Size(max = 64, message = "{Size.BpRebeeSupplierArchivesBaseData.qq}")
    private String qq;

    @ExcelProperty(value = "开户银行", index = 25)
    @Size(max = 255, message = "{Size.BpRebeeSupplierArchivesBaseData.bankOfDeposit}")
    private String bankOfDeposit;

    @ExcelProperty(value = "开户行网点", index = 26)
    @Size(max = 500, message = "{Size.BpRebeeSupplierArchivesBaseData.bankAddress}")
    private String bankAddress;

    @ExcelProperty(value = "银行帐号", index = 27)
    @Size(max = 64, message = "{Size.BpRebeeSupplierArchivesBaseData.bankAccount}")
    private String bankAccount;

    @ExcelProperty(value = "账户名", index = 28)
    @Size(max = 64, message = "{Size.BpRebeeSupplierArchivesBaseData.accountName}")
    private String accountName;

    @ExcelProperty(value = "SWIFT CODE", index = 31)
    @Size(max = 100, message = "{Size.BpRebeeSupplierArchivesBaseData.swiftAccount}")
    private String swiftAccount;

    @ExcelProperty(value = "联行号码", index = 32)
    @Size(max = 100, message = "{Size.BpRebeeSupplierArchivesBaseData.unionPayNo}")
    private String unionPayNo;

    @ExcelProperty(value = "分管人", index = 33)
    private String chargeUserName;

    @ExcelProperty(value = "生产地址", index = 35)
    @Size(max = 255, message = "{Size.BpRebeeSupplierArchivesBaseData.productionAddress}")
    private String productionAddress;

}
