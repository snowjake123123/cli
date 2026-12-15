package com.huake.erp.wecom.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;

/**
 * 企微内部员工。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("wecom_internal_user")
public class WecomInternalUser extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "internal_user_id", type = IdType.ASSIGN_ID)
    /** 内部员工镜像记录主键。 */
    private Long internalUserId;
    /**
     * 企微组织自建应用配置ID。
     */
    private Long corpAppId;
    /**
     * 企业微信成员userid。
     */
    private String wecomUserId;
    /**
     * 企业微信成员姓名。
     */
    private String userName;
    /**
     * 企业微信成员别名。
     */
    private String alias;
    /**
     * 手机号明文，仅在企微返回该字段后保存。
     */
    private String mobile;
    /**
     * 工作邮箱明文，仅在企微返回该字段后保存。
     */
    private String email;
    /**
     * 敏感信息授权状态：0未授权、1已授权、2需要重新授权。
     */
    private Integer sensitiveAuthStatus;
    /**
     * 最近一次成员本人敏感信息授权时间。
     */
    private Date sensitiveAuthTime;
    /**
     * 职务信息。
     */
    private String position;
    /**
     * 主部门的部门镜像记录ID。
     */
    private Long mainWecomDeptId;
    /**
     * 头像URL。
     */
    private String avatarUrl;
    /**
     * 性别，按企微返回值保存。
     */
    private Integer gender;
    /**
     * 企业微信成员状态值。
     */
    private Integer memberStatus;
    /**
     * 是否在职：0否、1是。
     */
    private Integer isActive;
    /**
     * 离职时间。
     */
    private Date quitTime;
    /**
     * 企业微信原始数据快照JSON。
     */
    private String rawData;
    /**
     * 最近一次同步时间。
     */
    private Date lastSyncTime;
    /**
     * 最近一次全量同步中看到该员工的任务ID。
     */
    private Long lastSeenTaskId;
}
