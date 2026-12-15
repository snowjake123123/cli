package com.huake.erp.wms.service;

import com.huake.erp.wms.dao.WmsInvWarningResultMapper;
import com.huake.erp.wms.entity.WmsInvWarningResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;

/**
 * 库存预警当前结果事务写入服务
 *
 * @author 杨海生
 * @since 2026-08-10
 */
@Service
public class WmsInvWarningResultWriterService {

    @Resource
    private WmsInvWarningResultMapper warningResultMapper;

    /**
     * 原子替换单规则当前结果
     *
     * @param ruleId 规则id
     * @param orgId 组织id
     * @param results 本次完整结果
     */
    @Transactional(rollbackFor = Exception.class)
    public void replaceRuleResults(Long ruleId, Long orgId, List<WmsInvWarningResult> results) {
        List<Long> pdIds = results.stream().map(WmsInvWarningResult::getPdId).toList();
        warningResultMapper.deleteRemovedProducts(ruleId, orgId, pdIds);
        if (!results.isEmpty()) {
            warningResultMapper.upsertBatch(results);
        }
    }

    /**
     * 物理删除规则当前结果
     *
     * @param ruleIds 规则id集合
     * @param orgId 组织id
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteRuleResults(List<Long> ruleIds, Long orgId) {
        if (!ruleIds.isEmpty()) {
            warningResultMapper.deleteByRuleIds(ruleIds, orgId);
        }
    }

    /**
     * 将禁用规则结果置为未命中
     *
     * @param ruleIds 规则id集合
     * @param orgId 组织id
     */
    @Transactional(rollbackFor = Exception.class)
    public void clearRuleTriggers(List<Long> ruleIds, Long orgId) {
        if (!ruleIds.isEmpty()) {
            warningResultMapper.clearTriggerByRuleIds(ruleIds, orgId);
        }
    }
}
