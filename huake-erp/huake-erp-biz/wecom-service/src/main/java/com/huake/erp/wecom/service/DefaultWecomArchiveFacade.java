package com.huake.erp.wecom.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.WecomErrorCode;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.wecom.dto.ArchiveContactPhoneUpdateResult;
import com.huake.erp.wecom.dto.ArchiveContactSnapshot;
import com.huake.erp.wecom.dto.OwnerAssignment;
import com.huake.erp.wecom.dto.OwnerReplacementAssignment;
import com.huake.erp.wecom.vo.req.ExternalCustomerArchivePageReqVo;
import com.huake.erp.wecom.vo.req.WecomArchiveActiveContactReqVo;
import com.huake.erp.wecom.vo.req.WecomBpArchiveFunnelReqVo;
import com.huake.erp.wecom.vo.req.WecomCustomerArchiveFunnelReqVo;
import com.huake.erp.wecom.vo.resp.ArchiveCandidateRespVo;
import com.huake.erp.wecom.vo.resp.ExternalCustomerArchiveContactRespVo;
import com.huake.erp.wecom.vo.resp.ExternalCustomerRelationRespVo;
import com.huake.erp.wecom.vo.resp.ResignationManagedArchiveRespVo;
import com.huake.erp.wecom.vo.resp.WecomArchiveActiveContactRespVo;
import com.huake.erp.wecom.vo.resp.WecomArchiveCategoryRespVo;
import com.huake.erp.wecom.vo.resp.WecomAssociatedCustomerArchiveRespVo;
import com.huake.erp.wecom.vo.resp.WecomAssociatedOtherArchiveRespVo;
import com.huake.erp.wecom.vo.resp.WecomCustomerArchivePageRespVo;
import com.huake.erp.wecom.vo.resp.WecomOtherArchivePageRespVo;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

/**
 * 在业务模块未安装档案适配器时保持查询接口可用。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Service
@ConditionalOnMissingBean(WecomArchiveFacade.class)
public class DefaultWecomArchiveFacade implements WecomArchiveFacade {

    /**
     * 未安装业务档案适配器时不返回任何匹配候选。
     */
    @Override
    public List<ArchiveCandidateRespVo> findCandidates(Long orgId, List<String> mobiles) {
        return Collections.emptyList();
    }

    @Override
    public List<ArchiveCandidateRespVo> findCandidatesForMatching(
            Long tenantId, Long orgId, List<String> mobiles) {
        return Collections.emptyList();
    }

    @Override
    public ArchiveContactSnapshot getArchiveContact(
            Long tenantId, Long orgId, String archiveType,
            Long archiveId, Long archiveContactId) {
        throw new ServiceException(WecomErrorCode.ARCHIVE_ADAPTER_NOT_INSTALLED);
    }

    @Override
    public ArchiveContactSnapshot getArchiveContactForSync(
            Long tenantId, Long orgId, String moduleName, Long archiveContactId) {
        throw new ServiceException(WecomErrorCode.ARCHIVE_ADAPTER_NOT_INSTALLED);
    }

    @Override
    public ArchiveContactPhoneUpdateResult updateArchiveContactPhone(
            Long tenantId, Long orgId, String archiveType,
            Long archiveId, Long archiveContactId, String phone) {
        throw new ServiceException(WecomErrorCode.ARCHIVE_ADAPTER_NOT_INSTALLED);
    }

    @Override
    public long countArchiveContacts(Long tenantId, Long orgId,
                                     String archiveType, Long archiveId) {
        throw new ServiceException(WecomErrorCode.ARCHIVE_ADAPTER_NOT_INSTALLED);
    }

    @Override
    public Page<ExternalCustomerArchiveContactRespVo> pageArchiveContacts(
            Long tenantId, Long orgId, Long orgBindId, Long externalCustomerId,
            String archiveType, Long archiveId, String keyword,
            Integer pageNum, Integer pageSize) {
        throw new ServiceException(WecomErrorCode.ARCHIVE_ADAPTER_NOT_INSTALLED);
    }

    @Override
    public WecomAssociatedCustomerArchiveRespVo buildAssociatedCustomerArchive(
            Long tenantId, Long orgId,
            List<ExternalCustomerRelationRespVo> relations) {
        throw new ServiceException(WecomErrorCode.ARCHIVE_ADAPTER_NOT_INSTALLED);
    }

    @Override
    public WecomAssociatedOtherArchiveRespVo buildAssociatedOtherArchive(
            Long tenantId, Long orgId, String archiveType,
            List<ExternalCustomerRelationRespVo> relations) {
        throw new ServiceException(WecomErrorCode.ARCHIVE_ADAPTER_NOT_INSTALLED);
    }

    @Override
    public Page<WecomCustomerArchivePageRespVo> pageCustomerArchives(
            Long tenantId, Long orgId,
            ExternalCustomerArchivePageReqVo req) {
        throw new ServiceException(WecomErrorCode.ARCHIVE_ADAPTER_NOT_INSTALLED);
    }

    @Override
    public Page<WecomOtherArchivePageRespVo> pageOtherArchives(
            Long tenantId, Long orgId, String archiveType,
            ExternalCustomerArchivePageReqVo req) {
        throw new ServiceException(WecomErrorCode.ARCHIVE_ADAPTER_NOT_INSTALLED);
    }

    @Override
    public List<ResignationManagedArchiveRespVo> listManagedCustomerArchives(
            Long tenantId, Long orgId, List<Long> archiveIds, Long departedSysUserId) {
        throw new ServiceException(WecomErrorCode.ARCHIVE_ADAPTER_NOT_INSTALLED);
    }

    @Override
    public Page<WecomArchiveActiveContactRespVo> pageArchiveActiveContacts(
            Long tenantId, Long orgId, Long orgBindId,
            Long externalCustomerId, String archiveType,
            WecomArchiveActiveContactReqVo req) {
        throw new ServiceException(WecomErrorCode.ARCHIVE_ADAPTER_NOT_INSTALLED);
    }

    @Override
    public Page<SysUser> pageCustomerArchiveUserFunnel(
            Long tenantId, Long orgId,
            WecomCustomerArchiveFunnelReqVo req) {
        throw new ServiceException(WecomErrorCode.ARCHIVE_ADAPTER_NOT_INSTALLED);
    }

    @Override
    public Page<SysDept> pageCustomerArchiveDeptFunnel(
            Long tenantId, Long orgId,
            WecomCustomerArchiveFunnelReqVo req) {
        throw new ServiceException(WecomErrorCode.ARCHIVE_ADAPTER_NOT_INSTALLED);
    }

    @Override
    public Page<SysUser> pageOtherArchiveChangeUserFunnel(
            Long tenantId, Long orgId, String archiveType,
            WecomBpArchiveFunnelReqVo req) {
        throw new ServiceException(WecomErrorCode.ARCHIVE_ADAPTER_NOT_INSTALLED);
    }

    @Override
    public Page<WecomArchiveCategoryRespVo> pageOtherArchiveCategoryFunnel(
            Long tenantId, Long orgId, String archiveType,
            WecomBpArchiveFunnelReqVo req) {
        throw new ServiceException(WecomErrorCode.ARCHIVE_ADAPTER_NOT_INSTALLED);
    }

    /**
     * 未安装业务档案适配器时拒绝执行客户库容预检。
     */
    @Override
    public void validateOwnerAssignments(Long tenantId, Long orgId,
                                         List<OwnerAssignment> assignments,
                                         Long operatorUserId) {
        if (assignments != null && !assignments.isEmpty()) {
            throw new ServiceException(WecomErrorCode.ARCHIVE_ADAPTER_NOT_INSTALLED);
        }
    }

    @Override
    public void validateOwnerReplacements(Long tenantId, Long orgId,
                                          List<OwnerReplacementAssignment> assignments,
                                          Long operatorUserId) {
        if (assignments != null && !assignments.isEmpty()) {
            throw new ServiceException(WecomErrorCode.ARCHIVE_ADAPTER_NOT_INSTALLED);
        }
    }

    /**
     * 未安装业务档案适配器时拒绝变更ERP档案分管人。
     */
    @Override
    public void syncOwner(Long tenantId, Long orgId, String archiveType, Long archiveId,
                          Long sysUserId, Long operatorUserId) {
        throw new ServiceException(WecomErrorCode.ARCHIVE_ADAPTER_NOT_INSTALLED);
    }

    @Override
    public boolean replaceDepartedOwner(Long tenantId, Long orgId, Long archiveId,
                                        Long departedSysUserId, Long takeoverSysUserId,
                                        Long operatorUserId) {
        throw new ServiceException(WecomErrorCode.ARCHIVE_ADAPTER_NOT_INSTALLED);
    }
}
