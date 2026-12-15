package com.huake.erp.fms.service;

import com.huake.erp.fms.vo.resp.FmsOutputInvoiceCostVo;
import com.huake.erp.fms.vo.resp.FmsOutputInvoiceInvoiceCardVo;
import com.huake.erp.fms.vo.resp.FmsOutputInvoiceItemVo;
import com.huake.erp.fms.vo.resp.FmsOutputInvoiceProductVo;
import com.huake.erp.fms.vo.resp.FmsOutputInvoiceRelCardEditVo;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** 销项发票编辑时，按源单本位币金额初始化系统生成的开票明细。 */
final class OutputInvoiceEditAmounts {
    private OutputInvoiceEditAmounts() {
    }

    static void fillGeneratedCard(Integer sourceType, FmsOutputInvoiceRelCardEditVo source) {
        if ((!BizSourceBillTypeEnum.OUTBOUND_SHEET.getValue().equals(sourceType)
                && !BizSourceBillTypeEnum.COLLECTION_CLAIM_FORM.getValue().equals(sourceType))
                || source.getInvoiceCardList().size() != 1) {
            return;
        }
        FmsOutputInvoiceInvoiceCardVo card = source.getInvoiceCardList().get(0);
        // 系统初始化行未设置 sort；编辑确认后的行带有排序，保留已保存的拆行和手工金额。
        if (card.getEmptySize() != null && card.getEmptySize() > 0
                || card.getInvoiceItemDetailList().stream().anyMatch(row ->
                row.getSort() != null || Integer.valueOf(1).equals(row.getIsManualPrice()))) {
            return;
        }
        List<FmsOutputInvoiceProductVo> products = source.getProductList().stream()
                .filter(p -> p.getStandardCount() != null && p.getStandardCount().signum() > 0)
                .toList();
        List<FmsOutputInvoiceCostVo> costs = source.getCostList();
        if (products.isEmpty() && costs.isEmpty()) {
            return;
        }
        boolean byAmount = Integer.valueOf(2).equals(source.getAllocationRule());
        BigDecimal totalWeight = products.stream().filter(p -> p.getPdBaseCurrencyAmount() != null)
                .map(p -> weight(p, byAmount))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        boolean allocate = Integer.valueOf(1).equals(source.getFeeMergeProduct()) && totalWeight.signum() != 0;
        BigDecimal fees = costs.stream().map(FmsOutputInvoiceCostVo::getCostBaseCurrencyAmount)
                .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);

        List<FmsOutputInvoiceItemVo> rows = new ArrayList<>();
        BigDecimal expectedGross = fees;
        FmsOutputInvoiceItemVo remainderRow = null;
        BigDecimal largestWeight = BigDecimal.ZERO;
        for (FmsOutputInvoiceProductVo p : products) {
            FmsOutputInvoiceItemVo row = new FmsOutputInvoiceItemVo();
            row.setInvoiceItemName(p.getPdCnName());
            row.setInvoiceUnit(p.getMeterUnitName());
            row.setInvoiceCount(p.getStandardCount());
            row.setTaxRate(p.getDefaultTaxRate());
            row.setTaxRateCnName(p.getDefaultTaxRateCnName());
            row.setBaseDataId(p.getDefaultBaseDataId());
            BigDecimal gross = p.getPdBaseCurrencyAmount();
            if (gross != null) {
                expectedGross = expectedGross.add(gross);
                if (allocate && fees.signum() != 0) {
                    BigDecimal weight = weight(p, byAmount);
                    // 合并后一次舍入，避免先把分摊额取整导致分差。
                    gross = gross.multiply(totalWeight).add(fees.multiply(weight))
                            .divide(totalWeight, 2, RoundingMode.HALF_UP);
                    if (weight.abs().compareTo(largestWeight) > 0) {
                        largestWeight = weight.abs();
                        remainderRow = row;
                    }
                }
                row.setTotalPriceTax(gross.setScale(2, RoundingMode.HALF_UP));
            }
            rows.add(row);
        }
        if (remainderRow != null) {
            BigDecimal allocated = rows.stream().map(FmsOutputInvoiceItemVo::getTotalPriceTax)
                    .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal remainder = expectedGross.setScale(2, RoundingMode.HALF_UP).subtract(allocated);
            remainderRow.setTotalPriceTax(remainderRow.getTotalPriceTax().add(remainder));
        } else if (!allocate) {
            for (FmsOutputInvoiceCostVo cost : costs) {
                FmsOutputInvoiceItemVo row = new FmsOutputInvoiceItemVo();
                row.setInvoiceItemName(cost.getCostName());
                row.setInvoiceCount(BigDecimal.ONE);
                row.setTaxRate(cost.getDefaultTaxRate());
                row.setTaxRateCnName(cost.getDefaultTaxRateCnName());
                row.setBaseDataId(cost.getDefaultBaseDataId());
                if (cost.getCostBaseCurrencyAmount() != null) {
                    row.setTotalPriceTax(cost.getCostBaseCurrencyAmount().setScale(2, RoundingMode.HALF_UP));
                }
                rows.add(row);
            }
        }
        BigDecimal netTotal = BigDecimal.ZERO;
        BigDecimal taxTotal = BigDecimal.ZERO;
        BigDecimal grossTotal = BigDecimal.ZERO;
        for (FmsOutputInvoiceItemVo row : rows) {
            BigDecimal gross = row.getTotalPriceTax();
            if (gross == null) {
                continue;
            }
            grossTotal = grossTotal.add(gross);
            if (row.getTaxRate() != null && row.getTaxRate().compareTo(BigDecimal.valueOf(-100)) > 0) {
                BigDecimal divisor = BigDecimal.ONE.add(row.getTaxRate().movePointLeft(2));
                BigDecimal net = gross.divide(divisor, 2, RoundingMode.HALF_UP);
                BigDecimal tax = gross.subtract(net);
                row.setTotalAmount(net);
                row.setTaxAmount(tax);
                row.setInvoiceUnitPrice(net.divide(row.getInvoiceCount(), 6, RoundingMode.HALF_UP));
                row.setInvoiceUnitPricePointTwo(row.getInvoiceUnitPrice().setScale(2, RoundingMode.HALF_UP));
                netTotal = netTotal.add(net);
                taxTotal = taxTotal.add(tax);
            }
        }
        card.setInvoiceItemDetailList(rows);
        card.setTotalAmount(netTotal);
        card.setTotalTaxAmount(taxTotal);
        card.setTotalPriceTaxAmount(grossTotal);
    }

    private static BigDecimal weight(FmsOutputInvoiceProductVo product, boolean byAmount) {
        return byAmount ? product.getPdBaseCurrencyAmount() : product.getStandardCount();
    }
}
