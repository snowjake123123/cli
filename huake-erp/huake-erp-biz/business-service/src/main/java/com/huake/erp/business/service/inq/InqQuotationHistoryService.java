package com.huake.erp.business.service.inq;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.inq.InqQuotationHistoryMapper;
import com.huake.erp.business.dao.inq.InqInquiryDataMapper;
import com.huake.erp.business.dao.inq.InqInquiryWriteMapper;
import com.huake.erp.business.entity.inq.InqPurInquiryProductQuotation;
import com.huake.erp.business.entity.inq.InqPurInquirySheet;
import com.huake.erp.business.entity.inq.InqQuotationHistory;
import com.huake.erp.business.enums.InqPurInquirySourceEnum;
import com.huake.erp.business.enums.sale.BizInquiryProductQuotationStatusEnum;
import com.huake.erp.business.vo.resp.inq.InqQuotationHistoryRespVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.InqErrorCode;
import com.huake.erp.model.base.response.BaseResult;

import java.util.Collection;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;

import org.springframework.stereotype.Service;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 询价单报价历史记录表(InqQuotationHistory)表服务接口
 * <p>
 * 使用说明：
 * 1. 销售端历史报价查询不包含最新一条，使用 {@link #querySaleHistoryList(Long)}
 * 2. 采购端历史报价查询包含最新一条，支持数据隔离，使用 {@link #queryPurHistoryList(Long)}
 * 3. 发布历史由聚合最终态统一批量写入，避免嵌套保存重复记录。
 *
 * @author 杨海生
 * @since 2026-01-10
 */
@Service
@Slf4j
public class InqQuotationHistoryService extends ServiceImpl<InqQuotationHistoryMapper, InqQuotationHistory> {

    @Resource
    private InqInquiryDataMapper inquiryDataMapper;
    @Resource
    private InqInquiryWriteMapper inquiryWriteMapper;
    @Resource
    private InqPurInquirySheetPermissionQueryService accessService;
    @Resource
    private InqSaleInquiryPermissionService salePermissionService;

    /**
     * 批量保存发生变化的已发布报价历史，与报价变更在同一事务提交。
     *
     * @param quotations 发生有意义变化的最终报价
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void savePublishedChanges(Collection<InqPurInquiryProductQuotation> quotations) {
        if (quotations.isEmpty()) {
            return;
        }
        List<InqQuotationHistory> histories = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();
        for (InqPurInquiryProductQuotation quotation : quotations) {
            if (!Objects.equals(quotation.getIsQuoted(), BizInquiryProductQuotationStatusEnum.QUOTED.getValue())
                    || quotation.getSaleGuidancePrice() == null || quotation.getPdNumber() == null) {
                throw new ServiceException(InqErrorCode.E92097);
            }
            InqQuotationHistory history = new InqQuotationHistory();
            // 自定义批量SQL需预生成历史主键，保证每条快照独立关联原报价。
            history.setId(IdWorker.getId());
            history.setInquiryId(quotation.getInquiryId());
            history.setInquiryProductId(quotation.getPdInfoId());
            history.setQuotationId(quotation.getId());
            history.setSupplierId(quotation.getSupplierId());
            history.setSupplierName(quotation.getSupplierName());
            history.setSupplierCode(quotation.getSupplierCode());
            history.setQuantity(quotation.getPdNumber());
            history.setUnitName(quotation.getMeterUnitName());
            history.setUnitPrice(quotation.getUnitPrice());
            history.setSaleGuidePrice(quotation.getSaleGuidancePrice());
            history.setPurchaseGuidePrice(quotation.getPurchaseGuidancePrice());
            if (quotation.getQuotationValidity() != null) {
                history.setValidDate(Instant.ofEpochMilli(quotation.getQuotationValidity().getTime())
                        .atZone(ZoneId.of("Asia/Shanghai")).toLocalDate());
            }
            history.setDeliveryCycle(quotation.getDeliveryCycle());
            history.setRemark(quotation.getPurchaseRemark());
            history.setQuoterId(quotation.getPurchaseQuoterId());
            history.setQuoterName(quotation.getPurchaseQuoterName());
            history.setQuoteTime(now);
            history.setIsLatest(true);
            history.setOrgId(quotation.getOrgId());
            history.setTenantId(quotation.getTenantId());
            history.setCreateTime(now);
            histories.add(history);
        }
        inquiryDataMapper.expireLatestHistory(quotations.stream().map(InqPurInquiryProductQuotation::getId).toList());
        inquiryDataMapper.insertPublishedHistory(histories);
        log.info("询价已发布历史批量生成，count={}", histories.size());
    }

    /**
     * 查询销售端历史报价（不包含最新一条）
     *
     * @param quotationId 报价行ID
     * @return 历史报价列表
     */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public BaseResult<List<InqQuotationHistoryRespVo>> querySaleHistoryList(Long quotationId) {
        requireQuotationAccess(List.of(quotationId), true);
        return BaseResult.ofSuccess(inquiryDataMapper.quotationHistory(quotationId, true, SecurityUtil.getSimpleUser().getOrgId()));
    }

    /**
     * 查询采购端历史报价（包含最新一条，支持数据隔离）
     *
     * @param quotationId 报价行ID
     * @return 历史报价列表
     */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public BaseResult<List<InqQuotationHistoryRespVo>> queryPurHistoryList(Long quotationId) {
        requireQuotationAccess(List.of(quotationId), false);
        return BaseResult.ofSuccess(inquiryDataMapper.quotationHistory(quotationId, false, SecurityUtil.getSimpleUser().getOrgId()));
    }

    /**
     * 统计历史报价数量（不包含最新一条）
     *
     * @param quotationId 报价行ID
     * @return 历史报价数量
     */
    public int countHistory(Long quotationId) {
        return (int) count(new LambdaQueryWrapper<InqQuotationHistory>()
                .eq(InqQuotationHistory::getQuotationId, quotationId)
                .eq(InqQuotationHistory::getIsLatest, false));
    }

    /**
     * 根据报价行ID列表统计历史报价数量（不包含最新一条）
     *
     * @param productQuotationIdList 报价行ID列表
     * @return 历史报价数量
     */
    public Map<Long, Long> countQuotationHistoryByQuotationIds(List<Long> productQuotationIdList) {
        HashMap<Long, Long> resultMap = new HashMap<>();
        if (CollUtil.isEmpty(productQuotationIdList)) {
            return resultMap;
        }
        List<InqQuotationHistory> historyList = list(new LambdaQueryWrapper<InqQuotationHistory>()
                .in(InqQuotationHistory::getQuotationId, productQuotationIdList)
                .eq(InqQuotationHistory::getIsLatest, false)
                .orderByDesc(InqQuotationHistory::getQuoteTime));
        return historyList.stream()
                .collect(Collectors.groupingBy(InqQuotationHistory::getQuotationId, Collectors.counting()));
    }

    public void deleteByInquiryIds(List<Long> inquiryIds) {
        remove(new LambdaQueryWrapper<InqQuotationHistory>().in(InqQuotationHistory::getInquiryId, inquiryIds));
    }

    public void deleteByQuotationIds(List<Long> quotationIds) {
        remove(new LambdaQueryWrapper<InqQuotationHistory>().in(InqQuotationHistory::getQuotationId, quotationIds));
    }

    private List<InqPurInquiryProductQuotation> requireQuotationAccess(Collection<Long> ids, boolean sale) {
        if (ids == null || ids.isEmpty() || ids.size() > 1000 || ids.stream().anyMatch(Objects::isNull)) {
            throw new ServiceException(InqErrorCode.E92100);
        }
        Set<Long> requested = new HashSet<>(ids);
        List<Map<String, Object>> owners = inquiryWriteMapper.discoverOwners(Set.of(), Set.of(), requested, Set.of());
        if (owners.size() != requested.size()) {
            throw new ServiceException(InqErrorCode.E92099);
        }
        Set<Long> headIds = owners.stream().map(row -> ((Number) row.get("purchase_id")).longValue()).collect(Collectors.toSet());
        Map<Long, InqPurInquirySheet> heads = inquiryWriteMapper.findPurchaseHeads(headIds).stream()
                .collect(Collectors.toMap(InqPurInquirySheet::getInquiryId, Function.identity()));
        if (!heads.keySet().equals(headIds)) {
            throw new ServiceException(InqErrorCode.E92003);
        }
        heads.values().forEach(accessService::requireScope);
        if (heads.values().stream().anyMatch(head -> Objects.equals(head.getSource(), InqPurInquirySourceEnum.MANUAL.getValue()))) {
            throw new ServiceException(InqErrorCode.E92089);
        }
        Set<Long> users = accessService.currentUserIds();
        Set<String> priceProducts = sale ? Set.of() : accessService.readablePriceProducts(headIds);
        if (sale) {
            if (heads.values().stream().anyMatch(head -> !Objects.equals(head.getSource(), InqPurInquirySourceEnum.SALES_GENERATED.getValue())
                    || head.getSourceOrderId() == null)) {
                throw new ServiceException(InqErrorCode.E92015);
            }
            salePermissionService.getInqSaleInquiryByIds(heads.values().stream()
                    .map(InqPurInquirySheet::getSourceOrderId).distinct().toList());
        }
        List<InqPurInquiryProductQuotation> quotations = inquiryDataMapper.quotations(headIds).stream()
                .filter(row -> requested.contains(row.getId())).toList();
        if (quotations.size() != requested.size()) {
            throw new ServiceException(InqErrorCode.E92099);
        }
        Long orgId = SecurityUtil.getSimpleUser().getOrgId();
        boolean manager = SecurityUtil.getUser().isOrgGeneralManager();
        for (InqPurInquiryProductQuotation quote : quotations) {
            InqPurInquirySheet head = heads.get(quote.getInquiryId());
            if (!Objects.equals(quote.getOrgId(), orgId)
                    || (!sale && !manager && !users.contains(quote.getPurchaseQuoterId())
                    && !priceProducts.contains(accessService.key(quote.getSpuPdType(), quote.getPdInfoId())))
                    || (sale && Objects.equals(quote.getIsQuoted(), BizInquiryProductQuotationStatusEnum.NO_QUOTATION.getValue()))) {
                throw new ServiceException(InqErrorCode.E92015);
            }
        }
        log.debug("询价报价历史读取授权通过，sale={}，rows={}", sale, quotations.size());
        return quotations;
    }
}
