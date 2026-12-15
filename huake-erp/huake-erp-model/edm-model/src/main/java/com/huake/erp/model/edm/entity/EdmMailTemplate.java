package com.huake.erp.model.edm.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.edm.enums.EdmTemplateTypeEnum;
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
 * EDM营销邮件模板信息表
 *
 * @author xiaokang
 * @since 2024-07-02
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName(value = "edm_mail_template")
@ApiModel(value = "EdmMailTemplate", description = "EDM营销邮件模板信息表")
public class EdmMailTemplate extends BaseModel {

    @Serial
    private static final long serialVersionUID = 411271421212400131L;

    @ApiModelProperty("模板id")
    @TableId
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.EdmMailTemplate.templateId}")
    private Long templateId;

    @ApiModelProperty("模板名称")
    @NotBlank(message = "{NotBlank.EdmMailTemplate.templateName}")
    private String templateName;

    @ApiModelProperty("模板主题")
    @NotBlank(message = "{NotBlank.EdmMailTemplate.templateSubject}")
    private String templateSubject;

    /**
     * @see EdmTemplateTypeEnum
     */
    @ApiModelProperty("模板类型 0-公共模板 1-个人模板 2-推荐模板")
    @NotNull(message = "{NotNull.EdmMailTemplate.templateType}")
    private Integer templateType;

    @ApiModelProperty("模板内容")
    @NotBlank(message = "{NotBlank.EdmMailTemplate.templateContent}")
    private String templateContent;

    @ApiModelProperty("模板描述")
    private String templateRemark;

    @ApiModelProperty("所属组织id")
    private Long orgId;

}

