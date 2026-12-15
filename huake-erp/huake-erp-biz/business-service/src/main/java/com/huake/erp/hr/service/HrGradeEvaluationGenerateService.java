package com.huake.erp.hr.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.HrGradeEvaluationMemberMapper;
import com.huake.erp.hr.entity.HrGradeApplication;
import com.huake.erp.hr.entity.HrGradeEvaluation;
import com.huake.erp.hr.entity.HrGradeEvaluationMember;
import com.huake.erp.hr.enums.HrGradeEvaluationMemberTypeEnum;
import com.huake.erp.hr.enums.HrGradeEvaluationStatusEnum;
import com.huake.erp.hr.enums.HrGradeScoreTypeEnum;
import com.huake.erp.hr.vo.req.HrGradeSettingVo;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 职级评估生成服务
 * 从HrGradeApplicationService中提取，解决循环依赖问题
 *
 * @author lwk
 * @since 2026-07-08
 */
@Slf4j
@Service
public class HrGradeEvaluationGenerateService {

    @Resource
    private HrGradeEvaluationService hrGradeEvaluationService;

    @Resource
    private HrGradeSettingService hrGradeSettingService;

    @Resource
    private HrGradeEvaluationMemberMapper evaluationMemberMapper;

    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;

    /**
     * 申请通过后生成评估
     * 创建评估主表、生成编号、读取设置、初始化委员会成员、发送通知
     *
     * @param application 已通过审批的职级申请
     */
    @Transactional(rollbackFor = Exception.class)
    public void generateEvaluation(HrGradeApplication application) {
        SecurityUserInfo user = SecurityUtil.getUser();

        // 1. 创建评估主表
        HrGradeEvaluation evaluation = new HrGradeEvaluation();
        evaluation.setId(IdWorker.getId());
        // 生成评估编号
        GeneratorCodeParamVo codeParam = new GeneratorCodeParamVo(
                SysRuleBillCodeEnum.RANK_EVALUATION,
                BizSourceBillTypeEnum.RANK_EVALUATION,
                evaluation.getId(), null, user.getOrgId(), user.getTenantId());
        evaluation.setEvaluationCode(sysCodeRuleBillService.getCodeAndValidRepeat(codeParam));
        evaluation.setApplicationId(application.getId());
        evaluation.setStatus(HrGradeEvaluationStatusEnum.NOT_EVALUATED.getVal());
        evaluation.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        evaluation.setOrgId(user.getOrgId());
        evaluation.setTenantId(user.getTenantId());
        evaluation.setCreateBy(user.getUserId());
        evaluation.setCreateTime(new Date());
        evaluation.setUpdateBy(user.getUserId());
        evaluation.setUpdateTime(new Date());

        // 一次读取职级设置，获取通过线、分制、可见性参数并冻结到评估表
        BaseResult<HrGradeSettingVo> settingResult = hrGradeSettingService.get();
        if (settingResult.isSuccess() && settingResult.getData() != null) {
            HrGradeSettingVo setting = settingResult.getData();
            // 冻结合格分数线
            if (setting.getBasicSetting() != null && setting.getBasicSetting().getPassLine() != null) {
                evaluation.setPassLine(setting.getBasicSetting().getPassLine());
            }
            // 冻结分制类型和总分值
            if (setting.getBasicSetting() != null && setting.getBasicSetting().getScoreType() != null) {
                evaluation.setScoreType(setting.getBasicSetting().getScoreType());
                // 5分制总分值存5，自定义分制存用户配置值
                if (HrGradeScoreTypeEnum.FIVE_POINT.getVal().equals(setting.getBasicSetting().getScoreType())) {
                    evaluation.setCustomTotalScore(BigDecimal.valueOf(5));
                } else if (setting.getBasicSetting().getCustomTotalScore() != null) {
                    evaluation.setCustomTotalScore(setting.getBasicSetting().getCustomTotalScore());
                }
            }
            // 冻结可见性参数
            if (setting.getReviewSetting() != null && setting.getReviewSetting().getEnabledParams() != null) {
                evaluation.setEnabledParams(JSONUtil.toJsonStr(setting.getReviewSetting().getEnabledParams()));
            }
        }
        hrGradeEvaluationService.save(evaluation);

        // 2. 从同一份设置中读取评委配置，创建委员会成员
        List<HrGradeEvaluationMember> members = initEvaluationMembers(evaluation.getId(), user,
                settingResult.isSuccess() && settingResult.getData() != null ? settingResult.getData() : null);

        // 3. 消息通知评估负责人和评委（直接使用已查出的成员列表）
        sendEvaluationAssignMessage(application, evaluation, user, members);
    }

    /**
     * 从职级设置读取评委配置，初始化委员会成员
     *
     * @return 创建的委员会成员列表
     */
    public List<HrGradeEvaluationMember> initEvaluationMembers(Long evaluationId, SecurityUserInfo user,
                                                               HrGradeSettingVo setting) {
        if (setting == null || setting.getScoreSetting() == null) {
            log.warn("职级设置未配置，跳过委员会成员初始化");
            return new ArrayList<>();
        }
        List<Long> responsibleIds = setting.getScoreSetting().getResponsibleIds();
        List<Long> committeeIds = setting.getScoreSetting().getCommitteeIds();

        List<HrGradeEvaluationMember> members = new ArrayList<>();
        // 创建负责人成员
        members.addAll(createEvaluationMembers(evaluationId, responsibleIds,
                HrGradeEvaluationMemberTypeEnum.RESPONSIBLE.getVal(), user));
        // 创建委员成员
        members.addAll(createEvaluationMembers(evaluationId, committeeIds,
                HrGradeEvaluationMemberTypeEnum.COMMITTEE.getVal(), user));

        if (CollUtil.isNotEmpty(members)) {
            evaluationMemberMapper.insertBatch(members);
        }
        return members;
    }

    /**
     * 创建评估委员会成员列表
     *
     * @param evaluationId 评估ID
     * @param userIds      用户ID列表
     * @param memberType   成员类型（负责人/委员）
     * @param user         当前用户信息
     * @return 委员会成员列表
     */
    public List<HrGradeEvaluationMember> createEvaluationMembers(Long evaluationId, List<Long> userIds,
                                                                 Integer memberType, SecurityUserInfo user) {
        if (CollUtil.isEmpty(userIds)) {
            return Collections.emptyList();
        }
        return userIds.stream().map(userId -> {
            HrGradeEvaluationMember member = new HrGradeEvaluationMember();
            member.setEvaluationId(evaluationId);
            member.setUserId(userId);
            member.setType(memberType);
            member.setTenantId(user.getTenantId());
            member.setOrgId(user.getOrgId());
            return member;
        }).collect(Collectors.toList());
    }

    /**
     * 发送评估分配通知（直接使用已查出的成员列表）
     * 去重：同一用户优先保留负责人角色
     * 排除当前用户
     */
    public void sendEvaluationAssignMessage(HrGradeApplication application, HrGradeEvaluation evaluation, SecurityUserInfo user,
                                            List<HrGradeEvaluationMember> members) {
        if (CollUtil.isEmpty(members)) {
            return;
        }
        // 去重：同一用户优先保留负责人
        Map<Long, HrGradeEvaluationMember> uniqueMap = new HashMap<>();
        for (HrGradeEvaluationMember m : members) {
            uniqueMap.merge(m.getUserId(), m, (existing, newVal) ->
                    HrGradeEvaluationMemberTypeEnum.RESPONSIBLE.getVal().equals(newVal.getType()) ? newVal : existing
            );
        }
        List<Long> memberIds = uniqueMap.keySet().stream()
                .filter(id -> !id.equals(user.getUserId()))
                .collect(Collectors.toList());
        if (CollUtil.isEmpty(memberIds)) {
            return;
        }
        // 从申请快照获取被评估人姓名
        String employeeName = application.getEmployeeName() != null ? application.getEmployeeName() : "";
        try {
            MessagePushParam pushParam = new MessagePushParam(memberIds, user.getTenantId(), user.getOrgId());
            pushParam.setBodyParam(new MessageBodyParam(new Object[]{employeeName, evaluation.getEvaluationCode()}));
            pushParam.addMessageJump(evaluation.getId(), BizSourceBillTypeEnum.RANK_EVALUATION, evaluation.getEvaluationCode(), user.getUserId());
            MessagePushUtil.asyncPushMessage(MessageKeyEnum.GRADE_EVALUATION_ASSIGN_MSG, pushParam);
        } catch (Exception e) {
            log.error("职级评估分配通知发送失败, evaluationId={}", evaluation.getId(), e);
        }
    }
}
