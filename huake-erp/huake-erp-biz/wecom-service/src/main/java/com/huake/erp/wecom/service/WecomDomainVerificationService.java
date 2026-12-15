package com.huake.erp.wecom.service;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.msg.WecomErrorCode;
import com.huake.erp.wecom.constant.WecomConstants;
import com.huake.erp.wecom.dao.WecomCorpAppMapper;
import com.huake.erp.wecom.dao.WecomDomainVerificationMapper;
import com.huake.erp.wecom.entity.WecomCorpApp;
import com.huake.erp.wecom.entity.WecomDomainVerification;
import com.huake.erp.wecom.vo.resp.DomainVerificationRespVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.net.ssl.HttpsURLConnection;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.IDN;
import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.URI;
import java.net.URL;
import java.net.UnknownHostException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.Date;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * 企微可信域名验证文件管理服务。
 *
 * <p>负责验证文件上传、公开读取、HTTPS外部检测和应用级可信域名启用，不依赖通用文件体系。</p>
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Slf4j
@Service
public class WecomDomainVerificationService {

    /**
     * 企业微信域名归属验证文件名格式。
     */
    private static final Pattern VERIFY_FILE_NAME_PATTERN =
            Pattern.compile("^WW_verify_[A-Za-z0-9_-]+\\.txt$");

    /**
     * DNS域名标签格式。
     */
    private static final Pattern DOMAIN_LABEL_PATTERN =
            Pattern.compile("^[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?$");

    /**
     * 纯IPv4形式，用于拒绝以IP代替可信域名。
     */
    private static final Pattern IPV4_PATTERN =
            Pattern.compile("^\\d{1,3}(?:\\.\\d{1,3}){3}$");

    /**
     * 企微验证文件最大字节数。
     */
    private static final int MAX_FILE_SIZE = 4096;

    /**
     * 域名外部检测连接超时。
     */
    private static final int CONNECT_TIMEOUT_MILLIS = 5000;

    /**
     * 域名外部检测读取超时。
     */
    private static final int READ_TIMEOUT_MILLIS = 5000;

    /**
     * 域名检测成功后的通用结果说明。
     */
    private static final String VERIFY_SUCCESS_MESSAGE = "HTTPS验证文件访问成功";

    @Value("${wecom.custom-domain.cname-target:}")
    private String cnameTarget;

    @Value("${wecom.custom-domain.api-prefix:/api}")
    private String customDomainApiPrefix;

    @Value("${wecom.trusted-ip-hint:}")
    private String trustedIpHint;

    @Resource
    private WecomCorpAppMapper corpAppMapper;

    @Resource
    private WecomDomainVerificationMapper domainVerificationMapper;

    @Resource
    private WecomDomainVerificationTransactionService transactionService;

    /**
     * 上传组织级接入草稿。该阶段只发布并检测验证文件，不调用企微接口，也不保存应用Secret。
     */
    public DomainVerificationRespVo upload(String trustedDomain, MultipartFile file) {
        Long tenantId = requireTenantId();
        Long orgId = requireOrgId();
        String normalizedDomain = normalizeTrustedDomain(trustedDomain);
        String fileName = validateFileName(file);
        byte[] content = readFile(file);
        WecomDomainVerification occupied = domainVerificationMapper.selectCurrentByDomain(normalizedDomain);
        if (occupied != null && (!tenantId.equals(occupied.getTenantId()) || !orgId.equals(occupied.getOrgId())
                || occupied.getCorpAppId() != null)) {
            throw new ServiceException(WecomErrorCode.TRUSTED_DOMAIN_ALREADY_IN_USE);
        }

        Long currentUserId = currentUserId();
        Date now = new Date();
        WecomDomainVerification entity = new WecomDomainVerification();
        entity.setVerificationId(IdWorker.getId());
        entity.setOrgId(orgId);
        entity.setTrustedDomain(normalizedDomain);
        entity.setFileName(fileName);
        entity.setFileContent(content);
        entity.setContentSha256(sha256(content));
        entity.setVerifyStatus(WecomConstants.DomainVerificationStatus.PENDING.getValue());
        entity.setLastVerifyMessage("等待ERP公网访问检测");
        entity.setDeleteFlag(CommonConstants.ZERO);
        entity.setTenantId(tenantId);
        entity.setCreateBy(currentUserId);
        entity.setCreateTime(now);
        entity.setUpdateBy(currentUserId);
        entity.setUpdateTime(now);
        try {
            transactionService.saveOnboardingPending(entity, occupied, currentUserId, now);
        } catch (DuplicateKeyException exception) {
            log.warn("企微接入域名草稿上传发生唯一约束冲突，tenantId = {}, orgId = {}, trustedDomain = {}",
                    tenantId, orgId, normalizedDomain);
            throw new ServiceException(WecomErrorCode.TRUSTED_DOMAIN_ALREADY_IN_USE, exception);
        }
        log.info("企微接入域名验证文件上传完成，verificationId = {}, tenantId = {}, orgId = {}, trustedDomain = {}, fileName = {}, fileSize = {}",
                entity.getVerificationId(), tenantId, orgId, normalizedDomain, fileName, content.length);
        return toVo(entity);
    }

    /**
     * 检测组织级草稿对应的根路径文件是否可从公网HTTPS地址读取。
     */
    public DomainVerificationRespVo verify(Long verificationId) {
        Long tenantId = requireTenantId();
        Long orgId = requireOrgId();
        WecomDomainVerification verification = requireOnboardingDraft(verificationId, orgId, tenantId);
        if (!isVerifiable(verification.getVerifyStatus())) {
            throw new ServiceException(WecomErrorCode.DOMAIN_VERIFICATION_STATUS_INVALID);
        }
        try {
            byte[] remoteContent = fetchVerificationFile(verification.getTrustedDomain(), verification.getFileName());
            if (!Arrays.equals(verification.getFileContent(), remoteContent)) {
                throw new ServiceException(WecomErrorCode.DOMAIN_VERIFICATION_FAILED);
            }
        } catch (ServiceException exception) {
            Date failTime = new Date();
            String message = truncate(WecomErrorCode.DOMAIN_VERIFICATION_FAILED.getMessage(), 500);
            domainVerificationMapper.markOnboardingFailed(
                    verificationId, orgId, tenantId, WecomConstants.DomainVerificationStatus.FAILED.getValue(),
                    failTime, message, currentUserId());
            log.error("企微接入域名公网访问检测失败，verificationId = {}, tenantId = {}, orgId = {}, trustedDomain = {}, fileName = {}",
                    verificationId, tenantId, orgId, verification.getTrustedDomain(), verification.getFileName(), exception);
            throw exception;
        }
        Date verifyTime = new Date();
        transactionService.activateOnboarding(verification, currentUserId(), verifyTime, VERIFY_SUCCESS_MESSAGE);
        verification.setVerifyStatus(WecomConstants.DomainVerificationStatus.ACTIVE.getValue());
        verification.setLastVerifyTime(verifyTime);
        verification.setLastVerifyMessage(VERIFY_SUCCESS_MESSAGE);
        log.info("企微接入域名公网访问检测完成，verificationId = {}, tenantId = {}, orgId = {}, trustedDomain = {}",
                verificationId, tenantId, orgId, verification.getTrustedDomain());
        return toVo(verification);
    }

    /**
     * 查询当前组织未关联应用的域名接入草稿。
     */
    public DomainVerificationRespVo getOnboardingDraft(Long orgId, Long tenantId) {
        WecomDomainVerification verification = domainVerificationMapper.selectOnboardingDraftByOrg(orgId, tenantId);
        return verification == null ? null : toVo(verification);
    }

    /**
     * 校验当前组织已经通过ERP公网检测的验证记录，供创建企微应用时关联。
     */
    public WecomDomainVerification requireOnboardingVerification(
            Long verificationId, Long orgId, Long reusableCorpAppId, Long tenantId) {
        WecomDomainVerification verification = domainVerificationMapper.selectOnboardingVerification(verificationId, orgId, reusableCorpAppId, tenantId);
        if (verification == null) {
            throw new ServiceException(WecomErrorCode.DOMAIN_VERIFICATION_NOT_FOUND);
        }
        return verification;
    }

    /**
     * 在应用创建成功后将已经验证的组织草稿关联到应用。
     */
    public void attachOnboardingVerification(WecomDomainVerification verification, Long corpAppId) {
        transactionService.attachOnboardingVerification(verification, corpAppId, currentUserId(), new Date());
    }

    /**
     * 回调材料只能在应用存在已启用域名验证记录时展示。
     */
    public void requireActiveVerification(WecomCorpApp app) {
        boolean active = app.getTrustedDomain() != null && domainVerificationMapper
                .selectHistory(app.getCorpAppId(), app.getTenantId()).stream()
                .anyMatch(item -> WecomConstants.DomainVerificationStatus.ACTIVE.getValue().equals(item.getVerifyStatus())
                        && app.getTrustedDomain().equals(item.getTrustedDomain()));
        if (!active) {
            throw new ServiceException(WecomErrorCode.DOMAIN_VERIFICATION_STATUS_INVALID);
        }
    }

    /**
     * 查询应用全部域名验证历史，响应不包含文件原始内容。
     */
    public List<DomainVerificationRespVo> list(Long corpAppId) {
        Long tenantId = requireTenantId();
        requireCorpApp(corpAppId, tenantId);
        return domainVerificationMapper.selectHistory(corpAppId, tenantId)
                .stream().map(this::toVo).toList();
    }

    /**
     * 从客户域名根路径读取验证文件，检测通过后启用该域名。
     */
    public DomainVerificationRespVo verifyAndActivate(Long corpAppId, Long verificationId) {
        Long tenantId = requireTenantId();
        WecomCorpApp app = requireCorpApp(corpAppId, tenantId);
        WecomDomainVerification verification = requireVerification(verificationId, corpAppId, tenantId);
        if (!isVerifiable(verification.getVerifyStatus())) {
            throw new ServiceException(WecomErrorCode.DOMAIN_VERIFICATION_STATUS_INVALID);
        }

        try {
            byte[] remoteContent = fetchVerificationFile(verification.getTrustedDomain(), verification.getFileName());
            if (!Arrays.equals(verification.getFileContent(), remoteContent)) {
                throw new ServiceException(WecomErrorCode.DOMAIN_VERIFICATION_FAILED);
            }
        } catch (ServiceException exception) {
            Date failTime = new Date();
            String message = truncate(WecomErrorCode.DOMAIN_VERIFICATION_FAILED.getMessage(), 500);
            domainVerificationMapper.markFailed(
                    verificationId, corpAppId, tenantId,
                    WecomConstants.DomainVerificationStatus.FAILED.getValue(),
                    failTime, message, currentUserId());
            log.error("企微可信域名外部检测失败，verificationId = {}, corpAppId = {}, tenantId = {}, trustedDomain = {}, fileName = {}, reason = {}",
                    verificationId, corpAppId, tenantId, verification.getTrustedDomain(),
                    verification.getFileName(), message, exception);
            throw exception;
        }

        Date verifyTime = new Date();
        Long currentUserId = currentUserId();
        boolean domainChanged = !verification.getTrustedDomain().equals(app.getTrustedDomain());
        Integer callbackStatus = domainChanged
                ? WecomConstants.CallbackStatus.PENDING.getValue() : app.getCallbackStatus();
        try {
            transactionService.activate(
                    verification, app, callbackStatus, domainChanged,
                    currentUserId, verifyTime, VERIFY_SUCCESS_MESSAGE);
        } catch (DuplicateKeyException exception) {
            log.warn("企微可信域名启用发生唯一约束冲突，verificationId = {}, corpAppId = {}, tenantId = {}, trustedDomain = {}",
                    verificationId, corpAppId, tenantId, verification.getTrustedDomain());
            throw new ServiceException(WecomErrorCode.TRUSTED_DOMAIN_ALREADY_IN_USE, exception);
        }

        verification.setVerifyStatus(WecomConstants.DomainVerificationStatus.ACTIVE.getValue());
        verification.setLastVerifyTime(verifyTime);
        verification.setLastVerifyMessage(VERIFY_SUCCESS_MESSAGE);
        log.info("企微可信域名检测并启用完成，verificationId = {}, corpAppId = {}, tenantId = {}, trustedDomain = {}, domainChanged = {}",
                verificationId, corpAppId, tenantId, verification.getTrustedDomain(), domainChanged);
        return toVo(verification);
    }

    /**
     * 按请求Host和文件名读取企微验证文件；不存在时返回null，由控制器转换为HTTP 404。
     */
    public byte[] getPublicFile(String requestHost, String fileName) {
        log.info("企微可信域名文件请求，requestHost = {}, fileName = {}", requestHost, fileName);
        if (!VERIFY_FILE_NAME_PATTERN.matcher(fileName == null ? "" : fileName).matches()) {
            return null;
        }
        String normalizedHost;
        try {
            normalizedHost = normalizeTrustedDomain(requestHost);
        } catch (ServiceException exception) {
            return null;
        }
        WecomDomainVerification verification = domainVerificationMapper.selectPublicFile(normalizedHost, fileName);
        return verification == null ? null : verification.getFileContent();
    }

    /**
     * 返回自定义域名启用后使用的企微公网基础地址。
     */
    public String customDomainBaseUrl(String trustedDomain) {
        String prefix = normalizeApiPrefix(customDomainApiPrefix);
        return "https://" + trustedDomain + prefix;
    }

    private byte[] fetchVerificationFile(String trustedDomain, String fileName) {
        HttpsURLConnection connection = null;
        try {
            assertPublicDns(trustedDomain);
            URL url = URI.create("https://" + trustedDomain + "/" + fileName).toURL();
            connection = (HttpsURLConnection) url.openConnection();
            connection.setInstanceFollowRedirects(false);
            connection.setConnectTimeout(CONNECT_TIMEOUT_MILLIS);
            connection.setReadTimeout(READ_TIMEOUT_MILLIS);
            connection.setRequestMethod("GET");
            connection.setRequestProperty("Accept", "text/plain");
            connection.setRequestProperty("User-Agent", "Jiufire-ERP-Wecom-Domain-Verification/1.0");
            int status = connection.getResponseCode();
            if (status != 200) {
                throw new ServiceException(WecomErrorCode.DOMAIN_VERIFICATION_FAILED);
            }
            try (InputStream input = connection.getInputStream()) {
                return readLimited(input);
            }
        } catch (ServiceException exception) {
            log.warn("企微可信域名外部检测失败，trustedDomain = {}, fileName = {}", trustedDomain, fileName);
            throw exception;
        } catch (javax.net.ssl.SSLException exception) {
            log.warn("企微可信域名HTTPS证书或TLS连接校验失败，trustedDomain = {}, fileName = {}",
                    trustedDomain, fileName, exception);
            throw new ServiceException(WecomErrorCode.DOMAIN_VERIFICATION_FAILED, exception);
        } catch (IOException | IllegalArgumentException exception) {
            log.warn("企微可信域名验证地址无法访问或读取超时，trustedDomain = {}, fileName = {}",
                    trustedDomain, fileName, exception);
            throw new ServiceException(WecomErrorCode.DOMAIN_VERIFICATION_FAILED, exception);
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private byte[] readLimited(InputStream input) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream(MAX_FILE_SIZE);
        byte[] buffer = new byte[1024];
        int total = 0;
        int length;
        while ((length = input.read(buffer)) != -1) {
            total += length;
            if (total > MAX_FILE_SIZE) {
                throw new ServiceException(WecomErrorCode.DOMAIN_VERIFICATION_FAILED);
            }
            output.write(buffer, 0, length);
        }
        return output.toByteArray();
    }

    private void assertPublicDns(String domain) {
        try {
            InetAddress[] addresses = InetAddress.getAllByName(domain);
            if (addresses.length == 0) {
                throw new ServiceException(WecomErrorCode.DOMAIN_VERIFICATION_FAILED);
            }
            for (InetAddress address : addresses) {
                if (!isPublicAddress(address)) {
                    throw new ServiceException(WecomErrorCode.DOMAIN_VERIFICATION_FAILED);
                }
            }
        } catch (UnknownHostException exception) {
            log.warn("企微可信域名DNS解析失败，trustedDomain = {}", domain, exception);
            throw new ServiceException(WecomErrorCode.DOMAIN_VERIFICATION_FAILED, exception);
        }
    }

    private boolean isPublicAddress(InetAddress address) {
        if (address.isAnyLocalAddress() || address.isLoopbackAddress() || address.isLinkLocalAddress()
                || address.isSiteLocalAddress() || address.isMulticastAddress()) {
            return false;
        }
        byte[] bytes = address.getAddress();
        if (address instanceof Inet4Address) {
            int first = Byte.toUnsignedInt(bytes[0]);
            int second = Byte.toUnsignedInt(bytes[1]);
            return first != 0
                    && first != 10
                    && first != 127
                    && !(first == 100 && second >= 64 && second <= 127)
                    && !(first == 169 && second == 254)
                    && !(first == 172 && second >= 16 && second <= 31)
                    && !(first == 192 && second == 0)
                    && !(first == 192 && second == 168)
                    && !(first == 198 && (second == 18 || second == 19))
                    && !(first == 198 && second == 51 && Byte.toUnsignedInt(bytes[2]) == 100)
                    && !(first == 203 && second == 0 && Byte.toUnsignedInt(bytes[2]) == 113)
                    && first < 224;
        }
        if (address instanceof Inet6Address) {
            int first = Byte.toUnsignedInt(bytes[0]);
            int second = Byte.toUnsignedInt(bytes[1]);
            boolean uniqueLocal = (first & 0xFE) == 0xFC;
            boolean documentation = first == 0x20 && second == 0x01
                    && Byte.toUnsignedInt(bytes[2]) == 0x0D && Byte.toUnsignedInt(bytes[3]) == 0xB8;
            return !uniqueLocal && !documentation;
        }
        return false;
    }

    /**
     * 标准化企微可信域名。此校验只校验域名格式，不代表已经完成企微后台验证。
     */
    public String normalizeTrustedDomain(String value) {
        if (value == null) {
            throw new ServiceException(WecomErrorCode.TRUSTED_DOMAIN_INVALID);
        }
        String input = value.trim().toLowerCase(Locale.ROOT);
        if (input.isBlank() || input.length() > 253 || input.contains("://") || input.contains("/")
                || input.contains("\\") || input.contains(":") || input.contains("*") || input.contains("@")
                || input.contains("?") || input.contains("#") || input.endsWith(".")) {
            throw new ServiceException(WecomErrorCode.TRUSTED_DOMAIN_INVALID);
        }
        String ascii;
        try {
            ascii = IDN.toASCII(input, IDN.USE_STD3_ASCII_RULES).toLowerCase(Locale.ROOT);
        } catch (IllegalArgumentException exception) {
            throw new ServiceException(WecomErrorCode.TRUSTED_DOMAIN_INVALID, exception);
        }
        String[] labels = ascii.split("\\.");
        if (labels.length < 2 || IPV4_PATTERN.matcher(ascii).matches() || "localhost".equals(ascii)) {
            throw new ServiceException(WecomErrorCode.TRUSTED_DOMAIN_INVALID);
        }
        for (String label : labels) {
            if (!DOMAIN_LABEL_PATTERN.matcher(label).matches()) {
                throw new ServiceException(WecomErrorCode.TRUSTED_DOMAIN_INVALID);
            }
        }
        return ascii;
    }

    private String validateFileName(MultipartFile file) {
        if (file == null || file.isEmpty() || file.getSize() < 1 || file.getSize() > MAX_FILE_SIZE) {
            throw new ServiceException(WecomErrorCode.DOMAIN_VERIFICATION_FILE_INVALID);
        }
        String fileName = file.getOriginalFilename();
        if (fileName == null || !VERIFY_FILE_NAME_PATTERN.matcher(fileName).matches()) {
            throw new ServiceException(WecomErrorCode.DOMAIN_VERIFICATION_FILE_INVALID);
        }
        String contentType = file.getContentType();
        if (contentType != null && !"text/plain".equalsIgnoreCase(contentType)
                && !"application/octet-stream".equalsIgnoreCase(contentType)) {
            throw new ServiceException(WecomErrorCode.DOMAIN_VERIFICATION_FILE_INVALID);
        }
        return fileName;
    }

    private byte[] readFile(MultipartFile file) {
        try {
            byte[] content = file.getBytes();
            if (content.length < 1 || content.length > MAX_FILE_SIZE) {
                throw new ServiceException(WecomErrorCode.DOMAIN_VERIFICATION_FILE_INVALID);
            }
            return content;
        } catch (IOException exception) {
            throw new ServiceException(WecomErrorCode.DOMAIN_VERIFICATION_FILE_INVALID, exception);
        }
    }

    private String sha256(byte[] content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        } catch (NoSuchAlgorithmException exception) {
            throw new ServiceException(WecomErrorCode.DATA_PROCESSING_FAILED, exception);
        }
    }

    private WecomCorpApp requireCorpApp(Long corpAppId, Long tenantId) {
        WecomCorpApp app = corpAppMapper.selectByIdAndTenant(corpAppId, tenantId);
        if (app == null) {
            throw new ServiceException(WecomErrorCode.CORP_APP_NOT_FOUND);
        }
        return app;
    }

    private WecomDomainVerification requireVerification(Long verificationId, Long corpAppId, Long tenantId) {
        WecomDomainVerification verification =
                domainVerificationMapper.selectByIdAndTenant(verificationId, corpAppId, tenantId);
        if (verification == null) {
            throw new ServiceException(WecomErrorCode.DOMAIN_VERIFICATION_NOT_FOUND);
        }
        return verification;
    }

    private WecomDomainVerification requireOnboardingDraft(Long verificationId, Long orgId, Long tenantId) {
        WecomDomainVerification verification = domainVerificationMapper.selectOnboardingDraftByOrg(orgId, tenantId);
        if (verification == null || !verificationId.equals(verification.getVerificationId())) {
            throw new ServiceException(WecomErrorCode.DOMAIN_VERIFICATION_NOT_FOUND);
        }
        return verification;
    }

    private boolean isVerifiable(Integer status) {
        return WecomConstants.DomainVerificationStatus.PENDING.getValue().equals(status)
                || WecomConstants.DomainVerificationStatus.FAILED.getValue().equals(status);
    }

    private DomainVerificationRespVo toVo(WecomDomainVerification entity) {
        DomainVerificationRespVo result = new DomainVerificationRespVo();
        result.setVerificationId(entity.getVerificationId());
        result.setOrgId(entity.getOrgId());
        result.setCorpAppId(entity.getCorpAppId());
        result.setTrustedDomain(entity.getTrustedDomain());
        result.setFileName(entity.getFileName());
        result.setContentSha256(entity.getContentSha256());
        result.setVerifyStatus(entity.getVerifyStatus());
        result.setLastVerifyTime(entity.getLastVerifyTime());
        result.setLastVerifyMessage(entity.getLastVerifyMessage());
        result.setCnameTarget(cnameTarget == null ? "" : cnameTarget.trim());
        result.setTrustedIpHint(trustedIpHint == null ? "" : trustedIpHint.trim());
        result.setVerificationUrl("https://" + entity.getTrustedDomain() + "/" + entity.getFileName());
        result.setPublicBaseUrl(customDomainBaseUrl(entity.getTrustedDomain()));
        result.setCreateTime(entity.getCreateTime());
        return result;
    }

    private Long requireTenantId() {
        Long tenantId = SecurityUtil.getCurrentTenantId();
        if (tenantId == null) {
            throw new ServiceException(WecomErrorCode.CURRENT_TENANT_NOT_FOUND);
        }
        return tenantId;
    }

    private Long requireOrgId() {
        Long orgId = SecurityUtil.getCurrentOrgId();
        if (orgId == null) {
            throw new ServiceException(WecomErrorCode.PERMISSION_DENIED);
        }
        return orgId;
    }

    private Long currentUserId() {
        Long userId = SecurityUtil.getCurrentUserId();
        return userId == null ? CommonConstants.SYSTEM_BY : userId;
    }

    private String normalizeApiPrefix(String value) {
        if (value == null || value.isBlank() || "/".equals(value.trim())) {
            return "";
        }
        String prefix = value.trim();
        if (!prefix.startsWith("/")) {
            prefix = "/" + prefix;
        }
        while (prefix.endsWith("/")) {
            prefix = prefix.substring(0, prefix.length() - 1);
        }
        return prefix;
    }

    private String truncate(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }

    public void setDomainVerificationStatus(Long corpAppId, Integer value) {
        LambdaUpdateWrapper<WecomDomainVerification> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(WecomDomainVerification::getCorpAppId, corpAppId);
        wrapper.eq(WecomDomainVerification::getTenantId, requireTenantId());
        wrapper.set(WecomDomainVerification::getVerifyStatus, value);
        domainVerificationMapper.update(null, wrapper);
    }
}
