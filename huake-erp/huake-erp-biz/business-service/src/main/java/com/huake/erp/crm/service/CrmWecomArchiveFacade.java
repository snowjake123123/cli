package com.huake.erp.crm.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.bp.dao.BpCarrierArchivesBaseMapper;
import com.huake.erp.bp.dao.BpDealingsArchivesBaseMapper;
import com.huake.erp.bp.dao.BpSupplierArchivesBaseMapper;
import com.huake.erp.bp.entity.BpCarrierArchivesBase;
import com.huake.erp.bp.entity.BpDealingsArchivesBase;
import com.huake.erp.bp.entity.BpSupplierArchivesBase;
import com.huake.erp.bp.enums.BpStatusTypeEnum;
import com.huake.erp.bp.service.BpCommonService;
import com.huake.erp.bp.vo.req.BpCarrierArchivesReqVo;
import com.huake.erp.bp.vo.req.BpDealingsArchivesReqVo;
import com.huake.erp.bp.vo.req.BpSupplierArchivesReqVo;
import com.huake.erp.bp.vo.resp.BpCarrierArchivesListPageVo;
import com.huake.erp.bp.vo.resp.BpDealingsArchivesListPageVo;
import com.huake.erp.bp.vo.resp.BpJointNameExtRespVo;
import com.huake.erp.bp.vo.resp.BpSupplierArchivesListPageVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.dao.CrmWecomArchiveMapper;
import com.huake.erp.crm.entity.CrmChargeUser;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.entity.CrmCustomerDetail;
import com.huake.erp.crm.enums.CustomerStatusEnum;
import com.huake.erp.crm.enums.RecycleTypeEnum;
import com.huake.erp.crm.service.es.CrmOpenEsService;
import com.huake.erp.crm.service.es.CrmPrivateEsService;
import com.huake.erp.crm.vo.req.CrmCustomerBaseDynamicDataPageSelVo;
import com.huake.erp.crm.vo.req.CrmOpenPoolQueryReqVo;
import com.huake.erp.crm.vo.resp.CrmChargeUserVo;
import com.huake.erp.crm.vo.resp.CrmCustomerListVo;
import com.huake.erp.crm.vo.resp.CrmOpenPoolDeptRelationVo;
import com.huake.erp.crm.vo.resp.CrmOpenPoolPageVo;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.ContactTypeCodeConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FieldTypeEnum;
import com.huake.erp.model.base.enums.OperateTypeEnum;
import com.huake.erp.model.base.enums.PlateNameEnum;
import com.huake.erp.model.base.enums.TablePreFixEnum;
import com.huake.erp.model.base.msg.WecomErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.model.system.entity.ContactTypeFiledValue;
import com.huake.erp.model.system.entity.SysContact;
import com.huake.erp.model.system.entity.SysEditRecord;
import com.huake.erp.model.system.entity.buildin.MAuxiliary;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.ContactTypeFiledValueService;
import com.huake.erp.system.service.SysAuxiliaryService;
import com.huake.erp.system.service.SysContactService;
import com.huake.erp.system.service.SysEditRecordService;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysDictTypeService;
import com.huake.erp.user.service.SysUserDeptService;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.user.vo.resp.SysUserDeptRespVo;
import com.huake.erp.wecom.constant.WecomConstants;
import com.huake.erp.wecom.dto.ArchiveContactPhoneUpdateResult;
import com.huake.erp.wecom.dto.ArchiveContactSnapshot;
import com.huake.erp.wecom.dto.OwnerAssignment;
import com.huake.erp.wecom.dto.OwnerReplacementAssignment;
import com.huake.erp.wecom.service.WecomArchiveFacade;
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
import com.huake.erp.wecom.vo.resp.WecomArchiveOwnerRespVo;
import com.huake.erp.wecom.vo.resp.WecomAssociatedCustomerArchiveRespVo;
import com.huake.erp.wecom.vo.resp.WecomAssociatedOtherArchiveRespVo;
import com.huake.erp.wecom.vo.resp.WecomCustomerArchivePageRespVo;
import com.huake.erp.wecom.vo.resp.WecomGeneralAssociatedArchiveRespVo;
import com.huake.erp.wecom.vo.resp.WecomOtherArchivePageRespVo;
import com.huake.erp.wecom.vo.resp.WecomPrimaryAssociatedCustomerRespVo;
import com.huake.erp.wecom.vo.resp.WecomPrimaryAssociatedOtherArchiveRespVo;
import org.springframework.beans.BeanUtils;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * CRM对企微模块的档案适配器。
 *
 * <p>按联系人手机号匹配客户、供货商、承运商和服务商。交互查询执行数据权限，
 * 后台自动匹配使用显式组织边界的专用查询。</p>
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Primary
@Service
public class CrmWecomArchiveFacade implements WecomArchiveFacade {

    @Resource
    private CrmWecomArchiveMapper crmWecomArchiveMapper;
    @Resource
    private BpSupplierArchivesBaseMapper supplierArchivesBaseMapper;
    @Resource
    private BpCarrierArchivesBaseMapper carrierArchivesBaseMapper;
    @Resource
    private BpDealingsArchivesBaseMapper dealingsArchivesBaseMapper;
    @Resource
    private BpCommonService bpCommonService;
    @Resource
    private CrmCustomerBaseService crmCustomerBaseService;
    @Resource
    private SysDictTypeService dictTypeService;
    @Resource
    private CrmPrivateEsService crmPrivateEsService;
    @Resource
    private CrmOpenEsService crmOpenEsService;
    @Resource
    private CrmChargeUserService crmChargeUserService;
    @Resource
    private CrmCustomerDetailService crmCustomerDetailService;
    @Resource
    private CrmOpenPoolService openPoolService;
    @Resource
    private CrmCommonService crmCommonService;
    @Resource
    private CrmOpenPoolDeptRelationService crmOpenPoolDeptRelationService;
    @Resource
    private SysUserDeptService sysUserDeptService;
    @Resource
    private SysDeptService sysDeptService;
    @Resource
    private SysUserService sysUserService;
    @Resource
    private CrmStorageCapacityService crmStorageCapacityService;
    @Resource
    private SysParamSettingService sysParamSettingService;
    @Resource
    private SysEditRecordService sysEditRecordService;
    @Resource
    private SysContactService sysContactService;
    @Resource
    private ContactTypeFiledValueService contactTypeFiledValueService;
    @Resource
    private SysAuxiliaryService sysAuxiliaryService;

    /**
     * 查询当前ERP组织内、联系人手机号匹配的四类档案。
     * 手机号在返回前脱敏，防止业务匹配接口成为个人信息查询接口。
     */
    @Override
    public List<ArchiveCandidateRespVo> findCandidates(Long orgId, List<String> mobiles) {
        List<String> normalizedMobiles = mobiles.stream().map(this::normalizeMobile)
                .filter(item -> !item.isBlank()).distinct().toList();
        if (normalizedMobiles.isEmpty()) {
            return List.of();
        }
        return crmWecomArchiveMapper.selectCandidates(null, orgId, normalizedMobiles, new PermissionParamVo()).stream()
                .map(this::toCandidate).toList();
    }

    @Override
    public List<ArchiveCandidateRespVo> findCandidatesForMatching(
            Long tenantId, Long orgId, List<String> mobiles) {
        List<String> normalizedMobiles = mobiles.stream().map(this::normalizeMobile)
                .filter(item -> !item.isBlank()).distinct().toList();
        if (normalizedMobiles.isEmpty()) {
            return List.of();
        }
        return crmWecomArchiveMapper.selectCandidatesWithoutDataScope(
                        tenantId, orgId, normalizedMobiles, null)
                .stream().map(this::toCandidate).toList();
    }

    @Override
    public ArchiveContactSnapshot getArchiveContact(
            Long tenantId, Long orgId, String archiveTypeValue,
            Long archiveId, Long archiveContactId) {
        return requireArchiveContact(
                tenantId, orgId, archiveTypeValue, archiveId, archiveContactId);
    }

    @Override
    public ArchiveContactSnapshot getArchiveContactForSync(
            Long tenantId, Long orgId, String moduleName, Long archiveContactId) {
        if (tenantId == null || orgId == null || archiveContactId == null) {
            return null;
        }
        WecomConstants.ArchiveType archiveType;
        try {
            archiveType = WecomConstants.ArchiveType.fromModuleName(moduleName);
        } catch (ServiceException exception) {
            return null;
        }
        SysContact contact = sysContactService.getById(archiveContactId);
        if (contact == null || !tenantId.equals(contact.getTenantId())
                || !orgId.equals(contact.getOrgId())
                || !archiveType.getModuleName().equals(contact.getModuleName())
                || !Integer.valueOf(0).equals(contact.getDeleteFlag())
                || !Integer.valueOf(0).equals(contact.getContactStatus())) {
            return null;
        }
        List<ContactTypeFiledValue> phoneFields = listPhoneFields(tenantId, archiveContactId);
        if (phoneFields.size() > 1) {
            throw new ServiceException(WecomErrorCode.ARCHIVE_CONTACT_PHONE_CONFLICT);
        }
        ArchiveContactSnapshot result = new ArchiveContactSnapshot();
        result.setArchiveType(archiveType.getValue());
        result.setArchiveId(contact.getModuleId());
        result.setArchiveContactId(contact.getContactId());
        result.setArchiveContactName(contact.getContactName());
        result.setPhone(phoneFields.isEmpty() ? null : phoneFields.get(0).getValue());
        return populateArchiveIdentityForSync(result, archiveType, tenantId, orgId)
                ? result : null;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ArchiveContactPhoneUpdateResult updateArchiveContactPhone(
            Long tenantId, Long orgId, String archiveTypeValue,
            Long archiveId, Long archiveContactId, String phone) {
        ArchiveContactSnapshot contact = requireArchiveContact(tenantId, orgId, archiveTypeValue, archiveId, archiveContactId);
        String normalizedPhone = normalizeMobile(phone);
        if (normalizedPhone.isBlank()) {
            throw new ServiceException(WecomErrorCode.EXTERNAL_CUSTOMER_MOBILE1_REQUIRED);
        }

        List<ContactTypeFiledValue> phoneFields = listPhoneFields(tenantId, contact.getArchiveContactId());
        if (phoneFields.size() > 1) {
            throw new ServiceException(WecomErrorCode.ARCHIVE_CONTACT_PHONE_CONFLICT);
        }
        String previousPhone = phoneFields.isEmpty() ? null : phoneFields.get(0).getValue();
        if (normalizedPhone.equals(normalizeMobile(previousPhone))) {
            return new ArchiveContactPhoneUpdateResult(contact, previousPhone, false);
        }

        if (phoneFields.isEmpty()) {
            MAuxiliary auxiliary = sysAuxiliaryService.getContactAuxMap().get(ContactTypeCodeConstants.PHONE);
            if (auxiliary == null) {
                throw new ServiceException(WecomErrorCode.ARCHIVE_CONTACT_PHONE_AUXILIARY_MISSING);
            }
            ContactTypeFiledValue phoneField = new ContactTypeFiledValue();
            phoneField.setId(IdWorker.getId());
            phoneField.setContactId(contact.getArchiveContactId());
            phoneField.setModuleName(WecomConstants.ArchiveType.fromValue(archiveTypeValue).getModuleName());
            phoneField.setAuxId(auxiliary.getId());
            phoneField.setAuxName(auxiliary.getCnName());
            phoneField.setContactTypeCode(ContactTypeCodeConstants.PHONE);
            phoneField.setValue(phone);
            phoneField.setCleanValue(normalizedPhone);
            phoneField.setOrgId(orgId);
            phoneField.setTenantId(tenantId);
            if (!contactTypeFiledValueService.save(phoneField)) {
                throw new ServiceException(WecomErrorCode.ARCHIVE_CONTACT_PHONE_UPDATE_FAILED);
            }
        } else {
            ContactTypeFiledValue phoneField = phoneFields.get(0);
            phoneField.setValue(phone);
            phoneField.setCleanValue(normalizedPhone);
            if (!contactTypeFiledValueService.updateById(phoneField)) {
                throw new ServiceException(WecomErrorCode.ARCHIVE_CONTACT_PHONE_UPDATE_FAILED);
            }
        }
        contact.setPhone(phone);
        return new ArchiveContactPhoneUpdateResult(contact, previousPhone, true);
    }

    @Override
    public long countArchiveContacts(Long tenantId, Long orgId,
                                     String archiveTypeValue, Long archiveId) {
        WecomConstants.ArchiveType archiveType = requireArchiveAccess(tenantId, orgId, archiveTypeValue, archiveId);
        return crmWecomArchiveMapper.countArchiveContacts(
                tenantId, orgId, archiveType.getModuleName(), archiveId);
    }

    @Override
    public Page<ExternalCustomerArchiveContactRespVo> pageArchiveContacts(
            Long tenantId, Long orgId, Long orgBindId, Long externalCustomerId,
            String archiveTypeValue, Long archiveId, String keyword,
            Integer pageNum, Integer pageSize) {
        WecomConstants.ArchiveType archiveType =
                requireArchiveAccess(tenantId, orgId, archiveTypeValue, archiveId);
        Page<ExternalCustomerArchiveContactRespVo> page =
                new Page<>(pageNum, pageSize);
        return crmWecomArchiveMapper.selectArchiveContacts(
                page, tenantId, orgId, orgBindId, externalCustomerId,
                archiveType.getValue(), archiveType.getModuleName(), archiveId, keyword);
    }

    @Override
    public WecomAssociatedCustomerArchiveRespVo buildAssociatedCustomerArchive(
            Long tenantId, Long orgId,
            List<ExternalCustomerRelationRespVo> relations) {
        WecomAssociatedCustomerArchiveRespVo result =
                new WecomAssociatedCustomerArchiveRespVo();
        Map<Long, ExternalCustomerRelationRespVo> relationByArchiveId =
                deduplicateRelations(relations);
        if (relationByArchiveId.isEmpty()) {
            return result;
        }

        List<Long> archiveIds = new ArrayList<>(relationByArchiveId.keySet());
        CrmCustomerBaseDynamicDataPageSelVo req = new CrmCustomerBaseDynamicDataPageSelVo();
        req.setCustomerIds(archiveIds);
        req.setOrgId(orgId);
        req.setCustomerStatus(CustomerStatusEnum.NORMAL.getValue());
        req.setRecycleType(RecycleTypeEnum.NORMAL.getType());
        req.setPageNum(1);
        req.setPageSize(Math.max(archiveIds.size(), 1));
        req.setIgnorePermission(true);
        Page<CrmCustomerListVo> archivePage;
        boolean esEnabled = dictTypeService.selectEsEnabledDictData();
//        boolean esEnabled = false;
        if (esEnabled) {
            archivePage = crmPrivateEsService.pageCustomerFromEs(req);
        } else {
            archivePage = crmCustomerBaseService.getBaseMapper().dynamicDataPage(
                    new Page<>(req.getPageNum(), req.getPageSize()), req);
        }
        List<CrmCustomerListVo> archives = new ArrayList<>(archivePage.getRecords());

        CrmOpenPoolQueryReqVo openPoolReq = new CrmOpenPoolQueryReqVo();
        openPoolReq.setCustomerIds(archiveIds);
        openPoolReq.setOrgId(orgId);
        openPoolReq.setPageNum(1);
        openPoolReq.setIgnorePermission(true);
        openPoolReq.setPageSize(Math.max(archiveIds.size(), 1));
        openPoolService.setRange(openPoolReq);
        Page<CrmOpenPoolPageVo> openPoolPage = esEnabled
                ? crmOpenEsService.pageCustomerFromEs(openPoolReq,
                new Page<>(openPoolReq.getPageNum(), openPoolReq.getPageSize()))
                : openPoolService.getBaseMapper().selectOpenPoolList(openPoolReq,
                new Page<>(openPoolReq.getPageNum(), openPoolReq.getPageSize()));
        for (CrmOpenPoolPageVo openPoolCustomer : openPoolPage.getRecords()) {
            CrmCustomerListVo customer = new CrmCustomerListVo();
            BeanUtils.copyProperties(openPoolCustomer, customer);
            customer.setCustomerStatus(CustomerStatusEnum.PUBLIC.getValue());
            customer.setReleaseDate(openPoolCustomer.getReleaseTime());
            archives.add(customer);
        }
        crmCustomerBaseService.setDetail(archives);
        Map<Long, CrmCustomerListVo> archiveById = archives.stream()
                .collect(Collectors.toMap(CrmCustomerListVo::getCustomerId, item -> item, (left, right) -> left, LinkedHashMap::new));
        Map<Long, List<CrmChargeUserVo>> ownersByArchiveId =
                crmChargeUserService.getCrmChargeUserByCustomIds(archiveIds).stream()
                        .collect(Collectors.groupingBy(
                                CrmChargeUserVo::getCustomerId,
                                LinkedHashMap::new, Collectors.toList()));

        ExternalCustomerRelationRespVo primaryRelation = findPrimaryRelation(relationByArchiveId.values());
        if (primaryRelation != null) {
            CrmCustomerListVo primaryArchive = archiveById.get(primaryRelation.getArchiveId());
            if (primaryArchive != null) {
                result.setPrimaryAssociatedCustomerInfo(toPrimaryCustomer(primaryArchive, ownersByArchiveId.getOrDefault(primaryArchive.getCustomerId(), List.of())));
                result.setPrimaryAssociatedCustomerContactCount(Math.toIntExact(
                        crmWecomArchiveMapper.countArchiveContacts(
                                tenantId, orgId,
                                WecomConstants.ArchiveType.CUSTOMER.getModuleName(),
                                primaryArchive.getCustomerId())));
            }
        }

        Long primaryArchiveId = primaryRelation == null ? null : primaryRelation.getArchiveId();
        result.setGeneralAssociatedCustomerInfos(relationByArchiveId.values().stream()
                .filter(item -> !Objects.equals(primaryArchiveId, item.getArchiveId()))
                .map(item -> toGeneralCustomerArchive(
                        archiveById.get(item.getArchiveId()),
                        ownersByArchiveId.getOrDefault(item.getArchiveId(), List.of())))
                .filter(Objects::nonNull)
                .toList());
        return result;
    }

    @Override
    public WecomAssociatedOtherArchiveRespVo buildAssociatedOtherArchive(
            Long tenantId, Long orgId, String archiveTypeValue,
            List<ExternalCustomerRelationRespVo> relations) {
        WecomConstants.ArchiveType archiveType =
                WecomConstants.ArchiveType.fromValue(archiveTypeValue);
        if (WecomConstants.ArchiveType.CUSTOMER.equals(archiveType)) {
            throw new ServiceException(WecomErrorCode.ARCHIVE_TYPE_UNSUPPORTED);
        }
        WecomAssociatedOtherArchiveRespVo result =
                new WecomAssociatedOtherArchiveRespVo();
        result.setArchiveType(toBillType(archiveType).getValue());

        Map<Long, ExternalCustomerRelationRespVo> relationByArchiveId =
                deduplicateRelations(relations);
        if (relationByArchiveId.isEmpty()) {
            return result;
        }
        List<Long> archiveIds = new ArrayList<>(relationByArchiveId.keySet());
        Map<Long, WecomPrimaryAssociatedOtherArchiveRespVo> archiveById =
                loadOtherArchives(orgId, archiveType, archiveIds);
        Map<Long, BpJointNameExtRespVo> joinedInfo =
                bpCommonService.joinedCategoryNameAndChargeUserName(archiveIds);
        archiveById.forEach((archiveId, archive) -> {
            BpJointNameExtRespVo info = joinedInfo.get(archiveId);
            if (info != null) {
                archive.setCategory(info.getCategoryNames());
                archive.setManagerNameStr(info.getChargeUserNames());
            }
        });

        ExternalCustomerRelationRespVo primaryRelation =
                findPrimaryRelation(relationByArchiveId.values());
        if (primaryRelation != null) {
            WecomPrimaryAssociatedOtherArchiveRespVo primaryArchive =
                    archiveById.get(primaryRelation.getArchiveId());
            if (primaryArchive != null) {
                result.setPrimaryAssociatedSupplierInfo(primaryArchive);
                result.setPrimaryAssociatedContactCount(Math.toIntExact(
                        crmWecomArchiveMapper.countArchiveContacts(
                                tenantId, orgId, archiveType.getModuleName(),
                                primaryArchive.getId())));
            }
        }

        Long primaryArchiveId = primaryRelation == null
                ? null : primaryRelation.getArchiveId();
        result.setGeneralAssociatedArchiveInfos(relationByArchiveId.values().stream()
                .filter(item -> !Objects.equals(primaryArchiveId, item.getArchiveId()))
                .map(item -> toGeneralOtherArchive(
                        archiveById.get(item.getArchiveId()),
                        toBillType(archiveType).getDesc()))
                .filter(Objects::nonNull)
                .toList());
        return result;
    }

    @Override
    public Page<WecomCustomerArchivePageRespVo> pageCustomerArchives(
            Long tenantId, Long orgId,
            ExternalCustomerArchivePageReqVo req) {
        if (req.getDeptIds() == null || req.getDeptIds().isEmpty()) {
            req.setDeptIds(openPoolService.getAllDeptIds());
        }
        Page<WecomCustomerArchivePageRespVo> source =
                crmWecomArchiveMapper.selectCustomerArchivePage(
                        new Page<>(req.getPageNum(), req.getPageSize()),
                        tenantId, orgId, req);
        enrichCustomerArchivePage(source.getRecords(), orgId);
        Page<WecomCustomerArchivePageRespVo> result =
                new Page<>(source.getCurrent(), source.getSize(), source.getTotal());
        result.setRecords(source.getRecords());
        return result;
    }

    @Override
    public Page<WecomOtherArchivePageRespVo> pageOtherArchives(
            Long tenantId, Long orgId, String archiveTypeValue,
            ExternalCustomerArchivePageReqVo req) {
        WecomConstants.ArchiveType archiveType =
                WecomConstants.ArchiveType.fromValue(archiveTypeValue);
        if (WecomConstants.ArchiveType.CUSTOMER.equals(archiveType)) {
            throw new ServiceException(WecomErrorCode.ARCHIVE_TYPE_UNSUPPORTED);
        }
        Page<WecomOtherArchivePageRespVo> result = switch (archiveType) {
            case SUPPLIER -> pageOtherArchive(
                    crmWecomArchiveMapper.selectSupplierArchivePage(
                            new Page<>(req.getPageNum(), req.getPageSize()),
                            tenantId, orgId, req));
            case CARRIER -> pageOtherArchive(
                    crmWecomArchiveMapper.selectCarrierArchivePage(
                            new Page<>(req.getPageNum(), req.getPageSize()),
                            tenantId, orgId, req));
            case PROVIDER -> pageOtherArchive(
                    crmWecomArchiveMapper.selectProviderArchivePage(
                            new Page<>(req.getPageNum(), req.getPageSize()),
                            tenantId, orgId, req));
            default -> throw new ServiceException(WecomErrorCode.ARCHIVE_TYPE_UNSUPPORTED);
        };
        return result;
    }

    @Override
    public List<ResignationManagedArchiveRespVo> listManagedCustomerArchives(
            Long tenantId, Long orgId, List<Long> archiveIds,
            Long departedSysUserId) {
        if (archiveIds == null || archiveIds.isEmpty()) {
            return List.of();
        }
        CrmCustomerBaseDynamicDataPageSelVo req = new CrmCustomerBaseDynamicDataPageSelVo();
        req.setCustomerIds(archiveIds.stream().distinct().toList());
        req.setOrgId(orgId);
        req.setCustomerStatus(CustomerStatusEnum.NORMAL.getValue());
        req.setRecycleType(RecycleTypeEnum.NORMAL.getType());
        Page<CrmCustomerListVo> page = crmCustomerBaseService.getBaseMapper()
                .dynamicDataPage(new Page<>(1, archiveIds.size()), req);
        List<CrmCustomerListVo> customers = page.getRecords();
        if (customers == null || customers.isEmpty()) {
            return List.of();
        }
        Map<Long, List<CrmChargeUserVo>> ownersByCustomer =
                crmChargeUserService.getCrmChargeUserByCustomIds(archiveIds).stream()
                        .collect(Collectors.groupingBy(CrmChargeUserVo::getCustomerId,
                                LinkedHashMap::new, Collectors.toList()));
        return customers.stream().map(customer -> {
            List<CrmChargeUserVo> owners = ownersByCustomer.getOrDefault(
                    customer.getCustomerId(), List.of());
            ResignationManagedArchiveRespVo result = new ResignationManagedArchiveRespVo();
            result.setCustomerId(customer.getCustomerId());
            result.setCustomerCode(customer.getCustomerCode());
            result.setCustomerName(customer.getCustomerName());
            result.setCustomerShortName(customer.getCustomerShortName());
            result.setCustomerStatus(customer.getCustomerStatus());
            result.setChargeUserIds(owners.stream().map(CrmChargeUserVo::getUserId)
                    .filter(Objects::nonNull).distinct().toList());
            result.setChargeUserNames(owners.stream().map(CrmChargeUserVo::getRealName)
                    .filter(Objects::nonNull).distinct().toList());
            result.setDepartedUserIsOwner(owners.stream().anyMatch(owner ->
                    Objects.equals(departedSysUserId, owner.getUserId())));
            return result;
        }).toList();
    }

    @Override
    public Page<WecomArchiveActiveContactRespVo> pageArchiveActiveContacts(
            Long tenantId, Long orgId, Long orgBindId,
            Long externalCustomerId, String archiveType,
            WecomArchiveActiveContactReqVo req) {
        return crmWecomArchiveMapper.selectArchiveActiveContactPage(
                new Page<>(req.getPageNum(), req.getPageSize()),
                tenantId, orgId, orgBindId, externalCustomerId,
                archiveType, req);
    }

    @Override
    public Page<SysUser> pageCustomerArchiveUserFunnel(
            Long tenantId, Long orgId,
            WecomCustomerArchiveFunnelReqVo req) {
        prepareCustomerFunnel(req);
        return crmCommonService.getPageUserResult(
                req, crmWecomArchiveMapper.selectCustomerArchiveFunnelUserIds(
                        tenantId, orgId, req));
    }

    @Override
    public Page<SysDept> pageCustomerArchiveDeptFunnel(
            Long tenantId, Long orgId,
            WecomCustomerArchiveFunnelReqVo req) {
        prepareCustomerFunnel(req);
        return crmCommonService.getPageDeptDeptIdResult(
                req, crmWecomArchiveMapper.selectCustomerArchiveFunnelDeptIds(
                        tenantId, orgId, req));
    }

    @Override
    public Page<SysUser> pageOtherArchiveChangeUserFunnel(
            Long tenantId, Long orgId, String archiveTypeValue,
            WecomBpArchiveFunnelReqVo req) {
        WecomConstants.ArchiveType archiveType =
                WecomConstants.ArchiveType.fromValue(archiveTypeValue);
        Page<SysUser> page = new Page<>(req.getPageNum(), req.getPageSize());
        return switch (archiveType) {
            case SUPPLIER -> crmWecomArchiveMapper
                    .selectSupplierArchiveChangeUserFunnel(
                            page, tenantId, orgId, req);
            case CARRIER -> crmWecomArchiveMapper
                    .selectCarrierArchiveChangeUserFunnel(
                            page, tenantId, orgId, req);
            case PROVIDER -> crmWecomArchiveMapper
                    .selectProviderArchiveChangeUserFunnel(
                            page, tenantId, orgId, req);
            default -> throw new ServiceException(WecomErrorCode.ARCHIVE_TYPE_UNSUPPORTED);
        };
    }

    @Override
    public Page<WecomArchiveCategoryRespVo> pageOtherArchiveCategoryFunnel(
            Long tenantId, Long orgId, String archiveTypeValue,
            WecomBpArchiveFunnelReqVo req) {
        WecomConstants.ArchiveType archiveType =
                WecomConstants.ArchiveType.fromValue(archiveTypeValue);
        Page<WecomArchiveCategoryRespVo> page =
                new Page<>(req.getPageNum(), req.getPageSize());
        return switch (archiveType) {
            case SUPPLIER -> crmWecomArchiveMapper
                    .selectSupplierArchiveCategoryFunnel(
                            page, tenantId, orgId, req);
            case CARRIER -> crmWecomArchiveMapper
                    .selectCarrierArchiveCategoryFunnel(
                            page, tenantId, orgId, req);
            case PROVIDER -> crmWecomArchiveMapper
                    .selectProviderArchiveCategoryFunnel(
                            page, tenantId, orgId, req);
            default -> throw new ServiceException(WecomErrorCode.ARCHIVE_TYPE_UNSUPPORTED);
        };
    }

    private void prepareCustomerFunnel(
            WecomCustomerArchiveFunnelReqVo req) {
        req.setOpenPoolAuthDeptIds(openPoolService.getAllDeptIds());
        if (req.getDeptIds() == null || req.getDeptIds().isEmpty()) {
            req.setDeptIds(req.getOpenPoolAuthDeptIds());
        }
    }

    private Page<WecomOtherArchivePageRespVo> pageOtherArchive(
            Page<WecomOtherArchivePageRespVo> page) {
        List<Long> archiveIds = page.getRecords().stream()
                .map(WecomOtherArchivePageRespVo::getId)
                .toList();
        if (archiveIds.isEmpty()) {
            return page;
        }
        Map<Long, BpJointNameExtRespVo> joinedInfo =
                bpCommonService.joinedCategoryNameAndChargeUserName(archiveIds);
        for (WecomOtherArchivePageRespVo record : page.getRecords()) {
            BpJointNameExtRespVo info = joinedInfo.get(record.getId());
            if (info != null) {
                record.setCategoryNameStr(info.getCategoryNames());
                record.setChargeUserNameStr(info.getChargeUserNames());
            }
        }
        return page;
    }

    private WecomArchiveOwnerRespVo toArchiveOwner(CrmChargeUserVo source) {
        WecomArchiveOwnerRespVo result = new WecomArchiveOwnerRespVo();
        BeanUtils.copyProperties(source, result);
        return result;
    }

    private void enrichCustomerArchivePage(
            List<WecomCustomerArchivePageRespVo> records,
            Long orgId) {
        if (records.isEmpty()) {
            return;
        }
        List<Long> customerIds = records.stream()
                .map(WecomCustomerArchivePageRespVo::getCustomerId)
                .toList();
        Map<Long, List<CrmChargeUserVo>> ownersByCustomer =
                crmChargeUserService.getCrmChargeUserByCustomIds(customerIds).stream()
                        .collect(Collectors.groupingBy(CrmChargeUserVo::getCustomerId));
        records.forEach(record -> record.setChargeUsers(
                ownersByCustomer.getOrDefault(record.getCustomerId(), List.of()).stream()
                        .map(this::toArchiveOwner).toList()));

        Map<Long, CrmCustomerDetail> details =
                crmCustomerDetailService.getCountryNameByCustomerIds(customerIds);
        records.forEach(record -> {
            CrmCustomerDetail detail = details.get(record.getCustomerId());
            if (detail != null) {
                record.setCountryName(detail.getLangCountryName(
                        com.huake.erp.common.config.i18n.UserLocaleContextHolder
                                .getLocale().getLanguage()));
            }
        });

        Set<Long> ownerIds = records.stream()
                .flatMap(record -> ownersByCustomer
                        .getOrDefault(record.getCustomerId(), List.of()).stream())
                .map(CrmChargeUserVo::getUserId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, List<SysDept>> userDeptMap = ownerIds.isEmpty()
                ? Map.of()
                : sysDeptService.getUserDeptByUserIds(orgId, ownerIds).stream()
                .collect(Collectors.toMap(SysUserDeptRespVo::getUserId,
                        SysUserDeptRespVo::getDepts, (left, right) -> left));
        List<Long> publicCustomerIds = records.stream()
                .filter(item -> CustomerStatusEnum.PUBLIC.getValue()
                        .equals(item.getCustomerStatus()))
                .map(WecomCustomerArchivePageRespVo::getCustomerId)
                .toList();
        Map<Long, String> publicDeptMap = publicCustomerIds.isEmpty()
                ? Map.of()
                : crmOpenPoolDeptRelationService
                .getOpenPoolDeptsByCustomerIds(publicCustomerIds).stream()
                .collect(Collectors.groupingBy(
                        CrmOpenPoolDeptRelationVo::getCustomerId,
                        Collectors.mapping(
                                CrmOpenPoolDeptRelationVo::getDeptName,
                                Collectors.joining(","))));
        for (WecomCustomerArchivePageRespVo record : records) {
            if (CustomerStatusEnum.PUBLIC.getValue().equals(record.getCustomerStatus())) {
                record.setTeamName(publicDeptMap.get(record.getCustomerId()));
            } else {
                record.setTeamName(ownersByCustomer
                        .getOrDefault(record.getCustomerId(), List.of()).stream()
                        .map(CrmChargeUserVo::getUserId)
                        .map(userDeptMap::get)
                        .filter(Objects::nonNull)
                        .flatMap(List::stream)
                        .map(SysDept::getDeptName)
                        .filter(Objects::nonNull)
                        .distinct()
                        .collect(Collectors.joining(",")));
            }
        }
    }

    private WecomPrimaryAssociatedCustomerRespVo toPrimaryCustomer(CrmCustomerListVo archive, List<CrmChargeUserVo> owners) {
        WecomPrimaryAssociatedCustomerRespVo result =
                new WecomPrimaryAssociatedCustomerRespVo();
        result.setCustomerId(archive.getCustomerId());
        result.setCustomerName(archive.getCustomerName());
        result.setCustomerLocation(archive.getCustomerStatus());
        result.setDealStatus(archive.getDealStatus());
        result.setCustomerCode(archive.getCustomerCode());
        result.setCustomerShortName(archive.getCustomerShortName());
        result.setManagerNameStr(ownerNames(owners));
        result.setDepartment(customerDepartment(archive, owners));
        result.setCountryCnName(archive.getCountryName());
        return result;
    }

    private WecomGeneralAssociatedArchiveRespVo toGeneralCustomerArchive(
            CrmCustomerListVo archive, List<CrmChargeUserVo> owners) {
        if (archive == null) {
            return null;
        }
        WecomGeneralAssociatedArchiveRespVo result =
                new WecomGeneralAssociatedArchiveRespVo();
        result.setArchiveId(archive.getCustomerId());
        result.setArchiveType(BizSourceBillTypeEnum.CUSTOMER.getDesc());
        result.setArchivedName(archive.getCustomerName());
        result.setArchivedCode(archive.getCustomerCode());
        result.setArchivedShortName(archive.getCustomerShortName());
        result.setManagerNameStr(ownerNames(owners));
        return result;
    }

    private String customerDepartment(CrmCustomerListVo archive,
                                      List<CrmChargeUserVo> owners) {
        if (CustomerStatusEnum.NORMAL.getValue().equals(
                archive.getCustomerStatus())) {
            Set<Long> userIds = owners.stream()
                    .map(CrmChargeUserVo::getUserId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toSet());
            return sysUserDeptService.getDeptByUserIds(userIds).stream()
                    .map(SysDept::getDeptName)
                    .filter(Objects::nonNull)
                    .distinct()
                    .collect(Collectors.joining(","));
        }
        if (CustomerStatusEnum.PUBLIC.getValue().equals(
                archive.getCustomerStatus())) {
            return crmOpenPoolDeptRelationService
                    .getOpenPoolDeptsByCustomerIds(List.of(archive.getCustomerId()))
                    .stream()
                    .map(CrmOpenPoolDeptRelationVo::getDeptName)
                    .filter(Objects::nonNull)
                    .distinct()
                    .collect(Collectors.joining(","));
        }
        return null;
    }

    private Map<Long, WecomPrimaryAssociatedOtherArchiveRespVo> loadOtherArchives(
            Long orgId, WecomConstants.ArchiveType archiveType,
            List<Long> archiveIds) {
        return switch (archiveType) {
            case SUPPLIER -> loadSuppliers(orgId, archiveIds);
            case CARRIER -> loadCarriers(orgId, archiveIds);
            case PROVIDER -> loadProviders(orgId, archiveIds);
            default -> Map.of();
        };
    }

    private Map<Long, WecomPrimaryAssociatedOtherArchiveRespVo> loadSuppliers(
            Long orgId, List<Long> archiveIds) {
        BpSupplierArchivesReqVo req = new BpSupplierArchivesReqVo();
        req.setSupplierIds(archiveIds);
        req.setOrgId(orgId);
        req.setStatus(BpStatusTypeEnum.ENABLE.getVal());
        return supplierArchivesBaseMapper.findList(req).stream()
                .collect(Collectors.toMap(
                        BpSupplierArchivesListPageVo::getSupplierId,
                        item -> toOtherArchive(
                                item.getSupplierId(), item.getSupplierName(),
                                item.getSupplierCode(), item.getSupplierShortName(),
                                item.getSupplierLevel()),
                        (left, right) -> left, LinkedHashMap::new));
    }

    private Map<Long, WecomPrimaryAssociatedOtherArchiveRespVo> loadCarriers(
            Long orgId, List<Long> archiveIds) {
        BpCarrierArchivesReqVo req = new BpCarrierArchivesReqVo();
        req.setCarrierIds(archiveIds);
        req.setOrgId(orgId);
        req.setStatus(BpStatusTypeEnum.ENABLE.getVal());
        return carrierArchivesBaseMapper.findList(req).stream()
                .collect(Collectors.toMap(
                        BpCarrierArchivesListPageVo::getCarrierId,
                        item -> toOtherArchive(
                                item.getCarrierId(), item.getCarrierName(),
                                item.getCarrierCode(), item.getCarrierShortName(),
                                item.getCarrierLevel()),
                        (left, right) -> left, LinkedHashMap::new));
    }

    private Map<Long, WecomPrimaryAssociatedOtherArchiveRespVo> loadProviders(
            Long orgId, List<Long> archiveIds) {
        BpDealingsArchivesReqVo req = new BpDealingsArchivesReqVo();
        req.setDealingsIds(archiveIds);
        req.setOrgId(orgId);
        req.setStatus(BpStatusTypeEnum.ENABLE.getVal());
        Map<Long, BpDealingsArchivesBase> entityById =
                dealingsArchivesBaseMapper.selectBatchIds(archiveIds).stream()
                        .collect(Collectors.toMap(
                                BpDealingsArchivesBase::getDealingsId,
                                item -> item, (left, right) -> left));
        return dealingsArchivesBaseMapper.findList(req).stream()
                .collect(Collectors.toMap(
                        BpDealingsArchivesListPageVo::getDealingsId,
                        item -> {
                            BpDealingsArchivesBase entity =
                                    entityById.get(item.getDealingsId());
                            return toOtherArchive(
                                    item.getDealingsId(), item.getDealingsName(),
                                    item.getDealingsCode(),
                                    entity == null ? null : entity.getDealingsShortName(),
                                    item.getDealingsLevel());
                        },
                        (left, right) -> left, LinkedHashMap::new));
    }

    private WecomPrimaryAssociatedOtherArchiveRespVo toOtherArchive(
            Long id, String name, String code, String shortName, Integer level) {
        WecomPrimaryAssociatedOtherArchiveRespVo result =
                new WecomPrimaryAssociatedOtherArchiveRespVo();
        result.setId(id);
        result.setName(name);
        result.setCode(code);
        result.setShortName(shortName);
        result.setLevel(level);
        return result;
    }

    private WecomGeneralAssociatedArchiveRespVo toGeneralOtherArchive(
            WecomPrimaryAssociatedOtherArchiveRespVo archive, String archiveType) {
        if (archive == null) {
            return null;
        }
        WecomGeneralAssociatedArchiveRespVo result =
                new WecomGeneralAssociatedArchiveRespVo();
        result.setArchiveId(archive.getId());
        result.setArchiveType(archiveType);
        result.setArchivedName(archive.getName());
        result.setArchivedCode(archive.getCode());
        result.setArchivedShortName(archive.getShortName());
        result.setManagerNameStr(archive.getManagerNameStr());
        return result;
    }

    private Map<Long, ExternalCustomerRelationRespVo> deduplicateRelations(
            List<ExternalCustomerRelationRespVo> relations) {
        findPrimaryRelation(relations);
        Map<Long, ExternalCustomerRelationRespVo> result = new LinkedHashMap<>();
        for (ExternalCustomerRelationRespVo relation : relations) {
            if (relation.getArchiveId() == null) {
                continue;
            }
            ExternalCustomerRelationRespVo current =
                    result.get(relation.getArchiveId());
            if (current == null || Integer.valueOf(1).equals(
                    relation.getPrimaryStatus())) {
                result.put(relation.getArchiveId(), relation);
            }
        }
        return result;
    }

    private ExternalCustomerRelationRespVo findPrimaryRelation(
            Iterable<ExternalCustomerRelationRespVo> relations) {
        ExternalCustomerRelationRespVo primary = null;
        for (ExternalCustomerRelationRespVo relation : relations) {
            if (!Integer.valueOf(1).equals(relation.getPrimaryStatus())) {
                continue;
            }
            if (primary != null
                    && !Objects.equals(primary.getArchiveId(), relation.getArchiveId())) {
                throw new ServiceException(
                        WecomErrorCode.ARCHIVE_PRIMARY_RELATION_CONFLICT);
            }
            primary = relation;
        }
        return primary;
    }

    private BizSourceBillTypeEnum toBillType(
            WecomConstants.ArchiveType archiveType) {
        return switch (archiveType) {
            case CUSTOMER -> BizSourceBillTypeEnum.CUSTOMER;
            case SUPPLIER -> BizSourceBillTypeEnum.SUPPLIER;
            case CARRIER -> BizSourceBillTypeEnum.CARRIER;
            case PROVIDER -> BizSourceBillTypeEnum.CORRESPONDENT;
        };
    }

    /**
     * 校验主关联档案仍有效，并复用四类档案已有的数据权限规则。
     */
    private WecomConstants.ArchiveType requireArchiveAccess(
            Long tenantId, Long orgId, String archiveTypeValue, Long archiveId) {
        SecurityUserInfo currentUser = SecurityUtil.getUser();
        if (currentUser == null || !tenantId.equals(currentUser.getTenantId())
                || !orgId.equals(currentUser.getOrgId())) {
            throw new ServiceException(WecomErrorCode.PERMISSION_DENIED);
        }
        WecomConstants.ArchiveType archiveType =
                WecomConstants.ArchiveType.fromValue(archiveTypeValue);
        boolean permitted = switch (archiveType) {
            case CUSTOMER -> validateCustomerAccess(
                    tenantId, orgId, archiveId, currentUser.isOrgGeneralManager());
            case SUPPLIER -> validateSupplierAccess(
                    tenantId, orgId, archiveId, currentUser.isOrgGeneralManager());
            case CARRIER -> validateCarrierAccess(
                    tenantId, orgId, archiveId, currentUser.isOrgGeneralManager());
            case PROVIDER -> validateProviderAccess(
                    tenantId, orgId, archiveId, currentUser.isOrgGeneralManager());
        };
        if (!permitted) {
            throw new ServiceException(WecomErrorCode.PERMISSION_DENIED);
        }
        return archiveType;
    }

    private ArchiveContactSnapshot requireArchiveContact(
            Long tenantId, Long orgId, String archiveTypeValue,
            Long archiveId, Long archiveContactId) {
        WecomConstants.ArchiveType archiveType = requireArchiveAccess(
                tenantId, orgId, archiveTypeValue, archiveId);
        SysContact contact = sysContactService.getById(archiveContactId);
        if (contact == null
                || !archiveId.equals(contact.getModuleId())
                || !archiveType.getModuleName().equals(contact.getModuleName())
                || !tenantId.equals(contact.getTenantId())
                || !orgId.equals(contact.getOrgId())
                || !Integer.valueOf(0).equals(contact.getDeleteFlag())
                || !Integer.valueOf(0).equals(contact.getContactStatus())) {
            throw new ServiceException(WecomErrorCode.ARCHIVE_CONTACT_NOT_FOUND_OR_INVALID);
        }

        List<ContactTypeFiledValue> phoneFields = listPhoneFields(
                tenantId, archiveContactId);
        if (phoneFields.size() > 1) {
            throw new ServiceException(WecomErrorCode.ARCHIVE_CONTACT_PHONE_CONFLICT);
        }

        ArchiveContactSnapshot result = new ArchiveContactSnapshot();
        result.setArchiveType(archiveType.getValue());
        result.setArchiveId(archiveId);
        result.setArchiveContactId(archiveContactId);
        result.setArchiveContactName(contact.getContactName());
        result.setPhone(phoneFields.isEmpty()
                ? null : phoneFields.get(0).getValue());
        populateArchiveIdentity(result, archiveType, archiveId);
        return result;
    }

    private List<ContactTypeFiledValue> listPhoneFields(
            Long tenantId, Long archiveContactId) {
        return contactTypeFiledValueService.list(
                new LambdaQueryWrapper<ContactTypeFiledValue>()
                        .eq(ContactTypeFiledValue::getContactId,
                                archiveContactId)
                        .eq(ContactTypeFiledValue::getContactTypeCode,
                                ContactTypeCodeConstants.PHONE)
                        .eq(ContactTypeFiledValue::getTenantId, tenantId)
                        .orderByAsc(ContactTypeFiledValue::getId));
    }

    private void populateArchiveIdentity(
            ArchiveContactSnapshot result,
            WecomConstants.ArchiveType archiveType, Long archiveId) {
        switch (archiveType) {
            case CUSTOMER -> {
                CrmCustomerBase archive = crmCustomerBaseService.getById(archiveId);
                result.setArchiveCode(archive.getCustomerCode());
                result.setArchiveName(archive.getCustomerName());
            }
            case SUPPLIER -> {
                BpSupplierArchivesBase archive =
                        supplierArchivesBaseMapper.selectById(archiveId);
                result.setArchiveCode(archive.getSupplierCode());
                result.setArchiveName(archive.getSupplierName());
            }
            case CARRIER -> {
                BpCarrierArchivesBase archive =
                        carrierArchivesBaseMapper.selectById(archiveId);
                result.setArchiveCode(archive.getCarrierCode());
                result.setArchiveName(archive.getCarrierName());
            }
            case PROVIDER -> {
                BpDealingsArchivesBase archive =
                        dealingsArchivesBaseMapper.selectById(archiveId);
                result.setArchiveCode(archive.getDealingsCode());
                result.setArchiveName(archive.getDealingsName());
            }
            default -> throw new ServiceException(WecomErrorCode.ARCHIVE_TYPE_UNSUPPORTED);
        }
    }

    private boolean populateArchiveIdentityForSync(
            ArchiveContactSnapshot result, WecomConstants.ArchiveType archiveType,
            Long tenantId, Long orgId) {
        switch (archiveType) {
            case CUSTOMER -> {
                CrmCustomerBase archive = crmCustomerBaseService.getById(result.getArchiveId());
                if (archive == null || !tenantId.equals(archive.getTenantId())
                        || !orgId.equals(archive.getOrgId())
                        || archive.getRecycleType() != null
                        && !RecycleTypeEnum.NORMAL.getType().equals(archive.getRecycleType())) {
                    return false;
                }
                result.setArchiveCode(archive.getCustomerCode());
                result.setArchiveName(archive.getCustomerName());
                return true;
            }
            case SUPPLIER -> {
                BpSupplierArchivesBase archive = supplierArchivesBaseMapper.selectById(result.getArchiveId());
                if (!isActiveBpArchive(archive == null ? null : archive.getTenantId(),
                        archive == null ? null : archive.getOrgId(),
                        archive == null ? null : archive.getStatus(), tenantId, orgId)) {
                    return false;
                }
                result.setArchiveCode(archive.getSupplierCode());
                result.setArchiveName(archive.getSupplierName());
                return true;
            }
            case CARRIER -> {
                BpCarrierArchivesBase archive = carrierArchivesBaseMapper.selectById(result.getArchiveId());
                if (!isActiveBpArchive(archive == null ? null : archive.getTenantId(),
                        archive == null ? null : archive.getOrgId(),
                        archive == null ? null : archive.getStatus(), tenantId, orgId)) {
                    return false;
                }
                result.setArchiveCode(archive.getCarrierCode());
                result.setArchiveName(archive.getCarrierName());
                return true;
            }
            case PROVIDER -> {
                BpDealingsArchivesBase archive = dealingsArchivesBaseMapper.selectById(result.getArchiveId());
                if (!isActiveBpArchive(archive == null ? null : archive.getTenantId(),
                        archive == null ? null : archive.getOrgId(),
                        archive == null ? null : archive.getStatus(), tenantId, orgId)) {
                    return false;
                }
                result.setArchiveCode(archive.getDealingsCode());
                result.setArchiveName(archive.getDealingsName());
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    private boolean isActiveBpArchive(Long archiveTenantId, Long archiveOrgId,
                                      Integer archiveStatus, Long tenantId, Long orgId) {
        return tenantId.equals(archiveTenantId) && orgId.equals(archiveOrgId)
                && BpStatusTypeEnum.ENABLE.getVal().equals(archiveStatus);
    }

    private boolean validateCustomerAccess(Long tenantId, Long orgId,
                                           Long archiveId, boolean generalManager) {
        CrmCustomerBase customer = crmCustomerBaseService.getById(archiveId);
        if (customer == null || !tenantId.equals(customer.getTenantId())
                || !orgId.equals(customer.getOrgId())
                || customer.getRecycleType() != null
                && !RecycleTypeEnum.NORMAL.getType().equals(customer.getRecycleType())) {
            throw new ServiceException(WecomErrorCode.ARCHIVE_NOT_FOUND_OR_INVALID);
        }
        if (generalManager) {
            return true;
        }
        CrmCustomerBaseDynamicDataPageSelVo req =
                new CrmCustomerBaseDynamicDataPageSelVo();
        req.setCustomerIds(List.of(archiveId));
        Page<CrmCustomerListVo> result = crmCustomerBaseService.getBaseMapper()
                .dynamicDataPage(new Page<>(1, 1), req);
        return result != null && !result.getRecords().isEmpty();
    }

    private boolean validateSupplierAccess(Long tenantId, Long orgId,
                                           Long archiveId, boolean generalManager) {
        BpSupplierArchivesBase archive = supplierArchivesBaseMapper.selectById(archiveId);
        validateBpArchive(archive == null ? null : archive.getTenantId(),
                archive == null ? null : archive.getOrgId(),
                archive == null ? null : archive.getStatus(), tenantId, orgId);
        return generalManager || supplierArchivesBaseMapper.detailPermissionCheck(
                archiveId, orgId, new PermissionParamVo()) > 0;
    }

    private boolean validateCarrierAccess(Long tenantId, Long orgId,
                                          Long archiveId, boolean generalManager) {
        BpCarrierArchivesBase archive = carrierArchivesBaseMapper.selectById(archiveId);
        validateBpArchive(archive == null ? null : archive.getTenantId(),
                archive == null ? null : archive.getOrgId(),
                archive == null ? null : archive.getStatus(), tenantId, orgId);
        return generalManager || carrierArchivesBaseMapper.detailPermissionCheck(
                archiveId, orgId, new PermissionParamVo()) > 0;
    }

    private boolean validateProviderAccess(Long tenantId, Long orgId,
                                           Long archiveId, boolean generalManager) {
        BpDealingsArchivesBase archive = dealingsArchivesBaseMapper.selectById(archiveId);
        validateBpArchive(archive == null ? null : archive.getTenantId(),
                archive == null ? null : archive.getOrgId(),
                archive == null ? null : archive.getStatus(), tenantId, orgId);
        return generalManager || dealingsArchivesBaseMapper.detailPermissionCheck(
                archiveId, orgId, new PermissionParamVo()) > 0;
    }

    private void validateBpArchive(Long archiveTenantId, Long archiveOrgId,
                                   Integer archiveStatus, Long tenantId, Long orgId) {
        if (!tenantId.equals(archiveTenantId) || !orgId.equals(archiveOrgId)
                || !Integer.valueOf(0).equals(archiveStatus)) {
            throw new ServiceException(WecomErrorCode.ARCHIVE_NOT_FOUND_OR_INVALID);
        }
    }

    @Override
    public void validateOwnerAssignments(Long tenantId, Long orgId,
                                         List<OwnerAssignment> assignments,
                                         Long operatorUserId) {
        if (assignments == null || assignments.isEmpty()) {
            return;
        }
        SecurityUserInfo previousUser = HuakeSecurityContextHolder.getContext();
        SecurityUserInfo operationUser = buildOperationUser(tenantId, orgId, operatorUserId);
        try {
            SecurityUtil.setUser(operationUser);
            Map<Long, List<Long>> customerIdsByUser = assignments.stream()
                    .collect(Collectors.groupingBy(OwnerAssignment::getSysUserId,
                            LinkedHashMap::new, Collectors.mapping(
                                    OwnerAssignment::getArchiveId,
                                    Collectors.toList())));
            for (Map.Entry<Long, List<Long>> entry : customerIdsByUser.entrySet()) {
                Long sysUserId = entry.getKey();
                List<Long> customerIds = entry.getValue().stream().distinct().toList();
                SysUser newOwner = sysUserService.getById(sysUserId);
                if (newOwner == null || !orgId.equals(newOwner.getOrgId())
                        || !tenantId.equals(newOwner.getTenantId())
                        || (newOwner.getUserStatus() != null && newOwner.getUserStatus() != 0)
//                        || Boolean.FALSE.equals(newOwner.getJobStatus())
                ) {
                    throw new ServiceException(WecomErrorCode.RESIGNATION_TAKEOVER_USER_INVALID);
                }
                List<CrmCustomerBase> customers = crmCustomerBaseService.listByIds(customerIds);
                if (customers.size() != customerIds.size()
                        || customers.stream().anyMatch(customer ->
                        !orgId.equals(customer.getOrgId())
                                || !tenantId.equals(customer.getTenantId()))) {
                    throw new ServiceException(WecomErrorCode.ARCHIVE_NOT_FOUND_OR_INVALID);
                }
                BaseResult<Object> capacityResult = crmStorageCapacityService
                        .checkBatchCustomer(customerIds, List.of(sysUserId));
                if (capacityResult != null && !capacityResult.isSuccess()) {
                    throw new ServiceException(WecomErrorCode.RESIGNATION_CAPACITY_EXCEEDED);
                }
            }
        } finally {
            SecurityUtil.clearUser();
            if (previousUser != null) {
                SecurityUtil.setUser(previousUser);
            }
        }
    }

    /**
     * 批量校验离职交接后的分管人替换，最终集合为“当前分管人移除离职人后加入接替人”。
     */
    @Override
    public void validateOwnerReplacements(Long tenantId, Long orgId,
                                          List<OwnerReplacementAssignment> assignments,
                                          Long operatorUserId) {
        if (assignments == null || assignments.isEmpty()) {
            return;
        }
        SecurityUserInfo previousUser = HuakeSecurityContextHolder.getContext();
        SecurityUserInfo operationUser = buildOperationUser(tenantId, orgId, operatorUserId);
        try {
            SecurityUtil.setUser(operationUser);
            boolean singleOwner = sysParamSettingService.getBooleanValue(
                    SysParamKeyEnum.CRM_ONE_PERSON_CHARGE, orgId);
            Map<Long, List<Long>> additionsByUser = new LinkedHashMap<>();
            Map<Long, Long> takeoverByArchive = new LinkedHashMap<>();
            for (OwnerReplacementAssignment assignment : assignments) {
                if (assignment.getArchiveId() == null
                        || assignment.getSourceSysUserId() == null
                        || assignment.getTakeoverSysUserId() == null) {
                    throw new ServiceException(WecomErrorCode.RESIGNATION_TAKEOVER_USER_INVALID);
                }
                Long previousTakeover = takeoverByArchive.putIfAbsent(
                        assignment.getArchiveId(), assignment.getTakeoverSysUserId());
                if (previousTakeover != null
                        && !Objects.equals(previousTakeover, assignment.getTakeoverSysUserId())) {
                    throw new ServiceException(WecomErrorCode.OWNER_SYNC_CONFLICT);
                }
                SysUser takeover = sysUserService.getById(assignment.getTakeoverSysUserId());
                if (!isValidActiveUser(takeover, tenantId, orgId)) {
                    throw new ServiceException(WecomErrorCode.RESIGNATION_TAKEOVER_USER_INVALID);
                }
                CrmCustomerBase customer = crmCustomerBaseService.getById(assignment.getArchiveId());
                if (customer == null || !Objects.equals(tenantId, customer.getTenantId())
                        || !Objects.equals(orgId, customer.getOrgId())) {
                    throw new ServiceException(WecomErrorCode.ARCHIVE_NOT_FOUND_OR_INVALID);
                }
                List<CrmChargeUserVo> currentOwners = crmChargeUserService
                        .getCrmChargeUserByCustomIds(List.of(assignment.getArchiveId()));
                if (currentOwners.stream().noneMatch(owner -> Objects.equals(
                        assignment.getSourceSysUserId(), owner.getUserId()))) {
                    continue;
                }
                List<Long> finalOwnerIds = currentOwners.stream().map(CrmChargeUserVo::getUserId)
                        .filter(Objects::nonNull)
                        .filter(id -> !Objects.equals(id, assignment.getSourceSysUserId()))
                        .distinct().collect(Collectors.toCollection(ArrayList::new));
                if (!finalOwnerIds.contains(assignment.getTakeoverSysUserId())) {
                    finalOwnerIds.add(assignment.getTakeoverSysUserId());
                    additionsByUser.computeIfAbsent(assignment.getTakeoverSysUserId(),
                                    ignored -> new ArrayList<>())
                            .add(assignment.getArchiveId());
                }
                if (singleOwner && finalOwnerIds.size() > 1) {
                    throw new ServiceException(WecomErrorCode.OWNER_SYNC_CONFLICT);
                }
            }
            additionsByUser.forEach((userId, customerIds) -> {
                BaseResult<Object> result = crmStorageCapacityService.checkBatchCustomer(
                        customerIds.stream().distinct().toList(), List.of(userId));
                if (result != null && !result.isSuccess()) {
                    throw new ServiceException(WecomErrorCode.RESIGNATION_CAPACITY_EXCEEDED);
                }
            });
        } finally {
            SecurityUtil.clearUser();
            if (previousUser != null) {
                SecurityUtil.setUser(previousUser);
            }
        }
    }

    /**
     * 通过CRM已有分管人服务更新，保留事务、缓存和后续消息等既有领域行为。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void syncOwner(Long tenantId, Long orgId, String archiveType, Long archiveId,
                          Long sysUserId, Long operatorUserId) {
        syncOwnerInternal(tenantId, orgId, archiveType, archiveId, null,
                sysUserId, operatorUserId);
    }

    private boolean syncOwnerInternal(Long tenantId, Long orgId, String archiveType,
                                      Long archiveId, Long departedSysUserId,
                                      Long sysUserId, Long operatorUserId) {
        if (!WecomConstants.ArchiveType.CUSTOMER.getValue().equalsIgnoreCase(archiveType)) {
            throw new ServiceException(WecomErrorCode.ARCHIVE_TYPE_UNSUPPORTED);
        }
        SecurityUserInfo previousUser = HuakeSecurityContextHolder.getContext();
        SecurityUserInfo operationUser = buildOperationUser(tenantId, orgId, operatorUserId);
        try {
            SecurityUtil.setUser(operationUser);
            CrmCustomerBase customer = crmCustomerBaseService.getById(archiveId);
            if (customer == null || !orgId.equals(customer.getOrgId())
                    || !tenantId.equals(customer.getTenantId())) {
                throw new ServiceException(WecomErrorCode.ARCHIVE_NOT_FOUND_OR_INVALID);
            }
            if (sysUserId == null) {
                throw new ServiceException(WecomErrorCode.ARCHIVE_OWNER_INVALID);
            }
            SysUser newOwner = sysUserService.getById(sysUserId);
            if (!isValidActiveUser(newOwner, tenantId, orgId)) {
                throw new ServiceException(WecomErrorCode.ARCHIVE_OWNER_INVALID);
            }
            List<CrmChargeUserVo> existingOwners = crmChargeUserService
                    .getCrmChargeUserByCustomIds(List.of(customer.getCustomerId()));
            if (existingOwners.stream().anyMatch(item -> sysUserId.equals(item.getUserId()))) {
                return false;
            }
            if (departedSysUserId != null && existingOwners.stream()
                    .noneMatch(item -> departedSysUserId.equals(item.getUserId()))) {
                return false;
            }
            if (departedSysUserId == null && !existingOwners.isEmpty()
                    && sysParamSettingService.getBooleanValue(
                    SysParamKeyEnum.CRM_ONE_PERSON_CHARGE, orgId)) {
                throw new ServiceException(WecomErrorCode.OWNER_SYNC_CONFLICT);
            }
            BaseResult<Object> capacityResult = crmStorageCapacityService.checkBatchCustomer(
                    List.of(customer.getCustomerId()), List.of(sysUserId));
            if (capacityResult != null && !capacityResult.isSuccess()) {
                throw new ServiceException(WecomErrorCode.OWNER_SYNC_CONFLICT);
            }
            String beforeOwnerNames = ownerNames(existingOwners);
            Map<Long, CrmChargeUser> owners = new LinkedHashMap<>();
            for (CrmChargeUserVo item : existingOwners) {
                CrmChargeUser owner = new CrmChargeUser();
                owner.setUserId(item.getUserId());
                owner.setUserName(item.getRealName());
                owner.setLastPersonCharge(Boolean.FALSE);
                owners.put(item.getUserId(), owner);
            }
            Date now = new Date();
            CrmChargeUser owner = new CrmChargeUser();
            owner.setId(IdWorker.getId());
            owner.setCustomerId(customer.getCustomerId());
            owner.setUserId(newOwner.getUserId());
            owner.setUserName(newOwner.getRealName());
            owner.setTenantId(tenantId);
            owner.setOrgId(orgId);
            owner.setCreateBy(operationUser.getUserId());
            owner.setCreateTime(now);
            owner.setUpdateBy(operationUser.getUserId());
            owner.setUpdateTime(now);
            owner.setCalculatedContactTime(now);
            owner.setCalculatedDealTime(now);
            owner.setDeleteFlag(CommonConstants.ZERO);
            owner.setFollowedUp(Boolean.FALSE);
            owner.setLastPersonCharge(Boolean.FALSE);
            owners.put(newOwner.getUserId(), owner);
            crmChargeUserService.upsertBatch(
                    List.of(customer.getCustomerId()), new ArrayList<>(owners.values()));
            saveOwnerEditRecord(customer, beforeOwnerNames,
                    owners.values().stream()
                            .sorted(Comparator.comparing(CrmChargeUser::getUserId))
                            .map(CrmChargeUser::getUserName)
                            .filter(Objects::nonNull)
                            .collect(Collectors.joining(",")),
                    operationUser);
            return true;
        } finally {
            SecurityUtil.clearUser();
            if (previousUser != null) {
                SecurityUtil.setUser(previousUser);
            }
        }
    }

    /**
     * 企微离职交接成功后按最新分管人状态替换离职ERP用户，避免使用创建任务时的过期快照。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean replaceDepartedOwner(Long tenantId, Long orgId, Long archiveId,
                                        Long departedSysUserId, Long takeoverSysUserId,
                                        Long operatorUserId) {
        SecurityUserInfo previousUser = HuakeSecurityContextHolder.getContext();
        SecurityUserInfo operationUser = buildOperationUser(tenantId, orgId, operatorUserId);
        try {
            SecurityUtil.setUser(operationUser);
            CrmCustomerBase customer = crmCustomerBaseService.getById(archiveId);
            if (customer == null || !orgId.equals(customer.getOrgId())
                    || !tenantId.equals(customer.getTenantId())) {
                throw new ServiceException(WecomErrorCode.ARCHIVE_NOT_FOUND_OR_INVALID);
            }
            if (departedSysUserId == null || takeoverSysUserId == null) {
                throw new ServiceException(WecomErrorCode.ARCHIVE_OWNER_INVALID);
            }
            if (Objects.equals(departedSysUserId, takeoverSysUserId)) {
                throw new ServiceException(WecomErrorCode.ARCHIVE_OWNER_INVALID);
            }
            SysUser newOwner = sysUserService.getById(takeoverSysUserId);
            if (!isValidActiveUser(newOwner, tenantId, orgId)) {
                throw new ServiceException(WecomErrorCode.ARCHIVE_OWNER_INVALID);
            }

            List<CrmChargeUserVo> existingOwners = crmChargeUserService
                    .getCrmChargeUserByCustomIds(List.of(customer.getCustomerId()));
            if (existingOwners.stream().noneMatch(item -> departedSysUserId.equals(item.getUserId()))) {
                return false;
            }

            String beforeOwnerNames = ownerNames(existingOwners);
            Map<Long, CrmChargeUser> owners = new LinkedHashMap<>();
            for (CrmChargeUserVo item : existingOwners) {
                if (departedSysUserId.equals(item.getUserId())) {
                    continue;
                }
                CrmChargeUser owner = new CrmChargeUser();
                owner.setUserId(item.getUserId());
                owner.setUserName(item.getRealName());
                owner.setLastPersonCharge(Boolean.FALSE);
                owners.put(item.getUserId(), owner);
            }
            if (!owners.containsKey(takeoverSysUserId)) {
                BaseResult<Object> capacityResult = crmStorageCapacityService.checkBatchCustomer(
                        List.of(customer.getCustomerId()), List.of(takeoverSysUserId));
                if (capacityResult != null && !capacityResult.isSuccess()) {
                    throw new ServiceException(WecomErrorCode.RESIGNATION_CAPACITY_EXCEEDED);
                }
                CrmChargeUser owner = new CrmChargeUser();
                Date now = new Date();
                owner.setId(IdWorker.getId());
                owner.setCustomerId(customer.getCustomerId());
                owner.setUserId(newOwner.getUserId());
                owner.setUserName(newOwner.getRealName());
                owner.setTenantId(tenantId);
                owner.setOrgId(orgId);
                owner.setCreateBy(operationUser.getUserId());
                owner.setCreateTime(now);
                owner.setUpdateBy(operationUser.getUserId());
                owner.setUpdateTime(now);
                owner.setCalculatedContactTime(now);
                owner.setCalculatedDealTime(now);
                owner.setDeleteFlag(CommonConstants.ZERO);
                owner.setFollowedUp(Boolean.FALSE);
                owner.setLastPersonCharge(Boolean.FALSE);
                owners.put(takeoverSysUserId, owner);
            }
            if (sysParamSettingService.getBooleanValue(SysParamKeyEnum.CRM_ONE_PERSON_CHARGE, orgId)
                    && owners.size() > 1) {
                throw new ServiceException(WecomErrorCode.OWNER_SYNC_CONFLICT);
            }
            crmChargeUserService.upsertBatch(
                    List.of(customer.getCustomerId()), new ArrayList<>(owners.values()));
            List<CrmChargeUserVo> actualOwners = crmChargeUserService
                    .getCrmChargeUserByCustomIds(List.of(customer.getCustomerId()));
            boolean departedStillOwner = actualOwners.stream().anyMatch(item ->
                    Objects.equals(departedSysUserId, item.getUserId()));
            boolean takeoverIsOwner = actualOwners.stream().anyMatch(item ->
                    Objects.equals(takeoverSysUserId, item.getUserId()));
            if (departedStillOwner || !takeoverIsOwner) {
                throw new ServiceException(WecomErrorCode.OWNER_SYNC_CONFLICT);
            }
            saveOwnerEditRecord(customer, beforeOwnerNames,
                    ownerNames(actualOwners),
                    operationUser);
            return true;
        } finally {
            SecurityUtil.clearUser();
            if (previousUser != null) {
                SecurityUtil.setUser(previousUser);
            }
        }
    }

    private boolean isValidActiveUser(SysUser user, Long tenantId, Long orgId) {
        return user != null && Objects.equals(orgId, user.getOrgId())
                && Objects.equals(tenantId, user.getTenantId())
                && (user.getUserStatus() == null || user.getUserStatus() == 0);
    }

    private SecurityUserInfo buildOperationUser(Long tenantId, Long orgId, Long operatorUserId) {
        Long effectiveOperator = operatorUserId == null
                ? CommonConstants.SYSTEM_BY : operatorUserId;
        SecurityUserInfo operationUser = SecurityUserInfo.build(
                tenantId, orgId, effectiveOperator);
        if (CommonConstants.SYSTEM_BY.equals(effectiveOperator)) {
            operationUser.setRealName("系统");
            return operationUser;
        }
        SysUser operator = sysUserService.getById(effectiveOperator);
        operationUser.setRealName(operator == null ? "系统" : operator.getRealName());
        operationUser.setUserNo(operator == null ? null : operator.getUserNo());
        return operationUser;
    }

    private String ownerNames(List<CrmChargeUserVo> owners) {
        return owners.stream()
                .sorted(Comparator.comparing(CrmChargeUserVo::getUserId))
                .map(CrmChargeUserVo::getRealName)
                .filter(Objects::nonNull)
                .collect(Collectors.joining(","));
    }

    /**
     * 客户分管人由企微自动追加时，写入与客户编辑页一致的修改记录。
     */
    private void saveOwnerEditRecord(CrmCustomerBase customer, String beforeOwners,
                                     String afterOwners, SecurityUserInfo operator) {
        if (Objects.equals(beforeOwners, afterOwners)) {
            return;
        }
        SysEditRecord record = new SysEditRecord();
        record.setId(IdWorker.getId());
        record.setDataId(customer.getCustomerId());
        record.setDataCode(customer.getCustomerCode());
        record.setPlateName(PlateNameEnum.BASE.getValue().toString());
        record.setOperateType(OperateTypeEnum.EDIT.getValue().toString());
        record.setFieldName("CrmEditDataVo.chargeUserName");
        record.setBeforeEdit(beforeOwners);
        record.setAfterEdit(afterOwners);
        record.setOperateBy(operator.getUserId());
        record.setOperateAccount(operator.getUserNo());
        record.setOperateName(operator.getRealName());
        record.setOperateTime(new Date());
        record.setTenantId(operator.getTenantId());
        record.setFieldType(FieldTypeEnum.COLL.getType());
        sysEditRecordService.save(List.of(record), TablePreFixEnum.CRM);
    }

    private ArchiveCandidateRespVo toCandidate(Map<String, Object> source) {
        ArchiveCandidateRespVo result = new ArchiveCandidateRespVo();
        result.setArchiveType(asString(source.get("archiveType")));
        result.setArchiveId(toLong(source.get("archiveId")));
        result.setArchiveContactId(toLong(source.get("archiveContactId")));
        result.setArchiveCode(asString(source.get("archiveCode")));
        result.setArchiveName(asString(source.get("archiveName")));
        result.setArchiveContactName(asString(source.get("archiveContactName")));
        String normalizedMobile = normalizeMobile(asString(source.get("matchedMobile")));
        result.setNormalizedMatchedMobile(normalizedMobile);
        result.setMatchedMobile(maskMobile(normalizedMobile));
        result.setOwnerName(asString(source.get("ownerName")));
        return result;
    }

    /**
     * 联系人扩展表通常已保存clean_value；这里同时兼容历史数据中保留符号的手机号。
     */
    private String normalizeMobile(String mobile) {
        return mobile == null ? "" : mobile.replaceAll("[^0-9]", "");
    }

    private String maskMobile(String mobile) {
        if (mobile == null || mobile.length() < 7) {
            return mobile;
        }
        return mobile.substring(0, 3) + "****" + mobile.substring(mobile.length() - 4);
    }

    private Long toLong(Object value) {
        return value == null ? null : Long.valueOf(String.valueOf(value));
    }

    private String asString(Object value) {
        return value == null ? null : String.valueOf(value);
    }
}
