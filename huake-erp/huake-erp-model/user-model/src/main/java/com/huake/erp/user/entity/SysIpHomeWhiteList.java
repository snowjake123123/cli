package com.huake.erp.user.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;

/**
 * ip归属地临时白名单(SysIpHomeWhiteList)实体类
 *
 * @author kimi
 * @since 2023-11-06
 */
@Setter
@Getter
@ToString
@TableName(value = "sys_ip_home_white_list")
@ApiModel(value = "SysIpHomeWhiteList", description = "ip归属地临时白名单-实体类")
public class SysIpHomeWhiteList implements Serializable {
    private static final long serialVersionUID = 179835770241589400L;
    /**
     * 主键
     */
    @ApiModelProperty("主键")
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    /**
     * 用户id
     */
    @ApiModelProperty("用户id")
    private Long userId;

    @ApiModelProperty("省")
    private String province;

    @ApiModelProperty("市")
    private String city;
    /**
     * 生效时间
     */
    @ApiModelProperty("生效时间")
    private Date takingEffectTime;
    /**
     * 组织ID
     */
    @ApiModelProperty("组织ID")
    private Long orgId;
    /**
     * 租户ID
     */
    @ApiModelProperty("租户ID")
    private Long tenantId;

}

