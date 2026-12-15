package com.huake.erp.model.edm.entity.umail;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 邮件营销-模板关联变量
 *
 * @author lwk
 * @since 2026-04-02
 */
@Setter
@Getter
@ToString
@TableName("edm_umail_template_variable_config")
@ApiModel(value = "EdmUmailTemplateVariableConfig", description = "邮件营销-模板关联变量")
public class EdmUmailTemplateVariableConfig implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主键")
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("模板ID")
    private Long templateId;

    @ApiModelProperty("变量名称")
    private String name;

    @ApiModelProperty("变量code")
    private String code;

    @ApiModelProperty("变量类型 0-主题 1-内容")
    private Integer type;

    @ApiModelProperty(value = "租户id", hidden = true)
    @TableField(fill = FieldFill.INSERT)
    private Long tenantId;
}
