package com.huake.erp.print.doc.hr;

import com.huake.erp.print.schema.FieldType;
import com.huake.erp.print.schema.PrintDoc;
import com.huake.erp.print.schema.PrintField;

/**
 * 转正管理的打印数据（字段名与单据详情一致）
 *
 * @param code 单据编号
 * @param date 单据日期
 * @param applicant 申请人
 * @param applicantDept 申请人所属部门
 * @param flowState 审核状态
 * @param employee 员工姓名
 * @param employeeType 员工类型
 * @param dept 所属部门
 * @param post 岗位名称
 * @param regularStatus 转正状态
 * @param entryDate 入职日期
 * @param planDate 计划转正日期
 * @param probation 试用期
 * @param applyDate 申请转正日期
 * @param reason 申请事由
 * @author kian
 * @since 2026-11-18
 */
@PrintDoc(code = "EMPLOYEE_REGULAR", key = "regular")
public record EmployeeRegularPrint(
        @PrintField(name = "单据编号", nameEn = "No.") String code,
        @PrintField(name = "单据日期", nameEn = "Date", type = FieldType.DATE) String date,
        @PrintField(name = "申请人", nameEn = "Applicant") String applicant,
        @PrintField(name = "申请人所属部门", nameEn = "Applicant Dept.") String applicantDept,
        @PrintField(name = "审核状态", nameEn = "Approval") String flowState,
        @PrintField(name = "员工姓名", nameEn = "Employee") String employee,
        @PrintField(name = "员工类型", nameEn = "Employee Type") String employeeType,
        @PrintField(name = "所属部门", nameEn = "Department") String dept,
        @PrintField(name = "岗位名称", nameEn = "Position") String post,
        @PrintField(name = "转正状态", nameEn = "Status") String regularStatus,
        @PrintField(name = "入职日期", nameEn = "Onboard Date", type = FieldType.DATE) String entryDate,
        @PrintField(name = "计划转正日期", nameEn = "Planned Date", type = FieldType.DATE) String planDate,
        @PrintField(name = "试用期", nameEn = "Probation") String probation,
        @PrintField(name = "申请转正日期", nameEn = "Apply Date", type = FieldType.DATE) String applyDate,
        @PrintField(name = "申请事由", nameEn = "Reason") String reason) {
}
