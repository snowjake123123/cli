package com.huake.erp.model.base.msg;

import com.huake.erp.model.base.response.ErrorCodeModel;


/**
 * edm 错误码
 *
 * 新增错误码时，以数字错误码为 key，同步配置中英文文案：
 * 中文：huake-erp-starter/src/main/resources/i18n/error-code/edm.properties
 * 英文：huake-erp-starter/src/main/resources/i18n/error-code/edm_en.properties
 *
 * @author xiaokang
 * @since 2024-07-04
 */
public interface EdmErrorCode extends BaseErrorCode {
    ErrorCodeModel MAIL_ACCOUNT_EXIST = new ErrorCodeModel(60000, "邮箱账号已存在");
    ErrorCodeModel MAIL_SETTING_NO_EXIST = new ErrorCodeModel(60005, "邮箱设置信息不存在");
    ErrorCodeModel MAIL_BRAND_EXIST = new ErrorCodeModel(60100, "品牌邮箱已存在");
    ErrorCodeModel MAIL_BRAND_NO_EXIST = new ErrorCodeModel(60101, "品牌邮箱不存在");
    ErrorCodeModel NO_BUILT_IN_EMAIL_BRAND = new ErrorCodeModel(60503, "暂无内置邮箱品牌，请补充内置资料后再进行尝试");

    /***********************dept:69000-69999**********************/
    ErrorCodeModel EDM_TAG_EXIST = new ErrorCodeModel(69000, "EDM标签已存在");

    ErrorCodeModel CAN_NOT_DEL_TEMPLATE = new ErrorCodeModel(69100, "非自己创建的模板不能删除");

    ErrorCodeModel EDM_MAIL_ACCOUNT_NOT_EXIST = new ErrorCodeModel(69200, "EDM账号不存在");


    ErrorCodeModel CHOOSE_GROUP_NOT_EXIST = new ErrorCodeModel(69500, "指定群组不存在");
    ErrorCodeModel CUSTOMER_NAME_ALREADY_EXIST = new ErrorCodeModel(69501, "外部客群下该客群名称已存在");
    ErrorCodeModel CONTAIN_DIRTY_DATA = new ErrorCodeModel(69502, "存在脏数据，请刷新后重新操作");
    ErrorCodeModel NOT_SAME_GROUP_CUSTOMER = new ErrorCodeModel(69503, "暂时不支持删除不同客群下客户信息");
    ErrorCodeModel EMAIL_NOT_BE_NULL = new ErrorCodeModel(69504, "联系邮箱为必填项，不能为空！");
    ErrorCodeModel MAX_LIMIT_CUSTOMER = new ErrorCodeModel(69505, "单个客群下最多只能有5000条客户信息！");
    ErrorCodeModel EMAIL_LENGTH_ERROR = new ErrorCodeModel(69506, "邮箱长度过长！");
    ErrorCodeModel CUSTOMER_NAME_LENGTH_ERROR = new ErrorCodeModel(69507, "客户名称长度过长！");
    ErrorCodeModel CONTACT_NAME_LENGTH_ERROR = new ErrorCodeModel(69508, "主联系人长度过长！");
    ErrorCodeModel COUNTRY_LENGTH_ERROR = new ErrorCodeModel(69509, "国家长度过长！");
    ErrorCodeModel PHONE_LENGTH_ERROR = new ErrorCodeModel(69510, "联系电话长度过长！");
    ErrorCodeModel WEBSITE_LENGTH_ERROR = new ErrorCodeModel(69511, "公司网址长度过长！");
    ErrorCodeModel REMARK_LENGTH_ERROR = new ErrorCodeModel(69512, "备注长度过长！");


    ErrorCodeModel CHOOSE_ENQUIRY_NOT_EXIST = new ErrorCodeModel(69700, "选中的询盘不存在！");
    ErrorCodeModel CUSTOMER_ALREADY_EXIST = new ErrorCodeModel(69701, "该客户已建档，不能重复建档！");
    ErrorCodeModel CONTACT_ALREADY_EXIST = new ErrorCodeModel(69702, "该联系人已归档，不能重复归档！");
    ErrorCodeModel ALREADY_HANDOVER_CAN_NOT_DELETE = new ErrorCodeModel(69703, "仅可删除自己创建的未分发询盘");
    ErrorCodeModel ERROR_INFO_EXIST = new ErrorCodeModel(69705, "存在异常信息，请刷新后重试");
    ErrorCodeModel ONLY_CREATE_PERSON_CAN_EDIT = new ErrorCodeModel(69706, "只有创建人可以修改");
    ErrorCodeModel ALREADY_HANDOVER_CAN_NOT_EDIT = new ErrorCodeModel(69707, "已分发，不可以修改");
    ErrorCodeModel ONLY_HANDOVER_PERSON_CAN_EDIT = new ErrorCodeModel(69708, "仅可分发创建人或被分发人是自己的询盘");
    ErrorCodeModel ENQUIRY_ALREADY_HANDOVER = new ErrorCodeModel(69709, "仅分发人可以取消分发");
    ErrorCodeModel ENQUIRY_ALREADY_HANDOVER_TWICE = new ErrorCodeModel(69710, "此询盘已被二次分发");


    /***********************dept:69800-69899**********************/
    ErrorCodeModel NO_PRIVATE_CLUE_CAN_NOT_RELEASE = new ErrorCodeModel(69800, "非私海线索不能释放");
    ErrorCodeModel CLUE_NOT_EXIST = new ErrorCodeModel(69801, "线索信息不存在");
    ErrorCodeModel CLUE_CONTACT_RECORD_NOT_EXIST = new ErrorCodeModel(69803, "线索记录不存在");
    ErrorCodeModel CLUE_CHECK_PERMISSION_NOT_EXIST = new ErrorCodeModel(69804, "线索权限校验人员不存在");
    ErrorCodeModel RELEASE_CREATOR_IS_NOT_ALLOWED_TO_CLAIM = new ErrorCodeModel(69805, "释放时间「{0}」天内，创建人不允许领取");
    ErrorCodeModel CLUE_ORIGINAL_OWNER_IS_NOT_ALLOWED_TO_CLAIM = new ErrorCodeModel(69806, "释放时间「{0}」天内，线索原所属人不允许领取");
    ErrorCodeModel ONLY_OWNER_OR_SUPERVISOR_CAN_PERFORM = new ErrorCodeModel(69807, "您不是线索所属人及其上级，无法执行此操作");
    ErrorCodeModel ONLY_CREATOR_OR_SUPERVISOR_CAN_PERFORM = new ErrorCodeModel(69808, "您不是线索创建人及其上级，无法执行此操作");
    ErrorCodeModel SOME_LEADS_CANNOT_BE_UNASSIGNED = new ErrorCodeModel(69809, "存在不能取消分配的线索");
    ErrorCodeModel LEAD_RELEASED_OR_CLAIMED_BY_ANOTHER_NOT_ALLOWED = new ErrorCodeModel(69810, "线索已被他人释放或领取，不可取消分配");
    ErrorCodeModel LEAD_REASSIGNED_UNASSIGNMENT_NOT_ALLOWED = new ErrorCodeModel(69811, "此线索已被二次分配，不可取消分配");
    ErrorCodeModel ONLY_LEAD_ASSIGNEE_AND_THEIR_SUPERVISOR_CAN_CANCEL_ASSIGNMENT = new ErrorCodeModel(69812, "仅线索分配人及其上级可以取消分配");
    ErrorCodeModel MAXIMUM_NUMBER_QUICK_PROMPTS_CHECK = new ErrorCodeModel(69813, "快捷提示语最多只能保存10条");
    ErrorCodeModel DAYS_FOR_REPETITION_RULE_CANNOT_BE_EMPTY = new ErrorCodeModel(69814, "重复规则天数不能为空");
    ErrorCodeModel INCORRECT_RULE_TYPE = new ErrorCodeModel(69815, "规则类型错误");
    ErrorCodeModel INCORRECT_BUSINESS_TYPE_FOR_SCHEDULE_INFORMATION = new ErrorCodeModel(69816, "日程信息业务类型错误");
    ErrorCodeModel FAILED_TO_IMPORT_BUSINESS_OPPORTUNITY_LEAD_DATA = new ErrorCodeModel(69817, "商机线索数据导入失败");
    ErrorCodeModel E69818 = new ErrorCodeModel(69818, "列表名称不能重复");
    ErrorCodeModel E69819 = new ErrorCodeModel(69819, "您不能删除其他人创建的客群信息");
    ErrorCodeModel E69820 = new ErrorCodeModel(69820, "客群信息不存在");
    ErrorCodeModel E69821 = new ErrorCodeModel(69821, "您不能合并其他人创建的客群信息");
    ErrorCodeModel E69822 = new ErrorCodeModel(69822, "合并客群信息不存在");
    ErrorCodeModel E69823 = new ErrorCodeModel(69823, "请选择最少两个客群列表");
    ErrorCodeModel E69824 = new ErrorCodeModel(69824, "请选择相同类型的客群列表合并");
    ErrorCodeModel E69825 = new ErrorCodeModel(69825, "客群合并时客户数量不能超过5000个");
    ErrorCodeModel E69826 = new ErrorCodeModel(69826, "客群ID不能为空");
    ErrorCodeModel E69827 = new ErrorCodeModel(69827, "内部客户不能为空");
    ErrorCodeModel E69828 = new ErrorCodeModel(69828, "您不能修改其他人创建的客群信息");
    ErrorCodeModel E69829 = new ErrorCodeModel(69829, "客群已分割，不能修改");
    ErrorCodeModel E69830 = new ErrorCodeModel(69830, "签名名称不能重复");
    ErrorCodeModel E69831 = new ErrorCodeModel(69831, "未知的释放类型");


    ErrorCodeModel E69832 = new ErrorCodeModel(69832, "已分发给自己，不可以再分发给别人");
    ErrorCodeModel E69833 = new ErrorCodeModel(69833, "此询盘未分发，无需取消分发");
    ErrorCodeModel E69834 = new ErrorCodeModel(69834, "查询邮件发件人是否属于限制建档列表失败");
    ErrorCodeModel E69835 = new ErrorCodeModel(69835, "账号ID列表不能为空");
ErrorCodeModel LEAD_AGGREGATION_SOURCE_NOT_EXIST = new ErrorCodeModel(73036, "线索聚合来源不存在");
    ErrorCodeModel LEAD_AGGREGATION_SOURCE_NAME_EXIST = new ErrorCodeModel(73037, "来源名称已存在，请更换");
    ErrorCodeModel LEAD_AGGREGATION_SOURCE_NAME_LENGTH_ERROR = new ErrorCodeModel(73038, "来源名称不超过20个字符");
    ErrorCodeModel LEAD_AGGREGATION_NOT_IMPLEMENTED = new ErrorCodeModel(73039, "线索聚合功能骨架已预留，待实现");
    ErrorCodeModel LEAD_AGGREGATION_WEBHOOK_PLATFORM_NOT_SUPPORTED = new ErrorCodeModel(73040, "当前来源平台不支持生成Webhook地址");
    ErrorCodeModel LEAD_AGGREGATION_SOURCE_NAME_REQUIRED = new ErrorCodeModel(73041, "来源名称不能为空");
    ErrorCodeModel LEAD_AGGREGATION_SOURCE_PLATFORM_INVALID = new ErrorCodeModel(73042, "来源平台非法");
    ErrorCodeModel LEAD_AGGREGATION_IMPORT_TARGET_INVALID = new ErrorCodeModel(73043, "导入至非法");
    ErrorCodeModel LEAD_AGGREGATION_ASSIGN_USER_REQUIRED = new ErrorCodeModel(73044, "分管人不能为空");
    ErrorCodeModel LEAD_AGGREGATION_ASSIGN_USER_INVALID = new ErrorCodeModel(73045, "分管人无效");
    ErrorCodeModel LEAD_AGGREGATION_DEPT_REQUIRED = new ErrorCodeModel(73046, "部门不能为空");
    ErrorCodeModel LEAD_AGGREGATION_DEPT_INVALID = new ErrorCodeModel(73047, "部门无效");
    ErrorCodeModel LEAD_AGGREGATION_SOURCE_AUX_REQUIRED = new ErrorCodeModel(73048, "线索&客户来源不能为空");
    ErrorCodeModel LEAD_AGGREGATION_SOURCE_AUX_INVALID = new ErrorCodeModel(73049, "线索&客户来源无效");
    ErrorCodeModel LEAD_AGGREGATION_CUSTOMER_LEVEL_INVALID = new ErrorCodeModel(73050, "线索&客户等级非法");
    ErrorCodeModel LEAD_AGGREGATION_TRACE_STATUS_INVALID = new ErrorCodeModel(73051, "跟进状态无效");
    ErrorCodeModel LEAD_AGGREGATION_PLATFORM_CONFIG_REQUIRED = new ErrorCodeModel(73052, "平台配置参数不能为空");
    ErrorCodeModel LEAD_AGGREGATION_LAIKE_CLIENT_KEY_REQUIRED = new ErrorCodeModel(73053, "抖音来客APPID不能为空");
    ErrorCodeModel LEAD_AGGREGATION_LAIKE_CLIENT_SECRET_REQUIRED = new ErrorCodeModel(73054, "抖音来客AppSecret不能为空");
    ErrorCodeModel LEAD_AGGREGATION_LAIKE_ACCOUNT_REQUIRED = new ErrorCodeModel(73055, "抖音来客账号ID不能为空");
    ErrorCodeModel LEAD_AGGREGATION_WEBSITE_FIELD_CONFIG_INVALID = new ErrorCodeModel(73056, "官网字段配置无效");
    ErrorCodeModel LEAD_AGGREGATION_WEBSITE_DOMAIN_INVALID = new ErrorCodeModel(73057, "官网白名单域名无效");
    ErrorCodeModel LEAD_AGGREGATION_WEBSITE_DOMAIN_LIMIT = new ErrorCodeModel(73058, "官网白名单最多支持5个域名");
    ErrorCodeModel LEAD_AGGREGATION_PLATFORM_CONFIG_NOT_SUPPORTED = new ErrorCodeModel(73059, "当前来源平台不支持平台配置保存");
    ErrorCodeModel LEAD_AGGREGATION_CLIENT_SECRET_ENCRYPT_FAIL = new ErrorCodeModel(73060, "AppSecret加密失败");
    ErrorCodeModel LEAD_AGGREGATION_CONNECTION_STATUS_INVALID = new ErrorCodeModel(73061, "连接状态非法");
    ErrorCodeModel LEAD_AGGREGATION_WEBSITE_TOKEN_ONLY_SUPPORT_WEBSITE = new ErrorCodeModel(73062, "仅官网来源支持重新生成Token");
    ErrorCodeModel LEAD_AGGREGATION_WEBSITE_EMBED_JS_ONLY_SUPPORT_WEBSITE = new ErrorCodeModel(73063, "仅官网来源支持生成嵌入JS");
    ErrorCodeModel LEAD_AGGREGATION_RESPONSE_STATUS_INVALID = new ErrorCodeModel(73064, "Webhook返回状态配置无效");
    ErrorCodeModel LEAD_AGGREGATION_DOUYIN_TOKEN_FAIL = new ErrorCodeModel(73065, "抖音来客Token获取失败");
    ErrorCodeModel LEAD_AGGREGATION_DOUYIN_API_FAIL = new ErrorCodeModel(73066, "抖音来客接口调用失败");
    ErrorCodeModel LEAD_AGGREGATION_DOUYIN_DECRYPT_FAIL = new ErrorCodeModel(73067, "抖音来客字段解密失败");
    ErrorCodeModel LEAD_AGGREGATION_PULL_CONFIG_REQUIRED = new ErrorCodeModel(73068, "拉取配置缺失");
    ErrorCodeModel LEAD_AGGREGATION_PLATFORM_LEAD_ID_REQUIRED = new ErrorCodeModel(73069, "平台线索ID不能为空");
    ErrorCodeModel LEAD_AGGREGATION_RECEIVE_LEAD_NOT_EXIST = new ErrorCodeModel(73070, "线索聚合原始数据不存在");
    ErrorCodeModel LEAD_AGGREGATION_RAW_PAYLOAD_PARSE_FAIL = new ErrorCodeModel(73071, "线索聚合原始数据解析失败");

    ErrorCodeModel MARKETING_EXHIBITION_PLAN_DELETE_STATUS_INVALID = new ErrorCodeModel(69836, "仅未提交、审核驳回或审批拒绝的参展计划允许删除");
    ErrorCodeModel MARKETING_EXHIBITION_PLAN_DELETE_VISIT_EXIST = new ErrorCodeModel(69837, "当前参展计划已关联拜访记录，不支持删除");
    ErrorCodeModel MARKETING_EXHIBITION_PLAN_ID_EMPTY = new ErrorCodeModel(69838, "参展计划ID不能为空");
    ErrorCodeModel MARKETING_EXHIBITION_PLAN_NOT_EXIST_OR_NO_PERMISSION = new ErrorCodeModel(69839, "参展计划不存在或无权限");
    ErrorCodeModel MARKETING_EXHIBITION_PLAN_SAVE_PARAM_EMPTY = new ErrorCodeModel(69840, "参展计划保存参数不能为空");
    ErrorCodeModel MARKETING_EXHIBITION_PLAN_NAME_EMPTY = new ErrorCodeModel(69841, "计划名称不能为空");
    ErrorCodeModel MARKETING_EXHIBITION_EMPTY = new ErrorCodeModel(69842, "展会不能为空");
    ErrorCodeModel MARKETING_EXHIBITION_SESSION_EMPTY = new ErrorCodeModel(69843, "展会届次不能为空");
    ErrorCodeModel MARKETING_EXHIBITION_OWNER_EMPTY = new ErrorCodeModel(69844, "负责人不能为空");
    ErrorCodeModel MARKETING_EXHIBITION_VISIT_ID_EMPTY = new ErrorCodeModel(69845, "拜访记录ID不能为空");
    ErrorCodeModel MARKETING_EXHIBITION_VISIT_SAVE_PARAM_EMPTY = new ErrorCodeModel(69846, "拜访记录保存参数不能为空");
    ErrorCodeModel MARKETING_EXHIBITION_VISIT_PLAN_EMPTY = new ErrorCodeModel(69847, "参展计划不能为空");
    ErrorCodeModel MARKETING_EXHIBITION_VISIT_TIME_EMPTY = new ErrorCodeModel(69848, "拜访时间不能为空");
    ErrorCodeModel MARKETING_EXHIBITION_SCENE_PHOTO_LIMIT = new ErrorCodeModel(69849, "现场照片最多上传{0}张");
    ErrorCodeModel MARKETING_EXHIBITION_VISIT_CONTACT_EMPTY = new ErrorCodeModel(69850, "至少需要维护1个联系人");
    ErrorCodeModel MARKETING_EXHIBITION_VISIT_CONTACT_NAME_EMPTY = new ErrorCodeModel(69851, "联系人姓名不能为空");
    ErrorCodeModel MARKETING_EXHIBITION_VISIT_CONTACT_GENDER_EMPTY = new ErrorCodeModel(69852, "联系人性别不能为空");
    ErrorCodeModel MARKETING_EXHIBITION_VISIT_NOT_EXIST_OR_NO_PERMISSION = new ErrorCodeModel(69853, "拜访记录不存在或无权限");
    ErrorCodeModel MARKETING_EXHIBITION_VISIT_ARCHIVE_TYPE_INVALID = new ErrorCodeModel(69854, "公司类别不合法");
    ErrorCodeModel MARKETING_EXHIBITION_VISIT_ARCHIVE_TYPE_EMPTY = new ErrorCodeModel(69855, "选择归档档案时公司类别不能为空");
    ErrorCodeModel MARKETING_EXHIBITION_VISIT_ARCHIVE_NOT_EXIST_OR_NO_PERMISSION = new ErrorCodeModel(69856, "归档档案不存在或无权限");
    ErrorCodeModel MARKETING_EXHIBITION_VISIT_VERSION_EMPTY = new ErrorCodeModel(69857, "拜访记录版本号不能为空");
    ErrorCodeModel MARKETING_EXHIBITION_VISIT_VERSION_CONFLICT = new ErrorCodeModel(69858, "拜访记录已被修改，请刷新后重试");
    ErrorCodeModel MARKETING_EXHIBITION_VISIT_FILE_SAVE_FAIL = new ErrorCodeModel(69859, "拜访记录附件保存失败");
    ErrorCodeModel MARKETING_EXHIBITION_VISIT_ARCHIVE_OTHER_NOT_SUPPORT_ID = new ErrorCodeModel(69860, "其他公司类别不支持选择归档档案");
    ErrorCodeModel MARKETING_EXHIBITION_PLAN_SUBMIT_PARAM_EMPTY = new ErrorCodeModel(69861, "参展计划提交参数不能为空");
    ErrorCodeModel MARKETING_EXHIBITION_PLAN_INSTANCE_EMPTY = new ErrorCodeModel(69862, "参展计划审批流程不能为空");
    ErrorCodeModel MARKETING_EXHIBITION_PLAN_SUBMIT_STATUS_INVALID = new ErrorCodeModel(69863, "当前参展计划审批状态不允许提交");
    ErrorCodeModel MARKETING_EXHIBITION_PLAN_SAVE_STATUS_INVALID = new ErrorCodeModel(69864, "当前参展计划审批状态不允许保存");
    ErrorCodeModel MARKETING_EXHIBITION_NOT_EXISTS = new ErrorCodeModel(69876, "展会不存在");
    ErrorCodeModel MARKETING_EXHIBITION_SESSION_NOT_EXISTS = new ErrorCodeModel(69877, "展会届次不存在");
    ErrorCodeModel MARKETING_EXHIBITION_NAME_DUPLICATE = new ErrorCodeModel(69878, "展会名称已存在");
    ErrorCodeModel MARKETING_EXHIBITION_FAVORITED_NOT_DELETE = new ErrorCodeModel(69879, "当前展会已被用户关注，请先修正展会信息，不支持删除后重建");
    ErrorCodeModel MARKETING_EXHIBITION_PLAN_RELATED_NOT_DELETE = new ErrorCodeModel(69880, "当前展会已关联参展计划，不支持删除");
    ErrorCodeModel MARKETING_EXHIBITION_OPTION_INVALID = new ErrorCodeModel(69881, "展会公共选项不存在或类型不匹配");
    ErrorCodeModel MARKETING_EXHIBITION_TAG_INVALID = new ErrorCodeModel(69882, "展会标签不存在或无权限");
    ErrorCodeModel MARKETING_EXHIBITION_SYSTEM_TAG_READONLY = new ErrorCodeModel(69883, "系统标签不允许维护");
    ErrorCodeModel MARKETING_EXHIBITION_TAG_USED_CONFIRM_DELETE = new ErrorCodeModel(69884, "标签已被使用，请确认后删除");
    ErrorCodeModel MARKETING_EXHIBITION_PROVIDER_INVALID = new ErrorCodeModel(69885, "服务商不存在或无权限");
    ErrorCodeModel MARKETING_EXHIBITION_CORRECTION_MAIL_FAILED = new ErrorCodeModel(69886, "展会纠错邮件发送失败");
    ErrorCodeModel MARKETING_EXHIBITION_PARAM_EMPTY = new ErrorCodeModel(69887, "展会参数不能为空");
    ErrorCodeModel MARKETING_EXHIBITION_VERSION_EMPTY = new ErrorCodeModel(69888, "展会版本号不能为空");
    ErrorCodeModel MARKETING_EXHIBITION_VERSION_CONFLICT = new ErrorCodeModel(69889, "展会已被修改，请刷新后重试");
    ErrorCodeModel MARKETING_EXHIBITION_SESSION_VERSION_EMPTY = new ErrorCodeModel(69890, "展会届次版本号不能为空");
    ErrorCodeModel MARKETING_EXHIBITION_SESSION_VERSION_CONFLICT = new ErrorCodeModel(69891, "展会届次已被修改，请刷新后重试");
    ErrorCodeModel MARKETING_EXHIBITION_SESSION_TIME_INVALID = new ErrorCodeModel(69892, "展会届次开始时间不能晚于结束时间");
    ErrorCodeModel MARKETING_EXHIBITION_SESSION_PLAN_RELATED_NOT_DELETE = new ErrorCodeModel(69893, "当前届次已关联参展计划，不支持删除");
    ErrorCodeModel MARKETING_EXHIBITION_MINE_NOT_FAVORITED = new ErrorCodeModel(69894, "当前展会未加入我的展会");
    ErrorCodeModel MARKETING_EXHIBITION_CURRENCY_INVALID = new ErrorCodeModel(69895, "币别信息不完整或无效");
    ErrorCodeModel MARKETING_EXHIBITION_CORRECTION_ERROR_TYPE_INVALID = new ErrorCodeModel(69896, "展会纠错类型不合法");
    ErrorCodeModel MARKETING_EXHIBITION_LOCATION_INVALID = new ErrorCodeModel(69897, "展会地点信息不合法");
    ErrorCodeModel MARKETING_EXHIBITION_PROVIDER_REL_NOT_EXISTS = new ErrorCodeModel(69898, "服务商维护记录不存在");
    ErrorCodeModel MARKETING_EXHIBITION_PROVIDER_DETAIL_NO_PERMISSION = new ErrorCodeModel(69899, "无权查看服务商维护记录");
    ErrorCodeModel MARKETING_EXHIBITION_CARD_OCR_FILE_ID_EMPTY = new ErrorCodeModel(69865, "名片文件ID不能为空");
    ErrorCodeModel MARKETING_EXHIBITION_CARD_OCR_DISABLED = new ErrorCodeModel(69866, "名片OCR功能未启用");
    ErrorCodeModel MARKETING_EXHIBITION_CARD_OCR_FILE_NOT_EXIST = new ErrorCodeModel(69867, "名片文件不存在或已删除");
    ErrorCodeModel MARKETING_EXHIBITION_CARD_OCR_FILE_NO_PERMISSION = new ErrorCodeModel(69868, "名片文件无权限识别");
    ErrorCodeModel MARKETING_EXHIBITION_CARD_OCR_FILE_TYPE_INVALID = new ErrorCodeModel(69869, "名片OCR仅支持jpg、jpeg、png、webp图片");
    ErrorCodeModel MARKETING_EXHIBITION_CARD_OCR_FILE_SIZE_LIMIT = new ErrorCodeModel(69870, "名片图片大小不能超过{0}MB");
    ErrorCodeModel MARKETING_EXHIBITION_CARD_OCR_AI_FAILED = new ErrorCodeModel(69872, "{0}");
    ErrorCodeModel MARKETING_EXHIBITION_CARD_OCR_SERVICE_ERROR = new ErrorCodeModel(69874, "名片OCR识别失败，请手动录入或重新拍照");
    ErrorCodeModel MARKETING_EXHIBITION_CARD_OCR_RESULT_EMPTY = new ErrorCodeModel(69875, "名片OCR未识别到有效信息，请手动录入或重新拍照");
    /**
     * 展会营销段 69836-69899 已用满，69900 起为 EdmUmailErrorCode 占用，新码顺延全文件最大值之后。
     */
    ErrorCodeModel MARKETING_EXHIBITION_VISIT_CONTACT_TYPE_EMPTY = new ErrorCodeModel(73072, "更多联系方式中存在未选择类型的条目，请选择联系方式类型");


    @Override
    void empty();


}
