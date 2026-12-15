package com.huake.erp.model.base.msg;

import com.huake.erp.model.base.response.ErrorCodeModel;

/**
 * 订单作废相关错误码集合80000-81999
 *
 * 新增错误码时，以数字错误码为 key，同步配置中英文文案：
 * 中文：huake-erp-starter/src/main/resources/i18n/error-code/ordercancel.properties
 * 英文：huake-erp-starter/src/main/resources/i18n/error-code/ordercancel_en.properties
 *
 * @author kimi
 * @since 2024-11-12
 **/

public interface OrderCancelErrorCode extends BaseErrorCode {

    /**
     * 冻结中,不可操作
     */
    ErrorCodeModel CANCEL_FREEZING = new ErrorCodeModel(80000, "单据冻结中,不可操作");
    ErrorCodeModel EXIST_CANCEL_FREEZING = new ErrorCodeModel(80001, "所选单据存在冻结中,不可操作");
    ErrorCodeModel EXIST_CANCEL = new ErrorCodeModel(80002, "所选单据已作废,不可操作");
    ErrorCodeModel ORDER_CLOSED = new ErrorCodeModel(80003, "所选单据已关闭,不可操作");
    ErrorCodeModel ORDER_CLOSE_ING = new ErrorCodeModel(80004, "所选单据关闭中,不可操作");
    /**
     * 订单已作废不可操作
     */
    ErrorCodeModel ORDER_CANCELLED = new ErrorCodeModel(80010, "订单已作废无需重复操作");

    ErrorCodeModel ORDER_CANCELING = new ErrorCodeModel(80011, "所选单据作废中,不可操作");
    ErrorCodeModel ORDER_CANCEL_TASK_NO_EXIST = new ErrorCodeModel(80012, "订单作废或关闭审核任务不存在无需审核");
    ErrorCodeModel ORDER_CANCEL_TASK_APPROVAL = new ErrorCodeModel(80013, "订单作废或关闭审核任务已审核无需重复审核");
    ErrorCodeModel ORDER_APPROVAL_PROGRESS = new ErrorCodeModel(80014, "待订单审核完成后才可以作废");
    ErrorCodeModel ORDER_APPROVAL_BUSYING = new ErrorCodeModel(80015, "订单变更审批繁忙,请稍后再试");
    ErrorCodeModel ORDER_CHANGE_DOING = new ErrorCodeModel(80016, "订单正在撤回、作废或关闭,请稍后再试");
    ErrorCodeModel ORDER_HAS_AFTER_SALE_ORDER = new ErrorCodeModel(80017, "当前订单存在关联的售后服务单,无法作废");
    ErrorCodeModel ORDER_HAS_PURCHASE_RETURN_ORDER = new ErrorCodeModel(80018, "订单存在采购退货单,无法作废");
    ErrorCodeModel ORDER_CANCEL_FLOW_INVALID = new ErrorCodeModel(80019, "订单作废审批或关闭审批不存在或已审批");
    ErrorCodeModel ORDER_CANCEL_FLOW_FREEZE = new ErrorCodeModel(80021, "单据冻结中,无法发起作废");
    ErrorCodeModel NO_OPERATION_PERMISSION_AVAILABLE = new ErrorCodeModel(80022, "仅提交人及上级可以操作，您暂无权限！");
    ErrorCodeModel CANNOT_INITIATE_UNCLAIMING = new ErrorCodeModel(80023, "关联订单【{0}】存在售后，不能发起解除认领！");
    /**
     * 作废业务校验
     */
    ErrorCodeModel INV_REFERENCED = new ErrorCodeModel(80040, "下游单据库存已被引用,无法作废");
    ErrorCodeModel ORDER_PAYABLE_NOT_EQUAL_ACTUALLY = new ErrorCodeModel(80041, "付款单应付总额与实付总额不相等,无法发起作废或关闭");
    ErrorCodeModel ORDER_CURRENCY_PAYABLE_NOT_EQUAL_ACTUALLY = new ErrorCodeModel(80042, "付款单应付币别与实付币别不一致,无法发起作废或关闭");
    ErrorCodeModel ORDER_INVOICE_HAS_MERGER_FORBID_CANCEL = new ErrorCodeModel(80043, "当前订单已合并发货,无法作废");
    ErrorCodeModel ORDER_IS_COLLECTED = new ErrorCodeModel(80044, "该销售订单已收款，作废后取法申请售后退款！请确定是否继续作废？");

    /**
     * 统一作废代码处理  80100 - 80199
     */
    ErrorCodeModel ORDER_CANCEL_CHECK_MISSING_NECESSARY_PARAMETER = new ErrorCodeModel(80100, "缺少必要的校验数据参数!");
    ErrorCodeModel ORDER_CANCEL_DOWNSTREAM_DOCUMENT_ERROR = new ErrorCodeModel(80101, "已发起作废、关闭或变更流程,此操作禁用!");
    /**
     * 订单撤回校验 80200 - 80299
     */
    ErrorCodeModel ORDER_NOT_SUBMIT_FORBID_REVOKE = new ErrorCodeModel(80201, "单据未提交,无需撤回!");
    ErrorCodeModel ORDER_NOT_APPROVE_FORBID_REVOKE = new ErrorCodeModel(80202, "单据未审核完成,不可撤回!");
    ErrorCodeModel ORDER_REJECT_NOT_NEED_REVOKE = new ErrorCodeModel(80203, "单据已驳回,无需撤回!");
    ErrorCodeModel ORDER_NOT_ALLOW_REVOKE = new ErrorCodeModel(80204, "所选单据不允许撤回!");
    ErrorCodeModel ORDER_HAS_AFTER_SALE_ORDER_FORBID_REVOKE = new ErrorCodeModel(80207, "当前订单存在关联的售后服务单,无法撤回");
    ErrorCodeModel ORDER_HAS_DOWNSTREAM_ORDER_FORBID_REVOKE = new ErrorCodeModel(80208, "存在待审核或已提交的下游单据,无法撤回!");
    ErrorCodeModel ORDER_HAS_APPROVED_ORDER_FORBID_REVOKE = new ErrorCodeModel(80209, "存在已审批的下游单据,无法撤回!");
    ErrorCodeModel DOCUMENTS_IN_UNFINISHED_STATUS_CANNOT_BE_WITHDRAWN = new ErrorCodeModel(80210, "未完成状态单据，不可撤回!");
    ErrorCodeModel DOWNSTREAM_DOCUMENT_HAS_BEEN_MODIFIED = new ErrorCodeModel(80211, "下游单据已修改，无法撤回！");
    ErrorCodeModel RELATION_OUTPUT_INVOICE_HAS_BEEN_ISSUED = new ErrorCodeModel(80212, "本单关联的销项发票已开票，请先在销项发票中完成解绑后再撤回！");
    ErrorCodeModel APPLICATION_FROZEN_FORBID_REVOKE = new ErrorCodeModel(80213, "单据处于冻结状态，不允许撤回！");
    ErrorCodeModel OUTPUT_INVOICE_NOT_FROM_APPLICATION = new ErrorCodeModel(80214, "本单关联的销项发票由其他单据触发生成，不可撤回！");
    ErrorCodeModel OUTPUT_INVOICE_REL_MULTI_APPLICATION = new ErrorCodeModel(80215, "本单关联的销项发票，关联多个开票申请单，不可撤回！");
    ErrorCodeModel OUTPUT_INVOICE_REL_NOT_FOUND_FORBID_REVOKE = new ErrorCodeModel(80216, "本单据暂时不支持撤回");


    /**
     * 订单关闭校验 80300 - 80399
     */
    ErrorCodeModel ORDER_NOT_APPROVE_FORBID_CLOSE = new ErrorCodeModel(80302, "单据未审核完成,不可关闭!");
    ErrorCodeModel ORDER_NOT_ALLOW_CLOSE = new ErrorCodeModel(80304, "所选单据不允许关闭!");
    ErrorCodeModel ORDER_HAS_AFTER_SALE_ORDER_FORBID_CLOSE = new ErrorCodeModel(80307, "当前订单存在关联的售后服务单,无法关闭");
    ErrorCodeModel PURCHASE_ORDER_HAS_MERGER_FORBID_CLOSE = new ErrorCodeModel(80308, "下游采购订单已合并采购,无法关闭");
    ErrorCodeModel SALE_ORDER_GENERATE_FORBID_CLOSE = new ErrorCodeModel(80309, "涉及销售订单生成的采购订单不允许发起关闭");
    ErrorCodeModel ORDER_FREEZING_FORBID_CLOSE = new ErrorCodeModel(80310, "下游存在冻结单据：[{0}],无法{1}]");
    ErrorCodeModel ORDER_PURCHASE_HAS_MERGER_FORBID_CLOSE = new ErrorCodeModel(80311, "当前订单已合并发货,无法关闭");

    /**
     * 订单撤回作废校验 80400 - 80499
     */
    ErrorCodeModel BIZ_SELECTED_DATA_NOT_REVOKE_CANCEL = new ErrorCodeModel(80400, "所选订单不允许撤回作废!");
    ErrorCodeModel ONLY_CANCELING_ORDER = new ErrorCodeModel(80401, "只有作废中单据可撤回作废!");
    ErrorCodeModel ORDER_APPROVAL_REVOKE_CANCEL = new ErrorCodeModel(80402, "待订单审核完成后才可以撤回作废");
    ErrorCodeModel SALE_GENERATE_NOT_REVOKE_CANCEL = new ErrorCodeModel(80403, "涉及销售订单生成的采购订单不允许撤回作废");
    ErrorCodeModel CANCEL_FLOW_NOT_EXISTS = new ErrorCodeModel(80404, "所选订单作废流程数据错误!");
    /**
     * 订单撤回关闭校验 80500 - 80599
     */
    ErrorCodeModel BIZ_SELECTED_DATA_NOT_REVOKE_CLOSE = new ErrorCodeModel(80500, "所选订单不允许撤回关闭!");
    ErrorCodeModel ONLY_CLOSING_ORDER = new ErrorCodeModel(80501, "只有关闭中单据可撤回关闭!");
    ErrorCodeModel ORDER_APPROVAL_REVOKE_CLOSE = new ErrorCodeModel(80502, "待订单审核完成后才可以撤回关闭");
    ErrorCodeModel SALE_GENERATE_NOT_REVOKE_CLOSE = new ErrorCodeModel(80503, "涉及销售订单生成的采购订单不允许撤回关闭");
    ErrorCodeModel CLOSE_FLOW_NOT_EXISTS = new ErrorCodeModel(80504, "所选订单关闭流程数据错误!");

    /**
     * 订单变更校验 80600
     */
    ErrorCodeModel E80600 =  new ErrorCodeModel(80600, "当前订单已合并发货,无法变更!");

}
