package com.huake.erp.saga;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Saga 单步骤登记命令。
 *
 * @author 杨海生
 * @since 2026-08-24
 */
@Getter
@Setter
public class SagaStepCommand {

    /** 正向流程步骤号。 */
    private Integer stepNo;

    /** 步骤阶段：1 正向，2 补偿。 */
    private Integer stepPhase;

    /** 步骤类型：1 参与服务远程，2 ERP 本地。 */
    private Integer stepType;

    /**
     * 远程步骤目标服务；本地步骤为空。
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
     * 业务事实等级。
     */
    private String factLevel;

    /**
     * 业务失败收尾处理器路由键。
     */
    private String failureHandlerKey;

    /** 前置步骤号。 */
    private Integer dependsOnStepNo;

    /** 本补偿步骤对应的正向步骤号。 */
    private Integer compensatesStepNo;

    /** 是否关键步骤：0 否，1 是。 */
    private Integer criticalFlag;

    /** 失败策略：1 自动补偿，2 仅重试，3 禁止补偿，4 人工修复。 */
    private Integer failurePolicy;

    /** ERP 本地步骤处理器路由键。 */
    private String handlerKey;

    /** ERP 本地步骤冻结上下文。 */
    private String handlerPayload;

    /** 参与服务动作类型。 */
    private Integer actionType;

    /** 预先固化的参与服务 operationId；请求由前置本地步骤生成时使用。 */
    private String operationId;

    /** 预先固化的参与服务生效时间；请求由前置本地步骤生成时可为空。 */
    private LocalDateTime effectiveAt;

    /** 远程完整请求对象；登记时序列化后冻结，允许由前置本地步骤后续固化时为空。 */
    private Object request;

}
