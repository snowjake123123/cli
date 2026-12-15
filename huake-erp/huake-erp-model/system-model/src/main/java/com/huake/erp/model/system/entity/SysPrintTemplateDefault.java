package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 打印模板表默认模板信息
 *
 * @author heyangyang
 * @since 2024-06-10
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("sys_print_template_default")
@ApiModel(value = "SysPrintTemplateDefault对象", description = "打印模板表默认模板信息")
public class SysPrintTemplateDefault implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
    * 打印模板id
    */
    @ApiModelProperty(value = "打印模板id")
    @TableId(value = "template_default_id", type = IdType.ASSIGN_ID)
    private Long templateDefaultId;

    /**
    * 所属单据id
    */
    @ApiModelProperty(value = "所属单据id")
    private Long billId;

    /**
    * 语言类型 0 中文  1 英文
    */
    @ApiModelProperty(value = "语言类型 0 中文  1 英文")
    private Integer templateLanguage;

    /**
    * 默认模板id
    */
    @ApiModelProperty(value = "默认模板id")
    private Long templateId;

    /**
    * 组织ID
    */
    @ApiModelProperty(value = "组织ID")
    private Long orgId;

    /**
    * 租户id
    */
    @ApiModelProperty(value = "租户id")
    private Long tenantId;


}
