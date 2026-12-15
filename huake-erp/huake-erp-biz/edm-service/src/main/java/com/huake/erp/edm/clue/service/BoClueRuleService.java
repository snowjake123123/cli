package com.huake.erp.edm.clue.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.bo.dto.BoBasicsRuleParam;
import com.huake.erp.bo.dto.BoDeduplicationRuleParam;
import com.huake.erp.bo.enums.BoRuleTypeEnum;
import com.huake.erp.business.entity.BoClueRule;
import com.huake.erp.business.vo.BoClueRuleVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.edm.clue.dao.BoClueRuleMapper;
import com.huake.erp.model.base.annotation.ReflectionMethod;
import com.huake.erp.model.base.msg.EdmErrorCode;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * @author lwk
 * @date 2025/03/06
 */
@Service("boClueRuleService")
public class BoClueRuleService extends ServiceImpl<BoClueRuleMapper, BoClueRule> {
    public List<BoClueRuleVo> detail() {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<BoClueRule> boClueRules = list(new LambdaQueryWrapper<BoClueRule>().eq(BoClueRule::getOrgId, user.getOrgId()));
        if (CollUtil.isEmpty(boClueRules)) {
            return Collections.emptyList();
        }
        List<BoClueRuleVo> boClueRuleVos = new ArrayList<>();
        for (BoClueRule boClueRule : boClueRules) {
            boClueRuleVos.add(boClueRule.convertRuleToVo());
        }
        return boClueRuleVos;
    }

    public void saveRule(BoClueRuleVo ruleVo) {
        BoClueRule rule = ruleVo.convertVoToRule();
        SecurityUserInfo user = SecurityUtil.getUser();
        rule.setOrgId(user.getOrgId());
        rule.setTenantId(user.getTenantId());
        save(rule);
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateRule(List<BoClueRuleVo> ruleVos) {
        // 校验去重规则天数
        Optional<BoClueRuleVo> ruleVo = ruleVos.stream().filter(r -> r.getIsActive() && Objects.nonNull(r.getDeduplicationRule())).findFirst();
        if (ruleVo.isPresent()) {
            BoClueRuleVo boClueRuleVo = ruleVo.get();
            BoDeduplicationRuleParam deduplicationRule = boClueRuleVo.getDeduplicationRule();
            if (CollUtil.isNotEmpty(deduplicationRule.getFields()) && Objects.isNull(deduplicationRule.getDays())) {
                throw new ServiceException(EdmErrorCode.DAYS_FOR_REPETITION_RULE_CANNOT_BE_EMPTY);
            }
        }
        List<BoClueRule> clueRules = ruleVos.stream().map(BoClueRuleVo::convertVoToRule).toList();
        updateBatchById(clueRules);
    }

    /**
     * 根据规则类型获取单个组织的规则
     *
     * @param ruleType 规则类型
     * @param orgId    组织id
     * @return {@link BoClueRuleVo }
     */
    public BoClueRuleVo getClueRuleByType(BoRuleTypeEnum ruleType, Long orgId) {
        BoClueRule boClueRule = getOne(new LambdaQueryWrapper<BoClueRule>()
                .eq(BoClueRule::getOrgId, orgId)
                .eq(BoClueRule::getIsActive, true)
                .eq(BoClueRule::getRuleType, ruleType.getCode()));
        if (Objects.isNull(boClueRule)) {
            return null;
        }
        return boClueRule.convertRuleToVo();
    }

    /**
     * 根据规则类型获取所有组织的规则
     *
     * @param ruleType 规则类型
     * @return {@link BoClueRuleVo }
     */
    public List<BoClueRuleVo> getAllOrgClueRulesByType(BoRuleTypeEnum ruleType) {
        List<BoClueRule> boClueRules = baseMapper.getAllOrgClueRulesByType(ruleType.getCode());
        if (CollUtil.isEmpty(boClueRules)) {
            return Collections.emptyList();
        }
        return boClueRules.stream().map(BoClueRule::convertRuleToVo).toList();
    }

    /**
     * 创建组织时预置线索规则数据 反射调用 勿删
     *
     * @param tenantId 租户ID，用于确定标签所属的租户范围。
     * @param orgId    组织ID，指定标签将被复制到的目标组织。
     */
    @ReflectionMethod
    public void initData(Long tenantId, Long orgId) {
        List<BoClueRuleVo> ruleVos = new ArrayList<>();
        // 自动释放规则
        BoClueRuleVo releaseRuleVo = new BoClueRuleVo();
        releaseRuleVo.setRuleType(BoRuleTypeEnum.AUTO_RELEASE_RULE.getCode());
        releaseRuleVo.setIsActive(false);
        releaseRuleVo.setOrgId(orgId);
        releaseRuleVo.setTenantId(tenantId);
        List<BoBasicsRuleParam> autoReleaseRules = new ArrayList<>();
        for (int i = 1; i <= 4; i++) {
            BoBasicsRuleParam boBasicsRuleParam = new BoBasicsRuleParam();
            boBasicsRuleParam.setDays(3);
            boBasicsRuleParam.setType(i);
            boBasicsRuleParam.setEnabled(false);
            autoReleaseRules.add(boBasicsRuleParam);
        }
        releaseRuleVo.setAutoReleaseRule(autoReleaseRules);
        ruleVos.add(releaseRuleVo);
        // 领取规则
        BoClueRuleVo receiveRuleVo = new BoClueRuleVo();
        receiveRuleVo.setRuleType(BoRuleTypeEnum.RECEIVE_RULE.getCode());
        receiveRuleVo.setIsActive(false);
        receiveRuleVo.setOrgId(orgId);
        receiveRuleVo.setTenantId(tenantId);
        List<BoBasicsRuleParam> receiveRules = new ArrayList<>();
        for (int i = 5; i <= 6; i++) {
            BoBasicsRuleParam boBasicsRuleParam = new BoBasicsRuleParam();
            boBasicsRuleParam.setDays(3);
            boBasicsRuleParam.setType(i);
            boBasicsRuleParam.setEnabled(false);
            receiveRules.add(boBasicsRuleParam);
        }
        receiveRuleVo.setReceiveRule(receiveRules);
        ruleVos.add(receiveRuleVo);
        // 重复规则
        BoClueRuleVo deduplicationRuleVo = new BoClueRuleVo();
        deduplicationRuleVo.setRuleType(BoRuleTypeEnum.DEDUPLICATION_RULE.getCode());
        deduplicationRuleVo.setIsActive(false);
        deduplicationRuleVo.setOrgId(orgId);
        deduplicationRuleVo.setTenantId(tenantId);
        BoDeduplicationRuleParam boDeduplicationRuleParam = new BoDeduplicationRuleParam();
        boDeduplicationRuleParam.setDays(7);
        boDeduplicationRuleParam.setFields(new ArrayList<>());
        deduplicationRuleVo.setDeduplicationRule(boDeduplicationRuleParam);
        ruleVos.add(deduplicationRuleVo);
        saveBatch(ruleVos.stream().map(BoClueRuleVo::convertVoToRule).toList());
    }
}
