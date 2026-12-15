package com.huake.erp.wecom.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.model.BaseModel;
import com.huake.erp.model.base.msg.WecomErrorCode;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysOrganization;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysOrganizationService;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.wecom.client.WecomApiClient;
import com.huake.erp.wecom.constant.WecomConstants;
import com.huake.erp.wecom.dao.WecomCallbackEventMapper;
import com.huake.erp.wecom.dao.WecomCorpAppMapper;
import com.huake.erp.wecom.dao.WecomExternalCustomerMapper;
import com.huake.erp.wecom.dao.WecomInternalUserBindMapper;
import com.huake.erp.wecom.dao.WecomInternalUserMapper;
import com.huake.erp.wecom.dao.WecomOrgBindMapper;
import com.huake.erp.wecom.dao.WecomOrgConfigMapper;
import com.huake.erp.wecom.dto.ArchiveContactPhoneUpdateResult;
import com.huake.erp.wecom.dto.ArchiveContactSnapshot;
import com.huake.erp.wecom.dto.CallbackMaterial;
import com.huake.erp.wecom.dto.InternalUserPageDto;
import com.huake.erp.wecom.dto.PrecheckCache;
import com.huake.erp.wecom.dto.SensitiveInfoAuthSession;
import com.huake.erp.wecom.dto.WecomOrgBindOverviewCountDto;
import com.huake.erp.wecom.entity.WecomCallbackEvent;
import com.huake.erp.wecom.entity.WecomCorpApp;
import com.huake.erp.wecom.entity.WecomDomainVerification;
import com.huake.erp.wecom.entity.WecomExternalCustomer;
import com.huake.erp.wecom.entity.WecomExternalCustomerFollow;
import com.huake.erp.wecom.entity.WecomExternalCustomerRelation;
import com.huake.erp.wecom.entity.WecomInternalUser;
import com.huake.erp.wecom.entity.WecomInternalUserBind;
import com.huake.erp.wecom.entity.WecomOrgBind;
import com.huake.erp.wecom.entity.WecomOrgConfig;
import com.huake.erp.wecom.security.WecomCallbackCrypto;
import com.huake.erp.wecom.security.WecomSecretCipher;
import com.huake.erp.wecom.vo.req.CreateCorpAppReqVo;
import com.huake.erp.wecom.vo.req.ExternalCustomerArchivePageReqVo;
import com.huake.erp.wecom.vo.req.ExternalCustomerPageReqVo;
import com.huake.erp.wecom.vo.req.ExternalCustomerPrimaryContactPageReqVo;
import com.huake.erp.wecom.vo.req.ExternalCustomerPrimaryCustomerContactPageReqVo;
import com.huake.erp.wecom.vo.req.ExternalCustomerRelationCreateReqVo;
import com.huake.erp.wecom.vo.req.ExternalCustomerRelationPromptReqVo;
import com.huake.erp.wecom.vo.req.InternalUserMatchReqVo;
import com.huake.erp.wecom.vo.req.InternalUserPageReqVo;
import com.huake.erp.wecom.vo.req.OrgConfigUpdateReqVo;
import com.huake.erp.wecom.vo.req.OwnershipSyncReqVo;
import com.huake.erp.wecom.vo.req.UpdateCredentialReqVo;
import com.huake.erp.wecom.vo.req.WecomArchiveActiveContactReqVo;
import com.huake.erp.wecom.vo.req.WecomBpArchiveFunnelReqVo;
import com.huake.erp.wecom.vo.req.WecomCustomerArchiveFunnelReqVo;
import com.huake.erp.wecom.vo.resp.ArchiveCandidateRespVo;
import com.huake.erp.wecom.vo.resp.CallbackConfigRespVo;
import com.huake.erp.wecom.vo.resp.CorpAppCreateBindRespVo;
import com.huake.erp.wecom.vo.resp.CorpAppOnboardingProgressRespVo;
import com.huake.erp.wecom.vo.resp.CorpAppRespVo;
import com.huake.erp.wecom.vo.resp.CurrentInternalUserRespVo;
import com.huake.erp.wecom.vo.resp.DomainVerificationRespVo;
import com.huake.erp.wecom.vo.resp.ExternalCustomerArchiveContactRespVo;
import com.huake.erp.wecom.vo.resp.ExternalCustomerRelationGroupRespVo;
import com.huake.erp.wecom.vo.resp.ExternalCustomerRelationPromptRespVo;
import com.huake.erp.wecom.vo.resp.ExternalCustomerRelationRespVo;
import com.huake.erp.wecom.vo.resp.ExternalCustomerRespVo;
import com.huake.erp.wecom.vo.resp.InternalUserRespVo;
import com.huake.erp.wecom.vo.resp.OrgBindOverviewRespVo;
import com.huake.erp.wecom.vo.resp.OrgBindRespVo;
import com.huake.erp.wecom.vo.resp.OrgConfigRespVo;
import com.huake.erp.wecom.vo.resp.SensitiveInfoAuthSessionRespVo;
import com.huake.erp.wecom.vo.resp.WecomArchiveActiveContactRespVo;
import com.huake.erp.wecom.vo.resp.WecomArchiveCategoryRespVo;
import com.huake.erp.wecom.vo.resp.WecomAssociatedCustomerArchiveRespVo;
import com.huake.erp.wecom.vo.resp.WecomAssociatedOtherArchiveRespVo;
import com.huake.erp.wecom.vo.resp.WecomCustomerArchivePageRespVo;
import com.huake.erp.wecom.vo.resp.WecomOtherArchivePageRespVo;
import com.huake.erp.wecom.vo.resp.WecomPrimaryAssociatedArchiveContactRespVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSource;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.UriComponentsBuilder;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * 企微集成领域服务，负责配置、绑定、身份确认、同步编排和公开回调。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Slf4j
@Service
public class WecomIntegrationService {

    /**
     * Redis中企微敏感信息OAuth2授权会话的短期缓存前缀。
     */
    private static final String SENSITIVE_INFO_AUTH_SESSION_PREFIX = "wecom:sensitive-info-auth-session:";
    /**
     * 归属人同步接口的幂等记录前缀。
     */
    private static final String IDEMPOTENCY_PREFIX = "wecom:ownership-sync:";
    /**
     * 企业微信EncodingAESKey允许的字符集：仅英文大小写字母和数字。
     */
    private static final String ENCODING_AES_KEY_CHARACTERS =
            "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
    /**
     * 企业微信EncodingAESKey固定长度；末尾补一个等号后可解码为32字节AES密钥。
     */
    private static final int ENCODING_AES_KEY_LENGTH = 43;

    /**
     * 生成回调路径、OAuth state和一次性会话标识的安全随机数源。
     */
    private final SecureRandom secureRandom = new SecureRandom();

    /**
     * 外部可访问的ERP地址，用于生成企微回调地址。
     */
    @Value("${wecom.public-base-url:https://erp.jiufire.com}")
    private String publicBaseUrl;

    @Resource
    private WecomApiClient wecomApiClient;
    @Resource
    private WecomSecretCipher secretCipher;
    @Resource
    private WecomDomainVerificationService domainVerificationService;
    @Resource
    private WecomCorpAppMapper corpAppMapper;
    @Resource
    private WecomOrgBindMapper orgBindMapper;
    @Resource
    private WecomOrgConfigMapper orgConfigMapper;
    @Resource
    private WecomCallbackEventMapper callbackEventMapper;
    @Resource
    private WecomInternalUserBindMapper internalUserBindMapper;
    @Resource
    private WecomInternalUserMapper internalUserMapper;
    @Resource
    private WecomExternalCustomerMapper externalCustomerMapper;
    @Resource
    private WecomCorpAppService corpAppService;
    @Resource
    private WecomOrgBindService orgBindService;
    @Resource
    private WecomInternalUserService internalUserService;
    @Resource
    private WecomInternalUserBindService internalUserBindService;
    @Resource
    private WecomExternalCustomerFollowService externalCustomerFollowService;
    @Resource
    private WecomExternalCustomerRelationService externalCustomerRelationService;
    @Resource
    private WecomSyncTaskService syncTaskService;
    @Resource
    private SysUserService sysUserService;
    @Resource
    private SysOrganizationService sysOrganizationService;
    @Resource
    private WecomArchiveFacade archiveFacade;
    @Resource
    private WecomResponseAssembler responseAssembler;
    @Resource
    private MessageSource messageSource;

    /**
     * 预检企微自建应用凭据后，在同一事务内创建或重用应用配置，并创建ERP组织绑定。
     *
     * <p>同租户已解绑的CorpID会复用原应用镜像；每次接入均轮换回调材料并重新验证。</p>
     */
    @Transactional(rollbackFor = Exception.class)
    public CorpAppCreateBindRespVo createCorpApp(CreateCorpAppReqVo req) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Long tenantId = simpleUser.getTenantId();
        Long orgId = simpleUser.getOrgId();
        requireOperableOrganization(orgId);
        WecomCorpApp inputCorpApp = corpAppMapper.selectByCorpId(req.getCorpId());
        if (inputCorpApp != null && !tenantId.equals(inputCorpApp.getTenantId())) {
            throw new ServiceException(WecomErrorCode.CORP_APP_BOUND_BY_OTHER_TENANT);
        }
        WecomDomainVerification verification =
                domainVerificationService.requireOnboardingVerification(req.getVerificationId(), orgId, inputCorpApp == null ? null : inputCorpApp.getCorpAppId(), tenantId);
        String trustedDomain = verification.getTrustedDomain();
        PrecheckCache checked = wecomApiClient.precheck(req.getCorpId(), req.getAgentId(), req.getSecret());

        if (findValidOrgBind(orgId, tenantId) != null) {
            throw new ServiceException(WecomErrorCode.ERP_ORG_ALREADY_BOUND);
        }

        WecomOrgBind latestUnboundBind = findLatestUnboundOrgBind(orgId, tenantId);
        WecomCorpApp existingApp = corpAppMapper.selectByCorpId(checked.getCorpId());
        CallbackMaterial callback = newCallbackMaterial();
        WecomCorpApp app;
        WecomConstants.CorpAppBindMode bindMode;
        if (existingApp == null) {
            app = buildCorpApp(checked, req.getSecret(), trustedDomain, callback, tenantId);
            corpAppService.save(app);
            bindMode = latestUnboundBind == null
                    ? WecomConstants.CorpAppBindMode.NEW_CORP_APP
                    : WecomConstants.CorpAppBindMode.SWITCH_CORP;
        } else {
            if (!tenantId.equals(existingApp.getTenantId())) {
                throw new ServiceException(WecomErrorCode.CORP_APP_BOUND_BY_OTHER_TENANT);
            }
            if (!Objects.equals(existingApp.getAgentId(), checked.getAgentId())) {
                throw new ServiceException(WecomErrorCode.CORP_APP_AGENT_ID_MISMATCH);
            }
            if (getUniqueValidOrgBind(existingApp.getCorpAppId(), tenantId) != null) {
                throw new ServiceException(WecomErrorCode.CORP_APP_ALREADY_BOUND);
            }
            refreshReusableCorpApp(existingApp, checked, req.getSecret(), trustedDomain, callback);
            app = existingApp;
            bindMode = latestUnboundBind != null
                    && !Objects.equals(latestUnboundBind.getCorpId(), app.getCorpId())
                    ? WecomConstants.CorpAppBindMode.SWITCH_CORP
                    : WecomConstants.CorpAppBindMode.REBIND_EXISTING_CORP_APP;
        }
        domainVerificationService.attachOnboardingVerification(verification, app.getCorpAppId());

        WecomOrgBind bind = new WecomOrgBind();
        bind.setOrgId(orgId);
        bind.setCorpAppId(app.getCorpAppId());
        bind.setCorpId(app.getCorpId());
        bind.setBindStatus(WecomConstants.OrgBindStatus.PENDING_CALLBACK.getValue());
        bind.setSyncStatus(WecomConstants.SyncStatus.NOT_STARTED.getValue());
        bind.setTenantId(tenantId);
        orgBindService.save(bind);
        log.info("企微组织创建或重绑成功，tenantId = {}, orgId = {}, previousCorpAppId = {}, previousCorpId = {}, "
                        + "corpAppId = {}, corpId = {}, bindMode = {}, orgBindId = {}",
                tenantId, orgId,
                latestUnboundBind == null ? null : latestUnboundBind.getCorpAppId(),
                latestUnboundBind == null ? null : latestUnboundBind.getCorpId(),
                app.getCorpAppId(), app.getCorpId(), bindMode.getValue(), bind.getOrgBindId());
        return responseAssembler.toCorpAppCreateBindVo(app, bind, bindMode, callbackBaseUrl(app), callback.getToken(), callback.getEncodingAesKey());
    }

    /**
     * 按当前ERP组织的数据库状态恢复企微自建应用接入步骤。
     */
    public CorpAppOnboardingProgressRespVo getOnboardingProgress() {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Long tenantId = simpleUser.getTenantId();
        Long orgId = simpleUser.getOrgId();
        WecomOrgBind bind = findValidOrgBind(orgId, tenantId);
        CorpAppOnboardingProgressRespVo result = new CorpAppOnboardingProgressRespVo();
        if (bind == null) {
            DomainVerificationRespVo verification = domainVerificationService.getOnboardingDraft(orgId, tenantId);
            result.setDomainVerification(verification);
            result.setCurrentStep(verification != null && WecomConstants.DomainVerificationStatus.ACTIVE.getValue()
                    .equals(verification.getVerifyStatus())
                    ? WecomConstants.CorpAppOnboardingStep.CONFIGURE_WECOM_DOMAIN_AND_IP.getValue()
                    : WecomConstants.CorpAppOnboardingStep.PREPARE_DOMAIN.getValue());
            return result;
        }

        WecomCorpApp app = requireCorpApp(bind.getCorpAppId(), tenantId);
        result.setCorpAppId(app.getCorpAppId());
        result.setOrgBindId(bind.getOrgBindId());
        result.setTrustedDomain(app.getTrustedDomain());
        result.setCallbackStatus(app.getCallbackStatus());
        result.setBindStatus(bind.getBindStatus());
        result.setDomainVerification(domainVerificationService.list(app.getCorpAppId()).stream()
                .filter(item -> WecomConstants.DomainVerificationStatus.ACTIVE.getValue().equals(item.getVerifyStatus())
                        && Objects.equals(app.getTrustedDomain(), item.getTrustedDomain()))
                .findFirst().orElse(null));
        if (WecomConstants.CallbackStatus.VERIFIED.getValue().equals(app.getCallbackStatus())
                && WecomConstants.OrgBindStatus.ACTIVE.getValue().equals(bind.getBindStatus())) {
            result.setCurrentStep(WecomConstants.CorpAppOnboardingStep.COMPLETED.getValue());
        } else {
            result.setCurrentStep(WecomConstants.CorpAppOnboardingStep.SHOW_CALLBACK_CONFIG.getValue());
        }
        return result;
    }

    public List<CorpAppRespVo> listCorpApps() {
        return corpAppService.list(new LambdaQueryWrapper<WecomCorpApp>().orderByDesc(WecomCorpApp::getCreateTime))
                .stream()
                .map(app -> responseAssembler.toCorpAppVo(app, callbackBaseUrl(app)))
                .toList();
    }

    public CorpAppRespVo getCorpApp(Long corpAppId) {
        WecomCorpApp app = requireCorpApp(corpAppId, requireTenantId());
        return responseAssembler.toCorpAppVo(app, callbackBaseUrl(app));
    }

    /**
     * 查询当前租户企微应用已经保存的回调材料。
     *
     * <p>该接口只读，不重新生成Token或EncodingAESKey，也不会改变回调和组织绑定状态。</p>
     */
    public CallbackConfigRespVo getCallbackConfig(Long corpAppId) {
        WecomCorpApp app = requireCorpApp(corpAppId, requireTenantId());
        domainVerificationService.requireActiveVerification(app);
        return callbackConfig(app);
    }

    /**
     * 更新Secret时先实时调用企微校验，校验失败会记录应用异常状态供管理员排查。
     */
    public CorpAppRespVo updateCredential(Long corpAppId, UpdateCredentialReqVo req) {
        WecomCorpApp app = requireCorpApp(corpAppId, requireTenantId());
        try {
            PrecheckCache checked = wecomApiClient.precheck(app.getCorpId(), app.getAgentId(), req.getSecret());
            app.setSecretCiphertext(secretCipher.encrypt(req.getSecret()));
            app.setSecretKeyVersion(secretCipher.getKeyVersion());
            app.setAgentName(checked.getAgentName());
            app.setCapabilityJson(checked.getCapabilityJson());
            app.setAppStatus(WecomConstants.AppStatus.AVAILABLE.getValue());
            app.setLastErrorCode(null);
            app.setLastErrorMessage(null);
        } catch (RuntimeException e) {
            app.setAppStatus(WecomConstants.AppStatus.ERROR.getValue());
            app.setLastErrorCode("WECOM_CREDENTIAL_INVALID");
            app.setLastErrorMessage(truncate(e.getMessage(), 500));
            throw e;
        } finally {
            app.setLastCheckTime(new Date());
            corpAppService.updateById(app);
        }
        return responseAssembler.toCorpAppVo(app, callbackBaseUrl(app));
    }

    /**
     * 更换企微后台回调凭据，并将相关组织重新置为待回调验证状态。
     */
    @Transactional(rollbackFor = Exception.class)
    public CallbackConfigRespVo resetCallbackConfig(Long corpAppId) {
        WecomCorpApp app = requireCorpApp(corpAppId, requireTenantId());
        domainVerificationService.requireActiveVerification(app);
        CallbackMaterial material = newCallbackMaterial();
        app.setCallbackTokenCiphertext(secretCipher.encrypt(material.getToken()));
        app.setCallbackAesKeyCiphertext(secretCipher.encrypt(material.getEncodingAesKey()));
        app.setCallbackStatus(WecomConstants.CallbackStatus.PENDING.getValue());
        corpAppService.updateById(app);
        for (WecomOrgBind bind : orgBindService.list(new LambdaQueryWrapper<WecomOrgBind>()
                .eq(WecomOrgBind::getCorpAppId, app.getCorpAppId())
                .in(WecomOrgBind::getBindStatus, WecomConstants.OrgBindStatus.ACTIVE.getValue(),
                        WecomConstants.OrgBindStatus.CONNECTION_ERROR.getValue()))) {
            bind.setBindStatus(WecomConstants.OrgBindStatus.PENDING_CALLBACK.getValue());
            orgBindService.updateById(bind);
        }
        return callbackConfig(app);
    }

    public OrgBindRespVo getCurrentOrgBind() {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        WecomOrgBind bind = findValidOrgBind(simpleUser.getOrgId(), simpleUser.getTenantId());
        return bind == null ? null : responseAssembler.toOrgBindVo(
                bind, requireCorpApp(bind.getCorpAppId(), simpleUser.getTenantId()));
    }

    public OrgBindRespVo getOrgBind(Long orgBindId) {
        WecomOrgBind bind = requireOrgBind(orgBindId, requireTenantId());
        return responseAssembler.toOrgBindVo(
                bind, requireCorpApp(bind.getCorpAppId(), bind.getTenantId()));
    }

    /**
     * 查询组织绑定卡片所需的绑定状态、最近同步时间和四项数量统计。
     */
    public OrgBindOverviewRespVo getOrgBindOverview(Long orgBindId) {
        Long tenantId = requireTenantId();
        WecomOrgBind bind = requireOrgBind(orgBindId, tenantId);
        WecomCorpApp app = requireCorpApp(bind.getCorpAppId(), tenantId);
        WecomOrgBindOverviewCountDto count = orgBindMapper.selectOverviewCount(orgBindId, tenantId);
        if (count == null) {
            throw new ServiceException(WecomErrorCode.ORG_BIND_NOT_FOUND);
        }
        return responseAssembler.toOrgBindOverviewVo(bind, app, count);
    }

    /**
     * 逻辑解绑ERP组织，不删除企微镜像数据，以便后续审计和重新绑定时排查。
     */
    @Transactional(rollbackFor = Exception.class)
    public void unbindOrg(Long orgBindId) {
        WecomOrgBind bind = requireOrgBind(orgBindId, requireTenantId());
        if (WecomConstants.OrgBindStatus.UNBOUND.getValue().equals(bind.getBindStatus())) {
            return;
        }
        bind.setBindStatus(WecomConstants.OrgBindStatus.UNBOUND.getValue());
        bind.setUnbindTime(new Date());
        bind.setUnbindReason("管理员手动解绑");
        orgBindService.updateById(bind);
        // 企微域名设置为已停用
        domainVerificationService.setDomainVerificationStatus(bind.getCorpAppId(), WecomConstants.DomainVerificationStatus.DISABLED.getValue());
    }

    /**
     * 查询组织级企微自动化配置。
     *
     * <p>历史绑定没有配置记录时，离职自动禁用按开启返回，客户分管人同步按关闭返回。</p>
     */
    public OrgConfigRespVo getOrgConfig(Long orgBindId) {
        WecomOrgBind bind = requireOrgBind(orgBindId, requireTenantId());
        WecomOrgConfig config = orgConfigMapper.selectByOrgBind(orgBindId, bind.getTenantId());
        return responseAssembler.toOrgConfigVo(config == null ? defaultOrgConfig(bind) : config);
    }

    /**
     * 更新组织级企微自动化配置。
     *
     * <p>开关由关闭变为开启时立即创建一次历史数据对账任务；关闭只影响后续自动动作，
     * 不回滚已经禁用的用户或已经追加的客户分管人。</p>
     */
    @Transactional(rollbackFor = Exception.class)
    public OrgConfigRespVo updateOrgConfig(Long orgBindId, OrgConfigUpdateReqVo req) {
        if (req.getDisableErpUserOnWecomExit() == null
                || req.getSyncExternalFollowersToCustomerOwner() == null) {
            throw new ServiceException(WecomErrorCode.WECOM_ORG_CONFIG_INVALID);
        }
        WecomOrgBind bind = requireOrgBind(orgBindId, requireTenantId());
        WecomOrgConfig current = orgConfigMapper.selectByOrgBind(orgBindId, bind.getTenantId());
        boolean oldDisable = current == null
                || current.getDisableErpUserOnWecomExit() == null
                || WecomConstants.SwitchStatus.OPEN.matches(
                current.getDisableErpUserOnWecomExit());
        boolean oldOwnerSync = current != null
                && WecomConstants.SwitchStatus.OPEN.matches(
                current.getSyncExternalFollowersToCustomerOwner());
        Date now = new Date();
        Long operator = SecurityUtil.getCurrentUserId();
        if (current == null) {
            current = defaultOrgConfig(bind);
            current.setDisableErpUserOnWecomExit(req.getDisableErpUserOnWecomExit() ? 1 : 0);
            current.setSyncExternalFollowersToCustomerOwner(req.getSyncExternalFollowersToCustomerOwner() ? 1 : 0);
            current.setCreateBy(operator);
            current.setCreateTime(now);
            current.setUpdateBy(operator);
            current.setUpdateTime(now);
            orgConfigMapper.insertOrgConfig(current);
        } else {
            current.setDisableErpUserOnWecomExit(req.getDisableErpUserOnWecomExit() ? 1 : 0);
            current.setSyncExternalFollowersToCustomerOwner(
                    req.getSyncExternalFollowersToCustomerOwner() ? 1 : 0);
            current.setUpdateBy(operator);
            current.setUpdateTime(now);
            if (orgConfigMapper.updateOrgConfig(current) == 0) {
                throw new ServiceException(WecomErrorCode.WECOM_ORG_CONFIG_INVALID);
            }
        }

        OrgConfigRespVo result = responseAssembler.toOrgConfigVo(current);
        if (!oldOwnerSync && req.getSyncExternalFollowersToCustomerOwner()) {
            result.setCustomerOwnerReconcileTaskId(syncTaskService.createTask(bind, WecomConstants.SyncTaskType.CUSTOMER_OWNER_RECONCILIATION).getSyncTaskId());
        }
        if (!oldDisable && req.getDisableErpUserOnWecomExit()) {
            result.setDepartedUserDisableTaskId(syncTaskService.createTask(bind, WecomConstants.SyncTaskType.DEPARTED_USER_DISABLE_RECONCILIATION).getSyncTaskId());
        }
        return result;
    }

    public Page<InternalUserRespVo> pageInternalUsers(InternalUserPageReqVo req) {
        WecomOrgBind bind = requireOrgBind(req.getOrgBindId(), requireTenantId());
        Page<InternalUserPageDto> page = internalUserMapper.selectPageByOrgBind(
                new Page<>(req.getPageNum(), req.getPageSize()), bind.getCorpAppId(), req);
        return responseAssembler.copyPage(page, page.getRecords().stream()
                .map(responseAssembler::toInternalUserPageResponse)
                .toList());
    }

    public InternalUserRespVo getInternalUser(Long orgBindId, Long internalUserId) {
        WecomOrgBind bind = requireOrgBind(orgBindId, requireTenantId());
        WecomInternalUser user = requireInternalUser(bind, internalUserId);
        return responseAssembler.buildInternalUserResponses(bind, List.of(user)).get(0);
    }

    /**
     * 查询当前ERP登录用户在当前组织下的企微员工手工匹配和身份绑定状态。
     *
     * <p>未手工匹配或企微组织尚未激活时正常返回状态，不抛出业务异常；
     * 前端仅在{@code canStartBind=true}时调用敏感信息授权会话接口。</p>
     */
    public CurrentInternalUserRespVo getCurrentInternalUser() {
        Long tenantId = requireTenantId();
        SimpleUserInfo currentUser = SecurityUtil.getSimpleUser();
        CurrentInternalUserRespVo result = new CurrentInternalUserRespVo();
        result.setOrgBindActive(Boolean.FALSE);
        result.setMatched(Boolean.FALSE);
        result.setBound(Boolean.FALSE);
        result.setCanStartBind(Boolean.FALSE);
        if (currentUser == null || SecurityUtil.getCurrentOrgId() == null) {
            return result;
        }
        WecomOrgBind orgBind = findValidOrgBind(currentUser.getOrgId(), tenantId);
        if (orgBind == null || !WecomConstants.OrgBindStatus.ACTIVE.getValue().equals(orgBind.getBindStatus())) {
            return result;
        }
        result.setOrgBindId(orgBind.getOrgBindId());
        result.setOrgBindActive(Boolean.TRUE);
        WecomInternalUserBind matchedBind = internalUserBindMapper.selectMatchedByOrgAndSysUser(
                orgBind.getOrgBindId(), currentUser.getUserId(), tenantId);
        if (matchedBind == null) {
            return result;
        }
        WecomInternalUser internalUser = requireInternalUser(orgBind, matchedBind.getInternalUserId());
        boolean bound = WecomConstants.InternalUserBindStatus.BIND.getValue()
                .equals(matchedBind.getBindStatus());
        result.setMatched(Boolean.TRUE);
        result.setBound(bound);
        result.setCanStartBind(!bound && Integer.valueOf(1).equals(internalUser.getIsActive()));
        result.setInternalUser(responseAssembler.buildInternalUserResponses(
                orgBind, List.of(internalUser)).get(0));
        return result;
    }

    /**
     * 管理员手工指定企微员工对应的ERP用户。
     *
     * <p>匹配只建立身份候选关系，员工仍需在个人设置中扫码确认并授权敏感字段。
     * 同一个ERP用户在同一企微组织内只能匹配一个企微员工。</p>
     */
    @Transactional(rollbackFor = Exception.class)
    public void matchInternalUser(InternalUserMatchReqVo req) {
        log.info("手工匹配企微员工，req = {}", req);
        Long tenantId = requireTenantId();
        Long orgBindId = req.getOrgBindId();
        Long internalUserBindId = req.getInternalUserBindId();
        WecomOrgBind orgBind = requireOrgBind(orgBindId, tenantId);
        WecomInternalUserBind userBind = requireInternalUserBind(orgBind, internalUserBindId);
        requireInternalUser(orgBind, userBind.getInternalUserId());
        SysUser targetUser = requireActiveOrgUser(orgBind, req.getSysUserId());

        WecomInternalUserBind existing = internalUserBindMapper.selectMatchedByOrgAndSysUser(orgBindId, targetUser.getUserId(), tenantId);
        if (existing != null) {
            if (existing.getInternalUserBindId().equals(internalUserBindId)) {
                return;
            }
            throw new ServiceException(WecomErrorCode.ERP_USER_ALREADY_MATCHED);
        }
        if (WecomConstants.InternalUserMatchStatus.MATCHED.getValue().equals(userBind.getMatchStatus())) {
            throw new ServiceException(WecomErrorCode.INTERNAL_USER_ALREADY_MATCHED);
        }

        Date now = new Date();
        Long operatorId = SecurityUtil.getCurrentUserId();
        int updated;
        try {
            updated = internalUserBindMapper.matchInternalUser(
                    internalUserBindId, orgBindId, tenantId, targetUser.getUserId(),
                    targetUser.getAccountId(), WecomConstants.InternalUserMatchStatus.MATCHED.getValue(),
                    WecomConstants.InternalUserBindStatus.NONE.getValue(), operatorId, now);
        } catch (DuplicateKeyException duplicate) {
            throw new ServiceException(WecomErrorCode.ERP_USER_ALREADY_MATCHED, duplicate);
        }
        if (updated == 0) {
            throw new ServiceException(WecomErrorCode.INTERNAL_USER_ALREADY_MATCHED);
        }
        log.info("管理员完成企微员工手工匹配，orgBindId = {}, internalUserBindId = {}, sysUserId = {}, operatorId = {}",
                orgBindId, internalUserBindId, targetUser.getUserId(), operatorId);
    }

    /**
     * 取消管理员手工匹配。
     *
     * <p>已由员工扫码确认的关系必须先解绑，再执行取消匹配，避免管理员误清除正在使用的登录身份。</p>
     */
    @Transactional(rollbackFor = Exception.class)
    public void unmatchInternalUser(Long orgBindId, Long internalUserBindId) {
        log.info("取消企微员工手工匹配，orgBindId = {}, internalUserBindId = {}", orgBindId, internalUserBindId);
        Long tenantId = requireTenantId();
        WecomOrgBind orgBind = requireOrgBind(orgBindId, tenantId);
        WecomInternalUserBind userBind = requireInternalUserBind(orgBind, internalUserBindId);
        if (WecomConstants.InternalUserBindStatus.BIND.getValue().equals(userBind.getBindStatus())) {
            throw new ServiceException(WecomErrorCode.INTERNAL_USER_MATCH_CANCEL_FORBIDDEN);
        }
        if (!WecomConstants.InternalUserMatchStatus.MATCHED.getValue().equals(userBind.getMatchStatus())) {
            return;
        }
        int updated = internalUserBindMapper.unmatchInternalUser(
                internalUserBindId, orgBindId, tenantId,
                WecomConstants.InternalUserMatchStatus.MATCHED.getValue(),
                WecomConstants.InternalUserBindStatus.BIND.getValue(),
                WecomConstants.InternalUserMatchStatus.UNMATCHED.getValue(),
                WecomConstants.InternalUserBindStatus.UNBOUND.getValue(),
                SecurityUtil.getCurrentUserId(), new Date());
        if (updated == 0) {
            throw new ServiceException(WecomErrorCode.INTERNAL_USER_MATCH_CANCEL_FORBIDDEN);
        }
        log.info("管理员取消企微员工手工匹配，orgBindId = {}, internalUserBindId = {}, operatorId = {}",
                orgBindId, internalUserBindId, SecurityUtil.getCurrentUserId());
    }

    /**
     * 创建企微客户端内的敏感信息OAuth2授权会话。
     *
     * <p>前端将返回的久火公开入口URL渲染为二维码。成员使用企业微信扫码后，
     * 公开入口在企微客户端内重定向至{@code snsapi_privateinfo}授权页面；成员同意授权后，
     * 回调流程会校验成员身份、
     * 覆盖手机号和邮箱等敏感资料，同时完成ERP身份绑定。因此该流程不要求成员预先完成普通自助绑定。</p>
     */
    public SensitiveInfoAuthSessionRespVo createSensitiveInfoAuthSession(Long orgBindId) {
        WecomOrgBind orgBind = requireOrgBind(orgBindId, requireTenantId());
        if (!WecomConstants.OrgBindStatus.ACTIVE.getValue().equals(orgBind.getBindStatus())) {
            throw new ServiceException(WecomErrorCode.ORG_BIND_NOT_ACTIVE);
        }
        SysUser currentUser = requireCurrentOrgUser(orgBind);
        WecomInternalUserBind matchedBind = requireMatchedInternalUserBind(
                orgBind, currentUser.getUserId());
        WecomInternalUser internalUser = requireInternalUser(orgBind, matchedBind.getInternalUserId());
        if (!Integer.valueOf(1).equals(internalUser.getIsActive())) {
            throw new ServiceException(WecomErrorCode.INTERNAL_USER_NOT_SYNCED_OR_INACTIVE);
        }
        WecomCorpApp app = requireCorpApp(orgBind.getCorpAppId(), orgBind.getTenantId());
        String id = randomToken();
        String state = randomToken();
        SensitiveInfoAuthSession session = new SensitiveInfoAuthSession();
        session.setOrgBindId(orgBind.getOrgBindId());
        session.setCorpAppId(app.getCorpAppId());
        session.setSysUserId(currentUser.getUserId());
        session.setAccountId(currentUser.getAccountId());
        session.setInternalUserId(internalUser.getInternalUserId());
        session.setInternalUserBindId(matchedBind.getInternalUserBindId());
        session.setState(state);
        session.setCallbackBaseUrl(callbackBaseUrl(app));
        session.setTenantId(orgBind.getTenantId());
        RedisUtil.strSet(SENSITIVE_INFO_AUTH_SESSION_PREFIX + id, session, 300L);

        SensitiveInfoAuthSessionRespVo result = new SensitiveInfoAuthSessionRespVo();
        result.setAuthSessionId(id);
        result.setExpireTime(new Date(System.currentTimeMillis() + 300_000L));
        result.setQrCodeUrl(buildSensitiveInfoEntryUrl(session.getCallbackBaseUrl(), id, state));
        log.info("创建企微敏感信息OAuth2授权会话，authSessionId = {}, orgBindId = {}, sysUserId = {}",
                id, orgBindId, currentUser.getUserId());
        return result;
    }

    /**
     * 处理久火公开扫码入口，并跳转至企微客户端内的敏感信息授权页面。
     *
     * <p>二维码内容是久火自己的公开地址，而不是企业微信PC扫码登录地址。
     * 企微客户端打开本入口后，再由本方法302跳转到{@code snsapi_privateinfo}授权地址。
     * 最终OAuth回调会使用企微返回的userid完成成员身份校验。</p>
     *
     * @return 企微客户端内敏感信息OAuth2授权地址
     */
    public String consumeSensitiveInfoEntry(String authSessionId, String state) {
        log.info("处理企微敏感信息授权公开入口，authSessionId = {}", authSessionId);
        SensitiveInfoAuthSession session = RedisUtil.strGet(SENSITIVE_INFO_AUTH_SESSION_PREFIX + authSessionId);
        if (session == null || !session.getState().equals(state)) {
            log.error("企微敏感信息授权公开入口会话无效，authSessionId = {}", authSessionId);
            throw new ServiceException(WecomErrorCode.SENSITIVE_INFO_AUTH_SESSION_INVALID);
        }
        WecomOrgBind orgBind = orgBindMapper.selectByIdAndTenant(session.getOrgBindId(), session.getTenantId());
        if (orgBind == null) {
            throw new ServiceException(WecomErrorCode.ORG_BIND_NOT_FOUND);
        }
        if (!WecomConstants.OrgBindStatus.ACTIVE.getValue().equals(orgBind.getBindStatus())) {
            throw new ServiceException(WecomErrorCode.ORG_BIND_NOT_ACTIVE);
        }
        WecomCorpApp app = corpAppMapper.selectByIdAndTenant(session.getCorpAppId(), session.getTenantId());
        if (app == null) {
            throw new ServiceException(WecomErrorCode.CORP_APP_NOT_FOUND);
        }
        WecomInternalUser targetUser = internalUserMapper.selectByIdAndTenant(session.getInternalUserId(), session.getCorpAppId(), session.getTenantId());
        if (targetUser == null || !Integer.valueOf(1).equals(targetUser.getIsActive())) {
            throw new ServiceException(WecomErrorCode.INTERNAL_USER_NOT_SYNCED_OR_INACTIVE);
        }
        // 扫码入口只负责把企微客户端带入OAuth授权页，最终身份以OAuth回调返回的userid为准。
        RedisUtil.strSet(SENSITIVE_INFO_AUTH_SESSION_PREFIX + authSessionId, session, 300L);
        String authorizeUrl = wecomApiClient.buildPrivateInfoAuthorizeUrl(app.getCorpId(), app.getAgentId(),
                sensitiveInfoCallbackBaseUrl(session, app)
                        + "/open/wecom/sensitive-info/callback/" + authSessionId, session.getState());
        log.info("企微敏感信息授权公开入口处理完成，authSessionId = {}, corpAppId = {}",
                authSessionId, app.getCorpAppId());
        return authorizeUrl;
    }

    @Transactional(rollbackFor = Exception.class)
    public void unbindInternalUser(Long orgBindId, Long internalUserBindId) {
        log.info("解除企微员工身份绑定，orgBindId = {}, internalUserBindId = {}", orgBindId, internalUserBindId);
        Long tenantId = requireTenantId();
        WecomOrgBind orgBind = requireOrgBind(orgBindId, tenantId);
        WecomInternalUserBind bind = requireInternalUserBind(orgBind, internalUserBindId);
        SimpleUserInfo currentUser = SecurityUtil.getSimpleUser();
        if (currentUser == null || !currentUser.getUserId().equals(bind.getSysUserId())) {
            throw new ServiceException(WecomErrorCode.PERMISSION_DENIED);
        }
        if (!WecomConstants.InternalUserMatchStatus.MATCHED.getValue().equals(bind.getMatchStatus())) {
            throw new ServiceException(WecomErrorCode.INTERNAL_USER_MANUAL_MATCH_REQUIRED);
        }
        if (!WecomConstants.InternalUserBindStatus.BIND.getValue().equals(bind.getBindStatus())) {
            return;
        }
        int updated = internalUserBindMapper.unbindConfirmedUser(
                internalUserBindId, orgBindId, tenantId,
                WecomConstants.InternalUserMatchStatus.MATCHED.getValue(),
                WecomConstants.InternalUserBindStatus.BIND.getValue(),
                WecomConstants.InternalUserBindStatus.UNBOUND.getValue(),
                currentUser.getUserId(), new Date());
        if (updated == 0) {
            throw new ServiceException(WecomErrorCode.INTERNAL_USER_BIND_INVALID);
        }
    }

    public Page<ExternalCustomerRespVo> pageExternalCustomers(ExternalCustomerPageReqVo req) {
        WecomOrgBind bind = requireOrgBind(req.getOrgBindId(), requireTenantId());
        Page<WecomExternalCustomer> page = externalCustomerMapper.selectPageByOrgBind(
                new Page<>(req.getPageNum(), req.getPageSize()), bind.getOrgBindId(),
                bind.getCorpAppId(), req);
        return responseAssembler.copyPage(
                page, responseAssembler.buildExternalCustomerResponses(bind, page.getRecords()));
    }

    public ExternalCustomerRespVo getExternalCustomer(Long orgBindId, Long externalCustomerId) {
        WecomOrgBind bind = requireOrgBind(orgBindId, requireTenantId());
        WecomExternalCustomer customer = requireExternalCustomer(bind, externalCustomerId);
        return responseAssembler.buildExternalCustomerResponses(bind, List.of(customer)).get(0);
    }

    /**
     * 读取企微跟进人备注手机号，实时查询当前操作人有权查看的ERP档案候选。
     */
    public List<ArchiveCandidateRespVo> getMatchCandidates(Long orgBindId, Long externalCustomerId) {
        WecomOrgBind bind = requireOrgBind(orgBindId, requireTenantId());
        WecomExternalCustomer customer = requireExternalCustomer(bind, externalCustomerId);
        List<String> mobiles = new ArrayList<>();
        addIfPresent(mobiles, customer.getMobile1());
        addIfPresent(mobiles, customer.getMobile2());
        return mobiles.isEmpty() ? List.of() : archiveFacade.findCandidates(bind.getOrgId(), mobiles);
    }

    /**
     * 按档案类型查询外部联系人的当前有效主关联和普通关联。
     */
    public ExternalCustomerRelationGroupRespVo getExternalCustomerRelations(
            Long orgBindId, Long externalCustomerId, String archiveType) {
        WecomOrgBind bind = requireOrgBind(orgBindId, requireTenantId());
        requireExternalCustomer(bind, externalCustomerId);
        return externalCustomerRelationService.getRelationsByArchiveType(
                bind, externalCustomerId, archiveType);
    }

    /**
     * 查询企微客户关联的ERP客户档案概览。
     */
    public WecomAssociatedCustomerArchiveRespVo getAssociatedCustomerArchive(
            Long orgBindId, Long externalCustomerId) {
        WecomOrgBind bind = requireOrgBind(orgBindId, requireTenantId());
        requireExternalCustomer(bind, externalCustomerId);
        return archiveFacade.buildAssociatedCustomerArchive(
                bind.getTenantId(), bind.getOrgId(),
                externalCustomerRelationService.listActiveRelationVosByArchiveType(
                        bind, externalCustomerId,
                        WecomConstants.ArchiveType.CUSTOMER.getValue()));
    }

    /**
     * 查询企微客户关联的ERP业务伙伴档案概览。
     */
    public WecomAssociatedOtherArchiveRespVo getAssociatedOtherArchive(
            Long orgBindId, Long externalCustomerId, String archiveType) {
        WecomOrgBind bind = requireOrgBind(orgBindId, requireTenantId());
        requireExternalCustomer(bind, externalCustomerId);
        WecomConstants.ArchiveType type =
                WecomConstants.ArchiveType.fromValue(archiveType);
        return archiveFacade.buildAssociatedOtherArchive(
                bind.getTenantId(), bind.getOrgId(), type.getValue(),
                externalCustomerRelationService.listActiveRelationVosByArchiveType(
                        bind, externalCustomerId, type.getValue()));
    }

    /**
     * 分页查询企微客户可关联的ERP客户档案，并标记当前关联状态。
     */
    public Page<WecomCustomerArchivePageRespVo> pageCustomerArchives(ExternalCustomerArchivePageReqVo req) {
        WecomOrgBind bind = requireOrgBind(req.getOrgBindId(), requireTenantId());
        requireExternalCustomer(bind, req.getExternalCustomerId());
        externalCustomerRelationService.listActiveRelationVosByArchiveType(
                bind, req.getExternalCustomerId(),
                WecomConstants.ArchiveType.CUSTOMER.getValue());
        return archiveFacade.pageCustomerArchives(
                bind.getTenantId(), bind.getOrgId(), req);
    }

    /**
     * 分页查询企微客户可关联的ERP供货商、承运商或服务商档案。
     */
    public Page<WecomOtherArchivePageRespVo> pageOtherArchives(ExternalCustomerArchivePageReqVo req, String archiveTypeValue) {
        WecomOrgBind bind = requireOrgBind(req.getOrgBindId(), requireTenantId());
        requireExternalCustomer(bind, req.getExternalCustomerId());
        WecomConstants.ArchiveType archiveType = WecomConstants.ArchiveType.fromValue(archiveTypeValue);
        externalCustomerRelationService.listActiveRelationVosByArchiveType(bind, req.getExternalCustomerId(), archiveType.getValue());
        return archiveFacade.pageOtherArchives(bind.getTenantId(), bind.getOrgId(), archiveType.getValue(), req);
    }

    /**
     * 分页查询客户档案动态分管人漏斗。
     */
    public Page<SysUser> pageCustomerArchiveUserFunnel(
            WecomCustomerArchiveFunnelReqVo req) {
        Long tenantId = requireTenantId();
        WecomOrgBind bind = requireOrgBindByExternalCustomer(
                req.getChatContactId(), tenantId);
        req.setOrgId(bind.getOrgId());
        req.setTenantId(tenantId);
        req.setUserId(SecurityUtil.getCurrentUserId());
        return archiveFacade.pageCustomerArchiveUserFunnel(
                tenantId, bind.getOrgId(), req);
    }

    /**
     * 分页查询客户档案动态部门漏斗。
     */
    public Page<SysDept> pageCustomerArchiveDeptFunnel(
            WecomCustomerArchiveFunnelReqVo req) {
        Long tenantId = requireTenantId();
        WecomOrgBind bind = requireOrgBindByExternalCustomer(
                req.getChatContactId(), tenantId);
        req.setOrgId(bind.getOrgId());
        req.setTenantId(tenantId);
        req.setUserId(SecurityUtil.getCurrentUserId());
        return archiveFacade.pageCustomerArchiveDeptFunnel(
                tenantId, bind.getOrgId(), req);
    }

    /**
     * 分页查询业务伙伴档案动态分管人漏斗。
     */
    public Page<SysUser> pageOtherArchiveChangeUserFunnel(
            WecomBpArchiveFunnelReqVo req, String archiveTypeValue) {
        Long tenantId = requireTenantId();
        WecomOrgBind bind = requireOrgBindByExternalCustomer(
                req.getChatContactId(), tenantId);
        WecomConstants.ArchiveType archiveType =
                requireBusinessPartnerArchiveType(archiveTypeValue);
        req.setOrgId(bind.getOrgId());
        req.setUserId(SecurityUtil.getCurrentUserId());
        req.setStatus(0);
        if (WecomConstants.ArchiveType.SUPPLIER.equals(archiveType)) {
            req.setSupplierType(0);
        }
        return archiveFacade.pageOtherArchiveChangeUserFunnel(
                tenantId, bind.getOrgId(), archiveType.getValue(), req);
    }

    /**
     * 分页查询业务伙伴档案动态分类漏斗。
     */
    public Page<WecomArchiveCategoryRespVo> pageOtherArchiveCategoryFunnel(
            WecomBpArchiveFunnelReqVo req, String archiveTypeValue) {
        Long tenantId = requireTenantId();
        WecomOrgBind bind = requireOrgBindByExternalCustomer(
                req.getChatContactId(), tenantId);
        WecomConstants.ArchiveType archiveType =
                requireBusinessPartnerArchiveType(archiveTypeValue);
        req.setOrgId(bind.getOrgId());
        req.setUserId(SecurityUtil.getCurrentUserId());
        req.setStatus(0);
        if (WecomConstants.ArchiveType.SUPPLIER.equals(archiveType)) {
            req.setSupplierType(0);
        }
        return archiveFacade.pageOtherArchiveCategoryFunnel(
                tenantId, bind.getOrgId(), archiveType.getValue(), req);
    }

    /**
     * 分页查询企微客户在指定档案类型下的主关联档案联系人。
     */
    public Page<ExternalCustomerArchiveContactRespVo> pageExternalCustomerPrimaryContacts(ExternalCustomerPrimaryContactPageReqVo req) {
        WecomOrgBind bind = requireOrgBind(req.getOrgBindId(), requireTenantId());
        requireExternalCustomer(bind, req.getExternalCustomerId());
        return externalCustomerRelationService.pagePrimaryArchiveContacts(
                bind, req.getExternalCustomerId(), req.getArchiveType(),
                req.getKeyword(), req.getPageNum(), req.getPageSize());
    }

    /**
     * 分页查询企微客户主关联ERP客户档案联系人。
     */
    public Page<WecomPrimaryAssociatedArchiveContactRespVo> pagePrimaryAssociatedCustomerContacts(
            ExternalCustomerPrimaryCustomerContactPageReqVo req) {
        WecomOrgBind bind = requireOrgBind(req.getOrgBindId(), requireTenantId());
        requireExternalCustomer(bind, req.getExternalCustomerId());
        Page<ExternalCustomerArchiveContactRespVo> source =
                externalCustomerRelationService.pagePrimaryArchiveContacts(
                        bind, req.getExternalCustomerId(),
                        WecomConstants.ArchiveType.CUSTOMER.getValue(),
                        req.getKeyword(), req.getPageNum(), req.getPageSize());
        Page<WecomPrimaryAssociatedArchiveContactRespVo> result =
                new Page<>(source.getCurrent(), source.getSize(), source.getTotal());
        result.setRecords(source.getRecords().stream()
                .map(this::toPrimaryAssociatedArchiveContact)
                .toList());
        return result;
    }

    /**
     * 按沟通服务相同的请求和响应字段分页查询档案联系人。
     *
     * <p>chatContactId在本接口中表示企微外部联系人镜像ID，关联状态只读取企微关系表。</p>
     */
    public Page<WecomArchiveActiveContactRespVo> pageArchiveActiveContacts(WecomArchiveActiveContactReqVo req) {
        Long tenantId = requireTenantId();
        WecomExternalCustomer customer = externalCustomerMapper.selectByIdForTenant(req.getChatContactId(), tenantId);
        if (customer == null) {
            throw new ServiceException(WecomErrorCode.EXTERNAL_CUSTOMER_NOT_FOUND);
        }
        WecomOrgBind bind = getUniqueValidOrgBind(customer.getCorpAppId(), tenantId);
        if (bind == null) {
            throw new ServiceException(WecomErrorCode.ORG_BIND_NOT_FOUND);
        }
        requireExternalCustomer(bind, req.getChatContactId());
        WecomConstants.ArchiveType archiveType = archiveTypeByBillType(req.getBillType());
        req.setModuleName(archiveType.getModuleName());
        return archiveFacade.pageArchiveActiveContacts(
                tenantId, bind.getOrgId(), bind.getOrgBindId(),
                customer.getExternalCustomerId(), archiveType.getValue(), req);
    }

    private WecomPrimaryAssociatedArchiveContactRespVo toPrimaryAssociatedArchiveContact(ExternalCustomerArchiveContactRespVo source) {
        WecomPrimaryAssociatedArchiveContactRespVo result =
                new WecomPrimaryAssociatedArchiveContactRespVo();
        result.setAssociatedContactId(source.getArchiveContactId());
        result.setRelationStatus(source.getRelationStatus());
        result.setIsDefault(source.getIsDefault());
        result.setContactName(source.getContactName());
        result.setSex(source.getSex());
        result.setDuty(source.getDuty());
        result.setPhone(source.getPhone());
        result.setCommonMail(source.getCommonMail());
        result.setAlternativeMail(source.getAlternativeMail());
        result.setWhatsApp(source.getWhatsApp());
        result.setCreateTime(source.getCreateTime());
        return result;
    }

    /**
     * 手工建立外部联系人与ERP档案联系人的关联。
     */
    @Transactional(rollbackFor = Exception.class)
    public ExternalCustomerRelationRespVo associateExternalCustomer(
            Long orgBindId, Long externalCustomerId,
            ExternalCustomerRelationCreateReqVo req) {
        WecomOrgBind bind = requireOrgBind(orgBindId, requireTenantId());
        WecomExternalCustomer customer = requireExternalCustomer(bind, externalCustomerId);
        String normalizedMobile = normalizeMobile(customer.getMobile1());
        if (normalizedMobile.isBlank()) {
            throw new ServiceException(WecomErrorCode.EXTERNAL_CUSTOMER_MOBILE1_REQUIRED);
        }
        ArchiveContactPhoneUpdateResult updateResult = archiveFacade.updateArchiveContactPhone(
                bind.getTenantId(), bind.getOrgId(),
                req.getArchiveType(), req.getArchiveId(),
                req.getArchiveContactId(), customer.getMobile1());
        if (updateResult.isChanged()) {
            externalCustomerRelationService.invalidateForAssociationPhoneUpdate(req.getArchiveContactId(), bind.getTenantId());
        }
        return externalCustomerRelationService.associate(
                bind, customer, req, updateResult.getContact(),
                normalizedMobile);
    }

    /**
     * 实时组装档案关联操作确认提示。
     */
    public ExternalCustomerRelationPromptRespVo getExternalCustomerRelationPrompt(ExternalCustomerRelationPromptReqVo req) {
        WecomOrgBind bind = requireOrgBind(req.getOrgBindId(), requireTenantId());
        WecomExternalCustomer customer = requireExternalCustomer(bind, req.getExternalCustomerId());
        WecomConstants.ExternalRelationPromptAction action = WecomConstants.ExternalRelationPromptAction.fromValue(req.getActionType());

        ExternalCustomerRelationPromptRespVo result =
                new ExternalCustomerRelationPromptRespVo();
        result.setTitle(message("wecom.relation.prompt.title"));
        result.setActionType(action.getValue());
        result.setCancelButtonText(message("wecom.relation.prompt.button.cancel"));
        result.setNeedConfirm(true);

        switch (action) {
            case ASSOCIATE -> buildAssociatePrompt(result, bind, customer, req);
            case CHANGE_PRIMARY -> buildChangePrimaryPrompt(result, bind, req);
            case CANCEL_PRIMARY -> buildCancelPrimaryPrompt(result, bind, req);
            default -> throw new ServiceException(WecomErrorCode.ARCHIVE_RELATION_PROMPT_ACTION_INVALID);
        }
        return result;
    }

    /**
     * 手工解除外部联系人档案关联。
     */
    public void removeExternalCustomerRelation(Long orgBindId, Long externalCustomerId, Long relationId) {
        WecomOrgBind bind = requireOrgBind(orgBindId, requireTenantId());
        requireExternalCustomer(bind, externalCustomerId);
        externalCustomerRelationService.removeRelation(bind, externalCustomerId, relationId);
    }

    /**
     * 设置同档案类型下唯一主关联。
     */
    public void setExternalCustomerPrimaryRelation(Long orgBindId, Long externalCustomerId, Long relationId) {
        WecomOrgBind bind = requireOrgBind(orgBindId, requireTenantId());
        requireExternalCustomer(bind, externalCustomerId);
        WecomExternalCustomerRelation relation = externalCustomerRelationService.requireActiveRelation(bind, externalCustomerId, relationId);
        archiveFacade.getArchiveContact(
                bind.getTenantId(), bind.getOrgId(),
                relation.getArchiveType(), relation.getArchiveId(),
                relation.getArchiveContactId());
        externalCustomerRelationService.setPrimary(bind, externalCustomerId, relationId);
    }

    /**
     * 取消主关联但保留普通关联关系。
     */
    public void cancelExternalCustomerPrimaryRelation(
            Long orgBindId, Long externalCustomerId, Long relationId) {
        WecomOrgBind bind = requireOrgBind(orgBindId, requireTenantId());
        requireExternalCustomer(bind, externalCustomerId);
        WecomExternalCustomerRelation relation = externalCustomerRelationService.requireActiveRelation(bind, externalCustomerId, relationId);
        archiveFacade.getArchiveContact(
                bind.getTenantId(), bind.getOrgId(),
                relation.getArchiveType(), relation.getArchiveId(),
                relation.getArchiveContactId());
        externalCustomerRelationService.cancelPrimary(bind, externalCustomerId, relationId);
    }

    private void buildAssociatePrompt(
            ExternalCustomerRelationPromptRespVo result,
            WecomOrgBind bind, WecomExternalCustomer customer,
            ExternalCustomerRelationPromptReqVo req) {
        if (req.getArchiveType() == null || req.getArchiveType().isBlank()
                || req.getArchiveId() == null
                || req.getArchiveContactId() == null) {
            throw new ServiceException(WecomErrorCode.ARCHIVE_RELATION_PROMPT_PARAMETER_INVALID);
        }
        String normalizedMobile = normalizeMobile(customer.getMobile1());
        if (normalizedMobile.isBlank()) {
            throw new ServiceException(WecomErrorCode.EXTERNAL_CUSTOMER_MOBILE1_REQUIRED);
        }
        ArchiveContactSnapshot contact = archiveFacade.getArchiveContact(
                bind.getTenantId(), bind.getOrgId(), req.getArchiveType(),
                req.getArchiveId(), req.getArchiveContactId());
        String currentPhone = normalizeMobile(contact.getPhone());
        if (normalizedMobile.equals(currentPhone)) {
            result.setPromptMessage(message(
                    "wecom.relation.prompt.associate.same",
                    contact.getArchiveContactName(),
                    archiveTypeLabel(contact.getArchiveType()),
                    contact.getArchiveName()));
        } else {
            result.setPromptMessage(message(
                    "wecom.relation.prompt.associate.update",
                    contact.getArchiveContactName(), maskMobile(currentPhone),
                    contact.getArchiveContactName(),
                    maskMobile(normalizedMobile)));
        }
        result.setConfirmButtonText(message("wecom.relation.prompt.button.associate"));
    }

    private void buildChangePrimaryPrompt(
            ExternalCustomerRelationPromptRespVo result,
            WecomOrgBind bind,
            ExternalCustomerRelationPromptReqVo req) {
        if (req.getRelationId() == null) {
            throw new ServiceException(WecomErrorCode.ARCHIVE_RELATION_PROMPT_PARAMETER_INVALID);
        }
        WecomExternalCustomerRelation target =
                externalCustomerRelationService.requireActiveRelation(
                        bind, req.getExternalCustomerId(),
                        req.getRelationId());
        ArchiveContactSnapshot targetContact = archiveFacade.getArchiveContact(
                bind.getTenantId(), bind.getOrgId(),
                target.getArchiveType(), target.getArchiveId(),
                target.getArchiveContactId());
        WecomExternalCustomerRelation currentPrimary =
                externalCustomerRelationService.findActivePrimaryRelation(
                        bind, req.getExternalCustomerId(),
                        target.getArchiveType());
        String archiveTypeLabel = archiveTypeLabel(target.getArchiveType());
        if (currentPrimary == null) {
            result.setPromptMessage(message(
                    "wecom.relation.prompt.primary.set",
                    targetContact.getArchiveContactName(),
                    archiveTypeLabel, targetContact.getArchiveName()));
        } else if (currentPrimary.getRelationId().equals(target.getRelationId())) {
            result.setPromptMessage(message(
                    "wecom.relation.prompt.primary.already",
                    targetContact.getArchiveContactName(),
                    archiveTypeLabel, targetContact.getArchiveName()));
            result.setNeedConfirm(false);
        } else {
            ArchiveContactSnapshot currentContact =
                    archiveFacade.getArchiveContact(
                            bind.getTenantId(), bind.getOrgId(),
                            currentPrimary.getArchiveType(),
                            currentPrimary.getArchiveId(),
                            currentPrimary.getArchiveContactId());
            result.setPromptMessage(message("wecom.relation.prompt.primary.change",
                    archiveTypeLabel, targetContact.getArchiveName(),
                    currentContact.getArchiveContactName(),
                    targetContact.getArchiveContactName(),
                    currentContact.getArchiveContactName()));
        }
        result.setConfirmButtonText(message("wecom.relation.prompt.button.change"));
    }

    private void buildCancelPrimaryPrompt(
            ExternalCustomerRelationPromptRespVo result,
            WecomOrgBind bind,
            ExternalCustomerRelationPromptReqVo req) {
        if (req.getRelationId() == null) {
            throw new ServiceException(WecomErrorCode.ARCHIVE_RELATION_PROMPT_PARAMETER_INVALID);
        }
        WecomExternalCustomerRelation relation = externalCustomerRelationService.requireActiveRelation(
                bind, req.getExternalCustomerId(), req.getRelationId());
        if (!WecomConstants.ExternalRelationPrimaryStatus.PRIMARY.getValue()
                .equals(relation.getPrimaryStatus())) {
            throw new ServiceException(WecomErrorCode.ARCHIVE_RELATION_STATUS_INVALID);
        }
        ArchiveContactSnapshot contact = archiveFacade.getArchiveContact(
                bind.getTenantId(), bind.getOrgId(),
                relation.getArchiveType(), relation.getArchiveId(),
                relation.getArchiveContactId());
        result.setPromptMessage(message(
                "wecom.relation.prompt.primary.cancel",
                contact.getArchiveContactName(),
                archiveTypeLabel(contact.getArchiveType()),
                contact.getArchiveName(),
                contact.getArchiveContactName()));
        result.setConfirmButtonText(message("wecom.relation.prompt.button.cancelPrimary"));
    }

    private String archiveTypeLabel(String archiveType) {
        WecomConstants.ArchiveType type =
                WecomConstants.ArchiveType.fromValue(archiveType);
        return message("wecom.archive.type." + type.getValue().toLowerCase());
    }

    private String message(String key, Object... args) {
        return messageSource.getMessage(key, args, UserLocaleContextHolder.getLocale());
    }

    private String normalizeMobile(String mobile) {
        return mobile == null ? "" : mobile.replaceAll("[^0-9]", "");
    }

    private String maskMobile(String mobile) {
        if (mobile == null || mobile.length() < 7) {
            return mobile == null ? "" : mobile;
        }
        return mobile.substring(0, 3) + "****" + mobile.substring(mobile.length() - 4);
    }

    /**
     * 使用当前企微备注手机号重新执行四类档案自动匹配。
     */
    public List<ExternalCustomerRelationRespVo> rematchExternalCustomer(Long orgBindId, Long externalCustomerId) {
        WecomOrgBind bind = requireOrgBind(orgBindId, requireTenantId());
        WecomExternalCustomer customer = requireExternalCustomer(bind, externalCustomerId);
        return externalCustomerRelationService.rematch(bind, customer);
    }

    /**
     * 将客户选定的企微跟进人同步为ERP档案分管人。
     * 使用请求幂等键避免网络重试导致分管人重复变更。
     */
    @Transactional(rollbackFor = Exception.class)
    public void syncOwnership(Long orgBindId, Long externalCustomerId, OwnershipSyncReqVo req,
                              String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new ServiceException(WecomErrorCode.IDEMPOTENCY_KEY_REQUIRED);
        }
        WecomOrgBind bind = requireOrgBind(orgBindId, requireTenantId());
        requireExternalCustomer(bind, externalCustomerId);
        WecomExternalCustomerRelation primaryRelation =
                externalCustomerRelationService.requireActivePrimaryCustomerRelation(
                        bind, externalCustomerId);
        if (!WecomConstants.ArchiveType.CUSTOMER.getValue().equalsIgnoreCase(req.getArchiveType())
                || !primaryRelation.getArchiveId().equals(req.getArchiveId())) {
            throw new ServiceException(WecomErrorCode.OWNER_SYNC_PRIMARY_RELATION_REQUIRED);
        }
        String cacheKey = IDEMPOTENCY_PREFIX + bind.getTenantId() + ":"
                + orgBindId + ":" + externalCustomerId + ":" + idempotencyKey;
        if (!Boolean.TRUE.equals(RedisUtil.strSetIfAbsent(cacheKey, "PROCESSING", 86_400L))) {
            return;
        }
        try {
            WecomExternalCustomerFollow follow = externalCustomerFollowService.getOne(
                    new LambdaQueryWrapper<WecomExternalCustomerFollow>()
                            .eq(WecomExternalCustomerFollow::getExternalCustomerId, externalCustomerId)
                            .eq(WecomExternalCustomerFollow::getInternalUserId, req.getInternalUserId())
                            .eq(WecomExternalCustomerFollow::getFollowStatus,
                                    WecomConstants.ExternalCustomerFollowStatus.NORMAL.getValue()), false);
            if (follow == null) {
                throw new ServiceException(WecomErrorCode.EXTERNAL_FOLLOW_USER_NOT_FOUND);
            }
            WecomInternalUserBind userBind = internalUserBindService.getOne(
                    new LambdaQueryWrapper<WecomInternalUserBind>()
                            .eq(WecomInternalUserBind::getOrgBindId, orgBindId)
                            .eq(WecomInternalUserBind::getInternalUserId, req.getInternalUserId())
                            .eq(WecomInternalUserBind::getMatchStatus,
                                    WecomConstants.InternalUserMatchStatus.MATCHED.getValue()), false);
            if (userBind == null || userBind.getSysUserId() == null) {
                throw new ServiceException(WecomErrorCode.EXTERNAL_FOLLOW_USER_NOT_CONFIRMED);
            }
            archiveFacade.syncOwner(bind.getTenantId(), bind.getOrgId(),
                    WecomConstants.ArchiveType.CUSTOMER.getValue(),
                    primaryRelation.getArchiveId(), userBind.getSysUserId(),
                    SecurityUtil.getCurrentUserId());
            RedisUtil.strSet(cacheKey, "SUCCESS", 86_400L);
        } catch (RuntimeException e) {
            RedisUtil.delete(cacheKey);
            throw e;
        }
    }

    /**
     * 处理企微后台首次配置回调URL时的验签和EchoStr解密。
     * 验证通过后才激活关联的ERP组织绑定。
     */
    @Transactional(rollbackFor = Exception.class)
    public String handleCallbackVerification(String callbackKey, String signature, String timestamp, String nonce, String echoStr) {
        log.info("处理企微回调地址验证，callbackKey = {}, timestamp = {}", callbackKey, timestamp);
        WecomCorpApp app = requireCallbackApp(callbackKey);
        String token = secretCipher.decrypt(app.getCallbackTokenCiphertext());
        if (!WecomCallbackCrypto.isTimestampFresh(timestamp, 300L)
                || !WecomCallbackCrypto.verifySignature(token, timestamp, nonce, echoStr, signature)) {
            updateCallbackStatus(app, WecomConstants.CallbackStatus.FAILED);
            log.error("企微回调验签失败，关联的ERP组织绑定：{}", app.getCorpAppId());
            throw new ServiceException(WecomErrorCode.CALLBACK_SIGNATURE_INVALID);
        }
        String echo = WecomCallbackCrypto.decrypt(echoStr, secretCipher.decrypt(app.getCallbackAesKeyCiphertext()), app.getCorpId());
        updateCallbackStatus(app, WecomConstants.CallbackStatus.VERIFIED);
        activateBinds(app);
        log.info("企微回调验签成功，激活关联的ERP组织绑定：{}", app.getCorpAppId());
        return echo;
    }

    /**
     * 接收企微数据回调，先验签和解密，再以内容摘要去重后异步入队增量同步。
     */
    @Transactional(rollbackFor = Exception.class)
    public void handleCallbackEvent(String callbackKey, String signature, String timestamp, String nonce, String encryptedXml) {
        log.info("处理企微回调事件，callbackKey = {}, timestamp = {}", callbackKey, timestamp);
        WecomCorpApp app = requireCallbackApp(callbackKey);
        String encrypted = WecomCallbackCrypto.readXmlText(encryptedXml, "Encrypt");
        String token = secretCipher.decrypt(app.getCallbackTokenCiphertext());
        if (encrypted == null || !WecomCallbackCrypto.isTimestampFresh(timestamp, 300L)
                || !WecomCallbackCrypto.verifySignature(token, timestamp, nonce, encrypted, signature)) {
            log.error("处理企微回调事件失败，关联的ERP组织绑定：{}", app.getCorpAppId());
            throw new ServiceException(WecomErrorCode.CALLBACK_SIGNATURE_INVALID);
        }
        String plainXml = WecomCallbackCrypto.decrypt(encrypted,
                secretCipher.decrypt(app.getCallbackAesKeyCiphertext()), app.getCorpId());
        String eventType = firstNonBlank(WecomCallbackCrypto.readXmlText(plainXml, "Event"),
                WecomCallbackCrypto.readXmlText(plainXml, "MsgType"), "unknown");
        WecomCallbackEvent event = new WecomCallbackEvent();
        event.setCorpAppId(app.getCorpAppId());
        event.setEventDedupKey(sha256(app.getCorpAppId() + "|" + plainXml));
        event.setEventType(eventType);
        event.setPayloadCiphertext(secretCipher.encrypt(plainXml));
        event.setProcessStatus(0);
        event.setRetryCount(0);
        event.setTenantId(app.getTenantId());
        event.setCallbackEventId(IdWorker.getId());
        prepareSystemInsert(event);
        markDeletedInternalUser(plainXml, app);
        try {
            callbackEventMapper.insertCallbackEvent(event);
        } catch (DuplicateKeyException duplicate) {
            log.warn("企微回调事件重复，跳过处理：corpAppId = {}, eventDedupKey = {}", event.getCorpAppId(), event.getEventDedupKey());
            return;
        }
        WecomOrgBind bind = getUniqueValidOrgBind(app.getCorpAppId(), app.getTenantId());
        if (bind != null && WecomConstants.OrgBindStatus.ACTIVE.getValue().equals(bind.getBindStatus())) {
            syncTaskService.createTask(bind, WecomConstants.SyncTaskType.CALLBACK_INCREMENTAL);
        }
        log.info("企微回调事件处理完成，关联的ERP组织绑定：{}", app.getCorpAppId());
    }

    /**
     * 删除成员回调到达后立即更新员工镜像；增量同步任务负责后续关系和ERP账号对账。
     */
    private void markDeletedInternalUser(String plainXml, WecomCorpApp app) {
        String eventType = WecomCallbackCrypto.readXmlText(plainXml, "Event");
        String changeType = WecomCallbackCrypto.readXmlText(plainXml, "ChangeType");
        if (!"change_contact".equalsIgnoreCase(eventType)
                || !"delete_user".equalsIgnoreCase(changeType)) {
            return;
        }
        String wecomUserId = WecomCallbackCrypto.readXmlText(plainXml, "UserID");
        if (wecomUserId == null || wecomUserId.isBlank()) {
            log.warn("企微删除成员回调缺少UserID，corpAppId = {}", app.getCorpAppId());
            return;
        }
        Date quitTime = new Date();
        int updated = internalUserMapper.markDepartedByWecomUserId(
                app.getCorpAppId(), wecomUserId, app.getTenantId(), quitTime, CommonConstants.SYSTEM_BY);
        if (updated > 0) {
            log.info("企微删除成员回调已立即标记员工离职，corpAppId = {}, tenantId = {}",
                    app.getCorpAppId(), app.getTenantId());
        } else {
            log.info("企微删除成员回调未找到在职员工镜像，等待增量同步补偿，corpAppId = {}, tenantId = {}",
                    app.getCorpAppId(), app.getTenantId());
        }
    }

    /**
     * 处理企微客户端内{@code snsapi_privateinfo}授权回调。
     *
     * <p>此流程以企微OAuth2返回的成员ID为准，先确认其已同步到目标组织，再原子绑定到
     * 发起会话的ERP用户，最后覆盖手机号、邮箱等敏感资料。手机号、邮箱以明文保存，
     * 原始JSON快照主动剔除敏感字段。</p>
     */
    @Transactional(rollbackFor = Exception.class)
    public void consumeSensitiveInfoAuthCallback(String authSessionId, String code, String state) {
        log.info("处理企微敏感信息OAuth2授权回调，authSessionId = {}", authSessionId);
        SensitiveInfoAuthSession session = RedisUtil.strGet(SENSITIVE_INFO_AUTH_SESSION_PREFIX + authSessionId);
        if (session == null || !session.getState().equals(state)) {
            log.error("企微敏感信息OAuth2授权会话无效，authSessionId = {}", authSessionId);
            throw new ServiceException(WecomErrorCode.SENSITIVE_INFO_AUTH_SESSION_INVALID);
        }
        WecomOrgBind orgBind = orgBindMapper.selectByIdAndTenant(session.getOrgBindId(), session.getTenantId());
        if (orgBind == null) {
            throw new ServiceException(WecomErrorCode.ORG_BIND_NOT_FOUND);
        }
        if (!WecomConstants.OrgBindStatus.ACTIVE.getValue().equals(orgBind.getBindStatus())) {
            throw new ServiceException(WecomErrorCode.ORG_BIND_NOT_ACTIVE);
        }
        WecomCorpApp app = corpAppMapper.selectByIdAndTenant(session.getCorpAppId(), session.getTenantId());
        if (app == null) {
            throw new ServiceException(WecomErrorCode.CORP_APP_NOT_FOUND);
        }

        String accessToken = wecomApiClient.getAccessToken(app.getCorpId(),
                secretCipher.decrypt(app.getSecretCiphertext()));
        Map<String, Object> authUserInfo = wecomApiClient.getAuthUserInfoByCode(accessToken, code);
        String authWecomUserId = firstNonBlank(
                wecomApiClient.asString(authUserInfo.get("userid")),
                wecomApiClient.asString(authUserInfo.get("UserId")));
        String userTicket = wecomApiClient.asString(authUserInfo.get("user_ticket"));
        if (userTicket == null || userTicket.isBlank()) {
            log.warn("企微敏感信息OAuth2授权未返回user_ticket，可能未完成成员本人授权。authSessionId = {}, corpAppId = {}, responseKeys = {}",
                    authSessionId, app.getCorpAppId(), authUserInfo.keySet());
            throw new ServiceException(WecomErrorCode.SENSITIVE_INFO_AUTH_TICKET_MISSING);
        }
        Map<String, Object> userDetail = wecomApiClient.getUserDetailByTicket(accessToken, userTicket);
        String detailWecomUserId = firstNonBlank(
                wecomApiClient.asString(userDetail.get("userid")),
                wecomApiClient.asString(userDetail.get("UserId")));
        if (authWecomUserId == null || !Objects.equals(authWecomUserId, detailWecomUserId)) {
            log.error("企微敏感信息OAuth2授权成员信息不一致，authSessionId = {}, authWecomUserId = {}, detailWecomUserId = {}",
                    authSessionId, maskIdentifier(authWecomUserId), maskIdentifier(detailWecomUserId));
            throw new ServiceException(WecomErrorCode.SENSITIVE_INFO_AUTH_USER_MISMATCH);
        }
        WecomInternalUser internalUser = internalUserMapper.selectByWecomUserId(
                app.getCorpAppId(), authWecomUserId, session.getTenantId());
        if (internalUser == null || !Integer.valueOf(1).equals(internalUser.getIsActive())) {
            log.error("企微敏感信息OAuth2授权成员未同步或已离职，authSessionId = {}, corpAppId = {}",
                    authSessionId, app.getCorpAppId());
            throw new ServiceException(WecomErrorCode.INTERNAL_USER_NOT_SYNCED_OR_INACTIVE);
        }
        if (!internalUser.getInternalUserId().equals(session.getInternalUserId())) {
            log.error("企微敏感信息授权成员与管理员手工匹配成员不一致，authSessionId = {}, expectedInternalUserId = {}, actualInternalUserId = {}",
                    authSessionId, session.getInternalUserId(), internalUser.getInternalUserId());
            throw new ServiceException(WecomErrorCode.SENSITIVE_INFO_AUTH_USER_MISMATCH);
        }
        bindInternalUserForSensitiveInfoAuth(session, orgBind, internalUser);
        updateInternalUserSensitiveInfo(internalUser, userDetail);
        RedisUtil.delete(SENSITIVE_INFO_AUTH_SESSION_PREFIX + authSessionId);
        log.info("企微敏感信息OAuth2授权及ERP身份绑定处理完成，authSessionId = {}, internalUserId = {}, sysUserId = {}",
                authSessionId, internalUser.getInternalUserId(), session.getSysUserId());
    }

    /**
     * 将敏感信息授权成员原子绑定到发起授权的ERP用户。
     *
     * <p>同步任务应预先为每个内部员工创建待绑定记录。已绑定到当前ERP用户时视为幂等成功；
     * 已绑定其他ERP用户或当前ERP用户已绑定其他企微成员时分别拒绝。</p>
     */
    private void bindInternalUserForSensitiveInfoAuth(SensitiveInfoAuthSession session,
                                                      WecomOrgBind orgBind,
                                                      WecomInternalUser internalUser) {
        WecomInternalUserBind userBind = internalUserBindMapper.selectByOrgAndInternalUser(
                orgBind.getOrgBindId(), internalUser.getInternalUserId(), session.getTenantId());
        if (userBind == null || !userBind.getInternalUserBindId().equals(session.getInternalUserBindId())
                || !WecomConstants.InternalUserMatchStatus.MATCHED.getValue().equals(userBind.getMatchStatus())
                || !session.getSysUserId().equals(userBind.getSysUserId())
                || !session.getAccountId().equals(userBind.getAccountId())) {
            throw new ServiceException(WecomErrorCode.INTERNAL_USER_BIND_INVALID);
        }
        if (WecomConstants.InternalUserBindStatus.BIND.getValue().equals(userBind.getBindStatus())) {
            if (session.getSysUserId().equals(userBind.getSysUserId())) {
                return;
            }
            throw new ServiceException(WecomErrorCode.INTERNAL_USER_ALREADY_BOUND);
        }
        try {
            int updated = internalUserBindMapper.confirmForCallback(
                    userBind.getInternalUserBindId(), orgBind.getOrgBindId(), internalUser.getInternalUserId(),
                    session.getTenantId(), session.getSysUserId(), session.getAccountId(),
                    WecomConstants.InternalUserBindStatus.BIND.getValue(),
                    new Date(), CommonConstants.SYSTEM_BY);
            if (updated == 0) {
                log.error("企微敏感信息OAuth2授权绑定更新失败，orgBindId = {}, internalUserBindId = {}, sysUserId = {}",
                        orgBind.getOrgBindId(), userBind.getInternalUserBindId(), session.getSysUserId());
                throw new ServiceException(WecomErrorCode.INTERNAL_USER_ALREADY_BOUND);
            }
        } catch (DuplicateKeyException duplicate) {
            throw new ServiceException(WecomErrorCode.ERP_USER_ALREADY_BOUND, duplicate);
        }
    }

    /**
     * 将OAuth2授权返回的成员资料覆盖到员工镜像。
     *
     * <p>只更新企微明确返回的字段，避免未授予的字段将历史数据覆盖为空。
     * 手机号、邮箱以及其他敏感字段不会写入{@code raw_data}。</p>
     */
    private void updateInternalUserSensitiveInfo(WecomInternalUser internalUser, Map<String, Object> userDetail) {
        Date now = new Date();
        boolean mobileReturned = userDetail.containsKey("mobile");
        boolean emailReturned = userDetail.containsKey("email");
        if (userDetail.containsKey("name")) {
            internalUser.setUserName(wecomApiClient.asString(userDetail.get("name")));
        }
        if (userDetail.containsKey("alias")) {
            internalUser.setAlias(wecomApiClient.asString(userDetail.get("alias")));
        }
        if (userDetail.containsKey("position")) {
            internalUser.setPosition(wecomApiClient.asString(userDetail.get("position")));
        }
        if (userDetail.containsKey("avatar")) {
            internalUser.setAvatarUrl(wecomApiClient.asString(userDetail.get("avatar")));
        }
        if (userDetail.containsKey("gender")) {
            internalUser.setGender(asInteger(userDetail.get("gender")));
        }
        if (userDetail.containsKey("status")) {
            Integer memberStatus = asInteger(userDetail.get("status"));
            internalUser.setMemberStatus(memberStatus);
            internalUser.setIsActive(Integer.valueOf(1).equals(memberStatus) ? 1 : 0);
        }
        if (mobileReturned) {
            internalUser.setMobile(wecomApiClient.asString(userDetail.get("mobile")));
        }
        if (emailReturned) {
            internalUser.setEmail(wecomApiClient.asString(userDetail.get("email")));
        }
        internalUser.setSensitiveAuthStatus(1);
        internalUser.setSensitiveAuthTime(now);
        // raw_data用于保留非敏感同步快照，绝不能包含手机号、邮箱或一次性授权票据。
        Map<String, Object> sanitizedRawData = new HashMap<>(userDetail);
        sanitizedRawData.remove("mobile");
        sanitizedRawData.remove("email");
        sanitizedRawData.remove("biz_mail");
        sanitizedRawData.remove("user_ticket");
        internalUser.setRawData(wecomApiClient.toJson(sanitizedRawData));
        internalUser.setLastSyncTime(now);
        internalUser.setUpdateBy(CommonConstants.SYSTEM_BY);
        internalUser.setUpdateTime(now);
        int updated = internalUserMapper.updateInternalUser(internalUser);
        if (updated == 0) {
            log.error("企微敏感信息授权资料更新失败，internalUserId = {}, corpAppId = {}, tenantId = {}",
                    internalUser.getInternalUserId(), internalUser.getCorpAppId(), internalUser.getTenantId());
            throw new ServiceException(WecomErrorCode.INTERNAL_USER_NOT_FOUND);
        }
        log.info("企微敏感信息授权资料更新完成，internalUserId = {}, mobileReturned = {}, emailReturned = {}",
                internalUser.getInternalUserId(), mobileReturned, emailReturned);
    }

    private void activateBinds(WecomCorpApp app) {
        WecomOrgBind bind = getUniqueValidOrgBind(app.getCorpAppId(), app.getTenantId());
        if (bind == null || !WecomConstants.OrgBindStatus.PENDING_CALLBACK.getValue().equals(bind.getBindStatus())) {
            return;
        }
        Date activateTime = new Date();
        int updated = orgBindMapper.activatePendingBind(
                bind.getOrgBindId(), app.getCorpAppId(), app.getTenantId(),
                WecomConstants.OrgBindStatus.PENDING_CALLBACK.getValue(),
                WecomConstants.OrgBindStatus.ACTIVE.getValue(),
                activateTime, CommonConstants.SYSTEM_BY);
        if (updated > 0) {
            bind.setBindStatus(WecomConstants.OrgBindStatus.ACTIVE.getValue());
            bind.setActivateTime(activateTime);
            bind.setBindTime(activateTime);
            syncTaskService.createTask(bind, WecomConstants.SyncTaskType.INITIAL_FULL);
        }
    }

    /**
     * 无登录上下文下仅更新回调状态，并使用应用自身tenant_id作为数据边界。
     */
    private void updateCallbackStatus(WecomCorpApp app, WecomConstants.CallbackStatus callbackStatus) {
        int updated = corpAppMapper.updateCallbackStatus(
                app.getCorpAppId(), app.getTenantId(), callbackStatus.getValue(),
                CommonConstants.SYSTEM_BY, new Date());
        if (updated == 0) {
            log.error("更新企微应用回调状态失败，corpAppId = {}, tenantId = {}, callbackStatus = {}",
                    app.getCorpAppId(), app.getTenantId(), callbackStatus);
            throw new ServiceException(WecomErrorCode.CORP_APP_NOT_FOUND);
        }
        app.setCallbackStatus(callbackStatus.getValue());
    }

    /**
     * 回调和线程池任务没有登录用户，显式补齐数据库非空公共字段。
     */
    private void prepareSystemInsert(BaseModel model) {
        Date now = new Date();
        model.setDeleteFlag(CommonConstants.ZERO);
        model.setCreateBy(CommonConstants.SYSTEM_BY);
        model.setCreateTime(now);
        model.setUpdateBy(CommonConstants.SYSTEM_BY);
        model.setUpdateTime(now);
    }

    private WecomCorpApp requireCorpApp(Long corpAppId, Long tenantId) {
        WecomCorpApp app = corpAppService.getById(corpAppId);
        if (app == null || !tenantId.equals(app.getTenantId())) {
            throw new ServiceException(WecomErrorCode.CORP_APP_NOT_FOUND);
        }
        return app;
    }

    /**
     * 获取企微应用唯一有效的ERP组织绑定。
     *
     * <p>数据库唯一索引正常时最多存在一条；若发现历史脏数据，必须拒绝继续处理，
     * 避免回调、同步或重绑错误作用于不确定的ERP组织。</p>
     */
    private WecomOrgBind getUniqueValidOrgBind(Long corpAppId, Long tenantId) {
        Integer count = orgBindMapper.countValidByCorpAppId(corpAppId, tenantId);
        if (count == null || count == 0) {
            return null;
        }
        if (count > 1) {
            log.error("企微应用存在多条有效组织绑定，corpAppId = {}, tenantId = {}, validBindCount = {}", corpAppId, tenantId, count);
            throw new ServiceException(WecomErrorCode.CORP_APP_VALID_ORG_BIND_CONFLICT);
        }
        return orgBindMapper.selectOneValidByCorpAppId(corpAppId, tenantId);
    }

    private WecomOrgBind requireOrgBindByExternalCustomer(
            Long externalCustomerId, Long tenantId) {
        WecomExternalCustomer customer = externalCustomerMapper.selectByIdForTenant(
                externalCustomerId, tenantId);
        if (customer == null) {
            throw new ServiceException(WecomErrorCode.EXTERNAL_CUSTOMER_NOT_FOUND);
        }
        WecomOrgBind bind = getUniqueValidOrgBind(
                customer.getCorpAppId(), tenantId);
        if (bind == null) {
            throw new ServiceException(WecomErrorCode.ORG_BIND_NOT_FOUND);
        }
        requireExternalCustomer(bind, externalCustomerId);
        return bind;
    }

    private WecomConstants.ArchiveType requireBusinessPartnerArchiveType(
            String archiveTypeValue) {
        WecomConstants.ArchiveType archiveType =
                WecomConstants.ArchiveType.fromValue(archiveTypeValue);
        if (WecomConstants.ArchiveType.CUSTOMER.equals(archiveType)) {
            throw new ServiceException(WecomErrorCode.ARCHIVE_TYPE_UNSUPPORTED);
        }
        return archiveType;
    }

    private WecomConstants.ArchiveType archiveTypeByBillType(Integer billType) {
        return switch (billType) {
            case 58 -> WecomConstants.ArchiveType.CUSTOMER;
            case 59 -> WecomConstants.ArchiveType.SUPPLIER;
            case 60 -> WecomConstants.ArchiveType.CARRIER;
            case 61 -> WecomConstants.ArchiveType.PROVIDER;
            default -> throw new ServiceException(WecomErrorCode.ARCHIVE_TYPE_UNSUPPORTED);
        };
    }

    /**
     * 创建新的企微自建应用配置，并写入首次回调材料。
     */
    private WecomCorpApp buildCorpApp(PrecheckCache checked, String secret,
                                      String trustedDomain,
                                      CallbackMaterial callback, Long tenantId) {
        WecomCorpApp app = new WecomCorpApp();
        app.setCorpId(checked.getCorpId());
        app.setCorpName(checked.getCorpName());
        app.setAgentId(checked.getAgentId());
        app.setAgentName(checked.getAgentName());
        app.setTrustedDomain(trustedDomain);
        app.setSecretCiphertext(secretCipher.encrypt(secret));
        app.setSecretKeyVersion(secretCipher.getKeyVersion());
        app.setCallbackKey(randomToken());
        app.setCallbackTokenCiphertext(secretCipher.encrypt(callback.getToken()));
        app.setCallbackAesKeyCiphertext(secretCipher.encrypt(callback.getEncodingAesKey()));
        app.setCallbackStatus(WecomConstants.CallbackStatus.PENDING.getValue());
        app.setAppStatus(WecomConstants.AppStatus.AVAILABLE.getValue());
        app.setCapabilityJson(checked.getCapabilityJson());
        app.setLastCheckTime(new Date());
        app.setTenantId(tenantId);
        return app;
    }

    /**
     * 同租户重绑时刷新企微凭证和应用预检信息，并轮换回调材料。
     */
    private void refreshReusableCorpApp(WecomCorpApp app, PrecheckCache checked,
                                        String secret, String trustedDomain,
                                        CallbackMaterial callback) {
        app.setCorpName(checked.getCorpName());
        app.setAgentName(checked.getAgentName());
        app.setTrustedDomain(trustedDomain);
        app.setSecretCiphertext(secretCipher.encrypt(secret));
        app.setSecretKeyVersion(secretCipher.getKeyVersion());
        app.setCallbackKey(randomToken());
        app.setCallbackTokenCiphertext(secretCipher.encrypt(callback.getToken()));
        app.setCallbackAesKeyCiphertext(secretCipher.encrypt(callback.getEncodingAesKey()));
        app.setCallbackStatus(WecomConstants.CallbackStatus.PENDING.getValue());
        app.setAppStatus(WecomConstants.AppStatus.AVAILABLE.getValue());
        app.setCapabilityJson(checked.getCapabilityJson());
        app.setLastCheckTime(new Date());
        app.setLastErrorCode(null);
        app.setLastErrorMessage(null);
        corpAppService.updateById(app);
    }

    /**
     * 查询ERP组织当前仍处于接入流程中的有效企微绑定。
     */
    private WecomOrgBind findValidOrgBind(Long orgId, Long tenantId) {
        Integer count = orgBindMapper.countValidByOrgId(orgId, tenantId);
        if (count == null || count == 0) {
            return null;
        }
        if (count > 1) {
            log.error("ERP组织存在多条有效企微绑定，orgId = {}, tenantId = {}, validBindCount = {}", orgId, tenantId, count);
            throw new ServiceException(WecomErrorCode.ERP_ORG_VALID_BIND_CONFLICT);
        }
        return orgBindMapper.selectOneValidByOrgId(orgId, tenantId);
    }

    /**
     * 查询ERP组织最近一次解绑记录，用于识别本次是否为切换企微组织。
     */
    private WecomOrgBind findLatestUnboundOrgBind(Long orgId, Long tenantId) {
        return orgBindService.getOne(new LambdaQueryWrapper<WecomOrgBind>()
                .eq(WecomOrgBind::getOrgId, orgId)
                .eq(WecomOrgBind::getTenantId, tenantId)
                .eq(WecomOrgBind::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                .eq(WecomOrgBind::getBindStatus, WecomConstants.OrgBindStatus.UNBOUND.getValue())
                .orderByDesc(WecomOrgBind::getUnbindTime)
                .orderByDesc(WecomOrgBind::getCreateTime)
                .last("LIMIT 1"), false);
    }

    private WecomCorpApp requireCallbackApp(String callbackKey) {
        WecomCorpApp app = corpAppMapper.selectByCallbackKey(callbackKey);
        if (app == null) {
            throw new ServiceException(WecomErrorCode.CALLBACK_ADDRESS_NOT_FOUND);
        }
        return app;
    }

    private WecomOrgBind requireOrgBind(Long orgBindId, Long tenantId) {
        WecomOrgBind bind = orgBindService.getById(orgBindId);
        if (bind == null || !tenantId.equals(bind.getTenantId())) {
            throw new ServiceException(WecomErrorCode.ORG_BIND_NOT_FOUND);
        }
        return bind;
    }

    /**
     * 仅允许当前租户内的启用ERP组织接入企微自建应用。
     *
     * <p>组织查询保留租户拦截器，跨租户组织不会被读取。</p>
     */
    private void requireOperableOrganization(Long orgId) {
        SysOrganization organization = sysOrganizationService.getById(orgId);
        if (organization == null
                || !Integer.valueOf(EnableDisableEnum.ENABLE.getValue()).equals(organization.getIsEnabled())) {
            throw new ServiceException(WecomErrorCode.PERMISSION_DENIED);
        }
    }

    private WecomInternalUser requireInternalUser(WecomOrgBind bind, Long internalUserId) {
        WecomInternalUser user = internalUserService.getById(internalUserId);
        if (user == null || !bind.getCorpAppId().equals(user.getCorpAppId())) {
            throw new ServiceException(WecomErrorCode.INTERNAL_USER_NOT_FOUND);
        }
        return user;
    }

    private WecomInternalUserBind requireInternalUserBind(WecomOrgBind orgBind, Long internalUserBindId) {
        WecomInternalUserBind bind = internalUserBindService.getById(internalUserBindId);
        if (bind == null || !orgBind.getOrgBindId().equals(bind.getOrgBindId())) {
            throw new ServiceException(WecomErrorCode.INTERNAL_USER_BIND_NOT_FOUND);
        }
        return bind;
    }

    /**
     * 当前登录用户只能在其所属ERP组织发起企微自助绑定。
     */
    private SysUser requireCurrentOrgUser(WecomOrgBind orgBind) {
        Long currentUserId = SecurityUtil.getCurrentUserId();
        return requireActiveOrgUser(orgBind, currentUserId);
    }

    /**
     * 校验ERP用户属于当前组织并且账号可用。
     */
    private SysUser requireActiveOrgUser(WecomOrgBind orgBind, Long sysUserId) {
        SysUser user = sysUserId == null ? null : sysUserService.getById(sysUserId);
        if (user == null || !orgBind.getOrgId().equals(user.getOrgId())
                || (user.getUserStatus() != null && user.getUserStatus() != EnableDisableEnum.ENABLE.getValue())
//                || Boolean.FALSE.equals(user.getJobStatus())
        ) {
            throw new ServiceException(WecomErrorCode.ERP_USER_INVALID);
        }
        return user;
    }

    /**
     * 查询当前ERP用户由管理员建立的唯一企微员工匹配。
     */
    private WecomInternalUserBind requireMatchedInternalUserBind(WecomOrgBind orgBind, Long sysUserId) {
        WecomInternalUserBind matchedBind = internalUserBindMapper.selectMatchedByOrgAndSysUser(
                orgBind.getOrgBindId(), sysUserId, orgBind.getTenantId());
        if (matchedBind == null) {
            throw new ServiceException(WecomErrorCode.INTERNAL_USER_MANUAL_MATCH_REQUIRED);
        }
        return matchedBind;
    }

    private WecomExternalCustomer requireExternalCustomer(WecomOrgBind orgBind, Long externalCustomerId) {
//        ExternalCustomerAccessDto access = new ExternalCustomerAccessDto();
//        if (externalCustomerMapper.countVisibleById(
//                orgBind.getOrgBindId(), orgBind.getCorpAppId(), externalCustomerId, access) == 0) {
//            throw new ServiceException(WecomErrorCode.PERMISSION_DENIED);
//        }
        WecomExternalCustomer customer = externalCustomerMapper.selectByIdAndTenant(
                externalCustomerId, orgBind.getCorpAppId(), orgBind.getTenantId());
        if (customer == null || !orgBind.getCorpAppId().equals(customer.getCorpAppId())) {
            throw new ServiceException(WecomErrorCode.EXTERNAL_CUSTOMER_NOT_FOUND);
        }
        return customer;
    }

    private CallbackConfigRespVo callbackConfig(WecomCorpApp app) {
        return responseAssembler.toCallbackConfigVo(
                app, callbackBaseUrl(app),
                secretCipher.decrypt(app.getCallbackTokenCiphertext()),
                secretCipher.decrypt(app.getCallbackAesKeyCiphertext()));
    }

    private WecomOrgConfig defaultOrgConfig(WecomOrgBind bind) {
        WecomOrgConfig config = new WecomOrgConfig();
        config.setOrgConfigId(IdWorker.getId());
        config.setOrgBindId(bind.getOrgBindId());
        config.setDisableErpUserOnWecomExit(WecomConstants.SwitchStatus.OPEN.getValue());
        config.setSyncExternalFollowersToCustomerOwner(WecomConstants.SwitchStatus.CLOSE.getValue());
        config.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
        config.setTenantId(bind.getTenantId());
        return config;
    }

    private Long requireTenantId() {
        Long tenantId = SecurityUtil.getCurrentTenantId();
        if (tenantId == null) {
            throw new ServiceException(WecomErrorCode.CURRENT_TENANT_NOT_FOUND);
        }
        return tenantId;
    }

    /**
     * 按企微应用选择公网入口；未启用自定义可信域名时兼容全局配置。
     */
    private String callbackBaseUrl(WecomCorpApp app) {
        if (app != null && app.getTrustedDomain() != null && !app.getTrustedDomain().isBlank()) {
            return domainVerificationService.customDomainBaseUrl(app.getTrustedDomain());
        }
        return publicBaseUrl.endsWith("/")
                ? publicBaseUrl.substring(0, publicBaseUrl.length() - 1) : publicBaseUrl;
    }

    /**
     * 敏感信息授权是两段式流程，优先使用会话创建时锁定的公网地址。
     */
    private String sensitiveInfoCallbackBaseUrl(
            SensitiveInfoAuthSession session, WecomCorpApp app) {
        if (session.getCallbackBaseUrl() != null && !session.getCallbackBaseUrl().isBlank()) {
            return session.getCallbackBaseUrl();
        }
        return callbackBaseUrl(app);
    }

    /**
     * 构建久火公开扫码入口URL。该地址会被前端渲染为二维码，
     * 企微客户端打开后再跳转到原生敏感信息授权页。
     */
    private String buildSensitiveInfoEntryUrl(String baseUrl, String authSessionId, String state) {
        return UriComponentsBuilder.fromHttpUrl(baseUrl
                        + "/open/wecom/sensitive-info/scan/callback/" + authSessionId)
                .queryParam("state", state)
                .build(true)
                .toUriString();
    }

    private CallbackMaterial newCallbackMaterial() {
        return new CallbackMaterial(randomToken(), randomAlphanumeric(ENCODING_AES_KEY_LENGTH));
    }

    private String randomToken() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    /**
     * 生成符合企微EncodingAESKey字符限制的安全随机字符串。
     */
    private String randomAlphanumeric(int length) {
        StringBuilder result = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            result.append(ENCODING_AES_KEY_CHARACTERS.charAt(
                    secureRandom.nextInt(ENCODING_AES_KEY_CHARACTERS.length())));
        }
        return result.toString();
    }

    /**
     * 将企微响应中的可选数值字段转换为整数，空字段按未返回处理。
     */
    private Integer asInteger(Object value) {
        return value == null || String.valueOf(value).isBlank() ? null : Integer.valueOf(String.valueOf(value));
    }

    /**
     * 脱敏成员标识后再输出日志，便于关联排查且不泄露完整企微userid。
     */
    private String maskIdentifier(String value) {
        if (value == null || value.isBlank()) {
            return value;
        }
        if (value.length() <= 4) {
            return "***";
        }
        return value.substring(0, 2) + "***" + value.substring(value.length() - 2);
    }

    private void addIfPresent(List<String> values, String value) {
        if (value != null && !value.isBlank()) {
            values.add(value);
        }
    }

    private String sha256(String value) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder result = new StringBuilder(hash.length * 2);
            for (byte item : hash) {
                result.append(String.format("%02x", item));
            }
            return result.toString();
        } catch (Exception e) {
            throw new ServiceException(WecomErrorCode.CALLBACK_DEDUP_KEY_GENERATION_FAILED, e);
        }
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    private String truncate(String value, int maxLength) {
        if (value == null) {
            return "未知错误";
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }

    /**
     * 查询当前登录组织下已匹配 + 已绑定 + 已离职的企微内部员工。
     *
     * <p>组织和企微绑定均从当前登录上下文确定，前端无需传入组织ID或绑定ID，
     * 避免把其他组织的离职员工带入离职继承流程。</p>
     */
    public List<InternalUserRespVo> unActiveInternalUsers(@Valid InternalUserPageReqVo req) {
        WecomOrgBind bind = requireOrgBind(req.getOrgBindId(), requireTenantId());
        req.setActiveList(List.of(WecomConstants.InternalUserActiveStatus.DEPARTED.getValue()));
        req.setMatchStatus(List.of(WecomConstants.InternalUserMatchStatus.MATCHED.getValue()));
        req.setBindStatus(List.of(WecomConstants.InternalUserBindStatus.BIND.getValue()));
        return internalUserMapper.selectPageByOrgBind(bind.getCorpAppId(), req).stream()
                .map(responseAssembler::toInternalUserPageResponse)
                .sorted(Comparator.comparing(InternalUserRespVo::getQuitTime).reversed())
                .toList();
    }
}
