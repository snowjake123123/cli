package com.huake.erp.print.doc.hr;

import com.huake.erp.print.schema.FieldType;
import com.huake.erp.print.schema.PrintDoc;
import com.huake.erp.print.schema.PrintField;

/**
 * 入职管理的打印数据（字段名与单据详情一致）
 *
 * @param code 单据编号
 * @param date 单据日期
 * @param applicant 申请人
 * @param applicantDept 申请人所属部门
 * @param flowState 审核状态
 * @param employee 员工姓名
 * @param phone 联系电话
 * @param email 联系邮箱
 * @param idType 证件类型
 * @param idNo 证件号码
 * @param dept 所属部门
 * @param post 岗位名称
 * @param onboardDate   入职日期
 * @param onboardStatus 入职状态
 * @param cancelReason  取消原因
 * @param cancelDetail  取消详细原因
 * @param remark        入职备注
 * @author kian
 * @since 2026-11-18
 */
@PrintDoc(code = "EMPLOYEE_ONBOARD", key = "onboard")
public record EmployeeOnboardPrint(
        @PrintField(name = "单据编号", nameEn = "No.") String code,
        @PrintField(name = "单据日期", nameEn = "Date", type = FieldType.DATE) String date,
        @PrintField(name = "申请人", nameEn = "Applicant") String applicant,
        @PrintField(name = "申请人所属部门", nameEn = "Applicant Dept.") String applicantDept,
        @PrintField(name = "审核状态", nameEn = "Approval") String flowState,
        @PrintField(name = "员工姓名", nameEn = "Employee") String employee,
        @PrintField(name = "联系电话", nameEn = "Tel", guard = "base.phone") String phone,
        @PrintField(name = "联系邮箱", nameEn = "Email", guard = "base.personalEmail") String email,
        @PrintField(name = "证件类型", nameEn = "ID Type") String idType,
        @PrintField(name = "证件号码", nameEn = "ID No.", guard = "base.idNo") String idNo,
        @PrintField(name = "所属部门", nameEn = "Department") String dept,
        @PrintField(name = "岗位名称", nameEn = "Position") String post,
        @PrintField(name = "入职日期", nameEn = "Onboard Date", type = FieldType.DATE) String onboardDate,
        @PrintField(name = "入职状态", nameEn = "Onboard Status") String onboardStatus,
        @PrintField(name = "取消原因", nameEn = "Cancel Reason") String cancelReason,
        @PrintField(name = "取消详细原因", nameEn = "Cancel Details") String cancelDetail,
        @PrintField(name = "入职备注", nameEn = "Remarks") String remark) {
}
