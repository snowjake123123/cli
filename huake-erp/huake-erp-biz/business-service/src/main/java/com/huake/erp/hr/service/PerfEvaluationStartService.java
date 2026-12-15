package com.huake.erp.hr.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.StrPool;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.common.tools.util.DateFormatUtil;
import com.huake.erp.hr.entity.PerfEvaluation;
import com.huake.erp.hr.entity.PerfEvaluatorObvious;
import com.huake.erp.hr.entity.PerfEvaluatorObviousRule;
import com.huake.erp.hr.entity.PerfExaminationRuleSnapshot;
import com.huake.erp.hr.entity.scheme.PerfSchemeBase;
import com.huake.erp.hr.entity.scheme.PerfSchemeContent;
import com.huake.erp.hr.entity.scheme.PerfSchemeExamCandidate;
import com.huake.erp.hr.enums.EvaluationStatusEnum;
import com.huake.erp.hr.service.scheme.PerfSchemeContentService;
import com.huake.erp.hr.service.scheme.PerfSchemeExamCandidateService;
import com.huake.erp.hr.service.scheme.PerfSchemeService;
import com.huake.erp.hr.vo.resp.NextAppraiserRespVo;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.compress.utils.Lists;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 绩效评估开始服务类
 *
 * @author heyangyang
 * @since 2024-08-20
 */
@Service
@Slf4j
public class PerfEvaluationStartService {
    @Resource
    private PerfSchemeService perfSchemeService;
    @Resource
    private PerfSchemeContentService perfSchemeContentService;
    @Resource
    private PerfExaminationRuleSnapshotService ruleSnapshotService;
    @Resource
    private PerfSchemeExamCandidateService perfSchemeExamCandidateService;
    @Resource
    private PerfEvaluationService perfEvaluationService;
    @Resource
    private PerfEvaluatorObviousService perfEvaluatorObviousService;
    @Resource
    private PerfEvaluatorObviousRuleService perfEvaluatorObviousRuleService;
    @Resource
    private SysCodeRuleBillService codeRuleBillService;
    @Resource
    private SysUserService sysUserService;

    /**
     * 开始绩效考核
     *
     * @param schemeIds 考核方案id集合
     */
    @Transactional
    public void evaluate(Set<Long> schemeIds) {
        if (CollUtil.isEmpty(schemeIds)) {
            return;
        }
        List<PerfSchemeBase> perfSchemeBases = perfSchemeService.selectByIdsIgnoreUser(schemeIds);

        // 判断是否存在分发记录
        List<Long> evaluationSchemeIdList = perfEvaluationService.countBySchemeIds(schemeIds);
        perfSchemeBases = perfSchemeBases.stream().filter(schemeBase -> !evaluationSchemeIdList
                .contains(schemeBase.getId())).toList();

        Map<Long, List<PerfSchemeBase>> perfSechemeBaseMap = perfSchemeBases.stream()
                .collect(Collectors.groupingBy(PerfSchemeBase::getOrgId));
        // 被考核人信息
        List<PerfEvaluation> perfEvaluationList = new ArrayList<>();
        // 评估人信息
        List<PerfEvaluatorObvious> perfEvaluatorObviousList = new ArrayList<>();
        // 评估人细则
        List<PerfEvaluatorObviousRule> perfEvaluatorObviousRuleList = new ArrayList<>();
        // 遍历每个组织的考核方案信息
        for (Map.Entry<Long, List<PerfSchemeBase>> entry : perfSechemeBaseMap.entrySet()) {
            Long orgId = entry.getKey();
            List<Long> orgSchemeIds = entry.getValue().stream().map(PerfSchemeBase::getId).distinct().toList();
            // 绩效快照设置
            PerfExaminationRuleSnapshot snapshotRule;
            try {
                snapshotRule = ruleSnapshotService.getSnapshotId(orgId);
            } catch (Exception e) {
                log.error("绩效方案下发 获取快照失败 组织id:{}", orgId, e);
                continue;
            }

            // 获取被考核人信息
            List<PerfSchemeExamCandidate> perfSchemeExamCandidates = getPerfSchemeExamCandidates(entry.getValue());
            if (CollUtil.isEmpty(perfSchemeExamCandidates)) {
                continue;
            }

            // 方案细则
            List<PerfSchemeContent> perfSchemeContentList = perfSchemeContentService.listBySchemeIds(orgSchemeIds);
            Map<Long, List<PerfSchemeContent>> perfSchemeContentMap = perfSchemeContentList.stream()
                    .collect(Collectors.groupingBy(PerfSchemeContent::getSchemeId));

            Map<Long, PerfSchemeBase> schemeBaseMap = perfSchemeBases.stream()
                    .collect(Collectors.toMap(PerfSchemeBase::getId, Function.identity()));
            for (PerfSchemeExamCandidate perfSchemeExamCandidate : perfSchemeExamCandidates) {
                // 查询绩效规则是否开启自评
                Boolean enableSelfEvaluation = ruleSnapshotService.getEnableSelfEvaluation(snapshotRule);
                // 获取首个评分人信息 如果开启自评获取自评人信息，否则获取首个评分人信息
                NextAppraiserRespVo firstAppraiser = perfEvaluationService.getFirstAppraiser(snapshotRule, perfSchemeExamCandidate.getUserId(), orgId);
                // 获取被考核人信息
                PerfEvaluation perfEvaluation = getPerfEvaluation(snapshotRule, perfSchemeExamCandidate, schemeBaseMap, firstAppraiser, enableSelfEvaluation);
                perfEvaluationList.add(perfEvaluation);

                // 如果评估任务已过期 且 评分人信息为空 则不生成评估人记录 ps:此种场景在自评关闭且被考核人上级查询不到时存在
                if (!(EvaluationStatusEnum.OVERDUE.getValue().equals(perfEvaluation.getEvaluationStatus()) && perfEvaluation.getAppraiserId() == null)) {
                    // 获取自评人信息
                    PerfEvaluatorObvious perfEvaluatorObvious = getPerfEvaluatorObvious(perfEvaluation, snapshotRule, firstAppraiser, enableSelfEvaluation);
                    perfEvaluatorObviousList.add(perfEvaluatorObvious);

                    // 获取考核细则
                    List<PerfEvaluatorObviousRule> perfEvaluatorObviousRules = perfEvaluationService.getPerfEvaluatorObviousRules(
                            perfEvaluatorObvious, perfSchemeContentMap.get(perfSchemeExamCandidate.getSchemeId()));
                    perfEvaluatorObviousRuleList.addAll(perfEvaluatorObviousRules);
                }
            }
        }

        // 更新考核方案状态
        perfSchemeService.updateDistributeStatus(schemeIds);

        // 无考核人员时处理
        if (CollUtil.isEmpty(perfEvaluationList)) {
            log.info("无考核人员");
            return;
        }
        // 被考核人信息添加
        perfEvaluationService.getBaseMapper().insertBatch(perfEvaluationList);

        // 评估人信息添加
        if (CollUtil.isNotEmpty(perfEvaluatorObviousList)) {
            perfEvaluatorObviousService.getBaseMapper().insertBatch(perfEvaluatorObviousList);
        }

        // 评估人细则添加
        if (CollUtil.isNotEmpty(perfEvaluatorObviousRuleList)) {
            perfEvaluatorObviousRuleService.getBaseMapper().insertBatch(perfEvaluatorObviousRuleList);
        }

        // 分发后消息通知
        toBeRatedMessage(perfEvaluationList);
    }


    /**
     * 获取评分人信息
     *
     * @param perfEvaluation       被评分信息
     * @param snapshotRule         绩效设置快照信息
     * @param firstAppraiser       首个评分人信息
     * @param enableSelfEvaluation 是否开启自评
     * @return 评分人信息
     */
    private PerfEvaluatorObvious getPerfEvaluatorObvious(PerfEvaluation perfEvaluation,
                                                         PerfExaminationRuleSnapshot snapshotRule,
                                                         NextAppraiserRespVo firstAppraiser,
                                                         Boolean enableSelfEvaluation) {

        int subscript = NumberConstants.ZERO;
        // 如果未开启自评 获取一级评分人信息
        if (Boolean.FALSE.equals(enableSelfEvaluation)) {
            subscript = NumberConstants.ONE;
        }

        Integer scoreRatio = snapshotRule.getRuleData().getScoreSetting().getScoreList().get(subscript).getScoreRatio();
        int otherRation = 0;
        for (int i = subscript; i <= firstAppraiser.getSubscript(); i++) {
            otherRation += snapshotRule.getRuleData().getScoreSetting().getScoreList().get(i).getScoreRatio();
        }
        PerfEvaluatorObvious perfEval = new PerfEvaluatorObvious();
        perfEval.setEvaluationId(perfEvaluation.getEvaluationId());
        perfEval.setAppraiserId(firstAppraiser.getAppraiserId());
        perfEval.setLevel(subscript);
        perfEval.setSubscript(firstAppraiser.getSubscript());
        perfEval.setPrimaryProportion(scoreRatio);
        perfEval.setSecondaryProportion(otherRation);
        perfEval.setTertiaryProportion(otherRation);
        perfEval.setEvaluationStatus(EvaluationStatusEnum.NOT_EVALUATED.getValue());
        perfEval.setScore(null);
        perfEval.setObviousId(IdWorker.getId(perfEval));
        perfEvaluation.setObviousId(perfEval.getObviousId());
        perfEval.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
        perfEval.setCreateTime(new Date());
        perfEval.setUpdateTime(new Date());
        perfEval.setCreateBy(CommonConstants.SYSTEM_BY);
        perfEval.setUpdateBy(CommonConstants.SYSTEM_BY);
        return perfEval;
    }

    /**
     * 获取评估人信息
     *
     * @param snapshotRule            绩效快照
     * @param perfSchemeExamCandidate 评估人
     * @param schemeBaseMap           方案表
     * @param firstAppraiser          首个评分人信息
     * @param enableSelfEvaluation    是否开启自评
     * @return 被考核人信息
     */
    private PerfEvaluation getPerfEvaluation(PerfExaminationRuleSnapshot snapshotRule,
                                             PerfSchemeExamCandidate perfSchemeExamCandidate,
                                             Map<Long, PerfSchemeBase> schemeBaseMap,
                                             NextAppraiserRespVo firstAppraiser,
                                             Boolean enableSelfEvaluation) {
        PerfSchemeBase schemeBase = schemeBaseMap.get(perfSchemeExamCandidate.getSchemeId());
        Long orgId = schemeBase.getOrgId();
        Long tenantId = schemeBase.getTenantId();
        PerfEvaluation perfEvaluation = new PerfEvaluation();
        perfEvaluation.setEvaluationId(IdWorker.getId(perfEvaluation));

        // 获取编码
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.PERFORMANCE_EVALUATION,
                BizSourceBillTypeEnum.PERF_EVALUATION, perfEvaluation.getEvaluationId(), StringUtils.EMPTY, orgId, tenantId);
        perfEvaluation.setEvaluationCode(codeRuleBillService.getCodeAndValidRepeat(paramVo));
        // 评估主题的规则： 姓名（部门+岗位)+考核周期 如： 贺洋洋(产品事业部-Java工程师)-23年1季度
        StringBuilder builder = new StringBuilder(perfSchemeExamCandidate.getUserName());
        if (StringUtils.isNotBlank(perfSchemeExamCandidate.getDeptName()) && StringUtils.isNotBlank(perfSchemeExamCandidate.getPostName())) {
            builder.append("(").append(perfSchemeExamCandidate.getDeptName());
            builder.append(StrPool.DASHED)
                    .append(perfSchemeExamCandidate.getPostName());
            builder.append(")");
        } else if (StringUtils.isNotBlank(perfSchemeExamCandidate.getDeptName())) {
            builder.append("(").append(perfSchemeExamCandidate.getDeptName());
            builder.append(")");
        } else if (StringUtils.isNotBlank(perfSchemeExamCandidate.getPostName())) {
            builder.append("(").append(perfSchemeExamCandidate.getPostName());
            builder.append(")");
        }
        if (StringUtils.isNotBlank(schemeBase.getCycleTimeStr())) {
            builder.append(StrPool.DASHED)
                    .append(schemeBase.getCycleTimeStr());
        }
        perfEvaluation.setEvaluationName(builder.toString());
        perfEvaluation.setSchemeId(perfSchemeExamCandidate.getSchemeId());
        perfEvaluation.setSnapshotId(snapshotRule.getRuleSnapshotId());
        perfEvaluation.setAssessorId(perfSchemeExamCandidate.getUserId());
        perfEvaluation.setEvaluationStatus(EvaluationStatusEnum.NOT_EVALUATED.getValue());

        // 被考核人ID
        int ruleIndex = NumberConstants.ZERO;
        // 判断是否开启自评 如未开启 则获取下一级评分人信息
        if (Boolean.FALSE.equals(enableSelfEvaluation)) {
            ruleIndex = NumberConstants.ONE;
        }

        perfEvaluation.setAppraiserId(firstAppraiser.getAppraiserId());
        perfEvaluation.setPostName(perfSchemeExamCandidate.getPostName());
        perfEvaluation.setDeptName(perfSchemeExamCandidate.getDeptName());
        Integer scoreDeadline = snapshotRule.getRuleData().getScoreSetting().getScoreList().get(ruleIndex).getScoreDeadline();
        perfEvaluation.setFailureDate(DateFormatUtil.addDayLatestTime(new Date(), scoreDeadline));
        perfEvaluation.setExamineScore(null);
        perfEvaluation.setBasicScore(null);
        perfEvaluation.setExistsOverdue(Boolean.FALSE);
        perfEvaluation.setExamineCoefficient(null);
        perfEvaluation.setExamineLevel(StringUtils.EMPTY);
        perfEvaluation.setCreateBy(CommonConstants.SYSTEM_BY);
        perfEvaluation.setCreateTime(new Date());
        perfEvaluation.setUpdateBy(CommonConstants.SYSTEM_BY);
        perfEvaluation.setUpdateTime(new Date());
        perfEvaluation.setOrgId(orgId);
        perfEvaluation.setTenantId(tenantId);
        perfEvaluation.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());

        // 如果没有评分人 设置已逾期
        if (perfEvaluation.getAppraiserId() == null) {
            perfEvaluation.setEvaluationStatus(EvaluationStatusEnum.OVERDUE.getValue());
        }
        return perfEvaluation;
    }

    /**
     * 待评分消息发送
     *
     * @param perfEvaluationList 考核列表
     */
    public void toBeRatedMessage(List<PerfEvaluation> perfEvaluationList) {
        if (CollUtil.isEmpty(perfEvaluationList)) {
            return;
        }
        // 带评分消息发送
        for (PerfEvaluation perfEvaluation : perfEvaluationList) {
            Object[] contentParams = {perfEvaluation.getEvaluationName(), perfEvaluation.getEvaluationCode()};
            MessagePushParam pushParam = new MessagePushParam(Collections.singleton(perfEvaluation.getAppraiserId()), perfEvaluation.getTenantId(), perfEvaluation.getOrgId());
            pushParam.setBodyParam(new MessageBodyParam(contentParams));
            pushParam.setMessageJumpParamVos(pushParam.addMessageJump(perfEvaluation.getEvaluationId(),
                    BizSourceBillTypeEnum.PERF_EVALUATION, perfEvaluation.getEvaluationCode(), perfEvaluation.getCreateBy()));
            MessagePushUtil.asyncPushMessage(MessageKeyEnum.PERF_EVALUATION_EVALUATE_MSG, pushParam);
        }
    }

    /**
     * 获取被考核人 (按照组织获取)
     *
     * @param perfSchemeBaseList 考核方案
     * @return 被考核人员
     */
    private List<PerfSchemeExamCandidate> getPerfSchemeExamCandidates(List<PerfSchemeBase> perfSchemeBaseList) {
        List<Long> orgSchemeIds = perfSchemeBaseList.stream().map(PerfSchemeBase::getId).distinct().toList();
        List<PerfSchemeExamCandidate> perfSchemeExamCandidates = perfSchemeExamCandidateService.listBySchemeIds(orgSchemeIds);

        // 人员考核
        List<PerfSchemeExamCandidate> result = getUserPerfSchemeExamCandidates(perfSchemeBaseList, perfSchemeExamCandidates);

        // 去重重复的人员信息
        ListIterator<PerfSchemeExamCandidate> iterator = result.listIterator();
        List<String> existsSchemeUserList = Lists.newArrayList();
        while (iterator.hasNext()) {
            PerfSchemeExamCandidate next = iterator.next();
            String schemeUserKey = String.valueOf(next.getSchemeId()) + next.getUserId();
            if (existsSchemeUserList.contains(schemeUserKey)) {
                iterator.remove();
                continue;
            }
            existsSchemeUserList.add(schemeUserKey);
        }
        return result;
    }

    /**
     * 获取人员考核
     *
     * @param perfSchemeBaseList       绩效方案列表
     * @param perfSchemeExamCandidates 被考核人列表
     * @return 被考核人列表
     */
    private List<PerfSchemeExamCandidate> getUserPerfSchemeExamCandidates(List<PerfSchemeBase> perfSchemeBaseList,
                                                                          List<PerfSchemeExamCandidate> perfSchemeExamCandidates) {
        // 人员考核
        if (CollUtil.isEmpty(perfSchemeBaseList)) {
            return Lists.newArrayList();
        }

        // 获取人员信息判断人员是否禁用
        List<Long> personSchemeUserIdList = perfSchemeExamCandidates.stream().map(PerfSchemeExamCandidate::getUserId).toList();

        // 获取为启用的人员信息
        List<SysUser> userList = sysUserService.getEnableUserByUserIds(personSchemeUserIdList);
        Map<Long, String> userMap = userList.stream().collect(Collectors.toMap(SysUser::getUserId, SysUser::getRealName));

        ListIterator<PerfSchemeExamCandidate> iterator = perfSchemeExamCandidates.listIterator();
        while (iterator.hasNext()) {
            PerfSchemeExamCandidate next = iterator.next();
            if (!userMap.containsKey(next.getUserId())) {
                iterator.remove();
            }
            next.setUserName(userMap.get(next.getUserId()));
        }
        return perfSchemeExamCandidates;
    }

}
