package com.huake.erp.form.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.Accessors;

import java.io.Serial;
import java.io.Serializable;

/**
 * 自定义表单表 Entity
 *
 * @author 杨海生
 * @since 2026-03-11
 */
@EqualsAndHashCode(callSuper = true)
@ApiModel("自定义表单表 Entity")
@Setter
@Getter
@ToString(callSuper = true)
@TableName("sys_custom_form")
@Accessors(chain = true)
public class SysCustomForm extends BaseModel implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(type = IdType.ASSIGN_ID)
    @ApiModelProperty(name = "id", value = "主键ID")
    private Long id;

    /**
     * 表单名称
     */
    @ApiModelProperty(name = "formName", value = "表单名称")
    private String formName;

    /**
     * 表单分类目录ID
     */
    @ApiModelProperty(name = "catalogId", value = "表单分类目录ID")
    private Long catalogId;

    /**
     * 表单状态(0:未启用 1:已启用)
     */
    @ApiModelProperty(name = "formStatus", value = "表单状态(0:未启用 1:已启用)")
    private Integer formStatus;

    /**
     * 表单来源(1:系统内置 1:用户创建)
     */
    @ApiModelProperty(name = "formSource", value = "表单来源(1:系统内置 2:用户创建)")
    private Integer formSource;

    /**
     * 表单的描述信息
     */
    @ApiModelProperty(name = "description", value = "表单的描述信息")
    private String description;

    /**
     * 是否需要审批(0:不需要 1:需要)
     */
    @ApiModelProperty(name = "isApproval", value = "是否需要审批(0:不需要 1:需要)")
    private Integer isApproval;

    /**
     * 组织ID
     */
    @ApiModelProperty(name = "orgId", value = "组织ID")
    private Long orgId;
}
