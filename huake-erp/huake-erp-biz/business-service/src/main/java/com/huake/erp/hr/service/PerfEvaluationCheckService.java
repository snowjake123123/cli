package com.huake.erp.hr.service;

import cn.hutool.core.util.BooleanUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.PerfEvaluationMapper;
import com.huake.erp.hr.entity.PerfEvaluation;
import com.huake.erp.hr.entity.PerfEvaluatorObvious;
import com.huake.erp.hr.entity.PerfExaminationRuleSnapshot;
import com.huake.erp.hr.entity.scheme.PerfSchemeBase;
import com.huake.erp.hr.enums.EvaluationStatusEnum;
import com.huake.erp.hr.service.scheme.PerfSchemeService;
import com.huake.erp.hr.vo.req.PerfEvaluationBatchVo;
import com.huake.erp.hr.vo.req.rule.PerfScoreVo;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.service.SysUserAuthScopeService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 绩效评估校验服务类
 *
 * @author heyangyang
 * @since 2025-05-30
 */
@Service
public class PerfEvaluationCheckService extends ServiceImpl<PerfEvaluationMapper, PerfEvaluation> {

    @Resource
    private PerfEvaluatorPrivilegedPersonService perfEvaluatorPrivilegedPersonService;
    @Resource
    private PerfEvaluatorObviousService perfEvaluatorObviousService;
    @Resource
    private PerfSchemeService perfSchemeService;
    @Resource
    private SysUserAuthScopeService userAuthScopeService;

    /**
     * 删除校验
     *
     * @param evaluationBatchVo 批量删除
     * @return 是否成功
     */
    public BaseResult<Boolean> delBoolCheck(PerfEvaluationBatchVo evaluationBatchVo) {
        ErrorCodeModel errorCodeModel = delCheckBase(evaluationBatchVo);
        if (Objects.nonNull(errorCodeModel)) {
            return BaseResult.ofSuccess(Boolean.FALSE);
        }
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    /**
     * 删除校验
     *
     * @param evaluationBatchVo 批量删除
     * @return 是否成功
     */
    public BaseResult<Boolean> delCheck(PerfEvaluationBatchVo evaluationBatchVo) {
        ErrorCodeModel errorCodeModel = delCheckBase(evaluationBatchVo);
        if (Objects.nonNull(errorCodeModel)) {
            return BaseResult.ofFail(errorCodeModel);
        }
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    /**
     * 删除校验 只有特权人才能删除评估信息
     *
     * @param evaluationBatchVo 批量操作对象
     * @return 是否有误
     */
    public ErrorCodeModel delCheckBase(PerfEvaluationBatchVo evaluationBatchVo) {
        List<PerfEvaluation> perfEvaluations = listByIds(evaluationBatchVo.getEvaluationIds());

        // 评估不存在
        if (perfEvaluations.size() != evaluationBatchVo.getEvaluationIds().size()) {
            return HrErrorCode.HR_PERF_EVALUATION_TIP_12;
        }

        // 只有作废的评估才能删除
        if (perfEvaluations.stream().anyMatch(item -> !Objects.equals(item.getEvaluationStatus(), EvaluationStatusEnum.CANCEL.getValue()))) {
            return HrErrorCode.HR_PERF_EVALUATION_TIP_9;
        }

        // 原始用户操作
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        // 校验方案的创建人以及创建人的直属上级可以操作
        List<Long> schemeIdList = perfEvaluations.stream().map(PerfEvaluation::getSchemeId).distinct().toList();
        Set<Long> schemeCreateByList = perfSchemeService.listByIds(schemeIdList).stream().map(PerfSchemeBase::getCreateBy)
                .collect(Collectors.toSet());
        Set<Long> userIdList = userAuthScopeService.getScopeAsDirectionLeaderWithSub(user.getOrgId(), user.getUserId());
        userIdList.add(user.getUserId());
        if (userIdList.containsAll(schemeCreateByList)) {
            return null;
        }

        // 非特权用户 且 非总经理 不能删除绩效评估
        if (!perfEvaluatorPrivilegedPersonService.judgePrivilegeUser() && !SecurityUtil.getUser().isOrgGeneralManager()) {
            return HrErrorCode.HR_PERF_EVALUATION_TIP_9;
        }
        return null;
    }

    /**
     * 归档校验
     *
     * @param evaluationBatchVo 批量归档
     * @return 是否成功
     */
    public BaseResult<Boolean> archiveCheck(PerfEvaluationBatchVo evaluationBatchVo) {
        ErrorCodeModel errorCodeModel = archiveCheckBase(evaluationBatchVo);
        if (Objects.nonNull(errorCodeModel)) {
            return BaseResult.ofFail(errorCodeModel);
        }
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    /**
     * 归档校验 (归档：仅可归档状态是已评估、已确认的绩效)
     *
     * @param evaluationBatchVo 批量操作对象
     * @return 是否有误
     */
    public ErrorCodeModel archiveCheckBase(PerfEvaluationBatchVo evaluationBatchVo) {
        List<PerfEvaluation> perfEvaluations = listByIds(evaluationBatchVo.getEvaluationIds());
        List<Integer> statusList = Arrays.asList(EvaluationStatusEnum.EVALUATED.getValue(), EvaluationStatusEnum.CONFIRMED.getValue());
        // 评估状态判断
        if (perfEvaluations.stream().anyMatch(item -> !statusList.contains(item.getEvaluationStatus()))) {
            return HrErrorCode.HR_PERF_EVALUATION_TIP_8;
        }
        return null;
    }

    /**
     * 评估确认校验
     *
     * @param evaluationBatchVo 批量确认
     * @return 是否成功
     */
    public BaseResult<Boolean> confirmCheck(PerfEvaluationBatchVo evaluationBatchVo) {
        ErrorCodeModel errorCodeModel = confirmCheckBase(evaluationBatchVo);
        if (Objects.nonNull(errorCodeModel)) {
            return BaseResult.ofFail(errorCodeModel);
        }
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    /**
     * 已确认校验
     *
     * @param evaluationBatchVo 批量操作对象
     * @return 是否有误
     */
    public ErrorCodeModel confirmCheckBase(PerfEvaluationBatchVo evaluationBatchVo) {
        List<PerfEvaluation> perfEvaluations = listByIds(evaluationBatchVo.getEvaluationIds());
        SecurityUserInfo user = SecurityUtil.getUser();
        // 被考核人和当前用户比对
        if (perfEvaluations.stream().anyMatch(perfEvaluation -> !Objects.equals(perfEvaluation.getAssessorId(), user.getUserId()))) {
            return HrErrorCode.HR_PERF_EVALUATION_TIP_6;
        }
        // 评估状态判断
        if (perfEvaluations.stream().anyMatch(item -> !Objects.equals(item.getEvaluationStatus(), EvaluationStatusEnum.EVALUATED.getValue()))) {
            return HrErrorCode.HR_PERF_EVALUATION_TIP_7;
        }
        return null;
    }

    /**
     * 是否可以点击进入评分
     *
     * @param evaluationId 评估方案id
     * @return 是否可以点击进入评分
     */
    public BaseResult<Object> canEntryBoolEvaluation(Long evaluationId) {
        PerfEvaluation evaluation = getById(evaluationId);
        if (Objects.isNull(evaluation)) {
            return BaseResult.ofSuccess(Boolean.FALSE);
        }

        // 查询是否有异常
        ErrorCodeModel tipMsg = getEvaluationTipMsg(evaluation);
        if (Objects.nonNull(tipMsg)) {
            return BaseResult.ofSuccess(Boolean.FALSE);
        }
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    /**
     * 是否可以点击进入评分
     *
     * @param evaluationId 评估方案id
     * @return 是否可以点击进入评分
     */
    public BaseResult<Object> canEntryEvaluation(Long evaluationId) {
        PerfEvaluation evaluation = getById(evaluationId);
        if (Objects.isNull(evaluation)) {
            return BaseResult.ofFail(HrErrorCode.HR_PERF_EVALUATION_NOT_EXISTS);
        }

        // 查询是否有异常
        ErrorCodeModel tipMsg = getEvaluationTipMsg(evaluation);
        if (Objects.nonNull(tipMsg)) {
            return BaseResult.ofFail(tipMsg);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 进入评分时异常提示
     *
     * @param evaluation 评估信息
     * @return 异常信息
     */
    public ErrorCodeModel getEvaluationTipMsg(PerfEvaluation evaluation) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Integer evaluationStatus = evaluation.getEvaluationStatus();

        // 判断当前登录用户是否为特权用户
        if (EvaluationStatusEnum.CANCEL.getValue().equals(evaluationStatus)) {
            return HrErrorCode.HR_PERF_EVALUATION_TIP_2;
        }
        if (EvaluationStatusEnum.ARCHIVED.getValue().equals(evaluationStatus)) {
            return HrErrorCode.HR_PERF_EVALUATION_TIP_3;
        }

        // 判断是否特权用户 需求：绩效评估状态变为已公示前，特权用户可以在特权期限内对已完成的绩效评估再次评分，仅可以修改考核得分字段
        // 非特权用户评分判断调整
        List<Integer> noneFinalGraderStatusList = Arrays.asList(EvaluationStatusEnum.UNDER_EVALUATION.getValue(), EvaluationStatusEnum.NOT_EVALUATED.getValue());
        if (noneFinalGraderStatusList.contains(evaluationStatus)) {
            if (Objects.equals(evaluation.getAppraiserId(), user.getUserId())) {
                return null;
            }
            return HrErrorCode.HR_PERF_EVALUATION_TIP_10;
        }
        // 判断当前登录用户是否为特权用户
        boolean isPrivilegeUser = perfEvaluatorPrivilegedPersonService.judgePrivilegeUser(evaluation.getEvaluationId(), user.getUserId());
        if (!isPrivilegeUser) {
            return HrErrorCode.HR_PERF_EVALUATION_TIP_5;
        }
        return null;
    }

    /**
     * 作废校验是否通过
     * 只有未评估、评估中的绩效评估才能被作废
     * 只有特权人才能作废评估
     *
     * @param evaluationBatchVo 批量操作对象
     * @return 是否有误
     */
    public BaseResult<Boolean> cancelCheck(PerfEvaluationBatchVo evaluationBatchVo) {
        ErrorCodeModel errorCodeModel = cancelCheckBase(evaluationBatchVo);
        if (Objects.nonNull(errorCodeModel)) {
            return BaseResult.ofFail(errorCodeModel);
        }

        return BaseResult.ofSuccess();
    }

    /**
     * 作废校验是否通过
     *
     * @param evaluationBatchVo 批量操作对象
     * @return 是否有误
     */
    public BaseResult<Boolean> cancelBoolCheck(PerfEvaluationBatchVo evaluationBatchVo) {
        ErrorCodeModel errorCodeModel = cancelCheckBase(evaluationBatchVo);
        if (Objects.nonNull(errorCodeModel)) {
            return BaseResult.ofSuccess(Boolean.FALSE);
        }
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    /**
     * 是否可以作废评估
     *
     * @param evaluationBatchVo 批量操作对象
     * @return 是否可以作废评估
     */
    public ErrorCodeModel cancelCheckBase(PerfEvaluationBatchVo evaluationBatchVo) {
        List<PerfEvaluation> perfEvaluations = listByIds(evaluationBatchVo.getEvaluationIds());

        if (perfEvaluations.size() != evaluationBatchVo.getEvaluationIds().size()) {
            return HrErrorCode.HR_PERF_EVALUATION_TIP_12;
        }

        // 不能被作废的绩效评估状态
        List<Integer> notCancelStatusList = Arrays.asList(
                EvaluationStatusEnum.EVALUATED.getValue(), EvaluationStatusEnum.CONFIRMED.getValue(), EvaluationStatusEnum.ARCHIVED.getValue(),
                EvaluationStatusEnum.CANCEL.getValue());
        if (perfEvaluations.stream().allMatch(perfEvaluation -> notCancelStatusList.contains(perfEvaluation.getEvaluationStatus()))) {
            return HrErrorCode.HR_PERF_EVALUATION_TIP_11;
        } else if (perfEvaluations.stream().anyMatch(perfEvaluation -> notCancelStatusList.contains(perfEvaluation.getEvaluationStatus()))) {
            return HrErrorCode.HR_PERF_EVALUATION_TIP_11;
        }

        // 原始用户操作
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        // 校验方案的创建人以及创建人的直属上级可以操作
        List<Long> schemeIdList = perfEvaluations.stream().map(PerfEvaluation::getSchemeId).distinct().toList();
        Set<Long> schemeCreateByList = perfSchemeService.listByIds(schemeIdList).stream().map(PerfSchemeBase::getCreateBy)
                .collect(Collectors.toSet());
        Set<Long> userIdList = userAuthScopeService.getScopeAsDirectionLeaderWithSub(user.getOrgId(), user.getUserId());
        userIdList.add(user.getUserId());
        if (userIdList.containsAll(schemeCreateByList)) {
            return null;
        }

        // 判断是否是特权用户 如果是特权用户 则可以作废 否则不能作废
        if (!perfEvaluatorPrivilegedPersonService.judgePrivilegeUser() && !user.isOrgGeneralManager()) {
            return HrErrorCode.HR_PERF_EVALUATION_TIP_11;
        }
        return null;
    }

    /**
     * 是否允许增减分信息
     *
     * @param obvious  当前评分节点
     * @param snapshot 当前评估的快照信息
     * @return 是否允许增减分信息
     */
    public Boolean getAllowIncreaseDecreasePoints(PerfEvaluatorObvious obvious, PerfExaminationRuleSnapshot snapshot) {
        // 自评分无增减分权限 一二级存在增减分权限(如果是总经理必然存在增减分权限)
        if (obvious.getLevel() > 0) {
            boolean allowIncreaseDecreasePoints = snapshot.getRuleData().getScoreSetting().getScoreList().stream()
                    .filter(scoreVo -> scoreVo.getScoringType().equals(obvious.getLevel()))
                    .map(PerfScoreVo::getAllowIncreaseDecreasePoints)
                    .filter(Objects::nonNull)
                    .findFirst().orElse(false);
            if (BooleanUtil.isFalse(allowIncreaseDecreasePoints) && SecurityUtil.getUser().isOrgGeneralManager()) {
                return true;
            }
            return allowIncreaseDecreasePoints;
        }
        return false;
    }

    /**
     * 是否可以进入评估小结
     *
     * @param evaluationId 绩效评估id
     * @return 是否可以进入评估小结
     */
    public boolean canOperatedCheck(Long evaluationId) {
        PerfEvaluation evaluation = getById(evaluationId);
        if (Objects.isNull(evaluation)) {
            return false;
        }

        // 已归档、已作废的不能进行评估小结调整
        List<Integer> evaluationStatusList = Arrays.asList(EvaluationStatusEnum.ARCHIVED.getValue(), EvaluationStatusEnum.CANCEL.getValue());
        if (evaluationStatusList.contains(evaluation.getEvaluationStatus())) {
            return false;
        }

        SecurityUserInfo user = SecurityUtil.getUser();

        // 如果是总经理可以评估小结操作
        if (user.isOrgGeneralManager()) {
            return true;
        }

        List<PerfEvaluatorObvious> obviousList = perfEvaluatorObviousService.getEvaluatorObviousByEvaluationId(evaluationId);
        // 被考核人
        Integer maxLevel = obviousList.stream().max(Comparator.comparingInt(PerfEvaluatorObvious::getLevel)).map(PerfEvaluatorObvious::getLevel).orElse(0);
        if (maxLevel.equals(0) && obviousList.stream().anyMatch(obvious -> obvious.getAppraiserId().equals(user.getUserId()))) {
            return true;
        }
        // 非被考核节点按照评分人进行评分操作(评估中、已评估、已确认)
        if (obviousList.stream().filter(obvious -> obvious.getLevel().compareTo(0) > 0)
                .anyMatch(obvious -> obvious.getAppraiserId().equals(user.getUserId()))) {
            return true;
        }

        // 特权用户都可以做调整评估小结
        evaluationStatusList = Arrays.asList(EvaluationStatusEnum.EVALUATED.getValue(), EvaluationStatusEnum.CONFIRMED.getValue());
        return evaluationStatusList.contains(evaluation.getEvaluationStatus())
                && perfEvaluatorPrivilegedPersonService.judgePrivilegeUser(evaluationId, user.getUserId());
    }
}
