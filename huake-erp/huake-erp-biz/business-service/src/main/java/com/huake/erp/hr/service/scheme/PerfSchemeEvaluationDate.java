package com.huake.erp.hr.service.scheme;

import com.huake.erp.hr.enums.scheme.PerfSchemeCycleTypeEnum;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.Date;

/**
 * 绩效方案评估日期计算。
 *
 * @author heyangyang
 * @since 2026-12-01
 */
final class PerfSchemeEvaluationDate {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");

    private PerfSchemeEvaluationDate() {
    }

    /**
     * 取考核周期结束后的首月，评估日超过月长时取当月最后一天。
     */
    static LocalDate calculate(PerfSchemeCycleTypeEnum cycleType, LocalDate cycleTime, int evaluationPeriod) {
        YearMonth evaluationMonth = switch (cycleType) {
            case MONTHLY -> YearMonth.from(cycleTime).plusMonths(1);
            case FIRST_QUARTER -> YearMonth.of(cycleTime.getYear(), 4);
            case SECOND_QUARTER -> YearMonth.of(cycleTime.getYear(), 7);
            case THIRD_QUARTER -> YearMonth.of(cycleTime.getYear(), 10);
            case FOURTH_QUARTER, ANNUAL -> YearMonth.of(cycleTime.getYear() + 1, 1);
        };
        return evaluationMonth.atDay(Math.min(evaluationPeriod, evaluationMonth.lengthOfMonth()));
    }

    /**
     * 将旧接口的时间值换算为业务日期。
     */
    static LocalDate toLocalDate(Date date) {
        return date == null ? null : LocalDate.ofInstant(date.toInstant(), BUSINESS_ZONE);
    }

    /**
     * 将业务日期转换为持久化所用的时间值。
     */
    static Date toDate(LocalDate date) {
        return Date.from(date.atStartOfDay(BUSINESS_ZONE).toInstant());
    }

    /**
     * 获取业务时区的当天日期。
     */
    static LocalDate today() {
        return LocalDate.now(BUSINESS_ZONE);
    }
}
