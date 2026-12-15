package com.huake.erp.system.service;

import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.wms.api.dto.ActiveAllocationCheckItemReqDto;
import com.huake.erp.wms.api.dto.ActiveAllocationCheckItemRespDto;
import com.huake.erp.wms.api.dto.ActiveAllocationCheckReqDto;
import com.huake.erp.wms.api.dto.ActiveAllocationCheckRespDto;
import com.huake.erp.wms.api.dto.InventoryBalanceBatchQueryReqDto;
import com.huake.erp.wms.api.dto.InventoryBalanceQueryItemDto;
import com.huake.erp.wms.api.dto.InventoryBalanceRespDto;
import com.huake.erp.wms.api.feign.RemoteWmsQueryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 仓库、仓位库存事实查询服务。
 *
 * @author kimi0614
 * @since 2026-08-18
 */
@Slf4j
@Service
public class WmsWarehousePositionInventoryService {

    private static final String WAREHOUSE_REQUEST_KEY_PREFIX = "WAREHOUSE:";
    private static final String POSITION_REQUEST_KEY_PREFIX = "POSITION:";

    @Resource
    private RemoteWmsQueryService remoteWmsQueryService;

    /**
     * 查询指定仓库是否存在正现存库存。
     *
     * @param warehouseIds 仓库 ID 集合
     * @return 任一仓库存在正现存库存时返回 true
     */
    public boolean hasWarehouseInventory(List<Long> warehouseIds) {
        if (warehouseIds == null || warehouseIds.isEmpty()) {
            return false;
        }
        List<Long> ids = distinctIds(warehouseIds);
        if (ids.isEmpty()) {
            return false;
        }
        List<InventoryBalanceQueryItemDto> items = ids.stream().map(this::warehouseItem).toList();
        boolean hasInventory = hasPositiveInventory(query(items), items);
        log.debug("WMS 仓库库存引用查询完成，warehouseCount={}，hasInventory={}", warehouseIds.size(), hasInventory);
        return hasInventory;
    }

    /**
     * 查询指定仓位是否存在正现存库存。
     *
     * @param positionIds 仓位 ID 集合
     * @return 任一仓位存在正现存库存时返回 true
     */
    public boolean hasPositionInventory(List<Long> positionIds) {
        if (positionIds == null || positionIds.isEmpty()) {
            return false;
        }
        List<Long> ids = distinctIds(positionIds);
        if (ids.isEmpty()) {
            return false;
        }
        List<InventoryBalanceQueryItemDto> items = ids.stream().map(this::positionItem).toList();
        boolean hasInventory = hasPositiveInventory(query(items), items);
        log.debug("WMS 仓位库存引用查询完成，positionCount={}，hasInventory={}", positionIds.size(), hasInventory);
        return hasInventory;
    }

    /**
     * 查询指定仓库是否存在活跃分配（已分配未拣或已拣待出库）。
     *
     * @param warehouseIds 仓库 ID 集合
     * @return 任一仓库存在活跃分配时返回 true
     */
    public boolean hasWarehouseActiveAllocation(List<Long> warehouseIds) {
        if (warehouseIds == null || warehouseIds.isEmpty()) {
            return false;
        }
        List<Long> ids = distinctIds(warehouseIds);
        if (ids.isEmpty()) {
            return false;
        }
        boolean hasActiveAllocation = hasActiveAllocation(ids.stream().map(this::warehouseAllocationItem).toList());
        log.debug("WMS 仓库活跃分配查询完成，warehouseCount={}，hasActiveAllocation={}",
                warehouseIds.size(), hasActiveAllocation);
        return hasActiveAllocation;
    }

    /**
     * 查询指定仓位是否存在活跃分配（已分配未拣或已拣待出库）。
     *
     * @param positionIds 仓位 ID 集合
     * @return 任一仓位存在活跃分配时返回 true
     */
    public boolean hasPositionActiveAllocation(List<Long> positionIds) {
        if (positionIds == null || positionIds.isEmpty()) {
            return false;
        }
        List<Long> ids = distinctIds(positionIds);
        if (ids.isEmpty()) {
            return false;
        }
        boolean hasActiveAllocation = hasActiveAllocation(ids.stream().map(this::positionAllocationItem).toList());
        log.debug("WMS 仓位活跃分配查询完成，positionCount={}，hasActiveAllocation={}",
                positionIds.size(), hasActiveAllocation);
        return hasActiveAllocation;
    }

    /**
     * 查询仓库、仓位活跃分配，远程失败或响应不完整时抛错，阻止调用方继续禁用。
     *
     * @param items 仓库、仓位查询项
     * @return 任一查询项存在活跃分配时返回 true
     */
    private boolean hasActiveAllocation(List<ActiveAllocationCheckItemReqDto> items) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        ActiveAllocationCheckReqDto request = new ActiveAllocationCheckReqDto();
        request.setOrgId(simpleUser.getOrgId());
        request.setItems(items);
        BaseResult<ActiveAllocationCheckRespDto> result =
                remoteWmsQueryService.activeAllocationReferenceCheck(request);
        if (result == null || !result.isSuccess() || result.getData() == null
                || result.getData().getItems() == null) {
            log.warn("WMS 仓库仓位活跃分配查询失败，orgId={}，itemCount={}",
                    simpleUser.getOrgId(), items.size());
            if (result != null && !result.isSuccess()) {
                throw new ServiceException(result.errorCode(), result.getArgs());
            }
            throw new ServiceException(WmsErrorCode.WMS_REMOTE_EMPTY_RESPONSE);
        }
        List<ActiveAllocationCheckItemRespDto> responses = result.getData().getItems();
        Set<String> expectedKeys = items.stream().map(ActiveAllocationCheckItemReqDto::getRequestKey)
                .collect(Collectors.toSet());
        Set<String> responseKeys = responses.stream().filter(Objects::nonNull)
                .map(ActiveAllocationCheckItemRespDto::getRequestKey).filter(Objects::nonNull)
                .collect(Collectors.toSet());
        // 响应缺失任一请求键时视为查询不完整，按失败处理阻止禁用
        if (responses.size() != items.size() || !responseKeys.equals(expectedKeys)) {
            log.warn("WMS 仓库仓位活跃分配响应不完整，orgId={}，expectedCount={}，actualCount={}",
                    simpleUser.getOrgId(), items.size(), responses.size());
            throw new ServiceException(WmsErrorCode.WMS_RESPONSE_LINE_MISMATCH, items.size(), responses.size());
        }
        return responses.stream().anyMatch(response -> Boolean.TRUE.equals(response.getHasActiveAllocation()));
    }

    private ActiveAllocationCheckItemReqDto warehouseAllocationItem(Long warehouseId) {
        ActiveAllocationCheckItemReqDto item = new ActiveAllocationCheckItemReqDto();
        item.setRequestKey(WAREHOUSE_REQUEST_KEY_PREFIX + warehouseId);
        item.setWarehouseId(warehouseId);
        return item;
    }

    private ActiveAllocationCheckItemReqDto positionAllocationItem(Long positionId) {
        ActiveAllocationCheckItemReqDto item = new ActiveAllocationCheckItemReqDto();
        item.setRequestKey(POSITION_REQUEST_KEY_PREFIX + positionId);
        item.setPositionId(positionId);
        return item;
    }

    private List<InventoryBalanceRespDto> query(List<InventoryBalanceQueryItemDto> items) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        InventoryBalanceBatchQueryReqDto request = new InventoryBalanceBatchQueryReqDto();
        request.setOrgId(simpleUser.getOrgId());
        request.setItems(items);
        BaseResult<List<InventoryBalanceRespDto>> result = remoteWmsQueryService.balanceBatchQuery(request);
        if (result == null || !result.isSuccess() || result.getData() == null) {
            log.warn("WMS 仓库仓位库存余额查询失败，orgId={}，itemCount={}",
                    simpleUser.getOrgId(), items.size());
            if (result != null && !result.isSuccess()) {
                throw new ServiceException(result.errorCode(), result.getArgs());
            }
            throw new ServiceException(WmsErrorCode.WMS_REMOTE_EMPTY_RESPONSE);
        }
        return result.getData();
    }

    private List<Long> distinctIds(List<Long> ids) {
        return ids.stream().filter(Objects::nonNull).distinct().toList();
    }

    private InventoryBalanceQueryItemDto warehouseItem(Long warehouseId) {
        InventoryBalanceQueryItemDto item = new InventoryBalanceQueryItemDto();
        item.setRequestKey(WAREHOUSE_REQUEST_KEY_PREFIX + warehouseId);
        item.setWarehouseId(warehouseId);
        return item;
    }

    private InventoryBalanceQueryItemDto positionItem(Long positionId) {
        InventoryBalanceQueryItemDto item = new InventoryBalanceQueryItemDto();
        item.setRequestKey(POSITION_REQUEST_KEY_PREFIX + positionId);
        item.setPositionId(positionId);
        return item;
    }

    private boolean hasPositiveInventory(List<InventoryBalanceRespDto> responses,
                                         List<InventoryBalanceQueryItemDto> items) {
        Set<String> expectedKeys = items.stream().map(InventoryBalanceQueryItemDto::getRequestKey)
                .collect(Collectors.toSet());
        Set<String> responseKeys = responses.stream().filter(Objects::nonNull)
                .map(InventoryBalanceRespDto::getRequestKey).filter(Objects::nonNull).collect(Collectors.toSet());
        if (responses.size() != items.size() || !responseKeys.equals(expectedKeys)) {
            throw new ServiceException(WmsErrorCode.WMS_RESPONSE_LINE_MISMATCH, items.size(), responses.size());
        }
        return responses.stream().anyMatch(response -> response.getInventoryQty() != null
                && response.getInventoryQty().signum() > 0);
    }
}
