package com.huake.erp.print.doc.declaration;

import com.huake.erp.print.schema.FieldType;
import com.huake.erp.print.schema.PrintField;

import java.math.BigDecimal;

/**
 * 报关单证的交易信息与结算
 *
 * @param tradeTerm         贸易术语
 * @param tradeMode         贸易方式
 * @param tradeNature       贸易性质
 * @param transport         运输方式
 * @param transportEn       运输方式（英文）
 * @param originCountry     原产国家
 * @param originPlace       原产地
 * @param goodsSource       境内货源地
 * @param shipmentCountry   出运国家
 * @param portOfLoading     装运港口
 * @param portOfLoadingEn   装运港口（英文）
 * @param destination       目的国家
 * @param destinationEn     目的国家（英文）
 * @param portOfDischarge   目的港口
 * @param portOfDischargeEn 目的港口（英文）
 * @param freight           运费
 * @param premium           保费
 * @param incidentals       杂费
 * @param creditNo          信用证号
 * @param creditDate        信用证日期
 * @param settlement        结算方式
 * @param settlementEn      结算方式（英文）
 * @param bankName          收款银行
 * @param bankAccount       银行账号
 * @param bankAddress       银行地址
 * @author kian
 * @since 2026-11-07
 */
public record DeclarationTrade(
        @PrintField(name = "贸易术语", nameEn = "Trade Terms") String tradeTerm,
        @PrintField(name = "贸易方式", nameEn = "Trade Mode") String tradeMode,
        @PrintField(name = "贸易性质", nameEn = "Trade Nature") String tradeNature,
        @PrintField(name = "运输方式", nameEn = "Shipping", en = true) String transport,
        String transportEn,
        @PrintField(name = "原产国家", nameEn = "Country of Origin") String originCountry,
        @PrintField(name = "原产地", nameEn = "Place of Origin") String originPlace,
        @PrintField(name = "境内货源地", nameEn = "Domestic Source") String goodsSource,
        @PrintField(name = "出运国家", nameEn = "Country of Shipment") String shipmentCountry,
        @PrintField(name = "装运港口", nameEn = "Port of Loading", en = true) String portOfLoading,
        String portOfLoadingEn,
        @PrintField(name = "目的国家", nameEn = "Destination", en = true) String destination,
        String destinationEn,
        @PrintField(name = "目的港口", nameEn = "Port of Discharge", en = true) String portOfDischarge,
        String portOfDischargeEn,
        @PrintField(name = "运费", nameEn = "Freight", type = FieldType.MONEY) BigDecimal freight,
        @PrintField(name = "保费", nameEn = "Insurance", type = FieldType.MONEY) BigDecimal premium,
        @PrintField(name = "杂费", nameEn = "Incidentals", type = FieldType.MONEY) BigDecimal incidentals,
        @PrintField(name = "信用证号", nameEn = "L/C No.") String creditNo,
        @PrintField(name = "信用证日期", nameEn = "L/C Date", type = FieldType.DATE) String creditDate,
        @PrintField(name = "结算方式", nameEn = "Payment", en = true) String settlement,
        String settlementEn,
        @PrintField(name = "收款银行", nameEn = "Bank") String bankName,
        @PrintField(name = "银行账号", nameEn = "Account No.") String bankAccount,
        @PrintField(name = "银行地址", nameEn = "Bank Address") String bankAddress) {
}
