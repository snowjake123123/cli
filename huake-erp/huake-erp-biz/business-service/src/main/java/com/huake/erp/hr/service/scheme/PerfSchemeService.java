package com.huake.erp.hr.service.scheme;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.BooleanUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Sets;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.co.service.CoPlanManageService;
import com.huake.erp.co.service.CoTaskManageService;
import com.huake.erp.co.vo.req.plan.CoPlanManagePageReqVo;
import com.huake.erp.co.vo.req.task.CoTaskManagePageReqVo;
import com.huake.erp.co.vo.resp.plan.CoPlanManagePageRespVo;
import com.huake.erp.co.vo.resp.task.CoTaskManagePageRespVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.ColumnUtil;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.QuickSqlUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.PerfSchemeMapper;
import com.huake.erp.hr.entity.PerfIndicatorAppraisalCriteria;
import com.huake.erp.hr.entity.PerfIndicatorCategory;
import com.huake.erp.hr.entity.review.PerfReviewBase;
import com.huake.erp.hr.entity.scheme.PerfSchemeBase;
import com.huake.erp.hr.entity.scheme.PerfSchemeCarbonCopyRecipient;
import com.huake.erp.hr.entity.scheme.PerfSchemeContent;
import com.huake.erp.hr.entity.scheme.PerfSchemeEvaluativeCriteria;
import com.huake.erp.hr.entity.scheme.PerfSchemeExamCandidate;
import com.huake.erp.hr.enums.review.PerfReviewStatusEnum;
import com.huake.erp.hr.enums.scheme.PerfSchemeCycleTypeEnum;
import com.huake.erp.hr.enums.scheme.PerfSchemeExamineTypeEnum;
import com.huake.erp.hr.service.PerfEvaluationService;
import com.huake.erp.hr.service.PerfEvaluationStartService;
import com.huake.erp.hr.service.PerfExaminationRuleService;
import com.huake.erp.hr.service.PerfIndicatorAppraisalCriteriaService;
import com.huake.erp.hr.service.review.PerfReviewService;
import com.huake.erp.hr.vo.req.rule.AssessmentRuleSetting;
import com.huake.erp.hr.vo.req.rule.PerfExaminationRuleBaseVo;
import com.huake.erp.hr.vo.req.rule.PerfExaminationRuleData;
import com.huake.erp.hr.vo.req.rule.PerfExaminationRuleSchemeVo;
import com.huake.erp.hr.vo.req.rule.PerfScoreInfoVo;
import com.huake.erp.hr.vo.req.rule.PerfScoreSettingVo;
import com.huake.erp.hr.vo.req.scheme.PerfSchemeBaseVo;
import com.huake.erp.hr.vo.req.scheme.PerfSchemeDownListReqVo;
import com.huake.erp.hr.vo.req.scheme.PerfSchemeEvaluateTimeReqVo;
import com.huake.erp.hr.vo.req.scheme.PerfSchemeReqVo;
import com.huake.erp.hr.vo.req.scheme.PerfSchemeUpsertVo;
import com.huake.erp.hr.vo.resp.scheme.PerfSchemeBaseRespVo;
import com.huake.erp.hr.vo.resp.scheme.PerfSchemeCategoryRespVo;
import com.huake.erp.hr.vo.resp.scheme.PerfSchemeCategoryVo;
import com.huake.erp.hr.vo.resp.scheme.PerfSchemeDeptPostVo;
import com.huake.erp.hr.vo.resp.scheme.PerfSchemeEvaluateTimeRespVo;
import com.huake.erp.hr.vo.resp.scheme.PerfSchemeExamCandidatePageVo;
import com.huake.erp.hr.vo.resp.scheme.PerfSchemeItemRespVo;
import com.huake.erp.hr.vo.resp.scheme.PerfSchemePageVo;
import com.huake.erp.hr.vo.resp.scheme.PerfSchemeRespVo;
import com.huake.erp.hr.vo.resp.scheme.SchemeCyclePersonnelInfo;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.enums.PerfExaminationRuleEnum;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysPostService;
import com.huake.erp.user.service.SysRoleDataPermissionService;
import com.huake.erp.user.service.SysUserCommonService;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.user.service.SysUserRoleService;
import com.huake.erp.user.vo.resp.SysDeptFindUserAndPostVo;
import com.huake.erp.user.vo.resp.SysPostDeptDataVo;
import com.huake.erp.user.vo.resp.SysUserDeptDataVo;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.compress.utils.Lists;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 绩效方案服务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-08-06
 */
@Slf4j
@Service
public class PerfSchemeService extends ServiceImpl<PerfSchemeMapper, PerfSchemeBase> {

    @Resource
    private PerfSchemeContentService schemeContentService;
    @Resource
    private PerfSchemeExamCandidateService examCandidateService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private SysUserQueryService userQueryService;
    @Resource
    private PerfExaminationRuleService examinationRuleService;
    @Resource
    private PerfEvaluationStartService perfEvaluationStartService;
    @Resource
    private PerfSchemeEvaluativeCriteriaService evaluativeCriteriaService;
    @Resource
    private PerfSchemeCarbonCopyRecipientService carbonCopyRecipientService;
    @Resource
    private SysDeptService deptService;
    @Resource
    private CoTaskManageService coTaskManageService;
    @Resource
    private CoPlanManageService coPlanManageService;
    @Resource
    private PerfEvaluationService evaluationService;
    @Resource
    private PerfIndicatorAppraisalCriteriaService indicatorAppraisalCriteriaService;
    @Resource
    private PerfReviewService reviewService;
    @Resource
    private SysUserRoleService sysUserRoleService;
    @Resource
    private SysPostService sysPostService;
    @Resource
    private SysDeptService sysDeptService;
    @Resource
    private SysRoleDataPermissionService roleDataPermissionService;
    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;
    @Resource
    private SysUserCommonService sysUserCommonService;

    /**
     * 分页查询
     *
     * @param reqVo 查询参数实体类
     * @return 分页列表数据
     */
    public BaseResult<Page<PerfSchemePageVo>> findList(PerfSchemeReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 分页模型
        Page<PerfSchemePageVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        if (Objects.nonNull(reqVo.getEndTime())) {
            // 设置结束时间为当天 23:59:59
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
        reqVo.setOrgId(user.getOrgId());
        // 获取权限用户集合
        Set<Long> authScopeUserIds = roleDataPermissionService.getCurrentUserAuthScopeUserIds(user);
        authScopeUserIds.add(user.getUserId());
        // 获取权限用户部门岗位信息
        List<PerfSchemeDeptPostVo> deptAndPost = baseMapper.listDeptAndPostByUserIds(authScopeUserIds);
        reqVo.setDeptPostList(deptAndPost);
        // 获取当前所选部门向下穿透，获取部门下所有部门
        if (CollUtil.isNotEmpty(reqVo.getDeptIds())) {
            List<DownListVo> allChildrenDepts = deptService.getAllChildrenDepts(reqVo.getDeptIds().get(0), SecurityUtil.getUser().getOrgId());
            reqVo.setDeptIds(allChildrenDepts.stream().map(DownListVo::getId).collect(Collectors.toList()));
        }

        reqVo.setAuthUserIds(authScopeUserIds);
        reqVo.setCurrentUserId(user.getUserId());
        Page<PerfSchemePageVo> iPage = baseMapper.findList(page, reqVo);
        sysUserCommonService.setUserName(iPage.getRecords(), PerfSchemePageVo::getCreateBy, PerfSchemePageVo::setCreateName);
        return BaseResult.ofSuccess(iPage);
    }

    /**
     * 列表分类
     *
     * @return 列表分类
     */
    public BaseResult<PerfSchemeCategoryVo> categoryByDept() {
        SecurityUserInfo user = SecurityUtil.getUser();
        PerfSchemeReqVo reqVo = new PerfSchemeReqVo();
        reqVo.setOrgId(user.getOrgId());
        // 获取权限用户集合
        Set<Long> authScopeUserIds = roleDataPermissionService.getCurrentUserAuthScopeUserIds(user);
        authScopeUserIds.add(user.getUserId());
        // 获取权限用户部门岗位信息
        List<PerfSchemeDeptPostVo> deptAndPost = baseMapper.listDeptAndPostByUserIds(authScopeUserIds);
        reqVo.setDeptPostList(deptAndPost);
        reqVo.setAuthUserIds(authScopeUserIds);
        reqVo.setCurrentUserId(user.getUserId());
        // 获取部门分类及数量
        List<PerfSchemeCategoryRespVo> categoryList = baseMapper.categoryByDept(reqVo);
        long total = baseMapper.getDataTotal(reqVo);
        PerfSchemeCategoryVo result = new PerfSchemeCategoryVo();
        result.setTotal(total);
        result.setRespVo(categoryList);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 获取所选考核周期对应的评估日期，编辑时读取方案原有的评估日设置。
     */
    public PerfSchemeEvaluateTimeRespVo getEvaluateTime(PerfSchemeEvaluateTimeReqVo reqVo) {
        LocalDate cycleTime;
        try {
            if (reqVo.getCycleTime().length() != 10) {
                throw new ServiceException(HrErrorCode.E72440);
            }
            cycleTime = LocalDate.parse(reqVo.getCycleTime());
        } catch (DateTimeParseException e) {
            throw new ServiceException(HrErrorCode.E72440);
        }

        PerfSchemeBase scheme = JHLongUtil.isNotNullOrZero(reqVo.getSchemeId())
                ? getEditableScheme(reqVo.getSchemeId(), false) : null;
        return resolveEvaluateTime(reqVo.getCycleType(), cycleTime, scheme);
    }

    /**
     * 根据考核周期及其对应的评估日设置解析日期。
     */
    private PerfSchemeEvaluateTimeRespVo resolveEvaluateTime(Integer cycleType, LocalDate cycleTime, PerfSchemeBase scheme) {
        PerfSchemeCycleTypeEnum type = PerfSchemeCycleTypeEnum.fromValue(cycleType);
        if (type == null) {
            throw new ServiceException(HrErrorCode.E72440);
        }
        if (scheme != null && sameCycle(type, cycleTime, scheme) && scheme.getEvaluateTime() != null) {
            return new PerfSchemeEvaluateTimeRespVo(PerfSchemeEvaluationDate.toLocalDate(scheme.getEvaluateTime()),
                    scheme.getEvaluationPeriod());
        }

        Integer evaluationPeriod = scheme == null ? null : scheme.getEvaluationPeriod();
        if (!isValidEvaluationPeriod(evaluationPeriod)) {
            evaluationPeriod = Optional.ofNullable(examinationRuleService.getRule())
                    .map(PerfExaminationRuleData::getScoreSetting)
                    .map(PerfScoreSettingVo::getScoreInfo)
                    .map(PerfScoreInfoVo::getScoreDay)
                    .orElse(null);
        }
        if (!isValidEvaluationPeriod(evaluationPeriod)) {
            throw new ServiceException(HrErrorCode.HR_PERF_SETTING_SET_FIRST);
        }
        LocalDate evaluateTime = PerfSchemeEvaluationDate.calculate(type, cycleTime, evaluationPeriod);
        return new PerfSchemeEvaluateTimeRespVo(evaluateTime, evaluationPeriod);
    }

    /**
     * 判断考核周期是否发生业务变化，月度按年月比较，季度和年度按年份比较。
     */
    private static boolean sameCycle(PerfSchemeCycleTypeEnum cycleType, LocalDate cycleTime, PerfSchemeBase scheme) {
        LocalDate previousCycleTime = PerfSchemeEvaluationDate.toLocalDate(scheme.getCycleTime());
        if (!cycleType.getVal().equals(scheme.getCycleType()) || previousCycleTime == null) {
            return false;
        }
        if (cycleType == PerfSchemeCycleTypeEnum.MONTHLY) {
            return YearMonth.from(cycleTime).equals(YearMonth.from(previousCycleTime));
        }
        return cycleTime.getYear() == previousCycleTime.getYear();
    }

    /**
     * 评估日设置的有效范围为每月 1 至 31 日。
     */
    private static boolean isValidEvaluationPeriod(Integer evaluationPeriod) {
        return evaluationPeriod != null && evaluationPeriod >= 1 && evaluationPeriod <= 31;
    }

    /**
     * 在写入前确定评估日期，允许草稿暂未选择考核周期。
     */
    private void applyEvaluateTime(PerfSchemeBaseVo baseVo, PerfSchemeBase scheme, boolean requireCycle) {
        LocalDate cycleTime = PerfSchemeEvaluationDate.toLocalDate(baseVo.getCycleTime());
        if (baseVo.getCycleType() == null || cycleTime == null) {
            if (requireCycle) {
                throw new ServiceException(HrErrorCode.E72440);
            }
            baseVo.setEvaluateTime(null);
            baseVo.setEvaluationPeriod(scheme == null ? null : scheme.getEvaluationPeriod());
            return;
        }

        PerfSchemeEvaluateTimeRespVo resolved = resolveEvaluateTime(baseVo.getCycleType(), cycleTime, scheme);
        Date existingDate = scheme == null ? null : scheme.getEvaluateTime();
        if (resolved.getEvaluateTime().equals(PerfSchemeEvaluationDate.toLocalDate(existingDate))) {
            baseVo.setEvaluateTime(existingDate);
        } else {
            baseVo.setEvaluateTime(PerfSchemeEvaluationDate.toDate(resolved.getEvaluateTime()));
        }
        baseVo.setEvaluationPeriod(resolved.getEvaluationPeriod());
    }

    /**
     * 新增
     *
     * @param upsertVo 方案信息
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public PerfSchemeBase add(PerfSchemeUpsertVo upsertVo, boolean isSubmit) {
        return add(upsertVo, isSubmit, false);
    }

    /**
     * 新增方案，直接提交时先根据评估日期判断是否立即下发。
     */
    private PerfSchemeBase add(PerfSchemeUpsertVo upsertVo, boolean isSubmit, boolean checkDistribution) {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        PerfSchemeBaseVo baseVo = upsertVo.getBaseVo();
        applyEvaluateTime(baseVo, null, isSubmit);
        if (checkDistribution) {
            checkEvaluateTime(baseVo);
        }
        // 生成方案id
        long schemeId = IdWorker.getId();
        // 计算总权重/分值
        BigDecimal ruleVal = BigDecimal.ZERO;
        List<PerfSchemeContent> contents = upsertVo.getContents();
        List<PerfSchemeEvaluativeCriteria> allEvaluative = new LinkedList<>();
        if (CollUtil.isNotEmpty(contents)) {
            ruleVal = verifyAndComputeRuleVal(baseVo, contents, schemeId, allEvaluative, isSubmit);
            // 保存考核内容
            schemeContentService.saveBatch(contents);
        }
        // 保存评估标准
        if (CollUtil.isNotEmpty(allEvaluative)) {
            evaluativeCriteriaService.saveBatch(allEvaluative);
        }
        // 保存被考核人信息
        List<PerfSchemeExamCandidate> addExamCandidates = new ArrayList<>();
        if (CollUtil.isNotEmpty(upsertVo.getExamCandidates())) {
            addExamCandidates.addAll(upsertVo.getExamCandidates());
        }
        if (CollUtil.isNotEmpty(upsertVo.getSelectPersonnel())) {
            addExamCandidates.addAll(upsertVo.getSelectPersonnel());
        }
        if (CollUtil.isNotEmpty(addExamCandidates)) {
            saveBatchExamCandidate(addExamCandidates, schemeId);
        }

        // 保存抄送人信息
        saveBatchCarbonCopyRecipient(upsertVo, schemeId);

        // 保存基本信息
        return saveSchemeBaseInfo(baseVo, user, ruleVal, schemeId);
    }

    private void saveBatchCarbonCopyRecipient(PerfSchemeUpsertVo upsertVo, long schemeId) {
        if (CollUtil.isNotEmpty(upsertVo.getCarbonCopyRecipients())) {
            List<PerfSchemeCarbonCopyRecipient> carbonCopyRecipients = upsertVo.getCarbonCopyRecipients();
            carbonCopyRecipients.forEach(i -> i.setSchemeId(schemeId));
            carbonCopyRecipientService.saveBatch(carbonCopyRecipients);
        }
    }

    /**
     * 保存方案基本信息
     *
     * @param baseVo  方案基本信息
     * @param user    当前登录用户信息
     * @param ruleVal 权重值/分值
     * @param id      方案id
     * @return 方案对象
     */
    private PerfSchemeBase saveSchemeBaseInfo(PerfSchemeBaseVo baseVo,
                                              SecurityUserInfo user,
                                              BigDecimal ruleVal, long id) {
        PerfSchemeBase base = new PerfSchemeBase();
        BeanUtils.copyProperties(baseVo, base);
        base.setId(id);
        // 如果没有方案状态则默认未完成
        if (Objects.isNull(baseVo.getStatus())) {
            base.setStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        }
        base.setCreateName(user.getRealName());
        base.setOrgId(user.getOrgId());
        base.setRuleValue(ruleVal);
        // 格式化考核周期
        if (Objects.nonNull(base.getCycleTime()) && Objects.nonNull(base.getCycleType())) {
            formatCycleTime(base);
        }

        // 获取编码
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.PERF_SCHEME,
                BizSourceBillTypeEnum.PERF_SCHEME, base.getId(), base.getCode(), user.getOrgId(), user.getTenantId());
        base.setCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        // 判断提交时间是否晚于截止时间
        save(base);
        return base;
    }

    /**
     * 按业务日期生成考核周期展示名称。
     */
    private static void formatCycleTime(PerfSchemeBase base) {
        LocalDate cycleTime = PerfSchemeEvaluationDate.toLocalDate(base.getCycleTime());
        if (PerfSchemeCycleTypeEnum.MONTHLY.getVal().equals(base.getCycleType())) {
            base.setCycleTimeStr(cycleTime.format(DateTimeFormatter.ofPattern("yyyy年MM月")));
        } else if (PerfSchemeCycleTypeEnum.ANNUAL.getVal().equals(base.getCycleType())) {
            base.setCycleTimeStr(cycleTime.getYear() + "年");
        } else {
            base.setCycleTimeStr(cycleTime.getYear() + "年" + PerfSchemeCycleTypeEnum.getDesc(base.getCycleType()));
        }
    }

    /**
     * 保存被考核人信息
     *
     * @param examCandidates 被考核人信息集合
     * @param schemeId       方案id
     */
    private void saveBatchExamCandidate(List<PerfSchemeExamCandidate> examCandidates, long schemeId) {
        examCandidates.forEach(i -> i.setSchemeId(schemeId));
        examCandidateService.saveBatch(examCandidates);
    }

    private @NotNull BigDecimal verifyAndComputeRuleVal(PerfSchemeBaseVo baseVo,
                                                        List<PerfSchemeContent> contents,
                                                        long schemeId,
                                                        List<PerfSchemeEvaluativeCriteria> allEvaluative,
                                                        boolean isSubmit) {
        if (CollUtil.isEmpty(contents)) {
            throw new ServiceException(HrErrorCode.EXAM_CONTENT_INFO_EMPTY);
        }

        // 获取系统设置
        PerfExaminationRuleData examination = examinationRuleService.getRule();
        // 获取考核规则
        AssessmentRuleSetting ruleBase = examination.getAssessmentRuleSetting();
        // 分制设置
        PerfExaminationRuleBaseVo examinationRuleBase = examination.getExaminationRuleBase();

        BigDecimal ruleVal = BigDecimal.ZERO;
        for (PerfSchemeContent i : contents) {
            i.setId(IdWorker.getId());
            i.setSchemeId(schemeId);
            // 校验权重或分值的合法性
            if (Objects.nonNull(i.getRuleValue())) {
                validityWeightOrScore(ruleBase, examinationRuleBase, i);
                ruleVal = ruleVal.add(i.getRuleValue());
            }
            // 评估标准设置关联id
            List<PerfSchemeEvaluativeCriteria> evaluativeCriteria = i.getEvaluativeCriteria();
            if (CollUtil.isNotEmpty(evaluativeCriteria)) {
                evaluativeCriteria.forEach(j -> {
                    j.setContentId(i.getId());
                    j.setSchemeId(schemeId);
                });
                allEvaluative.addAll(evaluativeCriteria);
            }
        }
        if (isSubmit) {
            // 校验是否分值是否可以大于100
            totalRuleValeCheck(ruleBase, ruleVal);
        }
        // 保存权重或分值类型
        baseVo.setRuleValueType(ruleBase.getRuleType());
        return ruleVal;
    }

    private static void validityWeightOrScore(AssessmentRuleSetting ruleBase,
                                              PerfExaminationRuleBaseVo scoreSetting, PerfSchemeContent i) {
        if (Objects.isNull(ruleBase.getRuleType())) {
            throw new ServiceException(HrErrorCode.EXAMINE_RULE_EXCEPTION);
        }
        if (Objects.nonNull(i.getRuleValue()) && PerfExaminationRuleEnum.WEIGHT.getValue() == ruleBase.getRuleType()
            && (BigDecimal.ZERO.compareTo(i.getRuleValue()) > 0
                || NumberConstants.DECIMAL_ONE_HUNDRED.compareTo(i.getRuleValue()) < 0)) {
            throw new ServiceException(HrErrorCode.INVALID_WEIGHT_VALUE);
        }

        // 判断是否是5分制，如果不是则取自定义分值
        BigDecimal maxScore = new BigDecimal(5);
        if (Boolean.FALSE.equals(scoreSetting.getIsFiveScore())) {
            maxScore = scoreSetting.getScoreSetting();
        }
        // 分值 小于0 或 大于分值设置
        if (PerfExaminationRuleEnum.SCORE.getValue() == ruleBase.getRuleType()
            && (BigDecimal.ZERO.compareTo(i.getRuleValue()) > 0
                || maxScore.compareTo(i.getRuleValue()) < 0)) {
            throw new ServiceException(HrErrorCode.INVALID_SCORE_VALUE);
        }
    }

    private static void totalRuleValeCheck(AssessmentRuleSetting ruleBase, BigDecimal ruleVal) {
        if (Boolean.TRUE.equals(ruleBase.getGreaterThanOneHundred())) {
            // 可以大于100
            if (ruleBase.getRuleType().equals(PerfExaminationRuleEnum.WEIGHT.getValue())
                && NumberConstants.DECIMAL_ONE_HUNDRED.compareTo(ruleVal) > 0) {
                // 权重且权重值小于100
                throw new ServiceException(HrErrorCode.INVALID_WEIGHT_VALUE);
            }
        } else {
            // 不能大于100
            if (ruleBase.getRuleType().equals(PerfExaminationRuleEnum.WEIGHT.getValue())
                && NumberConstants.DECIMAL_ONE_HUNDRED.compareTo(ruleVal) != 0) {
                // 权重且权重值不等于100
                throw new ServiceException(HrErrorCode.INVALID_WEIGHT_VALUE);
            }
            if (ruleBase.getRuleType().equals(PerfExaminationRuleEnum.SCORE.getValue())
                && NumberConstants.DECIMAL_ONE_HUNDRED.compareTo(ruleVal) < 0) {
                // 分值且分值大于100
                throw new ServiceException(HrErrorCode.INVALID_SCORE_VALUE);
            }
        }
    }

    /**
     * 批量删除
     *
     * @param ids 方案id集合
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> delete(List<Long> ids) {
        // 删除校验
        checkDel(ids);
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        // 逻辑删除基本信息
        QuickSqlUtil.deleteBatch(ColumnUtil.getFieldNameToUnderlineCase(PerfSchemeBase::getCode),
                ColumnUtil.getFieldNameToUnderlineCase(PerfSchemeBase::getId), ids, user.getUserId(), baseMapper);
        // 删除方案内容
        schemeContentService.remove(new LambdaQueryWrapper<PerfSchemeContent>()
                .in(PerfSchemeContent::getSchemeId, ids));
        // 删除评估标准
        evaluativeCriteriaService.remove(new LambdaQueryWrapper<PerfSchemeEvaluativeCriteria>()
                .in(PerfSchemeEvaluativeCriteria::getSchemeId, ids));
        // 删除被考核人关联信息
        examCandidateService.remove(new LambdaQueryWrapper<PerfSchemeExamCandidate>()
                .in(PerfSchemeExamCandidate::getSchemeId, ids));
        // 删除抄送人信息
        carbonCopyRecipientService.remove(new LambdaQueryWrapper<PerfSchemeCarbonCopyRecipient>()
                .in(PerfSchemeCarbonCopyRecipient::getSchemeId, ids));
        return BaseResult.ofSuccess();
    }

    /**
     * 删除校验
     *
     * @param ids 方案id集合
     * @return 是否成功
     */
    public BaseResult<Boolean> checkDel(List<Long> ids) {
        if (CollectionUtils.isEmpty(ids)) {
            return BaseResult.ofSuccessWithErrorCodeI18nKey(HrErrorCode.E72463);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        List<PerfSchemeBase> schemeBases = list(new LambdaQueryWrapper<PerfSchemeBase>()
                .eq(PerfSchemeBase::getOrgId, user.getOrgId())
                .in(PerfSchemeBase::getId, ids));
        List<Long> createByList = schemeBases.stream().map(PerfSchemeBase::getCreateBy).toList();
        // 2424 迭代优化
        // 校验创建人及创建人上级
        List<Long> superiorIds = userQueryService.selectUserAllSuperiorIds(createByList, user.getOrgId());
        // 校验状态
        List<Integer> checkStatus =
                Arrays.asList(BizOrderStatusEnum.UN_COMPLETED.getValue(), BizOrderStatusEnum.CANCELLED.getValue());
        // 校验所选方案中是否包含状态不是未完成且审批状态是未提交的
        for (PerfSchemeBase i : schemeBases) {
            if (!user.getUserId().equals(i.getCreateBy()) && !superiorIds.contains(user.getUserId())) {
                return BaseResult.ofSuccessWithErrorCodeI18nKey(HrErrorCode.E72457);
            }
            if (!checkStatus.contains(i.getStatus())) {
                return BaseResult.ofSuccessWithErrorCodeI18nKey(HrErrorCode.E72464);
            }
            if (PcsFlowStateEnum.PENDING.getCode().equals(i.getFlowStatus())) {
                return BaseResult.ofSuccessWithErrorCodeI18nKey(HrErrorCode.E72464);
            }
        }
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    /**
     * 修改
     *
     * @param upsertVo 方案信息
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public Long edit(Long id, PerfSchemeUpsertVo upsertVo, boolean isSubmit) {
        return edit(getEditableScheme(id, true), upsertVo, isSubmit, false);
    }

    /**
     * 更新已通过组织和编辑权限校验的方案。
     */
    private Long edit(PerfSchemeBase base, PerfSchemeUpsertVo upsertVo, boolean isSubmit, boolean checkDistribution) {
        Long id = base.getId();
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        PerfSchemeBaseVo baseVo = upsertVo.getBaseVo();
        applyEvaluateTime(baseVo, base, isSubmit);
        if (checkDistribution) {
            checkEvaluateTime(baseVo);
        }

        // 计算总权重/分值
        List<PerfSchemeContent> contents = upsertVo.getContents();
        List<PerfSchemeEvaluativeCriteria> allEvaluative = new LinkedList<>();
        BigDecimal ruleVal = verifyAndComputeRuleVal(baseVo, contents, id, allEvaluative, isSubmit);

        // 保存考核内容
        updateContents(id, contents);
        // 保存评估标准
        updateEvaluativeCriteria(id, allEvaluative);
        // 修改方案基本信息
        BeanUtils.copyProperties(baseVo, base);
        base.setRuleValue(ruleVal);
        base.setUpdateTime(new Date());
        base.setUpdateBy(simpleUser.getUserId());
        if (Objects.isNull(baseVo.getFlowStatus())) {
            base.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        }
        // 格式化考核周期
        if (Objects.nonNull(base.getCycleTime()) && Objects.nonNull(base.getCycleType())) {
            formatCycleTime(base);
        }
        update(base, new LambdaUpdateWrapper<PerfSchemeBase>()
                .eq(PerfSchemeBase::getId, id)
                .eq(PerfSchemeBase::getOrgId, simpleUser.getOrgId()));

        // 被考核人信息
        // 删除旧被考核人及所选人员信息
        examCandidateService.remove(new LambdaQueryWrapper<PerfSchemeExamCandidate>()
                .eq(PerfSchemeExamCandidate::getSchemeId, id));
        // 添加新被考核人及所选人员信息
        List<PerfSchemeExamCandidate> addExamCandidates = new ArrayList<>();
        if (CollUtil.isNotEmpty(upsertVo.getExamCandidates())) {
            addExamCandidates.addAll(upsertVo.getExamCandidates());
        }
        if (CollUtil.isNotEmpty(upsertVo.getSelectPersonnel())) {
            addExamCandidates.addAll(upsertVo.getSelectPersonnel());
        }
        // 新增
        if (CollUtil.isNotEmpty(addExamCandidates)) {
            addExamCandidates.forEach(i -> i.setSchemeId(id));
            examCandidateService.saveBatch(addExamCandidates);
        }
        // 更新抄送人信息
        updateCarbonCopyRecipients(id, upsertVo);
        return id;
    }

    private void updateCarbonCopyRecipients(Long id, PerfSchemeUpsertVo upsertVo) {
        if (CollUtil.isNotEmpty(upsertVo.getCarbonCopyRecipients())) {
            // 删除原抄送人信息
            carbonCopyRecipientService.remove(new LambdaQueryWrapper<PerfSchemeCarbonCopyRecipient>()
                    .eq(PerfSchemeCarbonCopyRecipient::getSchemeId, id));
            // 保存新抄送人信息
            List<PerfSchemeCarbonCopyRecipient> carbonCopyRecipients = upsertVo.getCarbonCopyRecipients();
            carbonCopyRecipients.forEach(i -> i.setSchemeId(id));
            carbonCopyRecipientService.saveBatch(carbonCopyRecipients);
        } else {
            // 删除原抄送人信息
            carbonCopyRecipientService.remove(new LambdaQueryWrapper<PerfSchemeCarbonCopyRecipient>()
                    .eq(PerfSchemeCarbonCopyRecipient::getSchemeId, id));
        }
    }

    private void updateEvaluativeCriteria(Long id, List<PerfSchemeEvaluativeCriteria> allEvaluative) {
        if (CollUtil.isNotEmpty(allEvaluative)) {
            // 删除原评估标准
            evaluativeCriteriaService.remove(new LambdaQueryWrapper<PerfSchemeEvaluativeCriteria>()
                    .eq(PerfSchemeEvaluativeCriteria::getSchemeId, id));
            // 保存新评估标准
            evaluativeCriteriaService.saveBatch(allEvaluative);
        }
    }

    private void updateContents(Long id, List<PerfSchemeContent> contents) {
        // 删除原考核内容
        schemeContentService.remove(new LambdaQueryWrapper<PerfSchemeContent>().eq(PerfSchemeContent::getSchemeId, id));
        // 保存新考核内容
        schemeContentService.saveBatch(contents);
    }

    /**
     * 在当前组织内查询方案，并沿用编辑操作的创建人和状态限制。
     */
    private PerfSchemeBase getEditableScheme(Long id, boolean forUpdate) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        // 编辑和设置立即生效串行更新同一条方案，避免评估日期取到过期的周期或评估日。
        PerfSchemeBase base = getOne(new LambdaQueryWrapper<PerfSchemeBase>()
                .eq(PerfSchemeBase::getId, id)
                .eq(PerfSchemeBase::getOrgId, simpleUser.getOrgId())
                .last(forUpdate, "FOR UPDATE"));
        if (Objects.isNull(base)) {
            throw new ServiceException(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }
        // 判断所选方案的创建人是否是自己
        if (!Objects.equals(simpleUser.getUserId(), base.getCreateBy())) {
            throw new ServiceException(HrErrorCode.HR_CAN_ONLY_MODIFY_YOUR_OWN_DOC);
        }
        // 判断所选方案状态
        if (!BizOrderStatusEnum.UN_COMPLETED.getValue().equals(base.getStatus())
            || PcsFlowStateEnum.PENDING.getCode().equals(base.getFlowStatus())) {
            throw new ServiceException(HrErrorCode.HR_SELECTED_BILL_CANNOT_UPDATE);
        }
        return base;
    }

    /**
     * 详情
     *
     * @param id 方案id
     * @return 方案详情
     */
    public BaseResult<PerfSchemeRespVo> findById(Long id) {
        PerfSchemeBase base = getById(id);
        // 方案属于其它组织时按无数据处理
        if (Objects.isNull(base) || !Objects.equals(base.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }

        // 构建响应对象
        PerfSchemeRespVo respVo = new PerfSchemeRespVo();
        // 基本信息对象
        PerfSchemeBaseRespVo baseRespVo = new PerfSchemeBaseRespVo();
        BeanUtils.copyProperties(base, baseRespVo);
        respVo.setBaseVo(baseRespVo);

        // 获取考核内容
        List<PerfSchemeContent> contents = schemeContentService.list(new LambdaQueryWrapper<PerfSchemeContent>()
                .eq(PerfSchemeContent::getSchemeId, id));
        // 获取评估标准
        if (CollUtil.isNotEmpty(contents)) {
            getEvaluativeCriteria(id, contents);
            List<PerfSchemeContent> afterSortContent =
                    contents.stream().sorted(Comparator.comparingInt(PerfSchemeContent::getSort)).toList();
            respVo.setContents(afterSortContent);
        }

        // 获取被考核对象
        List<PerfSchemeExamCandidate> schemeExamCandidates =
                examCandidateService.list(new LambdaQueryWrapper<PerfSchemeExamCandidate>()
                        .eq(PerfSchemeExamCandidate::getSchemeId, id));
        if (PerfSchemeExamineTypeEnum.EMPLOYEE.getVal().equals(base.getType())) {
            respVo.setExamCandidates(schemeExamCandidates);
        } else {
            List<PerfSchemeExamCandidate> examCandidates = schemeExamCandidates.stream().filter(item -> Objects.isNull(item.getUserId())).toList();
            respVo.setExamCandidates(examCandidates);
            List<PerfSchemeExamCandidate> selectPersonnel = schemeExamCandidates.stream().filter(item -> Objects.nonNull(item.getUserId())).toList();
            respVo.setSelectPersonnel(selectPersonnel);
        }

        // 获取抄送人信息
        getCarbonCopyRecipient(id, respVo);
        return BaseResult.ofSuccess(respVo);
    }

    private void getCarbonCopyRecipient(Long id, PerfSchemeRespVo respVo) {
        List<PerfSchemeCarbonCopyRecipient> carbonCopyRecipient =
                carbonCopyRecipientService.list(new LambdaQueryWrapper<PerfSchemeCarbonCopyRecipient>()
                        .eq(PerfSchemeCarbonCopyRecipient::getSchemeId, id));
        respVo.setCarbonCopyRecipients(carbonCopyRecipient);
    }

    private void getEvaluativeCriteria(Long id, List<PerfSchemeContent> contents) {
        List<PerfSchemeEvaluativeCriteria> evaluativeCriteria =
                evaluativeCriteriaService.list(new LambdaQueryWrapper<PerfSchemeEvaluativeCriteria>()
                        .eq(PerfSchemeEvaluativeCriteria::getSchemeId, id));
        Map<Long, List<PerfSchemeEvaluativeCriteria>> evaluativeCriteriaMap = evaluativeCriteria.stream()
                .collect(Collectors.groupingBy(PerfSchemeEvaluativeCriteria::getContentId));
        contents.forEach(i -> {
            if (Objects.nonNull(evaluativeCriteriaMap.get(i.getId()))) {
                i.setEvaluativeCriteria(evaluativeCriteriaMap.get(i.getId()));
            }
        });
    }

    /**
     * 审核
     *
     * @param upsertVo 方案信息
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> approval(Long id, PerfSchemeUpsertVo upsertVo) {
        PerfSchemeBaseVo baseVo = upsertVo.getBaseVo();

        if (!PerfSchemeExamineTypeEnum.EMPLOYEE.getVal().equals(baseVo.getType())
            && CollUtil.isEmpty(upsertVo.getSelectPersonnel())) {
            throw new ServiceException(HrErrorCode.E72434);
        }

        // 校验是否开启审批
        if (!BizCommonCheckUtils.isEnableApproval(baseVo.getInstanceId())) {
            return BaseResult.ofFail(HrErrorCode.APPROVAL_FUNCTION_DISABLED);
        }

        // 数据处理
        PerfSchemeBase base;
        if (BizCommonCheckUtils.isNewOrder(id)) {
            // 新增方案直接发起审核
            baseVo.setFlowStatus(PcsFlowStateEnum.PENDING.getCode());
            base = add(upsertVo, true);
        } else {
            // 旧方案发起审核
            base = getEditableScheme(id, true);
            // 校验
            BizCommonCheckUtils.validateExistingRecordForApproval(base.getFlowStatus());
            edit(base, upsertVo, true, false);
        }

        //提交审核
        processOperation.createProcess(getPcsSubmitParam(baseVo, base))
                .addTrigger(PcsHiTriggerEnum.AGREE, this::approvalPass)
                .addTrigger(PcsHiTriggerEnum.REJECT, this::approvalReject)
                .addTrigger(PcsHiTriggerEnum.RETURN, this::approvalReturn)
                .setStateColumn(PerfSchemeBase::getFlowStatus)
                .start();
        return BaseResult.ofSuccess();
    }

    private PcsBizEventResult approvalPass(Long formId) {
        // 更改状态
        update(new LambdaUpdateWrapper<PerfSchemeBase>()
                .set(PerfSchemeBase::getUpdateTime, new Date())
                .set(PerfSchemeBase::getFlowStatus, PcsFlowStateEnum.AGREED.getCode())
                .eq(PerfSchemeBase::getId, formId));
        return PcsBizEventResult.success();
    }

    private PcsBizEventResult approvalReject(Long formId) {
        update(new LambdaUpdateWrapper<PerfSchemeBase>()
                .set(PerfSchemeBase::getFlowStatus, PcsFlowStateEnum.REJECTED.getCode())
                .set(PerfSchemeBase::getUpdateTime, new Date())
                .eq(PerfSchemeBase::getId, formId));
        return PcsBizEventResult.success();
    }

    private PcsBizEventResult approvalReturn(Long formId) {
        update(new LambdaUpdateWrapper<PerfSchemeBase>()
                .set(PerfSchemeBase::getFlowStatus, PcsFlowStateEnum.RETURNED.getCode())
                .set(PerfSchemeBase::getUpdateTime, new Date())
                .eq(PerfSchemeBase::getId, formId));
        return PcsBizEventResult.success();
    }

    /**
     * 提交
     *
     * @param upsertVo 方案信息
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> submit(Long id, PerfSchemeUpsertVo upsertVo) {
        PerfSchemeBaseVo baseVo = upsertVo.getBaseVo();

        if (!PerfSchemeExamineTypeEnum.EMPLOYEE.getVal().equals(baseVo.getType())
            && CollUtil.isEmpty(upsertVo.getSelectPersonnel())) {
            throw new ServiceException(HrErrorCode.E72434);
        }

        baseVo.setStatus(BizOrderStatusEnum.COMPLETED.getValue());
        if (BizCommonCheckUtils.isNewOrder(id)) {
            // 新增方案直接提交
            newSchemeHandle(baseVo);
            id = add(upsertVo, true, true).getId();
        } else {
            // 旧数据提交
            PerfSchemeBase base = getEditableScheme(id, true);
            oldSchemeHandle(base, baseVo);
            edit(base, upsertVo, true, true);
        }

        // 校验提交时间是否晚于截止时间
        handlerLate(id);

        // 判断是否立即分发
        if (Boolean.TRUE.equals(baseVo.getIsImmediateDistribution())) {
            distribute(Collections.singleton(id));
        }
        return BaseResult.ofSuccess(id);
    }

    /**
     * 校验已有方案的提交审批状态。
     */
    private static void oldSchemeHandle(PerfSchemeBase base, PerfSchemeBaseVo baseVo) {
        // 校验是否开启审批流且已审批通过
        if (BizCommonCheckUtils.isEnableApproval(baseVo.getInstanceId())) {
            if (!PcsFlowStateEnum.AGREED.getCode().equals(base.getFlowStatus())) {
                throw new ServiceException(HrErrorCode.NO_SUBMISSION_ALLOWED_WITHOUT_APPROVAL);
            }
        } else {
            // 没有开启审批流，提交变更审批状态
            baseVo.setFlowStatus(PcsFlowStateEnum.EMPTY.getCode());
        }
    }

    /**
     * 校验新增方案是否允许直接提交。
     */
    private static void newSchemeHandle(PerfSchemeBaseVo baseVo) {
        // 校验是否开启审批
        if (BizCommonCheckUtils.isEnableApproval(baseVo.getInstanceId())) {
            throw new ServiceException(HrErrorCode.NO_SUBMISSION_ALLOWED_WITHOUT_APPROVAL);
        }
        baseVo.setFlowStatus(PcsFlowStateEnum.EMPTY.getCode());
    }

    /**
     * 评估日期已到时随提交立即下发。
     */
    private static void checkEvaluateTime(PerfSchemeBaseVo baseVo) {
        LocalDate evaluateTime = PerfSchemeEvaluationDate.toLocalDate(baseVo.getEvaluateTime());
        boolean due = !evaluateTime.isAfter(PerfSchemeEvaluationDate.today());
        baseVo.setIsImmediateDistribution(due);
        baseVo.setDistribute(due);
    }

    /**
     * 取消审核
     *
     * @param id 方案id
     * @return 是否成功
     */
    public BaseResult<Object> cancelApproval(Long id) {
        PerfSchemeBase base = getById(id);
        if (ObjectUtil.isNull(base)) {
            return BaseResult.ofFail(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }

        // 修改审批状态为已取消
        update(new LambdaUpdateWrapper<PerfSchemeBase>()
                .set(PerfSchemeBase::getFlowStatus, PcsFlowStateEnum.NONE_COMMIT.getCode())
                .eq(PerfSchemeBase::getId, id));
        return processOperation.cancel(id);
    }

    /**
     * 分页查看被考核人
     *
     * @param reqVo 查询参数实体类
     * @return 分页列表数据
     */
    public BaseResult<Page<PerfSchemeExamCandidatePageVo>> viewExamCandidate(Long id, PerfSchemeReqVo reqVo) {
        Page<PerfSchemeExamCandidatePageVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        page = examCandidateService.getBaseMapper().listBySchemeId(page, id, reqVo);
        return BaseResult.ofSuccess(page);
    }

    /**
     * 考核项目下拉数据
     *
     * @param reqVo 分页参数
     * @return 考核项目下拉数据
     */
    public BaseResult<Page<PerfSchemeItemRespVo>> itemDownList(PerfSchemeDownListReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<Long> userIds = reqVo.getUserIds();
        if (CollUtil.isEmpty(userIds)) {
            userIds = Collections.singletonList(user.getUserId());
            reqVo.setUserIds(userIds);
        }
        indicatorAuth(reqVo, userIds);
        reqVo.setCreateBy(user.getUserId());
        // 当前操作人的权限
        PermissionParamVo paramVo = new PermissionParamVo();
        Set<Long> currentUserAuthScopeUserIds = roleDataPermissionService.getCurrentUserAuthScopeUserIds(user);
        reqVo.setCurrentUserAuthScopeUserIds(currentUserAuthScopeUserIds);
        reqVo.setCurrentUserId(user.getUserId());
        // 查询数据
        Page<PerfSchemeItemRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<PerfSchemeItemRespVo> iPage = baseMapper.pullDownItemList(page, reqVo, paramVo);
        return BaseResult.ofSuccess(iPage);
    }

    private void indicatorAuth(PerfSchemeDownListReqVo reqVo, List<Long> userIds) {
        if (!sysUserRoleService.isGeneralManager(userIds)) {
            // 获取被考核人的部门
            List<Long> deptIds = deptService.getAffiliationDeptIdsByUserIds(userIds);
            // 获取被考核人的岗位
            List<Long> postIds = sysPostService.getPostIdByUserIds(userIds);
            Set<Long> authIds = Sets.newHashSet(deptIds);
            authIds.addAll(postIds);
            reqVo.setAuthIds(authIds);
        }
    }

    /**
     * 分发
     */
    @Transactional(rollbackFor = Exception.class)
    public void distribute(Set<Long> schemeIds) {
        // 分发后续业务逻辑
        try {
            perfEvaluationStartService.evaluate(schemeIds);
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            log.error("方案下发评估异常：{}", e.getMessage(), e);
            throw new ServiceException(e);
        }
    }

    /**
     * 更新方案为已分发
     *
     * @param schemeIds 方案id集合
     */
    public void updateDistributeStatus(Set<Long> schemeIds) {
        // 分发时间到变更方案状态为已完成
        baseMapper.updateDistributeStatus(schemeIds);
    }

    /**
     * 获取分发数据
     *
     * @return 方案集合
     */
    public List<PerfSchemeBase> getDistributeData() {
        return baseMapper.getDistributeData();
    }

    /**
     * 根据id获取考核方案信息(去掉获取登录用户的信息)
     *
     * @param schemeIds 考核方案id集合
     * @return 考核方案信息集合
     */
    public List<PerfSchemeBase> selectByIdsIgnoreUser(Set<Long> schemeIds) {
        if (CollUtil.isEmpty(schemeIds)) {
            return Lists.newArrayList();
        }
        return baseMapper.selectBaseByIds(schemeIds);
    }

    public BaseResult<Boolean> checkInvalid(Long id) {
        PerfSchemeBase base = getById(id);
        if (Objects.isNull(base)) {
            return BaseResult.ofSuccessWithErrorCodeI18nKey(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }
        if (PcsFlowStateEnum.PENDING.getCode().equals(base.getFlowStatus())) {
            return BaseResult.ofSuccessWithErrorCodeI18nKey(HrErrorCode.E72435);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        SysUser leader = userQueryService.getUserImmediateLeader(base.getCreateBy(), base.getOrgId());
        if (!user.getUserId().equals(base.getCreateBy())
            && (Objects.isNull(leader) || !user.getUserId().equals(leader.getUserId()))) {
            return BaseResult.ofSuccessWithErrorCodeI18nKey(HrErrorCode.E72436);
        }
        return BaseResult.ofSuccess(200, null, Boolean.TRUE);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> invalid(Long id) {
        PerfSchemeBase base = getById(id);
        if (Objects.isNull(base)) {
            return BaseResult.ofFail(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }
        if (PcsFlowStateEnum.PENDING.getCode().equals(base.getFlowStatus())) {
            throw new ServiceException(HrErrorCode.E72435);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        SysUser leader = userQueryService.getUserImmediateLeader(base.getCreateBy(), base.getOrgId());
        if (!user.getUserId().equals(base.getCreateBy())
            && (Objects.isNull(leader) || !user.getUserId().equals(leader.getUserId()))) {
            throw new ServiceException(HrErrorCode.E72436);
        }

        boolean isSuccess = update(new LambdaUpdateWrapper<PerfSchemeBase>()
                .set(PerfSchemeBase::getStatus, BizOrderStatusEnum.CANCELLED.getValue())
                .eq(PerfSchemeBase::getId, id));
        // 若已分发，则同步作废评估和复审
        if (isSuccess && BizOrderStatusEnum.COMPLETED.getValue().equals(base.getStatus())) {
            // 评估作废
            evaluationService.updateCancelDueToScheme(base);

            // 作废复审
            reviewService.update(new LambdaUpdateWrapper<PerfReviewBase>()
                    .set(PerfReviewBase::getStatus, PerfReviewStatusEnum.CONFIRMED.getVal())
                    .eq(PerfReviewBase::getSchemeId, id));
        }
        return BaseResult.ofSuccess();
    }

    public BaseResult<Page<PerfSchemeItemRespVo>> kpiDownList(PerfSchemeDownListReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<Long> userIds = reqVo.getUserIds();
        if (CollUtil.isEmpty(userIds)) {
            userIds = Collections.singletonList(user.getUserId());
        }
        // 校验被考核人是否有总经理角色权限
        indicatorAuth(reqVo, userIds);
        // 如果是空 则代表包含全部数据权限 不为空，说明只能查看自己创建的+考核对象为当前登录的部门（子部门）+岗位范围内的指标
        if (CollUtil.isNotEmpty(reqVo.getAuthIds())) {
            reqVo.setCreateBy(user.getUserId());
        }
        Page<PerfSchemeItemRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        Page<PerfSchemeItemRespVo> result = baseMapper.kpiDownList(page, reqVo);
        if (CollUtil.isNotEmpty(result.getRecords())) {
            List<PerfSchemeItemRespVo> records = result.getRecords();
            List<Long> itemIds = records.stream().map(PerfSchemeItemRespVo::getId).toList();
            List<PerfIndicatorAppraisalCriteria> perfIndicatorAppraisalCriteria =
                    indicatorAppraisalCriteriaService.selectByIndicatorId(itemIds);
            Map<Long, List<PerfIndicatorAppraisalCriteria>> resultMap = perfIndicatorAppraisalCriteria.stream()
                    .collect(Collectors.groupingBy(PerfIndicatorAppraisalCriteria::getIndicatorId));
            records.forEach(i -> i.setDescription(resultMap.get(i.getId())));
        }

        return BaseResult.ofSuccess(result);
    }

    public BaseResult<Page<CoTaskManagePageRespVo>> taskDownList(CoTaskManagePageReqVo reqVo) {
        return BaseResult.ofSuccess(coTaskManageService.getCoTaskManagePageRespVoPage(reqVo));
    }

    public BaseResult<Page<CoPlanManagePageRespVo>> planDownList(CoPlanManagePageReqVo reqVo) {
        Page<CoPlanManagePageRespVo> iPage = coPlanManageService.planDownList(reqVo);
        return BaseResult.ofSuccess(iPage);
    }

    public BaseResult<List<PerfIndicatorCategory>> categoryFunnel(PerfSchemeDownListReqVo reqVo) {
//        if (CollUtil.isEmpty(reqVo.getUserIds())) {
//            return BaseResult.ofSuccess();
//        }
//        List<Long> deptIds = deptService.getAffiliationDeptIdsByUserIds(reqVo.getUserIds());
//        List<Long> authUserIds = deptService.getUserIdsByDeptIds(deptIds);
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        List<PerfIndicatorCategory> result = baseMapper.categoryFunnel(Lists.newArrayList(), reqVo);
        return BaseResult.ofSuccess(result);
    }

    @Deprecated
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> processHistoricalData() {
//        baseMapper.updateAllHistorical();
        // 将所有数据的考核周期进行格式化
        List<PerfSchemeBase> schemeBases = baseMapper.getAll();
        schemeBases.forEach(i -> {
            // 格式化考核周期
            formatCycleTime(i);
            // 将所有旧数据的考核类型变更为员工考核 3
            i.setType(PerfSchemeExamineTypeEnum.EMPLOYEE.getVal());
            // 将所有数据设置为已完成状态
            i.setStatus(BizOrderStatusEnum.COMPLETED.getValue());
        });
        updateBatchById(schemeBases);
        return BaseResult.ofSuccess();
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> processHistoricalDataTwo() {
        // 需要新增的数据集合
        List<PerfSchemeExamCandidate> deptExamCandidateList = new ArrayList<>();

        // 查询全部历史数据
        List<PerfSchemeBase> all = baseMapper.getAll();

        // 部门考核数据
        List<Long> deptExamineSchemeIds = all.stream()
                .filter(i -> PerfSchemeExamineTypeEnum.DEPT.getVal().equals(i.getType()))
                .map(PerfSchemeBase::getId).distinct().toList();
        // 获取部门考核的所有部门信息
        List<PerfSchemeExamCandidate> deptExamCandidates = examCandidateService.listBySchemeIds(deptExamineSchemeIds);
        if (CollUtil.isNotEmpty(deptExamCandidates)) {
            Map<Long, List<PerfSchemeExamCandidate>> deptExamCandidatesMap = deptExamCandidates.stream().collect(Collectors.groupingBy(PerfSchemeExamCandidate::getSchemeId));
            deptExamCandidatesMap.forEach((k, v) -> {
                List<Long> deptIds = v.stream().map(PerfSchemeExamCandidate::getDeptId).filter(Objects::nonNull).distinct().toList();
                // 查询对应部门负责人
                BaseResult<List<PerfSchemeExamCandidate>> deptHead = deptService.getDeptHead(deptIds);
                List<PerfSchemeExamCandidate> data = deptHead.getData();
                if (CollUtil.isNotEmpty(data)) {
                    List<PerfSchemeExamCandidate> deptHeader = data.stream().filter(Objects::nonNull).toList();
                    deptHeader.forEach(i -> {
                        PerfSchemeExamCandidate i1 = new PerfSchemeExamCandidate();
                        BeanUtils.copyProperties(i, i1);
                        i1.setId(IdWorker.getId());
                        i1.setSchemeId(k);
                        deptExamCandidateList.add(i1);
                    });
                }
            });
        }

        if (CollUtil.isNotEmpty(deptExamCandidates)) {
            examCandidateService.saveBatch(deptExamCandidateList);
        }

        // 需要新增的数据集合
        List<PerfSchemeExamCandidate> postExamCandidateList = new ArrayList<>();
        // 岗位考核数据
        List<Long> postExamineIds = all.stream()
                .filter(i -> PerfSchemeExamineTypeEnum.POST.getVal().equals(i.getType()))
                .map(PerfSchemeBase::getId).toList();
        // 获取岗位考核的所有岗位信息
        List<PerfSchemeExamCandidate> postExamCandidates = examCandidateService.listBySchemeIds(postExamineIds);
        if (CollUtil.isNotEmpty(postExamCandidates)) {
            Map<Long, List<PerfSchemeExamCandidate>> postExamCandidatesMap = postExamCandidates.stream().collect(Collectors.groupingBy(PerfSchemeExamCandidate::getSchemeId));
            postExamCandidatesMap.forEach((k, v) -> {
                List<Long> postIds = v.stream().map(PerfSchemeExamCandidate::getPostId).filter(Objects::nonNull).distinct().toList();
                // 查询对应岗位下所有员工信息
                List<PerfSchemeExamCandidate> postUser = sysPostService.getAllEmployeeByPostIds(postIds);
                if (CollUtil.isNotEmpty(postUser)) {
                    postUser.forEach(i -> {
                        PerfSchemeExamCandidate i1 = new PerfSchemeExamCandidate();
                        BeanUtils.copyProperties(i, i1);
                        i1.setId(IdWorker.getId());
                        i1.setSchemeId(k);
                        postExamCandidateList.add(i1);
                    });
                }
            });
        }

        if (CollUtil.isNotEmpty(postExamCandidateList)) {
            examCandidateService.saveBatch(postExamCandidateList);
        }

        return BaseResult.ofSuccess();
    }

    /**
     * 更新未下发的方案评估时间
     *
     * @param orgId 当前组织id
     * @param day   更改的天数
     */
    public void setEvaluateTime(Long orgId, Integer day) {
        if (!isValidEvaluationPeriod(day)) {
            throw new ServiceException(HrErrorCode.HR_PERF_SETTING_SET_FIRST);
        }
        List<PerfSchemeBase> schemeBaseList = baseMapper.selectUndistributedScheme(orgId);
        LocalDate today = PerfSchemeEvaluationDate.today();
        Set<Long> schemeIds = Sets.newHashSet();
        for (PerfSchemeBase scheme : schemeBaseList) {
            PerfSchemeCycleTypeEnum cycleType = PerfSchemeCycleTypeEnum.fromValue(scheme.getCycleType());
            LocalDate cycleTime = PerfSchemeEvaluationDate.toLocalDate(scheme.getCycleTime());
            if (cycleType == null || cycleTime == null || scheme.getEvaluateTime() == null) {
                continue;
            }

            // 由原考核周期重新定位评估月份，避免历史顺延日期影响本次计算。
            LocalDate evaluateTime = PerfSchemeEvaluationDate.calculate(cycleType, cycleTime, day);
            boolean updated = update(new LambdaUpdateWrapper<PerfSchemeBase>()
                    .set(PerfSchemeBase::getEvaluateTime, PerfSchemeEvaluationDate.toDate(evaluateTime))
                    .set(PerfSchemeBase::getEvaluationPeriod, day)
                    .eq(PerfSchemeBase::getId, scheme.getId())
                    .eq(PerfSchemeBase::getOrgId, orgId)
                    .eq(PerfSchemeBase::getDistribute, false));
            if (updated && !evaluateTime.isAfter(today) && Objects.equals(scheme.getStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
                schemeIds.add(scheme.getId());
            }
        }
        // 方案数据下发
        distribute(schemeIds);
    }

    /**
     * 因绩效评估作废方案的操作
     *
     * @param schemeIdCancelList 方案作废
     */
    public void updateCancelDueToEvaluation(List<Long> schemeIdCancelList) {
        if (CollUtil.isEmpty(schemeIdCancelList)) {
            return;
        }
        List<PerfSchemeBase> perfSchemeBases = listByIds(schemeIdCancelList);
        if (CollUtil.isEmpty(perfSchemeBases)) {
            return;
        }

        // 方案作废
        SecurityUserInfo user = SecurityUtil.getUser();
        LambdaUpdateWrapper<PerfSchemeBase> updateWrapper = new LambdaUpdateWrapper<PerfSchemeBase>()
                .set(PerfSchemeBase::getStatus, BizOrderStatusEnum.CANCELLED.getValue())
                .set(PerfSchemeBase::getUpdateBy, user.getUserId())
                .set(PerfSchemeBase::getUpdateTime, new Date())
                .in(PerfSchemeBase::getId, schemeIdCancelList);
        update(updateWrapper);

        // 发送考核方案作废消息
        for (PerfSchemeBase perfSchemeBase : perfSchemeBases) {
            Object[] contentParams = {perfSchemeBase.getCode()};
            MessagePushParam pushParam = new MessagePushParam(Collections.singleton(perfSchemeBase.getCreateBy()),
                    perfSchemeBase.getTenantId(), perfSchemeBase.getOrgId());
            pushParam.setBodyParam(new MessageBodyParam(contentParams));
            pushParam.setMessageJumpParamVos(pushParam.addMessageJump(perfSchemeBase.getId(),
                    BizSourceBillTypeEnum.PERF_SCHEME, perfSchemeBase.getCode(), perfSchemeBase.getCreateBy()));
            MessagePushUtil.asyncPushMessage(MessageKeyEnum.PERF_SCHEME_CANCEL_MSG, pushParam);
        }

    }

    /**
     * 获取提交参数
     *
     * @param baseVo 方案信息
     * @param base
     * @return 提交参数
     */
    private PcsSubmitParam getPcsSubmitParam(PerfSchemeBaseVo baseVo, PerfSchemeBase base) {
        PcsSubmitParam p = new PcsSubmitParam();
        p.setModelId(baseVo.getInstanceId());
        p.setFormId(base.getId());
        p.setFormCode(base.getCode());
        p.setPreparedBy(base.getCreateBy());
        p.setPreparedName(base.getCreateName());
        p.setBillType(BizSourceBillTypeEnum.PERF_SCHEME.getValue());
        p.setBizFormData(base);
        return p;
    }

    public BaseResult<Object> schemeSettingVerify(PerfSchemeUpsertVo upsertVo) {
        log.info("schemeSettingVerify 1191");
        // 获取系统设置
        PerfExaminationRuleData examination = examinationRuleService.getRule();
        if (Objects.isNull(examination)) {
            return BaseResult.ofFail(HrErrorCode.E72437);
        }
        log.info("schemeSettingVerify 1197");
        Boolean allowObjectMultipleOption = examination.getScheme().getAllowObjectMultipleOption();

        if (Objects.isNull(allowObjectMultipleOption)) {
            allowObjectMultipleOption = Boolean.FALSE;
        }
        log.info("schemeSettingVerify 1203");
        if (allowObjectMultipleOption) {
            return BaseResult.ofSuccess(Boolean.TRUE);
        }
        log.info("schemeSettingVerify 1207");

        PerfSchemeBaseVo baseVo = upsertVo.getBaseVo();
        if (Objects.isNull(baseVo)) {
            return BaseResult.ofFail(HrErrorCode.E72438);
        }
        log.info("schemeSettingVerify 1213");
        List<PerfSchemeExamCandidate> addExamCandidates;

        if (PerfSchemeExamineTypeEnum.EMPLOYEE.getVal().equals(baseVo.getType())) {
            addExamCandidates = upsertVo.getExamCandidates();
        } else {
            addExamCandidates = upsertVo.getSelectPersonnel();
        }
        log.info("schemeSettingVerify 1221");
        List<Long> userIds = addExamCandidates.stream().map(PerfSchemeExamCandidate::getUserId).toList();
        if (CollUtil.isEmpty(userIds)) {
            return BaseResult.ofFail(HrErrorCode.E72434);
        }
        log.info("schemeSettingVerify 1226");

        Integer cycleType = baseVo.getCycleType();
        if (Objects.isNull(cycleType)) {
            return BaseResult.ofFail(HrErrorCode.E72440);
        }

        log.info("schemeSettingVerify 1233");
        Date cycleTime = baseVo.getCycleTime();
        if (Objects.isNull(cycleTime)) {
            return BaseResult.ofFail(HrErrorCode.E72440);
        }

        log.info("schemeSettingVerify 1238");
        SecurityUserInfo user = SecurityUtil.getUser();
        // 查询在当前考核周期内是否有数据
        List<SchemeCyclePersonnelInfo> cyclePersonnelInfo = baseMapper.schemeSettingVerify(cycleType, cycleTime, userIds, user.getOrgId());
        if (CollUtil.isNotEmpty(cyclePersonnelInfo)) {
            log.info("schemeSettingVerify 1245");
            List<String> userNames = cyclePersonnelInfo.stream().map(SchemeCyclePersonnelInfo::getUserName).distinct().toList();
//            I18nParam i18nParam = HrI18nParamUtil.getSchemeAssessorsPrompt(String.join("、", userNames), cyclePersonnelInfo.get(0).getCycleTime());
//            String prompt = i18nConverter.convert(i18nParam, UserLocaleContextHolder.getLocale().getLanguage());
            BaseResult<Object> result = BaseResult.ofSuccessWithErrorCodeI18nKey(HrErrorCode.E72465, false);
            result.setArgs(userNames, cyclePersonnelInfo.get(0).getCycleTimeStr());
            log.info("schemeSettingVerify 1251");
            return result;
        }
        log.info("schemeSettingVerify 1253");
        return BaseResult.ofSuccess();
    }

    /**
     * 未下发方案手动下发
     *
     * @return 响应结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> manualIssue() {
        log.info("手动下发未下发的考核方案");
        // 获取所有待分发的方案
        List<PerfSchemeBase> schemeBases = getDistributeData();
        // 筛选出今天需要分发的方案
        LocalDate now = LocalDate.now();
        Set<Long> schemeIds = schemeBases.stream()
                .filter(i -> Objects.nonNull(i.getEvaluateTime()) && !i.getEvaluateTime().toInstant().atZone(ZoneId.systemDefault()).toLocalDate().isAfter(now))
                .map(PerfSchemeBase::getId).collect(Collectors.toSet());
        log.info("今天要分发的方案id：{}", schemeIds);
        if (CollUtil.isNotEmpty(schemeIds)) {
            distribute(schemeIds);
        }
        // 评估人逾期处理
        log.info("手动下发【绩效-考核方案】评估人逾期处理 start ");
        evaluationService.overdueProcessing();
        log.info("手动下发【绩效-考核方案】评估人逾期处理 end ");
        return BaseResult.ofSuccess();
    }

    public BaseResult<SysDeptFindUserAndPostVo> getDeptFindUser() {
        SysDeptFindUserAndPostVo result = new SysDeptFindUserAndPostVo();
        //查询当前租户下未删除未停用的部门
        result.setDept(sysDeptService.list(new LambdaQueryWrapper<SysDept>()
                .eq(SysDept::getOrgId, SecurityUtil.getUser().getOrgId())));
        //查询当前租户下用户加部门信息
        List<SysUserDeptDataVo> userDeptData = sysDeptService.listUserByOrgIdForHr(SecurityUtil.getUser().getOrgId());
        result.setUserDept(userDeptData);
        //查询当前租户下岗位加部门信息
        List<SysPostDeptDataVo> postList = sysDeptService.getBaseMapper().listPostByOrgId(SecurityUtil.getUser().getOrgId());
        result.setPostDept(postList);

        // 查询当前租户下已删除的部门（前端回显使用）
        result.setDeletedDept(sysDeptService.selectDeletedDept(SecurityUtil.getUser().getOrgId()));
        // 查询当前租户下已删除的岗位（前端回显使用）
        List<SysPostDeptDataVo> deteledPostList = sysDeptService.getBaseMapper().deletedListPostByOrgId(SecurityUtil.getUser().getOrgId());
        result.setDeletedPostDept(deteledPostList);

        return BaseResult.ofSuccess(result);
    }

    /**
     * 校验提交啥时间是否晚于截止时间
     *
     * @param schemeId
     */
    private void handlerLate(Long schemeId) {
        PerfExaminationRuleData rule = examinationRuleService.getRule();
        PerfExaminationRuleSchemeVo perfExaminationRuleSchemeVo = Optional.ofNullable(rule)
                .map(PerfExaminationRuleData::getScheme)
                .orElse(null);
        if (Objects.isNull(perfExaminationRuleSchemeVo) || BooleanUtil.isFalse(perfExaminationRuleSchemeVo.getIsOpenDeadline())
                || Objects.isNull(perfExaminationRuleSchemeVo.getDeadline()) || Objects.isNull(perfExaminationRuleSchemeVo.getDeadlineDeductionScore())) {
            return;
        }

        PerfSchemeBase schemeBase = getById(schemeId);
        // 截止日 = 考核周期起始月第 deadline 号的 23:59:59
        Date deadlineDate = DateUtil.endOfDay(DateUtil.offsetDay(DateUtil.beginOfMonth(getCycleStartDate(schemeBase)),
                perfExaminationRuleSchemeVo.getDeadline() - 1));
        if (Objects.nonNull(deadlineDate) && deadlineDate.before(new Date())) {
            schemeBase.setLate(true);
            LambdaUpdateWrapper<PerfSchemeBase> updateWrapper = new LambdaUpdateWrapper<PerfSchemeBase>()
                    .set(PerfSchemeBase::getLate, true)
                    .set(PerfSchemeBase::getDeductionScore, perfExaminationRuleSchemeVo.getDeadlineDeductionScore())
                    .eq(PerfSchemeBase::getId, schemeId);
            update(updateWrapper);
        }
    }

    /**
     * 取考核周期起始日：季度方案的 cycle_time 固定存为当年 1 月 1 日，季度信息只体现在 cycle_type 上，
     * 需按 cycle_type 换算到实际季度首月的 1 号（第一季度→1月、第二季度→4月、第三季度→7月、第四季度→10月）；
     * 月度、年度的 cycle_time 即周期起始日，直接使用。
     */
    private static Date getCycleStartDate(PerfSchemeBase schemeBase) {
        Integer cycleType = schemeBase.getCycleType();
        Date cycleTime = schemeBase.getCycleTime();
        if (Objects.nonNull(cycleType)
                && cycleType >= PerfSchemeCycleTypeEnum.FIRST_QUARTER.getVal()
                && cycleType <= PerfSchemeCycleTypeEnum.FOURTH_QUARTER.getVal()) {
            return DateUtil.offsetMonth(DateUtil.beginOfYear(cycleTime), (cycleType - 1) * 3);
        }
        return cycleTime;
    }
}
