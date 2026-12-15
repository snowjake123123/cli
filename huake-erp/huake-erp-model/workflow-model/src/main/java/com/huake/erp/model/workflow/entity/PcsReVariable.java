package com.huake.erp.model.workflow.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * 定义-流程分类的变量配置(PcsReVariable)表实体类
 *
 * @author wangkai
 * @since 2023-03-10
 */

@Setter
@Getter
@ToString
@TableName(value = "pcs_re_variable")
@ApiModel(value = "PcsReVariable", description = "流程中心-定义-流程分类的变量配置 实体类")
public class PcsReVariable implements Serializable {
    private static final long serialVersionUID = -94782842309773464L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "id")
    private Long id;

    @ApiModelProperty(value = "分类id")
    private Long categoryId;

    @ApiModelProperty(value = "系统单据Id")
    @NotNull(message = "{NotNull.PcsReVariable.billId}")
    private Long billId;

    @ApiModelProperty(value = "系统单据名称")
    private String billName;

    @ApiModelProperty(value = "系统单据Code")
    @TableField(exist = false)
    private String billCode;

    @ApiModelProperty(value = "变量名")
    private String name;

    @ApiModelProperty(value = "表单字段名")
    private String fColumn;

    @ApiModelProperty(value = "描述")
    private String description;

    @ApiModelProperty(value = "组织ID")
    private Long orgId;
}
