package com.huake.erp.hr.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.CharsetUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.ObjectUtil;
import com.alibaba.excel.EasyExcelFactory;
import com.alibaba.excel.ExcelWriter;
import com.alibaba.excel.support.ExcelTypeEnum;
import com.alibaba.excel.write.metadata.style.WriteCellStyle;
import com.alibaba.excel.write.style.HorizontalCellStyleStrategy;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.StringPool;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.bp.util.BpDynamicCheckUtil;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.DateFormatUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.PerfEvaluationMapper;
import com.huake.erp.hr.entity.PerfEvaluation;
import com.huake.erp.hr.entity.PerfEvaluatorObvious;
import com.huake.erp.hr.entity.PerfEvaluatorObviousRule;
import com.huake.erp.hr.entity.PerfExaminationRuleSnapshot;
import com.huake.erp.hr.entity.scheme.PerfSchemeBase;
import com.huake.erp.hr.entity.scheme.PerfSchemeContent;
import com.huake.erp.hr.enums.EvaluationStatusEnum;
import com.huake.erp.hr.enums.PerfEvaluatorObviousLevelEnum;
import com.huake.erp.hr.enums.PerfScoreSettingPersonTypeEnum;
import com.huake.erp.hr.service.scheme.PerfSchemeContentService;
import com.huake.erp.hr.service.scheme.PerfSchemeService;
import com.huake.erp.hr.vo.req.PerfEvaluationBatchVo;
import com.huake.erp.hr.vo.req.PerfEvaluationPageSelVo;
import com.huake.erp.hr.vo.req.rule.PerfAssessmentLevelVo;
import com.huake.erp.hr.vo.req.rule.PerfExaminationRuleData;
import com.huake.erp.hr.vo.req.rule.PerfScoreVo;
import com.huake.erp.hr.vo.resp.EvaluatorShowScoreVo;
import com.huake.erp.hr.vo.resp.NextAppraiserRespVo;
import com.huake.erp.hr.vo.resp.PerfEvaluationDetailRespVo;
import com.huake.erp.hr.vo.resp.PerfEvaluationExportVo;
import com.huake.erp.hr.vo.resp.PerfEvaluationPageRespVo;
import com.huake.erp.hr.vo.resp.PerfEvaluationStatusCountRespVo;
import com.huake.erp.hr.vo.resp.PerfEvaluatorObviousRespVo;
import com.huake.erp.hr.vo.resp.PerfEvaluatorObviousScoreDetailRespVo;
import com.huake.erp.hr.vo.resp.PerfEvaluatorPrivilegedScoreDetailRespVo;
import com.huake.erp.hr.vo.resp.PerfWorkTodoRespVo;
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
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.system.util.RequestNullCommonUtil;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.user.util.ExcelUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.time.DateUtils;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.springframework.beans.BeanUtils;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 绩效被考核人信息表 服务实现类
 *
 * @author heyangyang
 * @since 2024-08-20
 */
@Service
@Slf4j
public class PerfEvaluationService extends ServiceImpl<PerfEvaluationMapper, PerfEvaluation> implements IService<PerfEvaluation> {

    @Resource
    private PerfEvaluatorObviousScoreService perfEvaluatorObviousScoreService;
    @Resource
    private PerfEvaluatorPrivilegedScoreService perfEvaluatorPrivilegedScoreService;
    @Resource
    private PerfEvaluatorObviousService perfEvaluatorObviousService;
    @Resource
    private PerfExaminationRuleSnapshotService ruleSnapshotService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private PerfSchemeService perfSchemeService;
    @Resource
    private PerfSchemeContentService perfSchemeContentService;
    @Resource
    private PerfEvaluatorObviousRuleService perfEvaluatorObviousRuleService;
    @Resource
    private BpDynamicCheckUtil dynamicCheckUtil;
    @Resource
    private PerfEvaluationStartService perfEvaluationStartService;
    @Resource
    private PerfEvaluatorTransferUserService perfEvaluatorTransferUserService;
    @Resource
    private PerfEvaluatorPrivilegedPersonService perfEvaluatorPrivilegedPersonService;
    @Resource
    private PerfEvaluationCheckService perfEvaluationCheckService;
    @Resource
    private I18nConverter i18nConverter;

    /**
     * 判断方案已分发的数量
     *
     * @param schemeIds 方案id集合
     * @return 已分发的数量
     */
    public List<Long> countBySchemeIds(Set<Long> schemeIds) {
        if (CollUtil.isEmpty(schemeIds)) {
            return Lists.newArrayList();
        }
        return baseMapper.selectBySchemeIdsIgnoreUser(schemeIds);
    }

    /**
     * 分页获取绩效被考核人信息
     *
     * @param perfEvaluationPageSelVo 查询条件
     * @return 分页结果
     */
    public BaseResult<Page<PerfEvaluationPageRespVo>> page(PerfEvaluationPageSelVo perfEvaluationPageSelVo) {
        Page<PerfEvaluationPageRespVo> page = new Page<>(perfEvaluationPageSelVo.getPageNum(), perfEvaluationPageSelVo.getPageSize());
        setParam(perfEvaluationPageSelVo);
        Page<PerfEvaluationPageRespVo> result;
        if (perfEvaluationPageSelVo.getType() == NumberConstants.ONE) {
            // 我的
            result = baseMapper.pageMy(page, perfEvaluationPageSelVo);
        } else if (perfEvaluationPageSelVo.getType() == NumberConstants.TWO) {
            // 待我评分的
            result = baseMapper.pageToBeEvaluated(page, perfEvaluationPageSelVo);
        } else {
            result = baseMapper.page(page, perfEvaluationPageSelVo);
        }
        // 全部绩效 带数据权限的
        setSubItem(result.getRecords());
        // 设置被考核人、评估人姓名
        setEvaluatingUserName(result.getRecords());
        return BaseResult.ofSuccess(result);
    }


    /**
     * 状态分组
     *
     * @param perfEvaluationPageSelVo 查询条件
     * @return 状态分组
     */
    public BaseResult<List<PerfEvaluationStatusCountRespVo>> countByStatus(PerfEvaluationPageSelVo perfEvaluationPageSelVo) {
        perfEvaluationPageSelVo.setOrgId(SecurityUtil.getUser().getOrgId());
        List<PerfEvaluationStatusCountRespVo> result = baseMapper.countByStatus(perfEvaluationPageSelVo);
        for (EvaluationStatusEnum value : EvaluationStatusEnum.values()) {
            if (result.stream().noneMatch(r -> Objects.equals(r.getEvaluationStatus(), value.getValue()))) {
                result.add(new PerfEvaluationStatusCountRespVo(value.getValue(), NumberConstants.ZERO));
            }
        }
        result.sort(Comparator.comparing(PerfEvaluationStatusCountRespVo::getEvaluationStatus));
        return BaseResult.ofSuccess(result);
    }

    /**
     * 评估确认
     *
     * @param evaluationBatchVo 批量确认
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> confirm(PerfEvaluationBatchVo evaluationBatchVo) {
        ErrorCodeModel errorCodeModel = perfEvaluationCheckService.confirmCheckBase(evaluationBatchVo);
        if (Objects.nonNull(errorCodeModel)) {
            return BaseResult.ofFail(errorCodeModel);
        }
        // 更新状态
        PerfEvaluation evaluation = new PerfEvaluation();
        evaluation.setUpdateTime(new Date());
        evaluation.setUpdateBy(SecurityUtil.getUser().getUserId());
        evaluation.setEvaluationStatus(EvaluationStatusEnum.CONFIRMED.getValue());
        baseMapper.updateByEvaluationBatch(evaluation, evaluationBatchVo.getEvaluationIds());
        return BaseResult.ofSuccess();
    }

    /**
     * 归档
     *
     * @param evaluationBatchVo 批量归档
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> archive(PerfEvaluationBatchVo evaluationBatchVo) {
        ErrorCodeModel errorCodeModel = perfEvaluationCheckService.archiveCheckBase(evaluationBatchVo);
        if (Objects.nonNull(errorCodeModel)) {
            return BaseResult.ofFail(errorCodeModel);
        }
        // 更新状态
        PerfEvaluation evaluation = new PerfEvaluation();
        evaluation.setUpdateTime(new Date());
        evaluation.setUpdateBy(SecurityUtil.getUser().getUserId());
        evaluation.setEvaluationStatus(EvaluationStatusEnum.ARCHIVED.getValue());
        baseMapper.updateByEvaluationBatch(evaluation, evaluationBatchVo.getEvaluationIds());
        return BaseResult.ofSuccess();
    }

    /**
     * 删除 已作废的只有特权人可以删除评估
     *
     * @param evaluationBatchVo 批量删除
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> del(PerfEvaluationBatchVo evaluationBatchVo) {
        ErrorCodeModel errorCodeModel = perfEvaluationCheckService.delCheckBase(evaluationBatchVo);
        if (Objects.nonNull(errorCodeModel)) {
            return BaseResult.ofFail(errorCodeModel);
        }
        this.removeBatchByIds(evaluationBatchVo.getEvaluationIds());
        return BaseResult.ofSuccess();
    }

    /**
     * 工作台数据获取
     *
     * @return 待办工作
     */
    public BaseResult<PerfWorkTodoRespVo> getWork() {
        SecurityUserInfo user = SecurityUtil.getUser();
        PerfWorkTodoRespVo respVo = baseMapper.selectPerfWorkTodoResp(user.getUserId(), user.getOrgId());
        if (Objects.isNull(respVo)) {
            respVo = new PerfWorkTodoRespVo();
        }
        PerfEvaluationPageSelVo perfEvaluationPageSelVo = new PerfEvaluationPageSelVo();
        perfEvaluationPageSelVo.setOrgId(user.getOrgId());
        respVo.setAllPerf(baseMapper.countAllPerf(perfEvaluationPageSelVo));
        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 节点评分完成后数据调整
     *
     * @param evaluation 考核方案信息
     * @param snapshot   快照信息
     */
    public void scoreComplete(PerfEvaluation evaluation, PerfExaminationRuleSnapshot snapshot) {
        // 设置总分
        BigDecimal score = calculateTotalScore(evaluation.getEvaluationId());
        evaluation.setBasicScore(score);
        BigDecimal obviousScore = calculateObviousScore(evaluation.getEvaluationId());
        BigDecimal examineScore = score.add(obviousScore);
        evaluation.setExamineScore(examineScore);
        setExamineLevelAndCoefficient(evaluation, snapshot, examineScore);
    }

    /**
     * 设置绩效评估考核系数和考核等级
     *
     * @param evaluation 绩效评估
     * @param snapshot   绩效评估快照
     * @param score      总分
     */
    public void setExamineLevelAndCoefficient(PerfEvaluation evaluation, PerfExaminationRuleSnapshot snapshot, BigDecimal score) {
        List<PerfAssessmentLevelVo> assessmentLevelList = snapshot.getRuleData().getAssessmentLevelList();
        evaluation.setExamineLevel(StringUtils.EMPTY);
        evaluation.setExamineCoefficient(null);
        for (PerfAssessmentLevelVo perfAssessmentLevelVo : assessmentLevelList) {
            if (score.compareTo(perfAssessmentLevelVo.getScoreRangeSmall()) >= 0 && score.compareTo(perfAssessmentLevelVo.getScoreRangeBig()) < 0) {
                // 设置考核等级
                evaluation.setExamineLevel(perfAssessmentLevelVo.getAssessmentLevelName());
                // 设置考核系数
                evaluation.setExamineCoefficient(perfAssessmentLevelVo.getAssessmentCoefficient());
            }
        }
        // 最后一级 判断的是 最终得分 >= 最小区间  && 最终得分 <= 最大区间
        if (StringUtils.isEmpty(evaluation.getExamineLevel())) {
            PerfAssessmentLevelVo perfAssessmentLevelVo = assessmentLevelList.get(assessmentLevelList.size() - 1);
            if (score.compareTo(perfAssessmentLevelVo.getScoreRangeSmall()) >= 0 && score.compareTo(perfAssessmentLevelVo.getScoreRangeBig()) <= 0) {
                // 设置考核等级
                evaluation.setExamineLevel(perfAssessmentLevelVo.getAssessmentLevelName());
                // 设置考核系数
                evaluation.setExamineCoefficient(perfAssessmentLevelVo.getAssessmentCoefficient());
            }

        }
    }

    /**
     * 评估人逾期处理
     */
    @Transactional(rollbackFor = Exception.class)
    public void overdueProcessing() {
        // 逾期人员处理
        overdueProcessingUser();

        // 逾期消息提醒
        evaluationListMessage();
    }

    /**
     * 评分记录获取
     *
     * @param evaluationId 评估方案id
     * @return 评分记录
     */
    public BaseResult<List<PerfEvaluatorObviousRespVo>> getEvaluationRecord(Long evaluationId) {
        PerfEvaluation evaluation = getById(evaluationId);
        if (Objects.isNull(evaluation)) {
            return BaseResult.ofSuccess(Lists.newArrayList());
        }

        List<PerfEvaluatorObvious> obviousList = perfEvaluatorObviousService.getEvaluatorObviousByEvaluationId(evaluationId);
        // 获取是否查看他人分数
        EvaluatorShowScoreVo scoreVo = getEvaluatorShowScoreVo(evaluation);

        List<PerfEvaluatorObviousRespVo> result = new ArrayList<>();
        for (PerfEvaluatorObvious perfEvaluatorObvious : obviousList) {
            PerfEvaluatorObviousRespVo respVo = new PerfEvaluatorObviousRespVo();
            result.add(respVo);
            BeanUtils.copyProperties(perfEvaluatorObvious, respVo);
            // 未评估 已逾期的直接忽略 不显示分数
            if (Objects.equals(respVo.getEvaluationStatus(), EvaluationStatusEnum.NOT_EVALUATED.getValue())
                    || Objects.equals(respVo.getEvaluationStatus(), EvaluationStatusEnum.OVERDUE.getValue())) {
                continue;
            }
            // 总经理可以查看所有的评分
            if (SecurityUtil.getUser().isOrgGeneralManager()) {
                respVo.setShowScore(true);
            } else if (Objects.equals(perfEvaluatorObvious.getLevel(), PerfEvaluatorObviousLevelEnum.OBVIOUS.getVal())) {
                // 自评分数都可以查看
                respVo.setShowScore(true);
            } else if (Boolean.TRUE.equals(scoreVo.getAllowViewScore()) || Objects.equals(perfEvaluatorObvious.getAppraiserId(), scoreVo.getUserId())) {
                // 允许查看分数 或者是本人审核的 可以查看分数
                respVo.setShowScore(true);
            } else {
                // 特权人也可以查看他人分数
                boolean judgePrivilegeUser = perfEvaluatorPrivilegedPersonService.judgePrivilegeUser();
                if (!judgePrivilegeUser) {
                    judgePrivilegeUser = perfEvaluatorPrivilegedPersonService.judgePrivilegeUser(evaluationId, perfEvaluatorObvious.getAppraiserId());
                }
                if (judgePrivilegeUser) {
                    respVo.setShowScore(true);
                }
            }

        }
        // 获取特权用户评分
        return BaseResult.ofSuccess(result);
    }


    /**
     * 进入评估详情页提示接口
     *
     * @param evaluationId 绩效评估id
     * @return Object
     */
    public BaseResult<Object> entryDetailTip(Long evaluationId) {
        PerfEvaluation evaluation = getById(evaluationId);
        // 评估属于其它组织时按无数据处理
        if (Objects.isNull(evaluation) || !Objects.equals(evaluation.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(HrErrorCode.HR_PERF_EVALUATION_NOT_EXISTS);
        }

        SecurityUserInfo user = SecurityUtil.getUser();
        if (!Objects.equals(evaluation.getAppraiserId(), user.getUserId())) {
            // 判断当前登录用户是否为特权用户
            boolean isPrivilegeUser = perfEvaluatorPrivilegedPersonService.judgePrivilegeUser(evaluation.getEvaluationId(), user.getUserId());
            if (isPrivilegeUser && Objects.equals(evaluation.getEvaluationStatus(), EvaluationStatusEnum.EVALUATED.getValue())) {
                return BaseResult.ofSuccess();
            }
            return BaseResult.ofFail(HrErrorCode.HR_PERF_EVALUATION_NOT_AUTH);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 获取是否可以查看评分信息
     *
     * @param evaluation 考核方案信息
     * @return 是否可以查看评分信息
     */
    public EvaluatorShowScoreVo getEvaluatorShowScoreVo(PerfEvaluation evaluation) {
        EvaluatorShowScoreVo result = new EvaluatorShowScoreVo();
        // 获取快照信息
        PerfExaminationRuleSnapshot snapshot = ruleSnapshotService.getById(evaluation.getSnapshotId());
        List<PerfEvaluatorObvious> obviousList = perfEvaluatorObviousService.getEvaluatorObviousByEvaluationId(evaluation.getEvaluationId());
        // 判断当前人员是否是操作人
        SecurityUserInfo user = SecurityUtil.getUser();
        Boolean allowViewScore = true;
        Integer subscript = null;
        // 如果是执行中且是当前操作人
        if (Objects.equals(evaluation.getEvaluationStatus(), EvaluationStatusEnum.UNDER_EVALUATION.getValue())
                && Objects.equals(user.getUserId(), evaluation.getAppraiserId())) {
            subscript = obviousList.stream().filter(ob -> Objects.equals(ob.getObviousId(), evaluation.getObviousId()))
                    .map(PerfEvaluatorObvious::getSubscript).findFirst().orElse(null);
        }


        // 非当前操作人获取历史数据
        if (Objects.isNull(subscript)) {
            // 获取最先的绩效设置的是否可以查看他人信息
            subscript = obviousList.stream().filter(ob -> Objects.equals(ob.getAppraiserId(), user.getUserId()))
                    .map(PerfEvaluatorObvious::getSubscript).findFirst().orElse(null);
        }

        if (Objects.nonNull(subscript)) {
            allowViewScore = snapshot.getRuleData().getScoreSetting().getScoreList().get(subscript).getAllowViewScore();
        }

        result.setUserId(user.getUserId());
        result.setAllowViewScore(allowViewScore);
        return result;
    }

    /**
     * 获取下个评估人的信息
     *
     * @param perfEvaluation 被评估方案信息
     * @param obvious        当前审批人节点信息
     * @param respVo         下个节点信息
     * @return 下一个评估人信息
     */
    public PerfEvaluatorObvious getPerfEvaluatorObvious(PerfEvaluation perfEvaluation, PerfEvaluatorObvious obvious, NextAppraiserRespVo respVo) {
        PerfEvaluatorObvious perfEval = new PerfEvaluatorObvious();
        perfEval.setEvaluationId(perfEvaluation.getEvaluationId());
        perfEval.setAppraiserId(perfEvaluation.getAppraiserId());
        perfEval.setLevel(obvious.getLevel() + NumberConstants.ONE);
        perfEval.setSubscript(respVo.getSubscript());
        perfEval.setPrimaryProportion(respVo.getPrimaryProportion());
        perfEval.setSecondaryProportion(respVo.getSecondaryProportion());
        perfEval.setTertiaryProportion(respVo.getSecondaryProportion());
        perfEval.setEvaluationStatus(EvaluationStatusEnum.NOT_EVALUATED.getValue());
        perfEval.setScore(null);
        perfEval.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
        perfEval.setCreateBy(CommonConstants.SYSTEM_BY);
        perfEval.setCreateTime(new Date());
        perfEval.setUpdateBy(CommonConstants.SYSTEM_BY);
        perfEval.setUpdateTime(new Date());
        perfEval.setObviousId(IdWorker.getId(perfEval));
        perfEvaluation.setObviousId(perfEval.getObviousId());
        return perfEval;
    }

    /**
     * 获取考核细则
     *
     * @param perfEvaluatorObvious 评分人信息
     * @param perfSchemeContents   考核细则
     * @return 评估细则
     */
    public List<PerfEvaluatorObviousRule> getPerfEvaluatorObviousRules(PerfEvaluatorObvious perfEvaluatorObvious,
                                                                       List<PerfSchemeContent> perfSchemeContents) {
        List<PerfEvaluatorObviousRule> result = new ArrayList<>();
        if (CollUtil.isEmpty(perfSchemeContents)) {
            return result;
        }
        for (PerfSchemeContent perfSchemeContent : perfSchemeContents) {
            PerfEvaluatorObviousRule perfEvaluatorObviousRule = new PerfEvaluatorObviousRule();
            perfEvaluatorObviousRule.setObviousId(perfEvaluatorObvious.getObviousId());
            perfEvaluatorObviousRule.setSchemeContentId(perfSchemeContent.getId());
            perfEvaluatorObviousRule.setCompleteDescription(StringUtils.EMPTY);
            perfEvaluatorObviousRule.setMark(null);
            perfEvaluatorObviousRule.setScore(null);
            perfEvaluatorObviousRule.setObviousRuleId(IdWorker.getId(perfEvaluatorObviousRule));
            perfEvaluatorObviousRule.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
            perfEvaluatorObviousRule.setCreateTime(new Date());
            perfEvaluatorObviousRule.setUpdateTime(new Date());
            perfEvaluatorObviousRule.setCreateBy(CommonConstants.SYSTEM_BY);
            perfEvaluatorObviousRule.setUpdateBy(CommonConstants.SYSTEM_BY);
            result.add(perfEvaluatorObviousRule);
        }
        return result;
    }

    /**
     * 获取下个节点
     *
     * @param snapshot   快照信息
     * @param obvious    当前节点信息
     * @param evaluation 当前评估信息
     * @return 下个节点的返回信息
     */
    public NextAppraiserRespVo getAppraiser(PerfExaminationRuleSnapshot snapshot, PerfEvaluatorObvious obvious, PerfEvaluation evaluation) {

        // 获取下个评估人
        List<PerfScoreVo> scoreSettingList = snapshot.getRuleData().getScoreSetting().getScoreList();
        // 评分人下标
        Integer subscript = obvious.getSubscript();

        SysUser sysUser = null;

        NextAppraiserRespVo result = new NextAppraiserRespVo();
        while (scoreSettingList.size() > subscript + NumberConstants.ONE) {
            subscript++;
            PerfScoreVo perfScoreSettingVo = scoreSettingList.get(subscript);
            // 一级占比
            result.setPrimaryProportion(perfScoreSettingVo.getScoreRatio());
            result.setSecondaryProportion(perfScoreSettingVo.getScoreRatio());
            if (Objects.equals(EvaluationStatusEnum.OVERDUE.getValue(), obvious.getEvaluationStatus())) {
                result.setSecondaryProportion(obvious.getTertiaryProportion() + perfScoreSettingVo.getScoreRatio());
            }
            result.setScoreDeadline(perfScoreSettingVo.getScoreDeadline());
            if (Boolean.TRUE.equals(evaluation.getPerformanceSetting())) {
                sysUser = getNextNodeUser(evaluation.getAssessorId(), evaluation.getOrgId(), perfScoreSettingVo);
            } else {
                sysUser = perfEvaluatorTransferUserService.getCustomerNextNodeUser(evaluation.getEvaluationId());
            }
            if (Objects.nonNull(sysUser)) {
                break;
            }
        }

        if (Objects.nonNull(sysUser)) {
            result.setAppraiserId(sysUser.getUserId());
            result.setAppraiserName(sysUser.getRealName());
        }
        result.setSubscript(subscript);
        return result;
    }

    /**
     * 逾期人员处理
     */
    private void overdueProcessingUser() {
        Date date = new Date();
        // 获取已过期的绩效评估信息
        List<PerfEvaluation> evaluationList = baseMapper.selectExpiredEvaluation(date);
        if (CollUtil.isEmpty(evaluationList)) {
            return;
        }

        // 获取快照信息
        Map<Long, PerfExaminationRuleSnapshot> snapshotMap = ruleSnapshotService.getRuleSnapshotMap(evaluationList.stream()
                .map(PerfEvaluation::getSnapshotId).toList());

        // 发送消息的数据
        List<PerfEvaluation> perfEvaluationSendMsgList = Lists.newArrayList();
        for (PerfEvaluation evaluation : evaluationList) {
            // 获取当前节点的信息 将当前节点设置为
            Long obviousId = evaluation.getObviousId();
            Long evaluationId = evaluation.getEvaluationId();
            Long schemeId = evaluation.getSchemeId();
            List<PerfEvaluatorObviousRespVo> obviousList = perfEvaluatorObviousService.selectByEvaluationId(evaluationId);

            PerfEvaluatorObviousRespVo obvious = obviousList.stream().filter(item -> item.getObviousId().equals(obviousId)).findFirst().orElse(null);
            if (Objects.nonNull(obvious)) {
                obvious.setEvaluationStatus(EvaluationStatusEnum.OVERDUE.getValue());
                perfEvaluatorObviousService.updateEvaluationStatusById(obvious.getObviousId(), EvaluationStatusEnum.OVERDUE.getValue());
            }

            PerfExaminationRuleSnapshot snapshot = snapshotMap.get(evaluation.getSnapshotId());

            assert obvious != null;
            NextAppraiserRespVo respVo = getAppraiser(snapshot, obvious, evaluation);

            // 设置被考核人信息
            setCurrencyData(evaluation, obviousList);

            // 删除当前评分人的信息
            perfEvaluatorObviousService.deleteCurrentReviewerData(Collections.singletonList(obviousId));
            // 无下一个评分人信息
            if (Objects.isNull(respVo.getAppraiserId())) {
                evaluation.setAppraiserId(NumberConstants.LONG_ZERO);
                evaluation.setObviousId(NumberConstants.LONG_ZERO);
                baseMapper.updateByIdIgnoreUser(evaluation);
                continue;
            }

            evaluation.setAppraiserId(respVo.getAppraiserId());
            evaluation.setFailureDate(DateFormatUtil.addDayLatestTime(new Date(), respVo.getScoreDeadline()));
            evaluation.setEvaluationStatus(EvaluationStatusEnum.UNDER_EVALUATION.getValue());

            // 评分人信息获取
            PerfEvaluatorObvious perfEvaluatorObviousInsert = getPerfEvaluatorObvious(evaluation, obvious, respVo);
            // 评估人信息添加
            perfEvaluatorObviousService.save(perfEvaluatorObviousInsert);

            // 评分规则信息获取
            List<PerfSchemeContent> perfSchemeContentList = perfSchemeContentService.listBySchemeIds(Collections.singletonList(schemeId));
            Map<Long, List<PerfSchemeContent>> perfSchemeContentMap = perfSchemeContentList.stream()
                    .collect(Collectors.groupingBy(PerfSchemeContent::getSchemeId));

            List<PerfEvaluatorObviousRule> perfEvaluatorObviousRuleList =
                    getPerfEvaluatorObviousRules(perfEvaluatorObviousInsert, perfSchemeContentMap.get(schemeId));

            // 评估人细则添加
            perfEvaluatorObviousRuleService.getBaseMapper().insertBatch(perfEvaluatorObviousRuleList);

            baseMapper.updateByIdIgnoreUser(evaluation);


            // 分发后消息通知
            perfEvaluationSendMsgList.add(evaluation);
        }

        // 下节点发送消息通知
        perfEvaluationStartService.toBeRatedMessage(perfEvaluationSendMsgList);
    }

    /**
     * 获取评估任务下个节点审核人
     *
     * @param assessorId         被考核人id
     * @param orgId              组织ID
     * @param perfScoreSettingVo 绩效设置规则
     * @return #{@link SysUser}
     */
    public SysUser getNextNodeUser(Long assessorId, Long orgId, PerfScoreVo perfScoreSettingVo) {
        SysUser sysUser = null;
        if (Objects.equals(perfScoreSettingVo.getPersonnelType(), PerfScoreSettingPersonTypeEnum.CUSTOM.getValue())) {
            // 自定义
            sysUser = new SysUser();
            sysUser.setUserId(perfScoreSettingVo.getUserId());
            SysUser us = sysUserQueryService.selectUserByUserId(perfScoreSettingVo.getUserId());
            sysUser.setRealName(Objects.isNull(us) ? StringPool.DASH : us.getRealName());
            // 如果出现被考核人和考核人为同一个人的情况，则取值为被考核人的直属上级，没有直属上级取总经理
            if (perfScoreSettingVo.getUserId().equals(assessorId)) {
                sysUser = sysUserQueryService.selectUserImmediateLimitGeneralManager(assessorId, orgId);
                sysUser.setUserId(sysUser.getUserId());
                sysUser.setRealName(sysUser.getRealName());
            }
        } else if (Objects.equals(perfScoreSettingVo.getPersonnelType(), PerfScoreSettingPersonTypeEnum.DIRECT_SUPERIOR.getValue())) {
            // 直属主管
            sysUser = sysUserQueryService.getUserImmediateLeader(assessorId, orgId);
            sysUser = getOrgGeneralManager(sysUser, orgId);
        } else if (Objects.equals(perfScoreSettingVo.getPersonnelType(), PerfScoreSettingPersonTypeEnum.SECOND_SUPERIOR.getValue())) {
            // 二级主管 直属主管的直属主管
            sysUser = sysUserQueryService.selectUserSecondSuperiorByUserId(assessorId, orgId);
            sysUser = getOrgGeneralManager(sysUser, orgId);
        } else if (Objects.equals(perfScoreSettingVo.getPersonnelType(), PerfScoreSettingPersonTypeEnum.SUBORDINATE_SUPERIOR.getValue())) {
            // 分属主管
            sysUser = sysUserQueryService.selectUserBranchLeader(assessorId, orgId);
            sysUser = getOrgGeneralManager(sysUser, orgId);
        }
        return sysUser;
    }


    /**
     * 获取首个评分节点 如果启用自评，则返回自评人，反之，返回一级评分人
     *
     * @param snapshot   快照信息
     * @param assessorId 被考核人ID
     * @param orgId      组织ID
     * @return 下个节点的返回信息
     */
    public NextAppraiserRespVo getFirstAppraiser(PerfExaminationRuleSnapshot snapshot, Long assessorId, Long orgId) {
        // 获取下个评估人
        Boolean enableSelfEvaluation = ruleSnapshotService.getEnableSelfEvaluation(snapshot);
        int subscript = NumberConstants.ZERO;
        // 如果未开启自评 获取一级评分人信息
        NextAppraiserRespVo result = new NextAppraiserRespVo();
        if (Boolean.TRUE.equals(enableSelfEvaluation)) {
            result.setSubscript(subscript);
            result.setAppraiserId(assessorId);
            SysUser us = sysUserQueryService.selectUserByUserId(assessorId);
            if (Objects.nonNull(us)) {
                result.setAppraiserName(us.getRealName());
            }
            return result;
        }
        // 没开启自评的
        PerfExaminationRuleData ruleData = snapshot.getRuleData();
        List<PerfScoreVo> copySettings = BeanUtil.copyToList(ruleData.getScoreSetting().getScoreList(), PerfScoreVo.class);

        SysUser sysUser = null;
        // 获取首个节点，一级评分不可能设置二级主管
        while (copySettings.size() > subscript + NumberConstants.ONE) {
            subscript++;
            PerfScoreVo perfScoreSettingVo = copySettings.get(subscript);
            // 一级占比
            result.setPrimaryProportion(perfScoreSettingVo.getScoreRatio());
            result.setSecondaryProportion(result.getSecondaryProportion() + perfScoreSettingVo.getScoreRatio());
            result.setScoreDeadline(perfScoreSettingVo.getScoreDeadline());
            sysUser = getNextNodeUser(assessorId, orgId, perfScoreSettingVo);
            if (Objects.nonNull(sysUser)) {
                break;
            }
        }

        if (Objects.nonNull(sysUser)) {
            result.setAppraiserId(sysUser.getUserId());
            result.setAppraiserName(sysUser.getRealName());
        }
        result.setSubscript(subscript);
        return result;
    }

    /**
     * 计算打分最终信息
     *
     * @param evaluation               考核方案
     * @param evaluatorObviousRuleList 打分信息
     * @return 最终打分的信息
     */
    public BigDecimal calculateScore(PerfEvaluationDetailRespVo evaluation, List<PerfEvaluatorObviousRule> evaluatorObviousRuleList) {
        // 获取最终得分
        BigDecimal finalScore = null;
        // 权重
        if (Objects.equals(evaluation.getRuleValueType(), NumberConstants.ZERO)) {
            Map<Long, PerfEvaluatorObviousRule> obviousRuleMap = evaluatorObviousRuleList.stream()
                    .collect(Collectors.toMap(PerfEvaluatorObviousRule::getSchemeContentId, Function.identity()));

            // 查询方案考核项
            List<PerfSchemeContent> perfSchemeContents = perfSchemeContentService.listBySchemeIds(Collections.singletonList(evaluation.getSchemeId()));

            // 变更前权重 = 每个项*分数*绩效设置比例 之和
            // 变更后权重 = 每个项*分数*绩效设置比例 之和
            for (PerfSchemeContent perfSchemeContent : perfSchemeContents) {
                PerfEvaluatorObviousRule reqVo = obviousRuleMap.get(perfSchemeContent.getId());
                if (ObjectUtil.hasNull(reqVo.getMark(), perfSchemeContent.getRuleValue())) {
                    continue;
                }
                if (Objects.isNull(finalScore)) {
                    finalScore = BigDecimal.ZERO;
                }
                BigDecimal decimal = AmountUtil.multiplySevenPlaces(reqVo.getMark(), perfSchemeContent.getRuleValue());
                BigDecimal divide = AmountUtil.divideSevenPlaces(decimal, NumberConstants.DECIMAL_ONE_HUNDRED);
                reqVo.setScore(divide);
                finalScore = AmountUtil.add(finalScore, divide);
            }
            return Objects.isNull(finalScore) ? null : AmountUtil.setDecimalTwoScale(finalScore);
        }
        // 变更前分数计算 = 所有项之和
        for (PerfEvaluatorObviousRule reqVo : evaluatorObviousRuleList) {
            if (Objects.isNull(reqVo.getMark())) {
                continue;
            }
            if (Objects.isNull(finalScore)) {
                finalScore = BigDecimal.ZERO;
            }
            reqVo.setScore(reqVo.getMark());
            finalScore = AmountUtil.add(finalScore, reqVo.getMark());
        }
        return Objects.isNull(finalScore) ? null : AmountUtil.setDecimalTwoScale(finalScore);
    }

    /**
     * 默认值设置
     *
     * @param perfEvaluationPageSelVo 参数设置默认值
     */
    private void setParam(PerfEvaluationPageSelVo perfEvaluationPageSelVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 设置当前用户id
        perfEvaluationPageSelVo.setUserId(user.getUserId());
        perfEvaluationPageSelVo.setOrgId(user.getOrgId());
        if (Objects.nonNull(perfEvaluationPageSelVo.getEndDate())) {
            perfEvaluationPageSelVo.setEndDate(DateUtil.endOfDay(perfEvaluationPageSelVo.getEndDate()));
        }
        // 字符串null处理
        String nullStr = i18nConverter.convertConstant(NullDefaultConstants.NULL, UserLocaleContextHolder.getLocale());
        perfEvaluationPageSelVo.setDeptNameList(RequestNullCommonUtil.convertNullValue(perfEvaluationPageSelVo.getDeptNameList(), nullStr));
        perfEvaluationPageSelVo.setPostNameList(RequestNullCommonUtil.convertNullValue(perfEvaluationPageSelVo.getPostNameList(), nullStr));
        if (CollUtil.contains(perfEvaluationPageSelVo.getExamineCoefficientList(), NumberConstants.DECIMAL_MINUS_NINETY_NINE)) {
            perfEvaluationPageSelVo.setHasNullCoefficient(NumberConstants.ONE);
        }
    }

    /**
     * 绩效评估公示消息提醒
     */
    public void evaluationAnnouncementMsg(PerfEvaluation perfEvaluation) {
        if (Objects.isNull(perfEvaluation)) {
            return;
        }

        // 发送消息
        Date date = new Date();
        Object[] contentParams = {perfEvaluation.getEvaluationName(), perfEvaluation.getEvaluationCode(), DateUtil.format(date, DatePattern.NORM_DATE_PATTERN)};
        MessagePushParam pushParam = new MessagePushParam(Collections.singleton(perfEvaluation.getAssessorId()),
                perfEvaluation.getTenantId(), perfEvaluation.getOrgId());
        pushParam.setBodyParam(new MessageBodyParam(contentParams));
        pushParam.setMessageJumpParamVos(pushParam.addMessageJump(perfEvaluation.getEvaluationId(),
                BizSourceBillTypeEnum.PERF_EVALUATION, perfEvaluation.getEvaluationCode(), perfEvaluation.getCreateBy()));
        MessagePushUtil.asyncPushMessage(MessageKeyEnum.PERF_EVALUATION_ANNOUNCEMENT_MSG, pushParam);
    }

    private static void increaseDecreasePrivilegedScore(Map<Long, List<PerfEvaluatorObviousScoreDetailRespVo>> obviousScoreMap,
                                                        Map<Long, List<PerfEvaluatorPrivilegedScoreDetailRespVo>> privilegedScoreMap,
                                                        PerfEvaluationExportVo exportVo) {
        List<PerfEvaluatorObviousScoreDetailRespVo> obviousScoreDetailRespVos = obviousScoreMap.get(exportVo.getEvaluationId());
        List<PerfEvaluatorPrivilegedScoreDetailRespVo> privilegedScoreDetailRespVos = privilegedScoreMap.get(exportVo.getEvaluationId());

        if (CollUtil.isEmpty(obviousScoreDetailRespVos) && CollUtil.isEmpty(privilegedScoreDetailRespVos)) {
            return;
        }
        Set<Long> appraiserIds = new HashSet<>();
        StringBuilder appraiserNames = new StringBuilder();
        StringBuilder addSubtractScore = new StringBuilder();
        Map<Long, List<PerfEvaluatorObviousScoreDetailRespVo>> obviousScoreUserMap = new HashMap<>();
        if (CollUtil.isNotEmpty(obviousScoreDetailRespVos)) {
            obviousScoreUserMap = obviousScoreDetailRespVos.stream()
                    .collect(Collectors.groupingBy(PerfEvaluatorObviousScoreDetailRespVo::getAppraiserId));
            appraiserIds.addAll(obviousScoreUserMap.keySet());
        }
        Map<Long, List<PerfEvaluatorPrivilegedScoreDetailRespVo>> privilegedScoreUserMap = new HashMap<>();
        if (CollUtil.isNotEmpty(privilegedScoreDetailRespVos)) {
            privilegedScoreUserMap = privilegedScoreDetailRespVos.stream()
                    .collect(Collectors.groupingBy(PerfEvaluatorPrivilegedScoreDetailRespVo::getAppraiserId));
            appraiserIds.addAll(privilegedScoreUserMap.keySet());
        }
        for (Long appraiserId : appraiserIds) {
            String appraiserName = "";
            BigDecimal score = BigDecimal.ZERO;
            List<PerfEvaluatorObviousScoreDetailRespVo> obviousScores = obviousScoreUserMap.get(appraiserId);
            if (CollUtil.isNotEmpty(obviousScores)) {
                appraiserName = obviousScores.get(0).getAppraiserName();
                score = score.add(obviousScores.stream().filter(o -> Objects.nonNull(o.getScore())
                                && Objects.nonNull(o.getScoreType())).map(o -> o.getScoreType() == NumberConstants.ONE
                                ? o.getScore().multiply(BigDecimal.valueOf(-1)) : o.getScore())
                        .reduce(BigDecimal.ZERO, BigDecimal::add));
            }
            List<PerfEvaluatorPrivilegedScoreDetailRespVo> privilegedScores = privilegedScoreUserMap.get(appraiserId);
            if (CollUtil.isNotEmpty(privilegedScores)) {
                appraiserName = privilegedScores.get(0).getAppraiserName();
                score = score.add(privilegedScores.stream().filter(o -> Objects.nonNull(o.getScore())
                                && Objects.nonNull(o.getScoreType())).map(o -> o.getScoreType() == NumberConstants.ONE
                                ? o.getScore().multiply(BigDecimal.valueOf(-1)) : o.getScore())
                        .reduce(BigDecimal.ZERO, BigDecimal::add));
            }
            appraiserNames.append(appraiserName).append(CommonConstants.SEPARATOR);
            addSubtractScore.append(score.stripTrailingZeros().toPlainString()).append(CommonConstants.SEPARATOR);
        }
        // 修复：删除末尾逗号
        if (appraiserNames.length() > 0) {
            appraiserNames.deleteCharAt(appraiserNames.length() - 1);
        }
        if (addSubtractScore.length() > 0) {
            addSubtractScore.deleteCharAt(addSubtractScore.length() - 1);
        }
        exportVo.setAddSubtractScore(addSubtractScore.toString());
        exportVo.setAppraiserName(appraiserNames.toString());
    }

    /**
     * 评估导出
     *
     * @param reqVo 查询条件
     */
    public void excelExport(PerfEvaluationPageSelVo reqVo, HttpServletResponse response) {
        setParam(reqVo);
        ArrayList<Integer> evaluationStatusList = Lists.newArrayList(EvaluationStatusEnum.ARCHIVED.getValue(),
                EvaluationStatusEnum.CONFIRMED.getValue(), EvaluationStatusEnum.EVALUATED.getValue());
        if (CollUtil.isEmpty(reqVo.getEvaluationStatusList())) {
            reqVo.setEvaluationStatusList(evaluationStatusList);
        } else {
            // 获取交集
            reqVo.setEvaluationStatusList(CollUtil.intersectionDistinct(reqVo.getEvaluationStatusList(), evaluationStatusList).stream().toList());
        }
        List<PerfEvaluationPageRespVo> result;
        if (CollUtil.isEmpty(reqVo.getEvaluationStatusList())) {
            result = Lists.newArrayList();
        } else if (Objects.equals(reqVo.getType(), NumberConstants.ONE)) {
            // 我的
            result = baseMapper.pageMy(reqVo);
        } else if (Objects.equals(reqVo.getType(), NumberConstants.TWO)) {
            // 待我评分的
            result = baseMapper.pageToBeEvaluated(reqVo);
        } else {
            result = baseMapper.page(reqVo);
        }

        // 设置被考核人、评估人姓名
        setEvaluatingUserName(result);
        List<PerfEvaluationExportVo> exportVos = BeanUtil.copyToList(result, PerfEvaluationExportVo.class);
        List<Long> evaluationIds = result.stream().map(PerfEvaluationPageRespVo::getEvaluationId).toList();
        Map<Long, List<PerfEvaluatorObviousRespVo>> scoreMap = perfEvaluatorObviousService.selectMapByEvaluationIds(evaluationIds);
        Map<Long, List<PerfEvaluatorObviousScoreDetailRespVo>> obviousScoreMap = perfEvaluatorObviousScoreService.selectMapByEvaluationIds(evaluationIds);
        Map<Long, List<PerfEvaluatorPrivilegedScoreDetailRespVo>> privilegedScoreMap = perfEvaluatorPrivilegedScoreService.selectMapByEvaluationIds(evaluationIds);
        for (PerfEvaluationExportVo exportVo : exportVos) {
            exportVo.setIndex(exportVos.indexOf(exportVo) + 1);
            List<PerfEvaluatorObviousRespVo> obviousRespVos = scoreMap.get(exportVo.getEvaluationId());
            if (CollUtil.isEmpty(obviousRespVos)) {
                continue;
            }
            for (PerfEvaluatorObviousRespVo respVo : obviousRespVos) {
                if (respVo.getLevel() == NumberConstants.ZERO) {
                    exportVo.setSelfScore(respVo.getScore());
                } else if (respVo.getLevel() == NumberConstants.ONE) {
                    exportVo.setPrimaryScore(respVo.getScore());
                    exportVo.setPrimaryScoreName(respVo.getAppraiserName());
                } else if (respVo.getLevel() == NumberConstants.TWO) {
                    exportVo.setSecondaryScore(obviousRespVos.get(0).getScore());
                    exportVo.setSecondaryScoreName(respVo.getAppraiserName());
                }
            }
            // 增减项
            increaseDecreasePrivilegedScore(obviousScoreMap, privilegedScoreMap, exportVo);
        }
        try {
            // 重要! 设置返回格式是excel形式
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            // 设置编码格式
            response.setCharacterEncoding(CharsetUtil.UTF_8);
            // 设置响应头
            String encodedFileName = URLEncoder.encode("绩效评估" + DateUtil.format(new Date(),
                    DatePattern.NORM_DATE_PATTERN) + ".xlsx", StandardCharsets.UTF_8);
            response.setHeader("Content-disposition", "attachment;filename=" + encodedFileName);
            response.setHeader("Pragma", "No-cache");
            org.springframework.core.io.Resource resource = new ClassPathResource("templates/perfEvaluationExcel.xlsx");
            //内容策略
            WriteCellStyle headWriteCellStyle = new WriteCellStyle();
            WriteCellStyle contentWriteCellStyle = new WriteCellStyle();
            //设置 水平居中
            contentWriteCellStyle.setHorizontalAlignment(HorizontalAlignment.CENTER);
            HorizontalCellStyleStrategy horizontalCellStyleStrategy = new HorizontalCellStyleStrategy(headWriteCellStyle, contentWriteCellStyle);
            ExcelWriter excelWriter = EasyExcelFactory.write(response.getOutputStream())
                    .registerWriteHandler(horizontalCellStyleStrategy).withTemplate(resource.getInputStream()).excelType(ExcelTypeEnum.XLSX).build();
            dynamicCheckUtil.writeSheet(excelWriter, 0, exportVos);
            excelWriter.finish();
            ExcelUtil.close(excelWriter, response);
        } catch (IOException e) {
            log.error("perfEvaluation exportWithTemplate error{}", e.getMessage());
            throw new ServiceException(HrErrorCode.E72446);
        }
    }


    /**
     * 校验作废
     *
     * @param id 评估单id
     * @return 是否作废
     */
    public Boolean checkNullification(Long id) {
        PerfEvaluation evaluation = getById(id);
        if (Objects.isNull(evaluation)) {
            log.error(">>> 错误的绩效评估单id：{}", id);
            throw new ServiceException(HrErrorCode.E72447);
        }
        PerfSchemeBase schemeBase = perfSchemeService.getById(evaluation.getSchemeId());
        if (BizOrderStatusEnum.CANCELLED.getValue().equals(schemeBase.getStatus())) {
            return Boolean.TRUE;
        }
        return Boolean.FALSE;
    }

    /**
     * 绩效评估作废操作
     *
     * @param evaluationBatchVo 作废批量
     * @return 作废结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> cancel(PerfEvaluationBatchVo evaluationBatchVo) {
        ErrorCodeModel errorCodeModel = perfEvaluationCheckService.cancelCheckBase(evaluationBatchVo);
        if (Objects.nonNull(errorCodeModel)) {
            return BaseResult.ofFail(errorCodeModel);
        }

        // 作废绩效评估
        List<PerfEvaluation> perfEvaluations = listByIds(evaluationBatchVo.getEvaluationIds());
        List<Long> evaluationIdList = perfEvaluations.stream().map(PerfEvaluation::getEvaluationId).toList();
        if (CollUtil.isEmpty(evaluationIdList) || perfEvaluations.stream().allMatch(item ->
                Objects.equals(item.getEvaluationStatus(), EvaluationStatusEnum.CANCEL.getValue()))) {
            return BaseResult.ofSuccess();
        }

        SecurityUserInfo user = SecurityUtil.getUser();
        update(new LambdaUpdateWrapper<PerfEvaluation>()
                .in(PerfEvaluation::getEvaluationId, evaluationIdList)
                .set(PerfEvaluation::getEvaluationStatus, EvaluationStatusEnum.CANCEL.getValue())
                .set(PerfEvaluation::getExamineCoefficient, null).set(PerfEvaluation::getExamineLevel, StringUtils.EMPTY)
                .set(PerfEvaluation::getAppraiserId, NumberConstants.LONG_ZERO)
                .set(PerfEvaluation::getUpdateBy, user.getUserId())
                .set(PerfEvaluation::getUpdateTime, new Date()));
        // 对应的白考核人发送作废消息
        for (PerfEvaluation perfEvaluation : perfEvaluations) {
            Object[] contentParams = {perfEvaluation.getEvaluationCode(), user.getRealName()};
            MessagePushParam pushParam = new MessagePushParam(Collections.singleton(perfEvaluation.getAssessorId()),
                    perfEvaluation.getTenantId(), perfEvaluation.getOrgId());
            pushParam.setBodyParam(new MessageBodyParam(contentParams));
            pushParam.setMessageJumpParamVos(pushParam.addMessageJump(perfEvaluation.getEvaluationId(),
                    BizSourceBillTypeEnum.PERF_EVALUATION, perfEvaluation.getEvaluationCode(), perfEvaluation.getAssessorId()));
            MessagePushUtil.asyncPushMessage(MessageKeyEnum.PERF_EVALUATION_CANCEL_MSG, pushParam);
        }

        // 判断对应方案的评估是否全部作废 如果是 作废方案且给方案的创建人发送消息
        List<Long> schemeIdList = perfEvaluations.stream().map(PerfEvaluation::getSchemeId).distinct().toList();
        List<PerfEvaluation> schemeEvaluationList = list(new LambdaQueryWrapper<PerfEvaluation>().in(PerfEvaluation::getSchemeId, schemeIdList));
        Map<Long, List<PerfEvaluation>> schemeEvaluationMap = schemeEvaluationList.stream().collect(Collectors.groupingBy(PerfEvaluation::getSchemeId));
        List<Long> schemeIdCancelList = Lists.newArrayList();
        for (Map.Entry<Long, List<PerfEvaluation>> entry : schemeEvaluationMap.entrySet()) {
            if (entry.getValue().stream().allMatch(perfEvaluation -> EvaluationStatusEnum.CANCEL.getValue().equals(perfEvaluation.getEvaluationStatus()))) {
                schemeIdCancelList.add(entry.getKey());
            }
        }
        perfSchemeService.updateCancelDueToEvaluation(schemeIdCancelList);
        return BaseResult.ofSuccess();
    }

    /**
     * 因方案作废、评估级联作废
     *
     * @param base 方案名称
     */
    public void updateCancelDueToScheme(PerfSchemeBase base) {
        // 作废评估
        LambdaQueryWrapper<PerfEvaluation> queryWrapper = new LambdaQueryWrapper<PerfEvaluation>()
                .eq(PerfEvaluation::getSchemeId, base.getId())
                .ne(PerfEvaluation::getEvaluationStatus, EvaluationStatusEnum.CANCEL.getValue());
        List<PerfEvaluation> list = list(queryWrapper);

        // 没有评估数据
        if (CollUtil.isEmpty(list)) {
            return;
        }

        SecurityUserInfo user = SecurityUtil.getUser();

        // 作废评估
        List<Long> evaluationIdList = list.stream().map(PerfEvaluation::getEvaluationId).toList();
        update(new LambdaUpdateWrapper<PerfEvaluation>()
                .set(PerfEvaluation::getEvaluationStatus, EvaluationStatusEnum.CANCEL.getValue())
                .set(PerfEvaluation::getAppraiserId, NumberConstants.LONG_ZERO)
                .set(PerfEvaluation::getUpdateTime, new Date())
                .set(PerfEvaluation::getUpdateBy, user.getUserId())
                .set(PerfEvaluation::getExamineCoefficient, null)
                .set(PerfEvaluation::getExamineLevel, StringUtils.EMPTY)
                .in(PerfEvaluation::getEvaluationId, evaluationIdList));

        // 发送作废消息
        for (PerfEvaluation evaluation : list) {
            Object[] contentParams = {evaluation.getEvaluationCode(), user.getRealName(), evaluation.getEvaluationCode()};
            MessagePushParam pushParam = new MessagePushParam(Collections.singleton(evaluation.getAssessorId()), evaluation.getTenantId(), evaluation.getOrgId());
            pushParam.setBodyParam(new MessageBodyParam(contentParams));
            pushParam.setMessageJumpParamVos(pushParam.addMessageJump(base.getId(), BizSourceBillTypeEnum.PERF_SCHEME, base.getCode(), user.getUserId()));
            pushParam.setMessageJumpParamVos(pushParam.addMessageJump(evaluation.getEvaluationId(),
                    BizSourceBillTypeEnum.PERF_EVALUATION, evaluation.getEvaluationCode(), user.getUserId()));
            MessagePushUtil.asyncPushMessage(MessageKeyEnum.PERF_EVALUATION_SCHEME_CANCEL_MSG, pushParam);
        }
    }

    /**
     * 逾期消息提醒
     */
    private void evaluationListMessage() {
        Date date = DateUtils.addDays(new Date(), NumberConstants.ONE);
        // 获取已过期的绩效评估信息
        List<PerfEvaluation> evaluationList = baseMapper.selectExpiredEvaluation(date);
        if (CollUtil.isEmpty(evaluationList)) {
            return;
        }

        Set<Long> schemeIdList = evaluationList.stream().map(PerfEvaluation::getSchemeId).collect(Collectors.toSet());
        List<PerfSchemeBase> schemeBaseList = perfSchemeService.selectByIdsIgnoreUser(schemeIdList);
        Map<Long, String> schemeBaseNameMap = schemeBaseList.stream().collect(Collectors.toMap(PerfSchemeBase::getId, PerfSchemeBase::getName));

        // 发送消息
        for (PerfEvaluation perfEvaluation : evaluationList) {
            Object[] contentParams = {schemeBaseNameMap.get(perfEvaluation.getSchemeId()),
                    perfEvaluation.getEvaluationCode(), DateUtil.format(date, DatePattern.NORM_DATE_PATTERN)};
            MessagePushParam pushParam = new MessagePushParam(Collections.singleton(perfEvaluation.getAppraiserId()),
                    perfEvaluation.getTenantId(), perfEvaluation.getOrgId());
            pushParam.setBodyParam(new MessageBodyParam(contentParams));
            pushParam.setMessageJumpParamVos(pushParam.addMessageJump(perfEvaluation.getEvaluationId(),
                    BizSourceBillTypeEnum.PERF_EVALUATION, perfEvaluation.getEvaluationCode(), perfEvaluation.getAssessorId()));
            MessagePushUtil.asyncPushMessage(MessageKeyEnum.PERF_EVALUATION_OVERDUE_MSG, pushParam);
        }
    }

    /**
     * 计算总分
     * 每个评分的总分之和
     *
     * @param evaluationId 考核方案ID
     * @return 最后得分
     */
    private BigDecimal calculateTotalScore(Long evaluationId) {
        // 所有评分结果
        List<PerfEvaluatorObvious> obviousList = perfEvaluatorObviousService.getEvaluatorObviousByEvaluationId(evaluationId);
        BigDecimal scoreSum = BigDecimal.ZERO;
        // 计算每个评分人得分所占比例
        for (PerfEvaluatorObvious evaluatorObvious : obviousList) {
            if (!EvaluationStatusEnum.EVALUATED.getValue().equals(evaluatorObvious.getEvaluationStatus())) {
                continue;
            }
            // 每一级评分得分（该得分已包含了增减分）*比例
            BigDecimal multiply = AmountUtil.multiplySevenPlaces(evaluatorObvious.getScore(),
                    BigDecimal.valueOf(evaluatorObvious.getTertiaryProportion()));
            BigDecimal score = AmountUtil.divideSevenPlaces(multiply, NumberConstants.DECIMAL_ONE_HUNDRED);
            scoreSum = AmountUtil.add(scoreSum, score);
        }
        return NumberUtil.isGreater(scoreSum, BigDecimal.ZERO) ? AmountUtil.setDecimalTwoScale(scoreSum) : BigDecimal.ZERO;
    }

    /**
     * 计算增减分总分数据
     * 每个评分的总分之和
     *
     * @param evaluationId 考核方案ID
     * @return 最后得分
     */
    private BigDecimal calculateObviousScore(Long evaluationId) {
        // 所有评分结果
        List<PerfEvaluatorObviousScoreDetailRespVo> obviousList = perfEvaluatorObviousScoreService.selectByEvaluationId(evaluationId);
        BigDecimal score = BigDecimal.ZERO;
        // 计算每个评分人得分所占比例
        for (PerfEvaluatorObviousScoreDetailRespVo respVo : obviousList) {
            if (respVo.getScoreType().equals(0)) {
                score = score.add(respVo.getScore());
                continue;
            }
            score = score.subtract(respVo.getScore());
        }
        return score;
    }

    /**
     * 全部绩效 设置是否存在 加分/减分项
     *
     * @param records 增减分项
     */
    private void setSubItem(List<PerfEvaluationPageRespVo> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }

        List<Long> evaluationIdList = records.stream().map(PerfEvaluationPageRespVo::getEvaluationId).toList();

        // 判断是否存在已评分完成的增减分项
        Map<Long, Long> completedScoreMap = perfEvaluatorObviousScoreService.getCompletedScore(evaluationIdList);
        for (PerfEvaluationPageRespVo r : records) {
            r.setSubitem(completedScoreMap.containsKey(r.getEvaluationId()));
        }
    }

    /**
     * 设置评估用户名的方法
     * 该方法用于处理绩效评估页面的响应列表，为每个评估记录设置对应的用户名信息
     *
     * @param records 绩效评估页面响应视图对象的列表，包含需要设置用户名的评估记录
     */
    private void setEvaluatingUserName(List<PerfEvaluationPageRespVo> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }

        List<Long> userIds = records.stream().map(PerfEvaluationPageRespVo::getAssessorId).filter(Objects::nonNull).distinct().collect(Collectors.toList());
        userIds.addAll(records.stream().map(PerfEvaluationPageRespVo::getAppraiserId).filter(Objects::nonNull).distinct().toList());
        Map<Long, String> userNameMap = sysUserQueryService.getUserByIds(userIds).stream().collect(Collectors.toMap(SysUser::getUserId, SysUser::getRealName));
        for (PerfEvaluationPageRespVo r : records) {
            r.setAppraiserName(userNameMap.getOrDefault(r.getAppraiserId(), r.getAppraiserName()));
            r.setAssessorName(userNameMap.getOrDefault(r.getAssessorId(), r.getAssessorName()));
        }
    }

    /**
     * 查询总经理(如果查询出的用户为空则查询总经理)
     *
     * @param sysUser 查询出的用户
     * @param orgId   组织id
     * @return 用户
     */
    private SysUser getOrgGeneralManager(SysUser sysUser, Long orgId) {
        if (Objects.isNull(sysUser)) {
            sysUser = sysUserQueryService.selectOrgGeneralManager(orgId);
        }
        return sysUser;
    }

    /**
     * 设置当前值
     *
     * @param evaluation  绩效评估
     * @param obviousList 评估人信息
     */
    private void setCurrencyData(PerfEvaluation evaluation, List<PerfEvaluatorObviousRespVo> obviousList) {
        evaluation.setUpdateTime(new Date());
        // 自评分无存在逾期，非自评存在逾期
        if (obviousList.stream().anyMatch(obv -> obv.getLevel() > 0)) {
            evaluation.setExistsOverdue(Boolean.TRUE);
        }
    }

    public BaseResult<Page<String>> coefficientList(PerfEvaluationPageSelVo perfEvaluationPageSelVo) {
        Page<String> page = new Page<>(perfEvaluationPageSelVo.getPageNum(), perfEvaluationPageSelVo.getPageSize());
        setParam(perfEvaluationPageSelVo);
        Page<String> result;
        if (perfEvaluationPageSelVo.getType() == NumberConstants.ONE) {
            // 我的
            result = baseMapper.coefficientListPageMy(perfEvaluationPageSelVo, page);
        } else if (perfEvaluationPageSelVo.getType() == NumberConstants.TWO) {
            // 待我评分的
            result = baseMapper.coefficientListPageToBeEvaluated(perfEvaluationPageSelVo, page);
        } else {
            result = baseMapper.coefficientListPage(perfEvaluationPageSelVo, page);
        }
        return BaseResult.ofSuccess(result);
    }
}
