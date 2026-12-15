package com.huake.erp.model.base.msg;

import com.huake.erp.model.base.response.ErrorCodeModel;


/**
 * 用户相关错误码 12000-12999
 * <p>
 * 新增错误码时，以数字错误码为 key，同步配置中英文文案：
 * 中文：huake-erp-starter/src/main/resources/i18n/error-code/auth.properties
 * 英文：huake-erp-starter/src/main/resources/i18n/error-code/auth_en.properties
 *
 * @author xiaokang
 * @since 2022-12-06
 */
public interface AuthErrorCode extends BaseErrorCode {


    ErrorCodeModel USER_NOT_EXIST = new ErrorCodeModel(10000, "用户不存在");
    ErrorCodeModel PWD_ERROR = new ErrorCodeModel(10001, "密码错误");
    ErrorCodeModel ACCOUNT_DISABLED = new ErrorCodeModel(10002, "账号已被禁用");
    ErrorCodeModel CONCAT_ADMIN = new ErrorCodeModel(10003, "无法登录，请联系管理员");
    ErrorCodeModel TENANT_ACCOUNT_NOT_EXIST = new ErrorCodeModel(10004, "租户登录邮箱不存在");
    ErrorCodeModel CERTIFICATE_EXPIRE = new ErrorCodeModel(10007, "用户凭证已过期");
    ErrorCodeModel CERTIFICATE_INVALID = new ErrorCodeModel(10008, "用户凭证无效");
    ErrorCodeModel AUTHENTICATION_HEADER = new ErrorCodeModel(10009,
            "The authentication parameter is missing from the request header");
    ErrorCodeModel HEADER_BEARER = new ErrorCodeModel(10010,
            "Authorization value is invalid，Missing Bearer");

    ErrorCodeModel ACCOUNT_DUPLICATE_LOGIN = new ErrorCodeModel(10011,
            "账号在其他电脑登录，您已被强制下线");
    ErrorCodeModel USER_LOGOUT = new ErrorCodeModel(10013,
            "您的账户密码已被修改，请重新登陆");
    ErrorCodeModel USER_PASS_INIT = new ErrorCodeModel(10014,
            "亲！请登录PC端修改初始密码后再进行登录～");

    ErrorCodeModel USER_COUNT_OUT = new ErrorCodeModel(10015,
            "亲！在线数量已达上限，请购买更多用户数～");

    ErrorCodeModel ACCOUNT_BIND_ORG = new ErrorCodeModel(10016, "账号已绑定过该组织");

    ErrorCodeModel ACCOUNT_WITH_NO_TENANT = new ErrorCodeModel(10017, "该用户账号暂无有效租户，请联系系统管理员！");


    ErrorCodeModel E10018 = new ErrorCodeModel(10018, "租户已过期，请联系系统管理员");
    ErrorCodeModel E10019 = new ErrorCodeModel(10019, "该租户被禁用，请联系系统管理员");
    ErrorCodeModel E10020 = new ErrorCodeModel(10020, "该用户账号暂无有效组织，请联系系统管理员！");
    ErrorCodeModel E10021 = new ErrorCodeModel(10021, "当前组织被删除或被禁用，请选择其他组织或联系系统管理员！");
    ErrorCodeModel E10022 = new ErrorCodeModel(10022, "未查询到您在组织【{0}}】的有效角色权限！请联系管理员！");
    ErrorCodeModel E10023 = new ErrorCodeModel(10023, "未查询到您在组织【{0}】的有效菜单权限！请联系管理员！");

    /**
     * 登录防爆破（P1）：账号维度阶梯锁定，{0} 为剩余锁定秒数
     */
    ErrorCodeModel LOGIN_ACCOUNT_LOCKED = new ErrorCodeModel(10024, "登录失败次数过多，账号已临时锁定，请{0}秒后重试");

    /**
     * 登录防爆破（P2）：失败次数达到阈值，要求先完成人机验证
     */
    ErrorCodeModel LOGIN_CAPTCHA_REQUIRED = new ErrorCodeModel(10025, "登录失败次数过多，请先完成人机验证后重试");

    /**
     * 登录防爆破（P2）：人机验证码错误（不计入密码失败次数）
     */
    ErrorCodeModel LOGIN_CAPTCHA_ERROR = new ErrorCodeModel(10026, "人机验证失败，请重新验证");

    ErrorCodeModel TENANT_REMOVING = new ErrorCodeModel(10030, "租户已禁用或正在清理，暂时无法登录");

    @Override
    void empty();
}
