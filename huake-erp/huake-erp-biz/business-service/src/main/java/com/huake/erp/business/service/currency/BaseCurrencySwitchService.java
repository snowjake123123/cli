package com.huake.erp.business.service.currency;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BaseCurrencySwitchBatchMapper;
import com.huake.erp.business.entity.BizBaseCurrencySwitchBatch;
import com.huake.erp.fms.service.FmsInventoryReconciliationBuildService;
import com.huake.erp.business.vo.req.OrgBaseCurrencySwitchSaveReqVo;
import com.huake.erp.business.vo.resp.OrgBaseCurrencySwitchPendingRespVo;
import com.huake.erp.business.vo.resp.OrgBaseCurrencySwitchPrecheckRespVo;
import com.huake.erp.business.vo.resp.OrgBaseCurrencySwitchRecordRespVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.context.TenantIgnoreContext;
import com.huake.erp.common.redis.util.RedissonUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.system.entity.buildin.MBaseData;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.OrgBaseCurrencyService;
import com.huake.erp.user.service.SysMenuService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;

import javax.annotation.PreDestroy;
import javax.annotation.Resource;
import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Date;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * 本位币切换入口与后台执行协调，保存前同步冻结预检，执行前再次校验。
 *
 * <p>同租户组织的计划写入、执行和恢复共用自动续期锁。状态1为待执行，
 * 状态2包含冻结后的等待、预检和重算；执行前失败置7，重算失败沿用审计恢复。</p>
 *
 * @author 杨海生
 * @since 2026-10-13
 */
@Slf4j
@Service
public class BaseCurrencySwitchService extends ServiceImpl<BaseCurrencySwitchBatchMapper, BizBaseCurrencySwitchBatch> {

    /**
     * 冻结后、完整预检前的等待秒数，为在途业务提交留出缓冲。
     */
    private static final int FREEZE_WAIT_SECONDS = 60;

    /**
     * 本地计时器仅负责到点投递，不执行预检或重算。
     */
    private final ScheduledExecutorService scheduledTriggerExecutor = Executors.newSingleThreadScheduledExecutor(runnable -> {
        // 禁止长期计时线程继承首次保存请求的令牌、租户等线程上下文。
        Thread thread = new Thread(null, runnable, "base-currency-switch-timer", 0, false);
        thread.setDaemon(true);
        return thread;
    });

    @Resource
    private DataSource dataSource;
    @Resource
    private BaseCurrencySwitchPlanService planService;
    @Resource
    private BaseCurrencyPrecheckService precheckService;
    @Resource
    private BaseCurrencyRecalcExecutor recalcExecutor;
    @Resource
    private OrgBaseCurrencyService orgBaseCurrencyService;
    @Resource
    private BaseCurrencyFreezeService freezeService;
    @Resource
    private FmsInventoryReconciliationBuildService inventoryReconciliationBuildService;
    @Resource(name = "baseCurrencySwitchTaskExecutor")
    private ThreadPoolTaskExecutor baseCurrencySwitchTaskExecutor;
    @Resource
    private SysMenuService sysMenuService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private BaseCurrencySwitchNotificationService notificationService;

    /**
     * 在发起计划前返回当前组织业务单据限制，不冻结或写入批次。
     *
     * @return 业务单据限制预检结果
     */
    public OrgBaseCurrencySwitchPrecheckRespVo precheck() {
        assertSettingPermission();
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        return precheckService.precheckDocuments(simpleUser.getOrgId(), simpleUser.getTenantId());
    }

    /**
     * 返回当前组织的待执行计划，没有计划时返回空。
     *
     * @return 待执行信息
     */
    public OrgBaseCurrencySwitchPendingRespVo pending() {
        assertSettingPermission();
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        log.debug("查询待执行本位币计划，orgId = {}", simpleUser.getOrgId());
        BizBaseCurrencySwitchBatch batch = getOne(Wrappers.<BizBaseCurrencySwitchBatch>lambdaQuery()
                .eq(BizBaseCurrencySwitchBatch::getOrgId, simpleUser.getOrgId())
                .eq(BizBaseCurrencySwitchBatch::getStatus, 1));
        if (batch == null) {
            return null;
        }
        MBaseData current = orgBaseCurrencyService.getBaseCurrencyData(simpleUser.getOrgId(), simpleUser.getTenantId());
        OrgBaseCurrencySwitchPendingRespVo result = new OrgBaseCurrencySwitchPendingRespVo();
        result.setSwitchId(batch.getId());
        result.setCurrentCurrencyId(current == null ? null : current.getBaseDataId());
        result.setCurrentCurrency(orgBaseCurrencyService.getOrgBaseCurrency(simpleUser.getOrgId(), simpleUser.getTenantId()));
        result.setToCurrency(batch.getToCurrencyName());
        result.setScheduledTime(batch.getScheduledTime());
        return result;
    }

    /**
     * 全量查询当前组织待执行、已完成及失败相关记录，其他状态不开放。
     *
     * @return 创建时间倒序的记录
     */
    public List<OrgBaseCurrencySwitchRecordRespVo> records() {
        assertSettingPermission();
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        log.debug("查询本位币切换记录，orgId = {}", simpleUser.getOrgId());
        List<OrgBaseCurrencySwitchRecordRespVo> records = baseMapper.selectVisibleRecords(simpleUser.getOrgId());
        Map<Integer, String> statusNames = Map.of(
                1, "baseCurrency.switch.pending",
                3, "baseCurrency.switch.completed",
                4, "baseCurrency.switch.recovering",
                5, "baseCurrency.switch.recovered",
                7, "baseCurrency.switch.precheckFailed");
        records.forEach(record -> record.setStatusName(i18nConverter.convertConstant(
                statusNames.get(record.getStatus()), UserLocaleContextHolder.getLocale())));
        log.debug("本位币切换记录查询完成，orgId = {}, count = {}", simpleUser.getOrgId(), records.size());
        return records;
    }

    /**
     * 同步冻结预检并保存计划；即时切换提交后立即失效会话，未来计划到期执行时退出。
     *
     * @param request 保存请求
     * @return 切换记录 ID
     */
    public Long savePlan(OrgBaseCurrencySwitchSaveReqVo request) {
        assertSettingPermission();
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        log.info("受理本位币切换计划，orgId = {}, switchId = {}", simpleUser.getOrgId(), request.getSwitchId());
        String lockKey = lockKey(simpleUser.getTenantId(), simpleUser.getOrgId());
        if (!RedissonUtil.tryLock(lockKey)) {
            throw new ServiceException(AdminErrorCode.ORG_BASE_CURRENCY_SWITCH_BATCH_CONFLICT);
        }
        Long switchId;
        BizBaseCurrencySwitchBatch batch;
        try {
            freezeService.beginPrecheck(simpleUser.getOrgId());
            try {
                // 跨Bean调用保证预检冻结持续到保存事务提交或回滚完成。
                switchId = planService.savePlan(request);
                batch = getById(switchId);
                // 即时切换在保存预检通过且事务提交后退出，避免再等待后台60秒缓冲与复检。
                if (isDue(batch)) {
                    freezeService.invalidateSessions(batch);
                    log.info("本位币即时切换保存预检通过并已失效会话，batchId = {}, orgId = {}",
                            batch.getId(), batch.getOrgId());
                }
            } finally {
                freezeService.endPrecheck(simpleUser.getOrgId());
            }
        } finally {
            RedissonUtil.unlock(lockKey);
        }
        executeScheduledBatch(batch);
        return switchId;
    }

    /**
     * 取消当前组织计划，与到点执行及改期共享组织锁。
     *
     * @param switchId 切换记录 ID
     */
    public void cancelPlan(Long switchId) {
        assertSettingPermission();
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        String lockKey = lockKey(simpleUser.getTenantId(), simpleUser.getOrgId());
        if (!RedissonUtil.tryLock(lockKey)) {
            // 已取消记录不会再进入执行态，其他新批次正在执行也不影响重复取消成功。
            if (count(Wrappers.<BizBaseCurrencySwitchBatch>lambdaQuery()
                    .eq(BizBaseCurrencySwitchBatch::getId, switchId)
                    .eq(BizBaseCurrencySwitchBatch::getOrgId, simpleUser.getOrgId())
                    .eq(BizBaseCurrencySwitchBatch::getStatus, 6)) > 0) {
                return;
            }
            throw new ServiceException(AdminErrorCode.ORG_BASE_CURRENCY_SWITCH_BATCH_CONFLICT);
        }
        try {
            planService.cancelPlan(switchId);
        } finally {
            RedissonUtil.unlock(lockKey);
        }
    }

    /**
     * 跨租户扫描已到期的待执行批次，包含历史计划时间为空的立即任务。
     *
     * @return 可投递批次快照，执行前仍须重读
     */
    public List<BizBaseCurrencySwitchBatch> findDueScheduledBatches() {
        log.debug("扫描到期待执行的本位币切换计划");
        boolean ignored = TenantIgnoreContext.isIgnored();
        TenantIgnoreContext.setIgnore(true);
        try {
            return list(Wrappers.<BizBaseCurrencySwitchBatch>lambdaQuery()
                    .eq(BizBaseCurrencySwitchBatch::getStatus, 1)
                    .and(query -> query.isNull(BizBaseCurrencySwitchBatch::getScheduledTime)
                            .or().le(BizBaseCurrencySwitchBatch::getScheduledTime, new Date())));
        } finally {
            if (!ignored) {
                TenantIgnoreContext.clear();
            }
        }
    }

    /**
     * 到期计划立即异步投递，未来计划注册本地到点触发；失败交由定时补扫。
     *
     * @param batch 已保存的待执行批次快照，执行前仍须重读状态与时间
     */
    public void executeScheduledBatch(BizBaseCurrencySwitchBatch batch) {
        if (batch == null || !Objects.equals(batch.getStatus(), 1)) {
            return;
        }
        if (isDue(batch)) {
            dispatch(batch);
            return;
        }
        try {
            long delayMillis = Math.max(0, batch.getScheduledTime().getTime() - System.currentTimeMillis());
            // shortcut: 旧计时器由执行前重读拦截；大量长期改期时再增加计时器取消管理。
            scheduledTriggerExecutor.schedule(() -> dispatch(batch), delayMillis, TimeUnit.MILLISECONDS);
            log.info("本位币计划已注册本地计时，batchId = {}, scheduledTime = {}", batch.getId(), batch.getScheduledTime());
        } catch (RuntimeException e) {
            log.error("本位币本地计时注册失败，保留待执行记录等待补扫，batchId = {}", batch.getId(), e);
        }
    }

    /**
     * 服务启动时跨租户重建待执行计划的计时，已到期计划直接异步投递。
     */
    public void restorePendingTimers() {
        log.debug("启动扫描待执行本位币计划并重建计时");
        boolean ignored = TenantIgnoreContext.isIgnored();
        TenantIgnoreContext.setIgnore(true);
        List<BizBaseCurrencySwitchBatch> batches;
        try {
            batches = list(Wrappers.<BizBaseCurrencySwitchBatch>lambdaQuery()
                    .eq(BizBaseCurrencySwitchBatch::getStatus, 1));
        } finally {
            if (!ignored) {
                TenantIgnoreContext.clear();
            }
        }
        log.info("启动重建本位币待执行计划计时，count = {}", batches.size());
        batches.forEach(this::executeScheduledBatch);
    }

    /**
     * 服务关闭时丢弃本地计时，持久化计划由重启重建或定时补扫接管。
     */
    @PreDestroy
    public void shutdownScheduledTriggers() {
        scheduledTriggerExecutor.shutdownNow();
        log.info("本位币本地计时已关闭，未执行计划保留在数据库");
    }

    /**
     * 启动及每30分钟调度补扫中断批次与终态遗留冻结，覆盖旧锁尚未过期的恢复空窗。
     *
     * <p>恢复工作线程必须取得组织锁并重读状态；其他节点正常执行时取不到锁直接跳过。</p>
     */
    public void recoverInterruptedBatches() {
        log.debug("扫描待恢复或待解冻的本位币批次");
        boolean ignored = TenantIgnoreContext.isIgnored();
        TenantIgnoreContext.setIgnore(true);
        try {
            List<Long> frozenBatchIds = freezeService.findFrozenBatchIds();
            List<BizBaseCurrencySwitchBatch> batches = list(Wrappers.<BizBaseCurrencySwitchBatch>lambdaQuery()
                    .and(query -> query.in(BizBaseCurrencySwitchBatch::getStatus, List.of(2, 4))
                            .or(!frozenBatchIds.isEmpty(), terminal -> terminal
                                    .in(BizBaseCurrencySwitchBatch::getStatus, List.of(3, 5, 7))
                                    .in(BizBaseCurrencySwitchBatch::getId, frozenBatchIds))
                            .or(pendingNotice -> pendingNotice
                                    .in(BizBaseCurrencySwitchBatch::getStatus, List.of(3, 5, 7))
                                    .eq(BizBaseCurrencySwitchBatch::getResultNotificationSent, 0))));
            batches.forEach(batch -> {
                try {
                    baseCurrencySwitchTaskExecutor.execute(() -> recoverOrphan(batch, "补扫中断或恢复失败的批次"));
                } catch (RuntimeException e) {
                    log.error("本位币恢复投递失败，下轮补扫，batchId = {}", batch.getId(), e);
                }
            });
        } finally {
            if (!ignored) {
                TenantIgnoreContext.clear();
            }
        }
    }

    /**
     * 通知失败只记录并由终态补扫重试，不重新执行切换或金额恢复。
     */
    private void notifyTerminalSafely(BizBaseCurrencySwitchBatch batch) {
        try {
            notificationService.notifyTerminal(batch);
        } catch (RuntimeException e) {
            log.error("本位币终态通知失败，等待补扫重试，batchId = {}", batch.getId(), e);
        }
    }

    private void dispatch(BizBaseCurrencySwitchBatch batch) {
        try {
            baseCurrencySwitchTaskExecutor.execute(() -> executeDueBatch(batch));
        } catch (RuntimeException e) {
            // 已持久化待执行记录不能因线程池拒绝而报保存失败，下轮调度补扫。
            log.error("本位币切换投递失败，保留待执行记录等待补扫，batchId = {}", batch.getId(), e);
        }
    }

    private void executeDueBatch(BizBaseCurrencySwitchBatch snapshot) {
        String lockKey = lockKey(snapshot.getTenantId(), snapshot.getOrgId());
        if (!RedissonUtil.tryLock(lockKey)) {
            return;
        }
        boolean ignored = TenantIgnoreContext.isIgnored();
        TenantIgnoreContext.setIgnore(true);
        try {
            withDatabaseLock(snapshot, () -> {
                try {
                    executeLockedBatch(snapshot);
                } finally {
                    notifyTerminalSafely(snapshot);
                }
            });
        } catch (Exception e) {
            log.error("本位币后台任务异常，冻结态由恢复流程接管，batchId = {}", snapshot.getId(), e);
        } finally {
            if (!ignored) {
                TenantIgnoreContext.clear();
            }
            RedissonUtil.unlock(lockKey);
        }
    }

    /**
     * 持有组织 Redis 锁和数据库会话锁后领取并执行批次。
     */
    private void executeLockedBatch(BizBaseCurrencySwitchBatch snapshot) {
        // 1. 取得锁后重读，旧快照不得绕过取消或改期。
        BizBaseCurrencySwitchBatch batch = getById(snapshot.getId());
        if (!sameScope(batch, snapshot) || !isDue(batch)) {
            return;
        }
        Date now = new Date();
        boolean claimed = update(Wrappers.<BizBaseCurrencySwitchBatch>lambdaUpdate()
                .set(BizBaseCurrencySwitchBatch::getStatus, 2)
                .set(BizBaseCurrencySwitchBatch::getStartTime, now)
                .eq(BizBaseCurrencySwitchBatch::getId, batch.getId())
                .eq(BizBaseCurrencySwitchBatch::getStatus, 1)
                .and(query -> query.isNull(BizBaseCurrencySwitchBatch::getScheduledTime)
                        .or().le(BizBaseCurrencySwitchBatch::getScheduledTime, now)));
        if (!claimed) {
            return;
        }
        batch.setStatus(2);
        batch.setStartTime(now);
        // 2. 冻结并等待后完成全量预检，通过后才失效全部会话。
        if (!prepareExecution(batch)) {
            return;
        }
        // 旧币快照转为既有失效态，BUILDING worker 的 READY CAS 随之失败。
        inventoryReconciliationBuildService.invalidateForBaseCurrencySwitch(
                batch.getTenantId(), batch.getOrgId());
        // 3. 金额写入后的失败只能走审计恢复，不得标记为未改数据的预检失败。
        recalcExecutor.execute(batch);
    }

    /**
     * 进入执行冻结后等待在途业务缓冲并复检，通过后失效会话；准备失败时不进入金额重算。
     *
     * @param batch 已领取的执行中批次
     * @return 是否通过执行前准备
     */
    private boolean prepareExecution(BizBaseCurrencySwitchBatch batch) {
        try {
            // 后台等待和复检均属于执行阶段，不再设置保存预检标记，避免退出后提示阶段倒退。
            freezeService.markFrozen(batch.getOrgId(), batch.getId());
            Map<String, Object> documents = documentSummary(batch);
            if (!Boolean.TRUE.equals(documents.get("documentsAllowed"))) {
                update(Wrappers.<BizBaseCurrencySwitchBatch>lambdaUpdate()
                        .set(BizBaseCurrencySwitchBatch::getPrecheckSummary, precheckService.toSummaryJson(documents))
                        .eq(BizBaseCurrencySwitchBatch::getId, batch.getId())
                        .eq(BizBaseCurrencySwitchBatch::getStatus, 2));
                throw new ServiceException(AdminErrorCode.ORG_BASE_CURRENCY_SWITCH_DOCUMENTS_EXIST);
            }
            // shortcut: 固定等待仅缓解在途事务竞态，超长事务需事务屏障。
            log.info("本位币切换冻结后开始等待，batchId = {}, orgId = {}, waitSeconds = {}",
                    batch.getId(), batch.getOrgId(), FREEZE_WAIT_SECONDS);
            TimeUnit.SECONDS.sleep(FREEZE_WAIT_SECONDS);
            log.info("本位币切换冻结等待完成，开始执行前校验，batchId = {}, orgId = {}",
                    batch.getId(), batch.getOrgId());
            String current = orgBaseCurrencyService.getOrgBaseCurrency(batch.getOrgId(), batch.getTenantId());
            if (!Objects.equals(current, batch.getFromCurrencyName())) {
                throw new ServiceException(AdminErrorCode.ORG_BASE_CURRENCY_SWITCH_STATUS_INVALID);
            }
            orgBaseCurrencyService.assertCurrencySelectable(batch.getToCurrencyName());
            Map<String, Object> summary = precheckService.precheck(batch);
            update(Wrappers.<BizBaseCurrencySwitchBatch>lambdaUpdate()
                    .set(BizBaseCurrencySwitchBatch::getPrecheckSummary, precheckService.toSummaryJson(summary))
                    .eq(BizBaseCurrencySwitchBatch::getId, batch.getId())
                    .eq(BizBaseCurrencySwitchBatch::getStatus, 2));
            precheckService.assertPassed(summary);
            // 未来计划在执行复检通过后退出，即时计划再次失效期间可能新登录的会话。
            freezeService.invalidateSessions(batch);
            log.info("本位币切换预检通过并已失效会话，batchId = {}, orgId = {}",
                    batch.getId(), batch.getOrgId());
            return true;
        } catch (Exception e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            log.error("本位币切换执行前校验失败，batchId = {}", batch.getId(), e);
            String reason = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            boolean failed = update(Wrappers.<BizBaseCurrencySwitchBatch>lambdaUpdate()
                    .set(BizBaseCurrencySwitchBatch::getStatus, 7)
                    .set(BizBaseCurrencySwitchBatch::getEndTime, new Date())
                    .set(BizBaseCurrencySwitchBatch::getErrorMsg, reason.substring(0, Math.min(reason.length(), 2000)))
                    .eq(BizBaseCurrencySwitchBatch::getId, batch.getId())
                    .eq(BizBaseCurrencySwitchBatch::getStatus, 2));
            if (failed) {
                freezeService.unmarkFrozen(batch);
            }
            return false;
        }
    }

    /**
     * 执行冻结后先查业务存在性，拦截时仍保留与完整预检一致的限制摘要。
     */
    private Map<String, Object> documentSummary(BizBaseCurrencySwitchBatch batch) {
        OrgBaseCurrencySwitchPrecheckRespVo result = precheckService.precheckDocuments(batch.getOrgId(), batch.getTenantId());
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("allowExistingDocuments", result.isAllowExistingDocuments());
        summary.put("hasBusinessDocuments", result.isHasBusinessDocuments());
        summary.put("documentsAllowed", result.isPassed());
        summary.put("documentErrorCode", result.getErrorCode());
        summary.put("passed", result.isPassed());
        return summary;
    }

    /**
     * 恢复启动遗留批次，取得同一组织执行锁后重读，避免恢复其他节点正在执行的任务。
     *
     * @param snapshot 启动扫描批次
     * @param reason 恢复原因
     */
    public void recoverOrphan(BizBaseCurrencySwitchBatch snapshot, String reason) {
        log.debug("尝试恢复中断本位币批次，batchId = {}", snapshot.getId());
        // 1. 与执行共用组织锁，禁止补扫抢占正常执行或新批次冻结。
        String lockKey = lockKey(snapshot.getTenantId(), snapshot.getOrgId());
        if (!RedissonUtil.tryLock(lockKey)) {
            return;
        }
        boolean ignored = TenantIgnoreContext.isIgnored();
        TenantIgnoreContext.setIgnore(true);
        try {
            withDatabaseLock(snapshot, () -> {
                try {
                    recoverLockedBatch(snapshot, reason);
                } finally {
                    notifyTerminalSafely(snapshot);
                }
            });
        } catch (Exception e) {
            log.error("本位币批次恢复失败，保留冻结态等待补扫，batchId = {}", snapshot.getId(), e);
        } finally {
            if (!ignored) {
                TenantIgnoreContext.clear();
            }
            RedissonUtil.unlock(lockKey);
        }
    }

    private void recoverLockedBatch(BizBaseCurrencySwitchBatch snapshot, String reason) {
        // 2. 取得锁后按持久化状态分流，终态不进入金额恢复。
        BizBaseCurrencySwitchBatch batch = getById(snapshot.getId());
        if (sameScope(batch, snapshot) && List.of(2, 4).contains(batch.getStatus())) {
            freezeService.markFrozen(batch.getOrgId(), batch.getId());
            freezeService.invalidateSessions(batch);
            inventoryReconciliationBuildService.invalidateForBaseCurrencySwitch(
                    batch.getTenantId(), batch.getOrgId());
            recalcExecutor.recover(batch, reason);
        } else if (sameScope(batch, snapshot) && List.of(3, 5, 7).contains(batch.getStatus())) {
            // 终态只清理所属冻结键，禁止再次回写旧金额或改变会话版本。
            freezeService.unmarkFrozen(batch);
        }
    }

    /**
     * 执行与恢复共用数据库会话锁，覆盖共享业务库但 Redis 不同的开发实例。
     * 锁由独立连接持有至同步任务返回，连接中断由 MySQL 释放，不开启长事务。
     */
    private void withDatabaseLock(BizBaseCurrencySwitchBatch batch, Runnable action) {
        String key = "baseCurrency:" + batch.getTenantId() + ":" + batch.getOrgId();
        try (Connection connection = dataSource.getConnection()) {
            try (PreparedStatement statement = connection.prepareStatement("SELECT GET_LOCK(?, 0)")) {
                statement.setString(1, key);
                try (ResultSet result = statement.executeQuery()) {
                    if (!result.next() || result.getInt(1) != 1) {
                        log.debug("本位币组织数据库锁被占用，本次跳过，batchId = {}", batch.getId());
                        return;
                    }
                }
            }
            try {
                action.run();
            } finally {
                try (PreparedStatement statement = connection.prepareStatement("SELECT RELEASE_LOCK(?)")) {
                    statement.setString(1, key);
                    try (ResultSet result = statement.executeQuery()) {
                        if (!result.next() || result.getInt(1) != 1) {
                            throw new IllegalStateException("BASE_CURRENCY_DATABASE_LOCK_LOST:" + batch.getId());
                        }
                    }
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("BASE_CURRENCY_DATABASE_LOCK_FAILED:" + batch.getId(), e);
        }
    }

    private void assertSettingPermission() {
        // 复用现有菜单的版本、角色继承、用户授权及管理员例外，不能只依赖URL鉴权开关。
        boolean allowed = sysMenuService.getUserMenuList().stream()
                .anyMatch(menu -> "system:param:detail".equals(menu.getPermission()));
        if (!allowed) {
            throw new ServiceException(AdminErrorCode.ORG_BASE_CURRENCY_SWITCH_PERMISSION_DENIED);
        }
    }

    private boolean isDue(BizBaseCurrencySwitchBatch batch) {
        return batch != null && Objects.equals(batch.getStatus(), 1)
                && (batch.getScheduledTime() == null || !batch.getScheduledTime().after(new Date()));
    }

    private boolean sameScope(BizBaseCurrencySwitchBatch batch, BizBaseCurrencySwitchBatch snapshot) {
        return batch != null && Objects.equals(batch.getOrgId(), snapshot.getOrgId())
                && Objects.equals(batch.getTenantId(), snapshot.getTenantId());
    }

    private String lockKey(Long tenantId, Long orgId) {
        return "org:baseCurrencySwitch:lock:" + tenantId + ":" + orgId;
    }
}
