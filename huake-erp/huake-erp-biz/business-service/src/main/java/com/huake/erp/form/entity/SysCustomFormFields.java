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
 * 自定义表单字段表 Entity
 *
 * @author 杨海生
 * @since 2026-03-11
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@TableName("sys_custom_form_fields")
@ApiModel(value = "SysCustomFormFields", description = "自定义表单字段表")
public class SysCustomFormFields extends BaseModel implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "主键ID")
    private Long id;

    /**
     * 表单历史id
     */
    @ApiModelProperty(value = "表单历史id")
    private Long historyId;

    /**
     * 字段唯一标识/表单提交时的Key (如: leave_days, apply_amount)
     */
    @ApiModelProperty(value = "字段唯一标识/表单提交时的Key (如: leave_days, apply_amount)")
    private String fieldCode;

    /**
     * 字段的中文显示名称 (如: 请假天数, 报销金额)
     */
    @ApiModelProperty(value = "字段的中文显示名称 (如: 请假天数, 报销金额)")
    private String fieldName;

    /**
     * 数据类型 ( 1-文本 2-文本域 3-数值 4-金额 5-日期 6-下拉选择)
     */
    @ApiModelProperty(value = "数据类型 ( 1-文本 2-文本域 3-数值 4-金额 5-日期 6-下拉选择)")
    private Integer dataType;

    /**
     * 字段在表单中的大致排序号
     */
    @ApiModelProperty(value = "字段在表单中的大致排序号")
    private Integer sortOrder;

    /**
     * 组织ID
     */
    @ApiModelProperty(value = "组织ID")
    private Long orgId;
}
