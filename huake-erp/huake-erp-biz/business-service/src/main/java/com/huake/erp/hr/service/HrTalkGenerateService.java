package com.huake.erp.hr.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.context.TenantIgnoreContext;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.hr.entity.HrTalkGenerateRecord;
import com.huake.erp.hr.entity.HrTalkRule;
import com.huake.erp.hr.entity.HrTalkRuleScope;
import com.huake.erp.hr.entity.HrTalkTask;
import com.huake.erp.hr.entity.HrTalkTemplate;
import com.huake.erp.hr.event.HrTalkApplySubmittedEvent;
import com.huake.erp.hr.enums.HrTalkGenerateResultEnum;
import com.huake.erp.hr.enums.HrTalkInterviewerTypeEnum;
import com.huake.erp.hr.enums.HrTalkPlanTimeTypeEnum;
import com.huake.erp.hr.enums.HrTalkRuleScopeTypeEnum;
import com.huake.erp.hr.enums.HrTalkStatusEnum;
import com.huake.erp.hr.enums.HrTalkTriggerApplyEnum;
import com.huake.erp.hr.dao.HrTalkApplySourceMapper;
import com.huake.erp.hr.dao.HrTalkGenerateRecordMapper;
import com.huake.erp.hr.dao.HrTalkRuleMapper;
import com.huake.erp.hr.dao.HrTalkRuleScopeMapper;
import com.huake.erp.hr.dao.HrTalkTaskMapper;
import com.huake.erp.hr.vo.resp.HrTalkApplySourceVo;
import com.huake.erp.hr.vo.resp.HrTalkCandidateUserVo;
import com.huake.erp.hr.vo.resp.HrTalkEmployeeScopeVo;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.dao.SysDeptMapper;
import com.huake.erp.user.dao.SysUserMapper;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 面谈自动生成 服务实现类（GGXM-2771 重构 4a：申请单事件驱动）
 *
 * <p>触发模型：业务事务提交后立即处理当天规则，每天凌晨两点处理本分钟到期的偏移规则，错过时段不补生成；
 * 入职以本次审批完成档案处理时间为基准，其余申请使用最近一次成功提交时间；
 * 已到期候选优先按规则创建时间判定，仅同员工同场景同实际主谈人的未完成任务阻断生成，包含本批次产出；
 * 同一规则与申请的同次触发先独立提交尝试标记，任何失败均不再重试；新触发重新判定，并继续按未完成任务互斥。
 *
 * <p>循环数据库访问治理（规范 LOOP001）：先批量领取生成机会，再批量预载（申请单/生成记录/员工部门行/去重候选/
 * 模板/部门负责人/主谈人姓名）→ 纯内存判定（按规则创建时间逐候选处理，无库访问）→ 循环外批量提交。
 *
 * @author 杨海生
 * @since 2026-09-14
 */
@Slf4j
@Service
public class HrTalkGenerateService extends ServiceImpl<HrTalkTaskMapper, HrTalkTask> {

    /**
     * 员工/申请单 IN 查询单批上限（防 SQL 过长）
     */
    private static final int BATCH_SIZE = 500;

    /**
     * 任务生成日期与时刻统一使用上海时区。
     */
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");

    /**
     * 适用范围快照文本最大长度（trigger_scope_text 列宽 varchar(200)，超长截断）
     */
    private static final int SCOPE_TEXT_MAX_LENGTH = 200;

    @Resource
    private HrTalkRuleMapper hrTalkRuleMapper;

    @Resource
    private HrTalkRuleScopeMapper hrTalkRuleScopeMapper;

    @Resource
    private HrTalkGenerateRecordMapper hrTalkGenerateRecordMapper;

    @Resource
    private HrTalkGenerateAttemptService hrTalkGenerateAttemptService;

    @Resource
    private HrTalkApplySourceMapper hrTalkApplySourceMapper;

    @Resource
    private SysUserMapper sysUserMapper;

    @Resource
    private SysDeptMapper sysDeptMapper;

    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;

    @Resource
    @Lazy
    private HrTalkTemplateService hrTalkTemplateService;

    @Resource
    private HrTalkOperateRecordService hrTalkOperateRecordService;

    @Resource
    private HrTalkCommentService hrTalkCommentService;

    /**
     * 每日凌晨两点扫描入口（仅处理本分钟到期的偏移规则，漏跑与异常均不补生成）
     *
     * @return 生成的任务总数
     */
    public int autoGenerate() {
        long start = System.currentTimeMillis();
        LocalDateTime triggerTime = LocalDateTime.now(BUSINESS_ZONE);
        // 1. 查全部租户的启用偏移规则并按租户分组
        List<HrTalkRule> rules = hrTalkRuleMapper.listEnabledForGeneration(null).stream()
                .filter(rule -> HrTalkPlanTimeTypeEnum.OFFSET_DAY.getVal().equals(rule.getPlanTimeType()))
                .collect(Collectors.toList());
        if (CollUtil.isEmpty(rules)) {
            log.info("[面谈生成][未生成] 来源=定时扫描 原因=无启用的偏移规则");
            return 0;
        }
        Map<Long, List<HrTalkRule>> rulesByTenant = rules.stream()
                .collect(Collectors.groupingBy(HrTalkRule::getTenantId));
        int generated = 0;
        // 2. 逐租户生成（单租户异常仅告警，不中断整体）。
        //    跑批无登录上下文：租户拦截器在拼 tenant_id 条件时会调 SecurityUtil.getUser() 而抛
        //    "user credentials have expired"，故整段走租户忽略上下文（查条件均已显式带 tenantId）。
        boolean previousTenantIgnore = TenantIgnoreContext.isIgnored();
        TenantIgnoreContext.setIgnore(true);
        try {
            for (Map.Entry<Long, List<HrTalkRule>> entry : rulesByTenant.entrySet()) {
                try {
                    generated += generateForTenant(entry.getKey(), entry.getValue(), triggerTime);
                } catch (Exception e) {
                    log.error("[面谈生成][执行异常] 来源=定时扫描 租户ID={} 阶段=租户生成或扫描时间回写", entry.getKey(), e);
                }
            }
        } finally {
            TenantIgnoreContext.setIgnore(previousTenantIgnore);
        }
        log.info("面谈跑批结束: 规则数={}, 生成任务数={}, 耗时={}ms",
                rules.size(), generated, System.currentTimeMillis() - start);
        return generated;
    }

    /**
     * 在业务事件监听器中以独立事务立即生成当天规则面谈任务。
     *
     * @param event 入职审批完成档案处理或其它申请成功提交事件
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void generateSameDayAfterTrigger(HrTalkApplySubmittedEvent event) {
        LocalDateTime triggerTime = LocalDateTime.now(BUSINESS_ZONE);
        if (event == null || event.applyId() == null || event.tenantId() == null
                || HrTalkTriggerApplyEnum.getByVal(event.triggerApply()) == null) {
            log.warn("[面谈生成][未生成] 来源=业务事件 原因=触发事件缺少申请ID、租户ID或申请类型无效");
            return;
        }
        log.info("面谈申请业务触发即时处理开始, tenantId={}, triggerApply={}, applyId={}",
                event.tenantId(), event.triggerApply(), event.applyId());
        boolean previousTenantIgnore = TenantIgnoreContext.isIgnored();
        TenantIgnoreContext.setIgnore(true);
        try {
            // 1. 查询该申请类型全部启用规则，当天候选按规则创建时间排序。
            List<HrTalkRule> rules = hrTalkRuleMapper.listEnabledForGeneration(event.tenantId()).stream()
                    .filter(rule -> Objects.equals(rule.getTriggerApply(), event.triggerApply()))
                    .filter(rule -> HrTalkPlanTimeTypeEnum.SAME_DAY.getVal().equals(rule.getPlanTimeType()))
                    .collect(Collectors.toList());
            if (CollUtil.isEmpty(rules)) {
                log.info("[面谈生成][跳过即时生成] 来源=业务事件 租户ID={} 申请类型={} 申请ID={} 原因=无匹配的启用当天规则 说明=偏移规则由目标日02:00定时扫描判定",
                        event.tenantId(), HrTalkTriggerApplyEnum.getByVal(event.triggerApply()).getDesc(), event.applyId());
                return;
            }
            // 2. 生成当前申请对应的任务并更新规则最近生成时间。
            int generated = generateForRules(event.tenantId(), rules, event.applyId(), triggerTime);
            updateRuleGenerateTime(rules);
            log.info("面谈申请业务触发即时判定结束（任务提交结果见同批次规则汇总）, tenantId={}, triggerApply={}, applyId={}, 判定生成={}",
                    event.tenantId(), event.triggerApply(), event.applyId(), generated);
        } finally {
            TenantIgnoreContext.setIgnore(previousTenantIgnore);
        }
    }

    /**
     * 单租户候选统一排序生成，不同申请类型共享本批次去重上下文。
     *
     * @param tenantId 租户id
     * @param rules 该租户的启用规则
     * @param triggerTime 整次扫描入口时刻，上海时区
     * @return 生成的任务数
     */
    private int generateForTenant(Long tenantId, List<HrTalkRule> rules, LocalDateTime triggerTime) {
        int generated = generateForRules(tenantId, rules, null, triggerTime);
        updateRuleGenerateTime(rules);
        return generated;
    }

    /**
     * 先独立提交尝试标记，再预载并判定；标记不随任务保存失败而回滚。
     *
     * @param tenantId 租户id
     * @param rules 待执行规则
     * @param applyId 业务事件指定的申请单id；定时扫描为空
     * @param triggerTime 本次入口时刻，上海时区，批内不推进时间范围
     * @return 生成的任务数
     */
    private int generateForRules(Long tenantId, List<HrTalkRule> rules, Long applyId, LocalDateTime triggerTime) {
        HrTalkGenerateLog generationLog = new HrTalkGenerateLog(tenantId, rules, applyId);
        boolean completed = false;
        try {
            // 1. 各类型分别批量扫描，取数失败单独记录，不与“没有申请”混淆。
            Map<Integer, List<HrTalkApplySourceVo>> appliesByType = new HashMap<>();
            loadAppliesByType(appliesByType, HrTalkTriggerApplyEnum.ONBOARD_APPLY, tenantId, rules, applyId, generationLog);
            loadAppliesByType(appliesByType, HrTalkTriggerApplyEnum.REGULAR_APPLY, tenantId, rules, applyId, generationLog);
            loadAppliesByType(appliesByType, HrTalkTriggerApplyEnum.TRANSFER_APPLY, tenantId, rules, applyId, generationLog);
            loadAppliesByType(appliesByType, HrTalkTriggerApplyEnum.LEAVE_APPLY, tenantId, rules, applyId, generationLog);
            List<HrTalkApplySourceVo> applies = appliesByType.values().stream()
                    .flatMap(List::stream).collect(Collectors.toList());
            if (CollUtil.isEmpty(applies)) {
                rules.forEach(generationLog::noApplies);
                completed = true;
                return 0;
            }
            // 2. 仅预载已有记录，领取成功前不查询档案、模板与主谈人。
            generationLog.stage("已有尝试记录预载");
            List<Long> ruleIds = rules.stream().map(HrTalkRule::getId).collect(Collectors.toList());
            List<String> applyIds = applies.stream().map(HrTalkApplySourceVo::getId).collect(Collectors.toList());
            HrTalkGenerateContext context = buildContext(tenantId, rules, ruleIds, applyIds);
            context.setGenerationLog(generationLog);
            generationLog.trackTasks(context.getPendingTasks());
            List<HrTalkGenerationCandidate> candidates = buildGenerationCandidates(rules, appliesByType,
                    triggerTime, context, applyId != null);
            generationLog.stage("生成机会领取");
            candidates = reserveCandidates(context, candidates);
            List<HrTalkGenerationCandidate> executable = candidates.stream()
                    .filter(HrTalkGenerationCandidate::canGenerate).collect(Collectors.toList());
            if (executable.isEmpty()) {
                completed = true;
                return 0;
            }
            // 3. 尝试标记已独立提交；此后的查询、判定或保存异常都不恢复生成机会。
            generationLog.stage("档案与生成资源预载");
            List<HrTalkApplySourceVo> onboardApplies = executable.stream()
                    .filter(candidate -> HrTalkTriggerApplyEnum.ONBOARD_APPLY.getVal().equals(candidate.rule().getTriggerApply()))
                    .map(HrTalkGenerationCandidate::apply)
                    .filter(apply -> !JHLongUtil.isNotNullOrZero(apply.getEmployeeId()))
                    .distinct().collect(Collectors.toList());
            if (CollUtil.isNotEmpty(onboardApplies)) {
                matchOnboardEmployees(onboardApplies);
            }
            List<HrTalkApplySourceVo> claimedApplies = executable.stream().map(HrTalkGenerationCandidate::apply)
                    .distinct().collect(Collectors.toList());
            List<HrTalkRule> claimedRules = executable.stream().map(HrTalkGenerationCandidate::rule)
                    .distinct().collect(Collectors.toList());
            preloadEmployeeScopes(context, claimedApplies, claimedRules);
            generationLog.stage("候选判定");
            for (HrTalkGenerationCandidate candidate : executable) {
                try {
                    judgeCandidate(context, candidate);
                } catch (Exception e) {
                    // 单个候选异常不阻断后续申请类型及规则。
                    generationLog.candidateFailed(candidate.rule(), candidate.apply(), e);
                }
            }
            // 4. 保留原有批量提交顺序，成功日志按原事务的实际提交结果输出。
            generationLog.stage("任务保存");
            generationLog.tasksSaved(saveBatch(context.getPendingTasks()));
            generationLog.stage("生成审计记录保存");
            saveRecordsBatch(context);
            generationLog.stage("操作记录保存");
            hrTalkOperateRecordService.recordSystemCreate(context.getPendingTasks());
            generationLog.stage("动态保存");
            hrTalkCommentService.recordSystemCreate(context.getPendingTasks());
            generationLog.stage("生成通知提交");
            pushGenerateMessages(context);
            completed = true;
            return context.getPendingTasks().size();
        } finally {
            generationLog.complete(completed);
        }
    }

    /**
     * 扫描存在启用规则的申请类型，仅取原始申请；档案匹配在领取成功后执行。
     */
    private void loadAppliesByType(Map<Integer, List<HrTalkApplySourceVo>> appliesByType,
                                  HrTalkTriggerApplyEnum type, Long tenantId, List<HrTalkRule> rules, Long applyId,
                                  HrTalkGenerateLog generationLog) {
        if (rules.stream().noneMatch(rule -> Objects.equals(rule.getTriggerApply(), type.getVal()))) {
            return;
        }
        try {
            List<Long> ruleIds = rules.stream().filter(rule -> Objects.equals(rule.getTriggerApply(), type.getVal()))
                    .map(HrTalkRule::getId).collect(Collectors.toList());
            List<HrTalkApplySourceVo> applies = scanApplies(type.getVal(), tenantId, applyId, ruleIds);
            appliesByType.put(type.getVal(), applies);
        } catch (Exception e) {
            generationLog.sourceFailed(type, e);
        }
    }

    /**
     * 计算本入口拥有的到期候选；当天规则归业务事件，偏移规则归每日扫描，错过分钟不补生成。
     */
    private List<HrTalkGenerationCandidate> buildGenerationCandidates(List<HrTalkRule> rules,
            Map<Integer, List<HrTalkApplySourceVo>> appliesByType, LocalDateTime now,
            HrTalkGenerateContext context, boolean submitTrigger) {
        HrTalkGenerateLog generationLog = context.getGenerationLog();
        LocalDateTime minuteStart = now.truncatedTo(ChronoUnit.MINUTES);
        List<HrTalkGenerationCandidate> candidates = new ArrayList<>();
        for (HrTalkRule rule : rules) {
            boolean sameDay = HrTalkPlanTimeTypeEnum.SAME_DAY.getVal().equals(rule.getPlanTimeType());
            if (submitTrigger != sameDay) {
                continue;
            }
            if (CollUtil.isEmpty(appliesByType.get(rule.getTriggerApply()))) {
                generationLog.noApplies(rule);
            }
            for (HrTalkApplySourceVo apply : appliesByType.getOrDefault(rule.getTriggerApply(), List.of())) {
                String key = HrTalkGenerateContext.ruleApplyKey(rule.getId(), apply.getId(), apply.getTriggerTime());
                if (context.getProcessedRuleApplyKeys().contains(key) || apply.getTriggerTime() == null) {
                    continue;
                }
                if (rule.getEnableTime() != null && apply.getTriggerTime().before(rule.getEnableTime())) {
                    generationLog.skipped(rule, apply, "业务触发时间早于规则启用时间", "不参与本次生成");
                    continue;
                }
                LocalDateTime generationTime = getGenerationTime(apply, rule, generationLog);
                if (generationTime == null) {
                    generationLog.skipped(rule, apply, "生成时刻配置无效，本次不再生成", "仅保留尝试标记，修正配置不重试");
                    candidates.add(new HrTalkGenerationCandidate(rule, apply, null, false));
                    continue;
                }
                // 当天规则由业务成功事件驱动，避免数据库与 JVM 时钟差导致误判未到期。
                if (!submitTrigger && generationTime.isAfter(now)) {
                    generationLog.skipped(rule, apply, "尚未到生成时间",
                            StrUtil.format("入口时间={} 预计生成时间={}", now, generationTime));
                    continue;
                }
                // 保留定时任务错过分钟不补的口径；当天事件立即生成，不受分钟边界限制。
                boolean canGenerate = submitTrigger || !generationTime.isBefore(minuteStart);
                if (!canGenerate) {
                    generationLog.skipped(rule, apply, "已错过生成分钟，不补生成",
                            StrUtil.format("入口时间={} 本次机会时间={}", now, generationTime));
                }
                candidates.add(new HrTalkGenerationCandidate(rule, apply, generationTime, canGenerate));
            }
        }
        candidates.sort(Comparator.comparing((HrTalkGenerationCandidate candidate) -> candidate.rule().getCreateTime(),
                        Comparator.nullsFirst(Comparator.naturalOrder()))
                .thenComparing(HrTalkGenerationCandidate::generationTime, Comparator.nullsFirst(Comparator.naturalOrder()))
                .thenComparing(candidate -> candidate.rule().getId())
                .thenComparing(candidate -> candidate.apply().getId()));
        return candidates;
    }

    /**
     * 通过独立事务批量领取机会；仅本批次实际插入尝试标记的候选可以继续。
     */
    private List<HrTalkGenerationCandidate> reserveCandidates(HrTalkGenerateContext context,
                                                              List<HrTalkGenerationCandidate> candidates) {
        if (candidates.isEmpty()) {
            return List.of();
        }
        List<HrTalkGenerateRecord> attempts = candidates.stream().map(candidate -> buildRecord(context,
                candidate.rule(), candidate.apply(), candidate.apply().getEmployeeId(),
                HrTalkGenerateResultEnum.ATTEMPT_CONSUMED, null)).collect(Collectors.toList());
        Set<String> claimed = hrTalkGenerateAttemptService.reserve(attempts);
        return candidates.stream().filter(candidate -> claimed.contains(HrTalkGenerateContext.ruleApplyKey(
                candidate.rule().getId(), candidate.apply().getId(), candidate.apply().getTriggerTime())))
                .collect(Collectors.toList());
    }

    /**
     * 扫描指定类型已达到业务触发时点的申请单。
     */
    private List<HrTalkApplySourceVo> scanApplies(Integer triggerApply, Long tenantId, Long applyId, List<Long> ruleIds) {
        HrTalkTriggerApplyEnum apply = HrTalkTriggerApplyEnum.getByVal(triggerApply);
        if (apply == null) {
            return new ArrayList<>();
        }
        switch (apply) {
            case ONBOARD_APPLY:
                return hrTalkApplySourceMapper.listOnboardApplies(tenantId, applyId, ruleIds);
            case REGULAR_APPLY:
                return hrTalkApplySourceMapper.listRegularApplies(tenantId, applyId, ruleIds);
            case TRANSFER_APPLY:
                return hrTalkApplySourceMapper.listTransferApplies(tenantId, applyId, ruleIds);
            case LEAVE_APPLY:
                return hrTalkApplySourceMapper.listLeaveApplies(tenantId, applyId, ruleIds);
            default:
                return new ArrayList<>();
        }
    }

    /**
     * 入职申请单档案匹配：按 phone/personalEmail/idType+idNo 任一命中回填 employeeId（内存比对）
     */
    private void matchOnboardEmployees(List<HrTalkApplySourceVo> applies) {
        Set<Long> orgIds = new HashSet<>();
        Set<String> phones = new HashSet<>();
        Set<String> emails = new HashSet<>();
        Set<String> idNos = new HashSet<>();
        for (HrTalkApplySourceVo apply : applies) {
            if (apply.getOrgId() != null) {
                orgIds.add(apply.getOrgId());
            }
            if (StringUtils.isNotBlank(apply.getPhone())) {
                phones.add(apply.getPhone());
            }
            if (StringUtils.isNotBlank(apply.getPersonalEmail())) {
                emails.add(apply.getPersonalEmail());
            }
            if (StringUtils.isNotBlank(apply.getIdNo())) {
                idNos.add(apply.getIdNo());
            }
        }
        if (orgIds.isEmpty() || (phones.isEmpty() && emails.isEmpty() && idNos.isEmpty())) {
            return;
        }
        // 一次批量取所有员工状态的候选档案，内存建三类匹配索引
        List<HrTalkApplySourceVo> candidates = hrTalkApplySourceMapper.matchOnboardEmployees(
                new ArrayList<>(orgIds), new ArrayList<>(phones), new ArrayList<>(emails), new ArrayList<>(idNos));
        Map<String, Long> byPhone = new HashMap<>();
        Map<String, Long> byEmail = new HashMap<>();
        Map<String, Long> byIdKey = new HashMap<>();
        for (HrTalkApplySourceVo candidate : candidates) {
            if (candidate.getEmployeeId() == null) {
                continue;
            }
            if (StringUtils.isNotBlank(candidate.getPhone())) {
                byPhone.putIfAbsent(candidate.getPhone(), candidate.getEmployeeId());
            }
            if (StringUtils.isNotBlank(candidate.getPersonalEmail())) {
                byEmail.putIfAbsent(candidate.getPersonalEmail(), candidate.getEmployeeId());
            }
            if (StringUtils.isNotBlank(candidate.getIdNo())) {
                byIdKey.putIfAbsent(candidate.getIdType() + ":" + candidate.getIdNo(), candidate.getEmployeeId());
            }
        }
        for (HrTalkApplySourceVo apply : applies) {
            if (apply.getEmployeeId() != null) {
                continue;
            }
            Long employeeId = byIdKey.get(apply.getIdType() + ":" + apply.getIdNo());
            if (employeeId == null) {
                employeeId = byEmail.get(apply.getPersonalEmail());
            }
            if (employeeId == null) {
                employeeId = byPhone.get(apply.getPhone());
            }
            apply.setEmployeeId(employeeId);
        }
    }

    /**
     * 组装领取前上下文：规则名称及已有尝试、审计记录键。
     */
    private HrTalkGenerateContext buildContext(Long tenantId, List<HrTalkRule> rules,
                                               List<Long> ruleIds, List<String> applyIds) {
        HrTalkGenerateContext context = new HrTalkGenerateContext();
        context.setTenantId(tenantId);
        rules.forEach(rule -> context.getRuleNames().put(rule.getId(), rule.getRuleName()));
        // 1. 仅跳过同次提交的已有判定，旧提交记录不阻断撤回再提交。
        for (int i = 0; i < applyIds.size(); i += BATCH_SIZE) {
            List<String> batch = applyIds.subList(i, Math.min(i + BATCH_SIZE, applyIds.size()));
            List<HrTalkGenerateRecord> records = hrTalkGenerateRecordMapper.selectList(
                    new LambdaQueryWrapper<HrTalkGenerateRecord>()
                            .in(HrTalkGenerateRecord::getRuleId, ruleIds)
                            .in(HrTalkGenerateRecord::getApplyId, batch));
            for (HrTalkGenerateRecord record : records) {
                context.getExistingRecordKeys().add(HrTalkGenerateContext.recordKey(
                        record.getRuleId(), record.getApplyId(), record.getSubmitTime(), record.getResult()));
                String key = HrTalkGenerateContext.ruleApplyKey(
                        record.getRuleId(), record.getApplyId(), record.getSubmitTime());
                context.getProcessedRuleApplyKeys().add(key);
            }
        }
        return context;
    }

    /**
     * 预载员工部门行（每部门一行）与去重候选，并补充用户直属主管、部门负责人的账号快照
     */
    private void preloadEmployeeScopes(HrTalkGenerateContext context, List<HrTalkApplySourceVo> applies,
                                       List<HrTalkRule> rules) {
        // 领取成功后加载模板快照（容错：模板不存在提纲为空）
        Set<Long> templateIds = rules.stream().map(HrTalkRule::getTemplateId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        if (!templateIds.isEmpty()) {
            context.setTemplateMap(hrTalkTemplateService.listByIds(templateIds).stream()
                    .collect(Collectors.toMap(HrTalkTemplate::getId, t -> t, (a, b) -> a)));
        }
        // 1. 申请单已匹配到档案的员工集合
        Set<Long> employeeIds = applies.stream().map(HrTalkApplySourceVo::getEmployeeId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        // 2. 规则适用范围及员工绑定用户的直属主管
        List<Long> ruleIds = rules.stream().map(HrTalkRule::getId).collect(Collectors.toList());
        List<HrTalkRuleScope> allScopes = hrTalkRuleScopeMapper.selectList(
                new LambdaQueryWrapper<HrTalkRuleScope>().in(HrTalkRuleScope::getRuleId, ruleIds));
        context.setRuleScopes(allScopes.stream().collect(Collectors.groupingBy(HrTalkRuleScope::getRuleId)));
        loadScopeRows(context, employeeIds);
        // 3. 去重候选（仅未完成任务）
        if (!employeeIds.isEmpty()) {
            List<Integer> scenes = rules.stream().map(HrTalkRule::getScene).distinct().collect(Collectors.toList());
            Map<Long, List<HrTalkTask>> candidates = new HashMap<>();
            List<Long> ids = new ArrayList<>(employeeIds);
            for (int i = 0; i < ids.size(); i += BATCH_SIZE) {
                List<Long> batch = ids.subList(i, Math.min(i + BATCH_SIZE, ids.size()));
                for (HrTalkTask candidate : baseMapper.loadDedupCandidates(
                        context.getTenantId(), batch, scenes)) {
                    candidates.computeIfAbsent(candidate.getIntervieweeId(), k -> new ArrayList<>()).add(candidate);
                }
            }
            context.setCandidatesByEmployee(candidates);
        }
        // 日志补取历史未完成任务的来源规则名称，不以启用状态过滤，也不参与判重。
        Set<Long> sourceRuleIds = context.getCandidatesByEmployee().values().stream().flatMap(List::stream)
                .map(HrTalkTask::getTriggerRuleId).filter(Objects::nonNull)
                .filter(id -> !context.getRuleNames().containsKey(id)).collect(Collectors.toSet());
        if (!sourceRuleIds.isEmpty()) {
            List<HrTalkRule> sourceRules = hrTalkRuleMapper.selectList(new LambdaQueryWrapper<HrTalkRule>()
                    .select(HrTalkRule::getId, HrTalkRule::getRuleName).in(HrTalkRule::getId, sourceRuleIds));
            sourceRules.forEach(rule -> context.getRuleNames().put(rule.getId(), rule.getRuleName()));
        }
        // 4. 部门负责人预载（类型 2 规则的配置部门）
        Set<Long> deptIds = rules.stream()
                .filter(rule -> HrTalkInterviewerTypeEnum.DEPT_LEADER.getVal().equals(rule.getInterviewerType()))
                .map(HrTalkRule::getInterviewerDeptId).filter(Objects::nonNull).collect(Collectors.toSet());
        if (!deptIds.isEmpty()) {
            for (SysDept dept : sysDeptMapper.selectBatchIds(deptIds)) {
                context.getDeptLeaderMap().put(dept.getDeptId(), dept.getDeptLeader());
            }
        }
        // 5. 账号快照预载（指定主谈人/备选人员/部门负责人/主管等账号，启用校验与姓名换算共用）
        Set<Long> userIds = new HashSet<>();
        context.getDeptLeaderMap().values().forEach(userIds::add);
        for (HrTalkRule rule : rules) {
            if (rule.getInterviewerUserId() != null) {
                userIds.add(rule.getInterviewerUserId());
            }
            for (HrTalkCandidateUserVo candidate : parseCandidateUsers(rule, context.getGenerationLog())) {
                if (candidate.getUserId() != null) {
                    userIds.add(candidate.getUserId());
                }
            }
        }
        for (List<HrTalkEmployeeScopeVo> rows : context.getEmployeeScopes().values()) {
            for (HrTalkEmployeeScopeVo row : rows) {
                if (row.getUserId() != null) {
                    userIds.add(row.getUserId());
                }
                if (JHLongUtil.isNotNullOrZero(row.getImmediateLeader())) {
                    userIds.add(row.getImmediateLeader());
                }
            }
        }
        Map<Long, SysUser> userMap = new HashMap<>();
        List<Long> userIdList = new ArrayList<>(userIds);
        for (int i = 0; i < userIdList.size(); i += BATCH_SIZE) {
            List<Long> batch = userIdList.subList(i, Math.min(i + BATCH_SIZE, userIdList.size()));
            for (SysUser user : sysUserMapper.selectBatchIds(batch)) {
                userMap.put(user.getUserId(), user);
            }
        }
        context.setUserMap(userMap);
    }

    /**
     * 分批预载员工部门行（每部门一行，含 userId/employeeStatus/employeeType/isMain/immediateLeader）
     */
    private void loadScopeRows(HrTalkGenerateContext context, Set<Long> employeeIds) {
        if (CollUtil.isEmpty(employeeIds)) {
            return;
        }
        List<Long> ids = new ArrayList<>(employeeIds);
        for (int i = 0; i < ids.size(); i += BATCH_SIZE) {
            List<Long> batch = ids.subList(i, Math.min(i + BATCH_SIZE, ids.size()));
            for (HrTalkEmployeeScopeVo row : hrTalkApplySourceMapper.listEmployeeScopes(batch)) {
                context.getEmployeeScopes().computeIfAbsent(row.getEmployeeId(), k -> new ArrayList<>()).add(row);
            }
        }
    }

    /**
     * 逐候选判断适用范围和主谈人，生成前检查库内及本批次未完成任务。
     */
    private void judgeCandidate(HrTalkGenerateContext context, HrTalkGenerationCandidate candidate) {
        HrTalkRule rule = candidate.rule();
        HrTalkApplySourceVo apply = candidate.apply();
        // 1. 所有员工状态均可生成；未成功过的候选首次缺少档案或有效部门后不再生成。
        List<HrTalkEmployeeScopeVo> scopeRows = apply.getEmployeeId() == null
                ? null : context.getEmployeeScopes().get(apply.getEmployeeId());
        if (CollUtil.isEmpty(scopeRows)) {
            context.getGenerationLog().skipped(rule, apply,
                    apply.getEmployeeId() == null ? "未匹配到员工档案" : "员工档案不存在",
                    apply.getEmployeeId() == null ? "申请未关联或尚未匹配到员工档案ID" : "申请已关联员工ID，但未查询到对应档案数据");
            context.addRecord(buildRecord(context, rule, apply, apply.getEmployeeId(),
                    HrTalkGenerateResultEnum.EMPLOYEE_NOT_FOUND, null));
            return;
        }
        scopeRows = scopeRows.stream().filter(row -> JHLongUtil.isNotNullOrZero(row.getDeptId()))
                .collect(Collectors.toList());
        if (CollUtil.isEmpty(scopeRows)) {
            context.getGenerationLog().skipped(rule, apply, "员工档案没有有效部门", "档案部门为空、已删除或不存在，不回退使用账号部门");
            context.addRecord(buildRecord(context, rule, apply, apply.getEmployeeId(),
                    HrTalkGenerateResultEnum.NO_VALID_DEPARTMENT, null));
            return;
        }
        HrTalkEmployeeScopeVo mainRow = findMainRow(scopeRows);
        if (!matchScope(rule, context.getRuleScopes().get(rule.getId()), scopeRows)) {
            context.getGenerationLog().skipped(rule, apply, "员工不符合规则适用范围",
                    StrUtil.format("规则范围={} 员工部门ID={} 员工岗位ID={} 员工类型={}", buildScopeText(rule, context),
                            scopeRows.stream().map(HrTalkEmployeeScopeVo::getDeptId).distinct().collect(Collectors.toList()),
                            scopeRows.stream().map(HrTalkEmployeeScopeVo::getPostId).distinct().collect(Collectors.toList()),
                            scopeRows.get(0).getEmployeeType()));
            context.addRecord(buildRecord(context, rule, apply, apply.getEmployeeId(),
                    HrTalkGenerateResultEnum.SCOPE_NOT_MATCHED, null));
            return;
        }
        // 2. 先解析含备选替代后的实际主谈人，再按同员工同场景同主谈人判重。
        Long interviewerId = resolveInterviewer(rule, mainRow, context, apply);
        if (interviewerId == null) {
            context.addRecord(buildRecord(context, rule, apply, apply.getEmployeeId(),
                    HrTalkGenerateResultEnum.NO_INTERVIEWER, null));
            return;
        }
        // 员工档案ID与账号ID不同，按绑定账号判断双方是否为同一人。
        if (Objects.equals(mainRow.getUserId(), interviewerId)) {
            context.getGenerationLog().skipped(rule, apply, "被面谈人与主谈人为同一人",
                    StrUtil.format("被面谈人账号ID={} 主谈人账号ID={}", mainRow.getUserId(), interviewerId));
            context.addRecord(buildRecord(context, rule, apply, apply.getEmployeeId(),
                    HrTalkGenerateResultEnum.SAME_INTERVIEWER, null));
            return;
        }
        HrTalkGenerateResultEnum blocked = dedupCheck(context, apply, rule, interviewerId);
        if (blocked != null) {
            context.addRecord(buildRecord(context, rule, apply, apply.getEmployeeId(), blocked, null));
            return;
        }
        // 3. 仅成功产出后加入判重集合，无主谈人等失败不提前占位。
        HrTalkTask task = buildGeneratedTask(context, rule, apply, mainRow, interviewerId);
        HrTalkInterviewerTypeEnum interviewerType = HrTalkInterviewerTypeEnum.getByVal(rule.getInterviewerType());
        context.getGenerationLog().interviewerSource(task,
                Objects.equals(interviewerId, primaryInterviewerId(rule, mainRow, context)) && interviewerType != null
                        ? interviewerType.getDesc() : "备选人员");
        context.addTask(task);
        context.addRecord(buildRecord(context, rule, apply, apply.getEmployeeId(),
                HrTalkGenerateResultEnum.GENERATED, task.getId()));
    }

    /**
     * 计算上海本地目标生成时刻：当天使用业务触发时刻，偏移规则固定目标日 02:00。
     */
    private LocalDateTime getGenerationTime(HrTalkApplySourceVo apply, HrTalkRule rule, HrTalkGenerateLog generationLog) {
        if (apply.getTriggerTime() == null) {
            return null;
        }
        HrTalkPlanTimeTypeEnum timeType = HrTalkPlanTimeTypeEnum.getByVal(rule.getPlanTimeType());
        boolean sameDay = timeType == HrTalkPlanTimeTypeEnum.SAME_DAY;
        if (timeType == null || (!sameDay && (rule.getOffsetDays() == null
                || rule.getOffsetDays() < 1 || rule.getOffsetDays() > 999))) {
            generationLog.configurationWarning(rule, "生成时间类型或偏移天数无效，本次不再生成", null);
            return null;
        }
        LocalDateTime businessTriggerTime = businessTime(apply.getTriggerTime());
        return sameDay ? businessTriggerTime : businessTriggerTime.toLocalDate().plusDays(rule.getOffsetDays()).atTime(LocalTime.of(2, 0));
    }

    /**
     * 日志时间统一使用生成判定的上海时区。
     */
    private LocalDateTime businessTime(Date time) {
        return time == null ? null : time.toInstant().atZone(BUSINESS_ZONE).toLocalDateTime();
    }

    /**
     * 适用范围匹配（B7 单选 4 类型：全部/部门任一所属/岗位任一/员工类型任一）
     */
    private boolean matchScope(HrTalkRule rule, List<HrTalkRuleScope> scopes, List<HrTalkEmployeeScopeVo> scopeRows) {
        Integer scopeType = rule.getScopeType();
        if (scopeType == null || HrTalkRuleScopeTypeEnum.ALL_EMPLOYEE.getVal().equals(scopeType)) {
            return true;
        }
        List<HrTalkRuleScope> ruleScopes = scopes == null ? new ArrayList<>() : scopes;
        Set<Long> scopeIds = ruleScopes.stream()
                .filter(scope -> scopeType.equals(scope.getScopeType()))
                .map(HrTalkRuleScope::getScopeId).collect(Collectors.toSet());
        if (scopeIds.isEmpty()) {
            return false;
        }
        for (HrTalkEmployeeScopeVo row : scopeRows) {
            if (HrTalkRuleScopeTypeEnum.DEPT.getVal().equals(scopeType)
                    && row.getDeptId() != null && scopeIds.contains(row.getDeptId())) {
                return true;
            }
            if (HrTalkRuleScopeTypeEnum.POST.getVal().equals(scopeType)
                    && row.getPostId() != null && scopeIds.contains(row.getPostId())) {
                return true;
            }
        }
        if (HrTalkRuleScopeTypeEnum.EMPLOYEE_TYPE.getVal().equals(scopeType)) {
            Integer employeeType = scopeRows.get(0).getEmployeeType();
            return employeeType != null && scopeIds.contains(employeeType.longValue());
        }
        return false;
    }

    /**
     * 去重判定：同员工同场景同实际主谈人存在未完成任务即拦截，含本批次产出；不同主谈人独立生成。
     * 同次提交的规则与申请仍由已有尝试记录保证仅处理一次。
     */
    private HrTalkGenerateResultEnum dedupCheck(HrTalkGenerateContext context, HrTalkApplySourceVo apply,
                                               HrTalkRule rule, Long interviewerId) {
        Long employeeId = apply.getEmployeeId();
        // 1. 批内互斥：本批次已产出的同员工同场景同主谈人任务
        for (HrTalkTask pending : context.getPendingTasks()) {
            if (employeeId.equals(pending.getIntervieweeId()) && Objects.equals(pending.getScene(), rule.getScene())
                    && Objects.equals(pending.getInterviewerId(), interviewerId)) {
                logBlockedTask(context, rule, apply, pending, true);
                return HrTalkGenerateResultEnum.AUTO_TASK_EXISTS;
            }
        }
        // 2. 库内未完成候选（手动/自动区分结果）
        List<HrTalkTask> candidates = context.getCandidatesByEmployee().getOrDefault(employeeId, new ArrayList<>());
        for (HrTalkTask candidate : candidates) {
            if (!Objects.equals(candidate.getScene(), rule.getScene())
                    || !Objects.equals(candidate.getInterviewerId(), interviewerId)) {
                continue;
            }
            logBlockedTask(context, rule, apply, candidate, false);
            return candidate.getTriggerRuleId() == null
                    ? HrTalkGenerateResultEnum.MANUAL_TASK_EXISTS
                    : HrTalkGenerateResultEnum.AUTO_TASK_EXISTS;
        }
        return null;
    }

    /**
     * 打印实际阻断任务；本批次产出仍为待保存状态，不能描述为已落库。
     */
    private void logBlockedTask(HrTalkGenerateContext context, HrTalkRule rule, HrTalkApplySourceVo apply,
                                HrTalkTask task, boolean inBatch) {
        HrTalkStatusEnum status = HrTalkStatusEnum.getByVal(task.getStatus());
        String reason = inBatch ? "本批次已判定生成同场景同主谈人任务（待保存）"
                : task.getTriggerRuleId() == null ? "已有同场景同主谈人未完成手动任务" : "已有同场景同主谈人未完成自动任务";
        context.getGenerationLog().skipped(rule, apply, reason,
                StrUtil.format("面谈场景={} 主谈人ID={} 拦截任务={} 任务ID={} 任务状态={} 来源规则={}({})",
                        rule.getScene(), task.getInterviewerId(), task.getCode(), task.getId(), status == null ? task.getStatus() : status.getDesc(),
                        task.getTriggerRuleId() == null ? "人工创建"
                                : context.getRuleNames().getOrDefault(task.getTriggerRuleId(), "名称未获取"), task.getTriggerRuleId()));
    }

    /**
     * 主谈人解析（§5.2）：直属主管=被面谈人绑定用户的 immediate_leader；部门负责人=
     * 配置部门负责人（TD-7）；指定人员=规则配置账号；主谈人与备选均要求账号启用（禁用/删除视为缺位，
     * R-11），失败按备选人员配置顺序顶替，全部缺位返回 null
     */
    private Long resolveInterviewer(HrTalkRule rule, HrTalkEmployeeScopeVo mainRow, HrTalkGenerateContext context,
                                    HrTalkApplySourceVo apply) {
        Long interviewerId = primaryInterviewerId(rule, mainRow, context);
        if (interviewerId != null && isAccountEnabled(context, interviewerId)) {
            return interviewerId;
        }
        // 备选人员按配置顺序顶替，并保留每个候选的不可用原因。
        List<String> candidateDetails = new ArrayList<>();
        for (HrTalkCandidateUserVo candidate : parseCandidateUsers(rule, context.getGenerationLog())) {
            if (candidate.getUserId() != null && isAccountEnabled(context, candidate.getUserId())) {
                return candidate.getUserId();
            }
            candidateDetails.add(accountStatus(context, candidate.getUserId()));
        }
        HrTalkInterviewerTypeEnum type = HrTalkInterviewerTypeEnum.getByVal(rule.getInterviewerType());
        context.getGenerationLog().skipped(rule, apply, "无法匹配主谈人",
                StrUtil.format("主谈人类型={} 员工账号={} 配置部门ID={} 主谈人={} 备选人员={}",
                        type == null ? rule.getInterviewerType() : type.getDesc(),
                        mainRow.getUserId() == null ? "未绑定" : mainRow.getUserId(), rule.getInterviewerDeptId(),
                        accountStatus(context, interviewerId), candidateDetails.isEmpty()
                                ? context.getGenerationLog().emptyCandidateReason(rule) : candidateDetails));
        return null;
    }

    /**
     * 解析规则主谈人账号，不执行备选回退，用于匹配和日志来源说明。
     */
    private Long primaryInterviewerId(HrTalkRule rule, HrTalkEmployeeScopeVo mainRow, HrTalkGenerateContext context) {
        Long interviewerId = null;
        if (HrTalkInterviewerTypeEnum.DIRECT_MANAGER.getVal().equals(rule.getInterviewerType())) {
            interviewerId = mainRow.getImmediateLeader();
        } else if (HrTalkInterviewerTypeEnum.DEPT_LEADER.getVal().equals(rule.getInterviewerType())) {
            interviewerId = rule.getInterviewerDeptId() == null
                    ? null : context.getDeptLeaderMap().get(rule.getInterviewerDeptId());
        } else if (HrTalkInterviewerTypeEnum.SPECIFIED_USER.getVal().equals(rule.getInterviewerType())) {
            interviewerId = rule.getInterviewerUserId();
        }
        return interviewerId;
    }

    /**
     * 只使用预载快照说明账号不可用原因，不额外查库。
     */
    private String accountStatus(HrTalkGenerateContext context, Long userId) {
        if (userId == null) {
            return "未配置或未匹配到账号";
        }
        SysUser user = context.getUserMap().get(userId);
        return StrUtil.format("账号ID={} 状态={}", userId, user == null ? "不存在或已删除"
                : Integer.valueOf(1).equals(user.getUserStatus()) ? "已禁用" : "启用");
    }

    /**
     * 账号启用校验（R-11：禁用/删除账号不可作为主谈人；user_status=1 禁用，NULL 视为正常兼容存量；
     * 判定阶段无库访问，账号行全部来自预载 userMap，未命中即视为已删除）
     */
    private boolean isAccountEnabled(HrTalkGenerateContext context, Long userId) {
        SysUser user = context.getUserMap().get(userId);
        return user != null && !Integer.valueOf(1).equals(user.getUserStatus());
    }

    /**
     * 解析备选人员 JSON 数组；格式异常终止本次生成，不回退为空备选。
     */
    private List<HrTalkCandidateUserVo> parseCandidateUsers(HrTalkRule rule, HrTalkGenerateLog generationLog) {
        String candidateUsers = rule.getCandidateUsers();
        if (StringUtils.isBlank(candidateUsers)) {
            return new ArrayList<>();
        }
        try {
            return JSON.parseArray(candidateUsers).toJavaList(HrTalkCandidateUserVo.class);
        } catch (Exception e) {
            generationLog.invalidCandidateUsers(rule, e);
            throw new IllegalArgumentException("备选人员配置无效，规则ID=" + rule.getId(), e);
        }
    }

    /**
     * 组装生成任务（预约起止时间保持为空；所属部门=员工主岗 B12；提纲按模板 outlines 组装 HTML TD-10）。
     */
    private HrTalkTask buildGeneratedTask(HrTalkGenerateContext context, HrTalkRule rule,
                                          HrTalkApplySourceVo apply, HrTalkEmployeeScopeVo mainRow,
                                          Long interviewerId) {
        Long tenantId = context.getTenantId();
        HrTalkTask task = new HrTalkTask();
        // 预生成主键与编号：编号服务 billId 非空约束且需与生成记录关联（落库前必须取得 ID）
        task.setId(IdWorker.getId());
        task.setCode(sysCodeRuleBillService.getCodeAndValidRepeat(new GeneratorCodeParamVo(
                SysRuleBillCodeEnum.HR_TALK, BizSourceBillTypeEnum.HR_TALK,
                task.getId(), null, rule.getOrgId(), tenantId)));
        task.setStatus(HrTalkStatusEnum.WAIT_TALK.getVal());
        task.setScene(rule.getScene());
        task.setIntervieweeId(mainRow.getEmployeeId());
        task.setIntervieweeName(mainRow.getEmployeeName());
        task.setIntervieweeUserId(mainRow.getUserId());
        // 所属部门默认员工主岗（B12 研发默认：自动任务无操作人）
        task.setDeptId(mainRow.getDeptId());
        task.setDeptName(mainRow.getDeptName());
        task.setInterviewerId(interviewerId);
        task.setInterviewerName(loadInterviewerName(context, interviewerId));
        task.setPlanStartTime(null);
        task.setPlanEndTime(null);
        task.setPlace(null);
        task.setRecordContent(buildOutlineHtml(context.getTemplateMap().get(rule.getTemplateId())));
        task.setHighRisk(rule.getDefaultHighRisk() != null ? rule.getDefaultHighRisk() : 0);
        task.setNeedSign(rule.getDefaultNeedSign() != null ? rule.getDefaultNeedSign() : 0);
        task.setTriggerRuleId(rule.getId());
        task.setTriggerApply(rule.getTriggerApply());
        task.setTriggerApplyId(apply.getId());
        task.setBaseDate(apply.getTriggerTime());
        task.setTriggerScopeText(buildScopeText(rule, context));
        task.setOrgId(rule.getOrgId());
        task.setTenantId(tenantId);
        task.setCreateBy(-1L);
        // 创建人快照统一"系统创建"口径：列表/详情/漏斗对 createBy=-1 行按 i18n 系统创建展示，落库词与之一致
        task.setCreateName("系统创建");
        return task;
    }

    /**
     * 规则适用范围快照文本（R-11：生成时命中范围随任务固化，规则后续修改不回写；全员工/指定类型+名称串）
     */
    private String buildScopeText(HrTalkRule rule, HrTalkGenerateContext context) {
        Integer scopeType = rule.getScopeType();
        if (scopeType == null || HrTalkRuleScopeTypeEnum.ALL_EMPLOYEE.getVal().equals(scopeType)) {
            return "全部员工";
        }
        String label;
        if (HrTalkRuleScopeTypeEnum.DEPT.getVal().equals(scopeType)) {
            label = "指定部门：";
        } else if (HrTalkRuleScopeTypeEnum.POST.getVal().equals(scopeType)) {
            label = "指定岗位：";
        } else if (HrTalkRuleScopeTypeEnum.EMPLOYEE_TYPE.getVal().equals(scopeType)) {
            label = "指定员工类型：";
        } else {
            label = "指定范围：";
        }
        List<HrTalkRuleScope> scopes = context.getRuleScopes().getOrDefault(rule.getId(), new ArrayList<>());
        String names = scopes.stream()
                .filter(scope -> scopeType.equals(scope.getScopeType()))
                .map(scope -> StringUtils.defaultIfBlank(scope.getScopeName(), String.valueOf(scope.getScopeId())))
                .distinct()
                .collect(Collectors.joining("、"));
        // 快照列宽 varchar(200)，超长截断防落库失败
        String text = label + names;
        return text.length() > SCOPE_TEXT_MAX_LENGTH ? text.substring(0, SCOPE_TEXT_MAX_LENGTH) : text;
    }

    /**
     * 模板提纲 HTML 组装；未配置模板时为空，JSON异常终止本次生成。
     */
    private String buildOutlineHtml(HrTalkTemplate template) {
        if (template == null || StringUtils.isBlank(template.getOutlines())) {
            return null;
        }
        try {
            JSONArray outlines = JSON.parseArray(template.getOutlines());
            StringBuilder html = new StringBuilder();
            for (int i = 0; i < outlines.size(); i++) {
                JSONObject item = outlines.getJSONObject(i);
                html.append("<p>【提纲 ").append(i + 1).append("】")
                        .append(StringUtils.defaultString(item.getString("title"))).append("</p>");
                if (StringUtils.isNotBlank(item.getString("description"))) {
                    html.append("<p>").append(item.getString("description")).append("</p>");
                }
            }
            return html.length() == 0 ? null : html.toString();
        } catch (Exception e) {
            throw new IllegalArgumentException("模板提纲JSON解析失败，模板ID=" + template.getId(), e);
        }
    }

    /**
     * 主谈人姓名换算（优先取预载账号快照，批次内缓存；快照未覆盖的账号兜底查库并缓存）
     */
    private String loadInterviewerName(HrTalkGenerateContext context, Long interviewerId) {
        if (interviewerId == null) {
            return null;
        }
        if (context.getInterviewerNameMap() == null) {
            context.setInterviewerNameMap(new LinkedHashMap<>());
        }
        return context.getInterviewerNameMap().computeIfAbsent(interviewerId, id -> {
            SysUser user = context.getUserMap().get(id);
            if (user == null) {
                // 兜底：任务主谈人姓名快照换算（非判定阶段，不触犯 LOOP001——缓存保证每账号至多一次）
                user = sysUserMapper.selectById(id);
            }
            return user != null ? user.getRealName() : null;
        });
    }

    /**
     * 组装生成记录（幂等：同 rule+apply+submitTime+result 仅一行，由上下文与唯一索引双重保证）
     */
    private HrTalkGenerateRecord buildRecord(HrTalkGenerateContext context, HrTalkRule rule,
                                             HrTalkApplySourceVo apply, Long employeeId,
                                             HrTalkGenerateResultEnum result, Long taskId) {
        HrTalkGenerateRecord record = new HrTalkGenerateRecord();
        record.setRuleId(rule.getId());
        record.setApplyId(apply.getId());
        record.setEmployeeId(employeeId);
        record.setEmployeeName(apply.getEmployeeName());
        record.setBaseDate(apply.getTriggerTime());
        record.setSubmitTime(apply.getTriggerTime());
        record.setResult(result.getVal());
        record.setTaskId(taskId);
        record.setOrgId(rule.getOrgId());
        record.setTenantId(context.getTenantId());
        return record;
    }

    /**
     * 批量提交生成记录（内存幂等去重已在上下文完成；唯一索引兜底并发，冲突降级逐条）
     */
    private void saveRecordsBatch(HrTalkGenerateContext context) {
        List<HrTalkGenerateRecord> records = context.getPendingRecords();
        if (CollUtil.isEmpty(records)) {
            return;
        }
        try {
            hrTalkGenerateRecordMapper.insert(records);
        } catch (Exception e) {
            // 保留逐条降级写入，不将所有写入异常都误报为唯一键冲突。
            context.getGenerationLog().warning(StrUtil.format("生成审计记录批量写入失败，降级逐条写入，数量={}", records.size()), e);
            for (HrTalkGenerateRecord record : records) {
                try {
                    hrTalkGenerateRecordMapper.insert(record);
                } catch (Exception exception) {
                    context.getGenerationLog().warning(StrUtil.format(
                            "生成审计记录逐条写入未确认（可能已由其他批次写入），规则ID={} 申请ID={} 判定结果={}，任务保存结果独立记录",
                            record.getRuleId(), record.getApplyId(), record.getResult()), exception);
                }
            }
        }
    }

    /**
     * 生成消息推送（R-11：任务生成后通知主谈人处理；跑批无登录态，直接以任务租户/组织构建参数；
     * 单条失败仅告警不中断，不影响已生成任务）
     */
    private void pushGenerateMessages(HrTalkGenerateContext context) {
        List<HrTalkTask> tasks = context.getPendingTasks();
        if (CollUtil.isEmpty(tasks)) {
            return;
        }
        for (HrTalkTask task : tasks) {
            try {
                if (task.getInterviewerId() == null) {
                    continue;
                }
                MessagePushParam pushParam = new MessagePushParam(List.of(task.getInterviewerId()),
                        task.getTenantId(), task.getOrgId());
                pushParam.setBodyParam(new MessageBodyParam(new Object[]{task.getCode()}));
                pushParam.addMessageJump(task.getId(), BizSourceBillTypeEnum.HR_TALK, task.getCode(), null);
                // 跑批线程无登录态：asyncPushMessage 直接使用任务租户/组织，syncPushMessage 会取当前登录人抛异常
                MessagePushUtil.asyncPushMessage(MessageKeyEnum.HR_TALK_GENERATE_MSG, pushParam);
            } catch (Exception e) {
                context.getGenerationLog().notificationFailed(task, e);
            }
        }
    }

    /**
     * 批量回写生成审计时间，不刷新人工维护的规则修改时间。
     */
    private void updateRuleGenerateTime(List<HrTalkRule> rules) {
        List<Long> ruleIds = rules.stream().map(HrTalkRule::getId).collect(Collectors.toList());
        hrTalkRuleMapper.updateLastGenerateTime(ruleIds, new Date());
    }

    /**
     * 取主岗行（is_main=1；无主岗行时取第一行兜底）
     */
    private HrTalkEmployeeScopeVo findMainRow(List<HrTalkEmployeeScopeVo> rows) {
        for (HrTalkEmployeeScopeVo row : rows) {
            if (Integer.valueOf(1).equals(row.getIsMain())) {
                return row;
            }
        }
        return rows.get(0);
    }
}
