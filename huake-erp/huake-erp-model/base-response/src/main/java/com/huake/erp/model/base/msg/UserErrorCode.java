package com.huake.erp.model.base.msg;

import com.huake.erp.model.base.response.ErrorCodeModel;


/**
 * 用户相关错误码 12000-12999
 * <p>
 * 新增错误码时，以数字错误码为 key，同步配置中英文文案：
 * 中文：huake-erp-starter/src/main/resources/i18n/error-code/user.properties
 * 英文：huake-erp-starter/src/main/resources/i18n/error-code/user_en.properties
 *
 * @author xiaokang
 * @since 2022-12-06
 */
public interface UserErrorCode extends BaseErrorCode {

    ErrorCodeModel USER_NOT_EXIST = new ErrorCodeModel(12001, "用户不存在");
    ErrorCodeModel PWD_NOT_SAME = new ErrorCodeModel(12002, "两次密码输入不一致");
    ErrorCodeModel PWD_SAME = new ErrorCodeModel(12003, "新旧密码一致，请重新输入");
    ErrorCodeModel USER_NO_EXIST = new ErrorCodeModel(12005, "用户工号已存在");
    ErrorCodeModel OLD_PWD_ERROR = new ErrorCodeModel(12006, "旧密码输入错误");
    ErrorCodeModel PHONE_OR_EMAIL_EXIST = new ErrorCodeModel(12010, "手机号、邮箱已存在");
    ErrorCodeModel ORG_COUNT_IS_MAX = new ErrorCodeModel(12012, "您可创建的公司已达上限，如需继续创建请联系系统管理员");
    ErrorCodeModel PHONE_EXIST = new ErrorCodeModel(12013, "电话已注册");
    ErrorCodeModel EMAIL_EXIST = new ErrorCodeModel(12014, "邮箱已注册");
    ErrorCodeModel USER_ADD_FAIL = new ErrorCodeModel(12017, "用户添加失败");
    ErrorCodeModel ROLE_NOT_EXISTS = new ErrorCodeModel(12018, "角色信息不存在");
    ErrorCodeModel USER_NUMBER_REACH_CEILING = new ErrorCodeModel(12019, "用户数量超过购买数量，请联系软件服务商！");
    ErrorCodeModel USER_NO_CHOICE_DEFAULT_ORG = new ErrorCodeModel(12020, "该用户没有选择默认组织，请重新选择之后保存！");
    ErrorCodeModel ROLE_BE_DELETED = new ErrorCodeModel(12023, "该角色已被删除");
    ErrorCodeModel USER_NOT_SELECT = new ErrorCodeModel(12025, "请选择用户");
    ErrorCodeModel USER_BRANCH_LEADER_NOT_EXIST = new ErrorCodeModel(12026, "分管主管不存在,请刷新页面重试");
    ErrorCodeModel USER_IMMEDIATE_LEADER_NOT_EXIST = new ErrorCodeModel(12027, "直属主管不存在,请刷新页面重试");
    ErrorCodeModel USER_DEPT_POST_SIZE_ERROR = new ErrorCodeModel(12028, "部门和岗位必须一块调整");
    ErrorCodeModel USER_NOT_YOUR_OWN_SUPERIOR = new ErrorCodeModel(12029, "不可将用户自己设置为自己的上级");
    ErrorCodeModel USER_NOT_SUBORDINATES_YOUR_SUPERIORS = new ErrorCodeModel(12030, "不可将自己的下级设置为自己的上级");
    ErrorCodeModel GENERAL_MANAGER_CAN_NOT_DISABLE = new ErrorCodeModel(12031, "总经理不能被禁用");
    ErrorCodeModel VERIFICATION_CODE_ERROR = new ErrorCodeModel(12032, "验证码有误");
    ErrorCodeModel HAVE_USER_NOT_EXIST = new ErrorCodeModel(12033, "存在未知的用户,请刷新页面重试");
    ErrorCodeModel ACCOUNT_ORG_EXIST = new ErrorCodeModel(12034, "该手机/邮箱已被组织下【%s】员工绑定，请勿重复绑定！");
    ErrorCodeModel INVITE_LINK_NOT_EXIST = new ErrorCodeModel(12035, "邀请链接不存在");
    ErrorCodeModel ACCOUNT_EXIST = new ErrorCodeModel(12036, "账号已存在！");
    ErrorCodeModel INVITE_LINK_EXPIRED = new ErrorCodeModel(12037, "邀请链接已过期！");
    ErrorCodeModel TRIAL_APPLY_IS_EXIST = new ErrorCodeModel(12038, "提交重复！");
    ErrorCodeModel ACCOUNT_NOT_EXIST = new ErrorCodeModel(12039, "账号信息不存在!");
    ErrorCodeModel PHONE_OR_EMAIL_INVALID = new ErrorCodeModel(12040, "手机号仅可输入数字、字母、符号(@、.(点)、(下划线)、-(连字符)、空格)!");
    ErrorCodeModel RELATION_ACCOUNT_EMPTY = new ErrorCodeModel(12041, "关联账号不能为空!");
    ErrorCodeModel RELATION_ACCOUNT_NOT_EXIST = new ErrorCodeModel(12042, "关联账号不存在!");
    ErrorCodeModel RELATION_ACCOUNT_ORG_USER_DISABLED = new ErrorCodeModel(12043, "关联账号组织下用户已禁用!");
    ErrorCodeModel RELATION_ACCOUNT_ORG_USER_EXIST = new ErrorCodeModel(12044, "关联账号在当前组织已存在!");
    ErrorCodeModel ACCOUNT_LANG_NOT_EXIST = new ErrorCodeModel(12045, "语言版本不存在!");
    ErrorCodeModel USER_SCOPE_QUERY_PARAMETER_INCORRECT = new ErrorCodeModel(12046, "用户范围查询参数有误！");
    ErrorCodeModel GENERAL_MANAGER_NOT_BEEN_SET_UP_CANNOT_BE_SUBMITTED = new ErrorCodeModel(12047, "总经理未设置，无法申请");
    ErrorCodeModel CANNOT_SET_YOURSELF_AS_YOUR_OWN_DIRECT_SUPERVISOR = new ErrorCodeModel(12048, "不可将用户自己设置为自己的直属上级");
    ErrorCodeModel CANNOT_SET_SUBORDINATE_AS_THEIR_DIRECT_SUPERIOR = new ErrorCodeModel(12049, "不可将用户的下属设置为用户的直属上级");
    ErrorCodeModel FAILED_TO_OBTAIN_USER_INFORMATION = new ErrorCodeModel(12050, "获取用户信息失败: {0}({1})");
    ErrorCodeModel BOUND_USER_ACCOUNT_DOES_NOT_EXIST = new ErrorCodeModel(12051, "绑定的用户账号不存在");
    ErrorCodeModel USER_ACCOUNT_HAS_BEEN_DISABLED = new ErrorCodeModel(12052, "用户账号已被禁用");
    ErrorCodeModel USER_HAS_NO_TENANT_TO_LOGIN = new ErrorCodeModel(12053, "用户无租户可登录");
    ErrorCodeModel TOKEN_GENERATION_FAILED = new ErrorCodeModel(12054, "令牌生成失败");
    ErrorCodeModel ACCOUNT_ID_CODE_AND_TENANT_ID_CANNOT_EMPTY = new ErrorCodeModel(12055, "账号ID、code和租户ID不能为空");
    ErrorCodeModel UNIONID_CANNOT_OBTAINED = new ErrorCodeModel(12056, "获取不到unionid");
    ErrorCodeModel WECHAT_ACCOUNT_HAS_BEEN_BOUND_TO_ANOTHER_USER = new ErrorCodeModel(12057, "该微信账号已绑定其他用户");
    ErrorCodeModel USER_CHANGE_PWD = new ErrorCodeModel(12058, "因修改密码将退出登录");
    ErrorCodeModel E12059 = new ErrorCodeModel(12059, "获取用户签名内容失败");
    ErrorCodeModel E12060 = new ErrorCodeModel(12060, "Token认证失败:{0}");
    ErrorCodeModel DEFAULT_ROLE_NOT_FOUND = new ErrorCodeModel(12062, "未找到默认角色配置，请联系管理员！");
    ErrorCodeModel USER_QUOTA_INSUFFICIENT = new ErrorCodeModel(12063, "剩余可用用户数不足（剩余{0}个），请联系管理员添加！");
    ErrorCodeModel CREATE_USER_FAILED = new ErrorCodeModel(12064, "创建用户失败：{0}");
    ErrorCodeModel IMPORT_SOURCE_ORG_EMPTY = new ErrorCodeModel(12065, "源组织id不能为空");
    ErrorCodeModel IMPORT_SOURCE_ORG_NOT_ACCESSIBLE = new ErrorCodeModel(12066, "当前用户无权访问该源组织");
    ErrorCodeModel IMPORT_SOURCE_TARGET_ORG_SAME = new ErrorCodeModel(12067, "源组织与目标组织不能相同");
    ErrorCodeModel IMPORT_USER_EMPTY = new ErrorCodeModel(12068, "导入用户列表不能为空");
    ErrorCodeModel IMPORT_TASK_NOT_EXIST = new ErrorCodeModel(12069, "任务不存在或已过期");
    ErrorCodeModel IMPORT_USER_NOT_IN_SOURCE_ORG = new ErrorCodeModel(12070, "用户不在所选源组织中");
    ErrorCodeModel INVITE_LINK_CREATOR_NOT_EXIST = new ErrorCodeModel(12071, "邀请链接创建人不存在，请联系管理员！");
    ErrorCodeModel USER_NO_ORG_CANNOT_ENABLE_DISABLE = new ErrorCodeModel(12072, "租户管理员账号未关联组织，无法启用/禁用用户，请在具体组织下操作!");

    @Override
    void empty();
}
