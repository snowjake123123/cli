package com.huake.erp.hr.service.attendance;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.date.DateUtil;
import com.huake.erp.hr.service.attendance.internal.HrAttImportDateGuard;
import cn.hutool.extra.spring.SpringUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.hr.dao.attendance.HrAttApplyMapper;
import com.huake.erp.hr.dao.attendance.HrAttAdjustRecordMapper;
import com.huake.erp.hr.dao.attendance.HrAttDayNodeMapper;
import com.huake.erp.hr.dao.attendance.HrAttDayResultMapper;
import com.huake.erp.hr.dao.attendance.HrAttGroupVersionMapper;
import com.huake.erp.hr.dao.attendance.HrAttLeaveCoverMapper;
import com.huake.erp.hr.dao.attendance.HrAttOvertimeMapper;
import com.huake.erp.hr.dao.attendance.HrAttPunchEventMapper;
import com.huake.erp.hr.dao.attendance.HrAttTravelSegmentMapper;
import com.huake.erp.hr.dao.HrEmployeeJobHistoryMapper;
import com.huake.erp.hr.entity.HrEmployeeJobHistory;
import com.huake.erp.hr.entity.attendance.HrAttApply;
import com.huake.erp.hr.entity.attendance.HrAttAdjustRecord;
import com.huake.erp.hr.entity.attendance.HrAttDayNode;
import com.huake.erp.hr.entity.attendance.HrAttDayResult;
import com.huake.erp.hr.entity.attendance.HrAttGroupVersion;
import com.huake.erp.hr.entity.attendance.HrAttLeaveCover;
import com.huake.erp.hr.entity.attendance.HrAttOvertime;
import com.huake.erp.hr.entity.attendance.HrAttPunchEvent;
import com.huake.erp.hr.entity.attendance.HrAttShift;
import com.huake.erp.hr.entity.attendance.HrAttShiftRuleSnapshot;
import com.huake.erp.hr.entity.attendance.HrAttShiftSegment;
import com.huake.erp.hr.entity.attendance.HrAttTravelSegment;
import com.huake.erp.hr.enums.attendance.HrAttApplyTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttAdjustTargetTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttAdjustTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttBusinessStatusEnum;
import com.huake.erp.hr.enums.attendance.HrAttNodeResultEnum;
import com.huake.erp.hr.enums.attendance.HrAttSourceEnum;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;
import com.huake.erp.hr.service.attendance.internal.HrAttDayChangeLocks;
import com.huake.erp.hr.service.attendance.internal.model.HrAttDayCalcInput;
import com.huake.erp.hr.service.attendance.internal.model.HrAttLateArrivalAllowance;
import com.huake.erp.hr.service.attendance.internal.model.HrAttRecalcContext;
import com.huake.erp.hr.service.attendance.internal.model.HrAttRecalcReasonEnum;
import com.huake.erp.hr.service.attendance.internal.result.HrAttDayCalcOutput;
import com.huake.erp.hr.vo.dto.attendance.HrAttConfigRecalcMessage;
import com.huake.erp.hr.vo.dto.attendance.HrAttPunchDayContext;
import com.huake.erp.hr.vo.resp.attendance.HrAttPunchPreJudgeRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttScopeOwnerVo;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Comparator;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 行政考勤当日节点生成、事实匹配和日结果重算服务。
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Slf4j
@Service
public class HrAttDayCalcService {

    private static final String CACHE_KEY = "jh_erp:ten:%s:org:%s:hr_att:day-node:v2:%s:user:%s";

    private static final long CACHE_TTL_SECONDS = 72L * 60 * 60;

    @Resource
    private HrAttDayNodeMapper hrAttDayNodeMapper;
    @Resource
    private HrAttLeaveCoverMapper hrAttLeaveCoverMapper;
    @Resource
    private HrAttTravelSegmentMapper hrAttTravelSegmentMapper;
    @Resource
    private HrAttOvertimeMapper hrAttOvertimeMapper;
    @Resource
    private HrAttApplyOvertimeService applyOvertimeService;
    @Resource
    private HrAttDayNodeSyncService hrAttDayNodeSyncService;

    @Resource
    private HrAttApplyMapper hrAttApplyMapper;

    @Resource
    private HrAttDayResultMapper hrAttDayResultMapper;
    @Resource
    private HrAttAdjustRecordMapper hrAttAdjustRecordMapper;
    @Resource
    private MessageSource messageSource;

    @Resource
    private HrAttPunchEventMapper hrAttPunchEventMapper;

    @Resource
    private HrAttDayConfigService hrAttDayConfigService;
    @Resource
    private HrAttDayConfigPreviewService dayConfigPreviewService;
    @Resource
    private HrAttGroupVersionMapper hrAttGroupVersionMapper;
    @Resource
    private HrAttConfirmChangeService hrAttConfirmChangeService;
    @Resource
    private HrEmployeeJobHistoryMapper hrEmployeeJobHistoryMapper;

    /**
     * 批量预载目标登记或当前计算使用的入离职日期；普通历史重算不调用本方法。
     *
     * @param tenantId 租户ID
     * @param orgId 组织ID
     * @param day 业务日期
     * @param contexts 本批人员配置上下文
     */
    public void preloadPersonnelDates(Long tenantId, Long orgId, Date day,
                                      Collection<HrAttPunchDayContext> contexts) {
        if (contexts.isEmpty()) {
            return;
        }
        List<Long> ids = contexts.stream().filter(Objects::nonNull).map(HrAttPunchDayContext::getOwner)
                .filter(Objects::nonNull).map(owner -> owner.getEmployeeId()).filter(Objects::nonNull)
                .distinct().toList();
        Map<Long, HrEmployeeJobHistory> dates = ids.isEmpty() ? Map.of()
                : hrEmployeeJobHistoryMapper.selectAttendanceDates(tenantId, orgId, ids, HrAttBusinessDate.of(day))
                .stream().collect(Collectors.toMap(HrEmployeeJobHistory::getEmployeeId, value -> value, (a, b) -> a));
        for (HrAttPunchDayContext context : contexts) {
            if (context == null) {
                continue;
            }
            Long employeeId = context.getOwner() == null ? null : context.getOwner().getEmployeeId();
            HrEmployeeJobHistory history = employeeId == null ? null : dates.get(employeeId);
            context.setPersonnelEntryDate(history == null ? null : history.getEntryDate());
            context.setPersonnelLeaveDate(history == null ? null : history.getLeaveDate());
            context.setPersonnelDatesLoaded(true);
        }
    }

    /**
     * 按组织批量加载前日晚走额度，只给目标日有上班班次的人员使用。
     *
     * @param orgId 组织 ID
     * @param day 目标业务日期
     * @param contexts 用户与目标日上下文
     */
    public void preloadLateArrivalAllowances(Long orgId, Date day, Map<Long, HrAttPunchDayContext> contexts) {
        List<Long> users = contexts.entrySet().stream().filter(entry -> canUseLateArrivalAllowance(entry.getValue()))
                .map(Map.Entry::getKey).toList();
        Map<Long, Integer> allowances = users.isEmpty() ? Map.of() : hrAttDayNodeMapper
                .selectLateArrivalAllowances(orgId, HrAttBusinessDate.of(day).minusDays(1), users).stream()
                .collect(Collectors.toMap(HrAttLateArrivalAllowance::userId, HrAttLateArrivalAllowance::minutes));
        contexts.forEach((id, context) -> {
            if (context != null) {
                context.setPreviousLateAllowanceMinutes(allowances.getOrDefault(id, 0));
            }
        });
    }

    private boolean canUseLateArrivalAllowance(HrAttPunchDayContext context) {
        return Boolean.TRUE.equals(HrAttPunchNeedResolver.resolve(context).getNeedPunch())
                && Integer.valueOf(1).equals(context.getDayRule().getDateType())
                && context.getShiftSnapshot() != null && context.getShiftSnapshot().getSegments().stream()
                .anyMatch(segment -> Integer.valueOf(1).equals(segment.getOnPunchFlag()));
    }

    private void loadLateArrivalAllowance(SimpleUserInfo user, HrAttPunchDayContext context) {
        if (context.getPreviousLateAllowanceMinutes() == null) {
            preloadLateArrivalAllowances(user.getOrgId(), context.getBusinessDate(), Map.of(user.getUserId(), context));
        }
    }

    /**
     * 兼容原查询入口名称，只读取已经适配的节点，不在读请求中创建计划。
     *
     * @param user           当前用户（租户/组织/用户三要素）
     * @param attendanceDate 业务日期
     * @return 当日节点
     */
    public List<HrAttDayNode> getOrBuild(SimpleUserInfo user, Date attendanceDate) {
        return listReadonly(user, attendanceDate);
    }

    /**
     * 只读读取指定业务日节点：缓存未命中则查库，库中无节点时返回空列表。
     *
     * <p>供GET类接口使用；只回源和缓存已适配的计划，不生成节点或修改节点修订。
     * 节点重建仅由申请生效/撤回或配置变更入口负责。</p>
     *
     * @param user           当前用户（租户/组织/用户三要素）
     * @param attendanceDate 业务日期
     * @return 当日节点，无则空列表
     */
    public List<HrAttDayNode> listReadonly(SimpleUserInfo user, Date attendanceDate) {
        return listReadonly(user, attendanceDate, null);
    }

    /**
     * 在同次只读链路复用配置及人员日，节点缓存仍核对真实生成修订与结果版本。
     *
     * @param user           当前用户
     * @param attendanceDate 业务日期
     * @param context        同次请求已装载的上下文，可空；不可跨请求保存
     * @return 已适配的有效节点
     */
    public List<HrAttDayNode> listReadonly(SimpleUserInfo user, Date attendanceDate, HrAttPunchDayContext context) {
        return listReadonly(user, attendanceDate, context, null);
    }

    private List<HrAttDayNode> listReadonly(SimpleUserInfo user, Date attendanceDate, HrAttPunchDayContext context,
                                           Map<LocalDate, HrAttPunchDayContext> adjacentContexts) {
        // 1. 只复用同次请求的数据；其他调用重新从数据库装载权威目标和修订。
        if (context == null) {
            HrAttDayResult result = findResult(user.getOrgId(), user.getUserId(), attendanceDate);
            if (result == null) {
                return List.of();
            }
            if (!Integer.valueOf(1).equals(result.getSource())) {
                return listNodes(user.getOrgId(), user.getUserId(), attendanceDate);
            }
            context = hrAttDayConfigService.loadReadonlyFromResult(result);
        }
        if (adjacentContexts != null) {
            adjacentContexts.put(HrAttBusinessDate.of(attendanceDate), context);
        }
        if (context.getDayResult() == null) {
            return List.of();
        }
        HrAttDayResult result = contextResult(user, attendanceDate, context);
        if (!Integer.valueOf(1).equals(result.getSource())) {
            return listNodes(user.getOrgId(), user.getUserId(), attendanceDate);
        }
        String key = cacheKey(user.getTenantId(), user.getOrgId(), user.getUserId(), attendanceDate);
        // 2. 节点缓存按不可变组版本ID和日结果CAS核对，失败回源已持久化节点。
        List<HrAttDayNode> cachedNodes = null;
        try {
            String cached = RedisUtil.strGet(key);
            if (cached != null) {
                JSONObject value = JSON.parseObject(cached);
                if (Integer.valueOf(2).equals(value.getInteger("nodePlanVersion"))
                        && Objects.equals(value.getLong("groupVersionId"), context.getGroupVersionId())
                        && Objects.equals(value.getInteger("resultVersion"), result.getVersion())) {
                    List<HrAttDayNode> nodes = value.getJSONArray("nodes").toJavaList(HrAttDayNode.class);
                    requireCurrentPlan(context, result, nodes);
                    cachedNodes = HrAttDayNodeComposer.describe(nodes);
                }
            }
        } catch (RuntimeException exception) {
            log.warn("读取已适配节点缓存失败，回源数据库，userId={}", user.getUserId(), exception);
        }
        if (cachedNodes != null) {
            return currentWindowNodes(user, context, cachedNodes);
        }
        List<HrAttDayNode> nodes = listNodes(user.getOrgId(), user.getUserId(), attendanceDate);
        requireCurrentPlan(context, result, nodes);
        try {
            JSONObject value = new JSONObject();
            value.put("nodePlanVersion", 2);
            value.put("groupVersionId", context.getGroupVersionId());
            value.put("resultVersion", result.getVersion());
            value.put("nodes", nodes);
            RedisUtil.strSet(key, value.toJSONString(), CACHE_TTL_SECONDS);
        } catch (RuntimeException exception) {
            log.warn("写入已适配节点缓存失败，userId={}", user.getUserId(), exception);
        }
        return currentWindowNodes(user, context, nodes);
    }

    /**
     * 当已保存节点仍是旧窗口时，按最新额度计算本次读取的节点，保留原节点 ID。
     *
     * @param user 当前人员
     * @param context 权威日配置
     * @param nodes 已保存有效节点
     * @return 本次应使用的有效节点
     */
    private List<HrAttDayNode> currentWindowNodes(SimpleUserInfo user, HrAttPunchDayContext context, List<HrAttDayNode> nodes) {
        if (!windowChanged(user, context, nodes)) {
            return nodes;
        }
        HrAttDayCalcInput input = loadInput(user, context, context.getDayResult());
        HrAttDayCalcOutput output = HrAttDayCalculator.calculate(input, new Date());
        if (topologyChanged(input, output)) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONTEXT_CHANGED);
        }
        return HrAttDayNodeComposer.describe(output.getNodes().stream().filter(HrAttDayNodeComposer::isValid).toList());
    }

    /**
     * 核对班次上班窗口与弹性下班时刻。申请替换的节点仍使用申请自身窗口。
     */
    private boolean windowChanged(SimpleUserInfo user, HrAttPunchDayContext context, List<HrAttDayNode> nodes) {
        if (nodes.isEmpty() || context.getShiftSnapshot() == null) {
            return false;
        }
        loadLateArrivalAllowance(user, context);
        List<HrAttShiftSegment> segments = context.getShiftSnapshot().getSegments();
        List<HrAttDayNode> baseNodes = HrAttDayNodeComposer.composeBaseNodes(context, user, segments, context.getBusinessDate());
        HrAttDayNodeIndex baseIndex = HrAttDayNodeIndex.build(baseNodes, segments);
        HrAttDayNodeIndex storedIndex = HrAttDayNodeIndex.build(nodes, segments);
        HrAttDayNode baseOn = baseNodes.stream().filter(baseIndex::firstOnNode).findFirst().orElse(null);
        HrAttDayNode storedOn = nodes.stream().filter(storedIndex::firstOnNode)
                .filter(HrAttPunchFactMatcher::requiresPunch).findFirst().orElse(null);
        if (baseOn != null && storedOn != null && !Objects.equals(storedOn.getWindowEnd(), baseOn.getWindowEnd())) {
            return true;
        }
        HrAttShift shift = context.getShiftSnapshot().getShift();
        HrAttDayNode baseOff = baseIndex.lastOffNode();
        HrAttDayNode storedOff = storedIndex.lastOffNode();
        if (shift == null || !Integer.valueOf(2).equals(shift.getShiftType()) || baseOff == null || storedOff == null) {
            return false;
        }
        Date actualOn = storedOn == null ? null : storedOn.getActualTime();
        if (storedOn != null && Integer.valueOf(2).equals(storedOn.getEvidenceType())) {
            HrAttPunchEvent ordinary = HrAttPunchFactIndex.build(
                    listValidFacts(user.getOrgId(), user.getUserId(), context.getBusinessDate()), nodes, nodes, false)
                    .selectRegular(storedOn, Set.of());
            actualOn = ordinary == null ? null : ordinary.getEventTime();
        }
        int offset = HrAttPunchFactMatcher.offTimeOffset(shift, baseOn == null ? null : baseOn.getScheduledTime(), actualOn, 0);
        return !Objects.equals(storedOff.getScheduledTime(), DateUtil.offsetMinute(baseOff.getScheduledTime(), offset))
                || !Objects.equals(storedOff.getWindowEnd(), DateUtil.offsetMinute(baseOff.getWindowEnd(), offset));
    }

    /**
     * 使用日结果选择相邻业务日，再按当前有效节点窗口筛选；不落库。
     *
     * @param user 登录用户
     * @param today 当前业务日期
     * @param now 当前时间
     * @param contexts 收集已加载的业务日配置，可空
     * @return 昨日跨夜和次日提前开放的节点
     */
    List<HrAttDayNode> listOpenAdjacentNodes(SimpleUserInfo user, Date today, Date now,
                                           Map<LocalDate, HrAttPunchDayContext> contexts) {
        List<LocalDate> dates = hrAttDayResultMapper.selectOpenAdjacentDays(user.getOrgId(), user.getUserId(),
                HrAttBusinessDate.of(today), now);
        log.debug("读取相邻业务日开放节点，orgId={}, userId={}, dates={}", user.getOrgId(), user.getUserId(), dates);
        List<HrAttDayNode> nodes = new ArrayList<>();
        // 只有固定的昨日/次日两个候选；分别复用历史冻结与未来实时选版，不随节点数量查库。
        if (dates.contains(HrAttBusinessDate.of(today).minusDays(1))) {
            nodes.addAll(listReadonly(user, HrAttBusinessDate.offsetDays(today, -1), null, contexts));
        }
        if (dates.contains(HrAttBusinessDate.of(today).plusDays(1))) {
            nodes.addAll(listReadonly(user, HrAttBusinessDate.offsetDays(today, 1), null, contexts));
        }
        return nodes.stream().filter(HrAttPunchFactMatcher::requiresPunch)
                .filter(node -> node.getWindowStart() != null && node.getWindowEnd() != null
                        && !now.before(node.getWindowStart()) && !now.after(node.getWindowEnd())).toList();
    }

    /**
     * 按当前规则重建指定人员业务日节点并汇总日结果。
     *
     * @param user           当前用户（租户/组织/用户三要素）
     * @param attendanceDate 业务日期
     * @return 重建后的节点
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public List<HrAttDayNode> recalculate(SimpleUserInfo user, Date attendanceDate) {
        return recalculate(user, attendanceDate, null, null);
    }

    /**
     * 以服务端原因执行日重算，原因本身不授权覆盖人工槽。
     *
     * @param user           目标员工的租户、组织与用户信息
     * @param attendanceDate 业务日期
     * @param context        已装配配置，可为空
     * @param recalcContext  本次来源；为空时保守兜底
     * @return 重算后的节点
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public List<HrAttDayNode> recalculate(SimpleUserInfo user, Date attendanceDate, HrAttPunchDayContext context,
                                          HrAttRecalcContext recalcContext) {
        List<String> locks = HrAttDayChangeLocks.acquire(user.getTenantId(), user.getOrgId(), user.getUserId(), attendanceDate);
        try {
            return doRecalculate(user, attendanceDate, context, HrAttRecalcContext.resolve(recalcContext, attendanceDate));
        } finally {
            HrAttDayChangeLocks.release(locks);
        }
    }

    /**
     * 在调用方已持有员工业务日锁和事务的前提下执行重算，用于管理员调整事实落库后的同步重算。
     *
     * <p>与 {@link #recalculate(SimpleUserInfo, Date, HrAttPunchDayContext, HrAttRecalcContext)} 共用同一重算逻辑，
     * 不重复取锁；调用方事务回滚时节点、日结果及确认变化一并回滚。</p>
     *
     * @param user           目标员工的租户、组织与用户信息
     * @param attendanceDate 业务日期
     * @param context        已装配配置，可为空
     * @param recalcContext  本次来源；为空时保守兜底
     * @return 重算后的节点
     */
    public List<HrAttDayNode> recalculateLocked(SimpleUserInfo user, Date attendanceDate, HrAttPunchDayContext context,
                                                HrAttRecalcContext recalcContext) {
        return doRecalculate(user, attendanceDate, context, HrAttRecalcContext.resolve(recalcContext, attendanceDate));
    }

    private List<HrAttDayNode> doRecalculate(SimpleUserInfo user, Date attendanceDate,
                                             HrAttPunchDayContext preparedContext, HrAttRecalcContext recalcContext) {
        Long orgId = user.getOrgId();
        Long userId = user.getUserId();
        Date businessDate = HrAttBusinessDate.startOfDay(HrAttBusinessDate.of(attendanceDate));
        HrAttDayResult existing = findResult(orgId, userId, businessDate);
        if (!HrAttBusinessDate.of(businessDate).isBefore(HrAttBusinessDate.of(new Date()))) {
            // 按日期更新计算目标；预计算负责节点适配，不再依赖配置激活Job。
            hrAttDayConfigService.initializeForCalculation(user, businessDate);
            existing = findResult(orgId, userId, businessDate);
        }
        if (existing != null && !HrAttSourceEnum.NATIVE.getCode().equals(existing.getSource())) {
            return listNodes(orgId, userId, businessDate);
        }
        return doRecalculateInTx(user, businessDate, preparedContext, existing, recalcContext);
    }

    /**
     * 执行重算的事务内逻辑，调用方须已持有员工业务日锁。
     *
     * <p>流程为「第一级判定 → 第二级构造节点」两级：先由
     * {@link HrAttPunchNeedResolver} 纯内存判定当天是否需要打卡，判定不通过时
     * 直接清空本日节点并写入日结果；判定通过后才查时段表与打卡事实。</p>
     *
     * <p>顺序不可颠倒：listSegments 是一次数据库查询，若放在判定之前，
     * 无需打卡的日子会白查一次时段表。</p>
     *
     * @param user            当前用户（租户/组织/用户三要素）
     * @param businessDate    业务日期零点
     * @param preparedContext 已装配的内核上下文，可为空
     * @param existing        已有日结果，可为空
     * @param recalcContext   本次服务端重算来源
     * @return 重建后的节点
     */
    private List<HrAttDayNode> doRecalculateInTx(SimpleUserInfo user, Date businessDate,
                                                 HrAttPunchDayContext preparedContext, HrAttDayResult existing,
                                                 HrAttRecalcContext recalcContext) {
        boolean historicalBackfill = existing == null
                && HrAttBusinessDate.of(businessDate).isBefore(HrAttBusinessDate.of(new Date()))
                && recalcContext != null
                // 补卡提交前已校验持久化异常节点，缺少历史日结果时按当前规则补建日结果。
                && (recalcContext.getReason() == HrAttRecalcReasonEnum.APPLY_EFFECT
                || recalcContext.getReason() == HrAttRecalcReasonEnum.APPLY_CANCEL
                || recalcContext.getReason() == HrAttRecalcReasonEnum.PATCH_CHANGE);
        // 没有人员日时先按业务日配置判定免打卡：免打卡不建行，只清理残留节点。
        if (existing == null && HrAttPunchNeedResolver.isNoAttendance(preparedContext != null ? preparedContext
                : dayConfigPreviewService.resolve(user.getOrgId(), List.of(user.getUserId()),
                HrAttBusinessDate.of(businessDate)).get(user.getUserId()))) {
            return removeNoAttendanceDay(user, businessDate, null, recalcContext);
        }
        HrAttPunchDayContext context = historicalBackfill
                ? hrAttDayConfigService.loadForApplication(user.getOrgId(), user.getUserId(), businessDate)
                : recalcContext != null && recalcContext.getReason() == HrAttRecalcReasonEnum.CONFIG_CHANGE
                ? hrAttDayConfigService.loadApplicable(user.getOrgId(), user.getUserId(), businessDate)
                : hrAttDayConfigService.load(user.getOrgId(), user.getUserId(), businessDate, true, preparedContext);
        if (recalcContext != null && recalcContext.getReason() == HrAttRecalcReasonEnum.CONFIG_CHANGE
                && preparedContext != null && Objects.equals(context.getGroupVersionId(), preparedContext.getGroupVersionId())) {
            context.setOwner(preparedContext.getOwner());
            context.setPersonnelEntryDate(preparedContext.getPersonnelEntryDate());
            context.setPersonnelLeaveDate(preparedContext.getPersonnelLeaveDate());
            context.setPersonnelDatesLoaded(preparedContext.isPersonnelDatesLoaded());
            context.setPersonnelEligible(preparedContext.getPersonnelEligible());
        }
        // 免打卡人员日不保留考勤数据；先于预计算只读短路，当天已生成的结果同样清理。
        if (HrAttPunchNeedResolver.isNoAttendance(context)) {
            return removeNoAttendanceDay(user, businessDate, existing, recalcContext);
        }
        if (!historicalBackfill) {
            existing = contextResult(user, businessDate, context);
        }
        boolean restPlanRefresh = false;
        if (recalcContext != null && recalcContext.getReason() == HrAttRecalcReasonEnum.PRECALCULATE
                && sameBasis(context, existing)
                && !Boolean.FALSE.equals(context.getPersonnelEligible())) {
            List<HrAttDayNode> nodes = listNodes(user.getOrgId(), user.getUserId(), businessDate);
            restPlanRefresh = HrAttDayNodeCoverComposer.requiresOvertimeNodes(context) && context.getGroup() != null
                    && (nodes.size() != 2 || nodes.stream().anyMatch(node -> !HrAttDayNodeComposer.isUnscheduledOvertime(node)));
            if (!restPlanRefresh && (HrAttBusinessDate.of(businessDate).isAfter(HrAttBusinessDate.of(new Date()))
                    || existing.getActualAttendanceFlag() != null) && !windowChanged(user, context, nodes)) {
                // 已适配日期只读节点，不重复装载申请、覆盖和打卡事实。
                return nodes;
            }
        }
        HrAttDayCalcInput input = loadInput(user, context, existing);
        input.setRecalcContext(HrAttRecalcContext.resolve(recalcContext, businessDate));
        // 次日转今日保持预计算原因；只有真实配置变化才允许重建并重新投影人工槽。
        if (input.getRecalcContext().getReason() == HrAttRecalcReasonEnum.PRECALCULATE && !sameBasis(context, existing)) {
            input.setRecalcContext(HrAttRecalcContext.of(HrAttRecalcReasonEnum.CONFIG_CHANGE, businessDate));
        }
        if (!input.getRecalcContext().getReason().rebuildsPlan() && existing.getGroupVersionId() != null) {
            requireCurrentPlan(context, existing, input.getExistingNodes().stream()
                    .filter(HrAttDayNodeComposer::isValid).toList());
        }
        HrAttDayCalcOutput output = HrAttDayCalculator.calculate(input, new Date());
        if (!restPlanRefresh && !input.getRecalcContext().getReason().rebuildsPlan() && existing.getGroupVersionId() != null
                && topologyChanged(input, output)) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONTEXT_CHANGED);
        }
        hrAttDayNodeSyncService.persist(output.getNodeDiff());
        persistDayResult(output, existing, input);
        refreshFollowingDayAfterCommit(input, output, existing);
        evictAfterCommit(user.getTenantId(), user.getOrgId(), List.of(user.getUserId()), businessDate);
        return output.getNodes();
    }

    /**
     * 免打卡人员日不保留考勤数据：已有原生节点失效留存、原生日结果删除；
     * 配置变化使人员成为免打卡时，同时取消本人审批中的外勤。
     *
     * @param user          目标员工
     * @param businessDate  业务日期零点
     * @param existing      已有日结果，可为空
     * @param recalcContext 本次重算来源
     * @return 空节点
     */
    private List<HrAttDayNode> removeNoAttendanceDay(SimpleUserInfo user, Date businessDate,
                                                     HrAttDayResult existing, HrAttRecalcContext recalcContext) {
        Long orgId = user.getOrgId();
        Long userId = user.getUserId();
        hrAttDayNodeSyncService.persist(HrAttDayNodeSyncService.diff(
                hrAttDayNodeSyncService.listExistingNativeNodes(orgId, userId, businessDate), List.of()));
        if (existing != null && HrAttSourceEnum.NATIVE.getCode().equals(existing.getSource())) {
            hrAttDayResultMapper.delete(new LambdaQueryWrapper<HrAttDayResult>()
                    .eq(HrAttDayResult::getId, existing.getId())
                    .eq(HrAttDayResult::getOrgId, orgId)
                    .eq(HrAttDayResult::getUserId, userId)
                    .eq(HrAttDayResult::getAttendanceDate, HrAttBusinessDate.of(businessDate))
                    .eq(HrAttDayResult::getSource, HrAttSourceEnum.NATIVE.getCode()));
        }
        if (recalcContext != null && recalcContext.getReason() == HrAttRecalcReasonEnum.CONFIG_CHANGE) {
            SpringUtil.getBean(HrAttFieldApprovalService.class).cancelPendingApprovals(user);
        }
        log.info("免打卡人员日不生成考勤数据，orgId={}, userId={}, day={}", orgId, userId, businessDate);
        evictAfterCommit(user.getTenantId(), orgId, List.of(userId), businessDate);
        return List.of();
    }

    /**
     * 为固定槽人工调整装配被调整员工的班次、申请及节点，只读、不重算节点。
     *
     * @param operator 当前操作人
     * @param existing 已经权限校验的人员日结果
     * @return 日汇总计算输入
     */
    public HrAttDayCalcInput loadResultInput(SimpleUserInfo operator, HrAttDayResult existing) {
        if (!Objects.equals(operator.getOrgId(), existing.getOrgId())) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_NOT_FOUND);
        }
        SimpleUserInfo user = buildUser(operator.getTenantId(), operator.getOrgId(), existing.getUserId());
        HrAttPunchDayContext context = hrAttDayConfigService.load(user.getOrgId(), user.getUserId(),
                existing.getAttendanceDate(), true);
        requireCurrentPlan(context, existing, listNodes(user.getOrgId(), user.getUserId(), existing.getAttendanceDate()));
        HrAttDayCalcInput input = loadInput(user, context, existing);
        input.setRecalcContext(HrAttRecalcContext.of(HrAttRecalcReasonEnum.MANUAL_ADJUST, existing.getAttendanceDate()));
        return input;
    }

    /**
     * 只读模拟取消前后的节点计划，找出会失效的原有必打节点。
     *
     * @param apply 待取消的申请
     * @param day 受影响的业务日
     * @return 取消后无法继续使用的节点 ID
     */
    public Set<Long> nodesRemovedByCancellation(HrAttApply apply, Date day) {
        SimpleUserInfo user = buildUser(apply.getTenantId(), apply.getOrgId(), apply.getUserId());
        HrAttDayResult result = findResult(apply.getOrgId(), apply.getUserId(), day);
        if (result == null || !HrAttSourceEnum.NATIVE.getCode().equals(result.getSource())) {
            return Set.of();
        }
        HrAttPunchDayContext context = hrAttDayConfigService.load(apply.getOrgId(), apply.getUserId(), day, false);
        Set<Long> removed = nodesRemovedByCancellation(loadInput(user, context, result, List.of(apply)), apply);
        log.debug("核对取消影响节点，applyId={}，day={}，removed={}", apply.getId(), day, removed.size());
        return removed;
    }

    /**
     * 复用同一业务日的计算输入，检查目标是否依赖正在取消的申请。
     *
     * @param user 补卡申请人
     * @param context 目标业务日
     * @param cancellations 与班次时间范围相交的取消申请
     * @param nodeId 补卡目标节点 ID
     * @return 首个冲突申请，无冲突时为空
     */
    HrAttApply firstCancellationAffectingNode(SimpleUserInfo user, HrAttPunchDayContext context,
                                              List<HrAttApply> cancellations, Long nodeId) {
        HrAttDayResult result = context.getDayResult();
        if (cancellations.isEmpty() || result == null || !HrAttSourceEnum.NATIVE.getCode().equals(result.getSource())) {
            return null;
        }
        HrAttDayCalcInput input = loadInput(user, context, result, cancellations);
        return cancellations.stream().filter(apply ->
                nodesRemovedByCancellation(BeanUtil.copyProperties(input, HrAttDayCalcInput.class), apply).contains(nodeId))
                .findFirst().orElse(null);
    }

    private Set<Long> nodesRemovedByCancellation(HrAttDayCalcInput input, HrAttApply apply) {
        Date day = input.getContext().getBusinessDate();
        if (input.getApplies().stream().noneMatch(item -> Objects.equals(item.getId(), apply.getId()))) {
            // 取消已通过但重算尚未处理时，还原该单参与节点生成的状态。
            List<HrAttApply> applies = new ArrayList<>(input.getApplies());
            applies.add(apply);
            applies.sort(Comparator.comparing(HrAttApply::getStartTime).thenComparing(HrAttApply::getId));
            input.setApplies(applies);
        }
        Date now = new Date();
        input.setRecalcContext(HrAttRecalcContext.of(HrAttRecalcReasonEnum.APPLY_EFFECT, day));
        Set<Long> before = validNodeIds(HrAttDayCalculator.calculate(input, now));
        input.setRecalcContext(HrAttRecalcContext.of(HrAttRecalcReasonEnum.APPLY_CANCEL, day, apply.getId(), null));
        Set<Long> after = validNodeIds(HrAttDayCalculator.calculate(input, now));
        return before.stream().filter(id -> !after.contains(id)).collect(Collectors.toSet());
    }

    private Set<Long> validNodeIds(HrAttDayCalcOutput output) {
        return output.getNodes().stream().filter(HrAttPunchFactMatcher::requiresPunch)
                .map(HrAttDayNode::getId).filter(Objects::nonNull).collect(Collectors.toSet());
    }

    /**
     * 只读核对现行申请与配置下的补卡节点，覆盖已审批但尚未完成节点重算的间隔。
     *
     * @param user 申请人
     * @param context 当前业务日配置
     * @param target 已找到的原目标节点
     * @return 原节点仍可用于补卡
     */
    boolean isPatchTargetEffective(SimpleUserInfo user, HrAttPunchDayContext context, HrAttDayNode target) {
        HrAttDayResult result = context.getDayResult();
        if (result == null || !HrAttSourceEnum.NATIVE.getCode().equals(result.getSource())) {
            return false;
        }
        HrAttDayCalcInput input = loadInput(user, context, result);
        return HrAttDayCalculator.calculate(input, new Date()).getNodes().stream()
                .filter(HrAttPunchFactMatcher::requiresPunch)
                .anyMatch(node -> Objects.equals(target.getId(), node.getId())
                        && Objects.equals(target.getNodeDirection(), node.getNodeDirection()));
    }

    private HrAttDayCalcInput loadInput(SimpleUserInfo user, HrAttPunchDayContext context, HrAttDayResult existing) {
        return loadInput(user, context, existing, List.of());
    }

    private HrAttDayCalcInput loadInput(SimpleUserInfo user, HrAttPunchDayContext context, HrAttDayResult existing,
                                       List<HrAttApply> cancellationCandidates) {
        if (!context.isPersonnelDatesLoaded()
                && !HrAttBusinessDate.of(context.getBusinessDate()).isBefore(HrAttBusinessDate.of(new Date()))) {
            preloadPersonnelDates(user.getTenantId(), user.getOrgId(), context.getBusinessDate(), List.of(context));
        }
        HrAttDayCalcInput input = new HrAttDayCalcInput();
        input.setContext(context);
        input.setUser(user);
        input.setExistingResult(existing);
        loadLateArrivalAllowance(user, context);
        input.setRecalcContext(HrAttRecalcContext.of(HrAttRecalcReasonEnum.STRUCTURE_FALLBACK, context.getBusinessDate()));
        Long orgId = user.getOrgId();
        Date day = context.getBusinessDate();
        HrAttShift shift = context.getDayRule() == null ? null : context.getDayRule().getShift();
        HrAttShiftRuleSnapshot shiftSnapshot = context.getShiftSnapshot();
        if (shiftSnapshot != null) {
            // 快照路径：时段与休息时段都已冻结在版本内，不再查最新班次表
            input.setSegments(shiftSnapshot.getSegments());
            input.setRests(shiftSnapshot.getRests());
        } else if (shift != null) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONTEXT_CHANGED);
        }
        input.setApplies(hrAttApplyMapper.selectApprovedByUsersInRange(orgId, List.of(user.getUserId()),
                day, applyRangeEnd(day, input.getSegments()), List.of(1, 2, 3, 4),
                HrAttBusinessStatusEnum.APPROVED.getCode()));
        List<Long> travelIds = Stream.concat(input.getApplies().stream(), cancellationCandidates.stream())
                .filter(apply -> HrAttApplyTypeEnum.TRAVEL.getCode().equals(apply.getApplyType()))
                .map(HrAttApply::getId).distinct().toList();
        if (!travelIds.isEmpty()) {
            input.setTravelSegmentsByApplyId(hrAttTravelSegmentMapper.selectList(new LambdaQueryWrapper<HrAttTravelSegment>()
                            .eq(HrAttTravelSegment::getOrgId, orgId).in(HrAttTravelSegment::getApplyId, travelIds))
                    .stream().collect(Collectors.groupingBy(HrAttTravelSegment::getApplyId)));
        }
        List<Long> applyIds = input.getApplies().stream().map(HrAttApply::getId).toList();
        if (!applyIds.isEmpty()) {
            input.setLeaveCovers(hrAttLeaveCoverMapper.selectList(new LambdaQueryWrapper<HrAttLeaveCover>()
                    .eq(HrAttLeaveCover::getOrgId, orgId).in(HrAttLeaveCover::getApplyId, applyIds)));
            // 加班申请采用提交时固化的规则。
            input.setOvertimes(hrAttOvertimeMapper.selectList(new LambdaQueryWrapper<HrAttOvertime>()
                    .eq(HrAttOvertime::getOrgId, orgId).in(HrAttOvertime::getApplyId, applyIds)));
        }
        input.setFacts(listValidFacts(orgId, user.getUserId(), day));
        input.setExistingNodes(hrAttDayNodeSyncService.listExistingNativeNodes(orgId, user.getUserId(), day));
        return input;
    }

    /**
     * 申请查询结束边界包含跨日班次的次日工作时段。
     *
     * @param day      业务日零点
     * @param segments 班次段
     * @return 查询结束时间
     */
    public static Date applyRangeEnd(Date day, List<HrAttShiftSegment> segments) {
        Date end = HrAttBusinessDate.startOfNextDay(HrAttBusinessDate.of(day));
        for (HrAttShiftSegment segment : segments) {
            if (segment.getOffTime() != null) {
                Date off = HrAttDayTimeRanges.at(day, segment.getOffTime(),
                        Integer.valueOf(1).equals(segment.getOffNextDayFlag()));
                if (off.after(end)) {
                    end = off;
                }
            }
        }
        return end;
    }

    /** 自动加班打卡沿用申请起止触发，手动打卡仍使用节点的整天窗口。 */
    Date overtimeAutoTriggerTime(HrAttPunchDayContext context, HrAttDayNode node, Long orgId) {
        Date day = context.getBusinessDate();
        Date end = HrAttBusinessDate.startOfNextDay(HrAttBusinessDate.of(day));
        HrAttDayCalcInput input = new HrAttDayCalcInput();
        input.setContext(context);
        input.setApplies(hrAttApplyMapper.selectApprovedByUsersInRange(orgId, List.of(node.getUserId()),
                day, end, List.of(HrAttApplyTypeEnum.OVERTIME.getCode()), HrAttBusinessStatusEnum.APPROVED.getCode()));
        HrAttApply apply = HrAttDayNodeCoverComposer.overtimeApply(input);
        if (apply == null) {
            return null;
        }
        Date[] range = HrAttDayNodeCoverComposer.overtimeRange(input, apply);
        if (Integer.valueOf(1).equals(node.getNodeDirection())) {
            return range[0];
        }
        return range[1].before(node.getWindowEnd()) ? range[1] : node.getWindowEnd();
    }

    /**
     * 打卡事务内只校验计划适配，缺失或规则变化时拒绝提交并提示刷新。
     *
     * @param user 当前用户
     * @param day  业务日期
     */
    public void refreshNodeStructure(SimpleUserInfo user, Date day) {
        HrAttPunchDayContext context = hrAttDayConfigService.load(user.getOrgId(), user.getUserId(), day, true);
        refreshNodeStructure(user, day, context);
    }

    /**
     * 打卡事务复用已经持行锁的配置，仅校验节点结构，不重复装载配置。
     *
     * @param user    当前用户
     * @param day     业务日期
     * @param context 该事务中load(..., true)取得的上下文
     */
    public void refreshNodeStructure(SimpleUserInfo user, Date day, HrAttPunchDayContext context) {
        requireCurrentPlan(context, contextResult(user, day, context), listNodes(user.getOrgId(), user.getUserId(), day));
    }

    /**
     * 在预判与提交校验窗口前，读取目标节点及其最新可晚到额度。
     *
     * @param user 打卡人
     * @param context 本事务锁内加载的人员日
     * @param selected 已核对归属的节点
     * @return 本次用于打卡校验的节点
     */
    HrAttDayNode currentPunchNode(SimpleUserInfo user, HrAttPunchDayContext context, HrAttDayNode selected) {
        Date day = selected.getAttendanceDate();
        List<HrAttDayNode> nodes = listNodes(user.getOrgId(), user.getUserId(), day);
        requireCurrentPlan(context, contextResult(user, day, context), nodes);
        List<HrAttDayNode> current = currentWindowNodes(user, context, nodes);
        HrAttDayNode node = current.stream()
                .filter(item -> Objects.equals(selected.getId(), item.getId())).findFirst()
                .orElseThrow(() -> new ServiceException(HrErrorCode.HR_ATT_PUNCH_NOT_REQUIRED));
        node.setWindowStart(HrAttDayNodeComposer.effectiveWindowStart(node, current));
        return node;
    }

    private HrAttDayResult contextResult(SimpleUserInfo user, Date day, HrAttPunchDayContext context) {
        HrAttDayResult row = context.getDayResult();
        if (row == null || !Objects.equals(row.getTenantId(), user.getTenantId())
                || !Objects.equals(row.getOrgId(), user.getOrgId()) || !Objects.equals(row.getUserId(), user.getUserId())
                || !Objects.equals(HrAttBusinessDate.of(row.getAttendanceDate()), HrAttBusinessDate.of(day))
                || !Objects.equals(HrAttBusinessDate.of(context.getBusinessDate()), HrAttBusinessDate.of(day))
                || !Objects.equals(row.getTargetGroupVersionId(), context.getGroupVersionId())) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONTEXT_CHANGED);
        }
        return row;
    }

    /**
     * 检查返回节点是否适配权威配置，空列表不能代替生成号。
     *
     * @param context 权威配置
     * @param result  日记录
     * @param nodes   当前有效节点
     */
    public void requireCurrentPlan(HrAttPunchDayContext context, HrAttDayResult result, List<HrAttDayNode> nodes) {
        if (result == null || !sameBasis(context, result)) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONTEXT_CHANGED);
        }
        if (nodes.stream().anyMatch(node -> context.getGroup() == null
                || !Objects.equals(node.getGroupVersionId(), context.getGroupVersionId()))) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONTEXT_CHANGED);
        }
        boolean baseRequired = context.getGroup() != null && Boolean.TRUE.equals(context.getOwner().getNeedPunch())
                && context.getShiftSnapshot() != null && context.getShiftSnapshot().getSegments().stream()
                .anyMatch(segment -> Integer.valueOf(1).equals(segment.getOnPunchFlag())
                        || Integer.valueOf(1).equals(segment.getOffPunchFlag()));
        if (nodes.isEmpty() && baseRequired) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONTEXT_CHANGED);
        }
    }


    private boolean sameBasis(HrAttPunchDayContext context, HrAttDayResult result) {
        Long shiftVersionId = context.getDayRule() == null || context.getDayRule().getShift() == null
                ? null : context.getDayRule().getShift().getShiftVersionId();
        Integer dateType = context.getDayRule() == null ? null : context.getDayRule().getDateType();
        return Objects.equals(result.getGroupVersionId(), context.getGroupVersionId())
                && Objects.equals(result.getShiftVersionId(), shiftVersionId)
                && Objects.equals(result.getDateType(), dateType)
                && Objects.equals(result.getCalendarDateKind(), context.getCalendarDateKind())
                && Objects.equals(result.getCalendarHolidayName(), context.getCalendarHolidayName());
    }

    private boolean topologyChanged(HrAttDayCalcInput input, HrAttDayCalcOutput output) {
        if (output.getNodeDiff().isRebuild() || !output.getNodeDiff().getInserts().isEmpty()) {
            return true;
        }
        Map<Long, HrAttDayNode> old = input.getExistingNodes().stream().filter(node -> node.getId() != null)
                .collect(Collectors.toMap(HrAttDayNode::getId, value -> value));
        return output.getNodeDiff().getUpdates().stream().anyMatch(node -> old.containsKey(node.getId())
                && (!Objects.equals(old.get(node.getId()).getValidFlag(), node.getValidFlag())
                || !Objects.equals(old.get(node.getId()).getNodeSource(), node.getNodeSource())
                || !Objects.equals(old.get(node.getId()).getShiftScheduledTime(), node.getShiftScheduledTime())));
    }

    /**
     * 员工两锁外层包裹独立事务，单人失败不回滚其他已提交员工。
     *
     * @param user    目标员工
     * @param message 配置消息
     */
    public void recalculateConfig(SimpleUserInfo user, HrAttConfigRecalcMessage message) {
        Date day = HrAttBusinessDate.startOfDay(HrAttBusinessDate.parse(message.getBusinessDate()));
        List<String> locks = HrAttDayChangeLocks.acquire(user.getTenantId(), user.getOrgId(), user.getUserId(), day);
        try {
            SpringUtil.getBean(HrAttDayCalcService.class).recalculateConfigInTx(user, message);
        } finally {
            HrAttDayChangeLocks.release(locks);
        }
    }

    /**
     * 校验员工目标与组快照修订，过期消息成功跳过。
     *
     * @param user    目标员工
     * @param message 配置消息
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void recalculateConfigInTx(SimpleUserInfo user, HrAttConfigRecalcMessage message) {
        Date day = HrAttBusinessDate.startOfDay(HrAttBusinessDate.parse(message.getBusinessDate()));
        HrAttDayResult result = findResult(user.getOrgId(), user.getUserId(), day);
        if (result == null) {
            // 免打卡人员不保留人员日；日结果清理后重投的配置消息直接结束。
            if (HrAttPunchNeedResolver.isNoAttendance(dayConfigPreviewService.resolve(user.getOrgId(),
                    List.of(user.getUserId()), HrAttBusinessDate.of(day)).get(user.getUserId()))) {
                log.info("跳过免打卡员工配置任务，userId={}, day={}", user.getUserId(), message.getBusinessDate());
                return;
            }
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONTEXT_CHANGED);
        }
        if (!Objects.equals(result.getTargetGroupVersionId(), message.getGroupVersionId())
                || !Integer.valueOf(1).equals(result.getSource())) {
            log.info("跳过员工旧配置任务，userId={}, day={}", user.getUserId(), message.getBusinessDate());
            return;
        }
        if (message.getGroupVersionId() != null) {
            HrAttGroupVersion identity = hrAttGroupVersionMapper.selectApplicableIdentity(
                    user.getOrgId(), message.getGroupVersionId(), HrAttBusinessDate.of(day));
            if (identity == null || !Objects.equals(identity.getGroupId(), message.getGroupId())
                    || !Objects.equals(identity.getGroupVersionNo(), message.getGroupVersionNo())) {
                return;
            }
        }
        HrAttPunchDayContext context = hrAttDayConfigService.loadApplicable(user.getOrgId(), user.getUserId(), day);
        Long contextGroupId = context.getOwner() == null ? null : context.getOwner().getGroupId();
        if (!Objects.equals(context.getGroupVersionId(), message.getGroupVersionId())
                || !Objects.equals(context.getGroupVersionNo(), message.getGroupVersionNo())
                || !Objects.equals(contextGroupId, message.getGroupId())) {
            return;
        }
        List<HrAttDayNode> nodes = listNodes(user.getOrgId(), user.getUserId(), day);
        if (message.getOwners() != null && message.getOwners().get(user.getUserId()) != null) {
            context.setOwner(message.getOwners().get(user.getUserId()));
        }
        HrEmployeeJobHistory registeredDates = message.getPersonnelDates() == null ? null
                : message.getPersonnelDates().get(user.getUserId());
        if (registeredDates != null) {
            context.setPersonnelEntryDate(registeredDates.getEntryDate());
            context.setPersonnelLeaveDate(registeredDates.getLeaveDate());
            context.setPersonnelDatesLoaded(true);
        }
        if (message.getPersonnelEligibility() != null) {
            context.setPersonnelEligible(message.getPersonnelEligibility().get(user.getUserId()));
        }
        HrAttScopeOwnerVo owner = context.getOwner();
        if (sameBasis(context, result)
                && !Boolean.FALSE.equals(context.getPersonnelEligible())
                && Objects.equals(result.getEmployeeId(), owner == null ? null : owner.getEmployeeId())
                && Objects.equals(result.getDeptId(), owner == null ? null : owner.getDeptId())
                && nodes.stream().allMatch(node -> Objects.equals(node.getGroupVersionId(), context.getGroupVersionId()))) {
            return;
        }
        doRecalculateInTx(user, day, context, result,
                HrAttRecalcContext.of(HrAttRecalcReasonEnum.CONFIG_CHANGE, day, message.getChangeId(), message.getEventKey()));
    }


    private void persistDayResult(HrAttDayCalcOutput output, HrAttDayResult existing, HrAttDayCalcInput input) {
        HrAttDayResult result = output.getDayResult();
        if (result == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONTEXT_CHANGED);
        }
        HrAttRecalcContext context = input.getRecalcContext();
        applyOvertimeService.settlePunchOvertime(input, result, output.getNodes());
        if (existing == null) {
            List<String> importDates = HrAttImportDateGuard.acquire(result.getTenantId(), result.getOrgId(),
                    HrAttBusinessDate.of(result.getAttendanceDate()), HrAttBusinessDate.of(result.getAttendanceDate()));
            HrAttDayChangeLocks.release(importDates);
            if (context == null || (context.getReason() != HrAttRecalcReasonEnum.APPLY_EFFECT
                    && context.getReason() != HrAttRecalcReasonEnum.APPLY_CANCEL)
                    || hrAttDayResultMapper.insert(result) != 1) {
                throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONTEXT_CHANGED);
            }
            // 申请事件只为缺失的历史业务日补首条结果；重试时读取已插入行后转为普通更新。
            hrAttConfirmChangeService.recordForRecalculation(result.getOrgId(), result.getUserId(),
                    result.getAttendanceDate(), context);
            return;
        }
        result.setId(existing.getId());
        result.setVersion(existing.getVersion());
        if (hrAttDayResultMapper.updateById(result) != 1) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_VERSION_CONFLICT);
        }
        recordOverriddenAdjustment(existing, result, context);
        // 正式落账与撤回事件同事务，员工不能在变更提交后确认旧数据。
        hrAttConfirmChangeService.recordForRecalculation(result.getOrgId(), result.getUserId(), result.getAttendanceDate(), context);
    }

    /** 仅记录计划重建真正覆盖人工槽的提交；与日结果同事务，重试不重复登记。 */
    private void recordOverriddenAdjustment(HrAttDayResult before, HrAttDayResult after, HrAttRecalcContext context) {
        if (context == null || !context.getReason().rebuildsPlan()) {
            return;
        }
        JSONObject previous = (JSONObject) JSON.toJSON(before);
        JSONObject current = (JSONObject) JSON.toJSON(after);
        boolean overridden = HrAttDaySlotProjector.SLOT_PREFIXES.stream().anyMatch(prefix ->
                Integer.valueOf(1).equals(previous.getInteger(prefix + "AdminAdjusted"))
                        && (!Objects.equals(previous.getInteger(prefix + "AdminAdjusted"), current.getInteger(prefix + "AdminAdjusted"))
                        || !Objects.equals(previous.getInteger(prefix + "Result"), current.getInteger(prefix + "Result"))));
        if (!overridden) {
            return;
        }
        HrAttAdjustRecord record = new HrAttAdjustRecord();
        record.setId(IdWorker.getId());
        // 审计行自身主键作为追踪号，不另造业务单据或修改原人工记录。
        record.setAdjustCode(record.getId().toString());
        record.setEmployeeId(before.getEmployeeId());
        record.setEmployeeNo(before.getEmployeeNo());
        record.setEmployeeName(before.getEmployeeName());
        record.setDeptId(before.getDeptId());
        record.setDeptName(before.getDeptName());
        record.setAttendanceDate(before.getAttendanceDate());
        record.setTargetType(HrAttAdjustTargetTypeEnum.DAY_RESULT.getCode());
        record.setTargetId(before.getId());
        record.setAdjustType(HrAttAdjustTypeEnum.UPDATE.getCode());
        record.setBeforeJson(JSON.toJSONString(before));
        current.put("_recalcContext", JSON.toJSON(context));
        record.setAfterJson(current.toJSONString());
        record.setReason(messageSource.getMessage("hr.att.record.recalc.override." + context.getReason().name(),
                new Object[]{Objects.toString(context.getChangeId(), "--"), Objects.toString(context.getEventKey(), "--")},
                LocaleContextHolder.getLocale()));
        record.setOperatorId(CommonConstants.SYSTEM_BY);
        record.setOperatorName(messageSource.getMessage(CommonConstants.SYSTEM_CREATE_NAME, null, LocaleContextHolder.getLocale()));
        record.setOrgId(before.getOrgId());
        record.setTenantId(before.getTenantId());
        if (hrAttAdjustRecordMapper.insert(record) != 1) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_VERSION_CONFLICT);
        }
    }

    /**
     * 打卡成功后定点更新当日节点，不重建节点、不写日结果。
     *
     * <p>打卡只新增一条打卡事实，班次时段与规则并未变化，因此无需重建全部节点。
     * 匹配口径与重算路径共用 {@link HrAttPunchFactMatcher#matchAll}：先按方向与窗口
     * 把有效事实匹配到节点，再逐节点计算结果；上班节点会连带影响下班节点窗口
     * （updateOffWindowStart），弹性班首段上班节点还会连带调整末段下班节点的
     * 计划时间与窗口结束（adjustOffTime）。</p>
     *
     * <p>节点缺失或结构变化时由打卡前置结构校验执行差量重算；旧 nodeId 已失效时，
     * 提交接口提示刷新，事实写入后只更新受影响的当前节点。</p>
     *
     * @param user           当前用户（租户/组织/用户三要素）
     * @param attendanceDate 业务日期
     * @param punchedEvent   本次成功落库的打卡事实
     * @return 承载最新事实的节点，可为空
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public HrAttDayNode updateAfterPunch(SimpleUserInfo user, Date attendanceDate, HrAttPunchEvent punchedEvent) {
        return updateAfterPunch(user, attendanceDate, punchedEvent,
                HrAttRecalcContext.of(HrAttRecalcReasonEnum.PUNCH_CHANGE, attendanceDate, punchedEvent.getId(), null));
    }

    /**
     * 按明确事实来源更新节点，外勤审批与普通打卡共用匹配但不混用触发原因。
     *
     * @param user           目标员工信息
     * @param attendanceDate 业务日期
     * @param punchedEvent   变化的打卡事实
     * @param recalcContext  本次服务端来源
     * @return 承载该事实的节点，可为空
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public HrAttDayNode updateAfterPunch(SimpleUserInfo user, Date attendanceDate, HrAttPunchEvent punchedEvent,
                                         HrAttRecalcContext recalcContext) {
        List<String> locks = HrAttDayChangeLocks.acquire(user.getTenantId(), user.getOrgId(), user.getUserId(), attendanceDate);
        try {
            HrAttPunchDayContext current = hrAttDayConfigService.load(user.getOrgId(), user.getUserId(), attendanceDate, true);
            return updatePunchNodes(user, attendanceDate, current, punchedEvent, recalcContext);
        } finally {
            HrAttDayChangeLocks.release(locks);
        }
    }

    /**
     * 仅供本次打卡事务复用锁内权威配置，事实与节点仍在写入事实之后重新读取。
     *
     * <p>调用方必须已持有员工日两锁，且通过load(..., true)持有快照及人员日行锁至提交。
     * 外勤异步审批等其他入口继续使用updateAfterPunch重新核对配置。</p>
     *
     * @param user    当前打卡人
     * @param context 同一事务锁内取得的配置，不接受页面或跨事务模板
     * @param event   本事务已经落库的打卡事实
     * @return 本次事实承载的节点
     */
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public HrAttDayNode updateAfterPunchInTx(SimpleUserInfo user, HrAttPunchDayContext context, HrAttPunchEvent event) {
        if (!Objects.equals(event.getUserId(), user.getUserId()) || !Objects.equals(event.getOrgId(), user.getOrgId())
                || !Objects.equals(event.getTenantId(), user.getTenantId())) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_PARAM_INVALID);
        }
        contextResult(user, event.getAttendanceDate(), context);
        return updatePunchNodes(user, event.getAttendanceDate(), context, event,
                HrAttRecalcContext.of(HrAttRecalcReasonEnum.PUNCH_CHANGE, event.getAttendanceDate(), event.getId(), null));
    }

    private HrAttDayNode updatePunchNodes(SimpleUserInfo user, Date attendanceDate,
                                          HrAttPunchDayContext context, HrAttPunchEvent punchedEvent,
                                          HrAttRecalcContext recalcContext) {
        HrAttDayResult existing = findResult(user.getOrgId(), user.getUserId(), attendanceDate);
        HrAttDayCalcInput input = loadInput(user, context, existing);
        requireCurrentPlan(context, existing, input.getExistingNodes().stream()
                .filter(HrAttDayNodeComposer::isValid).toList());
        input.setRecalcContext(HrAttRecalcContext.resolve(recalcContext, attendanceDate));
        HrAttDayCalcOutput output = HrAttDayCalculator.calculate(input, new Date());
        if (topologyChanged(input, output)) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONTEXT_CHANGED);
        }
        // 本次事实未影响的节点不提前结算，避免一次中途卡顺带改动其他固定槽。
        Map<Long, HrAttDayNode> old = input.getExistingNodes().stream().filter(node -> node.getId() != null)
                .collect(Collectors.toMap(HrAttDayNode::getId, value -> value));
        for (HrAttDayNode node : output.getNodes()) {
            HrAttDayNode before = old.get(node.getId());
            if (HrAttPunchFactMatcher.requiresPunch(node)
                    && before != null && before.getActualTime() == null && node.getActualTime() == null
                    && Objects.equals(before.getScheduledTime(), node.getScheduledTime())
                    && Objects.equals(before.getWindowStart(), node.getWindowStart())
                    && Objects.equals(before.getWindowEnd(), node.getWindowEnd())) {
                node.setNodeResult(HrAttNodeResultEnum.normalize(before.getNodeResult()));
            }
        }
        HrAttDayResult projected = HrAttDayCalculator.buildDayResult(input, output.getNodes(),
                HrAttPunchNeedResolver.resolve(context), output.getComposeResult());
        boolean overtimeDay = HrAttDayNodeCoverComposer.requiresOvertimeNodes(context);
        // 直接命中与弹性等联动变化的槽都必须接受新投影，未受影响槽继续保留旧值避免提前结算
        Set<String> affectedSlots = new HashSet<>();
        for (HrAttDayNode node : output.getNodes()) {
            if (node.getShiftScheduledTime() == null || node.getSegmentNo() == null
                    || node.getSegmentNo() < 1 || node.getSegmentNo() > 3) {
                continue;
            }
            String slot = (Integer.valueOf(1).equals(node.getNodeDirection()) ? "on" : "off") + node.getSegmentNo();
            HrAttDayNode before = old.get(node.getId());
            if (Objects.equals(node.getEvidenceId(), punchedEvent.getId())
                    || before == null || punchSlotChanged(before, node)) {
                affectedSlots.add(slot);
            }
        }
        for (String prefix : HrAttDaySlotProjector.SLOT_PREFIXES) {
            // 非工作日的实际时间直接采用有效节点投影，不能用旧固定槽覆盖或恢复过期字段。
            if (!overtimeDay && !affectedSlots.contains(prefix)) {
                for (String suffix : List.of("ActualTime", "Result", "AdminAdjusted")) {
                    BeanUtil.setProperty(projected, prefix + suffix, BeanUtil.getProperty(existing, prefix + suffix));
                }
            }
        }
        HrAttDaySlotProjector.summarize(projected, input, output.getNodes());
        output.setDayResult(projected);
        output.setNodeDiff(HrAttDayNodeSyncService.diff(input.getExistingNodes(), output.getNodes()));
        hrAttDayNodeSyncService.persist(output.getNodeDiff());
        persistDayResult(output, existing, input);
        refreshFollowingDayAfterCommit(input, output, existing);
        evictAfterCommit(user.getTenantId(), user.getOrgId(), List.of(user.getUserId()), attendanceDate);
        return output.getNodes().stream().filter(node -> Objects.equals(node.getEvidenceId(), punchedEvent.getId()))
                .findFirst().orElse(null);
    }

    /**
     * 判断本次定点计算是否改变固定槽投影；弹性平移和结果联动均视为受影响槽。
     *
     * @param before 计算前节点
     * @param after  计算后节点
     * @return 投影驱动字段是否发生变化
     */
    private boolean punchSlotChanged(HrAttDayNode before, HrAttDayNode after) {
        return !Objects.equals(before.getShiftScheduledTime(), after.getShiftScheduledTime())
                || !Objects.equals(before.getScheduledTime(), after.getScheduledTime())
                || !Objects.equals(before.getActualTime(), after.getActualTime())
                || !Objects.equals(HrAttNodeResultEnum.normalize(before.getNodeResult()),
                        HrAttNodeResultEnum.normalize(after.getNodeResult()))
                || !Objects.equals(before.getExemptFlag(), after.getExemptFlag())
                || !Objects.equals(before.getExemptType(), after.getExemptType())
                || !Objects.equals(before.getValidFlag(), after.getValidFlag())
                || !Objects.equals(before.getEvidenceId(), after.getEvidenceId());
    }

    /**
     * 前日有效下班依据发生变化时，事务提交后刷新次日已生成的节点。
     */
    private void refreshFollowingDayAfterCommit(HrAttDayCalcInput input, HrAttDayCalcOutput output, HrAttDayResult existing) {
        HrAttShiftRuleSnapshot snapshot = input.getContext().getShiftSnapshot();
        HrAttDayResult result = output.getDayResult();
        boolean shiftChanged = existing != null && !Objects.equals(existing.getShiftVersionId(), result.getShiftVersionId());
        if (!shiftChanged && (snapshot == null || !Integer.valueOf(1).equals(snapshot.getShift().getLateStayFlag()))) {
            return;
        }
        HrAttDayNode before = lastShiftOff(input.getExistingNodes());
        HrAttDayNode after = lastShiftOff(output.getNodes());
        if ((before == null || before.getActualTime() == null) && (after == null || after.getActualTime() == null)) {
            return;
        }
        if (!shiftChanged && before != null && after != null
                && Objects.equals(before.getActualTime(), after.getActualTime())
                && Objects.equals(before.getScheduledTime(), after.getScheduledTime())
                && Objects.equals(before.getEvidenceId(), after.getEvidenceId())
                && Objects.equals(before.getExemptFlag(), after.getExemptFlag())
                && Objects.equals(before.getNodeResult(), after.getNodeResult())
                && existing != null && zero(existing.getMissingCount()) == zero(result.getMissingCount())) {
            return;
        }
        SimpleUserInfo user = input.getUser();
        Date nextDay = HrAttBusinessDate.offsetDays(result.getAttendanceDate(), 1);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                try {
                    SpringUtil.getBean(HrAttDayCalcService.class).refreshFollowingDay(user, nextDay);
                } catch (RuntimeException exception) {
                    log.warn("刷新晚走次日考勤失败，orgId={}, userId={}, day={}",
                            user.getOrgId(), user.getUserId(), nextDay, exception);
                }
            }
        });
    }

    private HrAttDayNode lastShiftOff(List<HrAttDayNode> nodes) {
        return nodes.stream().filter(HrAttDayNodeComposer::isValid)
                .filter(node -> Integer.valueOf(1).equals(node.getNodeScene()) && Integer.valueOf(2).equals(node.getNodeDirection()))
                .filter(node -> node.getShiftScheduledTime() != null && node.getScheduledTime() != null)
                .max(Comparator.comparing(HrAttDayNode::getShiftScheduledTime).thenComparing(HrAttDayNode::getScheduledTime)
                        .thenComparing(HrAttDayNode::getActualTime, Comparator.nullsFirst(Comparator.naturalOrder()))
                        .thenComparing(HrAttDayNode::getId, Comparator.nullsFirst(Comparator.naturalOrder())))
                .orElse(null);
    }

    /**
     * 已有人员日才刷新，保留导入结果及管理员固定槽调整。
     *
     * @param user 目标人员
     * @param day 次一业务日
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void refreshFollowingDay(SimpleUserInfo user, Date day) {
        log.debug("检查晚走次日窗口，orgId={}, userId={}, day={}", user.getOrgId(), user.getUserId(), day);
        List<String> locks = HrAttDayChangeLocks.acquire(user.getTenantId(), user.getOrgId(), user.getUserId(), day);
        try {
            HrAttDayResult existing = findResult(user.getOrgId(), user.getUserId(), day);
            if (existing == null || !HrAttSourceEnum.NATIVE.getCode().equals(existing.getSource())) {
                return;
            }
            HrAttPunchDayContext context = hrAttDayConfigService.load(user.getOrgId(), user.getUserId(), day, true);
            if (sameBasis(context, existing) && windowChanged(user, context, listNodes(user.getOrgId(), user.getUserId(), day))) {
                doRecalculateInTx(user, day, context, existing,
                        HrAttRecalcContext.of(HrAttRecalcReasonEnum.STRUCTURE_FALLBACK, day));
                log.debug("已刷新晚走次日窗口，orgId={}, userId={}, day={}", user.getOrgId(), user.getUserId(), day);
            }
        } finally {
            HrAttDayChangeLocks.release(locks);
        }
    }

    /**
     * 构造员工业务日共用锁键。
     *
     * @param tenantId       租户ID
     * @param orgId          组织ID
     * @param userId         组织用户ID
     * @param attendanceDate 业务日期
     * @return 锁键
     */
    public static String dayLockKey(Long tenantId, Long orgId, Long userId, Date attendanceDate) {
        return "att:day-result-change:" + tenantId + ":" + orgId + ":" + userId + ":"
                + HrAttBusinessDate.text(HrAttBusinessDate.of(attendanceDate));
    }

    /**
     * 由租户/组织/用户三要素组装轻量用户信息，供无登录上下文的批量与定时任务场景使用。
     *
     * @param tenantId 租户ID
     * @param orgId    组织ID
     * @param userId   组织用户ID
     * @return 轻量用户信息
     */
    public static SimpleUserInfo buildUser(Long tenantId, Long orgId, Long userId) {
        SimpleUserInfo user = new SimpleUserInfo();
        user.setTenantId(tenantId);
        user.setOrgId(orgId);
        user.setUserId(userId);
        return user;
    }

    /**
     * 删除人员业务日节点缓存。
     *
     * @param tenantId       租户ID
     * @param orgId          组织ID
     * @param userId         组织用户ID
     * @param attendanceDate 业务日期
     */
    public void evict(Long tenantId, Long orgId, Long userId, Date attendanceDate) {
        try {
            RedisUtil.strDelByKey(cacheKey(tenantId, orgId, userId, attendanceDate));
        } catch (RuntimeException exception) {
            log.warn("删除考勤节点缓存失败，userId={}", userId, exception);
        }
    }

    /**
     * 事务提交后清理指定业务日缓存，历史日期与跨日日期使用相同口径。
     *
     * @param tenantId 租户ID
     * @param orgId    组织ID
     * @param userIds  人员ID
     * @param day      实际被重算的业务日
     */
    public static void evictAfterCommit(Long tenantId, Long orgId, Collection<Long> userIds, Date day) {
        Runnable evict = () -> {
            List<String> keys = userIds.stream().map(userId ->
                    String.format(CACHE_KEY, tenantId, orgId, HrAttBusinessDate.text(HrAttBusinessDate.of(day)), userId)).toList();
            try {
                if (!keys.isEmpty()) {
                    RedisUtil.strDelByKeys(keys);
                }
            } catch (RuntimeException exception) {
                log.warn("清理考勤节点缓存失败，orgId={}, date={}", orgId, day, exception);
            }
        };
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            evict.run();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                evict.run();
            }
        });
    }


    /**
     * 查询指定人员业务日结果。
     *
     * @param orgId          组织ID
     * @param userId         组织用户ID
     * @param attendanceDate 业务日期
     * @return 日结果
     */
    public HrAttDayResult findResult(Long orgId, Long userId, Date attendanceDate) {
        return hrAttDayResultMapper.selectDay(orgId, userId, HrAttBusinessDate.of(attendanceDate), false);
    }

    /**
     * 预判节点在指定时刻打卡将产生的节点结果。
     *
     * <p>调用方须在员工日锁内取得权威上下文。使用冻结计划、有效申请及事实模拟本次打卡，
     * 共用正式匹配的事实选择、申请阈值和弹性联动；不落库、不生成日投影、不写结果缓存。</p>
     *
     * @param user      当前用户（租户/组织/用户三要素）
     * @param context   本次操作锁内取得的权威业务日上下文
     * @param node      待预判节点
     * @param punchTime 预判的打卡时刻
     * @param replaced  更新时待失效的旧事实，首次及自动打卡为空
     * @return 模拟匹配后的目标节点结果
     */
    public HrAttPunchPreJudgeRespVo previewNodeResult(SimpleUserInfo user, HrAttPunchDayContext context,
                                                      HrAttDayNode node, Date punchTime, HrAttPunchEvent replaced) {
        if (!HrAttPunchFactMatcher.requiresPunch(node)) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_NOT_REQUIRED);
        }
        log.debug("模拟打卡事实匹配，nodeId={}, replacedEventId={}",
                node.getId(), replaced == null ? null : replaced.getId());
        // 1. 沿用节点业务日的已适配计划，缺少普通班次依据不能伪装成正常。
        HrAttDayResult existing = contextResult(user, node.getAttendanceDate(), context);
        HrAttDayCalcInput input = loadInput(user, context, existing);
        requireCurrentPlan(context, existing, input.getExistingNodes().stream()
                .filter(HrAttDayNodeComposer::isValid).toList());
        HrAttShift shift = context.getDayRule() == null ? null : context.getDayRule().getShift();
        if (shift == null && !Integer.valueOf(2).equals(node.getNodeScene())) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONTEXT_CHANGED);
        }
        List<HrAttDayNode> baseNodes = HrAttDayNodeComposer.composeBaseNodes(context, user, input.getSegments(), punchTime);
        List<HrAttDayNode> dayNodes = HrAttDayNodeCoverComposer.compose(input, baseNodes, punchTime).getNodes();
        HrAttDayNode planned = dayNodes.stream().filter(item -> Objects.equals(node.getNodeKey(), item.getNodeKey())).findFirst()
                .orElseThrow(() -> new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONTEXT_CHANGED));
        if (!HrAttPunchFactMatcher.requiresPunch(planned)) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_NOT_REQUIRED);
        }
        for (HrAttDayNode item : dayNodes) {
            item.setBaseScheduledTime(item.getScheduledTime());
            item.setBaseWindowEnd(item.getWindowEnd());
        }
        // 2. 更新仅从内存移除旧事实；模拟事实用保留负值标识，不申请或写入持久化主键。
        List<HrAttPunchEvent> facts = new ArrayList<>(input.getFacts());
        if (replaced != null) {
            facts.removeIf(fact -> Objects.equals(fact.getId(), replaced.getId()));
        }
        HrAttPunchEvent simulated = new HrAttPunchEvent();
        simulated.setId(Long.MIN_VALUE);
        simulated.setEventType(node.getNodeDirection());
        simulated.setEventTime(HrAttDayNodeComposer.isUnscheduledOvertime(node)
                ? new Date(punchTime.getTime() / 1000 * 1000) : punchTime);
        simulated.setValidStatus(1);
        simulated.setCountResultFlag(1);
        simulated.setTargetScheduledTime(node.getScheduledTime());
        simulated.setTargetNodeScene(node.getNodeScene());
        if (HrAttDayNodeComposer.isUnscheduledOvertime(node)) {
            simulated.setTargetNodeId(node.getId());
        }
        facts.add(simulated);
        // 预判与正式打卡使用相同模式：保留申请重算后的当前归属，模拟卡仍绑定本次目标。
        input.setFacts(facts);
        input.setRecalcContext(HrAttRecalcContext.of(HrAttRecalcReasonEnum.PUNCH_CHANGE, node.getAttendanceDate()));
        HrAttPunchFactMatcher.matchAll(dayNodes, input, punchTime);
        HrAttDayCalcOutput preview = new HrAttDayCalcOutput();
        preview.setNodeDiff(HrAttDayNodeSyncService.diff(input.getExistingNodes(), dayNodes));
        if (topologyChanged(input, preview)) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONTEXT_CHANGED);
        }

        // 3. 返回同一目标节点的模拟结果，不进行差量落库或固定槽投影。
        HrAttPunchPreJudgeRespVo response = new HrAttPunchPreJudgeRespVo();
        response.setNodeId(node.getId());
        response.setNodeDirection(node.getNodeDirection());
        response.setNodeResult(planned.getNodeResult());
        response.setLateMinutes(zero(planned.getLateMinutes()));
        response.setEarlyMinutes(zero(planned.getEarlyMinutes()));
        response.setServerTime(punchTime);
        response.setNeedConfirmFlag(!Objects.equals(HrAttNodeResultEnum.NORMAL.getCode(), planned.getNodeResult())
                ? 1 : 0);
        log.debug("模拟打卡事实匹配完成，nodeId={}, nodeResult={}, lateMinutes={}, earlyMinutes={}",
                node.getId(), response.getNodeResult(), response.getLateMinutes(), response.getEarlyMinutes());
        return response;
    }


    private List<HrAttDayNode> listNodes(Long orgId, Long userId, Date attendanceDate) {
        return HrAttDayNodeComposer.describe(hrAttDayNodeMapper.selectList(new LambdaQueryWrapper<HrAttDayNode>()
                .eq(HrAttDayNode::getOrgId, orgId)
                .eq(HrAttDayNode::getUserId, userId)
                .eq(HrAttDayNode::getAttendanceDate, HrAttBusinessDate.of(attendanceDate))
                .eq(HrAttDayNode::getValidFlag, 1)));
    }

    private List<HrAttPunchEvent> listValidFacts(Long orgId, Long userId, Date attendanceDate) {
        return hrAttPunchEventMapper.selectList(new LambdaQueryWrapper<HrAttPunchEvent>()
                .eq(HrAttPunchEvent::getOrgId, orgId)
                .eq(HrAttPunchEvent::getUserId, userId)
                .eq(HrAttPunchEvent::getAttendanceDate, HrAttBusinessDate.of(attendanceDate))
                .eq(HrAttPunchEvent::getValidStatus, 1)
                .eq(HrAttPunchEvent::getCountResultFlag, 1)
                .orderByAsc(HrAttPunchEvent::getEventTime));
    }

    private int zero(Integer value) {
        return value == null ? 0 : value;
    }

    private String cacheKey(Long tenantId, Long orgId, Long userId, Date attendanceDate) {
        return String.format(CACHE_KEY, tenantId, orgId, HrAttBusinessDate.text(HrAttBusinessDate.of(attendanceDate)), userId);
    }


}
