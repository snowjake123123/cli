package com.huake.erp.saga;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * Saga 登记命令。
 *
 * <p>调用方必须在本地业务事务内构造完整步骤，登记后所有步骤报文、上下文及 operationId 均不可
 * 重新生成。底座不兼容旧 Saga 之外的历史派发记录，也不会隐式追加业务完成步骤。</p>
 *
 * @author 杨海生
 * @since 2026-08-24
 */
@Getter
@Setter
public class SagaRegisterCommand {

    /** 业务事件类型。 */
    private String businessEventType;

    /** 业务单据类型。 */
    private Integer businessType;

    /** 入口业务单据 ID。 */
    private Long businessId;

    /** 根业务单据 ID。 */
    private Long rootBusinessId;

    /**
     * 可选的业务互斥键原文；相同互斥范围内的不同事件共享活动门禁。
     * 为空时沿用业务事件类型参与活动键的默认语义。
     */
    private String businessMutexKey;

    /** 业务单据编号快照。 */
    private String businessCode;

    /** 供运维检索的流程编码；为空时由底座生成。 */
    private String sagaCode;

    /** 事件前状态快照。 */
    private String oldStateJson;

    /** 需要登记的正向及补偿步骤。 */
    private List<SagaStepCommand> steps;
}
