package com.huake.erp.wecom.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.wecom.entity.WecomDomainVerification;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/**
 * 企微可信域名验证文件数据访问层。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Mapper
public interface WecomDomainVerificationMapper extends JhBaseMapper<WecomDomainVerification> {

    /**
     * 按应用和租户查询全部域名验证历史，不返回文件内容。
     */
    List<WecomDomainVerification> selectHistory(@Param("corpAppId") Long corpAppId,
                                                @Param("tenantId") Long tenantId);

    /**
     * 查询当前ERP组织尚未关联企微应用的接入域名草稿。
     */
    WecomDomainVerification selectOnboardingDraftByOrg(@Param("orgId") Long orgId,
                                                       @Param("tenantId") Long tenantId);

    /**
     * 查询当前ERP组织可用于创建应用的域名验证记录。
     */
    WecomDomainVerification selectOnboardingVerification(@Param("verificationId") Long verificationId,
                                                         @Param("orgId") Long orgId,
                                                         @Param("reusableCorpAppId") Long reusableCorpAppId,
                                                         @Param("tenantId") Long tenantId);

    /**
     * 按主键、应用和租户查询验证记录。
     */
    WecomDomainVerification selectByIdAndTenant(@Param("verificationId") Long verificationId,
                                                @Param("corpAppId") Long corpAppId,
                                                @Param("tenantId") Long tenantId);

    /**
     * 上传新的接入草稿前停用当前组织原接入草稿。
     */
    int disablePendingOnboardingRecords(@Param("orgId") Long orgId,
                                        @Param("tenantId") Long tenantId,
                                        @Param("disabledStatus") Integer disabledStatus,
                                        @Param("updateBy") Long updateBy,
                                        @Param("updateTime") Date updateTime);

    /**
     * 幂等覆盖当前组织同域名的接入草稿文件。
     */
    int updateOnboardingDraft(@Param("draft") WecomDomainVerification draft,
                              @Param("updateBy") Long updateBy,
                              @Param("updateTime") Date updateTime);

    /**
     * 根据请求Host和文件名查询仍可公开访问的验证文件。
     */
    @InterceptorIgnore(tenantLine = "true")
    WecomDomainVerification selectPublicFile(@Param("trustedDomain") String trustedDomain,
                                             @Param("fileName") String fileName);

    /**
     * 查询仍占用指定域名的验证记录，用于返回明确的域名冲突提示。
     */
    @InterceptorIgnore(tenantLine = "true")
    WecomDomainVerification selectCurrentByDomain(@Param("trustedDomain") String trustedDomain);

    /**
     * 将检测结果更新为验证失败，供管理员修复后重试。
     */
    int markFailed(@Param("verificationId") Long verificationId,
                   @Param("corpAppId") Long corpAppId,
                   @Param("tenantId") Long tenantId,
                   @Param("failedStatus") Integer failedStatus,
                   @Param("lastVerifyTime") Date lastVerifyTime,
                   @Param("lastVerifyMessage") String lastVerifyMessage,
                   @Param("updateBy") Long updateBy);

    /**
     * 标记组织级接入草稿的公开访问检测失败。
     */
    int markOnboardingFailed(@Param("verificationId") Long verificationId,
                             @Param("orgId") Long orgId,
                             @Param("tenantId") Long tenantId,
                             @Param("failedStatus") Integer failedStatus,
                             @Param("lastVerifyTime") Date lastVerifyTime,
                             @Param("lastVerifyMessage") String lastVerifyMessage,
                             @Param("updateBy") Long updateBy);

    /**
     * 启用目标记录并停用同应用原已启用记录。
     */
    int disableActiveRecords(@Param("verificationId") Long verificationId,
                             @Param("corpAppId") Long corpAppId,
                             @Param("tenantId") Long tenantId,
                             @Param("activeStatus") Integer activeStatus,
                             @Param("disabledStatus") Integer disabledStatus,
                             @Param("updateBy") Long updateBy,
                             @Param("updateTime") Date updateTime);

    /**
     * 将待验证或验证失败记录原子更新为已启用。
     */
    int activateTarget(@Param("verificationId") Long verificationId,
                       @Param("corpAppId") Long corpAppId,
                       @Param("tenantId") Long tenantId,
                       @Param("activeStatus") Integer activeStatus,
                       @Param("lastVerifyTime") Date lastVerifyTime,
                       @Param("lastVerifyMessage") String lastVerifyMessage,
                       @Param("updateBy") Long updateBy);

    /**
     * 将组织级接入草稿标记为公网验证文件可访问。
     */
    int activateOnboarding(@Param("verificationId") Long verificationId,
                           @Param("orgId") Long orgId,
                           @Param("tenantId") Long tenantId,
                           @Param("activeStatus") Integer activeStatus,
                           @Param("lastVerifyTime") Date lastVerifyTime,
                           @Param("lastVerifyMessage") String lastVerifyMessage,
                           @Param("updateBy") Long updateBy);

    /**
     * 创建应用成功后，将组织级域名草稿关联到该应用。
     */
    int attachOnboardingVerification(@Param("verificationId") Long verificationId,
                                     @Param("orgId") Long orgId,
                                     @Param("corpAppId") Long corpAppId,
                                     @Param("tenantId") Long tenantId,
                                     @Param("updateBy") Long updateBy,
                                     @Param("updateTime") Date updateTime);
}
