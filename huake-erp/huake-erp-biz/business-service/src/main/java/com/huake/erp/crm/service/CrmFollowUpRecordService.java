package com.huake.erp.crm.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.util.RecordTimeUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.dao.CrmFollowUpRecordMapper;
import com.huake.erp.crm.entity.CrmContactRecord;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.entity.CrmGuidingSuggestion;
import com.huake.erp.crm.enums.CustomerFollowUpRecordTypeEnum;
import com.huake.erp.crm.vo.req.CrmClueContactRecordReqVo;
import com.huake.erp.crm.vo.req.CrmFollowUpRecordMailVo;
import com.huake.erp.crm.vo.req.CrmFollowUpRecordPageSelVo;
import com.huake.erp.crm.vo.req.CrmGuidingSuggestionReqVo;
import com.huake.erp.crm.vo.resp.CrmChargeUserVo;
import com.huake.erp.crm.vo.resp.CrmFollowUpRecordDeleteRecordTypeVo;
import com.huake.erp.crm.vo.resp.CrmFollowUpRecordDeleteVo;
import com.huake.erp.crm.vo.resp.CrmFollowUpRecordQueryCriteriaVo;
import com.huake.erp.crm.vo.resp.CrmFollowUpRecordRespVo;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.mail.api.feign.RemoteMailAccountInfoService;
import com.huake.erp.mail.api.feign.RemoteMailCommonService;
import com.huake.erp.mail.api.feign.RemoteMailReceiveRecordService;
import com.huake.erp.mail.api.checker.MailIdUtil;
import com.huake.erp.mail.api.dto.MailAccountInfoDto;
import com.huake.erp.mail.api.enums.MailMarkTypeEnum;
import com.huake.erp.mail.api.vo.MailMarkVo;
import com.huake.erp.mail.api.vo.MailVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.DeleteTypeEnum;
import com.huake.erp.model.base.i18n.I18nParam;
import com.huake.erp.model.base.msg.CustomerErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.vo.req.SysContactVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysContactService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 跟进记录
 *
 * @author heyangyang
 * @since 2023-04-12
 */
@Service
@Slf4j
public class CrmFollowUpRecordService {

    @Resource
    private CrmFollowUpRecordMapper crmFollowUpRecordMapper;
    @Resource
    private CrmCustomerBaseService crmCustomerBaseService;
    @Resource
    private CrmChargeUserService crmChargeUserService;
    @Resource
    private SysContactService sysContactService;
    @Resource
    private RemoteMailAccountInfoService remoteMailAccountInfoService;
    @Resource
    private CrmContactRecordService crmContactRecordService;
    @Resource
    private CrmClueContactRecordService crmClueContactRecordService;
    @Resource
    private CrmGuidingSuggestionService crmGuidingSuggestionService;
    @Resource
    private CrmGuidingSuggestionChargeUserService crmGuidingSuggestionChargeUserService;
    @Resource
    private RemoteMailReceiveRecordService remoteMailReceiveRecordService;
    @Resource
    private RemoteMailCommonService remoteMailCommonService;
    @Resource
    private I18nConverter i18nConverter;

    /**
     * 获取跟进记录中的联系人和分管人信
     *
     * @param customerId 客户id
     * @return 取跟进记录中的联系人和分管人信
     */
    public BaseResult<CrmFollowUpRecordQueryCriteriaVo> queryCriteria(Long customerId) {
        CrmCustomerBase customerBase = crmCustomerBaseService.getById(customerId);
        if (Objects.isNull(customerBase)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_NOT_EXIST);
        }
        CrmFollowUpRecordQueryCriteriaVo crmFollowUpRecordQueryCriteriaVo = new CrmFollowUpRecordQueryCriteriaVo();
        // 获取分管人信息 包含历史分管人
        List<CrmChargeUserVo> chargeUsers = crmChargeUserService.getAllChargeUserByCustomerId(customerId);
        crmFollowUpRecordQueryCriteriaVo.setChargeUsers(chargeUsers);
        // 获取客户联系人信息
        List<SysContactVo> contacts =
                sysContactService.getContactAndFieldValueByModuleIds(Collections.singletonList(customerId));
        crmFollowUpRecordQueryCriteriaVo.setContacts(contacts);
        return BaseResult.ofSuccess(crmFollowUpRecordQueryCriteriaVo);
    }

    /**
     * 分页获取跟进记录
     *
     * @param pageSelVo 查询条件
     * @return 分页的跟进记录
     */
    public BaseResult<Page<CrmFollowUpRecordRespVo>> page(CrmFollowUpRecordPageSelVo pageSelVo) {
        RecordTimeUtil.task("客户获取跟进记录任务");
        RecordTimeUtil.start("客户获取跟进记录参数拼装");
        Page<CrmFollowUpRecordRespVo> page = new Page<>(pageSelVo.getPageNum(), pageSelVo.getPageSize());
        Long customerId = pageSelVo.getCustomerId();
        if (Objects.isNull(customerId)) {
            return BaseResult.ofSuccess(page);
        }
        // 延迟获取联系人信息，只在需要时获取
        List<SysContactVo> contactList = sysContactService.getContactsByModuleIds(Collections.singletonList(customerId));
        // 设置参数
        setParams(pageSelVo, contactList);
        if (Objects.isNull(pageSelVo.getMail()) && Objects.isNull(pageSelVo.getContactRecord())
                && Objects.isNull(pageSelVo.getSuggestion()) && Objects.isNull(pageSelVo.getClueContactRecord())
                && Objects.isNull(pageSelVo.getMergeMail())) {
            return BaseResult.ofSuccess(page);
        }

        SecurityUserInfo user = SecurityUtil.getUser();
        pageSelVo.setOrgId(user.getOrgId());
        pageSelVo.setCurrentUserId(user.getUserId());
        pageSelVo.setSourceBillType(BizSourceBillTypeEnum.CUSTOMER.getValue());
        RecordTimeUtil.stop();
        RecordTimeUtil.start("分页查询客户跟进记录");
        Page<CrmFollowUpRecordRespVo> result = crmFollowUpRecordMapper.page(page, pageSelVo);
        List<CrmFollowUpRecordRespVo> records = result.getRecords();
        RecordTimeUtil.stop();

        // 如果没有记录，直接返回
        if (CollUtil.isEmpty(records)) {
            RecordTimeUtil.printAndClear();
            return BaseResult.ofSuccess(result);
        }

        // 设置指导建议的接收人信息
        RecordTimeUtil.start("设置指导建议的接收人信息");
        setSuggestionChargeUser(records);
        // 设置跟进人名称
        setFollowUpName(records, contactList);
        RecordTimeUtil.stop();
        result.setRecords(records);

        // 只有包含邮件且 全部或进方向才处理邮件已读状态 出方向不处理
        List<CrmFollowUpRecordRespVo> mails = records.stream().filter(respVo -> respVo.getRecordType() == 1).toList();
        mails = mails.stream().filter(respVo -> !respVo.getIsSeen()).toList();
        if (CollUtil.isNotEmpty(mails) && (pageSelVo.getIsInto() == null || pageSelVo.getIsInto() == 1)) {
            // 处理收件箱邮件已读状态（远程调用）
            RecordTimeUtil.start("处理邮件已读状态");
            BaseResult<List<CrmFollowUpRecordRespVo>> baseResult = remoteMailCommonService.dealCrmMailSeenRecord(records, user.getUserId());
            RecordTimeUtil.stop();
            if (baseResult == null || !baseResult.isSuccess()) {
                log.error("客户获取跟进记录邮件已读状态失败");
                RecordTimeUtil.printAndClear();
                return BaseResult.ofSuccess(page);
            }
            records = baseResult.getData();
            if (CollUtil.isEmpty(records)) {
                log.error("客户获取跟进记录邮件已读状态失败，返回空列表");
                RecordTimeUtil.printAndClear();
                return BaseResult.ofSuccess(page);
            }
            result.setRecords(records);
        }

        RecordTimeUtil.printAndClear();
        return BaseResult.ofSuccess(result);
    }

    /**
     * 设置跟进人名称
     *
     * @param records     跟进记录列表
     * @param contactList 联系人列表
     */
    private void setFollowUpName(List<CrmFollowUpRecordRespVo> records, List<SysContactVo> contactList) {
        // 一次性构建联系人邮箱映射（优化：一次遍历contactList）
        Map<String, String> contactMap = new HashMap<>(contactList.size() * 2);
        for (SysContactVo contact : contactList) {
            if (CharSequenceUtil.isNotBlank(contact.getCommonMail())) {
                contactMap.put(contact.getCommonMail(), contact.getContactName());
            }
            if (CharSequenceUtil.isNotBlank(contact.getAlternativeMail())) {
                contactMap.put(contact.getAlternativeMail(), contact.getContactName());
            }
        }

        // 保存原始联系人名称（优化：只在需要时创建）
        Map<Long, String> contactNameMap = new HashMap<>(records.size());
        for (CrmFollowUpRecordRespVo record : records) {
            if (CharSequenceUtil.isNotBlank(record.getContactName()) && Objects.nonNull(record.getId())) {
                contactNameMap.put(record.getId(), record.getContactName());
            }
        }
        for (CrmFollowUpRecordRespVo recordRespVo : records) {
            // 处理跟进人名称
            if (CharSequenceUtil.isNotBlank(recordRespVo.getFollowUpName())) {
                String[] mails = recordRespVo.getFollowUpName().split(",");
                List<String> mailList = MailIdUtil.handleContactAddress(List.of(mails));
                StringBuilder nameBuilder = new StringBuilder();
                for (int i = 0; i < mailList.size(); i++) {
                    if (i > 0) {
                        nameBuilder.append("、");
                    }
                    String email = mailList.get(i);
                    String name = contactMap.get(email);
                    nameBuilder.append(CharSequenceUtil.isNotBlank(name) ? name : email);
                }
                recordRespVo.setFollowUpName(nameBuilder.toString());
            }
            // 恢复原始联系人名称
            recordRespVo.setContactName(contactNameMap.get(recordRespVo.getId()));
        }
    }

    /**
     * 客户跟进记录删除
     *
     * @param deleteVo 删除参数
     * @return 删除
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> delete(CrmFollowUpRecordDeleteVo deleteVo) {

        // 校验客户信息是否存在
        CrmCustomerBase customerBase = crmCustomerBaseService.getById(deleteVo.getCustomerId());
        if (Objects.isNull(customerBase)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_NOT_EXIST);
        }

        List<Long> contactRecordIds = deleteVo.getRecords().stream()
                .filter(o -> Objects.equals(o.getRecordType(), NumberConstants.TWO))
                .map(CrmFollowUpRecordDeleteRecordTypeVo::getId)
                .toList();
        // 校验客户和联系记录的数据
        BaseResult<Object> result = crmContactRecordService.checkData(deleteVo.getCustomerId(), contactRecordIds);
        if (Objects.nonNull(result)) {
            return result;
        }

        List<Long> suggestionIds = deleteVo.getRecords().stream()
                .filter(o -> Objects.equals(o.getRecordType(), NumberConstants.THREE))
                .map(CrmFollowUpRecordDeleteRecordTypeVo::getId)
                .toList();
        // 校验客户指导建议的数据
        result = crmGuidingSuggestionService.checkData(deleteVo.getCustomerId(), suggestionIds);
        if (Objects.nonNull(result)) {
            return result;
        }
        // 线索来源先校验，再参与同一删除事务，不能忽略 recordType=4 后仍返回成功。
        List<Long> clueRecordIds = deleteVo.getRecords().stream()
                .filter(record -> Objects.equals(record.getRecordType(), NumberConstants.FOUR))
                .map(CrmFollowUpRecordDeleteRecordTypeVo::getId).toList();
        crmClueContactRecordService.checkData(clueRecordIds, deleteVo.getCustomerId());
        // 删除邮箱
        deleteMail(deleteVo);

        // 删除联系记录
        crmContactRecordService.delete(contactRecordIds);
        crmClueContactRecordService.delete(clueRecordIds, deleteVo.getCustomerId());

        // 删除指导建议
        crmGuidingSuggestionService.delete(suggestionIds);
        return BaseResult.ofSuccess();
    }

    /**
     * 设置邮件条件
     *
     * @param pageSelVo 查询条件
     */
    private void setPageMail(CrmFollowUpRecordPageSelVo pageSelVo, List<SysContactVo> contactList) {
        if (!Lists.newArrayList(NumberConstants.INTEGER_ZERO, NumberConstants.INTEGER_ONE)
                .contains(pageSelVo.getRecordType())) {
            return;
        }

        // 客户联系人邮箱
        Set<String> customerEmails = getCustomerEmails(pageSelVo, contactList);
        if (CollUtil.isEmpty(customerEmails)) {
            return;
        }

        // 客户分管人邮箱账号id
        Set<Long> personChargeEmailAccountIds = getPersonChargeEmails(pageSelVo);
        // 选了分管人之后 没有获取到邮箱账号
        if (Objects.nonNull(pageSelVo.getUserId()) && CollUtil.isEmpty(personChargeEmailAccountIds)) {
            return;
        }

        CrmFollowUpRecordMailVo recordMail = new CrmFollowUpRecordMailVo();
        recordMail.setCustomerEmails(customerEmails);
        recordMail.setPersonChargeEmailAccountIds(personChargeEmailAccountIds);
        pageSelVo.setMail(recordMail);
    }


    /**
     * 设置归并邮件查询条件
     *
     * @param pageSelVo 查询条件
     */
    private void setPageMergerMail(CrmFollowUpRecordPageSelVo pageSelVo) {
        boolean mail = Lists.newArrayList(NumberConstants.INTEGER_ZERO, NumberConstants.INTEGER_ONE)
                .contains(pageSelVo.getRecordType());
        boolean entry = Objects.isNull(pageSelVo.getIsInto())
                || Objects.equals(pageSelVo.getIsInto(), NumberConstants.INTEGER_ONE);
        if (!(mail && entry)) {
            return;
        }
        pageSelVo.setMergeMail(Boolean.TRUE);
    }


    /**
     * 获取邮件查询中的分管人邮箱信息
     *
     * @param pageSelVo 查询条件
     * @return 分管人邮箱信息
     */
    private Set<Long> getPersonChargeEmails(CrmFollowUpRecordPageSelVo pageSelVo) {
        Set<Long> personChargeEmails = Sets.newHashSet();
        if (Objects.isNull(pageSelVo.getUserId())) {
            return personChargeEmails;
        }

        List<MailAccountInfoDto> mailAccounts = remoteMailAccountInfoService.getMailAccountByUserId(pageSelVo.getUserId()).getData();
        return mailAccounts.stream().map(MailAccountInfoDto::getAccountId).collect(Collectors.toSet());
    }

    /**
     * 获取邮件查询中的客户邮件信息
     *
     * @param pageSelVo 查询条件
     * @return 客户邮件
     */
    private Set<String> getCustomerEmails(CrmFollowUpRecordPageSelVo pageSelVo, List<SysContactVo> contactList) {
        Set<String> customerEmails = Sets.newHashSet();
        // 判断联系人信息
        if (Objects.nonNull(pageSelVo.getContactId())) {
            Optional<SysContactVo> optional = contactList.stream()
                    .filter(i -> pageSelVo.getContactId().equals(i.getContactId())).findFirst();
            if (optional.isPresent()) {
                SysContactVo sysContact = optional.get();
                String commonMail = Optional.of(sysContact)
                        .map(SysContactVo::getCommonMail)
                        .orElse(StringUtils.EMPTY);
                String alternativeMail = Optional.of(sysContact)
                        .map(SysContactVo::getAlternativeMail)
                        .orElse(StringUtils.EMPTY);
                customerEmails = Sets.newHashSet(commonMail, alternativeMail);
            }
        } else {
            // 获取所有联系人邮箱
            customerEmails.addAll(
                    contactList.stream().map(SysContactVo::getCommonMail).collect(Collectors.toSet())
            );
            customerEmails.addAll(
                    contactList.stream().map(SysContactVo::getAlternativeMail).collect(Collectors.toSet())
            );
        }

        customerEmails = customerEmails.stream()
                .filter(StringUtils::isNotBlank).collect(Collectors.toSet());
        return customerEmails;
    }

    /**
     * 设置联系记录条件
     *
     * @param pageSelVo 查询条件
     */
    private void setPageContactRecord(CrmFollowUpRecordPageSelVo pageSelVo) {
        if (!Lists.newArrayList(NumberConstants.INTEGER_ZERO, NumberConstants.TWO)
                .contains(pageSelVo.getRecordType())) {
            return;
        }

        CrmContactRecord contactRecord = new CrmContactRecord();
        contactRecord.setContactId(pageSelVo.getContactId());
        contactRecord.setCreateBy(pageSelVo.getUserId());
        contactRecord.setCustomerId(pageSelVo.getCustomerId());
        pageSelVo.setContactRecord(contactRecord);
    }

    /**
     * 设置指导建议条件
     *
     * @param pageSelVo 查询条件
     */
    private void setPageSuggestion(CrmFollowUpRecordPageSelVo pageSelVo) {
        if (!Lists.newArrayList(NumberConstants.INTEGER_ZERO, NumberConstants.THREE)
                .contains(pageSelVo.getRecordType())) {
            return;
        }
        CrmGuidingSuggestionReqVo suggestion = new CrmGuidingSuggestionReqVo();
        suggestion.setCustomerId(pageSelVo.getCustomerId());
        if (Objects.nonNull(pageSelVo.getUserId())) {
            suggestion.setUserIdList(Collections.singletonList(pageSelVo.getUserId()));
        }
        if (Objects.nonNull(pageSelVo.getContactId())) {
            suggestion.setCreateByIdList(Collections.singletonList(pageSelVo.getContactId()));
        }
        pageSelVo.setSuggestion(suggestion);
    }

    /**
     * 设置线索查询条件
     *
     * @param pageSelVo 查询条件
     */
    private void setPageClueContactRecord(CrmFollowUpRecordPageSelVo pageSelVo) {
        boolean type = Lists.newArrayList(NumberConstants.INTEGER_ZERO, NumberConstants.FOUR)
                .contains(pageSelVo.getRecordType());
        boolean entry = Objects.isNull(pageSelVo.getIsInto())
                || Objects.equals(pageSelVo.getIsInto(), NumberConstants.INTEGER_TWO);
        if (!(type && entry)) {
            return;
        }
        CrmClueContactRecordReqVo clueContactRecord = new CrmClueContactRecordReqVo();
        clueContactRecord.setCustomerId(pageSelVo.getCustomerId());
        clueContactRecord.setContactId(pageSelVo.getContactId());
        pageSelVo.setClueContactRecord(clueContactRecord);
    }

    /**
     * 删除邮件
     *
     * @param deleteVo 删除的数据
     */
    private void deleteMail(CrmFollowUpRecordDeleteVo deleteVo) {
        List<MailVo> removeMailVos = deleteVo.getRecords().stream()
                .filter(r -> Objects.equals(r.getRecordType(), NumberConstants.INTEGER_ONE))
                .map(c -> MailVo.builder().mailId(c.getId()).dispenseType(c.getDispenseType()).build()).distinct()
                .collect(Collectors.toList());
        if (CollUtil.isEmpty(removeMailVos)) {
            return;
        }

        if (Objects.equals(DeleteTypeEnum.PHYSICAL_DELETE.getKey(), deleteVo.getDeleteType())) {
            // 邮件发送回收
            BaseResult<Void> baseResult = remoteMailReceiveRecordService.recycle(removeMailVos);
            if (!baseResult.isSuccess()) {
                log.error("crm mail recycle error! {}", baseResult);
            }
            return;
        }
        final List<Long> removeMailIds = removeMailVos.stream().map(MailVo::getMailId).toList();
        MailMarkVo markVo = new MailMarkVo();
        markVo.setMailVos(removeMailVos);
        markVo.setMailIds(removeMailIds);
        markVo.setMarkType(MailMarkTypeEnum.DEPRECATED.getKey());
        markVo.setMarkValue(Boolean.TRUE);
        // 邮件接收删除
        remoteMailReceiveRecordService.batchFlagMail(markVo);
    }


    /**
     * 设置指导建议的接收人信息
     *
     * @param records 跟进记录
     */
    private void setSuggestionChargeUser(List<CrmFollowUpRecordRespVo> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        List<CrmFollowUpRecordRespVo> crmSuggestionRecordList = records.stream()
                .filter(r -> Objects.equals(r.getRecordType(),
                        CustomerFollowUpRecordTypeEnum.GUIDANCE_SUGGESTIONS.getKey())).toList();
        if (CollUtil.isEmpty(crmSuggestionRecordList)) {
            return;
        }
        List<Long> suggestionIds = crmSuggestionRecordList.stream().map(CrmFollowUpRecordRespVo::getId).toList();
        List<CrmGuidingSuggestion> crmGuidingSuggestionList = crmGuidingSuggestionService.listByIds(suggestionIds);
        Map<Long, I18nParam> suggestionMap = crmGuidingSuggestionList.stream()
                .filter(s -> Objects.nonNull(s.getThemeI18n()))
                .collect(Collectors.toMap(CrmGuidingSuggestion::getSuggestionId, CrmGuidingSuggestion::getThemeI18n));
        Map<Long, String> userNameMap = crmGuidingSuggestionChargeUserService.getUserNameBySuggestionIds(suggestionIds, crmSuggestionRecordList);
        for (CrmFollowUpRecordRespVo r : crmSuggestionRecordList) {
            r.setReceiveUserName(userNameMap.get(r.getId()));
            String convertName = i18nConverter.convert(suggestionMap.get(r.getId()), UserLocaleContextHolder.getLocale().getLanguage());
            if (StringUtils.isNotBlank(convertName)) {
                r.setSubject(convertName);
            }
        }
    }

    /**
     * 前置参数设置
     *
     * @param pageSelVo   查询条件
     * @param contactList 联系人信息
     */
    private void setParams(CrmFollowUpRecordPageSelVo pageSelVo, List<SysContactVo> contactList) {
        // 设置邮件查询条件
        setPageMail(pageSelVo, contactList);
        // 设置联系记录查询条件
        setPageContactRecord(pageSelVo);
        // 设置指导建议查询条件
        setPageSuggestion(pageSelVo);
        // 设置归并数据
        setPageMergerMail(pageSelVo);
        // 选中联系人但邮件查询条件未生效（如该联系人未维护常用/备用邮箱）时，归并邮件一并关闭：
        // 否则未按联系人过滤的归并邮件会漏出，造成与所查联系人无关的邮件可见；未选联系人时保持原逻辑
        if (Objects.nonNull(pageSelVo.getContactId()) && Objects.isNull(pageSelVo.getMail())) {
            pageSelVo.setMergeMail(null);
        }
        // 设置线索查询条件
        setPageClueContactRecord(pageSelVo);
    }

    public BaseResult<List<CrmFollowUpRecordRespVo>> suggestionCreatorList(CrmFollowUpRecordPageSelVo pageSelVo) {
        return BaseResult.ofSuccess(crmFollowUpRecordMapper.suggestionCreatorList(pageSelVo));
    }
}
