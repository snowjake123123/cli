package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 日程参与人关联表(SysScheduleUser)实体类
 *
 * @author sunxk
 * @since 2023-08-01
 */

@Getter
@Setter
@ToString(callSuper = true)
@TableName(value = "sys_schedule_user")
@ApiModel(value = "SysScheduleUser", description = "日程参与人关联表")
public class SysScheduleUser implements Serializable {

    @ApiModelProperty("id")
    @TableId
    private Long id;

    @ApiModelProperty("日程id")
    private Long scheduleId;

    @ApiModelProperty("参与人id")
    private Long userId;

    @ApiModelProperty("参与人名称")
    private String userName;

    @ApiModelProperty("参与人日程状态 0未完成 1已完成")
    private Integer userScheduleStatus;

    @ApiModelProperty(value = "租户id", hidden = true)
    @TableField(fill = FieldFill.INSERT)
    private Long tenantId;

}

