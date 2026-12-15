package com.huake.erp.wecom.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.Date;

/**
 * 企微客户主关联档案联系人。
 *
 * @author sunxk
 * @since 2026-08-13
 */
@Data
public class ExternalCustomerArchiveContactRespVo {

    @ApiModelProperty("ERP档案联系人ID")
    private Long archiveContactId;

    @ApiModelProperty("关联状态：0主关联、1普通关联、2未关联")
    private Integer relationStatus;

    @ApiModelProperty("联系人状态：0启用、1禁用")
    private Integer contactStatus;

    @ApiModelProperty("是否默认联系人：0是、1否")
    private Integer isDefault;

    @ApiModelProperty("联系人姓名")
    private String contactName;

    @ApiModelProperty("联系人性别：0男、1女")
    private Integer sex;

    @ApiModelProperty("职务")
    private String duty;

    @ApiModelProperty("联系电话")
    private String phone;

    @ApiModelProperty("联系邮箱")
    private String commonMail;

    @ApiModelProperty("备用邮箱")
    private String alternativeMail;

    @ApiModelProperty("WhatsApp账号")
    private String whatsApp;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;
}
