package com.huake.erp.co.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.util.Date;

/**
 * 工作时间设置(CoTaskTag)实体类
 *
 * @author lw
 * @since 2024-08-23 17:05:33
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "co_work_time")
@ApiModel(value = "CoWorkTime", description = "工作时间设置-实体类")
public class CoWorkTime extends BaseModel {

    @Serial
    private static final long serialVersionUID = 575559287318158188L;
    /**
     * 主键id
     */
    @ApiModelProperty("主键id")
    @TableId
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.CoWorkTime.id}")
    private Long id;
    /**
     * 上班时间
     */
    @ApiModelProperty("上班时间")
    @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
    private Date startWorkTime;
    /**
     * 下班时间
     */
    @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
    @ApiModelProperty("下班时间")
    private Date endWorkTime;
    /**
     * 是否休息
     */
    @ApiModelProperty("是否休息 0否 1是")
    @TableField("is_rest")
    private Boolean rest;
    /**
     * 休息开始时间
     */
    @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
    @ApiModelProperty("休息开始时间")
    private Date startRestTime;
    /**
     * 休息结束时间
     */
    @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
    @ApiModelProperty("休息结束时间")
    private Date endRestTime;
    /**
     * 是否节假日
     */
    @ApiModelProperty("是否法定休息 0否 1是")
    @TableField("is_holiday")
    private Boolean holiday;
    /**
     * 所属组织id
     */
    @ApiModelProperty("所属组织id")
    private Long orgId;

}


