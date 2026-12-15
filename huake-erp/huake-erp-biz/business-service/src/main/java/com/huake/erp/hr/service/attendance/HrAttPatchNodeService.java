package com.huake.erp.hr.service.attendance;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.attendance.HrAttDayNodeMapper;
import com.huake.erp.hr.dao.attendance.HrAttPatchMapper;
import com.huake.erp.hr.entity.attendance.HrAttApply;
import com.huake.erp.hr.entity.attendance.HrAttDayResult;
import com.huake.erp.hr.entity.attendance.HrAttDayNode;
import com.huake.erp.hr.entity.attendance.HrAttGroup;
import com.huake.erp.hr.entity.attendance.HrAttPatch;
import com.huake.erp.hr.enums.attendance.HrAttBusinessStatusEnum;
import com.huake.erp.hr.enums.attendance.HrAttNodeResultEnum;
import com.huake.erp.hr.enums.attendance.HrAttPatchTypeEnum;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;
import com.huake.erp.hr.service.attendance.internal.HrAttDayChangeLocks;
import com.huake.erp.hr.vo.dto.attendance.HrAttPunchDayContext;
import com.huake.erp.hr.vo.req.attendance.HrAttPatchSaveReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttPatchValidateReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttPatchNodeRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttPatchValidateRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttPatchViolationVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttScopeOwnerVo;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 补卡资格服务：可补节点查询与发起补卡时的日期、节点、时间窗口资格校验。
 *
 * <p>把 PRD 3.3 的可补校验前置到用户选节点之前：SQL 层排除已被有效补卡占位、
 * 免打卡、外勤审批中、管理员已调整与结果未定的节点；配置相关的补卡类型白名单与
 * 迟到早退时长阈值在本层按考勤组规则判定。同一套资格判定同时服务于
 * 「可补节点列表」查询与提交链路的权威校验（PRD：全部校验只在提交时执行）。</p>
 *
 * @author lwk
 * @since 2026-09-29
 */
@Service
@Slf4j
public class HrAttPatchNodeService {

    private static final long MINUTE_MILLIS = 60_000L;
    private static final DateTimeFormatter PATCH_WINDOW_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
            .withZone(HrAttBusinessDate.ZONE);

    /**
     * 未配置可补类型时的默认全选。
     */
    private static final Set<String> DEFAULT_PATCH_TYPES =
            new HashSet<>(Arrays.asList("1", "2", "3", "4"));

    @Resource
    private HrAttPatchMapper hrAttPatchMapper;

    @Resource
    private HrAttScopeResolver hrAttScopeResolver;

    @Resource
    private HrAttPatchQuotaService hrAttPatchQuotaService;

    @Resource
    private HrAttPatchReservationService hrAttPatchReservationService;
    @Resource
    private HrAttDayConfigService dayConfigService;
    @Resource
    private HrAttDayCalcService dayCalcService;
    @Resource
    private HrAttDayNodeMapper nodeMapper;
    @Resource
    private MessageSource messageSource;

    /**
     * 查询补卡申请在该业务日下可选的异常节点。
     *
     * @param targetDate 补卡目标业务日期
     * @return 可补节点列表，按节点顺序升序；该日无可补节点时返回空列表
     */
    public List<HrAttPatchNodeRespVo> listPatchableNodes(Date targetDate) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Long orgId = simpleUser.getOrgId();
        Long userId = simpleUser.getUserId();
        Long tenantId = simpleUser.getTenantId();
        Date businessDate = HrAttBusinessDate.startOfDay(HrAttBusinessDate.of(targetDate));

        HrAttPunchDayContext context = loadPatchContext(simpleUser, businessDate, false);
        HrAttGroup group = context.getGroup();
        validateTargetDateInRange(businessDate, group);
        // 考勤组不允许补卡时整日皆不可选，直接返回空列表
        if (!isPatchAllowed(group)) {
            return new ArrayList<>();
        }
        List<HrAttPatchNodeRespVo> candidates = hrAttPatchMapper.listPatchableNodes(tenantId, orgId, userId,
                businessDate, null).stream()
                .filter(node -> Objects.equals(node.getGroupVersionId(), context.getGroupVersionId())).toList();
        if (candidates.isEmpty()) {
            return candidates;
        }
        return filterByPatchRules(candidates, group,
                loadPunchTimeline(simpleUser, businessDate, context.getGroupVersionId(), false));
    }

    /**
     * 完整补卡目标保存时校验页面版本，未填目标的草稿保留原保存能力。
     *
     * @param request 补卡请求
     * @param user    当前用户
     */
    public void validateSave(HrAttPatchSaveReqVo request, SimpleUserInfo user) {
        if (request.getNodeId() == null || request.getTargetDate() == null) {
            return;
        }
        HrAttPunchDayContext context = loadPatchContext(user, request.getTargetDate(), true);
        if (!JHLongUtil.isNotNullOrZero(request.getGroupVersionId())
                || !Objects.equals(request.getGroupVersionId(), context.getGroupVersionId())) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONTEXT_CHANGED);
        }
        HrAttDayNode node = nodeMapper.selectOne(new LambdaQueryWrapper<HrAttDayNode>()
                .eq(HrAttDayNode::getId, request.getNodeId()).eq(HrAttDayNode::getOrgId, user.getOrgId())
                .eq(HrAttDayNode::getUserId, user.getUserId()).eq(HrAttDayNode::getValidFlag, 1));
        if (!HrAttPunchFactMatcher.requiresPunch(node) || !Objects.equals(node.getGroupVersionId(), context.getGroupVersionId())
                || !Objects.equals(HrAttBusinessDate.of(node.getAttendanceDate()), HrAttBusinessDate.of(request.getTargetDate()))) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONTEXT_CHANGED);
        }
        if ((request.getNodeDirection() != null && !Objects.equals(request.getNodeDirection(), node.getNodeDirection()))
                || (request.getShouldTime() != null && !Objects.equals(request.getShouldTime(), node.getScheduledTime()))) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_NODE_INVALID);
        }
    }

    /**
     * 发起补卡提交时的节点资格权威校验（PRD 3.2.2）。
     *
     * <p>依次校验：考勤组允许补卡、目标日期在可申请范围内、所选日期存在可补异常记录、
     * 目标节点仍在可补列表（未被占位/修复/调整）、节点方向与补卡类型一致、
     * 补卡时间落在目标业务日窗口且迟到早退时长符合限制。校验通过后以节点当前数据
     * 修正应打卡时间快照供展示，并返回目标考勤组供次数预检复用。</p>
     *
     * @param apply 提交中的申请
     * @param patch 补卡差异明细（应打卡时间快照将被修正）
     * @return 目标考勤组
     */
    public HrAttGroup requirePatchableNode(HrAttApply apply, HrAttPatch patch) {
        List<String> locks = HrAttDayChangeLocks.acquire(apply.getTenantId(), apply.getOrgId(),
                apply.getUserId(), patch.getTargetDate());
        try {
            SimpleUserInfo user = HrAttDayCalcService.buildUser(apply.getTenantId(), apply.getOrgId(), apply.getUserId());
            HrAttPunchDayContext context = loadPatchContext(user, patch.getTargetDate(), true);
            HrAttGroup group = context.getGroup();
            // 申请期限使用目标日规则，审批跨日不重新限制已提交申请的日期。
            if (!Objects.equals(apply.getBusinessStatus(), HrAttBusinessStatusEnum.APPROVING.getCode())) {
                validateTargetDateInRange(patch.getTargetDate(), group);
            }
            if (!isPatchAllowed(group)) {
                throw new ServiceException(HrErrorCode.HR_ATT_PATCH_RULE_INVALID);
            }
            Date day = HrAttBusinessDate.startOfDay(HrAttBusinessDate.of(patch.getTargetDate()));
            HrAttPatchNodeRespVo node = matchPatchableNode(apply.getTenantId(), apply.getOrgId(), apply.getUserId(),
                    day, group, context, patch.getNodeId(), apply.getId());
            requireNodeConsistent(node, patch.getNodeDirection(), patch.getPatchType());
            requireWithinTimeWindow(node, patch.getPatchTime(), group,
                    loadPunchTimeline(user, day, context.getGroupVersionId(), true));
            if (patch.getShouldTime() != null && !Objects.equals(patch.getShouldTime(), node.getShouldTime())) {
                throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_NODE_INVALID);
            }
            patch.setShouldTime(node.getShouldTime());
            return group;
        } finally {
            HrAttDayChangeLocks.release(locks);
        }
    }

    /**
     * 补卡资格校验（提交前预检）：逐项收集违规而非抛出，便于前端逐条展示。
     *
     * <p>与 {@link #requirePatchableNode} 共用同一套资格判定；提交时仍会以服务端
     * 权威结果为准重新校验，本接口结果仅用于表单提示，不作为放行依据。</p>
     *
     * @param reqVo 校验参数（目标日期、节点、拟补卡时间与类型）
     * @return 校验结果：valid、目标自然月权威剩余次数（-1 不限制）与违规项列表
     */
    public HrAttPatchValidateRespVo validate(HrAttPatchValidateReqVo reqVo) {
        HrAttPatchValidateRespVo resp = new HrAttPatchValidateRespVo();
        List<HrAttPatchViolationVo> violations = new ArrayList<>();
        resp.setViolations(violations);
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Long tenantId = simpleUser.getTenantId();
        Long orgId = simpleUser.getOrgId();
        Long userId = simpleUser.getUserId();
        Date businessDate = HrAttBusinessDate.startOfDay(HrAttBusinessDate.of(reqVo.getTargetDate()));
        HrAttPunchDayContext context = null;
        HrAttGroup group = null;
        try {
            context = loadPatchContext(simpleUser, businessDate, false);
            group = context.getGroup();
            resp.setGroupVersionId(context.getGroupVersionId());
            validateTargetDateInRange(businessDate, group);
        } catch (ServiceException ex) {
            violations.add(violation(ex));
        }
        if (!isPatchAllowed(group)) {
            if (violations.isEmpty()) {
                violations.add(violation(HrErrorCode.HR_ATT_PATCH_RULE_INVALID));
            }
        } else {
            Long nodeId = parseNodeId(reqVo.getNodeId(), violations);
            if (nodeId != null) {
                try {
                    if (!JHLongUtil.isNotNullOrZero(reqVo.getGroupVersionId())
                            || !Objects.equals(reqVo.getGroupVersionId(), context.getGroupVersionId())) {
                        throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONTEXT_CHANGED);
                    }
                    HrAttPatchNodeRespVo node = matchPatchableNode(tenantId, orgId, userId, businessDate,
                            group, context, nodeId, reqVo.getApplyId());
                    requireNodeConsistent(node, reqVo.getNodeDirection(), reqVo.getPatchType());
                    requireWithinTimeWindow(node, reqVo.getPatchTime(), group,
                            loadPunchTimeline(simpleUser, businessDate, context.getGroupVersionId(), false));
                } catch (ServiceException ex) {
                    violations.add(violation(ex));
                }
            }
        }
        int remainTimes = hrAttPatchQuotaService.computeRemainTimes(group, tenantId, orgId, userId,
                reqVo.getTargetDate(), reqVo.getApplyId());
        resp.setPatchTimesLimitFlag(group != null && Integer.valueOf(1).equals(group.getPatchTimesLimitFlag()) ? 1 : 0);
        resp.setRemainTimes(remainTimes);
        if (remainTimes == 0) {
            violations.add(violation(HrErrorCode.HR_ATT_PATCH_QUOTA_EXHAUSTED));
        }
        resp.setValid(violations.isEmpty());
        return resp;
    }

    /**
     * 在可补节点列表中定位目标节点。
     *
     * @param tenantId     租户ID
     * @param orgId        组织ID
     * @param userId       组织用户ID
     * @param businessDate 目标业务日期
     * @param group        考勤组
     * @param context      目标日期考勤配置
     * @param nodeId       节点ID
     * @param excludeApplyId 编辑或重提交时排除自己的占位
     * @return 命中的可补节点
     */
    private HrAttPatchNodeRespVo matchPatchableNode(Long tenantId, Long orgId, Long userId, Date businessDate,
                                                    HrAttGroup group, HrAttPunchDayContext context, Long nodeId,
                                                    Long excludeApplyId) {
        List<HrAttPatchNodeRespVo> nodes = hrAttPatchMapper.listPatchableNodes(tenantId, orgId, userId,
                businessDate, excludeApplyId).stream()
                .filter(item -> Objects.equals(item.getGroupVersionId(), context.getGroupVersionId())).toList();
        HrAttPatchNodeRespVo node = nodes.stream().filter(item -> Objects.equals(item.getNodeId(), nodeId))
                .findFirst().orElse(null);
        if (node == null) {
            if (hrAttPatchReservationService.hasActiveReservation(tenantId, orgId, userId, businessDate, nodeId)) {
                throw new ServiceException(HrErrorCode.HR_ATT_PATCH_NODE_OCCUPIED);
            }
            throw new ServiceException(nodes.isEmpty() ? HrErrorCode.HR_ATT_PATCH_DATE_NO_NODE : HrErrorCode.HR_ATT_PATCH_RULE_INVALID);
        }
        HrAttPatchTypeEnum patchType = HrAttPatchTypeEnum.ofNodeResult(node.getNodeResult());
        if (patchType == null || !parsePatchTypes(group.getPatchType()).contains(String.valueOf(patchType.getCode()))) {
            throw new ServiceException(HrErrorCode.HR_ATT_PATCH_RULE_INVALID);
        }
        // 先校验原异常时长，不能通过把拟补时间提前来绕过补卡资格。
        if (!withinMinutes(node, patchType, group)) {
            if (patchType == HrAttPatchTypeEnum.LATE && node.getLateMinutes() != null && group.getLatePatchLimitMinutes() != null) {
                throw new ServiceException(HrErrorCode.HR_ATT_PATCH_LATE_LIMIT_EXCEEDED,
                        node.getLateMinutes(), group.getLatePatchLimitMinutes());
            }
            if (patchType == HrAttPatchTypeEnum.EARLY && node.getEarlyMinutes() != null && group.getEarlyPatchLimitMinutes() != null) {
                throw new ServiceException(HrErrorCode.HR_ATT_PATCH_EARLY_LIMIT_EXCEEDED,
                        node.getEarlyMinutes(), group.getEarlyPatchLimitMinutes());
            }
            throw new ServiceException(HrErrorCode.HR_ATT_PATCH_RULE_INVALID);
        }
        fillNodeResponse(node, patchType);
        return node;
    }

    /**
     * 加载目标日补卡配置；存在日结果时验证节点计划，缺少日结果时由有效异常节点作为资格依据。
     */
    private HrAttPunchDayContext loadPatchContext(SimpleUserInfo user, Date businessDate, boolean locked) {
        HrAttScopeOwnerVo owner = hrAttScopeResolver.resolveOne(user.getOrgId(), user.getUserId());
        if (owner == null || owner.getUserId() == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONTEXT_CHANGED);
        }
        HrAttPunchDayContext context = dayConfigService.loadForApplication(user.getOrgId(), user.getUserId(),
                businessDate, locked);
        HrAttDayResult result = dayCalcService.findResult(user.getOrgId(), user.getUserId(), businessDate);
        if (result != null) {
            dayCalcService.requireCurrentPlan(context, result, dayCalcService.listReadonly(user, businessDate));
        }
        return context;
    }

    /**
     * 校验节点方向与补卡类型和节点当前数据一致，防止表单过期后按旧异常类型提交。
     *
     * @param node          可补节点
     * @param nodeDirection 表单节点方向
     * @param patchType     表单补卡类型
     */
    private void requireNodeConsistent(HrAttPatchNodeRespVo node, Integer nodeDirection, Integer patchType) {
        HrAttPatchTypeEnum expected = HrAttPatchTypeEnum.ofNodeResult(node.getNodeResult());
        if (!Objects.equals(node.getNodeDirection(), nodeDirection) || expected == null
                || !Objects.equals(expected.getCode(), patchType)) {
            throw new ServiceException(HrErrorCode.HR_ATT_PATCH_RULE_INVALID);
        }
    }

    /**
     * 校验补卡时间落在目标节点有效窗口内（PRD 3.2.2 第 4 条）。
     *
     * <p>使用列表的同一套节点窗口，原异常资格另行校验。</p>
     *
     * @param node         可补节点
     * @param patchTime    拟补卡时间
     * @param group        考勤组
     * @param timeline 同业务日生效节点的计划顺序
     */
    private void requireWithinTimeWindow(HrAttPatchNodeRespVo node, Date patchTime, HrAttGroup group,
                                         List<HrAttDayNode> timeline) {
        if (patchTime == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_PATCH_RULE_INVALID);
        }
        HrAttPatchTypeEnum patchType = HrAttPatchTypeEnum.ofNodeResult(node.getNodeResult());
        if (patchType == HrAttPatchTypeEnum.LATE && node.getShouldTime() != null) {
            // 修改后仍晚于应打时间时，新的迟到时长不得超过考勤组迟到补卡限制
            long lateMinutes = (patchTime.getTime() - node.getShouldTime().getTime()) / (60 * 1000L);
            if (lateMinutes > 0 && (group.getLatePatchLimitMinutes() == null
                    || lateMinutes > group.getLatePatchLimitMinutes())) {
                throw new ServiceException(HrErrorCode.HR_ATT_PATCH_LATE_LIMIT_EXCEEDED,
                        lateMinutes, group.getLatePatchLimitMinutes());
            }
        } else if (patchType == HrAttPatchTypeEnum.EARLY && node.getShouldTime() != null) {
            // 修改后仍早于应打时间时，新的早退时长不得超过考勤组早退补卡限制
            long earlyMinutes = (node.getShouldTime().getTime() - patchTime.getTime()) / (60 * 1000L);
            if (earlyMinutes > 0 && (group.getEarlyPatchLimitMinutes() == null
                    || earlyMinutes > group.getEarlyPatchLimitMinutes())) {
                throw new ServiceException(HrErrorCode.HR_ATT_PATCH_EARLY_LIMIT_EXCEEDED,
                        earlyMinutes, group.getEarlyPatchLimitMinutes());
            }
        }
        if (!fillPatchWindow(node, patchType, group, timeline)) {
            throw new ServiceException(HrErrorCode.HR_ATT_PATCH_NO_AVAILABLE_TIME);
        }
        if (patchTime.before(node.getPatchWindowStart()) || patchTime.after(node.getPatchWindowEnd())) {
            throw new ServiceException(HrErrorCode.HR_ATT_PATCH_TIME_OUTSIDE_WINDOW,
                    PATCH_WINDOW_TIME.format(node.getPatchWindowStart().toInstant()),
                    PATCH_WINDOW_TIME.format(node.getPatchWindowEnd().toInstant()));
        }
    }

    /**
     * 判断考勤组是否允许补卡。未加入考勤组时不允许补卡。
     *
     * @param group 考勤组
     * @return 是否允许补卡
     */
    private boolean isPatchAllowed(HrAttGroup group) {
        return group != null && Integer.valueOf(1).equals(group.getPatchAllowFlag());
    }

    /**
     * 按目标业务日考勤组规则校验可申请日期，和节点资格、次数使用同一版本。
     *
     * @param targetDate 补卡目标业务日期
     * @param group      目标业务日的考勤组规则
     */
    private void validateTargetDateInRange(Date targetDate, HrAttGroup group) {
        if (!isPatchAllowed(group)) {
            throw new ServiceException(HrErrorCode.HR_ATT_PATCH_RULE_INVALID);
        }
        LocalDate today = HrAttBusinessDate.of(new Date());
        LocalDate targetDay = HrAttBusinessDate.of(targetDate);
        if (targetDay.isAfter(today)) {
            throw new ServiceException(HrErrorCode.HR_ATT_PATCH_FUTURE_DATE_NOT_ALLOWED);
        }
        if (!Integer.valueOf(1).equals(group.getPatchDayLimitFlag())) {
            return;
        }
        // 关闭开关时忽略残留天数；开启但未填天数时按0处理，避免意外放开全部历史。
        int limitDays = group.getPatchLimitDays() == null ? 0 : Math.max(0, group.getPatchLimitDays());
        if (targetDay.isBefore(today.minusDays(limitDays))) {
            if (limitDays == 0) {
                throw new ServiceException(HrErrorCode.HR_ATT_PATCH_TODAY_ONLY);
            }
            throw new ServiceException(HrErrorCode.HR_ATT_PATCH_DATE_RANGE_EXCEEDED,
                    HrAttBusinessDate.text(today.minusDays(limitDays)), HrAttBusinessDate.text(today));
        }
    }

    /**
     * 按考勤组补卡规则过滤节点，并补齐补卡类型与补卡时间默认值。
     *
     * @param nodes SQL 层筛出的候选节点
     * @param group 考勤组
     * @param timeline 同业务日生效节点的计划顺序
     * @return 规则校验通过的节点
     */
    private List<HrAttPatchNodeRespVo> filterByPatchRules(List<HrAttPatchNodeRespVo> nodes, HrAttGroup group,
                                                        List<HrAttDayNode> timeline) {
        Set<String> allowedTypes = parsePatchTypes(group.getPatchType());
        List<HrAttPatchNodeRespVo> result = new ArrayList<>();
        for (HrAttPatchNodeRespVo node : nodes) {
            HrAttPatchTypeEnum patchType = HrAttPatchTypeEnum.ofNodeResult(node.getNodeResult());
            // 节点结果未映射到补卡类型，或类型不在考勤组白名单内时不返回
            if (patchType == null || !allowedTypes.contains(String.valueOf(patchType.getCode()))) {
                continue;
            }
            if (!withinMinutes(node, patchType, group) || !fillPatchWindow(node, patchType, group, timeline)) {
                continue;
            }
            fillNodeResponse(node, patchType);
            result.add(node);
        }
        return result;
    }

    /**
     * 补齐节点结果名称、补卡类型与补卡时间默认值。
     *
     * @param node      节点
     * @param patchType 补卡类型
     */
    private void fillNodeResponse(HrAttPatchNodeRespVo node, HrAttPatchTypeEnum patchType) {
        node.setNodeName(HrAttDayNodeComposer.nodeName(node.getNodeDirection()));
        node.setNodeResultName(nodeResultName(node.getNodeResult()));
        node.setPatchType(patchType.getCode());
    }

    /**
     * 读取同一业务日和版本的有效应卡节点，包含不能申请补卡的相邻已打卡节点。
     *
     * @param user 申请人
     * @param businessDate 目标业务日
     * @param groupVersionId 日结果采用的考勤组版本ID
     * @param locked 是否在业务日锁内读取最新节点
     * @return 按计划时间排序的应打卡节点
     */
    private List<HrAttDayNode> loadPunchTimeline(SimpleUserInfo user, Date businessDate, Long groupVersionId, boolean locked) {
        return nodeMapper.selectList(new LambdaQueryWrapper<HrAttDayNode>()
                        .select(HrAttDayNode::getId, HrAttDayNode::getScheduledTime, HrAttDayNode::getNodeDirection,
                                HrAttDayNode::getNodeKey, HrAttDayNode::getActualTime, HrAttDayNode::getWindowStart,
                                HrAttDayNode::getWindowEnd, HrAttDayNode::getNodeScene, HrAttDayNode::getAttendanceDate,
                                HrAttDayNode::getValidFlag, HrAttDayNode::getExemptFlag, HrAttDayNode::getEvidenceId,
                                HrAttDayNode::getEvidenceType, HrAttDayNode::getNodeResult)
                        .eq(HrAttDayNode::getTenantId, user.getTenantId())
                        .eq(HrAttDayNode::getOrgId, user.getOrgId())
                        .eq(HrAttDayNode::getUserId, user.getUserId())
                        .eq(HrAttDayNode::getAttendanceDate, HrAttBusinessDate.of(businessDate))
                        .eq(HrAttDayNode::getGroupVersionId, groupVersionId)
                        .eq(HrAttDayNode::getValidFlag, 1)
                        .and(query -> query.eq(HrAttDayNode::getExemptFlag, 0).or().isNull(HrAttDayNode::getExemptFlag))
                        // 提交、审批和落账在业务日锁内使用当前读，避免事务快照遗漏刚提交的打卡。
                        .last(locked, "FOR UPDATE"))
                .stream().sorted(HrAttDayNodeComposer.order()).toList();
    }

    /**
     * 计算可选整分钟区间，兼顾节点窗口、相邻实打时间和迟到早退限制。
     */
    private boolean fillPatchWindow(HrAttPatchNodeRespVo node, HrAttPatchTypeEnum patchType,
                                    HrAttGroup group, List<HrAttDayNode> timeline) {
        HrAttDayNode target = timeline.stream().filter(item -> Objects.equals(item.getId(), node.getNodeId()))
                .findFirst().orElse(null);
        if (target == null || target.getWindowEnd() == null) {
            return false;
        }
        boolean unscheduled = HrAttDayNodeComposer.isUnscheduledOvertime(target);
        Date windowStart = HrAttDayNodeComposer.effectiveWindowStart(target, timeline);
        if (windowStart == null || !unscheduled && target.getScheduledTime() == null) {
            return false;
        }
        Date[] neighbors = adjacentPunchTimes(target.getId(), timeline);
        long from = windowStart.getTime();
        long to = target.getWindowEnd().getTime();
        if (neighbors[0] != null) {
            from = Math.max(from, neighbors[0].getTime() + 1);
        }
        if (neighbors[1] != null) {
            to = Math.min(to, neighbors[1].getTime() - 1);
        }
        long scheduled = unscheduled ? from : target.getScheduledTime().getTime();
        if (patchType == HrAttPatchTypeEnum.LATE && group.getLatePatchLimitMinutes() != null) {
            to = Math.min(to, scheduled + (group.getLatePatchLimitMinutes() + 1L) * MINUTE_MILLIS - 1);
        } else if (patchType == HrAttPatchTypeEnum.EARLY && group.getEarlyPatchLimitMinutes() != null) {
            from = Math.max(from, scheduled - (group.getEarlyPatchLimitMinutes() + 1L) * MINUTE_MILLIS + 1);
        }
        // 保留原迟到/早退时长的整分钟判定，再收敛到前端可以选择的整分钟。
        long start = -Math.floorDiv(-from, MINUTE_MILLIS) * MINUTE_MILLIS;
        long end = Math.floorDiv(to, MINUTE_MILLIS) * MINUTE_MILLIS;
        if (start > end) {
            return false;
        }
        long defaultTime = Math.floorDiv(scheduled, MINUTE_MILLIS) * MINUTE_MILLIS;
        node.setPatchWindowStart(new Date(start));
        node.setPatchWindowEnd(new Date(end));
        node.setDefaultPatchTime(new Date(Math.max(start, Math.min(defaultTime, end))));
        return true;
    }

    /**
     * 按节点计划顺序读取两侧最近的实打时间，未打卡节点不形成边界。
     */
    private Date[] adjacentPunchTimes(Long nodeId, List<HrAttDayNode> timeline) {
        Date previous = null;
        boolean found = false;
        for (HrAttDayNode entry : timeline) {
            if (Objects.equals(entry.getId(), nodeId)) {
                found = true;
            } else if (entry.getActualTime() != null) {
                if (found) {
                    return new Date[]{previous, entry.getActualTime()};
                }
                previous = entry.getActualTime();
            }
        }
        return found ? new Date[]{previous, null} : null;
    }

    /**
     * 落账前在业务日锁内复核相邻实打，审批期间的新事实可能改变时间顺序。
     *
     * @param user 申请人
     * @param target 原补卡目标
     * @param patchTime 拟落账时间
     * @return 是否仍在相邻实打之间
     */
    boolean isAdjacentPunchOrderValid(SimpleUserInfo user, HrAttDayNode target, Date patchTime) {
        Date[] neighbors = adjacentPunchTimes(target.getId(),
                loadPunchTimeline(user, target.getAttendanceDate(), target.getGroupVersionId(), true));
        return patchTime != null && neighbors != null
                && (neighbors[0] == null || patchTime.after(neighbors[0]))
                && (neighbors[1] == null || patchTime.before(neighbors[1]));
    }

    /**
     * 取节点结果名称。
     *
     * @param nodeResult 节点结果
     * @return 结果名称；无对应枚举时返回空
     */
    private String nodeResultName(Integer nodeResult) {
        return Arrays.stream(HrAttNodeResultEnum.values())
                .filter(item -> item.getCode().equals(nodeResult))
                .map(HrAttNodeResultEnum::getName)
                .findFirst()
                .orElse(null);
    }

    /**
     * 校验迟到或早退时长是否在考勤组允许范围内。
     *
     * @param node         节点
     * @param patchType    补卡类型
     * @param group        考勤组
     * @return 是否允许补卡
     */
    private boolean withinMinutes(HrAttPatchNodeRespVo node, HrAttPatchTypeEnum patchType, HrAttGroup group) {
        if (patchType == HrAttPatchTypeEnum.LATE) {
            return node.getLateMinutes() != null && group.getLatePatchLimitMinutes() != null
                    && node.getLateMinutes() <= group.getLatePatchLimitMinutes();
        }
        if (patchType == HrAttPatchTypeEnum.EARLY) {
            return node.getEarlyMinutes() != null && group.getEarlyPatchLimitMinutes() != null
                    && node.getEarlyMinutes() <= group.getEarlyPatchLimitMinutes();
        }
        return true;
    }

    /**
     * 解析考勤组可补类型白名单。未配置时按默认全选处理。
     *
     * @param patchType 逗号分隔的可补类型
     * @return 可补类型编码集合
     */
    private Set<String> parsePatchTypes(String patchType) {
        if (StrUtil.isBlank(patchType)) {
            return DEFAULT_PATCH_TYPES;
        }
        return new HashSet<>(Arrays.asList(patchType.split(",")));
    }

    /**
     * 构造错误码对应的违规项。
     *
     * @param errorCode 业务错误码
     * @return 违规项
     */
    private HrAttPatchViolationVo violation(ErrorCodeModel errorCode) {
        return new HrAttPatchViolationVo(errorCode.getCode(), messageSource.getMessage(
                String.valueOf(errorCode.getCode()), null, errorCode.getMessage(), UserLocaleContextHolder.getLocale()));
    }

    /** 预检嵌套违规项自行国际化并替换参数，不依赖最外层响应消息翻译。 */
    private HrAttPatchViolationVo violation(ServiceException exception) {
        return new HrAttPatchViolationVo(exception.getResultCode().getCode(), messageSource.getMessage(
                String.valueOf(exception.getResultCode().getCode()), exception.getArgs(), exception.getMessage(),
                UserLocaleContextHolder.getLocale()));
    }

    /**
     * 解析前端以字符串回传的节点ID（雪花 ID 超出 JS 安全整数范围）。
     *
     * @param nodeId     节点ID字符串
     * @param violations 违规项收集列表
     * @return 节点ID；解析失败时为空并记录违规
     */
    private Long parseNodeId(String nodeId, List<HrAttPatchViolationVo> violations) {
        if (StrUtil.isBlank(nodeId)) {
            violations.add(violation(HrErrorCode.HR_ATT_APPLY_PARAM_REQUIRED));
            return null;
        }
        try {
            return Long.valueOf(nodeId.trim());
        } catch (NumberFormatException ex) {
            violations.add(violation(HrErrorCode.HR_ATT_PATCH_DETAIL_INVALID));
            return null;
        }
    }
}
