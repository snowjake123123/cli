package com.huake.erp.model.base.msg;

import com.huake.erp.model.base.response.ErrorCodeModel;

/**
 * UMail邮件营销错误码定义
 * 错误码范围：69900-69999  和  73000-7399
 *
 * 新增错误码时，以数字错误码为 key，同步配置中英文文案：
 * 中文：huake-erp-starter/src/main/resources/i18n/error-code/edmumail.properties
 * 英文：huake-erp-starter/src/main/resources/i18n/error-code/edmumail_en.properties
 *
 * @author lwk
 * @since 2025-03-16
 */
public interface EdmUmailErrorCode extends BaseErrorCode {

    ErrorCodeModel CAMPAIGN_SEND_TIME_EXPIRED_RESET_REQUIRED = new ErrorCodeModel(73000, "当前时间已超过定时发送时间，请重新设置");
    ErrorCodeModel CAMPAIGN_OPERATE_CONFLICT = new ErrorCodeModel(73001, "活动操作中，请稍后重试");
    ErrorCodeModel CAMPAIGN_SEND_FINISHED_CANNOT_STOP = new ErrorCodeModel(73002, "活动存在已完成任务，不能结束");
    ErrorCodeModel CAMPAIGN_SMART_OPTIMIZE_TRACE_REQUIRED = new ErrorCodeModel(73003, "开启智能优选前必须先开启追踪");

    ErrorCodeModel DOMAIN_NOT_EXIST = new ErrorCodeModel(69900, "域名不存在");
    ErrorCodeModel DOMAIN_ALREADY_EXIST = new ErrorCodeModel(69901, "域名已存在");
    ErrorCodeModel DOMAIN_VERIFY_FAILED = new ErrorCodeModel(69902, "域名验证失败");
    ErrorCodeModel DOMAIN_DELETE_FAILED = new ErrorCodeModel(69903, "域名删除失败");
    ErrorCodeModel DOMAIN_VERIFIED = new ErrorCodeModel(69904, "域名已验证通过，不可删除");
    ErrorCodeModel DOMAIN_HAS_ACCOUNT = new ErrorCodeModel(69905, "域名下存在账号，不可删除");
    ErrorCodeModel DOMAIN_NOT_VERIFIED = new ErrorCodeModel(69906, "域名未验证通过，无法创建账号");
    ErrorCodeModel DOMAIN_NOT_SYNC_TO_UMAIL = new ErrorCodeModel(69907, "域名未同步到UMail平台");
    ErrorCodeModel DOMAIN_FORMAT_IS_INVALID = new ErrorCodeModel(69908, "域名格式不正确，请检查拼写");
    ErrorCodeModel DOMAIN_SETTING_ERROR = new ErrorCodeModel(69909, "域名配置失败");

    ErrorCodeModel ACCOUNT_NOT_EXIST = new ErrorCodeModel(69910, "账号不存在");
    ErrorCodeModel ACCOUNT_ALREADY_EXIST = new ErrorCodeModel(69911, "账号已存在");
    ErrorCodeModel ACCOUNT_FORMAT_ERROR = new ErrorCodeModel(69912, "账号格式错误");
    ErrorCodeModel ACCOUNT_PASSWORD_ERROR = new ErrorCodeModel(69913, "密码格式错误");
    ErrorCodeModel ACCOUNT_OPERATE_ERROR = new ErrorCodeModel(69914, "账号操作失败");
    ErrorCodeModel ACCOUNT_ADD_ERROR_NOT_VERIFIED = new ErrorCodeModel(69915, "域名需要验证之后才能添加");
    ErrorCodeModel SYSTEM_DOMAIN_NOT_CONFIGURED = new ErrorCodeModel(69916, "系统域名不存在，请先配置");
    ErrorCodeModel SYSTEM_DOMAIN_VERIFY_FAILED = new ErrorCodeModel(69917, "系统域名校验未通过，请检查配置");
    ErrorCodeModel CUSTOM_DOMAIN_VERIFY_FAILED = new ErrorCodeModel(69918, "自定义域名无效，请检查域名配置");


    ErrorCodeModel TEMPLATE_NOT_EXIST = new ErrorCodeModel(69920, "模板不存在");
    ErrorCodeModel TEMPLATE_BUILDIN_NOT_EDIT = new ErrorCodeModel(69922, "推荐模板不可编辑");
    ErrorCodeModel TEMPLATE_BUILDIN_NOT_DELETE = new ErrorCodeModel(69923, "推荐模板不可删除");
    ErrorCodeModel TEMPLATE_OPERATE_ERROR = new ErrorCodeModel(69924, "模板操作失败");
    ErrorCodeModel GROUP_SELECT_ERROR = new ErrorCodeModel(69925, "客群查询失败");
    ErrorCodeModel CAMPAIGN_SCHEDULED_CONFIG_INCOMPLETE = new ErrorCodeModel(69926, "请完善定时发送时间和收件时区配置");

    ErrorCodeModel GROUP_NOT_EXIST = new ErrorCodeModel(69930, "客群不存在");
    ErrorCodeModel GROUP_IS_EMPTY = new ErrorCodeModel(69932, "客群成员为空");
    ErrorCodeModel GROUP_SELECT_FILTER_FAIL = new ErrorCodeModel(69933, "客户筛选失败");
    ErrorCodeModel GROUP_EMAIL_FORMAT_ERROR = new ErrorCodeModel(69934, "邮箱格式错误");
    ErrorCodeModel GROUP_IMPORT_FILE_EMPTY = new ErrorCodeModel(69935, "导入文件为空");
    ErrorCodeModel GROUP_IMPORT_FAIL = new ErrorCodeModel(69936, "客群导入失败");
    ErrorCodeModel GROUP_SAVE_ERROR = new ErrorCodeModel(69937, "客群保存失败");
    ErrorCodeModel IMPORT_EMAIL_NOT_EMPTY = new ErrorCodeModel(69938, "邮件地址不能为空");
    ErrorCodeModel IMPORT_EXCEL_ERROR = new ErrorCodeModel(69939, "Excel文件读取失败");

    ErrorCodeModel GROUP_MEMBER_LIMIT_EXCEEDED = new ErrorCodeModel(69927, "客群成员数不能超过5万");
    ErrorCodeModel GROUP_DYNAMIC_HITS_EXCEED_LIMIT = new ErrorCodeModel(69919, "动态客群命中客户数超过5万限制，请收缩筛选条件");

    ErrorCodeModel CAMPAIGN_NOT_EXIST = new ErrorCodeModel(69940, "营销活动不存在");
    ErrorCodeModel CAMPAIGN_NAME_EXIST = new ErrorCodeModel(69941, "营销活动名称已存在");
    ErrorCodeModel CAMPAIGN_STATUS_ERROR = new ErrorCodeModel(69942, "营销活动状态错误");
    ErrorCodeModel CAMPAIGN_TEMPLATE_EMPTY = new ErrorCodeModel(69943, "营销活动模板不能为空");
    ErrorCodeModel CAMPAIGN_RECIPIENT_EMPTY = new ErrorCodeModel(69944, "营销活动收件人不能为空");
    ErrorCodeModel CAMPAIGN_SEND_TIME_ERROR = new ErrorCodeModel(69945, "发送时间不能早于当前时间");
    ErrorCodeModel AB_TEST_RATIO_INVALID = new ErrorCodeModel(69946, "AB测试比例无效，比例总和必须为100%");
    ErrorCodeModel CAMPAIGN_AB_TEMPLATE_COUNT_ERROR = new ErrorCodeModel(69947, "AB测试模板数量不能少于2个");
    ErrorCodeModel CAMPAIGN_SEND_ACCOUNT_ERROR = new ErrorCodeModel(69948, "发送账号配置错误");
    ErrorCodeModel CAMPAIGN_STATUS_NOT_ALLOW = new ErrorCodeModel(69949, "当前状态不允许此操作");
    ErrorCodeModel CAMPAIGN_GROUP_EMPTY = new ErrorCodeModel(69950, "请选择至少一个客群");
    ErrorCodeModel CAMPAIGN_SENDING_CANNOT_DELETE = new ErrorCodeModel(69951, "请先暂停营销活动");
    ErrorCodeModel CAMPAIGN_TEST_EMAIL_EXCEED = new ErrorCodeModel(69952, "最多可添加5个邮箱地址");
    ErrorCodeModel CAMPAIGN_TEST_EMAIL_FORBIDDEN = new ErrorCodeModel(69953, "禁止使用正式收件人邮箱，请更换为内部测试邮箱");
    ErrorCodeModel CAMPAIGN_BALANCE_INSUFFICIENT = new ErrorCodeModel(69954, "剩余营销数不足无法发送，请及时充值");
    ErrorCodeModel CAMPAIGN_DELETE_NO_PERMISSION = new ErrorCodeModel(69955, "仅创建人及其上级可删除");
    ErrorCodeModel CAMPAIGN_DOMAIN_INVALID = new ErrorCodeModel(69956, "活动关联的域名已被删除，请重新配置");
    ErrorCodeModel CAMPAIGN_ACCOUNT_INVALID = new ErrorCodeModel(69957, "活动关联的发件账号已被删除，请重新配置");
    ErrorCodeModel CAMPAIGN_TEMPLATE_COUNT_INVALID = new ErrorCodeModel(69958, "未开启AB测试时仅允许1个模板，开启AB测试时需配置2至3个模板");
    ErrorCodeModel CAMPAIGN_ACCESS_NO_PERMISSION = new ErrorCodeModel(69959, "仅创建人及其上级可查看或操作");


    ErrorCodeModel UMAIL_API_CONNECT_FAILED = new ErrorCodeModel(69960, "UMail API请求异常");
    ErrorCodeModel UMAIL_API_AUTH_FAILED = new ErrorCodeModel(69961, "UMail API认证失败");
    ErrorCodeModel UMAIL_API_TIMEOUT = new ErrorCodeModel(69962, "UMail API请求超时");
    ErrorCodeModel UMAIL_API_RESPONSE_ERROR = new ErrorCodeModel(69963, "UMail API响应错误");
    ErrorCodeModel UMAIL_TASK_CREATE_FAILED = new ErrorCodeModel(69964, "UMail任务创建失败");
    ErrorCodeModel UMAIL_TEMPLATE_UPLOAD_FAILED = new ErrorCodeModel(69965, "UMail模板上传失败");
    ErrorCodeModel UMAIL_LIST_CREATE_FAILED = new ErrorCodeModel(69966, "UMail联系人分类创建失败");
    ErrorCodeModel UMAIL_API_ERROR = new ErrorCodeModel(69967, "UMail API调用失败");
    ErrorCodeModel CAMPAIGN_DELAY_PERIOD_ERROR = new ErrorCodeModel(69968, "延迟发送时间必须大于0分钟");
    ErrorCodeModel CAMPAIGN_TARGET_EXCLUSIVE_INVALID = new ErrorCodeModel(69969, "客群和收件人只能选择一种");


    ErrorCodeModel STAT_SYNC_FAILED = new ErrorCodeModel(69970, "统计同步失败");
    ErrorCodeModel STAT_QUERY_FAILED = new ErrorCodeModel(69971, "统计查询失败");
    ErrorCodeModel CAMPAIGN_NAME_EMPTY = new ErrorCodeModel(69972, "活动主题不能为空");
    ErrorCodeModel CAMPAIGN_NAME_LENGTH_INVALID = new ErrorCodeModel(69973, "活动主题长度不能超过20个字符");
    ErrorCodeModel CAMPAIGN_TARGET_REQUIRED = new ErrorCodeModel(69974, "请至少选择一个客群或收件人");
    ErrorCodeModel CAMPAIGN_SEND_TIME_TYPE_INVALID = new ErrorCodeModel(69975, "发送方式配置不正确");
    ErrorCodeModel CAMPAIGN_RECIPIENT_TIME_ZONE_INVALID = new ErrorCodeModel(69976, "收件时区配置不正确");
    ErrorCodeModel CAMPAIGN_REPLY_ADDRESS_INVALID = new ErrorCodeModel(69977, "回复地址格式不正确");
    ErrorCodeModel CAMPAIGN_SENDER_ADDRESS_INVALID = new ErrorCodeModel(69978, "发件人邮箱格式不正确");
    ErrorCodeModel CAMPAIGN_SENDER_ADDRESS_SCOPE_INVALID = new ErrorCodeModel(69979, "发件人邮箱不在已选发送账号范围内");
    ErrorCodeModel CAMPAIGN_SENDER_NAME_EMPTY = new ErrorCodeModel(69980, "发件人昵称不能为空");
    ErrorCodeModel CAMPAIGN_TEMPLATE_SUBJECT_EMPTY = new ErrorCodeModel(69981, "邮件主题不能为空");
    ErrorCodeModel CAMPAIGN_TEMPLATE_SUBJECT_LENGTH_INVALID = new ErrorCodeModel(69982, "邮件主题长度不能超过100个字符");
    ErrorCodeModel CAMPAIGN_TEMPLATE_CONTENT_EMPTY = new ErrorCodeModel(69983, "邮件内容不能为空");
    ErrorCodeModel CAMPAIGN_SEND_SPEED_INVALID = new ErrorCodeModel(69984, "发送速度仅支持100到75000之间的整数");
    ErrorCodeModel CAMPAIGN_SMART_OPTIMIZE_AB_REQUIRED = new ErrorCodeModel(69985, "开启智能优选前必须先开启A/B测试");
    ErrorCodeModel CAMPAIGN_SMART_EVALUATE_COUNT_INVALID = new ErrorCodeModel(69986, "智能优选每隔N封仅支持大于0的6位整数");
    ErrorCodeModel CAMPAIGN_SMART_EVALUATE_COUNT_TOO_LARGE = new ErrorCodeModel(69987, "智能优选每隔N封必须小于目标收件人数");
    ErrorCodeModel CAMPAIGN_SMART_KEEP_TEMPLATE_INVALID = new ErrorCodeModel(69988, "智能优选保留模板数必须小于当前模板数");
    ErrorCodeModel CAMPAIGN_DOMAIN_CONFIG_INVALID = new ErrorCodeModel(69989, "发送域名配置不正确");
    ErrorCodeModel CAMPAIGN_ACCOUNT_CONFIG_INVALID = new ErrorCodeModel(69990, "发送账号配置不正确");
    ErrorCodeModel CAMPAIGN_VARIABLE_CONFIG_INVALID = new ErrorCodeModel(69991, "模板变量配置不正确");
    ErrorCodeModel CAMPAIGN_OPERATION_ERROR = new ErrorCodeModel(69992, "营销活动操作类型错误");
    ErrorCodeModel CAMPAIGN_SAVE_STEP_EMPTY = new ErrorCodeModel(69993, "请至少保存一个步骤");
    ErrorCodeModel CAMPAIGN_BASIC_INFO_NOT_SAVED_FOR_CONTENT = new ErrorCodeModel(69994, "基本信息未保存，内容编辑无法保存");
    ErrorCodeModel CAMPAIGN_BASIC_INFO_NOT_SAVED_FOR_SEND = new ErrorCodeModel(69995, "基本信息未保存，发送设置无法保存");
    ErrorCodeModel CAMPAIGN_CONTENT_EDIT_NOT_SAVED_FOR_SEND = new ErrorCodeModel(69996, "内容编辑未保存，发送设置无法保存");
    ErrorCodeModel CAMPAIGN_TEMPLATE_RECORD_ID_REQUIRED = new ErrorCodeModel(69997, "活动模板ID不能为空");
    ErrorCodeModel CAMPAIGN_TEMPLATE_RECORD_INVALID = new ErrorCodeModel(69998, "活动模板不存在或不属于当前活动");
    ErrorCodeModel UMAIL_TEMPLATE_REVIEW_REJECTED = new ErrorCodeModel(69999, "模板检测未通过，请修改模板内容后重试");

}
