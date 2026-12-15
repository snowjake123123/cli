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
 * 企微客户跟进人关系。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("wecom_external_customer_follow")
public class WecomExternalCustomerFollow extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "external_customer_follow_id", type = IdType.ASSIGN_ID)
    /** 客户跟进人关系主键。 */
    private Long externalCustomerFollowId;
    /**
     * 企微客户ID。
     */
    private Long externalCustomerId;
    /**
     * 企微内部员工ID，即企微跟进人。
     */
    private Long internalUserId;
    /**
     * 跟进人为客户设置的备注。
     */
    private String remark;
    /**
     * 跟进人为客户设置的描述。
     */
    private String description;
    /**
     * 跟进人为客户设置的企业名称。
     */
    private String remarkCorpName;
    /**
     * 跟进人维护的客户手机号明文列表JSON。
     */
    private String remarkMobilesJson;
    /**
     * 客户添加方式，按企微返回值保存。
     */
    private Integer addWay;
    /**
     * 在企微中添加客户的时间。
     */
    private Date followCreateTime;
    /**
     * 跟进关系状态：0正常、1已删除、2待接替。
     */
    private Integer followStatus;
    /**
     * 企微客户标签快照JSON。
     */
    private String tagsJson;
    /**
     * 最近一次同步时间。
     */
    private Date lastSyncTime;
    /**
     * 最近一次全量同步中看到该跟进关系的任务ID。
     */
    private Long lastSeenTaskId;
}
