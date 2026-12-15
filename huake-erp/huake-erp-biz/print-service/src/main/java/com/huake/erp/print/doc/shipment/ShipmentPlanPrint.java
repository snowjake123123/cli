package com.huake.erp.print.doc.shipment;

import com.huake.erp.print.schema.FieldType;
import com.huake.erp.print.schema.PrintDoc;
import com.huake.erp.print.schema.PrintField;
import com.huake.erp.print.schema.PrintGroup;
import com.huake.erp.print.schema.PrintList;

import java.math.BigDecimal;
import java.util.List;

/**
 * 出运计划单（物流发货单）打印数据（2026-11-07）：出运信息、运输方案、唛头、产品与发货数量。
 *
 * @param code           单据编号
 * @param date           单据日期
 * @param saleOrder      销售订单编号
 * @param saleType       销售订单类型
 * @param delivery       交货日期
 * @param shipment       出运日期
 * @param portOfLoading  装运港口
 * @param portOfLoadingEn 装运港口（英文）
 * @param portOfDischarge 目的港口
 * @param portOfDischargeEn 目的港口（英文）
 * @param destination    目的国
 * @param destinationEn  目的国（英文）
 * @param declareCustoms 是否报关
 * @param declareCustomsEn 是否报关（英文；没填时同中文）
 * @param inspection     是否商检
 * @param inspectionEn   是否商检（英文；没填时同中文）
 * @param tradeMode      贸易方式
 * @param tradeNature    贸易性质
 * @param factoryDirect  是否工厂直发
 * @param factoryDirectEn 是否工厂直发（英文；没填时同中文）
 * @param currency       币别
 * @param amount         货值总金额
 * @param follower       跟单员
 * @param followerEn     跟单员（英文；没填时同中文）
 * @param remark         备注
 * @param frontMark      正唛
 * @param sideMark       侧唛
 * @param customer       客户
 * @param transport      运输方案
 * @param lines          产品信息
 * @author kian
 * @since 2026-11-07
 */
@PrintDoc(code = "LOGISTICS_INVOICES", key = "shipment")
public record ShipmentPlanPrint(
        @PrintField(name = "单据编号", nameEn = "Shipment No.") String code,
        @PrintField(name = "单据日期", nameEn = "Date", type = FieldType.DATE) String date,
        @PrintField(name = "销售订单编号", nameEn = "Sales Order No.") String saleOrder,
        @PrintField(name = "销售订单类型", nameEn = "Order Type") String saleType,
        @PrintField(name = "交货日期", nameEn = "Delivery Date", type = FieldType.DATE) String delivery,
        @PrintField(name = "出运日期", nameEn = "Shipment Date", type = FieldType.DATE) String shipment,
        @PrintField(name = "装运港口", nameEn = "Port of Loading", en = true) String portOfLoading,
        String portOfLoadingEn,
        @PrintField(name = "目的港口", nameEn = "Port of Discharge", en = true) String portOfDischarge,
        String portOfDischargeEn,
        @PrintField(name = "目的国", nameEn = "Destination", en = true) String destination,
        String destinationEn,
        @PrintField(name = "是否报关", nameEn = "Customs Declaration", en = true) String declareCustoms,
        String declareCustomsEn,
        @PrintField(name = "是否商检", nameEn = "Inspection", en = true) String inspection,
        String inspectionEn,
        @PrintField(name = "贸易方式", nameEn = "Trade Mode") String tradeMode,
        @PrintField(name = "贸易性质", nameEn = "Trade Nature") String tradeNature,
        @PrintField(name = "是否工厂直发", nameEn = "Factory Direct", en = true) String factoryDirect,
        String factoryDirectEn,
        @PrintField(name = "币别", nameEn = "Currency") String currency,
        @PrintField(name = "货值总金额", nameEn = "Total Value", type = FieldType.MONEY) BigDecimal amount,
        @PrintField(name = "跟单员", nameEn = "Merchandiser", en = true) String follower,
        String followerEn,
        @PrintField(name = "备注", nameEn = "Remarks") String remark,
        @PrintField(name = "正唛", nameEn = "Front Mark") String frontMark,
        @PrintField(name = "侧唛", nameEn = "Side Mark") String sideMark,
        @PrintGroup(name = "客户", nameEn = "Buyer") ShipmentCustomer customer,
        @PrintGroup(name = "运输方案", nameEn = "Shipping") ShipmentTransport transport,
        @PrintList(name = "产品信息", nameEn = "Products") List<ShipmentLine> lines) {
}
