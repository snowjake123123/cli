package com.huake.erp.hr.entity;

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
import java.util.Date;

/**
 * 职级设置表（不继承BaseModel，无delete_flag）
 *
 * @author lwk
 * @since 2026-06-15
 */
@Getter
@Setter
@ToString
@TableName("hr_grade_setting")
@ApiModel(value = "HrGradeSetting对象", description = "职级设置表")
public class HrGradeSetting implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @TableField("setting_type")
    @ApiModelProperty("设置类型：1-基础设置，2-评估周期，3-评委设置，4-评估参数")
    private Integer settingType;

    @TableField("setting_json")
    @ApiModelProperty("设置内容（JSON格式）")
    private String settingJson;

    @TableField("org_id")
    @ApiModelProperty("组织ID")
    private Long orgId;

    @TableField("tenant_id")
    @ApiModelProperty("租户ID")
    private Long tenantId;

    @TableField("create_by")
    @ApiModelProperty("创建人")
    private Long createBy;

    @TableField("create_time")
    @ApiModelProperty("创建时间")
    private Date createTime;

    @TableField("update_by")
    @ApiModelProperty("更新人")
    private Long updateBy;

    @TableField("update_time")
    @ApiModelProperty("更新时间")
    private Date updateTime;
}
