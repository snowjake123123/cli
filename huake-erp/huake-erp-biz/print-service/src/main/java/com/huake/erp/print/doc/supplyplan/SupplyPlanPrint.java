package com.huake.erp.print.doc.supplyplan;

import com.huake.erp.print.schema.FieldType;
import com.huake.erp.print.schema.PrintDoc;
import com.huake.erp.print.schema.PrintField;
import com.huake.erp.print.schema.PrintGroup;
import com.huake.erp.print.schema.PrintList;

import java.math.BigDecimal;
import java.util.List;

/**
 * 供货计划单打印数据（2026-11-07）。内部单据：销售订单的每个产品按什么方式备货（库存 / 采购 / 生产 / 委外）、
 * 找哪个供货商、各备多少。一个产品可能拆成几个 SKU 备货，每个 SKU 一行，表格按行号合并产品各列。
 *
 * @param code        单据编号
 * @param date        单据日期
 * @param currency    币别
 * @param delivery    交货日期
 * @param shipment    出运日期
 * @param saleOrder   销售订单编号
 * @param saleType    销售类型（样品订单 / 新签订单 / 复购订单 / 赠品订单）
 * @param salesman    销售制单人
 * @param salesmanEn  销售制单人（英文；没填时同中文）
 * @param follower    跟单员
 * @param followerEn  跟单员（英文；没填时同中文）
 * @param cooperation 协作人
 * @param cooperationEn 协作人（英文；没填时同中文）
 * @param remark      备注
 * @param productQty  标品数量合计
 * @param customer    客户
 * @param lines       产品备货明细
 * @author kian
 * @since 2026-11-07
 */
@PrintDoc(code = "SUPPLY_PLAN", key = "plan")
public record SupplyPlanPrint(
        @PrintField(name = "单据编号", nameEn = "Plan No.") String code,
        @PrintField(name = "单据日期", nameEn = "Date", type = FieldType.DATE) String date,
        @PrintField(name = "币别", nameEn = "Currency") String currency,
        @PrintField(name = "交货日期", nameEn = "Delivery Date", type = FieldType.DATE) String delivery,
        @PrintField(name = "出运日期", nameEn = "Shipment Date", type = FieldType.DATE) String shipment,
        @PrintField(name = "销售订单编号", nameEn = "Sales Order No.") String saleOrder,
        @PrintField(name = "销售类型", nameEn = "Sales Type") String saleType,
        @PrintField(name = "销售制单人", nameEn = "Salesperson", en = true) String salesman,
        String salesmanEn,
        @PrintField(name = "跟单员", nameEn = "Merchandiser", en = true) String follower,
        String followerEn,
        @PrintField(name = "协作人", nameEn = "Assistant", en = true) String cooperation,
        String cooperationEn,
        @PrintField(name = "备注", nameEn = "Remarks") String remark,
        @PrintField(name = "标品数量合计", nameEn = "Total Qty", type = FieldType.NUMBER) BigDecimal productQty,
        @PrintGroup(name = "客户", nameEn = "Customer") SupplyPlanCustomer customer,
        @PrintList(name = "产品备货明细", nameEn = "Products") List<SupplyPlanLine> lines) {
}
