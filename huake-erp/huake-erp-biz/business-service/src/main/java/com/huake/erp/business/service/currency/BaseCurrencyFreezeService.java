package com.huake.erp.business.service.currency;

import com.huake.erp.business.dao.BaseCurrencySwitchBatchMapper;
import com.huake.erp.business.entity.BizBaseCurrencySwitchBatch;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.redis.util.RedissonUtil;
import com.huake.erp.common.context.TenantIgnoreContext;
import com.huake.erp.common.tools.contants.SecCacheKey;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 本位币切换冻结服务（GGXM-2285，TX-164）。
 *
 * <p>冻结状态双源判定：Redis 标记（执行器秒级置位/清除）+ 批次表状态（status=2 执行中 /
 * 4 恢复中，Redis 丢失时兜底，保证重启后冻结不失效）。冻结期间组织的业务写入被拦截
 * （见 BaseCurrencyFreezeInterceptor），成本编排等内部链路由入口 checkNotFrozen 兜底。</p>
 *
 * @author 杨海生
 * @since 2026-10-13
 */
@Slf4j
@Service
public class BaseCurrencyFreezeService {

    /**
     * 冻结 Redis key 前缀（value 为批次id）；常量定义在 SecCacheKey，供 LoginFilter 封窗跨模块共用。
     */
    private static final String FREEZE_KEY_PREFIX = SecCacheKey.ORG_BASE_CURRENCY_SWITCH_FROZEN;

    /**
     * 批次表冻结态：2 执行中、4 执行失败恢复中。
     */
    private static final List<Integer> FROZEN_BATCH_STATUS = List.of(2, 4);

    @Resource
    private BaseCurrencySwitchBatchMapper batchMapper;

    /**
     * 判断组织是否处于本位币切换冻结中（双源：Redis 标记或存在冻结态批次）。
     *
     * <p>登录链（OrgFrozenChecker→validateUser）、Job、Runner 等无登录会话线程也会调用：
     * 批次表受租户拦截器管辖（不在 MybatisTenantHandler 忽略名单），无会话时
     * getTenantId() 取不到用户会 NPE，故查询前忽略租户线（本查询按 org_id 精确过滤，
     * org 唯一归属租户，无越权风险）。</p>
     *
     * @param orgId 组织id
     * @return true=冻结中
     */
    public boolean isFrozen(Long orgId) {
        if (orgId == null) {
            return false;
        }
        if (isPrechecking(orgId) || RedisUtil.strExistKey(FREEZE_KEY_PREFIX + orgId)) {
            return true;
        }
        try {
            TenantIgnoreContext.setIgnore(true);
            Long frozenCount = batchMapper.selectCount(Wrappers.<BizBaseCurrencySwitchBatch>lambdaQuery()
                    .eq(BizBaseCurrencySwitchBatch::getOrgId, orgId)
                    .in(BizBaseCurrencySwitchBatch::getStatus, FROZEN_BATCH_STATUS)
                    .eq(BizBaseCurrencySwitchBatch::getDeleteFlag, 0));
            return frozenCount != null && frozenCount > 0;
        } finally {
            TenantIgnoreContext.clear();
        }
    }

    /**
     * 进入保存前预检冻结；使用独立 watchdog 锁，后台复检沿用执行冻结。
     *
     * @param orgId 组织 ID
     */
    public void beginPrecheck(Long orgId) {
        if (!RedissonUtil.tryLock(SecCacheKey.ORG_BASE_CURRENCY_PRECHECK_FROZEN + orgId)) {
            throw new ServiceException(AdminErrorCode.ORG_BASE_CURRENCY_SWITCH_PRECHECKING);
        }
        log.info("本位币预检冻结开始，orgId = {}", orgId);
    }

    /**
     * 当前预检线程释放临时冻结，不触碰执行或恢复标记。
     *
     * @param orgId 组织 ID
     */
    public void endPrecheck(Long orgId) {
        RedissonUtil.unlock(SecCacheKey.ORG_BASE_CURRENCY_PRECHECK_FROZEN + orgId);
        log.info("本位币预检冻结结束，orgId = {}", orgId);
    }

    /**
     * 判断组织是否正处于保存前预检；后台执行复检不使用此阶段标记。
     *
     * @param orgId 组织 ID
     * @return true 表示预检冻结中
     */
    public boolean isPrechecking(Long orgId) {
        return orgId != null && RedisUtil.strExistKey(SecCacheKey.ORG_BASE_CURRENCY_PRECHECK_FROZEN + orgId);
    }

    /**
     * 冻结组织业务写入（执行器进入执行阶段时调用）。
     *
     * @param orgId   组织id
     * @param batchId 切换批次id
     */
    public void markFrozen(Long orgId, Long batchId) {
        RedisUtil.strSet(FREEZE_KEY_PREFIX + orgId, String.valueOf(batchId));
        log.info("org base currency switch frozen, orgId = {}, batchId = {}", orgId, batchId);
    }

    /**
     * 更换组织会话版本，PC、APP及检查账号的旧会话在下次请求时统一失效。
     * 每次生成独立版本，避免保存与执行复用同一批次时漏掉期间新登录的会话。
     * 解冻只清冻结标记，不恢复旧版本，无需扫描全部用户或缓存令牌。
     *
     * @param batch 已通过预检并提交的计划，或执行/恢复中的批次
     */
    public void invalidateSessions(BizBaseCurrencySwitchBatch batch) {
        RedisUtil.strSet(SecCacheKey.ORG_BASE_CURRENCY_SESSION_VERSION
                + batch.getTenantId() + ":" + batch.getOrgId(), batch.getId() + ":" + UUID.randomUUID());
    }

    /**
     * 终态解冻：调用方须持有组织切换锁，仅删除本批次标记，失败交给补扫重试。
     *
     * @param batch 已持久化终态的批次
     */
    public void unmarkFrozen(BizBaseCurrencySwitchBatch batch) {
        try {
            String key = FREEZE_KEY_PREFIX + batch.getOrgId();
            String frozenBatchId = RedisUtil.strGet(key);
            // 所有冻结与解冻共用组织锁，核对后删除不会误清新批次的标记。
            if (String.valueOf(batch.getId()).equals(frozenBatchId)) {
                RedisUtil.strDelByKey(key);
                log.info("本位币切换解冻完成，orgId = {}, batchId = {}", batch.getOrgId(), batch.getId());
            }
        } catch (Exception e) {
            log.warn("本位币终态解冻失败，保留金额及状态等待补扫，orgId = {}, batchId = {}",
                    batch.getOrgId(), batch.getId(), e);
        }
    }

    /**
     * 扫描冻结标记引用的批次，供启动及分钟补扫清理终态遗留键。
     *
     * @return 当前仍存在冻结标记的批次id
     */
    public List<Long> findFrozenBatchIds() {
        List<Long> batchIds = new ArrayList<>();
        for (String key : RedisUtil.getScanKeys(FREEZE_KEY_PREFIX, RedisUtil.LikeType.AFTER, 100L)) {
            String value = RedisUtil.strGet(key);
            if (value != null) {
                try {
                    batchIds.add(Long.valueOf(value));
                } catch (NumberFormatException e) {
                    log.error("本位币冻结标记不是批次id，保留标记等待人工核对，key = {}", key, e);
                }
            }
        }
        return batchIds;
    }

    /**
     * 断言当前组织未冻结，冻结中抛出 16766（内部链路入口兜底）。
     */
    public void checkNotFrozenForCurrentOrg() {
        Long orgId = SecurityUtil.getCurrentOrgId();
        if (orgId != null && isFrozen(orgId)) {
            throw new ServiceException(isPrechecking(orgId)
                    ? AdminErrorCode.ORG_BASE_CURRENCY_SWITCH_PRECHECKING : AdminErrorCode.ORG_BASE_CURRENCY_SWITCH_FROZEN);
        }
    }

    /**
     * 断言指定组织未冻结（定时任务等无登录上下文链路）。
     *
     * @param orgId 组织id
     */
    public void checkNotFrozen(Long orgId) {
        if (isFrozen(orgId)) {
            throw new ServiceException(isPrechecking(orgId)
                    ? AdminErrorCode.ORG_BASE_CURRENCY_SWITCH_PRECHECKING : AdminErrorCode.ORG_BASE_CURRENCY_SWITCH_FROZEN);
        }
    }

    /**
     * 判断全局是否存在冻结中的切换批次（跨租户/跨组织的一次性修复类操作使用）。
     * 无登录会话线程（Job 等）可调，同 {@link #isFrozen(Long)} 忽略租户线。
     *
     * @return true=存在冻结中批次
     */
    public boolean anyFrozen() {
        if (!RedisUtil.getScanKeys(SecCacheKey.ORG_BASE_CURRENCY_PRECHECK_FROZEN, RedisUtil.LikeType.AFTER, 100L).isEmpty()) {
            log.debug("存在本位币预检冻结，暂停全局维护任务");
            return true;
        }
        try {
            TenantIgnoreContext.setIgnore(true);
            Long frozenCount = batchMapper.selectCount(Wrappers.<BizBaseCurrencySwitchBatch>lambdaQuery()
                    .in(BizBaseCurrencySwitchBatch::getStatus, FROZEN_BATCH_STATUS)
                    .eq(BizBaseCurrencySwitchBatch::getDeleteFlag, 0));
            return frozenCount != null && frozenCount > 0;
        } finally {
            TenantIgnoreContext.clear();
        }
    }
}
