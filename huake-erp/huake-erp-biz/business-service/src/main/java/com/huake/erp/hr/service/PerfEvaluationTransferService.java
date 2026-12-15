package com.huake.erp.hr.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.util.DateFormatUtil;
import com.huake.erp.common.tools.util.NumberToChineseUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.entity.PerfEvaluation;
import com.huake.erp.hr.entity.PerfEvaluatorObvious;
import com.huake.erp.hr.entity.PerfEvaluatorObviousRule;
import com.huake.erp.hr.entity.PerfEvaluatorTransferRecord;
import com.huake.erp.hr.entity.PerfEvaluatorTransferUser;
import com.huake.erp.hr.entity.PerfExaminationRuleSnapshot;
import com.huake.erp.hr.enums.EvaluationStatusEnum;
import com.huake.erp.hr.vo.PerfTransferUserInfo;
import com.huake.erp.hr.vo.req.PerfTransferBatchReqVo;
import com.huake.erp.hr.vo.req.PerfTransferReqVo;
import com.huake.erp.hr.vo.req.rule.PerfScoreVo;
import com.huake.erp.hr.vo.resp.PerfTransferInfoRespVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.security.model.SecurityUserInfo;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;

import javax.annotation.Resource;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;

/**
 * 绩效评估转交服务
 *
 * @author heyangyang
 * @since 2025-03-07
 */
@Service
public class PerfEvaluationTransferService {

    @Resource
    private PerfEvaluationService perfEvaluationService;
    @Resource
    private PerfEvaluatorObviousService perfEvaluatorObviousService;
    @Resource
    private PerfExaminationRuleSnapshotService perfExaminationRuleSnapshotService;
    @Resource
    private PerfEvaluatorObviousRuleService perfEvaluatorObviousRuleService;
    @Resource
    private PerfEvaluatorTransferUserService perfEvaluatorTransferUserService;
    @Resource
    private PerfEvaluatorTransferRecordService perfEvaluatorTransferRecordService;
    @Resource
    private PerfEvaluationStartService perfEvaluationStartService;
    @Resource
    private PerfEvaluationServiceDetailService perfEvaluationServiceDetailService;

    /**
     * 评估人转交
     *
     * @param transferReqVo 转交参数
     * @return 状态码
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> transfer(PerfTransferReqVo transferReqVo) {
        PerfEvaluation evaluation = perfEvaluationService.getById(transferReqVo.getEvaluationId());
        ErrorCodeModel errorCodeModel = checkData(transferReqVo, evaluation);
        if (Objects.nonNull(errorCodeModel)) {
            return BaseResult.ofFail(errorCodeModel);
        }
        // 当前用户信息
        SecurityUserInfo user = SecurityUtil.getUser();

        List<PerfTransferUserInfo> transferUserInfoList = transferReqVo.getTransferUserInfoList()
                .stream().sorted(Comparator.comparing(PerfTransferUserInfo::getLeave)).toList();


        PerfTransferUserInfo firstUserInfo = transferUserInfoList.get(0);
        // 当前节点的评分人信息
        Long obviousId = evaluation.getObviousId();

        // 当前节点评分人信息
        List<PerfEvaluatorObvious> obviousList = perfEvaluatorObviousService.getEvaluatorObviousByEvaluationId(evaluation.getEvaluationId());
        // 获取当前等级的数据
        PerfEvaluatorObvious perfEvaluatorObvious = obviousList.stream().filter(obv -> obv.getLevel().equals(firstUserInfo.getLeave())).findFirst().get();
        // 新增转交人信息
        PerfEvaluatorObvious perfEvaluatorObviousAdd = getFirstTransferObvious(firstUserInfo, evaluation, user, perfEvaluatorObvious);

        // 新增评分规则信息
        List<PerfEvaluatorObviousRule> perfEvaluatorObviousRuleAdd = getFirstTransferObviousRule(perfEvaluatorObvious.getObviousId(), perfEvaluatorObviousAdd.getObviousId(), user);
        // 全部转交
        setEvaluatorValue(evaluation, user, perfEvaluatorObviousAdd);
        // 新增转交人信息
        List<PerfEvaluatorTransferUser> perfEvaluatorTransferUserAddList = getPerfEvaluatorTransferUser(transferUserInfoList, evaluation);
        // 新增转交记录
        List<PerfEvaluatorTransferRecord> perfEvaluatorTransferRecordAddList = getPerfEvaluatorTransferRecord(transferReqVo, evaluation, obviousList, user);

        // 更新绩效评估信息
        perfEvaluationService.updateById(evaluation);

        // 新增评分人信息
        perfEvaluatorObviousService.save(perfEvaluatorObviousAdd);

        // 新增评分规则信息
        perfEvaluatorObviousRuleService.saveBatch(perfEvaluatorObviousRuleAdd);

        // 新增自定义转交信息
        if (CollUtil.isNotEmpty(perfEvaluatorTransferUserAddList)) {
            perfEvaluatorTransferUserService.saveBatch(perfEvaluatorTransferUserAddList);
        }

        // 新增转交记录
        if (CollUtil.isNotEmpty(perfEvaluatorTransferRecordAddList)) {
            perfEvaluatorTransferRecordService.saveBatch(perfEvaluatorTransferRecordAddList);
        }

        // 单个删除
        if (!Objects.equals(obviousId, NumberConstants.LONG_ZERO)) {
            perfEvaluatorObviousService.deleteTransferInfo(Collections.singletonList(obviousId));
        } else {
            // 删除除了自评分的所有打分人信息
            List<Integer> leaveList = transferUserInfoList.stream().map(PerfTransferUserInfo::getLeave).toList();
            List<Long> deleteObviousIdList = obviousList.stream().filter(obv -> leaveList.contains(obv.getLevel())).map(PerfEvaluatorObvious::getObviousId).toList();
            perfEvaluatorObviousService.deleteTransferInfo(deleteObviousIdList);
        }

        // 发送转交信息
        perfEvaluationStartService.toBeRatedMessage(Collections.singletonList(evaluation));
        return BaseResult.ofSuccess();
    }


    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> batchTransfer(PerfTransferBatchReqVo batchReqVo) {
        BaseResult<Object> result = perfEvaluationServiceDetailService.batchTransferInformation(batchReqVo.getEvaluationIdList());
        if (!result.isSuccess()) {
            return result;
        }

        PerfTransferInfoRespVo data = (PerfTransferInfoRespVo) result.getData();
        List<Integer> leaveList = batchReqVo.getTransferUserInfoList().stream().map(PerfTransferUserInfo::getLeave).toList();
        if (data.getTransferLeave().size() != leaveList.size() || !data.getTransferLeave().containsAll(leaveList)) {
            return BaseResult.ofFail(HrErrorCode.HR_PERF_EVALUATION_LEAVE_CHANGE);
        }

        // 批量提交
        for (Long evaluationId : batchReqVo.getEvaluationIdList()) {
            PerfTransferReqVo transferReqVo = new PerfTransferReqVo();
            transferReqVo.setEvaluationId(evaluationId);
            transferReqVo.setReason(batchReqVo.getReason());
            transferReqVo.setTransferUserInfoList(batchReqVo.getTransferUserInfoList());
            BaseResult<Object> transfer = transfer(transferReqVo);
            if (!transfer.isSuccess()) {
                TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                return transfer;
            }
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 校验数据的合法性
     * <p>
     * 校验状态是否可以转交
     * 校验转交的人数以及信息是否正确
     * 校验是否是被考核人转交
     *
     * @param transferReqVo 请求参数
     * @param evaluation    当前绩效评估
     * @return 返回数据
     */
    public ErrorCodeModel checkData(PerfTransferReqVo transferReqVo, PerfEvaluation evaluation) {
        ErrorCodeModel errorCodeModel = checkEvaluation(evaluation);
        if (Objects.nonNull(errorCodeModel)) {
            return errorCodeModel;
        }
        List<PerfTransferUserInfo> transferUserInfoList = transferReqVo.getTransferUserInfoList();
        // 校验被转交人中是否存在被考核人
        if (transferUserInfoList.stream().anyMatch(us -> us.getUserId().equals(evaluation.getAssessorId()))) {
            return HrErrorCode.HR_PERF_TRANSFER_NOT_ASSESSED_PERSON;
        }

        // 校验转交的信息是否满足
        if (!Objects.equals(evaluation.getAppraiserId(), NumberConstants.LONG_ZERO) && transferUserInfoList.size() > NumberConstants.ONE) {
            return HrErrorCode.HR_PERF_TRANSFER_CURRENT_ALLOW_ONE;
        }
        // 校验转交节点是否正确
        List<PerfEvaluatorObvious> obviousList = perfEvaluatorObviousService.getEvaluatorObviousByEvaluationId(transferReqVo.getEvaluationId());
        errorCodeModel = checkObviousEvaluation(obviousList);
        if (Objects.nonNull(errorCodeModel)) {
            return errorCodeModel;
        }
        List<Integer> levaeList = obviousList.stream()
                .filter(obivous -> !EvaluationStatusEnum.EVALUATED.getValue().equals(obivous.getEvaluationStatus()))
                .map(PerfEvaluatorObvious::getLevel)
                .filter(leave -> !NumberConstants.INTEGER_ZERO.equals(leave))
                .toList();
        List<Integer> paramLeaveList = transferUserInfoList.stream().map(PerfTransferUserInfo::getLeave).toList();
        if (Objects.equals(evaluation.getAppraiserId(), NumberConstants.LONG_ZERO)
                && (!new HashSet<>(levaeList).containsAll(paramLeaveList) || levaeList.size() != paramLeaveList.size())) {
            return HrErrorCode.HR_PERF_TRANSFER_ALL_ALLOW;
        }
        return null;
    }

    /**
     * 校验评估信息
     *
     * @param evaluation 绩效评估信息
     * @return 是否有误 null校验通过 其他校验失败
     */
    public ErrorCodeModel checkEvaluation(PerfEvaluation evaluation) {
        // 绩效评估不存在
        if (Objects.isNull(evaluation)) {
            return HrErrorCode.HR_PERF_EVALUATION_NOT_EXISTS;
        }

        SecurityUserInfo user = SecurityUtil.getUser();
        // 被考核人不允许被转交
        if (Objects.equals(user.getUserId(), evaluation.getAssessorId())) {
            return HrErrorCode.HR_PERF_TRANSFER_ASSESSED_PERSON_ALLOWED;
        }

        // 状态校验
        List<Integer> evaluationStatusList = Arrays.asList(EvaluationStatusEnum.EVALUATED.getValue(), EvaluationStatusEnum.CONFIRMED.getValue(),
                EvaluationStatusEnum.ARCHIVED.getValue(), EvaluationStatusEnum.CANCEL.getValue());
        if (evaluationStatusList.contains(evaluation.getEvaluationStatus())) {
            return HrErrorCode.HR_PERF_TRANSFER_STATUS_ERROR;
        }
        return null;
    }

    /**
     * 判断评估人的信息是否可以转交
     *
     * @param obviousList 判断是否可以转交
     * @return 是否有误 null校验通过 其他校验失败
     */
    public ErrorCodeModel checkObviousEvaluation(List<? extends PerfEvaluatorObvious> obviousList) {
        // 最大数据
        Integer maxLeave = obviousList.stream().map(PerfEvaluatorObvious::getLevel)
                .max(Comparator.comparingInt(o -> o)).orElse(0);
        if (maxLeave == 0) {
            return HrErrorCode.HR_PERF_TRANSFER_SELF_NOT_ALLOWED;
        }
        return null;
    }

    /**
     * 转交记录获取
     *
     * @param transferReqVo 转交信息
     * @param evaluation    绩效评估信息
     * @param obviousList   已存在的评分人信息
     * @param user          当前操作人
     * @return 转交记录
     */
    private List<PerfEvaluatorTransferRecord> getPerfEvaluatorTransferRecord(PerfTransferReqVo transferReqVo, PerfEvaluation evaluation,
                                                                             List<PerfEvaluatorObvious> obviousList, SecurityUserInfo user) {
        List<PerfTransferUserInfo> transferUserInfoList = transferReqVo.getTransferUserInfoList();
        String reason = transferReqVo.getReason();
        List<PerfEvaluatorTransferRecord> result = Lists.newArrayList();
        for (PerfTransferUserInfo perfTransferUserInfo : transferUserInfoList) {
            PerfEvaluatorObvious perfEvaluatorObvious = obviousList.stream()
                    .filter(obv -> Objects.equals(obv.getLevel(), perfTransferUserInfo.getLeave()))
                    .findFirst().orElse(null);
            if (Objects.isNull(perfEvaluatorObvious)) {
                continue;
            }
            PerfEvaluatorTransferRecord perfEvaluatorTransferRecord = new PerfEvaluatorTransferRecord();
            perfEvaluatorTransferRecord.setEvaluationId(evaluation.getEvaluationId());
            perfEvaluatorTransferRecord.setLevel(perfTransferUserInfo.getLeave());
            perfEvaluatorTransferRecord.setOriginalReviewerId(perfEvaluatorObvious.getAppraiserId());
            perfEvaluatorTransferRecord.setOriginalReviewerUser(perfEvaluatorObvious.getAppraiserName());
            perfEvaluatorTransferRecord.setReviewerId(perfTransferUserInfo.getUserId());
            perfEvaluatorTransferRecord.setReviewerUser(perfTransferUserInfo.getUserName());

            perfEvaluatorTransferRecord.setOperationContent("转交".concat(NumberToChineseUtil.convertNumberToChinese(perfTransferUserInfo.getLeave()))
                    .concat("级评分：").concat(perfEvaluatorObvious.getAppraiserName())
                    .concat("->").concat(perfEvaluatorTransferRecord.getReviewerUser()));
            perfEvaluatorTransferRecord.setReason(StringUtils.isEmpty(reason) ? StringUtils.EMPTY : reason);
            perfEvaluatorTransferRecord.setCreateBy(user.getUserId());
            perfEvaluatorTransferRecord.setCreateName(user.getRealName());
            perfEvaluatorTransferRecord.setCreateTime(new Date());
            perfEvaluatorTransferRecord.setTransferRecordId(IdWorker.getId(perfEvaluatorTransferRecord));
            result.add(perfEvaluatorTransferRecord);
        }
        return result;
    }

    /**
     * 设置自定义评分人信息
     *
     * @param transferUserInfoList 转交人信息
     * @param evaluation           评估信息
     * @return 自定义评分人信息
     */
    private List<PerfEvaluatorTransferUser> getPerfEvaluatorTransferUser(List<PerfTransferUserInfo> transferUserInfoList, PerfEvaluation evaluation) {
        if (transferUserInfoList.size() == 1) {
            return Lists.newArrayList();
        }

        List<PerfEvaluatorTransferUser> result = Lists.newArrayList();
        for (int i = 1; i < transferUserInfoList.size(); i++) {
            PerfTransferUserInfo perfTransferUserInfo = transferUserInfoList.get(i);
            PerfEvaluatorTransferUser perfEvaluatorTransferUser = new PerfEvaluatorTransferUser();
            perfEvaluatorTransferUser.setEvaluationId(evaluation.getEvaluationId());
            perfEvaluatorTransferUser.setLevel(perfTransferUserInfo.getLeave());
            perfEvaluatorTransferUser.setUserId(perfTransferUserInfo.getUserId());
            perfEvaluatorTransferUser.setUserName(perfTransferUserInfo.getUserName());
            perfEvaluatorTransferUser.setTransferUserId(IdWorker.getId(perfEvaluatorTransferUser));
            result.add(perfEvaluatorTransferUser);
        }
        return result;
    }

    /**
     * 绩效评估设置
     *
     * @param evaluation              绩效评估信息
     * @param user                    当前操作用户
     * @param perfEvaluatorObviousAdd 新增的评分人信息
     */
    private void setEvaluatorValue(PerfEvaluation evaluation,
                                   SecurityUserInfo user, PerfEvaluatorObvious perfEvaluatorObviousAdd) {
        if (Objects.equals(evaluation.getAppraiserId(), NumberConstants.LONG_ZERO)) {
            // 非系统设置人员信息
            evaluation.setPerformanceSetting(Boolean.FALSE);
        }
        evaluation.setAppraiserId(perfEvaluatorObviousAdd.getAppraiserId());
        evaluation.setObviousId(perfEvaluatorObviousAdd.getObviousId());
        // 绩效设置快照信息 设置截止日期
        PerfExaminationRuleSnapshot ruleSnapshot = perfExaminationRuleSnapshotService.getById(evaluation.getSnapshotId());
        PerfScoreVo scoreSetting = ruleSnapshot.getRuleData().getScoreSetting().getScoreList().get(perfEvaluatorObviousAdd.getSubscript());
        evaluation.setFailureDate(DateFormatUtil.addDayLatestTime(new Date(), scoreSetting.getScoreDeadline()));

        evaluation.setUpdateTime(new Date());
        evaluation.setUpdateBy(user.getUserId());
    }

    /**
     * 获取评估分数细则
     *
     * @param originalObviousId 原评分id
     * @param obviousId         现评分人id
     * @param user              当前操作用户
     * @return 评估分数细则
     */
    private List<PerfEvaluatorObviousRule> getFirstTransferObviousRule(Long originalObviousId, Long obviousId, SecurityUserInfo user) {
        List<PerfEvaluatorObviousRule> result = Lists.newArrayList();
        List<PerfEvaluatorObviousRule> perfEvaluatorObviousRules = perfEvaluatorObviousRuleService.selectByObviousId(originalObviousId);
        for (PerfEvaluatorObviousRule perfEvaluatorObviousRule : perfEvaluatorObviousRules) {
            PerfEvaluatorObviousRule perfEvaluatorObviousRuleAdd = new PerfEvaluatorObviousRule();
            perfEvaluatorObviousRuleAdd.setObviousId(obviousId);
            perfEvaluatorObviousRuleAdd.setSchemeContentId(perfEvaluatorObviousRule.getSchemeContentId());
            perfEvaluatorObviousRuleAdd.setCompleteDescription(StringUtils.EMPTY);
            perfEvaluatorObviousRuleAdd.setMark(null);
            perfEvaluatorObviousRuleAdd.setScore(null);
            perfEvaluatorObviousRuleAdd.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
            perfEvaluatorObviousRuleAdd.setCreateBy(user.getUserId());
            perfEvaluatorObviousRuleAdd.setCreateTime(new Date());
            perfEvaluatorObviousRuleAdd.setUpdateBy(user.getUserId());
            perfEvaluatorObviousRuleAdd.setUpdateTime(new Date());
            perfEvaluatorObviousRuleAdd.setObviousRuleId(IdWorker.getId(perfEvaluatorObviousRuleAdd));
            result.add(perfEvaluatorObviousRuleAdd);
        }
        return result;
    }

    /**
     * 获取首个转交人信息
     *
     * @param firstUserInfo        转交人信息
     * @param evaluation           绩效评估对象
     * @param user                 当前操作用户
     * @param perfEvaluatorObvious 当前节点评分人信息
     */
    private PerfEvaluatorObvious getFirstTransferObvious(PerfTransferUserInfo firstUserInfo, PerfEvaluation evaluation,
                                                         SecurityUserInfo user, PerfEvaluatorObvious perfEvaluatorObvious) {

        PerfEvaluatorObvious result = new PerfEvaluatorObvious();
        result.setEvaluationId(evaluation.getEvaluationId());
        result.setAppraiserId(firstUserInfo.getUserId());
        result.setAppraiserName(firstUserInfo.getUserName());
        result.setLevel(firstUserInfo.getLeave());
        result.setSubscript(perfEvaluatorObvious.getSubscript());
        result.setPrimaryProportion(perfEvaluatorObvious.getPrimaryProportion());
        result.setSecondaryProportion(perfEvaluatorObvious.getSecondaryProportion());
        result.setTertiaryProportion(perfEvaluatorObvious.getTertiaryProportion());
        result.setEvaluationStatus(EvaluationStatusEnum.NOT_EVALUATED.getValue());
        result.setScore(null);
        result.setRatingDate(null);
        result.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
        result.setCreateBy(user.getUserId());
        result.setCreateTime(new Date());
        result.setUpdateBy(user.getUserId());
        result.setUpdateTime(new Date());
        result.setObviousId(IdWorker.getId(result));
        return result;
    }
}
