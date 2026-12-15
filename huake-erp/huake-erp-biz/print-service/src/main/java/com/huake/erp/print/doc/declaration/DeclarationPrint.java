package com.huake.erp.print.doc.declaration;

import com.huake.erp.print.schema.FieldType;
import com.huake.erp.print.schema.PrintDoc;
import com.huake.erp.print.schema.PrintField;
import com.huake.erp.print.schema.PrintGroup;
import com.huake.erp.print.schema.PrintList;

import java.math.BigDecimal;
import java.util.List;

/**
 * 报关单证打印数据（2026-11-07）。一张报关单证打出六种文书：报关合同、商业发票、装箱单、报关单、报关委托书、申报要素。
 * 旧版每种文书一个模板类型；新版六种文书是同一单据下的六个模板，数据都来自这里（与旧版打印取数 getPrintDetail 同一口径）。
 *
 * @param code           单证编号
 * @param date           单证日期
 * @param saleNo         销售订单编号
 * @param customerPo     客户订单号
 * @param currency       币别
 * @param delivery       交货日期
 * @param follower       跟单员
 * @param followerEn     跟单员（英文；没填时同中文）
 * @param remark         备注
 * @param entrusting     委托方（本公司）
 * @param goodsSummary   货物名称（各产品名称以 / 连接）
 * @param hsSummary      海关编码（各产品以 / 连接）
 * @param qtySummary     数 / 重量（各产品数量单位）
 * @param packageSummary 包装情况（各包裹组包装单位）
 * @param cartons        总箱数
 * @param totalQty       装箱总数量
 * @param totalNet       总净重
 * @param totalGross     总毛重
 * @param totalVolume    总体积
 * @param productTotal   产品金额合计
 * @param chargeTotal    费用金额合计
 * @param total          合计金额
 * @param frontMark      正唛
 * @param sideMark       侧唛
 * @param customer       客户
 * @param salesUser      销售制单人（选择唛头对应的销售订单）
 * @param trade          交易信息
 * @param elements       报关要素
 * @param lines          产品
 * @param packing        装箱明细
 * @param declareItems   申报要素
 * @param charges        费用
 * @author kian
 * @since 2026-11-07
 */
@PrintDoc(code = "DECLARATION_DOCUMENTS", key = "customs")
public record DeclarationPrint(
        @PrintField(name = "单证编号", nameEn = "Document No.") String code,
        @PrintField(name = "单证日期", nameEn = "Date", type = FieldType.DATE) String date,
        @PrintField(name = "销售订单编号", nameEn = "Sales Order No.") String saleNo,
        @PrintField(name = "客户订单号", nameEn = "Customer PO") String customerPo,
        @PrintField(name = "币别", nameEn = "Currency") String currency,
        @PrintField(name = "交货日期", nameEn = "Delivery Date", type = FieldType.DATE) String delivery,
        @PrintField(name = "跟单员", nameEn = "Merchandiser", en = true) String follower,
        String followerEn,
        @PrintField(name = "备注", nameEn = "Remarks") String remark,
        @PrintField(name = "委托方", nameEn = "Consignor") String entrusting,
        @PrintField(name = "货物名称", nameEn = "Goods") String goodsSummary,
        @PrintField(name = "海关编码汇总", nameEn = "HS Codes") String hsSummary,
        @PrintField(name = "数（重）量", nameEn = "Quantity") String qtySummary,
        @PrintField(name = "包装情况", nameEn = "Packing") String packageSummary,
        @PrintField(name = "总箱数", nameEn = "Total CTNs", type = FieldType.NUMBER) Integer cartons,
        @PrintField(name = "装箱总数量", nameEn = "Total Qty", type = FieldType.NUMBER) BigDecimal totalQty,
        @PrintField(name = "总净重", nameEn = "Total N.W.", type = FieldType.NUMBER) BigDecimal totalNet,
        @PrintField(name = "总毛重", nameEn = "Total G.W.", type = FieldType.NUMBER) BigDecimal totalGross,
        @PrintField(name = "总体积", nameEn = "Total Meas.", type = FieldType.NUMBER) BigDecimal totalVolume,
        @PrintField(name = "产品金额合计", nameEn = "Goods Amount", type = FieldType.MONEY) BigDecimal productTotal,
        @PrintField(name = "费用金额合计", nameEn = "Charges", type = FieldType.MONEY) BigDecimal chargeTotal,
        @PrintField(name = "合计金额", nameEn = "Total Amount", type = FieldType.MONEY) BigDecimal total,
        @PrintField(name = "正唛", nameEn = "Front Mark") String frontMark,
        @PrintField(name = "侧唛", nameEn = "Side Mark") String sideMark,
        @PrintGroup(name = "客户", nameEn = "Buyer") DeclarationCustomer customer,
        @PrintGroup(name = "销售制单人", nameEn = "Sales") DeclarationSalesUser salesUser,
        @PrintGroup(name = "交易信息", nameEn = "Trade") DeclarationTrade trade,
        @PrintGroup(name = "报关要素", nameEn = "Declaration") DeclarationElements elements,
        @PrintList(name = "产品", nameEn = "Products") List<DeclarationLine> lines,
        @PrintList(name = "装箱明细", nameEn = "Packing List") List<DeclarationPacking> packing,
        @PrintList(name = "申报要素", nameEn = "Declaration Elements") List<DeclarationElementRow> declareItems,
        @PrintList(name = "费用", nameEn = "Charges") List<DeclarationCharge> charges) {
}
