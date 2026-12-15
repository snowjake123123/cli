package com.huake.erp.hr.service;

import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.ObjectUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.PerfExaminationRuleMapper;
import com.huake.erp.hr.entity.PerfExaminationRule;
import com.huake.erp.hr.service.scheme.PerfSchemeService;
import com.huake.erp.hr.vo.req.rule.PerfExaminationRuleBaseVo;
import com.huake.erp.hr.vo.req.rule.PerfExaminationRuleData;
import com.huake.erp.hr.vo.req.rule.PerfScoreInfoVo;
import com.huake.erp.hr.vo.req.rule.PerfScoreSettingVo;
import com.huake.erp.hr.vo.req.rule.PerfScoreVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.PerfSettingScorerEnum;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.util.Date;
import java.util.Objects;
import java.util.Optional;

/**
 * 考核规则表 服务实现类
 *
 * @author heyangyang
 * @since 2024-07-23
 */
@Service
public class PerfExaminationRuleService extends ServiceImpl<PerfExaminationRuleMapper, PerfExaminationRule> {

    @Resource
    private ResourceLoader resourceLoader;
    @Resource
    private PerfSchemeService perfSchemeService;

    /**
     * 设置考核规则
     *
     * @param reqVo                考核规则
     * @param effectiveImmediately 是否立即生效
     * @return 设置结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> set(PerfExaminationRuleData reqVo, Boolean effectiveImmediately) {
        ErrorCodeModel errorCodeModel = checkData(reqVo);
        if (Objects.nonNull(errorCodeModel)) {
            return BaseResult.ofFail(errorCodeModel);
        }

        SecurityUserInfo user = SecurityUtil.getUser();
        PerfExaminationRule perfExaminationRule = baseMapper.getRuleByOrgId(user.getOrgId());
        if (ObjectUtil.isNotNull(perfExaminationRule)) {
            perfExaminationRule.setRuleData(reqVo);
            updateById(perfExaminationRule);
            distribute(effectiveImmediately, reqVo, user.getOrgId());
            return BaseResult.ofSuccess();
        }
        PerfExaminationRule rule = new PerfExaminationRule();
        rule.setRuleData(reqVo);
        rule.setOrgId(user.getOrgId());
        rule.setUpdateTime(new Date());
        rule.setUpdateBy(user.getUserId());
        rule.setCreateTime(new Date());
        rule.setCreateBy(user.getUserId());
        rule.setCreateName(user.getRealName());
        save(rule);

        distribute(effectiveImmediately, reqVo, user.getOrgId());
        return BaseResult.ofSuccess();
    }

    /**
     * 是否立即生效 生效了需要调整未下发的方案的分发时间
     *
     * @param effectiveImmediately 是否立即分发
     * @param reqVo                参数
     * @param orgId                当前组织
     */
    private void distribute(Boolean effectiveImmediately, PerfExaminationRuleData reqVo, Long orgId) {
        // 是否立即生效
        if (!effectiveImmediately) {
            return;
        }
        Integer day = Optional.ofNullable(reqVo.getScoreSetting()).map(PerfScoreSettingVo::getScoreInfo)
                .map(PerfScoreInfoVo::getScoreDay).orElse(null);
        if (Objects.nonNull(day)) {
            perfSchemeService.setEvaluateTime(orgId, day);
        }
    }

    /**
     * 获取考核规则
     *
     * @return 考核规则详细信息
     */
    public PerfExaminationRuleData getRule() {
        Long orgId = SecurityUtil.getUser().getOrgId();
        PerfExaminationRule perfExaminationRule = baseMapper.getRuleByOrgId(orgId);
        return getRule(perfExaminationRule);
    }

    /**
     * 校验考核规则是否存在
     *
     * @return true/false
     */
    public Boolean checkExistsRule() {
        Long orgId = SecurityUtil.getUser().getOrgId();
        PerfExaminationRule examinationRule = baseMapper.getRuleByOrgId(orgId);
        if (Objects.isNull(examinationRule)) {
            throw new ServiceException(HrErrorCode.HR_PERF_SETTING_SET_FIRST);
        }
        return Boolean.TRUE;
    }

    /**
     * 忽略用户的获取绩效设置信息
     *
     * @param orgId 组织id
     * @return 考核规则详细信息
     */
    public PerfExaminationRuleData getRuleIgnoreUser(Long orgId) {
        PerfExaminationRule examinationRule = baseMapper.getRuleByOrgId(orgId);
        if (Objects.isNull(examinationRule)) {
            throw new ServiceException(HrErrorCode.HR_PERF_SETTING_SET_FIRST);
        }
        return getRule(examinationRule);
    }

    /**
     * 获取考核规则
     *
     * @param examinationRule 考核规则集合信息
     * @return 考核规则详细信息
     */
    private PerfExaminationRuleData getRule(PerfExaminationRule examinationRule) {
        if (Objects.isNull(examinationRule)) {
            // 获取默认规则
            return getDefaultRule();
        }
        return examinationRule.getRuleData();
    }

    /**
     * 数据校验
     *
     * @param reqVo 请求参数
     * @return 错误信息
     */
    private ErrorCodeModel checkData(PerfExaminationRuleData reqVo) {
        // 是否5分制
        PerfExaminationRuleBaseVo ruleBase = reqVo.getExaminationRuleBase();
        Boolean isFiveScore = reqVo.getExaminationRuleBase().getIsFiveScore();
        // 判断如果开启了5分制，总分必须是5分
        if (Boolean.TRUE.equals(isFiveScore) && !NumberUtil.equals(ruleBase.getScoreSetting(), BigDecimal.valueOf(NumberConstants.FIVE))) {
            return HrErrorCode.HR_PERF_SETTING_FIVE_SCORE;
        }

        // 评分设置评分占比判断
        int sum = reqVo.getScoreSetting().getScoreList().stream().filter(item -> item.getScoreRatio() != null).mapToInt(PerfScoreVo::getScoreRatio).sum();
        if (sum != NumberConstants.ONE_HUNDRED) {
            return HrErrorCode.HR_PERF_SETTING_SCORE_RATIO_ERROR;
        }

        // 增分项不能大于评分设置
        if (NumberUtil.isGreater(reqVo.getAddSubtractScore().getAddScore(), ruleBase.getScoreSetting())
                || NumberUtil.isLessOrEqual(reqVo.getAddSubtractScore().getAddScore(), BigDecimal.ZERO)) {
            return HrErrorCode.HR_PERF_SETTING_AUGMENTED_ENTRY_CANNOT_GREATER_SCORE_SETTING;
        }

        // 增分项不能大于评分设置
        if (NumberUtil.isGreater(reqVo.getAddSubtractScore().getSubtractScore(), ruleBase.getScoreSetting())
                || NumberUtil.isLessOrEqual(reqVo.getAddSubtractScore().getSubtractScore(), BigDecimal.ZERO)) {
            return HrErrorCode.HR_PERF_SETTING_DEDUCTION_CANNOT_GREATER_SCORE_SETTING;
        }

        // 评分设置判断  直属主管/分属主管只能唯一
        if (reqVo.getScoreSetting().getScoreList().stream().map(PerfScoreVo::getScoringType)
                .filter(type -> type == PerfSettingScorerEnum.IMMEDIATE_SUPERVISOR.getValue())
                .count() > NumberConstants.ONE) {
            return HrErrorCode.HR_PERF_SETTING_DIRECT_SUPERVISOR_SOLE_ERROR;
        }

        if (reqVo.getScoreSetting().getScoreList().stream().map(PerfScoreVo::getScoringType)
                .filter(type -> type == PerfSettingScorerEnum.SUB_SUPERVISOR.getValue())
                .count() > NumberConstants.ONE) {
            return HrErrorCode.HR_PERF_SETTING_BELONG_SUPERVISOR_ONLY_ERROR;
        }
        return null;
    }

    /**
     * 获取默认考核规则
     *
     * @return 默认考核规则
     */
    public PerfExaminationRuleData getDefaultRule() {
        org.springframework.core.io.Resource resource = resourceLoader.getResource("classpath:/setting/performance.json");
        StringBuilder contentBuilder = new StringBuilder();
        try {
            try (BufferedReader br = new BufferedReader(new InputStreamReader(resource.getInputStream()))) {
                String line;
                while ((line = br.readLine()) != null) {
                    contentBuilder.append(line).append(System.lineSeparator());
                }
            }
            return JSON.parseObject(contentBuilder.toString(), PerfExaminationRuleData.class);
        } catch (IOException e) {
            log.error("获取默认考核规则失败", e);
        }
        return new PerfExaminationRuleData();
    }
}
