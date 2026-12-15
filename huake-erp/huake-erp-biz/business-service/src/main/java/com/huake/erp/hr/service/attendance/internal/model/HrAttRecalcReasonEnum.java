package com.huake.erp.hr.service.attendance.internal.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 考勤重算的服务端触发原因，不代表允许覆盖人工结果。
 *
 * @author lwk
 * @since 2026-10-14
 */
@Getter
@RequiredArgsConstructor
public enum HrAttRecalcReasonEnum {

    /**
     * 1：申请生效或变更。
     */
    APPLY_EFFECT(1),
    /**
     * 2：申请取消生效。
     */
    APPLY_CANCEL(2),
    /**
     * 3：补卡落账或撤销导致事实变化。
     */
    PATCH_CHANGE(3),
    /**
     * 4：普通打卡、更新或自动打卡。
     */
    PUNCH_CHANGE(4),
    /**
     * 5：外勤审批通过。
     */
    FIELD_APPROVED(5),
    /**
     * 6：配置发布或人员归属变化。
     */
    CONFIG_CHANGE(6),
    /**
     * 7：例行结算。
     */
    SETTLE(7),
    /**
     * 8：今日及次日预计算；仅实际配置变化时升级为配置重建。
     */
    PRECALCULATE(8),
    /**
     * 9：结构修复、读取兜底或未明确来源的兼容调用。
     */
    STRUCTURE_FALLBACK(9),
    /**
     * 10：显式维护重算。
     */
    MAINTENANCE(10),
    /**
     * 11：人工固定槽调整后的汇总。
     */
    MANUAL_ADJUST(11);

    /**
     * 内部原因编码，仅用于计算上下文与日志。
     */
    private final int code;

    /**
     * 仅申请变化和配置生效可以重建已存在计划并重新投影人工槽。
     *
     * @return 是否为明确的计划重建入口
     */
    public boolean rebuildsPlan() {
        return this == APPLY_EFFECT || this == APPLY_CANCEL || this == CONFIG_CHANGE;
    }
}
