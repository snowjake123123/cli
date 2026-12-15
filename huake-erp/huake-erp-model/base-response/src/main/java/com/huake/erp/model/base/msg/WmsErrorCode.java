package com.huake.erp.model.base.msg;


import com.huake.erp.model.base.response.ErrorCodeModel;

/**
 * 仓储中心错误码43000-44999
 *
 * 新增错误码时，以数字错误码为 key，同步配置中英文文案：
 * 中文：huake-erp-starter/src/main/resources/i18n/error-code/wms.properties
 * 英文：huake-erp-starter/src/main/resources/i18n/error-code/wms_en.properties
 *
 * @author xiaokang
 * @since 2022-12-06
 */
public interface WmsErrorCode extends BaseErrorCode {

    /**
     * 入库检验单43000-43249
     */
    ErrorCodeModel IN_QUALITY_INSPECTION_NOT_EXIST = new ErrorCodeModel(43000, "入库检验单不存在");
    ErrorCodeModel COMPLETED_ORDERS_CANNOT_BE_EDITED_OR_SUBMITTED = new ErrorCodeModel(43001, "已完成的订单不能编辑或提交");
    ErrorCodeModel IN_QUALITY_INSPECTION_GENERATE_ERROR = new ErrorCodeModel(43002, "入库检验单生成失败");
    ErrorCodeModel PRODUCT_IN_THE_INBOUND_INSPECTION_ORDER_DOES_NOT_EXIST = new ErrorCodeModel(43003, "入库检验单产品不存在");
    /**
     * 入库单43250-43499
     */
    ErrorCodeModel ENTRY_NOT_EXIST = new ErrorCodeModel(43250, "入库单不存在");
    ErrorCodeModel ENTRY_PRODUCT_NOT_EMPTY = new ErrorCodeModel(43251, "入库单产品不能为空");
    ErrorCodeModel ENTRY_IS_BEING_OPERATED = new ErrorCodeModel(43252, "入库单正在被提交，请稍后再试");
    ErrorCodeModel PM_RETURN_ENTRY_IS_BEING_OPERATED = new ErrorCodeModel(43253, "退料入库单正在被提交，请稍后再试");
    ErrorCodeModel PM_ENTRY_IS_BEING_OPERATED = new ErrorCodeModel(43254, "生产入库单正在被提交，请稍后再试");
    ErrorCodeModel PM_OUTSOURCING_ENTRY_IS_BEING_OPERATED = new ErrorCodeModel(43255, "委外入库单正在被提交，请稍后再试");
    ErrorCodeModel CANNOT_SEND_FOR_INSPECTION_PD_EMPTY = new ErrorCodeModel(43256, "产品信息为空不可送检");
    ErrorCodeModel CURRENT_DOCUMENTS_HAVE_BEEN_SENT_FOR_INSPECTION = new ErrorCodeModel(43257, "本单据已送检,无需再次送检");
    ErrorCodeModel ONLY_THE_PERSON_WHO_PREPARES_THE_DOCUMENT_MAY_SEND_IT_FOR_INSPECTION = new ErrorCodeModel(43258, "非制单人不可送检");
    ErrorCodeModel COMPLETED_DOCUMENTS_CANNOT_BE_SUBMITTED = new ErrorCodeModel(43260, "已完成单据不可提交");
    ErrorCodeModel CANNOT_SUBMIT_OTHER_PEOPLE_DOCUMENTS = new ErrorCodeModel(43261, "不能提交别人的单据");
    ErrorCodeModel NOT_SUBMITTED = new ErrorCodeModel(43262, "不可提交");
    ErrorCodeModel CORRESPONDING_FACTORY_SHIPPING_NOTE_CANNOT_BE_FOUND = new ErrorCodeModel(43263, "找不到对应的工厂发货单");
    ErrorCodeModel FACTORY_SHIPPING_ORDER_HAS_NOT_BEEN_COMPLETED = new ErrorCodeModel(43264, "工厂发货单未完成,不可提交");
    ErrorCodeModel SHIPMENT_PLAN_IS_BEING_EXECUTED = new ErrorCodeModel(43265, "出运计划单执行中,请稍后提交");
    ErrorCodeModel THERE_ARE_ONGOING_BUSINESS_INBOUND_DOCUMENTS = new ErrorCodeModel(43266, "存在执行中的业务入库单据,不可删除");
    ErrorCodeModel SALE_RETURN_ENTRY_IS_BEING_OPERATED = new ErrorCodeModel(43267, "退货入库单正在被提交，请稍后再试");

    ErrorCodeModel INVENTORY_CHG_COUNT_PARAM_ERROR = new ErrorCodeModel(45003, "库存变更失败-参数错误，请联系管理员");

    ErrorCodeModel INVENTORY_LOCKED_FAIL = new ErrorCodeModel(45004, "库存变更失败-上锁失败");
    ErrorCodeModel ENTRY_RETURN_PRODUCT_NOT_EMPTY = new ErrorCodeModel(45005, "退料入库单产品不能为空");
    ErrorCodeModel ENTRY_RETURN_PRODUCT_NOT_EXIST = new ErrorCodeModel(45006, "退料入库单不存在");

    ErrorCodeModel INVENTORY_LOCKED_ERROR = new ErrorCodeModel(45010, "操作失败: 仓库正在盘点中，已被锁定，请等待解锁后再试");
    ErrorCodeModel INVENTORY_NOT_FOUND_ERROR = new ErrorCodeModel(45020, "操作失败: 库存不存在");
    ErrorCodeModel INVENTORY_TOTAL_COUNT_REDUCE_ERROR = new ErrorCodeModel(45021, "操作失败: 库存数量不足");

    ErrorCodeModel WAREHOUSE_INVENTORY_ERROR = new ErrorCodeModel(45023, "操作失败: 请指定仓库id");
    ErrorCodeModel INVENTORY_FREEZE_COUNT_REFREEZE_ERROR = new ErrorCodeModel(45024, "冻结库存数量不足，释放失败");
    ErrorCodeModel INVENTORY_SUBTRACT_COUNT_REDUCE_ERROR = new ErrorCodeModel(45025, "库存扣减失败：冻结库存数量不足");
    ErrorCodeModel INVENTORY_DIRECT_FREEZE_COUNT_REDUCE_ERROR = new ErrorCodeModel(45026, "直发出库失败: 冻结库存数量不足");
    ErrorCodeModel INVENTORY_NO_DIRECT_FREEZE_COUNT_REDUCE_ERROR = new ErrorCodeModel(45027, "非直发出库失败: 冻结库存数量不足");


    ErrorCodeModel ENTER_INVENTORY_TOTAL_COUNT_ZERO_ERROR = new ErrorCodeModel(45028, "入库总数量为0,不可提交");
    ErrorCodeModel WAREHOUSE_DELETED_ERROR = new ErrorCodeModel(45029, "仓库已被删除或禁用,请重新选择");
    ErrorCodeModel WAREHOUSE_ENABLED_POS_MANAGEMENT_ERROR = new ErrorCodeModel(45030, "该仓库已启用仓位管理,请完善仓位信息");
    ErrorCodeModel PD_SELECT_POS_TOTAL_COUNT_ERROR = new ErrorCodeModel(45031, "产品{0}的仓位选择总数量与入库数量不相等");
    ErrorCodeModel ORDER_DATA_ERROR_CONNOT_GENERATE_ENTRY_ORDER = new ErrorCodeModel(45032, "单据数据有误,无法生成入库单");
    ErrorCodeModel IN_QUALITY_INSPECTION_ALL_FREE_PRODUCTS = new ErrorCodeModel(45033, "本单所有产品都是免检产品,已为您跳过检验");
    ErrorCodeModel PRODUCT_INFORMATION_HAS_BEEN_DELETED = new ErrorCodeModel(45034, "产品信息已被删除");
    ErrorCodeModel DOCUMENT_IS_EMPTY_AND_INVENTORY_UPDATE_FAILED = new ErrorCodeModel(45035, "单据为空，库存更新失败！");
    ErrorCodeModel PLEASE_START_THE_QUALITY_INSPECTION = new ErrorCodeModel(45036, "已送检,请相关人员开始质检！");
    ErrorCodeModel THERE_ARE_INBOUND_ORDERS_IN_PROGRESS_OR_INCOMPLETE = new ErrorCodeModel(45037, "该源单存在执行中或未完成入库单");
    ErrorCodeModel TRANSFER_OUT_SAME_WAREHOUSE = new ErrorCodeModel(45038, "未开启仓位管理的仓库不支持同仓调拨，请重新选择调入仓库！");


    /**
     * 出库检验单  43500-43799
     */
    ErrorCodeModel OUT_QUALITY_INSPECTION_GENERATE_CODE_ERROR = new ErrorCodeModel(43500, "出库检验单编码有误");
    ErrorCodeModel OUT_QUALITY_INSPECTION_NOT_EXISTS = new ErrorCodeModel(43501, "出库检验单不存在");
    ErrorCodeModel OUT_QUALITY_INSPECTION_INSPECTION_STATUS_ERROR = new ErrorCodeModel(43504, "当前状态不能编辑");
    ErrorCodeModel OUT_QUALITY_INSPECTION_INSPECTION_NUM_ERROR = new ErrorCodeModel(43505, "数量有误:检验数量需等于合格数量+不合格数量");
    ErrorCodeModel OUT_QUALITY_INSPECTION_CANCEL_STATUS_ERROR = new ErrorCodeModel(43506, "所选单据不能取消提交");
    ErrorCodeModel OUT_QUALITY_INSPECTION_SUBMIT_STATUS_ERROR = new ErrorCodeModel(43508, "单据已提交不能重复提交!");
    ErrorCodeModel OUT_QUALITY_INSPECTION_PRODUCT_ERROR = new ErrorCodeModel(43509, "产品信息有误，请联系管理员");
    ErrorCodeModel OUT_INSPECTION_QUANTITY_CHANGED = new ErrorCodeModel(43510, "检验明细或送检数量已更新，请重新打开检验单，按当前数量录入后再保存或提交。");
    ErrorCodeModel OUT_INSPECTION_SALE_REDUCTION_BLOCKED = new ErrorCodeModel(43511,
            "出库检验单【{0}】的批次或原检验结果无法随销售减量调整，请核对该检验单后重新提交销售变更。");

    /**
     * 出库单  43801 - 43899
     */
    ErrorCodeModel OUTBOUND_NOT_EXIST = new ErrorCodeModel(43802, "出库单不存在");
    ErrorCodeModel OUTBOUND_IS_BEING_OPERATED = new ErrorCodeModel(43803, "出库单正在被提交，请稍后再试");
    ErrorCodeModel OUTBOUND_GIVEAWAY_COUNT_NOT_EDIT = new ErrorCodeModel(43804, "出库单不是未出库状态，不允许修改赠品数量");
    ErrorCodeModel OUTBOUND_UNIT_PRICE_NOT_EDIT = new ErrorCodeModel(43805, "出库单不是已出库状态，不允许修改出库成本单价");
    ErrorCodeModel OUTBOUND_GIVEAWAY_UNIT_PRICE_NOT_EDIT = new ErrorCodeModel(43806, "出库单不是已出库状态，不允许修改赠品成本单价");
    ErrorCodeModel OUTBOUND_GIVEAWAY_COUNT_ERROR = new ErrorCodeModel(43807, "该单据的赠品数量异常");
    ErrorCodeModel OUTBOUND_SKU_NOT_EXIST = new ErrorCodeModel(43808, "出库单SKU信息不存在");
    ErrorCodeModel COMPLETED_OUTBOUND_ORDERS_CANNOT_BE_MODIFIED = new ErrorCodeModel(43809, "已完成的出库单不可修改");
    ErrorCodeModel DOCUMENTS_IN_EXECUTION_CANNOT_BE_SUBMITTED_AGAIN = new ErrorCodeModel(43810, "执行中单据不可再次提交");
    ErrorCodeModel QUANTITY_OF_GIFTS_EXCEEDS_THE_OUTBOUND_QUANTITY = new ErrorCodeModel(43811, "{0}，包含赠品数量超过出库数量，无法保存!");
    ErrorCodeModel THE_QUANTITY_OF_GIFTS_EXCEEDS = new ErrorCodeModel(43812, "{0}，包含赠品数量超过剩余可出库赠品数量，无法保存!");
    ErrorCodeModel THE_QUANTITY_OF_GIFTS_EXCEEDS_ONE = new ErrorCodeModel(43813, "{0}，包含赠品数量超过发货数量，无法保存!");
    ErrorCodeModel THE_QUANTITY_OF_GIFTS_EXCEEDS_TWO = new ErrorCodeModel(43814, "{0}，包含赠品数量超过剩余可出库赠品数量，无法保存!");
    ErrorCodeModel THE_QUANTITY_OF_STANDARD_PRODUCTS_EXCEEDS = new ErrorCodeModel(43815, "{0}，标品数量超过剩余可出库标品数量，无法保存!");
    ErrorCodeModel OUTBOUND_GIVEAWAY_COUNT_UPSTREAM_ONLY = new ErrorCodeModel(43816, "赠品数量由上游单据带入，不允许修改");

    /**
     * 库存计划单/盘点单  44000 - 44099
     */
    ErrorCodeModel SELECT_ORDER_CANNOT_DELETE = new ErrorCodeModel(44000, "所选单据不允许删除！");
    ErrorCodeModel SELECTED_DATA_NOT_EXIST = new ErrorCodeModel(44001, "所选数据不存在或已删除！");
    ErrorCodeModel CHECK_PLAN_PRODUCT_NOT_NULL = new ErrorCodeModel(44002, "盘点产品信息不能为空！");
    ErrorCodeModel GENERATE_FAILED = new ErrorCodeModel(44003, "生成盘点单失败！");
    ErrorCodeModel LOCKING_FAILURE = new ErrorCodeModel(44005, "盘点单产品盘点详情按钮加锁失败,请刷新重试！");
    ErrorCodeModel TAKE_STOCK_PD_DETAILS_CANNOT_NULL = new ErrorCodeModel(44006, "盘点单产品盘点详情不能为空！");
    ErrorCodeModel TAKE_STOCK_PD_DETAILS_INSERT_FAIL = new ErrorCodeModel(44007, "盘点单产品盘点详情保存失败！");
    ErrorCodeModel SELECT_ORDER_CANNOT_OPERATION = new ErrorCodeModel(44008, "所选单据无权操作！");
    ErrorCodeModel END_INVENTORY_LOCK_RELEASE_FAILURE = new ErrorCodeModel(44009, "终止盘点释放锁失败！");
    ErrorCodeModel SELECTED_ORDER_CANNOT_EDIT = new ErrorCodeModel(44010, "该订单不允许修改！");
    ErrorCodeModel PRODUCT_DETAILS_LOCK_RELEASE_FAILURE = new ErrorCodeModel(44011, "产品盘点详情按钮释放锁失败！");
    ErrorCodeModel SELECT_ORDER_CANNOT_CANCEL_SUBMIT = new ErrorCodeModel(44012, "所选单据不允许取消提交！");
    ErrorCodeModel SELECT_WAREHOUSE_TAKE_STOCK = new ErrorCodeModel(44013, "该仓库正在盘点中，请勿重复添加！");
    ErrorCodeModel SELECTED_BILL_CANNOT_RESTART = new ErrorCodeModel(44014, "所选单据不允许重新盘点！");
    ErrorCodeModel CANCELLED_BILL_CANNOT_COUNTED = new ErrorCodeModel(44015, "已作废单据不允许开始盘点！");
    ErrorCodeModel CURRENT_PRODUCT_IS_BEING_INVENTORIED = new ErrorCodeModel(44016, "当前产品{0}正在盘点！");
    ErrorCodeModel COMMODITY_IS_BEING_INVENTORIED = new ErrorCodeModel(44017, "{0}商品正在盘点中，请勿重复添加！");
    ErrorCodeModel CHECK_AMOUNT_ILLEGAL = new ErrorCodeModel(44018, "实盘数量必须大于等于0！");
    ErrorCodeModel TAKE_STOCK_DETAIL_MISSING = new ErrorCodeModel(44019, "存在未盘点的仓位批次明细，请完成盘点后再提交！");
    ErrorCodeModel TAKE_STOCK_DETAIL_DUPLICATE = new ErrorCodeModel(44020, "存在重复的仓位批次明细，请检查后重试！");
    ErrorCodeModel TAKE_STOCK_BATCH_DIMENSION_DISABLED_WITH_BATCH = new ErrorCodeModel(44021, "批次设置已变更，系统已关闭批次管理，当前页面数据可能已失效，请刷新页面后重新操作。");
    ErrorCodeModel TAKE_STOCK_BATCH_DIMENSION_ENABLED_WITHOUT_BATCH = new ErrorCodeModel(44022,
            "SKU【{0}】的盘点记录缺少库存批次关联（账面数量：{1}），暂无法提交。请重新开始盘点或联系管理员。");
    /**
     * 盘亏超过对应仓位或批次的实时可用库存。
     */
    ErrorCodeModel TAKE_STOCK_LOSS_POSITION_INSUFFICIENT = new ErrorCodeModel(44023,
            "SKU【{0}】在仓库【{1}】、{2}的盘亏数量{3}超过可用库存{4}，暂无法提交。请核对盘点结果及库存占用情况。");
    /**
     * 盘亏合计超过同仓库类型的组织可占用量。
     */
    ErrorCodeModel TAKE_STOCK_LOSS_RESERVABLE_INSUFFICIENT = new ErrorCodeModel(44024,
            "SKU【{0}】的盘亏数量{1}超过组织可占用库存{2}，暂无法提交。请核对盘点结果及库存占用情况。");
    ErrorCodeModel WARNING_REFRESH_FAILED = new ErrorCodeModel(44004, "库存预警刷新失败，请稍后重试！");

    /**
     * 拣配包装单  44100 - 44199
     */
    ErrorCodeModel PACKING_NOT_EXIST = new ErrorCodeModel(44100, "拣配包装单不存在!");
    ErrorCodeModel PACKING_NOT_ALLOWED_INSPECTION = new ErrorCodeModel(44101, "所选数据不允许送检!");
    ErrorCodeModel PACKING_UN_TESTED = new ErrorCodeModel(44102, "所选单据没有检验完成，不允许打包");
    ErrorCodeModel PACKING_MUST_ALL_PACKED = new ErrorCodeModel(44103, "所选单据商品必须全部打包");
    ErrorCodeModel PACKING_DATA_ERROR = new ErrorCodeModel(44104, "所选单据中存在异常数据");
    ErrorCodeModel PACKING_NOT_ALLOWED_SUBMIT = new ErrorCodeModel(44105, "所选单据中不允许提交");
    ErrorCodeModel PARCEL_NOT_EXIST = new ErrorCodeModel(44106, "所选包裹不存在");
    ErrorCodeModel PARCEL_PRODUCT_PACK_NUMBER_ERROR = new ErrorCodeModel(44107, "打包数量有误,请重新打包!");
    ErrorCodeModel PRODUCT_INFORMATION_QUERY_FAILED = new ErrorCodeModel(44108, "产品信息查询失败！");
    ErrorCodeModel SKU_INFORMATION_QUERY_FAILED = new ErrorCodeModel(44109, "SKU信息查询失败！");
    ErrorCodeModel FROZEN_PRODUCT_INVENTORY_INFORMATION_QUERY_FAILED = new ErrorCodeModel(44110, "产品冻结库存信息查询失败");
    ErrorCodeModel FROZEN_PRODUCT_INVENTORY_INFORMATION_QUERY_FAILED_EXT = new ErrorCodeModel(44111, "产品{0}库存分配明细缺失，请检查单据库存数据！");
    ErrorCodeModel PACKING_BASE_NO_PREPARED = new ErrorCodeModel(44112, "拣配包装单基础信息不完善，请先保存后送检！");
    ErrorCodeModel PACKING_ALLOCATION_INSUFFICIENT = new ErrorCodeModel(44113, "SKU {0} 库存分配不足，不能提交拣配包装单");
    ErrorCodeModel PACKING_PRODUCT_NOT_EXIST = new ErrorCodeModel(44114, "拣配包装产品不存在或不属于当前单据");
    ErrorCodeModel PACKING_SKU_NOT_BELONG = new ErrorCodeModel(44115, "SKU 不属于当前拣配包装产品");
    ErrorCodeModel PACKING_VIEW_PERMISSION_DENIED = new ErrorCodeModel(44116, "无权查看当前拣配包装单");
    ErrorCodeModel PACKING_ALLOCATION_PERMISSION_DENIED = new ErrorCodeModel(44117, "无权调整当前拣配包装单的库存分配");
    ErrorCodeModel PACKING_MANUAL_ALLOCATION_DISABLED = new ErrorCodeModel(44118, "当前组织未启用拣配包装手工分配");
    ErrorCodeModel PACKING_ALLOCATION_STATUS_INVALID = new ErrorCodeModel(44119, "当前拣配包装单状态不允许调整库存分配");
    ErrorCodeModel PACKING_ALLOCATION_ZERO = new ErrorCodeModel(44120, "分配数量必须大于零");
    ErrorCodeModel PACKING_ALLOCATION_EXCEEDED = new ErrorCodeModel(44121, "SKU {0} 分配数量超过拣配数量 {1}，请调整后保存");
    ErrorCodeModel PACKING_ALLOCATION_DUPLICATE = new ErrorCodeModel(44122, "同一物理库存货源不能重复选择");
    ErrorCodeModel PACKING_EXPIRED_REASON_REQUIRED = new ErrorCodeModel(44123, "确认使用过期库存时必须填写原因");
    ErrorCodeModel PACKING_ALLOCATION_INVALID = new ErrorCodeModel(44124, "SKU {0} 分配货源已失效或数量发生变化，请重新推荐后再保存");
    ErrorCodeModel PACKING_ALLOCATION_INCOMPLETE = new ErrorCodeModel(44125, "SKU {0} 分配数量未完成，缺口 {1}，请完成全部分配后保存");
    ErrorCodeModel PACKING_IS_BEING_OPERATED = new ErrorCodeModel(44126, "拣配包装单正在处理中，请稍后重试");
    ErrorCodeModel PACKING_RECOMMEND_RESULT_INVALID = new ErrorCodeModel(44128, "重新推荐结果异常，请稍后重试");
    ErrorCodeModel PACKING_INVOICE_INVALID = new ErrorCodeModel(44129, "拣配包装单关联的出运计划单不存在或已失效，请刷新后重试");
    ErrorCodeModel PACKING_INVOICE_PRODUCT_MISMATCH = new ErrorCodeModel(44130, "拣配包装单与出运计划单的产品行数据不一致，请刷新后重试");
    ErrorCodeModel PACKING_SKU_DETAIL_MISSING = new ErrorCodeModel(44131, "拣配产品行缺少 SKU 明细，请刷新后重试");
    ErrorCodeModel PACKING_SKU_STOCKUP_MISSING = new ErrorCodeModel(44132, "SKU {0} 缺少备货数据，请刷新后重试");
    ErrorCodeModel PACKING_DATA_INVALID = new ErrorCodeModel(44133, "拣配包装单数据异常，请刷新后重试");
    ErrorCodeModel PACKING_ALLOCATION_SOURCE_INSUFFICIENT = new ErrorCodeModel(44134, "SKU {0} 分配数量超过货源可分配数量，请调整后保存");
    /**
     * 历史非标准仓分配只允许查看，不能按标准仓整行换配。
     */
    ErrorCodeModel PACKING_HISTORICAL_WAREHOUSE_READ_ONLY = new ErrorCodeModel(44135, "当前产品行包含历史非标准仓分配，仅支持查看，不能重新推荐或调整分配");

    /**
     * WMS 禁止过期库存参与业务时的统一错误。
     */
    ErrorCodeModel EXPIRED_INVENTORY_DISABLED = new ErrorCodeModel(51023, "存在已过期产品，请重新选择");
    /**
     * 生产入库单  44200 - 44299
     */
    ErrorCodeModel PRODUCTION_ENTRY_NOT_EXIST = new ErrorCodeModel(44200, "生产入库单不存在");
    ErrorCodeModel PLEASE_SELECT_THE_PRODUCTION_TASK_ORDER = new ErrorCodeModel(44201, "请选择生产任务单");

    /**
     * wms  44300 - 44499
     */
    ErrorCodeModel E44300 = new ErrorCodeModel(44300, "下游出运计划单已合并,不允许作废、撤回和关闭操作");
    ErrorCodeModel E44301 = new ErrorCodeModel(44301, "{0} - 入库参数错误");
    ErrorCodeModel E44302 = new ErrorCodeModel(44302, "{0} - 仓库已被禁用或删除");
    ErrorCodeModel E44303 = new ErrorCodeModel(44303, "{0} - 仓库类型错误");
    ErrorCodeModel E44304 = new ErrorCodeModel(44304, "{0} - 仓位不存在");
    ErrorCodeModel E44305 = new ErrorCodeModel(44305, "{0} - 仓位已被禁用");
    ErrorCodeModel E44306 = new ErrorCodeModel(44306, "库存锁定-入库记录已被锁定或作废，不能锁定！");
    ErrorCodeModel E44307 = new ErrorCodeModel(44307, "未找到库存信息，不可冲回！");
    ErrorCodeModel E44308 = new ErrorCodeModel(44308, "入库记录:{0}未找到可用库存数量，不可冲回！");
    ErrorCodeModel E44309 = new ErrorCodeModel(44309, "入库记录:{0}可用库存数量小于冲回数量，不可冲回！");
    ErrorCodeModel E44310 = new ErrorCodeModel(44310, "库存key:{0}未找到库存信息，不可冲回！");
    ErrorCodeModel E44311 = new ErrorCodeModel(44311, "请勿重复冲回!");
    ErrorCodeModel E44312 = new ErrorCodeModel(44312, "库存类型错误");
    ErrorCodeModel E44313 = new ErrorCodeModel(44313, "未找到源单的出库单据，无法退货！");
    ErrorCodeModel E44314 = new ErrorCodeModel(44314, "未找到源单的出库记录，无法退货！");
    ErrorCodeModel E44315 = new ErrorCodeModel(44315, "入库记录-采购入库-采购单丢失");
    ErrorCodeModel E44316 = new ErrorCodeModel(44316, "入库记录-采购入库-采购单{0}丢失");
    ErrorCodeModel E44317 = new ErrorCodeModel(44317, "期初设置-仓库数据查询失败！");
    ErrorCodeModel E44318 = new ErrorCodeModel(44318, "订单关闭库存释放失败：冻结数量不足！");
    ErrorCodeModel E44319 = new ErrorCodeModel(44319, "未查询到采购订单");
    ErrorCodeModel E44320 = new ErrorCodeModel(44320, "产品信息不能为空");
    ErrorCodeModel E44321 = new ErrorCodeModel(44321, "原销售退货单丢失");
    ErrorCodeModel E44322 = new ErrorCodeModel(44322, "未找到退货产品{0}的入库记录");
    ErrorCodeModel E44323 = new ErrorCodeModel(44323, "工厂直发入库单不能送检");
    ErrorCodeModel E44324 = new ErrorCodeModel(44324, "产品信息有误,生成入库单失败");
    ErrorCodeModel E44325 = new ErrorCodeModel(44325, "采购订单数据有误,数量不允许为0，请修改后再提交");
    ErrorCodeModel E44326 = new ErrorCodeModel(44326, "操作失败,入库单单据编号重复!");
    ErrorCodeModel E44327 = new ErrorCodeModel(44327, "产品为空");
    ErrorCodeModel E44328 = new ErrorCodeModel(44328, "仓库信息不存在");
    ErrorCodeModel E44329 = new ErrorCodeModel(44329, "入库单没有关联的产品信息");
    ErrorCodeModel E44330 = new ErrorCodeModel(44330, "生产入库单没有关联的产品信息");
    ErrorCodeModel E44331 = new ErrorCodeModel(44331, "委外入库单没有关联的产品信息");
    ErrorCodeModel E44332 = new ErrorCodeModel(44332, "已完成单据不可编辑");
    ErrorCodeModel E44333 = new ErrorCodeModel(44333, "执行中单据不可编辑");
    ErrorCodeModel E44334 = new ErrorCodeModel(44334, "有且只能有一个客户地址");
    ErrorCodeModel E44335 = new ErrorCodeModel(44335, "合并后子单不可操作");
    ErrorCodeModel E44336 = new ErrorCodeModel(44336, "流程实例ID不能为空");
    ErrorCodeModel E44337 = new ErrorCodeModel(44337, "没有待发货产品,至少应存在一条发货数量>0的产品,请检查后提交");
    ErrorCodeModel E44338 = new ErrorCodeModel(44338, "销售订单{0}的产品 {1} [{2}]：备货数量不足");
    ErrorCodeModel E44339 = new ErrorCodeModel(44339, "销售订单{0}的产品 {1} [{2}]：直发备货数量不足");
    ErrorCodeModel E44340 = new ErrorCodeModel(44340, "销售订单{0}的产品 {1} [{2}]：非直发备货数量不足");
    ErrorCodeModel E44343 = new ErrorCodeModel(44343, "源单付款方式不一致,不能合并发货");
    ErrorCodeModel E44344 = new ErrorCodeModel(44344, "售后服务单生成的出运计划单不允许合并");
    ErrorCodeModel E44345 = new ErrorCodeModel(44345, "合并发货源头单据销售类型不一致,请重新选择");
    ErrorCodeModel E44346 = new ErrorCodeModel(44346, "合并发货的源单类型和源单为赠品单的主单类型不一致,请重新选择");
    ErrorCodeModel E44347 = new ErrorCodeModel(44347, "合并发货源头单据销售类型存在多种类型,不满足要求,请重新选择");
    ErrorCodeModel E44348 = new ErrorCodeModel(44348, "产品 {0} [{1}]：应发数量不能为空");
    ErrorCodeModel E44349 = new ErrorCodeModel(44349, "请选择需要合并发货的单据");
    ErrorCodeModel E44350 = new ErrorCodeModel(44350, "请选择两个以上单据合并");
    ErrorCodeModel E44351 = new ErrorCodeModel(44351, "选单数量不能超过20个");
    ErrorCodeModel E44352 = new ErrorCodeModel(44352, "所选单据不存在或已被删除");
    ErrorCodeModel E44353 = new ErrorCodeModel(44353, "已合并过的发货单不能再次合并");
    ErrorCodeModel E44354 = new ErrorCodeModel(44354, "合并发货的源单类型为赠品单据的主单类型不一致,请重新选择");
    ErrorCodeModel E44355 = new ErrorCodeModel(44355, "合并发货相关单据客户名称不一致,请重新选择");
    ErrorCodeModel E44356 = new ErrorCodeModel(44356, "合并发货相关单据单据状态不一致,仅限合并未完成单据,请重新选择");
    ErrorCodeModel E44357 = new ErrorCodeModel(44357, "合并发货相关单据交易币别不一致,请重新选择");
    ErrorCodeModel E44358 = new ErrorCodeModel(44358, "合并发货相关单据是否报关不一致,请重新选择");
    ErrorCodeModel E44359 = new ErrorCodeModel(44359, "没有匹配的销售订单");
    ErrorCodeModel E44360 = new ErrorCodeModel(44360, "所选仓库暂无产品可出库，请重新选择仓库");
    ErrorCodeModel E44361 = new ErrorCodeModel(44361, "该仓库已启用仓位管理，请选择产品{0}的出库仓位");
    ErrorCodeModel E44362 = new ErrorCodeModel(44362, "编码为{0}的产品出库数量不能为空或小于等于0");
    ErrorCodeModel E44363 = new ErrorCodeModel(44363, "编码为{0}的产品在仓库:{1}可用库存不足，无法出库");
    ErrorCodeModel E44364 = new ErrorCodeModel(44364, "该仓库已禁用仓位管理，请刷新页面重新填写出库数量");
    ErrorCodeModel E44365 = new ErrorCodeModel(44365, "编码为{0}的产品仓位数量与出库数量不相等");
    ErrorCodeModel E44366 = new ErrorCodeModel(44366, "编码为{0}的产品在仓位{1}可用库存不足，无法出库");
    ErrorCodeModel E44367 = new ErrorCodeModel(44367, "出库单--拣配包装单-产品信息查询失败");
    ErrorCodeModel E44368 = new ErrorCodeModel(44368, "客户名称不能为空");
    ErrorCodeModel E44369 = new ErrorCodeModel(44369, "运输方案不能为空");
    ErrorCodeModel E44370 = new ErrorCodeModel(44370, "运输方案币别不能为空");
    ErrorCodeModel E44371 = new ErrorCodeModel(44371, "出库单-产品SKU查询失败");
    ErrorCodeModel E44372 = new ErrorCodeModel(44372, "出库单--出运计划-绑定入库记录查询失败");
    ErrorCodeModel E44373 = new ErrorCodeModel(44373, "出库单不存在");
    ErrorCodeModel E44374 = new ErrorCodeModel(44374, "出库单--拣配包装单-退货单-产品入库信息查询失败");
    ErrorCodeModel E44375 = new ErrorCodeModel(44375, "出库单--拣配包装单-销售订单-产品查询失败");
    ErrorCodeModel E44376 = new ErrorCodeModel(44376, "出库单--拣配包装单-销售订单-产品数量-查询失败");
    ErrorCodeModel E44377 = new ErrorCodeModel(44377, "出库单--拣配包装单-销售订单-产品入库信息查询失败");
    ErrorCodeModel E44378 = new ErrorCodeModel(44378, "出库单-产品信息查询为空");
    ErrorCodeModel E44379 = new ErrorCodeModel(44379, "出库单-产品Sku信息查询为空");
    ErrorCodeModel E44380 = new ErrorCodeModel(44380, "内销订单[{0}]未找到");
    ErrorCodeModel E44381 = new ErrorCodeModel(44381, "出口订单[{0}]未找到");
    ErrorCodeModel E44382 = new ErrorCodeModel(44382, "赠品订单[{0}]未找到");
    ErrorCodeModel E44383 = new ErrorCodeModel(44383, "采购退货单/生产退货单[{0}]未找到");
    ErrorCodeModel E44384 = new ErrorCodeModel(44384, "生成出库单入参不能为null");
    ErrorCodeModel E44385 = new ErrorCodeModel(44385, "生成出库单入参信息有缺失");
    ErrorCodeModel E44386 = new ErrorCodeModel(44386, "出库单--出运计划单-产品查询失败");
    ErrorCodeModel E44387 = new ErrorCodeModel(44387, "出库单--出运计划单-销售订单-产品查询失败");
    ErrorCodeModel E44388 = new ErrorCodeModel(44388, "出库单--出运计划单-销售订单-产品数量-查询失败");
    ErrorCodeModel E44389 = new ErrorCodeModel(44389, "出库单--出运计划单-销售订单-产品入库信息查询失败");
    ErrorCodeModel E44390 = new ErrorCodeModel(44390, "调拨设置数量小于仓位计划调拨数");
    ErrorCodeModel E44391 = new ErrorCodeModel(44391, "调拨入库单-入库仓库不存在！");
    ErrorCodeModel E44392 = new ErrorCodeModel(44392, "没有匹配的委外订单");
    ErrorCodeModel E44393 = new ErrorCodeModel(44393, "仓库不存在或已被禁用，请重新选择");
    ErrorCodeModel E44394 = new ErrorCodeModel(44394, "仓库{0}正在盘点中,不可操作");
    ErrorCodeModel E44395 = new ErrorCodeModel(44395, "未找到出库记录，无法退货！");
    ErrorCodeModel E44396 = new ErrorCodeModel(44396, "未找到入库记录，无法退货！");
    ErrorCodeModel E44397 = new ErrorCodeModel(44397, "生成入库检验单参数有误");
    ErrorCodeModel E44398 = new ErrorCodeModel(44398, "编码：{0}的产品为全检，检验数量不可小于送检数量！");
    ErrorCodeModel E44399 = new ErrorCodeModel(44399, "编码：{0} 的产品，检验数量不可大于送检数量！！");
    ErrorCodeModel E44400 = new ErrorCodeModel(44400, "编码：{0}的产品合格数量加不合格数量不等于检验数量！");
    ErrorCodeModel E44401 = new ErrorCodeModel(44401, "该产品【{0}】在源单据中不存在");
    ErrorCodeModel E44402 = new ErrorCodeModel(44402, "产品【{0}】仅抽检方式可更换成全检");
    ErrorCodeModel E44403 = new ErrorCodeModel(44403, "产品【{0}】数量有误");
    ErrorCodeModel E44404 = new ErrorCodeModel(44404, "产品【{0}】合格数量和不合格数量设置有误");
    ErrorCodeModel E44405 = new ErrorCodeModel(44405, "产品【{0}】不合格理由不能为空");
    ErrorCodeModel E44406 = new ErrorCodeModel(44406, "出库检验单-拣配包装单查询信息查询失败");
    ErrorCodeModel E44407 = new ErrorCodeModel(44407, "出库检验单-委外拣配单查询信息查询失败");
    ErrorCodeModel E44408 = new ErrorCodeModel(44408, "基本信息不能为空");
    ErrorCodeModel E44409 = new ErrorCodeModel(44409, "运输单号不能为空");
    ErrorCodeModel E44410 = new ErrorCodeModel(44410, "单据不存在或已被删除");
    ErrorCodeModel E44411 = new ErrorCodeModel(44411, "当前单据已作废，无法删除");
    ErrorCodeModel E44412 = new ErrorCodeModel(44412, "当前单据是自动生成且源单是快递运输单或出库单，无法删除");
    ErrorCodeModel E44413 = new ErrorCodeModel(44413, "仅制单人及其上级可以删除订单");
    ErrorCodeModel E44414 = new ErrorCodeModel(44414, "所选物流结算单不存在");
    ErrorCodeModel E44415 = new ErrorCodeModel(44415, "未完成的物流结算单须先提交才能能生成下游单据");
    ErrorCodeModel E44416 = new ErrorCodeModel(44416, "已生成下游单据的物流结算单不能重复生成");
    ErrorCodeModel E44417 = new ErrorCodeModel(44417, "未完成的单据不能勾选报销，请选择已完成的单据报销");
    ErrorCodeModel E44418 = new ErrorCodeModel(44418, "已生成报销单的单据不能再次勾选，请重新选择");
    ErrorCodeModel E44419 = new ErrorCodeModel(44419, "制单人不一样不允许合并生成费用报销单");
    ErrorCodeModel E44420 = new ErrorCodeModel(44420, "币别不一样不允许合并生成费用报销单");
    ErrorCodeModel E44421 = new ErrorCodeModel(44421, "所选物流结算单没有关联订单");
    ErrorCodeModel E44422 = new ErrorCodeModel(44422, "结算金额总和不能为0，请重新选择");
    ErrorCodeModel E44423 = new ErrorCodeModel(44423, "单据编号{0}，关联订单信息未填写完整，请完善信息后提交");
    ErrorCodeModel E44424 = new ErrorCodeModel(44424, "物流结算单{0}没有源头单据");
    ErrorCodeModel E44425 = new ErrorCodeModel(44425, "仓库{0}正在盘点中,不可入库");
    ErrorCodeModel E44426 = new ErrorCodeModel(44426, "盘点单-产品库存查询失败！");
    ErrorCodeModel E44427 = new ErrorCodeModel(44427, "盘点单-产品{0}库存查询失败！");
    ErrorCodeModel E44428 = new ErrorCodeModel(44428, "校验失败，请检查数据");
    ErrorCodeModel E44429 = new ErrorCodeModel(44429, "盘点单不存在");
    ErrorCodeModel E44430 = new ErrorCodeModel(44430, "仅盘点人可操作！");
    ErrorCodeModel E44431 = new ErrorCodeModel(44431, "盘点单已结束");
    ErrorCodeModel E44432 = new ErrorCodeModel(44432, "盘点单还未开始");
    ErrorCodeModel E44433 = new ErrorCodeModel(44433, "盘点单已作废");
    ErrorCodeModel E44434 = new ErrorCodeModel(44434, "盘点单已提交");
    ErrorCodeModel E44435 = new ErrorCodeModel(44435, "盘点单已完成");
    ErrorCodeModel E44436 = new ErrorCodeModel(44436, "盘点单产品详情不存在");
    ErrorCodeModel E44437 = new ErrorCodeModel(44437, "盘点产品库存不存在");
    ErrorCodeModel E44438 = new ErrorCodeModel(44438, "盘点产品{0}库存不存在");
    ErrorCodeModel E44439 = new ErrorCodeModel(44439, "产品[-{0} {1}]库存出错");
    ErrorCodeModel E44440 = new ErrorCodeModel(44440, "调拨出库单-出库仓库不存在！");
    ErrorCodeModel E44441 = new ErrorCodeModel(44441, "仓库不存在或已被删除，请重新选择");
    ErrorCodeModel E44442 = new ErrorCodeModel(44442, "调拨出库数不能大于数量");
    ErrorCodeModel E44443 = new ErrorCodeModel(44443, "请先设置库存调拨出库单产品数量");
    ErrorCodeModel E44444 = new ErrorCodeModel(44444, "仓库不存在或已被删除，请重新选择");
    ErrorCodeModel E44445 = new ErrorCodeModel(44445, "更新物料领料数量,信息有误");
    ErrorCodeModel E44446 = new ErrorCodeModel(44446, "冻结库存 - 产品信息不能为空");
    ErrorCodeModel E44447 = new ErrorCodeModel(44447, "冻结库存 - 产品ID不能为空");
    ErrorCodeModel E44448 = new ErrorCodeModel(44448, "冻结库存 - 仓库ID不能为空");
    ErrorCodeModel E44449 = new ErrorCodeModel(44449, "冻结库存 - 仓位信息参数错误");
    ErrorCodeModel E44450 = new ErrorCodeModel(44450, "冻结库存 - 仓位ID不能为空");
    ErrorCodeModel E44451 = new ErrorCodeModel(44451, "冻结库存 - 冻结数量不能为空");
    ErrorCodeModel E44452 = new ErrorCodeModel(44452, "绑定库存 - 产品信息不能为空");
    ErrorCodeModel E44453 = new ErrorCodeModel(44453, "出运计划单-绑定库存 - 销售订单ID不能为空");
    ErrorCodeModel E44454 = new ErrorCodeModel(44454, "出运计划单-绑定库存 - 产品ID不能为空");
    ErrorCodeModel E44455 = new ErrorCodeModel(44455, "出运计划单-绑定库存 - 绑定数量不能为空");
    ErrorCodeModel E44456 = new ErrorCodeModel(44456, "绑定库存 - 产品ID不能为空");
    ErrorCodeModel E44457 = new ErrorCodeModel(44457, "绑定库存 - 绑定数量不能为空");
    ErrorCodeModel E44458 = new ErrorCodeModel(44458, "{0}- 关联订单参数错误");


    ErrorCodeModel E44461 = new ErrorCodeModel(44461, "原委外任务单不存在或已被删除，无法入库");
    ErrorCodeModel E44462 = new ErrorCodeModel(44462, "原生产任务单不存在或已被删除，无法入库");
    ErrorCodeModel E44463 = new ErrorCodeModel(44463, "原采购订单不存在或已被删除，无法入库");
    ErrorCodeModel E44464 = new ErrorCodeModel(44464, "出库检验单不存在");
    ErrorCodeModel E44465 = new ErrorCodeModel(44465, "盘点单{0}审核触发业务异常:原单不存在");
    ErrorCodeModel E44466 = new ErrorCodeModel(44466, "盘点单{0}锁释放失败，请联系管理员");
    ErrorCodeModel E44467 = new ErrorCodeModel(44467, "仓库不存在或已被禁用，请重新选择");
    ErrorCodeModel E44468 = new ErrorCodeModel(44468, "产品：【{0}】请选择仓位信息");
    ErrorCodeModel E44469 = new ErrorCodeModel(44469, "产品SKUPDID与仓位信息SKUPDID不一致，请检查代码");
    ErrorCodeModel E44470 = new ErrorCodeModel(44470, "请检查产品【{0}】在当前仓库调拨出库数量【{1}】大于库存可用数【{2}】");
    ErrorCodeModel E44489 = new ErrorCodeModel(44489, "结算单币别不能为空，请先选择币别");
    ErrorCodeModel E44471 = new ErrorCodeModel(44471, "请选择委外入库单");
    ErrorCodeModel E44472 = new ErrorCodeModel(44472, "未找到对应的委外入库单");
    ErrorCodeModel E44473 = new ErrorCodeModel(44473, "操作失败,退货入库单单据编号重复!");
    ErrorCodeModel E44474 = new ErrorCodeModel(44474, "退货入库单不存在");
    ErrorCodeModel E44475 = new ErrorCodeModel(44475, "退货出库单--退货单-产品入库信息查询失败");
    ErrorCodeModel E44476 = new ErrorCodeModel(44476, "出运计划单正在被提交,请稍后再试");
    ErrorCodeModel E44477 = new ErrorCodeModel(44477, "退货入库单没有关联的产品信息");
    ErrorCodeModel E44478 = new ErrorCodeModel(44478, "请选择退货入库单");
    ErrorCodeModel E44479 = new ErrorCodeModel(44479, "未找到对应的退货入库单");

    ErrorCodeModel E44480 = new ErrorCodeModel(44480, "全类型出库 - 关联订单参数错误");
    ErrorCodeModel E44481 = new ErrorCodeModel(44481, "全类型出库 - - 仓库已被禁用或删除");
    ErrorCodeModel E44482 = new ErrorCodeModel(44482, "关联的出口订单数据不存在，请联系管理员");
    ErrorCodeModel E44483 = new ErrorCodeModel(44483, "退货出库单-产品不存在");
    ErrorCodeModel E44484 = new ErrorCodeModel(44484, "退货出库单不存在");
    ErrorCodeModel E44485 = new ErrorCodeModel(44485, "采购/生产退货单-产品冻结库存信息查询失败！");
    ErrorCodeModel E44486 = new ErrorCodeModel(44486, "产品档案-SKU信息查询失败！");
    ErrorCodeModel E44487 = new ErrorCodeModel(44487, "产品{0}冻结库存信息查询失败！");
    ErrorCodeModel E44488 = new ErrorCodeModel(44488, "采购产品数据有误,产品本位币金额为空，请检查后操作");
    ErrorCodeModel E44490 = new ErrorCodeModel(44490, "未启用批次管理，导入文件不允许包含批次信息");
    ErrorCodeModel E44491 = new ErrorCodeModel(44491, "出库打印仓库事实查询失败，请稍后重试或联系管理员");
    ErrorCodeModel E44492 = new ErrorCodeModel(44492,
            "库存不足，提交失败：商品【{0}】可用库存已被其他单据占用，当前最多只能调拨 {1} 个，请修改调拨数量");
    ErrorCodeModel E44493 = new ErrorCodeModel(44493,
            "库存不足，提交失败：商品【{0}】可用库存已被其他单据占用，当前最多只能出库 {1} 个，请修改出库数量");
    ErrorCodeModel E44494 = new ErrorCodeModel(44494,
            "提交失败：产品【{0}】已调拨出库数量【{1}】与计划调拨出库数量【{2}】不一致，请调整仓位调拨数量后再提交");
    ErrorCodeModel E44495 = new ErrorCodeModel(44495, "仓库{0}正在盘点中，不可出库");

    /**
     * 仓库  44500 - 44749
     */
    ErrorCodeModel PLEASE_SELECT_THE_WAREHOUSE_TO_OPERATE = new ErrorCodeModel(44500, "请选择需要操作的仓库");
    ErrorCodeModel OPERATION_OUT_OF_RANGE = new ErrorCodeModel(44501, "操作超出范围");

    /**
     * 订单备注 44750 - 44799
     */
    ErrorCodeModel SELECTED_DATA_IS_INCORRECT = new ErrorCodeModel(44750, "所选数据有误，请刷新后重试！");
    ErrorCodeModel BATCH_OPERATION_IS_NOT_SUPPORTED_TEMPORARILY = new ErrorCodeModel(44751, "暂不支持批量操作！");
    ErrorCodeModel CANNOT_MODIFY_OTHERS_DOCUMENT_REMARK_INFORMATION = new ErrorCodeModel(44752, "不能修改他人单据备注信息！");
    ErrorCodeModel PLEASE_SELECT_THE_REMARK_TO_BE_DELETED = new ErrorCodeModel(44753, "请选择要删除的备注!");
    ErrorCodeModel NO_DELETION_PERMISSION = new ErrorCodeModel(44754, "没有删除权限，无法进行删除操作!");

    /**
     * 出运计划单 44800 - 44849
     */
    ErrorCodeModel MERGED_SUB_ORDER_CANNOT_BE_SUBMITTED = new ErrorCodeModel(44800, "合并后子单不可提交");

    /**
     * 报关单证 44850 - 44899
     */
    ErrorCodeModel PLEASE_SELECT_THE_DOCUMENTS_TO_BE_MERGED = new ErrorCodeModel(44850, "请选择需要合并的单据");
    ErrorCodeModel ONLY_UNFINISHED_CUSTOMS_DECLARATION_CONTRACTS_ARE_ALLOWED_TO_BE_MERGED = new ErrorCodeModel(44852, "只允许合并未完成的报关合同");
    ErrorCodeModel CUSTOMS_DECLARATION_CONTRACTS_UNDER_FREEZING_ARE_NOT_ALLOWED_TO_BE_MERGED = new ErrorCodeModel(44853, "冻结中的报关合同不允许合并");
    ErrorCodeModel SALES_ORDER_NUMBERS_OF_THE_SELECTED_DOCUMENTS_ARE_INCONSISTENT = new ErrorCodeModel(44854, "所选单据销售单号不一致，请重新选择");
    ErrorCodeModel MERGED_SUB_ORDERS_CANNOT_BE_MERGED_AGAIN = new ErrorCodeModel(44855, "已合并的子单不能再次合并");

    /**
     * 其他出入库单 44900 - 44949
     */
    ErrorCodeModel CANNOT_MODIFY_SOMEONE_ELSE_DOCUMENT = new ErrorCodeModel(44900, "不能修改别人的单据");
    ErrorCodeModel COMPLETED_AND_IN_EXECUTION_DOCUMENTS_CANNOT_BE_DELETED = new ErrorCodeModel(44901, "已完成和执行中单据不可删除");
    ErrorCodeModel CANNOT_BE_PROCESSED_REPEATEDLY = new ErrorCodeModel(44902, "不可重复处理");
    ErrorCodeModel SOURCE_DOCUMENT_DOES_NOT_EXIST = new ErrorCodeModel(44903, "源单不存在！");
    ErrorCodeModel PRODUCT_INFORMATION_OF_THE_INVENTORY_DOCUMENT_DOES_NOT_EXIST = new ErrorCodeModel(44904, "盘点单的产品信息不存在！");
    ErrorCodeModel GENERATION_FAILED = new ErrorCodeModel(44905, "生成失败！");
    ErrorCodeModel COMPLETED_ITEMS_CANNOT_BE_EDITED = new ErrorCodeModel(44906, "已完成的库存调拨入库单不能编辑！");
    ErrorCodeModel TRANSFER_OUTBOUND_ORDER_DOES_NOT_EXIST = new ErrorCodeModel(44907, "调拨入库单对应的调拨出库单不存在！");
    ErrorCodeModel CANNOT_SUBMIT_REPEATEDLY = new ErrorCodeModel(44908, "已完成的库存调拨入库单不能重复提交！");
    ErrorCodeModel PRODUCT_INFORMATION_OF_THE_TRANSFER_INBOUND_ORDER_DOES_NOT_EXIST = new ErrorCodeModel(44909, "库存调拨入库单产品信息不存在！");
    ErrorCodeModel PLEASE_SELECT_THE_PRODUCT_INFORMATION_OF_THE_INVENTORY_TRANSFER_OUTBOUND_ORDER = new ErrorCodeModel(44910, "请选择库存调拨出库单产品信息！");
    ErrorCodeModel COMPLETED_INVENTORY_TRANSFER_OUTBOUND_ORDER_CANNOT_BE_EDITED = new ErrorCodeModel(44911, "已完成的库存调拨出库单不能编辑！");
    ErrorCodeModel INVENTORY_TRANSFER_OUTBOUND_ORDER_CANNOT_BE_DELETED = new ErrorCodeModel(44912, "该库存调拨出库单不能删除！");
    ErrorCodeModel PRODUCT_INFORMATION_OF_THE_TRANSFER_OUTBOUND_ORDER_DOES_NOT_EXIST = new ErrorCodeModel(44913, "库存调拨出库单产品信息不存在！");
    ErrorCodeModel TRANSFER_IN_SOURCE_DETAIL_NOT_FOUND = new ErrorCodeModel(44914, "调拨入库来源明细不存在、不属于关联调拨出库或跨组织！");
    ErrorCodeModel TRANSFER_IN_SOURCE_LINE_INVALID = new ErrorCodeModel(44915, "调拨入库来源货源键为空、重复或与来源明细不一致！");
    ErrorCodeModel TRANSFER_IN_TRANSIT_NOT_FOUND = new ErrorCodeModel(44916, "对应调拨在途不存在或已失效！");
    ErrorCodeModel TRANSFER_IN_TRANSIT_CHANGED = new ErrorCodeModel(44917, "调拨在途数量、状态、批次或目的仓已发生变化，请刷新后重试！");
    ErrorCodeModel TRANSFER_IN_PLACEMENT_DUPLICATE = new ErrorCodeModel(44918, "同一来源明细重复提交相同目的仓位！");
    ErrorCodeModel TRANSFER_IN_PLACEMENT_QTY_EXCEEDED = new ErrorCodeModel(44919, "保存落位合计超过当前来源在途剩余量！");
    ErrorCodeModel TRANSFER_IN_PLACEMENT_INCOMPLETE = new ErrorCodeModel(44920, "存在未入库商品！");
    ErrorCodeModel TRANSFER_IN_POSITION_INVALID = new ErrorCodeModel(44921, "仓位不存在、停用、不属于目的仓或无权限！");
    ErrorCodeModel TRANSFER_IN_STOCKTAKE_GUARDED = new ErrorCodeModel(44922, "目的仓存在活动盘点保护，请解除保护后重试！");
    ErrorCodeModel TRANSFER_IN_ALREADY_COMPLETED = new ErrorCodeModel(44923, "调拨入库已经完成或重复进入完成流程！");
    ErrorCodeModel TRANSFER_IN_CANCEL_NOT_SUPPORTED = new ErrorCodeModel(44924, "调拨提交生效后不支持取消、撤回、作废或关闭！");
    ErrorCodeModel TRANSFER_OUT_DETAIL_EMPTY = new ErrorCodeModel(44925, "调拨出库至少需要一条有效货源明细！");
    ErrorCodeModel TRANSFER_OUT_BATCH_QTY_EXCEEDED = new ErrorCodeModel(44926, "调拨出库数超过对应批次可用数量！");
    ErrorCodeModel TRANSFER_OUT_PLAN_QTY_EXCEEDED = new ErrorCodeModel(44927, "货源明细合计超过计划调拨剩余量！");
    ErrorCodeModel TRANSFER_OUT_STOCKTAKE_GUARDED = new ErrorCodeModel(44928, "来源仓存在活动盘点保护，不能执行调拨出库！");
    ErrorCodeModel ENTRY_RECEIPT_NOT_FOUND = new ErrorCodeModel(44929, "WMS入库实收数据不存在，不能发起作废！");
    ErrorCodeModel ENTRY_RECEIPT_BATCH_INVALID = new ErrorCodeModel(44930, "WMS入库实收系统批次数据异常，不能发起作废！");
    ErrorCodeModel INVENTORY_PROFIT_COST_NOT_FOUND = new ErrorCodeModel(44931, "SKU【{0}】盘盈入库未找到有效成本价，请业务或财务确认单价！");
    ErrorCodeModel INVENTORY_COST_DIMENSION_INVALID = new ErrorCodeModel(44932, "库存成本核算维度不完整或不合法！");
    ErrorCodeModel INVENTORY_COST_BALANCE_INSUFFICIENT = new ErrorCodeModel(44933, "库存成本数量或金额不足，不能完成成本结转！");
    ErrorCodeModel INVENTORY_COST_CONCURRENT_CHANGED = new ErrorCodeModel(44934, "库存成本数据已被其他业务修改，请重新查询后处理！");
    ErrorCodeModel INVENTORY_COST_LAYER_INVALID = new ErrorCodeModel(44935, "库存成本层状态或剩余数量不允许当前操作！");
    ErrorCodeModel INVENTORY_COST_SETTLEMENT_INVALID = new ErrorCodeModel(44936, "FIFO和移动加权成本结转数据不完整或不一致！");
    ErrorCodeModel IN_INSPECTION_PRODUCT_LOCATE_AMBIGUOUS = new ErrorCodeModel(44937, "产品【{0}】存在多条同SKU批次行，无法按产品定位质检结果，请携带来源产品行");
    ErrorCodeModel TRANSFER_IN_BATCH_SOURCE_NOT_FOUND = new ErrorCodeModel(44953, "调拨入库选择的系统批次或外部批次与该调拨单在途货源不匹配！");

    /**
     * 报关单证 44300 - 44399
     */
    ErrorCodeModel CUSTOMS_DOCUMENT_NOT_EXIST = new ErrorCodeModel(44600, "报关单不存在");
    ErrorCodeModel MERGED_ORDER_NOT_BE_NONE = new ErrorCodeModel(44601, "请选择需要合并的单据");
    ErrorCodeModel CONTAINS_INVALID_DATA = new ErrorCodeModel(44602, "所选单据存在无效数据，请刷新后重新操作");
    ErrorCodeModel ONLY_ALLOW_MERGE_NOT_COMPLETE_ORDER = new ErrorCodeModel(44603, "只允许合并未完成的报关合同");
    ErrorCodeModel FREEZING_ORDER_NOT_BE_MERGE = new ErrorCodeModel(44604, "冻结中的报关合同不允许合并");
    ErrorCodeModel SELECTED_SALE_ORDER_NOT_EQUAL = new ErrorCodeModel(44605, "所选单据销售单号不一致，请重新选择");
    ErrorCodeModel MERGED_ORDER_NOT_BE_MERGE_TWICE = new ErrorCodeModel(44606, "已合并的子单不能再次合并");
    ErrorCodeModel UNSUPPORT_ORDER_TYPE = new ErrorCodeModel(44607, "不支持的单据类型");
    ErrorCodeModel UNKNOWN_ORDER_TYPE = new ErrorCodeModel(44608, "未知单据类型");
    ErrorCodeModel DELETE_ORDER_NOT_BE_NONE = new ErrorCodeModel(44609, "请选择需要删除的单据");
    ErrorCodeModel ONLY_ALLOW_DELETE_NOT_COMPLETE_ORDER = new ErrorCodeModel(44610, "仅支持删除未完成的单据");
    ErrorCodeModel RULE_NAME_EXIST = new ErrorCodeModel(44611, "预警规则名称已存在");
    ErrorCodeModel RULE_NOT_EXIST = new ErrorCodeModel(44612, "预警规则不存在");
    ErrorCodeModel RULE_NAME_EMPTY = new ErrorCodeModel(44613, "请输入规则名称");
    ErrorCodeModel INVENTORY_COUNT_IS_ZERO = new ErrorCodeModel(44614, "库存数量为0无法保存");
    ErrorCodeModel ONLY_ALLOW_REVOKE_COMPLETED_ORDER = new ErrorCodeModel(44615, "仅支持撤回已完成单据");

    ErrorCodeModel IN_TRANSIT_DISABLE_BLOCKED = new ErrorCodeModel(51057, "存在未完成在途事实，不能关闭在途库存");
    ErrorCodeModel FEFO_REQUIRES_BATCH_MANAGEMENT = new ErrorCodeModel(51058, "未启用批次管理，不能开启 FEFO 策略");

    /**
     * WMS Saga 44941 - 44945
     */
    ErrorCodeModel WMS_SAGA_ACTIVE_CONFLICT = new ErrorCodeModel(44941, "单据存在进行中的库存操作，请稍后再试");
    ErrorCodeModel WMS_SAGA_HANDLER_NOT_FOUND = new ErrorCodeModel(44942, "库存操作步骤处理器未注册，请联系管理员");
    ErrorCodeModel WMS_SAGA_PROCESSING = new ErrorCodeModel(44943, "单据已提交，库存操作处理中，请稍后查看结果");
    ErrorCodeModel WMS_SAGA_REPAIR_REQUIRED = new ErrorCodeModel(44944, "库存操作等待修复并自动重试，请联系管理员");
    ErrorCodeModel WMS_SAGA_DEFINITION_INVALID = new ErrorCodeModel(44945, "库存操作流程定义不完整或不一致，请联系管理员");

    /**
     * 退货出库与出库检验批次 44946 - 44949
     */
    ErrorCodeModel RETURN_OUTBOUND_PRODUCT_NOT_EXIST = new ErrorCodeModel(44946, "退货出库单产品行不存在或不属于当前单据");
    ErrorCodeModel RETURN_OUTBOUND_ALLOCATION_INCONSISTENT = new ErrorCodeModel(44947, "退货出库产品【{0}】分配数量合计与退货数量不一致，请刷新后重试");
    ErrorCodeModel OUT_INSPECTION_ALLOCATION_MISSING = new ErrorCodeModel(44948, "出库检验生成时产品【{0}】未查询到批次分配明细");
    ErrorCodeModel OUT_INSPECTION_BATCH_QTY_EXCEEDED = new ErrorCodeModel(44949, "出库检验行【{0}】检验数量超过该批次送检数量");

    /**
     * 入库单批次 44950
     */
    ErrorCodeModel ENTRY_EXTERNAL_BATCH_EXPIRY_INCONSISTENT = new ErrorCodeModel(44950, "产品【{0}】同一外部批次【{1}】的生产/失效日期不一致");

    /**
     * 销售退货入库产品行 44951 ~ 44952
     */
    ErrorCodeModel SALE_RETURN_ENTRY_PRODUCT_NOT_EXIST = new ErrorCodeModel(44951, "退货入库产品行不存在或不属于当前单据");
    ErrorCodeModel SALE_RETURN_ENTRY_PRODUCT_REQUIRED = new ErrorCodeModel(44952, "退货入库产品行不能为空");

    /**
     * 退货入库分组或来源身份已变化，禁止旧页面覆盖真实来源行。
     */
    ErrorCodeModel SALE_RETURN_ENTRY_SOURCE_CHANGED = new ErrorCodeModel(44954,
            "退货入库产品分组或批次模式已变化，请刷新后重试");

    /**
     * 退料入库完成回写 44955
     */
    ErrorCodeModel RETURN_ENTRY_STATUS_CHANGED_ON_COMPLETION = new ErrorCodeModel(44955, "退料入库单状态已变更，完成回写未生效，请刷新核实单据状态！");

    /**
     * 入库单同仓位外部批次号重复 44956
     */
    ErrorCodeModel ENTRY_POSITION_EXTERNAL_BATCH_DUPLICATE = new ErrorCodeModel(44956, "存在相同外部批次号！");

    /**
     * 出运计划单撤回流程收口 44957
     */
    ErrorCodeModel INVOICE_REVOKE_PROCESS_CLOSE_FAILED = new ErrorCodeModel(44957, "出运计划单撤回时审批流程收口失败，请稍后重试！");

    /**
     * 直发销售出库缺少可恢复的出库 Saga 44958
     */
    ErrorCodeModel DIRECT_OUTBOUND_SAGA_MISSING = new ErrorCodeModel(44958,
            "直发销售出库单缺少可恢复的出库 Saga，不能直接提交完成，请联系管理员恢复库存出库流程！");

    /**
     * WMS 数据校验精细化错误码 44970-44999
     * <p>由笼统错误码 44602（所选单据存在无效数据）按业务场景拆分而来，文案均携带定位参数（单据编号、明细行、数量等），</p>
     * <p>调用处必须通过 ServiceException / BaseResult.ofFailWithArgs 传入对应参数，禁止再无参使用。</p>
     */
    /* ---- 单据数据完整性 ---- */
    /**
     * 单据业务时间（提交时间/更新时间/单据日期等幂等键来源字段）为空
     */
    ErrorCodeModel WMS_BILL_BUSINESS_TIME_MISSING = new ErrorCodeModel(44970, "单据{0}的业务时间为空，无法登记库存操作，请修复单据数据后重试");
    /**
     * 按 id 回查源单不存在或已删除
     */
    ErrorCodeModel WMS_SOURCE_BILL_NOT_FOUND = new ErrorCodeModel(44971, "源单据{0}不存在或已被删除，请刷新后重试");
    /**
     * 明细行集合为空或明细行物料/产品/SKU 等关键字段缺失
     */
    ErrorCodeModel WMS_BILL_LINE_FIELD_MISSING = new ErrorCodeModel(44972, "单据{0}的明细行数据缺失或关键字段缺失，请修复单据数据后重试");
    /**
     * 明细行按业务键去重时发现重复（含仓位+批次选择行重复）
     */
    ErrorCodeModel WMS_BILL_LINE_DUPLICATED = new ErrorCodeModel(44973, "单据{0}存在重复的明细行{1}，请检查单据数据");
    /**
     * 本地单据明细数量比对失败
     */
    ErrorCodeModel WMS_LINE_QUANTITY_MISMATCH = new ErrorCodeModel(44974, "单据{0}产品{1}数量不一致：期望{2}，实际{3}，请刷新后重试");
    /**
     * 明细行身份链（产品行/源单行/SKU）无法解析或归属不一致
     */
    ErrorCodeModel WMS_LINE_IDENTITY_BROKEN = new ErrorCodeModel(44975, "单据{0}产品行{1}的关联数据不完整或已变化，请刷新后重试");
    /**
     * 源单同一产品存在多个产品行，映射不唯一
     */
    ErrorCodeModel WMS_SOURCE_PRODUCT_AMBIGUOUS = new ErrorCodeModel(44976, "源单{0}的产品{1}存在多个产品行，无法唯一映射，请联系管理员核查");
    /**
     * 合并单子单集合为空
     */
    ErrorCodeModel WMS_MERGE_CHILDREN_MISSING = new ErrorCodeModel(44977, "合并单{0}缺少子单数据，请刷新后重试");
    /**
     * 明细批量落库失败（触发事务回滚）
     */
    ErrorCodeModel WMS_BILL_DETAIL_SAVE_FAILED = new ErrorCodeModel(44978, "单据{0}明细保存失败，请稍后重试");
    /**
     * 直发行备货方式非法或数量非正
     */
    ErrorCodeModel WMS_DIRECT_LINE_INVALID = new ErrorCodeModel(44979, "直发行{0}的备货方式非法或数量非正，请刷新后重试");
    /**
     * 产品缺少批次明细行
     */
    ErrorCodeModel WMS_BATCH_DETAIL_MISSING = new ErrorCodeModel(44999, "单据{0}的产品{1}缺少批次明细，请刷新后重试");

    /* ---- WMS 远程交互 ---- */
    /**
     * WMS 远程调用无响应或响应体为空
     */
    ErrorCodeModel WMS_REMOTE_EMPTY_RESPONSE = new ErrorCodeModel(44980, "WMS远程服务无响应或返回空数据，请稍后重试");
    /**
     * WMS 回执操作号与请求不一致（幂等冲突）
     */
    ErrorCodeModel WMS_RESPONSE_OPERATION_MISMATCH = new ErrorCodeModel(44981, "WMS回执操作号与请求不一致：期望{0}，实际{1}，请稍后重试或联系管理员");
    /**
     * WMS 回执行数与请求行数不一致
     */
    ErrorCodeModel WMS_RESPONSE_LINE_MISMATCH = new ErrorCodeModel(44982, "WMS回执行数与请求不一致：期望{0}行，实际{1}行，请联系管理员核查");
    /**
     * WMS 回执行数量与请求数量不一致
     */
    ErrorCodeModel WMS_RESPONSE_LINE_QTY_MISMATCH = new ErrorCodeModel(44983, "WMS回执行{0}数量与请求不一致：期望{1}，实际{2}，请联系管理员核查");
    /**
     * WMS 回执行状态非成功
     */
    ErrorCodeModel WMS_RESPONSE_LINE_STATUS_INVALID = new ErrorCodeModel(44984, "WMS回执行{0}处理状态非成功：{1}，请联系管理员核查WMS处理结果");
    /**
     * WMS 回执行键无法与请求明细匹配或重复返回
     */
    ErrorCodeModel WMS_RESPONSE_LINE_KEY_INVALID = new ErrorCodeModel(44985, "WMS回执行{0}无法与请求明细匹配或存在重复返回，请联系管理员核查");
    /**
     * 备货承诺汇总数据缺失或状态异常
     */
    ErrorCodeModel WMS_COMMITMENT_SUMMARY_INVALID = new ErrorCodeModel(44986, "产品{0}的备货承诺数据缺失或状态异常，请刷新后重试");
    /**
     * WMS 库存候选批次缺少系统批次号
     */
    ErrorCodeModel WMS_CANDIDATE_BATCH_NO_MISSING = new ErrorCodeModel(44996, "产品{0}的WMS库存候选批次缺少系统批次号，请联系管理员核查");

    /* ---- 状态与并发 ---- */
    /**
     * 状态条件更新（CAS）未命中，单据状态已被并发修改
     */
    ErrorCodeModel WMS_BILL_STATUS_CHANGED = new ErrorCodeModel(44987, "单据{0}状态已变更，本次操作未生效，请刷新后重试");
    /**
     * 分布式锁/操作锁入参缺失或事务上下文不存在（内部契约违规）
     */
    ErrorCodeModel WMS_INTERNAL_LOCK_PARAM_INVALID = new ErrorCodeModel(44988, "单据操作锁参数缺失或事务上下文不存在，请联系管理员");

    /* ---- 库存/批次/仓位 ---- */
    /**
     * 批次管理仓库未填写系统批次号
     */
    ErrorCodeModel WMS_BATCH_REQUIRED = new ErrorCodeModel(44989, "产品{0}请填写系统批次号");
    /**
     * 非零账面盘盈无法定位足够的原批次，提示 SKU 和实际数量。
     */
    ErrorCodeModel WMS_PROFIT_POSITION_BATCH_INSUFFICIENT = new ErrorCodeModel(44990,
            "SKU【{0}】盘盈数量为{1}，当前仓位可核对的账面库存数量为{2}，暂无法生成盘盈入库。"
                    + "请核对实盘数量；如确认无误，请联系管理员检查历史库存数据。");
    /**
     * 期望实收有值但 WMS 无实收流水
     */
    ErrorCodeModel WMS_ACTUAL_RECEIPT_MISSING = new ErrorCodeModel(44991, "单据{0}缺少WMS实收流水，请核实WMS入库完成情况");
    /**
     * WMS 实收行仓库与调拨目的仓不一致
     */
    ErrorCodeModel WMS_ACTUAL_RECEIPT_WAREHOUSE_MISMATCH = new ErrorCodeModel(44992, "WMS实收行仓库{0}与调拨目的仓{1}不一致，请联系管理员核查");
    /**
     * WMS 净仓位批次明细缺失
     */
    ErrorCodeModel WMS_NET_POSITION_MISSING = new ErrorCodeModel(44993, "产品行{0}缺少WMS净仓位批次明细，请联系管理员核查");
    /**
     * 同一销售订单关联多个来源单据，占用身份无法拆分
     */
    ErrorCodeModel WMS_ORDER_IDENTITY_CONFLICT = new ErrorCodeModel(44994, "销售订单{0}关联多个来源单据，无法拆分库存占用身份，请联系管理员核查");
    /**
     * 批次行与出库产品行对齐失败
     */
    ErrorCodeModel WMS_BATCH_LINE_UNMATCHED = new ErrorCodeModel(44995, "单据{0}的批次行{1}无法与出库产品行匹配，请刷新后重试");
    /**
     * 包裹与打包单关系异常
     */
    ErrorCodeModel WMS_PARCEL_PACKING_INVALID = new ErrorCodeModel(44997, "包裹{0}关联的打包单数据异常，请刷新后重试");
    /**
     * 仓库类型枚举越界
     */
    ErrorCodeModel WMS_WAREHOUSE_TYPE_INVALID = new ErrorCodeModel(44998, "仓库{0}类型非法，请联系管理员核查仓库档案");

    /**
     * 历史补修被标记关闭，但原任务和审计尚无可信收尾证明。
     */
    ErrorCodeModel WMS_REPAIR_CLOSURE_UNPROVEN = new ErrorCodeModel(44899, "历史补修任务{0}缺少有效收尾证明，请先核对旧轮后再提交");

    @Override
    void empty();
}
