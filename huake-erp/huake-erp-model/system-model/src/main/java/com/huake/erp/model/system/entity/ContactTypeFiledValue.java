package com.huake.erp.model.system.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * 联系人联系方式字段值关联表(ContactTypeFiledValue)实体类
 *
 * @author kimi
 * @since 2023-09-08
 */
@Setter
@Getter
@ToString
@TableName(value = "contact_type_filed_value")
@ApiModel(value = "ContactTypeFiledValue", description = "联系人联系方式字段值关联表-实体类")
public class ContactTypeFiledValue implements Serializable {
    private static final long serialVersionUID = 781010292180046816L;
    /**
     * 主键
     */
    @ApiModelProperty("主键")
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    /**
     * 联系人id
     */
    @ApiModelProperty("联系人id")
    @NotNull(message = "{NotNull.ContactTypeFiledValue.contactId}")
    private Long contactId;
    /**
     * 模块名称
     */
    @NotBlank(message = "{NotBlank.ContactTypeFiledValue.moduleName}")
    @ApiModelProperty("模块名称")
    private String moduleName;
    /**
     * 联系方式id-辅助资料取值：ContactType
     */
    @NotNull(message = "{NotNull.ContactTypeFiledValue.auxId}")
    @ApiModelProperty("联系方式id-辅助资料取值：ContactType")
    private Long auxId;
    /**
     * 联系方式名称
     */
    @ApiModelProperty("联系方式名称")
    @NotBlank(message = "{NotBlank.ContactTypeFiledValue.auxName}")
    private String auxName;
    /**
     * 联系方式编码标识
     */
    @ApiModelProperty("联系方式编码标识")
    @NotBlank(message = "{NotBlank.ContactTypeFiledValue.contactTypeCode}")
    private String contactTypeCode;
    /**
     * 字段值
     */
    @ApiModelProperty("字段值")
    private String value;
    /**
     * 字段清洗后值
     */
    @ApiModelProperty("字段清洗后值")
    private String cleanValue;
    /**
     * 组织id
     */
    @ApiModelProperty("组织id")
    private Long orgId;
    /**
     * 租户id
     */
    @ApiModelProperty("租户id")
    private Long tenantId;

}

