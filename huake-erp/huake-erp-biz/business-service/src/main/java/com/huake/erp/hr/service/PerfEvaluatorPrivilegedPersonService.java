package com.huake.erp.hr.service;

import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.entity.PerfEvaluation;
import com.huake.erp.hr.entity.PerfEvaluatorObvious;
import com.huake.erp.hr.enums.EvaluationStatusEnum;
import com.huake.erp.hr.vo.req.rule.PerfExaminationRuleData;
import com.huake.erp.hr.vo.req.rule.PerfRulePrivilegeVo;
import com.huake.erp.hr.vo.req.rule.PerfScoreSettingVo;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserQueryService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * 绩效被评估特权人信息表 服务实现类
 *
 * @author heyangyang
 * @since 2024-12-18
 */
@Service
public class PerfEvaluatorPrivilegedPersonService {

    @Resource
    private PerfExaminationRuleService examinationRuleService;
    @Resource
    private PerfEvaluatorObviousService perfEvaluatorObviousService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private PerfEvaluationService perfEvaluationService;

    /**
     * 校驗当前用户是否是特权用户
     *
     * @param evaluationId 评估id
     * @param userId       用户id
     * @return 是否是特权用户 true 是 false 否
     */
    public boolean judgePrivilegeUser(Long evaluationId, Long userId) {
        PerfEvaluation evaluation = perfEvaluationService.getById(evaluationId);
        if (Objects.isNull(evaluation)) {
            return false;
        }
        // 只有已评估、已确认确定是否是特权人
        List<Integer> statusList = Arrays.asList(EvaluationStatusEnum.CONFIRMED.getValue(), EvaluationStatusEnum.EVALUATED.getValue());
        if (!statusList.contains(evaluation.getEvaluationStatus())) {
            return false;
        }

        PerfExaminationRuleData rule = examinationRuleService.getRule();
        PerfRulePrivilegeVo perfRulePrivilegeVo = Optional.ofNullable(rule).map(PerfExaminationRuleData::getScoreSetting)
                .map(PerfScoreSettingVo::getPrivilegeSetting)
                .orElse(null);
        if (getPerfRulePrivilegeVo(userId, perfRulePrivilegeVo)) {
            return true;
        }

        // 末级评分人的直属上级 需要一直往上穿透
        if (Objects.nonNull(perfRulePrivilegeVo) && perfRulePrivilegeVo.getFinalGraderImmediateSuperior()) {
            List<PerfEvaluatorObvious> obviousList = perfEvaluatorObviousService.getEvaluatorObviousByEvaluationId(evaluationId);
            Long finalScorer = obviousList.stream().max(Comparator.comparing(PerfEvaluatorObvious::getObviousId)).map(PerfEvaluatorObvious::getAppraiserId).orElse(null);
            if (Objects.isNull(finalScorer)) {
                return false;
            }

            Set<Long> immediateLeaderIds = sysUserQueryService.selectUsersImmediateLeaders(Collections.singletonList(finalScorer), SecurityUtil.getUser().getOrgId());
            immediateLeaderIds.remove(finalScorer);
            return immediateLeaderIds.contains(userId);
        }
        return false;
    }

    /**
     * 获取末级评分人的直属上级
     * 需要判断是特权用户是否开启 开启了之后才能选择
     *
     * @param evaluationId 绩效评估id
     * @return 末级评分人的直属上级
     */
    public SysUser selectImmediateSupervisorFinalGrader(Long evaluationId) {
        PerfExaminationRuleData rule = examinationRuleService.getRule();
        PerfRulePrivilegeVo perfRulePrivilegeVo = Optional.ofNullable(rule).map(PerfExaminationRuleData::getScoreSetting)
                .map(PerfScoreSettingVo::getPrivilegeSetting)
                .orElse(null);
        // 无特权信息
        if (Objects.isNull(perfRulePrivilegeVo)) {
            return null;
        }

        // 未开启特权评分
        if (!perfRulePrivilegeVo.getClosePrivilegeScore()) {
            return null;
        }
        if (perfRulePrivilegeVo.getFinalGraderImmediateSuperior()) {
            List<PerfEvaluatorObvious> obviousList = perfEvaluatorObviousService.getEvaluatorObviousByEvaluationId(evaluationId);
            Long finalScorer = obviousList.stream().max(Comparator.comparing(PerfEvaluatorObvious::getObviousId)).map(PerfEvaluatorObvious::getAppraiserId).orElse(null);
            if (Objects.isNull(finalScorer)) {
                return null;
            }
            return sysUserQueryService.getUserImmediateLeader(finalScorer, SecurityUtil.getUser().getOrgId());
        }
        return null;
    }

    /**
     * 判断当前操作人是否是特权用户
     */
    public boolean judgePrivilegeUser() {
        Long userId = SecurityUtil.getUser().getUserId();
        PerfExaminationRuleData rule = examinationRuleService.getRule();
        PerfRulePrivilegeVo perfRulePrivilegeVo = Optional.ofNullable(rule).map(PerfExaminationRuleData::getScoreSetting)
                .map(PerfScoreSettingVo::getPrivilegeSetting)
                .orElse(null);
        return getPerfRulePrivilegeVo(userId, perfRulePrivilegeVo);
    }

    /**
     * 获取特权用户信息
     *
     * @param userId              用户id
     * @param perfRulePrivilegeVo 特权用户信息
     * @return 是否是特权用户
     */
    private boolean getPerfRulePrivilegeVo(Long userId, PerfRulePrivilegeVo perfRulePrivilegeVo) {

        // 无特权信息
        if (Objects.isNull(perfRulePrivilegeVo)) {
            return false;
        }

        // 未开启特权评分
        if (!perfRulePrivilegeVo.getClosePrivilegeScore()) {
            return false;
        }

        // 未开启自定义特权用户
        if (Boolean.FALSE.equals(perfRulePrivilegeVo.getOpenCustomPrivilegeScore())) {
            return false;
        }
        return perfRulePrivilegeVo.getRulePrivilegeUserList().stream().anyMatch(item -> item.getUserId().equals(userId));
    }
}
