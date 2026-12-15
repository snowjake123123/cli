package com.huake.erp.wms.service;

import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.google.common.collect.Lists;
import com.huake.erp.common.redis.util.RedissonUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.RedisLockKeyEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysWarehouse;
import com.huake.erp.system.service.SysWarehouseService;
import com.huake.erp.wms.api.dto.InvWarningStockBatchQueryItemDto;
import com.huake.erp.wms.api.dto.InvWarningStockBatchQueryReqDto;
import com.huake.erp.wms.api.dto.InvWarningStockBatchQueryRespDto;
import com.huake.erp.wms.api.feign.RemoteWmsQueryService;
import com.huake.erp.wms.dao.WmsInvWarningRuleProductRelMapper;
import com.huake.erp.wms.entity.WmsInvWarningResult;
import com.huake.erp.wms.entity.WmsInvWarningRule;
import com.huake.erp.wms.enums.WmsInvWarningLevelTypeEnum;
import com.huake.erp.wms.vo.resp.WmsInvWarningRuleRespVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 库存预警当前结果刷新服务
 *
 * @author 杨海生
 * @since 2026-08-10
 */
@Slf4j
@Service
public class WmsInvWarningResultService {

    /**
     * 远程查询分片大小
     */
    private static final int BATCH_SIZE = 500;

    @Resource
    private WmsInvWarningRuleProductRelMapper warningRuleProductRelMapper;
    @Resource
    private SysWarehouseService sysWarehouseService;
    @Resource
    private RemoteWmsQueryService remoteWmsQueryService;
    @Resource
    private WmsInvWarningResultWriterService writerService;

    /**
     * 刷新单个规则当前结果：ERP 事务外批量读取 WMS 库存，再按规则原子覆盖
     *
     * @param rule  预警规则
     * @param orgId 组织id
     */
    public void refreshRule(WmsInvWarningRule rule, Long orgId) {
        String lockKey = RedisLockKeyEnum.WMS_INV_WARNING_REFRESH.getRealKey(
                rule.getTenantId(), orgId, rule.getId());
        boolean locked = RedissonUtil.tryLock(lockKey,
                RedisLockKeyEnum.WMS_INV_WARNING_REFRESH.getWaitTime(), TimeUnit.SECONDS);
        if (!locked) {
            throw new ServiceException(WmsErrorCode.WARNING_REFRESH_FAILED);
        }
        try {
            if (!Integer.valueOf(1).equals(rule.getWarningType())) {
                writerService.clearRuleTriggers(List.of(rule.getId()), orgId);
                return;
            }
            doRefreshRule(rule, orgId);
        } finally {
            RedissonUtil.unlock(lockKey);
        }
    }

    /**
     * 在规则锁内读取完整库存并写入当前结果
     */
    private void doRefreshRule(WmsInvWarningRule rule, Long orgId) {
        // 1. 查询规则关联产品
        List<WmsInvWarningRuleRespVo.ProductInfo> productList =
                warningRuleProductRelMapper.queryProductsByRuleId(rule.getId());
        List<Long> pdIds = productList.stream()
                .map(WmsInvWarningRuleRespVo.ProductInfo::getPdId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (pdIds.isEmpty()) {
            writerService.replaceRuleResults(rule.getId(), orgId, List.of());
            return;
        }
        // 2. 解析规则仓库范围，在 ERP 事务外批量读取 WMS 库存；任一 Remote 分片失败时本次规则不覆盖旧结果并整体失败
        List<Long> warehouseIds = parseWarehouseIds(rule.getWarningWarehouseIds());
        Map<Long, BigDecimal> stockMap = queryProductStocks(rule.getId(), orgId, pdIds, warehouseIds);
        // 3. 仓库名称按规则只查询一次，再原子覆盖当前结果
        String warehouseName = warehouseScopeName(rule.getWarningWarehouseIds());
        List<WmsInvWarningResult> results = buildRuleResults(rule, pdIds, stockMap, warehouseName, orgId);
        writerService.replaceRuleResults(rule.getId(), orgId, results);
    }

    /**
     * 事务外分批调用 WMS 批量查询产品现存库存
     *
     * @param ruleId       规则id
     * @param orgId        组织id
     * @param pdIds        产品id集合
     * @param warehouseIds 规则仓库范围，为空表示全部有效仓库
     * @return 产品id -> 现存库存
     */
    private Map<Long, BigDecimal> queryProductStocks(Long ruleId, Long orgId, List<Long> pdIds,
                                                     List<Long> warehouseIds) {
        Map<Long, BigDecimal> stockMap = new HashMap<>();
        for (List<Long> batch : Lists.partition(pdIds, BATCH_SIZE)) {
            InvWarningStockBatchQueryReqDto request = new InvWarningStockBatchQueryReqDto();
            request.setOrgId(orgId);
            List<InvWarningStockBatchQueryItemDto> items = new ArrayList<>(batch.size());
            for (Long pdId : batch) {
                InvWarningStockBatchQueryItemDto item = new InvWarningStockBatchQueryItemDto();
                item.setRequestKey(String.valueOf(pdId));
                item.setPdId(pdId);
                item.setWarehouseIds(warehouseIds);
                items.add(item);
            }
            request.setItems(items);
            BaseResult<List<InvWarningStockBatchQueryRespDto>> result =
                    remoteWmsQueryService.inventoryWarningProductStockBatchQuery(request);
            if (result == null || !result.isSuccess()) {
                // 任一 Remote 分片失败时本次规则不覆盖旧结果并整体失败
                log.warn("库存预警规则[{}]刷新远程查询失败，code={}，msg={}", ruleId,
                        result == null ? null : result.errorCode(), result == null ? null : result.getMsg());
                throw new ServiceException(result == null || result.errorCode() == null
                        ? WmsErrorCode.WARNING_REFRESH_FAILED : result.errorCode());
            }
            List<InvWarningStockBatchQueryRespDto> rows = result.getData();
            if (rows == null || rows.size() != batch.size()) {
                throw new ServiceException(WmsErrorCode.WARNING_REFRESH_FAILED);
            }
            Map<Long, BigDecimal> batchStockMap = new HashMap<>(batch.size());
            for (InvWarningStockBatchQueryRespDto row : rows) {
                if (row == null || row.getPdId() == null || row.getInventoryQty() == null
                        || !batch.contains(row.getPdId())
                        || !String.valueOf(row.getPdId()).equals(row.getRequestKey())
                        || batchStockMap.putIfAbsent(row.getPdId(), row.getInventoryQty()) != null) {
                    throw new ServiceException(WmsErrorCode.WARNING_REFRESH_FAILED);
                }
            }
            if (batchStockMap.size() != batch.size()) {
                throw new ServiceException(WmsErrorCode.WARNING_REFRESH_FAILED);
            }
            stockMap.putAll(batchStockMap);
        }
        return stockMap;
    }

    /**
     * 构建单规则完整结果
     */
    private List<WmsInvWarningResult> buildRuleResults(WmsInvWarningRule rule, List<Long> pdIds,
            Map<Long, BigDecimal> stockMap, String warehouseName, Long orgId) {
        BigDecimal maxThreshold = rule.getMaxWarningStock();
        BigDecimal minThreshold = rule.getMinWarningStock();
        Date now = new Date();
        List<WmsInvWarningResult> results = new ArrayList<>(pdIds.size());
        for (Long pdId : pdIds) {
            BigDecimal currentStock = stockMap.get(pdId);
            WmsInvWarningResult result = buildWarningResult(rule, pdId, currentStock,
                    maxThreshold, minThreshold, now, warehouseName, orgId);
            result.setId(IdWorker.getId());
            results.add(result);
        }
        return results;
    }

    /**
     * 构建单条规则产品当前结果
     */
    private WmsInvWarningResult buildWarningResult(WmsInvWarningRule rule, Long pdId, BigDecimal currentStock,
                                                   BigDecimal maxThreshold, BigDecimal minThreshold,
                                                   Date now, String warehouseName, Long orgId) {
        WmsInvWarningResult result = new WmsInvWarningResult();
        result.setRuleId(rule.getId());
        result.setPdId(pdId);
        result.setWarehouseName(warehouseName);
        result.setInventoryQty(currentStock);
        result.setMaxWarningStock(maxThreshold);
        result.setMinWarningStock(minThreshold);
        result.setRuleCreateTime(rule.getCreateTime());
        result.setRefreshedAt(now);
        result.setOrgId(orgId);
        result.setTenantId(rule.getTenantId());
        result.setDeleteFlag(NumberConstants.INTEGER_ZERO);
        // 低于最小阈值标记不足预警，高于最大阈值标记超量预警，恢复阈值范围后更新为未命中
        WmsInvWarningLevelTypeEnum levelType = null;
        if (Objects.nonNull(minThreshold) && currentStock.compareTo(minThreshold) < 0) {
            levelType = WmsInvWarningLevelTypeEnum.getWarningLevelTypeByLevel(rule.getWarningLevel(), false);
        } else if (Objects.nonNull(maxThreshold) && currentStock.compareTo(maxThreshold) > 0) {
            levelType = WmsInvWarningLevelTypeEnum.getWarningLevelTypeByLevel(rule.getWarningLevel(), true);
        }
        if (levelType == null) {
            result.setWarningLevelType(NumberConstants.INTEGER_ZERO);
            result.setTriggerStatus(NumberConstants.INTEGER_ZERO);
            result.setOverstockDiff(null);
            result.setShortageDiff(null);
            result.setDiffAbs(BigDecimal.ZERO);
            return result;
        }
        result.setWarningLevelType(levelType.getValue());
        result.setTriggerStatus(NumberConstants.INTEGER_ONE);
        BigDecimal diffAbs;
        if (levelType.getIsOver()) {
            // 超量差异 = 当前库存 - 最高预警库存
            diffAbs = currentStock.subtract(maxThreshold);
            result.setOverstockDiff(diffAbs);
            result.setShortageDiff(null);
        } else {
            // 不足差异 = 最低预警库存 - 当前库存
            diffAbs = minThreshold.subtract(currentStock);
            result.setShortageDiff(diffAbs);
            result.setOverstockDiff(null);
        }
        result.setDiffAbs(diffAbs);
        return result;
    }

    /**
     * 解析仓库ids
     */
    private List<Long> parseWarehouseIds(String warehouseIdsStr) {
        if (CharSequenceUtil.isBlank(warehouseIdsStr)) {
            return null;
        }
        return Arrays.stream(warehouseIdsStr.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(Long::valueOf)
                .collect(Collectors.toList());
    }

    /**
     * 规则有效仓库名称展示快照
     */
    private String warehouseScopeName(String warningWarehouseIds) {
        List<Long> ids = parseWarehouseIds(warningWarehouseIds);
        if (ids == null || ids.isEmpty()) {
            return "全部";
        }
        List<SysWarehouse> warehouses = sysWarehouseService.listByIds(ids);
        if (warehouses == null || warehouses.isEmpty()) {
            return "";
        }
        return warehouses.stream().map(SysWarehouse::getWarehouseName).distinct()
                .collect(Collectors.joining(","));
    }
}
