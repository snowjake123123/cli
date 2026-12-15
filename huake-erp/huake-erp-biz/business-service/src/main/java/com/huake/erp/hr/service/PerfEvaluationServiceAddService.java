package com.huake.erp.hr.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.BooleanUtil;
import cn.hutool.core.util.NumberUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.DateFormatUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.PerfEvaluationMapper;
import com.huake.erp.hr.entity.PerfEvaluation;
import com.huake.erp.hr.entity.PerfEvaluatorObvious;
import com.huake.erp.hr.entity.PerfEvaluatorObviousRule;
import com.huake.erp.hr.entity.PerfExaminationRuleSnapshot;
import com.huake.erp.hr.entity.scheme.PerfSchemeContent;
import com.huake.erp.hr.enums.EvaluationStatusEnum;
import com.huake.erp.hr.service.scheme.PerfSchemeContentService;
import com.huake.erp.hr.vo.req.PerfEvaluationAddVo;
import com.huake.erp.hr.vo.req.PerfEvaluatorObviousCommentAddVo;
import com.huake.erp.hr.vo.req.PerfEvaluatorObviousRuleReqVo;
import com.huake.erp.hr.vo.req.PerfEvaluatorObviousScoreReqVo;
import com.huake.erp.hr.vo.resp.NextAppraiserRespVo;
import com.huake.erp.hr.vo.resp.PerfEvaluationDetailRespVo;
import com.huake.erp.hr.vo.resp.PerfEvaluationRespVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 绩效评估新增服务类
 *
 * @author heyangyang
 * @since 2024-08-22
 */
@Service
@Slf4j
public class PerfEvaluationServiceAddService extends ServiceImpl<PerfEvaluationMapper, PerfEvaluation> {

    @Resource
    private PerfExaminationRuleSnapshotService ruleSnapshotService;
    @Resource
    private PerfSchemeContentService perfSchemeContentService;
    @Resource
    private PerfEvaluatorObviousService perfEvaluatorObviousService;
    @Resource
    private PerfEvaluatorObviousRuleService perfEvaluatorObviousRuleService;
    @Resource
    private PerfEvaluatorObviousScoreService perfEvaluatorObviousScoreService;
    @Resource
    private PerfEvaluationService perfEvaluationService;
    @Resource
    private PerfEvaluatorPrivilegedPersonService perfEvaluatorPrivilegedPersonService;
    @Resource
    private PerfEvaluatorObviousCommentService perfEvaluatorObviousCommentService;
    @Resource
    private PerfEvaluationStartService perfEvaluationStartService;
    @Resource
    private PerfEvaluationCheckService perfEvaluationCheckService;
    @Resource
    private PerfEvaluatorPrivilegedScoreService perfEvaluatorPrivilegedScoreService;

    /**
     * 添加打分信息
     *
     * <p>
     * 2. 计算打分信息
     * 2.1 权重的计算 是每个项*分数*绩效设置比例 之和
     * 2.2 分值的计算 是每个项*绩效设置比例  之和
     *
     * @param reqVo 打分信息
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<PerfEvaluationRespVo> upsert(PerfEvaluationAddVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 考核方案是否存在
        PerfEvaluationDetailRespVo evaluation = baseMapper.selectPerfEvaluationRespVoById(reqVo.getEvaluationId());
        ErrorCodeModel errorCodeModel = checkEvaluation(evaluation, user);
        if (Objects.nonNull(errorCodeModel)) {
            return BaseResult.ofFail(errorCodeModel);
        }
        // 校验是否可以提交
        BaseResult<Object> baseResult = perfEvaluationCheckService.canEntryEvaluation(evaluation.getEvaluationId());
        if (baseResult != null && !baseResult.isSuccess()) {
            throw new ServiceException(baseResult.errorCode());
        }
        PerfEvaluatorObvious evaluatorObvious = perfEvaluatorObviousService.getById(evaluation.getObviousId());
        errorCodeModel = checkData(reqVo, evaluation, evaluatorObvious);
        if (Objects.nonNull(errorCodeModel)) {
            return BaseResult.ofFail(errorCodeModel);
        }

        // 更新增减分信息
        perfEvaluatorObviousScoreService.upsert(evaluatorObvious.getObviousId(), reqVo.getEvaluatorObviousScoreList());

        // 计算得分
        List<PerfEvaluatorObviousRuleReqVo> evaluatorObviousRuleList = reqVo.getEvaluatorObviousRuleList();
        BigDecimal score = perfEvaluationService.calculateScore(evaluation, BeanUtil.copyToList(evaluatorObviousRuleList, PerfEvaluatorObviousRule.class));

        // 更新评估人的打分信息
        perfEvaluatorObviousService.updateScore(evaluatorObvious.getObviousId(), score);

        // 更新打分信息
        perfEvaluatorObviousRuleService.updateBatch(reqVo.getEvaluatorObviousRuleList());
        // 更新时间
        PerfEvaluation perfEvaluation = new PerfEvaluation();
        perfEvaluation.setEvaluationId(evaluation.getEvaluationId());
        perfEvaluation.setUpdateTime(new Date());
        baseMapper.updateByIdIgnoreUser(perfEvaluation);

        // 保存点评内容
        if (StringUtils.isNotBlank(reqVo.getCommentContent())) {
            PerfEvaluatorObviousCommentAddVo addVo = new PerfEvaluatorObviousCommentAddVo();
            addVo.setEvaluationId(reqVo.getEvaluationId());
            addVo.setCommentContent(reqVo.getCommentContent());
            perfEvaluatorObviousCommentService.add(addVo);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 绩效评估 提交
     * 1. 判断考核方案的状态是否是待提交 如果是改为执行中
     * 2. 评估人增加下一个人
     * 3. 增加评估的规则信息
     * 3. 考核方案更新打分人信息
     *
     * @param addVo 提交的信息
     * @return 是否有误
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<PerfEvaluationRespVo> submit(PerfEvaluationAddVo addVo) {
        PerfEvaluationDetailRespVo evaluation = baseMapper.selectPerfEvaluationRespVoById(addVo.getEvaluationId());
        ErrorCodeModel errorCodeModel = checkSubmitData(evaluation, addVo);
        if (Objects.nonNull(errorCodeModel)) {
            return BaseResult.ofFail(errorCodeModel);
        }
        BaseResult<PerfEvaluationRespVo> upsertResult = this.upsert(addVo);
        if (!upsertResult.isSuccess()) {
            return upsertResult;
        }

        // 获取快照信息
        Long snapshotId = evaluation.getSnapshotId();
        PerfExaminationRuleSnapshot snapshot = ruleSnapshotService.getById(snapshotId);

        // 评估人的信息处理
        handlerNextAppraiser(evaluation, addVo, snapshot);
        // 更新考核方案信息
        getUpdateEvaluation(evaluation);
        evaluation.setUpdateTime(new Date());
        baseMapper.updateByIdIgnoreUser(evaluation);

        // 发送下级评分人消息
        boolean hasAppraiser = !Objects.equals(evaluation.getAppraiserId(), NumberConstants.LONG_ZERO);
        if (hasAppraiser) {
            perfEvaluationStartService.toBeRatedMessage(Collections.singletonList(evaluation));
        } else {
            // 已评估状态判断是否扣除绩效
            perfEvaluatorPrivilegedScoreService.handlerDeductionScore(evaluation, snapshot);
        }

        return BaseResult.ofSuccess();
    }

    /**
     * 校验数据是否合法
     *
     * @param evaluation 绩效评估
     * @param user       当前用户
     * @return 是否通过
     */
    public ErrorCodeModel checkEvaluation(PerfEvaluationDetailRespVo evaluation, SecurityUserInfo user) {
        if (Objects.isNull(evaluation)) {
            return HrErrorCode.HR_PERF_EVALUATION_NOT_EXISTS;
        }

        ArrayList<Integer> evaluationStatusList = Lists.newArrayList(EvaluationStatusEnum.OVERDUE.getValue(),
                EvaluationStatusEnum.ARCHIVED.getValue());
        // 绩效评估评估状态
        if (evaluationStatusList.contains(evaluation.getEvaluationStatus())) {
            return HrErrorCode.HR_PERF_EVALUATION_STATUS_ERROR;
        } else if (EvaluationStatusEnum.CANCEL.getValue().equals(evaluation.getEvaluationStatus())) {
            return HrErrorCode.HR_PERF_EVALUATION_STATUS_CANCEL_ERROR;
        }

        // 如果是已完成 判断是否是特权用户
        List<Integer> statusList = Lists.newArrayList(EvaluationStatusEnum.EVALUATED.getValue(),
                EvaluationStatusEnum.CONFIRMED.getValue());
        if (statusList.contains(evaluation.getEvaluationStatus())) {
            if (perfEvaluatorPrivilegedPersonService.judgePrivilegeUser(evaluation.getEvaluationId(), user.getUserId())) {
                return null;
            } else {
                return HrErrorCode.HR_PERF_EVALUATION_STATUS_ERROR;
            }
        }
        // 校验是否是当前人进行处理
        if (!Objects.equals(evaluation.getAppraiserId(), user.getUserId())) {
            return HrErrorCode.HR_PERF_EVALUATION_NOT_AUTH;
        }

        return null;
    }

    /**
     * 校验数据是否合法
     * 2.1
     *
     * @param reqVo            请求参数
     * @param evaluation       考核方案
     * @param evaluatorObvious 当前审批节点流程
     * @return 错误信息
     */
    private ErrorCodeModel checkData(PerfEvaluationAddVo reqVo, PerfEvaluationDetailRespVo evaluation, PerfEvaluatorObvious evaluatorObvious) {
        // 不能评分的状态
        ArrayList<Integer> statusList = Lists.newArrayList(EvaluationStatusEnum.EVALUATED.getValue(), EvaluationStatusEnum.OVERDUE.getValue(),
                EvaluationStatusEnum.CONFIRMED.getValue(), EvaluationStatusEnum.ARCHIVED.getValue(), EvaluationStatusEnum.CANCEL.getValue());
        if (statusList.contains(evaluation.getEvaluationStatus())) {
            return HrErrorCode.HR_PERF_EVALUATION_TIP_4;
        }

        // 校验快照信息
        PerfExaminationRuleSnapshot snapshot = ruleSnapshotService.getById(evaluation.getSnapshotId());
        if (Objects.isNull(snapshot)) {
            return HrErrorCode.HR_PERF_EVALUATION_DATA_ERROR;
        }

        // 校验考核规则是否满足
        return checkEvaluatorObviousRule(reqVo, evaluatorObvious, evaluation, snapshot);
    }

    /**
     * 校验考核规则是否满足
     *
     * @param reqVo            绩效评估提交参数
     * @param evaluatorObvious 绩效评估人分数表
     * @param evaluation       绩效评估详情获取
     * @param snapshot         快照信息
     * @return 校验是否通过
     */
    private ErrorCodeModel checkEvaluatorObviousRule(PerfEvaluationAddVo reqVo,
                                                     PerfEvaluatorObvious evaluatorObvious,
                                                     PerfEvaluationDetailRespVo evaluation, PerfExaminationRuleSnapshot snapshot) {
        ArrayList<Integer> evaluationStatusList = Lists.newArrayList(EvaluationStatusEnum.OVERDUE.getValue(),
                EvaluationStatusEnum.EVALUATED.getValue(), EvaluationStatusEnum.CONFIRMED.getValue(), EvaluationStatusEnum.CANCEL.getValue());
        // 校验当前节点的审批状态
        if (evaluationStatusList.contains(evaluatorObvious.getEvaluationStatus())) {
            return HrErrorCode.HR_PERF_EVALUATION_STATUS_ERROR;
        }
        // 如果是分值 判断分数不能大于绩效考核方案中方案信息中的值
        List<PerfSchemeContent> perfSchemeContents =
                perfSchemeContentService.listBySchemeIds(Collections.singletonList(evaluation.getSchemeId()));
        // 判断考核项是否满足
        if (!Objects.equals(reqVo.getEvaluatorObviousRuleList().size(), perfSchemeContents.size())) {
            return HrErrorCode.HR_PERF_EVALUATION_INSUFFICIENT_ASSESSMENT;
        }

        // 校验是否可以增减分信息
        Boolean allowIncreaseDecreasePoints = perfEvaluationCheckService.getAllowIncreaseDecreasePoints(evaluatorObvious, snapshot);
        if (BooleanUtil.isFalse(allowIncreaseDecreasePoints) && CollUtil.isNotEmpty(reqVo.getEvaluatorObviousScoreList())) {
            return HrErrorCode.HR_PERF_EVALUATION_CANNOT_SCORE_ERROR;
        }
        return null;
    }

    /**
     * 设置需要更新的考核评估人信息
     *
     * @param evaluation 考核评估人信息
     */
    private void getUpdateEvaluation(PerfEvaluation evaluation) {
        // 如果不存在评估时间调整评估时间
        if (evaluation.getEvaluationDate() == null) {
            evaluation.setEvaluationDate(new Date());
        }
    }

    /**
     * 下个评估人处理
     *
     * @param evaluation 考核方案信息
     * @param addVo      请求参数
     * @param snapshot
     */
    private void handlerNextAppraiser(PerfEvaluation evaluation, PerfEvaluationAddVo addVo, PerfExaminationRuleSnapshot snapshot) {
        // 当前评分人设置为 已完成
        Long obviousId = evaluation.getObviousId();
        PerfEvaluatorObvious obvious = perfEvaluatorObviousService.getById(obviousId);
        obvious.setEvaluationStatus(EvaluationStatusEnum.EVALUATED.getValue());
        obvious.setRatingDate(new Date());
        perfEvaluatorObviousService.updateById(obvious);

        NextAppraiserRespVo respVo = perfEvaluationService.getAppraiser(snapshot, obvious, evaluation);

        // 无下一个评分人信息
        if (Objects.isNull(respVo.getAppraiserId())) {
            evaluation.setAppraiserId(NumberConstants.LONG_ZERO);
            evaluation.setObviousId(NumberConstants.LONG_ZERO);
            evaluation.setFailureDate(null);
            // 逾期处理
            if (obvious.getLevel() != NumberConstants.ZERO) {
                evaluation.setEvaluationStatus(EvaluationStatusEnum.EVALUATED.getValue());
                evaluation.setCompleteDate(new Date());
                // 存在占比需要对前一个人的占比进行处理以及重新计算得分
                if (respVo.getSecondaryProportion() > 0) {
                    updateScore(evaluation, obvious, respVo.getSecondaryProportion(), addVo);
                }
                // 节点评分完成处理
                perfEvaluationService.scoreComplete(evaluation, snapshot);
                // 发送评估消息
                perfEvaluationService.evaluationAnnouncementMsg(evaluation);
            }
            return;
        }

        evaluation.setAppraiserId(respVo.getAppraiserId());
        evaluation.setFailureDate(DateFormatUtil.addDayLatestTime(new Date(), respVo.getScoreDeadline()));
        evaluation.setEvaluationStatus(EvaluationStatusEnum.UNDER_EVALUATION.getValue());

        // 评分人信息获取
        PerfEvaluatorObvious perfEvaluatorObviousInsert = perfEvaluationService.getPerfEvaluatorObvious(evaluation, obvious, respVo);
        // 评估人信息添加
        perfEvaluatorObviousService.save(perfEvaluatorObviousInsert);

        // 评分规则信息获取
        List<PerfSchemeContent> perfSchemeContentList = perfSchemeContentService.listBySchemeIds(Collections.singletonList(evaluation.getSchemeId()));
        Map<Long, List<PerfSchemeContent>> perfSchemeContentMap = perfSchemeContentList.stream()
                .collect(Collectors.groupingBy(PerfSchemeContent::getSchemeId));

        List<PerfEvaluatorObviousRule> perfEvaluatorObviousRuleList = perfEvaluationService.getPerfEvaluatorObviousRules(perfEvaluatorObviousInsert,
                perfSchemeContentMap.get(evaluation.getSchemeId()));

        // 评估人细则添加
        perfEvaluatorObviousRuleService.getBaseMapper().insertBatch(perfEvaluatorObviousRuleList);

    }

    /**
     * 更新方法
     *
     * @param evaluation          当前审核方案节点
     * @param obvious             当前节点
     * @param secondaryProportion 增加占比信息
     * @param addVo               添加信息
     */
    private void updateScore(PerfEvaluation evaluation, PerfEvaluatorObvious obvious, Integer secondaryProportion,
                             PerfEvaluationAddVo addVo) {
        // 考核方案是否存在
        PerfEvaluationDetailRespVo evaluationRespVo = baseMapper.selectPerfEvaluationRespVoById(evaluation.getEvaluationId());
        obvious.setTertiaryProportion(obvious.getTertiaryProportion() + secondaryProportion);

        List<PerfEvaluatorObviousRuleReqVo> evaluatorObviousRuleList = addVo.getEvaluatorObviousRuleList();
        BigDecimal score = perfEvaluationService.calculateScore(evaluationRespVo, BeanUtil.copyToList(evaluatorObviousRuleList, PerfEvaluatorObviousRule.class));
        obvious.setScore(score);
        perfEvaluatorObviousService.updateById(obvious);
    }

    /**
     * 校验提交时的数据
     *
     * @param evaluation 绩效评估信息
     * @param addVo      提交的信息
     * @return #{@link ErrorCodeModel}
     */
    private ErrorCodeModel checkSubmitData(PerfEvaluationDetailRespVo evaluation, PerfEvaluationAddVo addVo) {
        // 提交时间不能大于截止时间
        if (new Date().after(evaluation.getFailureDate())) {
            return HrErrorCode.HR_PERF_SCORE_MARK_DATE_LIMIT;
        }

        for (PerfEvaluatorObviousScoreReqVo scoreReqVo : addVo.getEvaluatorObviousScoreList()) {
            // 增分项最大值判断
            if (scoreReqVo.getScoreType() == NumberConstants.ZERO && BigDecimal.ZERO.compareTo(scoreReqVo.getScore()) == NumberConstants.ZERO) {
                return HrErrorCode.HR_PERF_SCORE_ADD_NOT_ZERO;
            } else if (scoreReqVo.getScoreType() == NumberConstants.ONE && BigDecimal.ZERO.compareTo(scoreReqVo.getScore()) == NumberConstants.ZERO) {
                return HrErrorCode.HR_PERF_SCORE_SUBTRACT_NOT_ZERO;
            }
        }

        // 校验快照信息
        PerfExaminationRuleSnapshot snapshot = ruleSnapshotService.getById(evaluation.getSnapshotId());
        if (Objects.isNull(snapshot)) {
            return HrErrorCode.HR_PERF_EVALUATION_DATA_ERROR;
        }

        // 如果是分值 判断分数不能大于绩效考核方案中方案信息中的值
        List<PerfSchemeContent> perfSchemeContents =
                perfSchemeContentService.listBySchemeIds(Collections.singletonList(evaluation.getSchemeId()));
        // 分数是否满足
        if (evaluation.getRuleValueType() == NumberConstants.ZERO) {
            // 如果是权重的信息 判断分数不能大于绩效设置中的分值
            BigDecimal scoreSetting = snapshot.getRuleData().getExaminationRuleBase().getScoreSetting();
            if (addVo.getEvaluatorObviousRuleList().stream()
                    .anyMatch(item -> Objects.nonNull(item.getMark()) && NumberUtil.isGreater(item.getMark(), scoreSetting))) {
                return HrErrorCode.HR_PERF_EVALUATION_MARK_ERROR;
            }

        } else if (evaluation.getRuleValueType() == NumberConstants.ONE) {
            Map<Long, BigDecimal> schemeContentMap = perfSchemeContents.stream()
                    .collect(Collectors.toMap(PerfSchemeContent::getId, PerfSchemeContent::getRuleValue));
            if (addVo.getEvaluatorObviousRuleList().stream()
                    .anyMatch(item -> NumberUtil.isGreater(item.getMark(), schemeContentMap.get(item.getSchemeContentId())))) {
                return HrErrorCode.HR_PERF_EVALUATION_SCORE_ERROR;
            }
        }
        return null;
    }
}
