package com.huake.erp.print.doc.customform;

import com.huake.erp.print.schema.PrintDoc;
import com.huake.erp.print.schema.PrintField;
import com.huake.erp.print.schema.PrintList;
import com.huake.erp.print.schema.PrintMap;

import java.util.List;
import java.util.Map;

/**
 * 自定义表单申请单（我的申请）打印数据（2026-11-07）。每个表单的字段都不一样，两种用法：
 * <ul>
 *   <li>通用：表单字段输出成「字段名 + 字段值」列表（fields），一个模板打印所有表单；</li>
 *   <li>按表单排版（2026-11-09）：同样的字段按「字段名 → 值」放在 values 里，某个表单的模板把字段摆到固定位置（values.字段名），
 *   设计器按所选预览单据列出它的字段。</li>
 * </ul>
 * 审批记录走共用部分 approvals。
 *
 * @param formName   表单名称
 * @param code       单据编号
 * @param applyTime  申请时间
 * @param applicant  申请人
 * @param applicantEn 申请人（英文；没填时同中文）
 * @param dept       部门
 * @param deptEn     部门（英文；没填时同中文）
 * @param status     单据状态
 * @param flowState  审核状态
 * @param fields     表单字段（「字段名 + 字段值」列表）
 * @param values     表单字段（字段名 → 值；字段名里的「.」换成「·」）
 * @author kian
 * @since 2026-11-07
 */
@PrintDoc(code = "CUSTOM_FORM_APPLY", key = "form")
public record CustomFormApplyPrint(
        @PrintField(name = "表单名称", nameEn = "Form") String formName,
        @PrintField(name = "单据编号", nameEn = "No.") String code,
        @PrintField(name = "申请时间", nameEn = "Applied At") String applyTime,
        @PrintField(name = "申请人", nameEn = "Applicant", en = true) String applicant,
        String applicantEn,
        @PrintField(name = "部门", nameEn = "Department", en = true) String dept,
        String deptEn,
        @PrintField(name = "单据状态", nameEn = "Status") String status,
        @PrintField(name = "审核状态", nameEn = "Approval") String flowState,
        @PrintList(name = "表单字段", nameEn = "Fields") List<CustomFormField> fields,
        @PrintMap(name = "表单字段（按字段名）", nameEn = "Form Fields", hint = "按表单排版：先在上方「预览数据」选一张这个表单的申请单，这里会列出它的字段，拖到画布上固定位置")
        Map<String, String> values) {
}
