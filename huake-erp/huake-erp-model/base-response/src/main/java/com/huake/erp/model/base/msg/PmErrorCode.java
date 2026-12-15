package com.huake.erp.model.base.msg;

import com.huake.erp.model.base.response.ErrorCodeModel;

/**
 * 生产管理错误码 85000-85999
 * 新增错误码时，以数字错误码为 key，同步配置中英文文案：
 * 中文：huake-erp-starter/src/main/resources/i18n/error-code/pm.properties
 * 英文：huake-erp-starter/src/main/resources/i18n/error-code/pm_en.properties
 *
 */
public interface PmErrorCode extends BaseErrorCode {


    /**
     * 生产领料单  85000 ~ 85099
     */
    ErrorCodeModel PM_REQUISITION_NOT_EXIST = new ErrorCodeModel(85000, "生产领料单不存在");
    ErrorCodeModel PM_REQUISITION_FLOW_STATE_ERROR = new ErrorCodeModel(85001, "存在不能删除的生产领料单");
    ErrorCodeModel PM_REQUISITION_MATERIAL_QUANTITY_NOT_EXIST = new ErrorCodeModel(85002, "生产领料单物料数量必须存在一个");
    ErrorCodeModel PM_REQUISITION_MATERIAL_QUANTITY_ERROR = new ErrorCodeModel(85003, "领料数量不能大于剩余领料数量");
    ErrorCodeModel PM_REQUISITION_MATERIAL_NOT_EXIST = new ErrorCodeModel(85004, "领料信息不存在");
    ErrorCodeModel PM_REQUISITION_MATERIAL_PRODUCT_FREEZE_NOT_EXIST = new ErrorCodeModel(85005, "当前产品无占用库存!");
    ErrorCodeModel PM_REQUISITION_MATERIAL_PRODUCT_SEL_ERROR = new ErrorCodeModel(85006, "产品档案-SKU信息查询失败");

    /**
     * 委外订单  85100 ~ 85199
     */
    ErrorCodeModel PM_OUTSOURCING_NOT_EXIST = new ErrorCodeModel(85100, "委外订单不存在");
    ErrorCodeModel PM_OUTSOURCING_PAYMENT_RATIO_ERROR = new ErrorCodeModel(85101, "支付比例未满100%,请重新输入");
    ErrorCodeModel PM_OUTSOURCING_TRANS_EDIT_ERROR = new ErrorCodeModel(85102, "当前运输方案不能编辑");
    ErrorCodeModel PM_OUTSOURCING_EDIT_FLOW_ERROR = new ErrorCodeModel(85103, "当前单据不允许修改");
    ErrorCodeModel PM_OUTSOURCING_PRODUCT_NUM_ERROR = new ErrorCodeModel(85104, "自动流转的产品不允许调整");
    ErrorCodeModel PM_OUTSOURCING_PRODUCT_NUM_COMPARE_ERROR = new ErrorCodeModel(85105, "产品信息的生产数量必须大于销售数量");
    ErrorCodeModel PM_OUTSOURCING_STATUS_ERROR = new ErrorCodeModel(85106, "当前单据不允许操作");
    ErrorCodeModel PM_OUTSOURCING_MATERIAL_COUNT_ERROR = new ErrorCodeModel(85107, "委外订单没有物料信息,不能生成委外发料单");
    ErrorCodeModel PM_OUTSOURCING_ISSUE_EXIST_ERROR = new ErrorCodeModel(85108, "存在未完成的委外发料单,不能生成委外发料单");
    ErrorCodeModel PM_OUTSOURCING_MATERIAL_NOT_EXIST = new ErrorCodeModel(85109, "发料信息不存在");
    ErrorCodeModel PM_OUTSOURCING_POSITION_ERROR = new ErrorCodeModel(85110, "仓库仓位信息查询失败,请重试");
    ErrorCodeModel PM_OUTSOURCING_MATERIAL_COUNT_ERROR_FOR_RETURN = new ErrorCodeModel(85111, "生产任务单没有物料信息,不能生成退料入库单");
    ErrorCodeModel PM_OUTSOURCING_PRODUCT_ERROR = new ErrorCodeModel(85112, "不能存在相同的产品信息");
    ErrorCodeModel PM_OUTSOURCING_MATERIAL_ERROR = new ErrorCodeModel(85113, "物料信息和bom组合存在重复的");
    ErrorCodeModel PM_OUTSOURCING_MATERIAL_PRODUCTION_NUM_ERROR = new ErrorCodeModel(85114, "物料的发料数量须大于0");


    /**
     * 委外发料单  85200 ~ 85299
     */
    ErrorCodeModel PM_OUTSOURCING_ISSUE_NOT_EXIST = new ErrorCodeModel(85200, "委外发料单不存在");
    ErrorCodeModel PM_OUTSOURCING_ISSUE_FLOW_ERROR = new ErrorCodeModel(85201, "当前单据不允许修改");
    ErrorCodeModel PM_OUTSOURCING_ISSUE_FLOW_STATE_ERROR = new ErrorCodeModel(85202, "存在不能删除的委外发料单");
    ErrorCodeModel PM_OUTSOURCING_ISSUE_MATERIAL_QUANTITY_NOT_EXIST = new ErrorCodeModel(85203, "委外发料单物料数量必须存在一个");
    ErrorCodeModel PM_OUTSOURCING_ISSUE_MATERIAL_QUANTITY_ERROR = new ErrorCodeModel(85204, "发料数量有误请重新输入!");
    ErrorCodeModel PM_OUTSOURCING_ISSUE_MATERIAL_NOT_EXIST = new ErrorCodeModel(85205, "发料信息不存在");



    /**
     * 委外拣配单  85300 ~ 85399
     */
    ErrorCodeModel PM_OUTSOURCING_PACKING_NOT_EXIST = new ErrorCodeModel(85300, "委外拣配单不存在");
    ErrorCodeModel PM_OUTSOURCING_PACKING_FLOW_ERROR = new ErrorCodeModel(85301, "当前单据不允许修改");
    ErrorCodeModel PM_OUTSOURCING_PACKING_DATA_ERROR = new ErrorCodeModel(85302, "所选单据中存在异常数据");
    ErrorCodeModel PM_OUTSOURCING_PACKING_NOT_ALLOWED_INSPECTION = new ErrorCodeModel(85304, "所选单据中存在无需送检的数据");
    ErrorCodeModel SALES_ORDER_STATUS_NOT_SUPPORT = new ErrorCodeModel(85305, "当前销售订单状态无法关联!");
    ErrorCodeModel PM_OUTSOURCING_PACKING_EXIST = new ErrorCodeModel(85306, "所选单据已经生成下游单据,不可重复生成!");
    ErrorCodeModel PM_OUTSOURCING_PACKING_NOT_ALLOWED_CREATE = new ErrorCodeModel(85307, "未完成的委外拣配单不能生成委外出库单");

    ErrorCodeModel STATUS_NOT_SUPPORT_CREATE_PACKING_ORDER = new ErrorCodeModel(85207, "当前状态不支持生成委外拣配单");
    ErrorCodeModel PM_OUTSOURCING_PACKING_FLOW_STATE_ERROR = new ErrorCodeModel(85208, "存在不能删除的委外拣配单");
    ErrorCodeModel PM_OUTSOURCING_PACKING_SELECT_SALE_ORDER_ERROR = new ErrorCodeModel(85209, "当前销售订单状态无法关联!");
    ErrorCodeModel PM_OUTSOURCING_PACKING_HAS_GENERATED_OUTBOUND = new ErrorCodeModel(85210, "所选单据已生成下游单据,不可重复选择!");
    ErrorCodeModel PM_OUTSOURCING_PACKING_HAS_INSPECTION = new ErrorCodeModel(85211, "存在生成的下游单据,不能删除!");

    /**
     * 委外出库单  85400 ~ 85499
     */
    ErrorCodeModel PM_OUTSOURCING_OUTBOUND_NOT_EXIST = new ErrorCodeModel(85400, "委外出库单不存在");
    ErrorCodeModel PM_OUTSOURCING_OUTBOUND_FLOW_STATE_ERROR = new ErrorCodeModel(85401, "存在不能删除的委外出库单");
    ErrorCodeModel PM_OUTSOURCING_OUTBOUND_BEING_OPERATED = new ErrorCodeModel(85402, "委外出库单正在被提交,请稍后再试");

    /**
     * 生产退料入库单  85500 ~ 85549
     */
    ErrorCodeModel PM_SOURCE_DOCUMENT_IS_IN_EXECUTION_OR_UNFINISHED = new ErrorCodeModel(85500, "该源单存在执行中或未完成退料入库单!");
    ErrorCodeModel THERE_ARE_DOCUMENTS_THAT_ARE_NOT_ALLOWED_TO_BE_DELETED = new ErrorCodeModel(85501, "存在不允许删除的单据!");
    ErrorCodeModel DOCUMENTS_PENDING_REVIEW_OR_ALREADY_REVIEWED_CANNOT_BE_SUBMITTED = new ErrorCodeModel(85502, "待审核或已审核的单据不可提交");
    ErrorCodeModel PLEASE_SELECT_THE_MATERIAL_RETURN_RECEIPT = new ErrorCodeModel(85503, "请选择退料入库单");
    ErrorCodeModel CORRESPONDING_MATERIAL_RETURN_RECEIPT_WAS_NOT_FOUND = new ErrorCodeModel(85504, "未找到对应的退料入库单");
    ErrorCodeModel THERE_ARE_DOCUMENTS_THAT_HAVE_BEEN_SUBMITTED_FOR_INSPECTION_OR_HAVE_BEEN_INSPECTED = new ErrorCodeModel(85505, "存在已送检或已检验单据,不可删除");
    ErrorCodeModel CORRESPONDING_PRODUCTION_TASK_ORDER_WAS_NOT_FOUND = new ErrorCodeModel(85506, "未找到对应的生产任务单");

    /**
     * 生产退料入库单批次化  85507 ~ 85549
     */
    ErrorCodeModel RETURN_ENTRY_PRODUCTS_EMPTY = new ErrorCodeModel(85507, "退料入库单产品不能为空");
    ErrorCodeModel RETURN_ENTRY_PRODUCT_SOURCE_LINE_REQUIRED = new ErrorCodeModel(85508, "退料产品必须绑定来源物料行");
    ErrorCodeModel RETURN_ENTRY_PRODUCT_BATCH_REQUIRED = new ErrorCodeModel(85509, "退料产品必须选择来源批次");
    ErrorCodeModel RETURN_ENTRY_SOURCE_BATCH_KEY_REQUIRED = new ErrorCodeModel(85510, "退料来源批次不能为空");
    ErrorCodeModel RETURN_ENTRY_SOURCE_BATCH_NOT_FOUND = new ErrorCodeModel(85511, "选择的来源批次已不存在");
    ErrorCodeModel RETURN_ENTRY_BATCH_QUANTITY_EXCEEDED = new ErrorCodeModel(85512, "本次退料数量超过该来源批次的可退数量");
    ErrorCodeModel RETURN_ENTRY_WMS_BATCH_QUERY_FAILED = new ErrorCodeModel(85513, "WMS未返回可退批次结果");
    ErrorCodeModel RETURN_ENTRY_SOURCE_TYPE_INVALID = new ErrorCodeModel(85514, "退料入库来源只能是生产订单或委外订单");
    ErrorCodeModel RETURN_ENTRY_WAREHOUSE_INVALID = new ErrorCodeModel(85515, "退料仓库不存在或已禁用");
    ErrorCodeModel RETURN_ENTRY_QUANTITY_NOT_POSITIVE = new ErrorCodeModel(85516, "退料数量必须大于0");
    ErrorCodeModel RETURN_ENTRY_POSITION_REQUIRED = new ErrorCodeModel(85517, "启用仓位管理时必须选择真实仓位");
    ErrorCodeModel RETURN_ENTRY_SOURCE_MATERIAL_LINE_REQUIRED = new ErrorCodeModel(85518, "退料来源物料行不能为空");
    ErrorCodeModel RETURN_ENTRY_INBOUND_OPERATION_ID_MISSING = new ErrorCodeModel(85519, "退料确认入库操作号未保存");
    ErrorCodeModel RETURN_ENTRY_GUARD_OPERATION_ID_MISSING = new ErrorCodeModel(85520, "退料操作保护号未保存");
    ErrorCodeModel RETURN_ENTRY_GUARD_RECORD_MISSING = new ErrorCodeModel(85521, "退料单不存在操作保护记录");
    ErrorCodeModel RETURN_ENTRY_REVERSE_OPERATION_ID_MISSING = new ErrorCodeModel(85522, "退料冲销操作号未保存");
    ErrorCodeModel RETURN_ENTRY_REVERSE_GUARD_REQUIRED = new ErrorCodeModel(85523, "退料冲销前必须建立操作保护");
    ErrorCodeModel RETURN_ENTRY_WMS_GUARD_CANCEL_NO_OPERATION_ID = new ErrorCodeModel(85524, "WMS解除退料操作保护未返回操作号");
    ErrorCodeModel RETURN_ENTRY_WMS_GUARD_COMMIT_NO_OPERATION_ID = new ErrorCodeModel(85525, "WMS提交退料操作保护未返回操作号");
    ErrorCodeModel RETURN_ENTRY_WMS_REVERSE_ITEMS_INCOMPLETE = new ErrorCodeModel(85526, "WMS退料冲销返回明细不完整");
    ErrorCodeModel RETURN_ENTRY_WMS_POSITION_EMPTY = new ErrorCodeModel(85527, "退料产品缺少来源批次落位明细");
    ErrorCodeModel RETURN_ENTRY_WMS_CONFIRM_ITEMS_INCOMPLETE = new ErrorCodeModel(85528, "WMS退料确认入库返回明细不完整");
    ErrorCodeModel RETURN_ENTRY_WMS_CONFIRM_RESULT_MISMATCH = new ErrorCodeModel(85529, "WMS退料确认入库返回结果与请求不一致");
    ErrorCodeModel RETURN_ENTRY_WMS_CONFIRM_UNKNOWN_ITEM = new ErrorCodeModel(85530, "WMS退料确认入库返回了未知明细");
    ErrorCodeModel RETURN_ENTRY_WMS_CONFIRM_NO_OUTBOUND_DETAIL = new ErrorCodeModel(85531, "WMS退料入库未返回原实际出库明细");
    ErrorCodeModel RETURN_ENTRY_WMS_CONFIRM_QUANTITY_MISMATCH = new ErrorCodeModel(85532, "WMS退料确认入库数量与请求不一致");
    ErrorCodeModel RETURN_ENTRY_POSITION_QUANTITY_NOT_POSITIVE = new ErrorCodeModel(85533, "退料仓位数量必须大于0");
    ErrorCodeModel RETURN_ENTRY_REVERSE_QUANTITY_NOT_POSITIVE = new ErrorCodeModel(85534, "退料冲销数量必须大于0");
    ErrorCodeModel RETURN_ENTRY_GUARD_QUANTITY_NOT_POSITIVE = new ErrorCodeModel(85535, "退料保护数量必须大于0");
    ErrorCodeModel RETURN_ENTRY_SOURCE_SYSTEM_BATCH_NO_REQUIRED = new ErrorCodeModel(85536, "退料来源系统批次不能为空");
    ErrorCodeModel RETURN_ENTRY_POSITION_SEL_ID_REQUIRED = new ErrorCodeModel(85537, "退料仓位明细ID不能为空");
    ErrorCodeModel RETURN_ENTRY_ENTRY_ID_REQUIRED = new ErrorCodeModel(85538, "退料单ID不能为空");
    ErrorCodeModel RETURN_ENTRY_WMS_OPERATION_ID_MISMATCH = new ErrorCodeModel(85539, "WMS返回操作号不一致");
    ErrorCodeModel RETURN_ENTRY_WMS_RESULT_EMPTY = new ErrorCodeModel(85540, "WMS返回结果为空");




    @Override
    void empty();
}
