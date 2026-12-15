package com.huake.erp.user.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 简易用户信息
 *
 * @author wangkai
 * @since 2023-09-27
 */
@Data
@ApiModel(value = "SysUserSimple", description = "简易用户信息")
public class SysUserSimple implements Serializable {
    @Serial
    private static final long serialVersionUID = -9176918769855446560L;

    @ApiModelProperty("用户ID")
    private Long userId;

    @ApiModelProperty("用户名称")
    private String userName;

    @ApiModelProperty("用户编号")
    private String userCode;

    @ApiModelProperty("用户姓名")
    private String realName;

    @ApiModelProperty("英文名")
    private String userEnName;

    @ApiModelProperty("工号")
    private String userNo;

    @ApiModelProperty("工作电话")
    private String phoneNumber;

    @ApiModelProperty("工作邮箱")
    private String userEmail;

    @ApiModelProperty("岗位ID")
    private String postIds;

    @ApiModelProperty("岗位名称")
    private String postNames;

    @ApiModelProperty("部门ID")
    private String deptIds;

    @ApiModelProperty("部门名称")
    private String deptNames;

    @ApiModelProperty("拥有角色数量")
    private Integer roleCount;
}
