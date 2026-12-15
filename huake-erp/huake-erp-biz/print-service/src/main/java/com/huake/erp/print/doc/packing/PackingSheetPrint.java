package com.huake.erp.print.doc.packing;

import com.huake.erp.print.schema.FieldType;
import com.huake.erp.print.schema.PrintDoc;
import com.huake.erp.print.schema.PrintField;
import com.huake.erp.print.schema.PrintList;

import java.math.BigDecimal;
import java.util.List;

/**
 * 拣配包装单打印数据（2026-11-07）：拣货产品清单 + 按包裹组的装箱明细 + 唛头
 *
 * @param code       单据编号
 * @param date       单据日期
 * @param sourceType 源单类型
 * @param sourceCode 源单编号
 * @param follower   跟单员
 * @param followerEn 跟单员（英文；没填时同中文）
 * @param remark     备注
 * @param frontMark  正唛
 * @param sideMark   侧唛
 * @param cartons    总箱数
 * @param totalNet   总净重
 * @param totalGross 总毛重
 * @param totalVolume 总体积
 * @param lines      产品
 * @param boxes      装箱明细
 * @param cartonList 箱贴记录（每个包裹组一条，标签按箱数复制成每箱一张）
 * @author kian
 * @since 2026-11-07
 */
@PrintDoc(code = "PACKING_SHEET", key = "packing")
public record PackingSheetPrint(
        @PrintField(name = "单据编号", nameEn = "No.") String code,
        @PrintField(name = "单据日期", nameEn = "Date", type = FieldType.DATE) String date,
        @PrintField(name = "源单类型", nameEn = "Source Type") String sourceType,
        @PrintField(name = "源单编号", nameEn = "Source No.") String sourceCode,
        @PrintField(name = "跟单员", nameEn = "Merchandiser", en = true) String follower,
        String followerEn,
        @PrintField(name = "备注", nameEn = "Remarks") String remark,
        @PrintField(name = "正唛", nameEn = "Front Mark") String frontMark,
        @PrintField(name = "侧唛", nameEn = "Side Mark") String sideMark,
        @PrintField(name = "总箱数", nameEn = "Total CTNs", type = FieldType.NUMBER) Integer cartons,
        @PrintField(name = "总净重", nameEn = "Total N.W.", type = FieldType.NUMBER) BigDecimal totalNet,
        @PrintField(name = "总毛重", nameEn = "Total G.W.", type = FieldType.NUMBER) BigDecimal totalGross,
        @PrintField(name = "总体积", nameEn = "Total Meas.", type = FieldType.NUMBER) BigDecimal totalVolume,
        @PrintList(name = "产品", nameEn = "Products") List<PackingLine> lines,
        @PrintList(name = "装箱明细", nameEn = "Packing List") List<PackingBox> boxes,
        @PrintList(name = "箱贴", nameEn = "Carton Labels", labelSource = true) List<PackingCarton> cartonList) {
}
