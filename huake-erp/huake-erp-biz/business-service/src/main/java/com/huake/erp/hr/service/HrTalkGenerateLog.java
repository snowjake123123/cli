package com.huake.erp.hr.service;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.huake.erp.hr.entity.HrTalkRule;
import com.huake.erp.hr.entity.HrTalkTask;
import com.huake.erp.hr.enums.HrTalkTriggerApplyEnum;
import com.huake.erp.hr.vo.resp.HrTalkApplySourceVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 面谈单租户生成批次的判定日志与规则汇总，事务提交后才记录生成成功。
 *
 * @author 杨海生
 * @since 2026-11-03
 */
@Slf4j
public class HrTalkGenerateLog implements TransactionSynchronization {

    /**
     * 仅用于关联运行日志的批次标识，不作为业务主键。
     */
    private final String batchId = IdUtil.fastSimpleUUID();

    /**
     * 本批次处理的租户。
     */
    private final Long tenantId;

    /**
     * 即时提交指定的申请单；定时扫描时为空。
     */
    private final Long applyId;

    /**
     * 本批次触发来源。
     */
    private final String source;

    /**
     * 本批次执行的规则快照。
     */
    private final List<HrTalkRule> rules;

    /**
     * 规则对应的未生成原因及次数，异常单独以“执行异常”统计。
     */
    private final Map<Long, Map<String, Integer>> reasonCounts = new LinkedHashMap<>();

    /**
     * 没有可扫描申请或取数失败时的规则级说明。
     */
    private final Map<Long, String> ruleNotes = new HashMap<>();

    /**
     * 取数失败的规则，避免零申请时的汇总被误读为执行成功。
     */
    private final Set<Long> failedSourceRules = new HashSet<>();

    /**
     * 备选配置解析失败的规则，区分未配置、空列表和解析异常。
     */
    private final Set<Long> invalidCandidateRules = new HashSet<>();

    /**
     * 任务对应的主谈人来源，区分规则主谈人与备选人员。
     */
    private final Map<Long, String> interviewerSources = new HashMap<>();

    /**
     * 已判定生成的任务集合，与原生成上下文共享，只读统计。
     */
    private List<HrTalkTask> pendingTasks = List.of();

    /**
     * 保存返回成功的任务；事务内仍需等待提交确认。
     */
    private List<HrTalkTask> savedTasks = List.of();

    /**
     * 是否通过原有事务的完成回调输出最终结果。
     */
    private final boolean transactional;

    /**
     * 批次开始时间，单位毫秒。
     */
    private final long startTime = System.currentTimeMillis();

    /**
     * 最后进入的执行阶段，异常时用于定位失败位置。
     */
    private String stage = "申请取数";

    /**
     * 是否执行完原有全部生成步骤。
     */
    private boolean completed;

    /**
     * 开始记录批次；仅注册日志回调，不改变原有事务边界。
     *
     * @param tenantId 当前租户
     * @param rules 执行规则
     * @param applyId 即时触发指定申请单，定时扫描为空
     */
    public HrTalkGenerateLog(Long tenantId, List<HrTalkRule> rules, Long applyId) {
        this.tenantId = tenantId;
        this.rules = rules;
        this.applyId = applyId;
        this.source = applyId == null ? "定时扫描" : "业务事件";
        this.transactional = TransactionSynchronizationManager.isActualTransactionActive()
                && TransactionSynchronizationManager.isSynchronizationActive();
        rules.forEach(rule -> reasonCounts.put(rule.getId(), new LinkedHashMap<>()));
        if (transactional) {
            TransactionSynchronizationManager.registerSynchronization(this);
        }
        log.info("[面谈生成][开始] 批次={} 来源={} 租户ID={} 指定申请ID={} 启用规则数={}",
                batchId, source, tenantId, applyId, rules.size());
    }

    /**
     * 记录一条申请当前实际命中的未生成原因。
     *
     * @param rule 当前规则
     * @param apply 当前申请
     * @param reason 未生成原因
     * @param detail 判断依据
     */
    public void skipped(HrTalkRule rule, HrTalkApplySourceVo apply, String reason, String detail) {
        reasonCounts.get(rule.getId()).merge(reason, 1, Integer::sum);
        if ("无法匹配主谈人".equals(reason)) {
            log.warn("[面谈生成][未生成] {} 原因={} 依据={}", identity(rule, apply), reason, detail);
        } else {
            log.info("[面谈生成][未生成] {} 原因={} 依据={}", identity(rule, apply), reason, detail);
        }
    }

    /**
     * 记录影响生成的配置异常，可与主谈人备选回退并存。
     *
     * @param rule 当前规则
     * @param reason 异常配置及处理方式
     * @param exception 配置解析异常，没有异常对象时为空
     */
    public void configurationWarning(HrTalkRule rule, String reason, Exception exception) {
        log.warn("[面谈生成][配置异常] {} 原因={}", identity(rule, null), reason, exception);
    }

    /**
     * 记录备选配置解析失败；当前候选已消耗机会，终止生成。
     *
     * @param rule 当前规则
     * @param exception 解析异常
     */
    public void invalidCandidateUsers(HrTalkRule rule, Exception exception) {
        invalidCandidateRules.add(rule.getId());
        configurationWarning(rule, "备选人员配置解析失败，本次停止生成且不重试", exception);
    }

    /**
     * 说明没有可检查备选人员的具体原因。
     *
     * @param rule 当前规则
     * @return 备选配置状态
     */
    public String emptyCandidateReason(HrTalkRule rule) {
        return invalidCandidateRules.contains(rule.getId()) ? "配置解析失败"
                : StrUtil.isBlank(rule.getCandidateUsers()) ? "未配置" : "配置列表为空";
    }

    /**
     * 记录不改变原有生成结果的辅助信息失败。
     *
     * @param reason 降级原因及处理方式
     * @param exception 原始异常
     */
    public void warning(String reason, Exception exception) {
        log.warn("[面谈生成][处理告警] 批次={} 来源={} 租户ID={} 阶段={} 原因={}",
                batchId, source, tenantId, stage, reason, exception);
    }

    /**
     * 通知提交失败独立于任务保存结果；异步投递最终结果由消息链路负责。
     *
     * @param task 已判定生成的任务
     * @param exception 通知提交异常
     */
    public void notificationFailed(HrTalkTask task, Exception exception) {
        log.warn("[面谈生成][通知提交失败] 批次={} 来源={} 租户ID={} 组织ID={} 规则ID={} 任务ID={} 面谈任务={} 主谈人ID={} 说明=不代表任务生成失败",
                batchId, source, tenantId, task.getOrgId(), task.getTriggerRuleId(), task.getId(), task.getCode(),
                task.getInterviewerId(), exception);
    }

    /**
     * 记录单申请生成异常，保留原有候选隔离。
     *
     * @param rule 当前规则
     * @param apply 当前申请
     * @param exception 生成异常
     */
    public void candidateFailed(HrTalkRule rule, HrTalkApplySourceVo apply, Exception exception) {
        reasonCounts.get(rule.getId()).merge("执行异常", 1, Integer::sum);
        log.error("[面谈生成][执行异常] {} 阶段={}", identity(rule, apply), stage, exception);
    }

    /**
     * 记录申请类型取数异常，避免将取数失败误记为没有申请。
     *
     * @param type 申请类型
     * @param exception 取数异常
     */
    public void sourceFailed(HrTalkTriggerApplyEnum type, Exception exception) {
        rules.stream().filter(rule -> Objects.equals(rule.getTriggerApply(), type.getVal()))
                .forEach(rule -> {
                    failedSourceRules.add(rule.getId());
                    ruleNotes.put(rule.getId(), "申请取数失败，详见同批次执行异常");
                });
        log.error("[面谈生成][执行异常] 批次={} 来源={} 租户ID={} 申请类型={} 指定申请ID={} 阶段=申请取数",
                batchId, source, tenantId, type.getDesc(), applyId, exception);
    }

    /**
     * 说明规则未扫描到申请的原因，不虚构被 SQL 过滤的具体申请状态。
     *
     * @param rule 当前规则
     */
    public void noApplies(HrTalkRule rule) {
        String reason = Objects.equals(rule.getTriggerApply(), HrTalkTriggerApplyEnum.PERFORMANCE_IMPROVE_APPLY.getVal())
                ? "当前绩改申请尚无数据源，无法生成" : "未查到符合扫描条件的申请（申请状态、业务触发时间、取消及删除条件）";
        if (ruleNotes.putIfAbsent(rule.getId(), reason) == null) {
            log.info("[面谈生成][未生成] {} 原因={}", identity(rule, null), reason);
        }
    }

    /**
     * 标记当前执行阶段，仅用于失败定位。
     *
     * @param stage 执行阶段
     */
    public void stage(String stage) {
        this.stage = stage;
    }

    /**
     * 跟踪原有待生成集合，不修改任务内容。
     *
     * @param tasks 待生成任务
     */
    public void trackTasks(List<HrTalkTask> tasks) {
        this.pendingTasks = tasks;
    }

    /**
     * 保留最终主谈人的来源，供成功日志展示。
     *
     * @param task 已判定生成的任务
     * @param interviewerSource 主谈人来源
     */
    public void interviewerSource(HrTalkTask task, String interviewerSource) {
        interviewerSources.put(task.getId(), interviewerSource);
    }

    /**
     * 保存成功后记录待确认结果；无外层事务时保存已提交，可以立即打印成功。
     *
     * @param saved 批量保存返回结果
     */
    public void tasksSaved(boolean saved) {
        if (saved) {
            savedTasks = List.copyOf(pendingTasks);
        }
        if (!transactional) {
            logSavedTasks();
        }
    }

    /**
     * 结束批次；事务内的成功与汇总延迟到事务完成回调。
     *
     * @param completed 原生成流程是否全部执行完成
     */
    public void complete(boolean completed) {
        this.completed = completed;
        if (!transactional) {
            logSummary(STATUS_COMMITTED);
        }
    }

    /**
     * 根据实际提交结果记录成功或回滚，禁止将待保存任务当成已生成。
     *
     * @param status Spring 事务最终状态
     */
    @Override
    public void afterCompletion(int status) {
        if (status == STATUS_COMMITTED) {
            logSavedTasks();
        } else {
            savedTasks = List.of();
        }
        logSummary(status);
    }

    private String identity(HrTalkRule rule, HrTalkApplySourceVo apply) {
        return StrUtil.format("{} 员工={}({}) 申请ID={}", ruleIdentity(rule),
                apply == null ? "-" : apply.getEmployeeName(), apply == null ? "-" : apply.getEmployeeId(),
                apply == null ? applyId : apply.getId());
    }

    private String ruleIdentity(HrTalkRule rule) {
        HrTalkTriggerApplyEnum type = HrTalkTriggerApplyEnum.getByVal(rule.getTriggerApply());
        return StrUtil.format("批次={} 来源={} 租户ID={} 组织ID={} 规则={}({}) 申请类型={}",
                batchId, source, tenantId, rule.getOrgId(), rule.getRuleName(), rule.getId(),
                type == null ? rule.getTriggerApply() : type.getDesc());
    }

    private void logSavedTasks() {
        Map<Long, HrTalkRule> ruleMap = new HashMap<>();
        rules.forEach(rule -> ruleMap.put(rule.getId(), rule));
        for (HrTalkTask task : savedTasks) {
            HrTalkRule rule = ruleMap.get(task.getTriggerRuleId());
            log.info("[面谈生成][生成成功] {} 员工={}({}) 申请ID={} 面谈任务={} 任务ID={} 主谈人={}({}) 主谈人来源={}",
                    ruleIdentity(rule), task.getIntervieweeName(), task.getIntervieweeId(), task.getTriggerApplyId(),
                    task.getCode(), task.getId(), task.getInterviewerName(), task.getInterviewerId(), interviewerSources.get(task.getId()));
        }
    }

    /**
     * 未确认数量包含批量保存中断或事务回滚的任务，不能等同于已生成或断言为未落库。
     */
    private void logSummary(int status) {
        String result = status == STATUS_ROLLED_BACK ? "事务已回滚"
                : status == STATUS_UNKNOWN ? "事务结果未知" : completed ? "处理完成" : "处理中断";
        if (!completed || status != STATUS_COMMITTED) {
            log.warn("[面谈生成][批次异常] 批次={} 来源={} 租户ID={} 阶段={} 结果={} 已确认保存={}",
                    batchId, source, tenantId, stage, result, savedTasks.size());
        }
        for (HrTalkRule rule : rules) {
            Map<String, Integer> counts = reasonCounts.get(rule.getId());
            int errors = counts.getOrDefault("执行异常", 0);
            int skipped = counts.values().stream().mapToInt(Integer::intValue).sum() - errors;
            long planned = pendingTasks.stream().filter(task -> Objects.equals(task.getTriggerRuleId(), rule.getId())).count();
            long saved = savedTasks.stream().filter(task -> Objects.equals(task.getTriggerRuleId(), rule.getId())).count();
            log.info("[面谈生成][规则汇总] {} 检查申请={} 生成成功={} 未生成={} 候选异常={} 取数异常={} 生成未确认={} 判定结果={} 规则说明={} 结果={} 耗时={}ms",
                    ruleIdentity(rule), planned + skipped + errors, saved, skipped, errors,
                    failedSourceRules.contains(rule.getId()), planned - saved, counts, ruleNotes.getOrDefault(rule.getId(), "-"),
                    failedSourceRules.contains(rule.getId()) ? "申请取数失败" : result, System.currentTimeMillis() - startTime);
        }
    }
}
