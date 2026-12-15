package com.huake.erp.hr.service.attendance;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUnit;
import cn.hutool.core.date.DateUtil;
import com.huake.erp.hr.entity.attendance.HrAttLeaveGrantLadder;
import com.huake.erp.hr.entity.attendance.HrAttLeaveGrantRule;
import com.huake.erp.hr.enums.attendance.HrAttGrantQtyTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttRoundModeEnum;
import com.huake.erp.hr.enums.attendance.HrAttValidTypeEnum;
import com.huake.erp.hr.vo.dto.attendance.HrAttGrantPeriodDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 假期发放周期与数量计算服务（纯计算，无副作用）：周期形态 P × 数量 Q × 有效期 E 三轴，锚日无该日取当月最后一天。
 *
 * @author lwk
 * @since 2026-09-09
 */
@Slf4j
@Service
public class HrAttLeaveGrantCalculateService {

    /**
     * 解析参考日期所处的发放周期（开始日≤refDate 的最新周期）。
     *
     * <p>首轮与续发共用当前周期，不追补入职年份；入职日期仅作为周年/月度锚点。
     * 员工是否已入职由发放入口校验，指定日期周期允许在周期中途入职。</p>
     *
     * @param rule      发放规则
     * @param entryDate 入职日期
     * @param refDate   参考日期（通常为今天）
     * @return 所处周期
     */
    public HrAttGrantPeriodDto resolvePeriodAt(HrAttLeaveGrantRule rule, Date entryDate, Date refDate) {
        // 从 refDate 所在年/月定位锚日：锚日已过则本锚日开局，否则上一锚日开局
        Date start;
        if (isMonthly(rule)) {
            int day = anchorDayOfMonth(rule, entryDate);
            Date anchorThis = anchorDate(yearOf(refDate), monthOf(refDate), day);
            Date previousMonth = addMonths(DateUtil.beginOfMonth(refDate), -1);
            start = anchorThis.after(refDate)
                    ? anchorDate(yearOf(previousMonth), monthOf(previousMonth), day) : anchorThis;
        } else {
            int month = anchorMonth(rule, entryDate);
            int day = anchorDayOfMonth(rule, entryDate);
            Date anchorThis = anchorDate(yearOf(refDate), month, day);
            start = anchorThis.after(refDate) ? anchorDate(yearOf(refDate) - 1, month, day) : anchorThis;
        }
        return buildPeriod(rule, entryDate, start);
    }

    /**
     * 计算原始发放数量（分钟）：Q1 固定 / Q2 司龄 / Q3 工龄；显示值按时长单位换算为整数分钟。
     *
     * @param rule          发放规则
     * @param ladders       阶梯列表（司龄/工龄时使用）
     * @param entryDate     入职日期
     * @param firstWorkDate 首次参加工作日期，可为空
     * @param period        周期
     * @param durationUnit  请假时长单位：1天 2半天 3小时
     * @param unitMinutes   假期类型配置的换算关系分钟数（X小时记为1天）
     * @return 原始数量（分钟），无法计算返回 null（如工龄起点缺失、阶梯无命中）
     */
    public Integer calcRawQuantity(HrAttLeaveGrantRule rule, List<HrAttLeaveGrantLadder> ladders,
                                   Date entryDate, Date firstWorkDate, HrAttGrantPeriodDto period,
                                   Integer durationUnit, Integer unitMinutes) {
        Integer qtyType = rule.getGrantQtyType();
        if (Objects.equals(qtyType, HrAttGrantQtyTypeEnum.FIXED.getCode())) {
            return toMinutes(rule.getFixedQty(), durationUnit, unitMinutes);
        }
        Date baseDate;
        if (Objects.equals(qtyType, HrAttGrantQtyTypeEnum.SENIORITY.getCode())) {
            baseDate = entryDate;
        } else {
            baseDate = firstWorkDate;
        }
        if (baseDate == null) {
            return null;
        }
        // 发放时点按周期开始日计算完整年数（PRD 3.4.7.2）
        int years = calcCompleteYears(baseDate, period.getStartDate());
        return matchLadderQuantity(ladders, years, durationUnit, unitMinutes);
    }

    /**
     * 按日折算（D+）：应发 ×（入职日至周期结束日自然日含首尾 ÷ 周期总天数）。
     * 剩余天数 = 周期下一开始日 − 入职日（等价于含首尾自然日数）。
     *
     * @param rawMinutes 折算前数量（分钟）
     * @param entryDate  入职日期
     * @param period     周期
     * @return 折算后数量（分钟，带小数），周期总天数为0时返回原值
     */
    public BigDecimal applyProrate(Integer rawMinutes, Date entryDate, HrAttGrantPeriodDto period) {
        long totalDays = diffDays(period.getStartDate(), period.getEndDate());
        Date effectiveStart = entryDate.before(period.getStartDate()) ? period.getStartDate() : entryDate;
        long remainDays = effectiveStart.before(period.getEndDate())
                ? diffDays(effectiveStart, period.getEndDate()) : 0;
        if (totalDays <= 0 || remainDays <= 0) {
            return BigDecimal.ZERO;
        }
        return BigDecimal.valueOf(rawMinutes)
                .multiply(BigDecimal.valueOf(remainDays))
                .divide(BigDecimal.valueOf(totalDays), 6, RoundingMode.HALF_UP);
    }

    /**
     * 取整规则应用（PRD 3.4.7.2）：颗粒=假期时长单位，"不取整"按分钟截断碎数。
     *
     * @param rawMinutes      折算后数量（分钟，可带小数）
     * @param roundMode       取整规则：1不取整 2向下 3向上 4四舍五入
     * @param roundUnitMinutes 取整颗粒（分钟）
     * @return 最终发放数量（分钟）
     */
    public int applyRound(BigDecimal rawMinutes, Integer roundMode, int roundUnitMinutes) {
        if (rawMinutes == null) {
            return 0;
        }
        HrAttRoundModeEnum mode = resolveRoundMode(roundMode);
        // 不取整：仅按分钟截断碎数
        if (mode == HrAttRoundModeEnum.NONE || roundUnitMinutes <= 0) {
            return rawMinutes.setScale(0, RoundingMode.FLOOR).intValue();
        }
        BigDecimal units = rawMinutes.divide(BigDecimal.valueOf(roundUnitMinutes), 6, RoundingMode.HALF_UP);
        BigDecimal roundedUnits = switch (mode) {
            case FLOOR -> units.setScale(0, RoundingMode.FLOOR);
            case CEILING -> units.setScale(0, RoundingMode.CEILING);
            default -> units.setScale(0, RoundingMode.HALF_UP);
        };
        return roundedUnits.multiply(BigDecimal.valueOf(roundUnitMinutes)).intValue();
    }

    /**
     * 解析批次过期日期（E1/E2/E3）。
     *
     * @param rule   发放规则
     * @param period 周期
     * @return 过期日期，到期累计返回 null（持续累计）
     */
    public Date resolveExpireDate(HrAttLeaveGrantRule rule, HrAttGrantPeriodDto period) {
        if (Objects.equals(rule.getValidType(), HrAttValidTypeEnum.CARRY_OVER.getCode())) {
            return null;
        }
        if (Objects.equals(rule.getValidType(), HrAttValidTypeEnum.YEARLY_DATE.getCode())) {
            // 从周期开始年起，找首个 ≥ 周期开始日的指定锚日
            int year = yearOf(period.getStartDate());
            int month = rule.getExpireMonth() == null ? 12 : rule.getExpireMonth();
            int day = rule.getExpireDay() == null ? 31 : rule.getExpireDay();
            Date anchor = anchorDate(year, month, day);
            if (anchor.before(period.getStartDate())) {
                anchor = anchorDate(year + 1, month, day);
            }
            return anchor;
        }
        // E1：周期结束后失效 = 周期最后一天；延长 N 天则顺延
        Date periodLastDay = addDays(period.getEndDate(), -1);
        if (Objects.equals(rule.getExpireHandle(), 2) && rule.getExpireDelayDays() != null) {
            return addDays(periodLastDay, rule.getExpireDelayDays());
        }
        return periodLastDay;
    }

    /**
     * 取假期时长单位对应的取整颗粒（分钟）。
     *
     * @param durationUnit 请假时长单位：1天 2半天 3小时
     * @param unitMinutes  假期类型配置的换算关系分钟数（X小时记为1天）
     * @return 取整颗粒（分钟）
     */
    public int resolveRoundUnitMinutes(Integer durationUnit, Integer unitMinutes) {
        int dayMinutes = unitMinutes == null ? 0 : unitMinutes;
        if (Objects.equals(durationUnit, 3)) {
            // 小时制恒按 0.5 小时（30 分钟）颗粒入账（PRD 3.4.7.2）
            return 30;
        }
        if (Objects.equals(durationUnit, 2)) {
            return dayMinutes <= 0 ? 0 : Math.max(1, dayMinutes / 2);
        }
        return Math.max(0, dayMinutes);
    }

    /**
     * 计算完整年数（向下取整）：from 的周年日（2月29日按2月28日调整）超过 to 时减一。
     *
     * @param fromDate 起算日期（入职日期或首次参加工作日期）
     * @param toDate   截止日期（周期开始日）
     * @return 完整年数，不小于0
     */
    public int calcCompleteYears(Date fromDate, Date toDate) {
        int years = yearOf(toDate) - yearOf(fromDate);
        if (years < 0) {
            return 0;
        }
        // 以 from 的月日为周年锚日，落到 to 所在年比较
        Date anniversary = anchorDate(yearOf(toDate), monthOf(fromDate), dayOfMonthOf(fromDate));
        if (anniversary.after(toDate)) {
            years--;
        }
        return Math.max(0, years);
    }

    /**
     * 阶梯匹配：minYears≤年数<maxYears 命中中间行，末行（maxYears 为空）为"及以上"。
     *
     * @param ladders      阶梯列表
     * @param years        完整年数
     * @param durationUnit 请假时长单位：1天 2半天 3小时
     * @param unitMinutes  假期类型配置的换算关系分钟数（X小时记为1天）
     * @return 命中行的发放数量（分钟），无命中返回 null
     */
    public Integer matchLadderQuantity(List<HrAttLeaveGrantLadder> ladders, int years,
                                       Integer durationUnit, Integer unitMinutes) {
        if (CollUtil.isEmpty(ladders)) {
            return null;
        }
        for (HrAttLeaveGrantLadder ladder : ladders) {
            boolean aboveMin = ladder.getMinYears() != null && ladder.getMinYears() <= years;
            boolean belowMax = ladder.getMaxYears() == null || ladder.getMaxYears() > years;
            if (aboveMin && belowMax) {
                return toMinutes(ladder.getQty(), durationUnit, unitMinutes);
            }
        }
        return null;
    }

    /**
     * 显示值换算为整数分钟：显示值 × 假期类型配置的单位分钟因子，半天取一天的一半、小时按60分钟。
     *
     * @param qty          发放数量显示值（跟随假期时长单位）
     * @param durationUnit 请假时长单位：1天 2半天 3小时
     * @param unitMinutes  假期类型配置的换算关系分钟数（X小时记为1天）
     * @return 整数分钟，null 返回 null
     */
    private Integer toMinutes(BigDecimal qty, Integer durationUnit, Integer unitMinutes) {
        if (qty == null) {
            return null;
        }
        int dayMinutes = unitMinutes == null ? 0 : unitMinutes;
        long factor;
        if (Objects.equals(durationUnit, 2)) {
            if (dayMinutes <= 0) {
                return null;
            }
            factor = Math.max(1L, dayMinutes / 2L);
        } else if (Objects.equals(durationUnit, 3)) {
            factor = 60L;
        } else {
            if (dayMinutes <= 0) {
                return null;
            }
            factor = dayMinutes;
        }
        return qty.multiply(BigDecimal.valueOf(factor)).intValue();
    }

    // ==================== 私有方法 ====================

    /**
     * 按周期开始日构建周期（区间 [开始日, 下一开始日)，period_key 按开始日所在年/月生成）。
     *
     * @param rule      发放规则
     * @param entryDate 入职日期
     * @param startDate 周期开始日
     * @return 周期
     */
    private HrAttGrantPeriodDto buildPeriod(HrAttLeaveGrantRule rule, Date entryDate, Date startDate) {
        HrAttGrantPeriodDto period = new HrAttGrantPeriodDto();
        period.setStartDate(startDate);
        if (isMonthly(rule)) {
            Date nextMonth = addMonths(DateUtil.beginOfMonth(startDate), 1);
            Date end = anchorDate(yearOf(nextMonth), monthOf(nextMonth), anchorDayOfMonth(rule, entryDate));
            period.setEndDate(end);
            period.setPeriodKey(String.format("%d-%02d", yearOf(startDate), monthOf(startDate)));
        } else {
            int month = anchorMonth(rule, entryDate);
            int day = anchorDayOfMonth(rule, entryDate);
            Date end = anchorDate(yearOf(startDate) + 1, month, day);
            period.setEndDate(end);
            period.setPeriodKey(String.valueOf(yearOf(startDate)));
        }
        return period;
    }

    /**
     * 取周期锚定的"月"：入职日期起点取入职月份，指定日期起点取规则配置月份。
     *
     * @param rule      发放规则
     * @param entryDate 入职日期
     * @return 锚定月份
     */
    private int anchorMonth(HrAttLeaveGrantRule rule, Date entryDate) {
        if (isFixedAnchor(rule)) {
            return rule.getPeriodStartMonth() == null ? 1 : rule.getPeriodStartMonth();
        }
        return monthOf(entryDate);
    }

    /**
     * 取周期锚定的"日"：入职日期起点取入职日的日，指定日期起点取规则配置日。
     *
     * @param rule      发放规则
     * @param entryDate 入职日期
     * @return 锚定日
     */
    private int anchorDayOfMonth(HrAttLeaveGrantRule rule, Date entryDate) {
        if (isFixedAnchor(rule)) {
            return rule.getPeriodStartDay() == null ? 1 : rule.getPeriodStartDay();
        }
        return dayOfMonthOf(entryDate);
    }

    /**
     * 周期开始是否为指定日期（period_start_type=2）。
     *
     * @param rule 发放规则
     * @return true=指定日期，false=入职日期
     */
    private boolean isFixedAnchor(HrAttLeaveGrantRule rule) {
        return Objects.equals(rule.getPeriodStartType(), 2);
    }

    /**
     * 是否月周期（grant_period=2），否则为年周期。
     *
     * @param rule 发放规则
     * @return true=月周期
     */
    private boolean isMonthly(HrAttLeaveGrantRule rule) {
        return Objects.equals(rule.getGrantPeriod(), 2);
    }

    /**
     * 构造指定年月日日期，日超过当月实际天数时取当月最后一天
     * （覆盖 31 日小月、2月29日非闰年两种场景，PRD 3.4.7.1）。
     *
     * @param year  年
     * @param month 月
     * @param day   日
     * @return 当日零点日期
     */
    private Date anchorDate(int year, int month, int day) {
        // 当月实际天数 = 下月1日与本月1日的差
        Date monthStart = DateUtil.parse(String.format("%d-%02d-01 00:00:00", year, Math.max(1, Math.min(12, month))));
        Date nextMonthStart = DateUtil.offsetMonth(monthStart, 1);
        long daysInMonth = DateUtil.between(monthStart, nextMonthStart, DateUnit.DAY);
        int realDay = Math.max(1, Math.min(day, (int) daysInMonth));
        return beginOfDay(DateUtil.parse(String.format("%d-%02d-%02d 00:00:00", year, month, realDay)));
    }

    /**
     * 解析取整规则编码，空或非法默认向下取整（DDL 默认值）。
     *
     * @param roundMode 取整规则编码
     * @return 取整规则枚举
     */
    private HrAttRoundModeEnum resolveRoundMode(Integer roundMode) {
        for (HrAttRoundModeEnum mode : HrAttRoundModeEnum.values()) {
            if (mode.getCode().equals(roundMode)) {
                return mode;
            }
        }
        return HrAttRoundModeEnum.FLOOR;
    }

    private Date beginOfDay(Date date) {
        return DateUtil.beginOfDay(date);
    }

    private Date addDays(Date date, int days) {
        return DateUtil.offsetDay(date, days);
    }

    private Date addMonths(Date date, int months) {
        return DateUtil.offsetMonth(date, months);
    }

    private long diffDays(Date start, Date end) {
        return DateUtil.between(beginOfDay(start), beginOfDay(end), DateUnit.DAY);
    }

    private int yearOf(Date date) {
        return DateUtil.date(date).year();
    }

    private int monthOf(Date date) {
        return DateUtil.date(date).month() + 1;
    }

    private int dayOfMonthOf(Date date) {
        return DateUtil.date(date).dayOfMonth();
    }
}
