package com.huake.erp.hr.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.BooleanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.PerfEvaluatorPrivilegedScoreMapper;
import com.huake.erp.hr.entity.PerfEvaluation;
import com.huake.erp.hr.entity.PerfEvaluatorPrivilegedScore;
import com.huake.erp.hr.entity.PerfExaminationRuleSnapshot;
import com.huake.erp.hr.entity.scheme.PerfSchemeBase;
import com.huake.erp.hr.service.scheme.PerfSchemeService;
import com.huake.erp.hr.vo.req.PerfEvaluationPrivilegeScoreVo;
import com.huake.erp.hr.vo.req.PerfEvaluatorPrivilegedScoreReqVo;
import com.huake.erp.hr.vo.req.rule.PerfAddSubtractScoreVo;
import com.huake.erp.hr.vo.resp.PerfEvaluationDetailRespVo;
import com.huake.erp.hr.vo.resp.PerfEvaluatorObviousScoreDetailRespVo;
import com.huake.erp.hr.vo.resp.PerfEvaluatorPrivilegedScoreDetailRespVo;
import com.huake.erp.i18n.constant.hr.I18nHrConstant;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.i18n.util.CommonI18nParamUtil;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.service.SysUserCommonService;
import org.apache.commons.compress.utils.Lists;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 特权人增减分信息 服务实现类
 *
 * @author heyangyang
 * @since 2025-03-12
 */
@Service
public class PerfEvaluatorPrivilegedScoreService extends ServiceImpl<PerfEvaluatorPrivilegedScoreMapper, PerfEvaluatorPrivilegedScore>
        implements IService<PerfEvaluatorPrivilegedScore> {
    @Resource
    private SysUserCommonService sysUserCommonService;
    @Resource
    private PerfEvaluationServiceAddService perfEvaluationServiceAddService;
    @Resource
    private PerfEvaluatorObviousScoreService perfEvaluatorObviousScoreService;
    @Resource
    private PerfEvaluationService perfEvaluationService;
    @Resource
    private PerfExaminationRuleSnapshotService ruleSnapshotService;
    @Resource
    private PerfSchemeService perfSchemeService;
    @Resource
    private I18nConverter i18nConverter;

    /**
     * 特权用户增减分项
     *
     * @param evaluationPrivilegeScore 特权用户增减分信息
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> increaseDecreasePoints(PerfEvaluationPrivilegeScoreVo evaluationPrivilegeScore) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 考核方案是否存在
        PerfEvaluationDetailRespVo evaluation = perfEvaluationServiceAddService.getBaseMapper()
                .selectPerfEvaluationRespVoById(evaluationPrivilegeScore.getEvaluationId());
        ErrorCodeModel errorCodeModel = perfEvaluationServiceAddService.checkEvaluation(evaluation, user);
        if (Objects.nonNull(errorCodeModel)) {
            return BaseResult.ofFail(HrErrorCode.HR_PERF_EVALUATION_TIP_1);
        }

        PerfExaminationRuleSnapshot snapshot = ruleSnapshotService.getById(evaluation.getSnapshotId());
        errorCodeModel = checkScoreData(evaluation, evaluationPrivilegeScore.getPerfEvaluatorPrivilegedScoreList(), snapshot);
        if (Objects.nonNull(errorCodeModel)) {
            return BaseResult.ofFail(errorCodeModel);
        }

        // 新增当前特权人的评分信息
        upsert(evaluationPrivilegeScore);

        // 计算最终得分信息
        BigDecimal examineScore = calculateScore(evaluation);

        // 更新绩效评估信息
        updateEvaluation(evaluation, examineScore, user, snapshot);
        return BaseResult.ofSuccess();
    }

    public Map<Long, List<PerfEvaluatorPrivilegedScoreDetailRespVo>> selectMapByEvaluationIds(List<Long> evaluationIds) {
        if (CollUtil.isEmpty(evaluationIds)) {
            return new HashMap<>();
        }
        LambdaQueryWrapper<PerfEvaluatorPrivilegedScore> wrapper = new LambdaQueryWrapper<PerfEvaluatorPrivilegedScore>()
                .in(PerfEvaluatorPrivilegedScore::getEvaluatorId, evaluationIds);
        List<PerfEvaluatorPrivilegedScore> list = list(wrapper);
        List<PerfEvaluatorPrivilegedScoreDetailRespVo> detailRespVos = list.stream().map(perfEvaluatorPrivilegedScore -> {
            PerfEvaluatorPrivilegedScoreDetailRespVo detailRespVo = new PerfEvaluatorPrivilegedScoreDetailRespVo();
            BeanUtil.copyProperties(perfEvaluatorPrivilegedScore, detailRespVo);
            detailRespVo.setAppraiserId(perfEvaluatorPrivilegedScore.getCreateBy());
            return detailRespVo;
        }).toList();
        return setAppraiserName(detailRespVos).stream().collect(Collectors.groupingBy(PerfEvaluatorPrivilegedScoreDetailRespVo::getEvaluatorId));
    }

    /**
     * 设置考核人名称
     *
     * @param list 考核人信息
     * @return 考核人信息
     */
    private List<PerfEvaluatorPrivilegedScoreDetailRespVo> setAppraiserName(List<PerfEvaluatorPrivilegedScoreDetailRespVo> list) {
        if (CollUtil.isEmpty(list)) {
            return list;
        }
        sysUserCommonService.setUserName(list, PerfEvaluatorPrivilegedScoreDetailRespVo::getAppraiserId,
                PerfEvaluatorPrivilegedScoreDetailRespVo::setAppraiserName);
        list.stream().forEach(e -> e.setAppraiserName(StringUtils.isBlank(e.getAppraiserName()) ? e.getCreateName() : e.getAppraiserName()));
        return list;
    }

    /**
     * 根据绩效评估id获取特权用户评分信息
     *
     * @param evaluationId 绩效评估id信息
     * @return 特权打分信息
     */
    public List<PerfEvaluatorPrivilegedScoreDetailRespVo> selectByEvaluationId(Long evaluationId) {
        LambdaQueryWrapper<PerfEvaluatorPrivilegedScore> wrapper = new LambdaQueryWrapper<PerfEvaluatorPrivilegedScore>()
                .eq(PerfEvaluatorPrivilegedScore::getEvaluatorId, evaluationId);
        List<PerfEvaluatorPrivilegedScore> list = list(wrapper);
        List<PerfEvaluatorPrivilegedScoreDetailRespVo> result = Lists.newArrayList();
        SecurityUserInfo user = SecurityUtil.getUser();
        for (PerfEvaluatorPrivilegedScore perfEvaluatorPrivilegedScore : list) {
            PerfEvaluatorPrivilegedScoreDetailRespVo detailRespVo = new PerfEvaluatorPrivilegedScoreDetailRespVo();
            BeanUtil.copyProperties(perfEvaluatorPrivilegedScore, detailRespVo);
            if (user.getUserId().equals(perfEvaluatorPrivilegedScore.getCreateBy())) {
                detailRespVo.setEdit(Boolean.TRUE);
            }
            detailRespVo.setAppraiserId(perfEvaluatorPrivilegedScore.getCreateBy());
            detailRespVo.setArgument(i18nConverter.convertStr(detailRespVo.getArgument(), UserLocaleContextHolder.getLocale().getLanguage()));
            result.add(detailRespVo);
        }
        return result;
    }

    /**
     * 扣除绩效
     *
     * @param evaluation 绩效评估信息
     * @param snapshot   绩效快照信息
     */
    public void handlerDeductionScore(PerfEvaluationDetailRespVo evaluation, PerfExaminationRuleSnapshot snapshot) {
        PerfSchemeBase scheme = perfSchemeService.getById(evaluation.getSchemeId());
        if (BooleanUtil.isFalse(scheme.getLate()) || Objects.isNull(scheme.getDeductionScore())) {
            return;
        }
        // 新增自动扣减分数信息
        PerfEvaluatorPrivilegedScore privilegedScore = new PerfEvaluatorPrivilegedScore();
        privilegedScore.setEvaluatorId(evaluation.getEvaluationId());
        privilegedScore.setScoreType(1);
        privilegedScore.setArgument(CommonI18nParamUtil.getCurlyBracesParam(I18nHrConstant.HR_SCHEME_LATE_DEADLINE));
        privilegedScore.setScore(scheme.getDeductionScore());
        privilegedScore.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
        privilegedScore.setCreateBy(CommonConstants.SYSTEM_BY);
        privilegedScore.setCreateName("系统创建");
        privilegedScore.setCreateTime(new Date());
        privilegedScore.setUpdateBy(CommonConstants.SYSTEM_BY);
        privilegedScore.setUpdateTime(new Date());
        save(privilegedScore);

        // 计算最终得分信息
        BigDecimal examineScore = calculateScore(evaluation);

        // 更新绩效评估信息
        updateEvaluation(evaluation, examineScore, SecurityUtil.getUser(), snapshot);
    }

    /**
     * 新增/删除特权人评分信息
     *
     * @param evaluationPrivilegeScore 特权人评分信息
     */
    private void upsert(PerfEvaluationPrivilegeScoreVo evaluationPrivilegeScore) {
        SecurityUserInfo user = SecurityUtil.getUser();
        LambdaQueryWrapper<PerfEvaluatorPrivilegedScore> wrapper = new LambdaQueryWrapper<PerfEvaluatorPrivilegedScore>()
                .eq(PerfEvaluatorPrivilegedScore::getEvaluatorId, evaluationPrivilegeScore.getEvaluationId())
                .eq(PerfEvaluatorPrivilegedScore::getCreateBy, user.getUserId());
        List<PerfEvaluatorPrivilegedScore> list = list(wrapper);

        // 删除的数据
        List<PerfEvaluatorPrivilegedScoreReqVo> privilegedScoreList = evaluationPrivilegeScore.getPerfEvaluatorPrivilegedScoreList();
        List<Long> paramsPrivilegedScoreIdList = privilegedScoreList.stream().map(PerfEvaluatorPrivilegedScoreReqVo::getPrivilegedScoreId).toList();
        List<Long> removeScoreIdList = list.stream().filter(score -> !paramsPrivilegedScoreIdList.contains(score.getPrivilegedScoreId())).map(PerfEvaluatorPrivilegedScore::getPrivilegedScoreId)
                .toList();
        if (CollUtil.isNotEmpty(removeScoreIdList)) {
            LambdaUpdateWrapper<PerfEvaluatorPrivilegedScore> updateWrapper = new LambdaUpdateWrapper<PerfEvaluatorPrivilegedScore>()
                    .set(PerfEvaluatorPrivilegedScore::getDeleteFlag, NormalDeleteEnum.DELETED.getKey())
                    .set(PerfEvaluatorPrivilegedScore::getUpdateTime, new Date())
                    .in(PerfEvaluatorPrivilegedScore::getPrivilegedScoreId, removeScoreIdList);
            update(updateWrapper);
        }

        // 修改的数据
        Map<Long, PerfEvaluatorPrivilegedScoreReqVo> paramPrivilegedScoreMap = privilegedScoreList.stream()
                .filter(score -> Objects.nonNull(score.getPrivilegedScoreId()))
                .collect(Collectors.toMap(PerfEvaluatorPrivilegedScoreReqVo::getPrivilegedScoreId, Function.identity()));
        List<PerfEvaluatorPrivilegedScore> updatePrivilegedScoreList = list.stream()
                .filter(score -> paramsPrivilegedScoreIdList.contains(score.getPrivilegedScoreId())).toList();
        List<PerfEvaluatorPrivilegedScore> updateBatch = Lists.newArrayList();
        for (PerfEvaluatorPrivilegedScore perfEvaluatorPrivilegedScore : updatePrivilegedScoreList) {
            PerfEvaluatorPrivilegedScoreReqVo perfEvaluatorPrivilegedScoreReqVo = paramPrivilegedScoreMap.get(perfEvaluatorPrivilegedScore.getPrivilegedScoreId());
            if (Objects.isNull(perfEvaluatorPrivilegedScoreReqVo)) {
                continue;
            }
            perfEvaluatorPrivilegedScore.setScoreType(perfEvaluatorPrivilegedScoreReqVo.getScoreType());
            perfEvaluatorPrivilegedScore.setArgument(perfEvaluatorPrivilegedScoreReqVo.getArgument());
            perfEvaluatorPrivilegedScore.setScore(perfEvaluatorPrivilegedScoreReqVo.getScore());
            perfEvaluatorPrivilegedScore.setUpdateTime(new Date());
            updateBatch.add(perfEvaluatorPrivilegedScore);
        }
        if (CollUtil.isNotEmpty(updateBatch)) {
            updateBatchById(updateBatch);
        }

        // 新增的数据
        List<Long> dbPrivilegedScoreIdList = list.stream().map(PerfEvaluatorPrivilegedScore::getPrivilegedScoreId).toList();
        List<PerfEvaluatorPrivilegedScore> addBatch = Lists.newArrayList();
        privilegedScoreList.stream().filter(score -> !dbPrivilegedScoreIdList.contains(score.getPrivilegedScoreId())).forEach(score -> {
            PerfEvaluatorPrivilegedScore addScore = new PerfEvaluatorPrivilegedScore();
            addScore.setEvaluatorId(evaluationPrivilegeScore.getEvaluationId());
            addScore.setScoreType(score.getScoreType());
            addScore.setArgument(score.getArgument());
            addScore.setScore(score.getScore());
            addScore.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
            addScore.setCreateBy(user.getUserId());
            addScore.setCreateName(user.getRealName());
            addScore.setCreateTime(new Date());
            addScore.setUpdateBy(user.getUserId());
            addScore.setUpdateTime(new Date());
            addScore.setPrivilegedScoreId(IdWorker.getId(addScore));
            addBatch.add(addScore);
        });
        if (CollUtil.isNotEmpty(addBatch)) {
            saveBatch(addBatch);
        }
    }

    /**
     * 机选绩效评估的最终得分
     *
     * @param evaluation 绩效评估
     * @return 最终得分
     */
    private BigDecimal calculateScore(PerfEvaluationDetailRespVo evaluation) {
        // 获取所有的增减分信息 和绩效评估的基础得分进行相加
        // 基础分数获取
        List<PerfEvaluatorObviousScoreDetailRespVo> perfEvaluatorObviousScoreDetailRespVos = perfEvaluatorObviousScoreService.selectByEvaluationId(evaluation.getEvaluationId());
        BigDecimal addScore = perfEvaluatorObviousScoreDetailRespVos.stream().filter(score -> score.getScoreType().equals(0))
                .map(PerfEvaluatorObviousScoreDetailRespVo::getScore).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal subtractScore = perfEvaluatorObviousScoreDetailRespVos.stream().filter(score -> score.getScoreType().equals(1))
                .map(PerfEvaluatorObviousScoreDetailRespVo::getScore).reduce(BigDecimal.ZERO, BigDecimal::add);
        // 特权分数获取
        List<PerfEvaluatorPrivilegedScoreDetailRespVo> perfEvaluatorPrivilegedScoreDetailRespVos = selectByEvaluationId(evaluation.getEvaluationId());
        BigDecimal privilegeAddScore = perfEvaluatorPrivilegedScoreDetailRespVos.stream().filter(score -> score.getScoreType().equals(0))
                .map(PerfEvaluatorPrivilegedScoreDetailRespVo::getScore).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal privilegeSubtractScore = perfEvaluatorPrivilegedScoreDetailRespVos.stream().filter(score -> score.getScoreType().equals(1))
                .map(PerfEvaluatorPrivilegedScoreDetailRespVo::getScore).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal examineScore = evaluation.getBasicScore().add(addScore).add(privilegeAddScore).subtract(subtractScore).subtract(privilegeSubtractScore);
        return Objects.isNull(examineScore) || examineScore.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : examineScore;
    }

    /**
     * 更新绩绩效评估信息
     *
     * @param evaluation   绩效评估信息
     * @param examineScore 最终得分
     * @param user         当前操作用户
     * @param snapshot
     */
    private void updateEvaluation(PerfEvaluationDetailRespVo evaluation, BigDecimal examineScore, SecurityUserInfo user, PerfExaminationRuleSnapshot snapshot) {
        // 设置评估的分数信息 考核等级等信息
        PerfEvaluation updateEvaluation = new PerfEvaluation();
        updateEvaluation.setEvaluationId(evaluation.getEvaluationId());
        updateEvaluation.setExamineScore(examineScore);
        updateEvaluation.setUpdateBy(user.getUserId());
        updateEvaluation.setUpdateTime(new Date());
        perfEvaluationService.setExamineLevelAndCoefficient(updateEvaluation, snapshot, updateEvaluation.getExamineScore());
        perfEvaluationService.getBaseMapper().updateByIdIgnoreUser(updateEvaluation);
    }

    /**
     * 校验提交时的数据
     *
     * @param evaluation          绩效评估信息
     * @param privilegedScoreList 校验数据是否合法
     * @param snapshot
     * @return #{@link ErrorCodeModel}
     */
    private ErrorCodeModel checkScoreData(PerfEvaluation evaluation, List<PerfEvaluatorPrivilegedScoreReqVo> privilegedScoreList,
                                          PerfExaminationRuleSnapshot snapshot) {
        // 增减分数据判断
        for (PerfEvaluatorPrivilegedScoreReqVo scoreReqVo : privilegedScoreList) {
            // 增分项最大值判断
            if (scoreReqVo.getScoreType() == NumberConstants.ZERO && BigDecimal.ZERO.compareTo(scoreReqVo.getScore()) == NumberConstants.ZERO) {
                return HrErrorCode.HR_PERF_SCORE_ADD_NOT_ZERO;
            } else if (scoreReqVo.getScoreType() == NumberConstants.ONE && BigDecimal.ZERO.compareTo(scoreReqVo.getScore()) == NumberConstants.ZERO) {
                return HrErrorCode.HR_PERF_SCORE_SUBTRACT_NOT_ZERO;
            }
        }

        PerfAddSubtractScoreVo addSubtractScore = snapshot.getRuleData().getAddSubtractScore();
        if (privilegedScoreList.stream().filter(score -> score.getScoreType() == 0).anyMatch(score -> score.getScore().compareTo(addSubtractScore.getAddScore()) > 0)) {
            return HrErrorCode.HR_PERF_SCORE_ADD_EXCEED_MAXIMUM;
        }
        if (privilegedScoreList.stream().filter(score -> score.getScoreType() == 1).anyMatch(score -> score.getScore().compareTo(addSubtractScore.getSubtractScore()) > 0)) {
            return HrErrorCode.HR_PERF_SCORE_SUBTRACT_EXCEED_MAXIMUM;
        }
        return null;
    }
}
