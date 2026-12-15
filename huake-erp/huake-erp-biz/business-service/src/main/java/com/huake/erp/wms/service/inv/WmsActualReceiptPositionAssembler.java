package com.huake.erp.wms.service.inv;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.model.system.entity.SysWarehouseArea;
import com.huake.erp.model.system.entity.SysWarehousePosition;
import com.huake.erp.model.system.entity.SysWarehouseShelf;
import com.huake.erp.system.service.SysWarehouseAreaService;
import com.huake.erp.system.service.SysWarehousePositionService;
import com.huake.erp.system.service.SysWarehouseShelfService;
import com.huake.erp.wms.api.dto.ActualReceiptBatchQueryReqDto;
import com.huake.erp.wms.api.dto.ActualReceiptQueryItemDto;
import com.huake.erp.wms.api.dto.ActualReceiptRespDto;
import com.huake.erp.wms.api.dto.ExecutionBillInfoDto;
import com.huake.erp.wms.api.dto.InboundBillInfoDto;
import com.huake.erp.wms.service.EntryConfirmFactService;
import com.huake.erp.wms.vo.req.WmsActualReceiptPositionQueryReqVo;
import com.huake.erp.wms.vo.req.WmsActualReceiptProductLineReqVo;
import com.huake.erp.wms.vo.resp.WmsActualReceiptPositionRespVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 按 WMS 实际入库明细汇总仓位和批次的共享组装器。
 *
 * @author kimi0614
 * @since 2026-08-14
 */
@Slf4j
@Component
public class WmsActualReceiptPositionAssembler {

    private static final Integer RECEIPT_ACTION = 3;
    private static final Integer REVERSE_RECEIPT_ACTION = 4;

    @Resource
    private WmsInvRemoteQueryService wmsInvRemoteQueryService;
    @Resource
    private EntryConfirmFactService entryConfirmFactService;
    @Resource
    private SysWarehousePositionService sysWarehousePositionService;
    @Resource
    private SysWarehouseAreaService sysWarehouseAreaService;
    @Resource
    private SysWarehouseShelfService sysWarehouseShelfService;

    /**
     * 查询并按产品行汇总实际入库净仓位批次明细。
     *
     * <p>仅按传入的产品行查询；带执行单据身份且存在超量拆分的入库单
     * （采购/生产/委外入库）应改用 {@link #queryNetPositionsWithFrozenOverLines}，
     * 避免漏掉合成行 ID 的超量实收。</p>
     *
     * @param command 单据和产品行查询参数
     * @return 产品行 ID 对应的净仓位批次明细
     */
    public Map<Long, List<WmsActualReceiptPositionRespVo>> queryNetPositions(
            WmsActualReceiptPositionQueryReqVo command) {
        return netPositionsOf(queryActualReceipts(command));
    }

    /**
     * 补入超量拆分冻结合成行后查询并按产品行汇总实际入库净仓位批次明细。
     *
     * <p>采购/生产/委外入库超出来源在途余量时，确认冻结报文把实收拆成
     * "计划内 + 超量"两条实收行，超量行在 WMS 流水中的执行行 ID 是冻结报文
     * 里的合成行 ID，不等于 ERP 产品行 ID；按产品行 ID 查询会漏掉超量部分。
     * 本方法连同合成行一起查询，查询结果仍按实际产品行归并。</p>
     *
     * <p>补行在本方法内统一完成，调用方传入的 productLines 只能是产品行本身：
     * 若调用方先补入合成行再调用本方法，同一合成行会被查询两次，超量部分在
     * 仓位数量中翻倍多计（2026-10-08 RK-261008-002 详情仓位入库数 7≠5 回归实证）。</p>
     *
     * @param command 单据和产品行查询参数
     * @return 产品行 ID 对应的净仓位批次明细
     */
    public Map<Long, List<WmsActualReceiptPositionRespVo>> queryNetPositionsWithFrozenOverLines(
            WmsActualReceiptPositionQueryReqVo command) {
        return queryNetPositions(withFrozenOverLines(command));
    }

    /**
     * 补充超量拆分行的实收查询参数：合成行 ID 只存在于确认冻结报文中，按行 ID
     * 查询 WMS 实收时必须连同合成行一起查询。
     *
     * <p>计划内行沿用真实产品行身份，已由原产品行覆盖，无需补行；无执行单据
     * 身份的查询（如调拨入库按 WMS 入库来源单据查询）没有超量拆分，原样返回。</p>
     *
     * @param command 单据和产品行查询参数
     * @return 补齐合成行后的查询参数；无冻结拆分时为原参数
     */
    public WmsActualReceiptPositionQueryReqVo withFrozenOverLines(WmsActualReceiptPositionQueryReqVo command) {
        if (command.getExecutionBillId() == null) {
            return command;
        }
        List<EntryConfirmFactService.FrozenEntryLine> frozenLines = entryConfirmFactService.latestConfirmedLines(
                command.getOrgId(), command.getExecutionBillType(), command.getExecutionBillId());
        if (frozenLines == null) {
            return command;
        }
        List<WmsActualReceiptProductLineReqVo> lines = new ArrayList<>(command.getProductLines());
        for (EntryConfirmFactService.FrozenEntryLine frozen : frozenLines) {
            if (Objects.equals(frozen.lineId(), frozen.productId())) {
                continue;
            }
            lines.add(WmsActualReceiptProductLineReqVo.of(frozen.productId(), frozen.pdId(), frozen.skuPdId(),
                    frozen.lineId()));
        }
        command.setProductLines(lines);
        return command;
    }

    /**
     * 查询 WMS 实际入库明细原始行，不做净仓位聚合。
     *
     * <p>供成本结转与仓位持久化共用一次远程往返：调用方先取原始行，
     * 再分别按操作号过滤结转事实和按 {@link #netPositionsOf} 聚合仓位。</p>
     *
     * @param command 单据和产品行查询参数
     * @return WMS 实际入库明细原始行
     */
    public List<ActualReceiptRespDto> queryActualReceipts(WmsActualReceiptPositionQueryReqVo command) {
        if (command == null || CollUtil.isEmpty(command.getProductLines())) {
            return Collections.emptyList();
        }
        List<ActualReceiptQueryItemDto> items = command.getProductLines().stream()
                .map(line -> queryItem(command, line))
                .toList();
        ActualReceiptBatchQueryReqDto request = new ActualReceiptBatchQueryReqDto();
        request.setOrgId(command.getOrgId());
        request.setItems(items);
        return wmsInvRemoteQueryService.actualReceiptBatchQuery(request);
    }

    /**
     * 按 WMS 实际入库明细原始行汇总产品行净仓位批次。
     *
     * @param receipts WMS 实际入库明细原始行
     * @return 产品行 ID 对应的净仓位批次明细
     */
    public Map<Long, List<WmsActualReceiptPositionRespVo>> netPositionsOf(List<ActualReceiptRespDto> receipts) {
        if (CollUtil.isEmpty(receipts)) {
            return Collections.emptyMap();
        }
        Map<WmsActualReceiptPositionKey, BigDecimal> netByGroup = aggregate(receipts);
        Map<WmsActualReceiptPositionKey, String> receiptBatchKeyByGroup = receiptBatchKeys(receipts);
        if (netByGroup.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Long, SysWarehousePosition> positionById = positionMap(netByGroup.keySet());
        Map<Long, SysWarehouseArea> areaById = areaMap(positionById.values());
        Map<Long, SysWarehouseShelf> shelfById = shelfMap(positionById.values());
        return netByGroup.entrySet().stream()
                .filter(entry -> entry.getValue().signum() > 0)
                .map(entry -> toPosition(entry.getKey(), entry.getValue(), positionById, areaById, shelfById,
                        receiptBatchKeyByGroup.get(entry.getKey())))
                .sorted(Comparator.comparing(WmsActualReceiptPositionRespVo::getProductId)
                        .thenComparing(WmsActualReceiptPositionRespVo::getPositionId,
                                Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(WmsActualReceiptPositionRespVo::getSystemBatchNo,
                                Comparator.nullsFirst(Comparator.naturalOrder()))
                        .thenComparing(WmsActualReceiptPositionRespVo::getExternalBatchNo,
                                Comparator.nullsFirst(Comparator.naturalOrder())))
                .collect(Collectors.groupingBy(WmsActualReceiptPositionRespVo::getProductId));
    }

    private ActualReceiptQueryItemDto queryItem(WmsActualReceiptPositionQueryReqVo command,
                                                WmsActualReceiptProductLineReqVo line) {
        ActualReceiptQueryItemDto item = new ActualReceiptQueryItemDto();
        item.setRequestKey(String.valueOf(line.getProductId()));
        // 超量拆分行按冻结合成行 ID 查询，结果仍按产品行归并
        Long queryLineId = line.getQueryLineId() == null ? line.getProductId() : line.getQueryLineId();
        if (command.getInboundBillId() != null) {
            item.setInboundBill(inboundBill(command));
            item.setInboundBillProductId(queryLineId);
        } else {
            item.setExecutionBill(executionBill(command));
            item.setExecutionBillProductId(queryLineId);
        }
        item.setPdId(line.getPdId());
        item.setSkuPdId(line.getSkuPdId());
        return item;
    }

    private InboundBillInfoDto inboundBill(WmsActualReceiptPositionQueryReqVo command) {
        InboundBillInfoDto bill = new InboundBillInfoDto();
        bill.setInboundBillType(command.getInboundBillType());
        bill.setInboundBillId(command.getInboundBillId());
        bill.setInboundBillCode(command.getInboundBillCode());
        bill.setInboundBillCreatorId(command.getInboundBillCreatorId());
        return bill;
    }

    private ExecutionBillInfoDto executionBill(WmsActualReceiptPositionQueryReqVo command) {
        ExecutionBillInfoDto bill = new ExecutionBillInfoDto();
        bill.setExecutionBillType(command.getExecutionBillType());
        bill.setExecutionBillId(command.getExecutionBillId());
        bill.setExecutionBillCode(command.getExecutionBillCode());
        bill.setExecutionBillCreatorId(command.getExecutionBillCreatorId());
        return bill;
    }

    private Map<WmsActualReceiptPositionKey, BigDecimal> aggregate(List<ActualReceiptRespDto> receipts) {
        Map<WmsActualReceiptPositionKey, BigDecimal> netByGroup = new HashMap<>();
        for (ActualReceiptRespDto receipt : receipts) {
            Integer direction = actionDirection(receipt.getActionType());
            if (direction == null || receipt.getRequestKey() == null || receipt.getPositionId() == null
                    || receipt.getQuantity() == null) {
                continue;
            }
            Long productId;
            try {
                productId = Long.valueOf(receipt.getRequestKey());
            } catch (NumberFormatException ignored) {
                log.warn("忽略无法识别产品行的 WMS 实际入库明细，requestKey={}", receipt.getRequestKey());
                continue;
            }
            WmsActualReceiptPositionKey key = new WmsActualReceiptPositionKey(productId, receipt.getWarehouseId(),
                    receipt.getPositionId(), normalize(receipt.getSystemBatchNo()), receipt.getSystemBatchType(),
                    normalize(receipt.getExternalBatchNo()), receipt.getProductionDate(), receipt.getExpiryDate());
            netByGroup.merge(key, receipt.getQuantity().multiply(BigDecimal.valueOf(direction)), BigDecimal::add);
        }
        return netByGroup;
    }

    private Map<WmsActualReceiptPositionKey, String> receiptBatchKeys(List<ActualReceiptRespDto> receipts) {
        Map<WmsActualReceiptPositionKey, String> result = new HashMap<>();
        for (ActualReceiptRespDto receipt : receipts) {
            if (!Objects.equals(RECEIPT_ACTION, receipt.getActionType())
                    || receipt.getRequestKey() == null || receipt.getReceiptBatchKey() == null) {
                continue;
            }
            try {
                WmsActualReceiptPositionKey key = new WmsActualReceiptPositionKey(
                        Long.valueOf(receipt.getRequestKey()), receipt.getWarehouseId(), receipt.getPositionId(),
                        normalize(receipt.getSystemBatchNo()), receipt.getSystemBatchType(),
                        normalize(receipt.getExternalBatchNo()), receipt.getProductionDate(), receipt.getExpiryDate());
                result.putIfAbsent(key, receipt.getReceiptBatchKey());
            } catch (NumberFormatException ignored) {
                log.warn("忽略无法识别产品行的 WMS 实际入库批次键，requestKey={}", receipt.getRequestKey());
            }
        }
        return result;
    }

    private Integer actionDirection(Integer actionType) {
        if (Objects.equals(RECEIPT_ACTION, actionType)) {
            return 1;
        }
        if (Objects.equals(REVERSE_RECEIPT_ACTION, actionType)) {
            return -1;
        }
        log.warn("忽略非入库动作的 WMS 实际入库明细，actionType={}", actionType);
        return null;
    }

    private Map<Long, SysWarehousePosition> positionMap(Set<WmsActualReceiptPositionKey> keys) {
        Set<Long> positionIds = keys.stream().map(WmsActualReceiptPositionKey::positionId)
                .filter(positionId -> positionId != null && positionId > 0)
                .collect(Collectors.toSet());
        if (positionIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return sysWarehousePositionService.listByIds(positionIds).stream()
                .collect(Collectors.toMap(SysWarehousePosition::getId, Function.identity()));
    }

    /**
     * 按仓位档案批量加载区域档案，用于回显区域名称。
     *
     * @param positions 命中的仓位档案
     * @return 区域 ID 对应档案
     */
    private Map<Long, SysWarehouseArea> areaMap(Collection<SysWarehousePosition> positions) {
        Set<Long> areaIds = positions.stream()
                .map(SysWarehousePosition::getWarehouseAreaId)
                .filter(areaId -> areaId != null && areaId > 0)
                .collect(Collectors.toSet());
        if (areaIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return sysWarehouseAreaService.listByIds(areaIds).stream()
                .collect(Collectors.toMap(SysWarehouseArea::getWarehouseAreaId, Function.identity()));
    }

    /**
     * 按仓位档案批量加载货架档案，用于回显货架名称。
     *
     * @param positions 命中的仓位档案
     * @return 货架 ID 对应档案
     */
    private Map<Long, SysWarehouseShelf> shelfMap(Collection<SysWarehousePosition> positions) {
        Set<Long> shelfIds = positions.stream()
                .map(SysWarehousePosition::getWarehouseShelfId)
                .filter(shelfId -> shelfId != null && shelfId > 0)
                .collect(Collectors.toSet());
        if (shelfIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return sysWarehouseShelfService.listByIds(shelfIds).stream()
                .collect(Collectors.toMap(SysWarehouseShelf::getWarehouseShelfId, Function.identity()));
    }

    private WmsActualReceiptPositionRespVo toPosition(WmsActualReceiptPositionKey key, BigDecimal quantity,
                                                      Map<Long, SysWarehousePosition> positionById,
                                                      Map<Long, SysWarehouseArea> areaById,
                                                      Map<Long, SysWarehouseShelf> shelfById,
                                                      String receiptBatchKey) {
        SysWarehousePosition position = key.positionId() == null || key.positionId() <= 0
                ? null : positionById.get(key.positionId());
        WmsActualReceiptPositionRespVo result = new WmsActualReceiptPositionRespVo();
        result.setProductId(key.productId());
        result.setWarehouseId(key.warehouseId());
        result.setPositionId(key.positionId());
        result.setReceiptBatchKey(receiptBatchKey);
        result.setSystemBatchNo(key.systemBatchNo());
        result.setSystemBatchType(key.systemBatchType());
        result.setExternalBatchNo(key.externalBatchNo());
        result.setProductionDate(key.productionDate());
        result.setExpiryDate(key.expiryDate());
        result.setQuantity(quantity);
        if (position != null) {
            result.setPositionCode(position.getPositionCode());
            result.setWarehouseAreaId(position.getWarehouseAreaId());
            result.setWarehouseShelfId(position.getWarehouseShelfId());
            SysWarehouseArea area = position.getWarehouseAreaId() == null
                    ? null : areaById.get(position.getWarehouseAreaId());
            if (area != null) {
                result.setWarehouseAreaName(area.getAreaName());
            }
            SysWarehouseShelf shelf = position.getWarehouseShelfId() == null
                    ? null : shelfById.get(position.getWarehouseShelfId());
            if (shelf != null) {
                result.setWarehouseShelfName(shelf.getShelfName());
            }
        }
        return result;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "" : value;
    }
}
