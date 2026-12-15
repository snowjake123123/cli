package com.huake.erp.edm.marketing.lead.aggregation.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.edm.marketing.lead.aggregation.dao.MarketingLeadAggregationAssignCountMapper;
import com.huake.erp.marketing.lead.aggregation.entity.MarketingLeadAggregationAssignCount;
import com.huake.erp.marketing.lead.aggregation.enums.MarketingLeadAggregationAssignTypeEnum;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Date;
import java.util.Objects;

/**
 * 线索聚合分配计数服务
 *
 * @author 杨海生
 * @since 2026-06-18
 */
@Slf4j
@Service
public class MarketingLeadAggregationAssignCountService {

    private static final String ASSIGN_USER_COUNT_REDIS_KEY_PREFIX = "clue:agg:assign-count:user:";
    private static final String ASSIGN_DEPT_COUNT_REDIS_KEY_PREFIX = "clue:agg:assign-count:dept:";

    @Resource
    private MarketingLeadAggregationAssignCountMapper assignCountMapper;

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    public long nextAssignCount(Long sourceId, MarketingLeadAggregationAssignTypeEnum assignTypeEnum,
                                Long orgId, Long tenantId, Long operateUserId) {
        if (!JHLongUtil.isNotNullOrZero(sourceId) || Objects.isNull(assignTypeEnum)) {
            return 1L;
        }
        String redisKey = buildRedisKey(sourceId, assignTypeEnum);
        try {
            restoreRedisIfAbsent(redisKey, sourceId, assignTypeEnum.getCode(), orgId);
            Long assignCount = stringRedisTemplate.opsForValue().increment(redisKey);
            if (Objects.isNull(assignCount)) {
                return incrementByDatabase(sourceId, assignTypeEnum, orgId, tenantId, operateUserId, redisKey);
            }
            upsertAssignCountNoLess(sourceId, assignTypeEnum, assignCount, orgId, tenantId, operateUserId);
            return assignCount;
        } catch (Exception ex) {
            log.warn("线索聚合分配计数Redis异常，使用数据库托底, sourceId={}, assignType={}",
                    sourceId, assignTypeEnum.getCode(), ex);
            return incrementByDatabase(sourceId, assignTypeEnum, orgId, tenantId, operateUserId, redisKey);
        }
    }

    private void restoreRedisIfAbsent(String redisKey, Long sourceId, Integer assignType, Long orgId) {
        String redisValue = stringRedisTemplate.opsForValue().get(redisKey);
        if (Objects.nonNull(redisValue)) {
            return;
        }
        Long dbAssignCount = assignCountMapper.selectAssignCount(sourceId, assignType, orgId);
        stringRedisTemplate.opsForValue().setIfAbsent(redisKey, String.valueOf(Objects.nonNull(dbAssignCount) ? dbAssignCount : 0L));
    }

    private long incrementByDatabase(Long sourceId, MarketingLeadAggregationAssignTypeEnum assignTypeEnum,
                                     Long orgId, Long tenantId, Long operateUserId, String redisKey) {
        MarketingLeadAggregationAssignCount assignCountEntity = buildAssignCount(
                sourceId, assignTypeEnum, null, orgId, tenantId, operateUserId);
        assignCountMapper.incrementAssignCount(assignCountEntity);
        Long assignCount = Objects.nonNull(assignCountEntity.getAssignCount()) ? assignCountEntity.getAssignCount() : 1L;
        try {
            stringRedisTemplate.opsForValue().set(redisKey, String.valueOf(assignCount));
        } catch (Exception ex) {
            log.warn("线索聚合分配计数数据库托底后回填Redis失败, sourceId={}, assignType={}",
                    sourceId, assignTypeEnum.getCode(), ex);
        }
        return assignCount;
    }

    private void upsertAssignCountNoLess(Long sourceId, MarketingLeadAggregationAssignTypeEnum assignTypeEnum,
                                         Long assignCount, Long orgId, Long tenantId, Long operateUserId) {
        MarketingLeadAggregationAssignCount assignCountEntity = buildAssignCount(
                sourceId, assignTypeEnum, assignCount, orgId, tenantId, operateUserId);
        assignCountMapper.upsertAssignCountNoLess(assignCountEntity);
    }

    private MarketingLeadAggregationAssignCount buildAssignCount(Long sourceId,
                                                                 MarketingLeadAggregationAssignTypeEnum assignTypeEnum,
                                                                 Long assignCount,
                                                                 Long orgId,
                                                                 Long tenantId,
                                                                 Long operateUserId) {
        Date now = new Date();
        Long userId = JHLongUtil.isNotNullOrZero(operateUserId) ? operateUserId : CommonConstants.SYSTEM_BY;
        MarketingLeadAggregationAssignCount assignCountEntity = new MarketingLeadAggregationAssignCount();
        assignCountEntity.setAssignCountId(IdWorker.getId());
        assignCountEntity.setSourceId(sourceId);
        assignCountEntity.setAssignType(assignTypeEnum.getCode());
        assignCountEntity.setAssignCount(assignCount);
        assignCountEntity.setOrgId(orgId);
        assignCountEntity.setTenantId(tenantId);
        assignCountEntity.setCreateBy(userId);
        assignCountEntity.setCreateTime(now);
        assignCountEntity.setUpdateBy(userId);
        assignCountEntity.setUpdateTime(now);
        assignCountEntity.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
        return assignCountEntity;
    }

    private String buildRedisKey(Long sourceId, MarketingLeadAggregationAssignTypeEnum assignTypeEnum) {
        if (MarketingLeadAggregationAssignTypeEnum.DEPT.equals(assignTypeEnum)) {
            return ASSIGN_DEPT_COUNT_REDIS_KEY_PREFIX + sourceId;
        }
        return ASSIGN_USER_COUNT_REDIS_KEY_PREFIX + sourceId;
    }
}
