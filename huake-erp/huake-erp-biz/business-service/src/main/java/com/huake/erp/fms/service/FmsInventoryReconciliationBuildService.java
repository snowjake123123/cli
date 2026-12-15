package com.huake.erp.fms.service;

import cn.hutool.crypto.digest.DigestUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.business.service.currency.BaseCurrencyFreezeService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.fms.dao.FmsInventoryReconciliationBuildMapper;
import com.huake.erp.fms.entity.FmsInventoryReconciliationBuild;
import com.huake.erp.fms.internal.model.FmsInventoryDataWatermark;
import com.huake.erp.fms.vo.req.FmsInventoryReconciliationPrepareReqVo;
import com.huake.erp.fms.vo.resp.FmsInventoryReconciliationBuildRespVo;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.wms.api.dto.InventoryReconciliationWatermarkQueryReqDto;
import com.huake.erp.wms.api.dto.InventoryReconciliationWatermarkRespDto;
import com.huake.erp.wms.api.feign.RemoteWmsQueryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Objects;

/**
 * 库存对账构建准备与状态查询服务。
 *
 * @author kimi0614
 * @since 2026-08-20
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FmsInventoryReconciliationBuildService {

    private static final String RULE_VERSION = "INV_RECON_V1";
    private static final ZoneId SHANGHAI_ZONE = ZoneId.of("Asia/Shanghai");
    private final FmsInventoryReconciliationBuildMapper buildMapper;
    private final RemoteWmsQueryService remoteWmsQueryService;
    private final FmsInventoryReconciliationWorkerService workerService;
    private final BaseCurrencyFreezeService baseCurrencyFreezeService;

    /**
     * 准备库存对账快照，立即返回构建状态。
     *
     * @param request 查询日期区间
     * @return 构建状态
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<FmsInventoryReconciliationBuildRespVo> prepare(
            FmsInventoryReconciliationPrepareReqVo request) {
        SecurityUserInfo user = SecurityUtil.getUser();
        baseCurrencyFreezeService.checkNotFrozen(user.getOrgId());
        validateDateRange(request);
        LocalDateTime startTime = request.getStartTime()
                .atStartOfDay(SHANGHAI_ZONE).toLocalDateTime();
        LocalDateTime endTimeExclusive = request.getEndTime().plusDays(1)
                .atStartOfDay(SHANGHAI_ZONE).toLocalDateTime();

        // 1. 固定 WMS 水位，并读取 ERP 成本和主数据近似水位。
        InventoryReconciliationWatermarkRespDto wms = queryWmsWatermark(user.getOrgId(), endTimeExclusive);
        FmsInventoryDataWatermark cost = defaultWatermark(buildMapper.selectCostWatermark(user.getOrgId()));
        FmsInventoryDataWatermark dimension = defaultWatermark(buildMapper.selectDimensionWatermark(user.getOrgId()));
        baseCurrencyFreezeService.checkNotFrozen(user.getOrgId());
        String rangeKey = hash(user.getTenantId(), user.getOrgId(), startTime, endTimeExclusive);
        String snapshotKey = hash(rangeKey, wms.getRecordedAt(), wms.getMovementDetailId(),
                wms.getBoundedFactCount(), cost.getUpdateTime(), cost.getId(), dimension.getUpdateTime(),
                dimension.getId(), RULE_VERSION);

        // 2. 相同活动快照单飞；过期 READY 或超时 BUILDING 先释放活动键。
        FmsInventoryReconciliationBuild active = buildMapper.selectActive(
                user.getTenantId(), user.getOrgId(), snapshotKey);
        if (isReusable(active)) {
            return BaseResult.ofSuccess(toResponse(active, true));
        }
        if (active != null) {
            buildMapper.expireActive(active.getId());
        }

        baseCurrencyFreezeService.checkNotFrozen(user.getOrgId());
        // 3. 事务提交后由 worker 使用独立线程执行长耗时构建。
        FmsInventoryReconciliationBuild build = createBuild(user, startTime, endTimeExclusive,
                rangeKey, snapshotKey, wms, cost, dimension);
        try {
            buildMapper.insert(build);
        } catch (DataIntegrityViolationException exception) {
            FmsInventoryReconciliationBuild concurrent = buildMapper.selectActive(
                    user.getTenantId(), user.getOrgId(), snapshotKey);
            if (concurrent != null) {
                return BaseResult.ofSuccess(toResponse(concurrent, true));
            }
            throw exception;
        }
        workerService.submitAfterCommit(build.getId(), user);
        log.info("库存对账构建已创建，buildId={}，orgId={}", build.getId(), user.getOrgId());
        return BaseResult.ofSuccess(toResponse(build, false));
    }

    /**
     * 查询当前组织的库存对账构建状态。
     *
     * @param buildId 构建 ID
     * @return 构建状态
     */
    public FmsInventoryReconciliationBuildRespVo status(Long buildId) {
        SecurityUserInfo user = SecurityUtil.getUser();
        FmsInventoryReconciliationBuild build = buildMapper.selectById(buildId);
        requireOwner(build, user);
        return toResponse(build, false);
    }

    /**
     * 查询并校验 READY 构建。
     *
     * @param buildId 构建 ID
     * @return 当前组织 READY 构建
     */
    public FmsInventoryReconciliationBuild requireReady(Long buildId) {
        SecurityUserInfo user = SecurityUtil.getUser();
        baseCurrencyFreezeService.checkNotFrozen(user.getOrgId());
        FmsInventoryReconciliationBuild build = buildMapper.selectById(buildId);
        requireOwner(build, user);
        if (!Objects.equals(build.getStatus(), 1) || build.getExpireAt() == null
                || !build.getExpireAt().isAfter(LocalDateTime.now())) {
            throw new ServiceException(FmsErrorCode.INVENTORY_RECONCILIATION_BUILD_NOT_READY);
        }
        return build;
    }

    /**
     * 在本位币切换或恢复前失效当前组织的 READY 与 BUILDING 快照。
     *
     * @param tenantId 租户 ID
     * @param orgId 组织 ID
     * @return 失效的构建数量
     */
    public int invalidateForBaseCurrencySwitch(Long tenantId, Long orgId) {
        int invalidated = buildMapper.invalidateActiveByOrg(tenantId, orgId);
        log.info("本位币切换失效库存对账快照，tenantId={}，orgId={}，buildCount={}",
                tenantId, orgId, invalidated);
        return invalidated;
    }

    /**
     * 为正在进行的库存对账导出延长结果租期。
     *
     * @param buildId  构建 ID
     * @param expireAt 最小过期时间
     * @return 更新行数
     */
    public int extendExportLease(Long buildId, LocalDateTime expireAt) {
        FmsInventoryReconciliationBuild build = requireReady(buildId);
        return buildMapper.extendExportLease(build.getId(), expireAt);
    }

    private void validateDateRange(FmsInventoryReconciliationPrepareReqVo request) {
        if (request == null || request.getStartTime() == null || request.getEndTime() == null
                || request.getStartTime().isAfter(request.getEndTime())
                || request.getEndTime().isAfter(LocalDate.now(SHANGHAI_ZONE))) {
            throw new ServiceException(FmsErrorCode.INVENTORY_RECONCILIATION_DATE_INVALID);
        }
    }

    private InventoryReconciliationWatermarkRespDto queryWmsWatermark(Long orgId, LocalDateTime endTimeExclusive) {
        InventoryReconciliationWatermarkQueryReqDto query = new InventoryReconciliationWatermarkQueryReqDto();
        query.setOrgId(orgId);
        query.setEndTimeExclusive(endTimeExclusive);
        query.setVerifyMode(0);
        BaseResult<InventoryReconciliationWatermarkRespDto> response =
                remoteWmsQueryService.inventoryReconciliationWatermarkQuery(query);
        if (response == null || !response.isSuccess() || response.getData() == null) {
            throw new ServiceException(FmsErrorCode.INVENTORY_RECONCILIATION_WMS_UNAVAILABLE);
        }
        return response.getData();
    }

    private FmsInventoryReconciliationBuild createBuild(
            SecurityUserInfo user, LocalDateTime startTime, LocalDateTime endTimeExclusive,
            String rangeKey, String snapshotKey, InventoryReconciliationWatermarkRespDto wms,
            FmsInventoryDataWatermark cost, FmsInventoryDataWatermark dimension) {
        FmsInventoryReconciliationBuild build = new FmsInventoryReconciliationBuild();
        // 异步任务提交前需要确定 buildId，使用 MyBatis-Plus 雪花算法预生成主键。
        build.setId(IdWorker.getId());
        build.setRangeKey(rangeKey);
        build.setSnapshotKey(snapshotKey);
        build.setActiveBuildKey(snapshotKey);
        build.setStartTime(startTime);
        build.setEndTimeExclusive(endTimeExclusive);
        build.setWmsWatermarkRecordedAt(wms.getRecordedAt());
        build.setWmsWatermarkDetailId(defaultLong(wms.getMovementDetailId()));
        build.setWmsBoundedFactCount(defaultLong(wms.getBoundedFactCount()));
        build.setCostWatermarkUpdateTime(cost.getUpdateTime());
        build.setCostWatermarkId(cost.getId());
        build.setDimensionWatermarkUpdateTime(dimension.getUpdateTime());
        build.setDimensionWatermarkId(dimension.getId());
        build.setRuleVersion(RULE_VERSION);
        build.setStatus(0);
        build.setBuildStage(0);
        build.setProcessedCount(0L);
        build.setRowCount(0L);
        build.setStartedAt(LocalDateTime.now());
        build.setVersion(0L);
        build.setDeleteFlag(0);
        build.setTenantId(user.getTenantId());
        build.setOrgId(user.getOrgId());
        build.setCreateBy(user.getUserId());
        build.setUpdateBy(user.getUserId());
        return build;
    }

    private boolean isReusable(FmsInventoryReconciliationBuild build) {
        if (build == null) {
            return false;
        }
        if (Objects.equals(build.getStatus(), 1)) {
            return build.getExpireAt() != null && build.getExpireAt().isAfter(LocalDateTime.now());
        }
        return Objects.equals(build.getStatus(), 0)
                && build.getStartedAt().isAfter(LocalDateTime.now().minusMinutes(30));
    }

    private void requireOwner(FmsInventoryReconciliationBuild build, SecurityUserInfo user) {
        if (build == null || !Objects.equals(build.getTenantId(), user.getTenantId())
                || !Objects.equals(build.getOrgId(), user.getOrgId()) || Objects.equals(build.getDeleteFlag(), 1)) {
            throw new ServiceException(FmsErrorCode.INVENTORY_RECONCILIATION_BUILD_NOT_FOUND);
        }
    }

    private FmsInventoryReconciliationBuildRespVo toResponse(
            FmsInventoryReconciliationBuild build, boolean reused) {
        FmsInventoryReconciliationBuildRespVo response = new FmsInventoryReconciliationBuildRespVo();
        response.setBuildId(build.getId());
        response.setStatus(build.getStatus());
        response.setReused(reused);
        response.setStage(build.getBuildStage());
        response.setProcessedCount(build.getProcessedCount());
        response.setRowCount(build.getRowCount());
        response.setExpireAt(build.getExpireAt());
        response.setErrorCode(build.getLastErrorCode());
        return response;
    }

    private FmsInventoryDataWatermark defaultWatermark(FmsInventoryDataWatermark watermark) {
        FmsInventoryDataWatermark result = watermark == null ? new FmsInventoryDataWatermark() : watermark;
        result.setId(defaultLong(result.getId()));
        return result;
    }

    private Long defaultLong(Long value) {
        return value == null ? 0L : value;
    }

    private String hash(Object... values) {
        return DigestUtil.sha256Hex(java.util.Arrays.toString(values));
    }
}
