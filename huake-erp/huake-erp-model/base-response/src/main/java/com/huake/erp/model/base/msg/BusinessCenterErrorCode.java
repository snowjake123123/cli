package com.huake.erp.model.base.msg;

import com.huake.erp.model.base.response.ErrorCodeModel;

/**
 * 业务中心错误码（30000 ~ 39999）
 *
 * 新增错误码时，以数字错误码为 key，同步配置中英文文案：
 * 中文：huake-erp-starter/src/main/resources/i18n/error-code/businesscenter.properties
 * 英文：huake-erp-starter/src/main/resources/i18n/error-code/businesscenter_en.properties
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-23
 */
public interface BusinessCenterErrorCode extends BaseErrorCode {

    /**
     * 业务中心锁单错误码提示信息码 30000 - 30499
     */
    ErrorCodeModel BIZ_ORDER_LOCK_BE_EDITING = new ErrorCodeModel(30000, "正在编辑该订单,请稍后!");
    ErrorCodeModel BIZ_ORDER_LOCK_RELEASE_FALSE = new ErrorCodeModel(30001, "该订单释放失败,请联系管理员!");
    ErrorCodeModel BIZ_ORDER_LOCK = new ErrorCodeModel(30002, "该订单已被锁定,请关闭后尝试重新打开!");
    ErrorCodeModel BIZ_ORDER_LOCK_FALSE = new ErrorCodeModel(30003, "锁单失败,请刷新后重试!");
    ErrorCodeModel BIZ_CONTAINS_UNUSED_PRODUCT = new ErrorCodeModel(30004, "单据存在非在售产品,不能生成销售订单!");

    /**
     * 业务中心通用错误信息 30500 - 30749
     */
    ErrorCodeModel BIZ_SELECTED_DATA_NOT_EXIST = new ErrorCodeModel(30500, "所选数据不存在或已删除!");
    ErrorCodeModel BIZ_UNSELECTED_DATA = new ErrorCodeModel(30501, "请选择需要删除的数据!");
    ErrorCodeModel BIZ_SELECTED_DATA_NOT_DELETE = new ErrorCodeModel(30502, "所选单据不允许删除!");
    ErrorCodeModel BIZ_SELECTED_DATA_NOT_CANCELLATION = new ErrorCodeModel(30503, "所选订单不允许作废!");
    ErrorCodeModel BIZ_SELECTED_DATA_NOT_REGAIN = new ErrorCodeModel(30504, "所选订单不允许取消作废!");
    ErrorCodeModel BIZ_SELECTED_DATA_NOT_SUBMIT = new ErrorCodeModel(30505, "所选订单不允许发起审核!");
    ErrorCodeModel BIZ_SELECTED_DATA_NOT_UPDATE = new ErrorCodeModel(30508, "所选订单不允许修改!");
    ErrorCodeModel BIZ_SELECTED_DATA_APPROVE_DISABLE = new ErrorCodeModel(30510, "订单未开启审批，不能发起审批!");
    ErrorCodeModel BIZ_APPROVAL_PASS_NOT_UPDATE = new ErrorCodeModel(30512, "审批通过的单据不允许修改!");
    ErrorCodeModel BIZ_PARAM_EXCEPTION = new ErrorCodeModel(30513, "传递数据信息异常，请联系管理员!");
    ErrorCodeModel TOTAL_AMOUNT_IS_ZERO = new ErrorCodeModel(30514, "采购订单金额为0，无需生成付款申请单!");
    ErrorCodeModel BIZ_AUTOMATIC_CIRCU_NOT_REMOVE = new ErrorCodeModel(30515, "存在自动流转的单据,不允许删除!");
    ErrorCodeModel SAVE_FAILED = new ErrorCodeModel(30516, "保存失败!");
    ErrorCodeModel UPDATE_FAILED = new ErrorCodeModel(30517, "修改失败!");
    ErrorCodeModel DOCUMENT_ID_CANNOT_BE_EMPTY = new ErrorCodeModel(30518, "单据ID不能为空!");
    ErrorCodeModel NO_PERMISSION_TO_VIEW_THIS_DOCUMENT = new ErrorCodeModel(30519, "您无查看此单据权限!");
    ErrorCodeModel BUSINESS_TYPE_CANNOT_BE_EMPTY = new ErrorCodeModel(30520, "业务类型不能为空!");
    ErrorCodeModel BIZ_SELECTED_SPU_TAKE_DOWN = new ErrorCodeModel(30521, "产品{0}已下架");
    ErrorCodeModel BIZ_SPU_NOT_EXISTS = new ErrorCodeModel(30522, "产品不存在!");
    ErrorCodeModel TOTAL_BASE_CURRENCY_AMOUNT_IS_ZERO = new ErrorCodeModel(30523, "采购订单本位币金额为0，无需生成付款申请单!");
    ErrorCodeModel BIZ_SELECTED_DATA_NOT_CANCEL = new ErrorCodeModel(30524, "仅变更人及上级、销售制单人及上级可进行操作，您暂无权限！");
    ErrorCodeModel BIZ_SELECTED_PERMISSION_NOT_UPDATE = new ErrorCodeModel(30525, "您无权修改本单据!");
    ErrorCodeModel BIZ_NOT_INCOMPLETE_CANNOT_GENERATE_DOWNSTREAM = new ErrorCodeModel(30526, "仅未完成的源单允许生成下游单据！");
    ErrorCodeModel BIZ_DOWNSTREAM_SUPPLIER_NOT_EXIST = new ErrorCodeModel(30527, "下游单据生成失败：产品或辅料缺少供货商信息！");
    ErrorCodeModel BIZ_DOWNSTREAM_MATERIAL_NOT_EXISTS = new ErrorCodeModel(30528, "当前单据无物料信息，无需生成下游！");
    ErrorCodeModel BIZ_DOWNSTREAM_MATERIAL_STOCK_SUFFICIENT = new ErrorCodeModel(30529, "当前物料库存充足，无需生成下游单据");
    ErrorCodeModel BIZ_DOWNSTREAM_PRODUCT_TYPE_NOT_MATCH = new ErrorCodeModel(30530, "无{0}的产品，无需生成下游！");
    ErrorCodeModel BIZ_HAS_DOWNSTREAM_CANNOT_DELETE = new ErrorCodeModel(30531, "已存在下游单据，无法删除！");

    /**
     * 销售询价单 30750 - 30999
     */
    ErrorCodeModel STATUS_DOES_NOT_MEET_THE_DELETION_RULES = new ErrorCodeModel(30750, "仅可删除咨询中，且未关联采购询价单的单据");
    ErrorCodeModel CORRESPONDING_SALES_INQUIRY_FORM_HAS_BEEN_COMPLETED = new ErrorCodeModel(30751, "已有对应的销售询价单已完成，不允许删除");
    ErrorCodeModel CHAT_ATTACHMENT_CANNOT_BE_EMPTY = new ErrorCodeModel(30752, "聊天附件不能为空");
    ErrorCodeModel MESSAGES_SENT_MORE_THAN_THREE_MINUTES_AGO_CANNOT_BE_RECALLED = new ErrorCodeModel(30753, "超过三分钟的消息无法撤回");
    ErrorCodeModel CHAT_MESSAGE_ONLY_SENDER_CAN_OPERATE = new ErrorCodeModel(30754, "仅消息发送人可执行此操作");
    ErrorCodeModel CHAT_MESSAGE_ALREADY_RECALLED = new ErrorCodeModel(30755, "消息已撤回");

    /**
     * 业务中心销售报价单错误信息 31000 - 31499
     */
    ErrorCodeModel BIZ_INQUIRER_CANNOT_NOT_RECIPIENT = new ErrorCodeModel(31002, "所选接收人/参与人不能为当前询价人!");
    ErrorCodeModel BIZ_CANNOT_GENERATE_EXPORT_ORDER = new ErrorCodeModel(31003, "内销报价单只可生成内销订单!");
    ErrorCodeModel BIZ_CANNOT_GENERATE_DOMESTIC_ORDER = new ErrorCodeModel(31004, "出口报价单只可生成出口订单!");
    ErrorCodeModel BIZ_OFFER_VALIDITY_EXPIRED = new ErrorCodeModel(31005, "报价有效期已过,不允许提交!");
    ErrorCodeModel BIZ_PRODUCT_NOT_FOR_SALE = new ErrorCodeModel(31006, "非在售产品不允许生成销售订单:{0}");
    ErrorCodeModel BIZ_QUOTATION_VALIDITY_PARAM_EXCEPTION = new ErrorCodeModel(31007, "报价有效期参数异常!");
    ErrorCodeModel BIZ_QUOTATION_APPROVED_PASS = new ErrorCodeModel(31008, "已有审批节点审批通过，不允许修改!");
    ErrorCodeModel BIZ_SELECTED_QUOTATION_STATUS_EXCEPTION = new ErrorCodeModel(31009, "所选报价单状态异常，请联系管理员!");
    ErrorCodeModel BIZ_QUOTATION_SUBMIT_FAILED = new ErrorCodeModel(31010, "报价单提交失败!");
    ErrorCodeModel BIZ_NOT_APPROVED_PASS_CANNOT_SUBMIT = new ErrorCodeModel(31011, "审核未通过订单不允许提交!");
    ErrorCodeModel BIZ_NOT_INCOMPLETE_CANNOT_MODIFIED = new ErrorCodeModel(31012, "非未完成单据不能修改!");
    ErrorCodeModel BIZ_NOT_INCOMPLETE_CANNOT_SUBMIT = new ErrorCodeModel(31013, "非未完成或审批中的单据不能提交!");
    ErrorCodeModel QUOTATION_INFORMATION_QUERY_FAILED = new ErrorCodeModel(31014, "报价单信息查询失败!");
    ErrorCodeModel QUOTATION_PRODUCT_INFORMATION_QUERY_FAILED = new ErrorCodeModel(31015, "报价单产品信息查询失败!");
    ErrorCodeModel QUOTATION_FEE_INFORMATION_QUERY_FAILED = new ErrorCodeModel(31016, "报价单费用信息查询失败!");
    ErrorCodeModel QUOTATION_HAS_NON_CANCELLED_SALE_ORDER = new ErrorCodeModel(31017, "该报价单已关联非作废销售订单，无法再次生成");

    /**
     * 销售报价单导入导出错误信息 31500 ~ 31999
     */
    ErrorCodeModel BIZ_IMPORT_BASE_DATA_EMPTY =
            new ErrorCodeModel(31500, "导入基础数据为空!");
    ErrorCodeModel BIZ_IMPORT_PRODUCT_DATA_EMPTY =
            new ErrorCodeModel(31501, "导入产品数据为空!");
    ErrorCodeModel BIZ_IMPORT_DATA_ABNORMAL =
            new ErrorCodeModel(31502, "导入数据异常!");
    ErrorCodeModel BIZ_IMPORT_DATA_CODE_DUPLICATION =
            new ErrorCodeModel(31503, "导入单据编码重复!");
    ErrorCodeModel NO_CORRESPONDING_DOCUMENTS_MATCHED =
            new ErrorCodeModel(31504, "以下单据编号未匹配到相应单据：{0}");
    ErrorCodeModel THE_QUOTATION_TYPE_IS_INCORRECT =
            new ErrorCodeModel(31505, "以下报价类型有误：{0}");
    ErrorCodeModel THE_CUSTOMER_CODE_IS_INCORRECT =
            new ErrorCodeModel(31506, "以下客户编码有误：{0}");
    ErrorCodeModel THE_CONTACT_NUMBER_IS_INCORRECT =
            new ErrorCodeModel(31507, "以下联系人编号有误：{0}");
    ErrorCodeModel REQUIRED_FIELDS_ARE_MISSING =
            new ErrorCodeModel(31508, "产品{0}档案信息缺失必填字段");

    /**
     * 业务中行出口订单 32000  - 32999
     */
    ErrorCodeModel BIZ_BASE_CONTACT_STATUS_ERROR = new ErrorCodeModel(32002, "联系人状态错误");
    ErrorCodeModel BIZ_BASE_DEPT_NOT_EXISTS = new ErrorCodeModel(32003, "部门不存在");
    ErrorCodeModel BIZ_BASE_CURRENCY_NOT_EXISTS = new ErrorCodeModel(32004, "币别不存在");
    ErrorCodeModel BIZ_BASE_CURRENCY_STATUS_ERROR = new ErrorCodeModel(32005, "币别状态有误");
    ErrorCodeModel BIZ_BASE_PRODUCT_NOT_EXIST = new ErrorCodeModel(32006, "存在未知的产品");
    // TODO: 2025/12/12 待处理国际化
    ErrorCodeModel BIZ_BASE_COST_NO_EXIST = new ErrorCodeModel(32008, "存在未知的费用信息");
    ErrorCodeModel BIZ_BASE_COST_STATUS_ERROR = new ErrorCodeModel(32009, "费用状态有误");
    ErrorCodeModel BIZ_BASE_PAYMENT_NO_EXIST = new ErrorCodeModel(32010, "存在未知的付费方式");
    ErrorCodeModel BIZ_BASE_PAYMENT_STATUS_ERROR = new ErrorCodeModel(32011, "付费方式状态有误");
    ErrorCodeModel BIZ_BASE_PRODUCT_NO_SELL = new ErrorCodeModel(32007, "存在未在售的产品");


    ErrorCodeModel BIZ_BASE_ORDER_CLAUSE_NO_EXIST = new ErrorCodeModel(32012, "订单条款不存在");
    ErrorCodeModel BIZ_BASE_ORDER_CLAUSE_STATUS_ERROR = new ErrorCodeModel(32013, "订单条款状态有误");
    ErrorCodeModel BIZ_BASE_SETTLEMENT_METHOD_NO_EXIST = new ErrorCodeModel(32014, "存在未知的结算方式");
    ErrorCodeModel BIZ_BASE_BANK_ACCOUNT_NO_EXIST = new ErrorCodeModel(32016, "存在未知的收款账户");
    ErrorCodeModel BIZ_BASE_BANK_ACCOUNT_STATUS_ERROR = new ErrorCodeModel(32017, "收款账户状态有误");
    ErrorCodeModel BIZ_BASE_COLLECTION_TIME_STATUS_ERROR = new ErrorCodeModel(32018, "付款日期有误");
    ErrorCodeModel BIZ_BASE_ORDER_NOT_EXIST = new ErrorCodeModel(32019, "订单不存在");
    ErrorCodeModel BIZ_BASE_UPDATE_ERROR = new ErrorCodeModel(32020, "订单不能编辑");
    ErrorCodeModel BIZ_BASE_DEL_STATUS_ERROR = new ErrorCodeModel(32021, "存在不能删除的订单,请检查");
    ErrorCodeModel BIZ_BASE_VOID_STATUS_ERROR = new ErrorCodeModel(32022, "所选单据不能作废!");
    ErrorCodeModel BIZ_BASE_CANCEL_STATUS_ERROR = new ErrorCodeModel(32023, "存在不能取消作废的订单,请检查");
    ErrorCodeModel BIZ_BASE_VALIDITY_ERROR = new ErrorCodeModel(32024, "单据已过期!");
    ErrorCodeModel BIZ_BASE_PROCESS_CANCEL_STATUS_ERROR = new ErrorCodeModel(32025, "所选单据不能取消提交!");
    ErrorCodeModel BIZ_BASE_GENERATE_QUOTATION_TYPE_ERROR = new ErrorCodeModel(32026, "请选择出口报价的数据生成出口订单!");
    ErrorCodeModel BIZ_BASE_GENERATE_QUOTATION_EXECUTE_ERROR = new ErrorCodeModel(32027, "存在单据非执行中的报价单!");
    ErrorCodeModel BIZ_BASE_GENERATE_CUSTOMER_ERROR = new ErrorCodeModel(32029, "统一客户的报价单才能合并!");
    ErrorCodeModel BIZ_BASE_GENERATE_CURRENCY_ERROR = new ErrorCodeModel(32030, "统一币别的报价单才能合并!");
    ErrorCodeModel BIZ_BASE_GENERATE_QUOTATION_NOT_EXISTS = new ErrorCodeModel(32031, "存在未知的报价单!");

    ErrorCodeModel BIZ_BASE_DEL_NUMBER_ERROR = new ErrorCodeModel(32033, "请选择要删除的单据");
    ErrorCodeModel BIZ_BASE_ID_NOT_EXIST = new ErrorCodeModel(32034, "请选择需要取消提交的单据!");
    ErrorCodeModel BIZ_BASE_VOID_NUMBER_ERROR = new ErrorCodeModel(32035, "请选择需要作废的单据!");
    ErrorCodeModel BIZ_BASE_CANCEL_VOID_NUMBER_ERROR = new ErrorCodeModel(32036, "请选择单据!");
    ErrorCodeModel BIZ_BASE_DEL_EXISTS_DOWNSTREAM_ERROR = new ErrorCodeModel(32037, "该单据有下游关联单据,无法删除!");
    ErrorCodeModel BIZ_MARK_NOT_MODIFY = new ErrorCodeModel(32039, "唛头信息已锁定,不能修改");
    ErrorCodeModel BIZ_TRANS_PLAN_ADDRESS_NOT_ONE = new ErrorCodeModel(32041, "运输方案中的客户收货地址只能设置一个");
    ErrorCodeModel BIZ_EXPORT_ORDER_NO_FOUND = new ErrorCodeModel(32042, "出口订单不存在");
    ErrorCodeModel BIZ_ORDER_AMOUNT_CANNOT_BE_NEGATIVE = new ErrorCodeModel(32043, "订单金额不能小于0");
    ErrorCodeModel BIZ_IMPORT_ORDER_IMPORT_ERROR = new ErrorCodeModel(32044, "出口订单导入失败");
    ErrorCodeModel BIZ_IMPORT_REPEAT_CODE = new ErrorCodeModel(32045, "导入失败：%s订单编码存在重复,不允许导入");
    ErrorCodeModel BIZ_IMPORT_SALE_TYPE_ERROR = new ErrorCodeModel(32046, "导入失败：销售类型有误,请检查");
    ErrorCodeModel BIZ_IMPORT_TRADE_TERM_ERROR = new ErrorCodeModel(32048, "导入失败：贸易术语有误,请检查");
    ErrorCodeModel BIZ_IMPORT_DECLARE_CUSTOMS_ERROR = new ErrorCodeModel(32049, "导入失败：是否报关有误,请检查");
    ErrorCodeModel BIZ_IMPORT_COMMODITY_INSPECTION_ERROR = new ErrorCodeModel(32050, "导入失败：是否商检有误,请检查");
    ErrorCodeModel BIZ_IMPORT_TAX_ERROR = new ErrorCodeModel(32051, "导入失败：是否含税有误,请检查");
    ErrorCodeModel BIZ_IMPORT_COLLECTION_TERM_ERROR = new ErrorCodeModel(32052, "导入失败：收款条件有误,请检查");
    ErrorCodeModel BIZ_IMPORT_TAX_REFUND_METHOD_ERROR = new ErrorCodeModel(32053, "导入失败：退税方式有误,请检查");
    ErrorCodeModel BIZ_IMPORT_PRODUCT_CODE_ERROR = new ErrorCodeModel(32054, "导入失败：产品信息单据编号%s未关联到出口订单");
    ErrorCodeModel BIZ_IMPORT_PRODUCT_STOCK_UP_ERROR = new ErrorCodeModel(32055, "导入失败：备货方式有误,请检查");
    ErrorCodeModel BIZ_IMPORT_COST_CODE_ERROR = new ErrorCodeModel(32056, "导入失败：费用信息单据编号%s未关联到出口订单");
    ErrorCodeModel BIZ_IMPORT_TRANS_PLAN_CODE_ERROR = new ErrorCodeModel(32057, "导入失败：运输方案信息单据编号%s未关联到出口订单");
    ErrorCodeModel BIZ_IMPORT_NO_ORDER_ERROR = new ErrorCodeModel(32058, "导入失败：无订单数据");
    ErrorCodeModel BIZ_IMPORT_NO_PRODUCT_ERROR = new ErrorCodeModel(32059, "导入失败：缺少必要的产品信息");
    ErrorCodeModel BIZ_IMPORT_ORDER_LACK_PRODUCT_ERROR = new ErrorCodeModel(32060, "导入失败：%s单据编号的出口订单缺少必要的产品信息");
    ErrorCodeModel BIZ_SOURCE_QUOTATION_NOT_COMPLETED = new ErrorCodeModel(32064, "操作失败，源报价单已完成!");
    ErrorCodeModel BIZ_EXPORT_ORDER_DEL_EXISTS_DECLARATION_DOCUMENTS_ERROR = new ErrorCodeModel(32066, "出口订单关联的报关单证已完成，无法删除");
    ErrorCodeModel BIZ_EXPORT_ORDER_DEL_EXISTS_UN_COMPLETED_DECLARATION_DOCUMENTS_ERROR = new ErrorCodeModel(32067, "出口订单存在关联的未完成状态的报关单证，无法删除");
    /**
     * 业务中心-内销订单 33000  - 33999
     */
    ErrorCodeModel BIZ_BASE_ORDER_ERROR = new ErrorCodeModel(33000, "选择内销订单存在异常,请联系管理员!");
    ErrorCodeModel BIZ_BASE_ORDER_EXPIRED = new ErrorCodeModel(33002, "所选内销订单已过有效期");
    ErrorCodeModel BIZ_BASE_ORDER_NO_EXIST = new ErrorCodeModel(33003, "内销订单不存在");
    ErrorCodeModel BIZ_BASE_ORDER_STATUS_INCOMPLETE_ERROR = new ErrorCodeModel(33004, "所选内销订单存在未完成或执行中单据,操作失败");
    ErrorCodeModel BIZ_BASE_ORDER_WITHOUT_PRODUCT = new ErrorCodeModel(33006, "提交订单必须包含产品信息,请核实");
    ErrorCodeModel BIZ_BASE_ORDER_WITHOUT_PRODUCT_UNIT_PRICE = new ErrorCodeModel(33009, "产品的单价信息必须填写,请核实");
    ErrorCodeModel BIZ_BASE_ORDER_WITHOUT_PRODUCT_QUANTITY = new ErrorCodeModel(33010, "产品的数量信息必须填写,请核实");
    ErrorCodeModel BIZ_BASE_ORDER_WITHOUT_PRODUCT_AMOUNT = new ErrorCodeModel(33011, "产品的金额信息必须填写,请核实");
    ErrorCodeModel BIZ_SUBMIT_AND_EDIT_FAILED = new ErrorCodeModel(33012, "提交单据时，更新单据信息失败!");
    ErrorCodeModel GENERATED_DOCUMENTS_DO_NOT_ALLOW_DELETION = new ErrorCodeModel(33013, "报价单生成的销售订单不允许删除");

    /**
     * 采购订单错误信息 34000 ~ 34999
     */
    ErrorCodeModel COMPLETED_ORDER_CAN_NOT_SEND_MSG = new ErrorCodeModel(34000, "已完成状态的单据不允许发送消息!");
    ErrorCodeModel CHAT_GROUP_NOT_EXIST = new ErrorCodeModel(34001, "聊天群组不存在!");
    ErrorCodeModel CHAT_MEMBER_NOT_IN_GROUP = new ErrorCodeModel(34002, "您当前不在该群组,暂不能发言");

    ErrorCodeModel BIZ_SELECTED_DATA_CANNOT_MERGE_GENERATE = new ErrorCodeModel(34004, "单据状态不是执行中不能生成付款申请单!");
    ErrorCodeModel BIZ_SELECTED_DATA_CANNOT_GENERATE_PAYMENT_APPLY_BILL = new ErrorCodeModel(34005, "当前订单申请金额已等于订单金额，无需再次申请!");
    ErrorCodeModel BIZ_FILE_UPDATE_FALSE = new ErrorCodeModel(34006, "文件更新失败,请重试!");
    ErrorCodeModel BIZ_ORDER_INFO_SAVE_FAILED = new ErrorCodeModel(34007, "订单信息保存失败!");
    ErrorCodeModel BIZ_PURCHASE_ORDER_IMPORT_ERROR = new ErrorCodeModel(34008, "采购订单导入失败{0}{1}");

    ErrorCodeModel BIZ_SELECTED_DATA_SUPPLIER_INCONSISTENCY =
            new ErrorCodeModel(34009, "所选采购订单的供货商不一致，不能合并申请!");
    ErrorCodeModel BIZ_SELECTED_DATA_CURRENCY_INCONSISTENCY =
            new ErrorCodeModel(34010, "所选采购订单的币别不一致，不能合并申请!");
    ErrorCodeModel BIZ_SELECTED_DATA_TAX_INCONSISTENCY =
            new ErrorCodeModel(34011, "所选采购订单的含税状态不一致，不能合并申请!");
    ErrorCodeModel BIZ_SELECTED_DATA_SUB_DEFICIENCY =
            new ErrorCodeModel(34012, "合并子单信息缺失，请重试!");
    ErrorCodeModel BIZ_TRADE_INFO_EXCEPTION =
            new ErrorCodeModel(34013, "交易信息数据异常，请联系管理员!");
    ErrorCodeModel BIZ_FINANCE_INFO_EXCEPTION =
            new ErrorCodeModel(34014, "财务信息数据异常，请联系管理员!");
    ErrorCodeModel BIZ_LOGISTICS_INFO_EXCEPTION =
            new ErrorCodeModel(34015, "物流信息数据异常，请联系管理员!");

    ErrorCodeModel BIZ_PURCHASE_ORDER_NO_EXISTS = new ErrorCodeModel(34016, "采购订单不存在");
    ErrorCodeModel BIZ_PAYMENT_RATIO_NOT_100_ERROR = new ErrorCodeModel(34017, "支付比例未满100%，请重新输入");
    ErrorCodeModel STATISTIC_ERROR_CODE_REPEAT = new ErrorCodeModel(34018, "统计数据错误，请联系管理员!");
    ErrorCodeModel BIZ_INQUIRY_PRODUCT_NOT_EXIST = new ErrorCodeModel(34019, "所选产品已不存在，请重新选择!");
    ErrorCodeModel DOCUMENT_STATUS_NOT_UNFINISHED_CANNOT_BE_DELETED = new ErrorCodeModel(34020, "单据：[{0}] 状态不是未完成，不能删除");
    ErrorCodeModel DOCUMENT_STATUS_NOT_UNSUBMIT_AND_REJECTED_CANNOT_BE_DELETED = new ErrorCodeModel(34021, "单据：[{0}] 状态不是未提交、审核驳回，不能删除");
    ErrorCodeModel DOCUMENT_GENERATED_BY_THE_UPSTREAM_CANNOT_BE_DELETED = new ErrorCodeModel(34022, "单据：[{0}] 是由上游业务生成，不能删除");
    ErrorCodeModel DOCUMENT_INVALIDATED_CANNOT_BE_DELETED = new ErrorCodeModel(34023, "单据：[{0}] 为作废单据，不能删除!");
    ErrorCodeModel MERGED_MAIN_DOCUMENT_NOT_ALLOWED_TO_BE_TEMPORARILY_SAVED = new ErrorCodeModel(34024, "合并后的主单不允许暂存!");
    ErrorCodeModel NEWLY_ADDED_PURCHASE_ORDER_CANNOT_GENERATE_A_FACTORY_DELIVERY = new ErrorCodeModel(34025, "新增的采购订单，不能生成工厂发货单!");
    ErrorCodeModel MERGED_PURCHASE_ORDERS_CANNOT_GENERATE_FACTORY_DELIVERY = new ErrorCodeModel(34026, "合并采购订单，不能生成工厂发货单!");
    ErrorCodeModel CURRENT_PURCHASE_ORDER_STATUS_CONNOT_ALLOW_GENERATION_FACTORY_DELIVERY = new ErrorCodeModel(34027, "当前采购订单状态不能生成工厂发货单!");
    ErrorCodeModel PURCHASE_ORDER_WITH_UNPAID_FACTORY_DELIVERY_NOTES_CANNOT_BE_REGENERATED = new ErrorCodeModel(34028, "采购订单存在未入库的工厂发货单，不能重复生成!");
    ErrorCodeModel PURCHASE_ORDER_RECEIVED_INTO_WAREHOUSE_CANNOT_GENERATE_FACTORY_DELIVERY = new ErrorCodeModel(34029, "当前采购订单已入库，不能生成工厂发货单!");
    ErrorCodeModel ENTRY_ORDER_OF_PURCHASE_SUBMITTED_FOR_INSPECTION_CANNOT_GENERATE_FACTORY_DELIVERY =
            new ErrorCodeModel(34030, "当前采购订单的入库单已送检或已检验，不能生成工厂发货单!");
    ErrorCodeModel SELECTED_DOCUMENTS_DO_NOT_ALLOW_CANCELLATION_OF_AUDIT = new ErrorCodeModel(34031, "所选单据不允许取消审核!");
    ErrorCodeModel THE_QUANTITY_OF_PRODUCTS_IN_THE_SUB_ORDER_IS_EMPTY = new ErrorCodeModel(34032, "采购订单{0}的产品{1}采购数量为空，请填写后合并!");
    ErrorCodeModel THE_PRODUCT_UNIT_OF_MEASUREMENT_IN_THE_SUB_ORDER_IS_EMPTY = new ErrorCodeModel(34033, "采购订单{0}的产品{1}计量单位为空，请填写后合并!");
    ErrorCodeModel SUB_ORDER_NOT_ALLOWED_TO_MARKED = new ErrorCodeModel(34034, "子单不允许标记!");
    ErrorCodeModel THE_PRODUCT_UNIT_PRICE_OF_MEASUREMENT_IN_THE_SUB_ORDER_IS_EMPTY = new ErrorCodeModel(34035, "采购订单{0}的产品{1}单价为空，请填写后合并!");
    ErrorCodeModel THE_PRODUCT_ORDER_PRICE_OF_MEASUREMENT_IN_THE_SUB_ORDER_IS_EMPTY = new ErrorCodeModel(34036, "采购订单{0}的产品{1}订单金额为空，请填写后合并!");
    ErrorCodeModel BIZ_SUB_ORDER_AMOUNT_LESS_THAN_ZERO = new ErrorCodeModel(34037, "子单金额不能小于0，请修改单价!");
    ErrorCodeModel PURCHASE_ORDER_REL_INPUT_INVOICE_CANNOT_DELETE = new ErrorCodeModel(34038, "当前订单存在关联的进项发票，不允许删除");

    /**
     * 销售利润缺少可追溯金额或估值日期，禁止以零或原币替代。
     */
    ErrorCodeModel SALE_PROFIT_AMOUNT_UNAVAILABLE = new ErrorCodeModel(34039,
            "单据[{0}]缺少有效金额或业务日期，无法计算销售利润，请核实本位币成本及历史换算依据");

    /**
     * 生产任务单错误信息 35000 ~ 35999
     */
    ErrorCodeModel BIZ_MUST_INCLUDE_BASE = new ErrorCodeModel(35000, "提交订单必须包含基础信息,请核实");
    ErrorCodeModel BIZ_MUST_INCLUDE_PRODUCT = new ErrorCodeModel(35001, "提交订单必须包含产品信息,请核实");
    ErrorCodeModel BIZ_PRODUCTION_STATUS_ERROR = new ErrorCodeModel(35002, "该单据上不满足生成生产领料单的场景");
    ErrorCodeModel BIZ_PRODUCTION_MATERIAL_COUNT_ERROR = new ErrorCodeModel(35003, "生产任务单没有物料信息,不能生成生产领料单");
    ErrorCodeModel BIZ_PRODUCTION_MATERIAL_ALL_RECEIVE_ERROR = new ErrorCodeModel(35004, "物料已全部领完,不能生成生产领料单");
    ErrorCodeModel BIZ_PRODUCTION_REQUISITION_EXIST_ERROR = new ErrorCodeModel(35005, "存在未完成的生产领料单,不能生成生产领料单");
    ErrorCodeModel BIZ_PRODUCTION_NOT_EXIST_ERROR = new ErrorCodeModel(35006, "生产任务单不存在");
    ErrorCodeModel BIZ_PRODUCTION_RETURN_COUNT_ERROR = new ErrorCodeModel(35007, "生产任务单没有物料信息,不能生成退料入库单");
    ErrorCodeModel BIZ_PRODUCTION_MATERIAL_NOT_EXIST = new ErrorCodeModel(35008, "物料信息不存在");
    ErrorCodeModel BIZ_PRODUCTION_MATERIAL_PRODUCT_FREEZE_NOT_EXIST = new ErrorCodeModel(35009, "当前产品无占用库存!");
    ErrorCodeModel BIZ_PRODUCTION_MATERIAL_PRODUCT_SEL_ERROR = new ErrorCodeModel(35010, "产品档案-SKU信息查询失败");
    ErrorCodeModel IMPORT_PRODUCTION_TASK_ORDER_BASIC_INFORMATION_ERROR = new ErrorCodeModel(35011, "导入生产任务单基本信息有误");
    ErrorCodeModel IMPORT_PRODUCT_INFORMATION_ERROR = new ErrorCodeModel(35012, "导入产品信息有误");
    ErrorCodeModel THERE_IS_UNRECOGNIZED_DOCUMENT_NUMBER = new ErrorCodeModel(35013, "存在未识别的单据编号:{0}");
    ErrorCodeModel CHINESE_NAME_CORRESPONDING_TO_THE_PRODUCT_CODE_IS_INCORRECT = new ErrorCodeModel(35014, "下面产品编码对应的中文名称有误:{0}");
    ErrorCodeModel CHINESE_MODEL_CORRESPONDING_TO_THE_PRODUCT_CODE_IS_INCORRECT = new ErrorCodeModel(35015, "下面产品编码对应的中文型号有误:{0}");
    ErrorCodeModel CHINESE_SPECIFICATION_CORRESPONDING_TO_THE_PRODUCT_CODE_IS_INCORRECT = new ErrorCodeModel(35016, "下面产品编码对应的中文规格有误:{0}");
    ErrorCodeModel PRODUCT_CODE_CONTAINS_DUPLICATE_DATA = new ErrorCodeModel(35017, "产品编码存在重复数据，请核实!");
    ErrorCodeModel DOCUMENT_NUMBER_ALREADY_EXISTS = new ErrorCodeModel(35018, "以下单据编号已存在:{0}");
    ErrorCodeModel UNRECOGNIZED_SOURCE_DOCUMENT_TYPE = new ErrorCodeModel(35019, "存在未识别的源单类型：{0}");
    ErrorCodeModel PREPARER_DOES_NOT_EXIST = new ErrorCodeModel(35020, "以下制单人不存在：{0}");
    ErrorCodeModel SOURCE_DOCUMENT_NUMBER_CANNOT_BE_DUPLICATED = new ErrorCodeModel(35021, "源单单号不能重复,请核实!");
    ErrorCodeModel SOURCE_DOCUMENT_CODE_DOES_NOT_EXIST = new ErrorCodeModel(35022, "以下源单编码不存在：{0}");
    ErrorCodeModel SOURCE_PREPARER_DOES_NOT_MATCH_THE_SOURCE_DOCUMENT = new ErrorCodeModel(35023, "以下源单的源制单人与源单单据不匹配：{0}");
    ErrorCodeModel CUSTOMER_CODE_HAS_ISSUES = new ErrorCodeModel(35024, "以下客户编码存在问题：{0}");
    ErrorCodeModel PRODUCTION_UNIT_CODE_HAS_ISSUES = new ErrorCodeModel(35025, "以下生产单位编码存在问题：{0}");


    /**
     * 工厂发货单错误信息 36000 ~ 36999
     */
    ErrorCodeModel BIZ_ASSOCIATED_PURCHASE_ORDER_NOT_FOUND = new ErrorCodeModel(36000, "所关联的采购订单不存在!");
    ErrorCodeModel PURCHASE_ORDER_PRODUCT_DATA_QUERY_FAILED = new ErrorCodeModel(36001, "采购订单产品数据查询失败!");

    /**
     * 工厂发货单错误信息 37000 ~ 37999
     */
    ErrorCodeModel BIZ_INVOICE_BASE_NOT_FOUND = new ErrorCodeModel(37000, "出运计划单不存在!");
    ErrorCodeModel BIZ_INVOICE_ERROR_STATUS_FOUND = new ErrorCodeModel(37001, "当前单据不允许调整!");

    /**
     * 采购订单合并错误信息
     */
    ErrorCodeModel BIZ_MERGE_SELECT_MORE_THAN_TWO = new ErrorCodeModel(38000, "请选择两个以上单据合并!");
    ErrorCodeModel BIZ_MERGE_SUPPLIER_DISCORD = new ErrorCodeModel(38001, "合并采购相关单据供应商不一致,请重新选择!");
    ErrorCodeModel BIZ_MERGE_ORDER_STATUS_DISCORD = new ErrorCodeModel(38002, "仅可合并审批状态为未提交的单据!");
    ErrorCodeModel BIZ_MERGE_CURRENCY_DISCORD = new ErrorCodeModel(38003, "合并采购相关单据交易币别不一致或为空,请重新选择!");
    ErrorCodeModel BIZ_MERGE_TAX_DISCORD = new ErrorCodeModel(38004, "合并采购相关单据是否含税不一致,请重新选择!");
    ErrorCodeModel BIZ_MERGE_SELECT_ORDER_CONTAINS_SUB_ORDER = new ErrorCodeModel(38005, "所选单据中含有子单,不允许删除,请重新选择!");
    ErrorCodeModel BIZ_MERGE_SELECT_ORDER_CONTAINS_SUB_AND_MASTER_ORDER = new ErrorCodeModel(38006, "所选单据中含有子单或母单,不允许合并,请重新选择!");
    ErrorCodeModel BIZ_MERGE_SELECT_ORDER_PRODUCT_INFO_EXIST = new ErrorCodeModel(38007, "所选单据中有单据没有产品信息!");
    ErrorCodeModel BIZ_MERGE_SELECT_ORDER_TAX_EMPTY = new ErrorCodeModel(38008, "合并采购相关单据含税为空，不可合并!");
    ErrorCodeModel BIZ_SELECT_ORDER_HAVE_BEEN_COMBINED = new ErrorCodeModel(38009, "所选单据已被合并，请重新选择!");
    ErrorCodeModel BIZ_PRODUCT_METER_UNIT_REPEAT = new ErrorCodeModel(38010, "相同产品不同计量单位不允许合并!");
    ErrorCodeModel BIZ_UNMERGE_NOT_MERGE_ORDER = new ErrorCodeModel(38011, "当前单据不是合并采购母单，不允许取消合并!");
    ErrorCodeModel BIZ_UNMERGE_PENDING_WITHDRAW_FIRST = new ErrorCodeModel(38012, "合并采购单正在审核中，请先撤回审核后再取消合并!");
    ErrorCodeModel BIZ_UNMERGE_FLOW_STATE_NOT_ALLOW = new ErrorCodeModel(38013, "合并采购单审核已通过或已进入执行，不允许取消合并!");
    ErrorCodeModel BIZ_UNMERGE_HAS_DOWN_ORDER = new ErrorCodeModel(38014, "合并采购单已产生入库、付款申请、发票、工厂发货等后续业务，不允许取消合并!");
    ErrorCodeModel BIZ_UNMERGE_ORDER_FROZEN = new ErrorCodeModel(38015, "母单或来源订单已被冻结，不允许取消合并!");
    ErrorCodeModel BIZ_UNMERGE_ORDER_STATUS_NOT_ALLOW = new ErrorCodeModel(38016, "来源订单正在关闭、作废或已关闭、已作废，不允许取消合并!");
    ErrorCodeModel BIZ_UNMERGE_SUB_ORDER_EMPTY = new ErrorCodeModel(38017, "合并采购单未找到来源订单，无法取消合并!");
    /**
     * 入库通知单错误信息
     */
    ErrorCodeModel DATA_GENERATION_EXCEPTION =
            new ErrorCodeModel(38500, "入库通知单数据生成异常!");

    /**
     * 赠品订单错误信息 39000 ~ 39099
     */
    ErrorCodeModel BIZ_GIVEAWAY_MUST_INVALIDATED = new ErrorCodeModel(39000, "所选赠品单必须为已作废状态!");
    ErrorCodeModel BIZ_GIVEAWAY_CANNOT_NULLIFY = new ErrorCodeModel(39001, "所选赠品单不能作废!");
    ErrorCodeModel BIZ_GIVEAWAY_WITHOUT_PRODUCT = new ErrorCodeModel(39002, "赠品单必须包含产品信息");
    ErrorCodeModel BIZ_GIVEAWAY_WITHOUT_GIVEAWAY_PRODUCT = new ErrorCodeModel(39003, "赠品单商品赠品数量必须大于零");


    /**
     * 模板数据提示 39100 ~ 39199
     */
    ErrorCodeModel TEMPLATE_NOT_SELECT = new ErrorCodeModel(39100, "您尚未选择打印模板,请先在单据中配置!");
    ErrorCodeModel TEMPLATE_WORD_SUPPORT_DOWNLOAD = new ErrorCodeModel(39101, "只支持word模板的数据导出!");

    /**
     * 统一单据调整 39200 ~ 39299
     */
    ErrorCodeModel BIZ_ORDER_OPERATION_PERMISSION_ERROR = new ErrorCodeModel(39200, "仅制单人、跟单员、协作人、创建人可进行操作,您暂无权限!");
    ErrorCodeModel BIZ_ORDER_PREPARED_COOPERATION_ERROR = new ErrorCodeModel(39202, "协作人与制单人不可重复!");
    ErrorCodeModel PLEASE_SELECT_COLLABORATOR = new ErrorCodeModel(39203, "请选择协作人");
    ErrorCodeModel BIZ_BASE_ORDER_FOLLOWER_NOT_EXIST_OR_DISABLE = new ErrorCodeModel(39204, "所选跟单员不存在或已禁用，请重新选择!");
    ErrorCodeModel ECOM_ORDER_DELETE_PERMISSION_DENIED = new ErrorCodeModel(39206, "仅制单人及其上级，或协作人可以删除");
    ErrorCodeModel ECOM_ORDER_ONLY_DRAFT_DELETABLE = new ErrorCodeModel(39205, "仅可删除未完成且未提交的单据");

    /**
     * 售后服务单 39300 ~ 39399
     */
    ErrorCodeModel PRODUCT_INFORMATION_CANNOT_BE_EMPTY = new ErrorCodeModel(39300, "产品信息不能为空");
    ErrorCodeModel PRODUCT_INFORMATION_HAS_NOT_BEEN_DETAILED = new ErrorCodeModel(39301, "产品信息未细化到SKU，请删除产品重新选择产品信息");
    ErrorCodeModel SELECTED_PRODUCT_HAS_NO_SHIPMENT_QUANTITY_AND_CANNOT_RETURNED = new ErrorCodeModel(39302, "所选产品无出运数量，不能退货");
    ErrorCodeModel TOTAL_NUMBER_OF_RETURNS_IS_ABNORMAL_RETURNS_ARE_NOT_ALLOWED = new ErrorCodeModel(39303, "此销售单已申请售后退货，且退货总数超过出运数量");
    ErrorCodeModel THERE_ARE_UNFINISHED_OR_ONGOING_DOCUMENTS = new ErrorCodeModel(39304, "该销售订单存在未完成或执行中的售后服务单");
    ErrorCodeModel GENERATE_SHIPMENT_PLAN_FAILED = new ErrorCodeModel(39305, "售后服务单{0}产品补发数量都为0或空,没有可发货产品,生成供货计划单失败");
    ErrorCodeModel DO_NOT_REPEAT_GENERATION = new ErrorCodeModel(39306, "售后服务单已生成供货计划单,请勿重复生成");
    ErrorCodeModel PRODUCT_INVENTORY_INSUFFICIENT = new ErrorCodeModel(39307, "{0}产品库存不够,请采购入库后再生成出运计划单");
    ErrorCodeModel GENERATED_DOCUMENTS_CANNOT_BE_DELETED = new ErrorCodeModel(39308, "售后服务单生成的单据，不能删除");
    ErrorCodeModel BIZ_AFTER_SALES_ONE_PRODUCT_MULTI_SUPPLY = new ErrorCodeModel(39309, "一货多供场景订单暂不允许生成售后服务单!");
    ErrorCodeModel RETURN_QUANTITY_CANNOT_EXCEED_THE_SHIPMENT_QUANTITY = new ErrorCodeModel(39310, "退货数量不能大于出运数量");
    ErrorCodeModel INCLUDING_UNUSED_PRODUCT = new ErrorCodeModel(39311, "包含已下架产品");
    /**
     * 杂码39400-39599
     */
    ErrorCodeModel E39400 = new ErrorCodeModel(39400, "采购对账数据获取汇率异常，请联系管理员");
    ErrorCodeModel E39401 = new ErrorCodeModel(39401, "采购对账单导出错误{0}");
    ErrorCodeModel E39402 = new ErrorCodeModel(39402, "销售报价单币别出现异常，请联系管理员");
    ErrorCodeModel E39403 = new ErrorCodeModel(39403, "批量处理的订单数量不能超过10个");
    ErrorCodeModel E39404 = new ErrorCodeModel(39404, "没有配置打印模板，请检查!");
    ErrorCodeModel E39405 = new ErrorCodeModel(39405, "系统单据配置有误，请检查!");
    ErrorCodeModel E39406 = new ErrorCodeModel(39406, "售后服务单未完成状态，请提交在执行中状态发起");
    ErrorCodeModel E39407 = new ErrorCodeModel(39407, "已完成/已关闭/已作废状态不能生成{0}");
    ErrorCodeModel E39408 = new ErrorCodeModel(39408, "售后服务单[{0}]产品退货数量都为0或空，没有可退货的产品，生成销售退货单失败");
    ErrorCodeModel E39409 = new ErrorCodeModel(39409, "产品[{0}]总退货数量不能大于出运数量");
    ErrorCodeModel E39410 = new ErrorCodeModel(39410, "售后服务单已生成销售退货单，请勿重复生成");
    ErrorCodeModel E39411 = new ErrorCodeModel(39411, "售后类型不包含退款，不能生成退款申请单");
    ErrorCodeModel E39412 = new ErrorCodeModel(39412, "售后服务单已生成销售退款单，请勿重复生成");
    ErrorCodeModel E39413 = new ErrorCodeModel(39413, "请先收款后再退款");
    ErrorCodeModel E39414 = new ErrorCodeModel(39414, "此销售单已生成退款单，无可退金额");
    ErrorCodeModel E39415 = new ErrorCodeModel(39415, "产品 {0}可用库存数量不足");
    ErrorCodeModel E39416 = new ErrorCodeModel(39416, "历史订单中产品信息对应的sku有误,请联系管理员处理");
    ErrorCodeModel E39417 = new ErrorCodeModel(39417, "费用信息入参不能为空");
    ErrorCodeModel E39418 = new ErrorCodeModel(39418, "编辑时费用id不能为空");
    ErrorCodeModel E39419 = new ErrorCodeModel(39419, "当前采购订单已入库，不可新增工厂发货单");
    ErrorCodeModel E39420 = new ErrorCodeModel(39420, "当前采购订单的入库单已送检或已检验，不可新增工厂发货单");
    ErrorCodeModel E39421 = new ErrorCodeModel(39421, "产品预计到货总数量不能为0");
    ErrorCodeModel E39422 = new ErrorCodeModel(39422, "当前采购订单不存在产品信息，不可新增工厂发货单");
    ErrorCodeModel E39423 = new ErrorCodeModel(39423, "工厂发货单的产品{0}在采购订单不存在");
    ErrorCodeModel E39424 = new ErrorCodeModel(39424, "供货计划单所需的产品{0}已全部入库，不可新增工厂发货单");
    ErrorCodeModel E39425 = new ErrorCodeModel(39425, "当前采购订单状态不能生成入库提醒单");
    ErrorCodeModel E39426 = new ErrorCodeModel(39426, "更新物料领料数量,信息有误");
    ErrorCodeModel E39427 = new ErrorCodeModel(39427, "数据有误");
    ErrorCodeModel E39428 = new ErrorCodeModel(39428, "单据编号为 {0}产品编号为{0}的产品交货周期数据解析异常，请输入数字");
    ErrorCodeModel E39429 = new ErrorCodeModel(39429, "请输入源单编号");
    ErrorCodeModel E39430 = new ErrorCodeModel(39430, "该单据不能提交");
    ErrorCodeModel E39431 = new ErrorCodeModel(39431, "退货数量必须小于或等于入库数量-已退数量");
    ErrorCodeModel E39432 = new ErrorCodeModel(39432, "产品{}退货数量不能为空");
    ErrorCodeModel E39433 = new ErrorCodeModel(39433, "产品{}退货数量不能为0");
    ErrorCodeModel E39434 = new ErrorCodeModel(39434, "存在相同的产品");
    ErrorCodeModel E39435 = new ErrorCodeModel(39435, "所选数据单据存在已完成单据，请刷新重试");
    ErrorCodeModel E39436 = new ErrorCodeModel(39436, "退货数量必须小于或等于实发数量-已退数量");
    ErrorCodeModel E39437 = new ErrorCodeModel(39437, "所选产品已生成采购询价单，请刷新重试");
    ErrorCodeModel E39438 = new ErrorCodeModel(39438, "仅可取消自己及下属分配的询价任务");
    ErrorCodeModel E39439 = new ErrorCodeModel(39439, "系统暂不支持.xls 格式文件，请将模板另存为.xlsx 格式后重新上传");
    ErrorCodeModel E39440 = new ErrorCodeModel(39440, "涉及销售订单生成的采购订单不允许发起作废");
    ErrorCodeModel E39441 = new ErrorCodeModel(39441, "已作废单据不允许取消作废");
    ErrorCodeModel E39442 = new ErrorCodeModel(39442, "作废订单生成新采购订单时获取关联附件异常，请联系管理员");
    ErrorCodeModel E39443 = new ErrorCodeModel(39443, "作废订单生成新采购订单时获取关联费用信息异常，请联系管理员");
    ErrorCodeModel E39444 = new ErrorCodeModel(39444, "作废订单生成新采购订单时获取关联交易信息异常，请联系管理员");
    ErrorCodeModel E39445 = new ErrorCodeModel(39445, "作废订单生成新采购订单时获取关联产品信息异常，请联系管理员");
    ErrorCodeModel E39446 = new ErrorCodeModel(39446, "作废订单生成新采购订单时获取关联付款计划异常，请联系管理员");
    ErrorCodeModel E39447 = new ErrorCodeModel(39447, "作废订单生成新采购订单时获取关联物流信息异常，请联系管理员");
    ErrorCodeModel E39448 = new ErrorCodeModel(39448, "作废订单生成新采购订单时获取关联财务信息异常，请联系管理员");
    ErrorCodeModel E39449 = new ErrorCodeModel(39449, "下游采购订单已合并,不允许撤回操作");
    ErrorCodeModel E39450 = new ErrorCodeModel(39450, "包装信息不存在");
    ErrorCodeModel E39451 = new ErrorCodeModel(39451, "没有配置打印模板，请检查");
    ErrorCodeModel E39452 = new ErrorCodeModel(39452, "请先配置打印模板");
    ErrorCodeModel E39453 = new ErrorCodeModel(39453, "打印模板不是excel类型，请检查模板配置");
    ErrorCodeModel E39454 = new ErrorCodeModel(39454, "没有配置打印模板数据源，请检查");
    ErrorCodeModel E39455 = new ErrorCodeModel(39455, "没有配置打印模板数据，请检查");
    ErrorCodeModel E39456 = new ErrorCodeModel(39456, "打印失败");
    ErrorCodeModel E39457 = new ErrorCodeModel(39457, "文件数据有误,请检查");
    ErrorCodeModel E39458 = new ErrorCodeModel(39458, "打印模板数据不存在,请检查");
    ErrorCodeModel E39459 = new ErrorCodeModel(39459, "打印模板文件已损坏,请检查");
    ErrorCodeModel E39460 = new ErrorCodeModel(39460, "没有生成打印文件，请检查");
    ErrorCodeModel E39461 = new ErrorCodeModel(39461, "打印模板有误，请检查");
    ErrorCodeModel E39462 = new ErrorCodeModel(39462, "模板生成错误");
    ErrorCodeModel E39463 = new ErrorCodeModel(39463, "下游单据库存已被引用，无法作废");
    ErrorCodeModel E39464 = new ErrorCodeModel(39464, "您尚未选择打印模板，请先在单据中配置");
    ErrorCodeModel E39465 = new ErrorCodeModel(39465, "处理Excel文件失败");
    ErrorCodeModel E39466 = new ErrorCodeModel(39466, "阶梯指导价同步异常，请联系管理员");
    ErrorCodeModel E39467 = new ErrorCodeModel(39467, "生成采购询价单失败");
    ErrorCodeModel E39468 = new ErrorCodeModel(39468, "该单据状态不为未完成，不可修改");
    ErrorCodeModel E39469 = new ErrorCodeModel(39469, "该单据审批状态不是未提交或审批驳回，不可修改");
    ErrorCodeModel E39470 = new ErrorCodeModel(39470, "产品sku已被禁用，请重新选择");
    ErrorCodeModel E39471 = new ErrorCodeModel(39471, "供货计划单不存在或已被删除");
    ErrorCodeModel E39472 = new ErrorCodeModel(39472, "仅可发起单据状态为未完成的复审单");
    ErrorCodeModel E39473 = new ErrorCodeModel(39473, "仅可发起审核状态为未提交、审批驳回的复审单");
    ErrorCodeModel E39474 = new ErrorCodeModel(39474, "供货计划单数据异常，请联系管理员");
    ErrorCodeModel E39475 = new ErrorCodeModel(39475, "未开启审批不允许发起审批");
    ErrorCodeModel E39476 = new ErrorCodeModel(39476, "仅可提交未完成的供货计划单");
    ErrorCodeModel E39477 = new ErrorCodeModel(39477, "仅可提交审核通过的供货计划单");
    ErrorCodeModel E39478 = new ErrorCodeModel(39478, "仅可提交未提交的供货计划单");
    ErrorCodeModel E39479 = new ErrorCodeModel(39479, "请输入币别");
    ErrorCodeModel E39480 = new ErrorCodeModel(39480, "请输入金额");
    ErrorCodeModel E39481 = new ErrorCodeModel(39481, "币别汇率转换参数不能为空");
    ErrorCodeModel E39482 = new ErrorCodeModel(39482, "供货计划单产品不能为空");
    ErrorCodeModel E39483 = new ErrorCodeModel(39483, "供货计划单产品SKU信息、备货方式及数量不能为空");

    ErrorCodeModel E39484 = new ErrorCodeModel(39484, "不可删除的数据：[{0}]");
    ErrorCodeModel E39485 = new ErrorCodeModel(39485, "{0}{1}已提交,运输方案不可修改!");
    ErrorCodeModel E39486 = new ErrorCodeModel(39486, "{0}打印模板数据源丢失，请联系管理员");
    ErrorCodeModel E39487 = new ErrorCodeModel(39487, "{0}没有找到对应的修改模板信息实现类，请联系管理员");
    ErrorCodeModel E39488 = new ErrorCodeModel(39488, "工厂发货单不存在");
    ErrorCodeModel E39489 = new ErrorCodeModel(39489, "单据冻结数量不足，已被其他单据预占，请修改数量！");
    ErrorCodeModel E39490 = new ErrorCodeModel(39490, "产品：[{0}] 供货数量必须等于产品订单数量,请重新输入");
    ErrorCodeModel E39491 = new ErrorCodeModel(39491, "产品：[{0}] 供货方式重复,请重新选择!");
    ErrorCodeModel E39492 = new ErrorCodeModel(39492, "您未购买生产管理模块，请购买后使用该功能！");
    ErrorCodeModel E39493 = new ErrorCodeModel(39493, "单据：[{0}] 为作废单据,不能删除!");
    ErrorCodeModel E39494 = new ErrorCodeModel(39494, "合并后的主单不允许暂存");


    ErrorCodeModel E39495 = new ErrorCodeModel(39495, "产品{}退货数量必须小于或等于入库数量-已退数量");
    ErrorCodeModel E39496 = new ErrorCodeModel(39496, "产品{}标品退货数量必须小于或等于标品入库数量-标品已退数量");
    ErrorCodeModel E39497 = new ErrorCodeModel(39497, "产品{}赠品退货数量必须小于或等于赠品入库数量-赠品已退数量");
    ErrorCodeModel E39498 = new ErrorCodeModel(39498, "产品{}次品退货数量必须小于或等于次品入库数量-次品已退数量");
    ErrorCodeModel E39499 = new ErrorCodeModel(39499, "产品{}标品可用库存不足");
    ErrorCodeModel E39500 = new ErrorCodeModel(39500, "产品{}赠品可用库存不足");
    ErrorCodeModel E39501 = new ErrorCodeModel(39501, "产品{}次品可用库存不足");
    ErrorCodeModel E39502 = new ErrorCodeModel(39502, "打印失败,请检查打印模板配置");
    ErrorCodeModel E39503 = new ErrorCodeModel(39503, "下面产品编码对应的中文名称有误: {0}");
    // 新增产品中文型号错误码
    ErrorCodeModel E39504 = new ErrorCodeModel(39504, "下面产品编码对应的中文型号有误: {0}");
    // 新增产品中文规格错误码
    ErrorCodeModel E39505 = new ErrorCodeModel(39505, "下面产品编码对应的中文规格有误: {0}");
    ErrorCodeModel E39506 = new ErrorCodeModel(39506, "单据编码不允许重复，请核实！");
    ErrorCodeModel E39507 = new ErrorCodeModel(39507, "以下单据编码已存在：{0}");
    ErrorCodeModel E39508 = new ErrorCodeModel(39508, "系统不支持以下销售类型：{0}");
    ErrorCodeModel E39509 = new ErrorCodeModel(39509, "存在未识别的客户编码：{0}");
    ErrorCodeModel E39510 = new ErrorCodeModel(39510, "以下客户联系人与客户不匹配：{0}");
    ErrorCodeModel E39511 = new ErrorCodeModel(39511, "以下客户联系电话与客户不匹配：{0}");
    ErrorCodeModel E39512 = new ErrorCodeModel(39512, "不支持的收款条件：{0}");
    ErrorCodeModel E39513 = new ErrorCodeModel(39513, "是否开票只能选择'是'或者'否'");
    ErrorCodeModel E39514 = new ErrorCodeModel(39514, "是否含税只能选择'是'或者'否'");
    ErrorCodeModel E39515 = new ErrorCodeModel(39515, "销售公司仅能为当前公司！");
    ErrorCodeModel E39516 = new ErrorCodeModel(39516, "以下条款内容与对应订单条款不匹配：{0}");
    ErrorCodeModel E39517 = new ErrorCodeModel(39517, "以下结算方式不存在：{0}");
    ErrorCodeModel E39518 = new ErrorCodeModel(39518, "以下订单条款不存在：{0}");
    ErrorCodeModel E39519 = new ErrorCodeModel(39519, "以下制单人不存在：{0}");
    ErrorCodeModel E39520 = new ErrorCodeModel(39520, "存在未识别的销售部门编码：{0}");

    ErrorCodeModel E39521 = new ErrorCodeModel(39521, "以下币别不存在，无法导入{0}");
    ErrorCodeModel E39522 = new ErrorCodeModel(39522, "以下国家不存在，无法导入{0}");
    ErrorCodeModel E39523 = new ErrorCodeModel(39523, "产品信息中单据编号:{0}不在本次导入单据中，请核查！");
    ErrorCodeModel E39524 = new ErrorCodeModel(39524, "导入失败：单据编号为{0}的订单缺少必要的产品信息");
    ErrorCodeModel E39525 = new ErrorCodeModel(39525, "编号为{0}的单据中产品信息产品编号存在空值，请核查补充！");
    ErrorCodeModel E39526 = new ErrorCodeModel(39526, "编号为{0}的单据中产品信息sku编号存在空值，请核查补充！");
    ErrorCodeModel E39527 = new ErrorCodeModel(39527, "编号为{0}的单据的产品编码{1}重复");
    ErrorCodeModel E39528 = new ErrorCodeModel(39528, "编号为{0}的单据中编码为{1}的产品交易币别与单据信息中的币别不一致，请核查后再提交");
    ErrorCodeModel E39529 = new ErrorCodeModel(39529, "产品信息中单据编号:{0}产品编号为{1}的产品金额有误，请重新计算后填写");
    ErrorCodeModel E39530 = new ErrorCodeModel(39530, "以下产品编码存在问题：{0}");
    ErrorCodeModel E39531 = new ErrorCodeModel(39531, "以下供货商编码存在问题：{0}");
    ErrorCodeModel E39532 = new ErrorCodeModel(39532, "单据编号：{0}的源单单号不存在");
    ErrorCodeModel E39533 = new ErrorCodeModel(39533, "单据编号：{0}的源制单人档案不存在");
    ErrorCodeModel E39534 = new ErrorCodeModel(39534, "以下源单的源制单人与源单单据不匹配：{0}");
    ErrorCodeModel E39535 = new ErrorCodeModel(39535, "以下制单人不存在：{0}");

    ErrorCodeModel E39536 = new ErrorCodeModel(39536, "当前订单不支持生成变更单!");
    ErrorCodeModel E39537 = new ErrorCodeModel(39537, "当前订单存在已生成且未完成的变更单，不能生成新的变更单!");
    ErrorCodeModel E39538 = new ErrorCodeModel(39538, "采购变更单不存在");
    ErrorCodeModel E39539 = new ErrorCodeModel(39539, "订单正在变更中，请稍后再试");
    ErrorCodeModel E39540 = new ErrorCodeModel(39540, "合并采购订单暂不支持变更");
    ErrorCodeModel E39541 = new ErrorCodeModel(39541, "未找到对应的版本记录");
    ErrorCodeModel E39542 = new ErrorCodeModel(39542, "版本对比查询失败");
    ErrorCodeModel E39543 = new ErrorCodeModel(39543, "订单变更次数过多，已超过最大限制99次");
    ErrorCodeModel E39544 = new ErrorCodeModel(39544, "该订单满足撤回条件，可通过撤回操作进行处理");
    ErrorCodeModel E39545 = new ErrorCodeModel(39545, "当前单据已发起采购退货，不可发起变更");
    ErrorCodeModel E39546 = new ErrorCodeModel(39546, "实时汇率获取失败，请联系管理员");
    ErrorCodeModel E39547 = new ErrorCodeModel(39547, "当前变更单状态不允许撤回");
    ErrorCodeModel E39548 = new ErrorCodeModel(39548, "变更单校验失败");
    ErrorCodeModel E39549 = new ErrorCodeModel(39549, "该销售订单没有供货计划单，暂不支持变更");


    ErrorCodeModel E39560 = new ErrorCodeModel(39560, "销售变更单不存在");
    ErrorCodeModel E39561 = new ErrorCodeModel(39561, "当前单据存在售后服务，不可发起变更");
    ErrorCodeModel E39562 = new ErrorCodeModel(39562, "销售订单已开票，不支持变更");
    ErrorCodeModel E39563 = new ErrorCodeModel(39563, "销售订单生成的采购订单合并后不支持变更");
    ErrorCodeModel E39564 = new ErrorCodeModel(39564, "销售变更单产品数量不能大于原销售订单产品数量");
    ErrorCodeModel E39565 = new ErrorCodeModel(39565, "该产品标品已出库{0}个，不可小于{1}个!");
    ErrorCodeModel E39566 = new ErrorCodeModel(39566, "销售变更单暂时不支持新增产品");
    ErrorCodeModel E39567 = new ErrorCodeModel(39567, "{0}产品已出库,不能删除");
    ErrorCodeModel E39568 = new ErrorCodeModel(39568, "付款比例必须为100%！");
    ErrorCodeModel E39569 = new ErrorCodeModel(39569, "{}产品已出库，不可减少产品数量！");
    ErrorCodeModel E39570 = new ErrorCodeModel(39570, "{0}产品已出库{1}个，不可小于{2}个!");
    ErrorCodeModel E39571 = new ErrorCodeModel(39571, "电商订单类型有误");
    ErrorCodeModel E39572 = new ErrorCodeModel(39572, "电商订单单据日期不能为空");
    ErrorCodeModel E39573 = new ErrorCodeModel(39573, "电商订单有效期不能为空");
    ErrorCodeModel E39574 = new ErrorCodeModel(39574, "电商订单交货日期类型不能为空");
    ErrorCodeModel E39575 = new ErrorCodeModel(39575, "电商订单交货日期类型有误");
    ErrorCodeModel E39576 = new ErrorCodeModel(39576, "交货日期类型为指定日期时，指定交货日期不能为空");
    ErrorCodeModel E39577 = new ErrorCodeModel(39577, "交货日期类型不为指定日期时，账款到账后自然日不能为空且必须大于0");
    ErrorCodeModel E39578 = new ErrorCodeModel(39578, "电商订单币别不能为空");
    ErrorCodeModel E39579 = new ErrorCodeModel(39579, "跨境订单运输方式不能为空");
    ErrorCodeModel E39580 = new ErrorCodeModel(39580, "跨境订单物流国家不能为空");
    ErrorCodeModel E39581 = new ErrorCodeModel(39581, "账户名称不能为空");
    ErrorCodeModel E39582 = new ErrorCodeModel(39582, "sku数量合计需等于订单数量");
    ErrorCodeModel E39583 = new ErrorCodeModel(39583, "产品数量需小于等于可用库存");
    ErrorCodeModel E39584 = new ErrorCodeModel(39584, "当前模板配置有误，请检查模板");
    ErrorCodeModel E39585 = new ErrorCodeModel(39585, "合并采购相关单据交易信息，存在订单条款为空的");
    ErrorCodeModel E39586 = new ErrorCodeModel(39586, "合并采购相关单据交易信息，存在交货日期为空的");
    ErrorCodeModel E39587 = new ErrorCodeModel(39587, "合并采购相关单据付款计划，存在付款比例为空的");
    ErrorCodeModel E39588 = new ErrorCodeModel(39588, "合并采购相关单据付款计划，存在付款金额为空的");
    ErrorCodeModel E39589 = new ErrorCodeModel(39589, "合并采购相关单据存在交易信息为空的");
    ErrorCodeModel E39590 = new ErrorCodeModel(39590, "合并采购相关单据存在采购类型为空的");
    ErrorCodeModel E39591 = new ErrorCodeModel(39591, "该产品赠品已出库{0}个，不可小于{1}个!");
    ErrorCodeModel E39592 = new ErrorCodeModel(39592, "产品：[{0}] 本次发货数量大于应发数量,请重新输入!");
    ErrorCodeModel E39593 = new ErrorCodeModel(39593, "供货计划单出库数量归属异常，请联系管理员!");
    ErrorCodeModel E39594 = new ErrorCodeModel(39594, "批量编辑类型不能为空，请刷新页面重试!");
    ErrorCodeModel E39595 = new ErrorCodeModel(39595, "SKU编码：{0}，请至少填写一个本次发货数量");

    /**
     * 采购退货单批次化对接 WMS 错误信息 39721 ~ 39729
     *
     * <p>原 39591 ~ 39599 号段与 release/release_20260915_v5.20.0 的 39591 冲突，
     * release 已冻结发布，此处整体改号为 39721 ~ 39729。</p>
     */
    ErrorCodeModel E39721 = new ErrorCodeModel(39721, "批次明细未找到对应的产品行：{0}");
    ErrorCodeModel E39722 = new ErrorCodeModel(39722, "采购退货批次明细不能为空");
    ErrorCodeModel E39723 = new ErrorCodeModel(39723, "批次{0}本次退货数量超过可退数量");
    ErrorCodeModel E39724 = new ErrorCodeModel(39724, "供应退货单正在提交处理中，请稍后再试：{0}");
    ErrorCodeModel E39725 = new ErrorCodeModel(39725, "产品{0}退货数量与批次明细合计不一致");
    ErrorCodeModel E39726 = new ErrorCodeModel(39726, "批次明细重复，请检查后重试");
    ErrorCodeModel E39727 = new ErrorCodeModel(39727, "批次{0}的入库或批次信息已变化，请刷新后重试");
    ErrorCodeModel E39728 = new ErrorCodeModel(39728, "采购退货单正在操作中，请稍后再试");
    ErrorCodeModel E39729 = new ErrorCodeModel(39729, "执行中或已完成的采购退货单不能保存");
    ErrorCodeModel E39730 = new ErrorCodeModel(39730, "产品{0}可占用库存不足或指定批次可分配量不足，无法提交");




    ErrorCodeModel E39700 = new ErrorCodeModel(39700, "产品计划供货数量小于订单数量！");

    /**
     * 销售订单完成条件错误信息 39731
     * <p>原占用 39701，与 master 销售退货批次 39701 ~ 39719 撞号，合并 master 时整体改号为 39731。</p>
     */
    ErrorCodeModel E39731 = new ErrorCodeModel(39731, "至少保留一个销售订单已完成条件");

    /**
     * 销售减量时校验已完成直发量、未冲销出库量及允许减少的数量。
     */
    ErrorCodeModel SALE_CHANGE_PRODUCT_PROTECTED = new ErrorCodeModel(39732,
            "产品{0}工厂已发货{1}个、已出库{2}个，不能删除！");
    ErrorCodeModel SALE_CHANGE_QUANTITY_BELOW_MINIMUM = new ErrorCodeModel(39733,
            "产品{0}工厂已发货{1}个、已出库{2}个，订单数量不能少于{3}个！");
    ErrorCodeModel SALE_CHANGE_QUANTITY_CANDIDATE_INSUFFICIENT = new ErrorCodeModel(39734,
            "产品{0}可减来源不足，仍需减少标品{1}个、赠品{2}个，请核对来源或恢复库存任务！");
    ErrorCodeModel SALE_CHANGE_CATEGORY_BELOW_MINIMUM = new ErrorCodeModel(39735,
            "产品{0}标品数量不能少于{1}个、赠品数量不能少于{2}个！");

    /**
     * 销售退货批次选择错误信息 39701 ~ 39719
     */
    ErrorCodeModel SALE_RETURN_PRODUCT_ROW_NOT_EXIST = new ErrorCodeModel(39701, "销售退货产品行不存在或不属于当前单据");
    ErrorCodeModel SALE_RETURN_SOURCE_BATCH_NOT_EXIST = new ErrorCodeModel(39702, "选择的销售退货来源批次已不存在");
    ErrorCodeModel SALE_RETURN_BATCH_RETURNABLE_EXCEEDED = new ErrorCodeModel(39703, "销售退货数量超过该来源批次当前可退数量");
    ErrorCodeModel SALE_RETURN_ACTUAL_SHIPMENT_EXCEEDED = new ErrorCodeModel(39704, "销售退货数量超过当前可退实际出库数量");
    ErrorCodeModel SALE_RETURN_PRODUCT_REQUIRED = new ErrorCodeModel(39705, "销售退货产品不能为空");
    ErrorCodeModel SALE_RETURN_BATCH_REQUIRED = new ErrorCodeModel(39706, "销售退货产品必须选择原实际出库批次");
    ErrorCodeModel SALE_RETURN_BATCH_IDENTITY_CHANGED = new ErrorCodeModel(39707, "销售退货来源批次身份已变化，请重新选择");
    ErrorCodeModel SALE_RETURN_QUANTITY_POSITIVE_REQUIRED = new ErrorCodeModel(39708, "销售退货数量必须大于零");
    ErrorCodeModel SALE_RETURN_AFTER_SALES_SPU_AMBIGUOUS = new ErrorCodeModel(39709, "售后服务单同一产品存在多条产品行，无法定位实际出库来源");
    ErrorCodeModel SALE_RETURN_AFTER_SALES_SKU_AMBIGUOUS = new ErrorCodeModel(39710, "售后服务单同一SKU存在多条产品行，无法定位实际出库来源");
    ErrorCodeModel SALE_RETURN_SOURCE_NOT_FOUND = new ErrorCodeModel(39711, "销售退货产品没有可退实际出库来源");
    ErrorCodeModel SALE_RETURN_DOMESTIC_LINE_AMBIGUOUS = new ErrorCodeModel(39712, "内销订单产品行不唯一");
    ErrorCodeModel SALE_RETURN_EXPORT_LINE_AMBIGUOUS = new ErrorCodeModel(39713, "出口订单产品行不唯一");
    ErrorCodeModel SALE_RETURN_SUBJECT_UNSUPPORTED = new ErrorCodeModel(39714, "销售退货主体只能是内销或出口订单");
    ErrorCodeModel SALE_RETURN_SOURCE_AFTER_SALES_NOT_EXIST = new ErrorCodeModel(39715, "销售退货源售后服务单不存在");
    ErrorCodeModel SALE_RETURN_SNAPSHOT_INCOMPLETE = new ErrorCodeModel(39716, "销售退货产品快照不完整");
    ErrorCodeModel SALE_RETURN_ORDER_NOT_EXIST = new ErrorCodeModel(39717, "销售退货单不存在");
    ErrorCodeModel SALE_RETURN_BATCH_ITEM_INVALID = new ErrorCodeModel(39718, "销售退货批次和数量必须有效");
    ErrorCodeModel SALE_RETURN_SOURCE_AFTER_SALES_MISMATCH = new ErrorCodeModel(39719, "销售退货来源售后服务单与查询的销售订单不一致");


    /**
     * 销售目标错误信息 39600 ~ 39699
     */
    // TODO: 2025/12/12 待处理国际化
    ErrorCodeModel SALES_QUOTA_EMP_LIMIT_NOT_SET = new ErrorCodeModel(39600, "业绩目标调整限制系統参数未设置！");
    ErrorCodeModel COMPANY_TARGET_NOT_FOUND = new ErrorCodeModel(39601, "未找到公司目标！");
    ErrorCodeModel COMPANY_TARGET_VERSION_NOT_FOUND = new ErrorCodeModel(39602, "未找到指定版本公司目标！");
    ErrorCodeModel EMPLOYEE_TARGET_IS_EMPTY_NEED_SET = new ErrorCodeModel(39603, "员工目标为空，请先设置！");
    ErrorCodeModel COMPANY_ID_ERROR = new ErrorCodeModel(39604, "companyId参数错误！");
    ErrorCodeModel SALES_QUOTA_EMP_NOT_SETTING = new ErrorCodeModel(39605, "员工月度业绩目标可不调整！");
    ErrorCodeModel SALES_QUOTA_EMP_ONLY_INCR = new ErrorCodeModel(39606, "员工月度业绩目标仅可调增！");
    ErrorCodeModel SALES_QUOTA_EMP_SURPASS_DECR_RATIO = new ErrorCodeModel(39607, "员工月度业绩目标调减比例不能大于{0}%！");
    ErrorCodeModel SALES_QUOTA_EMP_SURPASS_DECR_MONTHS = new ErrorCodeModel(39608, "员工月度业绩目标调减月数不能超过{0}个月！");
    ErrorCodeModel SALES_QUOTA_EMP_UNASSIGNED_QUOTA_GT_ZERO = new ErrorCodeModel(39609, "未分配目标不能大于零，请继续分配到各个月份！");

    ErrorCodeModel SALE_QUOTA_PARAM_INVALID = new ErrorCodeModel(39610, "销售目标参数非法！");
    ErrorCodeModel SALE_QUOTA_RELEASE_NEGATIVE = new ErrorCodeModel(39611, "销售目标释放额为负！");
    ErrorCodeModel SALE_QUOTA_HISTORY_NO_PERM = new ErrorCodeModel(39612, "销售目标历史修正无权限！");
    ErrorCodeModel SALE_QUOTA_DEPT_VERSION_MISSING = new ErrorCodeModel(39613, "销售目标部门版本缺失！");

    /**
     * 生产、委外辅料库存占用错误信息 39720
     */
    ErrorCodeModel BIZ_MATERIAL_RESERVABLE_QUANTITY_NOT_ENOUGH = new ErrorCodeModel(39720, "物料可用库存不足，无法提交！");

    /**
     * 空方法
     */
    @Override
    void empty();
    /**
     * 工厂直发数量不能超过为本销售保留的剩余待入库数量。
     */
    ErrorCodeModel SALE_CHANGE_FACTORY_QUANTITY_EXCEEDS_BUDGET =
            new ErrorCodeModel(39736, "产品{0}本次直发数量为{2}，超过剩余可直发数量{1}，请调整直发数量。");
    /**
     * 当前无剩余可直发数量，不能继续安排直发。
     */
    ErrorCodeModel SALE_CHANGE_FACTORY_NO_REMAINING_QUANTITY =
            new ErrorCodeModel(39737, "产品{0}当前无剩余可直发数量，无法继续安排直发。请核对销售订单数量及已有直发记录。");

    /**
     * 采购单没有可直发产品，不能生成工厂发货单预填数据。
     */
    ErrorCodeModel PURCHASE_NO_REMAINING_FACTORY_DIRECT_QUANTITY =
            new ErrorCodeModel(39738, "当前采购订单无剩余可直发数量，无法生成工厂发货单。");
}
