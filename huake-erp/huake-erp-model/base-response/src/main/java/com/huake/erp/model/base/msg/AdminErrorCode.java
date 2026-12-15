package com.huake.erp.model.base.msg;


import com.huake.erp.model.base.response.ErrorCodeModel;

/**
 * 系统设置错误码 10000-19999
 *
 * 新增错误码时，以数字错误码为 key，同步配置中英文文案：
 * 中文：huake-erp-starter/src/main/resources/i18n/error-code/admin.properties
 * 英文：huake-erp-starter/src/main/resources/i18n/error-code/admin_en.properties
 *
 * @author xiaokang
 * @since 2022-12-06
 */
public interface AdminErrorCode extends BaseErrorCode {

    /***********************dept:10000-10499**********************/
    ErrorCodeModel DEPT_NAME_EXIST = new ErrorCodeModel(10100, "部门名称已存在");
    ErrorCodeModel DEPT_NOT_EXIST = new ErrorCodeModel(10101, "部门信息不存在");
    ErrorCodeModel DEPT_ID_INVALID = new ErrorCodeModel(10102, "不能将自己设为自己的父部门");
    ErrorCodeModel DEPT_CONTAIN_ENABLE_STATUS = new ErrorCodeModel(10103, "子部门中存在启用的部门,不能禁用");
    ErrorCodeModel DEPT_CONTAIN_USER = new ErrorCodeModel(10104, "该部门下存在有用户,不能删除该部门");
    ErrorCodeModel DEPT_DELETE_ROOT = new ErrorCodeModel(10105, "部门根节点不能删除");
    ErrorCodeModel DEPT_EXISTS_CHILD = new ErrorCodeModel(10106, "存在子部门,不能删除");
    ErrorCodeModel DEPT_QUOTE_SALES_QUOTATION = new ErrorCodeModel(10107, "部门被销售部门引用,不能删除");
    ErrorCodeModel DEPT_QUOTE_EXPORT_ORDER = new ErrorCodeModel(10108, "部门被出口订单引用,不能删除");
    ErrorCodeModel DEPT_QUOTE_DOMESTIC_SALES_ORDERS = new ErrorCodeModel(10109, "部门被内销订单引用,不能删除");
    ErrorCodeModel DEPT_QUOTE_PRODUCTION_RETURN_ORDER = new ErrorCodeModel(10110, "部门被生产退货单引用,不能删除");
    ErrorCodeModel DEPT_QUOTE_REIMBURSEMENT = new ErrorCodeModel(10111, "部门被报销单引用,不能删除");
    ErrorCodeModel DEPT_QUOTE_LOAN_BILL = new ErrorCodeModel(10112, "部门被借款单引用,不能删除");
    ErrorCodeModel DEPT_QUOTE_REPAYMENT_ORDER = new ErrorCodeModel(10113, "部门被还款单引用,不能删除");
    ErrorCodeModel DEPT_QUOTE_PAYMENT_APPLICATION_FORM = new ErrorCodeModel(10114, "部门被付款申请单引用,不能删除");
    ErrorCodeModel DEPT_QUOTE_REFUND_REQUEST_FORM = new ErrorCodeModel(10115, "部门被退款申请单引用,不能删除");
    ErrorCodeModel DEPT_QUOTE_INVOICING_APPLICATION = new ErrorCodeModel(10116, "部门被开票申请单引用,不能删除");
    ErrorCodeModel DEPT_QUOTE_HUMAN_RESOURCES = new ErrorCodeModel(10117, "部门被人力资源引用,不能删除");
    ErrorCodeModel DEPT_QUOTE_PAYMENT_ORDER = new ErrorCodeModel(10118, "部门被付款单引用,不能删除");
    ErrorCodeModel DEPT_QUOTE_OTHER_PAYMENT_DOCUMENT = new ErrorCodeModel(10119, "部门被其他收付款单引用,不能删除");
    ErrorCodeModel DEPT_CANNOT_MAKE_CHILD_PARENT = new ErrorCodeModel(10120, "不能将子级部门设为自己的父级部门");
    ErrorCodeModel DEPT_DELETE_NOT_SORT = new ErrorCodeModel(10121, "存在被删除的部门,请刷新后再排序");
    ErrorCodeModel DEPT_ALL_NOT_EXIST = new ErrorCodeModel(10122, "存在未知的部门,请刷新页面重试");
    ErrorCodeModel DEPT_DUPLICATE_NAME_NOT_SORT = new ErrorCodeModel(10123, "操作失败,%s下已存在相同名称的部门,不允许排序");
    ErrorCodeModel POST_CONTAIN_ENABLE_STATUS = new ErrorCodeModel(10124, "部门下存在启用的岗位，不能禁用");
    ErrorCodeModel USER_CONTAIN_ENABLE_STATUS = new ErrorCodeModel(10125, "部门下存在启用的用户，不能禁用");
    ErrorCodeModel ROLE_CONTAIN_ENABLE_STATUS = new ErrorCodeModel(10126, "部门下存在启用的角色，不能禁用");
    ErrorCodeModel POST_QUOTE_USER = new ErrorCodeModel(10494, "岗位下存在启用的用户，不能禁用");
    ErrorCodeModel ROLE_QUOTE_USER = new ErrorCodeModel(10495, "角色下存在启用的用户，不能禁用");
    ErrorCodeModel USER_NOT_COMPLETE = new ErrorCodeModel(10496, "请完善用户信息");
    ErrorCodeModel DEPT_NOT_COMPLETE = new ErrorCodeModel(10497, "请完善部门信息");
    ErrorCodeModel POST_NOT_COMPLETE = new ErrorCodeModel(10498, "请完善岗位信息");
    ErrorCodeModel ROLE_NOT_COMPLETE = new ErrorCodeModel(10499, "请完善角色信息");


    /***********************org:10500-10999**********************/
    ErrorCodeModel ORG_NAME_EXIST = new ErrorCodeModel(10500, "组织名称已存在");
    ErrorCodeModel ORG_HAS_DEPT = new ErrorCodeModel(10501, "该组织已关联部门,不能删除");
    ErrorCodeModel ORG_HAS_USER = new ErrorCodeModel(10502, "该组织已关联用户,不能删除");

    /***********************post:11000-11499**********************/
    ErrorCodeModel POST_NAME_EXIST = new ErrorCodeModel(11000, "岗位名称已存在");
    ErrorCodeModel POST_ID_INVALID = new ErrorCodeModel(11001, "父岗位id不能和当前岗位id一致");


    /***********************role:11500-11999**********************/
    ErrorCodeModel ROLE_NAME_EXIST = new ErrorCodeModel(11500, "当前组织下已有此角色");
    ErrorCodeModel ROLE_NOT_EXIST = new ErrorCodeModel(11501, "角色信息不存在");
    ErrorCodeModel ROLE_SUPPER_ADMIN_FORBID_UPDATE = new ErrorCodeModel(11502, "租户管理员或总经理角色不允许修改");
    ErrorCodeModel ROLE_SUPPER_ADMIN_FORBID_DEL = new ErrorCodeModel(11503, "租户管理员或总经理角色不允许删除");
    ErrorCodeModel ROLE_SUPPER_ADMIN_FORBID_DISABLE = new ErrorCodeModel(11504, "租户管理员或总经理角色不允许禁用");
    ErrorCodeModel ROLE_SUPPER_ADMIN_FORBID_RELATE_USER = new ErrorCodeModel(11505, "租户管理员角色不允许关联用户");
    ErrorCodeModel GENERAL_MANAGER_FORBID_RELATE_USER = new ErrorCodeModel(11506, "总经理角色只允许关联一个用户");
    ErrorCodeModel ROLE_SUPPER_ADMIN_FORBID_AUTH = new ErrorCodeModel(11507, "租户管理员或总经理角色不允许分配权限");
    ErrorCodeModel ROLE_SUPPER_ADMIN_FORBID_RELATE_BUILD_ROLE = new ErrorCodeModel(11508, "租户管理员或总经理角色不允许关联内置角色");
    ErrorCodeModel ROLE_ALL_NOT_EXIST = new ErrorCodeModel(11509, "存在未知的角色,请刷新页面重试");

    ErrorCodeModel MENU_NOT_EXIST = new ErrorCodeModel(11510, "菜单信息不存在");
    ErrorCodeModel HAVE_ROLE_BEEN_DELETED_REFRESH_TRY_AGAIN = new ErrorCodeModel(11511, "存在角色被删除，请刷新页面重试");
    ErrorCodeModel ROLES_CANNOT_BE_ASSIGNED_TO_TENANT_ADMIN = new ErrorCodeModel(11512, "不能为租户管理员分配角色");
    ErrorCodeModel COMPANY_HAS_ALREADY_EXIST_GENERAL_MANAGER = new ErrorCodeModel(11513, "公司【{0}】已设置总经理用户，不可再设置");
    ErrorCodeModel ROLE_HAS_ASSOCIATED_USERS_CANNOT_BE_DELETED = new ErrorCodeModel(11514, "所选角色存在关联用户，不能删除");
    ErrorCodeModel USER_NO_ROLE_ON_ORG_CONNOT_OPERATE = new ErrorCodeModel(11515, "用户[{0}]在当前组织无其他关联角色，不可操作!");
    ErrorCodeModel BUILT_IN_ROLE_DOES_NOT_EXIST_SO_REPLICATION_FAILS = new ErrorCodeModel(11516, "内置角色不存在 复制失败");
    ErrorCodeModel TARGET_ROLE_DOES_NOT_EXIST = new ErrorCodeModel(11517, "目标角色不存在");
    ErrorCodeModel ROLE_CODE_DOES_NOT_EXIST = new ErrorCodeModel(11518, "角色编码不存在");
    ErrorCodeModel ORGANIZATION_OR_PRESET_ROLE_IS_EMPTY = new ErrorCodeModel(11519, "组织或者预置角色为空");
    ErrorCodeModel DEFAULT_ORGANIZATION_NOT_EXIST = new ErrorCodeModel(11520, "默认组织不存在");
    ErrorCodeModel DEFAULT_TRIAL_ROLE_CODE_DOES_NOT_EXIST = new ErrorCodeModel(11521, "默认试用角色编码不存在");
    ErrorCodeModel NO_ASSOCIATED_DOCUMENTS_ON_CURRENT_PAGE = new ErrorCodeModel(11522, "当前页面没有所属单据，请联系管理员");
    ErrorCodeModel DUPLICATE_PLAN_CODE_EXISTS = new ErrorCodeModel(11523, "存在相同的方案代码");


    /***********************brand**:12500-12999********************/
    ErrorCodeModel REVIEW_CYCLE_INVALID = new ErrorCodeModel(12500, "您选择的复审周期不在范围内");
    ErrorCodeModel BRAND_NOT_EXIST = new ErrorCodeModel(12501, "品牌信息不存在");
    ErrorCodeModel BRAND_EXIST = new ErrorCodeModel(12502, "品牌信息已存在");
    ErrorCodeModel E12503 = new ErrorCodeModel(12503, "获取品牌签名信息失败");

    /***********************org:13000-13499**********************/
    ErrorCodeModel ORG_ADDRESSEE_NOT_EXIST = new ErrorCodeModel(13000, "公司地址不存在");

    /***********************orderClause:13500-13999**********************/
    ErrorCodeModel ORDER_CLAUSE_NOT_EXIST = new ErrorCodeModel(13500, "订单条款信息不存在");
    ErrorCodeModel ORDER_CLAUSE_EXIST = new ErrorCodeModel(13501, "订单条款信息已存在");

    /***********************meteringUnit:14000-14499**********************/
    ErrorCodeModel METERING_UNIT_NOT_EXIST = new ErrorCodeModel(14000, "计量单位信息不存在");
    ErrorCodeModel METERING_UNIT_EXIST = new ErrorCodeModel(14001, "计量单位信息已存在");

    /***********************auxiliary or basedata:14500-14999**********************/
    ErrorCodeModel REPETITION = new ErrorCodeModel(14501, "资料不能重复添加");
    ErrorCodeModel NOT_EXIST = new ErrorCodeModel(14502, "信息不存在");
    ErrorCodeModel CONFIRM_AND_BUSINESS_LICENSE_CONNT_EDIT = new ErrorCodeModel(14504, "营业执照和账户确认书不可修改");
    ErrorCodeModel CONFIRM_AND_BUSINESS_LICENSE_CONNT_DEL = new ErrorCodeModel(14505, "营业执照和账户确认书不可删除");

    ErrorCodeModel PRODUCT_NAME_EXIST = new ErrorCodeModel(14506, "产品名称已存在");
    ErrorCodeModel PRODUCT_ATTRIBUTE_EXIST = new ErrorCodeModel(14507, "产品型号对应规格已存在");

    ErrorCodeModel WAREHOUSE_POSITION_NOT_EXISTS = new ErrorCodeModel(15500, "仓位信息不存在");
    ErrorCodeModel WAREHOUSE_NOT_EXISTS = new ErrorCodeModel(15501, "仓库信息已不存在,请刷新页面重试");
    ErrorCodeModel WAREHOUSE_POSITION_MANAGEMENT_ERROR = new ErrorCodeModel(15502, "没有启用仓位管理,不能添加区域或仓位信息");
    ErrorCodeModel WAREHOUSE_AREA_EXISTS = new ErrorCodeModel(15503, "删除的仓库中已有区域信息,不能被删除");
    ErrorCodeModel WAREHOUSE_AREA_NOT_EXISTS = new ErrorCodeModel(15504, "区域信息不存在");
    ErrorCodeModel WAREHOUSE_SHELF_NOT_EXISTS = new ErrorCodeModel(15505, "货架信息不存在");
    ErrorCodeModel WAREHOUSE_SHELF_CONFIG_ERROR = new ErrorCodeModel(15506, "货架层数或仓位个数填写有误,请检查");
    ErrorCodeModel WAREHOUSE_NAME_EXIST = new ErrorCodeModel(15507, "仓库名重复!");
    ErrorCodeModel WAREHOUSE_AREA_CODE_REPEAT = new ErrorCodeModel(15508, "区域编码有重复,请检查");
    ErrorCodeModel WAREHOUSE_SHELF_CODE_REPEAT = new ErrorCodeModel(15509, "货架编码有重复,请检查");
    ErrorCodeModel WAREHOUSE_POSITION_INSERT_ERROR = new ErrorCodeModel(15510, "批量新增仓位失败!");
    ErrorCodeModel WAREHOUSE_WAREHOUSE_RECEIPT_QUOTE = new ErrorCodeModel(15511, "仓库被入库单据引用,不能删除");
    ErrorCodeModel WAREHOUSE_INVENTORY_BALANCE_QUOTE = new ErrorCodeModel(15514, "仓库中已存放产品,不能删除");
    ErrorCodeModel WAREHOUSE_TYPE_NOT_REMOVE = new ErrorCodeModel(15515, "存在赠品库/次品库,不能被删除");
    ErrorCodeModel WAREHOUSE_EXISTS_NULL_NOT_ENABLE = new ErrorCodeModel(15516, "启用失败,请完善仓库基础字段");
    ErrorCodeModel WAREHOUSE_NAME_CODE_EXIST = new ErrorCodeModel(15517, "仓库名或编码已存在");
    ErrorCodeModel WAREHOUSE_AVAILABLE_PRODUCT_NOT_EDIT_WAREHOUSE_TYPE = new ErrorCodeModel(15518, "修改失败!仓库下存在库存,不允许修改仓位管理");
    ErrorCodeModel WAREHOUSE_POSITION_AVAILABLE_PRODUCT_NOT_EDIT_WAREHOUSE_TYPE = new ErrorCodeModel(15519, "禁用失败!仓位下存在库存,不允许禁用!");
    ErrorCodeModel WAREHOUSE_AREA_EXISTS_PRODUCT = new ErrorCodeModel(15520, "区域下存在仓位有产品未出库,不能删除");
    ErrorCodeModel WAREHOUSE_SHELF_EXISTS_PRODUCT = new ErrorCodeModel(15521, "货架下存在仓位有产品未出库,不能删除");
    ErrorCodeModel WAREHOUSE_AREA_EXISTS_POSITION_RELATED_ORDER = new ErrorCodeModel(15522, "区域下存在仓位关联执行中单据,不能删除");
    ErrorCodeModel WAREHOUSE_SHELF_EXISTS_POSITION_RELATED_ORDER = new ErrorCodeModel(15523, "货架下存在仓位关联执行中单据,不能删除");
    ErrorCodeModel WAREHOUSE_IS_OPERATING = new ErrorCodeModel(15524, "仓库正在操作，不可修改");
    ErrorCodeModel WAREHOUSE_IS_CHECK = new ErrorCodeModel(15525, "仓库正在盘点中，不可修改");
    ErrorCodeModel EXISTS_POSITION_EXISTS_PRODUCT = new ErrorCodeModel(15526, "存在仓位有产品未出库,不能操作");
    ErrorCodeModel EXISTS_POSITION_RELATED_ORDER = new ErrorCodeModel(15527, "存在仓位关联执行中单据,不能操作");

    ErrorCodeModel WAREHOUSE_POSITION_BARCODE_OBJECT_NOT_FOUND = new ErrorCodeModel(15528, "仓库或仓位不存在或无权限");
    ErrorCodeModel WAREHOUSE_POSITION_BARCODE_DUPLICATE = new ErrorCodeModel(15529, "位置条码已存在,不能重复生成");
    ErrorCodeModel WAREHOUSE_POSITION_BARCODE_PRINT_LIST_EMPTY = new ErrorCodeModel(15530, "所选仓库或仓位均无可打印的有效位置条码");
    ErrorCodeModel WAREHOUSE_POSITION_BARCODE_NOT_FOUND = new ErrorCodeModel(15531, "位置条码不存在或无权限");
    ErrorCodeModel WAREHOUSE_POSITION_BARCODE_NOT_POSITION = new ErrorCodeModel(15532, "该条码为仓库条码,请扫描仓位条码");
    ErrorCodeModel WAREHOUSE_POSITION_BARCODE_POSITION_DISABLED = new ErrorCodeModel(15533, "仓位已禁用,条码不可用");
    ErrorCodeModel WAREHOUSE_POSITION_BARCODE_WAREHOUSE_MISMATCH = new ErrorCodeModel(15534, "该仓位不属于当前仓库,请扫描当前仓库的仓位条码");

    ErrorCodeModel CUSTOM_CUSTOMER_CONTACT_NOT_EXIST = new ErrorCodeModel(15000, "联系人信息不存在");

    ErrorCodeModel BANK_ACCOUNT_EXIST = new ErrorCodeModel(15600, "银行账号已存在");
    ErrorCodeModel BANK_ACCOUNT_NOT_EXIST = new ErrorCodeModel(15601, "银行账户不存在");
    ErrorCodeModel BANK_UNION_PAY_NO_EXIST = new ErrorCodeModel(15602, "银行银联号已存在");

    /***********************codeRule:16000-16499**********************/
    ErrorCodeModel CODE_RULE_ALREADY_USED = new ErrorCodeModel(16001, "数据中包含已经使用过的规则,禁止删除！");
    ErrorCodeModel ONLY_ONE_BATCH_NUMBER_RULE_PERMIT = new ErrorCodeModel(16004, "只允许有一个可用的批号规则。");
    ErrorCodeModel POST_IS_ASSOCIATED_WITH_USER = new ErrorCodeModel(16005, "岗位已被用户关联,禁止删除！");

    /***********************codeRule:16500-16999**********************/
    ErrorCodeModel TEMPLATE_SYSTEM_NOT_DELETE = new ErrorCodeModel(16500, "存在系统模板不能删除");
    ErrorCodeModel TEMPLATE_SET_UP_ERROR = new ErrorCodeModel(16501, "请先配置打印模板");

    ErrorCodeModel HS_CODE_EXISTS = new ErrorCodeModel(16601, "海关中文名称+海关编码已存在，请重新录入！");
    ErrorCodeModel HS_CODE_CAN_NOT_DELETE = new ErrorCodeModel(16602, "所选海关编码正在被其他业务单据所引用，不能删除");

    ErrorCodeModel HS_CODE_CAN_NOT_EDIT = new ErrorCodeModel(16603, "所选海关编码已过期，不能修改");

    ErrorCodeModel HS_CODE_NOT_EXIST = new ErrorCodeModel(16604, "海关编码不存在");

    ErrorCodeModel BIZ_CODE_DUPLICATE = new ErrorCodeModel(16666, "单据业务编码重复");
    ErrorCodeModel BIZ_ID_DUPLICATE = new ErrorCodeModel(16667, "单据业务ID主键重复");

    ErrorCodeModel BIZ_FIELD_DUPLICATE = new ErrorCodeModel(16668, "单据业务字段重复");
    ErrorCodeModel MESSAGE_TEMPLATE_NOT_EXIST = new ErrorCodeModel(16669, "消息模板不存在");
    ErrorCodeModel MESSAGE_TEMPLATE_KEY_EXIST = new ErrorCodeModel(16670, "该key[{0}]消息模板已配置");
    ErrorCodeModel ABNORMAL_PARAMETERS_FOR_MESSAGE_PUSH = new ErrorCodeModel(16671, "消息推送参数异常");
    ErrorCodeModel MESSAGE_NOTIFY_ITEM_REQUIRED = new ErrorCodeModel(16672, "该通知为必选，不能关闭");
    ErrorCodeModel MESSAGE_NOTIFY_ITEM_NOT_EXIST = new ErrorCodeModel(16685, "通知配置项不存在");
    ErrorCodeModel XXL_JOB_TASK_INFORMATION_CANNOT_BE_EMPTY = new ErrorCodeModel(16673, "xxl-job任务信息不能为空");
    ErrorCodeModel OPERATION_FREQUENCY_IS_TOO_HIGH = new ErrorCodeModel(16674, "操作频率过快");
    ErrorCodeModel E16675 = new ErrorCodeModel(16675, "修改记录失败，旧数据不存在");
    ErrorCodeModel E16676 = new ErrorCodeModel(16676, "单据编号在保存时会自动生成，无需手动调用");
    ErrorCodeModel E16677 = new ErrorCodeModel(16677, "单据预置编码未设置，请联系管理员");
    ErrorCodeModel E16678 = new ErrorCodeModel(16678, "本单据类型下已存在相同编码规则，请重新设置");
    ErrorCodeModel E16679 = new ErrorCodeModel(16679, "编码规则分段不能为空");
    ErrorCodeModel E16680 = new ErrorCodeModel(16680, "编码规则必须包含流水号或业务熵值中的其中一个");
    ErrorCodeModel E16681 = new ErrorCodeModel(16681, "同一编码规则中时间指纹只能有一个");
    ErrorCodeModel E16682 = new ErrorCodeModel(16682, "同一编码规则中业务熵值规则只能有一个");
    ErrorCodeModel E16683 = new ErrorCodeModel(16683, "同一编码规则中,不可重复选择同级别的日期");
    ErrorCodeModel E16684 = new ErrorCodeModel(16684, "同一编码规则中,不可重复选择同位数同周期的流水号");
    ErrorCodeModel E16686 = new ErrorCodeModel(16686, "同一单据类型必须有一个启用的编码规则");
    ErrorCodeModel E16687 = new ErrorCodeModel(16687, "生成编码参数缺失，请检查");
    ErrorCodeModel E16688 = new ErrorCodeModel(16688, "单据类型错误");
    ErrorCodeModel E16689 = new ErrorCodeModel(16689, "单据类型映射枚举类错误,请开发人员检查");
    ErrorCodeModel E16690 = new ErrorCodeModel(16690, "模块ID不能为空");
    ErrorCodeModel E16691 = new ErrorCodeModel(16691, "菜单ID不能为空");
    ErrorCodeModel E16692 = new ErrorCodeModel(16692, "当前租户可用余量不足，请充值");
    ErrorCodeModel E16693 = new ErrorCodeModel(16693, "批量生成编码参数缺失，请检查");
    ErrorCodeModel E16694 = new ErrorCodeModel(16694, "批量生成编码参数错误，存在重复的单据ID，请检查");
    ErrorCodeModel E16695 = new ErrorCodeModel(16695, "所选客户联系人联系邮箱/备用邮箱重复！");
    ErrorCodeModel E16696 = new ErrorCodeModel(16696, "邮箱[{0}]已被限制建档");
    ErrorCodeModel E16697 = new ErrorCodeModel(16697, "联系人不存在");
    ErrorCodeModel E16698 = new ErrorCodeModel(16698, "打印模板不存在");
    ErrorCodeModel E16699 = new ErrorCodeModel(16699, "未找到该组织的直发仓库");
    ErrorCodeModel E16700 = new ErrorCodeModel(16700, "无效的模式");
    ErrorCodeModel E16701 = new ErrorCodeModel(16701, "服务器繁忙，请稍后再试...");
    ErrorCodeModel E16702 = new ErrorCodeModel(16702, "快递查询服务需要更新，请联系管理员！");
    ErrorCodeModel E16703 = new ErrorCodeModel(16703, "顺丰快递需要手机号");
    ErrorCodeModel E16704 = new ErrorCodeModel(16704, "网络繁忙，请稍后重试...");
    ErrorCodeModel MSG_TEMPLATE_TYPE_AND_MSG_KEY_CANNOT_MODIFIED = new ErrorCodeModel(16713, "消息模板类型和消息key不能修改");
    ErrorCodeModel CODE_AND_STATE_PARAMETERS_CANNOT_EMPTY = new ErrorCodeModel(16715, "code和state参数不能为空");
    ErrorCodeModel FORMAT_OF_THE_STATE_PARAMETER_IS_INCORRECT = new ErrorCodeModel(16716, "state参数格式错误");
    ErrorCodeModel OBTAINING_ACCESS_TOKEN_RETURNS_AN_EMPTY_RESULT = new ErrorCodeModel(16717, "获取access_token返回空结果");
    ErrorCodeModel FAILED_TO_OBTAIN_THE_ACCESS_TOKEN = new ErrorCodeModel(16718, "获取access_token失败: {0}({1})");
    ErrorCodeModel OPENID_CANNOT_OBTAINED = new ErrorCodeModel(16719, "获取不到openid");
    ErrorCodeModel WECHAT_INTERFACE_CALL_FAILED = new ErrorCodeModel(16720, "微信接口调用失败");
    ErrorCodeModel WECHAT_LOGIN_PROCESSING_FAILED = new ErrorCodeModel(16721, "微信登录处理失败");
    ErrorCodeModel BINDING_OF_THE_WECHAT_ACCOUNT_FAILED = new ErrorCodeModel(16722, "绑定微信账号失败");
    ErrorCodeModel UNBINDING_SUCCESSFUL = new ErrorCodeModel(16723, "解绑成功");
    ErrorCodeModel PROCESS_DOES_NOT_EXIST_AND_CANNOT_DEPRECATED = new ErrorCodeModel(16724, "流程不存在，无法弃用");
    ErrorCodeModel PROCESS_IS_NOT_COMPLETED_AND_CANNOT_DEPRECATED = new ErrorCodeModel(16725, "流程未结束，无法弃用");
    ErrorCodeModel PROCESS_DOES_NOT_EXIST_AND_CANNOT_CANCELLED = new ErrorCodeModel(16726, "流程不存在，无法取消");
    ErrorCodeModel PROCESS_HAS_ENDED_AND_CANNOT_CANCELLED = new ErrorCodeModel(16727, "流程已结束，无法取消");
    ErrorCodeModel THE_FORM_ID_DOES_NOT_EXIST = new ErrorCodeModel(16728, "表单ID不存在");
    ErrorCodeModel BPMN_IS_EMPTY = new ErrorCodeModel(16729, "Bpmn为空");
    ErrorCodeModel THE_MENU_HAS_BEEN_BOUND_BY_OTHER_DOCUMENTS = new ErrorCodeModel(16730, "该菜单已被其他单据绑定");
    ErrorCodeModel THE_TEMPLATE_IS_BEING_REFERENCED = new ErrorCodeModel(16731, "需要删除的模板中有被引用，请检查收在重新尝试");
    ErrorCodeModel PROCESS_DOES_NOT_EXIST = new ErrorCodeModel(16733, "流程不存在");
    ErrorCodeModel PLEASE_SELECT_THE_DATA_THAT_NEEDS_TO_BE_DELETED = new ErrorCodeModel(16734, "请选择需要删除的数据");
    ErrorCodeModel SYSTEM_PRESET_ENCODING_RULES_DO_NOT_SUPPORT_DELETION = new ErrorCodeModel(16735, "系统预置编码规则不支持删除");
    ErrorCodeModel ENABLED_ENCODING_RULES_DO_NOT_SUPPORT_DELETION = new ErrorCodeModel(16736, "启用的编码规则不支持删除");
    ErrorCodeModel SELECTED_ENCODING_RULE_DOES_NOT_EXIST = new ErrorCodeModel(16737, "所选编码规则不存在");
    ErrorCodeModel SYSTEM_PRESET_ENCODING_RULES_DO_NOT_SUPPORT_MODIFICATION = new ErrorCodeModel(16738, "系统预置编码规则不支持修改,仅支持启用/禁用");
    ErrorCodeModel ENABLING_OR_DISABLING_OPERATIONS_DOES_NOT_SUPPORT_BATCH_OPERATIONS = new ErrorCodeModel(16739, "启用或禁用操作不支持批量操作");
    ErrorCodeModel FOLLOW_UP_METHOD_CANNOT_BE_EMPTY = new ErrorCodeModel(16740, "跟进方式不可为空");
    ErrorCodeModel FEE_NAME_TOO_LONG = new ErrorCodeModel(16741, "费用名称长度不能超过20");
    ErrorCodeModel BUILTIN_MATERIALS_CANNOT_BE_DELETED = new ErrorCodeModel(16742, "内置资料不可删除");
    ErrorCodeModel TEMPORARILY_CANNOT_BE_DISABLED = new ErrorCodeModel(16743, "账户确认书和营业执照为业务所需资料，暂不可禁用，如需禁用请联系管理员");
    ErrorCodeModel PARAMETER_VALUE_CANNOT_BE_EMPTY = new ErrorCodeModel(16744, "参数值不能为空");
    ErrorCodeModel PARAMETER_FORMAT_ERROR = new ErrorCodeModel(16745, "参数格式错误");
    ErrorCodeModel REGIONAL_INFORMATION_ALREADY_EXISTS = new ErrorCodeModel(16746, "区域信息已经存在");
    ErrorCodeModel REGIONAL_INFORMATION_DOES_NOT_EXIST = new ErrorCodeModel(16747, "区域信息不存在");
    ErrorCodeModel APPROVAL_SIGNATURE_SETTING_CANNOT_BE_EMPTY = new ErrorCodeModel(16748, "审批签名设置不能为空");
    ErrorCodeModel APPROVAL_USER_CANNOT_BE_EMPTY = new ErrorCodeModel(16749, "审批用户不能为空");
    ErrorCodeModel APPROVAL_USER_IS_DISABLED = new ErrorCodeModel(16750, "审批用户被禁用或已被解除组织关系");
    ErrorCodeModel SELECTED_BATCH_NUMBER_DATA_FOR_DELETION_IS_INCORRECT = new ErrorCodeModel(16751, "选择删除的批号数据有误");
    ErrorCodeModel THE_STATUS_YOU_SELECTED_IS_OUT_OF_RANGE = new ErrorCodeModel(16752, "您选择的状态不在范围内");
    ErrorCodeModel PLEASE_ENTER_THE_CORRECT_BATCH_NUMBER_RULE = new ErrorCodeModel(16753, "请填入正确的批号规则");
    ErrorCodeModel NO_DATA_AVAILABLE_FOR_EXPORT = new ErrorCodeModel(16754, "暂无数据导出！");
    ErrorCodeModel INVENTORY_DATA_QUERY_FAILED = new ErrorCodeModel(16755, "查询库存数据失败！");
    ErrorCodeModel PLEASE_UNFREEZE_OR_OUTBOUND_FIRST = new ErrorCodeModel(16756, "期初设置-冻结数量不为0，请先解冻或出库！");
    ErrorCodeModel STOCK_BALANCE_QUERY_FAILED = new ErrorCodeModel(16757, "期初设置-库存余额查询失败！");
    ErrorCodeModel INBOUND_RECORD_QUERY_FAILED = new ErrorCodeModel(16758, "期初设置-入库记录查询失败！");
    ErrorCodeModel INBOUND_RECORD_IS_IN_LOCK_STATUS = new ErrorCodeModel(16759, "期初设置-入库记录存在锁定中，不可重置单价！");
    ErrorCodeModel WAREHOUSE_ACTIVE_ALLOCATION_NOT_DISABLE = new ErrorCodeModel(16760, "仓库存在使用库存的未完成单据，请先处理完相关单据再禁用！");
    ErrorCodeModel WAREHOUSE_POSITION_ACTIVE_ALLOCATION_NOT_DISABLE = new ErrorCodeModel(16761, "仓位存在使用库存的未完成单据，请先处理完相关单据再禁用！");

    /***********************org base currency(GGXM-2285):16762-16779**********************/
    ErrorCodeModel ORG_BASE_CURRENCY_LOCKED = new ErrorCodeModel(16762, "本位币切换执行中，业务写入已临时冻结，切换完成后自动恢复");
    ErrorCodeModel ORG_BASE_CURRENCY_NOT_SUPPORTED = new ErrorCodeModel(16763, "币别不存在、已禁用或系统不支持，请重新选择");
    ErrorCodeModel ORG_BASE_CURRENCY_RATE_UNAVAILABLE = new ErrorCodeModel(16764, "该币别暂无可用汇率，不可设为本位币");
    ErrorCodeModel ORG_BASE_CURRENCY_SAME = new ErrorCodeModel(16765, "目标本位币与当前本位币一致");
    ErrorCodeModel ORG_BASE_CURRENCY_SWITCH_FROZEN = new ErrorCodeModel(16766, "本位币切换执行中，业务操作已临时冻结，请稍后再试");
    ErrorCodeModel ORG_BASE_CURRENCY_SWITCH_BATCH_CONFLICT = new ErrorCodeModel(16767, "该组织已有进行中的本位币切换");
    ErrorCodeModel ORG_BASE_CURRENCY_SWITCH_STATUS_INVALID = new ErrorCodeModel(16769, "当前批次状态不支持该操作");
    ErrorCodeModel ORG_BASE_CURRENCY_SWITCH_RATE_NOT_FOUND = new ErrorCodeModel(16770, "存在业务日期缺少汇率数据的记录，请补录汇率后重新保存");
    ErrorCodeModel ORG_BASE_CURRENCY_SCHEDULED_TIME_INVALID = new ErrorCodeModel(16772, "定时执行时间必须晚于当前时间");

    /**
     * 通用系统参数入口不再接受本位币变更。
     */
    ErrorCodeModel ORG_BASE_CURRENCY_USE_SWITCH_API = new ErrorCodeModel(16773, "请使用本位币设置接口保存切换计划");

    /**
     * 本位币管理需要当前组织的系统设置菜单权限。
     */
    ErrorCodeModel ORG_BASE_CURRENCY_SWITCH_PERMISSION_DENIED = new ErrorCodeModel(16774, "无当前组织的系统设置权限");

    /**
     * 指定记录只能改期，切换目标不可修改。
     */
    ErrorCodeModel ORG_BASE_CURRENCY_SWITCH_TARGET_IMMUTABLE = new ErrorCodeModel(16775, "修改切换时间时不能变更目标本位币，请取消后重新设置");

    /**
     * 无法确认金额行组织归属，或历史恢复审计引用了其他组织的业务行。
     */
    ErrorCodeModel ORG_BASE_CURRENCY_SWITCH_ORG_UNRESOLVED = new ErrorCodeModel(16776,
            "部分金额记录的组织归属信息异常，请联系管理员核对处理后重试");

    /**
     * 本位币切换使旧会话失效，客户端应直接退出登录。
     */
    ErrorCodeModel ORG_BASE_CURRENCY_SESSION_EXPIRED = new ErrorCodeModel(16777, "组织本位币切换已使当前会话失效，请重新登录");

    /**
     * 待换算记录的业务日期及兜底日期均为空，禁止进入金额写入。
     */
    ErrorCodeModel ORG_BASE_CURRENCY_SWITCH_BIZ_DATE_MISSING = new ErrorCodeModel(16778,
            "存在缺少业务日期且无法兜底的待换算记录，请核对后重新设置");

    /**
     * 审计表尚未具备完整恢复载荷列，禁止启动新的切换。
     */
    ErrorCodeModel ORG_BASE_CURRENCY_SWITCH_AUDIT_SCHEMA_NOT_READY = new ErrorCodeModel(16779,
            "本位币切换审计表结构未升级，请联系管理员处理后重新设置");

    /**
     * 预检期间临时冻结业务，保留已有登录态，预检结束后释放。
     */
    ErrorCodeModel ORG_BASE_CURRENCY_SWITCH_PRECHECKING = new ErrorCodeModel(16771,
            "本位币切换预检中，业务操作已临时冻结，请稍后再试");

    /**
     * 当前发布默认仅支持没有业务单据的组织切换。
     */
    ErrorCodeModel ORG_BASE_CURRENCY_SWITCH_DOCUMENTS_EXIST = new ErrorCodeModel(16768,
            "当前组织已有业务单据，暂不支持切换本位币，如需切换请联系售后服务人员");

    @Override
    void empty();
}
