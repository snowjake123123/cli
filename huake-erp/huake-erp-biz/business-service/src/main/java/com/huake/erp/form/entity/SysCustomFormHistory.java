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
 * 自定义表单历史表 Entity
 *
 * @author 杨海生
 * @since 2026-03-11
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@TableName("sys_custom_form_history")
@ApiModel(value = "SysCustomFormHistory", description = "自定义表单历史表")
public class SysCustomFormHistory extends BaseModel implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "主键ID")
    private Long id;

    /**
     * 当前单据属于哪个表单
     */
    @ApiModelProperty(value = "当前单据属于哪个表单")
    private Long formId;

    /**
     * 自增版本号
     */
    @ApiModelProperty(value = "自增版本号")
    private Integer versionNo;

    /**
     * 是否为当前业务正在使用的最新渲染版本(1:是 0:仅作历史快照留存)
     */
    @ApiModelProperty(value = "是否为当前业务正在使用的最新渲染版本(1:是 0:仅作历史快照留存)")
    private Integer isActive;

    /**
     * 表单的规则和字段的整体配置数据，通常包含多个字段的配置
     */
    @ApiModelProperty(value = "表单的规则和字段的整体配置数据，通常包含多个字段的配置")
    private String rules;

    /**
     * 表单的配置数据（例如：布局、尺寸、全局数据等）
     */
    @ApiModelProperty(value = "表单的配置数据（例如：布局、尺寸、全局数据等）")
    private String options;

    /**
     * 组织ID
     */
    @ApiModelProperty(value = "组织ID")
    private Long orgId;
}
