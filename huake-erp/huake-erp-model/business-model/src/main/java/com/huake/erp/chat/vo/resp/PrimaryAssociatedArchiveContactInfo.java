package com.huake.erp.chat.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

/**
 * @author jiangzc
 * @since 2025-11-25
 */
@Getter
@Setter
public class PrimaryAssociatedArchiveContactInfo implements Serializable {

    @ApiModelProperty
    private Long associatedContactId;

    /**
     * 关联状态：主关联 / 普通关联 / 未关联
     */
    @ApiModelProperty("关联状态：主关联 / 普通关联 / 未关联")
    private Integer relationStatus;

    /**
     * 是否默认联系人（true / false）
     */
    @ApiModelProperty(value = "是否默认联系人 0是 1否")
    private Integer isDefault;

    /**
     * 姓名
     */
    @ApiModelProperty("联系人姓名")
    private String contactName;

    /**
     * 性别
     */
    @ApiModelProperty(value = "联系人性别 0男1女0未知")
    private Integer sex;

    /**
     * 职务
     */
    @ApiModelProperty("职务")
    private String duty;

    /**
     * 联系电话
     */
    @ApiModelProperty("联系电话")
    private String phone;

    /**
     * 联系邮箱
     */
    @ApiModelProperty("联系邮箱")
    private String commonMail;

    /**
     * 备用邮箱
     */
    @ApiModelProperty("备用邮箱")
    private String alternativeMail;

    /**
     * WhatsApp 账号（可为手机号或用户名）
     */
    @ApiModelProperty("WhatsApp 账号")
    private String whatsApp;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;
}
