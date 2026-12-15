package com.huake.erp.user.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.Email;
import javax.validation.constraints.NotNull;
import java.io.Serial;

@Data
@ApiModel(value = "SysUserAddReqVo", description = "SysUserReqVo对象")
public class SysUserAddReqVo {

    @Serial
    private static final long serialVersionUID = -488890519263246514L;

    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty("部门ID，自动建档时作为主部门")
    private Long deptId;

    @ApiModelProperty("岗位ID")
    private Long postId;
    /**
     * 搜索关键字
     */
    @ApiModelProperty("搜索关键字")
    private String keyword;
    
    @ApiModelProperty("新增类型：0 存在账号keyword必传，1：账号不存在，用户信息必填")
    @NotNull(message = "新增类型不能为空")
    private Integer addType;
    
    @ApiModelProperty("用户昵称")
    private String name;

    /**
     * 登录账号-11位数字手机号（全系统唯一）
     */
    @ApiModelProperty("登录账号-11位数字手机号（全系统唯一）")
    private String phone;
    /**
     * 登录账号-邮箱（全系统唯一）
     */
    @ApiModelProperty("登录账号-邮箱（全系统唯一）")
    @Email
    private String email;
    /**
     * 性别0:男，1:女
     */
    @ApiModelProperty("性别0:男，1:女")
    private Integer sex;
}
