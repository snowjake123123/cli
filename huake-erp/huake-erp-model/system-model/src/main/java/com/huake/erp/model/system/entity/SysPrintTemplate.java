package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serial;

/**
 * 打印模板表(SysPrintTemplate)实体类
 *
 * @author sunxk
 * @since 2023-07-24
 */

@Getter
@Setter
@ToString(callSuper = true)
@TableName(value = "sys_print_template")
@ApiModel(value = "SysPrintTemplate", description = "打印模板表")
public class SysPrintTemplate extends BaseModel {

    @Serial
    private static final long serialVersionUID = -8031590949329456851L;

    @ApiModelProperty("打印模板id")
    @TableId
    @NotNull(message = "{NotNull.SysPrintTemplate.templateId}", groups = {UpdateGroup.class})
    private Long templateId;

    @ApiModelProperty("所属单据id")
    @NotNull(message = "{NotNull.SysPrintTemplate.billId}")
    private Long billId;

    @ApiModelProperty("所属单据名称")
    @TableField(exist = false)
    private String billName;

    @ApiModelProperty("所属单据编码")
    @TableField(exist = false)
    private String billCode;

    @ApiModelProperty("模板编码")
    private String templateCode;

    @ApiModelProperty("模板名称")
    @NotBlank(message = "{NotBlank.SysPrintTemplate.templateName}")
    private String templateName;

    @ApiModelProperty("模板类型 0模板设计器  1word  2excel")
    private Integer templateType;

    @ApiModelProperty("relate_id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long relatedId;

    @TableField(exist = false)
    private Long fileId;

    @ApiModelProperty("模板状态 0启用1禁用")
    private Integer templateStatus;

    @ApiModelProperty("模板内容")
    private String templateContent;

    @ApiModelProperty("备注")
    private String remarks;

    @ApiModelProperty(value = "组织id")
    private Long orgId;

    @ApiModelProperty(value = "语言类型 1 中文  2 英文")
    @TableField("template_language")
    private Integer templateLanguage;

    @ApiModelProperty("是否默认模板")
    @NotNull(message = "{NotNull.SysPrintTemplate.isDefault}")
    @TableField(exist = false)
    private Boolean isDefault;

    @ApiModelProperty("是否系统内置")
    @TableField(exist = false)
    private Boolean isSystem;

    @ApiModelProperty("模板类型 1申报要素 2报关委托书 3装箱单 4商业发票 5报关单 6报关合同")
    private Integer templateDocumentType;
}

