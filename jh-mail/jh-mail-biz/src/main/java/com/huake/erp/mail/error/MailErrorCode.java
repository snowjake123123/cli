package com.huake.erp.mail.error;

import com.huake.erp.model.base.msg.BaseErrorCode;
import com.huake.erp.model.base.response.ErrorCodeModel;

public interface MailErrorCode extends BaseErrorCode {

    ErrorCodeModel MAIL_ACCOUNT_EXIST = new ErrorCodeModel(60000, "邮箱账号已存在");
    ErrorCodeModel MAIL_ACCOUNT_NO_EXIST = new ErrorCodeModel(60001, "邮箱账号不存在");
    ErrorCodeModel MAIL_ACCOUNT_TYPE_ERROR = new ErrorCodeModel(60002, "邮箱账号业务类型错误");
    ErrorCodeModel MAIL_ACCOUNT_CLEAR_CYCLE_NOT_NULL = new ErrorCodeModel(60003, "邮箱清理周期不能为空");

    ErrorCodeModel MAIL_SETTING_EXIST = new ErrorCodeModel(60004, "邮箱设置信息已存在");
    ErrorCodeModel MAIL_SETTING_NO_EXIST = new ErrorCodeModel(60005, "邮箱设置信息不存在");
    ErrorCodeModel MAIL_SETTING_CLEAN_CYCLE_INVALID = new ErrorCodeModel(60006, "邮箱清理周期不合法");

    ErrorCodeModel MAIL_BUILD_IN_CANNOT_EDIT = new ErrorCodeModel(60007, "系统预置数据不支持修改和删除");
    ErrorCodeModel CAN_NOT_SAVE_DEL_DRAFT_MAIL = new ErrorCodeModel(60008, "已删除的邮件不能保存|发送");
    ErrorCodeModel MAIL_BLACK_EXIST = new ErrorCodeModel(60009, "邮箱地址已存在黑名单，无需再次添加");

    ErrorCodeModel MAIL_ACCOUNT_ARCHIVE_EXIST = new ErrorCodeModel(60010, "当前邮箱地址已被建档");
    ErrorCodeModel MAIL_BRAND_IN_USE = new ErrorCodeModel(60011, "品牌邮箱已被邮箱账号引用，无法编辑或删除");
    ErrorCodeModel MAIL_ACCOUNT_ENABLED_IN_OTHER_ORG =
            new ErrorCodeModel(60012, "该邮箱已在其他组织中启用，请先在原组织停用后再操作。");


    ErrorCodeModel MAIL_BRAND_EXIST = new ErrorCodeModel(60100, "品牌邮箱已存在");
    ErrorCodeModel MAIL_BRAND_NO_EXIST = new ErrorCodeModel(60101, "品牌邮箱不存在");

    ErrorCodeModel MAIL_TEMPLATE_EXIST = new ErrorCodeModel(60200, "邮箱模板已存在");
    ErrorCodeModel MAIL_TEMPLATE_NO_EXIST = new ErrorCodeModel(60201, "邮箱模板不存在");

    ErrorCodeModel MAIL_SIGN_EXIST = new ErrorCodeModel(60202, "邮箱签名已存在");
    ErrorCodeModel MAIL_SIGN_NO_EXIST = new ErrorCodeModel(60203, "邮箱签名不存在");
    ErrorCodeModel MAIL_ACCOUNT_NOT_NULL = new ErrorCodeModel(60204, "个人模板|个人签名邮箱账号不能为空");
    ErrorCodeModel MAIL_INFO_NO_EXIST = new ErrorCodeModel(60300, "邮件信息不存在");
    ErrorCodeModel MAIL_MARK_TYPE_ERROR = new ErrorCodeModel(60301, "邮件标记类型错误");
    ErrorCodeModel MAIL_DISPENSE_ACCOUNT_ERROR = new ErrorCodeModel(60302, "分发的邮箱账号不存在");
    ErrorCodeModel MAIL_ACCOUNT_NO_NULL = new ErrorCodeModel(60303, "邮箱账号不能为空");
    ErrorCodeModel MAIL_DISPENSE_ERROR = new ErrorCodeModel(60304, "被分发的邮件不存在");
    ErrorCodeModel MAIL_DISPENSE_OWNER_ERROR = new ErrorCodeModel(60305, "邮件不能分发给自己");
    ErrorCodeModel MAIL_SEND_ERROR = new ErrorCodeModel(60306, "邮件发送失败");
    ErrorCodeModel UNDO_MAIL_DISPENSE_ERROR = new ErrorCodeModel(60307, "邮件没有分发|归并记录，无需撤销分发|归并");
    ErrorCodeModel MAIL_TIME_CANNOT_NULL = new ErrorCodeModel(60308, "请设置邮件定时发送时间");
    ErrorCodeModel MAIL_TIME_NOT_INVALID = new ErrorCodeModel(60309, "请设置邮件定时发送时间为未来时间");
    ErrorCodeModel MAIL_TIMED_SEND_ALREADY = new ErrorCodeModel(60310, "定时邮件已成功发送，无法修改发送时间");
    ErrorCodeModel MAIL_RECEIPT_NOT_ENABLE = new ErrorCodeModel(60311, "该邮件未开启已读回执");
    ErrorCodeModel MAIL_REPLAY_MAIL_ID_CANNOT_BE_EMPTY = new ErrorCodeModel(60312, "回复邮件时 被回复邮件id不能为空");


    ErrorCodeModel MAIL_DRAFT_HAS_SEND = new ErrorCodeModel(60314, "邮件已发送成功，无需重复发送");
    ErrorCodeModel MAIL_SEND_LOCKED = new ErrorCodeModel(60315, "邮件正在保存或发送，无需重复操作");
    ErrorCodeModel MASS_SINGLE_SHOW_EXCEED_LIMIT = new ErrorCodeModel(60316, "群发单显单次最多发送100个地址");
    ErrorCodeModel MASS_SINGLE_SHOW_QUOTA_INSUFFICIENT = new ErrorCodeModel(60317, "该邮箱账号目标日期的群发单显额度不足");
    ErrorCodeModel MASS_SINGLE_SHOW_ACCOUNT_FORBIDDEN = new ErrorCodeModel(60318, "无权使用该组织下的邮箱账号");
    ErrorCodeModel MASS_SINGLE_SHOW_IDEMPOTENCY_CONFLICT = new ErrorCodeModel(60319, "群发单显请求幂等标识已被不同内容使用");
    ErrorCodeModel MASS_SINGLE_SHOW_TASK_STARTED = new ErrorCodeModel(60320, "群发单显任务已开始，不能取消或修改");
    ErrorCodeModel MASS_SINGLE_SHOW_TASK_CANCELLED = new ErrorCodeModel(60321, "群发单显任务已取消");
    ErrorCodeModel MASS_SINGLE_SHOW_TASK_VERSION_CONFLICT = new ErrorCodeModel(60322, "群发单显任务版本已变化，请刷新后重试");
    ErrorCodeModel MASS_SINGLE_SHOW_TASK_NOT_EDITABLE = new ErrorCodeModel(60323, "当前群发单显任务不可编辑");
    ErrorCodeModel MASS_SINGLE_SHOW_DIRECT_UNSUPPORTED = new ErrorCodeModel(60324, "免登录直发接口不支持群发单显");
    ErrorCodeModel MASS_SINGLE_SHOW_QUOTA_INCONSISTENT = new ErrorCodeModel(60325, "群发单显额度账本异常，请联系管理员");
    ErrorCodeModel MASS_SINGLE_SHOW_RECIPIENTS_EMPTY = new ErrorCodeModel(60326, "群发单显收件地址不能为空");
    ErrorCodeModel MASS_SINGLE_SHOW_OPERATION_CONFLICT = new ErrorCodeModel(60327, "任务变更幂等标识已被不同内容使用");
    ErrorCodeModel MASS_SINGLE_SHOW_REQUEST_ID_REQUIRED = new ErrorCodeModel(60328, "群发单显请求幂等标识不能为空");
    ErrorCodeModel MASS_SINGLE_SHOW_ACCOUNT_BUSY = new ErrorCodeModel(60329,
            "该邮箱存在未完成的群发单显任务，请先取消未开始任务或等待发送结束后再修改或删除");
    ErrorCodeModel MASS_SINGLE_SHOW_ACCOUNT_UNAVAILABLE = new ErrorCodeModel(60330,
            "邮箱账号已禁用或未开启服务器同步，无法提交群发单显");

    /**
     * 发送前附件读取或组装失败，需检查附件后重试。
     */
    ErrorCodeModel MAIL_ATTACHMENT_READ_FAILED = new ErrorCodeModel(60331, "附件读取失败，请检查附件后重试");

    ErrorCodeModel MAIL_CONNECTION_ERROR = new ErrorCodeModel(60400, "邮箱服务器连接失败");
    ErrorCodeModel MAIL_AUTH_ERROR = new ErrorCodeModel(60401, "请检查品牌邮箱、密码（授权码）或邮箱账号是否正确");
    ErrorCodeModel MAIL_SMTP_CONNECTION_ERROR = new ErrorCodeModel(60402, "邮箱SMTP服务器连接失败");
    ErrorCodeModel MAIL_HOST_POP3_ERROR = new ErrorCodeModel(60403, "邮件接收协议请优先选择IMAP");
    ErrorCodeModel MAIL_RECEIVE_UNKNOWN_HOST_ERROR = new ErrorCodeModel(60404, "邮件接收服务器域名错误,请检查品牌邮箱配置信息");
    ErrorCodeModel MAIL_RECEIVE_UNKNOWN_PORT_ERROR = new ErrorCodeModel(60405, "邮件接收端口号错误,请检查品牌邮箱配置信息");
    ErrorCodeModel MAIL_SEND_UNKNOWN_HOST_ERROR = new ErrorCodeModel(60406, "邮件SMTP服务器域名错误,请检查品牌邮箱配置信息");
    ErrorCodeModel MAIL_SEND_UNKNOWN_PORT_ERROR = new ErrorCodeModel(60407, "邮件SMTP端口号错误,请检查品牌邮箱配置信息");
    ErrorCodeModel MAIL_FOLDER_NOT_SUPPORT = new ErrorCodeModel(60408, "pop3协议不支持收取发件箱邮件");
    ErrorCodeModel MAIL_FOLDER_NOT_FOUND = new ErrorCodeModel(60409, "未找到邮箱文件夹");
    // 2025/12/12 待处理国际化
    ErrorCodeModel MAIL_FOLDER_NO_EXIST = new ErrorCodeModel(60410, "邮件文件夹不存在");
    ErrorCodeModel MAIL_FOLDER_INIT_ERROR = new ErrorCodeModel(60412, "邮件文件夹初始化失败");
    ErrorCodeModel MAIL_FOLDER_NON = new ErrorCodeModel(60413, "请指定邮箱文件夹");
    ErrorCodeModel MAIL_UNSUPPORTED_DISPENSE_TYPE = new ErrorCodeModel(60414, "不支持的分发类型");
    ErrorCodeModel MAIL_RECEIVE_CONNECT_TIMEOUT_ERROR = new ErrorCodeModel(60416, "邮件接受服务器连接超时，请检查品牌邮箱配置信息或稍后再试");
    ErrorCodeModel MAIL_SEND_CONNECT_TIMEOUT_ERROR = new ErrorCodeModel(60417, "发送服务器测试超时,请检查品牌邮箱配置信息或稍后再试");

    ErrorCodeModel MAIL_FLAG_NOT_EMPTY = new ErrorCodeModel(60500, "请选择需要标记的邮件");
    ErrorCodeModel MAIL_FLAG_NOT_EXIST = new ErrorCodeModel(60501, "所选邮件不存在");
    ErrorCodeModel MAIL_FLAG_FAILED = new ErrorCodeModel(60502, "邮件标记失败");

    ErrorCodeModel E60511 = new ErrorCodeModel(60511, "发件人是该{0}的联系人，不能归并");
    ErrorCodeModel E60512 = new ErrorCodeModel(60512, "暂不支持其他协议");
    ErrorCodeModel E60514 = new ErrorCodeModel(60514, "分发/归并根邮件禁止删除！");
    ErrorCodeModel E60516 = new ErrorCodeModel(60516, "被分发/被归并邮件只可以退回，不允许删除！");
    ErrorCodeModel E60517 = new ErrorCodeModel(60517, "exchange协议暂不支持");
    ErrorCodeModel E60518 = new ErrorCodeModel(60518, "【{0}】该协议暂不支持");
    ErrorCodeModel E60521 = new ErrorCodeModel(60521, "getChan异常");
    ErrorCodeModel E60522 = new ErrorCodeModel(60522, "邮件帐户无效");
    ErrorCodeModel E60523 = new ErrorCodeModel(60523, "邮件文件夹信息为空");
    ErrorCodeModel E60524 = new ErrorCodeModel(60524, "邮件身份验证信息为空");
    ErrorCodeModel E60525 = new ErrorCodeModel(60525, "某些邮件的分发类型为空");
    ErrorCodeModel E60526 = new ErrorCodeModel(60526, "接收邮件异常{0}");
    ErrorCodeModel E60527 = new ErrorCodeModel(60527, "searchMailByUid邮件异常");
    ErrorCodeModel E60528 = new ErrorCodeModel(60528, "通过messageId查询邮件信息失败");
    ErrorCodeModel E60529 = new ErrorCodeModel(60529, "通过messageId查询邮件基础信息失败{0}");


    ErrorCodeModel E60549 = new ErrorCodeModel(60549, "草稿邮件不存在");
    ErrorCodeModel E60550 = new ErrorCodeModel(60550, "草稿邮件已发送，无需重复发送");

    ErrorCodeModel MAIL_ATTACHMENT_NAME_INVALID = new ErrorCodeModel(60551, "文件名无效请重新输入");

}
