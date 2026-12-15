package com.huake.erp.hr.service.review;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.co.vo.resp.CoConferencePageVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.ColumnUtil;
import com.huake.erp.common.tools.util.DateFormatUtil;
import com.huake.erp.common.tools.util.QuickSqlUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.hr.dao.PerfReviewMapper;
import com.huake.erp.hr.entity.PerfEvaluation;
import com.huake.erp.hr.entity.PerfEvaluatorPrivilegedScore;
import com.huake.erp.hr.entity.PerfExaminationRuleSnapshot;
import com.huake.erp.hr.entity.review.PerfReviewBase;
import com.huake.erp.hr.entity.review.PerfReviewMeeting;
import com.huake.erp.hr.enums.EvaluationAppealStatusEnum;
import com.huake.erp.hr.enums.review.PerfReviewStatusEnum;
import com.huake.erp.hr.enums.review.PerfReviewTypeEnum;
import com.huake.erp.hr.service.PerfEvaluationService;
import com.huake.erp.hr.service.PerfEvaluationServiceDetailService;
import com.huake.erp.hr.service.PerfEvaluatorPrivilegedPersonService;
import com.huake.erp.hr.service.PerfEvaluatorPrivilegedScoreService;
import com.huake.erp.hr.service.PerfExaminationRuleSnapshotService;
import com.huake.erp.hr.vo.req.review.PerfReviewBaseReqVo;
import com.huake.erp.hr.vo.req.review.PerfReviewBaseVo;
import com.huake.erp.hr.vo.req.rule.AssessmentRuleSetting;
import com.huake.erp.hr.vo.req.rule.PerfExaminationRuleBaseVo;
import com.huake.erp.hr.vo.req.rule.PerfExaminationRuleData;
import com.huake.erp.hr.vo.req.rule.PerfReviewFirstVo;
import com.huake.erp.hr.vo.req.rule.PerfReviewSecondVo;
import com.huake.erp.hr.vo.req.rule.PerfReviewSettingVo;
import com.huake.erp.hr.vo.resp.review.PerfReviewPageVo;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.enums.PerfExaminationRuleEnum;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.system.util.RequestNullCommonUtil;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysRoleDataPermissionService;
import com.huake.erp.user.service.SysUserQueryService;
import org.apache.commons.compress.utils.Lists;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-08-21
 */
@Service
public class PerfReviewService extends ServiceImpl<PerfReviewMapper, PerfReviewBase> {
    @Resource
    private PerfEvaluationServiceDetailService evaluationServiceDetailService;
    @Resource
    private PerfExaminationRuleSnapshotService perfExaminationRuleSnapshotService;
    @Resource
    private SysRoleDataPermissionService roleDataPermissionService;
    @Resource
    private HttpServletRequest servletRequest;
    @Resource
    private PerfEvaluationService evaluationService;
    @Resource
    private PerfReviewMeetingService reviewMeetingService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private PerfEvaluatorPrivilegedScoreService evaluatorPrivilegedScoreService;
    @Resource
    private SysUserQueryService userQueryService;
    @Resource
    private PerfEvaluatorPrivilegedPersonService perfEvaluatorPrivilegedPersonService;
    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private I18nConverter i18nConverter;

    private static void checkStatus(PerfReviewBase base, SecurityUserInfo user) {
        if (PerfReviewStatusEnum.UNCOMPLETED.getVal().equals(base.getStatus())
                && !user.getUserId().equals(base.getCreateBy())) {
            throw new ServiceException(HrErrorCode.E72431);
        }
        if (PerfReviewStatusEnum.PENDING_REVIEW.getVal().equals(base.getStatus())
                && !user.getUserId().equals(base.getReviewBy())) {
            throw new ServiceException(HrErrorCode.E72433);
        }
    }

    private static void pushMessage(Long id, List<Long> toIds, String createName,
                                    String assessTitle, String code,
                                    MessageKeyEnum messageKeyEnum, Long createBy) {
        MessagePushParam messagePushParam = new MessagePushParam();
        messagePushParam.setToIds(toIds);
        MessageBodyParam bodyParam = new MessageBodyParam();
        if (CharSequenceUtil.isNotBlank(createName)) {
            bodyParam.setContentParams(new Object[] {createName, assessTitle, code});
        } else {
            bodyParam.setContentParams(new Object[] {assessTitle, code});
        }
        messagePushParam.setBodyParam(bodyParam);
        messagePushParam.setMessageJumpParamVos(messagePushParam.addMessageJump(id, BizSourceBillTypeEnum.PERF_REVIEW, code, createBy));
        MessagePushUtil.syncPushMessage(messageKeyEnum, messagePushParam);
    }

    /**
     * 分页查询
     *
     * @param reqVo 查询参数
     * @return 复审单列表
     */
    public BaseResult<Page<PerfReviewPageVo>> findList(PerfReviewBaseReqVo reqVo) {
        Page<PerfReviewPageVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        if (checkPermissionAndSetDefaultValue(reqVo)) {
            return BaseResult.ofSuccess(page);
        }
        String nullStr = i18nConverter.convertConstant(NullDefaultConstants.NULL, UserLocaleContextHolder.getLocale());
        if (CollUtil.isNotEmpty(reqVo.getPostNames()) && CollUtil.contains(reqVo.getPostNames(), nullStr)) {
            reqVo.getPostNames().add("");
        }
        Page<PerfReviewPageVo> iPage = baseMapper.findList(page, reqVo);
        setUserName(iPage.getRecords());
        return BaseResult.ofSuccess(iPage);
    }

    /**
     * 校验申诉是否合法 返回 true | false
     *
     * @return true | false
     */
    public BaseResult<Boolean> checkBoolReview(Long id, Integer type) {
        try {
            checkReview(id, type);
        } catch (ServiceException e) {
            return BaseResult.ofSuccessWithErrorCodeI18nKey(e.getResultCode(), Boolean.FALSE);
        }
        return BaseResult.ofSuccess(200, null, Boolean.TRUE);
    }

    /**
     * 新增
     *
     * @param baseVo 新增数据
     * @return 复审单信息
     */
    @Transactional(rollbackFor = Exception.class)
    public PerfReviewBase add(PerfReviewBaseVo baseVo) {
        // 评估id
        Long assessId = baseVo.getAssessId();
        // 校验申诉合法性
        checkReview(assessId, baseVo.getReviewType());
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        PerfReviewBase base = new PerfReviewBase();
        baseVo.setAppealTime(new Date());
        BeanUtils.copyProperties(baseVo, base);
        if (Objects.isNull(baseVo.getStatus())) {
            baseVo.setStatus(PerfReviewStatusEnum.UNCOMPLETED.getVal());
        }
        base.setInitialScore(baseVo.getInitialScore().toString());
        base.setReviewType(baseVo.getReviewType());
        base.setCreateName(user.getRealName());
        base.setOrgId(user.getOrgId());
        base.setId(IdWorker.getId());

        // 获取编码
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.PERF_REVIEW,
                BizSourceBillTypeEnum.PERF_REVIEW, base.getId(), base.getCode(), user.getOrgId(), user.getTenantId());
        base.setCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        boolean isSuccess = save(base);
        if (isSuccess) {
            // 富文本附件
            fileInfoHandle(baseVo, base);
            // 保存会议关联信息
            if (CollUtil.isNotEmpty(baseVo.getReviewMeeting())) {
                saveBatchReviewMeeting(baseVo, base);
            }
        }
        return base;
    }

    private void saveBatchReviewMeeting(PerfReviewBaseVo baseVo, PerfReviewBase base) {
        List<PerfReviewMeeting> reviewMeeting = baseVo.getReviewMeeting();
        reviewMeeting.forEach(i -> i.setReviewId(base.getId()));
        reviewMeetingService.saveBatch(reviewMeeting);
    }

    private void fileInfoHandle(PerfReviewBaseVo baseVo, PerfReviewBase base) {
        BizFileReq fileReq = baseVo.getFileReq();
        if (Objects.nonNull(fileReq)) {
            fileReq.setObjId(base.getId());
            sysFileService.updateFileRelated(fileReq);
        }
    }

    public void checkReview(Long id, Integer type) {
        // 获取需要申诉的评估单信息
        PerfEvaluation perfEvaluation = evaluationServiceDetailService.getById(id);
        // 评估属于其它组织时按无数据处理
        if (Objects.isNull(perfEvaluation) || !Objects.equals(perfEvaluation.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            throw new ServiceException(HrErrorCode.E72416);
        }

        // 获取快照信息
        PerfExaminationRuleData examination = perfExaminationRuleSnapshotService.getRuleSnapshotById(perfEvaluation.getSnapshotId());
        PerfReviewSettingVo reviewSetting = examination.getReviewSetting();
        Date completeDate = perfEvaluation.getCompleteDate();
        if (Objects.isNull(completeDate)) {
            throw new ServiceException(HrErrorCode.E72417);
        }
        if (PerfReviewTypeEnum.FIRST_REVIEW.getVal().equals(type)) {
            PerfReviewFirstVo firstReview = reviewSetting.getFirstReview();
            // 计算申诉期限
            Date deadline = DateFormatUtil.addDays(completeDate, firstReview.getAppealPeriod());
            if (DateFormatUtil.isBeforeToday(deadline)) {
                throw new ServiceException(HrErrorCode.E72418);
            }
            // 第一次复审
            long reviewCount = count(new LambdaQueryWrapper<PerfReviewBase>()
                    .eq(PerfReviewBase::getAssessId, id)
                    .eq(PerfReviewBase::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                    .eq(PerfReviewBase::getReviewType, PerfReviewTypeEnum.FIRST_REVIEW.getVal()));
            if (reviewCount > 0) {
                throw new ServiceException(HrErrorCode.E72419);
            }
        }
        if (PerfReviewTypeEnum.SECOND_REVIEW.getVal().equals(type)) {
            PerfReviewSecondVo secondReview = reviewSetting.getSecondReview();
            // 计算申诉期限
            Date deadline = DateFormatUtil.addDays(completeDate, secondReview.getAppealPeriod());
            if (DateFormatUtil.isBeforeToday(deadline)) {
                throw new ServiceException(HrErrorCode.E72418);
            }
            // 第二次复审
            long reviewCount = count(new LambdaQueryWrapper<PerfReviewBase>()
                    .eq(PerfReviewBase::getAssessId, id)
                    .eq(PerfReviewBase::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                    .eq(PerfReviewBase::getReviewType, PerfReviewTypeEnum.SECOND_REVIEW.getVal()));
            if (reviewCount > 0) {
                throw new ServiceException(HrErrorCode.E72421);
            }
        }
        // 校验方案是否作废
        checkCancellation(id);
    }

    private void checkCancellation(Long assessId) {
        if (Boolean.TRUE.equals(evaluationService.checkNullification(assessId))) {
            throw new ServiceException(HrErrorCode.E72422);
        }
    }

    /**
     * 删除
     *
     * @param ids 复审单id集合
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> delete(List<Long> ids) {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        // 如果不是未完成或申诉人不是自己不允许删除
        long count = count(new LambdaQueryWrapper<PerfReviewBase>()
                .in(PerfReviewBase::getId, ids)
                .and(w -> w.notIn(PerfReviewBase::getStatus,
                                Arrays.asList(PerfReviewStatusEnum.UNCOMPLETED.getVal(), PerfReviewStatusEnum.CONFIRMED.getVal()))
                        .or()
                        .ne(PerfReviewBase::getCreateBy, user.getUserId())));
        if (count > 0) {
            return BaseResult.ofFail(HrErrorCode.E72424);
        }
        // 删除数据
        QuickSqlUtil.deleteBatch(ColumnUtil.getFieldNameToUnderlineCase(PerfReviewBase::getCode),
                ColumnUtil.getFieldNameToUnderlineCase(PerfReviewBase::getId), ids, user.getUserId(), baseMapper);
        // 删除关联会议信息
        reviewMeetingService.remove(new LambdaQueryWrapper<PerfReviewMeeting>()
                .in(PerfReviewMeeting::getReviewId, ids));
        // 删除附件关联
        sysFileService.deleteFileByObjIds(ids);
        return BaseResult.ofSuccess();
    }

    public BaseResult<Boolean> checkDel(List<Long> ids) {
        SecurityUserInfo user = SecurityUtil.getUser();
        long count = count(new LambdaQueryWrapper<PerfReviewBase>()
                .in(PerfReviewBase::getId, ids)
                .and(w -> w.notIn(PerfReviewBase::getStatus,
                                Arrays.asList(PerfReviewStatusEnum.UNCOMPLETED.getVal(), PerfReviewStatusEnum.CONFIRMED.getVal()))
                        .or()
                        .ne(PerfReviewBase::getCreateBy, user.getUserId())));
        if (count > 0) {
            return BaseResult.ofFail(HrErrorCode.E72424);
        }
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    private void relatedMeetingInfoHandle(Long id, PerfReviewBase base) {
        List<CoConferencePageVo> coConferenceBaseInfos = reviewMeetingService.listBySchemeId(id);
        base.setReviewMeeting(coConferenceBaseInfos);
    }

    /**
     * 查询详情
     *
     * @param id 复审单id
     * @return 复审单信息
     */
    public PerfReviewBase findById(Long id) {
        PerfReviewBase base = getById(id);
        if (Objects.isNull(base)) {
            throw new ServiceException(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }
        // 将submitTime置空 防止后面提交的时候报错
        base.setSubmitTime(null);
        // 实时回填最新用户姓名，避免详情展示历史名称
        Map<Long, String> userNameMap = getUserNameMap(Arrays.asList(base.getCreateBy(), base.getReviewBy()));
        base.setCreateName(userNameMap.getOrDefault(base.getCreateBy(), base.getCreateName()));
        base.setReviewName(userNameMap.getOrDefault(base.getReviewBy(), base.getReviewName()));

        base.setIsAppeal(Boolean.TRUE);
        // 校验是否可申诉
        if (PerfReviewTypeEnum.FIRST_REVIEW.getVal().equals(base.getReviewType())) {
            // 查询是否已生成第二次复审单
            PerfReviewBase secondReview = getOne(new LambdaQueryWrapper<PerfReviewBase>()
                    .eq(PerfReviewBase::getAssessId, base.getAssessId())
                    .eq(PerfReviewBase::getReviewType, PerfReviewTypeEnum.SECOND_REVIEW.getVal()));
            if (Objects.nonNull(secondReview)) {
                base.setIsAppeal(Boolean.FALSE);
            }
            // 获取需要申诉的评估单信息
            PerfEvaluation perfEvaluation = evaluationServiceDetailService.getById(base.getAssessId());
            // 获取系统设置
            PerfExaminationRuleData examination = perfExaminationRuleSnapshotService.getRuleSnapshotById(perfEvaluation.getSnapshotId());
            PerfReviewSettingVo reviewSetting = examination.getReviewSetting();
            // 查询是否已到评估期限
            PerfReviewSecondVo secondReviewSetting = reviewSetting.getSecondReview();
            Date completeDate = perfEvaluation.getCompleteDate();
            if (Objects.isNull(completeDate)) {
                base.setIsAppeal(Boolean.FALSE);
            }
            Date deadline = DateFormatUtil.addDays(completeDate, secondReviewSetting.getAppealPeriod());
            if (DateFormatUtil.isBeforeToday(deadline)) {
                base.setIsAppeal(Boolean.FALSE);
            }
        }
        if (PerfReviewTypeEnum.SECOND_REVIEW.getVal().equals(base.getReviewType())) {
            base.setIsAppeal(Boolean.FALSE);
        }
        // 查询对应会议关联信息
        relatedMeetingInfoHandle(id, base);
        return base;
    }

    private void reviewersAppointment(PerfReviewBaseVo baseVo, PerfReviewSettingVo reviewSetting, SecurityUserInfo user) {
        if (PerfReviewTypeEnum.FIRST_REVIEW.getVal().equals(baseVo.getReviewType())) {
            PerfReviewFirstVo firstReview = reviewSetting.getFirstReview();
            if (Boolean.TRUE.equals(firstReview.getDirectSuperior())) {
                // 获取未评分的特权用户
                SysUser finalGraderSupervisor = perfEvaluatorPrivilegedPersonService.selectImmediateSupervisorFinalGrader(baseVo.getAssessId());
                if (Objects.nonNull(finalGraderSupervisor)) {
                    // 校验特权用户是否评过分
                    long count = evaluatorPrivilegedScoreService.count(new LambdaQueryWrapper<PerfEvaluatorPrivilegedScore>()
                            .eq(PerfEvaluatorPrivilegedScore::getEvaluatorId, baseVo.getAssessId())
                            .eq(PerfEvaluatorPrivilegedScore::getCreateBy, finalGraderSupervisor.getUserId()));
                    if (count > 0) {
                        // 有过评分则找评分人的上级
                        SysUser sysUser = userQueryService.selectUserImmediateLimitGeneralManager(finalGraderSupervisor.getUserId(), user.getOrgId());
                        baseVo.setReviewBy(sysUser.getUserId());
                        baseVo.setReviewName(sysUser.getRealName());
                    } else {
                        // 没有评分则直接设置该用户为第一复审人
                        baseVo.setReviewBy(finalGraderSupervisor.getUserId());
                        baseVo.setReviewName(finalGraderSupervisor.getRealName());
                    }
                } else {
                    // 获取总经理
                    SysUser sysUser = userQueryService.selectOrgGeneralManager(user.getOrgId());
                    baseVo.setReviewBy(sysUser.getUserId());
                    baseVo.setReviewName(sysUser.getRealName());
                }
            } else {
                baseVo.setReviewBy(firstReview.getReviewUserId());
                baseVo.setReviewName(firstReview.getReviewUserName());
            }
        } else {
            PerfReviewSecondVo secondReview = reviewSetting.getSecondReview();
            baseVo.setReviewBy(secondReview.getReviewUserId());
            baseVo.setReviewName(secondReview.getReviewUserName());
        }
    }

    /**
     * 提交
     *
     * @param id     复审单id
     * @param baseVo 复审单信息
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> submit(Long id, PerfReviewBaseVo baseVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 获取复审设置（一轮复审人、二轮复审人、申诉时间）
        // 获取系统设置
        PerfEvaluation evaluation = evaluationServiceDetailService.getById(baseVo.getAssessId());
        PerfExaminationRuleData examination =
                perfExaminationRuleSnapshotService.getRuleSnapshotById(evaluation.getSnapshotId());
        PerfReviewSettingVo reviewSetting = examination.getReviewSetting();
        // 申诉并直接提交（不进行保存操作）
        if (NumberConstants.LONG_ZERO.equals(id)) {
            // 状态变更为待复审
            baseVo.setStatus(PerfReviewStatusEnum.PENDING_REVIEW.getVal());
            // 设置复审人信息
            reviewersAppointment(baseVo, reviewSetting, user);
            PerfReviewBase addBase = add(baseVo);
            // 推送消息给初审人
            pushMessage(addBase.getId(),
                    List.of(baseVo.getReviewBy()), addBase.getCreateName(),
                    addBase.getAssessTitle(), addBase.getCode(), MessageKeyEnum.PERF_PENDING_REVIEW_MSG, addBase.getCreateBy());
            // 变更评估申诉状态
            if (PerfReviewTypeEnum.FIRST_REVIEW.getVal().equals(addBase.getReviewType())) {
                evaluationService.update(new LambdaUpdateWrapper<PerfEvaluation>()
                        .set(PerfEvaluation::getAppealStatus, EvaluationAppealStatusEnum.APPEAL_IN_PROGRESS.getValue())
                        .eq(PerfEvaluation::getEvaluationId, baseVo.getAssessId()));
            }
            return BaseResult.ofSuccess();
        }

        // 修改并提交
        PerfReviewBase base = findById(id);
        // 校验方案是否作废
        checkCancellation(base.getAssessId());
        Integer status = base.getStatus();
        if (PerfReviewStatusEnum.COMPLETED.getVal().equals(status)) {
            return BaseResult.ofFail(HrErrorCode.E72407);
        }
        // 申诉人提交
        if (PerfReviewStatusEnum.UNCOMPLETED.getVal().equals(status)) {
            petitioner(baseVo, base, user, reviewSetting);
        }
        // 复审人提交
        if (PerfReviewStatusEnum.PENDING_REVIEW.getVal().equals(status)) {
            finalAdjudicator(id, baseVo, base, user);
        }
        return BaseResult.ofSuccess();
    }

    private void setEvaluationInfo(PerfReviewBaseVo baseVo, PerfReviewBase base) {
        LambdaUpdateWrapper<PerfEvaluation> evaluationWrapper = new LambdaUpdateWrapper<>();
        if (CharSequenceUtil.isNotBlank(baseVo.getPerfLvl())) {
            evaluationWrapper.set(PerfEvaluation::getExamineLevel, baseVo.getPerfLvl());
        }
        if (CharSequenceUtil.isNotBlank(baseVo.getFinalScore())) {
            evaluationWrapper.set(PerfEvaluation::getExamineScore, new BigDecimal(baseVo.getFinalScore()));
        }
        if (Objects.nonNull(baseVo.getExamineCoefficient())) {
            evaluationWrapper.set(PerfEvaluation::getExamineCoefficient, baseVo.getExamineCoefficient());
        } else {
            evaluationWrapper.set(PerfEvaluation::getExamineCoefficient, BigDecimal.ZERO);
        }
        evaluationWrapper.eq(PerfEvaluation::getEvaluationId, base.getAssessId());
        evaluationServiceDetailService.update(evaluationWrapper);
    }

    private void finalAdjudicator(Long id,
                                  PerfReviewBaseVo baseVo,
                                  PerfReviewBase base,
                                  SecurityUserInfo user) {
        if (!base.getReviewBy().equals(user.getUserId())) {
            if (PerfReviewTypeEnum.FIRST_REVIEW.getVal().equals(base.getReviewType())) {
                throw new ServiceException(HrErrorCode.E72425);
            }
            if (PerfReviewTypeEnum.SECOND_REVIEW.getVal().equals(base.getReviewType())) {
                throw new ServiceException(HrErrorCode.E72423);
            }
        }
        LambdaUpdateWrapper<PerfReviewBase> wrapper = new LambdaUpdateWrapper<>();
        wrapper.set(PerfReviewBase::getStatus, PerfReviewStatusEnum.COMPLETED.getVal())
                .set(PerfReviewBase::getSubmitTime, new Date())
                .set(PerfReviewBase::getReviewResult, baseVo.getReviewResult());
        if (CharSequenceUtil.isNotBlank(baseVo.getOpinion())) {
            wrapper.set(PerfReviewBase::getOpinion, baseVo.getOpinion());
        }
        // 获取评估
        PerfEvaluation evaluation = evaluationServiceDetailService.getById(base.getAssessId());
        // 如果同意则更新评估单评分
        if (Boolean.TRUE.equals(baseVo.getReviewResult())) {
            checkScoreSetting(baseVo, evaluation);
            // 设置考核等级
//            setEvaluationInfo(baseVo, base);
            wrapper.set(PerfReviewBase::getAppealScore, baseVo.getFinalScore())
                    .set(PerfReviewBase::getFinalScore, baseVo.getFinalScore())
                    .set(PerfReviewBase::getPerfLvl, baseVo.getPerfLvl());
        } else {
            if (PerfReviewTypeEnum.FIRST_REVIEW.getVal().equals(baseVo.getReviewType())
                    && CharSequenceUtil.isBlank(baseVo.getOpinion())) {
                // 第一轮复审不同意则复审意见必填
                throw new ServiceException(HrErrorCode.E72426);
            }
            wrapper.set(PerfReviewBase::getAppealScore, baseVo.getInitialScore())
                    .set(PerfReviewBase::getFinalScore, baseVo.getInitialScore())
                    .set(PerfReviewBase::getPerfLvl, evaluation.getExamineLevel());
        }
        // 更新复审单状态为已完成
        wrapper.eq(PerfReviewBase::getId, id);
        boolean update = update(wrapper);
        if (update) {
            // 关联会议信息更新
            if (CollUtil.isNotEmpty(baseVo.getReviewMeeting())) {
                // 删除原会议关联信息
                reviewMeetingService.remove(new LambdaQueryWrapper<PerfReviewMeeting>()
                        .eq(PerfReviewMeeting::getReviewId, id));
                // 保存新会议关联信息
                saveBatchReviewMeeting(baseVo, base);
            }
            // 推送消息给申诉人
            pushMessage(id,
                    List.of(base.getCreateBy()), null,
                    base.getAssessTitle(), base.getCode(), MessageKeyEnum.PERF_REVIEW_COMPLETED_MSG, base.getCreateBy());
            if (PerfReviewTypeEnum.FIRST_REVIEW.getVal().equals(base.getReviewType())) {
                // 变更评估申诉状态
                evaluationService.update(new LambdaUpdateWrapper<PerfEvaluation>()
                        .set(PerfEvaluation::getAppealStatus, EvaluationAppealStatusEnum.ALREADY_APPEALED.getValue())
                        .eq(PerfEvaluation::getEvaluationId, baseVo.getAssessId()));
            }
        }
    }

    private void checkScoreSetting(PerfReviewBaseVo baseVo,
                                   PerfEvaluation evaluation) {
        // 校验最终得分合法性
        if (CharSequenceUtil.isBlank(baseVo.getFinalScore())) {
            throw new ServiceException(HrErrorCode.E72427);
        }
        // 获取设置快照
        PerfExaminationRuleSnapshot ruleSnapshot =
                perfExaminationRuleSnapshotService.getById(evaluation.getSnapshotId());
        PerfExaminationRuleData ruleData = ruleSnapshot.getRuleData();
        AssessmentRuleSetting ruleBase = ruleData.getAssessmentRuleSetting();
        // 校验满分制
        if (Boolean.FALSE.equals(ruleBase.getGreaterThanOneHundred())
                || PerfExaminationRuleEnum.WEIGHT.getValue() == ruleBase.getRuleType()) {
            PerfExaminationRuleBaseVo examinationRuleBase = ruleData.getExaminationRuleBase();
            if (Boolean.TRUE.equals(examinationRuleBase.getIsFiveScore())) {
                if (new BigDecimal(baseVo.getFinalScore()).compareTo(NumberConstants.DECIMAL_FIVE) > 0) {
                    throw new ServiceException(HrErrorCode.E72428);
                }
            } else {
                if (new BigDecimal(baseVo.getFinalScore()).compareTo(examinationRuleBase.getScoreSetting()) > 0) {
                    throw new ServiceException(HrErrorCode.E72428);
                }
            }
        }
    }

    private void petitioner(PerfReviewBaseVo baseVo,
                            PerfReviewBase base,
                            SecurityUserInfo user,
                            PerfReviewSettingVo reviewSetting) {
        if (!base.getCreateBy().equals(user.getUserId())) {
            throw new ServiceException(HrErrorCode.E72429);
        }
        // 设置复审人信息
        reviewersAppointment(baseVo, reviewSetting, user);

        baseVo.setStatus(PerfReviewStatusEnum.PENDING_REVIEW.getVal());
        PerfReviewBase editBase = edit(base.getId(), baseVo, Boolean.TRUE);
        // 推送消息给复审人
        pushMessage(base.getId(),
                List.of(baseVo.getReviewBy()), base.getCreateName(),
                editBase.getAssessTitle(), editBase.getCode(), MessageKeyEnum.PERF_PENDING_REVIEW_MSG, base.getCreateBy());
        if (PerfReviewTypeEnum.FIRST_REVIEW.getVal().equals(editBase.getReviewType())) {
            // 变更评估申诉状态
            evaluationService.update(new LambdaUpdateWrapper<PerfEvaluation>()
                    .set(PerfEvaluation::getAppealStatus, EvaluationAppealStatusEnum.APPEAL_IN_PROGRESS.getValue())
                    .eq(PerfEvaluation::getEvaluationId, baseVo.getAssessId()));
        }
    }

    /**
     * 修改
     *
     * @param id     复审单id
     * @param baseVo 修改数据
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public PerfReviewBase edit(Long id, PerfReviewBaseVo baseVo, Boolean isSubmit) {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        PerfReviewBase base = findById(id);
        if (PerfReviewStatusEnum.COMPLETED.getVal().equals(base.getStatus())) {
            throw new ServiceException(HrErrorCode.E72430);
        }
        // 校验方案是否作废
        checkCancellation(baseVo.getAssessId());
        if (Boolean.FALSE.equals(isSubmit)) {
            checkStatus(base, user);
        }
        if (Objects.isNull(baseVo.getStatus())) {
            baseVo.setStatus(PerfReviewStatusEnum.UNCOMPLETED.getVal());
        }
        BeanUtils.copyProperties(baseVo, base);
        base.setInitialScore(baseVo.getInitialScore().toString());
        base.setUpdateTime(new Date());
        base.setUpdateBy(user.getUserId());
        updateById(base);
        // 更新文件附件
        // 富文本附件
        BizFileReq fileReq = baseVo.getFileReq();
        if (Objects.nonNull(fileReq)) {
            fileReq.setObjId(base.getId());
            sysFileService.updateFileRelated(fileReq);
        }
        // 关联会议信息更新
        if (CollUtil.isNotEmpty(baseVo.getReviewMeeting())) {
            // 删除原会议关联信息
            reviewMeetingService.remove(new LambdaQueryWrapper<PerfReviewMeeting>()
                    .eq(PerfReviewMeeting::getReviewId, id));
            // 保存新会议关联信息
            if (CollUtil.isNotEmpty(baseVo.getReviewMeeting())) {
                saveBatchReviewMeeting(baseVo, base);
            }
        }
        return base;
    }

    public BaseResult<Object> recheck(Long id) {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        PerfReviewBase base = findById(id);
        if (!PerfReviewStatusEnum.PENDING_REVIEW.getVal().equals(base.getStatus())) {
            return BaseResult.ofSuccessWithErrorCodeI18nKey(HrErrorCode.E72466);
        }
        if (!user.getUserId().equals(base.getReviewBy())) {
            return BaseResult.ofSuccessWithErrorCodeI18nKey(HrErrorCode.E72467);
        }
        return BaseResult.ofSuccess(base);
    }

    public BaseResult<List<DownListVo>> petitionerFunnel(PerfReviewBaseReqVo reqVo) {
        if (checkPermissionAndSetDefaultValue(reqVo)) {
            return BaseResult.ofSuccess(List.of(new DownListVo()));
        }
        List<DownListVo> result = baseMapper.petitionerFunnel(reqVo);
        return BaseResult.ofSuccess(result);
    }

    public BaseResult<List<DownListVo>> deptFunnel(PerfReviewBaseReqVo reqVo) {
        if (checkPermissionAndSetDefaultValue(reqVo)) {
            return BaseResult.ofSuccess(List.of(new DownListVo()));
        }
        List<DownListVo> result = baseMapper.deptFunnel(reqVo);
        return BaseResult.ofSuccess(result);
    }

    public BaseResult<List<String>> postFunnel(PerfReviewBaseReqVo reqVo) {
        if (checkPermissionAndSetDefaultValue(reqVo)) {
            return BaseResult.ofSuccess(List.of(""));
        }
        List<String> result = baseMapper.postFunnel(reqVo);
        String nullStr = i18nConverter.convertConstant(NullDefaultConstants.NULL, UserLocaleContextHolder.getLocale());
        // 修复方式：stream.map生成新列表
        result = result.stream().map(e -> CharSequenceUtil.isBlank(e) ? nullStr : e)
                .sorted(Comparator.comparing(e -> !e.equals(nullStr)))
                .toList();
        return BaseResult.ofSuccess(result);
    }

    public BaseResult<List<SysUser>> reexamineFunnel(PerfReviewBaseReqVo reqVo) {
        if (checkPermissionAndSetDefaultValue(reqVo)) {
            return BaseResult.ofSuccess(Lists.newArrayList());
        }
        List<SysUser> data = baseMapper.reexamineFunnel(reqVo);
        String nullStr = i18nConverter.convertConstant(NullDefaultConstants.NULL, UserLocaleContextHolder.getLocale());
        data.forEach(item -> {
            if (Objects.equals(item.getUserId(), NumberConstants.LONG_ZERO)) {
                item.setRealName(nullStr);
            }
        });
        return BaseResult.ofSuccess(data);
    }

    public BaseResult<PerfExaminationRuleData> getAssessmentLvl(Long id) {
        // 获取评估
        PerfEvaluation evaluation = evaluationServiceDetailService.getById(id);
        // 评估属于其它组织时按无数据处理
        if (Objects.isNull(evaluation) || !Objects.equals(evaluation.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofSuccess();
        }
        // 获取设置快照
        PerfExaminationRuleSnapshot ruleSnapshot =
                perfExaminationRuleSnapshotService.getById(evaluation.getSnapshotId());
        return BaseResult.ofSuccess(ruleSnapshot.getRuleData());
    }


    /**
     * 设置用户名称
     * 该方法接收一个PerfReviewPageVo对象列表作为参数，用于设置用户名称相关信息
     *
     * @param records PerfReviewPageVo对象列表，包含需要设置用户名称的记录信息
     */
    private void setUserName(List<PerfReviewPageVo> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }

        List<Long> userIds = records.stream().map(PerfReviewPageVo::getCreateBy)
                .filter(Objects::nonNull).distinct().collect(Collectors.toList());
        userIds.addAll(records.stream().map(PerfReviewPageVo::getReviewBy)
                .filter(Objects::nonNull).distinct().toList());
        Map<Long, String> userNameMap = getUserNameMap(userIds);
        for (PerfReviewPageVo r : records) {
            r.setCreateName(userNameMap.getOrDefault(r.getCreateBy(), r.getCreateName()));
            r.setReexamineName(userNameMap.getOrDefault(r.getReviewBy(), r.getReexamineName()));
        }
    }

    /**
     * 根据用户id实时获取最新姓名
     *
     * @param userIds 用户id集合
     * @return 用户姓名映射
     */
    private Map<Long, String> getUserNameMap(List<Long> userIds) {
        List<Long> validUserIds = userIds.stream()
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (CollUtil.isEmpty(validUserIds)) {
            return Map.of();
        }
        return sysUserQueryService.getUserIdNameMapByUserIds(validUserIds);
    }

    /**
     * 获取权限以及设置默认值信息
     *
     * @param reqVo 入参
     * @return 是否权限校验不通过
     */
    public boolean checkPermissionAndSetDefaultValue(PerfReviewBaseReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (!user.isOrgGeneralManager()) {
            String menuKey = servletRequest.getHeader(CommonConstants.MENU_KEY);
            Set<Long> userAuthScopeUser = roleDataPermissionService.getCurrentUserAuthScopeUser(user, menuKey);
            if (CollUtil.isEmpty(userAuthScopeUser)) {
                return true;
            }
            if (!userAuthScopeUser.contains(NumberConstants.LONG_ZERO)) {
                reqVo.setAuthUserIds(userAuthScopeUser);
            } else {
                reqVo.setIsAll(NumberConstants.INTEGER_ONE);
            }
        }
        if (Objects.nonNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
        String nullStr = i18nConverter.convertConstant(NullDefaultConstants.NULL, UserLocaleContextHolder.getLocale());
        reqVo.setPostNames(RequestNullCommonUtil.convertNullValue(reqVo.getPostNames(), nullStr));
        reqVo.setOrgId(user.getOrgId());
        reqVo.setCurrentUserId(user.getUserId());
        return false;
    }

}
