package com.huake.erp.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.hr.dao.HrTalkGenerateRecordMapper;
import com.huake.erp.hr.entity.HrTalkGenerateRecord;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 面谈生成机会领取；标记独立提交，不随外层生成失败回滚。
 *
 * @author 杨海生
 * @since 2026-11-04
 */
@Slf4j
@Service
public class HrTalkGenerateAttemptService {

    @Resource
    private HrTalkGenerateRecordMapper hrTalkGenerateRecordMapper;

    /**
     * 批量领取生成机会；返回前完成独立事务提交，异常时调用方直接放弃生成。
     *
     * @param attempts 同一租户本批次的尝试标记
     * @return 本批次实际插入的规则、申请和提交时刻组合
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public Set<String> reserve(List<HrTalkGenerateRecord> attempts) {
        if (attempts.isEmpty()) {
            return Set.of();
        }
        if (attempts.stream().anyMatch(attempt -> !JHLongUtil.isNotNullOrZero(attempt.getTenantId())
                || !JHLongUtil.isNotNullOrZero(attempt.getOrgId()) || attempt.getSubmitTime() == null)) {
            throw new IllegalArgumentException("面谈生成机会缺少租户、组织或提交时间，放弃生成");
        }
        log.info("面谈生成机会领取开始，候选数={}", attempts.size());
        // 1. 领取后必须按主键关联本批次候选，预生成ID区分唯一键竞争的实际插入者。
        attempts.forEach(attempt -> attempt.setId(IdWorker.getId()));
        hrTalkGenerateRecordMapper.insertAttempts(attempts);
        // 2. 不依赖影响行数或自动回填主键判断归属；重复入口只能读到原行，不能冒领。
        List<Long> ids = attempts.stream().map(HrTalkGenerateRecord::getId).collect(Collectors.toList());
        Set<Long> insertedIds = hrTalkGenerateRecordMapper.selectList(new LambdaQueryWrapper<HrTalkGenerateRecord>()
                        .select(HrTalkGenerateRecord::getId).in(HrTalkGenerateRecord::getId, ids))
                .stream().map(HrTalkGenerateRecord::getId).collect(Collectors.toSet());
        Set<String> claimed = attempts.stream().filter(attempt -> insertedIds.contains(attempt.getId()))
                .map(attempt -> HrTalkGenerateContext.ruleApplyKey(
                        attempt.getRuleId(), attempt.getApplyId(), attempt.getSubmitTime()))
                .collect(Collectors.toSet());
        log.info("面谈生成机会领取判定完成（事务提交后生效），候选数={} 领取数={}", attempts.size(), claimed.size());
        return claimed;
    }
}
