package com.huake.erp.wecom.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 企业微信InternalUserRespVo。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class InternalUserRespVo {
    /**
     * 企微内部员工镜像记录ID。
     */
    @ApiModelProperty("企微内部员工ID")
    private Long internalUserId;
    /**
     * 企微内部员工与ERP用户绑定关系ID。
     */
    @ApiModelProperty("企微内部员工绑定ID")
    private Long internalUserBindId;
    /**
     * 企业微信成员userid。
     */
    @ApiModelProperty("企业微信成员userid")
    private String wecomUserId;
    /**
     * 企业微信成员姓名。
     */
    @ApiModelProperty("成员姓名")
    private String userName;
    /**
     * 已获授权的成员手机号明文，仅向有权限用户返回。
     */
    @ApiModelProperty("成员手机号")
    private String mobile;
    /**
     * 已获授权的成员工作邮箱明文，仅向有权限用户返回。
     */
    @ApiModelProperty("成员工作邮箱")
    private String email;
    /**
     * 成员敏感信息授权状态。
     */
    @ApiModelProperty("成员敏感信息授权状态：0未授权、1已授权、2需要重新授权")
    private Integer sensitiveAuthStatus;
    /**
     * 管理员手工匹配状态：0未匹配、1已匹配。
     */
    @ApiModelProperty("手工匹配状态：0未匹配、1已匹配")
    private Integer matchStatus;
    /**
     * 最近一次管理员手工匹配时间。
     */
    @ApiModelProperty("手工匹配时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date matchTime;
    /**
     * 成员职务。
     */
    @ApiModelProperty("成员职务")
    private String position;
    /**
     * 成员头像URL。
     */
    @ApiModelProperty("成员头像URL")
    private String avatarUrl;
    /**
     * 是否在职：0否、1是。
     */
    @ApiModelProperty("是否在职：0否、1是")
    private Integer isActive;
    /**
     * 身份绑定状态：0未绑定、1已绑定、2已解绑。
     */
    @ApiModelProperty("身份绑定状态：0未绑定、1已绑定、2已解绑")
    private Integer bindStatus;
    /**
     * 已手工匹配的ERP用户ID。
     */
    @ApiModelProperty("ERP用户ID")
    private Long sysUserId;
    /**
     * 已手工匹配的ERP账号ID。
     */
    @ApiModelProperty("ERP账号ID")
    private Long accountId;
    /**
     * 已匹配的ERP用户姓名，对应sys_user.real_name。
     */
    @ApiModelProperty("ERP用户姓名")
    private String sysUserRealName;
    /**
     * 已匹配的ERP用户工作电话，对应scope_user.phone_number。
     */
    @ApiModelProperty("ERP用户工作电话")
    private String sysUserPhoneNumber;
    /**
     * 企业微信部门名称列表。
     */
    @ApiModelProperty("企业微信部门名称列表")
    private List<String> departmentNames = new ArrayList<>();
    /**
     * 最近一次同步时间。
     */
    @ApiModelProperty("最近一次同步时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date lastSyncTime;
    /**
     * 离职时间。
     */
    @ApiModelProperty("离职时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date quitTime;
}
