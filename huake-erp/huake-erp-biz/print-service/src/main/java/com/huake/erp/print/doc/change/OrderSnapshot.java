package com.huake.erp.print.doc.change;

import java.math.BigDecimal;
import java.util.Map;

/**
 * 订单一个版本整理后的样子（销售、采购订单通用），两个版本按同样的结构对比
 *
 * @param header   订单信息（中文项名 → 显示值，按显示顺序）
 * @param products 产品行（按对齐用的键）
 * @param charges  费用行（按费用名称，同名依次编号）
 * @param total    订单总金额
 * @author kian
 * @since 2026-11-07
 */
public record OrderSnapshot(Map<String, String> header, Map<String, ChangeRow> products, Map<String, ChangeRow> charges, BigDecimal total) {
}
