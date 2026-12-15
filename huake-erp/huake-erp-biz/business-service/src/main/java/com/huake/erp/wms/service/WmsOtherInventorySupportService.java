package com.huake.erp.wms.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.map.MapUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysWarehouse;
import com.huake.erp.model.system.vo.resp.SysWarehousePositionRespVo;
import com.huake.erp.product.service.PdInfoSpuService;
import com.huake.erp.product.vo.req.PdReqVo;
import com.huake.erp.product.vo.req.ProductPageSelVo;
import com.huake.erp.product.vo.resp.ProductSkuListResp;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysWarehousePositionService;
import com.huake.erp.system.service.SysWarehouseService;
import com.huake.erp.wms.api.dto.AllocationCandidateReqDto;
import com.huake.erp.wms.api.dto.AllocationCandidateRespDto;
import com.huake.erp.wms.dao.WmsOtherOutPositionSelMapper;
import com.huake.erp.wms.entity.WmsOtherOutPositionSel;
import com.huake.erp.wms.entity.WmsOtherOutProduct;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
import com.huake.erp.wms.vo.req.WmsInvStatsParam;
import com.huake.erp.wms.vo.resp.inv.WmsInvStatsCount;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 其它出入库共用的库存查询与出库校验能力。
 * 该服务访问库存查询服务和产品资料服务，仓位数量弹窗回显时读取其它出库仓位明细新模型表，不读取其它出入库旧共享表。
 *
 * @author 杨海生
 * @since 2026-08-10
 */
@Service
@Slf4j
public class WmsOtherInventorySupportService {
    @Resource
    private PdInfoSpuService pdInfoSpuService;
    @Resource
    private SysWarehousePositionService positionService;
    @Resource
    private SysWarehouseService warehouseService;
    @Resource
    private WmsInvRemoteQueryService wmsInvRemoteQueryService;
    @Resource
    private WmsBatchSwitchService batchSwitchService;
    @Resource
    private WmsOtherOutPositionSelMapper wmsOtherOutPositionSelMapper;

    /**
     * 查询仓库下有可用库存的产品分页，供其他出入库选择产品。
     *
     * @param request 产品查询条件
     * @param otherOutbound 是否其他出库场景；出库场景候选向 WMS 声明包含过期库存（报损/盘亏出库对象可能是过期批次）
     * @return 产品分页
     */
    public BaseResult<Page<ProductSkuListResp>> findProducts(PdReqVo request, boolean otherOutbound) {
        // 1. 未指定仓库时退化为产品中心本地分页
        request.setOrgId(SecurityUtil.getUser().getOrgId());
        if (Objects.isNull(request.getWarehouseId())) {
            ProductPageSelVo select = new ProductPageSelVo();
            cn.hutool.core.bean.BeanUtil.copyProperties(request, select);
            select.setIsCategoryAuth(false);
            return BaseResult.ofSuccess(pdInfoSpuService.findPdSkuPage(select));
        }
        // 2. 指定仓库时按候选货源汇总可用量，其他出库场景向 WMS 声明包含过期库存
        SysWarehouse warehouse = warehouseService.getById(request.getWarehouseId());
        if (warehouse == null) {
            throw new ServiceException(WmsErrorCode.WAREHOUSE_DELETED_ERROR);
        }
        AllocationCandidateReqDto candidateRequest = new AllocationCandidateReqDto();
        candidateRequest.setOrgId(request.getOrgId());
        candidateRequest.setWarehouseType(warehouse.getWarehouseType());
        candidateRequest.setWarehouseIds(List.of(warehouse.getWarehouseId()));
        candidateRequest.setManualSelectionFlag(true);
        if (otherOutbound) {
            candidateRequest.setIncludeExpiredInventory(true);
        }
        log.debug("查询仓库可用产品，warehouseId={}，otherOutbound={}", request.getWarehouseId(), otherOutbound);
        Map<Long, BigDecimal> availableBySku = wmsInvRemoteQueryService.allocationCandidate(candidateRequest).stream()
                .filter(item -> item.getAllocatableQty() != null && item.getAllocatableQty().compareTo(BigDecimal.ZERO) > 0)
                .collect(Collectors.groupingBy(AllocationCandidateRespDto::getSkuPdId,
                        Collectors.mapping(AllocationCandidateRespDto::getAllocatableQty,
                                Collectors.reducing(BigDecimal.ZERO, BigDecimal::add))));
        if (MapUtil.isEmpty(availableBySku)) {
            throw new ServiceException(WmsErrorCode.E44360);
        }
        request.setSkuPdIds(availableBySku.keySet());
        Page<ProductSkuListResp> page = pdInfoSpuService.findSkuPds(request, true);
        page.getRecords().forEach(product -> product.setAvailableStock(availableBySku.get(product.getSkuPdId())));
        log.debug("查询仓库可用产品完成，warehouseId={}，total={}", request.getWarehouseId(), page.getTotal());
        return BaseResult.ofSuccess(page);
    }

    /**
     * 根据仓库和产品查询该产品在仓库各仓位的可用库存明细。
     * 分组维度按当前组织批次管理参数实时决定：开启时按仓位+系统批次+批次类型+外部批次拆行，关闭时仅按仓位聚合并清空批次字段。
     * avlCount 口径为仓位可用库存（候选可分配量汇总，最大可使用量）；候选行仍按可分配量 &gt; 0 过滤。
     *
     * <p>携带产品行ID（orderRelatedId）时，按相同分组键把该行已保存的本次出库数量回填到 count，
     * 供仓位弹窗直接回显；未传参或该键未保存过则 count 不赋值。</p>
     *
     * @param warehouseId 仓库id
     * @param skuPdId SKU产品id
     * @param orderRelatedId 产品行id，可空，用于回填本单已保存数量
     * @return 仓位明细列表
     */
    public BaseResult<List<WmsOtherOutPositionSel>> findCountDetails(Long warehouseId, Long skuPdId, Long orderRelatedId) {
        // 1. 组装手动选货源请求，查询 WMS 可选货源候选。
        boolean batchEnabled = batchSwitchService.enabled();
        SecurityUserInfo user = SecurityUtil.getUser();
        SysWarehouse warehouse = warehouseService.getById(warehouseId);
        if (warehouse == null) {
            throw new ServiceException(WmsErrorCode.WAREHOUSE_DELETED_ERROR);
        }
        AllocationCandidateReqDto request = new AllocationCandidateReqDto();
        request.setOrgId(user.getOrgId());
        request.setSkuPdId(skuPdId);
        request.setWarehouseType(warehouse.getWarehouseType());
        request.setWarehouseIds(List.of(warehouseId));
        request.setManualSelectionFlag(true);
        // 仓位候选仅服务其他出库弹窗：报损/盘亏出库对象可能是过期批次，向 WMS 声明包含过期库存
        request.setIncludeExpiredInventory(true);
        log.debug("查询其他出库仓位候选，warehouseId={}，skuPdId={}，orderRelatedId={}",
                warehouseId, skuPdId, orderRelatedId);
        List<AllocationCandidateRespDto> candidates = wmsInvRemoteQueryService.allocationCandidate(request);
        // 2. 携带产品行ID时，按同一分组键查询该行已保存的本次出库数量。
        Map<String, BigDecimal> savedCountMap = querySavedCountMap(orderRelatedId, batchEnabled);
        // 3. 按分组键合并候选行并回填可分配量与已保存数量。
        Map<String, WmsOtherOutPositionSel> merged = new LinkedHashMap<>();
        for (AllocationCandidateRespDto candidate : candidates) {
            if (candidate.getAllocatableQty() == null || candidate.getAllocatableQty().compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            String key = batchRowKey(candidate.getPositionId(), candidate.getSystemBatchNo(),
                    candidate.getSystemBatchType(), candidate.getExternalBatchNo(), batchEnabled);
            WmsOtherOutPositionSel position = merged.computeIfAbsent(key, ignored -> {
                WmsOtherOutPositionSel value = new WmsOtherOutPositionSel();
                value.setPositionId(Objects.requireNonNullElse(candidate.getPositionId(), 0L));
                value.setPositionCode(candidate.getPositionCode());
                value.setSystemBatchNo(batchEnabled ? candidate.getSystemBatchNo() : "");
                value.setSystemBatchType(batchEnabled ? candidate.getSystemBatchType() : 0);
                value.setExternalBatchNo(batchEnabled ? candidate.getExternalBatchNo() : "");
                value.setAvlCount(BigDecimal.ZERO);
                return value;
            });
            // avlCount 展示口径为可用库存（候选可分配量汇总，最大可使用量），前端列头配「包含占用库存」问号提示
            position.setAvlCount(position.getAvlCount().add(candidate.getAllocatableQty()));
            if (savedCountMap.containsKey(key)) {
                position.setCount(savedCountMap.get(key));
            }
        }
        // 4. 回填仓位展示字段后返回。
        List<WmsOtherOutPositionSel> rows = new ArrayList<>(merged.values());
        fillPositionDisplayFields(rows, batchEnabled);
        log.debug("查询其他出库仓位候选完成，warehouseId={}，skuPdId={}，rowCount={}", warehouseId, skuPdId, rows.size());
        return BaseResult.ofSuccess(rows);
    }

    /**
     * 查询产品行已保存的本次出库数量，按与仓位弹窗候选行一致的分组键聚合。
     *
     * @param orderRelatedId 产品行id，为空时返回空Map
     * @param batchEnabled 当前组织批次管理开关
     * @return 分组键 -> 已保存数量合计
     */
    private Map<String, BigDecimal> querySavedCountMap(Long orderRelatedId, boolean batchEnabled) {
        if (orderRelatedId == null) {
            return Map.of();
        }
        List<WmsOtherOutPositionSel> savedPositions = wmsOtherOutPositionSelMapper.selectByProductIds(List.of(orderRelatedId));
        Map<String, BigDecimal> savedCountMap = new LinkedHashMap<>();
        for (WmsOtherOutPositionSel saved : savedPositions) {
            if (saved.getCount() == null) {
                continue;
            }
            String key = batchRowKey(saved.getPositionId(), saved.getSystemBatchNo(),
                    saved.getSystemBatchType(), saved.getExternalBatchNo(), batchEnabled);
            savedCountMap.merge(key, saved.getCount(), BigDecimal::add);
        }
        return savedCountMap;
    }

    /**
     * 仓位弹窗候选行与已保存行的统一分组键，避免两侧键口径漂移。
     */
    private String batchRowKey(Long positionId, String systemBatchNo, Integer systemBatchType,
                               String externalBatchNo, boolean batchEnabled) {
        if (!batchEnabled) {
            return String.valueOf(positionId);
        }
        return positionId + "|" + Objects.requireNonNullElse(systemBatchNo, "") + "|"
                + Objects.requireNonNullElse(systemBatchType, 0) + "|"
                + Objects.requireNonNullElse(externalBatchNo, "");
    }

    /**
     * 回填仓位明细的展示字段：仓位ID旧契约别名、仓位编码与库区、货架、层。
     *
     * <p>批次拆行与可分配量来自 WMS，仓位明细表不冗余组织结构信息，
     * 库区、货架、层以 ERP 本地仓位档案为准，保持仓位弹窗与详情查看的展示口径。
     * 仓位弹窗查询与单据详情出口共用本方法。</p>
     *
     * @param rows 仓位明细行
     */
    public void fillPositionDisplayFields(List<WmsOtherOutPositionSel> rows) {
        fillPositionDisplayFields(rows, batchSwitchService.enabled());
    }

    private void fillPositionDisplayFields(
            List<WmsOtherOutPositionSel> rows, boolean batchManagementEnabled) {
        if (CollUtil.isEmpty(rows)) {
            return;
        }
        List<Long> positionIds = rows.stream()
                .map(WmsOtherOutPositionSel::getPositionId)
                .filter(positionId -> positionId != null && positionId > 0)
                .distinct()
                .collect(Collectors.toList());
        Map<Long, SysWarehousePositionRespVo> positionMap = positionIds.isEmpty() ? Map.of()
                : positionService.selectRespByIds(positionIds).stream()
                .collect(Collectors.toMap(SysWarehousePositionRespVo::getId, Function.identity(), (left, right) -> left));
        rows.forEach(row -> {
            row.setFreightSpaceId(row.getPositionId());
            if (!batchManagementEnabled) {
                row.setSystemBatchNo(null);
                row.setSystemBatchType(null);
                row.setExternalBatchNo(null);
            }
            SysWarehousePositionRespVo position = positionMap.get(row.getPositionId());
            if (position != null) {
                if (row.getPositionCode() == null) {
                    row.setPositionCode(position.getPositionCode());
                }
                row.setWarehouseAreaId(position.getWarehouseAreaId());
                row.setWarehouseAreaName(position.getWarehouseAreaName());
                row.setWarehouseShelfId(position.getWarehouseShelfId());
                row.setWarehouseShelfName(position.getWarehouseShelfName());
                row.setLayer(position.getLayer());
            }
        });
    }

    public void checkOutboundProducts(SysWarehouse warehouse, List<WmsOtherOutProduct> products) {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<WmsInvStatsParam> params = products.stream().map(product -> {
            WmsInvStatsParam param = new WmsInvStatsParam();
            param.setSkuPdId(product.getSkuPdId());
            param.setWarehouseId(warehouse.getWarehouseId());
            param.setOrgId(user.getOrgId());
            // 其他出库可用量包含过期库存（报损/盘亏对象可能是过期批次），与候选、预检、出库放行口径一致
            param.setIncludeExpiredInventory(true);
            if (CollUtil.isNotEmpty(product.getPositionSelList())) {
                param.setPositionId(product.getPositionSelList().stream()
                        .map(WmsOtherOutPositionSel::getPositionId).toList());
            }
            return param;
        }).toList();
        Map<String, WmsInvStatsCount> stats = warehouse.getPositionManagement() == 0
                ? wmsInvRemoteQueryService.querySkuWarehousePositionInventoryStats(params,
                CollUtil.toList(warehouse.getWarehouseType()))
                : wmsInvRemoteQueryService.querySkuWarehouseInventoryStats(params,
                CollUtil.toList(warehouse.getWarehouseType()));
        products.forEach(product -> validateProductStock(warehouse, product, stats));
    }

    private void validateProductStock(SysWarehouse warehouse, WmsOtherOutProduct product,
                                      Map<String, WmsInvStatsCount> stats) {
        List<WmsOtherOutPositionSel> spaces = product.getPositionSelList();
        if (CollUtil.isEmpty(spaces)) {
            if (warehouse.getPositionManagement() == 0) {
                throw new ServiceException(WmsErrorCode.E44361, product.getSkuPdCode());
            }
            if (Objects.isNull(product.getOutCount()) || product.getOutCount().compareTo(BigDecimal.ZERO) <= 0) {
                throw new ServiceException(WmsErrorCode.E44362, product.getSkuPdCode());
            }
            WmsInvStatsCount total = stats.get(product.groupBySkuPdWhs());
            if (Objects.isNull(total) || total.getAvlCount().compareTo(product.getOutCount()) < 0) {
                throw new ServiceException(WmsErrorCode.E44363, product.getSkuPdCode(), warehouse.getWarehouseName());
            }
            return;
        }
        if (warehouse.getPositionManagement() == 1) {
            throw new ServiceException(WmsErrorCode.E44364);
        }
        BigDecimal total = spaces.stream().map(WmsOtherOutPositionSel::getCount).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (total.compareTo(product.getOutCount()) != 0) {
            throw new ServiceException(WmsErrorCode.E44365, product.getSkuPdCode());
        }
        spaces.forEach(space -> {
            WmsInvStatsCount available = stats.get(product.groupBySkuPdWhsPos(space.getPositionId()));
            if (Objects.isNull(available) || available.getAvlCount().compareTo(space.getCount()) < 0) {
                throw new ServiceException(WmsErrorCode.E44366, product.getSkuPdCode(), space.getPositionCode());
            }
        });
    }
}
