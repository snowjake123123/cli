package com.huake.erp.business.service.currency;

import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import static com.huake.erp.business.service.currency.BaseCurrencyRecalcTable.table;

/**
 * 本位币切换重算表清单（GGXM-2285，TDD 6.1-6.4 全量）。
 *
 * <p>清单依据 2026-10-13 UAT 库勘查定稿：每表的主键/金额列/业务日期列/组织过滤列/
 * delete_flag 存在性均逐一核对。口径说明：</p>
 * <ul>
 *   <li>仅重算明确的本位语义列（base_currency_* / *_rmb / bc_* / 成本快照列），原币列
 *       （amount、pd_amount、borrow_amount、relation_amount、red_flushed_amount 等）
 *       一律不动；同表混合面额列按行拆段（rowFilter）限定，如 apply_amount 仅
 *       is_pur_expense=1 采购类行为本位币面额；部分本位语义列命名无标记
 *       （2026-10-14 第三轮代码维度审计补入：发票 un_invoiced_amount/invoiced_amount、
 *       手续费 trouble_charge、汇兑损益 exchange_gain_or_loss、冲销借款
 *       total_loan_write_off_currency_amount、出运计划/物流结算 bc_* 族），依据为
 *       写入链路取数全部来自本位币口径源列；</li>
 *   <li>无业务日期列或多态外键（biz_cost、biz_order_trans_plan）按 create_time 换算，
 *       属设计口径（偏差已在 TDD 8.3 记录）；</li>
 *   <li>明细表普遍无 org_id/delete_flag 列，组织过滤挂父表（别名 m），明细自身不做
 *       逻辑删除过滤（以父单据有效为准）；</li>
 *   <li>fms_apply_bill_relation_order 拆两段：apply_amount 仅 is_pur_expense=1 行为本位币
 *       面额（该标志仅在从采购订单生成申请单的路径置位，apply 取 PO 本位币差额；F-10
 *       采购分支 PO.base vs Σapply 要求与 base_currency_amount 同乘）；relation_amount
 *       为关联单原币（F-10 结算分支 relation vs apply 原币比较），不参与重算；
 *       fms_collection_claim 的 red_flushed_amount 为到账原币（红冲校验与 arrival_amount
 *       原币配对比较），同样移出重算列；</li>
 *   <li>wms_inventory_cost_pool 不在本清单：成本池金额以重算后 ACTIVE 成本层合计回写对齐
 *       （专用处理）；wms_inventory_cost_settlement 仅重述本位金额，换币前后值由批次审计保留，
 *       不追加库存业务调整行。</li>
 * </ul>
 *
 * @author 杨海生
 * @since 2026-10-13
 */
public final class BaseCurrencyRecalcTables {

    /**
     * 成本池仅用于专用对齐及恢复，不参与逐表汇率重算。
     */
    private static final BaseCurrencyRecalcTable COST_POOL = table(
            "wms_inventory_cost_pool", "id", "total_amount", "average_unit_cost").currencyColumn("currency");

    /**
     * 目标及生成参数采用同一切换开始日重述，预算年度、版本及分配关系不改变。
     */
    private static final String SALES_RESTATEMENT_DATE = "#{batch.startTime}";
    private static final int COLLECTION_CLAIM_TYPE = BizSourceBillTypeEnum.COLLECTION_CLAIM_FORM.getValue();
    private static final int FOREIGN_EXCHANGE_TO_BILL_TYPE = BizSourceBillTypeEnum.FOREIGN_EXCHANGE_TO_BILL.getValue();
    private static final int RECEIPT_TYPE = BizSourceBillTypeEnum.RECEIPT.getValue();

    private static final List<BaseCurrencyRecalcTable> TABLES = List.of(
            // ================= 销售订单域（明细表无 org/delete_flag，过滤挂主表） =================
            table("biz_domestic_order_base", "order_id",
                    "base_currency_total_product_amount", "base_currency_total_expenses_amount",
                    "base_currency_total_order_amount", "submit_date_rate").rateCurrency("t.currency_type")
                    .date("t.submit_date").billCode("t.order_code"),
            table("biz_domestic_order_base_version", "version_id",
                    "base_currency_total_product_amount", "base_currency_total_expenses_amount",
                    "base_currency_total_order_amount", "submit_date_rate").rateCurrency("t.currency_type")
                    .date("t.submit_date").billCode("t.order_code"),
            table("biz_domestic_order_product", "id",
                    "base_currency_tax_amount", "base_currency_product_amount")
                    .date("m.submit_date").billCode("m.order_code").noDeleteFlag()
                    .join("JOIN biz_domestic_order_base m ON m.order_id = t.order_id", "m.org_id"),
            table("biz_domestic_order_product_version", "id",
                    "base_currency_tax_amount", "base_currency_product_amount")
                    .date("m.submit_date").billCode("m.order_code").noDeleteFlag()
                    .join("JOIN biz_domestic_order_base_version m ON m.version_id = t.version_id", "m.org_id"),
            table("biz_export_order_base", "id",
                    "base_currency_total_product_amount", "base_currency_total_expenses_amount",
                    "base_currency_order_amount", "submit_date_rate").rateCurrency("t.currency_name")
                    .date("t.submit_date"),
            table("biz_export_order_base_version", "version_id",
                    "base_currency_total_product_amount", "base_currency_total_expenses_amount",
                    "base_currency_order_amount", "submit_date_rate").rateCurrency("t.currency_name")
                    .date("t.submit_date"),
            table("biz_export_order_product", "id",
                    "base_currency_order_amount", "base_currency_tax_amount", "base_currency_product_amount")
                    .date("m.submit_date").noDeleteFlag()
                    .join("JOIN biz_export_order_base m ON m.id = t.export_od_id", "m.org_id"),
            table("biz_export_order_product_version", "id",
                    "base_currency_order_amount", "base_currency_tax_amount", "base_currency_product_amount")
                    .date("m.submit_date").noDeleteFlag()
                    .join("JOIN biz_export_order_base_version m ON m.version_id = t.version_id", "m.org_id"),
            table("biz_ecommerce_order_base", "order_id",
                    "base_currency_total_product_amount", "base_currency_total_expenses_amount",
                    "base_currency_total_order_amount", "submit_date_rate").rateCurrency("t.currency_name")
                    .date("t.submit_date").billCode("t.order_code"),
            table("biz_sale_quotation_sheet", "quotation_id", "base_currency_amount")
                    .date("t.submit_date").billCode("t.sheet_code"),
            table("biz_sale_quotation_product", "id",
                    "base_currency_tax_amount", "base_currency_product_amount")
                    .date("m.submit_date").billCode("m.sheet_code").noDeleteFlag()
                    .join("JOIN biz_sale_quotation_sheet m ON m.quotation_id = t.quotation_id", "m.org_id"),
            table("biz_sale_reconciliation", "id", "base_currency_total_amount")
                    .date("t.create_time").billCode("t.order_code").noDeleteFlag(),

            // ================= 采购/费用/营销域 =================
            table("biz_purchase_order_base", "order_id", "base_currency_amount", "submit_date_rate").rateCurrency("t.currency_name")
                    .date("t.submit_date").billCode("t.order_code"),
            table("biz_purchase_order_base_version", "version_id", "base_currency_amount", "submit_date_rate").rateCurrency("t.currency_name")
                    .date("t.submit_date").billCode("t.order_code"),
            table("biz_purchase_order_product", "id",
                    "base_currency_tax_amount", "base_currency_product_amount", "base_currency_unit_price")
                    .date("m.submit_date").billCode("m.order_code").noDeleteFlag()
                    .join("JOIN biz_purchase_order_base m ON m.order_id = t.purchase_id", "m.org_id"),
            table("biz_purchase_order_product_version", "id",
                    "base_currency_tax_amount", "base_currency_product_amount", "base_currency_unit_price")
                    .date("m.submit_date").billCode("m.order_code").noDeleteFlag()
                    .join("JOIN biz_purchase_order_base_version m ON m.version_id = t.version_id", "m.org_id"),
            // 费用按挂靠单据的业务日期重算，父单日期缺失时再回退费用创建时间。
            table("biz_cost", "id", "base_currency_cost_amount")
                    .date(costOwnerDate(false)).fallbackDate("t.create_time")
                    .ownedBy(costOwnerOrg(false)).noDeleteFlag(),
            table("biz_cost_version", "id", "base_currency_cost_amount")
                    .date(costOwnerDate(true)).fallbackDate("t.create_time")
                    .ownedBy(costOwnerOrg(true)).noDeleteFlag(),
            table("biz_order_trans_plan", "id", "base_currency_amount")
                    .date("t.create_time").ownedBy("(SELECT m.org_id FROM biz_order_trans_plan_card m "
                            + "WHERE m.card_id = t.card_id AND m.tenant_id = t.tenant_id)").noDeleteFlag(),
            table("biz_order_trans_plan_edit_record", "id", "base_currency_amount")
                    .date("t.create_time").noDeleteFlag(),
            table("marketing_ad_apply", "apply_id", "base_currency_amount", "exchange_rate").rateCurrency("t.currency")
                    .date("t.apply_date").amountScale(2),
            table("marketing_ad_ledger", "ledger_id", "base_currency_amount")
                    .date("t.create_time").amountScale(2),
            table("marketing_ad_material", "material_id", "base_currency_amount")
                    .date("t.create_time").amountScale(2),

            // ================= 财务域-申请与付款 =================
            table("fms_payment_apply_bill_base", "bill_id", "base_currency_amount")
                    .date("t.submit_date").billCode("t.bill_code"),
            // 同表拆两段：apply_amount 仅 is_pur_expense=1 行（从采购订单生成申请单路径写入
            // PO 本位币差额）为本位币面额，须与 base_currency_amount 同乘保证 F-10 采购分支
            // PO.base vs Σapply 结论一致；其余行的 apply_amount 与 relation_amount 均为
            // 原币面额（F-10 结算分支 relation vs apply 原币比较），不参与重算
            table("fms_apply_bill_relation_order", "id", "apply_amount")
                    .date("m.submit_date").billCode("t.relation_code")
                    .rowFilter("t.is_pur_expense = 1")
                    .join("JOIN fms_payment_apply_bill_base m ON m.bill_id = t.bill_id", "t.org_id"),
            table("fms_apply_bill_relation_order", "id", "base_currency_amount")
                    .date("m.submit_date").billCode("t.relation_code")
                    .join("JOIN fms_payment_apply_bill_base m ON m.bill_id = t.bill_id", "t.org_id"),
            table("fms_payment_bill_base", "bill_id",
                    "base_currency_payable_amount", "base_currency_actually_amount")
                    .date("t.submit_date").billCode("t.bill_code"),
            table("fms_payment_relation_bill", "id", "relation_base_currency_amount")
                    .date("m.submit_date").billCode("t.relation_code").noDeleteFlag()
                    .join("JOIN fms_payment_bill_base m ON m.bill_id = t.bill_id", "m.org_id"),
            table("fms_other_payment_receipt", "id", "base_currency_amount")
                    .date("t.document_date"),
            table("fms_other_receipt_base", "id", "base_currency_amount")
                    .date("t.document_date"),
            table("fms_other_receipt_particulars", "id", "base_currency_amount")
                    .date("m.document_date").noDeleteFlag()
                    .join("JOIN fms_other_receipt_base m ON m.id = t.receipt_base_id", "t.org_id"),
            table("fms_borrow_money_bill_base", "bill_id", "base_currency_amount")
                    .date("t.bill_date").billCode("t.bill_code"),
            table("fms_expense_apply", "apply_id",
                    "total_base_currency_amount", "base_currency_amount", "total_loan_write_off_currency_amount")
                    .date("t.submit_date").billCode("t.apply_code"),
            table("fms_expense_apply_item", "item_id", "base_currency_amount")
                    .date("m.submit_date").noDeleteFlag()
                    .join("JOIN fms_expense_apply m ON m.apply_id = t.apply_id", "t.org_id"),
            table("fms_refund_apply_bill_base", "bill_id", "base_currency_amount")
                    .date("t.submit_date").billCode("t.bill_code"),

            // ================= 财务域-发票（明细表过滤挂发票主表） =================
            // un_invoiced/invoiced 为本位币口径快照（生成时取 PO/结算单/付款申请本位币列，
            // 开票额度校验 unInvoiced = base − invoiced 同源比值判定），与 rel 列同率重算保持恒等式
            table("fms_input_invoice", "invoice_id",
                    "rel_base_currency_amount", "un_invoiced_amount", "invoiced_amount", "rel_submit_date_rate").rateCurrency("t.rel_order_currency")
                    .dateForAmount("rel_submit_date_rate", "(SELECT COALESCE(s.submit_date, s.create_time) "
                            + "FROM biz_purchase_order_base s WHERE s.order_id = t.rel_order_id "
                            + "AND t.rel_order_type = 3 AND s.org_id = t.org_id AND s.tenant_id = t.tenant_id)", "NULL")
                    .date("t.bill_date").fallbackDate(inputInvoiceFallbackDate("t"))
                    .billCode("t.invoice_code").currencyColumn("rel_base_currency"),
            table("fms_input_invoice_relation_order", "id", "total_order_base_currency_amount")
                    .date("m.bill_date").fallbackDate(inputInvoiceFallbackDate("m"))
                    .billCode("t.source_order_code").noDeleteFlag()
                    .join("JOIN fms_input_invoice m ON m.invoice_id = t.invoice_id", "m.org_id"),
            table("fms_input_rel_card_product", "id",
                    "pd_base_currency_amount", "pd_base_currency_unit_amount")
                    .date("m.bill_date").fallbackDate(inputInvoiceFallbackDate("m"))
                    .billCode("t.pd_code").noDeleteFlag()
                    .join("JOIN fms_input_invoice m ON m.invoice_id = t.input_invoice_id", "t.org_id"),
            table("fms_input_rel_card_cost", "id", "cost_base_currency_amount")
                    .date("m.bill_date").fallbackDate(inputInvoiceFallbackDate("m")).noDeleteFlag()
                    .join("JOIN fms_input_invoice m ON m.invoice_id = t.input_invoice_id", "t.org_id"),
            // 开票通知主表无本位金额列，仅明细表重算
            table("fms_invoice_notification_rel_card", "id", "total_order_base_currency_amount")
                    .date("m.order_date").billCode("t.source_order_code").noDeleteFlag()
                    .currencyColumn("base_currency")
                    .join("JOIN fms_invoice_notification m ON m.invoice_id = t.invoice_id", "t.org_id"),
            table("fms_invoice_notification_rel_card_product", "id",
                    "pd_base_currency_amount", "pd_base_currency_unit_amount")
                    .date("m.order_date").billCode("t.pd_code").noDeleteFlag()
                    .join("JOIN fms_invoice_notification m ON m.invoice_id = t.invoice_id", "t.org_id"),
            table("fms_invoice_notification_rel_card_cost", "id", "cost_base_currency_amount")
                    .date("m.order_date").noDeleteFlag()
                    .join("JOIN fms_invoice_notification m ON m.invoice_id = t.invoice_id", "t.org_id"),
            table("fms_invoicing_application_card_product", "id",
                    "pd_base_currency_amount", "pd_base_currency_unit_amount")
                    .date("m.document_date").billCode("t.pd_code").noDeleteFlag()
                    .join("JOIN fms_invoicing_application m ON m.application_id = t.application_id", "t.org_id"),
            table("fms_invoicing_application_card_cost", "id", "cost_base_currency_amount")
                    .date("m.document_date").noDeleteFlag()
                    .join("JOIN fms_invoicing_application m ON m.application_id = t.application_id", "t.org_id"),
            table("fms_invoicing_application_relation_order_card", "id", "base_currency_amount", "source_submit_date_rate").rateCurrency("t.order_currency")
                    .dateForAmount("source_submit_date_rate", saleOrderDate("t.source_order_type", "t.source_order_id",
                            "t.org_id", "t.tenant_id"), "NULL")
                    .date("m.document_date").noDeleteFlag().currencyColumn("base_currency")
                    .join("JOIN fms_invoicing_application m ON m.application_id = t.application_id", "t.org_id"),
            // un_invoiced/invoiced 同进项口径：生成时取订单本位币总额，核销回写
            table("fms_output_invoice", "invoice_id",
                    "base_currency_amount", "un_invoiced_amount", "invoiced_amount", "sale_submit_date_rate").rateCurrency("t.order_currency")
                    .dateForAmount("sale_submit_date_rate", outputInvoiceOrderDate("t"), "NULL")
                    .date(outputInvoiceOrderDate("t")).fallbackDate("COALESCE(t.invoice_date, t.create_time)")
                    .billCode("t.invoice_code").currencyColumn("base_currency"),
            table("fms_output_rel_card_product", "id",
                    "pd_base_currency_amount", "pd_base_currency_unit_amount")
                    .date(outputInvoiceOrderDate("m")).fallbackDate("COALESCE(m.invoice_date, m.create_time)")
                    .billCode("t.pd_code").noDeleteFlag()
                    .join("JOIN fms_output_invoice m ON m.invoice_id = t.output_invoice_id", "t.org_id"),
            table("fms_output_rel_card_cost", "id", "cost_base_currency_amount")
                    .date(outputInvoiceOrderDate("m")).fallbackDate("COALESCE(m.invoice_date, m.create_time)").noDeleteFlag()
                    .join("JOIN fms_output_invoice m ON m.invoice_id = t.output_invoice_id", "t.org_id"),
            table("fms_output_invoice_relation_order_cost", "id", "base_currency_cost_amount")
                    .date(outputInvoiceOrderDate("m")).fallbackDate("COALESCE(m.invoice_date, m.create_time)").noDeleteFlag()
                    .join("JOIN fms_output_invoice m ON m.invoice_id = t.invoice_id", "m.org_id"),

            // ================= 财务域-收款认领 =================
            // red_flushed_amount 为到账原币面额（红冲校验 ifnull(red_flushed,0) <
            // arrival_amount 与到账原币配对比较，写入 negate(arrival) 为正确设计），移出重算列；
            // current_rate 为原币兑本位币，按到账日与金额同步重述；银行结汇汇率仍兑CNY，不参与切换。
            table("fms_collection_claim", "order_id",
                    "received_amount_rmb", "real_income_amount", "exchange_settlement_amount_sum", "trouble_charge", "current_rate")
                    .date("t.receive_date")
                    .dateForAmount("real_income_amount", collectionRealIncomeDate("t"),
                            collectionRealIncomeFallbackDate("t"))
                    .billCode("t.order_code"),
            // 结汇金额与手续费沿到账日；实收沿提交事实日；损益按新结汇金额减新实收金额重建。
            table("fms_collection_claim_relate", "id",
                    "exchange_settlement_amount", "trouble_charge", "exchange_gain_or_loss", "real_income_amount", "current_rate")
                    .date("m.receive_date")
                    .dateForAmount("real_income_amount", collectionRealIncomeDate("m"),
                            collectionRealIncomeFallbackDate("m"))
                    .noDeleteFlag().currencyColumn("standard_currency_name")
                    .join("JOIN fms_collection_claim m ON m.order_id = t.order_id", "m.org_id"),

            // ================= 销售目标域（金额白名单，系数、人数及月份不换算） =================
            table("sale_quota_company", "id",
                    "total_base_quota", "total_cost_quota", "total_task_quota",
                    "total_performance_quota", "total_challenge_quota",
                    "total_performance_quota_default", "total_challenge_quota_default",
                    "unassigned_task_quota", "unassigned_challenge_quota", "last_year_order_total", "last_year_receive_total")
                    .date(SALES_RESTATEMENT_DATE).fallbackDate(SALES_RESTATEMENT_DATE).ownedBy("t.org_id"),
            table("sale_quota_dept", "id",
                    "performance_quota", "challenge_quota", "performance_quota_default", "challenge_quota_default",
                    "allocated_quota", "unassigned_task_quota", "unassigned_challenge_quota",
                    "last_year_order_total", "last_year_receive_total")
                    .date(SALES_RESTATEMENT_DATE).fallbackDate(SALES_RESTATEMENT_DATE).ownedBy("t.org_id"),
            table("sale_quota_emp", "id",
                    "base_quota", "cost_quota", "performance_quota", "challenge_quota",
                    "performance_quota_confirm", "challenge_quota_confirm", "salary_performance_quota",
                    "growth_performance_quota", "allocated_quota", "unassigned_quota")
                    .date(SALES_RESTATEMENT_DATE).fallbackDate(SALES_RESTATEMENT_DATE).ownedBy("t.org_id"),
            table("sale_quota_param", "id", "monthly_salary", "last_year_receive_total_confirm")
                    .date(SALES_RESTATEMENT_DATE).fallbackDate(SALES_RESTATEMENT_DATE).ownedBy("t.org_id"),

            // ================= WMS/生产/统计域 =================
            table("wms_inventory_cost_layer", "id",
                    "original_amount", "remaining_amount", "unit_cost")
                    .date("t.effective_at").billCode("t.inbound_bill_code").currencyColumn("currency"),
            table("wms_inventory_cost_settlement", "id",
                    "original_business_amount", "inventory_cost_amount", "cost_variance_amount")
                    .date("t.inventory_effective_at"),
            // 退入成本按单据日期汇率换算；配置同时用于批次审计、组织校验和原值恢复。
            table("wms_sale_return_entry_product", "id", "entry_cost", "entry_unit_price")
                    .date("m.entry_date").billCode("m.bill_code").noDeleteFlag()
                    .rowFilter("(t.entry_cost IS NOT NULL OR t.entry_unit_price IS NOT NULL)")
                    .join("JOIN wms_sale_return_entry m ON m.entry_id = t.order_id "
                            + "AND m.tenant_id = t.tenant_id AND m.delete_flag = 0", "m.org_id")
                    .ownedBy("(SELECT p.org_id FROM wms_sale_return_entry p "
                            + "WHERE p.entry_id = t.order_id AND p.tenant_id = t.tenant_id)"),
            table("pm_production_return_entry_product", "id", "entry_cost", "entry_unit_price")
                    .date("m.entry_date").billCode("m.bill_code").noDeleteFlag()
                    .rowFilter("(t.entry_cost IS NOT NULL OR t.entry_unit_price IS NOT NULL)")
                    .join("JOIN pm_production_return_entry m ON m.entry_id = t.order_id "
                            + "AND m.tenant_id = t.tenant_id AND m.delete_flag = 0", "m.org_id")
                    .ownedBy("(SELECT p.org_id FROM pm_production_return_entry p "
                            + "WHERE p.entry_id = t.order_id AND p.tenant_id = t.tenant_id)"),
            table("wms_entry_product", "id",
                    "entry_unit_price", "entry_cost", "outbound_unit_price", "outbound_cost",
                    "cost_unit_price", "cost_value")
                    .date("m.submit_date").billCode("m.order_code").noDeleteFlag()
                    .join("JOIN biz_purchase_order_base m ON m.order_id = t.order_id", "m.org_id"),
            table("wms_outbound_delivery_product_sku", "outbound_delivery_product_sku_id",
                    "outbound_unit_price", "outbound_cost", "unit_price_FIFO", "cost_FIFO",
                    "unit_price_MWAM", "cost_MWAM", "giveaway_unit_price", "giveaway_outbound_cost")
                    .date("COALESCE(m.actual_shipping_date, m.bill_date)").noDeleteFlag()
                    .join("JOIN wms_outbound_delivery_product p ON p.outbound_delivery_product_id = t.outbound_delivery_product_id "
                            + "JOIN wms_outbound_delivery_base m ON m.bill_id = p.bill_id AND m.delete_flag = 0",
                            "m.org_id"),
            table("wms_return_outbound_delivery_product", "id",
                    "outbound_unit_price", "outbound_cost", "unit_price_FIFO", "unit_price_MWAM",
                    "cost_FIFO", "cost_MWAM")
                    .date("COALESCE(m.actual_shipping_date, m.bill_date)").billCode("m.bill_code").noDeleteFlag()
                    .join("JOIN wms_return_outbound_delivery m ON m.bill_id = t.bill_id", "m.org_id"),
            table("wms_other_out_product", "id", "outbound_unit_price", "outbound_cost")
                    .date("m.bill_date").billCode("t.pd_code").noDeleteFlag()
                    .join("JOIN wms_other_base m ON m.other_id = t.order_id", "m.org_id"),
            // 复合主键 (id, order_id)：第二列参与 keyset 定位，实际数据 id 唯一（2026-10 勘查）
            table("wms_store_product", "id",
                    "entry_unit_price", "entry_cost", "outbound_unit_price", "outbound_cost",
                    "unit_price_FIFO", "unit_price_MWAM", "cost_FIFO", "cost_MWAM")
                    .date("m.bill_date").billCode("t.pd_code").secondId("order_id").noDeleteFlag()
                    .join("JOIN wms_other_base m ON m.other_id = t.order_id", "m.org_id"),
            table("biz_production_order_product", "id", "material_cost", "cost", "warehouse_cost",
                    "base_currency_product_amount")
                    .date("m.submit_date").billCode("m.order_code").noDeleteFlag()
                    .join("JOIN biz_production_order_base m ON m.id = t.order_id AND m.tenant_id = t.tenant_id "
                            + "AND m.delete_flag = 0", "m.org_id")
                    .ownedBy("(SELECT m.org_id FROM biz_production_order_base m WHERE m.id = t.order_id "
                            + "AND m.tenant_id = t.tenant_id AND m.delete_flag = 0)"),
            table("pm_outsourcing_order_product", "product_id", "material_cost", "cost", "warehouse_cost")
                    .date("m.bill_date").billCode("m.bill_code").noDeleteFlag()
                    .join("JOIN pm_outsourcing_order m ON m.order_id = t.order_id AND m.delete_flag = 0", "m.org_id"),
            table("pm_production_entry_product", "id", "entry_cost", "entry_unit_price")
                    .date("p.submit_date").fallbackDate("p.create_time").billCode("p.order_code").noDeleteFlag()
                    .join("JOIN pm_production_entry e ON e.entry_id = t.order_id AND e.tenant_id = t.tenant_id "
                            + "AND e.delete_flag = 0 JOIN biz_production_order_base p ON p.id = e.source_bill_id "
                            + "AND p.tenant_id = e.tenant_id AND p.org_id = e.org_id AND p.delete_flag = 0 "
                            + "AND e.source_bill_type = 7", "e.org_id")
                    .ownedBy("(SELECT p.org_id FROM pm_production_entry e JOIN biz_production_order_base p "
                            + "ON p.id = e.source_bill_id AND p.tenant_id = e.tenant_id AND p.org_id = e.org_id "
                            + "AND p.delete_flag = 0 WHERE e.entry_id = t.order_id AND e.tenant_id = t.tenant_id "
                            + "AND e.delete_flag = 0 AND e.source_bill_type = 7)"),
            table("pm_outsourcing_entry_product", "id", "entry_cost", "entry_unit_price")
                    .date("p.bill_date").fallbackDate("p.create_time").billCode("p.bill_code").noDeleteFlag()
                    .join("JOIN pm_outsourcing_entry e ON e.entry_id = t.order_id AND e.tenant_id = t.tenant_id "
                            + "AND e.delete_flag = 0 AND e.source_bill_type = 112 "
                            + "JOIN pm_outsourcing_order p ON p.order_id = e.source_bill_id "
                            + "AND p.tenant_id = e.tenant_id AND p.org_id = e.org_id AND p.delete_flag = 0", "e.org_id")
                    .ownedBy("(SELECT p.org_id FROM pm_outsourcing_entry e JOIN pm_outsourcing_order p "
                            + "ON p.order_id = e.source_bill_id AND p.tenant_id = e.tenant_id AND p.org_id = e.org_id "
                            + "AND p.delete_flag = 0 WHERE e.entry_id = t.order_id AND e.tenant_id = t.tenant_id "
                            + "AND e.delete_flag = 0 AND e.source_bill_type = 112)"),
            table("pm_production_requisition_material", "material_id",
                    "outbound_unit_price", "outbound_cost", "unit_price_FIFO", "unit_price_MWAM",
                    "cost_FIFO", "cost_MWAM")
                    .date("m.bill_date").billCode("m.bill_code").noDeleteFlag()
                    .join("JOIN pm_production_requisition m ON m.requisition_id = t.requisition_id "
                            + "AND m.delete_flag = 0", "m.org_id"),
            table("pm_outsourcing_outbound_material", "material_id",
                    "outbound_unit_price", "outbound_cost", "unit_price_FIFO", "unit_price_MWAM",
                    "cost_FIFO", "cost_MWAM")
                    .date("m.bill_date").billCode("m.bill_code").noDeleteFlag()
                    .join("JOIN pm_outsourcing_outbound m ON m.outbound_id = t.outbound_id "
                            + "AND m.delete_flag = 0", "m.org_id"),
            // 库存流水表无 create_time 列也无父表可依，日期 NULL 兜底退化为自身 operate_time
            //（2026-10-14 dev1 首跑实证明细/流水类普遍无 create_time，兜底列改为按表解析）
            table("wms_inv_ibd_record", "ibd_id", "unit_price", "cost")
                    .date("t.operate_time").fallbackDate("t.operate_time").billCode("t.sale_order_code")
                    .ownedBy("(SELECT m.org_id FROM wms_inv_base m "
                            + "WHERE m.inv_id = t.inv_id AND m.tenant_id = t.tenant_id)").noDeleteFlag(),
            table("wms_inv_obd_record", "obd_id", "unit_price", "cost")
                    .date("t.operate_time").fallbackDate("t.operate_time").billCode("t.sale_order_code")
                    .ownedBy("(SELECT m.org_id FROM wms_inv_base m "
                            + "WHERE m.inv_id = t.inv_id AND m.tenant_id = t.tenant_id)").noDeleteFlag(),
            table("wms_express_trans", "trans_id", "base_currency_amount")
                    .date("t.trans_date").billCode("t.trans_code"),
            // ================= 出运计划/物流结算（2026-10-14 第三轮代码维度审计补入：
            // bc_* 前缀=本位币列（base currency 缩写），information_schema 列名模式扫描盲区，
            // 写入链路全部经 CurrencyRateConvertUtil.convert 落库；进项发票从物流结算单生成时
            // 取 bc_cost_amount 作未开票额度，漏算会传染发票） =================
            // bill_date 为毫秒时间戳 bigint（实体 Long，new Date(billDate)），FROM_UNIXTIME 还原
            table("wms_invoice_base", "invoice_id", "bc_amount")
                    .date("FROM_UNIXTIME(t.bill_date / 1000)").billCode("t.bill_code"),
            table("wms_invoice_product", "invoice_product_id", "bc_amount")
                    .date("FROM_UNIXTIME(m.bill_date / 1000)").noDeleteFlag()
                    .join("JOIN wms_invoice_base m ON m.invoice_id = t.invoice_id", "t.org_id"),
            table("wms_invoice_product_sku", "invoice_product_sku_id", "bc_amount")
                    .date("FROM_UNIXTIME(m.bill_date / 1000)").noDeleteFlag()
                    .join("JOIN wms_invoice_product p ON p.invoice_product_id = t.invoice_product_id "
                            + "JOIN wms_invoice_base m ON m.invoice_id = p.invoice_id", "t.org_id"),
            table("wms_settlement_base", "settlement_id", "bc_cost_amount")
                    .date("t.bill_date").billCode("t.bill_code"),
            table("wms_settlement_relate_orders", "relate_id",
                    "bc_amount", "bc_settlement_amount", "bc_apportioned_amount")
                    .date("m.bill_date").noDeleteFlag()
                    .join("JOIN wms_settlement_base m ON m.settlement_id = t.settlement_id", "m.org_id"),
            table("stat_time_order_collection", "id", "arrival_amount")
                    .date("t.receive_date").billCode("t.sale_order_code").noDeleteFlag()
                    .currencyColumn("standard_currency_name")
    );

    /**
     * 进项发票及明细共用日期兜底：先取发票创建时间，再追溯直接源单的真实日期。
     * 历史退货源表已更名，旧记录可从退货出库单追溯；多张出库单取最早业务日期。
     *
     * @param alias 发票主表别名（服务端固定为 t 或 m）
     * @return 日期 SQL 表达式
     */
    private static String inputInvoiceFallbackDate(String alias) {
        return """
                COALESCE(%1$s.create_time, CASE
                    WHEN %1$s.rel_order_type = 3 THEN
                        (SELECT COALESCE(s.order_date, s.create_time, s.submit_date)
                         FROM biz_purchase_order_base s
                         WHERE s.order_id = %1$s.rel_order_id
                           AND s.org_id = %1$s.org_id AND s.tenant_id = %1$s.tenant_id)
                    WHEN %1$s.rel_order_type = 24 THEN
                        (SELECT COALESCE(s.bill_date, s.create_time, s.submit_date)
                         FROM wms_settlement_base s
                         WHERE s.settlement_id = %1$s.rel_order_id
                           AND s.org_id = %1$s.org_id AND s.tenant_id = %1$s.tenant_id)
                    WHEN %1$s.rel_order_type = 26 THEN
                        (SELECT COALESCE(s.bill_date, s.create_time, s.submit_date)
                         FROM fms_payment_apply_bill_base s
                         WHERE s.bill_id = %1$s.rel_order_id
                           AND s.org_id = %1$s.org_id AND s.tenant_id = %1$s.tenant_id)
                    WHEN %1$s.rel_order_type IN (44, 45) THEN
                        (SELECT COALESCE(s.create_time, s.submit_date)
                         FROM fms_expense_apply s
                         WHERE s.apply_id = %1$s.rel_order_id AND s.bill_type = %1$s.rel_order_type
                           AND s.org_id = %1$s.org_id AND s.tenant_id = %1$s.tenant_id)
                    WHEN %1$s.rel_order_type = 40 THEN
                        (SELECT COALESCE(s.bill_date, s.create_time)
                         FROM biz_after_sales_order s
                         WHERE s.id = %1$s.rel_order_id
                           AND s.org_id = %1$s.org_id AND s.tenant_id = %1$s.tenant_id)
                    WHEN %1$s.rel_order_type = 41 THEN
                        (SELECT COALESCE(s.bill_date, s.create_time)
                         FROM biz_sale_return_order s
                         WHERE s.id = %1$s.rel_order_id
                           AND s.org_id = %1$s.org_id AND s.tenant_id = %1$s.tenant_id)
                    WHEN %1$s.rel_order_type IN (42, 43) THEN COALESCE(
                        (SELECT COALESCE(s.bill_date, s.create_time)
                         FROM biz_supply_return s
                         WHERE s.id = %1$s.rel_order_id AND s.bill_type = %1$s.rel_order_type
                           AND s.org_id = %1$s.org_id AND s.tenant_id = %1$s.tenant_id),
                        (SELECT MIN(COALESCE(s.bill_date, s.create_time, s.submit_date))
                         FROM wms_return_outbound_delivery s
                         WHERE s.source_order_id = %1$s.rel_order_id
                           AND s.source_order_type = %1$s.rel_order_type
                           AND s.org_id = %1$s.org_id AND s.tenant_id = %1$s.tenant_id))
                END)
                """.formatted(alias);
    }

    /**
     * 按费用类型定位源单据组织；版本费用同时校验版本和原单 ID，避免历史版本重复关联。
     * 保留已删除父单据的历史归属；未知类型或父记录缺失返回 NULL，由预检阻断。
     *
     * @param version 是否为历史版本费用
     * @return 组织解析 SQL，仅包含服务端常量
     */
    private static String costOwnerOrg(boolean version) {
        if (version) {
            return """
                    CASE
                        WHEN t.bill_type IN (3, 130) THEN
                            (SELECT m.org_id FROM biz_purchase_order_base_version m
                             WHERE m.version_id = t.version_id AND m.order_id = t.bill_id
                               AND m.tenant_id = t.tenant_id)
                        WHEN t.bill_type = 12 THEN
                            (SELECT m.org_id FROM biz_domestic_order_base_version m
                             WHERE m.version_id = t.version_id AND m.order_id = t.bill_id
                               AND m.tenant_id = t.tenant_id)
                        WHEN t.bill_type = 13 THEN
                            (SELECT m.org_id FROM biz_export_order_base_version m
                             WHERE m.version_id = t.version_id AND m.id = t.bill_id
                               AND m.tenant_id = t.tenant_id)
                    END
                    """;
        }
        return """
                CASE
                    WHEN t.bill_type = 2 THEN
                        (SELECT m.org_id FROM biz_sale_quotation_sheet m
                         WHERE m.quotation_id = t.bill_id AND m.tenant_id = t.tenant_id)
                    WHEN t.bill_type = 3 THEN
                        (SELECT m.org_id FROM biz_purchase_order_base m
                         WHERE m.order_id = t.bill_id AND m.tenant_id = t.tenant_id)
                    WHEN t.bill_type = 7 THEN
                        (SELECT m.org_id FROM biz_production_order_base m
                         WHERE m.id = t.bill_id AND m.tenant_id = t.tenant_id)
                    WHEN t.bill_type = 12 THEN
                        (SELECT m.org_id FROM biz_domestic_order_base m
                         WHERE m.order_id = t.bill_id AND m.tenant_id = t.tenant_id)
                    WHEN t.bill_type = 13 THEN
                        (SELECT m.org_id FROM biz_export_order_base m
                         WHERE m.id = t.bill_id AND m.tenant_id = t.tenant_id)
                    WHEN t.bill_type = 27 THEN
                        (SELECT m.org_id FROM wms_declaration_documents_base m
                         WHERE m.document_id = t.bill_id AND m.tenant_id = t.tenant_id)
                    WHEN t.bill_type = 112 THEN
                        (SELECT m.org_id FROM pm_outsourcing_order m
                         WHERE m.order_id = t.bill_id AND m.tenant_id = t.tenant_id)
                    WHEN t.bill_type IN (135, 136) THEN
                        (SELECT m.org_id FROM biz_ecommerce_order_base m
                         WHERE m.order_id = t.bill_id AND m.order_type = t.bill_type
                           AND m.tenant_id = t.tenant_id)
                END
                """;
    }

    /**
     * 按费用类型解析挂靠单据的估值日期；父单业务日期为空时回退到父单创建时间。
     *
     * @param version 是否为历史版本费用
     * @return 父单业务日期 SQL 表达式
     */
    private static String costOwnerDate(boolean version) {
        if (version) {
            return """
                    CASE
                        WHEN t.bill_type IN (3, 130) THEN
                            (SELECT COALESCE(m.submit_date, m.create_time) FROM biz_purchase_order_base_version m
                             WHERE m.version_id = t.version_id AND m.order_id = t.bill_id
                               AND m.tenant_id = t.tenant_id)
                        WHEN t.bill_type = 12 THEN
                            (SELECT COALESCE(m.submit_date, m.create_time) FROM biz_domestic_order_base_version m
                             WHERE m.version_id = t.version_id AND m.order_id = t.bill_id
                               AND m.tenant_id = t.tenant_id)
                        WHEN t.bill_type = 13 THEN
                            (SELECT COALESCE(m.submit_date, m.create_time) FROM biz_export_order_base_version m
                             WHERE m.version_id = t.version_id AND m.id = t.bill_id
                               AND m.tenant_id = t.tenant_id)
                    END
                    """;
        }
        return """
                CASE
                    WHEN t.bill_type = 2 THEN
                        (SELECT COALESCE(m.submit_date, m.create_time) FROM biz_sale_quotation_sheet m
                         WHERE m.quotation_id = t.bill_id AND m.tenant_id = t.tenant_id)
                    WHEN t.bill_type = 3 THEN
                        (SELECT COALESCE(m.submit_date, m.create_time) FROM biz_purchase_order_base m
                         WHERE m.order_id = t.bill_id AND m.tenant_id = t.tenant_id)
                    WHEN t.bill_type = 7 THEN
                        (SELECT COALESCE(m.submit_date, m.create_time) FROM biz_production_order_base m
                         WHERE m.id = t.bill_id AND m.tenant_id = t.tenant_id)
                    WHEN t.bill_type = 12 THEN
                        (SELECT COALESCE(m.submit_date, m.create_time) FROM biz_domestic_order_base m
                         WHERE m.order_id = t.bill_id AND m.tenant_id = t.tenant_id)
                    WHEN t.bill_type = 13 THEN
                        (SELECT COALESCE(m.submit_date, m.create_time) FROM biz_export_order_base m
                         WHERE m.id = t.bill_id AND m.tenant_id = t.tenant_id)
                    WHEN t.bill_type = 27 THEN
                        (SELECT COALESCE(m.document_date, m.create_time)
                         FROM wms_declaration_documents_base m
                         WHERE m.document_id = t.bill_id AND m.tenant_id = t.tenant_id)
                    WHEN t.bill_type = 112 THEN
                        (SELECT COALESCE(m.bill_date, m.create_time) FROM pm_outsourcing_order m
                         WHERE m.order_id = t.bill_id AND m.tenant_id = t.tenant_id)
                    WHEN t.bill_type IN (135, 136) THEN
                        (SELECT COALESCE(m.submit_date, m.create_time) FROM biz_ecommerce_order_base m
                         WHERE m.order_id = t.bill_id AND m.order_type = t.bill_type
                           AND m.tenant_id = t.tenant_id)
                END
                """;
    }

    /**
     * 销项业务金额复制自销售订单，重述日期必须沿用源单，不能按开票日重新估值。
     * 源单已软删仍保留原日期；源单不存在时由表配置兜底开票日及创建日。
     *
     * @param invoiceAlias 发票表服务端固定别名 t 或 m
     * @return 源销售订单提交日，缺失时取源单创建日
     */
    private static String outputInvoiceOrderDate(String invoiceAlias) {
        return saleOrderDate(invoiceAlias + ".sale_order_type", invoiceAlias + ".sale_order_id",
                invoiceAlias + ".org_id", invoiceAlias + ".tenant_id");
    }

    /**
     * 订单复制快照沿源订单提交日估值，不因开票申请日期重新选率。
     *
     * @param type 源单类型表达式
     * @param id 源单主键表达式
     * @param org 组织表达式
     * @param tenant 租户表达式
     * @return 原估值日期表达式，缺源单返回 NULL 并由预检阻断
     */
    private static String saleOrderDate(String type, String id, String org, String tenant) {
        return """
                CASE
                    WHEN %1$s = 12 THEN
                        (SELECT COALESCE(s.submit_date, s.create_time) FROM biz_domestic_order_base s
                         WHERE s.order_id = %2$s AND s.org_id = %3$s AND s.tenant_id = %4$s)
                    WHEN %1$s = 13 THEN
                        (SELECT COALESCE(s.submit_date, s.create_time) FROM biz_export_order_base s
                         WHERE s.id = %2$s AND s.org_id = %3$s AND s.tenant_id = %4$s)
                END
                """.formatted(type, id, org, tenant);
    }

    /**
     * 实收日期沿写入实收金额的 34/35 类单据；36 类红冲沿收款单来源回溯至原 34/35 类单据。
     *
     * @param alias 当前主表或认领明细父表别名
     * @return 实收金额事实日期表达式
     */
    private static String collectionRealIncomeDate(String alias) {
        return """
                CASE
                    WHEN %1$s.order_type = %4$d AND %1$s.source_bill_type IN (%2$d, %3$d) THEN
                        (SELECT source.submit_time FROM fms_collection_claim source
                         WHERE source.order_id = %1$s.source_bill_id
                           AND source.order_type = %1$s.source_bill_type
                           AND source.tenant_id = %1$s.tenant_id AND source.org_id = %1$s.org_id)
                    WHEN %1$s.order_type = %4$d AND %1$s.source_bill_type = %4$d THEN
                        (SELECT source_order.submit_time FROM fms_collection_claim receipt
                         JOIN fms_collection_claim source_order
                           ON source_order.order_id = receipt.source_bill_id
                          AND source_order.order_type = receipt.source_bill_type
                          AND source_order.tenant_id = receipt.tenant_id
                          AND source_order.org_id = receipt.org_id
                         WHERE receipt.order_id = %1$s.source_bill_id
                           AND receipt.order_type = %4$d
                           AND receipt.source_bill_type IN (%2$d, %3$d)
                           AND receipt.tenant_id = %1$s.tenant_id AND receipt.org_id = %1$s.org_id)
                    ELSE %1$s.submit_time
                END
                """.formatted(alias, COLLECTION_CLAIM_TYPE, FOREIGN_EXCHANGE_TO_BILL_TYPE, RECEIPT_TYPE);
    }

    /**
     * 有来源的收款单找不到源提交日时返回空值，让预检阻断；无来源收款单可退回自身创建日。
     *
     * @param alias 当前主表或认领明细父表别名
     * @return 实收金额日期兜底表达式
     */
    private static String collectionRealIncomeFallbackDate(String alias) {
        return """
                CASE
                    WHEN %1$s.order_type = %4$d AND %1$s.source_bill_type IN (%2$d, %3$d, %4$d) THEN NULL
                    ELSE %1$s.create_time
                END
                """.formatted(alias, COLLECTION_CLAIM_TYPE, FOREIGN_EXCHANGE_TO_BILL_TYPE, RECEIPT_TYPE);
    }

    private BaseCurrencyRecalcTables() {
    }

    /**
     * 判断随本位币切换的提交汇率及其下游复制快照。
     *
     * @param column 持久化列名
     * @return 是否为六位提交汇率
     */
    public static boolean isSubmitRateColumn(String column) {
        return Set.of("submit_date_rate", "rel_submit_date_rate", "sale_submit_date_rate", "source_submit_date_rate", "exchange_rate")
                .contains(column);
    }

    /**
     * 获取全量重算表清单（只读）。
     *
     * @return 表配置清单
     */
    public static List<BaseCurrencyRecalcTable> all() {
        return Collections.unmodifiableList(TABLES);
    }

    /**
     * 获取币别同步及恢复范围，专用成本池只同步标签，不参与通用金额换算。
     *
     * @return 配置了币别列的通用表及专用成本池
     */
    public static List<BaseCurrencyRecalcTable> currencyTables() {
        List<BaseCurrencyRecalcTable> tables = new ArrayList<>(TABLES.stream()
                .filter(cfg -> cfg.getCurrencySetColumn() != null).toList());
        tables.add(COST_POOL);
        return tables;
    }

    /**
     * 判断是否为需要逐行核对金额落库结果的退货退料表。
     *
     * @param cfg 重算表配置
     * @return 是否为退货退料金额表
     */
    public static boolean isReturnEntryCostTable(BaseCurrencyRecalcTable cfg) {
        return "wms_sale_return_entry_product".equals(cfg.getTableName())
                || "pm_production_return_entry_product".equals(cfg.getTableName());
    }

    /**
     * 判断是否为跟随组织本位币的销售目标或金额参数表。
     *
     * @param cfg 重算表配置
     * @return 是否为销售目标金额表
     */
    public static boolean isSaleQuota(BaseCurrencyRecalcTable cfg) {
        return Set.of("sale_quota_company", "sale_quota_dept", "sale_quota_emp", "sale_quota_param")
                .contains(cfg.getTableName());
    }

    /**
     * 获取需要校验父记录组织归属的表配置。
     *
     * @return 无 org_id 的重算表配置
     */
    public static List<BaseCurrencyRecalcTable> ownerScopedTables() {
        return TABLES.stream().filter(cfg -> cfg.getOwnerOrgExpression() != null).toList();
    }

    /**
     * 按表名查找配置，包含不参与通用重算的成本池恢复配置。
     *
     * @param tableName 业务表名
     * @return 表配置，不存在返回 null
     */
    public static BaseCurrencyRecalcTable byName(String tableName) {
        if (COST_POOL.getTableName().equals(tableName)) {
            return COST_POOL;
        }
        return TABLES.stream().filter(t -> t.getTableName().equals(tableName)).findFirst().orElse(null);
    }
}
