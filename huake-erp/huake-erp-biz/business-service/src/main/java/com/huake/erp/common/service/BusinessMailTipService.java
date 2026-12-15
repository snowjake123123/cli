package com.huake.erp.common.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.collection.ListUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import com.google.common.collect.Lists;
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
import com.huake.erp.common.vo.BusinessMailTipResultVo;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.enums.CustomerStatusEnum;
import com.huake.erp.crm.service.CrmChargeUserService;
import com.huake.erp.crm.service.CrmCustomerBaseService;
import com.huake.erp.crm.vo.resp.BusinessArchiveRespVo;
import com.huake.erp.crm.vo.resp.CrmChargeUserVo;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.mail.api.dto.MailAccountSettingDto;
import com.huake.erp.mail.api.enums.MailSettingTypeEnum;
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
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 邮件建档提示服务类
 *
 * @author xiaokang
 * @since 2024-10-29
 */
@Service
@Slf4j
public class BusinessMailTipService {

    @Resource
    private SysContactService sysContactService;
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
    private SuspectedArchiveHelper suspectedArchiveHelper;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private MessageSource messageSource;


    /**
     * 根据输入邮箱地址获取建档提示文案
     *
     * @param mailList 输入邮箱地址
     * @return #{@link BusinessMailTipResultVo}
     */
    public BusinessMailTipResultVo getMailTip(Set<String> mailList) {
        log.info("mail tips param {}", mailList);
        // 格式化邮箱地址
        mailList = handleFormatMail(mailList);
        BusinessMailTipResultVo tipResultVo = new BusinessMailTipResultVo(mailList);
        if (CollUtil.isEmpty(mailList)) {
            tipResultVo.addLog(i18nConverter.convertConstant(MailTipConstants.EMAIL_ERROR, UserLocaleContextHolder.getLocale()));
            return tipResultVo;
        }
        // 邮箱域名尾缀
        List<String> mailSuffixList = mailList.stream().filter(mail -> mail.contains(StrPool.AT))
                .map(mail -> mail.substring(mail.indexOf(StrPool.AT))).collect(Collectors.toSet()).stream().toList();
        Set<String> finalMailList = Sets.newHashSet(mailList);
        finalMailList.addAll(mailSuffixList);
        // 查询邮件地址是否有建档联系人 建档包括客户、供应商、承运商、服务商4种档案类型
        List<SysContact> mailContacts = sysContactService.searchContactByMails(mailList);
        Map<Integer, List<MailAccountSettingDto>> settingTypeMap = suspectedArchiveHelper.getSettingMapByMailAndDomain(finalMailList);
        // 前置处理 判断是否包含限制建档， 如包含直接返回不提示
        BusinessMailTipResultVo resultVo = preHandle(settingTypeMap, mailList, tipResultVo);
        if (Objects.nonNull(resultVo)) {
            return resultVo;
        }
        try {
            if (CollUtil.isEmpty(mailContacts)) {
                return suspectedArchiveHelper.noContactBranch(settingTypeMap, tipResultVo, finalMailList, mailSuffixList);
            }
//            SecurityUserInfo user = SecurityUtil.getUser();
//            chargeUserArchive(mailContacts, finalMailList, tipResultVo, user.getUserId());
        } finally {
            tipResultVo.sorted();
        }
        return tipResultVo;
    }


    private BusinessMailTipResultVo preHandle(Map<Integer, List<MailAccountSettingDto>> settingTypeMap, Set<String> mailList, BusinessMailTipResultVo tipResultVo) {
        // 1、邮箱存在于黑名单 不提示，只记录日志
        if (settingTypeMap.containsKey(MailSettingTypeEnum.BLACK.getKey())) {
            String tipLog = CharSequenceUtil.format("mail tips param {}, 邮箱属于黑名单，不提示，只记录日志", mailList);

            tipResultVo.addLog(tipLog);
            return tipResultVo;
        }
        // 2.邮箱存在于限制建档列表 不提示
        if (settingTypeMap.containsKey(MailSettingTypeEnum.RESTRICT.getKey())) {
            String tipLog = CharSequenceUtil.format("mail tips param {}, 属于限制建档邮件不提示", mailList);
            log.info(tipLog);
            tipResultVo.addLog(tipLog);
            return tipResultVo;
        }
        return null;
    }

    /**
     * 分管人提示
     *
     * @param contacts      联系人信息
     * @param finalMailList 查询邮箱信息
     */
    private void chargeUserArchive(List<SysContact> contacts, Set<String> finalMailList, BusinessMailTipResultVo tipResultVo, Long userId) {
        Set<BusinessArchiveRespVo> result = Sets.newHashSet();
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
                        String customerPosition = suspectedArchiveHelper.getCustomerPosition(customerBase);
                        List<CrmChargeUserVo> chargeUserVos = customerChargeMap.getOrDefault(customerId, new ArrayList<>());
                        // 没有分管人的场景
                        BusinessPartnerEnum partnerEnum = BusinessPartnerEnum.CUSTOMER;
                        if (CollUtil.isEmpty(chargeUserVos)) {
                            if (customerBase.isRecycle()) {
                                String location = i18nConverter.convertConstant(partnerEnum.getI18nKey(), locale);
                                String suspectedTip = messageSource.getMessage(MailTipConstants.ARCHIVE_IN_RECYCLE, new Object[]{location, customerName}, locale);
                                BusinessArchiveRespVo tipRespVo = new BusinessArchiveRespVo(customerId, customerName, partnerEnum.getValue(), suspectedTip,
                                        customerPosition, MailTipConstants.CUSTOMER_RECYCLE);
                                result.add(tipRespVo);
                                continue;
                            } else {
                                if (CustomerStatusEnum.BLACK_LIST.getValue().equals(customerBase.getCustomerStatus())) {
                                    String suspectedTip = messageSource.getMessage(MailTipConstants.ARCHIVE_IN_BLACK, new Object[]{customerName}, locale);
                                    String location = i18nConverter.convertConstant(CustomerStatusEnum.BLACK_LIST.getI18nKey(), locale);
                                    BusinessArchiveRespVo tipRespVo = new BusinessArchiveRespVo(customerId, customerName,
                                            partnerEnum.getValue(), suspectedTip, location, MailTipConstants.CUSTOMER_BLACK);
                                    result.add(tipRespVo);
                                    continue;
                                }
                                if (CustomerStatusEnum.CUSTOMER_POOL.getValue().equals(customerBase.getCustomerStatus())) {
                                    String suspectedTip = messageSource.getMessage(MailTipConstants.ARCHIVE_IN_POOL, new Object[]{customerName}, locale);
                                    String location = i18nConverter.convertConstant(CustomerStatusEnum.CUSTOMER_POOL.getI18nKey(), locale);
                                    BusinessArchiveRespVo tipRespVo = new BusinessArchiveRespVo(customerId, customerName, partnerEnum.getValue(), suspectedTip,
                                            location, MailTipConstants.CUSTOMER_SILENT);
                                    result.add(tipRespVo);
                                    continue;
                                }
                                if (CustomerStatusEnum.PUBLIC.getValue().equals(customerBase.getCustomerStatus())) {
                                    String suspectedTip = messageSource.getMessage(MailTipConstants.ARCHIVE_IN_PUBLIC, new Object[]{customerName}, locale);
                                    String location = i18nConverter.convertConstant(CustomerStatusEnum.PUBLIC.getI18nKey(), locale);
                                    BusinessArchiveRespVo tipRespVo = new BusinessArchiveRespVo(customerId, customerName, partnerEnum.getValue(),
                                            suspectedTip, location, MailTipConstants.CUSTOMER_PUBLIC);
                                    result.add(tipRespVo);
                                    continue;
                                }
                            }
                        }
                        List<Long> chargeUserIds = chargeUserVos.stream().map(CrmChargeUserVo::getUserId).toList();
                        if (customerBase.isRecycle()) {
                            String location = i18nConverter.convertConstant(partnerEnum.getI18nKey(), locale);
                            String suspectedTip = messageSource.getMessage(MailTipConstants.ARCHIVE_IN_RECYCLE, new Object[]{location, customerBase.getCustomerName()}, locale);
                            BusinessArchiveRespVo tipRespVo = new BusinessArchiveRespVo(customerBase.getCustomerId(), customerName,
                                    partnerEnum.getValue(), suspectedTip, customerPosition, MailTipConstants.CUSTOMER_RECYCLE);
                            result.add(tipRespVo);
                            continue;
                        }
                        // 如果当前用户是分管人，则不提示 但是记录日志
                        if (chargeUserIds.contains(userId)) {
                            String suspectedTip = CharSequenceUtil.format(MailTipConstants.CHARGE_USER_CONTAIN_SELF, customerBase.getCustomerCode(), customerPosition);
                            tipResultVo.addLog(suspectedTip);
                        } else {
                            String chargeUserNames = chargeUserVos.stream().map(CrmChargeUserVo::getRealName).collect(Collectors.joining(StrPool.COMMA));
                            String location = i18nConverter.convertConstant(partnerEnum.getI18nKey(), locale);
                            String suspectedTip = messageSource.getMessage(MailTipConstants.CHARGE_USER_NOT_CONTAIN_SELF, new Object[]{location, customerName, chargeUserNames}, locale);
                            BusinessArchiveRespVo tipRespVo = new BusinessArchiveRespVo(customerId, partnerEnum.getValue(), suspectedTip);
                            result.add(tipRespVo);
                        }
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
            if (CollUtil.isEmpty(bpChargeUserList)) {
                return;
            }
            // 供货商
            List<Long> supplierIds = contacts.stream()
                    .filter(contact -> BusinessPartnerEnum.SUPPLIER.getModuleName().equals(contact.getModuleName())).map(SysContact::getModuleId).toList();
            result.addAll(getSupplierChargeMessage(bpChargeUserList, supplierIds, tipResultVo, userId));
            // 承运商
            List<Long> carrierIds = contacts.stream()
                    .filter(contact -> BusinessPartnerEnum.CARRIER.getModuleName().equals(contact.getModuleName())).map(SysContact::getModuleId).toList();
            result.addAll(getCarrierArchivesChargeMessage(bpChargeUserList, carrierIds, tipResultVo, userId));

            List<Long> dealingsCompanyIds = contacts.stream()
                    .filter(contact -> BusinessPartnerEnum.DEALINGS.getModuleName().equals(contact.getModuleName())).map(SysContact::getModuleId).toList();
            // 服务商
            result.addAll(getDealingsCompanyChargeMessage(bpChargeUserList, dealingsCompanyIds, tipResultVo, userId));
            if (CollUtil.isEmpty(result)) {
                String contactNames = contacts.stream().map(SysContact::getContactName).collect(Collectors.joining(StrPool.COMMA));
                String tipLog = CharSequenceUtil.format("mail tips param {}, 联系人信息：{}，有联系人无档案信息", finalMailList, contactNames);
                log.info(tipLog);
                tipResultVo.addLog(tipLog);
        }
    }


    /**
     * 服务商提示信息
     *
     * @param bpChargeUserList   业务伙伴分管人信息
     * @param dealingsCompanyIds 服务商id信息
     * @param tipResultVo        提示vo
     * @param userId             当前用户id
     * @return 服务商的提示信息
     */
    private List<BusinessArchiveRespVo> getDealingsCompanyChargeMessage(List<BpChargeUserRespVo> bpChargeUserList, List<Long> dealingsCompanyIds, BusinessMailTipResultVo tipResultVo, Long userId) {
        List<BusinessArchiveRespVo> result = Lists.newArrayList();
        if (CollUtil.isEmpty(dealingsCompanyIds)) {
            return result;
        }
        Locale locale = UserLocaleContextHolder.getLocale();
        Map<Long, List<BpChargeUserRespVo>> partnerChargeUserMap = bpChargeUserList.stream()
                .collect(Collectors.groupingBy(BpChargeUser::getObjId));
        List<BpDealingsArchivesBase> bpDealingsArchivesBases = bpDealingsArchivesService.listByIds(dealingsCompanyIds);
        for (BpDealingsArchivesBase company : bpDealingsArchivesBases) {
            Long dealingsId = company.getDealingsId();
            String dealingsName = company.getDealingsName();
            List<BpChargeUserRespVo> chargeUserList = partnerChargeUserMap.getOrDefault(dealingsId, new ArrayList<>());
            List<Long> chargeUserIds = chargeUserList.stream().map(BpChargeUserRespVo::getUserId).toList();
            String carrierPosition = suspectedArchiveHelper.getDealingsPosition(company);
            // 如果当前用户是分管人，则不提示 但是记录日志
            BusinessPartnerEnum partnerEnum = BusinessPartnerEnum.DEALINGS;
            if (BpStatusTypeEnum.RECYCLE_BIN.getVal().equals(company.getStatus())) {
                String location = i18nConverter.convertConstant(partnerEnum.getI18nKey(), locale);
                String suspectedTip = messageSource.getMessage(MailTipConstants.ARCHIVE_IN_RECYCLE, new Object[]{location, dealingsName}, locale);
                BusinessArchiveRespVo tipRespVo = new BusinessArchiveRespVo(dealingsId, dealingsName, partnerEnum.getValue(), suspectedTip,
                        BpStatusTypeEnum.RECYCLE_BIN.getDesc(), MailTipConstants.DEALINGS_RECYCLE);
                result.add(tipRespVo);
            }
            if (chargeUserIds.contains(userId)) {
                String suspectedTip = CharSequenceUtil.format(MailTipConstants.CHARGE_USER_CONTAIN_SELF, company.getDealingsCode(), carrierPosition);
                tipResultVo.addLog(suspectedTip);
                return result;
            } else {
                String chargeUserNames = chargeUserList.stream().map(BpChargeUserRespVo::getChargeUserName).collect(Collectors.joining(StrPool.COMMA));
                String location = i18nConverter.convertConstant(partnerEnum.getI18nKey(), locale);
                String suspectedTip = messageSource.getMessage(MailTipConstants.CHARGE_USER_NOT_CONTAIN_SELF, new Object[]{location, dealingsName, chargeUserNames}, locale);
                BusinessArchiveRespVo tipRespVo = new BusinessArchiveRespVo(dealingsId, dealingsName, partnerEnum.getValue(), suspectedTip, "", MailTipConstants.DEALINGS);
                result.add(tipRespVo);
            }
        }
        return result;
    }


    /**
     * 承运商提示信息
     *
     * @param bpChargeUserList   业务伙伴分管人信息
     * @param carrierArchivesIds 承运商id信息
     * @param tipResultVo        提示vo
     * @param userId             当前用户id
     * @return 承运商的提示信息
     */
    private List<BusinessArchiveRespVo> getCarrierArchivesChargeMessage(List<BpChargeUserRespVo> bpChargeUserList, List<Long> carrierArchivesIds, BusinessMailTipResultVo tipResultVo, Long userId) {
        List<BusinessArchiveRespVo> result = Lists.newArrayList();
        if (CollUtil.isEmpty(bpChargeUserList) || CollUtil.isEmpty(carrierArchivesIds)) {
            return result;
        }
        Map<Long, List<BpChargeUserRespVo>> partnerChargeUserMap = bpChargeUserList.stream()
                .collect(Collectors.groupingBy(BpChargeUser::getObjId));
        List<BpCarrierArchivesBase> bpSupplierArchivesBases = bpCarrierArchivesService.listByIds(carrierArchivesIds);
        Locale locale = UserLocaleContextHolder.getLocale();
        for (BpCarrierArchivesBase carrier : bpSupplierArchivesBases) {
            Long carrierId = carrier.getCarrierId();
            String carrierName = carrier.getCarrierName();
            List<BpChargeUserRespVo> chargeUserList = partnerChargeUserMap.getOrDefault(carrierId, new ArrayList<>());
            List<Long> chargeUserIds = chargeUserList.stream().map(BpChargeUserRespVo::getUserId).toList();
            String carrierPosition = suspectedArchiveHelper.getCarrierPosition(carrier);
            // 如果当前用户是分管人，则不提示 但是记录日志
            BusinessPartnerEnum partnerEnum = BusinessPartnerEnum.CARRIER;
            if (BpStatusTypeEnum.RECYCLE_BIN.getVal().equals(carrier.getStatus())) {
                String location = i18nConverter.convertConstant(partnerEnum.getI18nKey(), locale);
                String suspectedTip = messageSource.getMessage(MailTipConstants.ARCHIVE_IN_RECYCLE, new Object[]{location, carrierName}, locale);
                BusinessArchiveRespVo tipRespVo = new BusinessArchiveRespVo(carrierId, carrierName, partnerEnum.getValue(), suspectedTip,
                        BpStatusTypeEnum.RECYCLE_BIN.getDesc(), MailTipConstants.CARRIER_RECYCLE);
                result.add(tipRespVo);
            }
            if (chargeUserIds.contains(userId)) {
                String suspectedTip = messageSource.getMessage(MailTipConstants.CHARGE_USER_NOT_CONTAIN_SELF, new Object[]{carrier.getCarrierCode(), carrierPosition}, locale);
                tipResultVo.addLog(suspectedTip);
                return result;
            } else {
                String chargeUserNames = chargeUserList.stream().map(BpChargeUserRespVo::getChargeUserName).collect(Collectors.joining(StrPool.COMMA));
                String location = i18nConverter.convertConstant(partnerEnum.getI18nKey(), locale);
                String suspectedTip = messageSource.getMessage(MailTipConstants.CHARGE_USER_NOT_CONTAIN_SELF, new Object[]{location, carrierName, chargeUserNames}, locale);
                BusinessArchiveRespVo tipRespVo = new BusinessArchiveRespVo(carrierId, carrierName, partnerEnum.getValue(), suspectedTip, "", MailTipConstants.CARRIER);
                result.add(tipRespVo);
            }
        }
        return result;
    }


    /**
     * 供货商分管人提示信息
     *
     * @param bpChargeUserList 业务伙伴分管人信息
     * @param supplierIds      业务伙伴id信息
     * @param tipResultVo      提示vo
     * @param userId           当前用户id
     * @return 供货商的提示信息
     */
    private List<BusinessArchiveRespVo> getSupplierChargeMessage(List<BpChargeUserRespVo> bpChargeUserList, List<Long> supplierIds, BusinessMailTipResultVo tipResultVo, Long userId) {
        List<BusinessArchiveRespVo> result = Lists.newArrayList();
        if (CollUtil.isEmpty(bpChargeUserList) || CollUtil.isEmpty(supplierIds)) {
            return result;
        }
        Map<Long, List<BpChargeUserRespVo>> partnerChargeUserMap = bpChargeUserList.stream().collect(Collectors.groupingBy(BpChargeUser::getObjId));
        List<BpSupplierArchivesBase> bpSupplierArchivesBases = bpSupplierArchivesService.listByIds(supplierIds);
        Locale locale = UserLocaleContextHolder.getLocale();
        for (BpSupplierArchivesBase supplier : bpSupplierArchivesBases) {
            Long supplierId = supplier.getSupplierId();
            String supplierName = supplier.getSupplierName();
            List<BpChargeUserRespVo> chargeUserList = partnerChargeUserMap.getOrDefault(supplierId, new ArrayList<>());
            List<Long> chargeUserIds = chargeUserList.stream().map(BpChargeUserRespVo::getUserId).toList();
            // 如果当前用户是分管人，则不提示 但是记录日志
            String supplierPosition = suspectedArchiveHelper.getSupplierPosition(supplier);
            BusinessPartnerEnum partnerEnum = BusinessPartnerEnum.SUPPLIER;
            if (BpStatusTypeEnum.RECYCLE_BIN.getVal().equals(supplier.getStatus())) {
                String location = i18nConverter.convertConstant(partnerEnum.getI18nKey(), locale);
                String suspectedTip = messageSource.getMessage(MailTipConstants.ARCHIVE_IN_RECYCLE, new Object[]{location, supplierName}, locale);
                BusinessArchiveRespVo tipRespVo = new BusinessArchiveRespVo(supplierId, supplierName, partnerEnum.getValue(), suspectedTip,
                        BpStatusTypeEnum.RECYCLE_BIN.getDesc(), MailTipConstants.SUPPLIER_RECYCLE);
                result.add(tipRespVo);
            }
            if (chargeUserIds.contains(userId)) {
                String suspectedTip = CharSequenceUtil.format(MailTipConstants.CHARGE_USER_CONTAIN_SELF, supplier.getSupplierCode(), supplierPosition);
                tipResultVo.addLog(suspectedTip);
                return result;
            } else {
                String chargeUserNames = chargeUserList.stream().map(BpChargeUserRespVo::getChargeUserName).collect(Collectors.joining(StrPool.COMMA));
                String location = i18nConverter.convertConstant(partnerEnum.getI18nKey(), locale);
                String suspectedTip = messageSource.getMessage(MailTipConstants.CHARGE_USER_NOT_CONTAIN_SELF, new Object[]{location, supplierName, chargeUserNames}, locale);
                BusinessArchiveRespVo tipRespVo = new BusinessArchiveRespVo(supplierId, supplierName, partnerEnum.getValue(), suspectedTip, "", MailTipConstants.SUPPLIER);
                result.add(tipRespVo);
            }
        }
        return result;
    }


    /**
     * 获取邮箱信息
     *
     * @param mailList 需要处理的邮箱
     * @return 处理过的邮箱
     */
    private Set<String> handleFormatMail(Set<String> mailList) {
        Set<String> mails = Sets.newHashSet();
        if (CollUtil.isEmpty(mailList)) {
            return mails;
        }
        mailList.forEach(mail -> mails.addAll(ListUtil.toList(mail.split(","))));
        String regex = ".*<(.*)>";
        Pattern pattern = Pattern.compile(regex);
        Set<String> result = Sets.newHashSet();
        for (String mail : mails) {
            Matcher matcher = pattern.matcher(mail);
            if (matcher.find()) {
                result.add(matcher.group(1));
                continue;
            }
            result.add(mail);
        }
        return result;
    }


}
