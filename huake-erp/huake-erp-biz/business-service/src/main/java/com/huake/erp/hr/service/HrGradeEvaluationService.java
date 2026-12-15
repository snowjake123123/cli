package com.huake.erp.hr.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.hr.dao.HrGradeApplicationStandardSnapshotMapper;
import com.huake.erp.hr.dao.HrGradeArchiveLevelMapper;
import com.huake.erp.hr.dao.HrGradeEvaluationDecisionMapper;
import com.huake.erp.hr.dao.HrGradeEvaluationMapper;
import com.huake.erp.hr.dao.HrGradeEvaluationMemberMapper;
import com.huake.erp.hr.dao.HrGradeEvaluationRecordMapper;
import com.huake.erp.hr.dao.HrGradeEvaluationScoreMapper;
import com.huake.erp.hr.entity.HrGradeApplication;
import com.huake.erp.hr.entity.HrGradeApplicationStandardSnapshot;
import com.huake.erp.hr.entity.HrGradeArchiveLevel;
import com.huake.erp.hr.entity.HrGradeEvaluation;
import com.huake.erp.hr.entity.HrGradeEvaluationDecision;
import com.huake.erp.hr.entity.HrGradeEvaluationMember;
import com.huake.erp.hr.entity.HrGradeEvaluationRecord;
import com.huake.erp.hr.entity.HrGradeEvaluationScore;
import com.huake.erp.hr.enums.HrGradeApplicationTypeEnum;
import com.huake.erp.hr.enums.HrGradeEvaluationDecisionEnum;
import com.huake.erp.hr.enums.HrGradeEvaluationMemberTypeEnum;
import com.huake.erp.hr.enums.HrGradeEvaluationStatusEnum;
import com.huake.erp.hr.enums.HrGradeScoreTypeEnum;
import com.huake.erp.hr.enums.HrReviewParamEnum;
import com.huake.erp.hr.vo.req.HrGradeEvaluationMemberReqVo;
import com.huake.erp.hr.vo.req.HrGradeEvaluationReqVo;
import com.huake.erp.hr.vo.req.HrGradeEvaluationSaveVo;
import com.huake.erp.hr.vo.resp.HrGradeEvaluationDecisionVo;
import com.huake.erp.hr.vo.resp.HrGradeEvaluationDetailRespVo;
import com.huake.erp.hr.vo.resp.HrGradeEvaluationRecordRespVo;
import com.huake.erp.hr.vo.resp.HrGradeEvaluationRespVo;
import com.huake.erp.hr.vo.resp.HrGradeEvaluationScoreVo;
import com.huake.erp.hr.vo.resp.HrGradeEvaluationStatisticsRespVo;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.UserIdName;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.user.service.SysUserAuthScopeService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 职级评估 服务实现类
 *
 * @author lwk
 * @since 2026-07-02
 */
@Service
public class HrGradeEvaluationService extends ServiceImpl<HrGradeEvaluationMapper, HrGradeEvaluation> {

    @Resource
    private HrGradeEvaluationScoreMapper scoreMapper;

    @Resource
    private HrGradeEvaluationDecisionMapper decisionMapper;

    @Resource
    private HrGradeEvaluationRecordMapper recordMapper;

    @Resource
    private HrGradeEvaluationMemberMapper memberMapper;

    @Resource
    private HrGradeApplicationService hrGradeApplicationService;

    @Resource
    private HrGradeArchiveLevelMapper archiveLevelMapper;

    @Resource
    private SysUserAuthScopeService userAuthScopeService;

    @Resource
    private ProcessOperation processOperation;

    @Resource
    private HrGradeApplicationStandardSnapshotMapper snapshotMapper;

    @Resource
    private HrGradeApplicationStandardSnapshotService snapshotService;

    @Resource
    private HrGradeArchiveService hrGradeArchiveService;

    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;

    @Resource
    private HrGradeLevelChangeService hrGradeLevelChangeService;

    /**
     * 分页查询评估列表
     */
    public BaseResult<Page<HrGradeEvaluationRespVo>> getPage(HrGradeEvaluationReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long userId = user.getUserId();
        buildPageReq(reqVo);
        Page<HrGradeEvaluationRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<HrGradeEvaluationRespVo> result = baseMapper.getPage(page, reqVo);
        List<HrGradeEvaluationRespVo> records = result.getRecords();
        if (CollUtil.isNotEmpty(records)) {
            List<Long> ids = records.stream().map(HrGradeEvaluationRespVo::getId).collect(Collectors.toList());
            // 查询评估委员
            List<HrGradeEvaluationMember> hrGradeEvaluationMembers = memberMapper.selectMembersWithUserName(ids, null);
            Map<Long, List<HrGradeEvaluationMember>> memberMap = new HashMap<>();
            if (CollUtil.isNotEmpty(hrGradeEvaluationMembers)) {
                memberMap = hrGradeEvaluationMembers.stream().collect(Collectors.groupingBy(HrGradeEvaluationMember::getEvaluationId));
            }
            for (HrGradeEvaluationRespVo record : records) {
                if (!memberMap.containsKey(record.getId())) {
                    continue;
                }
                List<HrGradeEvaluationMember> members = memberMap.get(record.getId());
                List<HrGradeEvaluationMember> responsibles = members.stream().filter(m -> HrGradeEvaluationMemberTypeEnum.RESPONSIBLE.getVal().equals(m.getType())).collect(Collectors.toList());
                List<UserIdName> userIdNames = responsibles.stream()
                        .map(m -> new UserIdName(m.getUserId(), m.getUserName())).collect(Collectors.toList());
                record.setResponsibles(userIdNames);
                // 判断是否负责人及上级
                Set<Long> responsibleIds = responsibles.stream().map(HrGradeEvaluationMember::getUserId).collect(Collectors.toSet());
                if (responsibleIds.contains(userId) || withinScopeOfAuthority(user, responsibleIds)) {
                    continue;
                }
                // 判断是否评委
                if (members.stream().map(HrGradeEvaluationMember::getUserId).anyMatch(m -> m.equals(userId))) {
                    continue;
                }
                if (Objects.nonNull(record.getEmployeeUserId()) && record.getEmployeeUserId().equals(userId) &&
                        (!isEvaluationEnded(record.getStatus()) || !isAllowEmployeeSeeTotalScore(record.getEnabledParams()))) {
                    record.setTotalScore(null);
                }
            }
        }
        return BaseResult.ofSuccess(result);
    }

    /**
     * 动态漏斗-按所属部门筛选
     *
     * @param reqVo 查询请求VO
     * @return 部门漏斗选项
     */
    public BaseResult<Page<DownListVo>> funnelDept(HrGradeEvaluationReqVo reqVo) {
        buildPageReq(reqVo);
        Page<DownListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.funnelDept(page, reqVo));
    }

    /**
     * 动态漏斗-按岗位筛选
     *
     * @param reqVo 查询请求VO
     * @return 岗位漏斗选项
     */
    public BaseResult<Page<DownListVo>> funnelPost(HrGradeEvaluationReqVo reqVo) {
        buildPageReq(reqVo);
        Page<DownListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.funnelPost(page, reqVo));
    }

    /**
     * 动态漏斗-按评估负责人筛选
     *
     * @param reqVo 查询请求VO
     * @return 评估负责人漏斗选项
     */
    public BaseResult<Page<DownListVo>> funnelResponsible(HrGradeEvaluationReqVo reqVo) {
        buildPageReq(reqVo);
        Page<DownListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.funnelResponsible(page, reqVo));
    }

    /**
     * 查询评估统计数据（我的+状态计数）
     *
     * @param reqVo 查询条件
     * @return 统计结果
     */
    public BaseResult<HrGradeEvaluationStatisticsRespVo> statistics(HrGradeEvaluationReqVo reqVo) {
        buildPageReq(reqVo);
        HrGradeEvaluationStatisticsRespVo vo = baseMapper.statistics(reqVo);
        if (vo == null) {
            vo = new HrGradeEvaluationStatisticsRespVo();
            vo.setTotalAll(0L);
            vo.setPendingMe(0L);
            vo.setMyParticipated(0L);
            vo.setNotEvaluated(0L);
            vo.setEvaluating(0L);
            vo.setPendingApproval(0L);
            vo.setPassed(0L);
            vo.setFailed(0L);
            vo.setClosed(0L);
        }
        return BaseResult.ofSuccess(vo);
    }

    /**
     * 查询评估详情（含委员会成员、当前用户评分和决策）
     * <p>
     * 可见性规则：
     * - 负责人/上级：已评分后可看总分；已结束/已关闭后可看所有评委最新记录
     * - 委员：已评分后可看总分；已结束且允许互看时可看他人最新记录；已关闭后只能看自己
     * - 被评估人：已结束后选项3控制总分可见，选项2控制记录可见；永远不可见维度评分明细
     */
    public BaseResult<HrGradeEvaluationDetailRespVo> detail(Long evaluationId) {
        // 阶段1：基础数据加载 — 通过SQL关联查询评估+申请+员工+职级信息
        // 组织参与查询条件，其它组织的数据查不到即按无数据处理
        HrGradeEvaluationDetailRespVo detailVo = baseMapper.getDetail(evaluationId, SecurityUtil.getUser().getOrgId());
        if (detailVo == null) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        // 查询快照维度
        if (detailVo.getApplicationId() != null) {
            getSnapshots(detailVo);
        }
        Integer status = detailVo.getStatus();
        boolean isEvaluated = isEvaluated(status);
        SecurityUserInfo user = SecurityUtil.getUser();
        Long userId = user.getUserId();
        // 查询评估委员会成员（关联 sys_user 获取姓名）
        List<HrGradeEvaluationMember> memberEntities = memberMapper.selectMembersWithUserName(Lists.newArrayList(evaluationId), null);
        boolean isApplicant = Objects.nonNull(detailVo.getEmployeeUserId()) && userId.equals(detailVo.getEmployeeUserId());
        // 阶段2：角色判定
        boolean isResponsible = false;
        Set<Long> committeeIds = new LinkedHashSet<>();
        if (user.isOrgGeneralManager()) {
            isResponsible = true;
        }
        Set<Long> authScope = userAuthScopeService.getScopeAsLeaderWithSub(user.getOrgId(), user.getUserId());
        if (CollUtil.isNotEmpty(memberEntities)) {
            for (HrGradeEvaluationMember m : memberEntities) {
                if (HrGradeEvaluationMemberTypeEnum.RESPONSIBLE.getVal().equals(m.getType())) {
                    // 负责人及上级：直接匹配或通过权限范围匹配
                    if (userId.equals(m.getUserId()) || authScope.contains(m.getUserId())) {
                        isResponsible = true;
                    }
                } else {
                    committeeIds.add(m.getUserId());
                }
            }
        }
        boolean isCommittee = committeeIds.contains(userId);
        // 是否已评分（通过 existsRecord 精确判断）
        boolean hasScored = false;
        if (isEvaluated) {
            hasScored = true;
            detailVo.setMembers(memberEntities);
        } else {
            if (isResponsible) {
                detailVo.setMembers(memberEntities);
                hasScored = recordMapper.existsRecord(evaluationId, userId);
            } else if (isCommittee) {
                hasScored = recordMapper.existsRecord(evaluationId, userId);
            }
        }
        // 阶段3：可见性计算
        // 构建临时evaluation对象用于读取enabledParams
        HrGradeEvaluation evaluation = new HrGradeEvaluation();
        evaluation.setId(evaluationId);
        String enabledParams = detailVo.getEnabledParams();
        evaluation.setEnabledParams(enabledParams);
        boolean isEnded = isEvaluationEnded(status);
        boolean canSeeTotalScore = false;
        boolean canSeeOthersRecords = false;
        if (isResponsible && hasScored) {
            // 负责人 + 已评分 → 可见总分；已结束/已关闭时可看他人记录
            canSeeTotalScore = true;
            canSeeOthersRecords = hasScored;
        } else if (isCommittee && hasScored) {
            // 委员 + 已评分 → 可见总分；已结束(非关闭) + 允许互看时可看他人记录
            canSeeTotalScore = true;
            if (isEnded) {
                canSeeOthersRecords = isAllowCommitteeSee(enabledParams);
            }
        } else if (isApplicant && isEnded) {
            // 被评估人 + 已结束 → 选项3控制总分，选项2控制记录；维度明细永远不可见
            canSeeTotalScore = isAllowEmployeeSeeTotalScore(enabledParams);
            canSeeOthersRecords = isAllowEmployeeSeeDetail(enabledParams);
        } else if (!isResponsible && !isCommittee && !isApplicant) {
            canSeeTotalScore = true;
            canSeeOthersRecords = true;
        }
        // 阶段4：加载评估记录并填充可修改标志（canUpdate）
        List<HrGradeEvaluationRecord> records = new ArrayList<>();
        if (canSeeOthersRecords) {
            // 所有评委+负责人最新一条记录
            if (isResponsible) {
                records = recordMapper.selectLatestRecordsByEvaluators(evaluationId, null);
            } else if (isCommittee) {
                // 只能看自己的记录
                records = recordMapper.selectLatestRecordsByEvaluators(evaluationId, Lists.newArrayList(userId));
                List<Long> otherCommitteeIds = committeeIds.stream().filter(id -> !id.equals(userId)).collect(Collectors.toList());
                if (CollUtil.isNotEmpty(otherCommitteeIds)) {
                    List<HrGradeEvaluationRecord> latestOthers = recordMapper.selectLatestRecordsByEvaluators(evaluationId, otherCommitteeIds);
                    if (CollUtil.isNotEmpty(latestOthers)) {
                        records.addAll(latestOthers);
                        records.sort(Comparator.comparing(HrGradeEvaluationRecord::getCreateTime).reversed());
                    }
                }
            } else if (isApplicant) {
                records = recordMapper.selectLatestRecordsByEvaluators(evaluationId, null);
            } else {
                records = recordMapper.selectLatestRecordsByEvaluators(evaluationId, null);
            }
        } else {
            if (isCommittee) {
                // 只能看自己的记录
                records = recordMapper.selectLatestRecordsByEvaluators(evaluationId, Lists.newArrayList(userId));
            }
        }
        fillRecordsCanUpdate(records, detailVo, userId, isResponsible, isCommittee, isApplicant);
        // 阶段5：加载scores/decision（仅负责人和评委，用于编辑回显或查看）
        if (isResponsible || isCommittee) {
            getScoreAndDecision(evaluationId, userId, detailVo);
        }
        // totalScore 置空处理：不可见时置空
        if (!canSeeTotalScore) {
            detailVo.setTotalScore(null);
        }
        // 设置标志位
        detailVo.setHasScore(hasScored);
        detailVo.setHasAuthResponsible(isResponsible);
        detailVo.setHasApplicant(isApplicant);
        detailVo.setCanSeeOthersRecords(canSeeOthersRecords);
        detailVo.setCanSeeTotalScore(canSeeTotalScore);
        detailVo.setHasCommittee(isCommittee);

        // 查询附件信息（从申请单带过来）
        detailVo.setFiles(fileRelatedSearchService.getFullFileByObjIdAndObjType(
                detailVo.getApplicationId(), FileObjTypeEnum.RANK_APPLICATION.getObjType()));
        return BaseResult.ofSuccess(detailVo);
    }

    private void getScoreAndDecision(Long evaluationId, Long userId, HrGradeEvaluationDetailRespVo detailVo) {
        // 查询当前用户的评分
        List<HrGradeEvaluationScore> scoreEntities = scoreMapper.selectList(
                new LambdaQueryWrapper<HrGradeEvaluationScore>()
                        .eq(HrGradeEvaluationScore::getEvaluationId, evaluationId)
                        .eq(HrGradeEvaluationScore::getEvaluatorId, userId));
        if (CollUtil.isNotEmpty(scoreEntities)) {
            detailVo.setScores(scoreEntities.stream().map(s -> {
                HrGradeEvaluationScoreVo vo = new HrGradeEvaluationScoreVo();
                vo.setId(s.getId());
                vo.setDimensionId(s.getDimensionId());
                vo.setScore(s.getScore());
                vo.setWeightedScore(s.getWeightedScore());
                return vo;
            }).collect(Collectors.toList()));
        }

        // 查询当前用户的决策
        HrGradeEvaluationDecision decisionEntity = decisionMapper.selectOne(
                new LambdaQueryWrapper<HrGradeEvaluationDecision>()
                        .eq(HrGradeEvaluationDecision::getEvaluationId, evaluationId)
                        .eq(HrGradeEvaluationDecision::getEvaluatorId, userId));
        if (decisionEntity != null) {
            HrGradeEvaluationDecisionVo decisionVo = new HrGradeEvaluationDecisionVo();
            decisionVo.setId(decisionEntity.getId());
            decisionVo.setDecision(decisionEntity.getDecision());
            decisionVo.setComment(decisionEntity.getComment());
            detailVo.setDecision(decisionVo);
        }
    }

    private void getSnapshots(HrGradeEvaluationDetailRespVo detailVo) {
        List<HrGradeApplicationStandardSnapshot> snapshots = snapshotMapper.selectList(
                new LambdaQueryWrapper<HrGradeApplicationStandardSnapshot>()
                        .eq(HrGradeApplicationStandardSnapshot::getApplicationId, detailVo.getApplicationId())
                        .orderByAsc(HrGradeApplicationStandardSnapshot::getSortOrder));
        detailVo.setDimensions(new ArrayList<>());
        if (CollUtil.isNotEmpty(snapshots)) {
            detailVo.setDimensions(snapshots.stream()
                    .map(snapshotService::convertSnapshot)
                    .collect(Collectors.toList()));
        }
    }

    /**
     * 保存评估数据（修改委员会成员、评分、决策）
     * 负责人：可修改委员会成员 + 评分
     * 评委：只能评分
     *
     * @param saveVo 保存请求VO
     * @return 是否保存成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> save(HrGradeEvaluationSaveVo saveVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long evaluationId = saveVo.getEvaluationId();
        HrGradeEvaluation evaluation = baseMapper.selectById(evaluationId);
        if (evaluation == null) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        if (PcsFlowStateEnum.REJECTED.getCode().equals(evaluation.getFlowStatus())) {
            evaluation.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        }
        // 仅未评估和评估中状态可修改
        if (evaluation.getStatus() != null && evaluation.getStatus() > HrGradeEvaluationStatusEnum.EVALUATING.getVal()) {
            return BaseResult.ofFail(HrErrorCode.HR_GRADE_EVALUATION_CANNOT_SCORE);
        }

        // 获取数据库中的委员会成员
        List<HrGradeEvaluationMember> oldMembers = memberMapper.selectList(
                new LambdaQueryWrapper<HrGradeEvaluationMember>()
                        .eq(HrGradeEvaluationMember::getEvaluationId, evaluationId));
        Map<Boolean, List<HrGradeEvaluationMember>> oldMemberGroupByMap = oldMembers.stream()
                .collect(Collectors.partitioningBy(m -> m.getType().equals(HrGradeEvaluationMemberTypeEnum.RESPONSIBLE.getVal())));
        Set<Long> oldResponsibleIds = oldMemberGroupByMap.get(true).stream()
                .map(HrGradeEvaluationMember::getUserId).collect(Collectors.toSet());
        Set<Long> oldCommitteeIds = oldMemberGroupByMap.get(false).stream()
                .map(HrGradeEvaluationMember::getUserId).collect(Collectors.toSet());

        boolean isResponsible = oldResponsibleIds.contains(user.getUserId()) || withinScopeOfAuthority(user, oldResponsibleIds);
        boolean isCommittee = oldCommitteeIds.contains(user.getUserId());

        // 非成员无权限
        if (!isResponsible && !isCommittee) {
            return BaseResult.ofFail(HrErrorCode.HR_GRADE_EVALUATION_CANNOT_MODIFY);
        }

        // 负责人可修改委员会成员
        // 是否需要评分
        boolean hasScore = true;
        if (isResponsible && CollUtil.isNotEmpty(saveVo.getMembers())) {
            // 校验新成员列表中必须包含至少一个负责人
            boolean hasResponsible = saveVo.getMembers().stream()
                    .anyMatch(m -> HrGradeEvaluationMemberTypeEnum.RESPONSIBLE.getVal().equals(m.getType()));
            if (!hasResponsible) {
                return BaseResult.ofFail(HrErrorCode.HR_GRADE_EVALUATION_RESPONSIBLE_REQUIRED);
            }
            boolean removeCurrentUser = doReplaceMembers(saveVo, evaluation, oldMembers, user);
            hasScore = !removeCurrentUser;
        }
        if (hasScore) {
            // 校验评分值域
            if (CollUtil.isNotEmpty(saveVo.getScores())) {
                Integer scoreType = getScoreType(evaluation);
                BigDecimal maxScore = HrGradeScoreTypeEnum.CUSTOM.getVal().equals(scoreType)
                        ? evaluation.getCustomTotalScore()
                        : BigDecimal.valueOf(5);
                for (HrGradeEvaluationScoreVo scoreVo : saveVo.getScores()) {
                    if (scoreVo.getScore() == null
                            || scoreVo.getScore().compareTo(BigDecimal.ZERO) < 0
                            || (maxScore != null && scoreVo.getScore().compareTo(maxScore) > 0)) {
                        return BaseResult.ofFail(HrErrorCode.HR_GRADE_EVALUATION_SCORE_OUT_OF_RANGE);
                    }
                }
            }
            // 校验决策值
            if (saveVo.getDecision() != null && saveVo.getDecision().getDecision() != null) {
                boolean validDecision = Arrays.stream(HrGradeEvaluationDecisionEnum.values())
                        .anyMatch(e -> e.getVal().equals(saveVo.getDecision().getDecision()));
                if (!validDecision) {
                    return BaseResult.ofFail(HrErrorCode.HR_GRADE_EVALUATION_DECISION_INVALID);
                }
            }
            // 负责人和评委都可评分
            if (CollUtil.isNotEmpty(saveVo.getScores()) || saveVo.getDecision() != null) {
                doScore(evaluation, saveVo, user);
            }
        }

        // 7. 判断评估状态，如果不是评估中，更新为评估中
        if (evaluation.getStatus() == null || evaluation.getStatus().equals(HrGradeEvaluationStatusEnum.NOT_EVALUATED.getVal())) {
            evaluation.setStatus(HrGradeEvaluationStatusEnum.EVALUATING.getVal());
        }

        // 8. 计算所有评委的平均总分并更新evaluation.totalScore
        BigDecimal finalTotalScore = calculateTotalScore(evaluationId);
        evaluation.setTotalScore(finalTotalScore);
        baseMapper.updateById(evaluation);

        return BaseResult.ofSuccess(true);
    }

    /**
     * 替换委员会成员（内部方法）
     * 对比新旧成员，有变更则删除旧成员→插入新成员
     * 删除被替换用户的评分/决策/记录，发送通知
     *
     * @param saveVo     保存请求VO（含members列表）
     * @param evaluation 评估详情
     * @param oldMembers 数据库中的旧成员列表
     * @param user       当前用户
     */
    private boolean doReplaceMembers(HrGradeEvaluationSaveVo saveVo, HrGradeEvaluation evaluation, List<HrGradeEvaluationMember> oldMembers, SecurityUserInfo user) {
        Long evaluationId = saveVo.getEvaluationId();
        List<HrGradeEvaluationMemberReqVo> newMembers = saveVo.getMembers();

        // 1. 新旧成员按 type 分组
        // 旧负责人
        Set<Long> oldResponsibleIds = oldMembers.stream()
                .filter(m -> HrGradeEvaluationMemberTypeEnum.RESPONSIBLE.getVal().equals(m.getType()))
                .map(HrGradeEvaluationMember::getUserId)
                .collect(Collectors.toSet());
        // 旧委员
        Set<Long> oldCommitteeIds = oldMembers.stream()
                .filter(m -> HrGradeEvaluationMemberTypeEnum.COMMITTEE.getVal().equals(m.getType()))
                .map(HrGradeEvaluationMember::getUserId)
                .collect(Collectors.toSet());
        // 新负责人
        Set<Long> newResponsibleIds = newMembers.stream()
                .filter(m -> HrGradeEvaluationMemberTypeEnum.RESPONSIBLE.getVal().equals(m.getType()))
                .map(HrGradeEvaluationMemberReqVo::getUserId)
                .collect(Collectors.toSet());
        // 新委员
        Set<Long> newCommitteeIds = newMembers.stream()
                .filter(m -> HrGradeEvaluationMemberTypeEnum.COMMITTEE.getVal().equals(m.getType()))
                .map(HrGradeEvaluationMemberReqVo::getUserId)
                .collect(Collectors.toSet());

        // 2. 计算新增/删除的负责人和委员
        // 新增的负责人（在 newResponsibleIds 中，不在 oldResponsibleIds 中）
        Set<Long> addedResponsibleIds = newResponsibleIds.stream()
                .filter(id -> !oldResponsibleIds.contains(id))
                .collect(Collectors.toSet());
        // 删除的负责人（在 oldResponsibleIds 中，不在 newResponsibleIds 中）
        Set<Long> removedResponsibleIds = oldResponsibleIds.stream()
                .filter(id -> !newResponsibleIds.contains(id))
                .collect(Collectors.toSet());
        // 新增的委员
        Set<Long> addedCommitteeIds = newCommitteeIds.stream()
                .filter(id -> !oldCommitteeIds.contains(id))
                .collect(Collectors.toSet());
        // 删除的委员
        Set<Long> removedCommitteeIds = oldCommitteeIds.stream()
                .filter(id -> !newCommitteeIds.contains(id))
                .collect(Collectors.toSet());

        // 3. 判断是否有变更
        boolean changed = CollUtil.isNotEmpty(addedResponsibleIds) || CollUtil.isNotEmpty(removedResponsibleIds)
                || CollUtil.isNotEmpty(addedCommitteeIds) || CollUtil.isNotEmpty(removedCommitteeIds);
        if (!changed) {
            return false;
        }

        // 4. 删除旧成员 + 插入新成员
        memberMapper.delete(new LambdaQueryWrapper<HrGradeEvaluationMember>()
                .eq(HrGradeEvaluationMember::getEvaluationId, evaluationId));
        List<HrGradeEvaluationMember> newMemberEntities = new ArrayList<>();
        for (HrGradeEvaluationMemberReqVo reqVo : newMembers) {
            HrGradeEvaluationMember member = new HrGradeEvaluationMember();
            member.setId(IdWorker.getId());
            member.setEvaluationId(evaluationId);
            member.setUserId(reqVo.getUserId());
            member.setType(reqVo.getType());
            member.setTenantId(user.getTenantId());
            member.setOrgId(user.getOrgId());
            newMemberEntities.add(member);
        }
        if (CollUtil.isNotEmpty(newMemberEntities)) {
            memberMapper.insertBatch(newMemberEntities);
        }

        // 5. 删除被替换用户的评分、决策和记录
        // 被移除的用户
        Set<Long> removedUserIds = new HashSet<>(removedResponsibleIds);
        removedUserIds.addAll(removedCommitteeIds);
        // 需要删除数据的用户：被移除的 + 角色变更的
        Set<Long> needCleanDataIds = new HashSet<>(removedUserIds);
        if (CollUtil.isNotEmpty(needCleanDataIds)) {
            scoreMapper.delete(new LambdaQueryWrapper<HrGradeEvaluationScore>()
                    .eq(HrGradeEvaluationScore::getEvaluationId, evaluationId)
                    .in(HrGradeEvaluationScore::getEvaluatorId, needCleanDataIds));
            decisionMapper.delete(new LambdaQueryWrapper<HrGradeEvaluationDecision>()
                    .eq(HrGradeEvaluationDecision::getEvaluationId, evaluationId)
                    .in(HrGradeEvaluationDecision::getEvaluatorId, needCleanDataIds));
            recordMapper.delete(new LambdaQueryWrapper<HrGradeEvaluationRecord>()
                    .eq(HrGradeEvaluationRecord::getEvaluationId, evaluationId)
                    .in(HrGradeEvaluationRecord::getEvaluatorId, needCleanDataIds));
        }

        // 6. 发送通知
        try {
            String employeeName = getEmployeeNameByEvaluation(evaluation);
            // 新增成员通知
            Set<Long> addedUserIds = new HashSet<>(addedResponsibleIds);
            addedUserIds.addAll(addedCommitteeIds);
            List<Long> addedNotifyIds = addedUserIds.stream()
                    .filter(id -> !oldResponsibleIds.contains(id))
                    .filter(id -> !id.equals(user.getUserId()))
                    .collect(Collectors.toList());
            sendAddMemberNotification(evaluation, addedNotifyIds, employeeName);
            // 被移除成员通知
            List<Long> removedNotifyIds = removedUserIds.stream()
                    .filter(id -> !newResponsibleIds.contains(id))
                    .filter(id -> !id.equals(user.getUserId()))
                    .collect(Collectors.toList());
            sendRemoveMemberNotification(evaluation, removedNotifyIds);
        } catch (Exception e) {
            log.error("替换成员通知发送失败, evaluationId=" + evaluationId, e);
        }
        return removedUserIds.contains(user.getUserId());
    }

    /**
     * 发送新增成员通知
     *
     * @param evaluation   评估实体
     * @param notifyIds    接收人ID列表（已排除当前用户）
     * @param employeeName 被评估人姓名
     */
    private void sendAddMemberNotification(HrGradeEvaluation evaluation, List<Long> notifyIds, String employeeName) {
        if (CollUtil.isEmpty(notifyIds)) {
            return;
        }
        MessagePushParam pushParam = new MessagePushParam(notifyIds, evaluation.getTenantId(), evaluation.getOrgId());
        pushParam.setBodyParam(new MessageBodyParam(new Object[]{employeeName, evaluation.getEvaluationCode()}));
        pushParam.addMessageJump(evaluation.getId(), BizSourceBillTypeEnum.RANK_EVALUATION,
                evaluation.getEvaluationCode(), null);
        MessagePushUtil.asyncPushMessage(MessageKeyEnum.GRADE_EVALUATION_ASSIGN_MSG, pushParam);
    }

    /**
     * 发送被移除成员通知
     *
     * @param evaluation 评估实体
     * @param notifyIds  接收人ID列表（已排除当前用户）
     */
    private void sendRemoveMemberNotification(HrGradeEvaluation evaluation, List<Long> notifyIds) {
        if (CollUtil.isEmpty(notifyIds)) {
            return;
        }
        MessagePushParam pushParam = new MessagePushParam(notifyIds, evaluation.getTenantId(), evaluation.getOrgId());
        pushParam.setBodyParam(new MessageBodyParam(new Object[]{evaluation.getEvaluationCode()}));
        MessagePushUtil.asyncPushMessage(MessageKeyEnum.GRADE_EVALUATION_MEMBER_REPLACED_MSG, pushParam);
    }

    /**
     * 发送角色变更成员通知（负责人 ↔ 委员）
     *
     * @param evaluation 评估实体
     * @param notifyIds  接收人ID列表（已排除当前用户）
     */
    private void sendRoleChangeMemberNotification(HrGradeEvaluation evaluation, List<Long> notifyIds) {
        if (CollUtil.isEmpty(notifyIds)) {
            return;
        }
        MessagePushParam pushParam = new MessagePushParam(notifyIds, evaluation.getTenantId(), evaluation.getOrgId());
        pushParam.setBodyParam(new MessageBodyParam(new Object[]{evaluation.getEvaluationCode()}));
        MessagePushUtil.asyncPushMessage(MessageKeyEnum.GRADE_EVALUATION_MEMBER_REPLACED_MSG, pushParam);
    }

    /**
     * 评分+决策（内部方法）
     * 保存/更新单个维度评分+加权得分
     * 保存/更新决策，分值变化时记录评估记录并通知
     *
     * @param evaluation 评估实体
     * @param saveVo     保存请求VO（含scores列表、decision）
     * @param user       当前用户
     */
    private void doScore(HrGradeEvaluation evaluation, HrGradeEvaluationSaveVo saveVo, SecurityUserInfo user) {
        Long evaluationId = evaluation.getId();
        Integer scoreType = getScoreType(evaluation);

        // 1. 保存/更新决策
        HrGradeEvaluationDecisionVo decisionVo = saveVo.getDecision();
        if (decisionVo != null && decisionVo.getDecision() != null) {
            HrGradeEvaluationDecision decisionEntity = decisionMapper.selectOne(
                    new LambdaQueryWrapper<HrGradeEvaluationDecision>()
                            .eq(HrGradeEvaluationDecision::getEvaluationId, evaluationId)
                            .eq(HrGradeEvaluationDecision::getEvaluatorId, user.getUserId()));
            if (decisionEntity == null) {
                decisionEntity = new HrGradeEvaluationDecision();
                decisionEntity.setId(IdWorker.getId());
                decisionEntity.setEvaluationId(evaluationId);
                decisionEntity.setEvaluatorId(user.getUserId());
                decisionEntity.setDecision(decisionVo.getDecision());
                decisionEntity.setComment(decisionVo.getComment());
                decisionEntity.setTenantId(user.getTenantId());
                decisionEntity.setOrgId(user.getOrgId());
                decisionMapper.insert(decisionEntity);
            } else {
                decisionEntity.setDecision(decisionVo.getDecision());
                decisionEntity.setComment(decisionVo.getComment());
                decisionMapper.updateById(decisionEntity);
            }
        }

        // 2. 计算本次保存的评分总分
        if (CollUtil.isNotEmpty(saveVo.getScores())) {
            BigDecimal newTotalScore = BigDecimal.ZERO;
            List<HrGradeEvaluationScore> newScores = new ArrayList<>();
            for (HrGradeEvaluationScoreVo scoreVo : saveVo.getScores()) {
                Integer weight = scoreVo.getWeight() != null ? scoreVo.getWeight() : getDimensionWeight(evaluationId, scoreVo.getDimensionId());
                BigDecimal weightedScore = calculateWeightedScore(scoreVo.getScore(), weight, scoreType);
                scoreVo.setWeightedScore(weightedScore);
                newTotalScore = newTotalScore.add(weightedScore);
                HrGradeEvaluationScore scoreEntity = new HrGradeEvaluationScore();
                scoreEntity.setId(IdWorker.getId());
                scoreEntity.setEvaluationId(evaluationId);
                scoreEntity.setDimensionId(scoreVo.getDimensionId());
                scoreEntity.setEvaluatorId(user.getUserId());
                scoreEntity.setScore(scoreVo.getScore());
                scoreEntity.setWeightedScore(scoreVo.getWeightedScore());
                scoreEntity.setTenantId(user.getTenantId());
                scoreEntity.setOrgId(user.getOrgId());
                newScores.add(scoreEntity);
            }
            // 3. 查询数据库最新一条评估记录的总分
            BigDecimal oldTotalScore = null;
            HrGradeEvaluationRecord latestRecord = recordMapper.selectOne(
                    new LambdaQueryWrapper<HrGradeEvaluationRecord>()
                            .eq(HrGradeEvaluationRecord::getEvaluationId, evaluationId)
                            .eq(HrGradeEvaluationRecord::getEvaluatorId, user.getUserId())
                            .orderByDesc(HrGradeEvaluationRecord::getCreateTime)
                            .last("LIMIT 1"));
            if (latestRecord != null) {
                oldTotalScore = latestRecord.getTotalScore();
            }

            // 4. 总分不同（或无记录）→ 新增一条评估记录；总分相同但有决策 → 更新最新记录的决策
            boolean totalChanged = oldTotalScore == null || AmountUtil.setSevenDecimalPlaces(oldTotalScore).compareTo(AmountUtil.setSevenDecimalPlaces(newTotalScore)) != 0;
            if (totalChanged) {
                HrGradeEvaluationRecord record = new HrGradeEvaluationRecord();
                record.setId(IdWorker.getId());
                record.setEvaluationId(evaluationId);
                record.setEvaluatorId(user.getUserId());
                record.setTotalScore(newTotalScore);
                if (decisionVo != null) {
                    record.setDecision(decisionVo.getDecision());
                    record.setComment(decisionVo.getComment());
                }
                record.setOrgId(user.getOrgId());
                record.setTenantId(user.getTenantId());
                record.setCreateBy(user.getUserId());
                record.setCreateTime(new Date());
                recordMapper.insert(record);
            } else if (decisionVo != null && latestRecord != null) {
                // 总分没变但有决策提交 → 更新最新记录的决策字段
                latestRecord.setDecision(decisionVo.getDecision());
                latestRecord.setComment(decisionVo.getComment());
                recordMapper.updateById(latestRecord);
            }

            // 5. 删除原评分明细，批量保存新评分明细
            scoreMapper.delete(new LambdaQueryWrapper<HrGradeEvaluationScore>()
                    .eq(HrGradeEvaluationScore::getEvaluationId, evaluationId)
                    .eq(HrGradeEvaluationScore::getEvaluatorId, user.getUserId()));
            scoreMapper.insert(newScores);
            // 6. 总分变化时通知 + 检查全部完成
            if (totalChanged) {
                sendScoreNotification(evaluation, user, false);
                List<HrGradeEvaluationMember> allMembers = memberMapper.selectList(
                        new LambdaQueryWrapper<HrGradeEvaluationMember>()
                                .eq(HrGradeEvaluationMember::getEvaluationId, evaluationId));
                Long totalScoredCount = scoreMapper.selectCount(
                        new LambdaQueryWrapper<HrGradeEvaluationScore>()
                                .eq(HrGradeEvaluationScore::getEvaluationId, evaluationId));
                Long dimensionCount = getDimensionCount(evaluation);
                long expectedScoreCount = (long) allMembers.size() * (dimensionCount != null ? dimensionCount : 0);
                boolean allScored = totalScoredCount != null && totalScoredCount >= expectedScoreCount && expectedScoreCount > 0;
                if (allScored) {
                    sendScoreNotification(evaluation, user, true);
                }
            }
            // 7.判断是否是负责人的上级
            List<HrGradeEvaluationMemberReqVo> members = saveVo.getMembers();
            Set<Long> responsibleIds = members.stream()
                    .filter(m -> m.getType().equals(HrGradeEvaluationMemberTypeEnum.RESPONSIBLE.getVal()))
                    .map(HrGradeEvaluationMemberReqVo::getUserId).collect(Collectors.toSet());
            if (!responsibleIds.contains(user.getUserId()) && withinScopeOfAuthority(user, responsibleIds)) {
                HrGradeEvaluationMember member = new HrGradeEvaluationMember();
                member.setId(IdWorker.getId());
                member.setEvaluationId(evaluationId);
                member.setUserId(user.getUserId());
                member.setType(HrGradeEvaluationMemberTypeEnum.RESPONSIBLE.getVal());
                member.setTenantId(user.getTenantId());
                member.setOrgId(user.getOrgId());
                memberMapper.insert(member);
            }
        }
    }

    /**
     * 获取维度权重
     */
    private Integer getDimensionWeight(Long evaluationId, Long dimensionId) {
        // 从快照中获取权重（itemId对应维度ID）
        HrGradeEvaluation evaluation = baseMapper.selectById(evaluationId);
        if (evaluation == null || evaluation.getApplicationId() == null) {
            return 0;
        }
        HrGradeApplicationStandardSnapshot snapshot = snapshotMapper.selectOne(
                new LambdaQueryWrapper<HrGradeApplicationStandardSnapshot>()
                        .eq(HrGradeApplicationStandardSnapshot::getApplicationId, evaluation.getApplicationId())
                        .eq(HrGradeApplicationStandardSnapshot::getItemId, dimensionId));
        return snapshot != null ? snapshot.getWeight() : 0;
    }

    /**
     * 发送评分通知给评估负责人
     *
     * @param allCompleted true=全部完成评分通知, false=单个评委评分通知
     */
    private void sendScoreNotification(HrGradeEvaluation evaluation, SecurityUserInfo scorer, boolean allCompleted) {
        List<HrGradeEvaluationMember> responsibleMembers = memberMapper.selectList(
                new LambdaQueryWrapper<HrGradeEvaluationMember>()
                        .eq(HrGradeEvaluationMember::getEvaluationId, evaluation.getId())
                        .eq(HrGradeEvaluationMember::getType, HrGradeEvaluationMemberTypeEnum.RESPONSIBLE.getVal()));
        if (CollUtil.isEmpty(responsibleMembers)) {
            return;
        }
        List<Long> responsibleIds = responsibleMembers.stream()
                .map(HrGradeEvaluationMember::getUserId)
                .filter(id -> !id.equals(scorer.getUserId()))
                .collect(Collectors.toList());
        if (CollUtil.isEmpty(responsibleIds)) {
            return;
        }
        try {
            MessagePushParam pushParam = new MessagePushParam(responsibleIds, evaluation.getTenantId(), evaluation.getOrgId());
            MessageKeyEnum messageKey;
            if (allCompleted) {
                // 全部完成: "{被评估人姓名}的职级评估{编号}已完成全部评分"
                String employeeName = getEmployeeNameByEvaluation(evaluation);
                pushParam.setBodyParam(new MessageBodyParam(
                        new Object[]{employeeName, evaluation.getEvaluationCode()}));
                messageKey = MessageKeyEnum.GRADE_EVALUATION_SCORE_ALL_MSG;
            } else {
                // 单个评分: "评委{姓名}已对职级评估{编号}评分，请知悉"
                pushParam.setBodyParam(new MessageBodyParam(
                        new Object[]{scorer.getRealName(), evaluation.getEvaluationCode()}));
                messageKey = MessageKeyEnum.GRADE_EVALUATION_SCORE_MSG;
            }
            pushParam.addMessageJump(evaluation.getId(), BizSourceBillTypeEnum.RANK_EVALUATION,
                    evaluation.getEvaluationCode(), scorer.getUserId());
            MessagePushUtil.asyncPushMessage(messageKey, pushParam);
        } catch (Exception e) {
            log.error("职级评估评分通知发送失败, evaluationId=" + evaluation.getId(), e);
        }
    }

    /**
     * 根据评估获取被评估人姓名（从申请快照获取）
     */
    private String getEmployeeNameByEvaluation(HrGradeEvaluation evaluation) {
        HrGradeApplication application = hrGradeApplicationService.getById(evaluation.getApplicationId());
        if (application == null) {
            return "";
        }
        return application.getEmployeeName() != null ? application.getEmployeeName() : "";
    }

    /**
     * 查询评估记录（按角色动态过滤可见性）
     * 负责人：看到所有记录
     * 委员：受职级设置控制（允许互看时可看其他评委最新一条，否则只看自己）
     * 申请人：受职级设置控制（允许看评分时可见，否则不可见）
     */
    public BaseResult<List<HrGradeEvaluationRecord>> getRecords(Long evaluationId) {
        SecurityUserInfo user = SecurityUtil.getUser();
        HrGradeEvaluation evaluation = baseMapper.selectById(evaluationId);
        if (evaluation == null) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        return BaseResult.ofSuccess(getRecordsWithSetting(evaluation, user));
    }

    /**
     * 查询评估记录（含可见性控制）
     * <p>
     * 可见性规则：
     * - 负责人/上级：已评分后，评估中只看自己，已结束/已关闭可看所有评委最新记录
     * - 委员：已评分后，评估中只看自己；已结束且允许互看可看他人最新记录；已关闭只看自己
     * - 被评估人：已结束 + 选项2不隐藏时可看所有评委最新记录；否则为空
     */
    public List<HrGradeEvaluationRecord> getRecordsWithSetting(HrGradeEvaluation evaluation, SecurityUserInfo user) {
        Long evaluationId = evaluation.getId();
        Long userId = user.getUserId();

        // 查询所有委员会成员
        List<HrGradeEvaluationMember> members = memberMapper.selectMembersWithUserName(Lists.newArrayList(evaluationId), null);
        Map<Boolean, List<HrGradeEvaluationMember>> membersByTypeMap = members.stream()
                .collect(Collectors.partitioningBy(r -> r.getType().equals(HrGradeEvaluationMemberTypeEnum.RESPONSIBLE.getVal())));
        List<HrGradeEvaluationMember> responsibleMembers = membersByTypeMap.get(true);
        List<HrGradeEvaluationMember> committeeMembers = membersByTypeMap.get(false);

        // 角色判定
        boolean isResponsible = responsibleMembers.stream().anyMatch(r -> r.getUserId().equals(userId));
        if (!isResponsible) {
            Set<Long> responsibleIds = responsibleMembers.stream().map(HrGradeEvaluationMember::getUserId).collect(Collectors.toSet());
            isResponsible = withinScopeOfAuthority(user, responsibleIds);
        }
        boolean isCommittee = committeeMembers.stream().anyMatch(r -> r.getUserId().equals(userId));
        boolean isApplicant = isApplicant(userId, evaluation);

        // 收集所有评估人ID
        Set<Long> allEvaluatorIds = new LinkedHashSet<>();
        responsibleMembers.forEach(m -> allEvaluatorIds.add(m.getUserId()));
        committeeMembers.forEach(m -> allEvaluatorIds.add(m.getUserId()));

        Integer status = evaluation.getStatus();
        boolean isEnded = isEvaluationEnded(status);
        List<HrGradeEvaluationRecord> records = new ArrayList<>();

        if (isResponsible) {
            // 评估负责人查看所有记录
            records = recordMapper.selectRecordsByEvaluationId(evaluationId);
        } else if (isCommittee) {
            // 自己全部记录
            List<HrGradeEvaluationRecord> myRecords = recordMapper.selectRecordsByEvaluationIdAndEvaluatorIds(evaluationId, Lists.newArrayList(userId));
            records.addAll(myRecords);
            boolean allowSee = isAllowCommitteeSee(evaluation.getEnabledParams());
            if (allowSee && isEnded) {
                List<Long> otherCommitteeIds = committeeMembers.stream()
                        .map(HrGradeEvaluationMember::getUserId)
                        .filter(id -> !id.equals(userId))
                        .collect(Collectors.toList());
                if (CollUtil.isNotEmpty(otherCommitteeIds)) {
                    List<HrGradeEvaluationRecord> latestOthers = recordMapper.selectLatestRecordsByEvaluators(evaluationId, otherCommitteeIds);
                    if (CollUtil.isNotEmpty(latestOthers)) {
                        records.addAll(latestOthers);
                        records.sort(Comparator.comparing(HrGradeEvaluationRecord::getCreateTime).reversed());
                    }
                }
            }
        } else if (isApplicant && isEnded) {
            // 被评估人
            if (isAllowEmployeeSeeDetail(evaluation.getEnabledParams())) {
                records = recordMapper.selectLatestRecordsByEvaluators(evaluationId, null);
            }
        } else if (!isResponsible && !isCommittee && !isApplicant) {
            records = recordMapper.selectLatestRecordsByEvaluators(evaluationId, null);
        }
        return records;
    }

    /**
     * 判断当前用户是否为申请人（从申请快照获取）
     */
    private boolean isApplicant(Long userId, HrGradeEvaluation evaluation) {
        HrGradeApplication application = hrGradeApplicationService.getById(evaluation.getApplicationId());
        if (application == null || application.getUserId() == null) {
            return false;
        }
        return userId.equals(application.getUserId());
    }

    /**
     * 提交评估（集成审批流）
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> submit(Long evaluationId, Long instanceId) {
        SecurityUserInfo user = SecurityUtil.getUser();
        HrGradeEvaluation evaluation = baseMapper.selectById(evaluationId);
        if (evaluation == null) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }

        // 校验评分完整性
        BaseResult<Object> validateResult = validateScoreCompleteness(evaluationId);
        if (!validateResult.isSuccess()) {
            return validateResult;
        }

        // 提交时状态设为审批中，最终状态由审批回调设置
        // totalScore已在save方法中计算好，直接使用
        evaluation.setStatus(HrGradeEvaluationStatusEnum.PENDING_APPROVAL.getVal());
        evaluation.setInstanceId(instanceId);
        evaluation.setSubmitDate(new Date());
        evaluation.setUpdateBy(user.getUserId());
        evaluation.setUpdateTime(new Date());
        baseMapper.updateById(evaluation);
        // 启动审批流程
        if (BizCommonCheckUtils.isEnableApproval(instanceId)) {
            processOperation.createProcess(buildSubmitParam(evaluation, user))
                    .addTrigger(PcsHiTriggerEnum.AGREE, this::approvePass)
                    .addTrigger(PcsHiTriggerEnum.REJECT, this::rejected)
                    .addTrigger(PcsHiTriggerEnum.RETURN, this::returned)
                    .setStateColumn(HrGradeEvaluation::getFlowStatus)
                    .start();
        } else {
            HrGradeApplication application = hrGradeApplicationService.getById(evaluation.getApplicationId());
            boolean isPass = determineResult(evaluation.getTotalScore(), evaluation.getPassLine(), application.getApplicationType());
            evaluation.setStatus(isPass ? HrGradeEvaluationStatusEnum.PASSED.getVal() : HrGradeEvaluationStatusEnum.FAILED.getVal());
            evaluation.setFlowStatus(PcsFlowStateEnum.EMPTY.getCode());
            evaluation.setFinishDate(new Date());
            baseMapper.updateById(evaluation);
            if (isPass) {
                updateArchiveAfterApproval(evaluation);
            }
            sendEvaluationCloseMessage(evaluation, isPass);
        }
        return BaseResult.ofSuccess();
    }


    /**
     * 撤回申请（仅审批中状态可撤回）
     * 撤回后flowStatus恢复为未提交
     *
     * @param id 申请ID
     * @return 是否撤回成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> withdraw(Long id) {
        HrGradeEvaluation entity = baseMapper.selectById(id);
        if (entity == null) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        if (entity.getFlowStatus() == null || !PcsFlowStateEnum.PENDING.getCode().equals(entity.getFlowStatus())) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        processOperation.cancel(id);
        entity.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        entity.setStatus(HrGradeEvaluationStatusEnum.EVALUATING.getVal());
        baseMapper.updateById(entity);
        return BaseResult.ofSuccess(true);
    }

    /**
     * 根据申请类型和合格分数线判定评估结果
     * 晋升：总分 > 合格分数线 → 通过
     * 降级：总分 < 合格分数线 → 通过
     * 平调：总分 ≥ 合格分数线 → 通过
     */
    private boolean determineResult(BigDecimal totalScore, BigDecimal passLine, Integer applicationType) {
        if (passLine == null || totalScore == null) {
            return false;
        }
        if (applicationType == null) {
            // 默认使用晋升逻辑
            return totalScore.compareTo(passLine) > 0;
        }
        if (applicationType.equals(HrGradeApplicationTypeEnum.PROMOTION.getVal())) {
            // 晋升：总分 > 合格分数线
            return totalScore.compareTo(passLine) > 0;
        } else if (applicationType.equals(HrGradeApplicationTypeEnum.DEMOTION.getVal())) {
            // 降级：总分 < 合格分数线
            return totalScore.compareTo(passLine) < 0;
        } else if (applicationType.equals(HrGradeApplicationTypeEnum.TRANSFER.getVal())) {
            // 平调：总分 ≥ 合格分数线
            return totalScore.compareTo(passLine) >= 0;
        }
        return false;
    }

    /**
     * 校验评分完整性
     * 1. 校验所有委员会成员是否都完成了评分
     * 2. 校验每个评委的评分维度数量是否完整
     * 3. 校验每个评委是否都提交了决策
     */
    private BaseResult<Object> validateScoreCompleteness(Long evaluationId) {
        // 查询所有委员会成员
        List<HrGradeEvaluationMember> members = memberMapper.selectMembersWithUserName(Lists.newArrayList(evaluationId), null);
        Long memberCount = members.stream().map(HrGradeEvaluationMember::getUserId).distinct().count();

        // 批量查询所有评委的评分数量
        Long scoreCount = recordMapper.countRecordsByEvaluator(evaluationId);

        // 批量查询所有评委的决策数量
        Long decisionCount = decisionMapper.countGroupByEvaluator(evaluationId);
        if (!scoreCount.equals(memberCount)) {
            return BaseResult.ofFail(HrErrorCode.HR_GRADE_EVALUATION_COMMITTEE_INCOMPLETE);
        }
        if (!decisionCount.equals(memberCount)) {
            return BaseResult.ofFail(HrErrorCode.HR_GRADE_EVALUATION_COMMITTEE_INCOMPLETE);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 关闭评估
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> close(Long evaluationId) {
        SecurityUserInfo user = SecurityUtil.getUser();
        HrGradeEvaluation evaluation = baseMapper.selectById(evaluationId);
        if (evaluation == null) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        // PRD：未评估(0)、评估中(1)可关闭
        if (evaluation.getStatus() != null && !(evaluation.getStatus().equals(HrGradeEvaluationStatusEnum.NOT_EVALUATED.getVal()) ||
                evaluation.getStatus().equals(HrGradeEvaluationStatusEnum.EVALUATING.getVal()))) {
            return BaseResult.ofFail(HrErrorCode.HR_GRADE_EVALUATION_CANNOT_CLOSE);
        }
        evaluation.setStatus(HrGradeEvaluationStatusEnum.CLOSED.getVal());
        evaluation.setUpdateBy(user.getUserId());
        baseMapper.updateById(evaluation);
        sendCloseNotification(evaluation, user);
        return BaseResult.ofSuccess(true);
    }

    /**
     * 关闭评估时发送通知给被评估人、评委、其他负责人
     * PRD：【职级评估】职级评估{编号}已被{操作人}关闭
     * 去重：同一用户优先保留负责人角色
     */
    private void sendCloseNotification(HrGradeEvaluation evaluation, SecurityUserInfo user) {
        Long operatorId = user.getUserId();
        HrGradeApplication application = hrGradeApplicationService.getById(evaluation.getApplicationId());
        if (application == null) {
            return;
        }
        // 评委和负责人去重 + 排除当前操作人
        List<HrGradeEvaluationMember> members = memberMapper.selectList(
                new LambdaQueryWrapper<HrGradeEvaluationMember>()
                        .eq(HrGradeEvaluationMember::getEvaluationId, evaluation.getId()));
        List<Long> memberIds = getUniqueMemberUserIds(members).stream()
                .filter(id -> !id.equals(operatorId))
                .collect(Collectors.toList());
        // 合并被评估人（使用快照中的userId，避免重复）
        Set<Long> notifyIdSet = new LinkedHashSet<>();
        if (application.getUserId() != null) {
            notifyIdSet.add(application.getUserId());
        }
        notifyIdSet.addAll(memberIds);
        if (notifyIdSet.isEmpty()) {
            return;
        }
        try {
            String operatorName = user.getRealName();
            MessagePushParam pushParam = new MessagePushParam(new ArrayList<>(notifyIdSet), evaluation.getTenantId(), evaluation.getOrgId());
            pushParam.setBodyParam(new MessageBodyParam(
                    new Object[]{evaluation.getEvaluationCode(), operatorName}));
            pushParam.addMessageJump(evaluation.getId(), BizSourceBillTypeEnum.RANK_EVALUATION,
                    evaluation.getEvaluationCode(), operatorId);
            MessagePushUtil.asyncPushMessage(MessageKeyEnum.GRADE_EVALUATION_CLOSED_MSG, pushParam);
        } catch (Exception e) {
            log.error("职级评估关闭通知发送失败, evaluationId=" + evaluation.getId(), e);
        }
    }

    /**
     * 审核通过回调 → 评估通过
     */
    public PcsBizEventResult approvePass(Long formId) {
        HrGradeEvaluation evaluation = getById(formId);
        evaluation.setFlowStatus(PcsFlowStateEnum.AGREED.getCode());
        evaluation.setStatus(HrGradeEvaluationStatusEnum.PASSED.getVal());
        evaluation.setFinishDate(new Date());
        evaluation.setUpdateBy(SecurityUtil.getUser().getUserId());
        evaluation.setUpdateTime(new Date());
        updateById(evaluation);

        updateArchiveAfterApproval(evaluation);
        sendEvaluationCloseMessage(evaluation, true);

        return PcsBizEventResult.success();
    }

    /**
     * 审核驳回回调 → 回到评估中
     * 驳回不结束评估，允许重新评分后再次提交，不发送未通过通知
     */
    public PcsBizEventResult rejected(Long formId) {
        HrGradeEvaluation evaluation = getById(formId);
        evaluation.setFlowStatus(PcsFlowStateEnum.REJECTED.getCode());
        evaluation.setStatus(HrGradeEvaluationStatusEnum.EVALUATING.getVal());
        evaluation.setUpdateBy(SecurityUtil.getUser().getUserId());
        evaluation.setUpdateTime(new Date());
        updateById(evaluation);
        return PcsBizEventResult.success();
    }

    /**
     * 审核拒绝回调 → 评估未通过
     */
    public PcsBizEventResult returned(Long formId) {
        HrGradeEvaluation evaluation = getById(formId);
        evaluation.setFlowStatus(PcsFlowStateEnum.RETURNED.getCode());
        evaluation.setStatus(HrGradeEvaluationStatusEnum.FAILED.getVal());
        evaluation.setFinishDate(new Date());
        evaluation.setUpdateBy(SecurityUtil.getUser().getUserId());
        evaluation.setUpdateTime(new Date());
        updateById(evaluation);
        sendEvaluationCloseMessage(evaluation, false);
        return PcsBizEventResult.success();
    }

    private PcsSubmitParam buildSubmitParam(HrGradeEvaluation data, SecurityUserInfo user) {
        PcsSubmitParam param = new PcsSubmitParam();
        param.setModelId(data.getInstanceId());
        param.setFormId(data.getId());
        param.setFormCode(data.getEvaluationCode());
        param.setPreparedBy(user.getUserId());
        param.setBillType(BizSourceBillTypeEnum.RANK_EVALUATION.getValue());
        param.setBizFormData(data);
        return param;
    }

// ==================== 评分计算 ====================

    /**
     * 获取评估关联的维度数量
     */
    private Long getDimensionCount(HrGradeEvaluation evaluation) {
        HrGradeApplication application = hrGradeApplicationService.getById(evaluation.getApplicationId());
        if (application == null) {
            return 0L;
        }
        return snapshotMapper.selectCount(
                new LambdaQueryWrapper<HrGradeApplicationStandardSnapshot>()
                        .eq(HrGradeApplicationStandardSnapshot::getApplicationId, application.getId()));
    }

    /**
     * 获取评估的分制类型（从评估表冻结字段读取，不再查设置表）
     *
     * @param evaluation 评估实体
     * @return 1-5分制，2-自定义分制
     */
    private Integer getScoreType(HrGradeEvaluation evaluation) {
        return evaluation.getScoreType() != null
                ? evaluation.getScoreType()
                : HrGradeScoreTypeEnum.FIVE_POINT.getVal();
    }

    /**
     * 根据分制类型计算加权得分
     * 5分制：维度得分 = 评分 × 权重
     * 自定义：维度得分 = 填写分值
     */
    private BigDecimal calculateWeightedScore(BigDecimal score, Integer weight, Integer scoreType) {
        if (score == null || weight == null) {
            return BigDecimal.ZERO;
        }
        if (HrGradeScoreTypeEnum.CUSTOM.getVal().equals(scoreType)) {
            // 自定义分制：维度得分 = 填写分值
            return score;
        }
        // 5分制：维度得分 = 评分 × 权重
        return AmountUtil.multiplySevenPlaces(score, AmountUtil.multiplySevenPlaces(BigDecimal.valueOf(weight), new BigDecimal("0.01")));
    }

    private BigDecimal calculateTotalScore(Long evaluationId) {
        // 批量查询所有评分，按evaluatorId分组汇总，避免N+1查询
        List<HrGradeEvaluationScore> allScores = scoreMapper.selectList(
                new LambdaQueryWrapper<HrGradeEvaluationScore>()
                        .eq(HrGradeEvaluationScore::getEvaluationId, evaluationId));
        // 按评委ID分组汇总加权得分
        Map<Long, BigDecimal> evaluatorScoreMap = allScores.stream()
                .collect(Collectors.groupingBy(HrGradeEvaluationScore::getEvaluatorId,
                        Collectors.reducing(BigDecimal.ZERO,
                                HrGradeEvaluationScore::getWeightedScore,
                                BigDecimal::add)));
        if (evaluatorScoreMap.isEmpty()) {
            return BigDecimal.ZERO;
        }
        BigDecimal sum = evaluatorScoreMap.values().stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        // PRD：最终评估总分 = Σ(每位评委的评估总分) ÷ 评委人数
        return sum.divide(BigDecimal.valueOf(evaluatorScoreMap.keySet().size()), 2, RoundingMode.HALF_UP);
    }

    /**
     * 判断是否允许评委互看评分明细
     * enabledParams不包含COMMITTEE_MUTUAL_HIDDEN时为可见，即允许互看
     */
    private boolean isAllowCommitteeSee(String enabledParams) {
        List<Integer> params = getEnabledParams(enabledParams);
        return !params.contains(HrReviewParamEnum.COMMITTEE_MUTUAL_HIDDEN.getCode());
    }

    /**
     * 判断是否允许被评估人查看评分明细（含评分、决策、意见）
     * enabledParams不包含EMPLOYEE_DETAIL_HIDDEN时为可见
     */
    private boolean isAllowEmployeeSeeDetail(String enabledParams) {
        List<Integer> params = getEnabledParams(enabledParams);
        return !params.contains(HrReviewParamEnum.EMPLOYEE_DETAIL_HIDDEN.getCode());
    }

    /**
     * 判断是否允许被评估人查看评估总分
     * enabledParams包含EMPLOYEE_TOTAL_VISIBLE时为可见
     */
    private boolean isAllowEmployeeSeeTotalScore(String enabledParams) {
        List<Integer> params = getEnabledParams(enabledParams);
        return params.contains(HrReviewParamEnum.EMPLOYEE_TOTAL_VISIBLE.getCode());
    }

    /**
     * 获取评估的可见性参数（从评估表冻结字段读取，不再查设置表）
     */
    private List<Integer> getEnabledParams(String enabledParams) {
        if (StrUtil.isNotBlank(enabledParams)) {
            return JSONUtil.toList(enabledParams, Integer.class);
        }
        return Collections.emptyList();
    }

    /**
     * 判断评估是否已结束（已通过/未通过）
     */
    private boolean isEvaluationEnded(Integer status) {
        return HrGradeEvaluationStatusEnum.PASSED.getVal().equals(status)
                || HrGradeEvaluationStatusEnum.FAILED.getVal().equals(status);
    }

    /**
     * 判断评估评估中（已通过/未通过）
     */
    private boolean isEvaluated(Integer status) {
        return HrGradeEvaluationStatusEnum.PENDING_APPROVAL.getVal().equals(status)
                || isEvaluationEnded(status) || HrGradeEvaluationStatusEnum.CLOSED.getVal().equals(status);
    }

// ==================== 评估通过后更新职级档案 ====================

    /**
     * 评估通过后更新职级档案
     * 1. 通过评估关联申请获取档案ID和目标职级ID
     * 2. 在档案从表中新增或更新该职级的生效日期
     * 3. 根据等级映射规则计算并更新主职级
     */
    private void updateArchiveAfterApproval(HrGradeEvaluation evaluation) {
        HrGradeApplication application = hrGradeApplicationService.getById(evaluation.getApplicationId());
        if (application == null || application.getArchiveId() == null) {
            log.warn("评估通过但未找到关联申请或档案, evaluationId=" + evaluation.getId()
                    + ", applicationId=" + evaluation.getApplicationId());
            return;
        }
        Long archiveId = application.getArchiveId();
        Long currentArchiveLevelId = application.getCurrentArchiveLevelId();
        Long targetLevelId = application.getTargetLevelId();

        // 1. 更新或新增职级档案记录
        HrGradeArchiveLevel existLevel = archiveLevelMapper.selectOne(
                new LambdaQueryWrapper<HrGradeArchiveLevel>()
                        .eq(HrGradeArchiveLevel::getArchiveId, archiveId)
                        .eq(HrGradeArchiveLevel::getId, currentArchiveLevelId));

        if (existLevel == null) {
            return;
        }
        existLevel.setLevelId(targetLevelId);
        existLevel.setEffectiveDate(evaluation.getFinishDate());
        archiveLevelMapper.updateById(existLevel);

        // 保存目标职级到变更表（从职级表关联通道表获取 channel_category，changeType 取申请类型）
        SecurityUserInfo user = SecurityUtil.getUser();
        hrGradeLevelChangeService.saveChange(archiveId, targetLevelId, existLevel.getId(), evaluation.getFinishDate(), 0, application.getApplicationType(), existLevel.getSortOrder(), user);

        // 2. 根据等级映射计算主职级
        hrGradeArchiveService.updatePrimaryLevel(archiveId);

        log.debug("评估通过, 已更新职级档案, archiveId=" + archiveId + ", levelId=" + targetLevelId);
    }

    /**
     * 成员去重：同一用户优先保留负责人角色
     * 如果同一用户既是负责人又是委员，只保留负责人
     *
     * @param members 成员列表
     * @return 去重后的用户ID列表
     */
    private List<Long> getUniqueMemberUserIds(List<HrGradeEvaluationMember> members) {
        if (CollUtil.isEmpty(members)) {
            return new ArrayList<>();
        }
        Map<Long, HrGradeEvaluationMember> uniqueMap = new HashMap<>();
        for (HrGradeEvaluationMember m : members) {
            uniqueMap.merge(m.getUserId(), m, (existing, newVal) ->
                    HrGradeEvaluationMemberTypeEnum.RESPONSIBLE.getVal().equals(newVal.getType()) ? newVal : existing
            );
        }
        return new ArrayList<>(uniqueMap.keySet());
    }

    /**
     * 评估关闭/通过时发送通知给被评估人
     */
    private void sendEvaluationCloseMessage(HrGradeEvaluation evaluation, boolean passed) {
        HrGradeApplication application = hrGradeApplicationService.getById(evaluation.getApplicationId());
        if (application == null) {
            return;
        }
        try {
            MessagePushParam pushParam = new MessagePushParam(
                    Collections.singletonList(application.getUserId()),
                    evaluation.getTenantId(), evaluation.getOrgId());
            HrGradeApplicationTypeEnum applicationTypeEnum = HrGradeApplicationTypeEnum.getByVal(application.getApplicationType());
            String applicationTypeStr = Objects.nonNull(applicationTypeEnum) ? applicationTypeEnum.getDesc() : "";
            String statusText = applicationTypeStr + (passed ? "已通过" : "未通过");
            pushParam.setBodyParam(new MessageBodyParam(
                    new Object[]{evaluation.getEvaluationCode(), statusText}));
            pushParam.addMessageJump(evaluation.getId(), BizSourceBillTypeEnum.RANK_EVALUATION,
                    evaluation.getEvaluationCode(), evaluation.getCreateBy());
            MessagePushUtil.asyncPushMessage(MessageKeyEnum.GRADE_EVALUATION_CLOSE_MSG, pushParam);
        } catch (Exception e) {
            log.error("职级评估结果通知发送失败, evaluationId=" + evaluation.getId(), e);
        }
    }

    private void buildPageReq(HrGradeEvaluationReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (Objects.isNull(reqVo.getOrgId())) {
            reqVo.setOrgId(user.getOrgId());
        }
        if (Objects.isNull(reqVo.getUserId())) {
            reqVo.setUserId(user.getUserId());
        }
        if (Objects.nonNull(reqVo.getEndDate())) {
            reqVo.setEndDate(DateUtil.endOfDay(reqVo.getEndDate()));
        }
    }

    /**
     * 加载评估记录并填充可修改标志（canUpdate）
     * <p>可见他人记录时加载所有评估人最新一条；否则仅加载自己的；无可见记录时保持null</p>
     * <p>canUpdate规则：被评估人/非可改状态全false；负责人及上级可改负责人成员记录；评委仅改自己</p>
     *
     * @param records       记录
     * @param detailVo      评估详情（设置records、读取id/status）
     * @param userId        当前登录人ID
     * @param isResponsible 是否负责人及上级
     * @param isCommittee   是否评委
     * @param isApplicant   是否被评估人
     */
    private void fillRecordsCanUpdate(List<HrGradeEvaluationRecord> records, HrGradeEvaluationDetailRespVo detailVo, Long userId,
                                      boolean isResponsible, boolean isCommittee, boolean isApplicant) {

        // 无可见记录时保持原值（null），不设置canUpdate
        if (CollUtil.isEmpty(records)) {
            return;
        }
        // 填充可修改标志（与save状态校验一致：仅未评估/评估中可改）
        Integer status = detailVo.getStatus();
        boolean inProgress = status <= HrGradeEvaluationStatusEnum.EVALUATING.getVal();
        List<HrGradeEvaluationRecordRespVo> results = new ArrayList<>();
        for (HrGradeEvaluationRecord r : records) {
            HrGradeEvaluationRecordRespVo hrGradeEvaluationRecordRespVo = new HrGradeEvaluationRecordRespVo();
            BeanUtils.copyProperties(r, hrGradeEvaluationRecordRespVo);
            if (isApplicant || !inProgress) {
                // 被评估人 / 非可改状态 → 全部不可改
                hrGradeEvaluationRecordRespVo.setCanUpdate(false);
            } else if (isResponsible) {
                // 负责人 → 可改负责人成员记录
                hrGradeEvaluationRecordRespVo.setCanUpdate(userId.equals(r.getEvaluatorId()));
            } else if (isCommittee) {
                // 评委 → 仅可改自己的记录
                hrGradeEvaluationRecordRespVo.setCanUpdate(userId.equals(r.getEvaluatorId()));
            } else {
                hrGradeEvaluationRecordRespVo.setCanUpdate(false);
            }
            results.add(hrGradeEvaluationRecordRespVo);
        }
        detailVo.setRecords(results);
    }

    /**
     * 是否在权限范围之内
     *
     * @param user    当前登录人
     * @param userIds 人员id集合
     * @return 是否在权限范围之内
     */
    private boolean withinScopeOfAuthority(SecurityUserInfo user, Set<Long> userIds) {
        if (user.isOrgGeneralManager()) {
            return true;
        }
        Set<Long> authScope = userAuthScopeService.getScopeAsLeaderWithSub(user.getOrgId(), user.getUserId());
        return userIds.stream().anyMatch(authScope::contains);
    }
}
