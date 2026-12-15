package com.huake.erp.mail.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serial;

/**
 * 邮件模板信息表(MailTemplate)实体类
 *
 * @author sunxk
 * @since 2023-02-07
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName(value = "mail_template")
@ApiModel(value = "MailTemplate", description = "邮件模板信息表")
public class MailTemplate extends BaseModel {

    @Serial
    private static final long serialVersionUID = 411271421212400131L;

    @ApiModelProperty("模板id")
    @TableId
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.MailTemplate.templateId}")
    private Long templateId;

    @ApiModelProperty("模板名称")
    @NotBlank(message = "{NotBlank.MailTemplate.templateName}")
    private String templateName;

    @ApiModelProperty("模板类型 0-公司级 1-个人")
    @NotNull(message = "{NotNull.MailTemplate.templateType}")
    private Integer templateType;

    @ApiModelProperty("邮件模板内容")
    @NotBlank(message = "{NotBlank.MailTemplate.templateContent}")
    private String templateContent;

    @ApiModelProperty("使用频次")
    private Integer useFrequency = 0;

    @ApiModelProperty("邮箱账号id 仅模板类型为个人时需要")
    private Long accountId;

    @ApiModelProperty("使用部门")
    private String deptIds;

    @ApiModelProperty("使用角色")
    private String roleIds;

    @ApiModelProperty("是否默认邮箱模板 0是 1否")
    private Integer isDefault;

    @ApiModelProperty("所属组织id")
    private Long orgId;

    @ApiModelProperty("顺序")
    private Integer templateOrder;

}

