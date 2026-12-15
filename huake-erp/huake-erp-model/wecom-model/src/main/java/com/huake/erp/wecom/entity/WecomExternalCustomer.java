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
 * 企微外部联系人客户。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("wecom_external_customer")
public class WecomExternalCustomer extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "external_customer_id", type = IdType.ASSIGN_ID)
    /** 企微客户镜像记录主键。 */
    private Long externalCustomerId;
    /**
     * 企微组织自建应用配置ID。
     */
    private Long corpAppId;
    /**
     * 企业微信外部联系人external_userid。
     */
    private String externalUserId;
    /**
     * 客户名称。
     */
    private String customerName;
    /**
     * 客户手机号1明文。
     */
    private String mobile1;
    /**
     * 客户手机号2明文。
     */
    private String mobile2;
    /**
     * 手机号来源，当前为WECOM_REMARK_MOBILES。
     */
    private String mobileSource;
    /**
     * 外部联系人类型，按企微返回值保存。
     */
    private Integer customerType;
    /**
     * 头像URL。
     */
    private String avatarUrl;
    /**
     * 性别，按企微返回值保存。
     */
    private Integer gender;
    /**
     * 企业微信返回的unionid。
     */
    private String unionId;
    /**
     * 外部联系人所在企业名称。
     */
    private String corpName;
    /**
     * 外部联系人所在企业全称。
     */
    private String corpFullName;
    /**
     * 职务。
     */
    private String position;
    /**
     * 客户状态：0正常、1已删除或不可见。
     */
    private Integer externalStatus;
    /**
     * 企业微信原始数据快照JSON。
     */
    private String rawData;
    /**
     * 最近一次同步时间。
     */
    private Date lastSyncTime;
    /**
     * 最近一次全量同步中看到该客户的任务ID。
     */
    private Long lastSeenTaskId;
}
