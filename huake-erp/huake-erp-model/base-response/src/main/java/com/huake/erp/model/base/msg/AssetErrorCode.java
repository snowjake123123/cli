package com.huake.erp.model.base.msg;

import com.huake.erp.model.base.response.ErrorCodeModel;

/**
 * 行政资产管理错误码 94000-94189
 *
 * 新增错误码时，以数字错误码为 key，同步配置中英文文案：
 * 中文：huake-erp-starter/src/main/resources/i18n/error-code/asset.properties
 * 英文：huake-erp-starter/src/main/resources/i18n/error-code/asset_en.properties
 *
 * @author heyangyang
 * @since 2026-10-14
 */
public interface AssetErrorCode extends BaseErrorCode {

    /***********************公共:94000-94009**********************/
    ErrorCodeModel ASSET_SELECT_RECORD = new ErrorCodeModel(94000, "请选择要操作的记录");
    ErrorCodeModel ASSET_RECORD_NOT_EXIST = new ErrorCodeModel(94001, "记录不存在或已被删除");
    ErrorCodeModel ASSET_ONLY_ONE_RECORD = new ErrorCodeModel(94002, "每次仅支持选择一条记录");
    ErrorCodeModel ASSET_DATA_AUTH_FAILED = new ErrorCodeModel(94003, "存在无权操作的数据，操作已终止");
    ErrorCodeModel ASSET_CATEGORY_NOT_AUTH = new ErrorCodeModel(94004, "当前账号无可见的资产分类，请联系管理员配置分类授权");
    ErrorCodeModel ASSET_PARENT_NOT_CHOOSE_SELF = new ErrorCodeModel(94005, "上级不能选择自己或自己的下级");
    /**
     * 明细行分类与档案挂载分类不一致时的兜底提示（占位符：行号）
     */
    ErrorCodeModel ASSET_DETAIL_CATEGORY_MISMATCH = new ErrorCodeModel(94006, "第{0}行：所选资产分类与该资产不匹配，请重新选择");

    /***********************资产分类:94010-94019**********************/
    ErrorCodeModel ASSET_CATEGORY_ID_NOT_NULL = new ErrorCodeModel(94010, "资产分类ID不能为空");
    ErrorCodeModel ASSET_CATEGORY_NAME_NOT_NULL = new ErrorCodeModel(94011, "资产分类名称不能为空");
    ErrorCodeModel ASSET_CATEGORY_NAME_REPEAT = new ErrorCodeModel(94012, "同级下已存在同名资产分类");
    ErrorCodeModel ASSET_CATEGORY_LEVEL_OVER_LIMIT = new ErrorCodeModel(94013, "资产分类最多支持三级");
    ErrorCodeModel ASSET_CATEGORY_CHILD_EXISTS = new ErrorCodeModel(94014, "存在下级分类，请先删除下级分类");
    ErrorCodeModel ASSET_CATEGORY_REFERENCED = new ErrorCodeModel(94015, "存在{0}条资产数据引用该分类，不能删除，请改用禁用");
    // 94016 已作废（原「停用下级二次确认」提示码，二次确认改由前端弹窗后不再需要），留空勿复用
    ErrorCodeModel ASSET_CATEGORY_PARENT_DISABLED = new ErrorCodeModel(94017, "上级分类「{0}」（编码 {1}）已停用，启用中的分类不能挂在其下级，请先启用该上级，或把当前分类改挂到启用中的分类下");
    ErrorCodeModel ASSET_CATEGORY_INIT_FORBIDDEN = new ErrorCodeModel(94018,
            "「未分组」为系统初始化分类，固定为一级分类，不允许修改、删除、停用，也不能作为上级或挂到其他分类下");
    ErrorCodeModel ASSET_CATEGORY_SORT_NAME_REPEAT = new ErrorCodeModel(94019, "排序后同一层级存在同名分类，操作未执行");

    /***********************标准规格物品:94020-94029**********************/
    ErrorCodeModel ASSET_STANDARD_ID_NOT_NULL = new ErrorCodeModel(94020, "标准规格物品ID不能为空");
    ErrorCodeModel ASSET_STANDARD_NAME_NOT_NULL = new ErrorCodeModel(94021, "规格名称不能为空");
    ErrorCodeModel ASSET_STANDARD_CATEGORY_NOT_NULL = new ErrorCodeModel(94022, "请至少选择一个资产分类");
    ErrorCodeModel ASSET_STANDARD_NAME_REPEAT = new ErrorCodeModel(94023, "已存在同名标准规格物品");
    ErrorCodeModel ASSET_STANDARD_REFERENCED = new ErrorCodeModel(94024, "存在{0}条资产档案引用该规格，不能删除，请改用禁用");

    /***********************资产档案:94030-94039**********************/
    ErrorCodeModel ASSET_INFO_ID_NOT_NULL = new ErrorCodeModel(94030, "资产档案ID不能为空");
    ErrorCodeModel ASSET_INFO_NAME_NOT_NULL = new ErrorCodeModel(94031, "资产名称不能为空");
    ErrorCodeModel ASSET_INFO_SUBMIT_REQUIRED = new ErrorCodeModel(94032, "提交失败，必填项未填写：{0}");
    ErrorCodeModel ASSET_INFO_DATE_RANGE_INVALID = new ErrorCodeModel(94033, "购置日期不能晚于入库日期");
    ErrorCodeModel ASSET_INFO_STOCK_QTY_INVALID = new ErrorCodeModel(94034, "库存数量必须大于0");
    ErrorCodeModel ASSET_INFO_REFERENCED = new ErrorCodeModel(94035, "资产档案已被单据引用，不能删除（单号：{0}）");
    ErrorCodeModel ASSET_INFO_FILE_TYPE_INVALID = new ErrorCodeModel(94036, "资产档案附件类型不合法，仅支持资产图片与档案采购合同");
    ErrorCodeModel ASSET_INFO_CATEGORY_NOT_NULL = new ErrorCodeModel(94037, "请至少选择一个资产分类");
    ErrorCodeModel ASSET_INFO_STATUS_CANNOT_DELETE = new ErrorCodeModel(94038, "仅在库、已处置状态的资产档案可删除");

    /***********************资产档案导入:94040-94049**********************/
    ErrorCodeModel ASSET_IMPORT_FILE_EMPTY = new ErrorCodeModel(94040, "请选择要导入的文件");
    ErrorCodeModel ASSET_IMPORT_ROW_REQUIRED = new ErrorCodeModel(94041, "第{0}行：{1}不能为空");
    ErrorCodeModel ASSET_IMPORT_MATCH_FAILED = new ErrorCodeModel(94042, "第{0}行：{1}「{2}」未匹配到系统数据，请核对后重新导入");
    ErrorCodeModel ASSET_IMPORT_MAINTAIN_CYCLE_INVALID = new ErrorCodeModel(94043, "第{0}行：保养周期仅支持每季度、每半年、每年、无需保养");
    ErrorCodeModel ASSET_IMPORT_BILL_CODE_REPEAT = new ErrorCodeModel(94044, "第{0}行：{1}「{2}」已存在，请勿重复导入");
    ErrorCodeModel ASSET_IMPORT_VALUE_INVALID = new ErrorCodeModel(94045, "第{0}行：{1}「{2}」格式无法识别，请核对后重新导入");
    ErrorCodeModel ASSET_IMPORT_NET_VALUE_MISMATCH = new ErrorCodeModel(94046, "第{0}行：净值与原值-折旧不一致");
    ErrorCodeModel ASSET_IMPORT_DATE_ORDER_INVALID = new ErrorCodeModel(94047, "第{0}行：日期先后关系不成立（出厂日期≤购置日期≤入库日期）");
    ErrorCodeModel ASSET_IMPORT_RESIDUAL_EXCEED = new ErrorCodeModel(94048, "第{0}行：残值不能大于原值");
    ErrorCodeModel ASSET_IMPORT_BLOCKED_BY_ROW_ERRORS = new ErrorCodeModel(94049, "存在校验不通过的行，本次导入全部未入库，请修正后重新上传");

    /***********************资产采购单:94050-94069**********************/
    ErrorCodeModel ASSET_PURCHASE_ID_NOT_NULL = new ErrorCodeModel(94050, "资产采购单ID不能为空");
    ErrorCodeModel ASSET_PURCHASE_STATUS_CANNOT_EDIT = new ErrorCodeModel(94051, "单据当前状态不允许编辑（仅未提交、审核驳回、审批拒绝可编辑；审批中请先取消提交）");
    ErrorCodeModel ASSET_PURCHASE_STATUS_CANNOT_DELETE = new ErrorCodeModel(94052, "仅未提交、审核驳回状态的资产采购单可删除");
    ErrorCodeModel ASSET_PURCHASE_DETAIL_EMPTY = new ErrorCodeModel(94053, "请至少添加一行采购明细");
    ErrorCodeModel ASSET_PURCHASE_ROW_REQUIRED = new ErrorCodeModel(94054, "第{0}行：{1}不能为空");
    ErrorCodeModel ASSET_PURCHASE_ROW_NUM_INVALID = new ErrorCodeModel(94055, "第{0}行：采购数量必须大于0");
    ErrorCodeModel ASSET_PURCHASE_APPROVAL_NOT_DEPLOYED = new ErrorCodeModel(94056, "该单据未部署审批流，请先在流程设置中配置");
    ErrorCodeModel ASSET_PURCHASE_CANCEL_ONLY_APPROVING = new ErrorCodeModel(94057, "仅审批中的资产采购单可取消提交");
    ErrorCodeModel ASSET_PURCHASE_REVOKE_DOWNSTREAM_SUBMITTED = new ErrorCodeModel(94058, "下游资产入库单已提交审批，不能撤回");
    ErrorCodeModel ASSET_PURCHASE_REVOKE_ASSET_CREATED = new ErrorCodeModel(94059, "下游资产入库单已生成资产档案，不能撤回");
    ErrorCodeModel ASSET_PURCHASE_ENTRY_FINISHED = new ErrorCodeModel(94060, "采购单已全部入库，无需重复入库");
    // 94061 已作废（原「编码已存在」码，改走编码规则框架的 90021），留空勿复用
    ErrorCodeModel ASSET_PURCHASE_REVOKE_ONLY_APPROVED = new ErrorCodeModel(94062, "仅审核通过的资产采购单可撤回");
    /**
     * 提交侧头表必填缺失（占位符：列名）。列表提交没有请求体，必填只能按库里的行判，
     * 故这条不走 {@code @NotNull(SubmitGroup)}，由服务端读库后抛
     */
    ErrorCodeModel ASSET_PURCHASE_HEAD_REQUIRED = new ErrorCodeModel(94063, "提交前请完善单据信息：{0}不能为空");

    /***********************资产入库单:94070-94089**********************/
    ErrorCodeModel ASSET_ENTRY_ID_NOT_NULL = new ErrorCodeModel(94070, "资产入库单ID不能为空");
    ErrorCodeModel ASSET_ENTRY_STATUS_CANNOT_EDIT = new ErrorCodeModel(94071, "单据当前状态不允许编辑（仅未提交、审核驳回、审批拒绝可编辑；审批中请先取消提交）");
    ErrorCodeModel ASSET_ENTRY_STATUS_CANNOT_DELETE = new ErrorCodeModel(94072, "仅未提交、审核驳回状态的资产入库单可删除");
    ErrorCodeModel ASSET_ENTRY_DETAIL_EMPTY = new ErrorCodeModel(94073, "请至少添加一行入库明细");
    ErrorCodeModel ASSET_ENTRY_ROW_QTY_INVALID = new ErrorCodeModel(94074, "第{0}行：入库数量不能小于0");
    ErrorCodeModel ASSET_ENTRY_ROW_QTY_OVER = new ErrorCodeModel(94075, "第{0}行：入库数量不能大于采购未入库数量");
    ErrorCodeModel ASSET_ENTRY_APPROVAL_NOT_DEPLOYED = new ErrorCodeModel(94079, "该单据未部署审批流，请先在流程设置中配置");
    ErrorCodeModel ASSET_ENTRY_CANCEL_ONLY_APPROVING = new ErrorCodeModel(94080, "仅审批中的资产入库单可取消提交");
    ErrorCodeModel ASSET_ENTRY_SOURCE_NOT_SELECTED = new ErrorCodeModel(94081, "请选择要关联的资产采购单");
    ErrorCodeModel ASSET_ENTRY_SOURCE_NOT_APPROVED = new ErrorCodeModel(94083, "关联的资产采购单不是审核通过状态，不能入库");
    ErrorCodeModel ASSET_ENTRY_ROW_PURCHASE_DETAIL_REQUIRED = new ErrorCodeModel(94084, "第{0}行：请选择对应的采购明细行");
    /**
     * 提交侧明细行必填缺失（占位符：行号、列名），与采购单 94054 同文案形态
     */
    ErrorCodeModel ASSET_ENTRY_ROW_REQUIRED = new ErrorCodeModel(94085, "第{0}行：{1}不能为空");
    /**
     * 提交侧头表必填缺失（占位符：列名），与采购单 94063 同文案形态
     */
    ErrorCodeModel ASSET_ENTRY_HEAD_REQUIRED = new ErrorCodeModel(94086, "提交前请完善单据信息：{0}不能为空");
    ErrorCodeModel ASSET_ENTRY_ALL_QTY_ZERO = new ErrorCodeModel(94087, "至少一行入库数量必须大于0");

    /***********************资产分类授权校验:94090-94099**********************/
    ErrorCodeModel ASSET_CATEGORY_VERIFY_SELF_NOT_AUTH = new ErrorCodeModel(94090, "当前账号无权操作所选资产分类");
    ErrorCodeModel ASSET_CATEGORY_VERIFY_DEPT_FAIL = new ErrorCodeModel(94091, "授权部门超出上级分类的授权范围，请先调整上级分类授权");
    ErrorCodeModel ASSET_CATEGORY_VERIFY_USER_FAIL = new ErrorCodeModel(94092, "授权人员超出上级分类的授权范围，请先调整上级分类授权");
    ErrorCodeModel ASSET_CATEGORY_DESCENDANT_INVISIBLE = new ErrorCodeModel(94093, "以下下级分类对当前授权人员不可见：{0}");

    /***********************资产领用单:94100-94119**********************/
    ErrorCodeModel ASSET_RECEIVE_ID_NOT_NULL = new ErrorCodeModel(94100, "资产领用单ID不能为空");
    ErrorCodeModel ASSET_RECEIVE_STATUS_CANNOT_EDIT = new ErrorCodeModel(94101, "单据当前状态不允许编辑（仅未提交、审核驳回、审批拒绝可编辑；审批中请先取消提交）");
    ErrorCodeModel ASSET_RECEIVE_STATUS_CANNOT_DELETE = new ErrorCodeModel(94102, "仅未提交、审核驳回状态的资产领用单可删除");
    ErrorCodeModel ASSET_RECEIVE_DETAIL_EMPTY = new ErrorCodeModel(94103, "请至少添加一行领用明细");
    ErrorCodeModel ASSET_RECEIVE_ROW_REQUIRED = new ErrorCodeModel(94104, "第{0}行：{1}不能为空");
    ErrorCodeModel ASSET_RECEIVE_ASSET_REPEAT = new ErrorCodeModel(94105, "同一张领用单内资产不能重复领用");
    /**
     * 审批通过后回写资产档案失败：档案状态已被其他单据改变，整单回滚
     */
    ErrorCodeModel ASSET_RECEIVE_ASSET_STATUS_CHANGED = new ErrorCodeModel(94106, "资产状态已变更，领用回写失败，请刷新后重试");
    ErrorCodeModel ASSET_RECEIVE_HEAD_REQUIRED = new ErrorCodeModel(94107, "提交前请完善单据信息：{0}不能为空");
    ErrorCodeModel ASSET_RECEIVE_APPROVAL_NOT_DEPLOYED = new ErrorCodeModel(94108, "该单据未部署审批流，请先在流程设置中配置");
    ErrorCodeModel ASSET_RECEIVE_CANCEL_ONLY_APPROVING = new ErrorCodeModel(94109, "仅审批中的资产领用单可取消提交");
    ErrorCodeModel ASSET_RECEIVE_ROW_NUM_INVALID = new ErrorCodeModel(94110, "第{0}行：领用数量必须为1");
    ErrorCodeModel ASSET_RECEIVE_ASSET_NOT_IN_STOCK = new ErrorCodeModel(94111, "存在不是「在库」状态的资产，不能发起领用");
    ErrorCodeModel ASSET_RECEIVE_EXPECT_DATE_INVALID = new ErrorCodeModel(94112, "预计归还日期不能早于领用日期");

    /***********************资产归还单:94120-94139**********************/
    ErrorCodeModel ASSET_RETURN_ID_NOT_NULL = new ErrorCodeModel(94120, "资产归还单ID不能为空");
    ErrorCodeModel ASSET_RETURN_STATUS_CANNOT_EDIT = new ErrorCodeModel(94121, "单据当前状态不允许编辑（仅未提交、审核驳回、审批拒绝可编辑；审批中请先取消提交）");
    ErrorCodeModel ASSET_RETURN_STATUS_CANNOT_DELETE = new ErrorCodeModel(94122, "仅未提交、审核驳回状态的资产归还单可删除");
    ErrorCodeModel ASSET_RETURN_DETAIL_EMPTY = new ErrorCodeModel(94123, "请至少添加一行归还明细");
    ErrorCodeModel ASSET_RETURN_ROW_REQUIRED = new ErrorCodeModel(94124, "第{0}行：{1}不能为空");
    ErrorCodeModel ASSET_RETURN_ASSET_REPEAT = new ErrorCodeModel(94125, "同一张归还单内资产不能重复归还");
    /**
     * 审批通过后回写资产档案失败：档案状态已被其他单据改变，整单回滚
     */
    ErrorCodeModel ASSET_RETURN_ASSET_STATUS_CHANGED = new ErrorCodeModel(94126, "资产状态已变更，归还回写失败，请刷新后重试");
    ErrorCodeModel ASSET_RETURN_HEAD_REQUIRED = new ErrorCodeModel(94127, "提交前请完善单据信息：{0}不能为空");
    ErrorCodeModel ASSET_RETURN_APPROVAL_NOT_DEPLOYED = new ErrorCodeModel(94128, "该单据未部署审批流，请先在流程设置中配置");
    ErrorCodeModel ASSET_RETURN_CANCEL_ONLY_APPROVING = new ErrorCodeModel(94129, "仅审批中的资产归还单可取消提交");
    ErrorCodeModel ASSET_RETURN_ROW_NUM_INVALID = new ErrorCodeModel(94130, "第{0}行：归还数量必须为1");
    ErrorCodeModel ASSET_RETURN_SOURCE_NOT_APPROVED = new ErrorCodeModel(94131, "关联的资产领用单不是审核通过状态，不能归还");
    /**
     * 累加领用明细已归还数量失败：并发归还导致超出领用数量
     */
    ErrorCodeModel ASSET_RETURN_NUM_OVER = new ErrorCodeModel(94132, "归还数量不能大于关联领用单的未归还数量");
    ErrorCodeModel ASSET_RETURN_ASSET_NOT_IN_SOURCE = new ErrorCodeModel(94133, "第{0}行：资产不在关联领用单的未归还明细中");
    ErrorCodeModel ASSET_RETURN_ASSET_NOT_IN_USE = new ErrorCodeModel(94134, "存在不是「在用」状态的资产，不能发起归还");

    /***********************资产处置单:94140-94160**********************/
    ErrorCodeModel ASSET_DISPOSE_ID_NOT_NULL = new ErrorCodeModel(94140, "资产处置单ID不能为空");
    ErrorCodeModel ASSET_DISPOSE_STATUS_CANNOT_EDIT = new ErrorCodeModel(94141, "单据当前状态不允许编辑（仅未提交、审核驳回、审批拒绝可编辑；审批中请先取消提交）");
    ErrorCodeModel ASSET_DISPOSE_STATUS_CANNOT_DELETE = new ErrorCodeModel(94142, "仅未提交、审核驳回状态的资产处置单可删除");
    ErrorCodeModel ASSET_DISPOSE_DETAIL_EMPTY = new ErrorCodeModel(94143, "请至少添加一行处置明细");
    ErrorCodeModel ASSET_DISPOSE_ROW_REQUIRED = new ErrorCodeModel(94144, "第{0}行：{1}不能为空");
    ErrorCodeModel ASSET_DISPOSE_ASSET_REPEAT = new ErrorCodeModel(94145, "同一张处置单内资产不能重复处置");
    /**
     * 审批通过后回写资产档案失败：档案状态已被其他单据改变，整单回滚
     */
    ErrorCodeModel ASSET_DISPOSE_ASSET_STATUS_CHANGED = new ErrorCodeModel(94146, "资产状态已变更，处置回写失败，请刷新后重试");
    ErrorCodeModel ASSET_DISPOSE_HEAD_REQUIRED = new ErrorCodeModel(94147, "提交前请完善单据信息：{0}不能为空");
    ErrorCodeModel ASSET_DISPOSE_APPROVAL_NOT_DEPLOYED = new ErrorCodeModel(94148, "该单据未部署审批流，请先在流程设置中配置");
    ErrorCodeModel ASSET_DISPOSE_CANCEL_ONLY_APPROVING = new ErrorCodeModel(94149, "仅审批中的资产处置单可取消提交");
    ErrorCodeModel ASSET_DISPOSE_METHOD_NOT_NULL = new ErrorCodeModel(94150, "请选择处置方式");
    ErrorCodeModel ASSET_DISPOSE_REASON_NOT_NULL = new ErrorCodeModel(94151, "请选择处置原因");
    ErrorCodeModel ASSET_DISPOSE_AMOUNT_INVALID = new ErrorCodeModel(94152, "第{0}行：处置金额不能小于0");
    ErrorCodeModel ASSET_DISPOSE_ONLY_APPROVED_GENERATE = new ErrorCodeModel(94153, "仅审核通过的资产处置单可生成其他收款单");
    ErrorCodeModel ASSET_DISPOSE_NO_RECEIVABLE_AMOUNT = new ErrorCodeModel(94154, "所选处置单已收金额等于处置金额，无可收金额");
    ErrorCodeModel ASSET_DISPOSE_ASSET_NOT_IN_STOCK = new ErrorCodeModel(94155, "存在不是「在库」状态的资产，不能发起处置");
    /**
     * 其他收款单审批通过后回写处置单已收金额失败
     */
    ErrorCodeModel ASSET_DISPOSE_RECEIPT_WRITEBACK_FAILED = new ErrorCodeModel(94156, "处置单收款信息回写失败，请联系管理员");
    /**
     * 同一处置单同时只允许存在一张未完成的其他收款单：草稿金额还没回写，再生成或再提交一张会重复收款
     */
    ErrorCodeModel ASSET_DISPOSE_RECEIPT_OPEN_EXISTS = new ErrorCodeModel(94157, "已存在未完成其他收款单！");
    /**
     * 基础资料里没有启用的内置人民币，收款单的本位币金额换算不出来
     */
    ErrorCodeModel ASSET_DISPOSE_RECEIPT_CURRENCY_MISSING = new ErrorCodeModel(94158, "基础资料缺少启用的内置人民币币别，无法生成其他收款单");
    /**
     * 收款单提交时的金额闸门：本次收款金额大于处置单的「处置金额 - 已收金额」
     */
    ErrorCodeModel ASSET_DISPOSE_RECEIPT_AMOUNT_OVER = new ErrorCodeModel(94159, "收款金额大于关联资产处置单的剩余未收款金额！");
    /**
     * 同一处置单的收款操作（生成、提交）串行化的分布式锁等满了还没拿到：有人在操作，与「已存在未完成收款单」不是一回事
     */
    ErrorCodeModel ASSET_DISPOSE_RECEIPT_BUSY = new ErrorCodeModel(94160, "该处置单正在处理收款，请稍后重试！");

    /***********************资产分类停用校验:94161-94169**********************/
    /**
     * 停用分类的引用闸门（占位符：引用条数），统计范围为被停用分类本级及其全部下级
     */
    ErrorCodeModel ASSET_CATEGORY_DISABLE_REFERENCED = new ErrorCodeModel(94161,
            "该分类或其下级分类已被{0}条资产业务单据引用，不能禁用，请先处理相关单据");

    /***********************资产档案导入补充:94170-94179**********************/
    /**
     * 文件内多行手填了同一编号（占位符：全部涉及行号串，如 1,2,3），与库内已存在 94044 区分
     */
    ErrorCodeModel ASSET_IMPORT_BILL_CODE_FILE_REPEAT = new ErrorCodeModel(94170, "第{0}行中的编码重复了");

    /**
     * 导入备注超过最大长度（占位符：Excel 行号）
     */
    ErrorCodeModel ASSET_IMPORT_REMARK_TOO_LONG = new ErrorCodeModel(94171, "第{0}行：备注超过最大长度，该行无法导入");

    /***********************资产档案财务校验补充:94180-94189**********************/
    /**
     * 手工新增/编辑档案的净值勾稽（净值由前端算好传入，服务端只校不算），与导入 94046 同口径但没有行号
     */
    ErrorCodeModel ASSET_INFO_NET_VALUE_MISMATCH = new ErrorCodeModel(94180, "净值与原值-折旧不一致（误差不能超过0.01）");
    ErrorCodeModel ASSET_INFO_RESIDUAL_EXCEED = new ErrorCodeModel(94181, "残值不能大于原值");

}
