package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 考勤管理员响应。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Getter
@Setter
@ApiModel("考勤管理员响应")
public class HrAttAdminRespVo {

    /**
     * 主键ID
     */
    @ApiModelProperty("主键ID")
    private Long id;

    /**
     * 管理员用户ID
     */
    @ApiModelProperty("管理员用户ID")
    private Long userId;

    /**
     * 管理员姓名（实时取自用户表）
     */
    @ApiModelProperty("管理员姓名（实时取自用户表）")
    private String userName;

    /**
     * 授权来源：1考勤管理员快捷授权 2总经理固有权限
     */
    @ApiModelProperty("授权来源：1考勤管理员快捷授权 2总经理固有权限")
    private Integer grantSource;

    /**
     * 授权来源名称
     */
    @ApiModelProperty("授权来源名称")
    private String grantSourceName;

    /**
     * 用户账号状态：0正常 1禁用；禁用时在页面红色提示更换
     */
    @ApiModelProperty("用户账号状态：0正常 1禁用；禁用时在页面红色提示更换")
    private Integer userStatus;

    /**
     * 创建时间
     */
    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;
}
