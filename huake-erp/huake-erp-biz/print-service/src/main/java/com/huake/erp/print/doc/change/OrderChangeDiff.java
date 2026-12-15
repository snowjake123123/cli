package com.huake.erp.print.doc.change;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.business.entity.BizCost;
import com.huake.erp.print.common.PrintText;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 订单变更对比（销售变更单、采购变更单共用，2026-11-07 从销售变更单抽出）。
 * <p>
 * 两个版本先由各自的取数器整理成 {@link OrderSnapshot}，这里逐项对比：订单信息改了的字段一项一行；产品、费用新增或删除
 * 整行记一项（变更前 / 后是摘要），改了的字段各记一项；再给变更后的产品、费用打「新增 / 修改」标记。没有上一版本（初始版本）时
 * 变更明细为空、不打标记。变更类型、位置、项名的英文在 {@link #EN} 一处维护。
 *
 * @author kian
 * @since 2026-11-07
 */
public final class OrderChangeDiff {

    /** 变更位置：订单信息 */
    public static final String HEADER = "订单信息";
    /** 变更位置：产品 */
    public static final String PRODUCT = "产品";
    /** 变更位置：费用 */
    public static final String CHARGE = "费用";
    private static final String MODIFIED = "修改";
    private static final String ADDED = "新增";
    private static final String REMOVED = "删除";
    private static final String WHOLE_ROW = "整行";
    private static final String GIFT = "（赠品）";
    private static final String GIFT_EN = " (Free)";
    private static final String WITH_GIFT = ":with-gift";
    private static final String DATE = "yyyy-MM-dd";
    /** 摘要里不写的项（新增、删除整行时） */
    private static final Set<String> NOT_IN_SUMMARY = Set.of("产品规格", "计量单位");
    /** 中文项名、类型、位置 → 英文（英文模板用）；没列的原样用中文。两种订单的项名都在这里 */
    private static final Map<String, String> EN = Map.ofEntries(
            Map.entry(HEADER, "Order"), Map.entry(PRODUCT, "Products"), Map.entry(CHARGE, "Charges"),
            Map.entry(MODIFIED, "Modified"), Map.entry(ADDED, "Added"), Map.entry(REMOVED, "Removed"), Map.entry(WHOLE_ROW, "Whole line"),
            Map.entry("客户名称", "Buyer"), Map.entry("供货商名称", "Supplier"), Map.entry("客户订单号", "Customer PO"),
            Map.entry("币别", "Currency"), Map.entry("订单有效期", "Valid Until"), Map.entry("贸易术语", "Trade Terms"),
            Map.entry("付款方式", "Payment"), Map.entry("结算方式", "Payment"), Map.entry("付款条件", "Payment Terms"),
            Map.entry("交货日期", "Delivery"), Map.entry("装运日期", "Shipment Date"), Map.entry("出运日期", "Shipment Date"),
            Map.entry("装运港口", "Port of Loading"), Map.entry("目的港口", "Port of Discharge"), Map.entry("目的国", "Destination"),
            Map.entry("运输方式", "Shipping"), Map.entry("签约地点", "Place of Contract"), Map.entry("订单备注", "Remarks"),
            Map.entry("采购类型", "Purchase Type"), Map.entry("厂家单号", "Supplier Ref."), Map.entry("采购部门", "Department"),
            Map.entry("采购公司", "Buyer Company"), Map.entry("跟单员", "Merchandiser"), Map.entry("销售单号", "Sales Order No."),
            Map.entry("是否含税", "Tax Included"), Map.entry("订单条款", "Terms & Conditions"),
            Map.entry("补充条款", "Supplementary Terms"),
            Map.entry("产品金额合计", "Goods Amount"), Map.entry("费用金额合计", "Charges"), Map.entry("订单总金额", "Total Amount"),
            Map.entry("产品规格", "Specification"), Map.entry("计量单位", "Unit"), Map.entry("产品数量", "Qty"),
            Map.entry("单价", "Unit Price"), Map.entry("金额", "Amount"), Map.entry("赠品数量", "Free Qty"),
            Map.entry("交货周期", "Lead Time"), Map.entry("备注", "Remarks"));

    private OrderChangeDiff() {
    }

    /**
     * 对比结果
     *
     * @param items       变更明细
     * @param lines       变更后产品（带标记）
     * @param charges     变更后费用（带标记）
     * @param totalBefore 变更前总金额（没有上一版本时等于变更后）
     * @param totalAfter  变更后总金额
     * @param totalDiff   金额变化
     */
    public record Result(List<ChangeItem> items, List<ChangeLine> lines, List<ChangeCharge> charges,
                         BigDecimal totalBefore, BigDecimal totalAfter, BigDecimal totalDiff) {
    }

    /**
     * 对比两个版本
     *
     * @param before 上一版本（没有时为空）
     * @param after  本版本
     * @return 变更明细、带标记的变更后产品与费用、金额
     */
    public static Result compare(OrderSnapshot before, OrderSnapshot after) {
        List<ChangeItem> items = before == null ? List.of() : diff(before, after);
        Set<String> changedProducts = changedKeys(items, PRODUCT, before, after, OrderSnapshot::products);
        Set<String> changedCharges = changedKeys(items, CHARGE, before, after, OrderSnapshot::charges);
        List<ChangeLine> lines = after.products().entrySet().stream()
                .map(e -> {
                    String m = mark(e.getKey(), before == null ? null : before.products(), changedProducts);
                    return e.getValue().line().withChange(m, en(m));
                })
                .toList();
        List<ChangeCharge> charges = after.charges().entrySet().stream()
                .map(e -> {
                    String m = mark(e.getKey(), before == null ? null : before.charges(), changedCharges);
                    return e.getValue().charge().withChange(m, en(m));
                })
                .toList();
        BigDecimal totalBefore = before == null ? after.total() : before.total();
        BigDecimal diff = after.total() == null || totalBefore == null ? null : after.total().subtract(totalBefore);
        return new Result(items, lines, charges, totalBefore, after.total(), diff);
    }

    /**
     * 往快照里加一个产品：参与对比的项是规格、单位、数量、单价、金额、赠品数量、交货周期、备注；
     * 产品里带的赠品数量作为一项参与对比，打印时另起一行（与订单打印一致）。同一个键出现多次时依次编号
     *
     * @param products 产品行
     * @param key      对齐用的键（销售按产品 ID，采购按 SKU ID；纯赠品行加后缀）
     * @param pureGift 是否整行是赠品
     * @param gift     产品里带的赠品数量（整行是赠品时为空）
     * @param leadTime 交货周期（没有时为空）
     * @param line     这一行打印的内容（行号为当前行号）
     * @return 下一行的行号
     */
    public static int addProduct(Map<String, ChangeRow> products, String key, boolean pureGift, BigDecimal gift, String leadTime,
                                 ChangeLine line) {
        Map<String, String> v = new LinkedHashMap<>();
        v.put("产品规格", line.spec());
        v.put("计量单位", line.unit());
        v.put("产品数量", number(line.qty()));
        v.put("单价", money(line.price()));
        v.put("金额", money(line.amount()));
        v.put("赠品数量", number(gift));
        v.put("交货周期", leadTime);
        v.put("备注", line.remark());
        String label = CharSequenceUtil.join(" ", line.productCode(), line.productName()).trim() + (pureGift ? GIFT : "");
        String labelEn = CharSequenceUtil.join(" ", line.productCode(), line.productNameEn()).trim() + (pureGift ? GIFT_EN : "");
        String k = unique(products, key + (pureGift ? ":gift" : ""));
        int next = line.no() + 1;
        products.put(k, new ChangeRow(label, labelEn, v, line, null));
        // 产品里带的赠品另起一行：只用于打印变更后产品，不单独参与对比（对比时看「赠品数量」）
        if (gift != null && gift.compareTo(BigDecimal.ZERO) > 0) {
            products.put(k + WITH_GIFT, new ChangeRow(label + GIFT, labelEn + GIFT_EN, Map.of(), line.giftLine(next++, gift), null));
        }
        return next;
    }

    /**
     * 费用：按费用名称对齐两个版本（同名费用多条时依次编号）
     *
     * @param costs 费用
     * @return 费用行
     */
    public static Map<String, ChangeRow> charges(List<? extends BizCost> costs) {
        Map<String, ChangeRow> out = new LinkedHashMap<>();
        for (BizCost c : CollUtil.emptyIfNull(costs)) {
            String name = CharSequenceUtil.blankToDefault(c.getCostName(), CHARGE);
            Map<String, String> v = new LinkedHashMap<>();
            v.put("金额", money(c.getCostAmount()));
            v.put("备注", c.getRemarks());
            String nameEn = PrintText.en(name, c.getCostEnName());
            out.put(unique(out, name), new ChangeRow(name, nameEn, v, null, new ChangeCharge(name, nameEn, c.getCostAmount(), c.getRemarks(), null, null)));
        }
        return out;
    }

    /**
     * 版本号显示：V1、V2
     *
     * @param v 版本号
     * @return 显示值
     */
    public static String version(Integer v) {
        return v == null ? null : "V" + v;
    }

    /**
     * 金额显示：两位小数
     *
     * @param v 金额
     * @return 显示值
     */
    public static String money(BigDecimal v) {
        return v == null ? null : v.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    /**
     * 数量显示：去掉末尾的 0
     *
     * @param v 数量
     * @return 显示值
     */
    public static String number(BigDecimal v) {
        return v == null ? null : v.stripTrailingZeros().toPlainString();
    }

    /**
     * 日期显示：yyyy-MM-dd
     *
     * @param date 日期
     * @return 显示值
     */
    public static String format(Date date) {
        return date == null ? null : DateUtil.format(date, DATE);
    }

    /* ---------- 对比 ---------- */

    private static List<ChangeItem> diff(OrderSnapshot before, OrderSnapshot after) {
        List<ChangeItem> out = new ArrayList<>();
        Set<String> keys = new LinkedHashSet<>(before.header().keySet());
        keys.addAll(after.header().keySet());
        for (String k : keys) {
            String b = before.header().get(k);
            String a = after.header().get(k);
            if (!same(b, a)) {
                out.add(item(HEADER, null, k, b, a));
            }
        }
        out.addAll(diffRows(PRODUCT, before.products(), after.products()));
        out.addAll(diffRows(CHARGE, before.charges(), after.charges()));
        return out;
    }

    private static List<ChangeItem> diffRows(String section, Map<String, ChangeRow> before, Map<String, ChangeRow> after) {
        List<ChangeItem> out = new ArrayList<>();
        for (Map.Entry<String, ChangeRow> e : after.entrySet()) {
            ChangeRow a = e.getValue();
            ChangeRow b = before.get(e.getKey());
            if (a.values().isEmpty()) {
                continue;
            }
            if (b == null) {
                out.add(new ChangeItem(ADDED, en(ADDED), section, en(section), a.label(), a.labelEn(), WHOLE_ROW, en(WHOLE_ROW),
                        null, null, summary(a, false), summary(a, true)));
                continue;
            }
            for (Map.Entry<String, String> v : a.values().entrySet()) {
                String old = b.values().get(v.getKey());
                if (!same(old, v.getValue())) {
                    out.add(item(section, a, v.getKey(), old, v.getValue()));
                }
            }
        }
        for (Map.Entry<String, ChangeRow> e : before.entrySet()) {
            ChangeRow r = e.getValue();
            if (!after.containsKey(e.getKey()) && !r.values().isEmpty()) {
                out.add(new ChangeItem(REMOVED, en(REMOVED), section, en(section), r.label(), r.labelEn(), WHOLE_ROW, en(WHOLE_ROW),
                        summary(r, false), summary(r, true), null, null));
            }
        }
        return out;
    }

    /** 改了一个字段的一项（变更前后的值中英文相同） */
    private static ChangeItem item(String section, ChangeRow row, String field, String before, String after) {
        return new ChangeItem(MODIFIED, en(MODIFIED), section, en(section), row == null ? null : row.label(), row == null ? null : row.labelEn(),
                field, en(field), before, before, after, after);
    }

    /** 新增、删除整行时的摘要：「产品数量 10 · 单价 5 · 金额 50」；英文版项名用英文 */
    private static String summary(ChangeRow row, boolean english) {
        return row.values().entrySet().stream()
                .filter(v -> CharSequenceUtil.isNotBlank(v.getValue()) && !NOT_IN_SUMMARY.contains(v.getKey()))
                .map(v -> (english ? en(v.getKey()) : v.getKey()) + " " + v.getValue())
                .collect(Collectors.joining(" · "));
    }

    /** 变更明细里改过的对象对应的行键（给变更后产品、费用打「修改」标记）；改了赠品数量时，带出来的赠品行也标上 */
    private static Set<String> changedKeys(List<ChangeItem> changes, String section, OrderSnapshot before, OrderSnapshot after,
                                           Function<OrderSnapshot, Map<String, ChangeRow>> rows) {
        if (before == null) {
            return Set.of();
        }
        Map<String, ChangeRow> afterRows = rows.apply(after);
        Set<String> labels = changes.stream().filter(c -> section.equals(c.section()) && MODIFIED.equals(c.kind()))
                .map(ChangeItem::target).collect(Collectors.toSet());
        Set<String> out = afterRows.entrySet().stream().filter(e -> labels.contains(e.getValue().label()))
                .map(Map.Entry::getKey).collect(Collectors.toCollection(LinkedHashSet::new));
        new ArrayList<>(out).forEach(k -> {
            if (afterRows.containsKey(k + WITH_GIFT)) {
                out.add(k + WITH_GIFT);
            }
        });
        return out;
    }

    /** 行的变更标记：上一版本没有是「新增」，改过是「修改」，没变为空；没有上一版本时都为空 */
    private static String mark(String key, Map<String, ChangeRow> before, Set<String> changed) {
        if (before == null) {
            return null;
        }
        String base = key.endsWith(WITH_GIFT) ? key.substring(0, key.length() - WITH_GIFT.length()) : key;
        if (!before.containsKey(base)) {
            return ADDED;
        }
        return changed.contains(key) ? MODIFIED : null;
    }

    private static String unique(Map<String, ChangeRow> rows, String key) {
        String k = key;
        for (int i = 2; rows.containsKey(k); i++) {
            k = key + "#" + i;
        }
        return k;
    }

    private static boolean same(String a, String b) {
        return Objects.equals(CharSequenceUtil.emptyToNull(CharSequenceUtil.trim(a)), CharSequenceUtil.emptyToNull(CharSequenceUtil.trim(b)));
    }

    private static String en(String zh) {
        return zh == null ? null : EN.getOrDefault(zh, zh);
    }
}
