package com.huake.erp.wms.service.app;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.product.entity.PdInfoSpu;
import com.huake.erp.product.service.PdInfoSpuService;
import com.huake.erp.wms.service.WmsBatchSwitchService;
import com.huake.erp.wms.vo.resp.WmsAllocatedInventoryDetailRespVo;
import com.huake.erp.wms.vo.resp.WmsAllocatedInventorySkuTabRespVo;
import com.huake.erp.wms.vo.resp.WmsAllocatedInventoryWarehouseRespVo;
import com.huake.erp.wms.vo.resp.WmsMobileInvInfoBatchRespVo;
import com.huake.erp.wms.vo.resp.WmsMobileInvInfoPositionRespVo;
import com.huake.erp.wms.vo.resp.WmsMobileInvInfoRespVo;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 手机端单据产品仓库库位批次信息组装器。
 *
 * <p>把 PC 端"产品 + SKU 页签 + allocationItems 扁平明细"结构重组为移动端
 * "产品 SKU 卡（仓库信息与产品同级）→ 仓位 → 批次卡片"结构，出库单与拣配
 * 包装单移动端查询共用。</p>
 *
 * @author 杨海生
 * @since 2026-08-29
 */
@Component
public class WmsMobileInvInfoAssembler {

    @Resource
    private PdInfoSpuService pdInfoSpuService;
    @Resource
    private WmsBatchSwitchService wmsBatchSwitchService;

    /**
     * PC 分配明细结构重组为移动端产品 SKU 卡结构。
     *
     * <p>每个有分配明细的 SKU 按仓库拆卡（仓库 id/名称/类型与产品编码、SKU 编码、
     * 产品规格同级放在卡头，供前端直接组装仓库页签），卡内按仓位分组挂批次卡片；
     * 无分配明细的 SKU 与产品不输出。批次明细在 WMS 侧已按仓库、仓位、系统批次、
     * 外部批次聚合并累加数量，此处仅做结构重组不再累加。</p>
     *
     * @param rows PC 端产品行分配明细列表
     * @return 移动端产品 SKU 卡列表
     */
    public List<WmsMobileInvInfoRespVo> toMobileInvInfos(List<WmsAllocatedInventoryWarehouseRespVo> rows) {
        List<WmsMobileInvInfoRespVo> cards = new ArrayList<>();
        if (CollUtil.isEmpty(rows)) {
            return cards;
        }
        // 1. 循环外批量加载产品规格，避免逐产品查询数据库。
        Map<Long, String> specsMap = loadSpecsCnName(rows);
        boolean batchEnabled = wmsBatchSwitchService.enabled();
        // 2. 逐产品逐 SKU 按仓库拆卡生成产品卡，无分配明细的 SKU 跳过。
        for (WmsAllocatedInventoryWarehouseRespVo row : rows) {
            if (row == null || CollUtil.isEmpty(row.getSkuTabs())) {
                continue;
            }
            for (WmsAllocatedInventorySkuTabRespVo skuTab : row.getSkuTabs()) {
                if (skuTab == null || CollUtil.isEmpty(skuTab.getAllocationItems())) {
                    continue;
                }
                cards.addAll(toWarehouseCards(row, skuTab, specsMap.get(row.getPdId()), batchEnabled));
            }
        }
        return cards;
    }

    /**
     * 批量加载产品中文字符串规格。
     *
     * @param rows PC 端产品行分配明细列表
     * @return 产品 id 到规格的映射，产品主数据缺失或规格为空时值为 {@code null}
     */
    private Map<Long, String> loadSpecsCnName(List<WmsAllocatedInventoryWarehouseRespVo> rows) {
        List<Long> pdIds = rows.stream()
                .filter(Objects::nonNull)
                .map(WmsAllocatedInventoryWarehouseRespVo::getPdId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        Map<Long, String> specsMap = new HashMap<>();
        if (pdIds.isEmpty()) {
            return specsMap;
        }
        for (PdInfoSpu spu : pdInfoSpuService.listByIds(pdIds)) {
            specsMap.put(spu.getPdId(), spu.getSpecsCnName());
        }
        return specsMap;
    }

    /**
     * 当前 SKU 的分配明细按仓库拆卡，保持 WMS 返回顺序。
     *
     * @param row         PC 端产品行（产品头信息）
     * @param skuTab      SKU 页签（SKU 头信息与分配明细）
     * @param specsCnName 产品中文字符串规格
     * @param batchEnabled 是否启用批次管理
     * @return 每个仓库一张产品卡
     */
    private List<WmsMobileInvInfoRespVo> toWarehouseCards(WmsAllocatedInventoryWarehouseRespVo row,
                                                          WmsAllocatedInventorySkuTabRespVo skuTab,
                                                          String specsCnName,
                                                          boolean batchEnabled) {
        // 1. 先按仓库分组（LinkedHashMap 保持 WMS 返回顺序），同一 SKU 跨仓库时每个仓库一张卡。
        Map<Long, List<WmsAllocatedInventoryDetailRespVo>> warehouseItems = new LinkedHashMap<>();
        for (WmsAllocatedInventoryDetailRespVo item : skuTab.getAllocationItems()) {
            if (item == null) {
                continue;
            }
            warehouseItems.computeIfAbsent(item.getWarehouseId(), key -> new ArrayList<>()).add(item);
        }
        // 2. 每个仓库一张产品卡，仓库与仓位信息取该组明细行。
        List<WmsMobileInvInfoRespVo> cards = new ArrayList<>(warehouseItems.size());
        for (List<WmsAllocatedInventoryDetailRespVo> items : warehouseItems.values()) {
            cards.add(toMobileCard(row, skuTab, items, specsCnName, batchEnabled));
        }
        return cards;
    }

    /**
     * 组装单个仓库下的产品 SKU 卡，仓库信息与产品头信息同级放卡头。
     *
     * @param row         PC 端产品行（产品头信息）
     * @param skuTab      SKU 页签（SKU 头信息）
     * @param items       当前仓库下该 SKU 的分配明细
     * @param specsCnName 产品中文字符串规格
     * @param batchEnabled 是否启用批次管理
     * @return 移动端产品 SKU 卡
     */
    private WmsMobileInvInfoRespVo toMobileCard(WmsAllocatedInventoryWarehouseRespVo row,
                                                WmsAllocatedInventorySkuTabRespVo skuTab,
                                                List<WmsAllocatedInventoryDetailRespVo> items,
                                                String specsCnName,
                                                boolean batchEnabled) {
        WmsAllocatedInventoryDetailRespVo first = items.get(0);
        WmsMobileInvInfoRespVo card = new WmsMobileInvInfoRespVo();
        card.setWarehouseId(first.getWarehouseId());
        card.setWarehouseName(first.getWarehouseName());
        card.setWarehouseType(first.getWarehouseType());
        card.setPdId(row.getPdId());
        card.setPdCode(row.getPdCode());
        card.setPdCnName(row.getPdCnName());
        card.setSkuPdId(skuTab.getSkuPdId());
        card.setSkuPdCode(skuTab.getSkuPdCode());
        card.setSpecsCnName(specsCnName);
        card.setPositions(toPositions(items, batchEnabled));
        return card;
    }

    /**
     * 同仓库分配明细按仓位分组为仓位行，保持 WMS 返回顺序。
     *
     * @param items        当前仓库下该 SKU 的分配明细
     * @param batchEnabled 是否启用批次管理
     * @return 仓位行列表
     */
    private List<WmsMobileInvInfoPositionRespVo> toPositions(List<WmsAllocatedInventoryDetailRespVo> items,
                                                             boolean batchEnabled) {
        Map<Long, WmsMobileInvInfoPositionRespVo> positionMap = new LinkedHashMap<>();
        for (WmsAllocatedInventoryDetailRespVo item : items) {
            if (item == null) {
                continue;
            }
            WmsMobileInvInfoPositionRespVo position =
                    positionMap.computeIfAbsent(item.getPositionId(), key -> toPosition(item));
            position.getBatches().add(toBatch(item, batchEnabled));
        }
        return new ArrayList<>(positionMap.values());
    }

    /**
     * 按分配明细行组装仓位行骨架。
     *
     * @param item 当前仓位的分配明细行
     * @return 仓位行，批次列表已初始化
     */
    private WmsMobileInvInfoPositionRespVo toPosition(WmsAllocatedInventoryDetailRespVo item) {
        WmsMobileInvInfoPositionRespVo position = new WmsMobileInvInfoPositionRespVo();
        position.setPositionId(item.getPositionId());
        position.setPositionCode(item.getPositionCode());
        position.setPositionName(item.getPositionName());
        position.setBatches(new ArrayList<>());
        return position;
    }

    /**
     * 分配明细行转批次卡片，拣货数量取本次分配数量。
     *
     * @param item         分配明细行
     * @param batchEnabled 是否启用批次管理
     * @return 批次卡片
     */
    private WmsMobileInvInfoBatchRespVo toBatch(WmsAllocatedInventoryDetailRespVo item, boolean batchEnabled) {
        WmsMobileInvInfoBatchRespVo batch = new WmsMobileInvInfoBatchRespVo();
        if (batchEnabled) {
            batch.setSystemBatchNo(item.getSystemBatchNo());
            batch.setExternalBatchNo(item.getExternalBatchNo());
            batch.setSystemBatchType(item.getSystemBatchType());
        }
        batch.setPickQuantity(item.getAllocatedQuantity());
        return batch;
    }
}
