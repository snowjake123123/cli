package com.huake.erp.wecom.service;

import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.WecomErrorCode;
import com.huake.erp.wecom.constant.WecomConstants;
import com.huake.erp.wecom.dao.WecomCorpAppMapper;
import com.huake.erp.wecom.dao.WecomDomainVerificationMapper;
import com.huake.erp.wecom.dao.WecomOrgBindMapper;
import com.huake.erp.wecom.entity.WecomCorpApp;
import com.huake.erp.wecom.entity.WecomDomainVerification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Date;

/**
 * 企微可信域名验证记录事务服务。
 *
 * <p>独立 Bean 用于确保声明式事务代理生效，业务编排与数据库事务边界分离。</p>
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Service
public class WecomDomainVerificationTransactionService {

    @Resource
    private WecomCorpAppMapper corpAppMapper;

    @Resource
    private WecomDomainVerificationMapper domainVerificationMapper;

    @Resource
    private WecomOrgBindMapper orgBindMapper;

    /**
     * 幂等覆盖同域名草稿；域名变更时停用当前组织原草稿并保存新记录。
     */
    @Transactional(rollbackFor = Exception.class)
    public void saveOnboardingPending(WecomDomainVerification entity,
                                      WecomDomainVerification occupied,
                                      Long operatorId, Date operationTime) {
        if (occupied != null && occupied.getCorpAppId() == null
                && entity.getTrustedDomain().equals(occupied.getTrustedDomain())) {
            entity.setVerificationId(occupied.getVerificationId());
            int updated = domainVerificationMapper.updateOnboardingDraft(
                    entity, operatorId, operationTime);
            if (updated == 0) {
                throw new ServiceException(WecomErrorCode.DOMAIN_VERIFICATION_STATUS_INVALID);
            }
            entity.setCreateBy(occupied.getCreateBy());
            entity.setCreateTime(occupied.getCreateTime());
            return;
        }
        domainVerificationMapper.disablePendingOnboardingRecords(
                entity.getOrgId(), entity.getTenantId(),
                WecomConstants.DomainVerificationStatus.DISABLED.getValue(), operatorId, operationTime);
        domainVerificationMapper.insert(entity);
    }

    /**
     * 原子标记组织级接入草稿已通过ERP公网访问检测。
     */
    @Transactional(rollbackFor = Exception.class)
    public void activateOnboarding(WecomDomainVerification verification,
                                   Long operatorId, Date verifyTime, String successMessage) {
        int activated = domainVerificationMapper.activateOnboarding(
                verification.getVerificationId(), verification.getOrgId(), verification.getTenantId(),
                WecomConstants.DomainVerificationStatus.ACTIVE.getValue(), verifyTime, successMessage, operatorId);
        if (activated == 0) {
            throw new ServiceException(WecomErrorCode.DOMAIN_VERIFICATION_STATUS_INVALID);
        }
    }

    /**
     * 将已通过检测的组织级验证记录关联到应用，并切换该应用的已启用域名。
     *
     * <p>同一应用重绑时可能已经存在历史已启用记录。先停用旧记录，再挂接新记录，避免生成列唯一索引冲突；
     * 如果目标记录已经属于当前应用，则直接按幂等请求处理。</p>
     */
    @Transactional(rollbackFor = Exception.class)
    public void attachOnboardingVerification(WecomDomainVerification verification, Long corpAppId,
                                             Long operatorId, Date operationTime) {
        if (corpAppId.equals(verification.getCorpAppId())) {
            return;
        }
        domainVerificationMapper.disableActiveRecords(
                verification.getVerificationId(), corpAppId, verification.getTenantId(),
                WecomConstants.DomainVerificationStatus.ACTIVE.getValue(),
                WecomConstants.DomainVerificationStatus.DISABLED.getValue(), operatorId, operationTime);
        int updated = domainVerificationMapper.attachOnboardingVerification(
                verification.getVerificationId(), verification.getOrgId(), corpAppId, verification.getTenantId(),
                operatorId, operationTime);
        if (updated == 0) {
            throw new ServiceException(WecomErrorCode.DOMAIN_VERIFICATION_STATUS_INVALID);
        }
    }

    /**
     * 原子启用验证记录、切换应用域名并按需重置组织回调状态。
     */
    @Transactional(rollbackFor = Exception.class)
    public void activate(WecomDomainVerification verification,
                         WecomCorpApp app, Integer callbackStatus,
                         boolean domainChanged, Long operatorId,
                         Date verifyTime, String successMessage) {
        domainVerificationMapper.disableActiveRecords(
                verification.getVerificationId(), app.getCorpAppId(),
                app.getTenantId(),
                WecomConstants.DomainVerificationStatus.ACTIVE.getValue(),
                WecomConstants.DomainVerificationStatus.DISABLED.getValue(),
                operatorId, verifyTime);
        int activated = domainVerificationMapper.activateTarget(
                verification.getVerificationId(), app.getCorpAppId(),
                app.getTenantId(),
                WecomConstants.DomainVerificationStatus.ACTIVE.getValue(),
                verifyTime, successMessage, operatorId);
        if (activated == 0) {
            throw new ServiceException(WecomErrorCode.DOMAIN_VERIFICATION_STATUS_INVALID);
        }
        int appUpdated = corpAppMapper.updateTrustedDomain(
                app.getCorpAppId(), app.getTenantId(),
                verification.getTrustedDomain(), callbackStatus,
                operatorId, verifyTime);
        if (appUpdated == 0) {
            throw new ServiceException(WecomErrorCode.CORP_APP_NOT_FOUND);
        }
        if (domainChanged) {
            orgBindMapper.resetForTrustedDomainChange(
                    app.getCorpAppId(), app.getTenantId(),
                    WecomConstants.OrgBindStatus.PENDING_CALLBACK.getValue(),
                    operatorId, verifyTime);
        }
    }
}
