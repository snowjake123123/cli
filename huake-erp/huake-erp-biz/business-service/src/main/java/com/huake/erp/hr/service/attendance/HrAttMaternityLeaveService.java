package com.huake.erp.hr.service.attendance;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.hr.dao.attendance.HrAttApplyMapper;
import com.huake.erp.hr.dao.attendance.HrAttLeaveMapper;
import com.huake.erp.hr.entity.attendance.HrAttApply;
import com.huake.erp.hr.entity.attendance.HrAttLeave;
import com.huake.erp.hr.entity.attendance.HrAttLeavePrenatalRule;
import com.huake.erp.hr.entity.attendance.HrAttLeaveType;
import com.huake.erp.hr.enums.attendance.HrAttApplyTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttBusinessStatusEnum;
import com.huake.erp.hr.enums.attendance.HrAttLeaveTemplateTypeEnum;
import com.huake.erp.hr.vo.dto.attendance.HrAttLeaveRuleContext;
import com.huake.erp.hr.vo.dto.attendance.HrAttMaternityLeaveFact;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 产假额度校验服务；产检假按实际分钟数归属到日期区间最近的有效产假。
 *
 * @author xiaokang
 * @since 2026-10-20
 */
@Service
public class HrAttMaternityLeaveService {

    /**
     * 申请日期按业务时区截取自然日，用于产检假与产假区间距离比较。
     */
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");
    /**
     * 参与额度累计的申请状态：审批中与已通过。审批中的产假、产检假同样占用本次生育额度，
     * 否则连续提交多张在途单可以绕过额度校验。
     */
    private static final Set<Integer> EFFECTIVE_STATUSES = Set.of(
            HrAttBusinessStatusEnum.APPROVING.getCode(), HrAttBusinessStatusEnum.APPROVED.getCode());
    /**
     * 产检假孕月额度的累计窗口（月）：只累计开始时间不早于本次申请前该月数的产检假。
     * 请假明细只保存孕月、没有预产期，按时间窗口把上一胎的产检记录隔离在窗口之外。
     */
    private static final int PRENATAL_PREGNANCY_WINDOW_MONTHS = 10;

    @Resource
    private HrAttApplyMapper applyMapper;
    @Resource
    private HrAttLeaveMapper leaveMapper;
    @Resource
    private HrAttLeaveTypeService leaveTypeService;

    /**
     * 校验产假不超过本次生育事件可用额度，并校验产检假月份额度及相邻产假额度。
     *
     * @param context 当前提交规则上下文
     */
    public void validate(HrAttLeaveRuleContext context) {
        Integer templateType = context.getLeaveType().getTemplateType();
        if (Objects.equals(templateType, HrAttLeaveTemplateTypeEnum.MATERNITY.getCode())) {
            validateMaternity(context);
        } else if (Objects.equals(templateType, HrAttLeaveTemplateTypeEnum.PRENATAL.getCode())) {
            validatePrenatal(context);
        } else {
            context.getLeave().setMaternityEntitledDays(null);
        }
    }

    /**
     * 产假可部分申请，申请时长不得超过本次生育事件扣除已关联产检假后的可休额度。
     */
    private void validateMaternity(HrAttLeaveRuleContext context) {
        HrAttLeave leave = context.getLeave();
        HrAttLeaveType type = context.getLeaveType();
        int entitledDays = entitlementDays(type, leave);
        leave.setMaternityEntitledDays(entitledDays);
        List<HrAttMaternityLeaveFact> facts = loadFacts(context.getApply());
        HrAttMaternityLeaveFact candidate = new HrAttMaternityLeaveFact(context.getApply(), leave, type);
        List<HrAttMaternityLeaveFact> maternityFacts = facts.stream().filter(this::isEffectiveMaternity)
                .collect(Collectors.toCollection(ArrayList::new));
        // 每张新产假申请作为独立生育事件，再按最近区间归集已生效产检假。
        maternityFacts.add(candidate);
        BigDecimal linkedPrenatalMinutes = facts.stream().filter(this::isEffectivePrenatal)
                .filter(fact -> Objects.equals(candidate, nearestMaternity(fact, maternityFacts)))
                .map(fact -> normalizedMinutes(fact, candidate)).reduce(BigDecimal.ZERO, BigDecimal::add);
        // 先将配置天数按本次申请快照单位折算成分钟，再扣减已归属产检假。
        int unitMinutes = positive(context.getUnitMinutes());
        BigDecimal remainingMinutes = BigDecimal.valueOf((long) entitledDays * unitMinutes)
                .subtract(linkedPrenatalMinutes).max(BigDecimal.ZERO);
        if (context.getTotalMinutes() == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_TIME_INVALID);
        }
        if (BigDecimal.valueOf(context.getTotalMinutes()).compareTo(remainingMinutes) > 0) {
            String remainingDays = remainingMinutes.divide(BigDecimal.valueOf(unitMinutes), 8, RoundingMode.DOWN)
                    .stripTrailingZeros().toPlainString();
            throw new ServiceException(HrErrorCode.HR_ATT_LEAVE_MATERNITY_LIMIT, remainingDays);
        }
    }

    /**
     * 校验产检假孕月额度，并在有有效产假时校验其可用额度。
     */
    private void validatePrenatal(HrAttLeaveRuleContext context) {
        HrAttLeave leave = context.getLeave();
        // 孕月已由前置校验器校验，额度累计使用前端填写并保存的同一月份。
        int month = leave.getPregnancyMonth();
        HrAttLeavePrenatalRule rule = context.getPrenatalRules().stream()
                .filter(item -> item.containsMonth(month)).findFirst()
                .orElseThrow(() -> new ServiceException(HrErrorCode.HR_ATT_LEAVE_PRENATAL_RULE_NOT_MATCHED));
        List<HrAttMaternityLeaveFact> facts = loadFacts(context.getApply());
        // 孕月额度按同一孕期窗口内已生效的产检假累计，比较口径与申请快照单位一致。
        LocalDate currentStart = date(context.getApply().getStartTime());
        LocalDate windowStart = currentStart == null ? null
                : currentStart.minusMonths(PRENATAL_PREGNANCY_WINDOW_MONTHS);
        long monthUsage = facts.stream().filter(this::isEffectivePrenatal)
                .filter(fact -> inPrenatalWindow(fact, windowStart))
                .filter(fact -> Objects.equals(fact.getLeave().getPregnancyMonth(), month))
                .mapToLong(this::minutes).sum();
        long requestedMinutes = context.getTotalMinutes() == null ? 0 : context.getTotalMinutes();
        int unitMinutes = positive(context.getUnitMinutes());
        if (monthUsage + requestedMinutes > (long) zero(rule.getEntitledDays()) * unitMinutes) {
            // 比较仍按原分钟口径，提示补齐命中孕月、额度及本次申请，避免“不限额”被误解为无上限。
            throw new ServiceException(HrErrorCode.HR_ATT_LEAVE_PRENATAL_LIMIT,
                    month, zero(rule.getEntitledDays()), quotaDays(monthUsage, unitMinutes),
                    quotaDays(requestedMinutes, unitMinutes));
        }
        List<HrAttMaternityLeaveFact> maternityFacts = facts.stream().filter(this::isEffectiveMaternity).toList();
        HrAttMaternityLeaveFact nearest = nearestMaternity(
                new HrAttMaternityLeaveFact(context.getApply(), leave, context.getLeaveType()), maternityFacts);
        if (nearest == null) {
            // 产检假可先于产假生效；尚无归属对象时只校验本孕月额度。
            return;
        }
        // 将同一产假轮次的既有及本次产检假统一换算到该产假的分钟单位。
        BigDecimal linkedUsage = facts.stream().filter(this::isEffectivePrenatal)
                .filter(fact -> Objects.equals(nearest, nearestMaternity(fact, maternityFacts)))
                .map(fact -> normalizedMinutes(fact, nearest)).reduce(BigDecimal.ZERO, BigDecimal::add)
                .add(normalizedMinutes(leave, requestedMinutes, nearest));
        if (BigDecimal.valueOf(minutes(nearest)).add(linkedUsage)
                .compareTo(BigDecimal.valueOf(maternityEntitlementMinutes(nearest))) > 0) {
            throw new ServiceException(HrErrorCode.HR_ATT_LEAVE_PRENATAL_MATERNITY_LIMIT);
        }
    }

    /**
     * 将校验所用分钟换为天数供提示展示，不反向改变额度比较或申请时长。
     */
    private String quotaDays(long minutes, int unitMinutes) {
        return BigDecimal.valueOf(minutes).divide(BigDecimal.valueOf(unitMinutes), 8, RoundingMode.DOWN)
                .stripTrailingZeros().toPlainString();
    }

    /**
     * 批量装载当前员工其他已生效的产假与产检假事实。
     */
    private List<HrAttMaternityLeaveFact> loadFacts(HrAttApply current) {
        // 只纳入当前审批中或已通过、且未处于取消流程的申请；修改待审期间仍使用原申请事实。
        LambdaQueryWrapper<HrAttApply> query = new LambdaQueryWrapper<HrAttApply>()
                .eq(HrAttApply::getOrgId, current.getOrgId())
                .eq(HrAttApply::getUserId, current.getUserId())
                .eq(HrAttApply::getApplyType, HrAttApplyTypeEnum.LEAVE.getCode())
                .in(HrAttApply::getBusinessStatus, EFFECTIVE_STATUSES)
                .and(wrapper -> wrapper.isNull(HrAttApply::getCancelFlowStatus)
                        .or().notIn(HrAttApply::getCancelFlowStatus,
                                PcsFlowStateEnum.PENDING.getCode(), PcsFlowStateEnum.AGREED.getCode()));
        if (current.getId() != null) {
            query.ne(HrAttApply::getId, current.getId());
        }
        // 排除当前申请，避免修改或重新校验时把本单同时作为历史事实重复累计。
        List<HrAttApply> applies = applyMapper.selectList(query);
        if (applies.isEmpty()) {
            return List.of();
        }
        Map<Long, HrAttApply> applyMap = applies.stream().collect(Collectors.toMap(HrAttApply::getId, item -> item));
        Map<Long, HrAttLeave> leaveMap = leaveMapper.selectList(new LambdaQueryWrapper<HrAttLeave>()
                        .in(HrAttLeave::getApplyId, applyMap.keySet()))
                .stream().collect(Collectors.toMap(HrAttLeave::getApplyId, item -> item));
        List<Long> leaveTypeIds = leaveMap.values().stream()
                .map(HrAttLeave::getLeaveTypeId).filter(Objects::nonNull).distinct().toList();
        List<HrAttLeaveType> types = CollUtil.isEmpty(leaveTypeIds)
                ? List.of() : leaveTypeService.listByIds(leaveTypeIds);
        Map<Long, HrAttLeaveType> typeMap = types.stream()
                .collect(Collectors.toMap(HrAttLeaveType::getId, item -> item));
        List<HrAttMaternityLeaveFact> result = new ArrayList<>();
        for (HrAttApply apply : applies) {
            HrAttLeave leave = leaveMap.get(apply.getId());
            HrAttLeaveType type = leave == null ? null : typeMap.get(leave.getLeaveTypeId());
            if (leave != null && type != null) {
                result.add(new HrAttMaternityLeaveFact(apply, leave, type));
            }
        }
        return result;
    }

    /**
     * 判断产检假是否落在本次申请的孕期累计窗口内；窗口起点缺失时不做限制。
     *
     * @param fact        既有产检假事实
     * @param windowStart 窗口起点（本次申请开始时间前推固定月数）
     * @return 开始时间不早于窗口起点返回 true
     */
    private boolean inPrenatalWindow(HrAttMaternityLeaveFact fact, LocalDate windowStart) {
        if (windowStart == null) {
            return true;
        }
        LocalDate start = date(fact.getApply().getStartTime());
        // 缺少开始时间的历史脏数据不参与累计，避免无法判断孕次时误占额度。
        return start != null && !start.isBefore(windowStart);
    }

    /**
     * 查找与产检假日期区间间隔最近的产假；距离相同按较晚开始的产假优先。
     */
    private HrAttMaternityLeaveFact nearestMaternity(HrAttMaternityLeaveFact prenatal,
                                                     List<HrAttMaternityLeaveFact> maternityFacts) {
        return maternityFacts.stream().filter(this::isMaternity)
                .min((left, right) -> {
                    // 距离相同取开始日期较晚的一轮；再相同以申请 ID 稳定决胜。
                    int distance = Long.compare(intervalDistance(prenatal, left), intervalDistance(prenatal, right));
                    if (distance != 0) {
                        return distance;
                    }
                    int recentStart = right.getApply().getStartTime().compareTo(left.getApply().getStartTime());
                    return recentStart != 0 ? recentStart
                            : right.getApply().getId().compareTo(left.getApply().getId());
                }).orElse(null);
    }

    /**
     * 计算两个含首尾日期区间之间的自然日间隔，区间重叠时距离为零。
     */
    private long intervalDistance(HrAttMaternityLeaveFact left, HrAttMaternityLeaveFact right) {
        LocalDate leftStart = date(left.getApply().getStartTime());
        LocalDate leftEnd = date(left.getApply().getEndTime());
        LocalDate rightStart = date(right.getApply().getStartTime());
        LocalDate rightEnd = date(right.getApply().getEndTime());
        if (leftStart == null || leftEnd == null || rightStart == null || rightEnd == null) {
            return Long.MAX_VALUE;
        }
        if (!leftEnd.isBefore(rightStart) && !rightEnd.isBefore(leftStart)) {
            return 0;
        }
        // 两段不重叠时，计算相邻边界日之间的间隔；不额外限制最大归属天数。
        return leftEnd.isBefore(rightStart) ? ChronoUnit.DAYS.between(leftEnd, rightStart)
                : ChronoUnit.DAYS.between(rightEnd, leftStart);
    }

    /**
     * 以申请时保存的可享天数为准；旧快照缺值时再按假期类型配置补算。
     */
    private long maternityEntitlementMinutes(HrAttMaternityLeaveFact fact) {
        Integer days = fact.getLeave().getMaternityEntitledDays();
        int entitledDays = days == null ? entitlementDays(fact.getType(), fact.getLeave()) : days;
        return (long) entitledDays * positive(fact.getLeave().getUnitMinutes());
    }

    /**
     * 按流产情形或正常生产规则计算产假可享天数。
     */
    private int entitlementDays(HrAttLeaveType type, HrAttLeave leave) {
        if (Objects.equals(leave.getFertilityStatus(), 2)) {
            return Objects.equals(leave.getMiscarriage4monthFlag(), 1)
                    ? zero(type.getMaternityMiscGe4Days()) : zero(type.getMaternityMiscLt4Days());
        }
        return zero(type.getMaternityBaseDays())
                + (Objects.equals(leave.getDystociaFlag(), 1) ? zero(type.getMaternityDystociaDays()) : 0)
                + Math.max(zero(leave.getBabyCount()) - 1, 0) * zero(type.getMaternityMultipleDays());
    }

    /**
     * 判断假期类型是否为产假。
     */
    private boolean isMaternity(HrAttMaternityLeaveFact fact) {
        return Objects.equals(fact.getType().getTemplateType(), HrAttLeaveTemplateTypeEnum.MATERNITY.getCode());
    }

    /**
     * 判断产假是否已生效且可参与产检假归属；审批中的产假同样占用本次生育额度。
     */
    private boolean isEffectiveMaternity(HrAttMaternityLeaveFact fact) {
        return isMaternity(fact)
                && EFFECTIVE_STATUSES.contains(fact.getApply().getBusinessStatus())
                && !isCancelingOrCanceled(fact.getApply());
    }

    /**
     * 判断假期类型是否为产检假。
     */
    private boolean isPrenatal(HrAttMaternityLeaveFact fact) {
        return Objects.equals(fact.getType().getTemplateType(), HrAttLeaveTemplateTypeEnum.PRENATAL.getCode());
    }

    /**
     * 判断产检假是否已生效且可占用产假额度；审批中的产检假同样占用额度。
     */
    private boolean isEffectivePrenatal(HrAttMaternityLeaveFact fact) {
        return isPrenatal(fact)
                && EFFECTIVE_STATUSES.contains(fact.getApply().getBusinessStatus())
                && !isCancelingOrCanceled(fact.getApply());
    }

    /**
     * 取消审批中或取消已通过的申请不参与当前额度计算。
     */
    private boolean isCancelingOrCanceled(HrAttApply apply) {
        return Objects.equals(apply.getCancelFlowStatus(), PcsFlowStateEnum.PENDING.getCode())
                || Objects.equals(apply.getCancelFlowStatus(), PcsFlowStateEnum.AGREED.getCode());
    }

    /**
     * 将已生效产检假的实际分钟按其申请快照折算到目标产假单位。
     */
    private BigDecimal normalizedMinutes(HrAttMaternityLeaveFact prenatal, HrAttMaternityLeaveFact maternity) {
        return normalizedMinutes(prenatal.getLeave(), minutes(prenatal), maternity);
    }

    /**
     * 按两张申请各自固化的单位分钟换算，避免当前班次配置变化影响历史额度。
     */
    private BigDecimal normalizedMinutes(HrAttLeave leave, long durationMinutes,
                                         HrAttMaternityLeaveFact maternity) {
        int prenatalUnitMinutes = positive(leave.getUnitMinutes());
        int maternityUnitMinutes = positive(maternity.getLeave().getUnitMinutes());
        return BigDecimal.valueOf(durationMinutes).multiply(BigDecimal.valueOf(maternityUnitMinutes))
                .divide(BigDecimal.valueOf(prenatalUnitMinutes), 8, RoundingMode.HALF_UP);
    }

    /**
     * 读取申请主表保存的实际覆盖分钟数。
     */
    private long minutes(HrAttMaternityLeaveFact fact) {
        return fact.getApply().getDurationMinutes() == null ? 0L : fact.getApply().getDurationMinutes();
    }

    /**
     * 将时间按业务时区转换为自然日，日期区间比较不受时分秒影响。
     */
    private LocalDate date(Date value) {
        return value == null ? null : Instant.ofEpochMilli(value.getTime()).atZone(BUSINESS_ZONE).toLocalDate();
    }

    /**
     * 读取必须为正数的单位分钟配置，缺失或无效时阻断额度计算。
     */
    private int positive(Integer value) {
        if (value == null || value <= 0) {
            throw new ServiceException(HrErrorCode.HR_ATT_LEAVE_SNAPSHOT_INVALID);
        }
        return value;
    }

    /**
     * 将可选天数配置的空值按零处理。
     */
    private int zero(Integer value) {
        return value == null ? 0 : value;
    }
}
