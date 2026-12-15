package com.huake.erp.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.huake.erp.common.tools.util.DateFormatUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.PerfEvaluationMapper;
import com.huake.erp.hr.dao.PerfReviewMapper;
import com.huake.erp.hr.entity.PerfEvaluation;
import com.huake.erp.hr.entity.PerfEvaluatorObvious;
import com.huake.erp.hr.entity.PerfExaminationRuleSnapshot;
import com.huake.erp.hr.entity.review.PerfReviewBase;
import com.huake.erp.hr.entity.scheme.PerfSchemeBase;
import com.huake.erp.hr.enums.EvaluationStatusEnum;
import com.huake.erp.hr.enums.review.PerfReviewStatusEnum;
import com.huake.erp.hr.enums.review.PerfReviewTypeEnum;
import com.huake.erp.hr.service.review.PerfReviewService;
import com.huake.erp.hr.service.scheme.PerfSchemeService;
import com.huake.erp.hr.vo.req.review.PerfReviewBaseVo;
import com.huake.erp.hr.vo.req.rule.PerfAddSubtractScoreVo;
import com.huake.erp.hr.vo.req.rule.PerfExaminationRuleData;
import com.huake.erp.hr.vo.req.rule.PerfReviewFirstVo;
import com.huake.erp.hr.vo.req.rule.PerfReviewSettingVo;
import com.huake.erp.hr.vo.resp.EvaluatorShowScoreVo;
import com.huake.erp.hr.vo.resp.PerfEvaluationDetailRespVo;
import com.huake.erp.hr.vo.resp.PerfEvaluationRespVo;
import com.huake.erp.hr.vo.resp.PerfEvaluatorObviousRespVo;
import com.huake.erp.hr.vo.resp.PerfEvaluatorObviousRuleDetailHierarchyRespVo;
import com.huake.erp.hr.vo.resp.PerfEvaluatorObviousRuleDetailRespVo;
import com.huake.erp.hr.vo.resp.PerfEvaluatorObviousScoreDetailRespVo;
import com.huake.erp.hr.vo.resp.PerfTransferInfoRespVo;
import com.huake.erp.hr.vo.resp.scheme.PerfEvaluationBtnPermissionVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserQueryService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 绩效评估详情服务类
 *
 * @author heyangyang
 * @since 2024-08-22
 */
@Service
public class PerfEvaluationServiceDetailService extends ServiceImpl<PerfEvaluationMapper, PerfEvaluation> {

    @Resource
    private PerfEvaluatorObviousRuleService perfEvaluatorObviousRuleService;
    @Resource
    private PerfEvaluatorObviousScoreService perfEvaluatorObviousScoreService;
    @Resource
    private PerfEvaluatorObviousCommentService perfEvaluatorObviousCommentService;
    @Resource
    private PerfExaminationRuleSnapshotService ruleSnapshotService;
    @Resource
    private PerfEvaluatorObviousService perfEvaluatorObviousService;
    @Resource
    private PerfEvaluationService perfEvaluationService;
    @Resource
    private PerfSchemeService perfSchemeService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private PerfReviewMapper reviewMapper;
    @Resource
    private HrEmployeeFileService employeeFileService;
    @Resource
    private PerfEvaluatorPrivilegedPersonService perfEvaluatorPrivilegedPersonService;
    @Resource
    private PerfReviewService perfReviewService;
    @Resource
    private PerfEvaluationTransferService perfEvaluationTransferService;
    @Resource
    private PerfEvaluatorPrivilegedScoreService perfEvaluatorPrivilegedScoreService;
    @Resource
    private PerfEvaluationCheckService perfEvaluationCheckService;

    /**
     * 绩效评估id获取评估详情
     *
     * @param evaluationId 绩效评估id
     * @return 详情
     */
    public BaseResult<PerfEvaluationRespVo> detail(Long evaluationId) {
        PerfEvaluationDetailRespVo perfEvaluation = baseMapper.selectPerfEvaluationRespVoById(evaluationId);
        // 数据属于其它组织时按无数据处理，避免用其它组织的编号查看考核
        if (Objects.isNull(perfEvaluation)
                || !Objects.equals(perfEvaluation.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(HrErrorCode.HR_PERF_EVALUATION_NOT_EXISTS);
        }
        // 评估设置快照
        Long snapshotId = perfEvaluation.getSnapshotId();
        PerfExaminationRuleSnapshot snapshot = ruleSnapshotService.getById(snapshotId);


        PerfEvaluationRespVo respVo = new PerfEvaluationRespVo();
        respVo.setEvaluation(setPerfEvaluationOtherInfo(perfEvaluation, snapshot));

        // 获取打分信息
        respVo.setEvaluatorObviousList(perfEvaluatorObviousService.selectByEvaluationId(evaluationId));

        // 获取考核信息
        respVo.setEvaluatorObviousRuleList(perfEvaluatorObviousRuleService.selectByEvaluationId(evaluationId));

        // 获取评估增减分项
        respVo.setEvaluatorObviousScoreList(perfEvaluatorObviousScoreService.selectByEvaluationId(evaluationId));

        // 特权用户增减分项
        respVo.setEvaluatorPrivilegedScoreList(perfEvaluatorPrivilegedScoreService.selectByEvaluationId(evaluationId));

        // 评估小结获取
        respVo.setEvaluatorObviousCommentList(perfEvaluatorObviousCommentService.selectByEvaluationId(evaluationId));

        // 判断当前登录用户是否为特权用户
        boolean isPrivilegeUser = perfEvaluatorPrivilegedPersonService.judgePrivilegeUser(perfEvaluation.getEvaluationId(), SecurityUtil.getUser().getUserId());
        respVo.setIsPrivilegeUser(isPrivilegeUser);

        // 评估快照设置规则
        Map<Long, PerfExaminationRuleData> ruleDataSnapshotMap = ruleSnapshotService.getRuleDataSnapshotMap(Lists.newArrayList(perfEvaluation.getSnapshotId()));
        respVo.setSnapshotRuleData(ruleDataSnapshotMap.get(perfEvaluation.getSnapshotId()));
        // 是否允许自评
        Boolean enableSelfEvaluation = ruleSnapshotService.enableSelfEvaluation(perfEvaluation.getSnapshotId());
        respVo.setEnableSelfEvaluation(enableSelfEvaluation);
        // 设置分数显示与否
        setShowScore(respVo);
        // 设置增减分项是否可以编辑
        setEditObviousScore(respVo.getEvaluatorObviousScoreList(), perfEvaluation);
        // 设置按钮权限
        setButtonAuth(respVo, perfEvaluation);
        // 设置转交信息
        setTransferInfo(respVo, perfEvaluation);
        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 获取评估转交信息
     *
     * @param evaluationId 评估id
     * @return 转交信息
     */
    public BaseResult<PerfTransferInfoRespVo> transferInformation(Long evaluationId) {
        PerfTransferInfoRespVo perfTransferInfo = new PerfTransferInfoRespVo();
        perfTransferInfo.setTransfer(Boolean.TRUE);

        PerfEvaluation evaluation = getById(evaluationId);
        // 评估属于其它组织时按无数据处理
        if (Objects.nonNull(evaluation) && !Objects.equals(evaluation.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(HrErrorCode.HR_PERF_EVALUATION_NOT_EXISTS);
        }
        List<PerfEvaluatorObvious> obviousList = perfEvaluatorObviousService.getEvaluatorObviousByEvaluationId(evaluationId);

        ErrorCodeModel errorCodeModel = checkTransferInfo(evaluation, obviousList);
        if (Objects.nonNull(errorCodeModel)) {
            return BaseResult.ofFail(errorCodeModel);
        }
        setTransferLeave(obviousList, evaluation, perfTransferInfo);
        return BaseResult.ofSuccess(perfTransferInfo);
    }

    /**
     * 批量转交是否可以转交信息获取
     *
     * @param evaluationIds 批量转交id
     * @return 转交信息
     */
    public BaseResult<Object> batchTransferInformation(List<Long> evaluationIds) {
        PerfTransferInfoRespVo perfTransferInfo = new PerfTransferInfoRespVo();
        perfTransferInfo.setTransfer(Boolean.TRUE);

        List<PerfEvaluation> perfEvaluationList = listByIds(evaluationIds);
        List<PerfEvaluatorObvious> obviousList = perfEvaluatorObviousService.getEvaluatorObviousByEvaluationIds(evaluationIds);
        Map<Long, List<PerfEvaluatorObvious>> evaluationMap = obviousList.stream().collect(Collectors.groupingBy(PerfEvaluatorObvious::getEvaluationId));

        // 和单个校验保持一致
        for (PerfEvaluation perfEvaluation : perfEvaluationList) {
            List<PerfEvaluatorObvious> perfEvaluatorObviousList = evaluationMap.get(perfEvaluation.getEvaluationId());
            ErrorCodeModel errorCodeModel = checkTransferInfo(perfEvaluation, perfEvaluatorObviousList);
            if (Objects.nonNull(errorCodeModel)) {
                return BaseResult.ofFail(errorCodeModel);
            }
        }

        // 校验转交的层级是否一致 如 转交的都是一级、二级、一二级
        ErrorCodeModel errorCodeModel = checkTransferLeave(perfEvaluationList, evaluationMap);
        if (Objects.nonNull(errorCodeModel)) {
            return BaseResult.ofFail(errorCodeModel);
        }

        // 获取批量转交信息
        PerfEvaluation perfEvaluation = perfEvaluationList.get(0);
        setTransferLeave(evaluationMap.get(perfEvaluation.getEvaluationId()), perfEvaluation, perfTransferInfo);
        return BaseResult.ofSuccess(perfTransferInfo);
    }

    /**
     * 申诉
     *
     * @param id 评估id
     */
    public BaseResult<PerfReviewBaseVo> appeal(Long id) {
        PerfEvaluationDetailRespVo perfEvaluation = baseMapper.selectPerfEvaluationRespVoById(id);
        PerfReviewBaseVo baseVo = new PerfReviewBaseVo();
        // 判断是否可以申诉
        BaseResult<PerfReviewBaseVo> checkResult = canBeAppeal(perfEvaluation, baseVo);
        if (checkResult != null) {
            return checkResult;
        }

        SecurityUserInfo user = SecurityUtil.getUser();
        baseVo.setStatus(PerfReviewStatusEnum.UNCOMPLETED.getVal());
        baseVo.setDeptName(perfEvaluation.getDeptName());
        baseVo.setPostName(perfEvaluation.getPostName());
        // 获取对应方案信息
        PerfSchemeBase schemeBase = perfSchemeService.getById(perfEvaluation.getSchemeId());
        baseVo.setAssessId(id);
        baseVo.setSchemeId(perfEvaluation.getSchemeId());
        baseVo.setCycleType(schemeBase.getCycleType());
        baseVo.setCycleTime(schemeBase.getCycleTime());
        baseVo.setInitialScore(perfEvaluation.getExamineScore());
        baseVo.setAssessCode(perfEvaluation.getEvaluationCode());
        baseVo.setAssessTitle(perfEvaluation.getName());
        // 当前登陆人直属上级
        SysUser immediateLeader = sysUserQueryService.getUserImmediateLeader(user.getUserId(), user.getOrgId());
        if (Objects.nonNull(immediateLeader)) {
            baseVo.setImmediateLeader(immediateLeader.getUserId());
            baseVo.setImmediateLeaderName(immediateLeader.getRealName());
        }
        // 获取入职时间
//        Date employeeEntryDate = employeeFileService.getEmployeeEntryDate(user.getRealName(),
//                perfEvaluation.getDeptName(), perfEvaluation.getPostName());
//        baseVo.setEntryTime(employeeEntryDate);
        return BaseResult.ofSuccess(baseVo);
    }


    /**
     * 是否可以申诉
     *
     * @param perfEvaluation 评估ID
     * @return 是否可以申诉
     */
    private BaseResult<PerfReviewBaseVo> canBeAppeal(PerfEvaluationDetailRespVo perfEvaluation,
                                                     PerfReviewBaseVo baseVo) {
        if (Objects.isNull(perfEvaluation)) {
            return BaseResult.ofFail(HrErrorCode.HR_PERF_EVALUATION_NOT_EXISTS);
        }

        // 查询未删除且不是已逾期的申诉记录
        List<PerfReviewBase> perfReviewBases = reviewMapper.selectList(new LambdaQueryWrapper<PerfReviewBase>()
                .eq(PerfReviewBase::getAssessId, perfEvaluation.getEvaluationId())
                .eq(PerfReviewBase::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey()));
        int completedCount = 0;
        for (PerfReviewBase perfReviewBase : perfReviewBases) {
            Integer status = perfReviewBase.getStatus();
            // 只有已完成的申诉才算次数
            if (!PerfReviewStatusEnum.COMPLETED.getVal().equals(status)) {
                return BaseResult.ofFail(HrErrorCode.THERE_ARE_UNFINISHED_REVIEW_FORMS_FOR_THE_CURRENT_PERFORMANCE);
            } else {
                completedCount++;
            }
            // 如果已完成数量大于等于2则不进行循环直接抛出
            if (completedCount >= 2) {
                return BaseResult.ofFail(HrErrorCode.THE_PERFORMANCE_CANNOT_BE_APPEALED_AGAIN);
            }
        }
        if (completedCount == 1) {
            baseVo.setAppealCause(perfReviewBases.get(0).getAppealCause());
            baseVo.setReviewType(PerfReviewTypeEnum.SECOND_REVIEW.getVal());
        } else {
            baseVo.setReviewType(PerfReviewTypeEnum.FIRST_REVIEW.getVal());
        }
        return null;
    }

    /**
     * 设置被考核人其他信息
     *
     * @param perfEvaluation 被考核人基础信息
     * @param snapshot       评估设置快照
     * @return 被考核人基础信息
     */
    private PerfEvaluationDetailRespVo setPerfEvaluationOtherInfo(PerfEvaluationDetailRespVo perfEvaluation, PerfExaminationRuleSnapshot snapshot) {
        // 获取分值设置
        PerfExaminationRuleData ruleData = snapshot.getRuleData();
        perfEvaluation.setScoreSetting(ruleData.getExaminationRuleBase().getScoreSetting());
        // 未评估获取占比信息
        PerfEvaluatorObvious obvious = perfEvaluatorObviousService.getById(perfEvaluation.getObviousId());
        if (Objects.nonNull(obvious) && Objects.equals(obvious.getEvaluationStatus(), EvaluationStatusEnum.NOT_EVALUATED.getValue())) {
            // 设置评分人占比
            perfEvaluation.setScoreRatio(obvious.getTertiaryProportion());

            // 是否允许增减分项信息
            perfEvaluation.setAllowIncreaseDecreasePoints(perfEvaluationCheckService.getAllowIncreaseDecreasePoints(obvious, snapshot));
        }

        PerfAddSubtractScoreVo addSubtractScore = ruleData.getAddSubtractScore();
        // 设置增减分项
        perfEvaluation.setAddScore(addSubtractScore.getAddScore());
        perfEvaluation.setSubtractScore(addSubtractScore.getSubtractScore());

        // 设置是否允许调整小结
        perfEvaluation.setAllowAdjustSummary(perfEvaluationCheckService.canOperatedCheck(perfEvaluation.getEvaluationId()));

        // 调整人员名称信息
        List<Long> userIds = Arrays.asList(perfEvaluation.getAssessorId(), perfEvaluation.getAppraiserId());
        Map<Long, String> userNameMap = sysUserQueryService.getUserByIds(userIds)
                .stream().collect(Collectors.toMap(SysUser::getUserId, SysUser::getRealName));
        perfEvaluation.setAppraiserName(userNameMap.getOrDefault(perfEvaluation.getAppraiserId(), perfEvaluation.getAppraiserName()));
        perfEvaluation.setAssessorName(userNameMap.getOrDefault(perfEvaluation.getAssessorId(), perfEvaluation.getAssessorName()));
        return perfEvaluation;
    }

    /**
     * 设置增减分项是否可以编辑
     *
     * @param evaluatorObviousScoreList 增减分项
     * @param perfEvaluation            被考核对象
     */
    private void setEditObviousScore(List<PerfEvaluatorObviousScoreDetailRespVo> evaluatorObviousScoreList,
                                     PerfEvaluationDetailRespVo perfEvaluation) {
        // 作废的评估用户都不能进行增减分项操作
        if (EvaluationStatusEnum.CANCEL.getValue().equals(perfEvaluation.getEvaluationStatus())) {
            return;
        }
        for (PerfEvaluatorObviousScoreDetailRespVo respVo : evaluatorObviousScoreList) {
            if (Objects.equals(respVo.getObviousId(), perfEvaluation.getObviousId())
                    && Objects.equals(respVo.getAppraiserId(), SecurityUtil.getUser().getUserId())) {
                respVo.setEdit(true);
            }
        }
    }

    /**
     * 设置按钮权限
     *
     * @param respVo         返回数据
     * @param perfEvaluation 被考核对象
     */
    private void setButtonAuth(PerfEvaluationRespVo respVo, PerfEvaluationDetailRespVo perfEvaluation) {
        PerfEvaluationBtnPermissionVo btnPermission = new PerfEvaluationBtnPermissionVo();
        respVo.setBtnPermission(btnPermission);
        // 校验状态 可以申诉已评估、已确认、已归档的绩效评估
        List<Integer> statusList = Arrays.asList(EvaluationStatusEnum.EVALUATED.getValue(),
                EvaluationStatusEnum.CONFIRMED.getValue(), EvaluationStatusEnum.ARCHIVED.getValue());
        if (!statusList.contains(perfEvaluation.getEvaluationStatus())) {
            return;
        }
        // 获取快照信息中的申诉期限
        PerfExaminationRuleData examination = ruleSnapshotService.getRuleSnapshotById(perfEvaluation.getSnapshotId());
        PerfReviewSettingVo reviewSetting = examination.getReviewSetting();
        Date completeDate = perfEvaluation.getCompleteDate();
        if (Objects.isNull(completeDate)) {
            return;
        }
        PerfReviewFirstVo firstReview = reviewSetting.getFirstReview();
        // 计算申诉期限
        Date deadline = DateFormatUtil.addDays(completeDate, firstReview.getAppealPeriod());
        if (DateFormatUtil.isBeforeToday(deadline)) {
            return;
        }
        // 已存在第一次复审
        long reviewCount = perfReviewService.count(new LambdaQueryWrapper<PerfReviewBase>()
                .eq(PerfReviewBase::getAssessId, perfEvaluation.getEvaluationId())
                .eq(PerfReviewBase::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                .eq(PerfReviewBase::getReviewType, PerfReviewTypeEnum.FIRST_REVIEW.getVal()));
        if (reviewCount > 0) {
            return;
        }
        btnPermission.setCanAppeal(Boolean.TRUE);
    }

    /**
     * 设置转交信息
     *
     * @param respVo         返回数据
     * @param perfEvaluation 绩效评估信息
     */
    private void setTransferInfo(PerfEvaluationRespVo respVo, PerfEvaluationDetailRespVo perfEvaluation) {
        PerfTransferInfoRespVo perfTransferInfo = new PerfTransferInfoRespVo();
        perfTransferInfo.setTransfer(Boolean.TRUE);
        respVo.setPerfTransferInfo(perfTransferInfo);

        ErrorCodeModel errorCodeModel = checkTransferInfo(perfEvaluation, respVo.getEvaluatorObviousList());
        if (Objects.nonNull(errorCodeModel)) {
            perfTransferInfo.setTransfer(Boolean.FALSE);
            return;
        }

        setTransferLeave(respVo.getEvaluatorObviousList(), perfEvaluation, perfTransferInfo);
    }

    /**
     * 设置转交的级别数据
     *
     * @param evaluatorObviousList 评分人信息
     * @param perfEvaluation       被考核人信息
     * @param perfTransferInfo     转交数据信息
     */
    private static void setTransferLeave(List<? extends PerfEvaluatorObvious> evaluatorObviousList,
                                         PerfEvaluation perfEvaluation, PerfTransferInfoRespVo perfTransferInfo) {
        // 最大数据
        Integer maxLeave = evaluatorObviousList.stream().map(PerfEvaluatorObvious::getLevel)
                .max(Comparator.comparingInt(o -> o)).orElse(0);
        List<Integer> transferLeaveList = Lists.newArrayList(maxLeave);
        // 如果存在评分人只能转交当前节点的信息
        if (!Objects.equals(NumberConstants.LONG_ZERO, perfEvaluation.getAppraiserId())) {
            perfTransferInfo.setTransferLeave(transferLeaveList);
            return;
        }

        transferLeaveList.addAll(evaluatorObviousList.stream()
                .filter(obvious -> !Objects.equals(NumberConstants.ZERO, obvious.getLevel()))
                .filter(obvious -> !Objects.equals(maxLeave, obvious.getLevel()))
                .filter(obvious -> !EvaluationStatusEnum.EVALUATED.getValue().equals(obvious.getEvaluationStatus()))
                .map(PerfEvaluatorObvious::getLevel).toList()
        );
        perfTransferInfo.setTransferLeave(transferLeaveList);
    }

    /**
     * 校验是否可以转交
     *
     * @param evaluation  被考核对象
     * @param obviousList 评分人信息
     * @return 校验是否有问题
     */
    private ErrorCodeModel checkTransferInfo(PerfEvaluation evaluation, List<? extends PerfEvaluatorObvious> obviousList) {
        ErrorCodeModel errorCodeModel = perfEvaluationTransferService.checkEvaluation(evaluation);
        if (Objects.nonNull(errorCodeModel)) {
            return errorCodeModel;
        }

        errorCodeModel = perfEvaluationTransferService.checkObviousEvaluation(obviousList);
        if (Objects.nonNull(errorCodeModel)) {
            return errorCodeModel;
        }
        return null;
    }

    /**
     * 设置是否显示分数信息
     *
     * @param respVo 响应对象
     */
    private void setShowScore(PerfEvaluationRespVo respVo) {
        // 被考核人信息
        PerfEvaluationDetailRespVo evaluation = respVo.getEvaluation();

        // 获取是否查看他人分数
        EvaluatorShowScoreVo scoreVo = perfEvaluationService.getEvaluatorShowScoreVo(evaluation);

        // 设置考核最终成绩  key 评估人id  value 表示不能查看分数
        Map<Long, Boolean> obviousOverdueMap = setEvaluatorObvious(evaluation.getEvaluationId(), respVo.getEvaluatorObviousList(), scoreVo);

        // 考核分数设置
        setEvaluatorObviousRuleShowScore(respVo.getEvaluatorObviousRuleList(), obviousOverdueMap);
    }

    /**
     * 设置被评估对象显示分数
     *
     * @param evaluationId         绩效评估id
     * @param evaluatorObviousList 评分对象分数
     * @param scoreVo              分数显示设置
     */
    private Map<Long, Boolean> setEvaluatorObvious(Long evaluationId, List<PerfEvaluatorObviousRespVo> evaluatorObviousList,
                                                   EvaluatorShowScoreVo scoreVo) {
        Map<Long, Boolean> booleanMap = Maps.newHashMap();
        if (Boolean.TRUE.equals(scoreVo.getAllowViewScore())) {
            for (PerfEvaluatorObviousRespVo respVo : evaluatorObviousList) {
                if (Objects.equals(respVo.getEvaluationStatus(), EvaluationStatusEnum.OVERDUE.getValue())) {
                    booleanMap.put(respVo.getObviousId(), true);
                    continue;
                }
                respVo.setShowScore(true);
            }
            return booleanMap;
        }

        SecurityUserInfo user = SecurityUtil.getUser();

        // 非现有特权人
        boolean judgePrivilegeUser = perfEvaluatorPrivilegedPersonService.judgePrivilegeUser();
        if (!judgePrivilegeUser) {
            // 执行后末级评分人的直属上级
            judgePrivilegeUser = perfEvaluatorPrivilegedPersonService.judgePrivilegeUser(evaluationId, user.getUserId());
        }

        // 非全部查看
        for (PerfEvaluatorObviousRespVo respVo : evaluatorObviousList) {
            if (Objects.equals(respVo.getEvaluationStatus(), EvaluationStatusEnum.OVERDUE.getValue())) {
                booleanMap.put(respVo.getObviousId(), true);
                continue;
            }
            // 属于当前操作人 或者自评人  或者总经理 或者 特权人 都可以查看全部信息
            if (Objects.equals(respVo.getAppraiserId(), scoreVo.getUserId())
                    || respVo.getLevel().equals(NumberConstants.ZERO)
                    || user.isOrgGeneralManager()
                    || judgePrivilegeUser) {
                respVo.setShowScore(true);
                continue;
            }

            // 其他信息默认不展示
            booleanMap.put(respVo.getObviousId(), true);
        }
        return booleanMap;
    }

    /**
     * 设置规则显示分数
     *
     * @param evaluatorObviousRuleList 被考核对象分数
     * @param obviousOverdueMap        是否逾期map 存在的是不展示分数的
     */
    private void setEvaluatorObviousRuleShowScore(List<PerfEvaluatorObviousRuleDetailRespVo> evaluatorObviousRuleList, Map<Long, Boolean> obviousOverdueMap) {
        for (PerfEvaluatorObviousRuleDetailRespVo respVo : evaluatorObviousRuleList) {
            respVo.setShowScore(true);
            if (obviousOverdueMap.containsKey(respVo.getObviousId())) {
                respVo.setShowScore(false);
            }

            for (PerfEvaluatorObviousRuleDetailHierarchyRespVo hierarchyRespVo : respVo.getHierarchyRespList()) {
                hierarchyRespVo.setShowScore(true);
                if (obviousOverdueMap.containsKey(hierarchyRespVo.getObviousId())) {
                    hierarchyRespVo.setShowScore(false);
                }
            }
        }
    }

    /**
     * 校验转交的信息是否一致
     * 不一致返回数据不一致，不能进行转交
     *
     * @param perfEvaluationList 批量转交对象
     * @param evaluationMap      转交对象map
     * @return 错误信息
     */
    private ErrorCodeModel checkTransferLeave(List<PerfEvaluation> perfEvaluationList, Map<Long, List<PerfEvaluatorObvious>> evaluationMap) {
        // 所有转交对象
        List<Integer> transferLeaveList = Lists.newArrayList();

        for (int i = 0; i < perfEvaluationList.size(); i++) {
            PerfEvaluation perfEvaluation = perfEvaluationList.get(i);
            List<PerfEvaluatorObvious> obviousList = evaluationMap.get(perfEvaluation.getEvaluationId());
            PerfTransferInfoRespVo perfTransferInfo = new PerfTransferInfoRespVo();
            setTransferLeave(obviousList, perfEvaluation, perfTransferInfo);
            List<Integer> transferLeaveListTmp = perfTransferInfo.getTransferLeave();
            if (i == 0) {
                transferLeaveList = transferLeaveListTmp;
                continue;
            }
            if (transferLeaveList.size() != transferLeaveListTmp.size() || !transferLeaveList.containsAll(transferLeaveListTmp)) {
                return HrErrorCode.HR_PERF_EVALUATION_LEAVE_INCONSISTENCY;
            }
        }

        return null;
    }
}
