package com.huake.erp.model.base.msg;

import com.huake.erp.model.base.response.ErrorCodeModel;

/**
 * 共用错误码 90000-99999
 *
 * 新增错误码时，以数字错误码为 key，同步配置中英文文案：
 * 中文：huake-erp-starter/src/main/resources/i18n/error-code/common.properties
 * 英文：huake-erp-starter/src/main/resources/i18n/error-code/common_en.properties
 *
 * @author xiaokang
 * @since 2022-12-06
 */
public interface CommonErrorCode extends BaseErrorCode {

    ErrorCodeModel ENABLE_DISABLE_INVALID = new ErrorCodeModel(90000, "您选择的启用停用状态不在范围内");
    ErrorCodeModel DEFAULT_STATUS_INVALID = new ErrorCodeModel(90001, "您选择的是否默认状态不在范围内");

    ErrorCodeModel DELETE_IS_EMPTY_INVALID = new ErrorCodeModel(90002, "请选择您要删除的数据");
    ErrorCodeModel REQUEST_PARAM_ERROR = new ErrorCodeModel(90003, "请求参数错误");

    ErrorCodeModel NOT_EXIST = new ErrorCodeModel(90004, "数据不存在");
    ErrorCodeModel MISSING_SYS_CONFIG = new ErrorCodeModel(90005, "缺少系统配置,请联系管理员");
    ErrorCodeModel EDIT_FAIL = new ErrorCodeModel(90006, "修改失败");
    ErrorCodeModel OPERATE_IS_EMPTY_INVALID = new ErrorCodeModel(90007, "请选择您要操作的数据");
    ErrorCodeModel IS_EXIST = new ErrorCodeModel(90008, "{0}已存在");
    ErrorCodeModel DATA_COMPUTING = new ErrorCodeModel(90009, "数据正在统计中，请稍后再试！");
    ErrorCodeModel FORBID_EDIT = new ErrorCodeModel(90010, "已提交数据不可修改");
    ErrorCodeModel FORBID_DEL = new ErrorCodeModel(90011, "已提交数据不可删除");
    ErrorCodeModel EXPORT_DATA_EMPTY = new ErrorCodeModel(90012, "导出数据不存在");
    ErrorCodeModel SYS_BUILD_IN_FORBIDDEN_EDIT_DATA_EMPTY = new ErrorCodeModel(90013, "系统内置数据，用户禁止修改或删除");
    ErrorCodeModel CANNOT_SUBMIT = new ErrorCodeModel(90014, "所选单据已提交，无需再次操作");
    ErrorCodeModel PROCESS_NOT_EXIST = new ErrorCodeModel(90015, "流程不存在，请先配置流程");

    ErrorCodeModel CODE_RULE_GENERATE_CONFIG_ERROR = new ErrorCodeModel(90016, "系统单据编码规则配置有误，请检查");
    ErrorCodeModel CODE_RULE_GENERATE_ERROR = new ErrorCodeModel(90017, "获取单据编码失败");
    ErrorCodeModel BILL_RULE_WITHOUT_CONFIG = new ErrorCodeModel(90018, "请先配置系统单据，单据未配置[{0}]");
    ErrorCodeModel CODE_RULE_HAS_LIMIT = new ErrorCodeModel(90019, "当前单据的系统编码已耗尽，请在【系统设置】->【编码规则】中检查并调整配置后重新操作，也可手动填写编码");
    ErrorCodeModel INSTANCE_ID_NOT_BE_NULL = new ErrorCodeModel(90020, "审核流程id不能为空");
    ErrorCodeModel BILL_RULE_HAS_EXISTS = new ErrorCodeModel(90021, "编码已存在，请重新填写，也可清空后保存时系统自动生成");

    ErrorCodeModel IMPORT_UN_FINISHED = new ErrorCodeModel(90022, "存在导入正在进行中，请稍后再试");

    ErrorCodeModel CODE_RULE_NOT_CONFIG = new ErrorCodeModel(90023, "当前单据编码规则未配置，请在【系统设置】->【编码规则】中配置后重新操作");
    ErrorCodeModel CODE_RULE_WILL_LIMIT = new ErrorCodeModel(90024, "本次操作后将会溢出本单据系统设置最大编码，请在【系统设置】->【编码规则】中检查并调整后重新操作");

    ErrorCodeModel CODE_RULE_GET_BUSYING = new ErrorCodeModel(90025, "单据编码生成繁忙,请稍后再试");

    ErrorCodeModel CODE_RULE_DUPLICATION = new ErrorCodeModel(90026, "当前单据存在多条启用的编码规则,请检查");

    ErrorCodeModel EXPORT_DATE_ERROR = new ErrorCodeModel(90027, "导入失败，数据格式与模板要求不符");
    ErrorCodeModel IMPORT_SUFFIX_ERROR = new ErrorCodeModel(90028, "导入文件格式错误，仅支持xls和xlsx后缀格式文件");
    ErrorCodeModel IMPORT_READ_ERROR = new ErrorCodeModel(90029, "Excel读取失败，请检查文件内容是否正确");
    ErrorCodeModel SQL_ERROR = new ErrorCodeModel(90030, "数据库异常,请联系系统管理员");
    ErrorCodeModel KEYWORD_MATCHING_FIELD_ERROR = new ErrorCodeModel(90031, "关键字匹配字段错误：[{0}] 不存在");
    ErrorCodeModel SORTING_ERROR_NON_EXISTENT_SORTING_METHOD = new ErrorCodeModel(90032, "排序错误[不存在的排序方式:{0}]");
    ErrorCodeModel EXPORT_ERROR = new ErrorCodeModel(90034, "导出错误: [{0}]");
    ErrorCodeModel EXPORT_TEMPLATE_ERROR = new ErrorCodeModel(90035, "导出模板错误: [{0}]");
    ErrorCodeModel IMPORTED_DATA_ROWS_RESTRICTION = new ErrorCodeModel(90036, "导入数据不得超过50000条(行)");
    ErrorCodeModel IMPORTED_TEMPLATE_ERROR_DETAIL = new ErrorCodeModel(90037, "第{0}行，第{1}列，表头信息与模板表头不一致，表头信息：{2}，模板表头：{3}");
    ErrorCodeModel ENUM_TYPE_NOT_EXIST = new ErrorCodeModel(90038, "不存在的枚举类型");
    ErrorCodeModel ORDER_TYPE_ENUM_TYPE_NOT_EXIST = new ErrorCodeModel(90039, "未找到单据【{0}】类型对应的枚举");
    ErrorCodeModel IMPORT_NON_EMPTY_CHECK = new ErrorCodeModel(90040, "; {0} 不能为空");
    ErrorCodeModel IMPORT_LENGTH_EXCEEDS_THE_LIMIT = new ErrorCodeModel(90041, "; {0}长度超出，限制{1}");
    ErrorCodeModel CHECK_DATA_PERMISSION_CONFIGURATION_REASONABLE = new ErrorCodeModel(90042, "请检查数据权限配置是否合理");

    ErrorCodeModel CHECK_DATA_PERMISSIONS_ARE_CONFIGURED = new ErrorCodeModel(90043, "请检查数据权限是否配置");
    ErrorCodeModel CUSTOM_DATA_PERMISSION_RANGE_CANNOT_BE_EMPTY = new ErrorCodeModel(90044, "数据权限类型为自定义时 数据范围不能为空");
    ErrorCodeModel CUSTOM_DATA_PERMISSION_CUSTOM_RANGE_AND_CUSTOM_TYPE_CANNOT_BE_EMPTY = new ErrorCodeModel(90045, "数据权限类型为自定义时 自定义类型和自定义数据范围不能为空");
    ErrorCodeModel USER_NOT_CONFIGURED_ROLE_PERMISSIONS = new ErrorCodeModel(90046, "当前用户未配置角色权限");
    ErrorCodeModel USER_NO_ROLE_PERMISSIONS = new ErrorCodeModel(90047, "当前用户无角色权限");
    ErrorCodeModel MENU_PERMISSION_CONFIGURATION_ERROR = new ErrorCodeModel(90048, "该菜单数据权限配置有误");
    ErrorCodeModel ORDER_PARAM_CHECK_ERROR = new ErrorCodeModel(90049, "单据参数校验有误");
    ErrorCodeModel OPERATION_ERROR = new ErrorCodeModel(90050, "操作异常");
    ErrorCodeModel ABNORMAL_DATA_VALUE_PARSING = new ErrorCodeModel(90051, "{0}中字段{1}的第{2}行数据值解析异常，请修改后重新上传!");
    ErrorCodeModel DELETION_FAILED = new ErrorCodeModel(90052, "删除失败");
    ErrorCodeModel IMPORT_CANCELLED = new ErrorCodeModel(90053, "导入已取消！");
    ErrorCodeModel DATE_FORMAT_ERROR = new ErrorCodeModel(90054, "日期格式有误，请核对！");
    ErrorCodeModel NO_DATA_RETRIEVED = new ErrorCodeModel(90055, "未获取到数据，请稍后再试");
    ErrorCodeModel NO_DATA_AVAILABLE_FOR_EXPORT = new ErrorCodeModel(90056, "当前无可导出数据");
    ErrorCodeModel PLEASE_ENTER_THE_REQUIRED_FIELDS = new ErrorCodeModel(90057, "请输入必填项");
    ErrorCodeModel IMPORTED_DATA_HAS_BEEN_DELETED = new ErrorCodeModel(90058, "导入数据已删除");
    ErrorCodeModel IMPORT_TEMPLATE_IS_ABNORMAL = new ErrorCodeModel(90059, "导入失败：请检查模板是否正确");
    ErrorCodeModel THERE_ARE_DUPLICATE_DATA_FOR_THE_DOCUMENT_CODE = new ErrorCodeModel(90060, "单据编码存在重复数据");
    ErrorCodeModel TAX_INCLUSIVE_INFORMATION_IS_FILLED_IN_INCORRECTLY = new ErrorCodeModel(90061, "编号为{0}的单据是否含税填写错误，请填写规范值：是/否");
    ErrorCodeModel THE_SALES_TYPE_IS_INCORRECT = new ErrorCodeModel(90062, "单据编号为：{0}的销售类型有误");
    ErrorCodeModel IMPORT_IS_NOT_SUPPORTED_TEMPORARILY = new ErrorCodeModel(90063, "暂不支持导入采购类型为合并采购的单据");
    ErrorCodeModel THERE_IS_AN_UNRECOGNIZED_PROCUREMENT_TYPE = new ErrorCodeModel(90064, "存在未识别的采购类型：{0}");
    ErrorCodeModel CREATOR_FILE_DOES_NOT_EXIST = new ErrorCodeModel(90065, "制单人{0}的档案不存在");
    ErrorCodeModel ZERO_DATA_RECORDS_DETECTED = new ErrorCodeModel(90066, "检测到0条数据，请检查文件内容");
    ErrorCodeModel EMAIL_ACCOUNT_IS_RESTRICTED_FROM_FILING = new ErrorCodeModel(90067, "[{0}] 该邮箱账号被限制建档, 请联系管理员");
    ErrorCodeModel CANCELLATION_FAILED = new ErrorCodeModel(90068, "取消失败，导入已完成！");
    ErrorCodeModel INFORMATION_IN_THE_IMPORTED_SHEET_DOMESTIC_SALES_ORDERS_IS_INCORRECT = new ErrorCodeModel(90069, "导入sheet【内销订单】信息有误");
    ErrorCodeModel INFORMATION_IN_THE_IMPORTED_SHEET_PRODUCT_INFORMATION_IS_INCORRECT = new ErrorCodeModel(90070, "导入sheet【产品信息】有误");
    ErrorCodeModel INFORMATION_IN_THE_IMPORTED_SHEET_EXPENSE_INFORMATION_IS_INCORRECT = new ErrorCodeModel(90071, "导入sheet【费用信息】有误");
    ErrorCodeModel INFORMATION_IN_THE_IMPORTED_SHEET_TRANSPORTATION_PLAN_IS_INCORRECT = new ErrorCodeModel(90072, "导入sheet【运输方案】有误");
    ErrorCodeModel THERE_IS_AN_UNRECOGNIZED_CARRIER = new ErrorCodeModel(90073, "存在未识别的承运商:{0}");
    ErrorCodeModel EXPENSE_NAME_IS_NOT_SUPPORTED_TEMPORARILY = new ErrorCodeModel(90074, "以下费用名称暂不支持：{0}");
    ErrorCodeModel PAYMENT_METHOD_IS_NOT_SUPPORTED_TEMPORARILY = new ErrorCodeModel(90075, "以下付费方式暂不支持：{0}");
    ErrorCodeModel THERE_IS_AN_UNRECOGNIZED_PRODUCT_NUMBER = new ErrorCodeModel(90076, "存在未识别的产品编号:{0}");
    ErrorCodeModel STOCK_PREPARATION_METHOD_DOES_NOT_EXIST = new ErrorCodeModel(90077, "以下备货方式不存在：{0}");
    ErrorCodeModel DOCUMENT_NUMBER_CANNOT_BE_EMPTY = new ErrorCodeModel(90078, "单据编号不能为空");
    ErrorCodeModel THERE_IS_NO_DATA_AVAILABLE_FOR_EXPORT_TEMPORARILY = new ErrorCodeModel(90079, "暂无可导出数据");
    ErrorCodeModel CORRESPONDING_WAREHOUSING_REMINDER_FORM_WAS_NOT_FOUND = new ErrorCodeModel(90080, "未找到对应的入库提醒单");
    ErrorCodeModel INVENTORY_CHECK_FORM_DOES_NOT_EXIST = new ErrorCodeModel(90081, "盘点单不存在");
    ErrorCodeModel THERE_ARE_PRODUCTS_BEING_INVENTORIED = new ErrorCodeModel(90082, "存在产品正在盘点中，请稍后重试");
    ErrorCodeModel ORDER_PARAM_DETAIL_ERROR = new ErrorCodeModel(90083, "{0}");
    ErrorCodeModel ADDED_SUCCESSFULLY = new ErrorCodeModel(90084, "添加成功");
    ErrorCodeModel DELETED_SUCCESSFULLY = new ErrorCodeModel(90085, "删除成功");
    ErrorCodeModel OPERATION_SUCCEEDED = new ErrorCodeModel(90086, "操作成功");
    ErrorCodeModel PUBLISHED_SUCCESSFULLY = new ErrorCodeModel(90087, "发布成功");
    ErrorCodeModel EXPORTED_SUCCESSFULLY = new ErrorCodeModel(90088, "导出成功");
    ErrorCodeModel SET_SUCCESSFULLY = new ErrorCodeModel(90089, "设置成功");
    ErrorCodeModel NO_FILES_WITH_ABNORMAL_FILE_NAMES_WERE_FOUND = new ErrorCodeModel(90090, "未找到文件名异常的文件");
    ErrorCodeModel BUILT_IN_MATERIALS_ARE_NOT_ALLOWED_TO_BE_MODIFIED = new ErrorCodeModel(90091, "内置资料不允许修改");
    ErrorCodeModel SENT_SUCCESSFULLY = new ErrorCodeModel(90092, "发送成功");
    ErrorCodeModel CURRENT_DOCUMENT_HAS_NO_DEPLOYED_PROCESS = new ErrorCodeModel(90093, "当前单据未部署流程，请先部署后在打开");

    ErrorCodeModel TENANT_FILE_CAPACITY_OVER_LIMIT = new ErrorCodeModel(90094, "您的存储空间已超出上限，无法完成文件上传，请联系管理员调整存储配置。");
    ErrorCodeModel TENANT_SQL_CAPACITY_OVER_LIMIT = new ErrorCodeModel(90095, "存储空间已满，暂时无法写入数据，请联系管理员处理。");
    ErrorCodeModel TENANT_INFORMATION_ERROR = new ErrorCodeModel(90096, "获取租户信息错误，请联系管理员");
    ErrorCodeModel CONNOT_FIND_DUPLICATE_FILE = new ErrorCodeModel(90097, "未找到重复的文件");
    ErrorCodeModel EXPORT_FAILED = new ErrorCodeModel(90098, "导出失败!");
    ErrorCodeModel IMPORT_FAILED = new ErrorCodeModel(90099, "导入失败!");
    ErrorCodeModel FILE_NAME_CANNOT_CONTAIN_BOTH_PRIVATE_AND_PUBLIC_SEA = new ErrorCodeModel(90100, "文件名不能同时包含私海和公海");
    ErrorCodeModel FILE_NAME_CANNOT_CONTAIN_PRIVATE_OR_PUBLIC_SEA = new ErrorCodeModel(90101, "文件名异常,无私海,公海");
    ErrorCodeModel ES_REBUILD_FAILED = new ErrorCodeModel(90102, "ES重建失败：{0}");
    ErrorCodeModel CREATE_DIRECTORY_FAILED = new ErrorCodeModel(90103, "创建目录失败: {0}");
    ErrorCodeModel NO_SUCH_METHOD = new ErrorCodeModel(90104, "获取方法失败");
    ErrorCodeModel SUBMIT_FAILED = new ErrorCodeModel(90105, "提交失败");
    ErrorCodeModel E90106 = new ErrorCodeModel(90106, "数据已被修改，请刷新后重试");

    /**
     * 沟通和档案的关联提示语 90200-90299
     */
    ErrorCodeModel CONTACT_NOT_EXISTS = new ErrorCodeModel(90200, "联系人不存在");
    ErrorCodeModel CONTACT_WHATSAPP_REPEAT = new ErrorCodeModel(90201, "档案下的联系人whatsapp号重复,请先维护档案下的whatsapp号唯一");
    ErrorCodeModel CONTACT_ARCHIVE_NOT_EXISTS = new ErrorCodeModel(90202, "已不存在和档案的关联关系,请刷新页面后重试");
    ErrorCodeModel NOT_EXIST_CONTACT_NOT_EXIST_RELATION_PROMPT = new ErrorCodeModel(90203, "%s【%s】:\n" +
            "联系人【%s】已被其他WhatsApp联系人关联,您正在将其从【%s】更新为【%s】,该操作会解除已有关联;\n" +
            "操作存在风险,请确认是否继续?");
    ErrorCodeModel NOT_EXIST_CONTACT_EXIST_RELATION_PROMPT = new ErrorCodeModel(90204, "%s【%s】:\n" +
            "联系人【%s】的WhatsApp将从【%s】 更新为 【%s】\n" +
            "请确认是否继续?");
    ErrorCodeModel EXIST_CONTACT_CURRENT_WHATSAPP_EMPTY_PROMPT = new ErrorCodeModel(90205, "%s【%s】:\n" +
            "联系人【%s】已被WhatsApp联系人关联,您正在删除其WhatsApp,该操作会解除已有关联;\n" +
            "操作存在风险,请确认是否继续?");
    ErrorCodeModel EXIST_CONTACT_CURRENT_WHATSAPP_NOT_EMPTY_NOT_RELATION_PROMPT = new ErrorCodeModel(90206, "%s【%s】:\n" +
            "联系人【%s】已被WhatsApp联系人关联,您正在删除其WhatsApp,该操作会解除已有关联;\n" +
            "联系人【%s】的WhatsApp将从【%s】更新为【%s】;\n" +
            "操作存在风险,请确认是否继续?");
    ErrorCodeModel EXIST_CONTACT_CURRENT_WHATSAPP_NOT_EMPTY_RELATION_PROMPT = new ErrorCodeModel(90207, "%s【%s】:\n" +
            "联系人【%s】已被WhatsApp联系人关联,您正在删除其WhatsApp,该操作会解除已有关联;\n" +
            "联系人【%s】已被其他WhatsApp联系人关联,您正在将其从【%s】更新为【%s】,该操作会解除已有关联;\n" +
            "操作存在风险,请确认是否继续?");
    ErrorCodeModel PRIMARY_WHATSAPP_CHANGE_CONTACT_PROMPT = new ErrorCodeModel(90208, "您正在将WhatsApp联系人【%s(%s)】的主关联%s从【%s】的【%s】变更为【%s】的【%s】.\n" +
            "请注意：\n" +
            "未来的聊天记录将汇总到新%s【%s】的沟通记录中.\n" +
            "历史的聊天记录仍保留在原%s【%s】的沟通记录中,不会移动(如需移动请使用跟进记录迁移功能).\n" +
            "操作存在风险,请确认是否继续?");
    ErrorCodeModel CANCEL_NORMAL_RELATION_PROMPT = new ErrorCodeModel(90209, "%s【%s】:\n" +
            "联系人【%s】已被WhatsApp联系人关联,您正在删除其WhatsApp,该操作会解除已有关联;\n" +
            "操作存在风险,请确认是否继续?");
    ErrorCodeModel CANCEL_PRIMARY_RELATION_PROMPT = new ErrorCodeModel(90210, "%s【%s】:\n" +
            "联系人【%s】已被WhatsApp联系人进行主关联,您正在删除其WhatsApp,该操作会解除已有关联;\n" +
            "历史的聊天记录仍保留在该客户的沟通记录中(如需迁移请使用跟进记录迁移功能);\n" +
            "操作存在风险,请确认是否继续?");


    /**
     * 当前仅支持 Windows 主机或使用 systemd 的非容器 Linux 主机。
     */
    ErrorCodeModel SYSTEM_TIME_OS_UNSUPPORTED = new ErrorCodeModel(90108, "仅支持Windows主机或非容器systemd Linux主机改时");
    /**
     * 主机改时或恢复失败，详细原因记录在服务端日志中。
     */
    ErrorCodeModel SYSTEM_TIME_COMMAND_FAILED = new ErrorCodeModel(90110, "服务器改时或同步失败，请检查系统权限、时间源及服务日志后重试");

    @Override
    void empty();
}
