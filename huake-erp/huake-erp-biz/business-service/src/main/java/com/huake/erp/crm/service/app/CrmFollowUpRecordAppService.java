package com.huake.erp.crm.service.app;

import cn.hutool.core.collection.CollUtil;
import com.google.common.collect.Sets;
import com.huake.erp.common.transaction.service.OutboxService;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.vo.req.CrmFollowUpRecordPageSelVo;
import com.huake.erp.crm.vo.resp.CrmChargeUserVo;
import com.huake.erp.crm.vo.resp.CrmFollowUpRecordDeleteRecordTypeVo;
import com.huake.erp.crm.vo.resp.CrmFollowUpRecordDeleteVo;
import com.huake.erp.crm.vo.resp.CrmFollowUpRecordQueryCriteriaVo;
import com.huake.erp.mail.api.feign.RemoteMailAccountInfoService;
import com.huake.erp.mail.api.feign.RemoteMailReceiveRecordService;
import com.huake.erp.mail.api.feign.RemoteMailSendInfoService;
import com.huake.erp.mail.api.dto.MailAccountInfoDto;
import com.huake.erp.mail.api.enums.MailMarkTypeEnum;
import com.huake.erp.mail.api.vo.MailMarkVo;
import com.huake.erp.mail.api.vo.MailVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.DeleteTypeEnum;
import com.huake.erp.model.base.msg.CustomerErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ResultCode;
import com.huake.erp.model.system.entity.SysContact;
import com.huake.erp.model.system.vo.req.SysContactVo;
import com.huake.erp.system.service.SysContactService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 移动端客户跟进记录获取
 *
 * @author heyangyang
 * @since 2024-01-30
 */
@Service
@Slf4j
public class CrmFollowUpRecordAppService {

    @Resource
    private CrmCustomerBaseAppService crmCustomerBaseAppService;

    @Resource
    private CrmChargeUserAppService crmChargeUserappService;

    @Resource
    private SysContactService sysContactService;

    @Resource
    private RemoteMailAccountInfoService remoteMailAccountInfoService;

    @Resource
    private CrmContactRecordAppService crmContactRecordAppService;

    @Resource
    private CrmGuidingSuggestionAppService crmGuidingSuggestionAppService;

    @Resource
    private RemoteMailSendInfoService remoteMailSendInfoService;

    @Resource
    private RemoteMailReceiveRecordService remoteMailReceiveRecordService;
    @Autowired
    private OutboxService outboxService;

    /**
     * 获取跟进记录中的联系人和分管人信
     *
     * @param customerId 客户id
     * @return 取跟进记录中的联系人和分管人信
     */
    public BaseResult<CrmFollowUpRecordQueryCriteriaVo> queryCriteria(Long customerId) {
        CrmCustomerBase customerBase = crmCustomerBaseAppService.getById(customerId);
        if (Objects.isNull(customerBase)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_NOT_EXIST);
        }
        CrmFollowUpRecordQueryCriteriaVo crmFollowUpRecordQueryCriteriaVo = new CrmFollowUpRecordQueryCriteriaVo();
        // 获取分管人信息 包含历史分管人
        List<CrmChargeUserVo> chargeUsers = crmChargeUserappService.getAllChargeUserByCustomerId(customerId);
        crmFollowUpRecordQueryCriteriaVo.setChargeUsers(chargeUsers);
        // 获取客户联系人信息
        List<SysContactVo> contacts =
                sysContactService.getContactAndFieldValueByModuleIds(Collections.singletonList(customerId));
        crmFollowUpRecordQueryCriteriaVo.setContacts(contacts);
        return BaseResult.ofSuccess(crmFollowUpRecordQueryCriteriaVo);
    }


    /**
     * 批量删除移动端支持的邮件、客户联系记录和指导建议。
     *
     * @param deleteVo 删除参数
     * @return 删除结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> delete(CrmFollowUpRecordDeleteVo deleteVo) {
        log.debug("移动端删除客户跟进记录，customerId={}，count={}", deleteVo.getCustomerId(), deleteVo.getRecords().size());
        // 1. 移动端仅处理类型 1 至 3，混合请求须在执行删除前拦截线索记录。
        if (deleteVo.getRecords().stream().anyMatch(record -> Objects.equals(record.getRecordType(), NumberConstants.FOUR))) {
            BaseResult<Object> invalidRecordType = BaseResult.ofFail(ResultCode.PARAM_MISS);
            invalidRecordType.setI18nKey(CrmFollowUpRecordDeleteRecordTypeVo.INVALID_RECORD_TYPE_KEY);
            return invalidRecordType;
        }

        // 2. 校验客户及各来源记录的归属与权限。
        CrmCustomerBase customerBase = crmCustomerBaseAppService.getById(deleteVo.getCustomerId());
        if (Objects.isNull(customerBase)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_NOT_EXIST);
        }

        List<Long> contactRecordIds = deleteVo.getRecords().stream()
                .filter(o -> Objects.equals(o.getRecordType(), NumberConstants.TWO))
                .map(CrmFollowUpRecordDeleteRecordTypeVo::getId)
                .toList();
        // 校验客户和联系记录的数据
        BaseResult<Object> result = crmContactRecordAppService.checkData(deleteVo.getCustomerId(), contactRecordIds);
        if (Objects.nonNull(result)) {
            return result;
        }

        List<Long> suggestionIds = deleteVo.getRecords().stream()
                .filter(o -> Objects.equals(o.getRecordType(), NumberConstants.THREE))
                .map(CrmFollowUpRecordDeleteRecordTypeVo::getId)
                .toList();
        // 校验客户指导建议的数据
        result = crmGuidingSuggestionAppService.checkData(deleteVo.getCustomerId(), suggestionIds);
        if (Objects.nonNull(result)) {
            return result;
        }
        // 3. 校验通过后按来源执行删除。
        deleteMail(deleteVo);

        // 删除联系记录
        crmContactRecordAppService.delete(contactRecordIds);

        // 删除指导建议
        crmGuidingSuggestionAppService.delete(suggestionIds);
        log.debug("移动端删除客户跟进记录完成，customerId={}", deleteVo.getCustomerId());
        return BaseResult.ofSuccess();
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
    private Set<String> getCustomerEmails(CrmFollowUpRecordPageSelVo pageSelVo) {
        Set<String> customerEmails = Sets.newHashSet();
        // 判断联系人信息
        if (Objects.nonNull(pageSelVo.getContactId())) {
            SysContact sysContact = sysContactService.getById(pageSelVo.getContactId());
            String commonMail = Optional.ofNullable(sysContact)
                    .map(SysContact::getCommonMail)
                    .orElse(StringUtils.EMPTY);
            String alternativeMail = Optional.ofNullable(sysContact)
                    .map(SysContact::getAlternativeMail)
                    .orElse(StringUtils.EMPTY);
            customerEmails = Sets.newHashSet(commonMail, alternativeMail);
        } else {
            // 获取所有联系人邮箱
            List<SysContactVo> contactList =
                    sysContactService.getContactAndFieldValueByModuleIds(Collections.singletonList(pageSelVo.getCustomerId()));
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
     * 删除邮件
     *
     * @param deleteVo 删除的数据
     */
    private void deleteMail(CrmFollowUpRecordDeleteVo deleteVo) {
        List<MailVo> mailVos = deleteVo.getRecords().stream()
                .filter(r -> Objects.equals(r.getRecordType(), NumberConstants.INTEGER_ONE))
                .map(c -> MailVo.builder().mailId(c.getId()).dispenseType(c.getDispenseType()).build()).distinct()
                .collect(Collectors.toList());
        if (CollUtil.isEmpty(mailVos)) {
            return;
        }
        final List<Long> mailIds = mailVos.stream().map(MailVo::getMailId).toList();
        if (Objects.equals(DeleteTypeEnum.PHYSICAL_DELETE.getKey(), deleteVo.getDeleteType())) {
            // 邮件接收回收
            remoteMailReceiveRecordService.recycle(mailVos);
            return;
        }
        MailMarkVo markVo = new MailMarkVo();
        markVo.setMailVos(mailVos);
        markVo.setMailIds(mailIds);
        markVo.setMarkType(MailMarkTypeEnum.DEPRECATED.getKey());
        markVo.setMarkValue(Boolean.TRUE);
        // 邮件接收删除
        remoteMailReceiveRecordService.batchFlagMail(markVo);
    }
}
