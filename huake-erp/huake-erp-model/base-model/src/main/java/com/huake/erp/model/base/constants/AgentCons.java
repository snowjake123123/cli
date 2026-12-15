package com.huake.erp.model.base.constants;

import java.util.List;

/**
 * AI Agent CLI 通道常量（请求头、请求属性、缓存键、默认值）
 *
 * @author kian
 * @since 2026-10-20
 */
public final class AgentCons {

    /** Agent 接口路径根（网关 StripPrefix 后） */
    public static final String AGENT_ROOT = "/agent";

    /** 列出令牌账号可选组织（不需要组织 ID） */
    public static final String ORG_LIST_PATH = AGENT_ROOT + "/meta/orgs";

    /** CLI 版本信息：不受最低版本拦截，否则版本过低的 CLI 无法自行升级 */
    public static final String VERSION_PATH = AGENT_ROOT + "/meta/version";

    /** API 令牌请求头 */
    public static final String API_KEY_HEADER = "X-API-Key";

    /** 组织 ID 请求头 */
    public static final String ORG_ID_HEADER = "X-Jiufire-Org-Id";

    /** 本次请求生效组织名称响应头（UTF-8 URL 编码）；组织 ID 用同名 X-Jiufire-Org-Id 响应头回传 */
    public static final String ORG_NAME_HEADER = "X-Jiufire-Org-Name";

    /** 写入预览第一项：本次将写入的组织 */
    public static final String PREVIEW_ORG_LABEL = "写入组织";

    /** 用户原始指令请求头（UTF-8 URL 编码）：触发本条命令的用户原话，写入操作记录 */
    public static final String USER_PROMPT_HEADER = "X-Agent-User-Prompt";

    /** 用户原始指令最多保留的字数（请求头长度受网关与 Tomcat 限制） */
    public static final int USER_PROMPT_MAX_LENGTH = 300;

    /** 操作记录范围：本人与数据权限内的下级 */
    public static final String AUDIT_SCOPE_TEAM = "TEAM";

    /** Agent 名称请求头 */
    public static final String AGENT_NAME_HEADER = "X-Agent-Name";

    /** 不在支持列表中的 Agent 统一记为该名称 */
    public static final String AGENT_OTHER = "Other";

    /** 支持的 Agent 名称：与 CLI agent_name 可选值、前端操作记录 Agent 筛选一致 */
    public static final List<String> SUPPORTED_AGENT_NAMES = List.of("Claude Code", "Codex", "WorkBuddy", "AccioWork",
            "Zcode", "Qoder", "Kimi", "MiniMax", "千问", "豆包", AGENT_OTHER);

    /** 客户端指纹请求头 */
    public static final String CLIENT_ID_HEADER = "X-Agent-Client-Id";

    /** CLI 版本请求头 */
    public static final String CLI_VERSION_HEADER = "X-Agent-CLI-Version";

    /** 写操作确认令牌请求头 */
    public static final String CONFIRM_TOKEN_HEADER = "X-Agent-Confirm-Token";

    /** 链路 ID 请求头 */
    public static final String TRACE_ID_HEADER = "X-Trace-Id";

    /** API 令牌明文前缀 */
    public static final String TOKEN_PREFIX = "jf_";

    /** 列表展示的令牌前缀长度（jf_ + 8 位） */
    public static final int TOKEN_DISPLAY_PREFIX_LENGTH = 11;

    /** 确认令牌前缀 */
    public static final String CONFIRM_TOKEN_PREFIX = "cfm_";

    /** 确认令牌有效期（秒） */
    public static final long CONFIRM_TOKEN_TTL_SECONDS = 600L;

    /** 列表默认每页条数 */
    public static final int DEFAULT_PAGE_SIZE = 20;

    /** 列表每页条数上限 */
    public static final int MAX_PAGE_SIZE = 50;

    /** 请求属性：已通过 Agent 令牌认证 */
    public static final String ATTR_AUTHENTICATED = "AGENT_AUTHENTICATED";

    /** 请求属性：令牌 ID */
    public static final String ATTR_TOKEN_ID = "AGENT_TOKEN_ID";

    /** 请求属性：令牌前缀 */
    public static final String ATTR_TOKEN_PREFIX = "AGENT_TOKEN_PREFIX";

    /** 请求属性：令牌过期时间（毫秒时间戳，空表示永不过期） */
    public static final String ATTR_TOKEN_EXPIRE_AT = "AGENT_TOKEN_EXPIRE_AT";

    /** 请求属性：链路 ID */
    public static final String ATTR_TRACE_ID = "AGENT_TRACE_ID";

    /** 请求属性：审计操作类型（PREVIEW/WRITE/CONFIRM_REJECTED，缺省为 QUERY） */
    public static final String ATTR_OPERATION = "AGENT_OPERATION";

    /** 请求属性：审计目标 ID（由业务接口回填） */
    public static final String ATTR_TARGET_ID = "AGENT_TARGET_ID";

    /** 请求属性：审计目标名称（由业务接口回填） */
    public static final String ATTR_TARGET_NAME = "AGENT_TARGET_NAME";

    /** 缓存：令牌实体（按哈希） */
    public static final String CACHE_TOKEN = "agent:token:";

    /** 缓存：令牌 + 组织对应的用户信息 */
    public static final String CACHE_USER = "agent:user:";

    /** 缓存：账号级每分钟请求计数 */
    public static final String CACHE_RATE_ACCOUNT = "agent:rate:acct:";

    /** 缓存：账号级每分钟写操作计数 */
    public static final String CACHE_WRITE_MINUTE = "agent:write:min:";

    /** 缓存：账号级每天写操作计数 */
    public static final String CACHE_WRITE_DAY = "agent:write:day:";

    /** 缓存：最后使用时间节流标记 */
    public static final String CACHE_LAST_USED = "agent:last-used:";

    /** 缓存：确认令牌 */
    public static final String CACHE_CONFIRM = "agent:confirm:";

    /** 缓存：确认令牌执行锁 */
    public static final String CACHE_CONFIRM_LOCK = "agent:confirm:lock:";

    /** 缓存：确认令牌执行结果（幂等返回） */
    public static final String CACHE_CONFIRM_RESULT = "agent:confirm:result:";

    /** 审计操作类型：查询 */
    public static final String OPERATION_QUERY = "QUERY";

    /** 审计操作类型：预览 */
    public static final String OPERATION_PREVIEW = "PREVIEW";

    /** 审计操作类型：确认写入 */
    public static final String OPERATION_WRITE = "WRITE";

    /** 审计操作类型：确认被拒 */
    public static final String OPERATION_CONFIRM_REJECTED = "CONFIRM_REJECTED";

    private AgentCons() {
    }
}
