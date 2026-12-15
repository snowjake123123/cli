package com.huake.erp.common.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.collect.Sets;
import com.huake.erp.bp.entity.BpCarrierArchivesBase;
import com.huake.erp.bp.entity.BpChargeUser;
import com.huake.erp.bp.entity.BpDealingsArchivesBase;
import com.huake.erp.bp.entity.BpSupplierArchivesBase;
import com.huake.erp.bp.enums.BpStatusTypeEnum;
import com.huake.erp.bp.service.BpCarrierArchivesService;
import com.huake.erp.bp.service.BpChargeUserService;
import com.huake.erp.bp.service.BpDealingsArchivesService;
import com.huake.erp.bp.service.BpSupplierArchivesService;
import com.huake.erp.bp.vo.resp.BpChargeUserRespVo;
import com.huake.erp.business.enums.BusinessPartnerEnum;
import com.huake.erp.common.MailTipConstants;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.vo.BusinessMailTipResultVo;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.enums.CustomerStatusEnum;
import com.huake.erp.crm.service.CrmChargeUserService;
import com.huake.erp.crm.service.CrmCustomerBaseService;
import com.huake.erp.crm.vo.resp.BusinessArchiveRespVo;
import com.huake.erp.crm.vo.resp.CrmChargeUserVo;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.mail.api.feign.RemoteMailAccountSettingService;
import com.huake.erp.mail.api.dto.MailAccountSettingDto;
import com.huake.erp.mail.api.enums.MailSettingTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysContact;
import com.huake.erp.system.service.SysContactService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 疑似建档逻辑
 *
 * @author xiaokang
 * @since 2024-10-29
 */
@Service
@Slf4j
public class SuspectedArchiveHelper {

    @Resource
    private SysContactService sysContactService;
    @Resource
    private RemoteMailAccountSettingService remoteMailAccountSettingService;
    @Resource
    private CrmCustomerBaseService crmCustomerBaseService;
    @Resource
    private CrmChargeUserService crmChargeUserService;
    @Resource
    private BpSupplierArchivesService bpSupplierArchivesService;
    @Resource
    private BpCarrierArchivesService bpCarrierArchivesService;
    @Resource
    private BpDealingsArchivesService bpDealingsArchivesService;
    @Resource
    private BpChargeUserService bpChargeUserService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private MessageSource messageSource;

    /**
     * 没有联系人分支
     *
     * @param settingTypeMap 邮箱设置map限制建档、建档例外等配置
     * @param tipResultVo    提示
     * @param finalMailList  待处理的邮箱地址+邮箱域名
     * @param mailSuffixList 邮箱域名
     * @return #{@link BusinessMailTipResultVo}
     */
    public BusinessMailTipResultVo noContactBranch(Map<Integer, List<MailAccountSettingDto>> settingTypeMap,
                                                   BusinessMailTipResultVo tipResultVo,
                                                   Set<String> finalMailList,
                                                   List<String> mailSuffixList) {
        tipResultVo.addLog("未匹配到该邮箱地址的联系人信息,开始匹配邮箱尾缀");
        // 邮箱尾缀存在于建档例外 提示：此邮件尚未建档，请及时建档跟进
        if (settingTypeMap.containsKey(MailSettingTypeEnum.EXCEPTION.getKey())) {
            List<MailAccountSettingDto> accountSettings = settingTypeMap.get(MailSettingTypeEnum.EXCEPTION.getKey());
            List<String> setAccounts = mailSuffixList.stream().filter(mailSuffix ->
                    accountSettings.stream().anyMatch(accountSetting -> accountSetting.getMailAccount().equals(mailSuffix))).toList();
            String tipLog = CharSequenceUtil.format("邮箱尾缀 {} 在建档例外, 提示：{}", setAccounts, MailTipConstants.UN_ARCHIVE);
            log.info(tipLog);
            tipResultVo.addLog(tipLog);
            addUnArchiveTip(tipResultVo, setAccounts);
        } else {
            // 判断邮箱尾缀是否有疑似建档 如果没有疑似建档 提示：此邮件尚未建档，请及时建档跟进
            List<SysContact> domainContacts = sysContactService.searchContactByMailDomain(mailSuffixList);
            if (CollUtil.isEmpty(domainContacts)) {
                String tipLog = CharSequenceUtil.format("邮箱尾缀 {} 未匹配到建档档案, 提示：{}", mailSuffixList, MailTipConstants.UN_ARCHIVE);
                log.info(tipLog);
                tipResultVo.addLog(tipLog);
                addUnArchiveTip(tipResultVo, mailSuffixList);
            } else {
                // 匹配到邮箱域名存在已建档档案
                suspectedArchive(domainContacts, finalMailList, tipResultVo);
            }
        }
        return tipResultVo;
    }

    /**
     * 疑似建档提示
     *
     * @param contacts      联系人信息
     * @param finalMailList 查询邮箱信息
     */
    private void suspectedArchive(List<SysContact> contacts, Set<String> finalMailList, BusinessMailTipResultVo tipResultVo) {
        Set<BusinessArchiveRespVo> result = Sets.newHashSet();
        Map<String, Set<String>> archiveMailMap = getArchiveMailMap(contacts, finalMailList);
        // 客户数据判断
        List<Long> customerIds = contacts.stream()
                .filter(contact -> BusinessPartnerEnum.CUSTOMER.getModuleName().equals(contact.getModuleName()))
                .map(SysContact::getModuleId)
                .toList();

        Locale locale = UserLocaleContextHolder.getLocale();
        // 包含了客户档案
        if (CollUtil.isNotEmpty(customerIds)) {
            // 查询匹配到的客户 不含被合并的客户
            List<CrmCustomerBase> customerBaseList = crmCustomerBaseService.getNotContainMergerCustomerByCustomerIds(customerIds);
            if (CollUtil.isNotEmpty(customerBaseList)) {
                customerIds = customerBaseList.stream().map(CrmCustomerBase::getCustomerId).toList();
                List<CrmChargeUserVo> crmChargeUserList = crmChargeUserService.getCrmChargeUserByCustomIds(customerIds);
                Map<Long, List<CrmChargeUserVo>> customerChargeMap = crmChargeUserList.stream().collect(Collectors.groupingBy(CrmChargeUserVo::getCustomerId));
                for (CrmCustomerBase customerBase : customerBaseList) {
                    Long customerId = customerBase.getCustomerId();
                    String customerName = customerBase.getCustomerName();
                    List<CrmChargeUserVo> chargeUserVos = customerChargeMap.getOrDefault(customerId, new ArrayList<>());
                    String chargeUserNames = chargeUserVos.stream().map(CrmChargeUserVo::getRealName).collect(Collectors.joining(StrPool.COMMA));
                    // 如果在公海池
                    if (CustomerStatusEnum.PUBLIC.getValue().equals(customerBase.getCustomerStatus())) {
                        String location = i18nConverter.convertConstant(CustomerStatusEnum.PUBLIC.getI18nKey(), locale);
                        String suspectedTip = messageSource.getMessage(MailTipConstants.SUSPECTED_ARCHIVE_PUBLIC, new Object[]{location, customerName}, locale);
                        BusinessArchiveRespVo tipRespVo = new BusinessArchiveRespVo(customerId, customerName,
                                BusinessPartnerEnum.CUSTOMER.getValue(), location, suspectedTip);
                        addArchiveTip(tipResultVo, archiveMailMap, BusinessPartnerEnum.CUSTOMER, customerId, tipRespVo, result);
                        continue;
                    }
                    String customerPosition = getCustomerPosition(customerBase);
                    String suspectedTip = getSuspectedArchive(customerName, customerPosition, chargeUserNames);
                    BusinessArchiveRespVo tipRespVo = new BusinessArchiveRespVo(customerId, customerName,
                            BusinessPartnerEnum.CUSTOMER.getValue(), customerPosition, suspectedTip);
                    addArchiveTip(tipResultVo, archiveMailMap, BusinessPartnerEnum.CUSTOMER, customerId, tipRespVo, result);
                }
            }
        }
        // 业务伙伴判断
        List<Long> partnersIds = contacts.stream()
                .filter(contact -> !BusinessPartnerEnum.CUSTOMER.getModuleName().equals(contact.getModuleName()))
                .map(SysContact::getModuleId)
                .toList();


        List<BpChargeUserRespVo> bpChargeUserList = bpChargeUserService.getChargeUserByObjIds(partnersIds);
        // 包含了业务伙伴
        if (CollUtil.isNotEmpty(bpChargeUserList)) {
            // 供货商
            List<Long> supplierIds = contacts.stream()
                    .filter(contact -> BusinessPartnerEnum.SUPPLIER.getModuleName().equals(contact.getModuleName()))
                    .map(SysContact::getModuleId)
                    .toList();
            List<BusinessArchiveRespVo> supplierTips = getSupplierTipMessage(bpChargeUserList, supplierIds);
            supplierTips.forEach(tip -> addArchiveTip(tipResultVo, archiveMailMap, BusinessPartnerEnum.SUPPLIER, tip.getId(), tip, result));

            // 承运商
            List<Long> carrierIds = contacts.stream()
                    .filter(contact -> BusinessPartnerEnum.CARRIER.getModuleName().equals(contact.getModuleName()))
                    .map(SysContact::getModuleId)
                    .toList();
            List<BusinessArchiveRespVo> carrierTips = getCarrierArchivesTipMessage(bpChargeUserList, carrierIds);
            carrierTips.forEach(tip -> addArchiveTip(tipResultVo, archiveMailMap, BusinessPartnerEnum.CARRIER, tip.getId(), tip, result));

            List<Long> dealingsCompanyIds = contacts.stream()
                    .filter(contact -> BusinessPartnerEnum.DEALINGS.getModuleName().equals(contact.getModuleName()))
                    .map(SysContact::getModuleId)
                    .toList();
            // 服务商
            List<BusinessArchiveRespVo> dealingsCompanyTips = getDealingsCompanyTipMessage(bpChargeUserList, dealingsCompanyIds);
            dealingsCompanyTips.forEach(tip -> addArchiveTip(tipResultVo, archiveMailMap, BusinessPartnerEnum.DEALINGS, tip.getId(), tip, result));
        }
        if (CollUtil.isEmpty(result)) {
            String tipLog = CharSequenceUtil.format("mail tips param {}, 联系人信息：{}，有联系人无档案信息", finalMailList, contacts);
            log.info(tipLog);
            tipResultVo.addLog(tipLog);
        }
    }

    /**
     * 服务商提示信息
     *
     * @param bpChargeUserList   业务伙伴分管人信息
     * @param dealingsCompanyIds 服务商id信息
     * @return 服务商的提示信息
     */
    private List<BusinessArchiveRespVo> getDealingsCompanyTipMessage(List<BpChargeUserRespVo> bpChargeUserList, List<Long> dealingsCompanyIds) {
        List<BusinessArchiveRespVo> result = Lists.newArrayList();
        if (CollUtil.isEmpty(dealingsCompanyIds)) {
            return result;
        }
        Map<Long, List<BpChargeUserRespVo>> partnerChargeUserMap = bpChargeUserList.stream()
                .collect(Collectors.groupingBy(BpChargeUser::getObjId));
        List<BpDealingsArchivesBase> bpDealingsArchivesBases = bpDealingsArchivesService.listByIds(dealingsCompanyIds);
        for (BpDealingsArchivesBase company : bpDealingsArchivesBases) {
            List<BpChargeUserRespVo> chargeUserList = partnerChargeUserMap.get(company.getDealingsId());
            String chargeUserNames = chargeUserList.stream().map(BpChargeUserRespVo::getChargeUserName).collect(Collectors.joining(StrPool.COMMA));
            String carrierPosition = getDealingsPosition(company);
            String suspectedTip = getSuspectedArchive(company.getDealingsName(), carrierPosition, chargeUserNames);
            BusinessArchiveRespVo tipRespVo = new BusinessArchiveRespVo(company.getDealingsId(), company.getDealingsName(), BusinessPartnerEnum.DEALINGS.getValue(), "", suspectedTip);
            result.add(tipRespVo);
        }
        return result;
    }

    /**
     * 承运商提示信息
     *
     * @param bpChargeUserList   业务伙伴分管人信息
     * @param carrierArchivesIds 承运商id信息
     * @return 承运商的提示信息
     */
    private List<BusinessArchiveRespVo> getCarrierArchivesTipMessage(List<BpChargeUserRespVo> bpChargeUserList, List<Long> carrierArchivesIds) {
        List<BusinessArchiveRespVo> result = Lists.newArrayList();
        if (CollUtil.isEmpty(bpChargeUserList) || CollUtil.isEmpty(carrierArchivesIds)) {
            return result;
        }
        Map<Long, List<BpChargeUserRespVo>> partnerChargeUserMap = bpChargeUserList.stream()
                .collect(Collectors.groupingBy(BpChargeUser::getObjId));
        List<BpCarrierArchivesBase> bpSupplierArchivesBases = bpCarrierArchivesService.listByIds(carrierArchivesIds);
        for (BpCarrierArchivesBase carrier : bpSupplierArchivesBases) {
            List<BpChargeUserRespVo> chargeUserList = partnerChargeUserMap.get(carrier.getCarrierId());
            String chargeUserNames = chargeUserList.stream().map(BpChargeUserRespVo::getChargeUserName).collect(Collectors.joining(StrPool.COMMA));
            String carrierPosition = getCarrierPosition(carrier);
            String suspectedTip = getSuspectedArchive(carrier.getCarrierName(), carrierPosition, chargeUserNames);
            BusinessArchiveRespVo tipRespVo = new BusinessArchiveRespVo(carrier.getCarrierId(), carrier.getCarrierName(), BusinessPartnerEnum.CARRIER.getValue(), "", suspectedTip);
            result.add(tipRespVo);
        }
        return result;
    }

    /**
     * 供货商提示信息
     *
     * @param bpChargeUserList 业务伙伴分管人信息
     * @param supplierIds      业务伙伴id信息
     * @return 供货商的提示信息
     */
    private List<BusinessArchiveRespVo> getSupplierTipMessage(List<BpChargeUserRespVo> bpChargeUserList, List<Long> supplierIds) {
        List<BusinessArchiveRespVo> result = Lists.newArrayList();
        if (CollUtil.isEmpty(bpChargeUserList) || CollUtil.isEmpty(supplierIds)) {
            return result;
        }
        Map<Long, List<BpChargeUserRespVo>> partnerChargeUserMap = bpChargeUserList.stream().collect(Collectors.groupingBy(BpChargeUser::getObjId));
        List<BpSupplierArchivesBase> bpSupplierArchivesBases = bpSupplierArchivesService.listByIds(supplierIds);
        for (BpSupplierArchivesBase supplier : bpSupplierArchivesBases) {
            List<BpChargeUserRespVo> chargeUserList = partnerChargeUserMap.get(supplier.getSupplierId());
            String chargeUserNames = chargeUserList.stream().map(BpChargeUserRespVo::getChargeUserName).collect(Collectors.joining(StrPool.COMMA));
            String customerPosition = getSupplierPosition(supplier);
            String suspectedTip = getSuspectedArchive(supplier.getSupplierName(), customerPosition, chargeUserNames);
            BusinessArchiveRespVo tipRespVo = new BusinessArchiveRespVo(supplier.getSupplierId(), supplier.getSupplierName(), BusinessPartnerEnum.SUPPLIER.getValue(), "", suspectedTip);
            result.add(tipRespVo);
        }
        return result;
    }

    /**
     * 获取客户档案位置
     *
     * @param crmCustomerBase 客户信息
     */
    public String getCustomerPosition(CrmCustomerBase crmCustomerBase) {
        Locale locale = UserLocaleContextHolder.getLocale();
        if (crmCustomerBase.isRecycle()) {
            return i18nConverter.convertConstant(MailTipConstants.CUSTOMER_RECYCLE_LOCATION, locale);
        }

        return i18nConverter.convertConstant(CustomerStatusEnum.getEnumByValue(crmCustomerBase.getCustomerStatus()).getI18nKey(), locale);
    }

    /**
     * 获取供货商档案位置
     *
     * @param supplierArchivesBase 供货商
     */
    public String getSupplierPosition(BpSupplierArchivesBase supplierArchivesBase) {
        Locale locale = UserLocaleContextHolder.getLocale();
        if (BpStatusTypeEnum.RECYCLE_BIN.getVal().equals(supplierArchivesBase.getStatus())) {
            return i18nConverter.convertConstant(MailTipConstants.SUPPLIER_ARCHIVES_RECYCLE_LOCATION, locale);
        }
        return i18nConverter.convertConstant(BusinessPartnerEnum.SUPPLIER.getI18nKey(), locale);
    }

    /**
     * 获取承运商档案位置
     *
     * @param carrierArchivesBase 承运商
     */
    public String getCarrierPosition(BpCarrierArchivesBase carrierArchivesBase) {
        Locale locale = UserLocaleContextHolder.getLocale();
        if (BpStatusTypeEnum.RECYCLE_BIN.getVal().equals(carrierArchivesBase.getStatus())) {
            return i18nConverter.convertConstant(MailTipConstants.CARRIER_ARCHIVES_RECYCLE_LOCATION, locale);
        }
        return i18nConverter.convertConstant(BusinessPartnerEnum.CARRIER.getI18nKey(), locale);
    }

    /**
     * 获取服务商档案位置
     *
     * @param dealingsArchivesBase 服务商
     */
    public String getDealingsPosition(BpDealingsArchivesBase dealingsArchivesBase) {
        Locale locale = UserLocaleContextHolder.getLocale();
        if (BpStatusTypeEnum.RECYCLE_BIN.getVal().equals(dealingsArchivesBase.getStatus())) {
            return i18nConverter.convertConstant(MailTipConstants.SERVICE_ARCHIVES_RECYCLE_LOCATION, locale);
        }
        return i18nConverter.convertConstant(BusinessPartnerEnum.DEALINGS.getI18nKey(), locale);
    }

    private void addUnArchiveTip(BusinessMailTipResultVo tipResultVo, List<String> mailSuffixList) {
        String msg = i18nConverter.convertConstant(MailTipConstants.UN_ARCHIVE, UserLocaleContextHolder.getLocale());
        mailSuffixList.forEach(mail -> tipResultVo.addArchiveTip(mail, new BusinessArchiveRespVo(msg)));
    }

    private Map<String, Set<String>> getArchiveMailMap(List<SysContact> contacts, Set<String> finalMailList) {
        Map<String, Set<String>> archiveMailMap = Maps.newHashMap();
        if (CollUtil.isEmpty(contacts)) {
            return archiveMailMap;
        }
        contacts.forEach(contact -> {
            Set<String> mails = getContactMails(contact, finalMailList);
            if (CollUtil.isNotEmpty(mails)) {
                archiveMailMap.computeIfAbsent(getArchiveKey(contact.getModuleName(), contact.getModuleId()), key -> Sets.newHashSet()).addAll(mails);
            }
        });
        return archiveMailMap;
    }

    private Set<String> getContactMails(SysContact contact, Set<String> finalMailList) {
        Set<String> mails = Sets.newHashSet();
        addMailSuffix(mails, contact.getCommonMailDomain(), finalMailList);
        addMailSuffix(mails, contact.getAlternativeMailDomain(), finalMailList);
        addMailSuffix(mails, getMailSuffix(contact.getCommonMail()), finalMailList);
        addMailSuffix(mails, getMailSuffix(contact.getAlternativeMail()), finalMailList);
        return mails;
    }

    private void addMailSuffix(Set<String> mails, String mailSuffix, Set<String> finalMailList) {
        if (CharSequenceUtil.isBlank(mailSuffix)) {
            return;
        }
        String suffix = mailSuffix.toLowerCase();
        if (finalMailList.contains(suffix)) {
            mails.add(suffix);
        }
    }

    private String getMailSuffix(String mail) {
        if (CharSequenceUtil.isBlank(mail) || !mail.contains(StrPool.AT)) {
            return null;
        }
        return mail.substring(mail.indexOf(StrPool.AT));
    }

    private void addArchiveTip(BusinessMailTipResultVo tipResultVo,
                               Map<String, Set<String>> archiveMailMap,
                               BusinessPartnerEnum partnerEnum,
                               Long archiveId,
                               BusinessArchiveRespVo tipRespVo,
                               Set<BusinessArchiveRespVo> result) {
        Set<String> mails = archiveMailMap.get(getArchiveKey(partnerEnum.getModuleName(), archiveId));
        if (CollUtil.isEmpty(mails)) {
            return;
        }
        result.add(tipRespVo);
        mails.forEach(mail -> tipResultVo.addArchiveTip(mail, tipRespVo));
    }

    private String getArchiveKey(String moduleName, Long moduleId) {
        return moduleName + StrPool.COLON + moduleId;
    }

    /**
     * 根据邮箱地址和邮箱域名查询设置信息
     *
     * @param finalMailList 邮件地址+邮件尾缀列表
     * @return #{@link Map}
     */
    public Map<Integer, List<MailAccountSettingDto>> getSettingMapByMailAndDomain(Set<String> finalMailList) {
        // 邮箱例外和限制建档邮箱
        BaseResult<List<MailAccountSettingDto>> baseResult = remoteMailAccountSettingService.queryByMailAccounts(finalMailList);
        if (!baseResult.isSuccess()) {
            // 仅接口调用失败时打error日志
            log.error("调用远程接口查询邮箱配置失败, finalMailList: {} baseResult: {}", finalMailList, baseResult);
            return Maps.newHashMap();
        }
        if (CollUtil.isEmpty(baseResult.getData())) {
            // 无数据时打info日志，而非error
            log.info("未查询到 {} 对应的邮箱配置记录（组织ID：{}）", finalMailList, SecurityUtil.getUser().getOrgId());
            return Maps.newHashMap();
        }
        List<MailAccountSettingDto> mailAccountSettings = baseResult.getData();
        return mailAccountSettings.stream().collect(Collectors.groupingBy(MailAccountSettingDto::getType));
    }

    /**
     * 获取组装信息
     *
     * @param customerName     客户名称
     * @param customerPosition
     * @param chargeUserNames
     * @return
     */
    private String getSuspectedArchive(String customerName, String customerPosition, String chargeUserNames) {
        Locale locale = UserLocaleContextHolder.getLocale();
        if (CharSequenceUtil.isBlank(chargeUserNames)) {
            return messageSource.getMessage(MailTipConstants.SUSPECTED_ARCHIVE_NO_CHARGE_USER, new Object[]{customerPosition, customerName}, locale);
        }
//        return CharSequenceUtil.format(MailTipConstants.SUSPECTED_ARCHIVE, position, name, chargeUserNames);
        return messageSource.getMessage(MailTipConstants.SUSPECTED_ARCHIVE, new Object[]{customerPosition, customerName, chargeUserNames}, locale);
    }

}
