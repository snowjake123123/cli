package com.huake.erp.hr.service.attendance.internal.model;

import cn.hutool.core.date.DateUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.HrErrorCode;
import lombok.Getter;

import java.util.Date;
import java.util.Objects;

/**
 * 本次重算的只读来源，不持久化人工依据，也不携带全局覆盖开关。
 *
 * @author lwk
 * @since 2026-10-14
 */
@Getter
public final class HrAttRecalcContext {

    /**
     * 服务端触发原因；未明确来源时使用保守兜底。
     */
    private final HrAttRecalcReasonEnum reason;

    /**
     * 业务日期，yyyy-MM-dd，与既有业务日装载口径一致。
     */
    private final String businessDate;

    /**
     * 本次变化的申请、打卡事实或配置主键，可为空。
     */
    private final Long changeId;

    /**
     * 既有可靠事件键，可为空，不另建人工事件系统。
     */
    private final String eventKey;

    private HrAttRecalcContext(HrAttRecalcReasonEnum reason, Date day, Long changeId, String eventKey) {
        this.reason = reason == null ? HrAttRecalcReasonEnum.STRUCTURE_FALLBACK : reason;
        this.businessDate = DateUtil.formatDate(Objects.requireNonNull(day));
        this.changeId = changeId;
        this.eventKey = eventKey;
    }

    /**
     * 为没有单据来源的任务或兼容入口构造重算上下文。
     *
     * @param reason 服务端原因
     * @param day 业务日期
     * @return 不可变重算来源
     */
    public static HrAttRecalcContext of(HrAttRecalcReasonEnum reason, Date day) {
        return of(reason, day, null, null);
    }

    /**
     * 为业务变化构造重算上下文，不根据原因授予人工覆盖权限。
     *
     * @param reason 服务端原因
     * @param day 业务日期
     * @param changeId 变化对象主键
     * @param eventKey 既有事件键
     * @return 不可变重算来源
     */
    public static HrAttRecalcContext of(HrAttRecalcReasonEnum reason, Date day, Long changeId, String eventKey) {
        return new HrAttRecalcContext(reason, day, changeId, eventKey);
    }

    /**
     * 缺省来源按保守兜底处理，并防止跨业务日复用申请影响。
     *
     * @param context 本次来源，可为空
     * @param day 计算目标业务日期
     * @return 已校验或补齐的重算来源
     */
    public static HrAttRecalcContext resolve(HrAttRecalcContext context, Date day) {
        if (context == null) {
            return of(HrAttRecalcReasonEnum.STRUCTURE_FALLBACK, day);
        }
        if (!Objects.equals(context.getBusinessDate(), DateUtil.formatDate(day))) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONTEXT_CHANGED);
        }
        return context;
    }
}
