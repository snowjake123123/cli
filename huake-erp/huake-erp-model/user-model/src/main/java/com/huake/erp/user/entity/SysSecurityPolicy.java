package com.huake.erp.user.entity;


import cn.hutool.core.date.DatePattern;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.Max;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 安全策略(SysSecurityPolicy)实体类
 *
 * @author kimi
 * @since 2023-11-06
 */
@Setter
@Getter
@ToString
@TableName(value = "sys_security_policy")
@ApiModel(value = "SysSecurityPolicy", description = "安全策略-实体类")
public class SysSecurityPolicy implements Serializable {

    @Serial
    private static final long serialVersionUID = 881032534904635333L;
    /**
     * 主键
     */
    @TableId(type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键")
    private Long id;
    /**
     * 常用登陆地，城市id 逗号隔开
     */
    @ApiModelProperty("常用登陆地，城市id 逗号隔开")
    @NotBlank(message = "{NotBlank.SysSecurityPolicy.commonLanding}")
    @Size(max = 10000, message = "{Size.SysSecurityPolicy.commonLanding}")
    private String commonLanding;

    @TableField(exist = false)
    private List<IpLocation> commonLandingList;
    /**
     * 统计周期
     */
    @ApiModelProperty("统计周期")
    @NotNull(message = "{NotNull.SysSecurityPolicy.statisticalPeriod}")
    @Max(value = 999, message = "{Max.SysSecurityPolicy.statisticalPeriod}")
    private Integer statisticalPeriod;
    /**
     * 预警次数
     */
    @ApiModelProperty("预警次数")
    @NotNull(message = "{NotNull.SysSecurityPolicy.warningTimes}")
    @Max(value = 99, message = "{Max.SysSecurityPolicy.warningTimes}")
    private Integer warningTimes;
    /**
     * 临时白名单有效期
     */
    @ApiModelProperty("临时白名单有效期")
    @NotNull(message = "{NotNull.SysSecurityPolicy.whitelistValidityPeriod}")
    @Max(value = 999, message = "{Max.SysSecurityPolicy.whitelistValidityPeriod}")
    private Integer whitelistValidityPeriod;

    @ApiModelProperty("是否开启邮件提醒")
    private Boolean mailNoticeSwitch;

    @ApiModelProperty("是否开启消息提醒")
    private Boolean msgNoticeSwitch;

    /**
     * 创建者
     */
    @ApiModelProperty("创建者")
    private Long createBy;
    /**
     * 创建时间
     */
    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = DatePattern.NORM_DATE_PATTERN, timezone = "GMT+8")
    private Date createTime;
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
    /**
     * 更新者
     */
    @ApiModelProperty("更新者")
    private Long updateBy;
    /**
     * 更新时间
     */
    @ApiModelProperty("更新时间")
    @JsonFormat(pattern = DatePattern.NORM_DATE_PATTERN, timezone = "GMT+8")
    private Date updateTime;

}

