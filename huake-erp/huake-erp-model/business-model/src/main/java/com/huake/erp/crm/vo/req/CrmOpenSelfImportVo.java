package com.huake.erp.crm.vo.req;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.huake.erp.business.vo.req.RowIndex;
import com.huake.erp.crm.entity.CrmChargeUser;
import com.huake.erp.crm.entity.CrmOpenPoolDeptRelation;
import com.huake.erp.model.base.annotation.EditModel;
import com.huake.erp.model.base.annotation.FieldName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.Email;
import javax.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * @author lwk
 * @date 2025/03/31
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ApiModel(description = "公海客户档案导入信息")
@EditModel
public class CrmOpenSelfImportVo extends RowIndex implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    @ExcelIgnore
    private Long customerId;

    @ExcelProperty(value = "客户编码", index = 0)
    @Size(max = 64, message = "{Size.CrmOpenSelfImportVo.customerCode}")
    @FieldName(value = "客户编码")
    private String customerCode;

    @ExcelProperty(value = "客户名称*", index = 1)
    @Size(max = 200, message = "{Size.CrmOpenSelfImportVo.customerName}")
    private String customerName;

    @ExcelProperty(value = "客户简称", index = 2)
    @Size(max = 200, message = "{Size.CrmOpenSelfImportVo.customerShortName}")
    private String customerShortName;

    @ExcelProperty(value = "英文名称", index = 3)
    @Size(max = 200, message = "{Size.CrmOpenSelfImportVo.customerEnName}")
    private String customerEnName;

    @ExcelIgnore
    private Integer customerStatus;

    /**
     * 跟进状态label
     */
    @ExcelProperty(value = "跟进状态", index = 4)
    private String traceStatusName;

    /**
     * 跟进状态code
     */
    @ExcelIgnore
    private String traceStatus;

    /**
     * 成交状态label
     */
    @ExcelProperty(value = "成交状态", index = 5)
    private String dealStatusText;

    /**
     * 成交状态code
     */
    @ExcelIgnore
    private String dealStatus;

    @ExcelProperty(value = "原分管人", index = 6)
    @Size(max = 512, message = "{Size.CrmOpenSelfImportVo.oldChargeUserName}")
    private String oldChargeUserName;
    /**
     * 原分管人
     */
    @ExcelIgnore
    private CrmChargeUser oldChargeUser;

    @ExcelProperty(value = "所属部门", index = 7)
    @Size(max = 512, message = "{Size.CrmOpenSelfImportVo.deptName}")
    private String deptName;

    @ExcelIgnore
    private List<CrmOpenPoolDeptRelation> crmOpenPoolDeptRelationList;

    /**
     * 区域
     */
    @ApiModelProperty("区域Id")
    @ExcelIgnore
    private Integer region;
    /**
     * 区域
     */
    @ApiModelProperty("区域名称")
    @ExcelIgnore
    private String regionName;
    /**
     * 所属国家
     */
    @ApiModelProperty("所属国家id")
    @ExcelIgnore
    private Long countryId;
    /**
     * 所属国家
     */
    @ExcelProperty(value = "国家", index = 8)
    @Size(max = 50, message = "{Size.CrmOpenSelfImportVo.countryName}")
    private String countryName;
    /**
     * 所属省份|所在州
     */
    @ApiModelProperty("所属省份|所在州 id")
    @ExcelIgnore
    private Long provinceId;
    /**
     * 所属省份|所在州 名称
     */
    @ExcelProperty(value = "省州", index = 9)
    @Size(max = 255, message = "{Size.CrmOpenSelfImportVo.provinceName}")
    private String provinceName;
    /**
     * 所在城市
     */
    @ApiModelProperty("所在城市 id")
    @ExcelIgnore
    private Long cityId;
    /**
     * 所在城市
     */
    @ExcelProperty(value = "城市", index = 10)
    @Size(max = 255, message = "{Size.CrmOpenSelfImportVo.cityName}")
    private String cityName;
    /**
     * 经营地址
     */
    @ExcelProperty(value = "经营地址", index = 11)
    @Size(max = 1000, message = "{Size.CrmOpenSelfImportVo.businessAddress}")
    private String businessAddress;
    /**
     * 公司总机
     */
    @ExcelProperty(value = "公司总机", index = 12)
    @Size(max = 255, message = "{Size.CrmOpenSelfImportVo.telephone}")
    private String telephone;

    @ExcelProperty(value = "统一社会信用代码", index = 13)
    @Size(max = 64, message = "{Size.CrmOpenSelfImportVo.usciCode}")
    private String usciCode;
    /**
     * 证件类型
     */
    @ExcelIgnore
    private Long certificatesType;
    /**
     * 证件号
     */
    @ExcelIgnore
    private String certificatesNo;
    /**
     * 法人代表
     */
    @ExcelProperty(value = "法人代表", index = 14)
    @Size(max = 64, message = "{Size.CrmOpenSelfImportVo.legalPerson}")
    private String legalPerson;
    /**
     * 公司邮编
     */
    @ExcelProperty(value = "公司邮编", index = 15)
    @Size(max = 32, message = "{Size.CrmOpenSelfImportVo.postCode}")
    private String postCode;

    /**
     * 公司网址
     */
    @ExcelProperty(value = "公司网址", index = 16)
    @Size(max = 128, message = "{Size.CrmOpenSelfImportVo.website}")
    private String website;

    /**
     * 成立日期
     */
    @ExcelProperty(value = "成立日期", index = 17)
    private String establishDateStr;

    @ExcelIgnore
    private Date establishDate;

    /**
     * 客户等级
     */
    @ExcelProperty(value = "客户等级", index = 18)
    @Size(max = 11, message = "{Size.CrmOpenSelfImportVo.customerLevelName}")
    private String customerLevelName;
    /**
     * 客户等级
     */
    @ExcelIgnore
    private Integer customerLevel;
    /**
     * 客户来源
     */
    @ExcelProperty(value = "客户来源", index = 19)
    @Size(max = 100, message = "{Size.CrmOpenSelfImportVo.customerSourceName}")
    private String customerSourceName;

    @ExcelIgnore
    private Long customerSource;
    /**
     * 客户类型(字典值 sys_dict_data)
     */
    @ExcelProperty(value = "客户类型", index = 20)
    @Size(max = 128, message = "{Size.CrmOpenSelfImportVo.customerTypeName}")
    private String customerTypeName;

    /**
     * 客户类型(字典值 sys_dict_data)
     */
    @ExcelIgnore
    private String customerType;

    /**
     * 业务类型(字典值 sys_dict_data)
     */
    @ExcelProperty(value = "业务类型", index = 21)
    @Size(max = 255, message = "{Size.CrmOpenSelfImportVo.businessTypeName}")
    private String businessTypeName;
    /**
     * 经营范围
     */
    @ExcelProperty(value = "经营范围", index = 22)
    @Size(max = 1280, message = "{Size.CrmOpenSelfImportVo.businessScope}")
    private String businessScope;
    /**
     * 客户备注
     */
    @ExcelProperty(value = "备注", index = 23)
    @Size(max = 1280, message = "{Size.CrmOpenSelfImportVo.remarks}")
    private String remarks;

    /**
     * 关注产品(此处非具体产品) 多个逗号分隔
     */
    @ExcelProperty(value = "关注产品", index = 24)
    @Size(max = 512, message = "{Size.CrmOpenSelfImportVo.focusProduct}")
    private String focusProduct;
    /**
     * 业务类型(字典值 sys_dict_data)
     */
    @ExcelIgnore
    private Long businessType;

    @ApiModelProperty(value = "创建人Id", hidden = true)
    @ExcelIgnore
    private Long createBy;

    /**
     * 创建人姓名
     */
    @ExcelProperty(value = "创建人", index = 25)
    @Size(max = 255, message = "{Size.CrmOpenSelfImportVo.createName}")
    private String createName;

    @ExcelProperty(value = "创建日期", index = 26)
    private String createTimeStr;

    @ExcelIgnore
    private Date createTime;

    @ExcelIgnore
    List<CrmCustomerContactSelfImportVo> contactImportVos;

    @ExcelProperty(value = "联系人", index = 27)
    @Size(max = 64, message = "{Size.CrmOpenSelfImportVo.contactName}")
    private String contactName;

    @ApiModelProperty("是否默认联系人")
    @ExcelIgnore
    private Integer isDefault;

    @ExcelProperty(value = "主联系人", index = 28)
    @Size(max = 1, message = "{Size.CrmOpenSelfImportVo.isDefaultName}")
    private String isDefaultName;

    /**
     * 联系人性别 0男1女2未知
     */
    @ExcelProperty(value = "性别", index = 29)
    @Size(max = 2, message = "{Size.CrmOpenSelfImportVo.sexName}")
    private String sexName;
    /**
     * 联系人性别 0男1女2未知
     */
    @ExcelIgnore
    private String sex;

    @ExcelProperty(value = "联系邮箱", index = 30)
    @Email(message = "{Email.CrmOpenSelfImportVo.commonMail}")
    @Size(max = 255, message = "{Size.CrmOpenSelfImportVo.commonMail}")
    private String commonMail;

    @ExcelProperty(value = "备用邮箱", index = 31)
    @Size(max = 255, message = "{Size.CrmOpenSelfImportVo.alternativeMail}")
    private String alternativeMail;

    @ExcelProperty(value = "固定座机", index = 32)
    @Size(max = 255, message = "{Size.CrmOpenSelfImportVo.phone}")
    private String phone;

    @ExcelProperty(value = "联系电话", index = 33)
    @Size(max = 255, message = "{Size.CrmOpenSelfImportVo.cellphone}")
    private String cellphone;

    @ExcelProperty(value = "职位", index = 34)
    @Size(max = 64, message = "{Size.CrmOpenSelfImportVo.duty}")
    private String duty;

    @ExcelProperty(value = "联系人备注", index = 35)
    @Size(max = 255, message = "{Size.CrmOpenSelfImportVo.contactRemarks}")
    private String contactRemarks;
}
