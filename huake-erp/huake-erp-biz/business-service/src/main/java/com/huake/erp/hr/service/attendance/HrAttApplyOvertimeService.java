package com.huake.erp.hr.service.attendance;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.attendance.HrAttApplyMapper;
import com.huake.erp.hr.dao.attendance.HrAttOvertimeMapper;
import com.huake.erp.hr.dao.attendance.HrAttOvertimeRuleMapper;
import com.huake.erp.hr.entity.attendance.HrAttApply;
import com.huake.erp.hr.entity.attendance.HrAttDayNode;
import com.huake.erp.hr.entity.attendance.HrAttDayResult;
import com.huake.erp.hr.entity.attendance.HrAttLeaveType;
import com.huake.erp.hr.entity.attendance.HrAttOvertime;
import com.huake.erp.hr.entity.attendance.HrAttOvertimeDateRule;
import com.huake.erp.hr.entity.attendance.HrAttOvertimeQuota;
import com.huake.erp.hr.entity.attendance.HrAttOvertimeRest;
import com.huake.erp.hr.entity.attendance.HrAttOvertimeRule;
import com.huake.erp.hr.entity.attendance.HrAttShift;
import com.huake.erp.hr.entity.attendance.HrAttShiftRest;
import com.huake.erp.hr.entity.attendance.HrAttShiftSegment;
import com.huake.erp.hr.enums.attendance.HrAttApplyTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttBusinessStatusEnum;
import com.huake.erp.hr.enums.attendance.HrAttOvertimeCalcTypeEnum;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;
import com.huake.erp.hr.service.attendance.internal.model.HrAttDayCalcInput;
import com.huake.erp.hr.vo.dto.attendance.HrAttDayRuleVo;
import com.huake.erp.hr.vo.dto.attendance.HrAttOvertimeEvaluationDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttOvertimeSettlementDayDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttOvertimeSettlementSnapshotDto;
import com.huake.erp.hr.vo.req.attendance.HrAttOvertimePreviewReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttOvertimePreviewRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttScopeOwnerVo;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 加班申请规则评估与固化服务。
 *
 * <p>新建加班申请时按"唯一规则 → 日期类型 → 允许时段 → 时长 → 额度 → 补偿"链路执行：
 * 试算接口供 APP 选择时间后带出只读字段；提交链路以同一套评估结果权威固化差异表快照。
 * 评估按业务日（UTC+8）逐日进行：工作日按班次切上班前/班内休息/下班后三段候选并应用起算偏移，
 * 休息日与节假日整日候选；随后扣除加班规则固定休息、执行分段与单日最小值、按规则取整。</p>
 *
 * @author xiaokang
 * @since 2026-09-30
 */
@Slf4j
@Service
public class HrAttApplyOvertimeService {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");

    /**
     * 提交窗口按既有精确时刻判定，提示中的时间统一使用北京时间。
     */
    private static final DateTimeFormatter SUBMIT_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /**
     * 申请时长步长：0.5 小时（30 分钟）。
     */
    private static final int STEP_MINUTES = 30;

    /**
     * 逐日评估的日期数上限，防御脏数据导致的超长区间。
     */
    private static final long MAX_EVALUATE_DAYS = 366;

    /**
     * 加班候选分段类型：0整日 1上班前 2班内休息 3下班后。
     */
    private static final int SEGMENT_FULL_DAY = 0;
    private static final int SEGMENT_BEFORE_WORK = 1;
    private static final int SEGMENT_REST = 2;
    private static final int SEGMENT_AFTER_WORK = 3;

    private static final int SETTLE_OVERTIME_PAY = 1;
    private static final int SETTLE_COMP_LEAVE = 2;
    private static final int SETTLE_EMPLOYEE_CHOICE = 3;

    /**
     * 额度规则快照结构版本号，写入快照的 {@code _v} 字段。
     *
     * <p>用途：将来额度规则新增字段时递增本版本号，读侧据此判断快照结构；
     * 读侧只解析已知字段、忽略未知字段，因此高版本快照被低版本代码读取时不会报错，
     * 新增字段也不会导致历史快照反序列化失败。</p>
     */
    private static final int QUOTA_SNAPSHOT_VERSION = 1;

    /**
     * 快照结构版本号在 JSON 中的键名（下划线开头，与 PRD 摘要口径一致）。
     */
    private static final String QUOTA_SNAPSHOT_VERSION_KEY = "_v";

    /**
     * 快照中额度规则明细数组的键名。
     */
    private static final String QUOTA_SNAPSHOT_QUOTAS_KEY = "quotas";

    @Resource
    private HrAttOvertimeEligibilityService overtimeEligibilityService;
    @Resource
    private HrAttDayConfigService dayConfigService;
    @Resource
    private HrAttDayRuleService hrAttDayRuleService;
    @Resource
    private HrAttOvertimeDateRuleService hrAttOvertimeDateRuleService;
    @Resource
    private HrAttOvertimeRestService hrAttOvertimeRestService;
    @Resource
    private HrAttOvertimeQuotaService hrAttOvertimeQuotaService;
    @Resource
    private HrAttShiftSegmentService hrAttShiftSegmentService;
    @Resource
    private HrAttShiftRestService hrAttShiftRestService;
    @Resource
    private HrAttOvertimeMapper hrAttOvertimeMapper;
    @Resource
    private HrAttOvertimeRuleMapper hrAttOvertimeRuleMapper;
    @Resource
    private HrAttLeaveTypeService leaveTypeService;
    @Resource
    private HrAttBalanceUseTransferService useTransferService;
    @Resource
    private HrAttLeaveBalanceService leaveBalanceService;
    @Resource
    private HrAttApplyMapper applyMapper;

    /**
     * 加班试算：按当前唯一规则评估所选时段，返回加班类型、时长与补偿口径。
     * 规则不允许、时段不可加班、跨度超限或额度不可申请时直接抛出对应错误码。
     *
     * @param reqVo 试算参数
     * @return 试算结果
     */
    public BaseResult<HrAttOvertimePreviewRespVo> preview(HrAttOvertimePreviewReqVo reqVo) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        validateStep(reqVo.getStartTime(), reqVo.getEndTime());
        checkWorkTimeConflict(user.getOrgId(), user.getUserId(), reqVo.getStartTime(), reqVo.getEndTime());
        HrAttOvertimeRule rule = overtimeEligibilityService.resolveRule(
                user.getTenantId(), user.getOrgId(), user.getUserId(), reqVo.getDeptId());
        var context = dayConfigService.loadForApplication(user.getOrgId(), user.getUserId(), reqVo.getStartTime());
        HrAttScopeOwnerVo owner = context.getOwner();
        HrAttOvertimeEvaluationDto evaluation = evaluate(owner, rule, user.getOrgId(),
                reqVo.getStartTime(), reqVo.getEndTime(), reqVo.getSettleType(), false);
        // 自然时差仅供回显；新提交的额度增量与逐日有效分钟一致。
        int durationMinutes = (int) Duration.between(toZone(reqVo.getStartTime()), toZone(reqVo.getEndTime())).toMinutes();
        // 试算看的是"此刻若提交会怎样"，因此取当前规则的额度规则；提交后由快照固化，不再随规则变更漂移
        hrAttOvertimeQuotaService.applyToSettlement(user.getOrgId(), user.getUserId(), null,
                hrAttOvertimeQuotaService.listByRuleId(rule.getId(), user.getOrgId()), evaluation.getSettlementSnapshot());
        evaluation.setValidMinutes(HrAttOvertimeSettlementSupport.validMinutes(evaluation.getSettlementSnapshot()));
        return BaseResult.ofSuccess(buildPreview(rule, evaluation, context.getGroupVersionId(),
                durationMinutes));
    }

    /**
     * 保存加班草稿时的跨度预校验。
     *
     * <p>跨度上限只由当前加班规则的 {@code maxSpanDays}/{@code maxSpanHours} 决定，与余额、冲突
     * 和日期类型无关，因此草稿阶段即可判定。规则未配置或不唯一属于环境问题而非草稿内容问题，
     * 此时不阻断草稿保存，留待提交阶段的权威校验给出明确提示。</p>
     *
     * @param startTime 开始时间
     * @param endTime   结束时间
     * @param deptId    申请部门（用于规则范围匹配）
     */
    public void checkSpanForDraft(Date startTime, Date endTime, Long deptId) {
        if (startTime == null || endTime == null) {
            return;
        }
        HrAttOvertimeRule rule;
        try {
            SimpleUserInfo user = SecurityUtil.getSimpleUser();
            rule = overtimeEligibilityService.resolveRule(user.getTenantId(), user.getOrgId(),
                    user.getUserId(), deptId);
        } catch (ServiceException ex) {
            return;
        }
        if (rule == null) {
            return;
        }
        checkSpan(rule, startTime, endTime);
    }

    /**
     * 提交前规则校验与快照固化：按 PRD 校验链顺序执行并权威覆盖差异表规则字段。
     * 时间互斥与额度预检由提交流程在冲突校验之后调用 {@link #checkQuotaForSubmit} 执行；
     * 调用方负责持久化固化结果。
     *
     * @param apply    申请主表快照
     * @param overtime 加班差异记录（提交后字段被固化覆盖）
     */
    public void prepareForSubmit(HrAttApply apply, HrAttOvertime overtime) {
        validateStep(apply.getStartTime(), apply.getEndTime());
        HrAttScopeOwnerVo owner = dayConfigService.loadForApplication(
                apply.getOrgId(), apply.getUserId(), apply.getStartTime()).getOwner();
        HrAttOvertimeRule rule = overtimeEligibilityService.resolveRule(
                apply.getTenantId(), apply.getOrgId(), apply.getUserId(), apply.getDeptId());
        checkSpan(rule, apply.getStartTime(), apply.getEndTime());
        checkSubmitWindow(rule, apply.getStartTime(), apply.getEndTime());
        checkWorkTimeConflict(apply.getOrgId(), apply.getUserId(), apply.getStartTime(), apply.getEndTime());
        HrAttOvertimeEvaluationDto evaluation = evaluate(owner, rule, apply.getOrgId(),
                apply.getStartTime(), apply.getEndTime(), overtime.getSettleType(), true);
        // 提交时权威固化：加班类型、规则、计算方式、天数折算与补偿全部以当前规则为准
        if (evaluation.getDayHours() == null || evaluation.getDayHours().signum() <= 0) {
            throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_RULE_DAY_HOURS_INVALID);
        }
        overtime.setOvertimeDateType(evaluation.getDateType());
        overtime.setOvertimeRuleId(rule.getId());
        overtime.setCalcType(evaluation.getCalcType());
        HrAttOvertimeSettlementSnapshotDto snapshot = evaluation.getSettlementSnapshot();
        overtime.setDurationText(HrAttOvertimeSettlementSupport.durationText(snapshot));
        overtime.setValidMinutes(HrAttOvertimeSettlementSupport.validMinutes(snapshot));
        // 混合日期不能以开始日的单位、目标或比例代替整单，逐日快照是发放依据。
        overtime.setDayMinutes(HrAttOvertimeSettlementSupport.commonDayMinutes(snapshot));
        overtime.setSettleType(HrAttOvertimeSettlementSupport.commonSettleType(snapshot));
        overtime.setCompLeaveTypeId(HrAttOvertimeSettlementSupport.commonCompLeaveTypeId(snapshot));
        overtime.setCompRatio(HrAttOvertimeSettlementSupport.commonCompRatio(snapshot));
        overtime.setSettlementSnapshot(JSON.toJSONString(snapshot));
        overtime.setQuotaSnapshot(buildQuotaSnapshot(rule, apply.getOrgId()));
    }

    /**
     * 尽力生成加班草稿时长文案，不固化提交规则快照或执行提交窗口、额度校验。
     *
     * @param apply    公共申请草稿
     * @param overtime 加班明细
     */
    public void prepareDraftDurationText(HrAttApply apply, HrAttOvertime overtime) {
        overtime.setDurationText(null);
        if (apply.getStartTime() == null || apply.getEndTime() == null
                || !apply.getEndTime().after(apply.getStartTime())) {
            return;
        }
        try {
            SimpleUserInfo user = SecurityUtil.getSimpleUser();
            HrAttOvertimeRule rule = overtimeEligibilityService.resolveRule(user.getTenantId(), user.getOrgId(),
                    user.getUserId(), apply.getDeptId());
            HrAttScopeOwnerVo owner = dayConfigService.loadForApplication(
                    apply.getOrgId(), apply.getUserId(), apply.getStartTime()).getOwner();
            overtime.setDurationText(HrAttOvertimeSettlementSupport.durationText(evaluate(owner, rule, apply.getOrgId(),
                    apply.getStartTime(), apply.getEndTime(), overtime.getSettleType(), false).getSettlementSnapshot()));
        } catch (ServiceException ex) {
            // 草稿时长只用于摘要预览；缺规则、班次或不允许时段由提交阶段给出权威错误。
            log.debug("加班草稿时长暂不可计算，applyId={}", apply.getId(), ex);
        }
    }

    /**
     * 构建额度规则快照 JSON：把提交时胜出规则下的全部额度规则逐条固化。
     *
     * <p>结构示例：{@code {"_v":1,"ruleId":123,"quotas":[{"id":1,"dateType":"1,2","period":2,
     * "limitHours":10.0,"overHandle":2}]}}。字段覆盖 {@code HrAttOvertimeQuota} 的全部业务列，
     * 其中 {@code id} 仅用于日志定位与排障，不参与额度判定。</p>
     *
     * <p>只固化业务列，不写入 create_by/create_time/org_id/tenant_id 等审计列：
     * 快照的时点属性由 {@code _v} 之外的申请提交时间体现，审计列对额度判定无意义。</p>
     *
     * <p>规则未配置额度时快照仍会写入（quotas 为空数组），而不是留空——否则读侧无法区分
     * 「提交时确实无额度规则」与「历史数据未回填」，会把前者错误地降级为回表查询。</p>
     *
     * @param rule  提交时胜出的加班规则
     * @param orgId 组织ID
     * @return 快照 JSON 文本
     */
    private String buildQuotaSnapshot(HrAttOvertimeRule rule, Long orgId) {
        List<Map<String, Object>> quotaItems = hrAttOvertimeQuotaService.listByRuleId(rule.getId(), orgId).stream()
                .map(this::quotaSnapshotItem)
                .toList();
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put(QUOTA_SNAPSHOT_VERSION_KEY, QUOTA_SNAPSHOT_VERSION);
        snapshot.put("ruleId", rule.getId());
        snapshot.put(QUOTA_SNAPSHOT_QUOTAS_KEY, quotaItems);
        return JSONUtil.toJsonStr(snapshot);
    }

    /**
     * 单条额度规则的快照项：字段名与 {@code HrAttOvertimeQuota} 业务列一致，便于人工排查与将来加字段。
     */
    private Map<String, Object> quotaSnapshotItem(HrAttOvertimeQuota quota) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("id", quota.getId());
        item.put("dateType", quota.getDateType());
        item.put("period", quota.getPeriod());
        item.put("limitHours", quota.getLimitHours());
        item.put("overHandle", quota.getOverHandle());
        return item;
    }

    /**
     * 额度预检（提交链路，位于时间互斥之后）：按提交时固化的规则与加班类型，
     * 累计同周期同日期类型的审批中和已通过申请；超出不计入时截断并重算调休，
     * 员工不可申请时阻断，管理员提示时保留全量。非加班类型直接返回。
     *
     * <p>额度规则的取值来源分两档（PRD 3.5.6「后续修改或删除规则不得回算」）：
     * 有快照时只读快照、不回表，使规则被改后历史单据不被新规则回算、规则被删后校验不失效；
     * 额度快照缺失时回表取得规则；已提交单据不会再次进入本方法重算。</p>
     *
     * @param apply 提交中的申请（加班类型与额度快照已固化）
     */
    public void checkQuotaForSubmit(HrAttApply apply) {
        if (!Objects.equals(apply.getApplyType(), HrAttApplyTypeEnum.OVERTIME.getCode())) {
            return;
        }
        HrAttOvertime overtime = hrAttOvertimeMapper.selectOne(new LambdaQueryWrapper<HrAttOvertime>()
                .eq(HrAttOvertime::getApplyId, apply.getId())
                .eq(HrAttOvertime::getOrgId, apply.getOrgId())
                .last("LIMIT 1"));
        if (overtime == null || overtime.getOvertimeDateType() == null
                || (overtime.getOvertimeRuleId() == null && overtime.getQuotaSnapshot() == null)) {
            // 防御：规则快照缺失时跳过额度预检，不阻断提交（prepareForSubmit 正常必已固化）
            log.warn("加班额度预检跳过：规则快照缺失，applyId={}", apply.getId());
            return;
        }
        // 快照优先：额度规则只认提交时固化的内容，规则后续被改或被删都不影响本单
        List<HrAttOvertimeQuota> quotas = readQuotaSnapshot(overtime, apply);
        if (quotas == null) {
            quotas = listQuotasByRuleIdForSubmit(apply, overtime);
        }
        if (quotas == null) {
            return;
        }
        HrAttOvertimeSettlementSnapshotDto snapshot = HrAttOvertimeSettlementSupport.read(overtime.getSettlementSnapshot());
        if (snapshot == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_RULE_INVALID);
        }
        hrAttOvertimeQuotaService.applyToSettlement(apply.getOrgId(), apply.getUserId(), apply.getId(), quotas, snapshot);
        // 额度截断必须在同一提交事务内重新固化，审批发放只读这份最终分钟快照。
        overtime.setValidMinutes(HrAttOvertimeSettlementSupport.validMinutes(snapshot));
        overtime.setDurationText(HrAttOvertimeSettlementSupport.durationText(snapshot));
        overtime.setSettlementSnapshot(JSON.toJSONString(snapshot));
        hrAttOvertimeMapper.updateById(overtime);
    }

    /**
     * 读取加班记录上的额度规则快照。
     *
     * <p>「有快照」的判定：字段非 null、非空白且能解析出 {@code _v} 与 {@code quotas} 结构。
     * 存量单据该字段为空（按 M3 不回填），返回 null 表示无快照，由调用方降级回表。</p>
     *
     * <p>解析失败（脏数据 / 人工改列）同样返回 null 降级回表，而不是让提交失败：
     * 额度预检只是防超额的辅助校验，因快照脏数据阻断员工提交属本末倒置。</p>
     *
     * @return 快照内的额度规则；无快照或快照不可解析时返回 null
     */
    private List<HrAttOvertimeQuota> readQuotaSnapshot(HrAttOvertime overtime, HrAttApply apply) {
        String snapshotJson = overtime.getQuotaSnapshot();
        if (snapshotJson == null || snapshotJson.isBlank()) {
            return null;
        }
        try {
            JSONObject snapshot = JSONUtil.parseObj(snapshotJson);
            // 快照结构版本仅用于后续演进判断，当前版本按已知字段解析即可，未知字段一律忽略
            Integer version = snapshot.getInt(QUOTA_SNAPSHOT_VERSION_KEY);
            JSONArray quotaArray = snapshot.getJSONArray(QUOTA_SNAPSHOT_QUOTAS_KEY);
            if (quotaArray == null) {
                log.warn("加班额度预检降级回表：快照缺少 quotas 节点，applyId={}，version={}", apply.getId(), version);
                return null;
            }
            return JSONUtil.toList(quotaArray.toString(), HrAttOvertimeQuota.class).stream()
                    .filter(quota -> StrUtil.isNotBlank(quota.getDateType()))
                    .toList();
        } catch (Exception e) {
            log.warn("加班额度预检降级回表：快照解析失败，applyId={}", apply.getId(), e);
            return null;
        }
    }

    /** 按提交时固化的额度重新校验实际分钟，保留原预计值及冻结的规则。 */
    private int settleActualMinutes(HrAttApply apply, HrAttOvertime overtime,
                                    HrAttOvertimeSettlementDayDto day, int minutes) {
        List<HrAttOvertimeQuota> quotas = readQuotaSnapshot(overtime, apply);
        if (quotas == null) {
            quotas = listQuotasByRuleIdForSubmit(apply, overtime);
        }
        if (quotas == null || quotas.isEmpty() || minutes == 0) {
            return minutes;
        }
        HrAttOvertimeSettlementDayDto actual = BeanUtil.copyProperties(day, HrAttOvertimeSettlementDayDto.class);
        actual.setValidMinutes(minutes);
        hrAttOvertimeQuotaService.applyToActualSettlement(apply.getOrgId(), apply.getUserId(), apply.getId(), quotas, actual);
        return actual.getValidMinutes();
    }

    /**
     * 按实际打卡分钟兑现的加班日期：休息日、节假日的非申请时长口径，以及提交时已固化可计区间的工作日交集加班。
     * 上线前已按申请时长发放的工作日历史单据没有可计区间，不追溯倒扣。
     */
    static boolean usesActualSettlement(HrAttOvertime overtime, HrAttOvertimeSettlementDayDto day) {
        Integer dateType = day == null ? null : day.getDateType();
        if (HrAttOvertimeCalcTypeEnum.APPLY.getCode().equals(
                HrAttDayNodeCoverComposer.overtimeCalcType(overtime, day, dateType))) {
            return false;
        }
        if (Integer.valueOf(2).equals(dateType) || Integer.valueOf(3).equals(dateType)) {
            return true;
        }
        return Integer.valueOf(1).equals(dateType) && day.getEligiblePunchRanges() != null;
    }

    /**
     * 按打卡结算日的应发调休分钟：已落账取实际分钟；未落账时工作日先按申请分钟预发，
     * 待日结按差额回扣，休息日、节假日待实际分钟落账后发放。
     */
    static int payableCompMinutes(HrAttOvertime overtime, HrAttOvertimeSettlementDayDto day) {
        if (!usesActualSettlement(overtime, day)) {
            return day.getCompMinutes();
        }
        if (day.getActualMinutes() == null) {
            return Integer.valueOf(1).equals(day.getDateType()) ? day.getCompMinutes() : 0;
        }
        return HrAttOvertimeSettlementSupport.compensationMinutes(day.getActualMinutes(), day.getDurationUnit(),
                day.getDayMinutes(), day.getCompRatio(), day.getCompUnitMinutes());
    }

    /** 在日结果写入事务中按实际分钟结算，记录同一业务日的最终额度及调休差额。 */
    void settlePunchOvertime(HrAttDayCalcInput input, HrAttDayResult result, List<HrAttDayNode> nodes) {
        if (result.getActualAttendanceFlag() == null) {
            return;
        }
        if (HrAttDayNodeCoverComposer.requiresOvertimeNodes(input.getContext())) {
            HrAttApply selected = HrAttDayNodeCoverComposer.overtimeApply(input);
            if (selected != null) {
                settlePunchOvertime(input, result, nodes, selected);
            }
            return;
        }
        // 工作日的每张获批加班单各自与当天上下班卡取交集，逐单结算。
        input.getOvertimes().stream().map(HrAttOvertime::getApplyId).distinct()
                .map(applyId -> input.getApplies().stream()
                        .filter(apply -> Objects.equals(apply.getId(), applyId)).findFirst().orElse(null))
                .filter(Objects::nonNull)
                .forEach(apply -> settlePunchOvertime(input, result, nodes, apply));
    }

    /**
     * 单张加班单的日结：落账实际分钟并按差额兑现调休。
     * 当日卡未打齐且业务日未结束时不提前结算。
     */
    private void settlePunchOvertime(HrAttDayCalcInput input, HrAttDayResult result,
                                     List<HrAttDayNode> nodes, HrAttApply apply) {
        boolean overtimeDay = HrAttDayNodeCoverComposer.requiresOvertimeNodes(input.getContext());
        if (!overtimeDay && !HrAttDayCalculator.hasShiftNodes(nodes)) {
            // 工作日无正常班次节点时无卡可查，沿用申请时长，不产生实际结算。
            return;
        }
        HrAttOvertime overtime = input.getOvertimes().stream()
                .filter(item -> Objects.equals(item.getApplyId(), apply.getId())).findFirst().orElse(null);
        if (overtime == null) {
            return;
        }
        LocalDate date = HrAttBusinessDate.of(result.getAttendanceDate());
        String businessDate = date.toString();
        HrAttOvertimeSettlementDayDto originalDay = settlementDay(overtime, businessDate);
        if (originalDay == null || !usesActualSettlement(overtime, originalDay)) {
            return;
        }
        if (originalDay.getActualMinutes() == null && !punchesSettled(nodes, overtimeDay)
                && new Date().before(HrAttBusinessDate.startOfNextDay(date))) {
            return;
        }
        int measured = HrAttDayCalculator.overtimeMinutes(input, nodes, apply);
        if (originalDay.getActualMinutes() != null && Objects.equals(originalDay.getMeasuredMinutes(), measured)) {
            applyActualOvertime(result, measured, originalDay.getActualMinutes(), overtimeDay);
            return;
        }
        // 与提交预占共用员工行锁，不允许多个业务日并发使用同一份额度。
        useTransferService.lockOwner(apply.getOrgId(), apply.getUserId());
        HrAttApply currentApply = applyMapper.selectById(apply.getId());
        if (currentApply == null || !HrAttBusinessStatusEnum.APPROVED.getCode().equals(currentApply.getBusinessStatus())) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONTEXT_CHANGED);
        }
        overtime = hrAttOvertimeMapper.selectOne(new LambdaQueryWrapper<HrAttOvertime>()
                .eq(HrAttOvertime::getOrgId, apply.getOrgId()).eq(HrAttOvertime::getApplyId, apply.getId())
                .last("FOR UPDATE"));
        HrAttOvertimeSettlementSnapshotDto snapshot = HrAttOvertimeSettlementSupport.read(overtime.getSettlementSnapshot());
        HrAttOvertimeSettlementDayDto day = snapshot.getDays().stream()
                .filter(item -> businessDate.equals(item.getBizDate())).findFirst().orElseThrow();
        int actual = settleActualMinutes(currentApply, overtime, day, measured);
        boolean amountChanged = !Objects.equals(actual, day.getActualMinutes());
        day.setMeasuredMinutes(measured);
        day.setActualMinutes(actual);
        overtime.setSettlementSnapshot(JSON.toJSONString(snapshot));
        if (amountChanged && Integer.valueOf(2).equals(day.getSettleType())) {
            // 工作日审批时已按申请分钟预发，这里按实际分钟回扣差额；无法回扣的部分记异常差额。
            int pendingDeduct = leaveBalanceService.grantForOvertimeComp(currentApply, overtime);
            if (pendingDeduct > 0) {
                day.setPendingDeductMinutes(pendingDeduct);
                overtime.setSettlementSnapshot(JSON.toJSONString(snapshot));
            }
        }
        if (hrAttOvertimeMapper.updateById(overtime) != 1) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_VERSION_CONFLICT);
        }
        applyActualOvertime(result, measured, actual, overtimeDay);
    }

    /**
     * 当日打卡是否足以定稿实际加班：休息日、节假日须加班上下班卡打齐，工作日须正常班次上下班卡打齐。
     */
    private static boolean punchesSettled(List<HrAttDayNode> nodes, boolean overtimeDay) {
        if (!overtimeDay) {
            return HrAttDayCalculator.workdayPunchTime(nodes, 1) != null
                    && HrAttDayCalculator.workdayPunchTime(nodes, 2) != null;
        }
        Set<Integer> punchedDirections = nodes.stream().filter(HrAttDayNodeComposer::isUnscheduledOvertime)
                .filter(HrAttDayCalculator::hasAttendancePunch).map(HrAttDayNode::getNodeDirection)
                .collect(Collectors.toSet());
        return !nodes.stream().anyMatch(HrAttPunchFactMatcher::requiresPunch) || punchedDirections.containsAll(Set.of(1, 2));
    }

    /**
     * 日结果的加班分钟按本单结算差额回写。
     * 休息日、节假日的出勤分钟与出勤标记使用同一结算值；工作日出勤仍按正常班次计算，不受加班结算影响。
     */
    private void applyActualOvertime(HrAttDayResult result, int measured, int actual, boolean overtimeDay) {
        if (!overtimeDay) {
            result.setOvertimeMinutes(result.getOvertimeMinutes() - measured + actual);
            return;
        }
        result.setOvertimeMinutes(actual);
        result.setAttendanceMinutes(actual);
        result.setActualAttendanceFlag(actual > 0 ? 1 : 0);
    }

    private HrAttOvertimeSettlementDayDto settlementDay(HrAttOvertime overtime, String businessDate) {
        HrAttOvertimeSettlementSnapshotDto snapshot = HrAttOvertimeSettlementSupport.read(overtime.getSettlementSnapshot());
        return snapshot == null ? null : snapshot.getDays().stream()
                .filter(day -> businessDate.equals(day.getBizDate())).findFirst().orElse(null);
    }

    /**
     * 无快照时的降级读取：按 {@code overtime_rule_id} 回表查规则再查其额度规则。
     *
     * <p>这是改动前的原有行为，保留用于存量单据——这些行的快照按 M3 明确不回填
     * （用今天的规则去填历史，恰恰是 PRD 禁止的"用当前规则反向解释历史"）。</p>
     *
     * @return 规则与额度规则；规则不存在时返回 null 表示跳过校验
     */
    private List<HrAttOvertimeQuota> listQuotasByRuleIdForSubmit(HrAttApply apply, HrAttOvertime overtime) {
        if (overtime.getOvertimeRuleId() == null) {
            log.warn("加班额度预检跳过：加班规则ID缺失，applyId={}", apply.getId());
            return null;
        }
        HrAttOvertimeRule rule = hrAttOvertimeRuleMapper.selectById(overtime.getOvertimeRuleId());
        if (rule == null) {
            log.warn("加班额度预检跳过：加班规则不存在，applyId={}，ruleId={}", apply.getId(), overtime.getOvertimeRuleId());
            return null;
        }
        return hrAttOvertimeQuotaService.listByRuleId(rule.getId(), apply.getOrgId());
    }

    /**
     * 逐日评估加班区间：先唯一规则与日期类型允许性，再按日计算候选分段、扣除固定休息、
     * 执行分段与单日最小值并按规则取整，返回全区间有效时长与开始日固化口径。
     */
    private HrAttOvertimeEvaluationDto evaluate(HrAttScopeOwnerVo owner, HrAttOvertimeRule rule, Long orgId,
                                                Date startTime, Date endTime, Integer choice, boolean requireChoice) {
        if (owner == null) {
            throw new ServiceException(HrErrorCode.HR_USER_WITHOUT_EMPLOYEE_STATUS_INVALID);
        }
        List<HrAttOvertimeDateRule> dateRules = hrAttOvertimeDateRuleService.listByRuleId(rule.getId(), orgId);
        Map<Integer, HrAttOvertimeDateRule> dateRuleByType = dateRules.stream()
                .filter(item -> item.getDateType() != null)
                .collect(Collectors.toMap(HrAttOvertimeDateRule::getDateType, item -> item, (first, second) -> first));
        // 固定休息是候选时长的额外扣除入口，仅在规则配置为固定休息时段时装载
        Map<Long, List<HrAttOvertimeRest>> restByDateRule = dateRules.stream()
                .filter(item -> Integer.valueOf(2).equals(item.getRestDeductType()))
                .collect(Collectors.toMap(HrAttOvertimeDateRule::getId,
                        item -> hrAttOvertimeRestService.listByDateRuleId(item.getId(), orgId),
                        (first, second) -> first));

        LocalDateTime rangeStart = toZone(startTime);
        LocalDateTime rangeEnd = toZone(endTime);
        LocalDate startDate = rangeStart.toLocalDate();
        LocalDate endDate = rangeEnd.toLocalDate();
        if (ChronoUnit.DAYS.between(startDate, endDate) >= MAX_EVALUATE_DAYS) {
            throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_EVALUATION_RANGE_EXCEEDED, MAX_EVALUATE_DAYS);
        }

        List<Date> businessDates = startDate.datesUntil(endDate.plusDays(1))
                .map(day -> Date.from(day.atStartOfDay(BUSINESS_ZONE).toInstant())).toList();
        Map<Date, HrAttDayRuleVo> dayRules = hrAttDayRuleService.resolveApplicationUserBatch(orgId, owner.getUserId(), businessDates);
        int startDateType = 0;
        HrAttOvertimeDateRule startDateRule = null;
        Integer startDateCalcType = null;
        // 免打卡人员没有打卡可取交集，逐日计算方式降级为按申请时长；只在提交固化处判定一次。
        boolean noAttendance = !Boolean.TRUE.equals(owner.getNeedPunch());
        int totalValidMinutes = 0;
        // 某日归零不阻断其他有效日期；仅整单无有效时长时返回首个日期的具体原因。
        List<ServiceException> zeroDurationReasons = new ArrayList<>();
        boolean employeeChoice = false;
        HrAttOvertimeSettlementSnapshotDto snapshot = new HrAttOvertimeSettlementSnapshotDto();
        Map<Long, HrAttLeaveType> compLeaveTypes = new LinkedHashMap<>();
        for (LocalDate day = startDate; !day.isAfter(endDate); day = day.plusDays(1)) {
            LocalDateTime portionStart = max(rangeStart, day.atStartOfDay());
            LocalDateTime portionEnd = min(rangeEnd, day.plusDays(1).atStartOfDay());
            if (!portionEnd.isAfter(portionStart)) {
                continue;
            }
            HrAttDayRuleVo dayRuleVo = dayRules.get(Date.from(day.atStartOfDay(BUSINESS_ZONE).toInstant()));
            if (dayRuleVo == null || dayRuleVo.getDateType() == null) {
                throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_DAY_RULE_MISSING, day.toString());
            }
            int dateType = dayRuleVo.getDateType();
            HrAttOvertimeDateRule dateRule = dateRuleByType.get(dateType);
            if (dateRule == null) {
                throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_DATE_RULE_MISSING, day.toString());
            }
            if (!Integer.valueOf(1).equals(dateRule.getAllowFlag())) {
                // 日期与类型一起提示，跨日期申请也能定位被禁止的那一天。
                throw new ServiceException(
                        switch (dateType) {
                            case 1 -> HrErrorCode.HR_ATT_OVERTIME_WORKDAY_NOT_ALLOWED;
                            case 2 -> HrErrorCode.HR_ATT_OVERTIME_RESTDAY_NOT_ALLOWED;
                            case 3 -> HrErrorCode.HR_ATT_OVERTIME_HOLIDAY_NOT_ALLOWED;
                            default -> HrErrorCode.HR_ATT_OVERTIME_DAY_RULE_MISSING;
                        }, day.toString());
            }
            if (day.equals(startDate)) {
                startDateType = dateType;
                startDateRule = dateRule;
            }
            Integer calcType = noAttendance ? HrAttOvertimeCalcTypeEnum.APPLY.getCode() : dateRule.getCalcType();
            if (dateType == 1 && Objects.equals(calcType, HrAttOvertimeCalcTypeEnum.PUNCH.getCode())) {
                throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_DATE_PUNCH_ONLY, day.toString());
            }
            Map<Integer, List<LocalDateTime[]>> segments = new LinkedHashMap<>();
            boolean workdayWithShift = Objects.equals(dateType, 1) && dayRuleVo.getShift() != null;
            boolean workdayHandled = workdayWithShift
                    && fillWorkdaySegments(segments, dayRuleVo.getShift(), orgId, dateRule,
                    portionStart, portionEnd);
            if (!workdayHandled) {
                // 休息日、节假日整日候选；工作日无班次或班次无时段明细时同样按整日允许（TDD 裁决点）；
                // 工作日有班次但三段全部未启用时不走整日兜底，该日有效时长为 0
                List<LocalDateTime[]> fullDayPieces = new ArrayList<>();
                fullDayPieces.add(new LocalDateTime[]{portionStart, portionEnd});
                segments.put(SEGMENT_FULL_DAY, fullDayPieces);
            }
            List<HrAttOvertimeRest> fixedRests = restByDateRule.get(dateRule.getId());
            LocalDate finalDay = day;
            List<LocalDateTime[]> windows = fixedRests == null ? List.of() : fixedRests.stream()
                    .filter(rest -> rest.getStartTime() != null && rest.getEndTime() != null)
                    .map(rest -> anchorWindow(finalDay, rest.getStartTime(), rest.getEndTime(), rest.getEndNextDayFlag()))
                    .toList();
            if (!windows.isEmpty()) {
                segments.replaceAll((type, pieces) -> subtractWindows(pieces, windows));
            }
            employeeChoice |= Objects.equals(dateRule.getSettleType(), SETTLE_EMPLOYEE_CHOICE);
            int validMinutes = evaluateDayValid(segments, dateRule, day, zeroDurationReasons);
            totalValidMinutes = Math.addExact(totalValidMinutes, validMinutes);
            HrAttOvertimeSettlementDayDto settlement = settlementDay(day, dateRule, calcType, validMinutes, choice,
                    requireChoice, orgId, compLeaveTypes);
            if (!HrAttOvertimeCalcTypeEnum.APPLY.getCode().equals(dateRule.getCalcType())) {
                // 固化扣休后的可计区间，打卡重算使用申请提交时的规则；
                // 工作日含上班前、班内休息、下班后各段，休息日、节假日为整日候选。
                List<List<LocalDateTime[]>> candidatePieces = new ArrayList<>();
                if (dateType == 1) {
                    candidatePieces.addAll(segments.values());
                } else {
                    candidatePieces.add(segments.get(SEGMENT_FULL_DAY));
                }
                List<Date[]> eligible = new ArrayList<>();
                for (List<LocalDateTime[]> pieces : candidatePieces) {
                    for (LocalDateTime[] piece : pieces) {
                        eligible.add(new Date[]{HrAttBusinessDate.toDate(piece[0]), HrAttBusinessDate.toDate(piece[1])});
                    }
                }
                settlement.setEligiblePunchRanges(eligible);
                if (HrAttOvertimeCalcTypeEnum.PUNCH.getCode().equals(dateRule.getCalcType())) {
                    settlement.setPunchRestRanges(windows.stream()
                            .map(piece -> new Date[]{HrAttBusinessDate.toDate(piece[0]), HrAttBusinessDate.toDate(piece[1])})
                            .toList());
                }
                if (Integer.valueOf(1).equals(dateRule.getMinLimitFlag()) && dateRule.getMinTotalHours() != null) {
                    settlement.setPunchMinimumMinutes(dateRule.getMinTotalHours().multiply(BigDecimal.valueOf(60)).intValue());
                }
                settlement.setPunchRoundMode(dateRule.getRoundMode());
            }
            snapshot.getDays().add(settlement);
            if (day.equals(startDate)) {
                startDateCalcType = calcType;
            }
        }
        if (totalValidMinutes <= 0 && !zeroDurationReasons.isEmpty()) {
            throw zeroDurationReasons.get(0);
        }
        if (totalValidMinutes <= 0 || startDateRule == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_NO_EFFECTIVE_INTERVAL, startDate.toString());
        }
        HrAttOvertimeEvaluationDto evaluation = new HrAttOvertimeEvaluationDto();
        evaluation.setDateType(startDateType);
        evaluation.setDateRule(startDateRule);
        evaluation.setCalcType(startDateCalcType);
        evaluation.setDayHours(startDateRule.getDayHours());
        evaluation.setValidMinutes(totalValidMinutes);
        evaluation.setSettlementSnapshot(snapshot);
        evaluation.setEmployeeChoice(employeeChoice);
        return evaluation;
    }

    /**
     * 工作日按班次切分候选分段：上班前、班内休息与下班后三段，
     * 与申请区间求交后应用起算偏移（上班前 N 分钟/下班后 N 分钟不计加班，不延长允许时段）。
     *
     * @return true 表示班次存在时段明细、候选分段已按三段口径处理；false 表示班次无时段明细，由调用方按整日兜底
     */
    private boolean fillWorkdaySegments(Map<Integer, List<LocalDateTime[]>> segments, HrAttShift shift, Long orgId,
                                        HrAttOvertimeDateRule dateRule, LocalDateTime portionStart,
                                        LocalDateTime portionEnd) {
        List<HrAttShiftSegment> shiftSegments = hrAttShiftSegmentService.getBaseMapper().listByVersionIds(List.of(shift.getShiftVersionId()), orgId)
                .stream()
                .filter(segment -> segment.getOnTime() != null && segment.getOffTime() != null)
                .toList();
        if (shiftSegments.isEmpty()) {
            return false;
        }
        LocalDate day = portionStart.toLocalDate();
        LocalDateTime workStart = shiftSegments.stream()
                .map(segment -> day.atTime(toLocalTime(segment.getOnTime())))
                .min(LocalDateTime::compareTo).orElse(null);
        LocalDateTime workEnd = shiftSegments.stream()
                .map(segment -> day.plusDays(Objects.equals(segment.getOffNextDayFlag(), 1) ? 1 : 0)
                        .atTime(toLocalTime(segment.getOffTime())))
                .max(LocalDateTime::compareTo).orElse(null);
        if (workStart == null || workEnd == null) {
            return false;
        }
        if (Integer.valueOf(1).equals(dateRule.getAllowBeforeWorkFlag())) {
            // 起算偏移：上班前 N 分钟不计加班，有效终点 = 上班时刻 − N
            LocalDateTime beforeEnd = workStart.minusMinutes(
                    dateRule.getBeforeWorkIgnoreMinutes() == null ? 0 : dateRule.getBeforeWorkIgnoreMinutes());
            addPiece(segments, SEGMENT_BEFORE_WORK, portionStart, min(portionEnd, beforeEnd));
        }
        if (Integer.valueOf(1).equals(dateRule.getAllowAfterWorkFlag())) {
            // 起算偏移：下班后 N 分钟不计加班，有效起点 = 下班时刻 + N
            LocalDateTime afterStart = workEnd.plusMinutes(
                    dateRule.getAfterWorkIgnoreMinutes() == null ? 0 : dateRule.getAfterWorkIgnoreMinutes());
            addPiece(segments, SEGMENT_AFTER_WORK, max(portionStart, afterStart), portionEnd);
        }
        if (Integer.valueOf(1).equals(dateRule.getAllowRestSegmentFlag())) {
            List<HrAttShiftRest> shiftRests = hrAttShiftRestService.getBaseMapper().listByVersionIds(List.of(shift.getShiftVersionId()), orgId);
            for (HrAttShiftRest rest : shiftRests) {
                if (Objects.equals(rest.getCountWorkFlag(), 1)
                        || rest.getStartTime() == null || rest.getEndTime() == null) {
                    continue;
                }
                LocalDateTime[] window = anchorWindow(day, rest.getStartTime(), rest.getEndTime(),
                        rest.getEndNextDayFlag());
                addPiece(segments, SEGMENT_REST, max(portionStart, window[0]), min(portionEnd, window[1]));
            }
        }
        return true;
    }

    /**
     * 单日有效时长：分段最小值低于归零，保留段合计再判单日总最小值，最后按规则取整。
     */
    private int evaluateDayValid(Map<Integer, List<LocalDateTime[]>> segments, HrAttOvertimeDateRule dateRule,
                                 LocalDate bizDate, List<ServiceException> zeroDurationReasons) {
        Integer unit = dateRule.getDurationUnit() == null ? 3 : dateRule.getDurationUnit();
        if (!List.of(1, 3).contains(unit)) {
            throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_RULE_UNIT_INVALID);
        }
        int dayMinutes = ruleDayMinutes(dateRule);
        if (dateRule.getRoundMode() == null || dateRule.getRoundMode() < 1 || dateRule.getRoundMode() > 3) {
            throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_RULE_ROUND_MODE_INVALID);
        }
        if (segments.values().stream().mapToInt(this::pieceMinutes).sum() <= 0) {
            zeroDurationReasons.add(new ServiceException(HrErrorCode.HR_ATT_OVERTIME_NO_EFFECTIVE_INTERVAL,
                    bizDate.toString()));
            return 0;
        }
        boolean minLimit = Integer.valueOf(1).equals(dateRule.getMinLimitFlag());
        ServiceException segmentMinimumFailure = null;
        int dayValid = 0;
        for (Map.Entry<Integer, List<LocalDateTime[]>> entry : segments.entrySet()) {
            List<LocalDateTime[]> pieces = entry.getValue();
            if (minLimit) {
                BigDecimal minHours = segmentMinHours(dateRule, entry.getKey());
                if (minHours != null && pieceMinutes(pieces) < minHours.multiply(BigDecimal.valueOf(60)).intValue()) {
                    if (segmentMinimumFailure == null && pieceMinutes(pieces) > 0) {
                        segmentMinimumFailure = new ServiceException(
                                switch (entry.getKey()) {
                                    case SEGMENT_BEFORE_WORK -> HrErrorCode.HR_ATT_OVERTIME_BEFORE_WORK_MIN_NOT_MET;
                                    case SEGMENT_REST -> HrErrorCode.HR_ATT_OVERTIME_REST_MIN_NOT_MET;
                                    default -> HrErrorCode.HR_ATT_OVERTIME_AFTER_WORK_MIN_NOT_MET;
                                }, bizDate.toString(), minHours.stripTrailingZeros().toPlainString());
                    }
                    // 低于分段最小值仍只将该段归零，不能提前拒绝整单。
                    pieces = List.of();
                }
            }
            dayValid += pieceMinutes(pieces);
        }
        if (dayValid <= 0 && segmentMinimumFailure != null) {
            zeroDurationReasons.add(segmentMinimumFailure);
            return 0;
        }
        if (minLimit && dateRule.getMinTotalHours() != null
                && dayValid < dateRule.getMinTotalHours().multiply(BigDecimal.valueOf(60)).intValue()) {
            zeroDurationReasons.add(new ServiceException(HrErrorCode.HR_ATT_OVERTIME_DAY_MIN_NOT_MET,
                    bizDate.toString(), dateRule.getMinTotalHours().stripTrailingZeros().toPlainString()));
            return 0;
        }
        int roundedMinutes = HrAttOvertimeSettlementSupport.roundValidMinutes(dayValid, unit,
                dayMinutes, dateRule.getRoundMode());
        if (roundedMinutes <= 0) {
            zeroDurationReasons.add(unit == 1
                    ? new ServiceException(HrErrorCode.HR_ATT_OVERTIME_DAY_ROUNDED_ZERO,
                    bizDate.toString(), dateRule.getDayHours().stripTrailingZeros().toPlainString())
                    : new ServiceException(HrErrorCode.HR_ATT_OVERTIME_HOUR_ROUNDED_ZERO, bizDate.toString()));
        }
        return roundedMinutes;
    }

    /**
     * 分段类型对应的最小加班时长；整日候选无分段最小值。
     */
    private BigDecimal segmentMinHours(HrAttOvertimeDateRule dateRule, int segmentType) {
        return switch (segmentType) {
            case SEGMENT_BEFORE_WORK -> dateRule.getMinBeforeWorkHours();
            case SEGMENT_REST -> dateRule.getMinRestHours();
            case SEGMENT_AFTER_WORK -> dateRule.getMinAfterWorkHours();
            default -> null;
        };
    }

    /**
     * 加班日时长只取加班规则，不能取员工班次或目标假期的换算值。
     */
    private int ruleDayMinutes(HrAttOvertimeDateRule rule) {
        BigDecimal hours = rule.getDayHours();
        if (hours == null || hours.compareTo(BigDecimal.ONE) < 0 || hours.compareTo(BigDecimal.valueOf(24)) > 0
                || hours.remainder(new BigDecimal("0.5")).signum() != 0) {
            throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_RULE_DAY_HOURS_INVALID);
        }
        return hours.multiply(BigDecimal.valueOf(60)).intValueExact();
    }

    /**
     * 逐日固化结算，目标调休日标准只在试算和最终提交时读取。
     *
     * @param calcType 本日固化的计算方式；免打卡人员为按申请时长
     */
    private HrAttOvertimeSettlementDayDto settlementDay(LocalDate bizDate, HrAttOvertimeDateRule rule,
                                                        Integer calcType, int validMinutes, Integer choice,
                                                        boolean requireChoice,
                                                        Long orgId, Map<Long, HrAttLeaveType> leaveTypes) {
        HrAttOvertimeSettlementDayDto day = new HrAttOvertimeSettlementDayDto();
        day.setBizDate(bizDate.toString());
        day.setDateType(rule.getDateType());
        day.setCalcType(calcType);
        day.setDurationUnit(rule.getDurationUnit() == null ? 3 : rule.getDurationUnit());
        if (!List.of(1, 3).contains(day.getDurationUnit())) {
            throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_RULE_UNIT_INVALID);
        }
        day.setDayMinutes(ruleDayMinutes(rule));
        day.setValidMinutes(validMinutes);
        day.setDurationValue(BigDecimal.valueOf(validMinutes).divide(BigDecimal.valueOf(
                day.getDurationUnit() == 1 ? day.getDayMinutes() : 60)));
        Integer settle = rule.getSettleType();
        if (Objects.equals(settle, SETTLE_EMPLOYEE_CHOICE)) {
            if (Objects.equals(choice, SETTLE_OVERTIME_PAY) || Objects.equals(choice, SETTLE_COMP_LEAVE)) {
                settle = choice;
            } else if (requireChoice) {
                throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_COMP_CHOICE_REQUIRED, bizDate.toString());
            }
        }
        if (settle == null || settle < 1 || settle > 4) {
            throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_RULE_SETTLE_TYPE_INVALID);
        }
        day.setSettleType(settle);
        day.setCompMinutes(0);
        if (Objects.equals(settle, SETTLE_COMP_LEAVE)) {
            BigDecimal ratio = rule.getCompRatio();
            if (!JHLongUtil.isNotNullOrZero(rule.getCompLeaveTypeId()) || ratio == null
                    || ratio.compareTo(new BigDecimal("0.10")) < 0 || ratio.compareTo(new BigDecimal("5.00")) > 0
                    || ratio.stripTrailingZeros().scale() > 2) {
                throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_RULE_COMP_RATIO_INVALID);
            }
            HrAttLeaveType leaveType = leaveTypes.computeIfAbsent(rule.getCompLeaveTypeId(), id ->
                    leaveTypeService.getOne(new LambdaQueryWrapper<HrAttLeaveType>()
                            .eq(HrAttLeaveType::getId, id).eq(HrAttLeaveType::getOrgId, orgId)));
            if (leaveType == null || !Objects.equals(leaveType.getStatus(), EnableDisableEnum.ENABLE.getValue())
                    || !Objects.equals(leaveType.getTemplateType(), 5) || !Objects.equals(leaveType.getLimitFlag(), 1)
                    || leaveType.getUnitHours() == null || leaveType.getUnitHours().compareTo(new BigDecimal("0.5")) < 0
                    || leaveType.getUnitHours().compareTo(BigDecimal.valueOf(24)) > 0
                    || leaveType.getUnitHours().remainder(new BigDecimal("0.5")).signum() != 0) {
                throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_COMP_TARGET_INVALID);
            }
            day.setCompLeaveTypeId(leaveType.getId());
            day.setCompRatio(ratio);
            day.setCompUnitMinutes(leaveType.getUnitHours().multiply(BigDecimal.valueOf(60)).intValueExact());
            try {
                day.setCompMinutes(HrAttOvertimeSettlementSupport.compensationMinutes(validMinutes,
                        day.getDurationUnit(), day.getDayMinutes(), ratio, day.getCompUnitMinutes()));
            } catch (ArithmeticException exception) {
                throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_COMP_CALCULATION_OVERFLOW);
            }
        }
        return day;
    }

    /**
     * 试算与提交直接采用同一份逐日结算结果，混合单位不伪造统一数值。
     */
    private HrAttOvertimePreviewRespVo buildPreview(HrAttOvertimeRule rule, HrAttOvertimeEvaluationDto evaluation,
                                                    Long groupVersionId, int durationMinutes) {
        HrAttOvertimeSettlementSnapshotDto snapshot = evaluation.getSettlementSnapshot();
        HrAttOvertimePreviewRespVo resp = new HrAttOvertimePreviewRespVo();
        resp.setOvertimeDateType(evaluation.getDateType());
        resp.setDurationMinutes(durationMinutes);
        resp.setValidMinutes(evaluation.getValidMinutes());
        resp.setDurationUnit(HrAttOvertimeSettlementSupport.durationUnit(snapshot));
        resp.setDurationValue(HrAttOvertimeSettlementSupport.durationValue(snapshot));
        resp.setDurationText(HrAttOvertimeSettlementSupport.durationText(snapshot));
        resp.setSettlementDetails(HrAttOvertimeSettlementSupport.toResponses(snapshot));
        resp.setCalcType(evaluation.getCalcType());
        resp.setRuleId(rule.getId());
        resp.setRuleName(rule.getRuleName());
        resp.setGroupVersionId(groupVersionId);
        resp.setSettleType(HrAttOvertimeSettlementSupport.commonSettleType(snapshot));
        // 任一日期采用员工选择时，都应展示选择项，不能只看开始日。
        if (Boolean.TRUE.equals(evaluation.getEmployeeChoice())) {
            resp.setSettleChoices(List.of(SETTLE_OVERTIME_PAY, SETTLE_COMP_LEAVE));
        }
        if (Objects.equals(resp.getSettleType(), SETTLE_EMPLOYEE_CHOICE)) {
            resp.setSettleType(null);
        }
        resp.setCompLeaveTypeId(HrAttOvertimeSettlementSupport.commonCompLeaveTypeId(snapshot));
        resp.setCompRatio(HrAttOvertimeSettlementSupport.commonCompRatio(snapshot));
        resp.setEstimateCompMinutes(HrAttOvertimeSettlementSupport.estimateCompMinutes(snapshot));
        return resp;
    }

    /**
     * 校验时间完整、先后与 30 分钟步长。
     */
    private void validateStep(Date startTime, Date endTime) {
        if (startTime == null || endTime == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_TIME_REQUIRED);
        }
        if (!endTime.after(startTime)) {
            throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_END_NOT_AFTER_START);
        }
        long minutes = Duration.between(toZone(startTime), toZone(endTime)).toMinutes();
        if (minutes <= 0 || minutes % STEP_MINUTES != 0) {
            throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_TIME_STEP_INVALID, STEP_MINUTES);
        }
    }

    /**
     * 检查申请与正常排班工作区间的交集，包含从前一业务日延续的夜班。
     *
     * @param orgId 组织ID
     * @param userId 申请人用户ID
     * @param startTime 加班开始时刻
     * @param endTime 加班结束时刻
     */
    void checkWorkTimeConflict(Long orgId, Long userId, Date startTime, Date endTime) {
        if (startTime == null || endTime == null) {
            return;
        }
        LocalDate startDate = toZone(startTime).toLocalDate();
        LocalDate endDate = toZone(endTime).toLocalDate();
        if (ChronoUnit.DAYS.between(startDate, endDate) >= MAX_EVALUATE_DAYS) {
            throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_EVALUATION_RANGE_EXCEEDED, MAX_EVALUATE_DAYS);
        }
        // 一次读取适用排班，再按版本批量加载工作段和休息段。
        List<Date> dates = startDate.minusDays(1).datesUntil(endDate.plusDays(1))
                .map(day -> Date.from(day.atStartOfDay(BUSINESS_ZONE).toInstant())).toList();
        Map<Date, HrAttDayRuleVo> rules = hrAttDayRuleService.resolveApplicationUserBatch(orgId, userId, dates);
        List<Long> shiftIds = rules.values().stream().filter(Objects::nonNull)
                .map(HrAttDayRuleVo::getShift).filter(Objects::nonNull)
                .map(HrAttShift::getShiftVersionId).filter(Objects::nonNull).distinct().toList();
        if (shiftIds.isEmpty()) {
            return;
        }
        Map<Long, List<HrAttShiftSegment>> segments = hrAttShiftSegmentService.getBaseMapper()
                .listByVersionIds(shiftIds, orgId).stream().collect(Collectors.groupingBy(HrAttShiftSegment::getShiftVersionId));
        Map<Long, List<HrAttShiftRest>> rests = hrAttShiftRestService.getBaseMapper()
                .listByVersionIds(shiftIds, orgId).stream().collect(Collectors.groupingBy(HrAttShiftRest::getShiftVersionId));
        // 只检查计入工作时长的区间，班内休息是否允许加班仍由加班规则裁决。
        for (Date date : dates) {
            HrAttDayRuleVo dayRule = rules.get(date);
            if (dayRule == null || dayRule.getShift() == null || dayRule.getShift().getShiftVersionId() == null) {
                continue;
            }
            Long shiftId = dayRule.getShift().getShiftVersionId();
            for (Date[] work : HrAttDayTimeRanges.work(date, segments.getOrDefault(shiftId, List.of()),
                    rests.getOrDefault(shiftId, List.of()))) {
                if (startTime.before(work[1]) && endTime.after(work[0])) {
                    throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_WORK_TIME_CONFLICT,
                            toZone(work[0]).format(SUBMIT_TIME_FORMAT), toZone(work[1]).format(SUBMIT_TIME_FORMAT));
                }
            }
        }
    }

    /**
     * 跨度校验：开始/结束日期差与连续时长均不得超过规则限制。
     */
    private void checkSpan(HrAttOvertimeRule rule, Date startTime, Date endTime) {
        LocalDate startDate = toZone(startTime).toLocalDate();
        LocalDate endDate = toZone(endTime).toLocalDate();
        if (rule.getMaxSpanDays() != null
                && ChronoUnit.DAYS.between(startDate, endDate) > rule.getMaxSpanDays()) {
            throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_SPAN_DAYS_EXCEEDED, rule.getMaxSpanDays());
        }
        if (rule.getMaxSpanHours() != null && Duration.between(toZone(startTime), toZone(endTime)).toMinutes()
                > rule.getMaxSpanHours().multiply(BigDecimal.valueOf(60)).intValue()) {
            throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_SPAN_HOURS_EXCEEDED,
                    rule.getMaxSpanHours().stripTrailingZeros().toPlainString());
        }
    }

    /**
     * 提交时限校验：最早需在加班开始前 N 天内；最晚需在开始前 N 天前或结束后 N 天内。
     * 达到边界视为满足，不满足即阻断提交。
     */
    private void checkSubmitWindow(HrAttOvertimeRule rule, Date startTime, Date endTime) {
        long now = System.currentTimeMillis();
        long dayMillis = 24L * 60 * 60 * 1000;
        long startDiff = startTime.getTime() - now;
        if (Integer.valueOf(2).equals(rule.getApplyEarliestType()) && rule.getApplyEarliestDays() != null
                && startDiff > rule.getApplyEarliestDays() * dayMillis) {
            throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_SUBMIT_TOO_EARLY,
                    rule.getApplyEarliestDays(),
                    toZone(startTime).minusDays(rule.getApplyEarliestDays()).format(SUBMIT_TIME_FORMAT));
        }
        if (Integer.valueOf(2).equals(rule.getApplyLatestType()) && rule.getApplyLatestDays() != null
                && startDiff < rule.getApplyLatestDays() * dayMillis) {
            throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_SUBMIT_BEFORE_START_EXPIRED,
                    rule.getApplyLatestDays(),
                    toZone(startTime).minusDays(rule.getApplyLatestDays()).format(SUBMIT_TIME_FORMAT));
        }
        if (Integer.valueOf(3).equals(rule.getApplyLatestType()) && rule.getApplyLatestDays() != null
                && now - endTime.getTime() > rule.getApplyLatestDays() * dayMillis) {
            throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_SUBMIT_AFTER_END_EXPIRED,
                    rule.getApplyLatestDays(),
                    toZone(endTime).plusDays(rule.getApplyLatestDays()).format(SUBMIT_TIME_FORMAT));
        }
    }

    /**
     * 向候选分段添加有效区间片段（起止有效才加入）。
     */
    private void addPiece(Map<Integer, List<LocalDateTime[]>> segments, int segmentType,
                          LocalDateTime start, LocalDateTime end) {
        if (start == null || end == null || !end.isAfter(start)) {
            return;
        }
        segments.computeIfAbsent(segmentType, key -> new ArrayList<>()).add(new LocalDateTime[]{start, end});
    }

    /**
     * 从候选分段中扣除窗口分钟（如加班规则固定休息时段），相交部分拆分保留两侧。
     */
    private List<LocalDateTime[]> subtractWindows(List<LocalDateTime[]> pieces, List<LocalDateTime[]> windows) {
        List<LocalDateTime[]> result = pieces;
        for (LocalDateTime[] window : windows) {
            List<LocalDateTime[]> next = new ArrayList<>();
            for (LocalDateTime[] piece : result) {
                if (!window[1].isAfter(piece[0]) || !window[0].isBefore(piece[1])) {
                    next.add(piece);
                    continue;
                }
                LocalDateTime leftEnd = min(window[0], piece[1]);
                if (leftEnd.isAfter(piece[0])) {
                    next.add(new LocalDateTime[]{piece[0], leftEnd});
                }
                LocalDateTime rightStart = max(window[1], piece[0]);
                if (piece[1].isAfter(rightStart)) {
                    next.add(new LocalDateTime[]{rightStart, piece[1]});
                }
            }
            result = next;
        }
        return result;
    }

    /**
     * 将 HH:mm 时段锚定到指定业务日（支持结束跨日标记）。
     */
    private LocalDateTime[] anchorWindow(LocalDate day, Date startTime, Date endTime, Integer endNextDayFlag) {
        return new LocalDateTime[]{
                day.atTime(toLocalTime(startTime)),
                day.plusDays(Objects.equals(endNextDayFlag, 1) ? 1 : 0).atTime(toLocalTime(endTime))
        };
    }

    private int pieceMinutes(List<LocalDateTime[]> pieces) {
        return pieces.stream()
                .mapToInt(piece -> (int) Duration.between(piece[0], piece[1]).toMinutes())
                .sum();
    }

    private LocalDateTime max(LocalDateTime first, LocalDateTime second) {
        return first.isAfter(second) ? first : second;
    }

    private LocalDateTime min(LocalDateTime first, LocalDateTime second) {
        return first.isBefore(second) ? first : second;
    }

    private LocalDateTime toZone(Date value) {
        return LocalDateTime.ofInstant(value.toInstant(), BUSINESS_ZONE);
    }

    private LocalTime toLocalTime(Date value) {
        // 与结果组 combine() 使用相同的 HH:mm:ss 口径，避免数据库 TIME 映射时区影响班次分钟计算。
        return LocalTime.parse(DateUtil.format(value, "HH:mm:ss"));
    }
}
