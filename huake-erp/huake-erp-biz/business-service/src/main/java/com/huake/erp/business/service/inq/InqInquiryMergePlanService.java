package com.huake.erp.business.service.inq;

import com.alibaba.fastjson2.JSON;
import com.huake.erp.business.dao.inq.InqInquiryCandidateMapper;
import com.huake.erp.business.entity.inq.InqPurInquiryProductQuotation;
import com.huake.erp.business.entity.inq.InqPurInquiryProductSpuRecommend;
import com.huake.erp.business.entity.inq.InqPurInquirySheet;
import com.huake.erp.business.entity.inq.InqSaleInquiryProductSpu;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.InqMergeActionEnum;
import com.huake.erp.business.enums.InqPurInquirySourceEnum;
import com.huake.erp.business.enums.sale.BizInquiryProductQuotationStatusEnum;
import com.huake.erp.business.service.inq.model.InqInquiryArchives;
import com.huake.erp.business.service.inq.model.InqInquirySnapshot;
import com.huake.erp.business.service.inq.model.InqMergePlan;
import com.huake.erp.business.service.inq.model.InqMergeProductTarget;
import com.huake.erp.business.vo.resp.inq.InqMergeSummaryRespVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.YesNoEnum;
import com.huake.erp.model.base.msg.InqErrorCode;
import com.huake.erp.product.entity.PdInfoSku;
import com.huake.erp.product.enums.PdSpuSkuEnum;
import com.huake.erp.system.util.AmountUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * 合并纯内存策略：有效卡优先、三项锚定和空值保护，预览不生成业务主键。
 *
 * @author kimi0614
 * @since 2026-10-22
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InqInquiryMergePlanService {

    private final InqPurInquirySheetPermissionQueryService accessService;
    private final InqInquirySnapshotService snapshotService;
    private final InqInquiryCandidateMapper candidateMapper;
    private final InqPurInquiryProductSpuService productService;

    /**
     * 按来源顺序把多个手动新增单逐个叠加到同一保留单；所有档案读取在内存规划前批量完成。
     *
     * @param sources  有序来源单
     * @param target   保留单
     * @param snapshot 所有选中单据及关联销售单的快照
     * @param lock     执行时对档案使用共享锁
     * @return 逐来源的确定性计划
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public List<InqMergePlan> prepareBatch(List<InqPurInquirySheet> sources, InqPurInquirySheet target,
                                           InqInquirySnapshot snapshot, boolean lock) {
        requireBatchDirection(sources, target);
        requireRetainedProduct(target, snapshot);
        Map<Long, String> weights = new HashMap<>();
        if (!snapshot.getQuotations().isEmpty()) {
            candidateMapper.unitWeights(snapshot.getQuotations().values()).forEach(row -> weights.put(
                    ((Number) row.get("id")).longValue(), (String) row.get("unit_weight")));
        }
        InqInquirySnapshot current = copySnapshot(snapshot);
        List<InqMergePlan> plans = new ArrayList<>();
        for (InqPurInquirySheet source : sources) {
            requireSourceState(source, current);
            InqInquirySnapshot before = copySnapshot(current);
            InqMergePlan plan = plan(source, target, before, weights);
            plan.setSource(source);
            plan.setTarget(target);
            plan.setData(before);
            plans.add(plan);
            advanceSnapshot(current, plan, source.getInquiryId(), target);
        }
        validateArchives(plans, lock);
        return plans;
    }

    /**
     * 仅提前检查来源产品是否在保留单中命中多条有效记录，不执行其他合并校验。
     *
     * @param sources 来源手动新增单
     * @param target  保留单
     * @param data    已批量读取的产品与推荐品快照
     */
    void validateAmbiguousProductOwnership(List<InqPurInquirySheet> sources, InqPurInquirySheet target,
                                           InqInquirySnapshot data) {
        InqMergePlan productState = targetProductState(target, data);
        Set<Long> sourceProductIds = new LinkedHashSet<>();
        for (InqPurInquirySheet source : sources) {
            data.getProducts().values().stream()
                    .filter(row -> Objects.equals(row.getPurInquiryId(), source.getInquiryId()))
                    .map(InqSaleInquiryProductSpu::getPdId)
                    .filter(JHLongUtil::isNotNullOrZero)
                    .forEach(sourceProductIds::add);
        }
        for (Long pdId : sourceProductIds) {
            if (hasMultipleValidProductTargets(productCandidates(pdId, productState))) {
                throw new ServiceException(InqErrorCode.E92106);
            }
        }
    }

    private void requireBatchDirection(List<InqPurInquirySheet> sources, InqPurInquirySheet target) {
        List<Long> ids = sources.stream().map(InqPurInquirySheet::getInquiryId).collect(Collectors.toCollection(ArrayList::new));
        ids.add(target.getInquiryId());
        if (sources.isEmpty() || sources.size() > 100 || new LinkedHashSet<>(ids).size() != ids.size()) {
            throw new ServiceException(InqErrorCode.E92100);
        }
        ids.forEach(id -> {
            if (id == null || id <= 0) {
                throw new ServiceException(InqErrorCode.E92100);
            }
        });
        ids.stream().map(id -> id.equals(target.getInquiryId()) ? target
                        : sources.stream().filter(row -> Objects.equals(row.getInquiryId(), id)).findFirst().orElse(null))
                .forEach(accessService::requireScope);
        Set<Long> userIds = accessService.currentUserIds();
        boolean generalManager = SecurityUtil.getUser().isOrgGeneralManager();
        sources.forEach(source -> {
            if (!Objects.equals(source.getSource(), InqPurInquirySourceEnum.MANUAL.getValue())) {
                throw new ServiceException(InqErrorCode.E92090);
            }
            accessService.requirePersonal(source, userIds, generalManager);
            if (!JHLongUtil.isNotNullOrZero(source.getPreparedBy())) {
                throw new ServiceException(InqErrorCode.E92097);
            }
        });
        if (Objects.equals(target.getSource(), InqPurInquirySourceEnum.MANUAL.getValue())) {
            accessService.requirePersonal(target, userIds, generalManager);
            if (sources.stream().anyMatch(source -> !Objects.equals(source.getPreparedBy(), target.getPreparedBy()))) {
                throw new ServiceException(InqErrorCode.E92090);
            }
        } else if (Objects.equals(target.getSource(), InqPurInquirySourceEnum.SALES_GENERATED.getValue())) {
            if (!Objects.equals(target.getSheetStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())) {
                throw new ServiceException(InqErrorCode.E92014);
            }
        } else {
            throw new ServiceException(InqErrorCode.E92090);
        }
        accessService.requireEditable(ids);
    }

    private void requireRetainedProduct(InqPurInquirySheet target, InqInquirySnapshot data) {
        boolean hasRetainedProduct = data.getProducts().values().stream().anyMatch(row ->
                (Objects.equals(row.getPurInquiryId(), target.getInquiryId())
                        || (JHLongUtil.isNotNullOrZero(target.getSourceOrderId())
                        && Objects.equals(row.getSaleInquiryId(), target.getSourceOrderId()))) && !emptyProduct(row, data));
        if (!hasRetainedProduct) {
            throw new ServiceException(InqErrorCode.E92091);
        }
    }

    private void requireSourceState(InqPurInquirySheet source, InqInquirySnapshot data) {
        if (data.getRecommendations().values().stream().anyMatch(row -> Objects.equals(row.getInquiryId(), source.getInquiryId()))) {
            throw new ServiceException(InqErrorCode.E92097);
        }
        boolean malformed = data.getQuotations().values().stream()
                .filter(row -> Objects.equals(row.getInquiryId(), source.getInquiryId()))
                .anyMatch(row -> !Objects.equals(row.getIsQuoted(), BizInquiryProductQuotationStatusEnum.NO_QUOTATION.getValue())
                        || JHLongUtil.isNotNullOrZero(row.getPurchaseQuoterId())
                        || !Objects.equals(row.getSpuPdType(), PdSpuSkuEnum.SPU.getType())
                        || !data.getProducts().containsKey(row.getPdInfoId())
                        || !Objects.equals(data.getProducts().get(row.getPdInfoId()).getPurInquiryId(), source.getInquiryId())
                        || data.getAdoptedQuotationIds().contains(row.getId()));
        if (malformed) {
            throw new ServiceException(InqErrorCode.E92097);
        }
    }

    private void validateArchives(List<InqMergePlan> plans, boolean lock) {
        Map<Long, InqPurInquiryProductQuotation> quotations = new LinkedHashMap<>();
        Set<Long> products = new LinkedHashSet<>();
        for (InqMergePlan plan : plans) {
            plan.getProductMappings().forEach((sourceId, target) -> {
                if (target != null && plan.getProductActions().get(sourceId) != InqMergeActionEnum.SKIP_EMPTY) {
                    InqSaleInquiryProductSpu product = plan.getProducts().get(target.id());
                    if (product != null && !Objects.equals(product.getIsQuoted(),
                            BizInquiryProductQuotationStatusEnum.INVALID.getValue())
                            && JHLongUtil.isNotNullOrZero(product.getPdId())) {
                        products.add(product.getPdId());
                    }
                }
            });
            plan.getData().getQuotations().values().stream()
                    .filter(row -> Objects.equals(row.getInquiryId(), plan.getSource().getInquiryId()))
                    .forEach(row -> quotations.put(row.getId(), row));
            plan.getQuotationMappings().values().stream().distinct().map(plan.getQuotations()::get)
                    .filter(Objects::nonNull).filter(row -> !invalidRetainedQuotation(row, plan))
                    .forEach(row -> quotations.put(row.getId(), row));
        }
        List<InqPurInquiryProductQuotation> rows = new ArrayList<>(quotations.values());
        InqInquiryArchives archives = productService.inquiryArchives(products,
                rows.stream().map(InqPurInquiryProductQuotation::getSupplierId).toList(),
                rows.stream().map(InqPurInquiryProductQuotation::getSkuPdId).toList(), rows, lock);
        for (InqMergePlan plan : plans) {
            List<InqPurInquiryProductQuotation> sourceRows = plan.getData().getQuotations().values().stream()
                    .filter(row -> Objects.equals(row.getInquiryId(), plan.getSource().getInquiryId())).toList();
            validateSkuOwnership(sourceRows, plan, archives, true);
            List<InqPurInquiryProductQuotation> targetRows = plan.getQuotationMappings().values().stream().distinct()
                    .map(plan.getQuotations()::get).filter(Objects::nonNull)
                    .filter(row -> !invalidRetainedQuotation(row, plan)).toList();
            validateSkuOwnership(targetRows, plan, archives, false);
        }
    }

    private boolean invalidRetainedQuotation(InqPurInquiryProductQuotation quotation, InqMergePlan plan) {
        if (Objects.equals(quotation.getIsQuoted(), BizInquiryProductQuotationStatusEnum.INVALID.getValue())) {
            return true;
        }
        if (Objects.equals(quotation.getSpuPdType(), PdSpuSkuEnum.SPU.getType())) {
            InqSaleInquiryProductSpu product = plan.getProducts().get(quotation.getPdInfoId());
            return product != null && Objects.equals(product.getIsQuoted(), BizInquiryProductQuotationStatusEnum.INVALID.getValue());
        }
        InqPurInquiryProductSpuRecommend recommendation = plan.getRecommendations().get(quotation.getPdInfoId());
        InqSaleInquiryProductSpu parent = recommendation == null ? null
                : plan.getProducts().get(recommendation.getInquiryProductId());
        return recommendation != null && Objects.equals(recommendation.getIsQuoted(),
                BizInquiryProductQuotationStatusEnum.INVALID.getValue())
                || parent != null && Objects.equals(parent.getIsQuoted(), BizInquiryProductQuotationStatusEnum.INVALID.getValue());
    }

    private void validateSkuOwnership(List<InqPurInquiryProductQuotation> rows, InqMergePlan plan,
                                      InqInquiryArchives archives, boolean sourceRows) {
        for (InqPurInquiryProductQuotation quote : rows) {
            if (!JHLongUtil.isNotNullOrZero(quote.getSkuPdId())) {
                continue;
            }
            PdInfoSku sku = archives.getSkus().get(quote.getSkuPdId());
            Long pdId;
            if (sourceRows) {
                InqSaleInquiryProductSpu product = plan.getData().getProducts().get(quote.getPdInfoId());
                pdId = product == null ? null : product.getPdId();
            } else if (Objects.equals(quote.getSpuPdType(), PdSpuSkuEnum.SPU.getType())) {
                InqSaleInquiryProductSpu product = plan.getProducts().get(quote.getPdInfoId());
                pdId = product == null ? null : product.getPdId();
            } else {
                InqPurInquiryProductSpuRecommend recommendation = plan.getRecommendations().get(quote.getPdInfoId());
                pdId = recommendation == null ? null : recommendation.getPdId();
            }
            if (sku == null || !JHLongUtil.isNotNullOrZero(pdId) || !Objects.equals(sku.getPdId(), pdId)
                    || !Objects.equals(sku.getSupplierId(), quote.getSupplierId())) {
                throw new ServiceException(InqErrorCode.E92099);
            }
        }
    }

    private InqInquirySnapshot copySnapshot(InqInquirySnapshot source) {
        InqInquirySnapshot copy = new InqInquirySnapshot();
        copy.setProducts(new LinkedHashMap<>(source.getProducts()));
        copy.setQuotations(new LinkedHashMap<>(source.getQuotations()));
        copy.setRecommendations(new LinkedHashMap<>(source.getRecommendations()));
        copy.setFiles(new LinkedHashMap<>(source.getFiles()));
        copy.setDemands(source.getDemands());
        copy.setAdoptedQuotationIds(source.getAdoptedQuotationIds());
        copy.setRelations(source.getRelations());
        return copy;
    }

    private void advanceSnapshot(InqInquirySnapshot data, InqMergePlan plan, Long sourceId,
                                 InqPurInquirySheet target) {
        data.getProducts().entrySet().removeIf(row -> Objects.equals(row.getValue().getPurInquiryId(), sourceId)
                || Objects.equals(row.getValue().getPurInquiryId(), target.getInquiryId())
                || (JHLongUtil.isNotNullOrZero(target.getSourceOrderId())
                && Objects.equals(row.getValue().getSaleInquiryId(), target.getSourceOrderId())));
        data.getProducts().putAll(plan.getProducts());
        data.getRecommendations().entrySet().removeIf(row -> Objects.equals(row.getValue().getInquiryId(), target.getInquiryId()));
        data.getRecommendations().putAll(plan.getRecommendations());
        data.getQuotations().entrySet().removeIf(row -> Objects.equals(row.getValue().getInquiryId(), sourceId)
                || Objects.equals(row.getValue().getInquiryId(), target.getInquiryId()));
        data.getQuotations().putAll(plan.getQuotations());
    }

    /**
     * 汇总按来源顺序叠加后的整批变更数量，并合并去重的已发布报价变化。
     *
     * @param plans 来源顺序计划
     * @return 整批变更摘要
     */
    public InqMergeSummaryRespVo summarizeBatch(List<InqMergePlan> plans) {
        InqMergeSummaryRespVo summary = new InqMergeSummaryRespVo();
        summary.setAddedProductCount(0);
        summary.setMatchedProductCount(0);
        summary.setAddedQuotationCount(0);
        summary.setOverwrittenQuotationCount(0);
        summary.setDeduplicatedQuotationCount(0);
        summary.setSkippedEmptyCount(0);
        Set<Long> changedPublished = new LinkedHashSet<>();
        for (InqMergePlan plan : plans) {
            InqMergeSummaryRespVo part = plan.getSummary();
            summary.setAddedProductCount(summary.getAddedProductCount() + part.getAddedProductCount());
            summary.setMatchedProductCount(summary.getMatchedProductCount() + part.getMatchedProductCount());
            summary.setAddedQuotationCount(summary.getAddedQuotationCount() + part.getAddedQuotationCount());
            summary.setOverwrittenQuotationCount(summary.getOverwrittenQuotationCount() + part.getOverwrittenQuotationCount());
            summary.setDeduplicatedQuotationCount(summary.getDeduplicatedQuotationCount() + part.getDeduplicatedQuotationCount());
            summary.setSkippedEmptyCount(summary.getSkippedEmptyCount() + part.getSkippedEmptyCount());
            changedPublished.addAll(plan.getPublishedQuotationIds());
        }
        summary.setChangedPublishedQuotationCount(changedPublished.size());
        return summary;
    }

    /**
     * 对已鉴权的批量一致快照构建稳定计划，循环内不访问数据库。
     *
     * @param source  源手动新增单
     * @param target  保留单
     * @param data    当前来源处理前已叠加的单据快照
     * @param weights 数据库原生单位排序权重，键为原报价 ID
     * @return 确定性最终态
     */
    public InqMergePlan plan(InqPurInquirySheet source, InqPurInquirySheet target, InqInquirySnapshot data, Map<Long, String> weights) {
        // 1. 目标副本与原始报价的单位权重一起准备，不修改传入当前态。
        InqMergePlan plan = targetProductState(target, data);
        data.getQuotations().values().stream().filter(row -> Objects.equals(row.getInquiryId(), target.getInquiryId()))
                .forEach(row -> plan.getQuotations().put(row.getId(), copy(row, InqPurInquiryProductQuotation.class)));
        List<InqSaleInquiryProductSpu> sources = data.getProducts().values().stream()
                .filter(row -> Objects.equals(row.getPurInquiryId(), source.getInquiryId()))
                .sorted(Comparator.comparing(InqSaleInquiryProductSpu::getInquiryProductId)).toList();
        // 2. 依稳定源 ID 顺序匹配；负占位键在确认执行时才统一分配真实主键。
        for (InqSaleInquiryProductSpu product : sources) {
            if (emptyProduct(product, data)) {
                addProductMapping(plan, product.getInquiryProductId(), null, InqMergeActionEnum.SKIP_EMPTY);
                continue;
            }
            InqMergeProductTarget matched = matchProduct(product.getPdId(), plan);
            boolean added = matched == null;
            if (added) {
                matched = addProduct(product, target, plan);
            }
            markMerged(matched, target, plan);
            InqMergeActionEnum action = added ? InqMergeActionEnum.ADD
                    : (matched.invalid() ? InqMergeActionEnum.UNCHANGED : InqMergeActionEnum.OVERWRITE);
            addProductMapping(plan, product.getInquiryProductId(), matched, action);
            List<InqPurInquiryProductQuotation> quotes = data.getQuotations().values().stream()
                    .filter(row -> Objects.equals(row.getInquiryId(), source.getInquiryId())
                            && Objects.equals(row.getSpuPdType(), PdSpuSkuEnum.SPU.getType())
                            && Objects.equals(row.getPdInfoId(), product.getInquiryProductId()))
                    .sorted(Comparator.comparing(InqPurInquiryProductQuotation::getId)).toList();
            for (InqPurInquiryProductQuotation quotation : quotes) {
                if (!hasQuotationData(quotation, data)) {
                    continue;
                }
                mergeQuotation(quotation, matched, source, target, plan, weights);
            }
        }
        summarize(plan);
        if (plan.getProductActions().values().stream().allMatch(action -> action == InqMergeActionEnum.SKIP_EMPTY)) {
            throw new ServiceException(InqErrorCode.E92091);
        }
        return plan;
    }

    private InqMergePlan targetProductState(InqPurInquirySheet target, InqInquirySnapshot data) {
        InqMergePlan plan = new InqMergePlan();
        data.getProducts().values().stream().filter(row -> Objects.equals(row.getPurInquiryId(), target.getInquiryId())
                        || (JHLongUtil.isNotNullOrZero(target.getSourceOrderId())
                        && Objects.equals(row.getSaleInquiryId(), target.getSourceOrderId())))
                .forEach(row -> plan.getProducts().put(row.getInquiryProductId(), copy(row, InqSaleInquiryProductSpu.class)));
        data.getRecommendations().values().stream().filter(row -> Objects.equals(row.getInquiryId(), target.getInquiryId()))
                .forEach(row -> plan.getRecommendations().put(row.getId(), copy(row, InqPurInquiryProductSpuRecommend.class)));
        return plan;
    }

    private InqMergeProductTarget matchProduct(Long pdId, InqMergePlan plan) {
        if (!JHLongUtil.isNotNullOrZero(pdId)) {
            return null;
        }
        List<InqMergeProductTarget> candidates = productCandidates(pdId, plan);
        List<InqMergeProductTarget> valid = candidates.stream().filter(row -> !row.invalid()).toList();
        if (valid.size() > 1) {
            throw new ServiceException(InqErrorCode.E92106);
        }
        return valid.isEmpty() ? candidates.stream().max(Comparator.comparing(InqMergeProductTarget::id)).orElse(null) : valid.get(0);
    }

    private List<InqMergeProductTarget> productCandidates(Long pdId, InqMergePlan plan) {
        List<InqMergeProductTarget> candidates = new ArrayList<>();
        plan.getProducts().values().stream().filter(row -> Objects.equals(row.getPdId(), pdId)).forEach(row -> candidates.add(
                new InqMergeProductTarget(row.getInquiryProductId(), PdSpuSkuEnum.SPU.getType(), pdId, Objects.equals(row.getIsQuoted(),
                        BizInquiryProductQuotationStatusEnum.INVALID.getValue()))));
        plan.getRecommendations().values().stream().filter(row -> Objects.equals(row.getPdId(), pdId)).forEach(row -> {
            InqSaleInquiryProductSpu parent = plan.getProducts().get(row.getInquiryProductId());
            if (parent == null) {
                throw new ServiceException(InqErrorCode.E92097);
            }
            candidates.add(new InqMergeProductTarget(row.getId(), PdSpuSkuEnum.SKU.getType(), pdId,
                    Objects.equals(row.getIsQuoted(), BizInquiryProductQuotationStatusEnum.INVALID.getValue())
                            || Objects.equals(parent.getIsQuoted(), BizInquiryProductQuotationStatusEnum.INVALID.getValue())));
        });
        return candidates;
    }

    private boolean hasMultipleValidProductTargets(List<InqMergeProductTarget> candidates) {
        return candidates.stream().filter(row -> !row.invalid()).limit(2).count() > 1;
    }

    private InqMergeProductTarget addProduct(InqSaleInquiryProductSpu source, InqPurInquirySheet target, InqMergePlan plan) {
        InqSaleInquiryProductSpu row = copy(source, InqSaleInquiryProductSpu.class);
        row.setInquiryProductId(-source.getInquiryProductId());
        row.setPurInquiryId(target.getInquiryId());
        row.setSaleInquiryId(target.getSourceOrderId());
        row.setIsQuoted(BizInquiryProductQuotationStatusEnum.NO_QUOTATION.getValue());
        // 手动单迁入后不代表销售已询价，保留未询价状态供后续销售跟进。
        row.setIsInquired(false);
        row.setSaleIntervened(YesNoEnum.NO.getValue());
        row.setCreateTime(null);
        plan.getProducts().put(row.getInquiryProductId(), row);
        return new InqMergeProductTarget(row.getInquiryProductId(), PdSpuSkuEnum.SPU.getType(), row.getPdId(), false);
    }

    private void markMerged(InqMergeProductTarget matched, InqPurInquirySheet target, InqMergePlan plan) {
        if (Objects.equals(matched.type(), PdSpuSkuEnum.SPU.getType())) {
            InqSaleInquiryProductSpu row = plan.getProducts().get(matched.id());
            row.setMergeFlag(YesNoEnum.YES.getValue());
            // 销售已有未询价卡保持原状态；仅将尚未挂到销售询价单的目标卡补为销售已询价。
            if (Objects.equals(target.getSource(), InqPurInquirySourceEnum.SALES_GENERATED.getValue())
                    && !Objects.equals(row.getSaleInquiryId(), target.getSourceOrderId())) {
                row.setSaleInquiryId(target.getSourceOrderId());
            }
            row.setPurInquiryId(target.getInquiryId());
        } else {
            plan.getRecommendations().get(matched.id()).setMergeFlag(YesNoEnum.YES.getValue());
            if (Objects.equals(target.getSource(), InqPurInquirySourceEnum.SALES_GENERATED.getValue())) {
                InqPurInquiryProductSpuRecommend recommendation = plan.getRecommendations().get(matched.id());
                InqSaleInquiryProductSpu parent = plan.getProducts().get(recommendation.getInquiryProductId());
                if (parent != null && !Objects.equals(parent.getSaleInquiryId(), target.getSourceOrderId())) {
                    parent.setSaleInquiryId(target.getSourceOrderId());
                    parent.setPurInquiryId(target.getInquiryId());
                }
            }
        }
    }

    private void mergeQuotation(InqPurInquiryProductQuotation source, InqMergeProductTarget product,
                                InqPurInquirySheet sourceHead, InqPurInquirySheet targetHead, InqMergePlan plan, Map<Long, String> weights) {
        List<InqPurInquiryProductQuotation> sameProduct = plan.getQuotations().values().stream()
                .filter(row -> Objects.equals(row.getPdInfoId(), product.id()) && Objects.equals(row.getSpuPdType(), product.type())).toList();
        Map<Long, String> beforeRows = sameProduct.stream()
                .filter(row -> Objects.equals(row.getSupplierId(), source.getSupplierId()))
                .collect(Collectors.toMap(InqPurInquiryProductQuotation::getId,
                        row -> InqInquiryRequestCodec.canonical(JSON.toJSON(row))));
        Map<Long, String> beforePublishedFields = sameProduct.stream()
                .filter(row -> Objects.equals(row.getSupplierId(), source.getSupplierId()))
                .collect(Collectors.toMap(InqPurInquiryProductQuotation::getId, this::publishedFields));
        Predicate<InqPurInquiryProductQuotation> match = row -> completeKey(source)
                && Objects.equals(row.getSupplierId(), source.getSupplierId()) && sameNumber(row.getPdNumber(), source.getPdNumber())
                && Objects.equals(weights.get(row.getId()), weights.get(source.getId()));
        List<InqPurInquiryProductQuotation> matches = sameProduct.stream()
                .filter(row -> (product.invalid() || !Objects.equals(row.getIsQuoted(),
                        BizInquiryProductQuotationStatusEnum.INVALID.getValue())) && match.test(row)).toList();
        if (matches.size() > 1) {
            throw new ServiceException(InqErrorCode.E92097);
        }
        InqMergeActionEnum action;
        Long targetQuotationId;
        if (matches.isEmpty()) {
            InqPurInquiryProductQuotation added = newQuotation(source, product, sourceHead, targetHead);
            if (JHLongUtil.isNotNullOrZero(source.getSupplierId())) {
                if (added.getQuotationValidity() == null) {
                    sameProduct.stream().filter(row -> Objects.equals(row.getSupplierId(), source.getSupplierId()))
                            .map(InqPurInquiryProductQuotation::getQuotationValidity).filter(Objects::nonNull)
                            .findFirst().ifPresent(added::setQuotationValidity);
                }
                if (!nonblank(added.getFactoryProductNo())) {
                    sameProduct.stream().filter(row -> Objects.equals(row.getSupplierId(), source.getSupplierId()))
                            .map(InqPurInquiryProductQuotation::getFactoryProductNo).filter(this::nonblank)
                            .findFirst().ifPresent(added::setFactoryProductNo);
                }
            }
            plan.getQuotations().put(added.getId(), added);
            weights.put(added.getId(), weights.get(source.getId()));
            targetQuotationId = added.getId();
            action = InqMergeActionEnum.ADD;
        } else {
            InqPurInquiryProductQuotation row = matches.get(0);
            String before = publishedFields(row);
            String old = InqInquiryRequestCodec.canonical(JSON.toJSON(row));
            // 正常和失效产品统一三项锚定覆盖；不改目标报价人及失效状态。
            cover(row, source);
            targetQuotationId = row.getId();
            action = old.equals(InqInquiryRequestCodec.canonical(JSON.toJSON(row)))
                    ? InqMergeActionEnum.UNCHANGED : InqMergeActionEnum.OVERWRITE;
            if (!product.invalid() && Objects.equals(row.getIsQuoted(), BizInquiryProductQuotationStatusEnum.QUOTED.getValue())
                    && !before.equals(publishedFields(row))) {
                plan.getPublishedQuotationIds().add(row.getId());
            }
        }
        syncSupplierQuotationFields(source, product, plan, beforeRows, beforePublishedFields);
        plan.getQuotationMappings().put(source.getId(), targetQuotationId);
        plan.getQuotationActions().put(source.getId(), action);
    }

    private void syncSupplierQuotationFields(InqPurInquiryProductQuotation source, InqMergeProductTarget product,
                                             InqMergePlan plan, Map<Long, String> beforeRows,
                                             Map<Long, String> beforePublishedFields) {
        if (!JHLongUtil.isNotNullOrZero(source.getSupplierId())) {
            return;
        }
        for (InqPurInquiryProductQuotation row : plan.getQuotations().values()) {
            if (!Objects.equals(row.getPdInfoId(), product.id()) || !Objects.equals(row.getSpuPdType(), product.type())
                    || !Objects.equals(row.getSupplierId(), source.getSupplierId())) {
                continue;
            }
            // 同供货商的不同数量报价共用非空有效期和工厂货号；来源为空时不清理目标原值。
            if (source.getQuotationValidity() != null) {
                row.setQuotationValidity(source.getQuotationValidity());
            }
            if (nonblank(source.getFactoryProductNo())) {
                row.setFactoryProductNo(source.getFactoryProductNo());
            }
            // 本批新建报价使用负数临时 ID，只更新最终新增态，不重复登记为既有行更新。
            if (row.getId() < 0) {
                continue;
            }
            String before = beforeRows.get(row.getId());
            if (before == null || before.equals(InqInquiryRequestCodec.canonical(JSON.toJSON(row)))) {
                continue;
            }
            plan.getChangedQuotationIds().add(row.getId());
            String publishedBefore = beforePublishedFields.get(row.getId());
            if (!product.invalid() && Objects.equals(row.getIsQuoted(), BizInquiryProductQuotationStatusEnum.QUOTED.getValue())
                    && !Objects.equals(publishedBefore, publishedFields(row))) {
                plan.getPublishedQuotationIds().add(row.getId());
            }
        }
    }

    private InqPurInquiryProductQuotation newQuotation(InqPurInquiryProductQuotation source, InqMergeProductTarget product,
                                                       InqPurInquirySheet sourceHead, InqPurInquirySheet targetHead) {
        InqPurInquiryProductQuotation row = copy(source, InqPurInquiryProductQuotation.class);
        row.setId(-source.getId());
        row.setInquiryId(targetHead.getInquiryId());
        row.setPdInfoId(product.id());
        row.setSpuPdType(product.type());
        row.setIsQuoted(product.invalid() ? BizInquiryProductQuotationStatusEnum.INVALID.getValue()
                : BizInquiryProductQuotationStatusEnum.NO_QUOTATION.getValue());
        row.setIsRecommendQuotation(false);
        row.setUnitPrice(null);
        row.setPurchaseQuoterId(Objects.equals(targetHead.getSource(), InqPurInquirySourceEnum.SALES_GENERATED.getValue())
                ? sourceHead.getPreparedBy() : null);
        row.setPurchaseQuoterName(Objects.equals(targetHead.getSource(), InqPurInquirySourceEnum.SALES_GENERATED.getValue())
                ? sourceHead.getPreparedName() : null);
        // 不同数量、单位可有不同优惠期限及货号，追加保留来源本行值。
        row.setPurchaseRemark(appendRemark(null, source.getPurchaseRemark()));
        calculateMargin(row);
        return row;
    }

    private void cover(InqPurInquiryProductQuotation target, InqPurInquiryProductQuotation source) {
        if (source.getPurchaseGuidancePrice() != null) {
            target.setPurchaseGuidancePrice(source.getPurchaseGuidancePrice());
        }
        if (source.getSaleGuidancePrice() != null) {
            target.setSaleGuidancePrice(source.getSaleGuidancePrice());
        }
        if (source.getDeliveryCycle() != null) {
            target.setDeliveryCycle(source.getDeliveryCycle());
        }
        calculateMargin(target);
        // 有效期和工厂货号由同供货商的多条数量报价共用，统一在合并后同步。
        target.setPurchaseRemark(appendRemark(target.getPurchaseRemark(), source.getPurchaseRemark()));
    }

    /**
     * 统一候选和执行的空卡判断，报价或文件也是有效资料。
     *
     * @param row  当前普通卡
     * @param data 当前来源处理前已叠加的单据快照
     * @return 是否没有任何可迁移资料
     */
    public boolean emptyProduct(InqSaleInquiryProductSpu row, InqInquirySnapshot data) {
        if (JHLongUtil.isNotNullOrZero(row.getPdId()) || nonblank(row.getPdCnName()) || nonblank(row.getPdCnModel())
                || nonblank(row.getSpecsCnName()) || nonblank(row.getSaleRemark())) {
            return false;
        }
        if (data.getFiles().values().stream().anyMatch(file -> !Objects.equals(file.getObjType(),
                FileObjTypeEnum.PURCHASE_INQUIRY_PRODUCT_SKU_ATTACHMENT.getObjType())
                && Objects.equals(file.getObjId(), row.getInquiryProductId()))) {
            return false;
        }
        return data.getQuotations().values().stream().filter(quote -> Objects.equals(quote.getPdInfoId(), row.getInquiryProductId())
                && Objects.equals(quote.getSpuPdType(), PdSpuSkuEnum.SPU.getType()))
                .noneMatch(quote -> hasQuotationData(quote, data));
    }

    private boolean hasQuotationData(InqPurInquiryProductQuotation quote, InqInquirySnapshot data) {
        return completeKey(quote) || quote.getPdNumber() != null || quote.getSupplierId() != null || quote.getSkuPdId() != null
                || quote.getSaleGuidancePrice() != null || quote.getPurchaseGuidancePrice() != null || quote.getDeliveryCycle() != null
                || quote.getQuotationValidity() != null || nonblank(quote.getMeterUnitName()) || nonblank(quote.getFactoryProductNo())
                || nonblank(quote.getPurchaseRemark())
                || data.getFiles().values().stream().anyMatch(file -> Objects.equals(file.getObjType(),
                FileObjTypeEnum.PURCHASE_INQUIRY_PRODUCT_SKU_ATTACHMENT.getObjType())
                && Objects.equals(file.getObjId(), quote.getId()));
    }

    private void addProductMapping(InqMergePlan plan, Long sourceId, InqMergeProductTarget target, InqMergeActionEnum action) {
        plan.getProductMappings().put(sourceId, target);
        plan.getProductActions().put(sourceId, action);
    }

    private void summarize(InqMergePlan plan) {
        plan.getSummary().setAddedProductCount(count(plan.getProductActions(), InqMergeActionEnum.ADD));
        plan.getSummary().setMatchedProductCount(count(plan.getProductActions(), InqMergeActionEnum.OVERWRITE)
                + count(plan.getProductActions(), InqMergeActionEnum.UNCHANGED));
        plan.getSummary().setSkippedEmptyCount(count(plan.getProductActions(), InqMergeActionEnum.SKIP_EMPTY));
        plan.getSummary().setAddedQuotationCount(count(plan.getQuotationActions(), InqMergeActionEnum.ADD));
        plan.getSummary().setOverwrittenQuotationCount(count(plan.getQuotationActions(), InqMergeActionEnum.OVERWRITE));
        plan.getSummary().setDeduplicatedQuotationCount(count(plan.getQuotationActions(), InqMergeActionEnum.UNCHANGED));
        plan.getSummary().setChangedPublishedQuotationCount(plan.getPublishedQuotationIds().size());
    }

    private int count(Map<Long, InqMergeActionEnum> actions, InqMergeActionEnum expected) {
        return (int) actions.values().stream().filter(action -> action == expected).count();
    }

    private boolean completeKey(InqPurInquiryProductQuotation row) {
        return JHLongUtil.isNotNullOrZero(row.getSupplierId()) && row.getPdNumber() != null && nonblank(row.getMeterUnitName());
    }

    private boolean sameNumber(BigDecimal first, BigDecimal second) {
        return first == null ? second == null : second != null && first.compareTo(second) == 0;
    }

    private boolean nonblank(String value) {
        return value != null && !value.isBlank();
    }

    private void calculateMargin(InqPurInquiryProductQuotation row) {
        row.setGrossMargin(row.getSaleGuidancePrice() == null || row.getSaleGuidancePrice().signum() == 0 ? null
                : AmountUtil.grossMarginCalculation(row.getSaleGuidancePrice(), row.getPurchaseGuidancePrice()));
    }

    private String publishedFields(InqPurInquiryProductQuotation row) {
        // 用公开报价字段快照判定改价通知；备注本身不制造价格变化通知。
        return InqInquiryRequestCodec.canonical(Arrays.asList(row.getSaleGuidancePrice(), row.getPurchaseGuidancePrice(),
                row.getDeliveryCycle(), row.getQuotationValidity(), row.getFactoryProductNo()));
    }

    private String appendRemark(String target, String source) {
        String original = target == null ? "" : target.replace("\r\n", "\n").replace('\r', '\n').trim();
        Set<String> paragraphs = new LinkedHashSet<>();
        if (!original.isBlank()) {
            paragraphs.addAll(List.of(original.split("\n---\n", -1)));
        }
        if (source != null) {
            String incoming = source.replace("\r\n", "\n").replace('\r', '\n').trim();
            if (!incoming.isBlank()) {
                paragraphs.addAll(List.of(incoming.split("\n---\n", -1)));
            }
        }
        String result = String.join("\n---\n", paragraphs);
        if (result.codePointCount(0, result.length()) > 16000 || result.getBytes(StandardCharsets.UTF_8).length > 65535) {
            throw new ServiceException(InqErrorCode.E92096);
        }
        return result.isEmpty() ? null : result;
    }

    private <T> T copy(T source, Class<T> type) {
        return JSON.parseObject(JSON.toJSONString(source), type);
    }
}
