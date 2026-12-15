package com.huake.erp.model.base.msg;

import com.huake.erp.model.base.response.ErrorCodeModel;

/**
 * 企业微信集成错误码：1000001 起。
 *
 * <p>错误码是接口对外的稳定契约；中文文案仅作为未加载国际化资源时的回退值，
 * 实际响应由 {@code i18n/error-code/wecom*.properties} 中同编码的消息覆盖。</p>
 *
 * 新增错误码时，以数字错误码为 key，同步配置中英文文案：
 * 中文：huake-erp-starter/src/main/resources/i18n/error-code/wecom.properties
 * 英文：huake-erp-starter/src/main/resources/i18n/error-code/wecom_en.properties
 *
 * @author sunxk
 * @since 2026-08-04
 */
public interface WecomErrorCode extends BaseErrorCode {

    /*********************** application and organization binding: 1000001-1000010 **********************/
    ErrorCodeModel CORP_APP_BOUND_BY_OTHER_TENANT = new ErrorCodeModel(1000002, "该企微组织已绑定其他ERP租户");
    ErrorCodeModel CORP_APP_UNAVAILABLE = new ErrorCodeModel(1000003, "企微应用不可用，不能创建绑定");
    ErrorCodeModel ERP_ORG_ALREADY_BOUND = new ErrorCodeModel(1000004, "ERP组织已绑定企微组织");
    ErrorCodeModel SYNC_TASK_NOT_FOUND = new ErrorCodeModel(1000005, "企微同步任务不存在");
    ErrorCodeModel ORG_BIND_NOT_ACTIVE = new ErrorCodeModel(1000006, "企微组织绑定未激活");
    ErrorCodeModel CORP_APP_NOT_FOUND = new ErrorCodeModel(1000007, "企微应用配置不存在");
    ErrorCodeModel CALLBACK_ADDRESS_NOT_FOUND = new ErrorCodeModel(1000008, "企微回调地址不存在");
    ErrorCodeModel ORG_BIND_NOT_FOUND = new ErrorCodeModel(1000009, "ERP组织企微绑定不存在");
    ErrorCodeModel CURRENT_TENANT_NOT_FOUND = new ErrorCodeModel(1000010, "未获取到当前租户");

    /*********************** internal employee and login: 1000011-1000020 ******************************/
    ErrorCodeModel ERP_USER_INVALID = new ErrorCodeModel(1000011, "当前ERP用户不存在、未在当前组织任职或已停用");
    ErrorCodeModel ERP_USER_ALREADY_BOUND = new ErrorCodeModel(1000012, "该ERP用户已确认绑定其他企微成员");
    ErrorCodeModel INTERNAL_USER_ALREADY_BOUND = new ErrorCodeModel(1000014, "该企微成员已绑定ERP用户");
    ErrorCodeModel INTERNAL_USER_NOT_FOUND = new ErrorCodeModel(1000015, "企微内部员工不存在");
    ErrorCodeModel INTERNAL_USER_BIND_NOT_FOUND = new ErrorCodeModel(1000016, "企微员工ERP绑定关系不存在");
    ErrorCodeModel INTERNAL_USER_NOT_SYNCED_OR_INACTIVE = new ErrorCodeModel(1000018, "企微成员未同步或已离职");
    ErrorCodeModel INTERNAL_USER_NOT_CONFIRMED = new ErrorCodeModel(1000019, "企微成员未完成ERP身份确认");
    ErrorCodeModel ERP_USER_INACTIVE = new ErrorCodeModel(1000020, "ERP用户已停用或离职");

    /*********************** callback and external contact: 1000021-1000030 ****************************/
    ErrorCodeModel CALLBACK_SIGNATURE_INVALID = new ErrorCodeModel(1000021, "企微回调验签失败");
    ErrorCodeModel INTERNAL_USER_BIND_INVALID = new ErrorCodeModel(1000024, "企微成员绑定关系已失效");
    ErrorCodeModel IDEMPOTENCY_KEY_REQUIRED = new ErrorCodeModel(1000025, "Idempotency-Key不能为空");
    ErrorCodeModel EXTERNAL_FOLLOW_USER_NOT_FOUND = new ErrorCodeModel(1000026, "指定企微跟进人不存在");
    ErrorCodeModel EXTERNAL_FOLLOW_USER_NOT_CONFIRMED = new ErrorCodeModel(1000027, "企微跟进人尚未确认绑定ERP用户");
    ErrorCodeModel EXTERNAL_CUSTOMER_NOT_FOUND = new ErrorCodeModel(1000029, "企微客户不存在");
    ErrorCodeModel SYNC_TASK_TYPE_INVALID = new ErrorCodeModel(1000030, "不支持的企微同步任务类型");

    /*********************** integration infrastructure: 1000031-1000042 *******************************/
    ErrorCodeModel API_RESPONSE_INVALID = new ErrorCodeModel(1000031, "企业微信接口响应无效");
    ErrorCodeModel API_CALL_FAILED = new ErrorCodeModel(1000032, "企业微信接口调用失败");
    ErrorCodeModel DATA_SERIALIZATION_FAILED = new ErrorCodeModel(1000033, "企微数据序列化失败");
    ErrorCodeModel SECRET_ENCRYPT_FAILED = new ErrorCodeModel(1000034, "企微敏感配置加密失败");
    ErrorCodeModel SECRET_DECRYPT_FAILED = new ErrorCodeModel(1000035, "企微敏感配置解密失败");
    ErrorCodeModel SECRET_KEY_NOT_CONFIGURED = new ErrorCodeModel(1000036, "未配置企微敏感配置加密密钥");
    ErrorCodeModel SECRET_KEY_INVALID = new ErrorCodeModel(1000037, "企微敏感配置加密密钥格式错误");
    ErrorCodeModel CALLBACK_DECRYPT_FAILED = new ErrorCodeModel(1000038, "企微回调解密失败");
    ErrorCodeModel CALLBACK_XML_INVALID = new ErrorCodeModel(1000039, "企微回调XML格式非法");
    ErrorCodeModel ARCHIVE_ADAPTER_NOT_INSTALLED = new ErrorCodeModel(1000040, "未安装ERP档案企微适配器");
    ErrorCodeModel DATA_PROCESSING_FAILED = new ErrorCodeModel(1000041, "企微数据处理失败");
    ErrorCodeModel CALLBACK_DEDUP_KEY_GENERATION_FAILED = new ErrorCodeModel(1000042, "企微回调去重键计算失败");
    ErrorCodeModel ARCHIVE_TYPE_UNSUPPORTED = new ErrorCodeModel(1000043, "当前仅支持客户档案归属同步");
    ErrorCodeModel ARCHIVE_NOT_FOUND_OR_INVALID = new ErrorCodeModel(1000044, "客户档案不存在或不属于当前ERP组织");
    ErrorCodeModel ARCHIVE_OWNER_INVALID = new ErrorCodeModel(1000045, "目标ERP分管人不存在、已离职或已停用");
    ErrorCodeModel SENSITIVE_INFO_AUTH_SESSION_INVALID = new ErrorCodeModel(1000046, "企微敏感信息授权会话不存在、已过期或state不匹配");
    ErrorCodeModel SENSITIVE_INFO_AUTH_TICKET_MISSING = new ErrorCodeModel(1000047, "企微敏感信息授权未返回授权票据");
    ErrorCodeModel SENSITIVE_INFO_AUTH_USER_MISMATCH = new ErrorCodeModel(1000048, "企微敏感信息授权成员与当前ERP绑定成员不一致");
    ErrorCodeModel TRUSTED_DOMAIN_INVALID = new ErrorCodeModel(1000049, "企微可信域名格式不正确");
    ErrorCodeModel DOMAIN_VERIFICATION_FILE_INVALID = new ErrorCodeModel(1000050, "企微域名验证文件格式或大小不正确");
    ErrorCodeModel TRUSTED_DOMAIN_ALREADY_IN_USE = new ErrorCodeModel(1000051, "该企微可信域名已被其他应用使用");
    ErrorCodeModel DOMAIN_VERIFICATION_NOT_FOUND = new ErrorCodeModel(1000052, "企微域名验证记录不存在");
    ErrorCodeModel DOMAIN_VERIFICATION_STATUS_INVALID = new ErrorCodeModel(1000053, "当前企微域名验证状态不允许执行该操作");
    ErrorCodeModel DOMAIN_VERIFICATION_FAILED = new ErrorCodeModel(1000054, "企微可信域名检测失败，请检查CNAME、HTTPS证书和验证文件");
    ErrorCodeModel INTERNAL_USER_MANUAL_MATCH_REQUIRED = new ErrorCodeModel(1000063, "请联系管理员进行企微用户和ERP用户匹配");
    ErrorCodeModel ERP_USER_ALREADY_MATCHED = new ErrorCodeModel(1000064, "该ERP用户已匹配其他企微员工");
    ErrorCodeModel INTERNAL_USER_ALREADY_MATCHED = new ErrorCodeModel(1000065, "该企微员工已匹配ERP用户");
    ErrorCodeModel INTERNAL_USER_MATCH_CANCEL_FORBIDDEN = new ErrorCodeModel(1000066, "已绑定的企微员工请先解绑后再取消匹配");
    ErrorCodeModel ARCHIVE_RELATION_CANDIDATE_INVALID = new ErrorCodeModel(1000067, "该档案联系人和企微客户不匹配");
    ErrorCodeModel ARCHIVE_RELATION_ALREADY_EXISTS = new ErrorCodeModel(1000068, "企微客户与ERP档案联系人已存在有效关联");
    ErrorCodeModel ARCHIVE_RELATION_NOT_FOUND = new ErrorCodeModel(1000069, "企微客户ERP档案关联不存在");
    ErrorCodeModel ARCHIVE_RELATION_STATUS_INVALID = new ErrorCodeModel(1000070, "当前企微客户ERP档案关联状态不允许执行该操作");
    ErrorCodeModel WECOM_ORG_CONFIG_INVALID = new ErrorCodeModel(1000071, "企微组织配置参数无效");
    ErrorCodeModel OWNER_SYNC_CONFLICT = new ErrorCodeModel(1000072, "客户分管人追加存在库容或单分管人冲突");
    ErrorCodeModel RESIGNATION_TASK_NOT_FOUND = new ErrorCodeModel(1000073, "离职客户继承任务不存在");
    ErrorCodeModel RESIGNATION_TASK_STATUS_INVALID = new ErrorCodeModel(1000074, "当前离职客户继承任务状态不允许执行该操作");
    ErrorCodeModel RESIGNATION_SOURCE_USER_INVALID = new ErrorCodeModel(1000075, "离职员工状态或绑定关系不符合客户继承条件");
    ErrorCodeModel RESIGNATION_TAKEOVER_USER_INVALID = new ErrorCodeModel(1000076, "接替员工状态或绑定关系不符合客户继承条件");
    ErrorCodeModel RESIGNATION_CUSTOMER_EMPTY = new ErrorCodeModel(1000077, "没有可执行离职继承的企微客户");
    ErrorCodeModel RESIGNATION_CAPACITY_EXCEEDED = new ErrorCodeModel(1000078, "离职客户继承存在ERP客户库容或分管人规则冲突");
    ErrorCodeModel RESIGNATION_TRANSFER_FAILED = new ErrorCodeModel(1000079, "企微离职客户继承执行失败");


    ErrorCodeModel PERMISSION_DENIED = new ErrorCodeModel(1000080, "无企业微信功能操作权限");
    ErrorCodeModel OWNER_SYNC_PRIMARY_RELATION_REQUIRED =
            new ErrorCodeModel(1000081, "仅可同步当前企微客户有效的客户档案主关联");
    ErrorCodeModel SYNC_TASK_PROCESSING =
            new ErrorCodeModel(1000082, "当前企微同步任务正在创建，请稍后刷新同步状态");
    ErrorCodeModel CORP_APP_AGENT_ID_MISMATCH =
            new ErrorCodeModel(1000083, "该企微组织已配置其他自建应用AgentId，请先更新应用配置");
    ErrorCodeModel CORP_APP_ALREADY_BOUND =
            new ErrorCodeModel(1000084, "该企微组织当前仍绑定其他ERP组织，请先解绑后再操作");
    ErrorCodeModel CORP_APP_VALID_ORG_BIND_CONFLICT =
            new ErrorCodeModel(1000085, "企微应用存在多条有效ERP组织绑定，请联系管理员处理");
    ErrorCodeModel ARCHIVE_PRIMARY_RELATION_CONFLICT =
            new ErrorCodeModel(1000086, "企微客户在同一档案类型下存在多条有效主关联，请联系管理员处理");
    ErrorCodeModel ARCHIVE_PRIMARY_RELATION_REQUIRED =
            new ErrorCodeModel(1000087, "企微客户在指定档案类型下尚未设置有效主关联");
    ErrorCodeModel EXTERNAL_CUSTOMER_MOBILE1_REQUIRED =
            new ErrorCodeModel(1000088, "企微客户手机号为空，无法更新ERP档案联系人电话");
    ErrorCodeModel ARCHIVE_CONTACT_NOT_FOUND_OR_INVALID =
            new ErrorCodeModel(1000089, "ERP档案联系人不存在、已停用或不属于当前档案");
    ErrorCodeModel ARCHIVE_CONTACT_PHONE_CONFLICT =
            new ErrorCodeModel(1000090, "ERP档案联系人存在多条联系电话，请先整理联系人数据");
    ErrorCodeModel ARCHIVE_RELATION_PROMPT_ACTION_INVALID =
            new ErrorCodeModel(1000091, "企微档案关联提示操作类型无效");
    ErrorCodeModel ARCHIVE_RELATION_PROMPT_PARAMETER_INVALID =
            new ErrorCodeModel(1000092, "企微档案关联提示请求参数不完整");
    ErrorCodeModel ARCHIVE_CONTACT_PHONE_AUXILIARY_MISSING =
            new ErrorCodeModel(1000093, "系统未配置联系电话辅助资料，请联系管理员处理");
    ErrorCodeModel ARCHIVE_CONTACT_PHONE_UPDATE_FAILED =
            new ErrorCodeModel(1000094, "ERP档案联系人电话更新失败");
    ErrorCodeModel ERP_ORG_VALID_BIND_CONFLICT =
            new ErrorCodeModel(1000095, "ERP组织存在多条有效企微绑定，请联系管理员处理");

    @Override
    void empty();
}
