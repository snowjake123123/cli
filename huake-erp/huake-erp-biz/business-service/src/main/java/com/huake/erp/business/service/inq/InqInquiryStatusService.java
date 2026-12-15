package com.huake.erp.business.service.inq;

import com.alibaba.fastjson2.JSON;
import com.huake.erp.business.dao.inq.InqInquiryDataMapper;
import com.huake.erp.business.entity.inq.InqPurInquiryProductQuotation;
import com.huake.erp.business.entity.inq.InqPurInquiryProductSpuRecommend;
import com.huake.erp.business.entity.inq.InqPurInquirySheet;
import com.huake.erp.business.entity.inq.InqSaleInquiryProductSpu;
import com.huake.erp.business.enums.InqPurInquirySourceEnum;
import com.huake.erp.business.enums.sale.BizInquiryProductQuotationStatusEnum;
import com.huake.erp.business.enums.sale.BizInquiryQuotationStatusEnum;
import com.huake.erp.business.service.inq.model.InqInquirySnapshot;
import com.huake.erp.product.enums.PdSpuSkuEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 先推荐、再母卡、最后双头统计的统一重算，失效资料永不复活。
 *
 * @author kimi0614
 * @since 2026-10-22
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InqInquiryStatusService {

    private final InqInquiryDataMapper dataMapper;

    /**
     * 依有效已发布报价重算，来源手动新增单资料和未询价卡不凭合并提前进入进度。
     *
     * @param head            已锁采购头
     * @param products        本单全部普通卡最终态
     * @param recommendations 本单全部推荐卡最终态
     * @param quotations      本单全部报价最终态
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void recalculate(InqPurInquirySheet head, Collection<InqSaleInquiryProductSpu> products,
                            Collection<InqPurInquiryProductSpuRecommend> recommendations,
                            Collection<InqPurInquiryProductQuotation> quotations) {
        calculate(head, products, recommendations, quotations);
        if (!recommendations.isEmpty()) {
            dataMapper.updateRecommendations(recommendations);
        }
        if (!products.isEmpty()) {
            dataMapper.updateProducts(products);
        }
        dataMapper.updatePurchaseStatistics(head);
        if (Objects.equals(head.getSource(), InqPurInquirySourceEnum.SALES_GENERATED.getValue())) {
            dataMapper.updateSaleStatistics(head);
        }
    }

    /**
     * 旧入口提交前批量修正最终统计，只回写实际发生变化的产品、推荐和双头。
     *
     * @param before 原业务快照
     * @param after  最终业务快照
     * @param heads  当前存续采购头
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void recalculateChanged(InqInquirySnapshot before, InqInquirySnapshot after, Collection<InqPurInquirySheet> heads) {
        List<InqPurInquirySheet> changedHeads = new ArrayList<>();
        for (InqPurInquirySheet head : heads) {
            if (!Objects.equals(head.getSource(), InqPurInquirySourceEnum.SALES_GENERATED.getValue())) {
                continue;
            }
            String original = InqInquiryRequestCodec.canonical(JSON.toJSON(head));
            List<InqSaleInquiryProductSpu> products = after.getProducts().values().stream()
                    .filter(row -> Objects.equals(row.getPurInquiryId(), head.getInquiryId())).toList();
            List<InqPurInquiryProductSpuRecommend> recommendations = after.getRecommendations().values().stream()
                    .filter(row -> Objects.equals(row.getInquiryId(), head.getInquiryId())).toList();
            List<InqPurInquiryProductQuotation> quotations = after.getQuotations().values().stream()
                    .filter(row -> Objects.equals(row.getInquiryId(), head.getInquiryId())).toList();
            calculate(head, products, recommendations, quotations);
            if (!original.equals(InqInquiryRequestCodec.canonical(JSON.toJSON(head)))) {
                changedHeads.add(head);
            }
        }
        List<InqSaleInquiryProductSpu> changedProducts = after.getProducts().values().stream().filter(row -> {
            InqSaleInquiryProductSpu old = before.getProducts().get(row.getInquiryProductId());
            return old == null || !Objects.equals(old.getIsQuoted(), row.getIsQuoted());
        }).toList();
        List<InqPurInquiryProductSpuRecommend> changedRecommendations = after.getRecommendations().values().stream().filter(row -> {
            InqPurInquiryProductSpuRecommend old = before.getRecommendations().get(row.getId());
            return old == null || !Objects.equals(old.getIsQuoted(), row.getIsQuoted());
        }).toList();
        if (!changedProducts.isEmpty()) {
            dataMapper.updateProducts(changedProducts);
        }
        if (!changedRecommendations.isEmpty()) {
            dataMapper.updateRecommendations(changedRecommendations);
        }
        if (!changedHeads.isEmpty()) {
            dataMapper.updatePurchaseStatisticsBatch(changedHeads);
            dataMapper.updateSaleStatisticsBatch(changedHeads);
        }
    }

    private void calculate(InqPurInquirySheet head, Collection<InqSaleInquiryProductSpu> products,
                           Collection<InqPurInquiryProductSpuRecommend> recommendations,
                           Collection<InqPurInquiryProductQuotation> quotations) {
        // 1. 有效推荐报价先归到母卡；不能沿旧逻辑因母卡未报价而提前返回。
        Set<Long> quotedProducts = new HashSet<>();
        Set<Long> quotedRecommendations = new HashSet<>();
        Set<Long> invalidProducts = new HashSet<>();
        products.stream().filter(row -> Objects.equals(row.getIsQuoted(), BizInquiryProductQuotationStatusEnum.INVALID.getValue()))
                .forEach(row -> invalidProducts.add(row.getInquiryProductId()));
        quotations.stream().filter(row -> Objects.equals(row.getIsQuoted(), BizInquiryProductQuotationStatusEnum.QUOTED.getValue())).forEach(row -> {
            if (Objects.equals(row.getSpuPdType(), PdSpuSkuEnum.SPU.getType())) {
                quotedProducts.add(row.getPdInfoId());
            } else {
                quotedRecommendations.add(row.getPdInfoId());
            }
        });
        for (InqPurInquiryProductSpuRecommend row : recommendations) {
            if (Objects.equals(row.getIsQuoted(), BizInquiryProductQuotationStatusEnum.INVALID.getValue())
                    || invalidProducts.contains(row.getInquiryProductId())) {
                continue;
            }
            row.setIsQuoted(quotedRecommendations.contains(row.getId())
                    ? BizInquiryProductQuotationStatusEnum.QUOTED.getValue()
                    : BizInquiryProductQuotationStatusEnum.NO_QUOTATION.getValue());
            if (Objects.equals(row.getIsQuoted(), BizInquiryProductQuotationStatusEnum.QUOTED.getValue())) {
                quotedProducts.add(row.getInquiryProductId());
            }
        }
        for (InqSaleInquiryProductSpu row : products) {
            if (!Objects.equals(row.getIsQuoted(), BizInquiryProductQuotationStatusEnum.INVALID.getValue())) {
                row.setIsQuoted(Objects.equals(head.getSource(), InqPurInquirySourceEnum.MANUAL.getValue())
                        ? BizInquiryProductQuotationStatusEnum.NO_QUOTATION.getValue()
                        : (quotedProducts.contains(row.getInquiryProductId())
                        ? BizInquiryProductQuotationStatusEnum.QUOTED.getValue()
                        : BizInquiryProductQuotationStatusEnum.NO_QUOTATION.getValue()));
            }
        }
        // 2. 仅计算最终态，调用方统一批量持久化。
        long total = products.stream().filter(row -> !Objects.equals(row.getIsQuoted(), BizInquiryProductQuotationStatusEnum.INVALID.getValue())
                && (Objects.equals(head.getSource(), InqPurInquirySourceEnum.MANUAL.getValue()) || Boolean.TRUE.equals(row.getIsInquired()))).count();
        long quoted = products.stream().filter(row -> Objects.equals(row.getIsQuoted(),
                BizInquiryProductQuotationStatusEnum.QUOTED.getValue()) && Boolean.TRUE.equals(row.getIsInquired())).count();
        head.setTotalProductCount((int) total);
        head.setQuotedProductCount((int) quoted);
        head.setQuotationStatus(Objects.equals(head.getSource(), InqPurInquirySourceEnum.MANUAL.getValue())
                ? BizInquiryQuotationStatusEnum.EMPTY.getValue()
                : (quoted == 0 ? BizInquiryQuotationStatusEnum.NO_QUOTATION.getValue()
                : (quoted == total ? BizInquiryQuotationStatusEnum.ALL_QUOTATION.getValue()
                : BizInquiryQuotationStatusEnum.PARTIAL_QUOTATION.getValue())));
        log.debug("询价状态重算，inquiryId={}，total={}，quoted={}", head.getInquiryId(), total, quoted);
    }
}
