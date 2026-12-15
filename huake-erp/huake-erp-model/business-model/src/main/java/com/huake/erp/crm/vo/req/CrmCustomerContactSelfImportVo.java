package com.huake.erp.crm.vo.req;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.huake.erp.business.vo.req.RowIndex;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.Size;

/**
 * 客户档案导入vo
 *
 * @author kimi
 * @since 2023-12-27
 **/
@Getter
@Setter
@ApiModel(description = "客户档案导入信息")
public class CrmCustomerContactSelfImportVo extends RowIndex {

    @ExcelProperty(value = "联系人", index = 21)
    @Size(max = 100, message = "{Size.CrmCustomerContactSelfImportVo.contactName}")
    private String contactName;

    @ExcelIgnore
    private String contactCode;

    @ApiModelProperty("是否默认联系人")
    @ExcelIgnore
    private Integer isDefault;

    @ExcelProperty(value = "主联系人", index = 22)
    private String isDefaultName;

    /**
     * 联系人性别 0男1女2未知
     */
    @ExcelProperty(value = "性别", index = 23)
    private String sexName;
    /**
     * 联系人性别 0男1女2未知
     */
    @ExcelIgnore
    private String sex;

    @ExcelProperty(value = "电子邮件", index = 24)
    private String commonMail;

    /**
     * 备用邮箱
     */
    @ExcelIgnore
    private String alternativeMail;

    @ExcelProperty(value = "联系电话", index = 25)
    @Size(max = 100, message = "{Size.CrmCustomerContactSelfImportVo.phone}")
    private String phone;


    @ExcelProperty(value = "手机", index = 26)
    @Size(max = 100, message = "{Size.CrmCustomerContactSelfImportVo.cellphone}")
    private String cellphone;

    @ExcelProperty(value = "职位", index = 27)
    private String duty;

    @ApiModelProperty(value = "联系人备注")
    @ExcelProperty(value = "联系人备注", index = 28)
    private String remarks;

    @ApiModelProperty(value = "创建人")
    @ExcelIgnore
    private Long createBy;

    @ExcelIgnore
    @ApiModelProperty(value = "是否备用邮箱拆分联系人")
    private Boolean isSplit = false;
}
