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
 * WMS 可靠业务 Saga 步骤。
 *
 * <p>步骤报文、处理器上下文和 operationId 都在登记时冻结。恢复任务只重放这些字段，
 * 不从当前单据或前端请求重新推断。</p>
 *
 * @author 杨海生
 * @since 2026-08-24
 */
@Getter
@Setter
@TableName("wms_saga_step")
public class SagaStep implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 步骤主键。 */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /** 所属 Saga 实例 ID。 */
    private Long sagaInstanceId;

    /** 正向步骤序号；补偿步骤与被补偿步骤对应。 */
    private Integer stepNo;

    /** 步骤阶段：1 正向，2 补偿。 */
    private Integer stepPhase;

    /** 步骤类型：1 WMS 远程，2 ERP 本地。 */
    private Integer stepType;

    /**
     * 远程步骤目标服务，例如 WMS、ORDER、SETTLEMENT；ERP 本地步骤为空。
     */
    private String targetService;

    /**
     * 参与服务执行路由键。
     */
    private String executorKey;

    /**
     * 参与服务结果查询路由键。
     */
    private String queryExecutorKey;

    /**
     * 参与服务补偿路由键。
     */
    private String compensationExecutorKey;

    /**
     * 业务事实等级，决定是否允许自动补偿。
     */
    private String factLevel;

    /**
     * 业务失败收尾处理器路由键。
     */
    private String failureHandlerKey;

    /** 前置步骤 ID。 */
    private Long dependsOnStepId;

    /** 本补偿步骤所补偿的正向步骤 ID。 */
    private Long compensatesStepId;

    /** 是否关键步骤：0 否，1 是。 */
    private Integer criticalFlag;

    /** 失败策略：1 自动补偿，2 仅重试，3 禁止补偿，4 人工修复。 */
    private Integer failurePolicy;

    /** 本地步骤处理器路由键。 */
    private String handlerKey;

    /** 本地步骤不可变处理上下文 JSON。 */
    private String handlerPayload;

    /** WMS operationId；本地步骤为空。 */
    private String operationId;

    /** WMS 操作类型；本地步骤为空。 */
    private Integer actionType;

    /** 远程完整请求 JSON；本地步骤为空。 */
    private String requestPayload;

    /** 请求 JSON 的 SHA-256 摘要。 */
    private String requestDigest;

    /** 请求首次生效时间。 */
    private LocalDateTime effectiveAt;

    /** 远程回执或本地步骤结果 JSON。 */
    private String resultPayload;

    /** 步骤状态，取值见 SagaStepStatusEnum。 */
    private Integer stepStatus;

    /** 当前步骤重试次数。 */
    private Integer retryCount;

    /** 下一次可执行时间。 */
    private LocalDateTime nextRetryAt;

    /** 步骤领取人。 */
    private String owner;

    /** 步骤租约截止时间。 */
    private LocalDateTime leaseUntil;

    /** 最后稳定错误码。 */
    private String lastErrorCode;

    /** 最后错误信息。 */
    private String lastErrorMessage;

    /** 步骤成功或补偿完成时间。 */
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
