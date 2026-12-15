package com.huake.erp.model.base.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @author xiaokang
 * @since 2023-03-14
 */
@Getter
@AllArgsConstructor
public enum MessageKeyEnum {

    // ################## begin 聊天消息枚举，无需配置消息模板(message_template无需新增) ##################
    CHAT_MSG_SALE("CHAT_MSG", "销售询价消息提醒", true, BizSourceBillTypeEnum.SALES_INQUIRY_SHEET),
    CHAT_MSG_PURCHASE("CHAT_MSG_PURCHASE", "采购询价消息提醒", true, BizSourceBillTypeEnum.PURCHASE_INQUIRY_SHEET),
    CHAT_MSG_AFTER_SALE("CHAT_MSG_AFTER_SALE", "售后服务单消息提醒", true, BizSourceBillTypeEnum.AFTER_SALES_ORDER),
    CALC_DATA_OVER_MSG("CALC_DATA_OVER_MSG", "业务对账数据统计结束消息", false, null),
    INQ_CHAT_MSG_SALE("INQ_CHAT_MSG_SALE", "销售询价消息提醒", true, BizSourceBillTypeEnum.INQ_SALE_INQUIRY),
    INQ_CHAT_MSG_PURCHASE("INQ_CHAT_MSG_PURCHASE", "采购询价消息提醒", true, BizSourceBillTypeEnum.INQ_PUR_INQUIRY),
    // ################## end 聊天消息枚举，无需配置消息模板(message_template无需新增) ##################


    /**
     * 本位币切换成功，持久化系统通知，仅发送给发起人。
     */
    BASE_CURRENCY_SWITCH_SUCCESS_MSG("BASE_CURRENCY_SWITCH_SUCCESS_MSG", "本位币切换", false, null),
    /**
     * 本位币切换失败且未改金额或已恢复原值。
     */
    BASE_CURRENCY_SWITCH_FAILURE_MSG("BASE_CURRENCY_SWITCH_FAILURE_MSG", "本位币切换", false, null),
    RECEIPT_NOTICE_ORDER_MSG("RECEIPT_NOTICE_ORDER_MSG", "入库提醒单消息提醒", true, BizSourceBillTypeEnum.WAREHOUSING_REMINDER_SHEET),
    COLLECTION_CLAIM_MSG("COLLECTION_CLAIM_MSG", "收款认领消息提醒", true, BizSourceBillTypeEnum.COLLECTION_CLAIM_FORM),
    SCHEDULE_REMIND_MSG("SCHEDULE_REMIND_MSG", "日程提醒消息", false, BizSourceBillTypeEnum.SCHEDULE_REMIND),
    SCHEDULE_CUSTOMER_REMIND_MSG("SCHEDULE_CUSTOMER_REMIND_MSG", "日程客户跟进提醒消息", true, BizSourceBillTypeEnum.CUSTOMER),
    APPROVE_MSG("APPROVE_MSG", "审核消息提醒", true, null),
    COPY_MSG("COPY_MSG", "抄送消息提醒", true, null),
    APPROVE_URGING_MSG("APPROVE_URGING_MSG", "催办消息提醒", true, null),
    FILING_OVERDUE_MSG("FILING_OVERDUE_MSG", "备案逾期催办消息提醒", true, null),
    APPROVE_AGREED_MSG("APPROVE_AGREED_MSG", "审核通过消息提醒", true, null),
    APPROVE_REJECT_MSG("APPROVE_REJECT_MSG", "审核驳回消息提醒", true, null),
    APPROVE_REJECT_REASON_MSG("APPROVE_REJECT_REASON_MSG", "审核驳回消息提醒(带理由)", true, null),
    APPROVE_RETURN_MSG("APPROVE_RETURN_MSG", "审批拒绝消息提醒", true, null),
    CRM_HANDOVER_MSG("CRM_HANDOVER_MSG", "客户交接提醒", true, BizSourceBillTypeEnum.CUSTOMER),
    CRM_ABOUT_RELEASE_MSG("CRM_ABOUT_RELEASE_MSG", "客户即将释放提醒", true, BizSourceBillTypeEnum.CUSTOMER),
    CRM_AUTOMATIC_RELEASE_MSG("CRM_AUTOMATIC_RELEASE_MSG", "客户自动释放提醒", true, BizSourceBillTypeEnum.CUSTOMER),
    CRM_MANUAL_RELEASE_MSG("CRM_MANUAL_RELEASE_MSG", "客户手动释放提醒", true, BizSourceBillTypeEnum.CUSTOMER),
    NEW_MAIL_MSG("NEW_MAIL_MSG", "新邮件通知", true, BizSourceBillTypeEnum.MAIL),
    DISPENSE_NEW_MAIL_MSG("DISPENSE_NEW_MAIL_MSG", "新分发邮件通知", true, BizSourceBillTypeEnum.MAIL),
    UNDO_DISPENSE_NEW_MAIL_MSG("UNDO_DISPENSE_NEW_MAIL_MSG", "邮件取消分发通知", false, BizSourceBillTypeEnum.MAIL),
    CLUE_NEW_MAIL_MSG("CLUE_NEW_MAIL_MSG", "新线索邮件通知", true, BizSourceBillTypeEnum.MAIL),
    MERGER_NEW_MAIL_MSG("MERGER_NEW_MAIL_MSG", "新归并邮件通知", true, BizSourceBillTypeEnum.MAIL),
    MAIL_SEND_FAILED_MSG("MAIL_SEND_FAILED_MSG", "邮件发送失败通知", false, BizSourceBillTypeEnum.MAIL),
    MAIL_RELOAD_MSG("MAIL_RELOAD_MSG", "邮件刷新通知", false, BizSourceBillTypeEnum.MAIL),
    ORDER_CANCEL_TASK("ORDER_CANCEL_TASK", "订单作废待办变动通知", false, null),
    CRM_GUIDING_SUGGESTIONS_MSG("CRM_GUIDING_SUGGESTIONS_MSG", "客户指导建议提醒", true, BizSourceBillTypeEnum.CUSTOMER),
    CRM_TRANSACTION_THRESHOLD_MSG("CRM_TRANSACTION_THRESHOLD_MSG", "客户成交数量超出阈值提示", false, BizSourceBillTypeEnum.CUSTOMER),
    CRM_TRANSACTION_RELEASE_MSG("CRM_TRANSACTION_RELEASE_MSG", "客户数量超出阈值,自动释放客户", true, BizSourceBillTypeEnum.CUSTOMER),
    CRM_CHARGE_USER_MSG("CRM_CHARGE_USER_MSG", "客户数量超出阈值,自动移除分管人", false, BizSourceBillTypeEnum.CUSTOMER),
    CRM_CHARGE_CHANGE_MSG("CRM_CHARGE_CHANGE_MSG", "分管人变更", false, BizSourceBillTypeEnum.CUSTOMER),
    RISK_LOGIN_MSG("RISK_LOGIN_MSG", "风险登录提示", false, BizSourceBillTypeEnum.LOGIN_LOG),
    USER_REFRESH_MSG("USER_REFRESH_MSG", "用户资料刷新提示", false, BizSourceBillTypeEnum.USER_REFRESH),
    QUOTATION_BILL_MSG("QUOTATION_BILL_MSG", "报价单有效期提醒", true, BizSourceBillTypeEnum.SALES_QUOTATION_SHEET),
    DOMESTIC_BILL_MSG("DOMESTIC_BILL_MSG", "内销订单有效期提醒", true, BizSourceBillTypeEnum.DOMESTIC_ORDER),
    EXPORT_BILL_MSG("EXPORT_BILL_MSG", "出口订单有效期提醒", true, BizSourceBillTypeEnum.EXPORT_ORDER),
    SALE_ARRIVAL_NOTICE_MSG("SALE_ARRIVAL_NOTICE_MSG", "销售入库通知", true, BizSourceBillTypeEnum.ARRIVAL_NOTICE),
    SALE_PART_ARRIVAL_NOTICE_MSG("SALE_PART_ARRIVAL_NOTICE_MSG", "销售入库通知", true, BizSourceBillTypeEnum.ARRIVAL_NOTICE),
    SALE_ALL_ARRIVAL_NOTICE_MSG("SALE_ALL_ARRIVAL_NOTICE_MSG", "销售入库通知", true, BizSourceBillTypeEnum.ARRIVAL_NOTICE),
    PURCHASE_ARRIVAL_NOTICE_MSG("PURCHASE_ARRIVAL_NOTICE_MSG", "采购入库通知", true, BizSourceBillTypeEnum.ARRIVAL_NOTICE),
    PURCHASE_PART_ARRIVAL_NOTICE_MSG("PURCHASE_PART_ARRIVAL_NOTICE_MSG", "采购入库通知", true, BizSourceBillTypeEnum.ARRIVAL_NOTICE),
    PURCHASE_ALL_ARRIVAL_NOTICE_MSG("PURCHASE_ALL_ARRIVAL_NOTICE_MSG", "采购入库通知", true, BizSourceBillTypeEnum.ARRIVAL_NOTICE),
    PRODUCTION_ARRIVAL_NOTICE_MSG("PRODUCTION_ARRIVAL_NOTICE_MSG", "生产入库通知", true, BizSourceBillTypeEnum.ARRIVAL_NOTICE),
    PRODUCTION_PART_ARRIVAL_NOTICE_MSG("PRODUCTION_PART_ARRIVAL_NOTICE_MSG", "生产入库通知", true, BizSourceBillTypeEnum.ARRIVAL_NOTICE),
    PRODUCTION_ALL_ARRIVAL_NOTICE_MSG("PRODUCTION_ALL_ARRIVAL_NOTICE_MSG", "生产入库通知", true, BizSourceBillTypeEnum.ARRIVAL_NOTICE),
    OUTSOURCING_ARRIVAL_NOTICE_MSG("OUTSOURCING_ARRIVAL_NOTICE_MSG", "委外入库通知", true, BizSourceBillTypeEnum.ARRIVAL_NOTICE),
    OUTSOURCING_PART_ARRIVAL_NOTICE_MSG("OUTSOURCING_PART_ARRIVAL_NOTICE_MSG", "委外入库通知", true, BizSourceBillTypeEnum.ARRIVAL_NOTICE),
    OUTSOURCING_ALL_ARRIVAL_NOTICE_MSG("OUTSOURCING_ALL_ARRIVAL_NOTICE_MSG", "委外入库通知", true, BizSourceBillTypeEnum.ARRIVAL_NOTICE),
    SALE_RETURN_ARRIVAL_NOTICE_MSG("SALE_RETURN_ARRIVAL_NOTICE_MSG", "退货入库通知", true, BizSourceBillTypeEnum.ARRIVAL_NOTICE),
    SALE_RETURN_PART_ARRIVAL_NOTICE_MSG("SALE_RETURN_PART_ARRIVAL_NOTICE_MSG", "退货入库通知", true, BizSourceBillTypeEnum.ARRIVAL_NOTICE),
    SALE_RETURN_ALL_ARRIVAL_NOTICE_MSG("SALE_RETURN_ALL_ARRIVAL_NOTICE_MSG", "退货入库通知", true, BizSourceBillTypeEnum.ARRIVAL_NOTICE),
    MEETINGS_SAVED_AND_NOTIFIED("MEETINGS_SAVED_AND_NOTIFIED", "会议保存并通知", true, BizSourceBillTypeEnum.CONFERENCE),
    MEETING_CANCELLATION_MESSAGE_ALERT("MEETING_CANCELLATION_MESSAGE_ALERT", "会议取消消息提醒", true, BizSourceBillTypeEnum.CONFERENCE),
    MEETING_GENERATION_REMINDER("MEETING_GENERATION_REMINDER", "周期会议生成提醒", true, BizSourceBillTypeEnum.CONFERENCE),
    MEETING_REMINDER("MEETING_REMINDER", "会议提醒", true, BizSourceBillTypeEnum.CONFERENCE),
    CO_PLAN_UNBIND_MSG("CO_PLAN_UNBIND_MSG", "计划协同关联解除通知", true, BizSourceBillTypeEnum.PLAN_MANAGE),
    CO_TASK_UNBIND_MSG("CO_TASK_UNBIND_MSG", "任务协同关联解除通知", true, BizSourceBillTypeEnum.TASK),
    CO_CONFERENCE_UNBIND_MSG("CO_CONFERENCE_UNBIND_MSG", "会议协同关联解除通知", true, BizSourceBillTypeEnum.CONFERENCE),
    COLLECTION_CLAIM_FORM_SALE_COLLECTION_NOTICE("COLLECTION_CLAIM_FORM_SALE_COLLECTION_NOTICE", "收款认领单销售收款通知", true,
            BizSourceBillTypeEnum.COLLECTION_CLAIM_FORM),
    COLLECTION_CLAIM_FORM_PURCHASE_COLLECTION_NOTICE("COLLECTION_CLAIM_FORM_PURCHASE_COLLECTION_NOTICE", "收款认领单采购收款通知", true,
            BizSourceBillTypeEnum.COLLECTION_CLAIM_FORM),
    COLLECTION_CLAIM_FORM_SUPPLY_COLLECTION_NOTICE("COLLECTION_CLAIM_FORM_SUPPLY_COLLECTION_NOTICE", "收款认领单供货收款通知", true,
            BizSourceBillTypeEnum.COLLECTION_CLAIM_FORM),
    IN_QUALITY_INSPECTION_FINISH("IN_QUALITY_INSPECTION_FINISH", "入库检验完成通知", true, BizSourceBillTypeEnum.ENTRY_SHEET),
    OUT_QUALITY_INSPECTION_FINISH("OUT_QUALITY_INSPECTION_FINISH", "出库检验完成通知", true, BizSourceBillTypeEnum.PACKING_SHEET),
    CRM_CUSTOMER_RECEIVE_OLD_CHARGE_MSG("CRM_CUSTOMER_RECEIVE_OLD_CHARGE_MSG", "客户领取后原分管人通知", false, BizSourceBillTypeEnum.CUSTOMER),
    CRM_CUSTOMER_ALLOT_MSG("CRM_CUSTOMER_ALLOT_MSG", "客户分配通知", true, BizSourceBillTypeEnum.CUSTOMER),
    CLAIM_STATUS_CHANGE_MSG("CLAIM_STATUS_CHANGE_MSG", "单据状态变更", true, BizSourceBillTypeEnum.COLLECTION_CLAIM_FORM),
    SALE_INQUIRY_TO_RECEIVE("ADD_INQUIRY_TO_RECEIVE", "新增询价单提醒", true, BizSourceBillTypeEnum.SALES_INQUIRY_SHEET),
    PURCHASE_INQUIRY_TO_RECEIVE("PUR_INQUIRY_TO_RECEIVE", "新增询价单提醒", true, BizSourceBillTypeEnum.PURCHASE_INQUIRY_SHEET),
    OUTPUT_INVOICE_MSG("OUTPUT_INVOICE_MSG", "销项发票提醒", true, BizSourceBillTypeEnum.OUTPUT_INVOICE),
    PERF_SCHEME_APPROVAL_PASS_MSG("PERF_SCHEME_APPROVAL_PASS_MSG", "绩效方案", true, BizSourceBillTypeEnum.PERF_SCHEME),
    PERF_SCHEME_CANCEL_MSG("PERF_SCHEME_CANCEL_MSG", "绩效方案作废", true, BizSourceBillTypeEnum.PERF_SCHEME),
    PERF_PENDING_REVIEW_MSG("PERF_PENDING_REVIEW_MSG", "绩效待复审提醒", true, BizSourceBillTypeEnum.PERF_REVIEW),
    PERF_REVIEW_COMPLETED_MSG("PERF_REVIEW_COMPLETED_MSG", "绩效复审申诉完成提醒", true, BizSourceBillTypeEnum.PERF_REVIEW),
    PERF_REVIEW_OVERDUE_MSG("PERF_REVIEW_OVERDUE_MSG", "绩效复审逾期提醒", true, BizSourceBillTypeEnum.PERF_REVIEW),
    PERF_EVALUATION_OVERDUE_MSG("PERF_EVALUATION_OVERDUE_MSG", "绩效逾期预警", true, BizSourceBillTypeEnum.PERF_EVALUATION),
    PERF_EVALUATION_ANNOUNCEMENT_MSG("PERF_EVALUATION_ANNOUNCEMENT_MSG", "评估结束", true, BizSourceBillTypeEnum.PERF_EVALUATION),
    PERF_EVALUATION_EVALUATE_MSG("PERF_EVALUATION_EVALUATE_MSG", "绩效评估待评分", true, BizSourceBillTypeEnum.PERF_EVALUATION),
    PERF_EVALUATION_CANCEL_MSG("PERF_EVALUATION_CANCEL_MSG", "绩效评估作废", true, BizSourceBillTypeEnum.PERF_EVALUATION),
    PERF_EVALUATION_SCHEME_CANCEL_MSG("PERF_EVALUATION_SCHEME_CANCEL_MSG", "方案作废-绩效评估作废", true, BizSourceBillTypeEnum.PERF_EVALUATION),
    CANCEL_REJECT_MSG("CANCEL_REJECT_MSG", "作废驳回", true, null),
    CLOSE_REJECT_MSG("CLOSE_REJECT_MSG", "关闭驳回", true, null),
    ORDER_CHANGE_APPROVE_MSG("ORDER_CHANGE_APPROVE_MSG", "变更通过", true, null),
    ORDER_CHANGE_REJECT_MSG("ORDER_CHANGE_REJECT_MSG", "变更驳回", true, null),
    CANCEL_AGREE_MSG("CANCEL_AGREE_MSG", "作废成功", true, null),
    TENANT_EXPIRATION_REMINDER("TENANT_EXPIRATION_REMINDER", "租户到期提醒", false, null),
    CLOSE_AGREE_MSG("CLOSE_AGREE_MSG", "关闭成功", true, null),
    PRODUCT_HS_CODE_EXPIRE_MSG("PRODUCT_HS_CODE_EXPIRE_MSG", "过期提醒", true, BizSourceBillTypeEnum.PRODUCT_ARCHIVES),
    RECRUIT_PLAN_OVERDUE_MSG("RECRUIT_PLAN_OVERDUE_MSG", "招聘计划逾期预警", true, BizSourceBillTypeEnum.RECRUIT_PLAN),
    ENQUIRY_RECIPIENT_MSG("ENQUIRY_RECIPIENT_MSG", "询盘管理消息推送", true, BizSourceBillTypeEnum.ENQUIRY),
    CANCEL_INTERVIEW("CANCEL_INTERVIEW", "取消面试消息提醒", true, BizSourceBillTypeEnum.INTERVIEW_MANAGEMENT),
    INVITE_INTERVIEW("INVITE_INTERVIEW", "邀约面试消息提醒", true, BizSourceBillTypeEnum.INTERVIEW_MANAGEMENT),
    ORDER_REVOKE_CANCEL_SUBORDER_MSG("ORDER_REVOKE_CANCEL_SUBORDER_MSG", "订单撤回作废下游订单通知", true,
            BizSourceBillTypeEnum.EXPORT_ORDER),
    ORDER_REVOKE_DEL_SUBORDER_MSG("ORDER_REVOKE_DEL_SUBORDER_MSG", "订单撤回删除下游订单通知", true,
            BizSourceBillTypeEnum.EXPORT_ORDER),
    NEW_TASK_MSG("NEW_TASK", "新任务", true, null),
    TASK_EXPIRE_MSG("TASK_EXPIRE_MSG", "任务逾期提醒", true, null),
    BO_CLUE_BASE_RECORD_MSG("BO_CLUE_BASE_RECORD_MSG", "商机线索消息推送", true, BizSourceBillTypeEnum.CLUE),
    BO_CLUE_CANCEL_ALLOCATION_MSG("BO_CLUE_CANCEL_ALLOCATION_MSG", "商机线索取消分配", false, BizSourceBillTypeEnum.CLUE),
    BO_CLUE_SCHEDULE_MSG("BO_CLUE_SCHEDULE_MSG", "线索日程", true, BizSourceBillTypeEnum.CLUE),
    PAYMENT_APPLY_RETURN_MSG("PAYMENT_APPLY_RETURN_MSG", "付款申请单退回消息提醒", true, BizSourceBillTypeEnum.PAYMENT_APPLY_BILL),
    EXPENSE_APPLY_ORDER_RETURN_MSG("EXPENSE_APPLY_ORDER_RETURN_MSG", "费用报销单退回消息提醒", true, BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER),
    REFUND_APPLY_BILL_RETURN_MSG("REFUND_APPLY_BILL_RETURN_MSG", "退款申请单退回消息提醒", true, BizSourceBillTypeEnum.REFUND_APPLY_BILL),
    BORROW_MONEY_BILL_RETURN_MSG("BORROW_MONEY_BILL_RETURN_MSG", "借款单退回消息提醒", true, BizSourceBillTypeEnum.BORROW_MONEY_BILL),
    TRAVEL_EXPENSE_APPLY_ORDER_RETURN_MSG("TRAVEL_EXPENSE_APPLY_ORDER_RETURN_MSG", "差旅报销单退回消息提醒", true, BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER),
    INVOICING_APPLICATION_SEND_BACK_MSG("INVOICING_APPLICATION_SEND_BACK_MSG", "开票申请单退回提醒", true, BizSourceBillTypeEnum.INVOICING_APPLICATION),
    PUR_INQUIRY_QUOTED_REMINDER_MSG("PUR_INQUIRY_QUOTED_REMINDER_MSG", "采购询价单询价产品报价提醒", true, BizSourceBillTypeEnum.PURCHASE_INQUIRY_SHEET),
    SALE_INQUIRY_AGAIN_REMINDER_MSG("SALE_INQUIRY_AGAIN_REMINDER_MSG", "销售询价单重新询价提醒", true, BizSourceBillTypeEnum.PURCHASE_INQUIRY_SHEET),
    NEW_PLAN_MSG_MAIN("NEW_PLAN_MSG_MAIN", "新计划", true, BizSourceBillTypeEnum.PLAN_MANAGE),
    NEW_PLAN_MSG_JOIN("NEW_PLAN_MSG_JOIN", "新计划", true, BizSourceBillTypeEnum.PLAN_MANAGE),
    NEW_PLAN_MSG_REMIND("NEW_PLAN_MSG_REMIND", "新计划", true, BizSourceBillTypeEnum.PLAN_MANAGE),
    SALE_CANCEL_CLAIM_MSG("SALE_CANCEL_CLAIM_MSG", "单据状态变更", true,
            BizSourceBillTypeEnum.EXPORT_ORDER),
    PAYMENT_NOTICE_FOR_PURCHASE_ORDER_MSG("PAYMENT_NOTICE_FOR_PURCHASE_ORDER_MSG", "采购订单付款通知", true, BizSourceBillTypeEnum.PAYMENT_BILL),
    TODO_INQUIRY_PRODUCT_ALLOT_PUR_PREPARED_MSG("TODO_INQUIRY_PRODUCT_ALLOT_PUR_PREPARED_MSG", "待询价列表分配采购询价人消息提醒", true, BizSourceBillTypeEnum.SALES_INQUIRY_SHEET),
    TODO_INQUIRY_PRODUCT_CANCEL_ALLOT_PUR_PREPARED_MSG("TODO_INQUIRY_PRODUCT_CANCEL_ALLOT_PUR_PREPARED_MSG", "待询价列表取消分配采购询价人消息提醒", true, BizSourceBillTypeEnum.SALES_INQUIRY_SHEET),
    SALE_INQUIRY_NEW_INQUIRY_TASK_MSG("SALE_INQUIRY_NEW_INQUIRY_TASK_MSG", "销售询价单新的询价任务提醒", true, BizSourceBillTypeEnum.SALES_INQUIRY_SHEET),
    FORGET_PASSWORD_MSG("FORGET_PASSWORD_MSG", "管理员辅助验证", false, BizSourceBillTypeEnum.NONE),
    USER_REGISTER_SUCCESS("USER_REGISTER_SUCCESS", "用户注册成功提醒", true, BizSourceBillTypeEnum.ORG_USER),
    PAYMENT_BILL_SUBMIT_RELATION_CREATOR_MSG("PAYMENT_BILL_SUBMIT_RELATION_CREATOR_MSG", "付款单提交关联单据创建人消息提醒", true, BizSourceBillTypeEnum.PAYMENT_BILL),
    PAYMENT_BILL_RED_RESERVES_TRAVEL_EXPENSE_APPLY_BILL_MSG("PAYMENT_BILL_RED_RESERVES_TRAVEL_EXPENSE_APPLY_BILL_MSG", "付款单红冲下游差旅报销单提醒", true, BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER),
    PAYMENT_BILL_RED_RESERVES_EXPENSE_APPLY_BILL_MSG("PAYMENT_BILL_RED_RESERVES_EXPENSE_APPLY_BILL_MSG", "付款单红冲下游费用报销单提醒", true, BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER),
    PAYMENT_BILL_RED_RESERVES_PAYMENT_APPLY_BILL_MSG("PAYMENT_BILL_RED_RESERVES_PAYMENT_APPLY_BILL_MSG", "付款单红冲下游付款申请单提醒", true, BizSourceBillTypeEnum.PAYMENT_APPLY_BILL),
    PAYMENT_BILL_RED_RESERVES_REFUND_APPLY_BILL_MSG("PAYMENT_BILL_RED_RESERVES_REFUND_APPLY_BILL_MSG", "付款单红冲下游退款申请单提醒", true, BizSourceBillTypeEnum.REFUND_APPLY_BILL),
    PART_PAYMENT_BILL_RED_RESERVES_EXPENSE_APPLY_BILL_MSG("PART_PAYMENT_BILL_RED_RESERVES_EXPENSE_APPLY_BILL_MSG", "付款单部分红冲下游费用报销单提醒", true, BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER),
    PART_PAYMENT_BILL_RED_RESERVES_TRAVEL_EXPENSE_APPLY_BILL_MSG("PART_PAYMENT_BILL_RED_RESERVES_TRAVEL_EXPENSE_APPLY_BILL_MSG", "付款单部分红冲下游差旅报销单提醒", true, BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER),
    PART_PAYMENT_BILL_RED_RESERVES_PAYMENT_APPLY_BILL_MSG("PART_PAYMENT_BILL_RED_RESERVES_PAYMENT_APPLY_BILL_MSG", "付款单部分红冲下游付款申请单提醒", true, BizSourceBillTypeEnum.PAYMENT_APPLY_BILL),
    PART_PAYMENT_BILL_RED_RESERVES_REFUND_APPLY_BILL_MSG("PART_PAYMENT_BILL_RED_RESERVES_REFUND_APPLY_BILL_MSG", "付款单部分红冲下游退款申请单提醒", true, BizSourceBillTypeEnum.REFUND_APPLY_BILL),
    PURCHASE_ORDER_CANCEL_NOTICE_INPUT_INVOICE_MSG("PURCHASE_ORDER_CANCEL_NOTICE_INPUT_INVOICE_MSG", "采购订单作废通知进项发票消息提醒", true, BizSourceBillTypeEnum.INPUT_INVOICE),
    PAYMENT_BILL_RED_RESERVES_INPUT_INVOICE_MSG("PAYMENT_BILL_RED_RESERVES_INPUT_INVOICE_MSG", "付款单红冲下游进项发票提醒", true, BizSourceBillTypeEnum.INPUT_INVOICE),
    PURCHASE_ORDER_CANCEL_FOR_PAYMENT_BILL_MSG("PURCHASE_ORDER_CANCEL_FOR_PAYMENT_BILL_MSG", "采购订单作废给付款单制单人推送消息", true, BizSourceBillTypeEnum.PAYMENT_BILL),
    TENANT_OVER_CAPACITY_MSG("TENANT_OVER_CAPACITY_MSG", "租户超量提醒", false, BizSourceBillTypeEnum.NONE),
    PURCHASE_INQUIRY_ASSIGN_MSG("PURCHASE_INQUIRY_ASSIGN_MSG", "采购询价单分配提醒", true, BizSourceBillTypeEnum.INQ_PUR_INQUIRY),
    INQ_NEW_QUOTATION_PUSH_MSG("INQ_NEW_QUOTATION_PUSH_MSG", "销售询价单新报价提醒", true, BizSourceBillTypeEnum.INQ_SALE_INQUIRY),
    SALE_INQUIRY_DELETE_MSG("SALE_INQUIRY_DELETE_MSG", "销售询价单删除提醒", false, BizSourceBillTypeEnum.INQ_SALE_INQUIRY),
    INV_HIGH_INVENTORY_BACKLOG_WARNING("INV_HIGH_INVENTORY_BACKLOG_WARNING", "高库存积压预警", true, null),
    INV_LOW_INVENTORY_BACKLOG_WARNING("INV_LOW_INVENTORY_BACKLOG_WARNING", "低库存缺货预警", true, null),
    SALE_INQUIRY_PRODUCT_DELETE_MSG("SALE_INQUIRY_PRODUCT_DELETE_MSG", "销售询价单产品删除提醒", true, BizSourceBillTypeEnum.INQ_SALE_INQUIRY),
    ORDER_CHANGE_MSG("ORDER_CHANGE_MSG", "单据变更", true, null),
    ORDER_DELETE_MSG("ORDER_DELETE_MSG", "单据删除", true, null),
    ORDER_DELETE_REVOKE_MSG("ORDER_DELETE_REVOKE_MSG", "单据删除", true, null),
    EMPLOYEE_IMPROVEMENT_INVITATION("EMPLOYEE_IMPROVEMENT_INVITATION", "员工完善邀请", true, BizSourceBillTypeEnum.EMPLOYEE_FILE),
    EMPLOYEE_FILE_GENERATE_ERROR_MSG("EMPLOYEE_FILE_GENERATE_ERROR_MSG", "员工档案生成异常提醒", true, BizSourceBillTypeEnum.EMPLOYEE_ONBOARD),
    EMPLOYEE_ONBOARD_GENERATE_ERROR_MSG("EMPLOYEE_ONBOARD_GENERATE_ERROR_MSG", "员工入职生成异常提醒", true, BizSourceBillTypeEnum.OFFER_LETTER),
    EMPLOYEE_TRANSFER_EFFECTED_ERROR_MSG("EMPLOYEE_TRANSFER_EFFECTED_ERROR_MSG", "员工调动异常提醒", true, BizSourceBillTypeEnum.EMPLOYEE_TRANSFER),
    PENDING_INVOICE_MSG("PENDING_INVOICE_MSG", "待出运订单", true, BizSourceBillTypeEnum.WMS_INVOICE_SHEET),
    PENDING_DECLARATION_MSG("PENDING_DECLARATION_MSG", "待报关订单", true, BizSourceBillTypeEnum.DECLARATION_DOCUMENTS),
    PENDING_SUPPLY_PLAN_MSG("PENDING_SUPPLY_PLAN_MSG", "待供货订单", true, BizSourceBillTypeEnum.SUPPLY_PLAN),
    PENDING_PURCHASE_ORDER_MSG("PENDING_PURCHASE_ORDER_MSG", "待采购订单", true, BizSourceBillTypeEnum.PURCHASE_ORDER),
    TRANSPORT_TRACKING_NUMBER_MSG("TRANSPORT_TRACKING_NUMBER_MSG", "销售发货通知", true, BizSourceBillTypeEnum.OUTBOUND_SHEET),
    // 新版打印后台导出：下载地址放在 mailExtJson.printDownloadUrl（ql-print 地址，只能下载一次）
    PRINT_JOB_DONE_MSG("PRINT_JOB_DONE_MSG", "打印导出完成", false, null),
    PRINT_JOB_FAILED_MSG("PRINT_JOB_FAILED_MSG", "打印导出失败", false, null),
    // ################## begin 数据泄露风控（浏览量监控与梯次拦截） ##################
    // 注意：这三个 key 必须保留，message-service 的 /message/pushMessage 接口依赖 MessageKeyEnum
    // 按名称绑定 @RequestParam 枚举，缺失会导致风控站内信推送时参数转换失败（HTTP 400）。
    RISK_BROWSE_WARN_MSG("RISK_BROWSE_WARN_MSG", "数据浏览量预警提醒", false, BizSourceBillTypeEnum.NONE),
    RISK_BROWSE_BLOCK_MSG("RISK_BROWSE_BLOCK_MSG", "数据浏览量拦截提醒", false, BizSourceBillTypeEnum.NONE),
    RISK_BROWSE_UNLOCK_MSG("RISK_BROWSE_UNLOCK_MSG", "数据浏览量解锁提醒", false, BizSourceBillTypeEnum.NONE),
    // ################## end 数据泄露风控（浏览量监控与梯次拦截） ##################
    // 职级评估消息
    GRADE_EVALUATION_ASSIGN_MSG("GRADE_EVALUATION_ASSIGN_MSG", "职级评估分配通知", true, BizSourceBillTypeEnum.RANK_EVALUATION),
    GRADE_EVALUATION_SCORE_MSG("GRADE_EVALUATION_SCORE_MSG", "职级评估评分通知", true, BizSourceBillTypeEnum.RANK_EVALUATION),
    GRADE_EVALUATION_SCORE_ALL_MSG("GRADE_EVALUATION_SCORE_ALL_MSG", "职级评估全部评分完成通知", true, BizSourceBillTypeEnum.RANK_EVALUATION),
    GRADE_EVALUATION_CLOSE_MSG("GRADE_EVALUATION_CLOSE_MSG", "职级评估结果通知", true, BizSourceBillTypeEnum.RANK_EVALUATION),
    GRADE_EVALUATION_CLOSED_MSG("GRADE_EVALUATION_CLOSED_MSG", "职级评估关闭通知", true, BizSourceBillTypeEnum.RANK_EVALUATION),
    GRADE_EVALUATION_MEMBER_REPLACED_MSG("GRADE_EVALUATION_MEMBER_REPLACED_MSG", "职级评估评委变更通知", true, BizSourceBillTypeEnum.RANK_EVALUATION),
    ANNOUNCEMENT_PUSH_MSG("ANNOUNCEMENT_PUSH_MSG", "通知公告", true, BizSourceBillTypeEnum.ANNOUNCEMENT),
    OUTPUT_INVOICE_FOR_SALES_ORDER_CANCEL("OUTPUT_INVOICE_FOR_SALES_ORDER_CANCEL", "销售订单作废 销项发票提醒", true, BizSourceBillTypeEnum.OUTPUT_INVOICE),
    OUTPUT_INVOICE_DELETE_FOR_SALES_ORDER_REVOKE("OUTPUT_INVOICE_DELETE_FOR_SALES_ORDER_REVOKE", "销售订单撤回 销项发票删除提醒", true, BizSourceBillTypeEnum.OUTPUT_INVOICE),
    INPUT_INVOICE_FOR_REL_ORDER_CANCEL("INPUT_INVOICE_FOR_REL_ORDER_CANCEL", "单据作废/变更/撤回/关闭 进项发票标记提醒", true, BizSourceBillTypeEnum.INPUT_INVOICE),
    INPUT_INVOICE_DELETE_FOR_REL_ORDER_REVOKE("INPUT_INVOICE_DELETE_FOR_REL_ORDER_REVOKE", "单据作废/变更/撤回 进项发票删除提醒", true, BizSourceBillTypeEnum.INPUT_INVOICE),
    INPUT_INVOICE_MARK_FOR_REL_ORDER_WRITE_OFF("INPUT_INVOICE_MARK_FOR_REL_ORDER_WRITE_OFF", "付款单红冲 进项发票标记提醒", true, BizSourceBillTypeEnum.INPUT_INVOICE),
    // ################## begin 考勤打卡 ##################
    HR_ATT_PUNCH_AUTO_RESULT_MSG("HR_ATT_PUNCH_AUTO_RESULT_MSG", "打卡结果", false, null),
    HR_ATT_CONFIRM_SEND_MSG("HR_ATT_CONFIRM_SEND_MSG", "考勤确认提醒", false, BizSourceBillTypeEnum.ATTENDANCE_CONFIRM),
    // ################## end 考勤打卡 ##################

    // 面谈管理消息
    HR_TALK_SIGN_CONFIRM_MSG("HR_TALK_SIGN_CONFIRM_MSG", "面谈确认", true, BizSourceBillTypeEnum.HR_TALK),
    HR_TALK_SIGNED_MSG("HR_TALK_SIGNED_MSG", "面谈确认", true, BizSourceBillTypeEnum.HR_TALK),
    HR_TALK_REJECT_MSG("HR_TALK_REJECT_MSG", "面谈确认", true, BizSourceBillTypeEnum.HR_TALK),
    HR_TALK_FINISH_MSG("HR_TALK_FINISH_MSG", "面谈确认", true, BizSourceBillTypeEnum.HR_TALK),
    HR_TALK_CANCEL_MSG("HR_TALK_CANCEL_MSG", "面谈取消", true, BizSourceBillTypeEnum.HR_TALK),
    HR_TALK_GENERATE_MSG("HR_TALK_GENERATE_MSG", "面谈任务", true, BizSourceBillTypeEnum.HR_TALK),
    // ################## begin 工作报告中心 ##################
    WR_DEADLINE_24H_REMIND_MSG("WR_DEADLINE_24H_REMIND_MSG", "工作报告截止前24小时提醒", true, BizSourceBillTypeEnum.NONE),
    WR_DEADLINE_2H_REMIND_MSG("WR_DEADLINE_2H_REMIND_MSG", "工作报告截止前2小时提醒", true, BizSourceBillTypeEnum.NONE),
    WR_DEADLINE_30M_REMIND_MSG("WR_DEADLINE_30M_REMIND_MSG", "工作报告截止前30分钟提醒", true, BizSourceBillTypeEnum.NONE),
    WR_DEADLINE_REMIND_MSG("WR_DEADLINE_REMIND_MSG", "工作报告截止提醒", true, BizSourceBillTypeEnum.NONE),
    WR_OVERDUE_REMIND_MSG("WR_OVERDUE_REMIND_MSG", "工作报告逾期提醒", true, BizSourceBillTypeEnum.NONE),
    WR_RECORD_SUBMIT_MSG("WR_RECORD_SUBMIT_MSG", "工作报告提交通知", true, BizSourceBillTypeEnum.NONE),
    WR_RECORD_REVIEW_MSG("WR_RECORD_REVIEW_MSG", "工作报告审阅/退回通知", true, BizSourceBillTypeEnum.NONE),
    // ################## end 工作报告中心 ##################
    SALE_ORDER_INVOICE_FINISHED_MSG("SALE_ORDER_INVOICE_FINISHED_MSG", "销售订单开票完成通知", true, null);

    public static final Map<String, MessageKeyEnum> KEY_MAP = Arrays.stream(values())
            .collect(Collectors.toMap(MessageKeyEnum::getMsgKey, Function.identity()));

    /**
     * 审批流程key 这些消息需要特殊处理一下 租户下的所有组织都可以提示消息
     */
    public static final List<String> APPROVE_MESSAGE_KEY_LIST = Arrays.asList(APPROVE_MSG.msgKey, COPY_MSG.msgKey,
            APPROVE_URGING_MSG.msgKey, APPROVE_AGREED_MSG.msgKey, APPROVE_REJECT_MSG.msgKey,
            APPROVE_REJECT_REASON_MSG.msgKey, APPROVE_RETURN_MSG.msgKey);
    /**
     * 消息类型
     */
    private final String msgKey;
    /**
     * 消息标题
     */
    private final String msgTitle;
    /**
     * 是否跳转
     */
    private final Boolean isJump;
    /**
     * 单据枚举
     */
    private final BizSourceBillTypeEnum billTypeEnum;

    /**
     * 获取消息title
     *
     * @param msgKey 消息key
     * @return msgTitle
     */
    public static String parseMsgTitle(String msgKey) {
        if (KEY_MAP.containsKey(msgKey)) {
            return KEY_MAP.get(msgKey).getMsgTitle();
        }
        return null;
    }

    /**
     * 获取消息title
     *
     * @param msgKey 消息key
     * @return msgTitle
     */
    public static MessageKeyEnum getEnumByKey(String msgKey) {
        if (KEY_MAP.containsKey(msgKey)) {
            return KEY_MAP.get(msgKey);
        }
        return null;
    }

    /**
     * 检查枚举合法性
     *
     * @param messageKeyEnum 角色类型
     */
    public static void checkMsgEnum(MessageKeyEnum messageKeyEnum) {
        if (!KEY_MAP.containsValue(messageKeyEnum)) {
            throw new IllegalArgumentException("非法的MessageKey");
        }
    }

    private static final List<MessageKeyEnum> APP_SUPPORT_MESSAGE_PUSH_KEYS = Arrays.asList(
            MessageKeyEnum.CRM_CUSTOMER_ALLOT_MSG,
            MessageKeyEnum.QUOTATION_BILL_MSG,
            MessageKeyEnum.DOMESTIC_BILL_MSG,
            MessageKeyEnum.EXPORT_BILL_MSG,
            MessageKeyEnum.CRM_TRANSACTION_THRESHOLD_MSG,
            MessageKeyEnum.CRM_CHARGE_USER_MSG,
            MessageKeyEnum.CRM_TRANSACTION_RELEASE_MSG,
            MessageKeyEnum.NEW_MAIL_MSG,
            MessageKeyEnum.CRM_HANDOVER_MSG,
            MessageKeyEnum.CRM_AUTOMATIC_RELEASE_MSG,
            MessageKeyEnum.PERF_EVALUATION_OVERDUE_MSG,
            MessageKeyEnum.HR_ATT_PUNCH_AUTO_RESULT_MSG,
            MessageKeyEnum.HR_ATT_CONFIRM_SEND_MSG
    );

    public static Boolean appSupportMessagePushKey(MessageKeyEnum messageKey) {
        return APP_SUPPORT_MESSAGE_PUSH_KEYS.contains(messageKey);
    }

}
