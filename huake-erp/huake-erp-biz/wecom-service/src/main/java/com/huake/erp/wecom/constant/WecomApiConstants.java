package com.huake.erp.wecom.constant;

/**
 * 企业微信服务端API地址常量。
 *
 * <p>所有接口均由企微组织的自建应用调用。除扫码授权地址外，调用时必须携带通过
 * {@link #GET_TOKEN} 获取的 {@code access_token}；调用方不得将Token或Secret写入日志。</p>
 *
 * @author sunxk
 * @since 2026-08-04
 */
public final class WecomApiConstants {


    /**
     * 企微企业根部门ID。
     */
    public static final long WECOM_ROOT_DEPT_ID = 1L;

    /**
     * 企微企业根部门的父部门ID。
     */
    public static final long WECOM_ROOT_PARENT_DEPT_ID = 0L;

    /**
     * 企业微信服务端API公共根地址。
     */
    public static final String API_BASE_URL = "https://qyapi.weixin.qq.com/cgi-bin";

    /**
     * 企业微信客户端内网页OAuth2授权入口。
     *
     * <p>仅可由企微客户端内的应用页面跳转使用。敏感资料授权应指定
     * {@code snsapi_privateinfo} scope，并在URL末尾追加 {@code #wechat_redirect}。</p>
     */
    public static final String IN_APP_OAUTH_AUTHORIZE_BASE_URL = "https://open.weixin.qq.com/connect/oauth2/authorize";

    /**
     * 获取应用访问凭证。
     *
     * <p>调用时传入 {@code corpid} 和自建应用 {@code corpsecret}；返回的
     * {@code access_token} 用于后续服务端接口，调用方应在有效期内复用并避免输出到日志。</p>
     */
    public static final String GET_TOKEN = "/gettoken";

    /**
     * 获取自建应用基础信息。
     *
     * <p>调用时传入 {@code access_token} 和 {@code agentid}；用于预检Secret是否有效，
     * 并读取应用名称，不能据此判断通讯录及客户权限是否完整。</p>
     */
    public static final String AGENT_GET = "/agent/get";

    /**
     * 获取应用可见范围内的部门列表。
     *
     * <p>调用时传入 {@code access_token}；返回企微部门ID、父部门ID和排序信息，
     * 同步至 {@code wecom_dept}，不写入ERP {@code sys_dept}。</p>
     */
    public static final String DEPARTMENT_LIST = "/department/list";

    /**
     * 获取部门成员摘要列表。
     *
     * <p>调用时传入 {@code access_token}、{@code department_id} 和 {@code fetch_child}；
     * 当前从根部门发起并包含子部门，仅获取成员userid摘要，成员详情需继续调用 {@link #USER_GET}。</p>
     */
    public static final String USER_SIMPLE_LIST = "/user/simplelist";

    /**
     * 获取成员详情。
     *
     * <p>调用时传入 {@code access_token} 和成员 {@code userid}；返回成员部门、职务等资料，
     * 手机号、邮箱等敏感字段是否返回取决于企微的通讯录权限与成员OAuth授权。</p>
     */
    public static final String USER_GET = "/user/get";

    /**
     * 获取可管理外部联系人的跟进人列表。
     *
     * <p>调用时传入 {@code access_token}；返回具有客户管理权限的内部成员userid，
     * 外部联系人同步以该列表为入口。</p>
     */
    public static final String EXTERNAL_CONTACT_FOLLOW_USER_LIST = "/externalcontact/get_follow_user_list";

    /**
     * 获取指定跟进人的外部联系人ID列表。
     *
     * <p>调用时传入 {@code access_token} 和跟进人 {@code userid}；返回
     * {@code external_userid} 列表，详情需继续调用 {@link #EXTERNAL_CONTACT_GET}。</p>
     */
    public static final String EXTERNAL_CONTACT_LIST = "/externalcontact/list";

    /**
     * 获取外部联系人详情及跟进信息。
     *
     * <p>调用时传入 {@code access_token}、{@code external_userid}，并按需传入 {@code cursor} 分页；
     * 返回客户基本信息、跟进人备注、标签和已授权的联系方式。</p>
     */
    public static final String EXTERNAL_CONTACT_GET = "/externalcontact/get";

    /**
     * 获取全部待分配的离职成员客户。
     *
     * <p>POST请求体传入{@code cursor}和{@code page_size}，返回离职成员userid、
     * 客户external_userid和离职时间。调用方应分页读取并按目标离职成员过滤。</p>
     */
    public static final String EXTERNAL_CONTACT_GET_UNASSIGNED_LIST =
            "/externalcontact/get_unassigned_list";

    /**
     * 分配离职成员的客户。
     *
     * <p>POST请求体传入原成员userid、接替成员userid和最多100个external_userid。
     * 单客户返回errcode为0只表示已开始接替流程，最终结果需调用
     * {@link #EXTERNAL_CONTACT_RESIGNED_TRANSFER_RESULT}查询。</p>
     */
    public static final String EXTERNAL_CONTACT_RESIGNED_TRANSFER_CUSTOMER =
            "/externalcontact/resigned/transfer_customer";

    /**
     * 查询离职成员客户的最终接替状态。
     *
     * <p>POST请求体传入原成员userid、接替成员userid和分页cursor。返回状态：
     * 1接替完毕、2等待接替、3客户拒绝、4接替成员客户达到上限。</p>
     */
    public static final String EXTERNAL_CONTACT_RESIGNED_TRANSFER_RESULT =
            "/externalcontact/resigned/transfer_result";

    /**
     * 企业微信客户端网页OAuth2回调code换取成员身份及敏感信息授权票据。
     *
     * <p>调用时传入 {@code access_token} 和回调 {@code code}。使用
     * {@code snsapi_privateinfo} scope且已完成授权时，响应中会包含一次性
     * {@code user_ticket}，需立即传给 {@link #AUTH_GET_USER_DETAIL}。</p>
     */
    public static final String AUTH_GET_USER_INFO = "/auth/getuserinfo";

    /**
     * 使用成员敏感信息授权票据获取成员详情。
     *
     * <p>调用时传入 {@code access_token}，并以POST请求体传入一次性
     * {@code user_ticket}；用于读取该成员已授权的手机号、邮箱等敏感字段。
     * {@code user_ticket} 不可写日志或持久化。</p>
     */
    public static final String AUTH_GET_USER_DETAIL = "/auth/getuserdetail";

    private WecomApiConstants() {
    }
}
