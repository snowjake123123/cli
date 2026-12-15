package com.huake.erp.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.common.context.TenantIgnoreContext;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.system.entity.SysWarehouse;
import com.huake.erp.model.system.entity.SysWarehouseArea;
import com.huake.erp.model.system.entity.SysWarehousePosition;
import com.huake.erp.model.system.entity.SysWarehouseShelf;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.dao.SysWarehouseAreaMapper;
import com.huake.erp.system.dao.SysWarehouseMapper;
import com.huake.erp.system.dao.SysWarehousePositionMapper;
import com.huake.erp.system.dao.SysWarehouseShelfMapper;
import com.huake.erp.wms.api.dto.PositionBatchDeleteItemDto;
import com.huake.erp.wms.api.dto.PositionBatchDeleteReqDto;
import com.huake.erp.wms.api.dto.PositionBatchStatusSyncItemDto;
import com.huake.erp.wms.api.dto.PositionBatchStatusSyncReqDto;
import com.huake.erp.wms.api.dto.PositionBatchSyncItemDto;
import com.huake.erp.wms.api.dto.PositionBatchSyncReqDto;
import com.huake.erp.wms.api.dto.WarehouseBatchDeleteItemDto;
import com.huake.erp.wms.api.dto.WarehouseBatchDeleteReqDto;
import com.huake.erp.wms.api.dto.WarehouseBatchStatusSyncItemDto;
import com.huake.erp.wms.api.dto.WarehouseBatchStatusSyncReqDto;
import com.huake.erp.wms.api.dto.WarehouseBatchSyncItemDto;
import com.huake.erp.wms.api.dto.WarehouseBatchSyncReqDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.wms.api.feign.RemoteWmsWarehouseService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * ERP 仓库、仓位主数据同步到 WMS 的报文组装与可靠派发登记服务。
 *
 * <p>在调用方业务事务内组装请求并登记派发组（operationId 登记时一次固化），
 * 事务提交后由派发底座异步执行；瞬时失败按指数退避自动重试，WMS 明确拒绝时
 * 告警并转人工处置，不再以远程调用失败回滚本地仓库、仓位维护操作。</p>
 *
 * @author 杨海生
 * @since 2026-08-11
 */
@Service
@Slf4j
public class WmsWarehousePositionSyncService {

    private static final int ENABLE = 0;
    private static final String WAREHOUSE_BARCODE_PREFIX = "WH";
    private static final String WAREHOUSE_NO_POSITION_BARCODE_PREFIX = "WN";
    private static final String POSITION_BARCODE_PREFIX = "POS";
    private static final int HISTORY_BATCH_SIZE = 500;
    private static final ZoneId SYSTEM_ZONE_ID = ZoneId.systemDefault();

    @Resource
    private WmsMasterDataDispatchPort wmsMasterDataDispatchPort;
    @Resource
    private RemoteWmsWarehouseService remoteWmsWarehouseService;
    @Resource
    private SysWarehouseMapper sysWarehouseMapper;
    @Resource
    private SysWarehousePositionMapper sysWarehousePositionMapper;
    @Resource
    private SysWarehouseAreaMapper sysWarehouseAreaMapper;
    @Resource
    private SysWarehouseShelfMapper sysWarehouseShelfMapper;
    @Resource
    private SysWarehouseAreaService sysWarehouseAreaService;
    @Resource
    private SysWarehouseShelfService sysWarehouseShelfService;
    @Resource
    private SysWarehouseService sysWarehouseService;

    /**
     * 重试旧仓位新增前核对原ID、坐标、条码及所有业务字段仍与ERP当前档案一致。
     *
     * @param originalItems 原冻结明细
     */
    public void assertCurrentPositions(List<PositionBatchSyncItemDto> originalItems) {
        if (originalItems == null || originalItems.isEmpty()) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
        List<Long> ids = originalItems.stream().map(PositionBatchSyncItemDto::getPositionId).toList();
        log.info("开始核对仓位原冻结档案，positionCount={}", ids.size());
        List<SysWarehousePosition> positions = sysWarehousePositionMapper.selectList(new LambdaQueryWrapper<SysWarehousePosition>()
                .in(SysWarehousePosition::getId, ids));
        if (positions.size() != ids.size()) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
        Map<Long, PositionBatchSyncItemDto> current = positionSyncRequest(positions).getData().getPositionItems().stream()
                .collect(Collectors.toMap(PositionBatchSyncItemDto::getPositionId, Function.identity()));
        for (PositionBatchSyncItemDto original : originalItems) {
            if (!Objects.equals(positionBusinessPayload(original), positionBusinessPayload(current.get(original.getPositionId())))) {
                throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
            }
        }
        log.info("仓位原冻结档案核对通过，positionCount={}", ids.size());
    }

    /**
     * 数据库时间字段可能截断毫秒，恢复只核对稳定业务字段，不重建原事件版本。
     */
    private String positionBusinessPayload(PositionBatchSyncItemDto item) {
        if (item == null) {
            return null;
        }
        Map<String, Object> payload = new TreeMap<>(JSON.parseObject(JSON.toJSONString(item)));
        payload.remove("sourceVersion");
        payload.remove("sourceUpdatedAt");
        return JSON.toJSONString(payload);
    }

    /**
     * 登记一个仓库主数据快照同步派发。
     *
     * @param warehouse ERP 仓库
     */
    public void syncWarehouse(SysWarehouse warehouse) {
        WarehouseOperationReqDto<WarehouseBatchSyncReqDto> request = buildWarehouseRequest(
                List.of(warehouse), warehouse.getOrgId(), "ERP-WAREHOUSE-SYNC-");
        wmsMasterDataDispatchPort.dispatchWarehouseSync(request);
    }

    /**
     * 登记一批仓库主数据快照同步派发（组织初始化等一次推多仓场景）。
     *
     * @param warehouses 同一组织的 ERP 仓库集合
     */
    public void syncWarehouses(List<SysWarehouse> warehouses) {
        if (warehouses == null || warehouses.isEmpty()) {
            return;
        }
        WarehouseOperationReqDto<WarehouseBatchSyncReqDto> request = buildWarehouseRequest(
                warehouses, warehouses.get(0).getOrgId(), "ERP-WAREHOUSE-SYNC-");
        wmsMasterDataDispatchPort.dispatchWarehouseSync(request);
    }

    /**
     * 登记批量仓库启停状态同步派发。
     *
     * @param warehouses ERP 仓库集合
     */
    public void syncWarehouseStatus(List<SysWarehouse> warehouses) {
        if (warehouses.isEmpty()) {
            return;
        }
        List<WarehouseBatchStatusSyncItemDto> items = warehouses.stream().map(warehouse -> {
            WarehouseBatchStatusSyncItemDto item = new WarehouseBatchStatusSyncItemDto();
            item.setLineKey(String.valueOf(warehouse.getWarehouseId()));
            item.setWarehouseId(warehouse.getWarehouseId());
            item.setStatus(warehouse.getWarehouseStatus());
            setVersion(item, new Date());
            return item;
        }).collect(Collectors.toList());
        WarehouseBatchStatusSyncReqDto data = new WarehouseBatchStatusSyncReqDto();
        data.setWarehouseItems(items);
        WarehouseOperationReqDto<WarehouseBatchStatusSyncReqDto> request = request("ERP-WAREHOUSE-STATUS-",
                warehouses.get(0).getOrgId(), data);
        wmsMasterDataDispatchPort.dispatchWarehouseStatus(request);
    }

    /**
     * 登记批量删除 WMS 仓库快照派发。
     *
     * @param warehouseIds ERP 仓库 ID 集合
     */
    public void deleteWarehouses(List<Long> warehouseIds) {
        if (warehouseIds.isEmpty()) {
            return;
        }
        Date deletedAt = new Date();
        List<WarehouseBatchDeleteItemDto> items = warehouseIds.stream().map(warehouseId -> {
            WarehouseBatchDeleteItemDto item = new WarehouseBatchDeleteItemDto();
            item.setLineKey(String.valueOf(warehouseId));
            item.setWarehouseId(warehouseId);
            item.setSourceVersion(version(deletedAt));
            item.setSourceUpdatedAt(toDateTime(deletedAt));
            return item;
        }).collect(Collectors.toList());
        WarehouseBatchDeleteReqDto data = new WarehouseBatchDeleteReqDto();
        data.setWarehouseItems(items);
        WarehouseOperationReqDto<WarehouseBatchDeleteReqDto> request = request("ERP-WAREHOUSE-DELETE-",
                currentOrgId(), data);
        wmsMasterDataDispatchPort.dispatchWarehouseDelete(request);
    }

    /**
     * 登记批量仓位主数据快照同步派发。
     *
     * @param positions ERP 仓位集合
     */
    public void syncPositions(List<SysWarehousePosition> positions) {
        if (positions.isEmpty()) {
            return;
        }
        wmsMasterDataDispatchPort.dispatchPositionSync(positionSyncRequest(positions));
    }

    /**
     * 差量变更同时存在删除和新增时，登记一个带依赖的Saga，避免新增抢先占用旧编码。
     *
     * @param removedIds 删除的仓位ID
     * @param additions 新增仓位
     */
    public void replacePositions(List<Long> removedIds, List<SysWarehousePosition> additions) {
        if (removedIds.isEmpty()) {
            syncPositions(additions);
        } else if (additions.isEmpty()) {
            deletePositions(removedIds);
        } else {
            wmsMasterDataDispatchPort.dispatchPositionReplacement(positionDeleteRequest(removedIds),
                    positionSyncRequest(additions));
        }
    }

    /**
     * 批量加载仓位所属库区、货架并冻结新增请求。
     */
    private WarehouseOperationReqDto<PositionBatchSyncReqDto> positionSyncRequest(List<SysWarehousePosition> positions) {
        Map<Long, SysWarehouseArea> areas = sysWarehouseAreaService.listByIds(positions.stream()
                        .map(SysWarehousePosition::getWarehouseAreaId).distinct().collect(Collectors.toList())).stream()
                .collect(Collectors.toMap(SysWarehouseArea::getWarehouseAreaId, Function.identity()));
        Map<Long, SysWarehouseShelf> shelves = sysWarehouseShelfService.listByIds(positions.stream()
                        .map(SysWarehousePosition::getWarehouseShelfId).distinct().collect(Collectors.toList())).stream()
                .collect(Collectors.toMap(SysWarehouseShelf::getWarehouseShelfId, Function.identity()));
        return buildPositionRequest(positions,
                currentOrgId(), areas, shelves, "ERP-POSITION-SYNC-");
    }

    /**
     * 一次性同步全部组织的历史仓库和仓位快照。
     *
     * <p>该方法仅供上线时人工执行：查询阶段关闭租户拦截，远程阶段按组织直接调用 WMS，
     * 报文显式携带数据所属租户——token 仅做认证，WMS 在目标租户上下文内落库，
     * 先同步仓库再同步仓位。远程调用失败时保留已完成批次，重复执行由 WMS 来源版本判断幂等。</p>
     *
     * @return 已提交到 WMS 的仓位明细数量
     */
    public int syncHistory() {
        SimpleUserInfo currentUser = SecurityUtil.getSimpleUser();
        boolean previousTenantIgnore = TenantIgnoreContext.isIgnored();
        long startedAt = System.currentTimeMillis();
        log.info("一次性历史仓库仓位同步开始，operatorId={}", currentUser.getUserId());
        TenantIgnoreContext.setIgnore(true);
        try {
            // 1. 在租户拦截关闭的上下文中一次加载全量主数据，避免按组织重复查询数据库。
            List<SysWarehouse> warehouses = sysWarehouseMapper.selectList(new LambdaQueryWrapper<SysWarehouse>()
                    .isNotNull(SysWarehouse::getOrgId)
                    .eq(SysWarehouse::getDeleteFlag, 0));
            if (warehouses.isEmpty()) {
                return 0;
            }
            List<SysWarehousePosition> positions = sysWarehousePositionMapper.selectList(
                    new LambdaQueryWrapper<>());
            Map<Long, SysWarehouseArea> areas = sysWarehouseAreaMapper.selectList(new LambdaQueryWrapper<>()).stream()
                    .collect(Collectors.toMap(SysWarehouseArea::getWarehouseAreaId, Function.identity(), (a, b) -> a));
            Map<Long, SysWarehouseShelf> shelves = sysWarehouseShelfMapper.selectList(new LambdaQueryWrapper<>()).stream()
                    .collect(Collectors.toMap(SysWarehouseShelf::getWarehouseShelfId, Function.identity(), (a, b) -> a));
            Map<Long, List<SysWarehousePosition>> positionsByWarehouse = positions.stream()
                    .collect(Collectors.groupingBy(SysWarehousePosition::getWarehouseId));
            int syncedPositionCount = 0;
            List<SysWarehouse> validWarehouses = warehouses.stream()
                    .filter(warehouse -> warehouse.getTenantId() != null)
                    .toList();
            if (validWarehouses.size() != warehouses.size()) {
                log.warn("历史仓位同步跳过租户信息缺失的仓库，warehouseCount={}",
                        warehouses.size() - validWarehouses.size());
            }
            Map<Long, Map<Long, List<SysWarehouse>>> warehousesByTenantOrg = validWarehouses.stream()
                    .collect(Collectors.groupingBy(SysWarehouse::getTenantId,
                            Collectors.groupingBy(SysWarehouse::getOrgId)));
            // 2. 按组织直接调用 WMS，先同步仓库快照，确保仓位归属存在。
            for (Map.Entry<Long, Map<Long, List<SysWarehouse>>> tenantEntry : warehousesByTenantOrg.entrySet()) {
                Long tenantId = tenantEntry.getKey();
                for (Map.Entry<Long, List<SysWarehouse>> orgEntry : tenantEntry.getValue().entrySet()) {
                    Long orgId = orgEntry.getKey();
                    List<SysWarehouse> orgWarehouses = orgEntry.getValue();
                    for (int from = 0; from < orgWarehouses.size(); from += HISTORY_BATCH_SIZE) {
                        List<SysWarehouse> batch = orgWarehouses.subList(from,
                                Math.min(from + HISTORY_BATCH_SIZE, orgWarehouses.size()));
                        WarehouseOperationReqDto<WarehouseBatchSyncReqDto> warehouseRequest =
                                buildWarehouseRequest(batch, orgId, "ERP-HISTORY-WAREHOUSE-SYNC-");
                        warehouseRequest.setTenantId(tenantId);
                        assertSuccess(remoteWmsWarehouseService.batchSyncWarehouse(warehouseRequest));
                    }
                    List<SysWarehousePosition> orgPositions = new ArrayList<>();
                    for (SysWarehouse warehouse : orgWarehouses) {
                        List<SysWarehousePosition> warehousePositions = positionsByWarehouse
                                .getOrDefault(warehouse.getWarehouseId(), List.of());
                        if (!Objects.equals(ENABLE, warehouse.getWarehouseStatus())
                                || !Objects.equals(ENABLE, warehouse.getPositionManagement())) {
                            if (!warehousePositions.isEmpty()) {
                                log.warn("历史仓位同步跳过未启用仓库或仓位管理未启用仓库，tenantId={}，orgId={}，warehouseId={}，positionCount={}",
                                        tenantId, orgId, warehouse.getWarehouseId(), warehousePositions.size());
                            }
                            continue;
                        }
                        orgPositions.addAll(warehousePositions);
                    }
                    for (int from = 0; from < orgPositions.size(); from += HISTORY_BATCH_SIZE) {
                        List<SysWarehousePosition> batch = orgPositions.subList(from,
                                Math.min(from + HISTORY_BATCH_SIZE, orgPositions.size()));
                        WarehouseOperationReqDto<PositionBatchSyncReqDto> positionRequest =
                                buildPositionRequest(batch, orgId, areas, shelves, "ERP-HISTORY-POSITION-SYNC-");
                        positionRequest.setTenantId(tenantId);
                        assertSuccess(remoteWmsWarehouseService.batchSyncPosition(positionRequest));
                        syncedPositionCount += batch.size();
                    }
                    log.info("历史仓库仓位同步完成，tenantId={}，orgId={}，warehouseCount={}，positionCount={}",
                            tenantId, orgId, orgWarehouses.size(), orgPositions.size());
                }
            }
            // 3. 返回已提交的仓位数量；WMS 明细 applied/ignored 以 WMS 响应和日志为准。
            log.info("一次性历史仓库仓位同步完成，organizationCount={}，positionCount={}，elapsedMs={}",
                    warehousesByTenantOrg.values().stream().mapToInt(Map::size).sum(), syncedPositionCount,
                    System.currentTimeMillis() - startedAt);
            return syncedPositionCount;
        } finally {
            if (previousTenantIgnore) {
                TenantIgnoreContext.setIgnore(true);
            } else {
                TenantIgnoreContext.clear();
            }
        }
    }

    /**
     * 库区、货架改名联动重推所属仓位快照。
     *
     * <p>仓位行本身未变更，常规同步以仓位 createTime 作为 sourceVersion 会被 WMS 判定
     * 同版本内容不同而冲突，故联动重推统一以事件时间为版本，保证高于历史版本。</p>
     *
     * @param positions 受库区或货架改名影响的仓位集合
     */
    public void resyncPositionsByParentChange(List<SysWarehousePosition> positions) {
        if (positions.isEmpty()) {
            return;
        }
        Date changedAt = new Date();
        Map<Long, SysWarehouseArea> areas = sysWarehouseAreaService.listByIds(positions.stream()
                        .map(SysWarehousePosition::getWarehouseAreaId).distinct().collect(Collectors.toList()))
                .stream().collect(Collectors.toMap(SysWarehouseArea::getWarehouseAreaId, Function.identity()));
        Map<Long, SysWarehouseShelf> shelves = sysWarehouseShelfService.listByIds(positions.stream()
                        .map(SysWarehousePosition::getWarehouseShelfId).distinct().collect(Collectors.toList()))
                .stream().collect(Collectors.toMap(SysWarehouseShelf::getWarehouseShelfId, Function.identity()));
        Map<Long, String> warehouseCodes = warehouseCodes(positions);
        List<PositionBatchSyncItemDto> items = positions.stream().map(position -> toPosition(position,
                areas.get(position.getWarehouseAreaId()), shelves.get(position.getWarehouseShelfId()),
                warehouseCodes.get(position.getWarehouseId()), changedAt)).collect(Collectors.toList());
        PositionBatchSyncReqDto data = new PositionBatchSyncReqDto();
        data.setPositionItems(items);
        WarehouseOperationReqDto<PositionBatchSyncReqDto> request = request("ERP-POSITION-RESYNC-",
                currentOrgId(), data);
        wmsMasterDataDispatchPort.dispatchPositionSync(request);
    }

    /**
     * 登记批量仓位启停状态同步派发。
     *
     * @param positions ERP 仓位集合
     */
    public void syncPositionStatus(List<SysWarehousePosition> positions) {
        if (positions.isEmpty()) {
            return;
        }
        List<PositionBatchStatusSyncItemDto> items = positions.stream().map(position -> {
            PositionBatchStatusSyncItemDto item = new PositionBatchStatusSyncItemDto();
            item.setLineKey(String.valueOf(position.getId()));
            item.setPositionId(position.getId());
            item.setStatus(position.getStatus());
            Date changedAt = new Date();
            item.setSourceVersion(version(changedAt));
            item.setSourceUpdatedAt(toDateTime(changedAt));
            return item;
        }).collect(Collectors.toList());
        PositionBatchStatusSyncReqDto data = new PositionBatchStatusSyncReqDto();
        data.setPositionItems(items);
        WarehouseOperationReqDto<PositionBatchStatusSyncReqDto> request = request("ERP-POSITION-STATUS-",
                currentOrgId(), data);
        wmsMasterDataDispatchPort.dispatchPositionStatus(request);
    }

    /**
     * 登记批量删除 WMS 仓位快照派发。
     *
     * @param positionIds ERP 仓位 ID 集合
     */
    public void deletePositions(List<Long> positionIds) {
        if (positionIds.isEmpty()) {
            return;
        }
        wmsMasterDataDispatchPort.dispatchPositionDelete(positionDeleteRequest(positionIds));
    }

    /**
     * 冻结仓位删除事件，重试不得重新生成来源版本。
     */
    private WarehouseOperationReqDto<PositionBatchDeleteReqDto> positionDeleteRequest(List<Long> positionIds) {
        Date deletedAt = new Date();
        List<PositionBatchDeleteItemDto> items = positionIds.stream().map(positionId -> {
            PositionBatchDeleteItemDto item = new PositionBatchDeleteItemDto();
            item.setLineKey(String.valueOf(positionId));
            item.setPositionId(positionId);
            item.setSourceVersion(version(deletedAt));
            item.setSourceUpdatedAt(toDateTime(deletedAt));
            return item;
        }).collect(Collectors.toList());
        PositionBatchDeleteReqDto data = new PositionBatchDeleteReqDto();
        data.setPositionItems(items);
        return request("ERP-POSITION-DELETE-",
                currentOrgId(), data);
    }

    private PositionBatchSyncItemDto toPosition(SysWarehousePosition position, SysWarehouseArea area,
                                                SysWarehouseShelf shelf, String warehouseCode,
                                                Date sourceUpdatedAt) {
        if (warehouseCode == null || warehouseCode.isBlank()) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
        PositionBatchSyncItemDto item = new PositionBatchSyncItemDto();
        item.setLineKey(String.valueOf(position.getId()));
        item.setPositionId(position.getId());
        item.setWarehouseId(position.getWarehouseId());
        item.setAreaId(position.getWarehouseAreaId());
        item.setAreaName(area == null ? null : area.getAreaName());
        item.setShelfId(position.getWarehouseShelfId());
        item.setShelfName(shelf == null ? null : shelf.getShelfName());
        item.setPositionCode(position.getPositionCode());
        item.setPositionName(position.getPositionCode());
        item.setPositionBarcode(POSITION_BARCODE_PREFIX + warehouseCode + position.getPositionCode());
        item.setStatus(position.getStatus());
        item.setSourceVersion(version(sourceUpdatedAt));
        item.setSourceUpdatedAt(toDateTime(sourceUpdatedAt));
        return item;
    }

    private WarehouseOperationReqDto<WarehouseBatchSyncReqDto> buildWarehouseRequest(
            List<SysWarehouse> warehouses, Long orgId, String operationPrefix) {
        List<WarehouseBatchSyncItemDto> items = warehouses.stream().map(warehouse -> {
            WarehouseBatchSyncItemDto item = new WarehouseBatchSyncItemDto();
            item.setLineKey(String.valueOf(warehouse.getWarehouseId()));
            item.setWarehouseId(warehouse.getWarehouseId());
            item.setWarehouseCode(warehouse.getWarehouseCode());
            item.setWarehouseName(warehouse.getWarehouseName());
            item.setWarehouseBarcode(warehouseBarcode(warehouse));
            item.setWarehouseType(warehouse.getWarehouseType());
            item.setPositionEnabled(Objects.equals(ENABLE, warehouse.getPositionManagement()));
            item.setStatus(warehouse.getWarehouseStatus());
            Date versionTime = latest(warehouse.getUpdateTime(), warehouse.getCreateTime());
            setVersion(item, versionTime);
            return item;
        }).collect(Collectors.toList());
        WarehouseBatchSyncReqDto data = new WarehouseBatchSyncReqDto();
        data.setWarehouseItems(items);
        return request(operationPrefix, orgId, data);
    }

    private Map<Long, String> warehouseCodes(List<SysWarehousePosition> positions) {
        List<Long> warehouseIds = positions.stream().map(SysWarehousePosition::getWarehouseId).distinct().toList();
        Map<Long, String> warehouseCodes = sysWarehouseService.listByIds(warehouseIds).stream()
                .collect(Collectors.toMap(SysWarehouse::getWarehouseId, SysWarehouse::getWarehouseCode,
                        (left, right) -> left));
        if (warehouseCodes.size() != warehouseIds.size()) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
        return warehouseCodes;
    }

    private String warehouseBarcode(SysWarehouse warehouse) {
        String prefix = Objects.equals(ENABLE, warehouse.getPositionManagement())
                ? WAREHOUSE_BARCODE_PREFIX : WAREHOUSE_NO_POSITION_BARCODE_PREFIX;
        return prefix + warehouse.getWarehouseCode();
    }

    private WarehouseOperationReqDto<PositionBatchSyncReqDto> buildPositionRequest(
            List<SysWarehousePosition> positions, Long orgId, Map<Long, SysWarehouseArea> areas,
            Map<Long, SysWarehouseShelf> shelves, String operationPrefix) {

        Map<Long, String> warehouseCodes = warehouseCodes(positions);
        List<PositionBatchSyncItemDto> items = positions.stream().map(position -> toPosition(position,
                areas.get(position.getWarehouseAreaId()), shelves.get(position.getWarehouseShelfId()),
                warehouseCodes.get(position.getWarehouseId()), position.getCreateTime())).collect(Collectors.toList());
        PositionBatchSyncReqDto data = new PositionBatchSyncReqDto();
        data.setPositionItems(items);
        return request(operationPrefix, orgId, data);
    }

    private void setVersion(WarehouseBatchSyncItemDto item, Date date) {
        item.setSourceVersion(version(date));
        item.setSourceUpdatedAt(toDateTime(date));
    }

    private void setVersion(WarehouseBatchStatusSyncItemDto item, Date date) {
        item.setSourceVersion(version(date));
        item.setSourceUpdatedAt(toDateTime(date));
    }

    private <T> WarehouseOperationReqDto<T> request(String prefix, Long orgId, T data) {
        WarehouseOperationReqDto<T> request = new WarehouseOperationReqDto<>();
        request.setOperationId(prefix + IdWorker.getId());
        request.setOrgId(orgId);
        request.setEffectiveAt(LocalDateTime.now());
        request.setData(data);
        return request;
    }

    private Date latest(Date first, Date second) {
        if (first == null) {
            return second;
        }
        return second == null || first.after(second) ? first : second;
    }

    private Long version(Date date) {
        return date == null ? System.currentTimeMillis() : date.getTime();
    }

    private void assertSuccess(BaseResult<?> result) {
        if (result == null) {
            throw new ServiceException(new ErrorCodeModel(500, "同步 WMS 仓库仓位失败，WMS 返回为空"));
        }
        if (!result.isSuccess()) {
            throw new ServiceException(new ErrorCodeModel(result.getCode(), result.getMsg()));
        }
    }

    private LocalDateTime toDateTime(Date date) {
        return date == null ? null : LocalDateTime.ofInstant(Instant.ofEpochMilli(date.getTime()), SYSTEM_ZONE_ID);
    }

    private Long currentOrgId() {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        return simpleUser.getOrgId();
    }
}
