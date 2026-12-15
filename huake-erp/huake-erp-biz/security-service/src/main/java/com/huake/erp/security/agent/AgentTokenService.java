package com.huake.erp.security.agent;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.crypto.SecureUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.config.agent.AgentRateLimiter;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.AgentCons;
import com.huake.erp.model.base.enums.ClientTypeEnum;
import com.huake.erp.model.base.msg.AgentErrorCode;
import com.huake.erp.model.base.vo.agent.AgentPageRespVo;
import com.huake.erp.model.system.entity.AgentApiToken;
import com.huake.erp.security.dao.AgentApiTokenMapper;
import com.huake.erp.security.exception.AgentAccessException;
import com.huake.erp.security.model.AgentServiceAccessStatus;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.agent.AgentAssistantStatusRespVo;
import com.huake.erp.security.model.agent.AgentAuthRespDto;
import com.huake.erp.security.model.agent.AgentOrgRespVo;
import com.huake.erp.security.model.agent.AgentTokenCreateReqVo;
import com.huake.erp.security.model.agent.AgentTokenCreateRespVo;
import com.huake.erp.security.model.agent.AgentTokenRespVo;
import com.huake.erp.security.service.AgentServiceAuthorizationService;
import com.huake.erp.security.service.SecurityUserInfoService;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.event.AccountPasswordChangedEvent;
import com.huake.erp.user.event.UserDisabledEvent;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.user.vo.resp.SysAccountOrgStatusVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.EventListener;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import javax.annotation.Resource;
import java.security.SecureRandom;
import java.text.MessageFormat;
import java.util.Base64;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * AI Agent API 令牌服务：生成、列表、查看、吊销、请求认证
 *
 * <p>令牌属于“租户 + 组织 + 用户”：在哪个组织生成就只能在哪个组织使用，防止不同组织的数据串用。
 * 同一账号在多个组织各有各的令牌，CLI 本地可同时保存多个，每条命令按组织选用。</p>
 *
 * @author kian
 * @since 2026-10-20
 */
@Slf4j
@Service
public class AgentTokenService {

    /**
     * HTTP 401
     */
    private static final int HTTP_UNAUTHORIZED = 401;

    /**
     * HTTP 400
     */
    private static final int HTTP_BAD_REQUEST = 400;

    /**
     * HTTP 403
     */
    private static final int HTTP_FORBIDDEN = 403;

    /**
     * HTTP 429
     */
    private static final int HTTP_TOO_MANY_REQUESTS = 429;

    /**
     * 令牌有效
     */
    private static final int STATUS_ACTIVE = 1;

    /**
     * 令牌已吊销
     */
    private static final int STATUS_REVOKED = 0;

    /**
     * 令牌实体缓存秒数
     */
    private static final long TOKEN_CACHE_SECONDS = 300L;

    /**
     * 用户信息缓存秒数（权限变更最多延迟该时长生效）
     */
    private static final long USER_CACHE_SECONDS = 60L;

    /**
     * 用户、组织、租户启用状态值
     */
    private static final Integer ENABLED = 0;

    /**
     * 组织可用
     */
    private static final String ORG_STATUS_AVAILABLE = "AVAILABLE";

    /**
     * 账号在该组织的用户已被禁用
     */
    private static final String ORG_STATUS_USER_DISABLED = "USER_DISABLED";

    /**
     * 组织或所在租户已停用
     */
    private static final String ORG_STATUS_ORG_DISABLED = "ORG_DISABLED";

    /**
     * 未被授权使用 AI Agent 服务（租户未开通、组织或用户未授权）
     */
    private static final String ORG_STATUS_NOT_AUTHORIZED = "NOT_AUTHORIZED";

    /**
     * 最后使用信息写库节流秒数
     */
    private static final long LAST_USED_THROTTLE_SECONDS = 60L;

    /**
     * 令牌随机字节数（32 字节 = 256 位）
     */
    private static final int TOKEN_RANDOM_BYTES = 32;

    /**
     * 安全随机数
     */
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    @Resource
    private AgentApiTokenMapper tokenMapper;

    @Resource
    private SysUserQueryService sysUserQueryService;

    @Resource
    private SecurityUserInfoService securityUserInfoService;

    @Resource
    private AgentServiceAuthorizationService authorizationService;

    @Resource
    private AgentTokenCipher tokenCipher;

    @Resource
    private AgentRateLimiter rateLimiter;

    /**
     * 每个组织用户的有效令牌上限（配置项名沿用 max-per-account）
     */
    @Value("${agent.token.max-per-account:10}")
    private int maxTokenPerUser;

    /**
     * CLI 安装脚本地址根
     */
    @Value("${agent.cli.install-base-url:https://erp.jiufire.com/agent-cli}")
    private String cliInstallBaseUrl;

    // ==================== 请求认证 ====================

    /**
     * 认证 Agent 请求：令牌 → 令牌所属组织须与请求组织一致 → 账号级限流 → 组织用户 → 三级授权
     *
     * @param apiKey   令牌明文
     * @param orgId    组织 ID
     * @param clientIp 客户端 IP
     * @param weight   本次请求的限流权重；0 表示不计数（邮件服务内部认证，由邮件服务自行计数）
     * @return 认证结果
     * @throws AgentAccessException 认证、授权失败或超出限流
     */
    public AgentAuthRespDto authenticate(String apiKey, Long orgId, String clientIp, int weight) {
        if (CharSequenceUtil.isBlank(apiKey) || !apiKey.startsWith(AgentCons.TOKEN_PREFIX)) {
            throw new AgentAccessException(AgentErrorCode.TOKEN_INVALID, HTTP_UNAUTHORIZED);
        }
        if (orgId == null || orgId <= 0) {
            throw new AgentAccessException(AgentErrorCode.ORG_REQUIRED, HTTP_BAD_REQUEST);
        }
        AgentApiToken token = loadActiveToken(SecureUtil.sha256(apiKey));
        if (!Objects.equals(token.getOrgId(), orgId)) {
            throw new AgentAccessException(AgentErrorCode.TOKEN_ORG_MISMATCH, HTTP_FORBIDDEN);
        }
        long retryAfter = rateLimiter.acquireAccount(token.getAccountId(), weight);
        if (retryAfter > 0) {
            throw AgentAccessException.retryAfter(AgentErrorCode.RATE_LIMITED, HTTP_TOO_MANY_REQUESTS, retryAfter);
        }
        SecurityUserInfo user = loadOrgUser(token);
        try {
            // API 令牌身份有缓存，也必须实时核对租户禁用和清理状态。
            securityUserInfoService.checkTenantLogin(user.getTenantId());
        } catch (AuthenticationException e) {
            throw new AgentAccessException(AgentErrorCode.SERVICE_NOT_AUTHORIZED, HTTP_FORBIDDEN, e.getMessage());
        }
        touchLastUsed(token.getId(), orgId, clientIp);

        AgentAuthRespDto respDto = new AgentAuthRespDto();
        respDto.setTokenId(token.getId());
        respDto.setTokenPrefix(token.getTokenPrefix());
        respDto.setTokenExpireAt(token.getExpireTime() == null ? null : token.getExpireTime().getTime());
        respDto.setUser(user);
        return respDto;
    }

    /**
     * 令牌所属的组织及其可用状态（不需要组织 ID）：CLI 添加令牌时据此记下组织 ID 与组织名
     *
     * @param apiKey 令牌明文
     * @return 令牌所属组织（只有一个）
     * @throws AgentAccessException 令牌无效、超出限流，或令牌所属用户已被禁用（同时销毁该用户在该组织的令牌）
     */
    public List<AgentOrgRespVo> listOrgs(String apiKey) {
        if (CharSequenceUtil.isBlank(apiKey) || !apiKey.startsWith(AgentCons.TOKEN_PREFIX)) {
            throw new AgentAccessException(AgentErrorCode.TOKEN_INVALID, HTTP_UNAUTHORIZED);
        }
        AgentApiToken token = loadActiveToken(SecureUtil.sha256(apiKey));
        long retryAfter = rateLimiter.acquireAccount(token.getAccountId(), 1);
        if (retryAfter > 0) {
            throw AgentAccessException.retryAfter(AgentErrorCode.RATE_LIMITED, HTTP_TOO_MANY_REQUESTS, retryAfter);
        }
        SysAccountOrgStatusVo membership = membershipOf(token);
        AgentOrgRespVo vo = new AgentOrgRespVo();
        vo.setOrgId(String.valueOf(membership.getOrgId()));
        vo.setUserId(String.valueOf(token.getUserId()));
        vo.setOrgName(membership.getOrgName());
        vo.setTenantName(membership.getTenantName());
        vo.setDefaultOrg(Boolean.TRUE.equals(membership.getIsDefaultOrg()));
        try {
            loadOrgUser(token);
            vo.setStatus(ORG_STATUS_AVAILABLE);
        } catch (AgentAccessException e) {
            if (e.getErrorCode().getCode() == AgentErrorCode.TOKEN_AUTO_REVOKED.getCode()) {
                throw e;
            }
            vo.setStatus(orgStatusOf(e));
            vo.setMessage(translate(e));
        }
        vo.setAuthorized(ORG_STATUS_AVAILABLE.equals(vo.getStatus()));
        return List.of(vo);
    }

    /**
     * 组织不可用的原因分类
     */
    private String orgStatusOf(AgentAccessException e) {
        int code = e.getErrorCode().getCode();
        if (code == AgentErrorCode.USER_DISABLED_IN_ORG.getCode()) {
            return ORG_STATUS_USER_DISABLED;
        }
        if (code == AgentErrorCode.ORG_UNAVAILABLE.getCode()) {
            return ORG_STATUS_ORG_DISABLED;
        }
        return ORG_STATUS_NOT_AUTHORIZED;
    }

    /**
     * 异常的完整提示（含参数），用于组织列表说明不可用原因
     */
    private String translate(AgentAccessException e) {
        Object[] args = e.getArgs();
        if (e.getErrorCode().getCode() == AgentErrorCode.SERVICE_NOT_AUTHORIZED.getCode() && args != null && args.length > 0 && args[0] != null) {
            // 未授权：直接给出租户 / 组织 / 用户哪一级未授权
            return String.valueOf(args[0]);
        }
        return args == null || args.length == 0 ? e.getErrorCode().getMessage()
                : MessageFormat.format(e.getErrorCode().getMessage(), args);
    }

    /**
     * 用户在某组织被禁用后：只销毁该用户（即该账号在这个组织）的令牌，账号在其他组织的令牌不受影响
     *
     * @param event 用户禁用事件
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onUserDisabled(UserDisabledEvent event) {
        try {
            CollUtil.emptyIfNull(event.getUserIds()).stream().filter(Objects::nonNull).distinct()
                    .forEach(userId -> revokeAllOfUser(userId, "用户在该组织被禁用"));
        } catch (Exception e) {
            // 销毁失败不影响禁用；认证时仍会按启用状态拒绝并补做销毁
            log.error("用户禁用后销毁Agent令牌失败: userIds={}", event.getUserIds(), e);
        }
    }

    /**
     * 账号密码修改后销毁该账号的全部令牌：企业常把离职员工账号改密码后交给新员工，原先连上的 AI 助手必须立即失效。
     * 在修改密码的事务内同步执行，销毁失败则改密码一并回滚。
     *
     * @param event 密码修改事件
     */
    @EventListener
    public void onAccountPasswordChanged(AccountPasswordChangedEvent event) {
        CollUtil.emptyIfNull(event.getAccountIds()).stream().filter(Objects::nonNull).distinct()
                .forEach(accountId -> revokeAllOfAccount(accountId, "账号密码已修改"));
    }

    /**
     * 销毁账号在所有组织的有效令牌（改密码）
     */
    private void revokeAllOfAccount(Long accountId, String reason) {
        revokeActive(AgentApiToken::getAccountId, accountId, reason);
    }

    /**
     * 销毁某组织用户的有效令牌（该用户在该组织被禁用）
     */
    private void revokeAllOfUser(Long userId, String reason) {
        revokeActive(AgentApiToken::getUserId, userId, reason);
    }

    /**
     * 按账号或组织用户销毁有效令牌，并在事务提交后再清一次缓存
     */
    private void revokeActive(SFunction<AgentApiToken, Long> column, Long value, String reason) {
        List<AgentApiToken> tokens = tokenMapper.selectList(new LambdaQueryWrapper<AgentApiToken>()
                .select(AgentApiToken::getId, AgentApiToken::getTokenHash)
                .eq(column, value)
                .eq(AgentApiToken::getStatus, STATUS_ACTIVE));
        if (tokens.isEmpty()) {
            return;
        }
        tokenMapper.update(null, new LambdaUpdateWrapper<AgentApiToken>()
                .set(AgentApiToken::getStatus, STATUS_REVOKED)
                .set(AgentApiToken::getRevokedTime, new Date())
                .eq(column, value)
                .eq(AgentApiToken::getStatus, STATUS_ACTIVE));
        tokens.forEach(this::evict);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            // 提交前并发的认证请求可能读到未提交的有效状态并重新写入缓存，提交后再清一次
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    tokens.forEach(AgentTokenService.this::evict);
                }
            });
        }
        log.info("Agent令牌已自动销毁: value={}, count={}, reason={}", value, tokens.size(), reason);
    }

    /**
     * 按哈希加载有效令牌（Redis 缓存）
     */
    private AgentApiToken loadActiveToken(String hash) {
        String cacheKey = AgentCons.CACHE_TOKEN + hash;
        AgentApiToken token = RedisUtil.strGet(cacheKey);
        // 升级前缓存的令牌没有所属组织，按未命中重新加载
        if (token == null || token.getOrgId() == null) {
            token = tokenMapper.selectOne(new LambdaQueryWrapper<AgentApiToken>()
                    .eq(AgentApiToken::getTokenHash, hash)
                    .eq(AgentApiToken::getStatus, STATUS_ACTIVE)
                    .last("LIMIT 1"));
            if (token != null) {
                RedisUtil.strSet(cacheKey, token, TOKEN_CACHE_SECONDS);
            }
        }
        if (token == null || !Objects.equals(token.getStatus(), STATUS_ACTIVE)) {
            throw new AgentAccessException(AgentErrorCode.TOKEN_INVALID, HTTP_UNAUTHORIZED);
        }
        if (token.getExpireTime() != null && token.getExpireTime().before(new Date())) {
            throw new AgentAccessException(AgentErrorCode.TOKEN_INVALID, HTTP_UNAUTHORIZED);
        }
        return token;
    }

    /**
     * 令牌所属组织用户的状态；该用户已被禁用或移出组织时销毁其令牌（禁用事件未及时处理时在此补做）
     */
    private SysAccountOrgStatusVo membershipOf(AgentApiToken token) {
        SysAccountOrgStatusVo membership = CollUtil.emptyIfNull(sysUserQueryService.listAccountOrgStatus(token.getAccountId())).stream()
                .filter(item -> Objects.equals(item.getUserId(), token.getUserId()) && Objects.equals(item.getOrgId(), token.getOrgId()))
                .findFirst()
                .orElse(null);
        if (membership == null || !Objects.equals(membership.getUserStatus(), ENABLED)) {
            revokeAllOfUser(token.getUserId(), membership == null ? "用户已移出该组织" : "用户在该组织被禁用");
            throw new AgentAccessException(AgentErrorCode.TOKEN_AUTO_REVOKED, HTTP_UNAUTHORIZED);
        }
        return membership;
    }

    /**
     * 加载令牌所属的组织用户，并校验三级授权（结果缓存 60 秒）
     */
    private SecurityUserInfo loadOrgUser(AgentApiToken token) {
        String cacheKey = AgentCons.CACHE_USER + token.getId() + ":" + token.getOrgId();
        SecurityUserInfo cached = RedisUtil.strGet(cacheKey);
        if (cached != null) {
            return cached;
        }
        SysAccountOrgStatusVo membership = membershipOf(token);
        if (!Objects.equals(membership.getOrgEnabled(), ENABLED) || !Objects.equals(membership.getTenantEnabled(), ENABLED)) {
            throw new AgentAccessException(AgentErrorCode.ORG_UNAVAILABLE, HTTP_FORBIDDEN, membership.getOrgName());
        }

        SecurityUserInfo user;
        try {
            user = securityUserInfoService.findUserByUserId(membership.getUserId(), ClientTypeEnum.web.name());
        } catch (AuthenticationException e) {
            // 账号禁用、组织停用、租户到期等与登录相同的限制
            throw new AgentAccessException(AgentErrorCode.SERVICE_NOT_AUTHORIZED, HTTP_FORBIDDEN, e.getMessage());
        }
        AgentServiceAccessStatus accessStatus = authorizationService.check(user);
        if (!Boolean.TRUE.equals(accessStatus.getAuthorized())) {
            throw new AgentAccessException(AgentErrorCode.SERVICE_NOT_AUTHORIZED, HTTP_FORBIDDEN, accessStatus.getMessage());
        }
        // 普通登录会初始化 originalUser，联系人删除、跟进记录等既有业务依赖它
        if (user.getOriginalUser() == null) {
            SecurityUserInfo originalUser = new SecurityUserInfo();
            BeanUtils.copyProperties(user, originalUser);
            user.setOriginalUser(originalUser);
        }
        RedisUtil.strSet(cacheKey, user, USER_CACHE_SECONDS);
        return user;
    }

    /**
     * 节流更新最后使用信息（令牌只在所属组织使用，即该组织的最后使用时间）；失败不影响请求
     */
    private void touchLastUsed(Long tokenId, Long orgId, String clientIp) {
        try {
            if (!Boolean.TRUE.equals(RedisUtil.strSetIfAbsent(AgentCons.CACHE_LAST_USED + tokenId, "1", LAST_USED_THROTTLE_SECONDS))) {
                return;
            }
            tokenMapper.update(null, new LambdaUpdateWrapper<AgentApiToken>()
                    .set(AgentApiToken::getLastUsedTime, new Date())
                    .set(AgentApiToken::getLastUsedIp, clientIp)
                    .set(AgentApiToken::getLastUsedOrgId, orgId)
                    .eq(AgentApiToken::getId, tokenId));
        } catch (Exception e) {
            log.warn("更新Agent令牌最后使用信息失败: tokenId={}, error={}", tokenId, e.getMessage());
        }
    }

    // ==================== 令牌管理 ====================

    /**
     * 当前登录用户的开通状态
     *
     * @return 状态
     */
    public AgentAssistantStatusRespVo status() {
        SecurityUserInfo user = SecurityUtil.getUser();
        AgentServiceAccessStatus accessStatus = authorizationService.check(user);
        AgentAssistantStatusRespVo respVo = new AgentAssistantStatusRespVo();
        respVo.setAuthorized(Boolean.TRUE.equals(accessStatus.getAuthorized()) && user.getOrgId() != null);
        respVo.setMessage(accessStatus.getMessage());
        respVo.setOrgId(user.getOrgId() == null ? null : String.valueOf(user.getOrgId()));
        respVo.setOrgName(user.getOrgName());
        respVo.setTenantName(user.getTenantName());
        respVo.setActiveTokenCount((int) countActive(user));
        respVo.setMaxTokenCount(maxTokenPerUser);
        respVo.setCliInstallBaseUrl(CharSequenceUtil.removeSuffix(cliInstallBaseUrl, "/"));
        return respVo;
    }

    /**
     * 生成令牌；配置了加密密钥时另存密文，所有者之后可再次查看
     *
     * @param reqVo 名称与有效期
     * @return 令牌明文
     */
    @Transactional(rollbackFor = Exception.class)
    public AgentTokenCreateRespVo create(AgentTokenCreateReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        checkAuthorized(user);
        if (countActive(user) >= maxTokenPerUser) {
            throw new AgentAccessException(AgentErrorCode.TOKEN_LIMIT_EXCEEDED, HTTP_BAD_REQUEST, maxTokenPerUser);
        }
        String rawToken = generateToken();
        AgentApiToken token = new AgentApiToken();
        token.setTenantId(user.getTenantId());
        token.setAccountId(user.getAccountId());
        token.setOrgId(user.getOrgId());
        token.setUserId(user.getUserId());
        token.setTokenName(reqVo.getTokenName().trim());
        token.setTokenPrefix(rawToken.substring(0, AgentCons.TOKEN_DISPLAY_PREFIX_LENGTH));
        token.setTokenHash(SecureUtil.sha256(rawToken));
        token.setTokenCipher(tokenCipher.encrypt(rawToken));
        token.setStatus(STATUS_ACTIVE);
        Integer expireDays = reqVo.getExpireDays();
        if (expireDays != null && expireDays > 0) {
            token.setExpireTime(DateUtil.endOfDay(DateUtil.offsetDay(new Date(), expireDays)));
        }
        tokenMapper.insert(token);
        log.info("Agent令牌已生成: id={}, userId={}, orgId={}, prefix={}", token.getId(), token.getUserId(), token.getOrgId(), token.getTokenPrefix());

        AgentTokenCreateRespVo respVo = new AgentTokenCreateRespVo();
        respVo.setId(token.getId());
        respVo.setTokenName(token.getTokenName());
        respVo.setToken(rawToken);
        respVo.setTokenPrefix(token.getTokenPrefix());
        respVo.setExpireTime(token.getExpireTime() == null ? null : DateUtil.formatDateTime(token.getExpireTime()));
        return respVo;
    }

    /**
     * 当前用户在当前组织的令牌列表（含已销毁，按创建时间倒序）
     *
     * @return 令牌列表
     */
    public List<AgentTokenRespVo> list() {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<AgentApiToken> tokens = tokenMapper.selectList(new LambdaQueryWrapper<AgentApiToken>()
                .select(AgentApiToken::getId, AgentApiToken::getTokenName, AgentApiToken::getTokenPrefix,
                        AgentApiToken::getStatus, AgentApiToken::getExpireTime, AgentApiToken::getCreateTime,
                        AgentApiToken::getLastUsedTime, AgentApiToken::getTokenCipher)
                .eq(AgentApiToken::getUserId, user.getUserId())
                .orderByDesc(AgentApiToken::getCreateTime));
        Date now = new Date();
        return tokens.stream().map(token -> {
            AgentTokenRespVo vo = new AgentTokenRespVo();
            vo.setId(token.getId());
            vo.setTokenName(token.getTokenName());
            vo.setTokenPrefix(token.getTokenPrefix());
            vo.setStatus(token.getStatus());
            vo.setExpireTime(format(token.getExpireTime()));
            vo.setExpired(token.getExpireTime() != null && token.getExpireTime().before(now));
            vo.setLastUsedTime(format(token.getLastUsedTime()));
            vo.setCreateTime(format(token.getCreateTime()));
            // 以能否解密为准：未保存密文、服务端密钥未配置或已变更时都不能查看，界面不再显示“查看”
            vo.setViewable(Objects.equals(token.getStatus(), STATUS_ACTIVE) && CharSequenceUtil.isNotBlank(token.getTokenCipher())
                    && tokenCipher.decrypt(token.getTokenCipher()) != null);
            return vo;
        }).collect(Collectors.toList());
    }

    /**
     * 令牌管理分页：当前组织内数据权限范围人员的令牌（不含明文）
     *
     * @param owners   用户 ID → 用户（数据权限范围内）
     * @param keyword  关键字：令牌名称、前缀或人员姓名
     * @param pageNum  页码
     * @param pageSize 每页条数
     * @return 分页
     */
    public AgentPageRespVo<AgentTokenRespVo> teamPage(Map<Long, SysUser> owners, String keyword, int pageNum, int pageSize) {
        if (owners.isEmpty()) {
            return AgentPageRespVo.of(Collections.emptyList(), pageNum, pageSize, 0);
        }
        // 关键字先匹配人员姓名，匹配不到再按令牌名称、前缀查
        String kw = CharSequenceUtil.trim(keyword);
        Set<Long> nameMatched = CharSequenceUtil.isBlank(kw) ? Set.of() : owners.entrySet().stream()
                .filter(e -> CharSequenceUtil.contains(e.getValue().getRealName(), kw))
                .map(Map.Entry::getKey).collect(Collectors.toSet());
        Set<Long> userIds = nameMatched.isEmpty() ? owners.keySet() : nameMatched;
        String tokenKeyword = nameMatched.isEmpty() ? kw : null;
        Page<AgentApiToken> page = tokenMapper.selectPage(new Page<>(pageNum, pageSize), new LambdaQueryWrapper<AgentApiToken>()
                .select(AgentApiToken::getId, AgentApiToken::getUserId, AgentApiToken::getTokenName, AgentApiToken::getTokenPrefix,
                        AgentApiToken::getStatus, AgentApiToken::getExpireTime, AgentApiToken::getCreateTime,
                        AgentApiToken::getLastUsedTime)
                .eq(AgentApiToken::getOrgId, SecurityUtil.getUser().getOrgId())
                .in(AgentApiToken::getUserId, userIds)
                .and(CharSequenceUtil.isNotBlank(tokenKeyword), w -> w.like(AgentApiToken::getTokenName, tokenKeyword)
                        .or().likeRight(AgentApiToken::getTokenPrefix, tokenKeyword))
                .orderByAsc(AgentApiToken::getStatus)
                .orderByDesc(AgentApiToken::getCreateTime));
        Date now = new Date();
        List<AgentTokenRespVo> list = page.getRecords().stream().map(token -> {
            SysUser owner = owners.get(token.getUserId());
            AgentTokenRespVo vo = new AgentTokenRespVo();
            vo.setId(token.getId());
            vo.setUserId(owner == null ? null : owner.getUserId());
            vo.setUserName(owner == null ? null : owner.getRealName());
            vo.setTokenName(token.getTokenName());
            vo.setTokenPrefix(token.getTokenPrefix());
            vo.setStatus(token.getStatus());
            vo.setExpireTime(format(token.getExpireTime()));
            vo.setExpired(token.getExpireTime() != null && token.getExpireTime().before(now));
            vo.setLastUsedTime(format(token.getLastUsedTime()));
            vo.setCreateTime(format(token.getCreateTime()));
            vo.setViewable(Boolean.FALSE);
            return vo;
        }).collect(Collectors.toList());
        return AgentPageRespVo.of(list, pageNum, pageSize, page.getTotal());
    }

    /**
     * 有过令牌的用户（令牌管理人员筛选项）
     *
     * @param userIds 候选用户
     * @return 其中有令牌的用户
     */
    public Set<Long> usersWithTokens(Collection<Long> userIds) {
        if (CollUtil.isEmpty(userIds)) {
            return Collections.emptySet();
        }
        return tokenMapper.selectList(new QueryWrapper<AgentApiToken>().select("DISTINCT user_id")
                        .in("user_id", userIds))
                .stream().filter(Objects::nonNull).map(AgentApiToken::getUserId).collect(Collectors.toSet());
    }

    /**
     * 查看当前用户在当前组织某个有效令牌的明文
     *
     * @param tokenId 令牌 ID
     * @return 令牌明文
     */
    public AgentTokenCreateRespVo reveal(Long tokenId) {
        SecurityUserInfo user = SecurityUtil.getUser();
        AgentApiToken token = tokenMapper.selectOne(new LambdaQueryWrapper<AgentApiToken>()
                .select(AgentApiToken::getId, AgentApiToken::getUserId, AgentApiToken::getTokenName,
                        AgentApiToken::getTokenPrefix, AgentApiToken::getExpireTime, AgentApiToken::getTokenCipher)
                .eq(AgentApiToken::getId, tokenId)
                .eq(AgentApiToken::getUserId, user.getUserId())
                .eq(AgentApiToken::getStatus, STATUS_ACTIVE));
        if (token == null) {
            throw new AgentAccessException(AgentErrorCode.TOKEN_NOT_EXIST, HTTP_BAD_REQUEST);
        }
        String rawToken = tokenCipher.decrypt(token.getTokenCipher());
        if (rawToken == null) {
            throw new AgentAccessException(AgentErrorCode.TOKEN_NOT_VIEWABLE, HTTP_BAD_REQUEST);
        }
        log.info("Agent令牌明文被查看: id={}, userId={}, prefix={}", token.getId(), token.getUserId(), token.getTokenPrefix());

        AgentTokenCreateRespVo respVo = new AgentTokenCreateRespVo();
        respVo.setId(token.getId());
        respVo.setTokenName(token.getTokenName());
        respVo.setToken(rawToken);
        respVo.setTokenPrefix(token.getTokenPrefix());
        respVo.setExpireTime(format(token.getExpireTime()));
        return respVo;
    }

    /**
     * 销毁当前用户在当前组织的令牌，立即生效
     *
     * @param tokenId 令牌 ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void revoke(Long tokenId) {
        revoke(tokenId, Collections.singleton(SecurityUtil.getUser().getUserId()));
    }

    /**
     * 销毁令牌：令牌须属于给定的组织用户（本人，或令牌管理中数据权限内的人员）
     *
     * @param tokenId        令牌 ID
     * @param allowedUserIds 允许操作的组织用户
     */
    public void revoke(Long tokenId, Collection<Long> allowedUserIds) {
        if (CollUtil.isEmpty(allowedUserIds)) {
            throw new AgentAccessException(AgentErrorCode.TOKEN_NOT_EXIST, HTTP_BAD_REQUEST);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        AgentApiToken token = tokenMapper.selectOne(new LambdaQueryWrapper<AgentApiToken>()
                .eq(AgentApiToken::getId, tokenId)
                .in(AgentApiToken::getUserId, allowedUserIds)
                .eq(AgentApiToken::getStatus, STATUS_ACTIVE));
        if (token == null) {
            throw new AgentAccessException(AgentErrorCode.TOKEN_NOT_EXIST, HTTP_BAD_REQUEST);
        }
        tokenMapper.update(null, new LambdaUpdateWrapper<AgentApiToken>()
                .set(AgentApiToken::getStatus, STATUS_REVOKED)
                .set(AgentApiToken::getRevokedTime, new Date())
                .eq(AgentApiToken::getId, tokenId));
        evict(token);
        log.info("Agent令牌已销毁: id={}, userId={}, prefix={}, operatorUserId={}", token.getId(), token.getUserId(),
                token.getTokenPrefix(), user.getUserId());
    }

    /**
     * 清除令牌与其用户缓存
     */
    private void evict(AgentApiToken token) {
        RedisUtil.delete(AgentCons.CACHE_TOKEN + token.getTokenHash());
        RedisUtil.delByPattern(AgentCons.CACHE_USER + token.getId() + ":", RedisUtil.LikeType.AFTER);
    }

    /**
     * 当前用户必须已授权 AI Agent 服务，且为组织用户（租户管理员账号不支持）
     */
    private void checkAuthorized(SecurityUserInfo user) {
        if (user.getOrgId() == null || user.getAccountId() == null) {
            throw new AgentAccessException(AgentErrorCode.SERVICE_NOT_AUTHORIZED, HTTP_FORBIDDEN,
                    AgentServiceAuthorizationService.USER_DENIED_MESSAGE);
        }
        AgentServiceAccessStatus accessStatus = authorizationService.check(user);
        if (!Boolean.TRUE.equals(accessStatus.getAuthorized())) {
            throw new AgentAccessException(AgentErrorCode.SERVICE_NOT_AUTHORIZED, HTTP_FORBIDDEN, accessStatus.getMessage());
        }
    }

    /**
     * 当前用户在当前组织的有效令牌数
     */
    private long countActive(SecurityUserInfo user) {
        if (user.getUserId() == null) {
            return 0;
        }
        return tokenMapper.selectCount(new LambdaQueryWrapper<AgentApiToken>()
                .eq(AgentApiToken::getUserId, user.getUserId())
                .eq(AgentApiToken::getStatus, STATUS_ACTIVE));
    }

    /**
     * 生成令牌明文：jf_ + 43 位 base64url（256 位随机）
     */
    private String generateToken() {
        byte[] bytes = new byte[TOKEN_RANDOM_BYTES];
        SECURE_RANDOM.nextBytes(bytes);
        return AgentCons.TOKEN_PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String format(Date date) {
        return date == null ? null : DateUtil.formatDateTime(date);
    }
}
