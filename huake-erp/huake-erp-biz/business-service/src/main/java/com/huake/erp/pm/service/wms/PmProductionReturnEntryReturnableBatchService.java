package com.huake.erp.pm.service.wms;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.PmErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.pm.dao.PmProductionReturnEntryPositionSelMapper;
import com.huake.erp.pm.entity.PmProductionReturnEntry;
import com.huake.erp.pm.entity.PmProductionReturnEntryPositionSel;
import com.huake.erp.pm.entity.PmProductionReturnEntryProduct;
import com.huake.erp.pm.vo.req.PmProductionReturnableBatchReqVo;
import com.huake.erp.pm.vo.resp.PmProductionReturnEffectiveRowVo;
import com.huake.erp.pm.vo.resp.PmProductionReturnableBatchRespVo;
import com.huake.erp.wms.api.dto.ReturnableShipmentBatchPageReqDto;
import com.huake.erp.wms.api.dto.ReturnableShipmentBatchPageRespDto;
import com.huake.erp.wms.api.feign.RemoteWmsQueryService;
import com.huake.erp.wms.service.WmsBatchSwitchService;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import javax.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 生产、委外退料来源批次的实时查询与快照校验。
 *
 * <p>草稿详情可读取实时值但不写回；保存和提交调用 {@link #refreshAndValidate} 覆盖快照。</p>
 *
 * @author kimi0614
 * @since 2026-08-13
 */
@Slf4j
@Service
public class PmProductionReturnEntryReturnableBatchService {

    private static final BigDecimal ZERO = BigDecimal.ZERO;

    @Resource
    private RemoteWmsQueryService remoteWmsQueryService;
    @Resource
    private WmsBatchSwitchService batchSwitchService;
    @Resource
    private PmProductionReturnEntryPositionSelMapper pmProductionReturnEntryPositionSelMapper;

    /**
     * 查询退料可选的原实际出库批次全量列表。
     *
     * <p>单来源物料行批次量小，按 WMS 排序（最早出库时间、系统批次号、外部批次号、稳定键）聚合全量候选。</p>
     *
     * @param request 查询参数
     * @return 可退批次列表
     */
    public BaseResult<List<PmProductionReturnableBatchRespVo>> list(PmProductionReturnableBatchReqVo request) {
        assertReturnSource(request.getSourceBillType());
        Map<String, ReturnableShipmentBatchPageRespDto> batches = queryAll(new ReturnableQuery(
                SecurityUtil.getUser().getOrgId(), request.getSourceBillType(), request.getSourceBillId(),
                request.getSourceMaterialLineId(), request.getPdId(), request.getSkuPdId()), request.getBatchKeyword(),
                Collections.emptyList());
        Map<String, BigDecimal> pending = effectiveReturnedQuantity(request.getSourceBillType(), request.getSourceBillId(),
                request.getSourceMaterialLineId(), request.getPdId(), request.getSkuPdId(), request.getEntryId());
        List<PmProductionReturnableBatchRespVo> result = batches.values().stream().map(item -> toResponse(item,
                pending.getOrDefault(item.getReturnableBatchKey(), ZERO))).toList();
        log.info("returnable batch list finished，sourceBillId：{}，sourceMaterialLineId：{}，skuPdId：{}，size：{}",
                request.getSourceBillId(), request.getSourceMaterialLineId(), request.getSkuPdId(), result.size());
        return BaseResult.ofSuccess(result);
    }

    /**
     * 保存/提交前按 WMS 当前事实重算所有来源批次，并覆写三项数量快照。
     *
     * @param entry 退料入库单主体
     * @param products 待保存的产品行集合，仓位行取自各产品 freightSpaceList，快照直接覆写在仓位行上
     */
    public void refreshAndValidate(PmProductionReturnEntry entry, List<PmProductionReturnEntryProduct> products) {
        if (CollUtil.isEmpty(products)) {
            throw invalid(PmErrorCode.RETURN_ENTRY_PRODUCTS_EMPTY);
        }
        assertReturnSource(entry.getSourceBillType());
        // 一次批量加载来源单据下全部有效占用量，循环内按物料行 + 产品 + 批次取用
        Map<String, Map<String, BigDecimal>> effectiveByLine = effectiveReturnedByLine(entry);
        // 批次关闭组织仓位行无批次键时按最早出库时间先进先出自动补键并拆行，下游复用现状
        if (!batchSwitchService.enabled()) {
            autoFillBatchKeys(entry, products, effectiveByLine);
        }
        for (PmProductionReturnEntryProduct product : products) {
            if (product.getSourceMaterialLineId() == null) {
                throw invalid(PmErrorCode.RETURN_ENTRY_PRODUCT_SOURCE_LINE_REQUIRED);
            }
            List<PmProductionReturnEntryPositionSel> positions = product.getFreightSpaceList();
            if (CollUtil.isEmpty(positions)) {
                throw invalid(PmErrorCode.RETURN_ENTRY_PRODUCT_BATCH_REQUIRED);
            }
            List<String> keys = positions.stream().map(PmProductionReturnEntryPositionSel::getSourceReturnableBatchKey)
                    .filter(Objects::nonNull).distinct().toList();
            if (positions.stream().anyMatch(position -> position.getSourceReturnableBatchKey() == null
                    || position.getSourceReturnableBatchKey().isBlank())) {
                throw invalid(PmErrorCode.RETURN_ENTRY_SOURCE_BATCH_KEY_REQUIRED);
            }
            Map<String, ReturnableShipmentBatchPageRespDto> candidates = queryAll(new ReturnableQuery(
                    entry.getOrgId(), entry.getSourceBillType(), entry.getSourceBillId(),
                    product.getSourceMaterialLineId(), product.getPdId(), product.getSkuPdId()), null, keys);
            Map<String, BigDecimal> otherEffective = effectiveByLine.getOrDefault(effectiveLineKey(product), Map.of());
            Map<String, BigDecimal> current = positions.stream().collect(Collectors.groupingBy(
                    PmProductionReturnEntryPositionSel::getSourceReturnableBatchKey,
                    Collectors.reducing(ZERO, PmProductionReturnEntryPositionSel::getCount, this::safeAdd)));
            for (PmProductionReturnEntryPositionSel position : positions) {
                ReturnableShipmentBatchPageRespDto candidate = candidates.get(position.getSourceReturnableBatchKey());
                if (candidate == null) {
                    throw invalid(PmErrorCode.RETURN_ENTRY_SOURCE_BATCH_NOT_FOUND);
                }
                BigDecimal remaining = positive(candidate.getWmsReturnableQuantity())
                        .subtract(otherEffective.getOrDefault(candidate.getReturnableBatchKey(), ZERO));
                if (remaining.compareTo(current.get(candidate.getReturnableBatchKey())) < 0) {
                    throw invalid(PmErrorCode.RETURN_ENTRY_BATCH_QUANTITY_EXCEEDED);
                }
                position.setSourceWarehouseType(candidate.getSourceWarehouseType());
                position.setSourceSystemBatchNo(candidate.getSourceSystemBatchNo());
                position.setSourceSystemBatchType(candidate.getSourceSystemBatchType());
                position.setSourceExternalBatchNo(candidate.getSourceExternalBatchNo());
                position.setSourceProductionDate(candidate.getSourceProductionDate());
                position.setSourceExpiryDate(candidate.getSourceExpiryDate());
                position.setActualShipmentQuantitySnapshot(candidate.getNetActualShipmentQuantity());
                position.setReturnedQuantitySnapshot(otherEffective.getOrDefault(candidate.getReturnableBatchKey(), ZERO));
                position.setReturnableQuantitySnapshot(remaining.max(ZERO));
            }
            product.setEntryCount(positions.stream().map(PmProductionReturnEntryPositionSel::getCount)
                    .reduce(ZERO, this::safeAdd));
        }
    }

    /**
     * 批次关闭组织给无批次键的仓位行按最早出库时间先进先出自动补键，数量跨批次自动拆行；
     * 拆出的行即普通仓位行，由 refreshAndValidate 统一校验可退量并覆写快照。
     */
    private void autoFillBatchKeys(PmProductionReturnEntry entry, List<PmProductionReturnEntryProduct> products,
                                   Map<String, Map<String, BigDecimal>> effectiveByLine) {
        for (PmProductionReturnEntryProduct product : products) {
            List<PmProductionReturnEntryPositionSel> positions = product.getFreightSpaceList();
            if (CollUtil.isEmpty(positions)) {
                continue;
            }
            boolean missingKey = positions.stream().anyMatch(position ->
                    position.getSourceReturnableBatchKey() == null || position.getSourceReturnableBatchKey().isBlank());
            if (!missingKey) {
                continue;
            }
            if (positions.stream().anyMatch(position -> StringUtils.hasText(position.getSourceReturnableBatchKey()))) {
                // 同产品混传有键/无键行视为脏数据，交给原有必填校验报错
                throw invalid(PmErrorCode.RETURN_ENTRY_SOURCE_BATCH_KEY_REQUIRED);
            }
            autoFillProductBatchKeys(entry, product, effectiveByLine);
        }
    }

    private void autoFillProductBatchKeys(PmProductionReturnEntry entry, PmProductionReturnEntryProduct product,
                                          Map<String, Map<String, BigDecimal>> effectiveByLine) {
        // 候选由 WMS 按最早实际出库时间升序返回，先出先退分配
        List<ReturnableShipmentBatchPageRespDto> candidates = new ArrayList<>(queryAll(new ReturnableQuery(
                entry.getOrgId(), entry.getSourceBillType(), entry.getSourceBillId(),
                product.getSourceMaterialLineId(), product.getPdId(), product.getSkuPdId()), null,
                Collections.emptyList()).values());
        candidates.sort(Comparator.comparing(ReturnableShipmentBatchPageRespDto::getEarliestShipmentAt,
                Comparator.nullsLast(LocalDateTime::compareTo))
                .thenComparing(ReturnableShipmentBatchPageRespDto::getReturnableBatchKey));
        Map<String, BigDecimal> otherEffective = effectiveByLine.getOrDefault(effectiveLineKey(product), Map.of());
        Map<String, BigDecimal> consumed = new HashMap<>();
        List<PmProductionReturnEntryPositionSel> filled = new ArrayList<>();
        for (PmProductionReturnEntryPositionSel position : product.getFreightSpaceList()) {
            BigDecimal remaining = positive(position.getCount());
            for (ReturnableShipmentBatchPageRespDto candidate : candidates) {
                if (remaining.compareTo(ZERO) <= 0) {
                    break;
                }
                String key = candidate.getReturnableBatchKey();
                BigDecimal available = positive(candidate.getWmsReturnableQuantity())
                        .subtract(otherEffective.getOrDefault(key, ZERO))
                        .subtract(consumed.getOrDefault(key, ZERO)).max(ZERO);
                if (available.compareTo(ZERO) <= 0) {
                    continue;
                }
                BigDecimal allocated = remaining.min(available);
                PmProductionReturnEntryPositionSel split = new PmProductionReturnEntryPositionSel();
                BeanUtil.copyProperties(position, split);
                split.setSourceReturnableBatchKey(key);
                split.setCount(allocated);
                filled.add(split);
                consumed.merge(key, allocated, this::safeAdd);
                remaining = remaining.subtract(allocated);
            }
            if (remaining.compareTo(ZERO) > 0) {
                throw invalid(PmErrorCode.RETURN_ENTRY_BATCH_QUANTITY_EXCEEDED);
            }
        }
        product.setFreightSpaceList(filled);
    }

    /**
     * 草稿详情叠加实时可退量展示，不覆写任何快照。
     *
     * @param entry 退料入库单主体
     * @param products 详情返回的产品行集合，仓位行取自各产品 freightSpaceList
     */
    public void applyLiveValues(PmProductionReturnEntry entry, List<PmProductionReturnEntryProduct> products) {
        if (CollUtil.isEmpty(products) || !isDraft(entry)) {
            return;
        }
        // 一次批量加载来源单据下全部有效占用量，循环内按物料行 + 产品 + 批次取用
        Map<String, Map<String, BigDecimal>> effectiveByLine = effectiveReturnedByLine(entry);
        for (PmProductionReturnEntryProduct product : products) {
            List<PmProductionReturnEntryPositionSel> positions = product.getFreightSpaceList();
            if (product.getSourceMaterialLineId() == null || CollUtil.isEmpty(positions)) {
                continue;
            }
            List<String> keys = positions.stream()
                    .map(PmProductionReturnEntryPositionSel::getSourceReturnableBatchKey)
                    .filter(Objects::nonNull).distinct().toList();
            if (keys.isEmpty()) {
                continue;
            }
            Map<String, ReturnableShipmentBatchPageRespDto> candidates = queryAll(new ReturnableQuery(
                    entry.getOrgId(), entry.getSourceBillType(), entry.getSourceBillId(),
                    product.getSourceMaterialLineId(), product.getPdId(), product.getSkuPdId()), null, keys);
            Map<String, BigDecimal> otherEffective = effectiveByLine.getOrDefault(effectiveLineKey(product), Map.of());
            positions.forEach(position -> {
                ReturnableShipmentBatchPageRespDto candidate = candidates.get(position.getSourceReturnableBatchKey());
                if (candidate != null) {
                    position.setActualShipmentQuantitySnapshot(candidate.getNetActualShipmentQuantity());
                    position.setReturnedQuantitySnapshot(otherEffective.getOrDefault(candidate.getReturnableBatchKey(), ZERO));
                    position.setReturnableQuantitySnapshot(positive(candidate.getWmsReturnableQuantity())
                            .subtract(otherEffective.getOrDefault(candidate.getReturnableBatchKey(), ZERO)).max(ZERO));
                }
            });
        }
    }

    private Map<String, ReturnableShipmentBatchPageRespDto> queryAll(ReturnableQuery query, String keyword,
                                                                      List<String> keys) {
        // LinkedHashMap 保持 WMS 排序顺序，供列表接口原样透出
        Map<String, ReturnableShipmentBatchPageRespDto> result = new LinkedHashMap<>();
        long pageNum = 1L;
        while (true) {
            Page<ReturnableShipmentBatchPageRespDto> page = queryWms(query, keyword, Math.toIntExact(pageNum), 500,
                    keys);
            page.getRecords().forEach(item -> result.put(item.getReturnableBatchKey(), item));
            if (pageNum * page.getSize() >= page.getTotal()) {
                return result;
            }
            pageNum++;
        }
    }

    private Page<ReturnableShipmentBatchPageRespDto> queryWms(ReturnableQuery query, String keyword, Integer pageNum,
                                                               Integer pageSize, List<String> keys) {
        ReturnableShipmentBatchPageReqDto request = new ReturnableShipmentBatchPageReqDto();
        request.setOrgId(query.orgId());
        request.setSourceBillType(query.sourceBillType());
        request.setSourceBillId(query.sourceBillId());
        request.setSourceMaterialLineId(query.sourceMaterialLineId());
        request.setPdId(query.pdId());
        request.setSkuPdId(query.skuPdId());
        request.setBatchKeyword(keyword);
        request.setPageNum(pageNum == null ? 1L : pageNum.longValue());
        request.setPageSize(pageSize == null ? 100L : Math.min(500L, pageSize.longValue()));
        request.setReturnableBatchKeys(keys);
        BaseResult<Page<ReturnableShipmentBatchPageRespDto>> result = remoteWmsQueryService.returnableShipmentBatchPage(request);
        if (result == null || !result.isSuccess() || result.getData() == null) {
            // WMS 主动返回失败时透传其原始错误码，便于前端按 WMS 语义提示
            throw result == null ? invalid(PmErrorCode.RETURN_ENTRY_WMS_BATCH_QUERY_FAILED)
                    : new ServiceException(new ErrorCodeModel(result.getCode(), result.getMsg()));
        }
        return result.getData();
    }

    private Map<String, BigDecimal> effectiveReturnedQuantity(Integer sourceBillType, Long sourceBillId,
                                                                Long sourceMaterialLineId, Long pdId, Long skuPdId,
                                                                Long excludedEntryId) {
        List<PmProductionReturnEntryPositionSel> rows = pmProductionReturnEntryPositionSelMapper.sumEffectiveReturnQuantity(
                sourceBillType, sourceBillId, sourceMaterialLineId, pdId, skuPdId, excludedEntryId);
        if (CollUtil.isEmpty(rows)) {
            return Map.of();
        }
        return rows.stream().collect(Collectors.toMap(PmProductionReturnEntryPositionSel::getSourceReturnableBatchKey,
                item -> positive(item.getCount()), this::safeAdd));
    }

    /**
     * 按来源单据一次性批量加载全部来源物料行的有效占用量，供保存/详情链路循环取用。
     *
     * @param entry 退料入库单主体
     * @return 来源物料行键对应“批次稳定键 - 占用量”映射
     */
    private Map<String, Map<String, BigDecimal>> effectiveReturnedByLine(PmProductionReturnEntry entry) {
        List<PmProductionReturnEffectiveRowVo> rows = pmProductionReturnEntryPositionSelMapper
                .sumEffectiveReturnQuantityBySource(entry.getSourceBillType(), entry.getSourceBillId(),
                        entry.getEntryId());
        Map<String, Map<String, BigDecimal>> result = new HashMap<>();
        for (PmProductionReturnEffectiveRowVo row : rows) {
            result.computeIfAbsent(effectiveLineKey(row.getSourceMaterialLineId(), row.getPdId(), row.getSkuPdId()),
                    key -> new HashMap<>())
                    .merge(row.getSourceReturnableBatchKey(), positive(row.getCount()), this::safeAdd);
        }
        return result;
    }

    /**
     * 计算来源物料行的有效占用量分组键。
     *
     * @param product 退料产品行
     * @return 物料行 + 产品 + SKU 拼接键
     */
    private String effectiveLineKey(PmProductionReturnEntryProduct product) {
        return effectiveLineKey(product.getSourceMaterialLineId(), product.getPdId(), product.getSkuPdId());
    }

    /**
     * 计算来源物料行的有效占用量分组键。
     *
     * @param sourceMaterialLineId 来源物料行 ID
     * @param pdId                 产品 ID
     * @param skuPdId              SKU ID
     * @return 物料行 + 产品 + SKU 拼接键
     */
    private String effectiveLineKey(Long sourceMaterialLineId, Long pdId, Long skuPdId) {
        return sourceMaterialLineId + "|" + pdId + "|" + skuPdId;
    }

    private PmProductionReturnableBatchRespVo toResponse(ReturnableShipmentBatchPageRespDto item,
                                                         BigDecimal otherEffective) {
        PmProductionReturnableBatchRespVo result = new PmProductionReturnableBatchRespVo();
        result.setSourceReturnableBatchKey(item.getReturnableBatchKey());
        result.setSourceMaterialLineId(item.getSourceMaterialLineId());
        result.setPdId(item.getPdId());
        result.setSkuPdId(item.getSkuPdId());
        result.setSourceWarehouseType(item.getSourceWarehouseType());
        result.setSourceWarehouseNames(item.getSourceWarehouseNames());
        result.setSourceSystemBatchNo(item.getSourceSystemBatchNo());
        result.setSourceSystemBatchType(item.getSourceSystemBatchType());
        result.setSourceExternalBatchNo(item.getSourceExternalBatchNo());
        result.setSourceProductionDate(item.getSourceProductionDate());
        result.setSourceExpiryDate(item.getSourceExpiryDate());
        result.setActualShipmentQuantity(item.getNetActualShipmentQuantity());
        result.setReturnedQuantity(positive(item.getWmsReturnedQuantity()).add(otherEffective));
        result.setReturnableQuantity(positive(item.getWmsReturnableQuantity()).subtract(otherEffective).max(ZERO));
        return result;
    }

    private boolean isDraft(PmProductionReturnEntry entry) {
        return entry.getBillStatus() != null && entry.getBillStatus() == 1;
    }

    private void assertReturnSource(Integer sourceBillType) {
        if (!Objects.equals(BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue(), sourceBillType)
                && !Objects.equals(BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue(), sourceBillType)) {
            throw invalid(PmErrorCode.RETURN_ENTRY_SOURCE_TYPE_INVALID);
        }
    }

    private BigDecimal safeAdd(BigDecimal left, BigDecimal right) {
        return positive(left).add(positive(right));
    }

    private BigDecimal positive(BigDecimal value) {
        return value == null ? ZERO : value;
    }

    private ServiceException invalid(ErrorCodeModel errorCode) {
        return new ServiceException(errorCode);
    }

    private record ReturnableQuery(Long orgId, Integer sourceBillType, Long sourceBillId,
                                   Long sourceMaterialLineId, Long pdId, Long skuPdId) {
    }
}
