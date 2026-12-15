package com.huake.erp.saga.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * WMS 可靠业务 Saga 实例。
 *
 * <p>一个实例对应一张业务单据的一次完整流程，而非一次远程请求。实例只保存流程级状态、
 * 关键节点和领取租约；每个远程或本地动作均保存为独立的 {@link SagaStep}。</p>
 *
 * @author 杨海生
 * @since 2026-08-24
 */
@Getter
@Setter
@TableName("wms_saga_instance")
public class SagaInstance implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** Saga 实例主键。 */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /** 业务事件类型。 */
    private String businessEventType;

    /** 业务单据类型。 */
    private Integer businessType;

    /** 当前入口业务单据 ID。 */
    private Long businessId;

    /** 根业务单据 ID。 */
    private Long rootBusinessId;

    /** 单据编号快照。 */
    private String businessCode;

    /** Saga 业务编码，用于运维检索。 */
    private String sagaCode;

    /** 初始步骤定义与不可变上下文摘要。 */
    private String sagaPayloadDigest;

    /** 实例状态，取值见 SagaInstanceStatusEnum。 */
    private Integer sagaStatus;

    /** 当前等待执行的步骤 ID。 */
    private Long currentStepId;

    /** 已跨越的最高关键正向步骤号。 */
    private Integer criticalStepNo;

    /** 跨越关键步骤的时间。 */
    private LocalDateTime criticalAt;

    /** 是否已发起自动补偿：0 否，1 是。 */
    private Integer rollbackRequested;

    /** 非终态业务门禁键，实例结束时置空。 */
    private String activeBusinessKey;

    /** 业务事件前状态快照，仅供受控人工修复参考。 */
    private String oldStatePayload;

    /** 正向与补偿步骤总数。 */
    private Integer stepCount;

    /** 实例级连续失败重试次数。 */
    private Integer retryCount;

    /** 实例下次可调度时间。 */
    private LocalDateTime nextRetryAt;

    /** 当前领取实例的执行器标识。 */
    private String owner;

    /** 实例租约截止时间。 */
    private LocalDateTime leaseUntil;

    /** 最后稳定错误码。 */
    private String lastErrorCode;

    /** 最后错误信息。 */
    private String lastErrorMessage;

    /** 完成或补偿完成时间。 */
    private LocalDateTime completedAt;

    /** 乐观锁版本。 */
    private Long version;

    /** 删除标志：0 未删除，1 已删除。 */
    private Integer deleteFlag;

    /** 创建时间。 */
    private LocalDateTime createTime;

    /** 更新人。 */
    private Long updateBy;

    /** 创建人。 */
    private Long createBy;

    /** 更新时间。 */
    private LocalDateTime updateTime;

    /** 组织 ID。 */
    private Long orgId;

    /** 租户 ID。 */
    private Long tenantId;
    /**
     * 最近一次结果查询未知错误，与稳定业务拒绝分别保留。
     */
    private String lastQueryErrorCode;

    /**
     * 最近一次结果查询未知说明。
     */
    private String lastQueryErrorMessage;
}
