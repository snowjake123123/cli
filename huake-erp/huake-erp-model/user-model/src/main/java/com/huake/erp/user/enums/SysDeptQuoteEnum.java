package com.huake.erp.user.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 部门查询被引用的数据
 *
 * @author heyangyang
 * @since 2023-07-12
 */

@Getter
@AllArgsConstructor
public enum SysDeptQuoteEnum {

    BIZ_SALE_QUOTATION_SHEET("销售报价单", "biz_sale_quotation_sheet", "quotation_dept_id"),
    BIZ_EXPORT_ORDER_BASE("出口订单", "biz_export_order_base", "dept_id"),
    BIZ_DOMESTIC_ORDER_BASE("内销订单", "biz_domestic_order_base", "sale_department_id"),
    BIZ_SUPPLY_RETURN("生产退货单", "biz_supply_return", "dept_id"),
    FMS_EXPENSE_APPLY("费用报销单/差旅报销单", "fms_expense_apply", "dept_id"),
    FMS_BORROW_MONEY_BILL_BASE("借款单", "fms_borrow_money_bill_base", "dept_id"),
    FMS_REPAYMENT_BILL_BASE("还款单", "fms_repayment_bill_base", "dept_id"),
    FMS_PAYMENT_APPLY_BILL_BASE("付款申请单", "fms_payment_apply_bill_base", "dept_id"),
    FMS_REFUND_APPLY_BILL_BASE("退款申请单", "fms_refund_apply_bill_base", "dept_id"),
    FMS_INVOICING_APPLICATION("开票申请单", "fms_invoicing_application", "dept_id", false),
    FMS_OTHER_PAYMENT_DOCUMENTS("其他收付款单", "fms_other_payment_receipt", "dept_id"),
    HR_EMPLOYEE_FILE_BASE_INFO("员工档案", "hr_employee_file_base_info", "dept_id");

    /**
     * 三参构造：默认引用表存在 delete_flag 逻辑删除列
     *
     * @param desc       单子名称
     * @param tableName  表名称
     * @param fieldName  部门字段名称
     */
    SysDeptQuoteEnum(String desc, String tableName, String fieldName) {
        this(desc, tableName, fieldName, true);
    }

    /**
     * 单子名称
     */
    private final String desc;

    /**
     * 表名称
     */
    private final String tableName;

    /**
     * 字段名称
     */
    private final String fieldName;

    /**
     * 引用表是否存在 delete_flag 逻辑删除列；开票申请单为物理删除、无该列，拼接 delete_flag = 0 会导致 SQL 语法错误
     */
    private final boolean deleteFlagFilter;

}
