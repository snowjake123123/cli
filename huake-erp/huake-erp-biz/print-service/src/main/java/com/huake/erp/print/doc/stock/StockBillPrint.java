package com.huake.erp.print.doc.stock;

import com.huake.erp.print.common.PrintText;
import com.huake.erp.print.schema.FieldType;
import com.huake.erp.print.schema.PrintField;
import com.huake.erp.print.schema.PrintList;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 仓储出入库单共用的打印数据（2026-11-07）：采购入库、销售出库、其他入库 / 出库、退货入库 / 出库等用同一套字段，
 * 一张单据没有的项为空。不标 @PrintDoc：几张单据共用，单据编码由各自的取数器给出（{@link StockLoader#docKey()}），根键都是 stock，
 * 所以同一套模板复制到另一张出入库单上也能直接用。
 *
 * @param code         单据编号
 * @param date         单据日期
 * @param businessType 业务类型
 * @param sourceType   源单类型
 * @param sourceCode   源单编号
 * @param saleOrder    销售订单编号
 * @param partner      往来单位（供货商 / 客户 / 企业）
 * @param warehouse    仓库
 * @param keeper       仓库管理员
 * @param keeperEn     仓库管理员（英文；没填时同中文）
 * @param follower     跟单员
 * @param followerEn   跟单员（英文；没填时同中文）
 * @param cooperation  协作人
 * @param cooperationEn 协作人（英文；没填时同中文）
 * @param inOutDate    出入库日期
 * @param carrier      承运商
 * @param trackingNo   物流单号
 * @param receiver     收件人
 * @param receiverTel  收件人电话
 * @param receiverAddr 收件地址
 * @param currency     币别
 * @param remark       备注
 * @param totalQty     数量合计
 * @param totalAmount  金额合计
 * @param lines        产品明细
 * @author kian
 * @since 2026-11-07
 */
public record StockBillPrint(
        @PrintField(name = "单据编号", nameEn = "No.") String code,
        @PrintField(name = "单据日期", nameEn = "Date", type = FieldType.DATE) String date,
        @PrintField(name = "业务类型", nameEn = "Type") String businessType,
        @PrintField(name = "源单类型", nameEn = "Source Type") String sourceType,
        @PrintField(name = "源单编号", nameEn = "Source No.") String sourceCode,
        @PrintField(name = "销售订单编号", nameEn = "Sales Order No.") String saleOrder,
        @PrintField(name = "往来单位", nameEn = "Partner") String partner,
        @PrintField(name = "仓库", nameEn = "Warehouse") String warehouse,
        @PrintField(name = "仓库管理员", nameEn = "Keeper", en = true) String keeper,
        String keeperEn,
        @PrintField(name = "跟单员", nameEn = "Merchandiser", en = true) String follower,
        String followerEn,
        @PrintField(name = "协作人", nameEn = "Assistant", en = true) String cooperation,
        String cooperationEn,
        @PrintField(name = "出入库日期", nameEn = "In/Out Date", type = FieldType.DATE) String inOutDate,
        @PrintField(name = "承运商", nameEn = "Carrier") String carrier,
        @PrintField(name = "物流单号", nameEn = "Tracking No.") String trackingNo,
        @PrintField(name = "收件人", nameEn = "Receiver") String receiver,
        @PrintField(name = "收件人电话", nameEn = "Tel") String receiverTel,
        @PrintField(name = "收件地址", nameEn = "Address") String receiverAddr,
        @PrintField(name = "币别", nameEn = "Currency") String currency,
        @PrintField(name = "备注", nameEn = "Remarks") String remark,
        @PrintField(name = "数量合计", nameEn = "Total Qty", type = FieldType.NUMBER) BigDecimal totalQty,
        @PrintField(name = "金额合计", nameEn = "Total Amount", type = FieldType.MONEY) BigDecimal totalAmount,
        @PrintList(name = "产品明细", nameEn = "Products") List<StockLine> lines) {

    /**
     * 只有中文的抬头（无币别）：人员英文名由 {@link StockLoader#english(StockBillPrint)} 补上
     *
     * @param code         单据编号
     * @param date         单据日期
     * @param businessType 业务类型
     * @param sourceType   源单类型
     * @param sourceCode   源单编号
     * @param saleOrder    销售订单编号
     * @param partner      往来单位
     * @param warehouse    仓库
     * @param keeper       仓库管理员
     * @param follower     跟单员
     * @param cooperation  协作人
     * @param inOutDate    出入库日期
     * @param carrier      承运商
     * @param trackingNo   物流单号
     * @param receiver     收件人
     * @param receiverTel  收件人电话
     * @param receiverAddr 收件地址
     * @param remark       备注
     * @param totalQty     数量合计
     * @param totalAmount  金额合计
     * @param lines        产品明细
     */
    @SuppressWarnings("java:S107")
    public StockBillPrint(String code, String date, String businessType, String sourceType, String sourceCode, String saleOrder, String partner,
                          String warehouse, String keeper, String follower, String cooperation, String inOutDate, String carrier, String trackingNo,
                          String receiver, String receiverTel, String receiverAddr, String remark, BigDecimal totalQty, BigDecimal totalAmount,
                          List<StockLine> lines) {
        this(code, date, businessType, sourceType, sourceCode, saleOrder, partner, warehouse, keeper, keeper, follower, follower, cooperation,
                cooperation, inOutDate, carrier, trackingNo, receiver, receiverTel, receiverAddr, null, remark, totalQty, totalAmount, lines);
    }

    /**
     * 只有中文的抬头（含币别）：人员英文名由 {@link StockLoader#english(StockBillPrint)} 补上
     *
     * @param code         单据编号
     * @param date         单据日期
     * @param businessType 业务类型
     * @param sourceType   源单类型
     * @param sourceCode   源单编号
     * @param saleOrder    销售订单编号
     * @param partner      往来单位
     * @param warehouse    仓库
     * @param keeper       仓库管理员
     * @param follower     跟单员
     * @param cooperation  协作人
     * @param inOutDate    出入库日期
     * @param carrier      承运商
     * @param trackingNo   物流单号
     * @param receiver     收件人
     * @param receiverTel  收件人电话
     * @param receiverAddr 收件地址
     * @param currency     币别
     * @param remark       备注
     * @param totalQty     数量合计
     * @param totalAmount  金额合计
     * @param lines        产品明细
     */
    @SuppressWarnings("java:S107")
    public StockBillPrint(String code, String date, String businessType, String sourceType, String sourceCode, String saleOrder, String partner,
                          String warehouse, String keeper, String follower, String cooperation, String inOutDate, String carrier, String trackingNo,
                          String receiver, String receiverTel, String receiverAddr, String currency, String remark, BigDecimal totalQty,
                          BigDecimal totalAmount, List<StockLine> lines) {
        this(code, date, businessType, sourceType, sourceCode, saleOrder, partner, warehouse, keeper, keeper, follower, follower, cooperation,
                cooperation, inOutDate, carrier, trackingNo, receiver, receiverTel, receiverAddr, currency, remark, totalQty, totalAmount, lines);
    }

    /**
     * 补上人员英文名（没填时同中文）
     *
     * @param users 姓名 → 英文名
     * @return 新的抬头
     */
    public StockBillPrint english(Map<String, String> users) {
        return new StockBillPrint(code, date, businessType, sourceType, sourceCode, saleOrder, partner, warehouse,
                keeper, PrintText.en(keeper, users.get(keeper)), follower, PrintText.en(follower, users.get(follower)),
                cooperation, PrintText.en(cooperation, users.get(cooperation)), inOutDate, carrier, trackingNo, receiver, receiverTel, receiverAddr,
                currency, remark, totalQty, totalAmount, lines);
    }
}
