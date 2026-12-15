package com.huake.erp.hr.vo.req;


import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.huake.erp.business.vo.req.RowIndex;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.util.Date;

/**
 * @author jiangzc
 * @since 2026-04-24
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
public class HrEmployeeImportDataVo extends RowIndex {

    @ExcelProperty(value = "姓名*", index = 0)
    @Size(max = 30, message = "{Size.HrEmployeeBaseData.userName}")
    @NotNull(message = "{NotNull.HrEmployeeBaseData.userName}")
    private String userName;

    @ExcelProperty(value = "英文名", index = 1)
    @Size(max = 50, message = "{Size.HrEmployeeBaseData.enName}")
    private String enName;

    @ExcelProperty(value = "联系电话*", index = 2)
    @Size(max = 25, message = "{Size.HrEmployeeBaseData.phone}")
    @NotNull(message = "{NotNull.HrEmployeeBaseData.phone}")
    private String phone;

    @ExcelProperty(value = "联系邮箱", index = 3)
    @Size(max = 80, message = "{Size.HrEmployeeBaseData.email}")
    private String email;

    @ExcelProperty(value = "微信号码", index = 4)
    @Size(max = 100, message = "{Size.HrEmployeeBaseData.wechatNo}")
    private String wechatNo;

    @ExcelProperty(value = "员工类型", index = 5)
    @Size(max = 20, message = "{Size.HrEmployeeBaseData.employeeType}")
    private String employeeTypeStr;

    @ExcelIgnore
    private Integer employeeType;

    @ExcelProperty(value = "员工状态", index = 6)
    @Size(max = 20, message = "{Size.HrEmployeeBaseData.employeeStatus}")
    private String employeeStatusStr;

    @ExcelIgnore
    private Integer employeeStatus;

    @ExcelProperty(value = "员工工号", index = 7)
    @Size(max = 50, message = "{Size.HrEmployeeBaseData.employeeNo}")
    private String employeeNo;

    @ExcelProperty(value = "入职日期", index = 8)
    private String entryDateStr;

    @ExcelIgnore
    private Date entryDate;

    @ExcelProperty(value = "转正日期", index = 9)
    private String regularDateStr;

    @ExcelIgnore
    private Date regularDate;

    @ExcelProperty(value = "所属部门", index = 10)
    @Size(max = 255, message = "{Size.HrEmployeeBaseData.deptName}")
    private String deptName;

    @ExcelIgnore
    private Long deptId;

    @ExcelProperty(value = "岗位名称", index = 11)
    @Size(max = 255, message = "{Size.HrEmployeeBaseData.postName}")
    private String postName;

    @ExcelIgnore
    private Long postId;

    @ExcelProperty(value = "直属主管", index = 12)
    private String directManagerName;

    @ExcelIgnore
    private Long directManagerId;

    @ExcelProperty(value = "分属主管", index = 13)
    private String subManagerName;

    @ExcelIgnore
    private Long subManagerId;

    @ExcelProperty(value = "工作邮箱", index = 14)
    @Size(max = 64, message = "{Size.HrEmployeeBaseData.workEmail}")
    private String workEmail;

    @ExcelProperty(value = "工作电话", index = 15)
    @Size(max = 50, message = "{Size.HrEmployeeBaseData.workPhone}")
    private String workPhone;

    @ExcelProperty(value = "工作地点", index = 16)
    @Size(max = 200, message = "{Size.HrEmployeeBaseData.workAddress}")
    private String workAddress;

    @ExcelProperty(value = "性别", index = 17)
    private String genderStr;

    @ExcelIgnore
    private String gender;

    @ExcelProperty(value = "出生日期", index = 18)
    private String birthDateStr;

    @ExcelIgnore
    private Date birthDate;

    @ExcelProperty(value = "民族", index = 19)
    @Size(max = 20, message = "{Size.HrEmployeeBaseData.nation}")
    private String nation;

    @ExcelProperty(value = "户籍地址", index = 20)
    @Size(max = 500, message = "{Size.HrEmployeeBaseData.registerAddress}")
    private String householdAddress;

    @ExcelProperty(value = "居住地址", index = 21)
    @Size(max = 500, message = "{Size.HrEmployeeBaseData.liveAddress}")
    private String residentialAddress;

    @ExcelProperty(value = "政治面貌", index = 22)
    @Size(max = 64, message = "{Size.HrEmployeeBaseData.politicalStatus}")
    private String politicalStatusStr;

    @ExcelIgnore
    private Integer politicalStatus;

    @ExcelProperty(value = "婚姻状况", index = 23)
    @Size(max = 64, message = "{Size.HrEmployeeBaseData.marriageStatus}")
    private String maritalStatusStr;

    @ExcelIgnore
    private Integer maritalStatus;

    @ExcelProperty(value = "证件类型", index = 24)
    @Size(max = 64, message = "{Size.HrEmployeeBaseData.idCardType}")
    private String idCardTypeStr;

    @ExcelIgnore
    private Integer idType;

    @ExcelProperty(value = "证件号码", index = 25)
    @Size(max = 100, message = "{Size.HrEmployeeBaseData.idCardNo}")
    private String idCardNo;

    @ExcelProperty(value = "证件有效期起始日期", index = 26)
    private String idStartDateStr;

    @ExcelIgnore
    private Date idStartDate;


    @ExcelProperty(value = "证件有效期截止日期", index = 27)
    private String idEndDateStr;

    @ExcelIgnore
    private Date idEndDate;

    @ExcelProperty(value = "首次参加工作日期", index = 28)
    private String firstWorkDateStr;

    @ExcelIgnore
    private Date firstWorkDate;

    @ExcelProperty(value = "外语语种", index = 29)
    @Size(max = 100, message = "{Size.HrEmployeeBaseData.foreignLanguage}")
    private String foreignLanguage;

    @ExcelProperty(value = "外语等级", index = 30)
    @Size(max = 20, message = "{Size.HrEmployeeBaseData.foreignLanguageLevel}")
    private String foreignLanguageLevel;

    @ExcelProperty(value = "个人社保账号", index = 31)
    @Size(max = 100, message = "{Size.HrEmployeeBaseData.socialSecurityNo}")
    private String socialSecurityAccount;

    @ExcelProperty(value = "个人公积金账号", index = 32)
    @Size(max = 100, message = "{Size.HrEmployeeBaseData.fundNo}")
    private String fundAccount;

    @ExcelProperty(value = "开户名", index = 33)
    @Size(max = 30, message = "{Size.HrEmployeeBaseData.bankUserName}")
    private String accountName;

    @ExcelProperty(value = "银行卡号", index = 34)
    @Size(max = 30, message = "{Size.HrEmployeeBaseData.bankCardNo}")
    private String bankCardNo;

    @ExcelProperty(value = "开户银行", index = 35)
    @Size(max = 100, message = "{Size.HrEmployeeBaseData.bankName}")
    private String bankName;

    @ExcelIgnore
    private Long bankId;

    @ExcelProperty(value = "开户支行", index = 36)
    @Size(max = 50, message = "{Size.HrEmployeeBaseData.bankBranchName}")
    private String bankBranch;

    @ExcelProperty(value = "紧急联系人", index = 37)
    @Size(max = 50, message = "{Size.HrEmployeeBaseData.emergencyContact}")
    private String emergencyContactName;

    @ExcelProperty(value = "紧急联系人关系", index = 38)
    @Size(max = 10, message = "{Size.HrEmployeeBaseData.emergencyRelation}")
    private String emergencyContactRelation;

    @ExcelProperty(value = "紧急联系人电话", index = 39)
    @Size(max = 20, message = "{Size.HrEmployeeBaseData.emergencyPhone}")
    private String emergencyContactPhone;

    @ExcelProperty(value = "最高学历层次", index = 40)
    @Size(max = 64, message = "{Size.HrEmployeeBaseData.educationLevel}")
    private String educationLevelStr;

    @ExcelIgnore
    private Integer educationLevel;

    @ExcelProperty(value = "最高学历学校名称", index = 41)
    @Size(max = 100, message = "{Size.HrEmployeeBaseData.schoolName}")
    private String schoolName;

    @ExcelProperty(value = "最高学历专业", index = 42)
    @Size(max = 50, message = "{Size.HrEmployeeBaseData.major}")
    private String major;

    @ExcelProperty(value = "最高学历开始日期", index = 43)
    private String educationStartDateStr;

    @ExcelIgnore
    private Date educationStartDate;

    @ExcelProperty(value = "最高学历结束日期", index = 44)
    private String educationEndDateStr;

    @ExcelIgnore
    private Date educationEndDate;

    @ExcelProperty(value = "最高学历类型", index = 45)
    @Size(max = 64, message = "{Size.HrEmployeeBaseData.educationType}")
    private String educationTypeStr;

    @ExcelIgnore
    private Integer educationType;

    @ExcelProperty(value = "前公司名称", index = 46)
    @Size(max = 100, message = "{Size.HrEmployeeBaseData.beforeCompanyName}")
    private String beforeCompanyName;

    @ExcelProperty(value = "前公司职位名称", index = 47)
    @Size(max = 50, message = "{Size.HrEmployeeBaseData.beforePostName}")
    private String beforePostName;

    @ExcelProperty(value = "离职原因", index = 48)
    @Size(max = 100, message = "{Size.HrEmployeeBaseData.leaveReason}")
    private String leaveReason;

    @ExcelProperty(value = "前工作开始日期", index = 49)
    private String beforeWorkStartDateStr;

    @ExcelIgnore
    private Date beforeWorkStartDate;

    @ExcelProperty(value = "前工作结束日期", index = 50)
    private String beforeWorkEndDateStr;

    @ExcelIgnore
    private Date beforeWorkEndDate;

    @ExcelProperty(value = "最新合同公司", index = 51)
    @Size(max = 50, message = "{Size.HrEmployeeBaseData.contractCompany}")
    private String contractCompany;

    @ExcelProperty(value = "最新合同类型", index = 52)
    @Size(max = 64, message = "{Size.HrEmployeeBaseData.contractType}")
    private String contractTypeStr;

    @ExcelIgnore
    private Long contractType;

    @ExcelProperty(value = "最新合同开始日期", index = 53)
    private String contractStartDateStr;

    @ExcelIgnore
    private Date contractStartDate;

    @ExcelProperty(value = "最新合同结束日期", index = 54)
    private String contractEndDateStr;

    @ExcelIgnore
    private Date contractEndDate;

    @ExcelIgnore
    private Boolean skip = false;

    @ExcelIgnore
    private Boolean skipEducation = false;

    @ExcelIgnore
    private Boolean skipWorkExp = false;

    @ExcelIgnore
    private Boolean skipContract = false;

    @ExcelIgnore
    private Long educationDuplicateId;
    @ExcelIgnore
    private Long workExpDuplicateId;
    @ExcelIgnore
    private Long contractDuplicateId;

    @ExcelIgnore
    private Long existingEmployeeId;
}
