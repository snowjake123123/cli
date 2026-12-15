package com.huake.erp.hr.service;

import com.huake.erp.hr.entity.HrTalkGenerateRecord;
import com.huake.erp.hr.entity.HrTalkRuleScope;
import com.huake.erp.hr.entity.HrTalkTask;
import com.huake.erp.hr.entity.HrTalkTemplate;
import com.huake.erp.hr.vo.resp.HrTalkEmployeeScopeVo;
import com.huake.erp.user.entity.SysUser;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 面谈跑批单租户判定上下文（GGXM-2771 重构：申请单驱动，批量预载集合 + 待提交产出，纯内存判定阶段的数据载体）
 *
 * @author 杨海生
 * @since 2026-09-14
 */
@Getter
@Setter
@ToString
public class HrTalkGenerateContext {

    /**
     * 当前租户id
     */
    private Long tenantId;

    /**
     * 当前生成批次的运行日志与判定统计，不参与生成资格判断。
     */
    private HrTalkGenerateLog generationLog;

    /**
     * 未完成任务来源规则名称，用于解释拦截原因，包含已停用的规则。
     */
    private Map<Long, String> ruleNames = new HashMap<>();

    /**
     * 去重候选任务（员工档案id → 未完成候选任务集合，仅 待面谈/进行中/待确认）
     */
    private Map<Long, List<HrTalkTask>> candidatesByEmployee = new HashMap<>();

    /**
     * 模板快照集合（模板id → 模板实体，容错：不存在不生成提纲）
     */
    private Map<Long, HrTalkTemplate> templateMap = new HashMap<>();

    /**
     * 员工范围匹配行（员工档案id → 部门岗位行集合，每部门一行）
     */
    private Map<Long, List<HrTalkEmployeeScopeVo>> employeeScopes = new HashMap<>();

    /**
     * 已存在的同次提交审计键集合（ruleId:applyId:submitTime:result，仅防重复记录）
     */
    private Set<String> existingRecordKeys = new HashSet<>();

    /**
     * 已有尝试标记或最终结果的规则、申请与提交时刻组合，同次提交不再重复处理。
     */
    private Set<String> processedRuleApplyKeys = new HashSet<>();

    /**
     * 规则适用范围行（规则id → 范围行集合）
     */
    private Map<Long, List<HrTalkRuleScope>> ruleScopes = new HashMap<>();

    /**
     * 主谈人姓名缓存（账号id → 姓名，判定阶段避免重复查库）
     */
    private Map<Long, String> interviewerNameMap = new LinkedHashMap<>();

    /**
     * 部门负责人缓存（部门id → 负责人账号id，规则判定阶段批量预载）
     */
    private Map<Long, Long> deptLeaderMap = new HashMap<>();

    /**
     * 账号快照集合（账号id → 账号行，主谈人/备选启用校验与姓名换算共用，判定阶段批量预载）
     */
    private Map<Long, SysUser> userMap = new HashMap<>();

    /**
     * 待提交任务产出（判定阶段追加，批量提交阶段一次写入）
     */
    private List<HrTalkTask> pendingTasks = new ArrayList<>();

    /**
     * 待提交生成记录产出（判定阶段追加，批量提交阶段幂等写入）
     */
    private List<HrTalkGenerateRecord> pendingRecords = new ArrayList<>();

    /**
     * 追加首条判定审计记录；同键已存在时保留原记录，不影响本次任务生成。
     *
     * @param record 生成记录
     */
    public void addRecord(HrTalkGenerateRecord record) {
        String key = recordKey(record.getRuleId(), record.getApplyId(), record.getSubmitTime(), record.getResult());
        if (this.existingRecordKeys.contains(key)) {
            return;
        }
        this.existingRecordKeys.add(key);
        this.pendingRecords.add(record);
    }

    /**
     * 追加一条待生成任务产出
     *
     * @param task 生成的任务
     */
    public void addTask(HrTalkTask task) {
        this.pendingTasks.add(task);
    }

    /**
     * 规则、申请与提交时刻组合键，区分撤回后再次提交。
     *
     * @param ruleId 规则id
     * @param applyId 申请单id
     * @param submitTime 本次成功提交时刻（上海时区，精确到秒）
     * @return 规则、申请与提交时刻组合键
     */
    public static String ruleApplyKey(Long ruleId, String applyId, Date submitTime) {
        return ruleId + ":" + applyId + ":" + (submitTime == null ? null : submitTime.getTime());
    }

    /**
     * 生成记录幂等键（ruleId:applyId:submitTime:result）
     *
     * @param ruleId  规则id
     * @param applyId 申请单id
     * @param submitTime 本次成功提交时刻（上海时区，精确到秒）
     * @param result  判定结果
     * @return 幂等键
     */
    public static String recordKey(Long ruleId, String applyId, Date submitTime, Integer result) {
        return ruleApplyKey(ruleId, applyId, submitTime) + ":" + result;
    }
}
