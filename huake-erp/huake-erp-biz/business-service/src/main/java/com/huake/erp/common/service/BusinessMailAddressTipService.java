package com.huake.erp.common.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.collection.ListUtil;
import cn.hutool.core.text.StrPool;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.collect.Sets;
import com.huake.erp.bp.entity.BpCarrierArchivesBase;
import com.huake.erp.bp.entity.BpDealingsArchivesBase;
import com.huake.erp.bp.entity.BpSupplierArchivesBase;
import com.huake.erp.bp.service.BpCarrierArchivesService;
import com.huake.erp.bp.service.BpChargeUserService;
import com.huake.erp.bp.service.BpDealingsArchivesService;
import com.huake.erp.bp.service.BpSupplierArchivesService;
import com.huake.erp.bp.vo.resp.BpChargeUserRespVo;
import com.huake.erp.business.enums.BusinessPartnerEnum;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.vo.BusinessMailTipAddressResultVo;
import com.huake.erp.common.vo.BusinessTipArchiveRespVo;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.service.CrmChargeUserService;
import com.huake.erp.crm.service.CrmCustomerBaseService;
import com.huake.erp.crm.vo.resp.CrmChargeUserVo;
import com.huake.erp.mail.api.feign.RemoteMailCommonService;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysContact;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.SysContactService;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 邮箱发件人、收件人提示信息调整
 *
 * @author heyangyang
 * @since 2026-07-10
 */
@Service
public class BusinessMailAddressTipService {

    @Resource
    private SysContactService sysContactService;
    @Resource
    private CrmCustomerBaseService crmCustomerBaseService;
    @Resource
    private CrmChargeUserService crmChargeUserService;
    @Resource
    private BpSupplierArchivesService bpSupplierArchivesService;
    @Resource
    private BpChargeUserService bpChargeUserService;
    @Resource
    private BpCarrierArchivesService bpCarrierArchivesService;
    @Resource
    private BpDealingsArchivesService bpDealingsArchivesService;
    @Resource
    private RemoteMailCommonService remoteMailCommonService;

    /**
     * 根据邮件信息获取提示信息
     *
     * @param mailList 传入的邮箱地址集合
     * @return 提示信息
     */
    public List<BusinessMailTipAddressResultVo> getMailTipAddress(Set<String> mailList) {
        List<BusinessMailTipAddressResultVo> result = Lists.newArrayList();
        // 格式化邮箱地址
        mailList = handleFormatMail(mailList);
        if (CollUtil.isEmpty(mailList)) {
            return result;
        }


        // 查询邮件地址是否有建档联系人 建档包括客户、供应商、承运商、服务商4种档案类型
        List<SysContact> mailContacts = sysContactService.searchContactByMails(mailList);
        if (CollUtil.isEmpty(mailContacts)) {
            return result;
        }

        // 当前用户信息
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        // 客户数据处理
        handleCustomerData(mailContacts, result, mailList, user);
        // 供应商数据处理
        handleSupplierData(mailContacts, result, mailList, user);
        // 承运商数据处理
        handleCarrierData(mailContacts, result, mailList, user);
        // 服务商数据处理
        handleServiceProviderData(mailContacts, result, mailList, user);
        // handler nickname
        handlerNickname(result, mailList);
        return result;
    }

    /**
     * 客户数据处理
     *
     * @param mailContacts 邮件联系人信息
     * @param result       返回的数据
     * @param mailList     传入的邮箱地址
     * @param user         当前用户
     */
    private void handleCustomerData(List<SysContact> mailContacts, List<BusinessMailTipAddressResultVo> result, Set<String> mailList, SimpleUserInfo user) {
        List<SysContact> customerContactList = mailContacts.stream()
                .filter(contact -> BusinessPartnerEnum.CUSTOMER.getModuleName().equals(contact.getModuleName()))
                .toList();
        if (CollUtil.isEmpty(customerContactList)) {
            return;
        }

        Map<Long, SysContact> customerContactMap = customerContactList.stream().collect(Collectors.toMap(SysContact::getModuleId, Function.identity(), (oldValue, newValue) -> oldValue));
        Set<Long> customerIdList = customerContactMap.keySet();
        // 客户数据处理
        List<CrmCustomerBase> customerBaseList = crmCustomerBaseService.getNotContainMergerCustomerByCustomerIds(customerIdList);
        // 客户分管人信息获取
        List<CrmChargeUserVo> crmChargeUserList = crmChargeUserService.getCrmChargeUserByCustomIds(customerIdList);

        customerBaseList = customerBaseList.stream().sorted(Comparator.comparing(CrmCustomerBase::getCustomerStatus, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(CrmCustomerBase::getContactTime, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
        List<Long> list = customerBaseList.stream().map(CrmCustomerBase::getCustomerId).toList();
        customerContactList = customerContactList.stream().sorted(Comparator.comparingInt(us -> list.indexOf(us.getModuleId()))).toList();

        // 组装数据
        Map<Long, CrmCustomerBase> customerBaseMap = customerBaseList.stream().collect(Collectors.toMap(CrmCustomerBase::getCustomerId, Function.identity()));
        Map<Long, List<CrmChargeUserVo>> chargeUserMap = crmChargeUserList.stream().collect(Collectors.groupingBy(CrmChargeUserVo::getCustomerId));

        for (SysContact sysContact : customerContactList) {
            CrmCustomerBase crmCustomerBase = customerBaseMap.get(sysContact.getModuleId());
            if (Objects.isNull(crmCustomerBase)) {
                continue;
            }
            // 常用邮箱处理
            addCustomer(result, mailList, user, sysContact.getCommonMail(), sysContact.getContactName(), crmCustomerBase, chargeUserMap);
            // 备用邮箱处理
            String alternativeMail = sysContact.getAlternativeMail();
            if (StringUtils.isEmpty(alternativeMail) || StringUtils.equals(alternativeMail, sysContact.getCommonMail()) || !mailList.contains(alternativeMail)) {
                continue;
            }
            addCustomer(result, mailList, user, sysContact.getAlternativeMail(), sysContact.getContactName(), crmCustomerBase, chargeUserMap);
        }

    }

    /**
     * 供应商数据处理
     *
     * @param mailContacts 供应商联系人列表
     * @param result       提示信息列表
     * @param mailList     传入的邮箱地址
     * @param user         当前用户
     */
    private void handleSupplierData(List<SysContact> mailContacts, List<BusinessMailTipAddressResultVo> result, Set<String> mailList, SimpleUserInfo user) {
        List<SysContact> supplierList = mailContacts.stream()
                .filter(contact -> BusinessPartnerEnum.SUPPLIER.getModuleName().equals(contact.getModuleName())).toList();
        if (CollUtil.isEmpty(supplierList)) {
            return;
        }
        List<Long> supplierIdList = supplierList.stream().map(SysContact::getModuleId).toList();
        List<BpSupplierArchivesBase> bpSupplierArchivesBases = bpSupplierArchivesService.listByIds(supplierIdList);
        List<BpChargeUserRespVo> bpChargeUserList = bpChargeUserService.getChargeUserByObjIds(supplierIdList);

        Map<Long, BpSupplierArchivesBase> supplierArchiveMap = bpSupplierArchivesBases.stream().collect(Collectors.toMap(BpSupplierArchivesBase::getSupplierId, Function.identity()));
        Map<Long, List<BpChargeUserRespVo>> chargeUserMap = bpChargeUserList.stream().collect(Collectors.groupingBy(BpChargeUserRespVo::getObjId));
        for (SysContact sysContact : supplierList) {
            BpSupplierArchivesBase bpSupplierArchivesBase = supplierArchiveMap.get(sysContact.getModuleId());
            if (Objects.isNull(bpSupplierArchivesBase)) {
                continue;
            }
            addSupplier(result, mailList, user, sysContact.getCommonMail(), sysContact.getContactName(), bpSupplierArchivesBase, chargeUserMap);
            // 备用邮箱处理
            String alternativeMail = sysContact.getAlternativeMail();
            if (StringUtils.isEmpty(alternativeMail) || StringUtils.equals(alternativeMail, sysContact.getCommonMail()) || !mailList.contains(alternativeMail)) {
                continue;
            }
            addSupplier(result, mailList, user, sysContact.getAlternativeMail(), sysContact.getContactName(), bpSupplierArchivesBase, chargeUserMap);
        }
    }

    /**
     * 承运商数据处理
     *
     * @param mailContacts 承运商联系人列表
     * @param result       提示信息列表
     * @param mailList     传入的邮箱地址
     * @param user         当前用户
     */
    private void handleCarrierData(List<SysContact> mailContacts, List<BusinessMailTipAddressResultVo> result, Set<String> mailList, SimpleUserInfo user) {
        List<SysContact> carrierList = mailContacts.stream()
                .filter(contact -> BusinessPartnerEnum.CARRIER.getModuleName().equals(contact.getModuleName())).toList();
        if (CollUtil.isEmpty(carrierList)) {
            return;
        }

        List<Long> carrierIdList = carrierList.stream().map(SysContact::getModuleId).toList();
        List<BpCarrierArchivesBase> bpCarrierArchivesBases = bpCarrierArchivesService.listByIds(carrierIdList);
        List<BpChargeUserRespVo> bpChargeUserList = bpChargeUserService.getChargeUserByObjIds(carrierIdList);


        Map<Long, BpCarrierArchivesBase> carrierArchiveMap = bpCarrierArchivesBases.stream().collect(Collectors.toMap(BpCarrierArchivesBase::getCarrierId, Function.identity()));
        Map<Long, List<BpChargeUserRespVo>> chargeUserMap = bpChargeUserList.stream().collect(Collectors.groupingBy(BpChargeUserRespVo::getObjId));
        for (SysContact sysContact : carrierList) {
            BpCarrierArchivesBase bpCarrierArchivesBase = carrierArchiveMap.get(sysContact.getModuleId());
            if (Objects.isNull(bpCarrierArchivesBase)) {
                continue;
            }
            addCarrierArchive(result, mailList, user, sysContact.getCommonMail(), sysContact.getContactName(), bpCarrierArchivesBase, chargeUserMap);
            // 备用邮箱处理
            String alternativeMail = sysContact.getAlternativeMail();
            if (StringUtils.isEmpty(alternativeMail) || StringUtils.equals(alternativeMail, sysContact.getCommonMail()) || !mailList.contains(alternativeMail)) {
                continue;
            }
            addCarrierArchive(result, mailList, user, sysContact.getAlternativeMail(), sysContact.getContactName(), bpCarrierArchivesBase, chargeUserMap);
        }
    }

    /**
     * 服务商数据处理
     *
     * @param mailContacts 服务商联系人列表
     * @param result       提示信息列表
     * @param mailList     传入的邮箱地址
     * @param user         当前用户
     */
    private void handleServiceProviderData(List<SysContact> mailContacts, List<BusinessMailTipAddressResultVo> result, Set<String> mailList, SimpleUserInfo user) {
        List<SysContact> dealingsList = mailContacts.stream()
                .filter(contact -> BusinessPartnerEnum.DEALINGS.getModuleName().equals(contact.getModuleName())).toList();
        if (CollUtil.isEmpty(dealingsList)) {
            return;
        }

        List<Long> dealingsIdList = dealingsList.stream().map(SysContact::getModuleId).toList();
        List<BpDealingsArchivesBase> bpDealingsArchivesBases = bpDealingsArchivesService.listByIds(dealingsIdList);
        List<BpChargeUserRespVo> bpChargeUserList = bpChargeUserService.getChargeUserByObjIds(dealingsIdList);


        Map<Long, BpDealingsArchivesBase> dealingsArchiveMap = bpDealingsArchivesBases.stream().collect(Collectors.toMap(BpDealingsArchivesBase::getDealingsId, Function.identity()));
        Map<Long, List<BpChargeUserRespVo>> chargeUserMap = bpChargeUserList.stream().collect(Collectors.groupingBy(BpChargeUserRespVo::getObjId));
        for (SysContact sysContact : dealingsList) {
            BpDealingsArchivesBase bpDealingsArchivesBase = dealingsArchiveMap.get(sysContact.getModuleId());
            if (Objects.isNull(bpDealingsArchivesBase)) {
                continue;
            }
            // 常用邮箱处理
            addServiceProvider(result, mailList, user, sysContact.getCommonMail(), sysContact.getContactName(), bpDealingsArchivesBase, chargeUserMap);
            // 备用邮箱处理
            String alternativeMail = sysContact.getAlternativeMail();
            if (StringUtils.isEmpty(alternativeMail) || StringUtils.equals(alternativeMail, sysContact.getCommonMail()) || !mailList.contains(alternativeMail)) {
                continue;
            }
            addServiceProvider(result, mailList, user, sysContact.getAlternativeMail(), sysContact.getContactName(), bpDealingsArchivesBase, chargeUserMap);
        }
    }

    /**
     * 获取提示信息返回类
     *
     * @param mail     邮箱地址
     * @param result   需要返回的信息
     * @param mailList 传入的地址信息
     * @return 返回需要返回的信息
     */
    private BusinessMailTipAddressResultVo getBusinessMailTipAddressResultVo(String mail, List<BusinessMailTipAddressResultVo> result, Set<String> mailList) {

        String mailParam = mailList.stream().filter(m -> m.equalsIgnoreCase(mail)).findFirst().orElse(null);
        if (StringUtils.isBlank(mail) || StringUtils.isBlank(mailParam)) {
            return null;
        }
        BusinessMailTipAddressResultVo businessMailTipAddressResultVo = result.stream().filter(item -> item.getMail().equalsIgnoreCase(mail)).findFirst().orElse(null);
        if (Objects.isNull(businessMailTipAddressResultVo)) {
            businessMailTipAddressResultVo = new BusinessMailTipAddressResultVo();
            businessMailTipAddressResultVo.setMail(mailParam);
            businessMailTipAddressResultVo.setArchiveList(Lists.newArrayList());
            businessMailTipAddressResultVo.setCount(NumberConstants.ZERO);
            result.add(businessMailTipAddressResultVo);
        }
        return businessMailTipAddressResultVo;
    }

    /**
     * 去重添加数据
     *
     * @param archiveList 集合
     * @param respVo      数据
     * @param addFirst    是否加入到首个为止
     */
    private void addDuplicationData(List<BusinessTipArchiveRespVo> archiveList, BusinessTipArchiveRespVo respVo, boolean addFirst) {
        if (archiveList.stream().anyMatch(item -> item.getId().equals(respVo.getId()) && item.getType().equals(respVo.getType()))) {
            return;
        }
        if (addFirst) {
            archiveList.add(0, respVo);
        } else {
            archiveList.add(respVo);
        }
    }

    /**
     * 添加客户信息
     *
     * @param result          需要返回的信息
     * @param mailList        传入的地址信息
     * @param user            用户信息
     * @param mail            联系人邮箱
     * @param contactName     联系人姓名
     * @param crmCustomerBase 客户信息
     * @param chargeUserMap   负责人信息
     */
    private void addCustomer(List<BusinessMailTipAddressResultVo> result, Set<String> mailList, SimpleUserInfo user, String mail,
                             String contactName, CrmCustomerBase crmCustomerBase, Map<Long, List<CrmChargeUserVo>> chargeUserMap) {
        BusinessMailTipAddressResultVo resultVo = getBusinessMailTipAddressResultVo(mail, result, mailList);
        if (Objects.nonNull(resultVo)) {
            BusinessTipArchiveRespVo respVo = new BusinessTipArchiveRespVo();
            respVo.setId(crmCustomerBase.getCustomerId());
            respVo.setOrgId(crmCustomerBase.getOrgId());
            respVo.setName(crmCustomerBase.getCustomerName());
            respVo.setCustomerPosition(crmCustomerBase.getCustomerStatus());
            respVo.setRecycleType(crmCustomerBase.getRecycleType());
            respVo.setType(3);
            respVo.setContactName(contactName);
            List<CrmChargeUserVo> chargeUserTmpList = chargeUserMap.getOrDefault(crmCustomerBase.getCustomerId(), Lists.newArrayList());
            List<String> chargeUserNameList = chargeUserTmpList.stream().map(CrmChargeUserVo::getRealName).toList();
            String chargeUserName = String.join(StrPool.COMMA, chargeUserNameList);
            respVo.setChargeUserName(chargeUserName);
            addDuplicationData(resultVo.getArchiveList(), respVo, chargeUserTmpList.stream().anyMatch(cu -> cu.getUserId().equals(user.getUserId())));
            resultVo.setCount(resultVo.getCount() + 1);
        }
    }

    /**
     * 添加供应商信息
     *
     * @param result                 需要返回的信息
     * @param mailList               传入的地址信息
     * @param user                   用户信息
     * @param mail                   联系人邮箱信息
     * @param contactName            联系人姓名
     * @param bpSupplierArchivesBase 供应商信息
     * @param chargeUserMap          负责人信息
     */
    private void addSupplier(List<BusinessMailTipAddressResultVo> result, Set<String> mailList, SimpleUserInfo user, String mail,
                             String contactName, BpSupplierArchivesBase bpSupplierArchivesBase, Map<Long, List<BpChargeUserRespVo>> chargeUserMap) {
        // 常用邮箱处理
        BusinessMailTipAddressResultVo resultVo = getBusinessMailTipAddressResultVo(mail, result, mailList);
        if (Objects.nonNull(resultVo)) {
            BusinessTipArchiveRespVo respVo = new BusinessTipArchiveRespVo();
            respVo.setId(bpSupplierArchivesBase.getSupplierId());
            respVo.setOrgId(bpSupplierArchivesBase.getOrgId());
            respVo.setName(bpSupplierArchivesBase.getSupplierName());
            respVo.setType(0);
            respVo.setContactName(contactName);
            List<BpChargeUserRespVo> chargeUserTmpList = chargeUserMap.getOrDefault(bpSupplierArchivesBase.getSupplierId(), Lists.newArrayList());
            List<String> chargeUserNameList = chargeUserTmpList.stream().map(BpChargeUserRespVo::getChargeUserName).toList();
            String chargeUserName = String.join(StrPool.COMMA, chargeUserNameList);
            respVo.setChargeUserName(chargeUserName);
            addDuplicationData(resultVo.getArchiveList(), respVo, false);
            resultVo.setCount(resultVo.getCount() + 1);
        }
    }

    /**
     * 添加服务商
     *
     * @param result                需要返回的信息
     * @param mailList              传入的地址信息
     * @param user                  用户信息
     * @param mail                  联系人邮箱信息
     * @param contactName
     * @param bpCarrierArchivesBase 供应商信息
     * @param chargeUserMap         负责人信息
     */
    private void addCarrierArchive(List<BusinessMailTipAddressResultVo> result, Set<String> mailList, SimpleUserInfo user, String mail,
                                   String contactName, BpCarrierArchivesBase bpCarrierArchivesBase, Map<Long, List<BpChargeUserRespVo>> chargeUserMap) {
        // 常用邮箱处理
        BusinessMailTipAddressResultVo resultVo = getBusinessMailTipAddressResultVo(mail, result, mailList);
        if (Objects.nonNull(resultVo)) {
            BusinessTipArchiveRespVo respVo = new BusinessTipArchiveRespVo();
            respVo.setId(bpCarrierArchivesBase.getCarrierId());
            respVo.setOrgId(bpCarrierArchivesBase.getOrgId());
            respVo.setName(bpCarrierArchivesBase.getCarrierName());
            respVo.setType(1);
            respVo.setContactName(contactName);
            List<BpChargeUserRespVo> chargeUserTmpList = chargeUserMap.getOrDefault(bpCarrierArchivesBase.getCarrierId(), Lists.newArrayList());
            List<String> chargeUserNameList = chargeUserTmpList.stream().map(BpChargeUserRespVo::getChargeUserName).toList();
            String chargeUserName = String.join(StrPool.COMMA, chargeUserNameList);
            respVo.setChargeUserName(chargeUserName);
            addDuplicationData(resultVo.getArchiveList(), respVo, false);
            resultVo.setCount(resultVo.getCount() + 1);
        }
    }

    /**
     * 添加服务商
     *
     * @param result                 需要返回的信息
     * @param mailList               传入的地址信息
     * @param user                   用户信息
     * @param mail                   联系人信息
     * @param contactName            联系人姓名
     * @param bpDealingsArchivesBase 供应商信息
     * @param chargeUserMap          负责人信息
     */
    private void addServiceProvider(List<BusinessMailTipAddressResultVo> result, Set<String> mailList, SimpleUserInfo user, String mail,
                                    String contactName, BpDealingsArchivesBase bpDealingsArchivesBase, Map<Long, List<BpChargeUserRespVo>> chargeUserMap) {
        BusinessMailTipAddressResultVo resultVo = getBusinessMailTipAddressResultVo(mail, result, mailList);
        if (Objects.nonNull(resultVo)) {
            BusinessTipArchiveRespVo respVo = new BusinessTipArchiveRespVo();
            respVo.setId(bpDealingsArchivesBase.getDealingsId());
            respVo.setOrgId(bpDealingsArchivesBase.getOrgId());
            respVo.setName(bpDealingsArchivesBase.getDealingsName());
            respVo.setType(2);
            respVo.setContactName(contactName);
            List<BpChargeUserRespVo> chargeUserTmpList = chargeUserMap.getOrDefault(bpDealingsArchivesBase.getDealingsId(), Lists.newArrayList());
            List<String> chargeUserNameList = chargeUserTmpList.stream().map(BpChargeUserRespVo::getChargeUserName).toList();
            String chargeUserName = String.join(StrPool.COMMA, chargeUserNameList);
            respVo.setChargeUserName(chargeUserName);
            addDuplicationData(resultVo.getArchiveList(), respVo, false);
            resultVo.setCount(resultVo.getCount() + 1);
        }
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

    /**
     * 处理邮件昵称
     *
     * @param result   返回的数据
     * @param mailList 所有邮箱信息
     */
    private void handlerNickname(List<BusinessMailTipAddressResultVo> result, Set<String> mailList) {
        if (CollUtil.isEmpty(result)) {
            return;
        }
        BaseResult<Map<String, String>> mailNicknameResult = remoteMailCommonService.searchMailNicknameFromAddress(mailList);
        Map<String, String> mailNicknameMap = Maps.newHashMap();
        if (mailNicknameResult.isSuccess()) {
            mailNicknameMap = mailNicknameResult.getData();
        }
        for (String mail : mailList) {
            BusinessMailTipAddressResultVo businessMailTipAddressResultVo = result.stream().filter(item -> item.getMail().equals(mail)).findFirst().orElse(null);
            String mailNickname = mailNicknameMap.get(mail);
            if (Objects.isNull(businessMailTipAddressResultVo) && StringUtils.isNotBlank(mailNickname)) {
                businessMailTipAddressResultVo = new BusinessMailTipAddressResultVo();
                businessMailTipAddressResultVo.setMail(mail);
                businessMailTipAddressResultVo.setMailNickname(mailNickname);
                businessMailTipAddressResultVo.setCount(0);
                businessMailTipAddressResultVo.setArchiveList(Lists.newArrayList());
                result.add(businessMailTipAddressResultVo);
                continue;
            }
            if (Objects.isNull(businessMailTipAddressResultVo)) {
                continue;
            }
            if (StringUtils.isNotBlank(mailNickname)) {
                businessMailTipAddressResultVo.setMailNickname(mailNickname);
                continue;
            }
            String contactName = businessMailTipAddressResultVo.getArchiveList().get(0).getContactName();
            businessMailTipAddressResultVo.setMailNickname(contactName);
        }
    }


}
