package com.huake.erp.print.doc.stock;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizOrderTransPlan;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.business.enums.BizSchemeNameEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.print.doc.LoadedDoc;
import com.huake.erp.print.doc.PrintOwner;
import com.huake.erp.print.doc.PrintRecordItem;
import com.huake.erp.print.doc.PrintRecordQuery;
import com.huake.erp.print.doc.PrintRequest;
import com.huake.erp.wms.entity.WmsOutboundDeliveryBase;
import com.huake.erp.wms.internal.model.OutboundExecutionDisplayResult;
import com.huake.erp.wms.service.WmsOutboundDeliveryBaseService;
import com.huake.erp.wms.service.WmsOutboundSourceTraceService;
import com.huake.erp.wms.vo.resp.WmsOutboundDeliveryVo;
import com.huake.erp.wms.vo.resp.WmsOutboundProductSkuInfoVo;
import com.huake.erp.wms.vo.resp.WmsOutboundProductVo;
import com.huake.erp.wms.vo.search.WmsOutboundDeliverySearchVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * 销售出库单取数（2026-11-07）：直接走单据详情 getOutboundDetail，按 SKU 输出明细行；
 * 行金额按 outboundCost + giveawayOutboundCost 计算（两项均为空时按标品与赠品数量 × 单价兜底），
 * WMS 仓库执行信息不全时优雅降级留空不报错。
 *
 * @author kian
 * @since 2026-11-07
 */
@Slf4j
@Component
public class OutboundSheetLoader extends StockLoader {

    @Resource
    private WmsOutboundDeliveryBaseService wmsOutboundDeliveryBaseService;
    @Resource
    private WmsOutboundSourceTraceService wmsOutboundSourceTraceService;

    @Override
    protected String code() {
        return "OUTBOUND_SHEET";
    }

    @Override
    public Integer billType() {
        return BizSourceBillTypeEnum.OUTBOUND_SHEET.getValue();
    }

    @Override
    public Long orgOf(Long id) {
        return Optional.ofNullable(wmsOutboundDeliveryBaseService.getById(id)).map(WmsOutboundDeliveryBase::getOrgId).orElse(null);
    }

    @Override
    public LoadedDoc<StockBillPrint> load(PrintRequest request) {
        WmsOutboundDeliveryVo detail = requireDetail(wmsOutboundDeliveryBaseService.getOutboundDetail(request.id()));
        WmsOutboundDeliveryBase b = requireBase(detail.getOutboundDeliveryBase());
        BizOrderTransPlan plan = pickTransPlan(detail.getTransPlanCard());
        List<WmsOutboundProductVo> products = CollUtil.emptyIfNull(detail.getProducts());
        OutboundExecutionDisplayResult executionDisplay = resolveExecutionDisplay(b, products, request);
        boolean withImage = request.uses("stock.lines.image");
        boolean salesDeliverySource = isSalesDeliverySource(b.getSourceBillType());
        List<StockLine> lines = new ArrayList<>();
        Set<String> allWarehouses = new LinkedHashSet<>();
        int no = 1;
        for (WmsOutboundProductVo p : products) {
            for (WmsOutboundProductSkuInfoVo sku : CollUtil.emptyIfNull(p.getSkuInfoVos())) {
                List<String> warehouseNames = executionDisplay.warehouseNames(p.getOutboundDeliveryProductId(), sku.getSkuPdId());
                warehouseNames.stream().filter(CharSequenceUtil::isNotBlank).forEach(allWarehouses::add);
                String lineWarehouse = CollUtil.isEmpty(warehouseNames) ? null : CollUtil.join(warehouseNames, "、");
                BigDecimal qty = salesDeliverySource ? sku.getSendNum() : p.getReturnsCount();
                BigDecimal price = sku.getOutboundUnitPrice() != null ? sku.getOutboundUnitPrice() : sku.getGiveawayUnitPrice();
                lines.add(new StockLine(
                        no++,
                        image(p.getPdMainPath(), withImage),
                        p.getPdCode(),
                        sku.getSkuPdCode(),
                        firstNonBlank(sku.getPdCnName(), p.getPdCnName()),
                        firstNonBlank(sku.getPdCnModel(), p.getPdCnModel()),
                        firstNonBlank(sku.getSpecsCnName(), p.getSpecsCnName()),
                        firstNonBlank(sku.getMeterUnitName(), p.getMeterUnitName()),
                        lineWarehouse,
                        null,
                        null,
                        p.getOrderNum(),
                        qty,
                        price,
                        lineAmount(sku),
                        p.getPackageCount(),
                        p.getPackageUnit(),
                        cartons(qty, p.getPackageCount()),
                        null,
                        p.getReturnReason(),
                        p.getRemark()));
            }
        }
        lines = english(lines);
        String headerWarehouse = allWarehouses.isEmpty() ? null : String.join("、", allWarehouses);
        StockBillPrint data = new StockBillPrint(
                b.getBillCode(),
                format(b.getBillDate()),
                billTypeDesc(b.getOrderType()),
                billTypeDesc(b.getSourceBillType()),
                b.getSourceBillCode(),
                b.getSaleCode(),
                b.getCustomerName(),
                headerWarehouse,
                null,
                b.getFollowerName(),
                null,
                format(b.getActualShippingDate()),
                plan == null ? null : plan.getCarrierName(),
                plan == null ? null : plan.getTrackingNumber(),
                plan == null ? null : plan.getAddressee(),
                plan == null ? null : plan.getReceivingNumber(),
                plan == null ? null : plan.getReceivingAddress(),
                b.getCurrencyName(),
                b.getRemarks(),
                sum(lines, StockLine::qty),
                sum(lines, StockLine::amount),
                lines);
        data = english(data);
        return new LoadedDoc<>(data, new PrintOwner(b.getOrgId(), b.getPreparedBy(), request.id(), b.getBillStatus(), b.getApprovalStatus(), null, b),
                List.of());
    }

    @Override
    public Page<PrintRecordItem> records(PrintRecordQuery query) {
        WmsOutboundDeliverySearchVo req = query.scoped(new WmsOutboundDeliverySearchVo());
        req.setPageNum(query.page());
        req.setPageSize(query.size());
        Page<WmsOutboundDeliveryBase> page = wmsOutboundDeliveryBaseService.getOutboundPage(req).getData();
        Page<PrintRecordItem> out = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        out.setRecords(page.getRecords().stream()
                .map(o -> new PrintRecordItem(String.valueOf(o.getBillId()), o.getBillCode(), o.getCustomerName(), format(o.getBillDate())))
                .toList());
        return out;
    }

    private OutboundExecutionDisplayResult resolveExecutionDisplay(WmsOutboundDeliveryBase base,
                                                                   List<WmsOutboundProductVo> products,
                                                                   PrintRequest request) {
        if (CollUtil.isEmpty(products)
                || (!request.uses("stock.warehouse") && !request.uses("stock.lines.warehouse"))) {
            return OutboundExecutionDisplayResult.empty();
        }
        try {
            OutboundExecutionDisplayResult display = wmsOutboundSourceTraceService.fillSourceTrace(base, products);
            return display == null ? OutboundExecutionDisplayResult.empty() : display;
        } catch (RuntimeException e) {
            log.warn("销售出库单打印获取 WMS 仓库执行信息失败，已降级为空，billId={}", base.getBillId(), e);
            return OutboundExecutionDisplayResult.empty();
        }
    }

    private static BizOrderTransPlan pickTransPlan(BizOrderTransPlanCard card) {
        if (card == null || CollUtil.isEmpty(card.getTransPlans())) {
            return null;
        }
        return card.getTransPlans().stream()
                .filter(Objects::nonNull)
                .filter(t -> BizSchemeNameEnum.CUSTOMER_SHIPPING_ADDRESS.getValue().equals(t.getTransportationModeId())
                        || BizSchemeNameEnum.RETURN_ADDRESS.getValue().equals(t.getTransportationModeId()))
                .findFirst()
                .orElseGet(() -> card.getTransPlans().stream().filter(Objects::nonNull).findFirst().orElse(null));
    }

    private static boolean isSalesDeliverySource(Integer sourceBillType) {
        return Objects.equals(sourceBillType, BizSourceBillTypeEnum.PACKING_SHEET.getValue())
                || Objects.equals(sourceBillType, BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue());
    }

    private static BigDecimal lineAmount(WmsOutboundProductSkuInfoVo sku) {
        BigDecimal outboundCost = sku.getOutboundCost();
        BigDecimal giveawayCost = sku.getGiveawayOutboundCost();
        if (outboundCost != null || giveawayCost != null) {
            return (outboundCost == null ? BigDecimal.ZERO : outboundCost)
                    .add(giveawayCost == null ? BigDecimal.ZERO : giveawayCost);
        }
        BigDecimal normalAmount = amount(sku.getNormalQuantity(), sku.getOutboundUnitPrice());
        BigDecimal giveawayAmount = amount(sku.getGiveawayQuantity(), sku.getGiveawayUnitPrice());
        if (normalAmount != null || giveawayAmount != null) {
            return (normalAmount == null ? BigDecimal.ZERO : normalAmount)
                    .add(giveawayAmount == null ? BigDecimal.ZERO : giveawayAmount);
        }
        return amount(sku.getSendNum(), sku.getOutboundUnitPrice());
    }

    private static String firstNonBlank(String primary, String fallback) {
        return CharSequenceUtil.isNotBlank(primary) ? primary : fallback;
    }
}
