package com.huake.erp.system.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.system.entity.TenantEmailMarketingQuota;
import com.huake.erp.model.system.entity.TenantEmailMarketingQuotaLog;
import com.huake.erp.model.system.enums.ChangeTypeEnum;
import com.huake.erp.model.system.vo.TenantEmailMarketingQuotaOperateContext;
import com.huake.erp.model.system.vo.req.TenantQuotaLogReqVO;
import com.huake.erp.model.system.vo.resp.TenantEmailMarketingQuotaLogPageVO;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.dao.TenantEmailMarketingQuotaMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

/**
 * 邮件营销余量服务类
 * <p>
 * 提供租户邮件营销配额的管理功能，包括配额扣减、日志查询等操作。
 * 采用 Redis + 数据库的双重机制确保配额扣减的准确性和并发安全性。
 * </p>
 *
 * @author kimi
 * @since 2026-03-26
 **/
@Slf4j
@Service
public class TenantEmailMarketingQuotaService extends ServiceImpl<TenantEmailMarketingQuotaMapper, TenantEmailMarketingQuota> {

    @Resource
    private TenantEmailMarketingQuotaLogService tenantEmailMarketingQuotaLogService;
    @Resource
    private I18nConverter i18nConverter;

    /**
     * 查询当前租户剩余配额
     * <p>
     * 优先从 Redis 缓存中获取配额，如果缓存不存在则从数据库加载并同步到 Redis。
     * 采用读缓存的方式，不影响实际配额数量。
     * </p>
     *
     * @return 租户剩余配额数量；如果租户不存在或获取失败返回 0
     */
    public Long getCurrentQuota(Long tenantId) {
        String quotaKey = "quota:emailMarketing:tenant:" + tenantId;

        // 尝试从 Redis 中获取配额（Redis 反序列化小数值可能返回 Integer，安全转 Long）
        Number quota = RedisUtil.strGet(quotaKey);
        if (quota != null) {
            return quota.longValue();
        }

        // 如果 Redis 中没有，从数据库加载并同步到 Redis
        Long dbQuota = queryCurrentQuota(tenantId);
        if (dbQuota > 0) {
            RedisUtil.strSet(quotaKey, dbQuota);
        }
        return dbQuota;
    }

    /**
     * 查询当前登录用户所属租户的剩余配额
     */
    public Long getCurrentQuota(SecurityUserInfo user) {
        if (ObjectUtil.isNull(user) || user.getTenantId() == null) {
            return 0L;
        }
        return getCurrentQuota(user.getTenantId());
    }

    /**
     * 消费邮件营销配额
     * <p>
     * 基于 Redis 实现分布式环境下的配额扣减，采用"先扣缓存，后更数据库"的策略。
     * 使用分布式锁保证并发安全，支持自动回滚机制确保数据一致性。
     * </p>
     *
     * @param consumeCount 需要消费的配额数量
     * @return 消费结果：true-消费成功；false-消费失败（配额不足、获取锁失败或操作异常）
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean consumeCount(Long tenantId, Long consumeCount) {
        return consumeCount(tenantId, consumeCount, null);
    }

    /**
     * 基于显式操作人上下文消费邮件营销配额
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean consumeCount(TenantEmailMarketingQuotaOperateContext context, Long consumeCount, String campaignName) {
        if (ObjectUtil.isNull(context) || context.getTenantId() == null) {
            return false;
        }
        return changeAvailableCount(context, consumeCount, false, ChangeTypeEnum.CONSUME, campaignName);
    }

    /**
     * 消费当前登录用户所属租户的邮件营销配额
     *
     * @param user         当前登录用户
     * @param consumeCount 需要消费的配额数量
     * @param campaignName 活动主题，记录到日志备注中（可为null）
     * @return 消费结果：true-消费成功；false-消费失败
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean consumeCount(SecurityUserInfo user, Long consumeCount, String campaignName) {
        TenantEmailMarketingQuotaOperateContext context = buildOperateContext(user);
        if (ObjectUtil.isNull(context) || context.getTenantId() == null) {
            return false;
        }
        return consumeCount(context, consumeCount, campaignName);
    }

    /**
     * 消费邮件营销配额，并支持记录活动主题
     *
     * @param tenantId     租户 ID
     * @param consumeCount 需要消费的配额数量
     * @param campaignName 活动主题，记录到日志备注中（可为null）
     * @return 消费结果：true-消费成功；false-消费失败（配额不足、获取锁失败或操作异常）
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean consumeCount(Long tenantId, Long consumeCount, String campaignName) {
        return consumeCount(TenantEmailMarketingQuotaOperateContext.system(tenantId, null, campaignName), consumeCount, campaignName);
    }

    /**
     * 基于显式操作人上下文冻结营销点数
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean freezeCount(TenantEmailMarketingQuotaOperateContext context, Long freezeCount, String remark) {
        if (ObjectUtil.isNull(context) || context.getTenantId() == null) {
            return false;
        }
        return changeAvailableCount(context, freezeCount, false, ChangeTypeEnum.FREEZE, remark);
    }

    /**
     * 冻结营销点数，冻结后会即时占用 availableCount
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean freezeCount(Long tenantId, Long freezeCount, String remark) {
        return freezeCount(TenantEmailMarketingQuotaOperateContext.system(tenantId, null, null), freezeCount, remark);
    }

    /**
     * 冻结当前登录用户所属租户的营销点数
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean freezeCount(SecurityUserInfo user, Long freezeCount, String remark) {
        TenantEmailMarketingQuotaOperateContext context = buildOperateContext(user);
        if (ObjectUtil.isNull(context) || context.getTenantId() == null) {
            return false;
        }
        return freezeCount(context, freezeCount, remark);
    }

    /**
     * 基于显式操作人上下文释放已冻结营销点数
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean releaseFrozenCount(TenantEmailMarketingQuotaOperateContext context, Long releaseCount, String remark) {
        if (ObjectUtil.isNull(context) || context.getTenantId() == null) {
            return false;
        }
        return changeAvailableCount(context, releaseCount, true, ChangeTypeEnum.RELEASE, remark);
    }

    /**
     * 释放已冻结的营销点数
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean releaseFrozenCount(Long tenantId, Long releaseCount, String remark) {
        return releaseFrozenCount(TenantEmailMarketingQuotaOperateContext.system(tenantId, null, null), releaseCount, remark);
    }

    /**
     * 基于显式操作人上下文补扣真实结算超出的营销点数
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean settleExtraCount(TenantEmailMarketingQuotaOperateContext context, Long extraCount, String remark) {
        if (ObjectUtil.isNull(context) || context.getTenantId() == null) {
            return false;
        }
        return changeAvailableCount(context, extraCount, false, ChangeTypeEnum.SETTLE_EXTRA, remark);
    }

    /**
     * 补扣真实结算超出的营销点数
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean settleExtraCount(Long tenantId, Long extraCount, String remark) {
        return settleExtraCount(TenantEmailMarketingQuotaOperateContext.system(tenantId, null, null), extraCount, remark);
    }

    /**
     * 记录任务最终实际消耗摘要日志，不重复扣减余额
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean recordTaskConsumeLog(TenantEmailMarketingQuotaOperateContext context, Long taskId,
                                        Long finalCost, String remark) {
        Long tenantId = context == null ? null : context.getTenantId();
        if (tenantId == null || taskId == null || finalCost == null || finalCost <= 0
                || CharSequenceUtil.isBlank(remark)) {
            return true;
        }
        if (tenantEmailMarketingQuotaLogService.existsConsumeLog(tenantId, taskId)) {
            return true;
        }
        TenantEmailMarketingQuota tenantQuota = baseMapper.selectById(tenantId);
        if (ObjectUtil.isNull(tenantQuota)) {
            return false;
        }
        TenantEmailMarketingQuotaLog quotaLog = new TenantEmailMarketingQuotaLog();
        quotaLog.setLogId(IdWorker.getId());
        quotaLog.setTenantId(tenantId);
        quotaLog.setLogType(ChangeTypeEnum.CONSUME.getValue());
        quotaLog.setName(context.getName());
        quotaLog.setChangeCount(finalCost);
        fillTaskConsumeSnapshot(quotaLog, tenantId, taskId, finalCost, tenantQuota.getAvailableCount());
        fillQuotaLogOperator(quotaLog, context);
        quotaLog.setOperateTime(new Date());
        quotaLog.setUpdateSource(1);
        quotaLog.setRemark(remark);
        return tenantEmailMarketingQuotaLogService.save(quotaLog);
    }

    /**
     * 从数据库获取租户配额
     * <p>
     * 查询数据库中租户的邮件营销配额，用于初始化 Redis 缓存。
     * </p>
     *
     * @param tenantId 租户 ID
     * @return 租户配额数量；如果租户不存在返回 0
     */
    private Long queryCurrentQuota(Long tenantId) {
        TenantEmailMarketingQuota tenantQuota = baseMapper.selectById(tenantId);
        if (ObjectUtil.isNotNull(tenantQuota)) {
            return tenantQuota.getAvailableCount();
        }
        return 0L;
    }

    /**
     * 扣减租户邮件营销余量
     *
     * @return 扣减结果
     */
    private boolean changeAvailableCount(TenantEmailMarketingQuotaOperateContext context, Long changeCount, boolean increment,
                                         ChangeTypeEnum changeType, String remark) {
        Long tenantId = context == null ? null : context.getTenantId();
        if (tenantId == null || changeCount == null || changeCount <= 0) {
            return true;
        }
        String quotaKey = "quota:emailMarketing:tenant:" + tenantId;
        String lockKey = "lock:emailMarketing:quota:change:" + tenantId;

        Boolean tryLock = false;
        try {
            tryLock = RedisUtil.tryLock(lockKey, 1, NumberConstants.TEN, TimeUnit.SECONDS);
            if (Boolean.FALSE.equals(tryLock)) {
                log.warn("租户【{}】获取营销点数锁失败，变更类型={}", tenantId, changeType);
                return false;
            }
            if (!RedisUtil.hasKey(quotaKey)) {
                Long dbQuota = queryCurrentQuota(tenantId);
                if (dbQuota == null || dbQuota < 0) {
                    return false;
                }
                RedisUtil.strSet(quotaKey, dbQuota);
            }

            Long remaining = increment
                    ? RedisUtil.strIncrement(quotaKey, changeCount)
                    : RedisUtil.strDecrement(quotaKey, changeCount);
            if (remaining == null) {
                log.warn("租户【{}】营销点数变更失败，Redis操作异常，变更类型={}", tenantId, changeType);
                return false;
            }
            if (!increment && remaining < 0) {
                RedisUtil.strIncrement(quotaKey, changeCount);
                return false;
            }

            if (!persistQuotaChange(context, tenantId, changeCount, increment, changeType, remark)) {
                if (increment) {
                    RedisUtil.strDecrement(quotaKey, changeCount);
                } else {
                    RedisUtil.strIncrement(quotaKey, changeCount);
                }
                return false;
            }
            return true;
        } catch (Exception e) {
            log.error("营销点数变更异常，租户 ID：{}，变更类型={}", tenantId, changeType, e);
            return false;
        } finally {
            if (Boolean.TRUE.equals(tryLock)) {
                RedisUtil.unlock(lockKey, 1);
            }
        }
    }

    /**
     * 持久化营销点数变更，并记录额度日志
     */
    private boolean persistQuotaChange(TenantEmailMarketingQuotaOperateContext context, Long tenantId,
                                       Long changeCount, boolean increment,
                                       ChangeTypeEnum changeType, String remark) {
        TenantEmailMarketingQuota tenantQuota = baseMapper.selectById(tenantId);
        if (ObjectUtil.isNull(tenantQuota)) {
            return false;
        }

        Long beforeCount = tenantQuota.getAvailableCount() == null ? 0L : tenantQuota.getAvailableCount();
        Long afterCount = increment ? beforeCount + changeCount : beforeCount - changeCount;
        LambdaUpdateWrapper<TenantEmailMarketingQuota> updateWrapper = new LambdaUpdateWrapper<TenantEmailMarketingQuota>()
                .eq(TenantEmailMarketingQuota::getTenantId, tenantId)
                .set(TenantEmailMarketingQuota::getAvailableCount, afterCount);
        if (!increment) {
            updateWrapper.ge(TenantEmailMarketingQuota::getAvailableCount, changeCount);
        }

        int rows = baseMapper.update(null, updateWrapper);
        if (rows < 1) {
            return false;
        }

        TenantEmailMarketingQuotaLog quotaLog = new TenantEmailMarketingQuotaLog();
        quotaLog.setLogId(IdWorker.getId());
        quotaLog.setTenantId(tenantId);
        quotaLog.setLogType(changeType.getValue());
        quotaLog.setName(context.getName());
        quotaLog.setBeforeCount(beforeCount);
        quotaLog.setChangeCount(changeCount);
        quotaLog.setAfterCount(afterCount);
        fillQuotaLogOperator(quotaLog, context);
        quotaLog.setOperateTime(new Date());
        quotaLog.setUpdateSource(1);
        if (CharSequenceUtil.isNotBlank(remark)) {
            quotaLog.setRemark(remark);
        }
        tenantEmailMarketingQuotaLogService.save(quotaLog);
        return true;
    }

    /**
     * 回填营销点数操作人信息，异步结算场景兜底为系统
     */
    private void fillQuotaLogOperator(TenantEmailMarketingQuotaLog quotaLog,
                                      TenantEmailMarketingQuotaOperateContext context) {
        if (ObjectUtil.isNull(context)) {
            quotaLog.setOperatorName("系统");
            return;
        }
        quotaLog.setOperator(context.getOperatorId());
        quotaLog.setOrgId(context.getOrgId());
        quotaLog.setOperatorName(CharSequenceUtil.blankToDefault(context.getOperatorName(), "系统"));
    }

    /**
     * 同步请求场景下，将登录用户转换为营销点数操作人上下文
     */
    private TenantEmailMarketingQuotaOperateContext buildOperateContext(SecurityUserInfo user) {
        if (ObjectUtil.isNull(user)) {
            return null;
        }
        TenantEmailMarketingQuotaOperateContext context = new TenantEmailMarketingQuotaOperateContext();
        context.setTenantId(user.getTenantId());
        context.setOrgId(user.getOrgId());
        context.setOperatorId(user.getUserId());
        context.setOperatorName(user.getRealName());
        return context;
    }

    /**
     * 根据任务额度流水回填最终实际消耗的前后快照
     */
    private void fillTaskConsumeSnapshot(TenantEmailMarketingQuotaLog quotaLog, Long tenantId, Long taskId,
                                         Long finalCost, Long currentAvailableCount) {
        List<TenantEmailMarketingQuotaLog> taskQuotaLogs = tenantEmailMarketingQuotaLogService.listTaskQuotaLogs(tenantId, taskId);
        if (CollUtil.isEmpty(taskQuotaLogs)) {
            fillTaskConsumeFallback(quotaLog, finalCost, currentAvailableCount);
            return;
        }
        int latestFreezeIndex = -1;
        for (int i = 0; i < taskQuotaLogs.size(); i++) {
            TenantEmailMarketingQuotaLog taskQuotaLog = taskQuotaLogs.get(i);
            if (Objects.equals(taskQuotaLog.getLogType(), ChangeTypeEnum.FREEZE.getValue())) {
                latestFreezeIndex = i;
            }
        }
        if (latestFreezeIndex < 0) {
            fillTaskConsumeFallback(quotaLog, finalCost, currentAvailableCount);
            return;
        }
        TenantEmailMarketingQuotaLog freezeLog = taskQuotaLogs.get(latestFreezeIndex);
        TenantEmailMarketingQuotaLog latestSettlementLog = null;
        for (int i = latestFreezeIndex + 1; i < taskQuotaLogs.size(); i++) {
            TenantEmailMarketingQuotaLog taskQuotaLog = taskQuotaLogs.get(i);
            if (Objects.equals(taskQuotaLog.getLogType(), ChangeTypeEnum.RELEASE.getValue())
                    || Objects.equals(taskQuotaLog.getLogType(), ChangeTypeEnum.SETTLE_EXTRA.getValue())) {
                latestSettlementLog = taskQuotaLog;
            }
        }
        Long beforeCount = freezeLog.getBeforeCount();
        Long afterCount = latestSettlementLog != null ? latestSettlementLog.getAfterCount() : freezeLog.getAfterCount();
        if (beforeCount == null || afterCount == null) {
            fillTaskConsumeFallback(quotaLog, finalCost, currentAvailableCount);
            return;
        }
        quotaLog.setBeforeCount(beforeCount);
        quotaLog.setAfterCount(afterCount);
    }

    /**
     * 历史任务无法精确关联冻结链路时，使用当前余额兜底生成消耗摘要
     */
    private void fillTaskConsumeFallback(TenantEmailMarketingQuotaLog quotaLog, Long finalCost, Long currentAvailableCount) {
        Long afterCount = currentAvailableCount == null ? 0L : currentAvailableCount;
        quotaLog.setAfterCount(afterCount);
        quotaLog.setBeforeCount(afterCount + finalCost);
    }

    /**
     * 分页查询配额消耗日志
     * <p>
     * 根据查询条件分页获取租户邮件营销配额的消耗日志记录。
     * 默认按操作时间倒序排列。
     * </p>
     *
     * @param reqVo 查询请求参数，包含分页信息、租户 ID、时间范围等过滤条件
     * @return 分页查询结果，包含日志列表和分页信息
     */
    public Page<TenantEmailMarketingQuotaLogPageVO> getLogs(TenantQuotaLogReqVO reqVo) {
        // 如果未指定排序字段和排序标记，默认按操作时间倒序
        if (CharSequenceUtil.isBlank(reqVo.getSortField()) && CharSequenceUtil.isBlank(reqVo.getSortMark())) {
            reqVo.setSortField("operate_time");
            reqVo.setSortMark("desc");
        }
        // 未传日志类型时，默认查询增量和消耗日志
        if (CollUtil.isEmpty(reqVo.getLogType())) {
            reqVo.setLogType(CollUtil.newArrayList((long) ChangeTypeEnum.INCREMENT.getValue(),
                    (long) ChangeTypeEnum.CONSUME.getValue()));
        }
        Page<TenantEmailMarketingQuotaLogPageVO> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<TenantEmailMarketingQuotaLogPageVO> logs = tenantEmailMarketingQuotaLogService.getLogs(reqVo, page);
        String systemName = i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATE_NAME, UserLocaleContextHolder.getLocale());
        if (CollUtil.isNotEmpty(logs.getRecords())) {
            for (TenantEmailMarketingQuotaLogPageVO log : logs.getRecords()) {
                log.setLogTypeName(ChangeTypeEnum.get(log.getLogType()));
                if (Objects.equals(log.getOperator(), CommonConstants.SYSTEM_BY)) {
                    log.setOperatorName(systemName);
                }
            }
        }
        return logs;
    }
}

