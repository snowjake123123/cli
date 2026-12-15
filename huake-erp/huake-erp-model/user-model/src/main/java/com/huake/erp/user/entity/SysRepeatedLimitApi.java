package com.huake.erp.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.sql.Date;

/**
 * API防抖提交限制表
 *
 * @author sunxk
 * @since 2024-03-26
 */
@Setter
@Getter
@ToString
@TableName(value = "sys_repeated_limit")
@EqualsAndHashCode
@ApiModel(value = "SysRepeatedLimitApi", description = "API防抖提交限制表")
public class SysRepeatedLimitApi implements Serializable {

    @Serial
    private static final long serialVersionUID = -3838416005802404719L;

    @ApiModelProperty("id")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("API")
    private String api;

    @ApiModelProperty("删除的标志 0未刪除 1已刪除")
    private int deleteFlag;

    @ApiModelProperty("创建人")
    private int createBy;

    @ApiModelProperty("创建人名称")
    private String createName;

    @ApiModelProperty("创建时间")
    private Date createTime;

    @ApiModelProperty("更新人")
    private int updateBy;

    @ApiModelProperty("更新时间")
    private Date updateTime;

    @ApiModelProperty("租户id")
    private int tenantId;
}
