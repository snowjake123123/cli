package com.huake.erp.hr.service.attendance;

import cn.hutool.core.bean.BeanUtil;
import com.alibaba.fastjson2.JSON;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.hr.vo.dto.attendance.HrAttOvertimeSettlementDayDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttOvertimeSettlementSnapshotDto;
import com.huake.erp.hr.vo.resp.attendance.HrAttOvertimeSettlementDetailRespVo;
import com.huake.erp.model.base.msg.HrErrorCode;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 加班结算快照读取及展示换算，供试算、详情、日结果和发放共用。
 *
 * @author sunxk
 * @since 2026-11-04
 */
public final class HrAttOvertimeSettlementSupport {
    private HrAttOvertimeSettlementSupport() {
    }

    /**
     * 按单位应用加班取整，天制精度为日折算分钟，小时制精度为30分钟。
     */
    public static int roundValidMinutes(int minutes, Integer unit, int dayMinutes, Integer roundMode) {
        if (!List.of(1, 3).contains(unit) || dayMinutes <= 0 || roundMode == null || roundMode < 1 || roundMode > 3) {
            throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_RULE_INVALID);
        }
        RoundingMode mode = switch (roundMode) {
            case 2 -> RoundingMode.UP;
            case 3 -> RoundingMode.HALF_UP;
            default -> RoundingMode.DOWN;
        };
        int step = unit == 1 ? dayMinutes : 30;
        return BigDecimal.valueOf(minutes).divide(BigDecimal.valueOf(step), 0, mode)
                .multiply(BigDecimal.valueOf(step)).intValueExact();
    }

    /**
     * 天按目标假期日折算，小时保持分钟；比例结算不再按30分钟二次取整。
     */
    public static int compensationMinutes(int validMinutes, Integer unit, int dayMinutes,
                                          BigDecimal ratio, int compUnitMinutes) {
        BigDecimal minutes = BigDecimal.valueOf(validMinutes).multiply(ratio);
        if (Integer.valueOf(1).equals(unit)) {
            // 额度截断后可能不足整天，最后才舍入到分钟，避免除不尽或提前舍入放大额度。
            return BigDecimal.valueOf(validMinutes).multiply(ratio).multiply(BigDecimal.valueOf(compUnitMinutes))
                    .divide(BigDecimal.valueOf(dayMinutes), 0, RoundingMode.HALF_UP).intValueExact();
        }
        return minutes.setScale(0, RoundingMode.HALF_UP).intValueExact();
    }

    /**
     * 空值才代表旧申请；损坏或未知版本不能退回旧算法发放。
     */
    public static HrAttOvertimeSettlementSnapshotDto read(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            if (!Integer.valueOf(1).equals(JSON.parseObject(json).getInteger("_v"))) {
                throw new IllegalArgumentException("Unsupported settlement snapshot");
            }
            HrAttOvertimeSettlementSnapshotDto snapshot = JSON.parseObject(json, HrAttOvertimeSettlementSnapshotDto.class);
            if (snapshot.getDays() == null || snapshot.getDays().isEmpty() || snapshot.getDays().size() > 366) {
                throw new IllegalArgumentException("Missing settlement days");
            }
            Set<String> dates = new HashSet<>();
            for (HrAttOvertimeSettlementDayDto day : snapshot.getDays()) {
                LocalDate.parse(day.getBizDate());
                if (!dates.add(day.getBizDate()) || day.getDateType() == null || day.getDateType() < 1
                        || day.getDateType() > 3 || !List.of(1, 3).contains(day.getDurationUnit())
                        || day.getDayMinutes() == null || day.getDayMinutes() < 60 || day.getDayMinutes() > 1440
                        || day.getDayMinutes() % 30 != 0
                        || day.getValidMinutes() == null || day.getValidMinutes() < 0
                        || day.getActualMinutes() != null && day.getActualMinutes() < 0
                        || day.getMeasuredMinutes() != null && day.getMeasuredMinutes() < 0
                        || day.getDurationValue() == null || day.getDurationValue().signum() < 0
                        || day.getSettleType() == null || !List.of(1, 2, 4).contains(day.getSettleType())
                        || day.getCompMinutes() == null || day.getCompMinutes() < 0) {
                    throw new IllegalArgumentException("Invalid settlement day");
                }
                if (Objects.equals(day.getSettleType(), 2)
                        && (!JHLongUtil.isNotNullOrZero(day.getCompLeaveTypeId()) || day.getCompRatio() == null
                        || day.getCompRatio().compareTo(new BigDecimal("0.10")) < 0
                        || day.getCompRatio().compareTo(new BigDecimal("5.00")) > 0
                        || day.getCompRatio().stripTrailingZeros().scale() > 2 || day.getCompUnitMinutes() == null
                        || day.getCompUnitMinutes() < 30 || day.getCompUnitMinutes() > 1440
                        || day.getCompUnitMinutes() % 30 != 0)) {
                    throw new IllegalArgumentException("Invalid compensation snapshot");
                }
                int unitMinutes = day.getDurationUnit() == 1 ? day.getDayMinutes() : 60;
                int stepMinutes = day.getDurationUnit() == 1 ? day.getDayMinutes() : 30;
                if ((!Boolean.TRUE.equals(day.getQuotaLimited()) && day.getValidMinutes() % stepMinutes != 0)
                        || day.getDurationValue().compareTo(BigDecimal.valueOf(day.getValidMinutes())
                        .divide(BigDecimal.valueOf(unitMinutes), 8, RoundingMode.HALF_UP)) != 0) {
                    throw new IllegalArgumentException("Inconsistent overtime duration");
                }
                if (Objects.equals(day.getSettleType(), 2)) {
                    if (day.getCompMinutes() != compensationMinutes(day.getValidMinutes(), day.getDurationUnit(),
                            day.getDayMinutes(), day.getCompRatio(), day.getCompUnitMinutes())) {
                        throw new IllegalArgumentException("Inconsistent compensation amount");
                    }
                } else if (day.getCompMinutes() != 0 || day.getCompLeaveTypeId() != null
                        || day.getCompRatio() != null || day.getCompUnitMinutes() != null) {
                    throw new IllegalArgumentException("Compensation on non-compensatory day");
                }
            }
            if (validMinutes(snapshot) <= 0 && snapshot.getDays().stream().noneMatch(day -> Boolean.TRUE.equals(day.getQuotaLimited()))) {
                throw new IllegalArgumentException("Empty effective duration");
            }
            estimateCompMinutes(snapshot);
            return snapshot;
        } catch (RuntimeException exception) {
            throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_RULE_INVALID);
        }
    }

    /**
     * 响应只复制业务快照字段，不直接暴露持久化对象。
     */
    public static List<HrAttOvertimeSettlementDetailRespVo> toResponses(HrAttOvertimeSettlementSnapshotDto snapshot) {
        return snapshot.getDays().stream().map(day -> BeanUtil.copyProperties(day,
                HrAttOvertimeSettlementDetailRespVo.class)).toList();
    }

    /**
     * 汇总有效加班分钟，调休入账分钟不参与此合计。
     */
    public static int validMinutes(HrAttOvertimeSettlementSnapshotDto snapshot) {
        return Math.toIntExact(snapshot.getDays().stream().mapToLong(HrAttOvertimeSettlementDayDto::getValidMinutes).sum());
    }

    /**
     * 汇总逐日已取整到分钟的调休额度。
     */
    public static int estimateCompMinutes(HrAttOvertimeSettlementSnapshotDto snapshot) {
        return Math.toIntExact(snapshot.getDays().stream().mapToLong(HrAttOvertimeSettlementDayDto::getCompMinutes).sum());
    }

    /**
     * 同单位时提供合计单位，混合单位返回空。
     */
    public static Integer durationUnit(HrAttOvertimeSettlementSnapshotDto snapshot) {
        return common(snapshot, HrAttOvertimeSettlementDayDto::getDurationUnit);
    }

    /**
     * 不把天与小时直接相加。
     */
    public static BigDecimal durationValue(HrAttOvertimeSettlementSnapshotDto snapshot) {
        return durationUnit(snapshot) == null ? null : snapshot.getDays().stream()
                .map(HrAttOvertimeSettlementDayDto::getDurationValue).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * 混合单位分别累计，例如“2天＋3小时”。
     */
    public static String durationText(HrAttOvertimeSettlementSnapshotDto snapshot) {
        Map<Integer, BigDecimal> values = new LinkedHashMap<>();
        snapshot.getDays().forEach(day -> values.merge(day.getDurationUnit(), day.getDurationValue(), BigDecimal::add));
        return values.entrySet().stream().map(entry -> entry.getValue().setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
                + (entry.getKey() == 1 ? "天" : "小时")).collect(Collectors.joining("＋"));
    }

    /**
     * 目标假期不同或包含非调休结算时，不伪造统一目标。
     */
    public static Long commonCompLeaveTypeId(HrAttOvertimeSettlementSnapshotDto snapshot) {
        return common(snapshot, HrAttOvertimeSettlementDayDto::getCompLeaveTypeId);
    }

    /**
     * 比例不同返回空，完整比例以逐日明细为准。
     */
    public static BigDecimal commonCompRatio(HrAttOvertimeSettlementSnapshotDto snapshot) {
        BigDecimal first = snapshot.getDays().get(0).getCompRatio();
        return snapshot.getDays().stream().allMatch(day -> first == null ? day.getCompRatio() == null
                : day.getCompRatio() != null && first.compareTo(day.getCompRatio()) == 0) ? first : null;
    }

    /**
     * 日折算不同返回空。
     */
    public static Integer commonDayMinutes(HrAttOvertimeSettlementSnapshotDto snapshot) {
        return common(snapshot, HrAttOvertimeSettlementDayDto::getDayMinutes);
    }

    /**
     * 结算方式不同时返回空，不能用开始日方式代替整单。
     */
    public static Integer commonSettleType(HrAttOvertimeSettlementSnapshotDto snapshot) {
        return common(snapshot, HrAttOvertimeSettlementDayDto::getSettleType);
    }

    /**
     * 提取所有业务日一致的单值。
     */
    private static <T> T common(HrAttOvertimeSettlementSnapshotDto snapshot,
                                Function<HrAttOvertimeSettlementDayDto, T> getter) {
        T first = getter.apply(snapshot.getDays().get(0));
        return snapshot.getDays().stream().allMatch(day -> Objects.equals(first, getter.apply(day))) ? first : null;
    }
}
