package com.huake.erp.user.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * 用户查询部门下用户VO对象
 *
 * @author zhangfan
 * @since 2024-04-28
 */
@Getter
@Setter
@ToString
@ApiModel(value = "SysUserDeptDataVo", description = "SysUserDeptDataVo对象")
public class SysUserDeptDataVo {

    @ApiModelProperty("用户ID")
    private Long userId;

    @ApiModelProperty("工号")
    private String userNo;

    @ApiModelProperty("用户编号")
    private String userCode;

    @ApiModelProperty("用户姓名")
    private String realName;

    @ApiModelProperty("英文名")
    private String userEnName;

    @ApiModelProperty("部门id")
    private List<Long> deptIds;

    @ApiModelProperty("岗位id")
    private List<Long> postIds;

    @ApiModelProperty("用户状态 帐号状态0:正常，1：禁用")
    private String userStatus;

    @ApiModelProperty("部门状态 0启用 1停用")
    private String deptStatus;

    @ApiModelProperty("岗位状态：0：启用，1：未启用|禁用")
    private String postStatus;
}
