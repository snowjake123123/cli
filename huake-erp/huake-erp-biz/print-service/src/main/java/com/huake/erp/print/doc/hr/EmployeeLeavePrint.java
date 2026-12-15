package com.huake.erp.print.doc.hr;

import com.huake.erp.print.schema.FieldType;
import com.huake.erp.print.schema.PrintDoc;
import com.huake.erp.print.schema.PrintField;

/**
 * 离职管理的打印数据（字段名与单据详情一致）
 *
 * @param code 单据编号
 * @param date 单据日期
 * @param applicant 申请人
 * @param applicantDept 申请人所属部门
 * @param flowState 审核状态
 * @param employee 员工姓名
 * @param dept 所属部门
 * @param post 岗位名称
 * @param employeeStatus 离职前员工状态
 * @param leaveStatus 离职状态
 * @param leaveDate 离职日期
 * @param handovers 工作交接人
 * @param leaveReason 离职原因
 * @param reasonDetail 离职详情
 * @param remark 离职备注
 * @author kian
 * @since 2026-11-18
 */
@PrintDoc(code = "EMPLOYEE_LEAVE", key = "leave")
public record EmployeeLeavePrint(
        @PrintField(name = "单据编号", nameEn = "No.") String code,
        @PrintField(name = "单据日期", nameEn = "Date", type = FieldType.DATE) String date,
        @PrintField(name = "申请人", nameEn = "Applicant") String applicant,
        @PrintField(name = "申请人所属部门", nameEn = "Applicant Dept.") String applicantDept,
        @PrintField(name = "审核状态", nameEn = "Approval") String flowState,
        @PrintField(name = "员工姓名", nameEn = "Employee") String employee,
        @PrintField(name = "所属部门", nameEn = "Department") String dept,
        @PrintField(name = "岗位名称", nameEn = "Position") String post,
        @PrintField(name = "离职前员工状态", nameEn = "Employee Status") String employeeStatus,
        @PrintField(name = "离职状态", nameEn = "Leave Status") String leaveStatus,
        @PrintField(name = "离职日期", nameEn = "Leave Date", type = FieldType.DATE) String leaveDate,
        @PrintField(name = "工作交接人", nameEn = "Handover To") String handovers,
        @PrintField(name = "离职原因", nameEn = "Reason") String leaveReason,
        @PrintField(name = "离职详情", nameEn = "Details") String reasonDetail,
        @PrintField(name = "离职备注", nameEn = "Remarks") String remark) {
}
