package com.huake.erp.crm.vo.req;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.huake.erp.business.vo.req.RowIndex;
import com.huake.erp.model.base.annotation.EditModel;
import com.huake.erp.model.base.annotation.FieldName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.Size;

/**
 * 睿贝客户档案导入vo
 *
 * @author kimi
 * @since 2023-12-27
 **/
@Getter
@Setter
@ApiModel(description = "睿贝客户档案导入信息")
@EditModel
public class RebeeCustomerContactImportVo extends RowIndex {

    @ExcelProperty(value = "客户编码", index = 0)
    @FieldName(value = "客户编码")
    private String customerCode;

    @ExcelProperty(value = "联系人", index = 19)
    @Size(max = 100, message = "{Size.RebeeCustomerContactImportVo.contactName}")
    private String contactName;
    @ExcelIgnore
    private String contactCode;

    @ApiModelProperty("联系人是否默认")
    @ExcelIgnore
    private Integer isDefault;
    @ExcelProperty(value = "主联系人", index = 20)
    private String isDefaultName;

    /**
     * 联系人性别 0男1女2未知
     */
    @ExcelProperty(value = "性别", index = 21)
    private String sexName;
    /**
     * 联系人性别 0男1女2未知
     */
    @ExcelIgnore
    private String sex;

    @ExcelProperty(value = "电子邮件", index = 22)
    private String commonMail;

    /**
     * 备用邮箱
     */
    @ExcelIgnore
    private String alternativeMail;

    /**
     * 备注
     */
    @ExcelIgnore
    private String mailRemarks;

    @ExcelProperty(value = "电话", index = 23)
    @Size(max = 100, message = "{Size.RebeeCustomerContactImportVo.phone}")
    private String phone;

    @ExcelProperty(value = "手机", index = 24)
    @Size(max = 100, message = "{Size.RebeeCustomerContactImportVo.cellphone}")
    private String cellphone;

    @ExcelProperty(value = "职位", index = 25)
    private String duty;

    @ApiModelProperty(value = "TradeManager")
    @ExcelProperty(value = "TradeManager", index = 26)
    @Size(max = 100, message = "{Size.RebeeCustomerContactImportVo.tradeManager}")
    private String tradeManager;

    @ApiModelProperty(value = "Skype")
    @ExcelProperty(value = "Skype", index = 27)
    @Size(max = 100, message = "{Size.RebeeCustomerContactImportVo.skype}")
    private String skype;

    @ExcelProperty(value = "Whatsapp", index = 29)
    @Size(max = 100, message = "{Size.RebeeCustomerContactImportVo.whatsapp}")
    private String whatsapp;

    @ExcelProperty(value = "QQ", index = 30)
    @Size(max = 100, message = "{Size.RebeeCustomerContactImportVo.qq}")
    private String qq;

    @ExcelProperty(value = "微信", index = 31)
    @Size(max = 100, message = "{Size.RebeeCustomerContactImportVo.wechat}")
    private String wechat;

    @ApiModelProperty(value = "Facebook")
    @ExcelProperty(value = "facebook", index = 32)
    @Size(max = 100, message = "{Size.RebeeCustomerContactImportVo.facebook}")
    private String facebook;

    @ApiModelProperty(value = "Linkedin")
    @Size(max = 100, message = "{Size.RebeeCustomerContactImportVo.linkedin}")
    @ExcelProperty(value = "linkedin", index = 33)
    private String linkedin;

    @ApiModelProperty(value = "Twitter")
    @Size(max = 100, message = "{Size.RebeeCustomerContactImportVo.twitter}")
    @ExcelProperty(value = "twitter", index = 34)
    private String twitter;

    @ApiModelProperty(value = "联系人备注")
    @ExcelProperty(value = "联系人备注", index = 35)
    private String contactRemarks;

}
