package com.huake.erp.user.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;

/**
 * @author jiangzc
 * @since 2025-08-11
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "sys_user_client")
@ApiModel(value = "SysUserClient", description = "用户client信息-实体类")
public class SysUserClient {
    /**
     * 主键ID
     */
    @ApiModelProperty("主键ID")
    @TableId
    private Long id;

    /**
     * 用户ID
     */
    @ApiModelProperty("用户id")
    private Long userId;

    /**
     * 设备唯一标识（如：FCM Token、APNs Token、设备指纹）
     * 唯一索引：uk_client_id_user_id
     */
    @ApiModelProperty("设备唯一标识")
    private String clientId;

    /**
     * 最后登录时间
     */
    @ApiModelProperty("设备唯一标识")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date lastLoginTime;

    private Long tenantId;
}
