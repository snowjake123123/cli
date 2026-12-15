package com.huake.erp.hr.vo.dto.attendance;

import com.huake.erp.hr.entity.attendance.HrAttOvertimeDateRule;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 加班申请规则评估结果。
 *
 * <p>承载按区间逐日评估后的固化口径：加班类型与日期规则取开始时间所在业务日，
 * 有效时长为全区间各业务日按规则扣除与取整后的合计分钟数。</p>
 *
 * @author xiaokang
 * @since 2026-09-30
 */
@Getter
@Setter
public class HrAttOvertimeEvaluationDto {

    /**
     * 开始日加班类型：1工作日 2休息日 3节假日
     */
    private Integer dateType;

    /**
     * 开始日命中的日期规则（固化 settleType/compLeaveTypeId/compRatio/dayMinutes 的来源）
     */
    private HrAttOvertimeDateRule dateRule;

    /**
     * 加班时长计算方式：1按申请时长 2按打卡和申请时段交集 3按打卡时长
     */
    private Integer calcType;

    /**
     * 班次日时长（小时），天数折算口径
     */
    private BigDecimal dayHours;

    /**
     * 全区间有效时长合计（分钟），已按日期规则逐日取整
     */
    private Integer validMinutes;

    /** 逐日结算结果，提交时固化、试算时仅展示。 */
    private HrAttOvertimeSettlementSnapshotDto settlementSnapshot;

    /** 当前区间是否存在需要员工选择补偿方式的业务日。 */
    private Boolean employeeChoice;
}
