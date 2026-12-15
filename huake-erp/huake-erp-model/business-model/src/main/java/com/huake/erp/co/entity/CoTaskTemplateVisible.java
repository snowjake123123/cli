package com.huake.erp.co.entity;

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
 * 任务标签关联类
 *
 * @author lw
 * @since 2024-07-04 17:05:33
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "co_task_template_visible")
@ApiModel(value = "CoTaskTemplateVisible", description = "任务模板可见范围关联类")
public class CoTaskTemplateVisible implements Serializable {

    @Serial
    private static final long serialVersionUID = 575559287318158189L;

    /**
     * 主键id
     */
    @ApiModelProperty("主键id")
    @TableId
    private Long id;

    /**
     * 模板id
     */
    @ApiModelProperty("模板id")
    private Long templateId;
    /**
     * 可见范围类型0：员工 1：岗位 2：部门
     */
    @ApiModelProperty("可见范围类型0：员工 1：岗位 2：部门")
    private Integer visibleType;
    /**
     * 可见用户/部门/岗位id
     */
    @ApiModelProperty("可见用户/部门/岗位id")
    private Long userId;

    /**
     * 用户名称
     */
    @ApiModelProperty("用户名称")
    @TableField(exist = false)
    private String userName;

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


