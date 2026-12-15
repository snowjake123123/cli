package com.huake.erp.model.base.msg;

import com.huake.erp.model.base.response.ErrorCodeModel;


/**
 * crm 客户相关错误码 20000-29999
 *
 * 新增错误码时，以数字错误码为 key，同步配置中英文文案：
 * 中文：huake-erp-starter/src/main/resources/i18n/error-code/customer.properties
 * 英文：huake-erp-starter/src/main/resources/i18n/error-code/customer_en.properties
 *
 * @author xiaokang
 * @since 2022-12-06
 */
public interface CustomerErrorCode extends BaseErrorCode {
    /**
     * 客户基础错误码20000-20999
     */
    ErrorCodeModel CUSTOMER_NOT_EXIST = new ErrorCodeModel(20000, "该客户已被彻底删除");
    ErrorCodeModel CUSTOMER_CUSTOMER_CONFLICT_TYPE_ERROR_DIFFERENT = new ErrorCodeModel(20001, "保留客户和合并客户不能是同一个");
    ErrorCodeModel CUSTOMER_CODE_EXISTS = new ErrorCodeModel(20002, "已存在相同编号的客户信息");
    ErrorCodeModel CUSTOMER_SELECTED_DATA_NOT_EXIST = new ErrorCodeModel(20004, "所选数据不存在或已被删除!");
    ErrorCodeModel CUSTOMER_CHARGE_USER_NOT_EXISTS = new ErrorCodeModel(20005, "分管人存在无效用户,请重新选择");
    ErrorCodeModel CUSTOMER_CHARGE_USER_ONLY_ONE = new ErrorCodeModel(20006, "只能设置一个分管人");
    ErrorCodeModel CUSTOMER_DETAIL_ERROR = new ErrorCodeModel(20007, "客户明细信息有误");
    ErrorCodeModel CUSTOMER_NOT_ALLOWED_OWN_CUSTOMERS = new ErrorCodeModel(2008, "交接失败!如需交接自己的客户,请前往系统参数进行设置");
    ErrorCodeModel CUSTOMER_INQUIRY_QUOTE_ERROR = new ErrorCodeModel(20009, "所选客户已有关联单据,不能删除");
    ErrorCodeModel CUSTOMER_CUSTOMER_NAME_EXISTS = new ErrorCodeModel(20010, "客户名称已存在，请重新输入!");
    ErrorCodeModel CUSTOMER_CUSTOMER_NON_PERSONAL_CLIENTS = new ErrorCodeModel(20011, "非本人的客户,不能删除");
    ErrorCodeModel CUSTOMER_CUSTOMER_RECYCLE_STATUS_ERROR = new ErrorCodeModel(20012, "存在已删除的客户信息,请刷新重试");
    ErrorCodeModel CUSTOMER_CUSTOMER_SELECT_DATA_TO_RECOVER = new ErrorCodeModel(20013, "请选择要恢复的数据");
    ErrorCodeModel CUSTOMER_CUSTOMER_INCORRECT_STATUS = new ErrorCodeModel(20014, "需要恢复的数据有误,请刷新页面重试");
    ErrorCodeModel CUSTOMER_CUSTOMER_CHOOSE_TO_CLEAR_CUSTOMERS = new ErrorCodeModel(20015, "请选择要清空的客户");
    ErrorCodeModel CUSTOMER_CUSTOMER_RECYCLE_STATUS_NORMAL = new ErrorCodeModel(20016, "存在非回收站的客户不能清空");
    ErrorCodeModel CUSTOMER_MERGED_NOT_RECOVERY = new ErrorCodeModel(20019, "合并后的客户数据不允许恢复");
    ErrorCodeModel CUSTOMER_RELEASE_NOT_DIRECT_SUBORDINATE = new ErrorCodeModel(20020, "释放失败,仅可释放自己及下属的客户");
    ErrorCodeModel CUSTOMER_ID_IS_NOT_EXIST = new ErrorCodeModel(20021, "请选择需要操作的客户!");
    ErrorCodeModel CUSTOMER_HAS_RELEASE = new ErrorCodeModel(20022, "存在已经被释放的客户!");
    ErrorCodeModel CUSTOMER_CUSTOMER_SHORT_NAME_EXISTS = new ErrorCodeModel(20023, "客户简称已存在，请重新输入!");
    ErrorCodeModel CUSTOMER_DUPLICATE_CHECK_ERROR = new ErrorCodeModel(20024, "客户重复性校验失败，请重新输入!");
    ErrorCodeModel CUSTOMER_MERGE_NOT_CUSTOMER_STATUS = new ErrorCodeModel(20025, "不允许私海客户被合并到公海客户!");
    ErrorCodeModel CUSTOMER_SELECT_CUSTOMER_EXISTS = new ErrorCodeModel(20026, "恢复失败，所选数据重复!");
    ErrorCodeModel CUSTOMER_CUSTOMER_EXISTS = new ErrorCodeModel(20027, "恢复失败，客户已存在!");
    ErrorCodeModel CUSTOMER_EXISTS_NORMAL_STATUS_NO_HANDOVER = new ErrorCodeModel(20028, "公海客户不可以交接!");
    ErrorCodeModel CUSTOMER_EXISTS_NORMAL_STATUS_NO_EDIT = new ErrorCodeModel(20029, "公海客户不可以修改!");
    ErrorCodeModel CUSTOMER_EXISTS_NORMAL_STATUS_NO_DEL = new ErrorCodeModel(20030, "公海客户不可以删除!");
    ErrorCodeModel CUSTOMER_LIST_CHANGED = new ErrorCodeModel(23031, "客户数据可能有变动，请重新查询修改！");


    // TODO: 2025/12/12 待处理国际化
    ErrorCodeModel CUSTOMER_LIST_BATCH_MODIFYING = new ErrorCodeModel(23032, "客户档案正在批量修改中，请稍后再试！");
    ErrorCodeModel CUSTOMER_EXISTS_NORMAL_STATUS_NO_CHANGE = new ErrorCodeModel(23033, "非私海客户不可交接！");


    ErrorCodeModel CUSTOMER_FAVOURITE_DELETE_FAULT = new ErrorCodeModel(20034, "客户取消收藏失败!");
    ErrorCodeModel CUSTOMER_HAS_BEEN_FAVOURITE = new ErrorCodeModel(20035, "客户已被收藏!");
    ErrorCodeModel CUSTOMER_CANCEL_FAVOURITE_FAULT = new ErrorCodeModel(20036, "仅收藏人及其上级可以取消收藏!");
    ErrorCodeModel CUSTOMER_IS_NOT_A_PRIVATE_SEA_CUSTOMER = new ErrorCodeModel(20037, "当前客户非私海客户，请领取后再修改!");
    ErrorCodeModel YOU_DO_NOT_HAVE_PERMISSION_TO_VIEW_THE_CURRENT_CUSTOMER = new ErrorCodeModel(20038, "您无权限查看当前客户!");
    ErrorCodeModel CUSTOMER_IS_PROHIBITED_FROM_RECEIVING = new ErrorCodeModel(20039, "客户【{0}】还在禁止领取时间内，暂时不能领取！");
    ErrorCodeModel THE_END_TIME_CANNOT_BE_EMPTY = new ErrorCodeModel(20040, "结束时间不能为空");
    ErrorCodeModel ORGANIZATION_DOES_NOT_MATCH_THE_TENANT = new ErrorCodeModel(20041, "组织与租户不匹配");
    ErrorCodeModel NEITHER_THE_ORGANIZATION_NOR_THE_TENANT_CAN_BE_EMPTY = new ErrorCodeModel(20042, "组织与租户不能都为空");
    ErrorCodeModel START_TIME_CANNOT_BE_EMPTY = new ErrorCodeModel(20043, "开始时间不能为空");
    ErrorCodeModel THERE_ARE_OPERATION_TYPES_THAT_ARE_NOT_SUPPORTED_YET = new ErrorCodeModel(20044, "存在暂不支持的操作类型");
    ErrorCodeModel PLEASE_SELECT_THE_PERSONNEL_TO_BE_SET = new ErrorCodeModel(20045, "请选择需要设置的人员");
    ErrorCodeModel CUSTOMER_COLLECTION_FAILED = new ErrorCodeModel(20046, "线索领取成功，客户领取失败，请尝试单独领取");
    ErrorCodeModel CLUE_COLLECTION_SUCCEEDED = new ErrorCodeModel(20047, "线索领取成功");
    ErrorCodeModel CAN_BE_COLLECTED = new ErrorCodeModel(20048, "可以领取");

    // TODO: 2025/12/12 待处理国际化
    ErrorCodeModel UPDATE_FAILED = new ErrorCodeModel(20049, "更新客户失败,请重试");
    ErrorCodeModel CUSTOMER_HAS_BEEN_NOT_MONITOR = new ErrorCodeModel(20050, "客户已被取消监管!");
    ErrorCodeModel CUSTOMER_HAS_BEEN_MONITOR = new ErrorCodeModel(20051, "客户已被加入监管!");
    ErrorCodeModel CUSTOMER_HAS_BEEN_NOT_RED = new ErrorCodeModel(20052, "客户已被取消标记红旗!");
    ErrorCodeModel CUSTOMER_HAS_BEEN_RED = new ErrorCodeModel(20053, "客户已被标记红旗!");

    /**
     * 客户开票信息21000-21999
     */
    ErrorCodeModel CUSTOMER_TAXPAYER_NO_EXIST = new ErrorCodeModel(21000, "纳税人识别号已存在!");
    ErrorCodeModel CUSTOMER_BANK_ACCOUNT_NO_EXIST = new ErrorCodeModel(21001, "银行账号已存在!");
    ErrorCodeModel CUSTOMER_BILLING_INFO_NOT_EXIST = new ErrorCodeModel(21002, "开票信息不存在或已被删除");

    /**
     * 客户相关点评22000-22999
     */
    ErrorCodeModel CUSTOM_COMMENT_NOT_EXIST = new ErrorCodeModel(22000, "客户点评信息不存在或已被删除!");
    ErrorCodeModel CUSTOM_NOT_MODIFIABLE_COMMENT = new ErrorCodeModel(22001, "不可修改非当前账号所留评论!");

    /**
     * 客户黑名单23000-23999
     */
    ErrorCodeModel CUSTOMER_HAS_BEEN_BLACKLISTED = new ErrorCodeModel(23001, "该客户已经存在黑名单");
    ErrorCodeModel CUSTOMER_LIST_ABNORMAL = new ErrorCodeModel(23002, "非公海客户不能被领取");
    ErrorCodeModel CUSTOMER_LIST_ALLOCATION = new ErrorCodeModel(23003, "非公海客户不能被分配");
    /**
     * 客户黑收件地址24000-24999
     */
    ErrorCodeModel CUSTOMER_CONSIGNEE_ADDRESS_NOT_EXIST = new ErrorCodeModel(24001, "客户收件地址信息不存在");
    /**
     * 客户联系人25000-25999
     */
    ErrorCodeModel CONTACT_WAY_REQUIRED = new ErrorCodeModel(25001, "联系方式至少填写一个");
    ErrorCodeModel CONTACT_REFERENCED = new ErrorCodeModel(25002, "客户联系人被引用不能删除");
    ErrorCodeModel CONTACT_COMPANY_EMAIL_SUFFIX_EXISTS = new ErrorCodeModel(25003, "当前联系人的联系邮箱尾缀疑似已建档，是否继续保存？");
    ErrorCodeModel CONTACT_COMMON_MAIL_RESTRICT_CREATE = new ErrorCodeModel(25004, "当前联系人的联系邮箱已被限制建档，请重新填写");
    ErrorCodeModel CONTACT_ALTERNATIVE_MAIL_RESTRICT_CREATE = new ErrorCodeModel(25005, "当前联系人的备用邮箱已被限制建档，请重新填写");
    ErrorCodeModel CONTACT_COMMON_MAIL_IS_EXISTS = new ErrorCodeModel(25006, "常用邮箱已存在，请重新输入！");
    ErrorCodeModel CONTACT_ALTERNATIVE_MAIL_IS_EXISTS = new ErrorCodeModel(25007, "备用邮箱已存在，请重新输入！");
    ErrorCodeModel CONTACT_NOT_NULL = new ErrorCodeModel(25008, "联系人不能为空！");
    ErrorCodeModel CONTACT_CONTACT_MAIL_ENABLE_MERGE_IS_EXISTS = new ErrorCodeModel(25010, "{}已在客户{}下存在，若此邮箱在已绑定的客户下不再使用，您可关闭其“自动归并”功能");
    ErrorCodeModel CONTACT_CONTACT_MAIL_OTHER_CUSTOMER_IS_EXISTS = new ErrorCodeModel(25011, "{}已在客户{}下存在");
    ErrorCodeModel CONTACT_COMMON_ALTERNATIVE_MAIL_IS_EXISTS = new ErrorCodeModel(25012, "联系邮箱或备用邮箱已存在，请重新输入！");
    /**
     * 客户明细信息26100-26199
     */
    ErrorCodeModel CUSTOMER_DETAIL_CERTIFICATES_NO_EXISTS = new ErrorCodeModel(26000, "证件号已存在，请重新输入!");
    ErrorCodeModel CUSTOMER_DETAIL_WEBSITE_EXISTS = new ErrorCodeModel(26001, "公司网址已存在,请重新输入!");
    ErrorCodeModel CUSTOMER_DETAIL_TELEPHONE_EXISTS = new ErrorCodeModel(26002, "公司总机已存在,请重新输入!");

    /**
     * 联系记录26200-26299
     */
    ErrorCodeModel CUSTOMER_CONTACT_RECORD_NOT_EXISTS = new ErrorCodeModel(26200, "联系记录不存在");
    ErrorCodeModel CUSTOMER_CONTACT_RECORD_NOT_ONESELF = new ErrorCodeModel(26202, "存在非当前客户的联系记录");

    /**
     * 指导建议 26300-26399
     */
    ErrorCodeModel CUSTOMER_GUIDING_SUGGESTION_STATUS_ERROR = new ErrorCodeModel(26300, "非私海客户不能处理指导建议");
    ErrorCodeModel CUSTOMER_GUIDING_SUGGESTION_NOT_EXISTS = new ErrorCodeModel(26301, "指导建议不存在");
    ErrorCodeModel CUSTOMER_GUIDING_SUGGESTION_NOT_ONESELF = new ErrorCodeModel(26302, "存在非当前客户的指导建议");
    ErrorCodeModel E26303 = new ErrorCodeModel(26303, "跟进记录已被更新，请刷新页面！");

    /**
     * 浏览记录 26400-26499
     */
    ErrorCodeModel CUSTOMER_BROWSING_MISSING_SYSTEM_CONFIGURATION = new ErrorCodeModel(26400, "缺少系统配置,请联系管理员");
    ErrorCodeModel CUSTOMER_BROWSING_EXCEEDED_ACCESS_LIMIT = new ErrorCodeModel(26401, "进入客户详情的数量已达上限");

    /**
     * 库容信息  26500-26599  CUSTOMER_SC
     */
    ErrorCodeModel CUSTOMER_SC_ALL_MESSAGE = new ErrorCodeModel(26500, "{0}的客户数已超出库容阈值,请重新选择分管人");
    ErrorCodeModel CUSTOMER_SC_UNCOMPLETED_MESSAGE = new ErrorCodeModel(26501, "%s的未成交客户数已超出库容阈值,请重新选择分管人");
    ErrorCodeModel CUSTOMER_SC_CLOSED_MESSAGE = new ErrorCodeModel(26502, "%s的已成交客户数已超出库容阈值,请重新选择分管人");
    ErrorCodeModel CUSTOMER_SC_NOT_EDIT = new ErrorCodeModel(26503, "请在系统设置开启库容设置参数");
    ErrorCodeModel CUSTOMER_SC_STORAGE_ALL_CAPACITY = new ErrorCodeModel(26504, "未成交与成交客户数之和不能大于私海客户数");
    ErrorCodeModel CUSTOMER_SC_STORAGE_UNCOMPLETED_CAPACITY = new ErrorCodeModel(26505, "未成交客户数不能大于私海客户数");
    ErrorCodeModel CUSTOMER_SC_STORAGE_CLOSED_CAPACITY = new ErrorCodeModel(26506, "成交客户数不能大于私海客户数");

    /**
     * 客户附件  26600-26699
     */
    ErrorCodeModel CUSTOMER_ATTACHMENT_NOT_DELETE = new ErrorCodeModel(26600, "此附件来源于邮件同步/联系记录,您无权限删除");

    /**
     * 客户批量操作 26700-26799
     */
    ErrorCodeModel CUSTOMER_BATCH_REFRESH_MESSAGE = new ErrorCodeModel(26700, "客户信息有更新,请刷新页面重试");
    ErrorCodeModel E26701 = new ErrorCodeModel(26701, "创建索引模板失败");
    ErrorCodeModel E26702 = new ErrorCodeModel(26702, "索引模板不存在，请先创建客户索引模板");
    ErrorCodeModel E26703 = new ErrorCodeModel(26703, "es索引名称的orgId不能为空");
    ErrorCodeModel E26704 = new ErrorCodeModel(26704, "邮件地址不能为空");
    ErrorCodeModel E26705 = new ErrorCodeModel(26705, "客户数据全量同步失败，异常信息：{0}");
    ErrorCodeModel E26706 = new ErrorCodeModel(26706, "客户数据单个保存ES失败，异常信息：{0}");
    ErrorCodeModel E26707 = new ErrorCodeModel(26707, "客户数据批量保存ES失败，异常信息：{0}");
    ErrorCodeModel E26708 = new ErrorCodeModel(26708, "客户数据更新ES失败，异常信息：{0}");
    ErrorCodeModel E26709 = new ErrorCodeModel(26709, "客户数据反射调用的更新ES失败，异常信息：{0}");
    ErrorCodeModel E26710 = new ErrorCodeModel(26710, "客户数据删除ES失败，异常信息：{0}");
    ErrorCodeModel E26711 = new ErrorCodeModel(26711, "导入失败，有错误信息，请检查导入数据!");
    ErrorCodeModel E26712 = new ErrorCodeModel(26712, "客户校验失败，请检查数据");
    ErrorCodeModel E26713 = new ErrorCodeModel(26713, "错误配置获取客户id的fieldClass：{0}");
    ErrorCodeModel E26714 = new ErrorCodeModel(26714, "该客户为静默客户,请先移动到公海并领取后查看");
    ErrorCodeModel E26715 = new ErrorCodeModel(26715, "该客户为黑名单客户,请先移出黑名单并领取后查看");
    ErrorCodeModel E26716 = new ErrorCodeModel(26716, "该客户为公海客户,请领取后查看");
    ErrorCodeModel E26717 = new ErrorCodeModel(26717, "该客户的分管人是:{0},您无权限查看,请联系分管人或管理员进行授权");
    ErrorCodeModel E26718 = new ErrorCodeModel(26718, "该客户不在您部门公海,您无权限查看,请联系管理员进行授权");
    ErrorCodeModel E26719 = new ErrorCodeModel(26719, "客户不存在");
    ErrorCodeModel E26720 = new ErrorCodeModel(26720, "客户不属于同一组织");
    ErrorCodeModel E26721 = new ErrorCodeModel(26721, "您无权限操作该客户订单");
    /**
     * 客户冲突 26800-26899
     */
    ErrorCodeModel CUSTOMER_CONFLICT_FIELD_NOT_FOUND = new ErrorCodeModel(26800, "冲突配置字段不存在");
    ErrorCodeModel CUSTOMER_CONFLICT_DOING_CHECK = new ErrorCodeModel(26802, "正在进行冲突检测，请稍后再试");

    /**
     * 同步邮件 26900-26999
     */
    ErrorCodeModel MAIL_SYNC_TASK_IS_RUNNING = new ErrorCodeModel(26900, "已有同步任务正在执行，请勿重复提交");
    ErrorCodeModel MAIL_SYNC_NO_PERMISSION = new ErrorCodeModel(26901, "您无权限执行同步邮件操作");
    ErrorCodeModel MAIL_SYNC_PLEASE_SELECT_CUSTOMER = new ErrorCodeModel(26902, "请先勾选客户");
    ErrorCodeModel MAIL_SYNC_SCOPE_INVALID = new ErrorCodeModel(26903, "同步范围不正确，请刷新页面后重试");
    ErrorCodeModel MAIL_SYNC_SCENE_INVALID = new ErrorCodeModel(26904, "同步邮件的列表场景不正确");
    ErrorCodeModel MAIL_SYNC_NO_TASK = new ErrorCodeModel(26905, "暂无可查询的同步任务");
    ErrorCodeModel MAIL_SYNC_NO_CUSTOMER = new ErrorCodeModel(26906, "当前筛选条件下没有客户，无需同步");

    @Override
    void empty();
}
