package com.huake.erp.print.doc.hr;

import com.huake.erp.print.schema.FieldType;
import com.huake.erp.print.schema.PrintDoc;
import com.huake.erp.print.schema.PrintField;

/**
 * 调动管理的打印数据（字段名与单据详情一致）
 *
 * @param code 单据编号
 * @param date 单据日期
 * @param applicant 申请人
 * @param applicantDept 申请人所属部门
 * @param flowState 审核状态
 * @param employee 员工姓名
 * @param employeeType 员工类型
 * @param transferType 调动类型
 * @param effectStatus 生效状态
 * @param effectDate 生效日期
 * @param dept 调动前所属部门
 * @param post 调动前所属岗位
 * @param afterDept 调动后所属部门
 * @param afterPost 调动后所属岗位
 * @param reason 调动事由
 * @author kian
 * @since 2026-11-18
 */
@PrintDoc(code = "EMPLOYEE_TRANSFER", key = "transfer")
public record EmployeeTransferPrint(
        @PrintField(name = "单据编号", nameEn = "No.") String code,
        @PrintField(name = "单据日期", nameEn = "Date", type = FieldType.DATE) String date,
        @PrintField(name = "申请人", nameEn = "Applicant") String applicant,
        @PrintField(name = "申请人所属部门", nameEn = "Applicant Dept.") String applicantDept,
        @PrintField(name = "审核状态", nameEn = "Approval") String flowState,
        @PrintField(name = "员工姓名", nameEn = "Employee") String employee,
        @PrintField(name = "员工类型", nameEn = "Employee Type") String employeeType,
        @PrintField(name = "调动类型", nameEn = "Transfer Type") String transferType,
        @PrintField(name = "生效状态", nameEn = "Effective Status") String effectStatus,
        @PrintField(name = "生效日期", nameEn = "Effective Date", type = FieldType.DATE) String effectDate,
        @PrintField(name = "调动前所属部门", nameEn = "From Dept.") String dept,
        @PrintField(name = "调动前所属岗位", nameEn = "From Position") String post,
        @PrintField(name = "调动后所属部门", nameEn = "To Dept.") String afterDept,
        @PrintField(name = "调动后所属岗位", nameEn = "To Position") String afterPost,
        @PrintField(name = "调动事由", nameEn = "Reason") String reason) {
}
