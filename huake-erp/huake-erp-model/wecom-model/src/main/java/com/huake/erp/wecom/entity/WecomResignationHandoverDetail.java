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
 * 企微离职客户继承明细。
 *
 * <p>企微接替状态与ERP客户分管人状态分别保存，避免企微接替成功但ERP库容或
 * 单分管人规则冲突时丢失待处理信息。</p>
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("wecom_resignation_handover_detail")
public class WecomResignationHandoverDetail extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 离职继承明细主键。
     */
    @TableId(value = "handover_detail_id", type = IdType.ASSIGN_ID)
    private Long handoverDetailId;
    /**
     * 离职继承任务ID。
     */
    private Long handoverTaskId;
    /**
     * 企微外部联系人镜像ID。
     */
    private Long externalCustomerId;
    /**
     * 企微外部联系人external_userid快照。
     */
    private String externalUserId;
    /**
     * 企微客户名称快照。
     */
    private String externalCustomerName;
    /**
     * CUSTOMER类型主关联记录ID；未匹配ERP客户时为空。
     */
    private Long customerRelationId;
    /**
     * CUSTOMER主关联对应的ERP客户档案ID。
     */
    private Long archiveId;
    /**
     * CUSTOMER主关联对应的ERP联系人ID。
     */
    private Long archiveContactId;
    /**
     * 本客户接替人企微员工镜像ID。
     */
    private Long takeoverInternalUserId;
    /**
     * 本客户接替人企微UserID快照。
     */
    private String takeoverWecomUserId;
    /**
     * 本客户接替人ERP用户ID快照。
     */
    private Long takeoverSysUserId;
    /**
     * 企微接替状态：0待提交、1已提交、2等待接替、3接替完毕、4客户拒绝、5客户上限、6接口失败。
     */
    private Integer transferStatus;
    /**
     * ERP分管人状态：0无需处理、1待处理、2成功、3失败。
     */
    private Integer erpOwnerStatus;
    /**
     * 明细重试次数。
     */
    private Integer retryCount;
    /**
     * 下次允许重试时间。
     */
    private Date nextRetryTime;
    /**
     * 企微接替完成时间。
     */
    private Date transferTime;
    /**
     * 最近一次通用错误码。
     */
    private String errorCode;
    /**
     * 最近一次通用错误说明，不包含客户联系方式。
     */
    private String errorMessage;
}
