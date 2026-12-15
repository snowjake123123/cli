package com.huake.erp.common.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import com.huake.erp.bp.entity.BpCarrierArchivesDetails;
import com.huake.erp.bp.entity.BpDealingsArchivesDetails;
import com.huake.erp.bp.entity.BpSupplierArchivesDetails;
import com.huake.erp.bp.service.BpCarrierArchivesService;
import com.huake.erp.bp.service.BpChargeUserService;
import com.huake.erp.bp.service.BpDealingsArchivesService;
import com.huake.erp.bp.service.BpSupplierArchivesService;
import com.huake.erp.bp.vo.req.BpCarrierArchivesReqVo;
import com.huake.erp.bp.vo.req.BpDealingsArchivesReqVo;
import com.huake.erp.bp.vo.req.BpSupplierArchivesReqVo;
import com.huake.erp.bp.vo.resp.BpArchivesVo;
import com.huake.erp.bp.vo.resp.BpCarrierArchivesListPageVo;
import com.huake.erp.bp.vo.resp.BpChargeUserRespVo;
import com.huake.erp.bp.vo.resp.BpDealingsArchivesListPageVo;
import com.huake.erp.bp.vo.resp.BpFollowUpRecordRespVo;
import com.huake.erp.bp.vo.resp.BpSupplierArchivesListPageVo;
import com.huake.erp.business.enums.FollowUpRdTypeEnum;
import com.huake.erp.business.vo.mail.BusinessArchiveChargeUserVo;
import com.huake.erp.business.vo.mail.MailArchiveInfo;
import com.huake.erp.business.vo.req.CommonArchiveReqVo;
import com.huake.erp.business.vo.resp.CommonArchiveInfo;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.entity.CrmCustomerDetail;
import com.huake.erp.crm.service.CrmChargeUserService;
import com.huake.erp.crm.service.CrmCustomerBaseService;
import com.huake.erp.crm.service.CrmCustomerDetailService;
import com.huake.erp.crm.vo.req.CrmCustomerBaseDynamicDataPageSelVo;
import com.huake.erp.crm.vo.resp.CrmChargeUserVo;
import com.huake.erp.crm.vo.resp.CrmCustomerListVo;
import com.huake.erp.mail.api.dto.MailContactsDto;
import com.huake.erp.mail.api.enums.MailArchivesFlagEnum;
import com.huake.erp.mail.api.enums.MailFolderBoxEnum;
import com.huake.erp.mail.api.feign.RemoteMailAccountSettingService;
import com.huake.erp.mail.api.feign.RemoteMailContactsService;
import com.huake.erp.mail.api.feign.RemoteMailReceiveInfoService;
import com.huake.erp.mail.api.vo.receive.MailDetailDto;
import com.huake.erp.model.base.annotation.ReflectionMethod;
import com.huake.erp.model.base.constants.ModuleConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.EdmErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysContact;
import com.huake.erp.model.system.vo.resp.SysContactSimpleVo;
import com.huake.erp.model.system.vo.resp.SysCountryTimeZoneVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.SysContactService;
import com.huake.erp.system.service.SysGeographicalAreaService;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static java.util.stream.Collectors.groupingBy;

/**
 * 业务档案公用类
 *
 * @author xiaokang
 * @since 2024-03-28
 */
@Slf4j
@Service
public class BusinessArchivesService {


    @Resource
    private RemoteMailReceiveInfoService remoteMailReceiveInfoService;

    @Resource
    private RemoteMailAccountSettingService remoteMailAccountSettingService;

    @Resource
    private RemoteMailContactsService remoteMailContactsService;

    @Resource
    private SysContactService sysContactService;

    @Resource
    private SysGeographicalAreaService areaService;

    @Resource
    private CrmCustomerDetailService crmCustomerDetailService;

    @Resource
    private CrmChargeUserService crmChargeUserService;

    @Resource
    private CrmCustomerBaseService crmCustomerBaseService;

    @Resource
    private BpSupplierArchivesService supplierArchivesService;

    @Resource
    private BpCarrierArchivesService carrierArchivesService;

    @Resource
    private BpDealingsArchivesService dealingsArchivesService;

    @Resource
    private BpChargeUserService bpChargeUserService;


    /**
     * 判断收件箱发件人或回复地址是否可以建档
     *
     * @param mailId 收件箱邮件id
     * @return 是否可以建档
     */
    public BaseResult<Boolean> canBeArchive(Long mailId) {
        BaseResult<MailDetailDto> baseResult = remoteMailReceiveInfoService.checkMailReceiveInfoById(mailId);
        if (!baseResult.isSuccess() || Objects.isNull(baseResult.getData())) {
            // 报错后直接返回
            return BaseResult.ofFail(baseResult.getCode(), baseResult.getMsg());
        }
        MailDetailDto mailInfo = baseResult.getData();
        String fromAddress = StrUtil.toLowerCase(mailInfo.getFromAddress());
        String replayTo = mailInfo.getReplayTo();
        // 回复地址可能是多个 需求确认大部分情况下回复地址只有一个 所以这里如果有回复地址 默认取第一个
        if (CharSequenceUtil.isNotBlank(replayTo)) {
            String[] relayToArr = replayTo.split(StrPool.COMMA);
            fromAddress = relayToArr[0];
        }
        // 查询邮件发件人是否属于限制建档列表
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        BaseResult<Boolean> accountCanArchives =
                remoteMailAccountSettingService.mailAccountCanArchives(simpleUser.getOrgId(), fromAddress);
        if (!accountCanArchives.isSuccess() || Objects.isNull(accountCanArchives.getData())) {
            return BaseResult.ofFail(EdmErrorCode.E69834);
        }
        Boolean canArchives = accountCanArchives.getData();
        if (!canArchives) {
            return BaseResult.ofFailWithArgs(CommonErrorCode.EMAIL_ACCOUNT_IS_RESTRICTED_FROM_FILING, fromAddress);
        }
        // 查询收件箱邮件发送人或者指定回复地址是否存在对应的档案联系人 如果存在则不能建档
        List<SysContact> contactList = sysContactService.searchContactByMails(Sets.newHashSet(fromAddress));
        return BaseResult.ofSuccess(CollUtil.isEmpty(contactList));
    }


    /**
     * 发送邮件时根据收件人地址判断所在时区 如果是多个收件人的话按客户、供应商、承运商、服务商优先级排序
     *
     * @param mailAddressList 收件人地址
     * @return 时区
     */
    public BaseResult<SysCountryTimeZoneVo> getTimeZone(Set<String> mailAddressList) {
        if (CollUtil.isEmpty(mailAddressList)) {
            return BaseResult.ofSuccess();
        }
        List<SysContact> contactList = sysContactService.searchContactByMails(mailAddressList);
        if (CollUtil.isEmpty(contactList)) {
            return BaseResult.ofSuccess();
        }
        Map<String, List<SysContact>> moduleMap = contactList.stream().collect(Collectors.groupingBy(SysContact::getModuleName));
        // 优先获取客户的时区
        SysCountryTimeZoneVo timeZoneVo = getCustomerCountIds(moduleMap);
        if (Objects.nonNull(timeZoneVo)) {
            return BaseResult.ofSuccess(timeZoneVo);
        }
        // 其次 获取承运商的时区
        timeZoneVo = getSupplierCountIds(moduleMap);
        if (Objects.nonNull(timeZoneVo)) {
            return BaseResult.ofSuccess(timeZoneVo);
        }
        // 再次 获取供应商的时区
        timeZoneVo = getCarrierCountIds(moduleMap);
        if (Objects.nonNull(timeZoneVo)) {
            return BaseResult.ofSuccess(timeZoneVo);
        }
        // 最后 获取服务商的时区
        timeZoneVo = getDealingCompanyCountIds(moduleMap);
        return BaseResult.ofSuccess(timeZoneVo);
    }


    private SysCountryTimeZoneVo getCustomerCountIds(Map<String, List<SysContact>> moduleMap) {
        List<SysContact> customerContact = moduleMap.get(ModuleConstants.CUSTOMER);
        if (CollUtil.isEmpty(customerContact)) {
            return null;
        }
        List<Long> customerIds = customerContact.stream().map(SysContact::getModuleId).toList();
        return getSysCountryTimeZoneByCustomer(customerIds);
    }

    @Nullable
    private SysCountryTimeZoneVo getSysCountryTimeZoneByCustomer(List<Long> customerIds) {
        List<CrmCustomerDetail> crmCustomerDetails = crmCustomerDetailService.getCustomerDetailByCustomerIds(customerIds);
        List<Integer> countryIds = crmCustomerDetails.stream().map(CrmCustomerDetail::getCountryId).filter(Objects::nonNull).toList();
        if (CollUtil.isEmpty(countryIds)) {
            return null;
        }
        List<SysCountryTimeZoneVo> countryTimeZoneVos = areaService.getCountryByIds(countryIds.stream().map(Integer::longValue).toList());
        if (CollUtil.isEmpty(countryTimeZoneVos)) {
            return null;
        }
        return countryTimeZoneVos.get(0);
    }

    private SysCountryTimeZoneVo getSupplierCountIds(Map<String, List<SysContact>> moduleMap) {
        List<SysContact> supplierContact = moduleMap.get(ModuleConstants.SUPPLIER);
        if (CollUtil.isEmpty(supplierContact)) {
            return null;
        }
        List<Long> supplierIds = supplierContact.stream().map(SysContact::getModuleId).toList();
        return getSysCountryTimeZoneBySupplier(supplierIds);
    }

    @Nullable
    private SysCountryTimeZoneVo getSysCountryTimeZoneBySupplier(List<Long> supplierIds) {
        List<BpSupplierArchivesDetails> supplierDetails = supplierArchivesService.selectDetailsBySupplierIds(supplierIds);
        List<Integer> countryIds = supplierDetails.stream().map(BpSupplierArchivesDetails::getCountryId).filter(Objects::nonNull).toList();
        if (CollUtil.isEmpty(countryIds)) {
            return null;
        }
        List<SysCountryTimeZoneVo> countryTimeZoneVos = areaService.getCountryByIds(countryIds.stream().map(Integer::longValue).toList());
        if (CollUtil.isEmpty(countryTimeZoneVos)) {
            return null;
        }
        return countryTimeZoneVos.get(0);
    }

    private SysCountryTimeZoneVo getCarrierCountIds(Map<String, List<SysContact>> moduleMap) {
        List<SysContact> carrierContact = moduleMap.get(ModuleConstants.CARRIER);
        if (CollUtil.isEmpty(carrierContact)) {
            return null;
        }
        List<Long> carrierIds = carrierContact.stream().map(SysContact::getModuleId).toList();
        return getSysCountryTimeZoneCarrier(carrierIds);
    }

    @Nullable
    private SysCountryTimeZoneVo getSysCountryTimeZoneCarrier(List<Long> carrierIds) {
        List<BpCarrierArchivesDetails> carrierDetails = carrierArchivesService.selectCarrierDetailByIds(carrierIds);
        List<Long> countryIds = carrierDetails.stream().map(BpCarrierArchivesDetails::getCountryId).filter(Objects::nonNull).toList();
        if (CollUtil.isEmpty(countryIds)) {
            return null;
        }
        List<SysCountryTimeZoneVo> countryTimeZoneVos = areaService.getCountryByIds(countryIds);
        if (CollUtil.isEmpty(countryTimeZoneVos)) {
            return null;
        }
        return countryTimeZoneVos.get(0);
    }

    private SysCountryTimeZoneVo getDealingCompanyCountIds(Map<String, List<SysContact>> moduleMap) {
        List<SysContact> dealingCompanyContact = moduleMap.get(ModuleConstants.DEALING_COMPANY);
        if (CollUtil.isEmpty(dealingCompanyContact)) {
            return null;
        }
        List<Long> dealingIds = dealingCompanyContact.stream().map(SysContact::getModuleId).toList();
        return getSysCountryTimeZoneCompany(dealingIds);
    }

    @Nullable
    private SysCountryTimeZoneVo getSysCountryTimeZoneCompany(List<Long> dealingIds) {
        List<BpDealingsArchivesDetails> dealingDetails = dealingsArchivesService.selectDealingsArchivesIds(dealingIds);
        List<Long> countryIds = dealingDetails.stream().map(BpDealingsArchivesDetails::getCountryId).filter(Objects::nonNull).toList();
        if (CollUtil.isEmpty(countryIds)) {
            return null;
        }
        List<SysCountryTimeZoneVo> countryTimeZoneVos = areaService.getCountryByIds(countryIds.stream().toList());
        if (CollUtil.isEmpty(countryTimeZoneVos)) {
            return null;
        }
        return countryTimeZoneVos.get(0);
    }


    /**
     * 通过建档id和类型获取所在时区和国家
     *
     * @param archiveId   建档id
     * @param archiveType 建档类型
     * @return 时区
     */
    public BaseResult<SysCountryTimeZoneVo> getArchiveTimeZone(Long archiveId, String archiveType) {
        ArrayList<Long> archiveIds = Lists.newArrayList(archiveId);
        if (ModuleConstants.CUSTOMER.equals(archiveType)) {
            return BaseResult.ofSuccess(getSysCountryTimeZoneByCustomer(archiveIds));
        } else if (ModuleConstants.SUPPLIER.equals(archiveType)) {
            return BaseResult.ofSuccess(getSysCountryTimeZoneBySupplier(archiveIds));
        } else if (ModuleConstants.CARRIER.equals(archiveType)) {
            return BaseResult.ofSuccess(getSysCountryTimeZoneCarrier(archiveIds));
        } else if (ModuleConstants.DEALING_COMPANY.equals(archiveType)) {
            return BaseResult.ofSuccess(getSysCountryTimeZoneCompany(archiveIds));
        }
        return BaseResult.ofSuccess();
    }


    /**
     * 设置档案对应的分管人信息 反射调用 不要删除
     * ps:反射调用 不要删除
     * ps:反射调用 不要删除
     * ps:反射调用 不要删除
     *
     * @param mailArchiveInfoSet 建档信息
     */
    @ReflectionMethod
    public void setArchivesCharge(Collection<MailArchiveInfo> mailArchiveInfoSet) {
        Map<String, List<MailArchiveInfo>> archivesMap = mailArchiveInfoSet.stream().collect(groupingBy(MailArchiveInfo::getArchivesType));
        if (MapUtil.isEmpty(archivesMap)) {
            return;
        }
        // 设置联系人信息
        List<Long> archivesIds = mailArchiveInfoSet.stream().map(MailArchiveInfo::getArchivesId).toList();
        Map<Long, List<SysContactSimpleVo>> moduleIdContactMap = sysContactService.getSimpleContactByModuleIds(archivesIds);
        mailArchiveInfoSet.forEach(mailArchiveInfo -> {
            if (moduleIdContactMap.containsKey(mailArchiveInfo.getArchivesId())) {
                List<SysContactSimpleVo> contactSimpleVos = moduleIdContactMap.get(mailArchiveInfo.getArchivesId());
                mailArchiveInfo.setContactVos(contactSimpleVos);
            }
        });
        SecurityUserInfo user = SecurityUtil.getUser();
        if (archivesMap.containsKey(ModuleConstants.CUSTOMER)) {
            List<MailArchiveInfo> mailArchiveInfos = archivesMap.get(ModuleConstants.CUSTOMER);
            Set<Long> customerIds = mailArchiveInfos.stream().map(MailArchiveInfo::getArchivesId).collect(Collectors.toSet());
            List<CrmChargeUserVo> crmChargeUserVos = crmChargeUserService.getCrmChargeUserByCustomIds(customerIds);
            // 查询客户 不含被合并的客户
            List<CrmCustomerBase> crmCustomerBases = crmCustomerBaseService.getNotContainMergerCustomerByCustomerIds(customerIds);
            Map<Long, CrmCustomerBase> customerBaseMap = crmCustomerBases.stream().collect(Collectors.toMap(CrmCustomerBase::getCustomerId, Function.identity()));
            Map<Long, List<CrmChargeUserVo>> customerUserMap = crmChargeUserVos.stream().collect(groupingBy(CrmChargeUserVo::getCustomerId));
            for (MailArchiveInfo archiveInfo : mailArchiveInfos) {
                List<CrmChargeUserVo> chargeUserVos = customerUserMap.getOrDefault(archiveInfo.getArchivesId(), Lists.newArrayList());
                List<BusinessArchiveChargeUserVo> archiveChargeUserVos = new ArrayList<>();
                for (CrmChargeUserVo chargeUserVo : chargeUserVos) {
                    archiveChargeUserVos.add(new BusinessArchiveChargeUserVo(chargeUserVo.getUserId(), chargeUserVo.getRealName()));
                }
                CrmCustomerBase crmCustomerBase = customerBaseMap.get(archiveInfo.getArchivesId());
                // 已建档但分管人不包含当前用户
                Integer archivesFlag = MailArchivesFlagEnum.ARCHIVES_NO_OWNER.getKey();
                if (Objects.nonNull(crmCustomerBase)) {
                    if (Objects.nonNull(crmCustomerBase.getCustomerStatus()) && crmCustomerBase.getCustomerStatus() == 1) {
                        archiveInfo.setIsPublic(true);
                    }
                    // 判断当前登录人是否是档案分管人
                    if (archiveChargeUserVos.stream().anyMatch(chargeUserVo -> chargeUserVo.getChargeUserId().equals(user.getUserId()))) {
                        // 已建档且当前用户是分管人之一
                        archivesFlag = MailArchivesFlagEnum.ARCHIVES_WITH_OWNER.getKey();
                    }
                    if (Boolean.TRUE.equals(archiveInfo.getIsPublic())) {
                        // 已建档但是在公海客户 仅限客户档案
                        archivesFlag = MailArchivesFlagEnum.ARCHIVES_PUBLIC.getKey();
                    }
                    archiveInfo.setContactTime(crmCustomerBase.getContactTime() == null ? crmCustomerBase.getCreateTime() : crmCustomerBase.getContactTime());
                    archiveInfo.setCreateTime(crmCustomerBase.getCreateTime());
                }
                archiveInfo.setArchivesFlag(archivesFlag);
                archiveInfo.setChargeUserVos(archiveChargeUserVos);
            }
        }
        if (archivesMap.containsKey(ModuleConstants.SUPPLIER)
                || archivesMap.containsKey(ModuleConstants.CARRIER)
                || archivesMap.containsKey(ModuleConstants.DEALING_COMPANY)) {
            Set<Long> supplierIds = new HashSet<>();
            Set<Long> carrierIds = new HashSet<>();
            Set<Long> companyIds = new HashSet<>();
            if (archivesMap.containsKey(ModuleConstants.SUPPLIER)) {
                supplierIds = archivesMap.get(ModuleConstants.SUPPLIER).stream().map(MailArchiveInfo::getArchivesId).collect(Collectors.toSet());
            }
            if (archivesMap.containsKey(ModuleConstants.CARRIER)) {
                carrierIds = archivesMap.get(ModuleConstants.CARRIER).stream().map(MailArchiveInfo::getArchivesId).collect(Collectors.toSet());
            }
            if (archivesMap.containsKey(ModuleConstants.DEALING_COMPANY)) {
                companyIds = archivesMap.get(ModuleConstants.DEALING_COMPANY).stream().map(MailArchiveInfo::getArchivesId).collect(Collectors.toSet());
            }
            Set<Long> bpIds = Sets.newHashSet(supplierIds);
            bpIds.addAll(carrierIds);
            bpIds.addAll(companyIds);
            if (CollUtil.isEmpty(bpIds)) {
                return;
            }
            List<MailArchiveInfo> mailArchiveInfos = archivesMap.getOrDefault(ModuleConstants.SUPPLIER, new ArrayList<>());
            mailArchiveInfos.addAll(archivesMap.getOrDefault(ModuleConstants.CARRIER, new ArrayList<>()));
            mailArchiveInfos.addAll(archivesMap.getOrDefault(ModuleConstants.DEALING_COMPANY, new ArrayList<>()));
            List<BpChargeUserRespVo> bpChargeUserRespVos = bpChargeUserService.getChargeUserByObjIds(bpIds);
            Map<Long, List<BpChargeUserRespVo>> bpUserMap = bpChargeUserRespVos.stream().collect(groupingBy(BpChargeUserRespVo::getObjId));
            // 查询业务伙伴档案资料
            List<BpArchivesVo> archivesVos = supplierArchivesService.getBpArchiversByObjIds(bpIds);
            Map<Long, BpArchivesVo> archivesVoMap = archivesVos.stream().collect(Collectors.toMap(BpArchivesVo::getObjId, Function.identity()));
            for (MailArchiveInfo archiveInfo : mailArchiveInfos) {
                List<BpChargeUserRespVo> chargeUserVos = bpUserMap.getOrDefault(archiveInfo.getArchivesId(), Lists.newArrayList());
                // 已建档但分管人不包含当前用户
                Integer archivesFlag = MailArchivesFlagEnum.ARCHIVES_NO_OWNER.getKey();
                if (CollUtil.isNotEmpty(chargeUserVos)) {
                    List<BusinessArchiveChargeUserVo> archiveChargeUserVos = BeanUtil.copyToList(chargeUserVos, BusinessArchiveChargeUserVo.class);
                    archiveInfo.setChargeUserVos(archiveChargeUserVos);
                    // 判断当前登录人是否是档案分管人
                    if (archiveChargeUserVos.stream().anyMatch(chargeUserVo -> chargeUserVo.getChargeUserId().equals(user.getUserId()))) {
                        // 已建档且当前用户是分管人之一
                        archivesFlag = MailArchivesFlagEnum.ARCHIVES_WITH_OWNER.getKey();
                    }
                    // 设置档案创建时间、联系时间
                    if (archivesVoMap.containsKey(archiveInfo.getArchivesId())) {
                        BpArchivesVo archivesVo = archivesVoMap.get(archiveInfo.getArchivesId());
                        archiveInfo.setCreateTime(archivesVo.getCreateTime());
                        archiveInfo.setContactTime(archivesVo.getContactTime());
                    }
                }
                archiveInfo.setArchivesFlag(archivesFlag);
            }
        }
    }


    /**
     * 设置业务联系人名称。
     * 该方法主要用于根据跟进记录中的邮件ID，查找并设置相应的联系人名称。
     * 这是因为邮件跟进记录中可能包含多个联系人，需要将这些联系人的名称整理并设置到对应的跟进记录中。
     *
     * @param iPage       分页对象，包含业务跟进记录的列表。
     * @param sysContacts 业务伙伴联系人
     */
    public void setBpContactNames(Page<BpFollowUpRecordRespVo> iPage, Set<SysContact> sysContacts) {
        List<BpFollowUpRecordRespVo> records = iPage.getRecords();
        if (CollUtil.isEmpty(records) || CollUtil.isEmpty(sysContacts)) {
            return;
        }
        // 过滤收件箱
        Set<Long> sendMailIds = records.stream()
                .filter(v -> FollowUpRdTypeEnum.MAIL_RECORD.getVal().equals(v.getRecordType()))
                .filter(v -> Objects.nonNull(v.getRecordId()))
                .filter(v -> MailFolderBoxEnum.SEND.getKey().equals(v.getIsInto())).map(BpFollowUpRecordRespVo::getRecordId)
                .collect(Collectors.toSet());
        Map<Long, List<MailContactsDto>> mailAddressMap = new HashMap<>();
        if (CollUtil.isNotEmpty(sendMailIds)) {
            List<MailContactsDto> sendMailContacts = remoteMailContactsService.getContactAddressByMailIds(Lists.newArrayList(sendMailIds)).getData();
            mailAddressMap = sendMailContacts.stream().collect(groupingBy(MailContactsDto::getMailId));
        }
        for (BpFollowUpRecordRespVo respVo : records) {
            if (!FollowUpRdTypeEnum.MAIL_RECORD.getVal().equals(respVo.getRecordType())) {
                continue;
            }
            Set<String> contactNames = Sets.newHashSet();
            if (MailFolderBoxEnum.INBOX.getKey().equals(respVo.getIsInto())) {
                for (SysContact sysContact : sysContacts) {
                    if (CharSequenceUtil.isNotBlank(sysContact.getCommonMail()) && sysContact.getCommonMail().equals(respVo.getUserInfo())) {
                        contactNames.add(sysContact.getContactName());
                    }
                    if (CharSequenceUtil.isNotBlank(sysContact.getAlternativeMail()) && sysContact.getAlternativeMail().equals(respVo.getUserInfo())) {
                        contactNames.add(sysContact.getContactName());
                    }
                }
            } else {
                if (mailAddressMap.containsKey(respVo.getRecordId())) {
                    List<MailContactsDto> mailSendContacts = mailAddressMap.get(respVo.getRecordId());
                    for (MailContactsDto receiveContact : mailSendContacts) {
                        for (SysContact sysContact : sysContacts) {
                            if (CharSequenceUtil.isNotBlank(sysContact.getCommonMail()) && sysContact.getCommonMail().equals(receiveContact.getContactAddress())) {
                                contactNames.add(sysContact.getContactName());
                            }
                            if (CharSequenceUtil.isNotBlank(sysContact.getAlternativeMail()) && sysContact.getAlternativeMail().equals(receiveContact.getContactAddress())) {
                                contactNames.add(sysContact.getContactName());
                            }
                        }
                    }
                }
            }
            respVo.setContactName(String.join("、", contactNames));
        }
    }


    /**
     * 根据档案类型分页查询档案信息
     *
     * @param archiveReqVo 档案信息 分页查询参数
     * @return 档案信息 分页查询结果
     */
    public Page<CommonArchiveInfo> getArchivesByType(CommonArchiveReqVo archiveReqVo) {
        Integer archiveType = archiveReqVo.getArchivesType();
        Page<CommonArchiveInfo> commonArchiveInfoPage = Page.of(archiveReqVo.getPageNum(), archiveReqVo.getPageSize());
        List<CommonArchiveInfo> commonArchiveInfos = Lists.newArrayList();
        if (BizSourceBillTypeEnum.CUSTOMER.getValue().equals(archiveType)) {
            CrmCustomerBaseDynamicDataPageSelVo reqVo = BeanUtil.copyProperties(archiveReqVo, CrmCustomerBaseDynamicDataPageSelVo.class);
            Page<CrmCustomerListVo> page = crmCustomerBaseService.dynamicDataPage(reqVo).getData();
            List<CrmCustomerListVo> pageRecords = page.getRecords();
            if (CollUtil.isNotEmpty(pageRecords)) {
                pageRecords.forEach(v -> {
                    CommonArchiveInfo commonArchiveInfo = new CommonArchiveInfo();
                    commonArchiveInfo.setSourceBillType(archiveType);
                    commonArchiveInfo.setArchivesId(v.getCustomerId());
                    commonArchiveInfo.setArchivesName(v.getCustomerName());
                    commonArchiveInfo.setArchivesCode(v.getCustomerCode());
                    commonArchiveInfos.add(commonArchiveInfo);
                });
                BeanUtil.copyProperties(page, commonArchiveInfoPage);
                commonArchiveInfoPage.setRecords(commonArchiveInfos);
            }
            return commonArchiveInfoPage;
        } else if (BizSourceBillTypeEnum.SUPPLIER.getValue().equals(archiveType)) {
            BpSupplierArchivesReqVo reqVo = BeanUtil.copyProperties(archiveReqVo, BpSupplierArchivesReqVo.class);
            Page<BpSupplierArchivesListPageVo> page = supplierArchivesService.findList(reqVo).getData();
            List<BpSupplierArchivesListPageVo> pageRecords = page.getRecords();
            if (CollUtil.isNotEmpty(pageRecords)) {
                pageRecords.forEach(v -> {
                    CommonArchiveInfo commonArchiveInfo = new CommonArchiveInfo();
                    commonArchiveInfo.setSourceBillType(archiveType);
                    commonArchiveInfo.setArchivesId(v.getSupplierId());
                    commonArchiveInfo.setArchivesName(v.getSupplierName());
                    commonArchiveInfo.setArchivesCode(v.getSupplierCode());
                    commonArchiveInfos.add(commonArchiveInfo);
                });
                BeanUtil.copyProperties(page, commonArchiveInfoPage);
                commonArchiveInfoPage.setRecords(commonArchiveInfos);
            }
            return commonArchiveInfoPage;
        } else if (BizSourceBillTypeEnum.CARRIER.getValue().equals(archiveType)) {
            BpCarrierArchivesReqVo reqVo = BeanUtil.copyProperties(archiveReqVo, BpCarrierArchivesReqVo.class);
            Page<BpCarrierArchivesListPageVo> page = carrierArchivesService.findList(reqVo).getData();
            List<BpCarrierArchivesListPageVo> pageRecords = page.getRecords();
            if (CollUtil.isNotEmpty(pageRecords)) {
                pageRecords.forEach(v -> {
                    CommonArchiveInfo commonArchiveInfo = new CommonArchiveInfo();
                    commonArchiveInfo.setSourceBillType(archiveType);
                    commonArchiveInfo.setArchivesId(v.getCarrierId());
                    commonArchiveInfo.setArchivesName(v.getCarrierName());
                    commonArchiveInfo.setArchivesCode(v.getCarrierCode());
                    commonArchiveInfos.add(commonArchiveInfo);
                });
                BeanUtil.copyProperties(page, commonArchiveInfoPage);
                commonArchiveInfoPage.setRecords(commonArchiveInfos);
            }
            return commonArchiveInfoPage;
        } else if (BizSourceBillTypeEnum.CORRESPONDENT.getValue().equals(archiveType)) {
            BpDealingsArchivesReqVo reqVo = BeanUtil.copyProperties(archiveReqVo, BpDealingsArchivesReqVo.class);
            Page<BpDealingsArchivesListPageVo> page = dealingsArchivesService.findList(reqVo).getData();
            List<BpDealingsArchivesListPageVo> pageRecords = page.getRecords();
            if (CollUtil.isNotEmpty(pageRecords)) {
                pageRecords.forEach(v -> {
                    CommonArchiveInfo commonArchiveInfo = new CommonArchiveInfo();
                    commonArchiveInfo.setSourceBillType(archiveType);
                    commonArchiveInfo.setArchivesId(v.getDealingsId());
                    commonArchiveInfo.setArchivesName(v.getDealingsName());
                    commonArchiveInfo.setArchivesCode(v.getDealingsCode());
                    commonArchiveInfos.add(commonArchiveInfo);
                });
                BeanUtil.copyProperties(page, commonArchiveInfoPage);
                commonArchiveInfoPage.setRecords(commonArchiveInfos);
            }
            return commonArchiveInfoPage;
        }
        return Page.of(archiveReqVo.getPageNum(), archiveReqVo.getPageSize());
    }

}


