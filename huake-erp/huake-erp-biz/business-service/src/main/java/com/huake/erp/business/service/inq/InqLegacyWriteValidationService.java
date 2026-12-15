package com.huake.erp.business.service.inq;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.business.dao.inq.InqInquiryDataMapper;
import com.huake.erp.business.dao.inq.InqInquiryWriteMapper;
import com.huake.erp.business.entity.inq.InqPurInquiryProductQuotation;
import com.huake.erp.business.entity.inq.InqPurInquiryProductSpuRecommend;
import com.huake.erp.business.entity.inq.InqPurInquirySheet;
import com.huake.erp.business.entity.inq.InqSaleInquiryProductSpu;
import com.huake.erp.business.enums.InqPurInquirySourceEnum;
import com.huake.erp.business.enums.sale.BizInquiryProductQuotationStatusEnum;
import com.huake.erp.business.service.inq.annotation.InqAggregateWrite;
import com.huake.erp.business.service.inq.model.InqInquirySnapshot;
import com.huake.erp.business.service.inq.model.InqInquiryWriteContext;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.YesNoEnum;
import com.huake.erp.model.base.msg.InqErrorCode;
import com.huake.erp.product.enums.PdSpuSkuEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 旧入口统一最终态保护：不清空已发布价格、不覆盖他人报价，销售按报价成果决定保留。
 *
 * @author kimi0614
 * @since 2026-10-22
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InqLegacyWriteValidationService {

    private final InqInquiryDataMapper dataMapper;
    private final InqInquiryWriteMapper writeMapper;
    private final InqPurInquirySheetPermissionQueryService accessService;
    private final InqInquiryStatusService statusService;
    private final InqQuotationHistoryService historyService;

    /**
     * 同一外层事务比较实际最终态，不用请求是否包含字段推断已经发生变更。
     *
     * @param write       已锁上下文
     * @param before      原聚合快照
     * @param after       最终聚合快照
     * @param declaration 入口权限语义
     */
    public void validateAndMark(InqInquiryWriteContext write, InqInquirySnapshot before, InqInquirySnapshot after,
                                InqAggregateWrite declaration) {
        requireProductScopes(write, before, after);
        if (write.getPurchaseHeads().isEmpty()) {
            return;
        }
        // 1. 在原业务事务提交前统一补齐价格、归属、成果及三项最终态校验。
        Map<Long, InqPurInquirySheet> heads = writeMapper.findPurchaseHeads(write.getPurchaseHeads().keySet()).stream()
                .collect(Collectors.toMap(InqPurInquirySheet::getInquiryId, Function.identity()));
        requireQuotations(before, after, declaration);
        Set<Long> removableProducts = salesRemovableProducts(before, declaration);
        // 手动单无正式报价成果，允许换产品及删除；销售生成单仍保留合并卡成果保护。
        Set<Long> protectedHeads = heads.values().stream()
                .filter(head -> !Objects.equals(head.getSource(), InqPurInquirySourceEnum.MANUAL.getValue()))
                .map(InqPurInquirySheet::getInquiryId).collect(Collectors.toSet());
        requireProducts(before, after, protectedHeads, removableProducts, declaration);
        requireRecommendations(before, after, heads.keySet(), removableProducts, declaration);
        requireNewQuotations(before, after, heads, declaration);
        validateDuplicateKeys(before, after);
        if (declaration.salesAction() || !write.getSalesFileProductIds().isEmpty()) {
            markSalesIntervention(before, after, declaration.salesAction() ? null : write.getSalesFileProductIds());
        }
        statusService.recalculateChanged(before, after, heads.values());
        savePublishedChanges(before, after);
        // 2. 每个实际变化且存续的采购头仅由外层收尾一次。
        for (InqPurInquirySheet original : write.getPurchaseHeads().values()) {
            InqPurInquirySheet current = heads.get(original.getInquiryId());
            if (current == null) {
                write.getDeletedInquiryIds().add(original.getInquiryId());
                continue;
            }
            requireHeadIdentity(original, current, declaration.allowPreparedByChange());
            if (!canonical(original).equals(canonical(current))
                    || !subset(original, before).equals(subset(current, after))) {
                write.getChangedInquiryIds().add(original.getInquiryId());
            }
        }
    }

    /**
     * 保持旧接口的原始响应结构。
     *
     * @param result 旧接口结果
     * @param write  已完成写入上下文
     * @return 原接口响应
     */
    public Object response(Object result, InqInquiryWriteContext write) {
        return result;
    }

    /**
     * 包含尚未发询价的销售新卡；任何服务器归属不能来自客户端实体字段。
     */
    private void requireProductScopes(InqInquiryWriteContext write, InqInquirySnapshot before, InqInquirySnapshot after) {
        var actor = SecurityUtil.getSimpleUser();
        for (InqSaleInquiryProductSpu product : after.getProducts().values()) {
            if (!Objects.equals(actor.getOrgId(), product.getOrgId()) || !Objects.equals(actor.getTenantId(), product.getTenantId())
                    || (JHLongUtil.isNotNullOrZero(product.getPurInquiryId())
                    && !write.getPurchaseHeads().containsKey(product.getPurInquiryId()))
                    || (JHLongUtil.isNotNullOrZero(product.getSaleInquiryId())
                    && !write.getSaleHeads().containsKey(product.getSaleInquiryId()))) {
                throw new ServiceException(InqErrorCode.E92098);
            }
            if (!before.getProducts().containsKey(product.getInquiryProductId())
                    && (Objects.equals(product.getMergeFlag(), YesNoEnum.YES.getValue())
                    || Objects.equals(product.getSaleIntervened(), YesNoEnum.YES.getValue()))) {
                throw new ServiceException(InqErrorCode.E92098);
            }
        }
        for (InqPurInquiryProductSpuRecommend recommendation : after.getRecommendations().values()) {
            InqSaleInquiryProductSpu parent = after.getProducts().get(recommendation.getInquiryProductId());
            if (parent == null || !write.getPurchaseHeads().containsKey(recommendation.getInquiryId())
                    || !Objects.equals(parent.getPurInquiryId(), recommendation.getInquiryId())
                    || !Objects.equals(actor.getOrgId(), recommendation.getOrgId())
                    || !Objects.equals(actor.getTenantId(), recommendation.getTenantId())
                    || (!before.getRecommendations().containsKey(recommendation.getId())
                    && Objects.equals(recommendation.getMergeFlag(), YesNoEnum.YES.getValue()))) {
                throw new ServiceException(InqErrorCode.E92098);
            }
        }
    }

    private void requireQuotations(InqInquirySnapshot before, InqInquirySnapshot after, InqAggregateWrite declaration) {
        Set<Long> allowed = accessService.currentUserIds();
        boolean manager = SecurityUtil.getUser().isOrgGeneralManager();
        for (InqPurInquiryProductQuotation original : before.getQuotations().values()) {
            InqPurInquiryProductQuotation current = after.getQuotations().get(original.getId());
            if (current == null) {
                if (before.getAdoptedQuotationIds().contains(original.getId()) || !declaration.allowQuotationDelete()) {
                    throw new ServiceException(InqErrorCode.E92095);
                }
            } else if (!Objects.equals(original.getInquiryId(), current.getInquiryId())
                    || !Objects.equals(original.getPdInfoId(), current.getPdInfoId()) || !Objects.equals(original.getSpuPdType(), current.getSpuPdType())
                    || !Objects.equals(original.getTenantId(), current.getTenantId()) || !Objects.equals(original.getOrgId(), current.getOrgId())) {
                throw new ServiceException(InqErrorCode.E92098);
            } else if (JHLongUtil.isNotNullOrZero(original.getPurchaseQuoterId())
                    && (!Objects.equals(original.getPurchaseQuoterId(), current.getPurchaseQuoterId())
                    || !Objects.equals(original.getPurchaseQuoterName(), current.getPurchaseQuoterName()))) {
                throw new ServiceException(InqErrorCode.E92098);
            } else if (!JHLongUtil.isNotNullOrZero(original.getPurchaseQuoterId())
                    && JHLongUtil.isNotNullOrZero(current.getPurchaseQuoterId())
                    && !Objects.equals(current.getPurchaseQuoterId(), SecurityUtil.getSimpleUser().getUserId())) {
                throw new ServiceException(InqErrorCode.E92098);
            } else if (Objects.equals(original.getIsQuoted(), BizInquiryProductQuotationStatusEnum.QUOTED.getValue())
                    && ((original.getSaleGuidancePrice() != null && current.getSaleGuidancePrice() == null)
                    || (original.getPurchaseGuidancePrice() != null && current.getPurchaseGuidancePrice() == null))) {
                throw new ServiceException(InqErrorCode.E92098);
            }
            if (!declaration.salesAction() && !declaration.systemAction() && !manager
                    && JHLongUtil.isNotNullOrZero(original.getPurchaseQuoterId()) && !allowed.contains(original.getPurchaseQuoterId())
                    && !canonical(original).equals(canonical(current))) {
                throw new ServiceException(InqErrorCode.E92015);
            }
        }
    }

    private void requireProducts(InqInquirySnapshot before, InqInquirySnapshot after, Set<Long> remainingHeads,
                                 Set<Long> removableProducts, InqAggregateWrite declaration) {
        for (InqSaleInquiryProductSpu original : before.getProducts().values()) {
            InqSaleInquiryProductSpu current = after.getProducts().get(original.getInquiryProductId());
            boolean archivingMergedProduct = declaration.allowInquiryCardArchive()
                    && isFirstArchiveLink(original, current);
            if (Objects.equals(original.getMergeFlag(), YesNoEnum.YES.getValue()) && remainingHeads.contains(original.getPurInquiryId())
                    && (current == null || !Objects.equals(current.getMergeFlag(), YesNoEnum.YES.getValue())
                    || !Objects.equals(current.getPdId(), original.getPdId())) && !archivingMergedProduct
                    && !(current == null && removableProducts.contains(original.getInquiryProductId()))) {
                throw new ServiceException(InqErrorCode.E92095);
            }
            if (current != null && (!Objects.equals(original.getSaleInquiryId(), current.getSaleInquiryId())
                    || (JHLongUtil.isNotNullOrZero(original.getPurInquiryId())
                    && !Objects.equals(original.getPurInquiryId(), current.getPurInquiryId()))
                    || !Objects.equals(original.getTenantId(), current.getTenantId())
                    || !Objects.equals(original.getOrgId(), current.getOrgId())
                    || !Objects.equals(Objects.equals(original.getMergeFlag(), YesNoEnum.YES.getValue()),
                    Objects.equals(current.getMergeFlag(), YesNoEnum.YES.getValue()))
                    || (Objects.equals(original.getSaleIntervened(), YesNoEnum.YES.getValue())
                    && !Objects.equals(current.getSaleIntervened(), YesNoEnum.YES.getValue())))) {
                throw new ServiceException(InqErrorCode.E92098);
            }
        }
    }

    private void requireRecommendations(InqInquirySnapshot before, InqInquirySnapshot after, Set<Long> remainingHeads,
                                        Set<Long> removableProducts, InqAggregateWrite declaration) {
        for (InqPurInquiryProductSpuRecommend original : before.getRecommendations().values()) {
            InqPurInquiryProductSpuRecommend current = after.getRecommendations().get(original.getId());
            boolean deletingMergedRecommendation = declaration.allowMergedRecommendationDelete() && current == null;
            boolean archivingMergedRecommendation = declaration.allowInquiryCardArchive()
                    && isFirstArchiveLink(original, current);
            if (Objects.equals(original.getMergeFlag(), YesNoEnum.YES.getValue()) && remainingHeads.contains(original.getInquiryId())
                    && (current == null || !Objects.equals(current.getPdId(), original.getPdId())
                    || !Objects.equals(current.getMergeFlag(), YesNoEnum.YES.getValue()))
                    && !deletingMergedRecommendation
                    && !archivingMergedRecommendation
                    && !(current == null && !after.getProducts().containsKey(original.getInquiryProductId())
                    && removableProducts.contains(original.getInquiryProductId()))) {
                throw new ServiceException(InqErrorCode.E92095);
            }
            if (current != null && (!Objects.equals(original.getInquiryId(), current.getInquiryId())
                    || !Objects.equals(original.getInquiryProductId(), current.getInquiryProductId())
                    || !Objects.equals(original.getOrgId(), current.getOrgId())
                    || !Objects.equals(original.getTenantId(), current.getTenantId())
                    || !Objects.equals(Objects.equals(original.getMergeFlag(), YesNoEnum.YES.getValue()),
                    Objects.equals(current.getMergeFlag(), YesNoEnum.YES.getValue())))) {
                throw new ServiceException(InqErrorCode.E92098);
            }
        }
    }

    private boolean isFirstArchiveLink(InqPurInquiryProductSpuRecommend original,
                                       InqPurInquiryProductSpuRecommend current) {
        return current != null
                && Objects.equals(original.getMergeFlag(), YesNoEnum.YES.getValue())
                && Objects.equals(current.getMergeFlag(), YesNoEnum.YES.getValue())
                && !JHLongUtil.isNotNullOrZero(original.getPdId())
                && JHLongUtil.isNotNullOrZero(current.getPdId())
                && (original.getPdCode() == null || original.getPdCode().isBlank())
                && current.getPdCode() != null && !current.getPdCode().isBlank()
                && Objects.equals(original.getInquiryId(), current.getInquiryId())
                && Objects.equals(original.getInquiryProductId(), current.getInquiryProductId())
                && Objects.equals(original.getIsQuoted(), current.getIsQuoted())
                && Objects.equals(original.getPdCnName(), current.getPdCnName())
                && Objects.equals(original.getPdCnModel(), current.getPdCnModel())
                && Objects.equals(original.getSpecsCnName(), current.getSpecsCnName())
                && Objects.equals(original.getMeterUnitName(), current.getMeterUnitName())
                && Objects.equals(original.getMeterUnitEnName(), current.getMeterUnitEnName())
                && Objects.equals(original.getMeterUnitSymbol(), current.getMeterUnitSymbol())
                && Objects.equals(original.getOrgId(), current.getOrgId())
                && Objects.equals(original.getTenantId(), current.getTenantId());
    }

    private boolean isFirstArchiveLink(InqSaleInquiryProductSpu original, InqSaleInquiryProductSpu current) {
        return current != null
                && Objects.equals(original.getMergeFlag(), YesNoEnum.YES.getValue())
                && Objects.equals(current.getMergeFlag(), YesNoEnum.YES.getValue())
                && !JHLongUtil.isNotNullOrZero(original.getPdId())
                && JHLongUtil.isNotNullOrZero(current.getPdId())
                && (original.getPdCode() == null || original.getPdCode().isBlank())
                && current.getPdCode() != null && !current.getPdCode().isBlank()
                && Objects.equals(original.getSaleInquiryId(), current.getSaleInquiryId())
                && Objects.equals(original.getPurInquiryId(), current.getPurInquiryId())
                && Objects.equals(original.getPdCnName(), current.getPdCnName())
                && Objects.equals(original.getPdCnModel(), current.getPdCnModel())
                && Objects.equals(original.getSpecsCnName(), current.getSpecsCnName())
                && Objects.equals(original.getMeterUnitName(), current.getMeterUnitName())
                && Objects.equals(original.getMeterUnitEnName(), current.getMeterUnitEnName())
                && Objects.equals(original.getMeterUnitSymbol(), current.getMeterUnitSymbol())
                && Objects.equals(original.getSaleRemark(), current.getSaleRemark())
                && Objects.equals(original.getIsQuoted(), current.getIsQuoted())
                && Objects.equals(original.getIsInquired(), current.getIsInquired())
                && Objects.equals(original.getSaleIntervened(), current.getSaleIntervened())
                && Objects.equals(original.getOrgId(), current.getOrgId())
                && Objects.equals(original.getTenantId(), current.getTenantId());
    }

    private Set<Long> salesRemovableProducts(InqInquirySnapshot before, InqAggregateWrite declaration) {
        if (!declaration.salesAction() || !declaration.allowQuotationDelete()) {
            return Set.of();
        }
        // 以写前快照复核删除资格，不能在删除之后查库，也不能仅凭合并标记阻止删除。
        Set<Long> retained = before.getProducts().values().stream()
                .filter(row -> Objects.equals(row.getIsQuoted(), BizInquiryProductQuotationStatusEnum.INVALID.getValue()))
                .map(InqSaleInquiryProductSpu::getInquiryProductId).collect(Collectors.toSet());
        for (InqPurInquiryProductQuotation quote : before.getQuotations().values()) {
            if (!Objects.equals(quote.getIsQuoted(), BizInquiryProductQuotationStatusEnum.QUOTED.getValue())
                    || (quote.getSaleGuidancePrice() == null && quote.getPurchaseGuidancePrice() == null)) {
                continue;
            }
            if (Objects.equals(quote.getSpuPdType(), PdSpuSkuEnum.SPU.getType())) {
                retained.add(quote.getPdInfoId());
            } else if (Objects.equals(quote.getSpuPdType(), PdSpuSkuEnum.SKU.getType())) {
                InqPurInquiryProductSpuRecommend recommendation = before.getRecommendations().get(quote.getPdInfoId());
                if (recommendation != null && Objects.equals(recommendation.getIsQuoted(),
                        BizInquiryProductQuotationStatusEnum.QUOTED.getValue())) {
                    retained.add(recommendation.getInquiryProductId());
                }
            }
        }
        return before.getProducts().keySet().stream().filter(id -> !retained.contains(id)).collect(Collectors.toSet());
    }

    private void requireNewQuotations(InqInquirySnapshot before, InqInquirySnapshot after,
                                      Map<Long, InqPurInquirySheet> heads, InqAggregateWrite declaration) {
        for (InqPurInquiryProductQuotation quote : after.getQuotations().values()) {
            if (before.getQuotations().containsKey(quote.getId())) {
                continue;
            }
            InqPurInquirySheet head = heads.get(quote.getInquiryId());
            InqPurInquiryProductSpuRecommend recommend = Objects.equals(quote.getSpuPdType(), PdSpuSkuEnum.SKU.getType())
                    ? after.getRecommendations().get(quote.getPdInfoId()) : null;
            InqSaleInquiryProductSpu product = after.getProducts().get(recommend == null ? quote.getPdInfoId() : recommend.getInquiryProductId());
            boolean personal = head != null && Objects.equals(head.getSource(), InqPurInquirySourceEnum.MANUAL.getValue())
                    && declaration.allowPersonalReference();
            if (head == null || product == null || !Objects.equals(product.getPurInquiryId(), head.getInquiryId())
                    || !Objects.equals(head.getOrgId(), quote.getOrgId()) || !Objects.equals(head.getTenantId(), quote.getTenantId())
                    || (!Objects.equals(quote.getSpuPdType(), PdSpuSkuEnum.SPU.getType())
                    && !Objects.equals(quote.getSpuPdType(), PdSpuSkuEnum.SKU.getType()))
                    || (Objects.equals(quote.getSpuPdType(), PdSpuSkuEnum.SKU.getType()) && (recommend == null
                    || !Objects.equals(recommend.getInquiryId(), head.getInquiryId())))
                    || (personal && (!Objects.equals(quote.getSpuPdType(), PdSpuSkuEnum.SPU.getType())
                    || !Objects.equals(quote.getIsQuoted(), BizInquiryProductQuotationStatusEnum.NO_QUOTATION.getValue())
                    || JHLongUtil.isNotNullOrZero(quote.getPurchaseQuoterId()) || quote.getUnitPrice() != null))
                    || (!personal && !declaration.salesAction() && !declaration.systemAction()
                    && !Objects.equals(quote.getPurchaseQuoterId(), SecurityUtil.getSimpleUser().getUserId()))) {
                throw new ServiceException(InqErrorCode.E92098);
            }
        }
    }

    private void requireHeadIdentity(InqPurInquirySheet original, InqPurInquirySheet current, boolean allowPreparedByChange) {
        boolean preparedByChanged = !Objects.equals(original.getPreparedBy(), current.getPreparedBy());
        boolean allowedPreparedByChange = allowPreparedByChange
                && Objects.equals(original.getSource(), InqPurInquirySourceEnum.MANUAL.getValue());
        if (!Objects.equals(original.getSource(), current.getSource())
                || !Objects.equals(original.getSourceOrderId(), current.getSourceOrderId())
                || preparedByChanged && !allowedPreparedByChange
                || !Objects.equals(original.getTenantId(), current.getTenantId()) || !Objects.equals(original.getOrgId(), current.getOrgId())) {
            throw new ServiceException(InqErrorCode.E92098);
        }
    }

    private void validateDuplicateKeys(InqInquirySnapshot before, InqInquirySnapshot after) {
        Set<String> affectedGroups = new HashSet<>();
        after.getQuotations().values().stream().filter(row -> !Objects.equals(row.getIsQuoted(),
                        BizInquiryProductQuotationStatusEnum.INVALID.getValue()))
                .filter(row -> !quotationKey(row).equals(quotationKey(before.getQuotations().get(row.getId()))))
                .forEach(row -> affectedGroups.add(row.getSpuPdType() + ":" + row.getPdInfoId()));
        List<InqPurInquiryProductQuotation> rows = after.getQuotations().values().stream().filter(row -> !Objects.equals(row.getIsQuoted(),
                        BizInquiryProductQuotationStatusEnum.INVALID.getValue()))
                .filter(row -> affectedGroups.contains(row.getSpuPdType() + ":" + row.getPdInfoId())).toList();
        if (!rows.isEmpty() && !dataMapper.duplicateFinalQuotations(rows).isEmpty()) {
            throw new ServiceException(InqErrorCode.E92097);
        }
    }

    /**
     * 发布及已发布内容变化各保留一次最终快照，状态失效本身不重复产生历史。
     */
    private void savePublishedChanges(InqInquirySnapshot before, InqInquirySnapshot after) {
        List<InqPurInquiryProductQuotation> changes = after.getQuotations().values().stream()
                .filter(row -> Objects.equals(row.getIsQuoted(), BizInquiryProductQuotationStatusEnum.QUOTED.getValue())).filter(row -> {
                    InqPurInquiryProductQuotation original = before.getQuotations().get(row.getId());
                    return original == null || !Objects.equals(original.getIsQuoted(),
                            BizInquiryProductQuotationStatusEnum.QUOTED.getValue())
                            || !historyFields(original).equals(historyFields(row));
                }).toList();
        historyService.savePublishedChanges(changes);
    }

    private String historyFields(InqPurInquiryProductQuotation row) {
        return canonical(Arrays.asList(row.getSupplierId(), row.getSupplierCode(), row.getSupplierName(), row.getPdNumber(),
                row.getMeterUnitName(), row.getUnitPrice(), row.getSaleGuidancePrice(), row.getPurchaseGuidancePrice(),
                row.getQuotationValidity(), row.getDeliveryCycle(), row.getFactoryProductNo(), row.getPurchaseRemark()));
    }

    private String quotationKey(InqPurInquiryProductQuotation row) {
        return row == null ? "" : canonical(Arrays.asList(row.getPdInfoId(), row.getSpuPdType(), row.getSupplierId(),
                row.getPdNumber(), row.getMeterUnitName()));
    }

    private void markSalesIntervention(InqInquirySnapshot before, InqInquirySnapshot after, Set<Long> fileProductIds) {
        List<InqSaleInquiryProductSpu> changed = new ArrayList<>();
        for (InqSaleInquiryProductSpu product : after.getProducts().values()) {
            if (fileProductIds != null && !fileProductIds.contains(product.getInquiryProductId())) {
                continue;
            }
            InqSaleInquiryProductSpu original = before.getProducts().get(product.getInquiryProductId());
            if (original == null || Objects.equals(product.getSaleIntervened(), YesNoEnum.YES.getValue())) {
                continue;
            }
            Long id = product.getInquiryProductId();
            boolean modified = !canonical(original).equals(canonical(product))
                    || !canonical(before.getDemands().stream().filter(row -> Objects.equals(row.getInquiryProductId(), id)).toList())
                    .equals(canonical(after.getDemands().stream().filter(row -> Objects.equals(row.getInquiryProductId(), id)).toList()))
                    || !canonical(before.getFiles().values().stream().filter(row -> Objects.equals(row.getObjId(), id)).toList())
                    .equals(canonical(after.getFiles().values().stream().filter(row -> Objects.equals(row.getObjId(), id)).toList()))
                    || !canonical(before.getQuotations().values().stream().filter(row -> Objects.equals(row.getPdInfoId(), id)
                    && Objects.equals(row.getSpuPdType(), PdSpuSkuEnum.SPU.getType())).toList()).equals(canonical(after.getQuotations().values().stream()
                    .filter(row -> Objects.equals(row.getPdInfoId(), id)
                            && Objects.equals(row.getSpuPdType(), PdSpuSkuEnum.SPU.getType())).toList()));
            if (modified) {
                product.setSaleIntervened(YesNoEnum.YES.getValue());
                changed.add(product);
            }
        }
        if (!changed.isEmpty()) {
            dataMapper.updateProducts(changed);
        }
    }

    private String subset(InqPurInquirySheet head, InqInquirySnapshot data) {
        JSONObject result = new JSONObject();
        List<InqSaleInquiryProductSpu> products = data.getProducts().values().stream()
                .filter(row -> Objects.equals(row.getPurInquiryId(), head.getInquiryId())
                        || (JHLongUtil.isNotNullOrZero(head.getSourceOrderId())
                        && Objects.equals(row.getSaleInquiryId(), head.getSourceOrderId()))).toList();
        Set<Long> objectIds = products.stream().map(InqSaleInquiryProductSpu::getInquiryProductId).collect(Collectors.toSet());
        data.getRecommendations().values().stream().filter(row -> Objects.equals(row.getInquiryId(), head.getInquiryId()))
                .forEach(row -> objectIds.add(row.getId()));
        data.getQuotations().values().stream().filter(row -> Objects.equals(row.getInquiryId(), head.getInquiryId()))
                .forEach(row -> objectIds.add(row.getId()));
        objectIds.add(head.getInquiryId());
        objectIds.add(head.getSourceOrderId());
        result.put("products", products);
        result.put("quotations", data.getQuotations().values().stream().filter(row -> Objects.equals(row.getInquiryId(), head.getInquiryId())).toList());
        result.put("recommendations", data.getRecommendations().values().stream()
                .filter(row -> Objects.equals(row.getInquiryId(), head.getInquiryId())).toList());
        result.put("files", data.getFiles().values().stream().filter(row -> objectIds.contains(row.getObjId())).toList());
        result.put("demands", data.getDemands().stream().filter(row -> objectIds.contains(row.getInquiryProductId())).toList());
        result.put("adoptions", data.getRelations().stream()
                .filter(row -> objectIds.contains(row.getInquiryProductQuotationId())
                        || (JHLongUtil.isNotNullOrZero(head.getSourceOrderId())
                        && Objects.equals(row.getInquiryId(), head.getSourceOrderId()))).toList());
        return canonical(result);
    }

    private String canonical(Object value) {
        return InqInquiryRequestCodec.canonical(JSON.toJSON(value));
    }
}
