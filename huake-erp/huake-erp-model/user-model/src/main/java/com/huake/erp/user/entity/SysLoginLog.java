package com.huake.erp.user.entity;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.text.CharSequenceUtil;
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

import java.io.Serializable;
import java.util.Date;

/**
 * 登录日志(SysLoginLog)实体类
 *
 * @author kimi
 * @since 2023-11-06
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "sys_login_log")
@ApiModel(value = "SysLoginLog", description = "登录日志-实体类")
public class SysLoginLog implements Serializable {
    private static final long serialVersionUID = 833806317192065295L;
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

    @ApiModelProperty("用户姓名")
    @TableField(exist = false)
    private String userName;

    @ApiModelProperty("用户编号")
    @TableField(exist = false)
    private String userCode;
    /**
     * ip地址
     */
    @ApiModelProperty("ip地址")
    private String ip;
    /**
     * 登录类型 0登录1检查登录
     */
    @ApiModelProperty("登录类型 0登录1检查登录")
    private Integer loginType;
    /**
     * 登陆日期
     */
    @ApiModelProperty("登陆日期")
    @JsonFormat(pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private Date loginDate;
    /**
     * 文件备注
     */
    @ApiModelProperty("文件备注")
    private String remark;

    @ApiModelProperty("省")
    private String province;

    @ApiModelProperty("市")
    private String city;
    /**
     * ip归属地合并字符串
     */
    @ApiModelProperty("ip归属地合并字符串")
    @TableField(exist = false)
    private String ipAddress;

    /**
     * 是否风险数据
     */
    @ApiModelProperty("是否风险数据")
    private Boolean isRisk;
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
     * 周期内预警次数
     */
    private Integer warningFrequency;

    public String getProvince() {
        return CharSequenceUtil.blankToDefault(province, "");
    }

    public String getCity() {
        return CharSequenceUtil.blankToDefault(city, "");
    }

    public String getIpAddress() {
        return CharSequenceUtil.blankToDefault(ipAddress, "");
    }
}

