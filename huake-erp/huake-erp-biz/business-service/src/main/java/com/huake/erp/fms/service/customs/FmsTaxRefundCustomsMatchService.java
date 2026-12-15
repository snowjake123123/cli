package com.huake.erp.fms.service.customs;

import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.fms.customs.entity.FmsTaxRefundCustomsDeclaration;
import com.huake.erp.fms.customs.entity.FmsTaxRefundCustomsItem;
import com.huake.erp.fms.customs.entity.FmsTaxRefundCustomsMatchDetail;
import com.huake.erp.fms.customs.entity.FmsTaxRefundCustomsSalesOrderRel;
import com.huake.erp.fms.customs.enums.CustomsMatchStatusEnum;
import com.huake.erp.fms.customs.vo.resp.CustomsMatchCandidateRespVo;
import com.huake.erp.fms.dao.CustomsMatchCandidateMapper;
import com.huake.erp.fms.customs.vo.resp.CustomsItemMatchQuantityRespVo;
import com.huake.erp.fms.dao.FmsTaxRefundCustomsMatchDetailMapper;
import com.huake.erp.model.system.entity.SysHsCode;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysHsCodeService;
import com.huake.erp.wms.api.dto.SalesOrderEntryBillRespDto;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * 电子报关单自动匹配服务。
 *
 * <p>匹配层级固定为：报关单合同协议号 -> 出口销售订单 -> 采购订单 -> 进项发票 ->
 * 进项发票明细。合并报关时，ht_no 中使用 &amp; 分隔的合同会形成统一候选池，
 * 报关商品通过开票项目名称与候选发票明细匹配。</p>
 *
 * @author sunxk
 * @since 2026-09-07
 */
@Service
public class FmsTaxRefundCustomsMatchService {
    @Resource
    private CustomsMatchCandidateMapper candidateMapper;
    @Resource
    private FmsTaxRefundCustomsMatchDetailMapper matchDetailMapper;
    @Resource
    private SysHsCodeService sysHsCodeService;
    @Resource
    private CustomsStockEntrySourceResolver stockEntrySourceResolver;

    /** 手动保存更新提交卡片的候选。重新匹配更新所有候选，并保留人工卡片上已确认的配单。 */
    public int refresh(FmsTaxRefundCustomsDeclaration declaration, List<FmsTaxRefundCustomsItem> items,
                       List<FmsTaxRefundCustomsSalesOrderRel> relations, Set<Long> selectedOrderIds,
                       boolean rematch, SecurityUserInfo user) {
        Map<Long, FmsTaxRefundCustomsSalesOrderRel> orders = relations.stream()
                .filter(relation -> relation.getSalesOrderId() != null)
                .collect(Collectors.toMap(FmsTaxRefundCustomsSalesOrderRel::getSalesOrderId, relation -> relation));
        List<Long> salesOrderIds = relations.stream().map(FmsTaxRefundCustomsSalesOrderRel::getSalesOrderId)
                .filter(id -> id != null && (rematch || selectedOrderIds.contains(id)))
                .collect(Collectors.toList());
        List<FmsTaxRefundCustomsMatchDetail> existing = matchDetailMapper.selectList(
                new LambdaQueryWrapper<FmsTaxRefundCustomsMatchDetail>()
                        .eq(FmsTaxRefundCustomsMatchDetail::getOrgId, user.getOrgId())
                        .eq(FmsTaxRefundCustomsMatchDetail::getCustomsDeclarationId, declaration.getId())
                        .eq(FmsTaxRefundCustomsMatchDetail::getDeleteFlag, 0));
        List<FmsTaxRefundCustomsMatchDetail> removed = new ArrayList<>();
        List<FmsTaxRefundCustomsMatchDetail> retained = new ArrayList<>();
        for (FmsTaxRefundCustomsMatchDetail detail : existing) {
            FmsTaxRefundCustomsSalesOrderRel relation = orders.get(detail.getSalesOrderId());
            if (relation == null) {
                removed.add(detail);
                continue;
            }
            boolean confirmed = detail.getAllocatedQuantity() != null;
            boolean refresh = rematch || selectedOrderIds.contains(detail.getSalesOrderId());
            boolean preserveConfirmed = confirmed && (!rematch || "MANUAL".equals(relation.getSourceType()));
            if (refresh && !preserveConfirmed) {
                removed.add(detail);
            } else {
                retained.add(detail);
            }
        }
        if (!removed.isEmpty()) {
            matchDetailMapper.update(null, new LambdaUpdateWrapper<FmsTaxRefundCustomsMatchDetail>()
                    .eq(FmsTaxRefundCustomsMatchDetail::getOrgId, user.getOrgId())
                    .eq(FmsTaxRefundCustomsMatchDetail::getCustomsDeclarationId, declaration.getId())
                    .eq(FmsTaxRefundCustomsMatchDetail::getDeleteFlag, 0)
                    .in(FmsTaxRefundCustomsMatchDetail::getId, removed.stream()
                            .map(FmsTaxRefundCustomsMatchDetail::getId).collect(Collectors.toList()))
                    .set(FmsTaxRefundCustomsMatchDetail::getDeleteFlag, 1));
        }
        if (removed.stream().anyMatch(detail -> detail.getEstimatedRefundAmount() != null)) {
            declaration.setEstimatedRefundAmount(retained.stream()
                    .map(FmsTaxRefundCustomsMatchDetail::getEstimatedRefundAmount)
                    .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add));
        }

        Map<Long, List<FmsTaxRefundCustomsMatchDetail>> detailsByItem = retained.stream()
                .collect(Collectors.groupingBy(FmsTaxRefundCustomsMatchDetail::getCustomsItemId));
        Map<String, BigDecimal> rebateRateMap = findTaxRebateRates(items, user.getOrgId());
        List<String> productNames = items.stream()
                .map(FmsTaxRefundCustomsItem::getProductName)
                .map(this::trim)
                .filter(value -> value != null && !value.isBlank())
                .distinct()
                .collect(Collectors.toList());

        boolean findCandidates = !salesOrderIds.isEmpty() && !productNames.isEmpty();
        List<SalesOrderEntryBillRespDto> stockEntrySources = findCandidates
                ? stockEntrySourceResolver.resolve(user.getOrgId(), List.of(), salesOrderIds)
                : List.of();
        List<CustomsMatchCandidateRespVo> candidates = !findCandidates
                ? List.of()
                : candidateMapper.findCandidatesByProducts(user.getOrgId(), List.of(), salesOrderIds,
                        productNames, stockEntrySources);
        Map<String, List<CustomsMatchCandidateRespVo>> candidatesByProduct = candidates.stream()
                .filter(candidate -> candidate != null && orders.containsKey(candidate.getSalesOrderId()))
                .collect(Collectors.groupingBy(candidate -> normalizeName(candidate.getProductName())));
        List<FmsTaxRefundCustomsMatchDetail> inserted = new ArrayList<>();
        boolean hasContracts = !splitContractNos(declaration.getContractNo()).isEmpty();
        for (FmsTaxRefundCustomsItem item : items) {
            List<FmsTaxRefundCustomsMatchDetail> itemDetails = detailsByItem.computeIfAbsent(
                    item.getId(), id -> new ArrayList<>());
            BigDecimal rate = rebateRateMap.get(trim(item.getHsCode()));
            if (rate != null && itemDetails.stream().noneMatch(detail -> detail.getAllocatedQuantity() != null)) {
                item.setTaxRebateRate(rate);
            }
            BigDecimal effectiveRate = item.getTaxRebateRate();
            Set<String> existingKeys = itemDetails.stream().map(detail -> candidateKey(detail.getSalesOrderId(),
                    detail.getPurchaseOrderId(), detail.getInputInvoiceId(), detail.getInputInvoiceItemId()))
                    .collect(Collectors.toSet());
            List<CustomsMatchCandidateRespVo> itemCandidates = distinctCandidates(
                    candidatesByProduct.getOrDefault(normalizeName(item.getProductName()), List.of()));
            List<FmsTaxRefundCustomsMatchDetail> newDetails = buildAutoDetails(
                    declaration, item, itemCandidates, effectiveRate, orders, existingKeys, user);
            if (newDetails.isEmpty() && itemDetails.isEmpty()) {
                String code = hasContracts ? "MATCH_NOT_FOUND" : "CONTRACT_NO_INVALID";
                FmsTaxRefundCustomsMatchDetail detail = newDetail(declaration, item, effectiveRate, "AUTO", user);
                detail.setMatchStatus(CustomsMatchStatusEnum.UNMATCHED.getValue());
                detail.setExceptionCode(code);
                detail.setExceptionMessage(code);
                newDetails.add(detail);
            }
            itemDetails.addAll(newDetails);
            inserted.addAll(newDetails);
        }
        if (!inserted.isEmpty()) {
            matchDetailMapper.insert(inserted);
        }
        return refreshStatus(declaration, items, detailsByItem, user.getOrgId());
    }

    private int refreshStatus(FmsTaxRefundCustomsDeclaration declaration, List<FmsTaxRefundCustomsItem> items,
                              Map<Long, List<FmsTaxRefundCustomsMatchDetail>> detailsByItem, Long orgId) {
        Map<Long, BigDecimal> quantities = matchDetailMapper.selectMatchedQuantityByDeclarationId(
                        orgId, declaration.getId()).stream()
                .collect(Collectors.toMap(CustomsItemMatchQuantityRespVo::getCustomsItemId,
                        CustomsItemMatchQuantityRespVo::getInvoiceQuantity));
        Map<Integer, List<Long>> statusChanges = new HashMap<>();
        int matchedItems = 0;
        int completeItems = 0;
        for (FmsTaxRefundCustomsItem item : items) {
            int itemStatus = resolveItemStatus(item, quantities.get(item.getId()));
            for (FmsTaxRefundCustomsMatchDetail detail : detailsByItem.getOrDefault(item.getId(), List.of())) {
                if (!Objects.equals(detail.getMatchStatus(), itemStatus)) {
                    statusChanges.computeIfAbsent(itemStatus, status -> new ArrayList<>()).add(detail.getId());
                }
            }
            if (itemStatus != CustomsMatchStatusEnum.UNMATCHED.getValue()) {
                matchedItems++;
            }
            if (itemStatus == CustomsMatchStatusEnum.COMPLETE.getValue()) {
                completeItems++;
            }
        }
        statusChanges.forEach((status, ids) -> matchDetailMapper.update(null,
                new LambdaUpdateWrapper<FmsTaxRefundCustomsMatchDetail>()
                        .eq(FmsTaxRefundCustomsMatchDetail::getOrgId, orgId)
                        .eq(FmsTaxRefundCustomsMatchDetail::getCustomsDeclarationId, declaration.getId())
                        .eq(FmsTaxRefundCustomsMatchDetail::getDeleteFlag, 0)
                        .in(FmsTaxRefundCustomsMatchDetail::getId, ids)
                        .set(FmsTaxRefundCustomsMatchDetail::getMatchStatus, status)));
        int status = resolveDeclarationStatus(items.size(), matchedItems, completeItems);
        declaration.setMatchStatus(status);
        return status;
    }

    /**
     * 为一个报关商品建立全部进项发票明细候选关系。
     *
     * <p>同一个商品命中多张进项发票时保留多行来源，允许同一进项发票被多个报关单复用；
     * 不以候选多条作为歧义失败，也不使用销售/采购商品快照 ID 强行建立商品关联。
     * 候选发票数量汇总用于判定未匹配、部分匹配和全部匹配；人工配单数量仍由用户填写。</p>
     */
    private List<FmsTaxRefundCustomsMatchDetail> buildAutoDetails(
            FmsTaxRefundCustomsDeclaration declaration,
            FmsTaxRefundCustomsItem item,
            List<CustomsMatchCandidateRespVo> candidates,
            BigDecimal rate,
            Map<Long, FmsTaxRefundCustomsSalesOrderRel> orders,
            Set<String> existingKeys,
            SecurityUserInfo user) {
        boolean mergedContractSource = candidates.stream()
                .map(candidate -> orders.get(candidate.getSalesOrderId()).getSourceContractNo())
                .filter(value -> value != null && !value.isBlank())
                .map(String::trim)
                .distinct()
                .count() > 1;
        List<FmsTaxRefundCustomsMatchDetail> details = new ArrayList<>();
        for (CustomsMatchCandidateRespVo candidate : candidates) {
            if (existingKeys.contains(candidateKey(candidate.getSalesOrderId(), candidate.getPurchaseOrderId(),
                    candidate.getInputInvoiceId(), candidate.getInputInvoiceItemId()))) {
                continue;
            }
            FmsTaxRefundCustomsMatchDetail detail = newMatchedDetail(
                    declaration, item, candidate, CustomsMatchStatusEnum.UNMATCHED.getValue(), rate,
                    orders.get(candidate.getSalesOrderId()).getSourceType(), user);
            List<String> codes = new ArrayList<>();
            if (rate == null) {
                codes.add("HS_CODE_RATE_MISSING");
            }
            if (mergedContractSource) {
                codes.add("MERGED_CONTRACT_SOURCE");
            }
            detail.setExceptionCode(joinCodes(codes));
            detail.setExceptionMessage(joinCodes(codes));
            details.add(detail);
        }
        return details;
    }

    private FmsTaxRefundCustomsMatchDetail newDetail(FmsTaxRefundCustomsDeclaration declaration,
                                                     FmsTaxRefundCustomsItem item,
                                                     BigDecimal rate,
                                                     String matchSource,
                                                     SecurityUserInfo user) {
        FmsTaxRefundCustomsMatchDetail detail = new FmsTaxRefundCustomsMatchDetail();
        detail.setId(IdWorker.getId());
        detail.setTenantId(user.getTenantId());
        detail.setOrgId(user.getOrgId());
        detail.setCustomsDeclarationId(declaration.getId());
        detail.setCustomsItemId(item.getId());
        detail.setTaxRebateRate(rate);
        detail.setMatchSource(matchSource);
        detail.setVersion(0);
        return detail;
    }

    private FmsTaxRefundCustomsMatchDetail newMatchedDetail(
            FmsTaxRefundCustomsDeclaration declaration,
            FmsTaxRefundCustomsItem item,
            CustomsMatchCandidateRespVo candidate,
            int itemStatus,
            BigDecimal rate,
            String matchSource,
            SecurityUserInfo user) {
        FmsTaxRefundCustomsMatchDetail detail = newDetail(declaration, item, rate, matchSource, user);
        detail.setSalesOrderId(candidate.getSalesOrderId());
        detail.setSalesOrderNo(candidate.getSalesOrderNo());
        detail.setSalesOrderItemId(candidate.getSalesOrderItemId());
        detail.setPurchaseOrderId(candidate.getPurchaseOrderId());
        detail.setPurchaseOrderNo(candidate.getPurchaseOrderNo());
        // 采购商品快照可能与销售商品快照不同，不能伪造 purchase_order_item_id 关联。
        detail.setPurchaseOrderItemId(candidate.getPurchaseOrderItemId());
        detail.setInputInvoiceId(candidate.getInputInvoiceId());
        detail.setInputInvoiceNo(candidate.getInputInvoiceNo());
        detail.setInputInvoiceItemId(candidate.getInputInvoiceItemId());
        detail.setMatchStatus(itemStatus);
        // 自动匹配不设置配单数量、配单金额和预计退税额，避免把候选数量误当作财务配单数量。
        return detail;
    }

    /**
     * 商品匹配状态按候选进项发票明细的开票数量汇总判断。
     *
     * <p>开票数量是来源发票的数量，不是人工确认的 allocatedQuantity：
     * 数量为 0 为未匹配；数量大于 0 但小于报关数量为部分匹配；
     * 数量达到或超过报关数量为全部匹配。命中候选本身不能替代数量判断。</p>
     */
    private int resolveItemStatus(FmsTaxRefundCustomsItem item, BigDecimal invoiceQuantity) {
        invoiceQuantity = nonNegative(invoiceQuantity);
        if (invoiceQuantity.signum() <= 0) {
            return CustomsMatchStatusEnum.UNMATCHED.getValue();
        }
        BigDecimal declaredQuantity = nonNegative(item == null ? null : item.getDeclaredQuantity());
        return invoiceQuantity.compareTo(declaredQuantity) < 0
                ? CustomsMatchStatusEnum.PARTIAL.getValue()
                : CustomsMatchStatusEnum.COMPLETE.getValue();
    }

    private List<CustomsMatchCandidateRespVo> distinctCandidates(
            List<CustomsMatchCandidateRespVo> candidates) {
        Map<String, CustomsMatchCandidateRespVo> unique = new LinkedHashMap<>();
        for (CustomsMatchCandidateRespVo candidate : candidates) {
            if (candidate == null || candidate.getInputInvoiceItemId() == null) {
                continue;
            }
            String key = candidateKey(candidate.getSalesOrderId(), candidate.getPurchaseOrderId(),
                    candidate.getInputInvoiceId(), candidate.getInputInvoiceItemId());
            unique.putIfAbsent(key, candidate);
        }
        return new ArrayList<>(unique.values());
    }

    private String candidateKey(Long saleId, Long purchaseId, Long invoiceId, Long invoiceItemId) {
        return String.valueOf(saleId) + ':' + purchaseId + ':' + invoiceId + ':' + invoiceItemId;
    }

    private Map<String, BigDecimal> findTaxRebateRates(List<FmsTaxRefundCustomsItem> items, Long orgId) {
        Set<String> hsCodes = items.stream()
                .map(FmsTaxRefundCustomsItem::getHsCode)
                .map(this::trim)
                .filter(value -> value != null && !value.isBlank())
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (hsCodes.isEmpty()) {
            return Collections.emptyMap();
        }
        List<SysHsCode> entities = sysHsCodeService.getBaseMapper().selectList(new LambdaQueryWrapper<SysHsCode>()
                .select(SysHsCode::getHsCode, SysHsCode::getExportTaxRebateRate)
                .eq(SysHsCode::getOrgId, orgId)
                .eq(SysHsCode::getHsStatus, 0)
                .eq(SysHsCode::getDeleteFlag, 0)
                .in(SysHsCode::getHsCode, hsCodes));
        Map<String, BigDecimal> result = new HashMap<>();
        for (SysHsCode entity : entities) {
            if (entity.getHsCode() == null || entity.getExportTaxRebateRate() == null
                    || entity.getExportTaxRebateRate().isBlank()) {
                continue;
            }
            try {
                result.putIfAbsent(trim(entity.getHsCode()),
                        new BigDecimal(entity.getExportTaxRebateRate()).setScale(1, RoundingMode.HALF_UP));
            } catch (NumberFormatException ignored) {
                // 基础资料格式错误按退税率缺失处理，由配单页面要求人工补录。
            }
        }
        return result;
    }

    private String joinCodes(List<String> codes) {
        return codes.stream().filter(Objects::nonNull).filter(value -> !value.isBlank())
                .distinct().collect(Collectors.joining(";"));
    }

    private BigDecimal nonNegative(BigDecimal value) {
        return value == null || value.signum() < 0 ? BigDecimal.ZERO : value;
    }

    private int resolveDeclarationStatus(int total, int matched, int complete) {
        if (total > 0 && complete == total) {
            return CustomsMatchStatusEnum.COMPLETE.getValue();
        }
        if (matched > 0) {
            return CustomsMatchStatusEnum.PARTIAL.getValue();
        }
        return CustomsMatchStatusEnum.UNMATCHED.getValue();
    }

    private String trim(String value) {
        return value == null ? null : value.trim();
    }

    private String normalizeName(String value) {
        if (value == null) {
            return "";
        }
        return value.trim().replace(" ", "").replace("　", "");
    }

    /**
     * ht_no 使用 &amp; 连接多个出口订单编号。拆分后去空格、去重并过滤空段，
     * 后续 SQL 使用这些编号构建跨合同统一候选池。
     */
    public List<String> splitContractNos(String contractNo) {
        if (contractNo == null || contractNo.isBlank()) {
            return List.of();
        }
        Set<String> seen = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        return Arrays.stream(contractNo.split("&"))
                .map(this::trim)
                .filter(CharSequenceUtil::isNotBlank)
                .filter(seen::add)
                .collect(Collectors.toList());
    }
}
