package com.huake.erp.model.base.msg;

import com.huake.erp.model.base.response.ErrorCodeModel;

/**
 * 财务管理错误码（70000 ~ 70999）
 * 通用错误码名称以 FMS 开头,各单据以单据名称开头,不同单词以下划线分隔
 * 尽量见名知意,不要在乎长短,避免含糊不清
 * 能用通用错误码尽量避免重复创建意思相近的错误信息
 *
 * 新增错误码时，以数字错误码为 key，同步配置中英文文案：
 * 中文：huake-erp-starter/src/main/resources/i18n/error-code/fms.properties
 * 英文：huake-erp-starter/src/main/resources/i18n/error-code/fms_en.properties
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-27
 */
public interface FmsErrorCode extends BaseErrorCode {

    /**
     * 财务管理模块通用错误码 （70000 ~ 70049）
     */
    ErrorCodeModel FMS_SELECTED_BILL_CANNOT_DELETE = new ErrorCodeModel(70000, "所选单据不允许删除!");
    ErrorCodeModel FMS_SELECTED_BILL_NOT_EXIST = new ErrorCodeModel(70001, "所选单据不存在或已被删除!");
    ErrorCodeModel FMS_SELECTED_BILL_CANNOT_UPDATE_OR_SUBMIT = new ErrorCodeModel(70002, "所选单据不允许修改或提交!");
    ErrorCodeModel FMS_SELECTED_BILL_CANNOT_SUBMIT = new ErrorCodeModel(70003, "所选数据不允许提交!");
    ErrorCodeModel FMS_SELECTED_BILL_CANNOT_CANCEL_SUBMIT = new ErrorCodeModel(70004, "所选数据不能取消提交!");
    ErrorCodeModel DOCUMENTS_IN_EXECUTION_CANNOT_BE_DELETED = new ErrorCodeModel(70005, "执行中的单据不能删除!");
    ErrorCodeModel PLEASE_ENTER_THE_CORRECT_TYPE = new ErrorCodeModel(70006, "请输入正确的类型!");
    ErrorCodeModel DELETION_IS_NOT_SUPPORTED_TEMPORARILY = new ErrorCodeModel(70007, "销项发票暂时不支持删除操作");
    ErrorCodeModel ONLY_INCOMPLETE_INVOICES_CAN_BE_RETURNED = new ErrorCodeModel(70008, "只能退回未完成的发票");

    /**
     * 收款认领单错误码 70050-70099
     */
    ErrorCodeModel COLLECTION_CLAIM_COMPLETED_FORBID_DEL = new ErrorCodeModel(70050, "所选单据存在已完成单据,不可删除!");
    ErrorCodeModel COLLECTION_CLAIM_COMPLETED_FORBID_EDIT = new ErrorCodeModel(70051, "已完成单据不可操作!");
    ErrorCodeModel SALE_CREATE_FORBID_PUBLISH = new ErrorCodeModel(70052, "销售所制单据不可发送认领!");
    ErrorCodeModel ARRIVAL_AMOUNT_CAN_NOT_ZERO = new ErrorCodeModel(70053, "到账金额不能为0");
    ErrorCodeModel CLAIM_AMOUNT_EXCESS_OF_TOTAL_AMOUNT = new ErrorCodeModel(70054, "认领金额超出总额");
    ErrorCodeModel RELATE_IS_EMPTY_FORBID_SUBMIT = new ErrorCodeModel(70055, "关联订单为空不可提交");
    ErrorCodeModel CLAIM_IS_UNFINISHED = new ErrorCodeModel(70056, "存在未认领的关联单据,不可提交");
    ErrorCodeModel CLAIM_FORBID_DEL = new ErrorCodeModel(70057, "单据已认领不可删除");
    ErrorCodeModel FORBID_EDIT_OTHER_ORDER = new ErrorCodeModel(70058, "不可删除别人的单据");
    ErrorCodeModel CLAIM_AMOUNT_DEFICIENCY_TOTAL_AMOUNT = new ErrorCodeModel(70059, "认领金额不足总额");
    ErrorCodeModel PLEASE_SEND_THE_CLAIM_FIRST = new ErrorCodeModel(70060, "请先发送认领");
    ErrorCodeModel ONLY_COMPLETED_DOCUMENTS_CAN_BE_UNCLAIMED = new ErrorCodeModel(70061, "仅已完成单据可以解除认领！");


    /**
     * 付款申请单 （70100 ~ 70149）
     */
    ErrorCodeModel PAYMENT_APPLY_WRONG_AMOUNT_APPLIED = new ErrorCodeModel(70100, "付款申请单申请付款金额有误!");
    ErrorCodeModel PAYMENT_APPLY_IS_EXIST = new ErrorCodeModel(70101, "单据已存在!");
    ErrorCodeModel PAYMENT_APPLY_IS_BEING_OPERATED = new ErrorCodeModel(70102, "付款申请单正在被提交，请稍后再试");
    ErrorCodeModel APPLICATION_AMOUNT_IS_EQUAL_TO_OR_GREATER_THAN_THE_ORDER_AMOUNT = new ErrorCodeModel(70103, "当前订单申请付款金额已等于或大于订单金额，无需再次申请！");

    /**
     * 付款单 （70150 ~ 70199）
     */
    ErrorCodeModel PAYMENT_BILL_MERGE_ORDER_STATUS_ERROR = new ErrorCodeModel(70150, "订单状态已完成，不允许合并付款!");
    ErrorCodeModel PAYMENT_BILL_MERGE_ORDER_FLOW_STATUS_ERROR = new ErrorCodeModel(70151, "审核状态不是未提交，不允许合并付款!");
    ErrorCodeModel PAYMENT_BILL_MERGE_ORDER_HAS_TAX_STATUS_ERROR = new ErrorCodeModel(70152, "关联单据含税状态不一致，不允许合并付款");
    ErrorCodeModel PAYMENT_BILL_MERGE_ORDER_NOT_SUPPORT = new ErrorCodeModel(70153, "当前单据不支持合并付款");
    ErrorCodeModel PAYMENT_BILL_MERGE_ORDER_EXPENSE_TYPE_ERROR = new ErrorCodeModel(70154, "付款申请单的采购费不允许跟其他费用类型合并");
    ErrorCodeModel PAYMENT_BILL_MERGE_ORDER_CURRENCY_INCONFORMITY_ERROR = new ErrorCodeModel(70155, "实付币别不一致，不允许合并付款");
    ErrorCodeModel PAYMENT_BILL_MERGE_ORDER_ACCOUNT_AND_SOURCE_INCONFORMITY_ERROR = new ErrorCodeModel(70156, "收款账号和源单类型不一致，不允许合并付款");
    ErrorCodeModel PAYMENT_BILL_MERGE_ORDER_INPUT_INVOICE_CANNOT_GENERATED = new ErrorCodeModel(70157, "付款申请单源单类型不一致(进项发票无法生成)，不允许合并付款");
    ErrorCodeModel PAYMENT_BILL_MERGE_ORDER_CANNOT_BE_MERGED_AGAIN = new ErrorCodeModel(70158, "合并后单据不可再次合并！");
    ErrorCodeModel PAYMENT_BILL_ATTACHMENTS_UPLOADED_BY_OTHERS_CANNOT_DELETED = new ErrorCodeModel(70159, "不能删除其他人上传的附件！");
    ErrorCodeModel PAYMENT_BILL_FILE_SAVE_FAILED = new ErrorCodeModel(70160, "文件保存失败！");
    ErrorCodeModel THE_CURRENT_DOCUMENT_IS_NON_REFUNDABLE = new ErrorCodeModel(70161, "当前单据，不可退回！");
    ErrorCodeModel CONSOLIDATED_DOCUMENTS_ARE_NON_REFUNDABLE = new ErrorCodeModel(70162, "合并单据，不可退回！");
    ErrorCodeModel NOT_ASSOCIATED_WITH_UPSTREAM_ORDERS_NON_REFUNDABLE = new ErrorCodeModel(70163, "当前单据，未关联上游订单！");
    ErrorCodeModel UPSTREAM_ORDERS_HAVE_BEEN_FROZEN_NON_REFUNDABLE = new ErrorCodeModel(70164, "当前单据，上游订单已冻结！");
    ErrorCodeModel ONLY_SELECT_SUB_ORDERS_FOR_RED_OFFSET = new ErrorCodeModel(70165, "合并的付款单只能选取子单进行红冲！");
    ErrorCodeModel THE_PARENT_DOCUMENT_ID_CANNOT_BE_EMPTY = new ErrorCodeModel(70166, "母单ID不能为空！");
    ErrorCodeModel ACTUAL_PAYMENT_AMOUNT_GREATER_REVISED_AMOUNT = new ErrorCodeModel(70167, "单据的实付金额 大于变更后的订单金额，不可变更！");

    /**
     * 外汇到账单 （70200 ~ 70299）
     */
    ErrorCodeModel FOREIGN_EXCHANGE_TO_BILL_ORDER_NOT_EXISTS = new ErrorCodeModel(70201, "存在未知的订单");
    ErrorCodeModel FOREIGN_EXCHANGE_TO_BILL_ORDER_LOCK = new ErrorCodeModel(70202, "订单已被锁定,请重试!");
    ErrorCodeModel FOREIGN_EXCHANGE_TO_BILL_CREATOR_CANNOT_MODIFY = new ErrorCodeModel(70203, "非制单人不能修改");
    ErrorCodeModel FOREIGN_EXCHANGE_TO_BILL_STATUS_ERROR = new ErrorCodeModel(70204, "单据已完成不能修改");
    ErrorCodeModel FOREIGN_EXCHANGE_TO_BILL_SHARE_ERROR = new ErrorCodeModel(70205, "存在不能分摊的数据,请检查");
    ErrorCodeModel FOREIGN_EXCHANGE_TO_BILL_SHARE_OTHER_ERROR = new ErrorCodeModel(70206, "分摊的单子中有其他人的单子,不能分摊");
    ErrorCodeModel FOREIGN_EXCHANGE_TO_BILL_SUBMIT_STATUS_ERROR = new ErrorCodeModel(70208, "单据已完成不能提交");
    ErrorCodeModel FOREIGN_EXCHANGE_TO_BILL_CREATOR_CANNOT_SUBMIT = new ErrorCodeModel(70209, "非制单人不能提交");
    ErrorCodeModel FOREIGN_EXCHANGE_TO_BILL_NOT_ORDER = new ErrorCodeModel(70210, "请选择订单后再操作");
    ErrorCodeModel SETTLEMENT_ACCOUNT_CANNOT_BE_BLANK = new ErrorCodeModel(70211, "结算账户不能为空");
    ErrorCodeModel DATA_ERROR = new ErrorCodeModel(70212, "数据错误,请联系管理员");
    ErrorCodeModel EXCHANGE_SETTLEMENT_FEE_CANNOT_BE_BLANK = new ErrorCodeModel(70213, "结汇手续费不能为空");
    ErrorCodeModel EXCHANGE_SETTLEMENT_RATE_CANNOT_BE_BLANK = new ErrorCodeModel(70214, "结汇汇率不能为空");
    ErrorCodeModel RECEIVED_AMOUNT_CANNOT_BE_BLANK = new ErrorCodeModel(70215, "实收金额不能为空");
    ErrorCodeModel RECEIVED_AMOUNT_IS_NOT_SUFFICIENT = new ErrorCodeModel(70216, "实收金额不满足");
    ErrorCodeModel IT_CAN_BE_SUBMITTED = new ErrorCodeModel(70217, "可以提交");

    /**
     * 开票申请单 (70300 ~ 70399)
     */
    ErrorCodeModel INVOICING_APPLICATION_CUSTOMER_ERROR = new ErrorCodeModel(70301, "所选单据客户和当前操作客户不匹配");
    ErrorCodeModel INVOICING_APPLICATION_NOT_EXISTS = new ErrorCodeModel(70302, "开票申请不存在");
    ErrorCodeModel INVOICING_APPLICATION_PROCESS_APPROVED_STATUS_NOT_UPDATE = new ErrorCodeModel(70304, "审核通过的单子不能修改");
    ErrorCodeModel INVOICING_APPLICATION_PROCESS_APPROVED_STATUS_NOT_SUBMIT = new ErrorCodeModel(70305, "审核通过的单子不能提交");
    ErrorCodeModel INVOICING_APPLICATION_PROCESS_EXECUTION_STATUS_NOT_UPDATE = new ErrorCodeModel(70306, "审批中的单子不能修改");
    ErrorCodeModel INVOICING_APPLICATION_PROCESS_EXECUTION_STATUS_NOT_SUBMIT = new ErrorCodeModel(70307, "审批中的单子不能提交");
    ErrorCodeModel INVOICING_APPLICATION_CURRENT_OPERATOR_UPDATE = new ErrorCodeModel(70308, "此单子非当前操作人的单子不能修改");
    ErrorCodeModel INVOICING_APPLICATION_CURRENT_OPERATOR_SUBMIT = new ErrorCodeModel(70309, "此单子非当前操作人的单子不能提交");
    ErrorCodeModel INVOICING_APPLICATION_UNKNOWN_DATA = new ErrorCodeModel(70310, "存在未知的数据,请刷新页面重试");
    ErrorCodeModel INVOICING_APPLICATION_DOCUMENT_STATUS_DELETE_ERROR = new ErrorCodeModel(70311, "仅允许删除未提交/审核驳回状态的开票申请单！");
    ErrorCodeModel INVOICING_APPLICATION_OPERATOR_DELETE_ERROR = new ErrorCodeModel(70312, "存在非本人的单子,不能删除");
    ErrorCodeModel INVOICING_APPLICATION_INVOICING_AMOUNT_GREATER_ZERO = new ErrorCodeModel(70313, "提交的开票金额必须>0");
    ErrorCodeModel INVOICING_APPLICATION_EXISTS_REPEAT_ORDER = new ErrorCodeModel(70314, "选了重复的订单,请检查");
    ErrorCodeModel INVOICING_APPLICATION_INVOICING_AMOUNT_LESS_EQUAL_INVOICING_AMOUNT = new ErrorCodeModel(70315, "开票金额需小于等于订单可开票金额");
    ErrorCodeModel INVOICING_APPLICATION_CURRENT_OPERATOR_CANCEL_SUBMIT = new ErrorCodeModel(70316, "此单子非当前操作人的单子不能取消提交");
    ErrorCodeModel INVOICING_APPLICATION_SOURCE_CARD_EMPTY = new ErrorCodeModel(70317, "开票内容不能为空");
    ErrorCodeModel INVOICING_APPLICATION_DOMESTIC_ORDER_INVALID = new ErrorCodeModel(70318, "存在无效的内销源单，请重新选择！");
    ErrorCodeModel INVOICING_APPLICATION_EXPORT_ORDER_INVALID = new ErrorCodeModel(70319, "存在无效的出口源单，请重新选择！");
    ErrorCodeModel INVOICING_APPLICATION_ORDER_PROCESSING = new ErrorCodeModel(70320, "该订单处理中，请稍后再试！");
    ErrorCodeModel INVOICING_APPLICATION_ORDER_CANCELLED = new ErrorCodeModel(70321, "该订单已作废，不能保存！");
    ErrorCodeModel INVOICING_APPLICATION_SOURCE_ORDER_NOT_FOUND = new ErrorCodeModel(70322, "该源单不存在，请重新选择！");
    ErrorCodeModel INVOICING_APPLICATION_SOURCE_ORDER_VERSION_CHANGED = new ErrorCodeModel(70323, "该订单已变更，请重新选择！");
    ErrorCodeModel INVOICING_APPLICATION_AMOUNT_GREATER_THAN_BASE = new ErrorCodeModel(70324, "申请开票金额不能大于本位币金额！");
    ErrorCodeModel INVOICING_APPLICATION_FEE_MERGE_AMOUNT_MUST_EQUALS = new ErrorCodeModel(70325, "费用合并开启时，申请开票金额必须等于本位币金额！");
    ErrorCodeModel INVOICING_APPLICATION_INVOICE_CARD_EMPTY = new ErrorCodeModel(70326, "开票明细不能为空");
    ErrorCodeModel INVOICING_APPLICATION_INVOICE_ITEM_COUNT_ILLEGAL = new ErrorCodeModel(70327, "开票明细第{0}行数量不合法，请检查！");
    ErrorCodeModel INVOICING_APPLICATION_INVOICE_ITEM_PRICE_ILLEGAL = new ErrorCodeModel(70328, "开票明细第{0}行单价不合法，请检查！");
    ErrorCodeModel INVOICING_APPLICATION_TAX_RATE_NOT_ENABLED = new ErrorCodeModel(70329, "开票明细第{0}行税率不合法，请检查！");
    ErrorCodeModel FMS_INVOICE_APPROVAL_NOT_OPEN = new ErrorCodeModel(70330, "当前申请单未开启审批流，无法提交");
    ErrorCodeModel OPTIMISTIC_LOCK_FAIL = new ErrorCodeModel(70331, "该开票申请已被其他用户修改，请刷新页面后重新操作");
    ErrorCodeModel INVOICING_APPLICATION_SOURCE_ORDER_VERSION_CHANGED_TO_APPROED = new ErrorCodeModel(70332, "订单{0}已变更，请修改后重新提交！");
    ErrorCodeModel INVOICING_APPLICATION_SOURCE_ORDER_REVOKED = new ErrorCodeModel(70333, "订单{0}已撤回，请重新选择");
    ErrorCodeModel INVOICING_APPLICATION_SOURCE_ORDER_REVOKED_TO_APPROED = new ErrorCodeModel(70334, "订单{0}已撤回，请修改后重新提交！");
    ErrorCodeModel INVOICING_APPLICATION_SOURCE_ORDER_CANCELLED = new ErrorCodeModel(70335, "订单{0}已作废，请移除后重新提交!");

    /**
     * 借款单 （70400 ~ 70449）
     */
    ErrorCodeModel BORROW_MONEY_BILL_REPAYMENT_AMOUNT_ERROR = new ErrorCodeModel(70400, "借款单还款金额有误,请联系管理员!");
    ErrorCodeModel BORROW_MONEY_BILL_INFO_SAVE_FAILURE = new ErrorCodeModel(70401, "借款单信息保存失败,请重新提交!");
    ErrorCodeModel BORROW_DEDUCTION_MONEY_FAILURE = new ErrorCodeModel(70402, "本次抵扣金额不能大于借款单借款余额");
    ErrorCodeModel BORROW_DEDUCTION_MONEY_FAILURE_PARAM = new ErrorCodeModel(70403, "本次抵扣金额不能大于借款单借款余额,借款单:{0},借款余额:{1},抵扣金额:{2}");
    ErrorCodeModel BORROW_DEDUCTION_CURRENCY_ERROR = new ErrorCodeModel(70404, "借款单币别与本单据币别不一致！");

    /**
     * 还款单（70450 ~ 70499）
     */
    ErrorCodeModel REPAYMENT_BILL_SAVE_FAILURE = new ErrorCodeModel(70450, "还款单信息保存失败,请重新提交!");
    ErrorCodeModel REPAYMENT_REVENUE_EXPENDITURE_ITEM = new ErrorCodeModel(70451, "内置资料收支项目补全,请联系管理员");
    ErrorCodeModel REPAYMENT_BANK_ACCOUNT_ERROR = new ErrorCodeModel(70452, "银行账号没有启用的,请联系管理员");
    ErrorCodeModel REPAYMENT_CURRENCY_ERROR = new ErrorCodeModel(70453, "内置资料人民币有误,请联系管理员");

    ErrorCodeModel PRODUCT_ERROR = new ErrorCodeModel(70454, "产品信息有误");


    /**
     * 收款单 (70600 ~ 70699)
     */
    ErrorCodeModel COLLECTION_PARAM_ERROR = new ErrorCodeModel(70600, "参数错误");
    ErrorCodeModel COLLECTION_RELATE_NUMBER_ERROR = new ErrorCodeModel(70601, "新增的收款单关联单据只能为一个");
    ErrorCodeModel COLLECTION_NOT_EXIST = new ErrorCodeModel(70602, "所选单据不存在或已被删除");
    ErrorCodeModel COLLECTION_RELATE_NOT_EXISTS = new ErrorCodeModel(70603, "存在未知的关联订单信息");
    ErrorCodeModel COLLECTION_RELATE_ASSOCIATION_ERROR = new ErrorCodeModel(70604, "所选单据不存在或已被删除");
    ErrorCodeModel COLLECTION_STATUS_MODIFY_ERROR = new ErrorCodeModel(70605, "当前单据已完成,不能编辑");
    ErrorCodeModel COLLECTION_STATUS_SUBMIT_ERROR = new ErrorCodeModel(70606, "当前单据已完成,不能提交");
    ErrorCodeModel COLLECTION_ORDER_LOCK = new ErrorCodeModel(70607, "订单已被锁定,请重试!");
    ErrorCodeModel COLLECTION_CREATOR_CANNOT_MODIFY = new ErrorCodeModel(70608, "非制单人不能修改");
    ErrorCodeModel COLLECTION_CREATOR_CANNOT_SUBMIT = new ErrorCodeModel(70609, "非制单人不能提交");
    ErrorCodeModel COLLECTION_COMPLETED_DELETE_ERROR = new ErrorCodeModel(70610, "已完成的单据不能删除");
    ErrorCodeModel COLLECTION_UPSTREAM_DOCUMENTS_DELETE_ERROR = new ErrorCodeModel(70611, "由上游生成的单据不能被删除");
    ErrorCodeModel COLLECTION_CREATOR_CANNOT_DELETE = new ErrorCodeModel(70612, "非制单人不能删除");
    ErrorCodeModel COLLECTION_TROUBLE_CHARGE_ERROR = new ErrorCodeModel(70613, "手续费必填");
    ErrorCodeModel COLLECTION_REAL_INCOME_AMOUNT_ERROR = new ErrorCodeModel(70614, "实收人民币必填");
    ErrorCodeModel COLLECTION_RECEIVE_DATE_ERROR = new ErrorCodeModel(70615, "到账日期必填");
    ErrorCodeModel COLLECTION_ARRIVAL_AMOUNT_ERROR = new ErrorCodeModel(70616, "到账金额必填");
    ErrorCodeModel COLLECTION_CURRENCY_ERROR = new ErrorCodeModel(70617, "到账币别必填");
    ErrorCodeModel COLLECTION_PAID_IN_AMOUNT_NOT_SATISFIED_ERROR = new ErrorCodeModel(70618, "实收金额不足!");

    /**
     * 退款申请单（70700 ~ 70749）
     */
    ErrorCodeModel REFUND_APPLY_WRONG_AMOUNT_APPLIED = new ErrorCodeModel(70700, "退款申请单申请金额有误!");
    ErrorCodeModel THE_REFUND_AMOUNT_CANNOT_BE_GREATER_THAN_THE_ORDER_AMOUNT = new ErrorCodeModel(70702, "此销售单已生成退款单，退款金额不能大于订单金额!");


    /**
     * 销项发票/进项发票（70750 ~ 70800）
     */
    ErrorCodeModel FMS_SELECTED_BILL_CANNOT_UPDATE_OR_COMMIT = new ErrorCodeModel(70750, "所选单据不允许修改或提交!");
    ErrorCodeModel FMS_SELECTED_BILL_MUST_CONTAIN_INVOICE_CONTENT = new ErrorCodeModel(70751, "当前单据必须包含发票内容!");
    ErrorCodeModel FMS_INVOICING_APPLICATION_SAVE_FAILED = new ErrorCodeModel(70752, "开票申请主表保存失败");
    ErrorCodeModel FMS_OUTPUT_SELECTED_BILL_AMOUNT_NOT_EQUAL = new ErrorCodeModel(70753, "发票核销金额不等于关联订单的申请开票金额,请核实!");
    ErrorCodeModel FMS_INPUT_SELECTED_BILL_AMOUNT_NOT_EQUAL = new ErrorCodeModel(70754, "发票核销金额不等于关联订单的待收票金额,请核实!");
    ErrorCodeModel FMS_INVOICE_INFO_ERROR = new ErrorCodeModel(70755, "发票信息已存在,请刷新发票信息按钮后再次提交");
    ErrorCodeModel FMS_SAME_INVOICE_NOT_EQUAL = new ErrorCodeModel(70756, "同一发票被多次使用,但发票信息不一致");
    ErrorCodeModel FMS_SAME_INVOICE_MISSING_INVOICE_INFORMATION = new ErrorCodeModel(70757, "缺少对应的发票信息!");
    ErrorCodeModel TOTAL_PRICE_EXCEEDS_PENDING_AMOUNT = new ErrorCodeModel(70758, "价税总额不能大于待收票总额！");
    ErrorCodeModel QR_CODE_RECOGNITION_FAILED = new ErrorCodeModel(70759, "二维码识别失败，请手动输入发票信息");
    ErrorCodeModel THERE_ARE_PRODUCTS_IN_THE_DOCUMENT_THAT_HAVE_NOT_BEEN_INVOICED_YET = new ErrorCodeModel(70760, "单据存在未开票产品");
    ErrorCodeModel INVOICED_AMOUNT_IS_INCONSISTENT = new ErrorCodeModel(70761, "单据价税合计与申请开票金额不一致！");
    ErrorCodeModel INVOICE_NUMBER_IS_TEMPORARILY_UNAVAILABLE = new ErrorCodeModel(70762, "包含以下发票号码:[{0}] , 提交的销项发票待审核，该发票号码暂时不可用");
    ErrorCodeModel INVOICE_CONTENT_COMPLETED_ORDER = new ErrorCodeModel(70763, "采购订单已收票，不支持变更!");
    ErrorCodeModel INVOICING_MERGE_INFO_NOT_CONSISTENT = new ErrorCodeModel(70764, "已勾选数据，开票信息不一致，不能合并开票！");
    ErrorCodeModel INVOICING_MERGE_CUSTOMER_NOT_CONSISTENT = new ErrorCodeModel(70765, "仅支持同一客户的订单合并开票！");
    ErrorCodeModel INVOICING_MERGE_ORDER_FREEZE = new ErrorCodeModel(70766, "存在冻结中的单据，不能进行开票操作！");

    ErrorCodeModel INVOICING_MERGE_BUSINESS_PARTNER_NOT_CONSISTENT = new ErrorCodeModel(70767, "仅支持同一业务伙伴的订单合并核销！");
    ErrorCodeModel INVOICING_MERGE_INVOICE_NOT_CONSISTENT = new ErrorCodeModel(70768, "仅支持同一单据类型的订单合并核销！");
    ErrorCodeModel INPUT_INVOICE_REL_ORDER_ALREADY_EXISTS = new ErrorCodeModel(70769, "该来源单据已存在进项发票，不能重复收票！");

    /**
     * 进项发票新增校验 (70770 ~ 70789)
     */
    ErrorCodeModel INPUT_INVOICE_ADD_REQUIRED_INCOMPLETE = new ErrorCodeModel(70770, "请完善必填项后再保存");
    ErrorCodeModel INPUT_INVOICE_ADD_SAME_BUSINESS_PARTNER_ONLY = new ErrorCodeModel(70771, "仅支持同一业务伙伴的关联单据组合（当前选择业务伙伴：{0}）");
    ErrorCodeModel INPUT_INVOICE_ADD_SAME_CURRENCY_ONLY = new ErrorCodeModel(70772, "仅支持同一币别的关联单据组合（当前选择币别：{0}）");
    ErrorCodeModel INPUT_INVOICE_ADD_SAME_BASE_CURRENCY_ONLY = new ErrorCodeModel(70773, "仅支持同一本位币别的关联单据组合（当前选择本位币别：{0}）");
    ErrorCodeModel INPUT_INVOICE_ADD_SAME_BILL_TYPE_ONLY = new ErrorCodeModel(70774, "仅支持同一单据类型的关联单据组合（当前选择：{0}）");
    ErrorCodeModel INPUT_INVOICE_ADD_EXPENSE_SAME_REIMBURSER_ONLY = new ErrorCodeModel(70775, "费用/差旅报销单仅支持同一报销人组合（当前选择报销人：{0}）");
    ErrorCodeModel INPUT_INVOICE_ADD_REL_ORDER_PENDING_AMOUNT_ZERO = new ErrorCodeModel(70776, "单据编号{0}待收票金额为0，不可选择");
    ErrorCodeModel INPUT_INVOICE_ADD_REL_ORDER_OCCUPIED = new ErrorCodeModel(70777, "单据编号{0}已被进项发票{1}占用，不可重复选择");
    ErrorCodeModel INPUT_INVOICE_ADD_REL_ORDER_DUPLICATE = new ErrorCodeModel(70778, "单据{0}已存在进项发票，请勿重复新增");
    ErrorCodeModel INPUT_INVOICE_ADD_WRITE_OFF_DETAIL_REQUIRED = new ErrorCodeModel(70779, "同时匹配核销时本次收票金额必须大于0且开票明细必填");
    ErrorCodeModel INPUT_INVOICE_ADD_WRITE_OFF_AMOUNT_MISMATCH = new ErrorCodeModel(70780, "开票明细价税合计与本次收票金额不一致，请检查");
    ErrorCodeModel INPUT_INVOICE_ADD_NOTIFICATION_REMARK_TOO_LONG = new ErrorCodeModel(70781, "通知备注不能超过100字");
    ErrorCodeModel INPUT_INVOICE_ADD_REL_ORDER_NOT_EXIST = new ErrorCodeModel(70782, "单据{0}不存在或已被删除，请重新选择");
    ErrorCodeModel INPUT_INVOICE_EDIT_CANCELLED_NOT_EDIT = new ErrorCodeModel(70783, "已作废或已关闭的进项发票不能修改");
    ErrorCodeModel INPUT_INVOICE_EDIT_SINGLE_REL_CARD_ONLY = new ErrorCodeModel(70784, "修改进项发票仅支持一个关联单据内容块");
    ErrorCodeModel ORDER_REVOKE_CHECK_ERROR = new ErrorCodeModel(70785, "该单据已存在收票记录，请先解除绑定后，再撤回");
    ErrorCodeModel ORDER_REVOKE_CHECK_INVOICE_ERROR = new ErrorCodeModel(70786, "该单据已存在开票记录，请先解除绑定后，再撤回");
    ErrorCodeModel ORDER_BACK_CHECK_INVOICE_ERROR = new ErrorCodeModel(70793, "该单据源单已存在开票记录，请先解除绑定后，再退回");
    ErrorCodeModel ORDER_BACK_SOURCE_CHECK_INVOICE_ERROR = new ErrorCodeModel(70794, "该单据源单的关联订单已存在开票记录，请先解除绑定后，再退回");
    ErrorCodeModel RECEIVE_INVOICING_MERGE_ORDER_FREEZE = new ErrorCodeModel(70795, "存在冻结中的单据，不能进行收票操作！");

    /**
     * 进项发票生成开票通知单校验 (70787 ~ 70799)
     */
    ErrorCodeModel INPUT_INVOICE_NOTIFICATION_ONLY_PURCHASE_ORDER = new ErrorCodeModel(70787, "仅支持采购订单类型的进项发票生成开票通知单！");
    ErrorCodeModel INPUT_INVOICE_NOTIFICATION_SUPPLIER_NOT_CONSISTENT = new ErrorCodeModel(70788, "所选进项发票供货商不一致，无法合并生成开票通知！");
    ErrorCodeModel INPUT_INVOICE_NOTIFICATION_INFO_NOT_CONSISTENT = new ErrorCodeModel(70789, "所选进项发票开票信息不一致，无法合并生成开票通知！");
    ErrorCodeModel INPUT_INVOICE_NOTIFICATION_ALREADY_INVOICED = new ErrorCodeModel(70790, "存在已开票完成的单据，不能生成开票通知单！");
    ErrorCodeModel INPUT_INVOICE_NOTIFICATION_ORDER_FREEZE = new ErrorCodeModel(70791, "存在冻结中的单据，不能生成开票通知单！");
    ErrorCodeModel INPUT_INVOICE_NOTIFICATION_DECLARE_CUSTOMS_NOT_CONSISTENT = new ErrorCodeModel(70796, "所选的进项发票关联销售订单，报关状态不一致，请确认是否合并生成开票通知？");
    ErrorCodeModel ORDER_REVOKE_SOURCE_CHECK_INVOICE_ERROR = new ErrorCodeModel(70792, "该单据关联订单已存在开票记录，请先解除绑定后，再撤回");

    /**
     * 其他收款单/其他付款单 (70800 ~ 70849)
     */
    ErrorCodeModel FMS_OTHER_PAYMENT_RECEIPT_NOT_EXISTS = new ErrorCodeModel(70801, "单据不存在");
    ErrorCodeModel FMS_OTHER_PAYMENT_RECEIPT_EXISTS_NOT_DOCUMENT = new ErrorCodeModel(70802, "存在未知的单据");
    ErrorCodeModel FMS_OTHER_PAYMENT_RECEIPT_EXISTS_COMPLETED_STATUS = new ErrorCodeModel(70803, "存在完成的单据不能删除");
    ErrorCodeModel FMS_OTHER_PAYMENT_RECEIPT_COMPLETED_NOT_EDIT = new ErrorCodeModel(70804, "已完成的单据不能修改");
    ErrorCodeModel FMS_OTHER_PAYMENT_RECEIPT_NOT_MYSELF_NOT_EDIT = new ErrorCodeModel(70805, "非本人的单据不能修改");
    ErrorCodeModel FMS_OTHER_PAYMENT_RECEIPT_EXECUTE_NOT_EDIT = new ErrorCodeModel(70806, "执行中的单据不能修改");



    /**
     * 电子报关单（70820 ~ 70839）。
     */
    ErrorCodeModel E70820 = new ErrorCodeModel(70820, "导入文件不能为空");
    ErrorCodeModel E70821 = new ErrorCodeModel(70821, "仅支持 XML 文件");
    ErrorCodeModel E70822 = new ErrorCodeModel(70822, "导入文件超过大小限制");
    ErrorCodeModel E70823 = new ErrorCodeModel(70823, "单次导入报关单数量不能超过200张");
    ErrorCodeModel E70824 = new ErrorCodeModel(70824, "XML解析失败或根节点格式错误");
    ErrorCodeModel E70825 = new ErrorCodeModel(70825, "导入请求已处理，已返回原任务结果");
    ErrorCodeModel E70826 = new ErrorCodeModel(70826, "导入任务不存在或已过期");
    ErrorCodeModel E70827 = new ErrorCodeModel(70827, "报关单不存在或无权限访问");
    ErrorCodeModel E70828 = new ErrorCodeModel(70828, "配单数据校验失败或发生数量、金额冲突");
    ErrorCodeModel E70829 = new ErrorCodeModel(70829, "数据已被修改，请刷新后重试");
    ErrorCodeModel E70831 = new ErrorCodeModel(70831, "电子报关单不支持清空导入批次");
    ErrorCodeModel E70830 = new ErrorCodeModel(70830, "电子报关单已申报退税，不能重新匹配或删除");
    ErrorCodeModel E70832 = new ErrorCodeModel(70832, "电子报关单已被其他导入批次引用，不能删除");
    ErrorCodeModel E70833 = new ErrorCodeModel(70833, "所选数据已申报退税，不能删除");
    ErrorCodeModel E70834 = new ErrorCodeModel(70834, "电子报关单已手动匹配，不能重新匹配");
    ErrorCodeModel E70835 = new ErrorCodeModel(70835, "手动匹配至少选择一个销售订单");
    ErrorCodeModel E70836 = new ErrorCodeModel(70836, "该电子报关单正在处理中，请稍后重试");
    ErrorCodeModel E70837 = new ErrorCodeModel(70837, "电子报关单保存时数据库锁等待超时，请稍后重试");
    ErrorCodeModel E70838 = new ErrorCodeModel(70838, "合同协议号不属于当前报关单或重复提交");
    ErrorCodeModel E70839 = new ErrorCodeModel(70839, "同一销售订单不能关联到多张合同卡片");
    /**
     * 票据、红冲 (70850 ~ 70869)
     */
    ErrorCodeModel E70850 = new ErrorCodeModel(70850, "收款单关联单据不存在,请检查");
    ErrorCodeModel E70851 = new ErrorCodeModel(70851, "存在由多个物流结算单合并生成的费用报销单，暂时不允许作废");
    ErrorCodeModel E70852 = new ErrorCodeModel(70852, "关联订单的订单类型异常，请联系管理员，付款申请单ID：{0}");
    ErrorCodeModel E70853 = new ErrorCodeModel(70853, "关联订单的客户必须相同");
    ErrorCodeModel E70854 = new ErrorCodeModel(70854, "存在关联订单已作废，请删除后重新选择");
    ErrorCodeModel E70855 = new ErrorCodeModel(70855, "已作废、作废中、关闭中单据不可被选单");
    ErrorCodeModel E70856 = new ErrorCodeModel(70856, "存在关联订单已被删除，请刷新后重新填写");
    ErrorCodeModel E70857 = new ErrorCodeModel(70857, "所选单据存在已完成或已作废单据，不可操作");
    ErrorCodeModel E70858 = new ErrorCodeModel(70858, "关联订单已被删除，请刷新后重新填写");
    ErrorCodeModel E70859 = new ErrorCodeModel(70859, "关联单据的收汇金额未填写，不可提交");
    ErrorCodeModel E70860 = new ErrorCodeModel(70860, "费用报销单借款抵扣金额不能为空");
    ErrorCodeModel E70861 = new ErrorCodeModel(70861, "借款单不存在");
    ErrorCodeModel E70862 = new ErrorCodeModel(70862, "付款申请单【{0}】关联的采购订采购费数量异常，请排查！");
    ErrorCodeModel E70863 = new ErrorCodeModel(70863, "价税总额不能大于待收票金额总额");
    ErrorCodeModel E70864 = new ErrorCodeModel(70864, "不可修改别人的单据");

    ErrorCodeModel E70865 = new ErrorCodeModel(70865, "关联订单不存在");
    ErrorCodeModel E70866 = new ErrorCodeModel(70866, "已作废、作废中、关闭中单据不可被选单");
    ErrorCodeModel E70867 = new ErrorCodeModel(70867, "仅制单人及上级可以操作，您暂无权限");
    ErrorCodeModel E70868 = new ErrorCodeModel(70868, "仅已完成的单据可以红冲");
    ErrorCodeModel E70869 = new ErrorCodeModel(70869, "红冲单，不能再次红冲");
    ErrorCodeModel E70870 = new ErrorCodeModel(70870, "付款申请单上游关订单信息异常，请联系管理员");
    ErrorCodeModel E70871 = new ErrorCodeModel(70871, "上游单据【付款申请单】【{0}】已被冻结，不允许红冲！");
    ErrorCodeModel E70872 = new ErrorCodeModel(70872, "合并后的单据不能进行撤回操作");
    ErrorCodeModel E70873 = new ErrorCodeModel(70873, "付款申请单【{0}】关联的采购订采购费数量异常，请排查");
    ErrorCodeModel E70874 = new ErrorCodeModel(70874, "付款申请单关联订单有多个不同原单类型，数据存在异常，请联系管理员");
    ErrorCodeModel E70875 = new ErrorCodeModel(70875, "对应付款单状态不是未完成不允许撤回");
    ErrorCodeModel E70876 = new ErrorCodeModel(70876, "对应付款单已被修改，不允许撤回");
    ErrorCodeModel E70877 = new ErrorCodeModel(70877, "上游单据【费用报销单】【{0}】已被冻结，不允许红冲！");
    ErrorCodeModel E70878 = new ErrorCodeModel(70878, "已被红冲的单据不能进行红冲");
    ErrorCodeModel E70879 = new ErrorCodeModel(70879, "合并的付款单信息异常，请联系管理员");
    ErrorCodeModel E70880 = new ErrorCodeModel(70880, "借款单币别与费用报销单币别不一致");
    ErrorCodeModel E70881 = new ErrorCodeModel(70881, "仅制单人及上级可以操作,您暂无权限!");
    ErrorCodeModel E70882 = new ErrorCodeModel(70882, "仅已完成的单据可以红冲!");
    ErrorCodeModel E70883 = new ErrorCodeModel(70883, "红冲单,不能再次红冲!");
    ErrorCodeModel E70884 = new ErrorCodeModel(70884, "已被红冲的单据不能进行红冲!");
    ErrorCodeModel E70885 = new ErrorCodeModel(70885, "付款单不存在");
    ErrorCodeModel E70886 = new ErrorCodeModel(70886, "仅【已完成】状态的付款单可红冲");
    ErrorCodeModel E70887 = new ErrorCodeModel(70887, "借款单生成的付款单不支持红冲");
    ErrorCodeModel E70888 = new ErrorCodeModel(70888, "该单据已全额红冲，无法继续操作");
    ErrorCodeModel E70889 = new ErrorCodeModel(70889, "不支持的源单ID");
    ErrorCodeModel E70890 = new ErrorCodeModel(70890, "不支持的源单类型");
    ErrorCodeModel E70891 = new ErrorCodeModel(70891, "单据正在处理中，请稍后重试");
    ErrorCodeModel E70892 = new ErrorCodeModel(70892, "当前所选明细单据正在处理中，请稍后再试");
    ErrorCodeModel E70893 = new ErrorCodeModel(70893, "红冲失败，请联系管理员");
    ErrorCodeModel E70894 = new ErrorCodeModel(70894, "当前退款申请单未完成或已红冲，不可操作");
    ErrorCodeModel E70895 = new ErrorCodeModel(70895, "实付金额为0，不可红冲");
    ErrorCodeModel E70896 = new ErrorCodeModel(70896, "{0}，请重新选择单据！");
    ErrorCodeModel E70897 = new ErrorCodeModel(70897, "以下单据处于冻结状态，不允许删除：{0}");
    ErrorCodeModel E70898 = new ErrorCodeModel(70898, "以下单据已发送，不允许删除：{0}");
    ErrorCodeModel E74207 = new ErrorCodeModel(74207, "采购订单{0}不满足开票通知发起条件：单据状态须为执行中/已完成/已关闭，且开票状态须为未收票或部分收票");
    /**
     * 合同分类 (70900 ~ 70949)
     */
    ErrorCodeModel CONTRACT_CATEGORY_HAS_CHILD_CANT_DELETE = new ErrorCodeModel(70900, "选择的分类中某一个或多个包含子类,不能删除!");
    ErrorCodeModel CONTRACT_CATEGORY_HAS_CONTRACT_CANT_DELETE = new ErrorCodeModel(70901, "所选分类下还包含合同信息,请彻底移除后再删除分类!");
    ErrorCodeModel CONTRACT_CATEGORY_NAME_EXIST = new ErrorCodeModel(70902, "合同分类名称已存在!");
    ErrorCodeModel E70903 = new ErrorCodeModel(70903, "同一合同仅支持上传一个附件");
    ErrorCodeModel E70904 = new ErrorCodeModel(70904, "合同编码已存在!");
    ErrorCodeModel CONTRACT_CATEGORY_LEVEL_OUT_OF_RANGE = new ErrorCodeModel(70905, "合同分类层级超出上限!");
    ErrorCodeModel CONTRACT_CATEGORY_DELETE_NOT_SORT = new ErrorCodeModel(70906, "存在被删除的合同分类,请刷新后再排序!");
    ErrorCodeModel CONTRACT_CATEGORY_DUPLICATE_NAME_NOT_SORT = new ErrorCodeModel(70907, "操作失败,{0}下已存在相同名称的分类,不允许排序");
    ErrorCodeModel CONTRACT_CATEGORY_PARENT_NOT_EXIST = new ErrorCodeModel(70908, "上级分类不存在");
    ErrorCodeModel CONTRACT_NOT_EXIST = new ErrorCodeModel(70909, "合同不存在");
    ErrorCodeModel CONTRACT_CATEGORY_INIT_CANNOT_ADD_CHILD = new ErrorCodeModel(70910, "内置分类下不允许添加子节点！");
    ErrorCodeModel CONTRACT_CATEGORY_INIT_CANNOT_EDIT_OR_DELETE = new ErrorCodeModel(70911, "内置分类不允许编辑或删除！");
    ErrorCodeModel CONTRACT_CATEGORY_NOT_CHOOSE_ONESELF = new ErrorCodeModel(70912, "不能选择本身或下级作为上级节点！");
    ErrorCodeModel CONTRACT_CATEGORY_NOT_EXISTS = new ErrorCodeModel(70913, "未初始化默认未分组分类！");
    ErrorCodeModel CONTRACT_NAME_EXIST = new ErrorCodeModel(70914, "合同名称已存在!");
    ErrorCodeModel CONTRACT_ARCHIVED = new ErrorCodeModel(70915, "合同已归档，不允许修改或删除");
    ErrorCodeModel CONTRACT_BILL_ALREADY_BOUND = new ErrorCodeModel(70916, "来源单据已关联合同，不能重复新增或恢复");
    ErrorCodeModel CONTRACT_PERMISSION_DENIED = new ErrorCodeModel(70917, "您没有当前合同操作权限");
    ErrorCodeModel CONTRACT_SOURCE_INVALID = new ErrorCodeModel(70918, "来源单据不存在、未正式提交或尚未审批通过");
    ErrorCodeModel CONTRACT_READ_ONLY_FIELD = new ErrorCodeModel(70919, "合同类型、来源单据和业务合同分类不允许修改");
    ErrorCodeModel CONTRACT_REQUIRED_FIELD = new ErrorCodeModel(70920, "请完整填写合同名称、主体、签约主体及签约日期");
    ErrorCodeModel CONTRACT_PERIOD_INVALID = new ErrorCodeModel(70921, "合同期限须完整填写，且开始日期不能晚于结束日期");
    ErrorCodeModel CONTRACT_FIXED_CATEGORY = new ErrorCodeModel(70922, "业务合同分类固定，不允许维护");
    ErrorCodeModel CONTRACT_CATEGORY_DISABLED = new ErrorCodeModel(70923, "合同分类不存在、已停用或不属于当前合同类型");
    ErrorCodeModel CONTRACT_RECYCLE_STATE_INVALID = new ErrorCodeModel(70925, "合同回收站状态已变化，请刷新后重试");
    /**
     * 发票存根（70950 ~ 70999）
     */
    ErrorCodeModel E70950 = new ErrorCodeModel(70950, "附件仅支持PDF、OFD、XML或zip压缩包格式");
    ErrorCodeModel E70951 = new ErrorCodeModel(70951, "单个{0}不能超过{1}");
    ErrorCodeModel E70952 = new ErrorCodeModel(70952, "压缩包嵌套层级不能超过2层");
    ErrorCodeModel E70953 = new ErrorCodeModel(70953, "仅支持导入一种文件格式");
    ErrorCodeModel E70954 = new ErrorCodeModel(70954, "文件{0}超过50MB");
    ErrorCodeModel E70955 = new ErrorCodeModel(70955, "解压ZIP失败：{0}");
    ErrorCodeModel E70956 = new ErrorCodeModel(70956, "单次导入文件总数不能超过100个PDF/OFD/XML + 1个Excel");
    ErrorCodeModel E70957 = new ErrorCodeModel(70957, "Excel导入文件不能为空");
    ErrorCodeModel E70958 = new ErrorCodeModel(70958, "请上传正确的Excel格式文件（.xlsx或.xls）");
    ErrorCodeModel E70959 = new ErrorCodeModel(70959, "单个Excel导入文件不能超过5MB");
    ErrorCodeModel E70960 = new ErrorCodeModel(70960, "附件仅支持PDF、OFD、XML或zip压缩包格式");
    ErrorCodeModel E70961 = new ErrorCodeModel(70961, "单个压缩包不能超过500MB");
    ErrorCodeModel E70962 = new ErrorCodeModel(70962, "单个发票原件不能超过50MB");
    ErrorCodeModel E70963 = new ErrorCodeModel(70963, "存在多个附件时，所有附件必须是同一格式");
    ErrorCodeModel E70964 = new ErrorCodeModel(70964, "发票号码已存在");
    ErrorCodeModel E70965 = new ErrorCodeModel(70965, "发票原件已存在");
    ErrorCodeModel E70966 = new ErrorCodeModel(70966, "正数发票{0}不存在");
    ErrorCodeModel E70967 = new ErrorCodeModel(70967, "发票已被核销");
    ErrorCodeModel E70968 = new ErrorCodeModel(70968, "发票已被其他单据引用，无法修改");
    ErrorCodeModel E70969 = new ErrorCodeModel(70969, "所选发票存根不存在");
    ErrorCodeModel E70970 = new ErrorCodeModel(70970, "存在发票已被核销，无法删除");
    ErrorCodeModel E70971 = new ErrorCodeModel(70971, "存在发票已被其他单据引用，无法删除");
    ErrorCodeModel E70972 = new ErrorCodeModel(70972, "红冲金额不能大于总金额");
    ErrorCodeModel E70973 = new ErrorCodeModel(70973, "关联的发票号码不是正数发票");
    ErrorCodeModel E70974 = new ErrorCodeModel(70974, "关联的正数发票已被全额红冲");
    ErrorCodeModel E70975 = new ErrorCodeModel(70975, "核销金额不能大于总金额");
    ErrorCodeModel E70976 = new ErrorCodeModel(70976, "负数发票价税合计金额，不能大于正数发票剩余可红冲金额！");
    ErrorCodeModel E70977 = new ErrorCodeModel(70977, "总红冲金额不能大于正数发票的未核销金额");
    ErrorCodeModel E70978 = new ErrorCodeModel(70978, "核销的关联订单在本单不存在，请检查");
    ErrorCodeModel E70979 = new ErrorCodeModel(70979, "发票原件不存在");
    ErrorCodeModel E70980 = new ErrorCodeModel(70980, "发票{0}信息与存根匹配有误，请重新上传发票后再核销");
    ErrorCodeModel E70981 = new ErrorCodeModel(70981, "发票{0}核销金额超额，可核销金额：{1}，本次核销金额：{2}");
    ErrorCodeModel E70982 = new ErrorCodeModel(70982, "MD5计算失败");
    ErrorCodeModel E70983 = new ErrorCodeModel(70983, "创建临时文件失败");
    ErrorCodeModel E70984 = new ErrorCodeModel(70984, "附件解析异常");
    ErrorCodeModel E70985 = new ErrorCodeModel(70985, "发票原件不存在");
    ErrorCodeModel E70986 = new ErrorCodeModel(70986, "发票原件传参有误");
    ErrorCodeModel E70987 = new ErrorCodeModel(70987, "数据已被修改，请刷新后重试");
    ErrorCodeModel E70988 = new ErrorCodeModel(70988, "发票号码{0}的发票类型不匹配");
    ErrorCodeModel E70989 = new ErrorCodeModel(70989, "发票号码{0}多行相同但原件不同，请检查");
    ErrorCodeModel E70990 = new ErrorCodeModel(70990, "该发票存根已被核销，请解除核销记录后，再操作红冲！");
    ErrorCodeModel E70991 = new ErrorCodeModel(70991, "负数发票存根不支持红冲");
    ErrorCodeModel E70992 = new ErrorCodeModel(70992, "该正数发票已关联负数发票，不能删除！");
    ErrorCodeModel E70993 = new ErrorCodeModel(70993, "压缩包文件名编码无法识别，请以UTF-8或GBK格式重新打包ZIP后重试");
    ErrorCodeModel E71902 = new ErrorCodeModel(71902, "红冲价税合计必须为负数，不允许0或正数！");
    ErrorCodeModel E71903 = new ErrorCodeModel(71903, "所选发票不是未绑定的负数发票，无法红冲！");
    ErrorCodeModel FMS_OUTPUT_INVOICE_DATA_MODIFIED = new ErrorCodeModel(71904, "单据数据已被修改，请刷新页面后重新确认开票");
    ErrorCodeModel FMS_STUB_NEGATIVE_FILE_REQUIRED = new ErrorCodeModel(71905, "发票原件不能为空，请上传发票原件！");

    // ========== 发票模块补充（开票申请单/销项发票/进项发票/开票通知单/发票存根） ==========
    ErrorCodeModel FMS_INPUT_PAYMENT_APPLY_CODE_EMPTY = new ErrorCodeModel(70899, "请输入付款申请单号");
    ErrorCodeModel FMS_STUB_BILL_TYPE_CANNOT_MODIFY = new ErrorCodeModel(70994, "不允许修改发票正负类型");
    ErrorCodeModel FMS_STUB_NEGATIVE_CANNOT_MODIFY_RELATED = new ErrorCodeModel(70995, "负数发票不允许修改关联的正数发票");
    ErrorCodeModel FMS_INPUT_INVOICE_REL_CONTENT_ABNORMAL = new ErrorCodeModel(70996, "进项发票关联开票内容存在异常");
    ErrorCodeModel FMS_OUTPUT_INVOICE_REL_CONTENT_ABNORMAL = new ErrorCodeModel(70997, "销项发票关联开票内容存在异常");
    ErrorCodeModel FMS_INPUT_INVOICE_DATA_MODIFIED = new ErrorCodeModel(70998, "单据数据已被修改，请刷新页面后重新确认核销");
    ErrorCodeModel FMS_NOTIFICATION_DATA_MODIFIED = new ErrorCodeModel(70999, "数据已被修改，请刷新重试");

    /**
     * 货物报关单（74100 ~ 74199）。注意：71100~71108 曾与 CoErrorCode（协同文档模块）冲突已迁移；新增段前须全局 grep ErrorCodeModel((74[0-9]{2}) 查重
     */
    ErrorCodeModel CUSTOMS_GOODS_IMPORT_EXCEL_REQUIRED = new ErrorCodeModel(74100, "请上传报关数据 Excel 文件");
    ErrorCodeModel CUSTOMS_GOODS_IMPORT_FILE_EMPTY = new ErrorCodeModel(74101, "文件读取失败或内容为空");
    ErrorCodeModel CUSTOMS_GOODS_IMPORT_CONCURRENT = new ErrorCodeModel(74102, "相同导入任务正在执行，请稍后再试");
    ErrorCodeModel CUSTOMS_GOODS_IMPORT_ORIGINAL_REQUIRED = new ErrorCodeModel(74103, "请上传单证原件文件");
    ErrorCodeModel CUSTOMS_GOODS_IMPORT_MODE_INVALID = new ErrorCodeModel(74104, "导入模式不合法");
    ErrorCodeModel CUSTOMS_GOODS_IMPORT_PARSE_FAIL = new ErrorCodeModel(74105, "文件解析失败，请确认为单一窗口导出的模板格式");
    ErrorCodeModel CUSTOMS_GOODS_DECLARATION_NOT_EXIST = new ErrorCodeModel(74106, "报关单不存在或已被删除");
    ErrorCodeModel CUSTOMS_GOODS_IMPORT_BATCH_NOT_FOUND = new ErrorCodeModel(74107, "导入记录不存在或已被删除");
    ErrorCodeModel CUSTOMS_GOODS_CONFIRM_EXPIRED = new ErrorCodeModel(74108, "确认已超时或凭证已失效，请重新发起导入");
    ErrorCodeModel CUSTOMS_GOODS_TEMPLATE_SUFFIX = new ErrorCodeModel(74109, "仅支持 .xls/.xlsx 格式的批量导入模板");
    ErrorCodeModel CUSTOMS_GOODS_TEMPLATE_SIZE = new ErrorCodeModel(74110, "文件大小不能超过 20MB");
    ErrorCodeModel CUSTOMS_GOODS_IMPORT_EMPTY = new ErrorCodeModel(74111, "无可导入数据（数据全部异常或原件均未匹配），请修正后重新导入");
    ErrorCodeModel CUSTOMS_GOODS_IMPORT_DATA_INVALID = new ErrorCodeModel(74112, "导入数据校验未通过：{0}");
    ErrorCodeModel CUSTOMS_GOODS_ORIGINAL_DELETE_INVALID = new ErrorCodeModel(74113, "单证原件删除失败：附件不存在或不属于该报关单");
    ErrorCodeModel CUSTOMS_GOODS_EXPORT_FAILED = new ErrorCodeModel(74114, "货物报关单列表导出失败，请稍后重试");
    ErrorCodeModel CUSTOMS_GOODS_IMPORT_RECORD_DELETE_NOT_FOUND = new ErrorCodeModel(74115, "删除失败：所选导入记录不存在，请刷新后重试");
    ErrorCodeModel FMS_STUB_NEGATIVE_CANNOT_DELETE = new ErrorCodeModel(71900, "负数发票存根不支持删除!");
    ErrorCodeModel FMS_STUB_INVOICE_FILE_OCCUPIED = new ErrorCodeModel(71901, "发票原件已存在，已被其它发票存根占用（{0}）");

    /**
     * 退税申报单（72700 ~ 72799）。
     */
    ErrorCodeModel E74200 = new ErrorCodeModel(74200, "退税申报批次不存在或无权限访问");
    ErrorCodeModel E74201 = new ErrorCodeModel(74201, "导入文件大小不能超过5MB");
    ErrorCodeModel E74202 = new ErrorCodeModel(74202, "本次核销金额超过可核销金额：{0}");
    ErrorCodeModel E74203 = new ErrorCodeModel(74203, "本次核销金额必须大于0");
    ErrorCodeModel E74204 = new ErrorCodeModel(74204, "请至少输入一行本次核销金额");
    ErrorCodeModel E74205 = new ErrorCodeModel(74205, "收款单不存在或当前不可核销");
    ErrorCodeModel E74206 = new ErrorCodeModel(74206, "核销流水不存在、已删除或不属于当前申报单");
    ErrorCodeModel E74208 = new ErrorCodeModel(74208, "仅支持删除未到账的数据！");
    ErrorCodeModel E74209 = new ErrorCodeModel(74209, "退税备案记录不存在或已被删除");
    ErrorCodeModel E74210 = new ErrorCodeModel(74210, "预警提醒人不能为空：请至少配置一类触达对象");
    ErrorCodeModel E74211 = new ErrorCodeModel(74211, "资料文件上传失败：{0}");
    ErrorCodeModel E74214 = new ErrorCodeModel(74214, "备案预警规则保存失败：{0}");
    ErrorCodeModel E74213 = new ErrorCodeModel(74213, "退税备案导出失败：{0}");
    ErrorCodeModel E74212 = new ErrorCodeModel(74212, "来源同步的资料文件不能在此删除，请到来源模块删除后自动同步移除");

    // 库存对账：原 70990~70996 与 master 发票存根/红冲段撞号（合并自 master），整块迁移至 70940~70946
    ErrorCodeModel INVENTORY_RECONCILIATION_DATE_INVALID = new ErrorCodeModel(70940, "库存对账日期范围不合法");
    ErrorCodeModel INVENTORY_RECONCILIATION_BUILD_ID_REQUIRED = new ErrorCodeModel(70941, "库存对账构建ID不能为空");
    ErrorCodeModel INVENTORY_RECONCILIATION_BUILD_NOT_FOUND = new ErrorCodeModel(70942, "库存对账构建不存在或无权访问");
    ErrorCodeModel INVENTORY_RECONCILIATION_BUILD_NOT_READY = new ErrorCodeModel(70943, "库存对账结果尚未就绪或已过期");
    ErrorCodeModel INVENTORY_RECONCILIATION_BUILD_DATE_MISMATCH = new ErrorCodeModel(70944, "查询日期与库存对账构建不一致");
    ErrorCodeModel INVENTORY_RECONCILIATION_EXPORT_LIMIT_EXCEEDED = new ErrorCodeModel(70945, "库存对账导出数据超过上限");
    ErrorCodeModel INVENTORY_RECONCILIATION_WMS_UNAVAILABLE = new ErrorCodeModel(70946, "WMS库存事实查询失败，请稍后重试");

    /**
     * 收款本位币金额依据校验。
     */
    ErrorCodeModel COLLECTION_AMOUNT_BASIS_INVALID = new ErrorCodeModel(70010, "收款金额缺少可靠的币别、日期或汇率依据，请核对原单");
    ErrorCodeModel COLLECTION_CURRENCY_INVALID = new ErrorCodeModel(70011, "收款币别不存在，请刷新后重试");
    ErrorCodeModel COLLECTION_SHARE_CURRENCY_MISMATCH = new ErrorCodeModel(70012, "结汇分摊仅支持相同收汇币别，请分批操作");

    /**
     * 空方法
     */
    @Override
    void empty();
}
