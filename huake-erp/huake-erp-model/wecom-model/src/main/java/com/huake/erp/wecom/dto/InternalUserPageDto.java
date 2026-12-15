package com.huake.erp.wecom.dto;

import io.swagger.annotations.ApiModel;
import lombok.Data;

import java.util.Date;

/**
 * 企微内部员工分页查询行。
 *
 * <p>该对象由分页SQL一次性返回企微员工、员工匹配关系、ERP用户和部门名称，
 * 避免分页结果再次逐条查询关联数据。</p>
 *
 * @author sunxk
 * @since 2026-08-05
 */
@Data
@ApiModel(value = "InternalUserPageDto", description = "企微内部员工信息")
public class InternalUserPageDto {

    /**
     * 企微内部员工镜像记录ID。
     */
    private Long internalUserId;
    /**
     * 企微内部员工与ERP用户绑定关系ID。
     */
    private Long internalUserBindId;
    /**
     * 企业微信成员userid。
     */
    private String wecomUserId;
    /**
     * 企业微信成员姓名。
     */
    private String userName;
    /**
     * 成员手机号。
     */
    private String mobile;
    /**
     * 成员工作邮箱。
     */
    private String email;
    /**
     * 成员敏感信息授权状态。
     */
    private Integer sensitiveAuthStatus;
    /**
     * 管理员手工匹配状态。
     */
    private Integer matchStatus;
    /**
     * 最近一次管理员手工匹配时间。
     */
    private Date matchTime;
    /**
     * 成员职务。
     */
    private String position;
    /**
     * 成员头像URL。
     */
    private String avatarUrl;
    /**
     * 是否在职。
     */
    private Integer isActive;
    /**
     * 身份绑定状态。
     */
    private Integer bindStatus;
    /**
     * 已匹配的ERP用户ID。
     */
    private Long sysUserId;
    /**
     * 已匹配的ERP账号ID。
     */
    private Long accountId;
    /**
     * 已匹配的ERP用户姓名，对应sys_user.real_name。
     */
    private String sysUserRealName;

    /**
     * 已匹配的ERP用户工作电话，对应scope_user.phone_number。
     */
    private String sysUserPhoneNumber;
    /**
     * 企业微信部门名称，多个名称以逗号分隔。
     */
    private String departmentNames;
    /**
     * 最近一次同步时间。
     */
    private Date lastSyncTime;
    /**
     * 离职时间。
     */
    private Date quitTime;
}
