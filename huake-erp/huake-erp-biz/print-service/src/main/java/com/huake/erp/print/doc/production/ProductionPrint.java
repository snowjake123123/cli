package com.huake.erp.print.doc.production;

import com.huake.erp.print.schema.FieldType;
import com.huake.erp.print.schema.PrintDoc;
import com.huake.erp.print.schema.PrintField;
import com.huake.erp.print.schema.PrintList;

import java.math.BigDecimal;
import java.util.List;

/**
 * 生产订单（生产任务单）打印数据（2026-11-07）。内部单据：给生产部门排产、领料用，不含销售价格；
 * 物料的可用库存打印时现查（模板用到才查）。
 *
 * @param code          单据编号
 * @param date          单据日期
 * @param dept          生产部门
 * @param deptEn        生产部门（英文；没填时同中文）
 * @param delivery      预计交货日期
 * @param sourceType    源单类型（出口订单 / 内销订单）
 * @param sourceCode    源单编号
 * @param salesman      销售制单人
 * @param salesmanEn    销售制单人（英文；没填时同中文）
 * @param customerCode  客户编码
 * @param cooperation   协作人
 * @param cooperationEn 协作人（英文；没填时同中文）
 * @param remark        订单备注
 * @param productQty    生产数量合计
 * @param chargeTotal   费用金额合计
 * @param lines         产品信息
 * @param materials     物料信息
 * @param charges       费用信息
 * @author kian
 * @since 2026-11-07
 */
@PrintDoc(code = "PRODUCTION_TASK_SHEET", key = "production")
public record ProductionPrint(
        @PrintField(name = "单据编号", nameEn = "Order No.") String code,
        @PrintField(name = "单据日期", nameEn = "Date", type = FieldType.DATE) String date,
        @PrintField(name = "生产部门", nameEn = "Department", en = true) String dept,
        String deptEn,
        @PrintField(name = "预计交货日期", nameEn = "Due Date", type = FieldType.DATE) String delivery,
        @PrintField(name = "源单类型", nameEn = "Source Type") String sourceType,
        @PrintField(name = "源单编号", nameEn = "Source No.") String sourceCode,
        @PrintField(name = "销售制单人", nameEn = "Salesperson", en = true) String salesman,
        String salesmanEn,
        @PrintField(name = "客户编码", nameEn = "Customer No.") String customerCode,
        @PrintField(name = "协作人", nameEn = "Assistant", en = true) String cooperation,
        String cooperationEn,
        @PrintField(name = "订单备注", nameEn = "Remarks") String remark,
        @PrintField(name = "生产数量合计", nameEn = "Total Qty", type = FieldType.NUMBER) BigDecimal productQty,
        @PrintField(name = "费用金额合计", nameEn = "Charges", type = FieldType.MONEY) BigDecimal chargeTotal,
        @PrintList(name = "产品信息", nameEn = "Products") List<ProductionLine> lines,
        @PrintList(name = "物料信息", nameEn = "Materials") List<ProductionMaterial> materials,
        @PrintList(name = "费用信息", nameEn = "Charges") List<ProductionCharge> charges) {
}
