package com.huake.erp.hr.util.attendance;

import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.hr.enums.attendance.HrAttLeaveDurationUnitEnum;
import com.huake.erp.model.base.msg.HrErrorCode;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * 考勤请假时长换算工具。
 *
 * @author xiaokang
 * @since 2026-09-23
 */
public final class HrAttLeaveDurationUtil {

    private HrAttLeaveDurationUtil() {
    }

    /**
     * 小时制以配置的单次最小时长作为进位单位；未限制最小时长时使用0.5小时。
     * 天制、半天制仍由日期及上下午粒度计算，不改变其结算规则。
     */
    public static int settlementMinutes(int actualMinutes, Integer durationUnit,
                                        Integer minDurationMode, BigDecimal minDuration) {
        if (actualMinutes <= 0 || !Objects.equals(durationUnit, HrAttLeaveDurationUnitEnum.HOUR.getCode())) {
            return actualMinutes;
        }
        BigDecimal stepMinutes = hourStep(minDurationMode, minDuration).multiply(BigDecimal.valueOf(60));
        // 先对整单实际扣休分钟进位，不能先舍入小时数或逐日进位。
        return BigDecimal.valueOf(actualMinutes).divide(stepMinutes, 0, RoundingMode.CEILING)
                .multiply(stepMinutes).intValueExact();
    }

    /**
     * 返回小时制结算与步长校验共用的最小单位，单位小时。
     */
    public static BigDecimal hourStep(Integer minDurationMode, BigDecimal minDuration) {
        BigDecimal step = Objects.equals(minDurationMode, 2) ? minDuration : new BigDecimal("0.5");
        if (step == null || step.signum() <= 0 || step.remainder(new BigDecimal("0.5")).signum() != 0) {
            throw new ServiceException(HrErrorCode.HR_ATT_LEAVE_DURATION_RULE_INVALID);
        }
        return step;
    }

    /**
     * 按假期配置单位将分钟数换算为展示数值；天制和半天制均按天展示，小时制按小时展示。
     *
     * @param durationMinutes 请假分钟数
     * @param durationUnit    请假单位：1天 2半天 3小时
     * @param unitMinutes     一天换算分钟数快照
     * @return 换算后的展示数值，例如一天分钟快照按天制返回1、半天分钟按半天制返回0.5；无有效时长或单位时返回 null
     */
    public static BigDecimal convertValue(Integer durationMinutes, Integer durationUnit, Integer unitMinutes) {
        if (durationMinutes == null || durationMinutes <= 0) {
            return null;
        }
        if (Objects.equals(durationUnit, HrAttLeaveDurationUnitEnum.HOUR.getCode())) {
            return divideValue(durationMinutes, BigDecimal.valueOf(60));
        }
        if (Objects.equals(durationUnit, HrAttLeaveDurationUnitEnum.DAY.getCode())) {
            return divideDayValue(durationMinutes, unitMinutes);
        }
        if (Objects.equals(durationUnit, HrAttLeaveDurationUnitEnum.HALF_DAY.getCode())) {
            return divideDayValue(durationMinutes, unitMinutes);
        }
        return null;
    }

    /**
     * 按假期配置单位格式化请假时长，供摘要和详情展示复用。
     *
     * @param durationMinutes 请假分钟数
     * @param durationUnit    请假单位：1天 2半天 3小时
     * @param unitMinutes     一天换算分钟数快照
     * @return 格式化时长，例如“2天”“0.5天”“4小时”；无有效时长时返回 null
     */
    public static String format(Integer durationMinutes, Integer durationUnit, Integer unitMinutes) {
        return formatValue(convertValue(durationMinutes, durationUnit, unitMinutes), durationUnit);
    }

    /**
     * 按已完成折算的数值和假期配置单位格式化请假时长。
     *
     * @param value        折算后的天数或小时数
     * @param durationUnit 假期单位：1天 2半天 3小时
     * @return 格式化时长，半天制使用天展示；无有效数值或单位时返回 null
     */
    public static String formatValue(BigDecimal value, Integer durationUnit) {
        if (value == null || durationUnit == null) {
            return null;
        }
        Integer displayUnit = Objects.equals(durationUnit, HrAttLeaveDurationUnitEnum.HALF_DAY.getCode())
                ? HrAttLeaveDurationUnitEnum.DAY.getCode() : durationUnit;
        HrAttLeaveDurationUnitEnum durationUnitEnum = HrAttLeaveDurationUnitEnum.getByCode(displayUnit);
        return durationUnitEnum == null ? null : value.stripTrailingZeros().toPlainString() + durationUnitEnum.getName();
    }

    private static BigDecimal divideDayValue(Integer durationMinutes, Integer unitMinutes) {
        if (unitMinutes == null || unitMinutes <= 0) {
            return null;
        }
        return divideValue(durationMinutes, BigDecimal.valueOf(unitMinutes));
    }

    /**
     * 按分钟基数保留两位小数并去除末尾无意义的零。
     *
     * @param durationMinutes 请假分钟数
     * @param divisorMinutes  单位分钟数
     * @return 去除无意义尾零的十进制数
     */
    private static BigDecimal divideValue(Integer durationMinutes, BigDecimal divisorMinutes) {
        if (divisorMinutes.signum() <= 0) {
            return null;
        }
        return BigDecimal.valueOf(durationMinutes)
                .divide(divisorMinutes, 2, RoundingMode.HALF_UP)
                .stripTrailingZeros();
    }
}
