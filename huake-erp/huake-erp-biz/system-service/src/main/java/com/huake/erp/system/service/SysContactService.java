package com.huake.erp.system.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.ReflectUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.annotation.CrmWriteEs;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.ColumnUtil;
import com.huake.erp.common.tools.util.QuickSqlUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.entity.CrmMailRelation;
import com.huake.erp.crm.enums.CustomerConflictFieldEnum;
import com.huake.erp.crm.vo.req.CrmMailPageReqVo;
import com.huake.erp.crm.vo.resp.CrmMailPageRespVo;
import com.huake.erp.i18n.constant.I18nFieldConstant;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.mail.api.checker.MailIdUtil;
import com.huake.erp.mail.api.dto.GetRestrictCreateArchivesMailDto;
import com.huake.erp.mail.api.dto.SelectRestrictCreateArchivesDto;
import com.huake.erp.mail.api.enums.MailSettingTypeEnum;
import com.huake.erp.mail.api.feign.RemoteMailAccountSettingService;
import com.huake.erp.model.base.annotation.ReflectionMethod;
import com.huake.erp.model.base.annotation.SysEdit;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.ContactTypeCodeConstants;
import com.huake.erp.model.base.constants.ModuleConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.CrmOperateEsTypeEnum;
import com.huake.erp.model.base.enums.DefaultStatusEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.enums.OperateTypeEnum;
import com.huake.erp.model.base.enums.RedisCachePreFixEnum;
import com.huake.erp.model.base.enums.RedisDataKeyEnum;
import com.huake.erp.model.base.enums.TablePreFixEnum;
import com.huake.erp.model.base.model.KeyValuePair;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.CustomerErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.base.validation.BpUpdateGroup;
import com.huake.erp.model.base.validation.CrmUpdateGroup;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.model.system.entity.ContactTypeFiledValue;
import com.huake.erp.model.system.entity.SysContact;
import com.huake.erp.model.system.enums.CrmCompletionRateEnum;
import com.huake.erp.model.system.event.ArchiveContactChangedEvent;
import com.huake.erp.model.system.vo.req.ContactEditDataVo;
import com.huake.erp.model.system.vo.req.DeleteReqVo;
import com.huake.erp.model.system.vo.req.SysContactEmailVo;
import com.huake.erp.model.system.vo.req.SysContactPhoneVo;
import com.huake.erp.model.system.vo.req.SysContactVo;
import com.huake.erp.model.system.vo.resp.SysContactSimpleVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.dao.SysContactMapper;
import com.huake.erp.user.enums.DictDataEnum;
import com.huake.erp.user.util.DictUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.aop.framework.AopContext;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.MessageSource;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import javax.annotation.Resource;
import javax.validation.constraints.NotNull;
import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.huake.erp.model.base.constants.CommonConstants.CONTACT_CODE;

/**
 * 联系人信息表(SysContact)表服务实现类
 *
 * @author kimi
 * @since 2022-11-29
 */
@Slf4j
@Service
public class SysContactService extends ServiceImpl<SysContactMapper, SysContact> {
    @Resource
    private ContactTypeFiledValueService contactTypeFiledValueService;
    @Resource
    private CrmStatArchiveCompletionRateService crmStatArchiveCompletionRateService;
    @Resource(name = "virThreadPoolExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    @Resource
    private SysContactService sysContactService;
    @Resource
    private IService crmMailRelationService = SpringUtil.getBean("crmMailRelationService");
    @Resource
    private RemoteMailAccountSettingService remoteMailAccountSettingService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private MessageSource messageSource;
    @Resource
    private ApplicationEventPublisher applicationEventPublisher;

    /**
     * 通过ID查询单条数据
     *
     * @param contactId 主键
     * @return 实例对象
     */
    public BaseResult<SysContactVo> getContactOne(Long contactId) {
        SysContactVo contact = getContactDateByContactId(contactId);
        if (ObjectUtil.isNull(contact)) {
            throw new ServiceException(AdminErrorCode.CUSTOM_CUSTOMER_CONTACT_NOT_EXIST);
        }
        return BaseResult.ofSuccess(contact);
    }

    /**
     * 通过ID查询单条数据
     *
     * @param contactId 主键
     * @return 实例对象
     */
    public SysContactVo getContactDateByContactId(Long contactId) {
        SysContactVo contact = baseMapper.getContactOne(contactId);
        if (ObjectUtil.isNull(contact)) {
            return null;
        }
        fillSystemCreateName(contact);
        contact.setContactTypeList(contactTypeFiledValueService.list(new LambdaQueryWrapper<ContactTypeFiledValue>()
                .eq(ContactTypeFiledValue::getContactId, contactId)
                .eq(ContactTypeFiledValue::getOrgId, SecurityUtil.getUser().getOrgId())
                .orderByDesc(ContactTypeFiledValue::getAuxId)));
        return contact;
    }

    /**
     * 通过模块id查询列表
     *
     * @param moduleId 客户id
     * @return 实例对象
     */
    public BaseResult<List<SysContactVo>> getContactList(Long moduleId, Integer status) {
        List<SysContactVo> contactList = baseMapper.getContactList(moduleId, status);
        if (CollUtil.isEmpty(contactList)) {
            return BaseResult.ofSuccess(contactList);
        }
        fillSystemCreateName(contactList);
        setFieldValue(contactList);
        return BaseResult.ofSuccess(contactList);
    }

    public BaseResult<List<SysContactPhoneVo>> phone(Long moduleId) {
        List<SysContactPhoneVo> phoneList = new ArrayList<>();
        if (Objects.isNull(moduleId)) {
            return BaseResult.ofSuccess(phoneList);
        }
        List<SysContactVo> contactList = baseMapper.getContactList(moduleId, EnableDisableEnum.ENABLE.getValue());
        if (CollUtil.isEmpty(contactList)) {
            return BaseResult.ofSuccess(phoneList);
        }
        List<ContactTypeFiledValue> filedValueList = contactTypeFiledValueService.getBaseMapper().selectListByContactIds(
                contactList.stream().map(SysContactVo::getContactId).toList());
        Map<Long, List<ContactTypeFiledValue>> filedMap = new HashMap<>();
        if (CollUtil.isNotEmpty(filedValueList)) {
            filedMap = filedValueList.stream().collect(Collectors.groupingBy(ContactTypeFiledValue::getContactId));
        }
        for (SysContactVo c : contactList) {
            SysContactPhoneVo phoneVo = new SysContactPhoneVo();
            phoneVo.setContactId(c.getContactId());
            phoneVo.setContactName(c.getContactName());
            if (filedMap.containsKey(c.getContactId())) {
                List<ContactTypeFiledValue> filedValues = filedMap.get(c.getContactId());
                phoneVo.setPhone(filedValues.stream().filter(f -> ContactTypeCodeConstants.PHONE.equals(f.getContactTypeCode()))
                        .map(ContactTypeFiledValue::getValue).findFirst().orElse(null));
                phoneVo.setLandlinePhone(filedValues.stream().filter(f -> ContactTypeCodeConstants.LANDLINE_PHONE.equals(f.getContactTypeCode()))
                        .map(ContactTypeFiledValue::getValue).findFirst().orElse(null));
                phoneVo.setWorkPhone(filedValues.stream().filter(f -> ContactTypeCodeConstants.WORK_PHONE.equals(f.getContactTypeCode()))
                        .map(ContactTypeFiledValue::getValue).findFirst().orElse(null));
            }
            phoneList.add(phoneVo);
        }
        return BaseResult.ofSuccess(phoneList);
    }

    private void setFieldValue(List<SysContactVo> contactList) {
        List<ContactTypeFiledValue> filedValueList = contactTypeFiledValueService.getBaseMapper().selectListByContactIds(
                contactList.stream().map(SysContactVo::getContactId).toList());
        if (CollUtil.isNotEmpty(filedValueList)) {
            Map<Long, List<ContactTypeFiledValue>> filedMap = filedValueList.stream().collect(Collectors.groupingBy(ContactTypeFiledValue::getContactId));
            contactList.forEach(c -> c.setContactTypeList(filedMap.getOrDefault(c.getContactId(), CollUtil.newArrayList())));
        }
    }

    /**
     * 通过模块id集合查询列表
     *
     * @param moduleIds 模块ids
     * @return 实例对象
     */
    public List<SysContactVo> getContactAndFieldValueByModuleIds(List<Long> moduleIds) {
        List<SysContactVo> contactList = baseMapper.getContactListByModuleIds(moduleIds);
        if (CollUtil.isEmpty(contactList)) {
            return contactList;
        }
        fillSystemCreateName(contactList);
        setFieldValue(contactList);
        return contactList;
    }

    public List<SysContactVo> getContactAndFieldValueByContactIds(List<Long> contactIds) {
        if (CollUtil.isEmpty(contactIds)) {
            return Collections.emptyList();
        }
        List<SysContact> contacts = listByIds(contactIds);
        if (CollUtil.isEmpty(contacts)) {
            return Collections.emptyList();
        }
        Map<Long, SysContactVo> contactVoMap = new HashMap<>();
        for (SysContact contact : contacts) {
            SysContactVo contactVo = new SysContactVo();
            BeanUtil.copyProperties(contact, contactVo);
            fillSystemCreateName(contactVo);
            contactVo.setContactTypeList(CollUtil.newArrayList());
            contactVoMap.put(contact.getContactId(), contactVo);
        }
        List<ContactTypeFiledValue> filedValueList = contactTypeFiledValueService.getBaseMapper()
                .selectListByContactIds(new ArrayList<>(contactVoMap.keySet()));
        if (CollUtil.isNotEmpty(filedValueList)) {
            Map<Long, List<ContactTypeFiledValue>> filedMap = filedValueList.stream()
                    .collect(Collectors.groupingBy(ContactTypeFiledValue::getContactId));
            contactVoMap.forEach((contactId, contactVo) ->
                    contactVo.setContactTypeList(filedMap.getOrDefault(contactId, CollUtil.newArrayList())));
        }
        return contactIds.stream().map(contactVoMap::get).filter(Objects::nonNull).toList();
    }

    public List<SysContactVo> getContactsByModuleIds(List<Long> moduleIds) {
        List<SysContactVo> contactList = baseMapper.getContactListByModuleIds(moduleIds);
        fillSystemCreateName(contactList);
        return contactList;
    }

    private void fillSystemCreateName(List<SysContactVo> contactList) {
        if (CollUtil.isEmpty(contactList)) {
            return;
        }
        String systemName = i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATE_NAME, UserLocaleContextHolder.getLocale());
        contactList.stream()
                .filter(Objects::nonNull)
                .filter(contact -> Objects.equals(contact.getCreateBy(), CommonConstants.SYSTEM_BY))
                .filter(contact -> CharSequenceUtil.isBlank(contact.getCreateName()))
                .forEach(contact -> contact.setCreateName(systemName));
    }

    private void fillSystemCreateName(SysContactVo contact) {
        if (Objects.isNull(contact)) {
            return;
        }
        if (Objects.equals(contact.getCreateBy(), CommonConstants.SYSTEM_BY) && CharSequenceUtil.isBlank(contact.getCreateName())) {
            contact.setCreateName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATE_NAME, UserLocaleContextHolder.getLocale()));
        }
    }


    /**
     * 通过模块id查询联系人邮箱
     *
     * @param moduleIds 模块ids
     * @return 邮箱
     */
    public Map<Long, Set<String>> getContactMailMapByModuleIds(Set<Long> moduleIds) {
        List<SysContactVo> sysContactVos = getContactsByModuleIds(Lists.newArrayList(moduleIds));
        Map<Long, List<SysContactVo>> moduleMap = sysContactVos.stream().collect(Collectors.groupingBy(SysContactVo::getModuleId));

        Map<Long, Set<String>> mailMap = Maps.newHashMap();
        moduleMap.forEach((k, v) -> {
            Set<String> commonMails = v.stream().map(SysContactVo::getCommonMail).filter(StringUtils::isNotBlank).collect(Collectors.toSet());
            Set<String> alternativeMails = v.stream().map(SysContactVo::getAlternativeMail).filter(StringUtils::isNotBlank).collect(Collectors.toSet());
            commonMails.addAll(alternativeMails);
            mailMap.put(k, commonMails);
        });
        return mailMap;
    }

    /**
     * 通过模块id查询有邮箱的联系人
     *
     * @param moduleIds 模块ids
     * @param orgId     组织id
     * @param tenantId  租户id
     * @return 邮箱
     */
    public List<SysContact> getExistMailContactByModuleIds(List<Long> moduleIds, Long orgId, Long tenantId) {
        return baseMapper.getExistMailContactByModuleIds(moduleIds, orgId, tenantId);
    }

    /**
     * 查询联系人简单信息 ps:只查询联系人名称和id
     *
     * @param moduleIds 模块ids
     * @return #{@link Map<Long, List<SysContactSimpleVo>>}
     */
    public Map<Long, List<SysContactSimpleVo>> getSimpleContactByModuleIds(List<Long> moduleIds) {
        List<SysContactSimpleVo> contactList = baseMapper.getSimpleContactByModuleIds(moduleIds);
        return contactList.stream().collect(Collectors.groupingBy(SysContactSimpleVo::getModuleId));
    }

    public List<SysContactVo> getEnableContactListByModuleIds(List<Long> moduleIds) {
        List<SysContactVo> contactList = baseMapper.getEnableContactListByModuleIds(moduleIds);
        if (CollUtil.isEmpty(contactList)) {
            return contactList;
        }
        setFieldValue(contactList);
        return contactList;
    }

    /**
     * 对联系人进行校验
     *
     * @param sysContactVo 新增修改实体类
     * @param moduleId     被排除校验的模块id
     */
    public BaseResult<Object> check(@Validated SysContactVo sysContactVo, Long moduleId) {
        log.info("Check contact information，sysContactVo={}", sysContactVo);
        String commonMail = sysContactVo.getCommonMail();
        String alternativeMail = sysContactVo.getAlternativeMail();
        List<ContactTypeFiledValue> contactTypeList = sysContactVo.getContactTypeList();
        if (CollUtil.isEmpty(contactTypeList) && CharSequenceUtil.isBlank(alternativeMail) && CharSequenceUtil.isBlank(commonMail)) {
            throw new ServiceException(CustomerErrorCode.CONTACT_WAY_REQUIRED);
        }
        // 限制建档校验
        if (CharSequenceUtil.isNotBlank(commonMail) && restrictCreateArchivesCheck(commonMail)) {
            throw new ServiceException(CustomerErrorCode.CONTACT_COMMON_MAIL_RESTRICT_CREATE);
        }
        if (CharSequenceUtil.isNotBlank(alternativeMail) && restrictCreateArchivesCheck(alternativeMail)) {
            throw new ServiceException(CustomerErrorCode.CONTACT_ALTERNATIVE_MAIL_RESTRICT_CREATE);
        }
        //校验合法性
        if (Boolean.FALSE.equals(DefaultStatusEnum.checkValue(sysContactVo.getIsDefault()))) {
            throw new ServiceException(CommonErrorCode.DEFAULT_STATUS_INVALID);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        Long orgId = user.getOrgId();
        //校验邮箱
        if (CharSequenceUtil.isNotBlank(commonMail) && customerCheckMail(sysContactVo.getContactId(), orgId,
                commonMail, null, sysContactVo.getModuleName())) {
            throw new ServiceException(CustomerErrorCode.CONTACT_COMMON_MAIL_IS_EXISTS);
        }
        if (CharSequenceUtil.isNotBlank(alternativeMail) && customerCheckMail(sysContactVo.getContactId(), orgId,
                null, alternativeMail, sysContactVo.getModuleName())) {
            throw new ServiceException(CustomerErrorCode.CONTACT_ALTERNATIVE_MAIL_IS_EXISTS);
        }
        //客户联系人需校验公司下重复性
        if (sysContactVo.getIsCheckedSave() == null) {
            if (Objects.equals(sysContactVo.getModuleName(), ModuleConstants.CUSTOMER) && CollUtil.isNotEmpty(contactTypeList)) {
                List<ContactTypeFiledValue> contactTypeFiledValues = contactTypeList.stream().filter(c ->
                        CharSequenceUtil.isNotBlank(c.getValue())
                                && ContactTypeCodeConstants.IS_NEED_CHECK_UNIQUE
                                .contains(c.getContactTypeCode())).toList();
                if (CollUtil.isNotEmpty(contactTypeFiledValues)) {
                    Set<Long> ignoreContactIds = new HashSet<>();
                    // 查询是否有重复联系方式
                    if (Objects.nonNull(sysContactVo.getContactId())) {
                        ignoreContactIds.add(sysContactVo.getContactId());
                    }
                    List<ContactTypeFiledValue> existsContactList = contactTypeFiledValueService
                            .getDuplicateContactTypeFiledValue(contactTypeFiledValues, ignoreContactIds, user.getOrgId(), sysContactVo.getModuleName(), null);
                    if (CollUtil.isNotEmpty(existsContactList)) {
                        Map<String, List<ContactTypeFiledValue>> existsContactTypeMap = existsContactList.stream().collect(Collectors.groupingBy(ContactTypeFiledValue::getContactTypeCode));
                        for (ContactTypeFiledValue field : contactTypeFiledValues) {
                            if (existsContactTypeMap.containsKey(field.getContactTypeCode())) {
                                return BaseResult.ofFailWithArgs(CommonErrorCode.IS_EXIST, field.getAuxName());
                            }
                        }
                    }
                }
            }
        }
        // 疑似建档
        if (CharSequenceUtil.isNotBlank(commonMail) && checkCommonMailSuspected(sysContactVo.getModuleId(), sysContactVo.getContactId(), commonMail, orgId)) {
            return BaseResult.ofSuccess(CustomerErrorCode.CONTACT_COMPANY_EMAIL_SUFFIX_EXISTS);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 对客户联系人其他联系方式重复校验
     *
     * @param contactTypeFiledValue 校验的实体类
     * @param excludeModuleId       排查的当前客户ID
     */
    public BaseResult<Object> customerOtherDuplicationCheck(ContactTypeFiledValue contactTypeFiledValue, Long excludeModuleId) {
        // 联系人属性值的重复性校验
        if (Objects.isNull(contactTypeFiledValue)) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        if (!ContactTypeCodeConstants.IS_NEED_CHECK_UNIQUE.contains(contactTypeFiledValue.getContactTypeCode())) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        Long orgId = user.getOrgId();
        contactTypeFiledValue.setOrgId(orgId);
        if (ContactTypeCodeConstants.PHONE_TYPE.contains(contactTypeFiledValue.getContactTypeCode())) {
            contactTypeFiledValue.setCleanValue(cleanContactPhone(contactTypeFiledValue.getValue()));
        }
        Long count = contactTypeFiledValueService.countContactTypeFiledValue(contactTypeFiledValue, excludeModuleId);
        if (count > 0) {
            Locale locale = UserLocaleContextHolder.getLocale();
            String message = messageSource.getMessage(String.valueOf(CommonErrorCode.IS_EXIST.getCode()), new Object[]{contactTypeFiledValue.getAuxName()}, locale);
            return BaseResult.ofSuccess(message);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 对客户联系人邮箱重复校验
     *
     * @param sysContactVo 校验的实体类
     */
    public BaseResult<Object> customerMailDuplicationCheck(SysContactVo sysContactVo) {
        String commonMail = sysContactVo.getCommonMail();
        SecurityUserInfo user = SecurityUtil.getUser();
        Long orgId = user.getOrgId();
        Set<String> duplicationCodes = new HashSet<>();
        boolean commonMailIsDuplication = false;
        boolean commonMailEnable = false;
        //校验邮箱
        if (CharSequenceUtil.isNotBlank(commonMail)) {
            List<Map<String, Object>> commonMailDuplicationCodes = getMailDuplicationCustomerCode(sysContactVo.getModuleId(), commonMail, orgId);
            if (CollUtil.isNotEmpty(commonMailDuplicationCodes)) {
                commonMailIsDuplication = true;
                duplicationCodes.addAll(commonMailDuplicationCodes.stream().map(m -> (String) m.get("customerCode")).collect(Collectors.toSet()));
                commonMailEnable = commonMailDuplicationCodes.stream().anyMatch(m -> (Long) m.get("enableCommonMergeCount") > 0L);
            }
        }
        boolean alternativeMailIsDuplication = false;
        boolean alternativeMailEnable = false;
        String alternativeMail = sysContactVo.getAlternativeMail();
        if (CharSequenceUtil.isNotBlank(alternativeMail)) {
            List<Map<String, Object>> alternativeMailDuplicationCodes = getMailDuplicationCustomerCode(sysContactVo.getModuleId(), alternativeMail, orgId);
            if (CollUtil.isNotEmpty(alternativeMailDuplicationCodes)) {
                alternativeMailIsDuplication = true;
                duplicationCodes.addAll(alternativeMailDuplicationCodes.stream().map(m -> (String) m.get("customerCode")).collect(Collectors.toSet()));
                alternativeMailEnable = alternativeMailDuplicationCodes.stream().anyMatch(m -> (Long) m.get("enableCommonMergeCount") > 0L);
            }
        }
        if (!commonMailIsDuplication && !alternativeMailIsDuplication) {
            return BaseResult.ofSuccess();
        }
        String duplicationMail = "[";
        Locale locale = UserLocaleContextHolder.getLocale();

        if (commonMailIsDuplication) {
            duplicationMail += i18nConverter.convertConstant(I18nFieldConstant.SYSCONTACTVO_COMMONMAIL, locale);
        }
        if (alternativeMailIsDuplication) {
            duplicationMail += i18nConverter.convertConstant(I18nFieldConstant.SYSCONTACTVO_ALTERNATIVEMAIL, locale);
        }
        duplicationMail += "]";
        String message = i18nConverter.convertConstant(CustomerErrorCode.CONTACT_CONTACT_MAIL_OTHER_CUSTOMER_IS_EXISTS.getCode(), locale);
        if (commonMailEnable || alternativeMailEnable) {
            message = i18nConverter.convertConstant(CustomerErrorCode.CONTACT_CONTACT_MAIL_ENABLE_MERGE_IS_EXISTS.getCode(), locale);
        }
        String customerCode = String.join(", ", duplicationCodes);
        String format = StrUtil.format(message, duplicationMail, customerCode);
        return BaseResult.ofSuccess(format);
    }

    /**
     * 对客户联系人邮箱限制与疑似建档校验
     *
     * @param sysContactVo 校验的实体类
     */
    public BaseResult<Object> customerMailRestrictCheck(SysContactVo sysContactVo) {
        String commonMail = sysContactVo.getCommonMail();
        SecurityUserInfo user = SecurityUtil.getUser();
        Long orgId = user.getOrgId();
        //校验邮箱
        if (CharSequenceUtil.isNotBlank(commonMail) && restrictCreateArchivesCheck(commonMail)) {
            return BaseResult.ofFail(CustomerErrorCode.CONTACT_COMMON_MAIL_RESTRICT_CREATE);
        }
        String alternativeMail = sysContactVo.getAlternativeMail();
        if (CharSequenceUtil.isNotBlank(alternativeMail) && restrictCreateArchivesCheck(alternativeMail)) {
            return BaseResult.ofFail(CustomerErrorCode.CONTACT_ALTERNATIVE_MAIL_RESTRICT_CREATE);
        }
        // 疑似建档
        if (CharSequenceUtil.isNotBlank(commonMail) && checkCommonMailSuspected(sysContactVo.getModuleId(), sysContactVo.getContactId(), commonMail, orgId)) {
            String msg = i18nConverter.convertConstant(CustomerErrorCode.CONTACT_COMPANY_EMAIL_SUFFIX_EXISTS.getCode(), UserLocaleContextHolder.getLocale());
            ErrorCodeModel date = new ErrorCodeModel(CustomerErrorCode.CONTACT_COMPANY_EMAIL_SUFFIX_EXISTS.getCode(), msg);
            return BaseResult.ofSuccess(date);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 对客户联系人进行校验
     *
     * @param sysContactVo 新增修改实体类
     */
    public BaseResult<Object> customerCheck(SysContactVo sysContactVo) {
        String commonMail = sysContactVo.getCommonMail();
        String alternativeMail = sysContactVo.getAlternativeMail();
        // 限制建档校验
        if (CharSequenceUtil.isNotBlank(commonMail) && restrictCreateArchivesCheck(commonMail)) {
            throw new ServiceException(CustomerErrorCode.CONTACT_COMMON_MAIL_RESTRICT_CREATE);
        }
        if (CharSequenceUtil.isNotBlank(alternativeMail) && restrictCreateArchivesCheck(alternativeMail)) {
            throw new ServiceException(CustomerErrorCode.CONTACT_ALTERNATIVE_MAIL_RESTRICT_CREATE);
        }
        //校验合法性
        if (Objects.nonNull(sysContactVo.getIsDefault()) && Boolean.FALSE.equals(DefaultStatusEnum.checkValue(sysContactVo.getIsDefault()))) {
            throw new ServiceException(CommonErrorCode.DEFAULT_STATUS_INVALID);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        Long orgId = user.getOrgId();
        //校验邮箱
        if ((CharSequenceUtil.isNotBlank(commonMail) || CharSequenceUtil.isNotBlank(alternativeMail)) &&
                singleCustomerCheckMail(sysContactVo.getModuleId(), sysContactVo.getContactId(), orgId, commonMail,
                        alternativeMail, sysContactVo.getModuleName())) {
            return BaseResult.ofFail(CustomerErrorCode.CONTACT_COMMON_ALTERNATIVE_MAIL_IS_EXISTS);
        }
        if (!shouldCheckCustomerCrossConflict(sysContactVo)) {
            return BaseResult.ofSuccess();
        }
        // 复用批量校验逻辑，对手机号、微信等做全面的跨客户重复校验
        List<String> conflictFieldsList = getCustomerConflictFields(user);
        BaseResult<Object> batchCheckRes = customerBatchCheck(Collections.singletonList(sysContactVo), conflictFieldsList, user);
        if (!batchCheckRes.isSuccess()) {
            return batchCheckRes;
        }

        return BaseResult.ofSuccess();
    }

    public BaseResult<Object> customerBatchCheck(List<SysContactVo> contactList, List<String> conflictFieldsList, SecurityUserInfo user) {
        if (CollUtil.isEmpty(contactList)) {
            return BaseResult.ofFail(CustomerErrorCode.CONTACT_NOT_NULL);
        }
        // 本身检查 (内部校验多条数据的常用/备用邮箱重复)
        checkContacts(contactList);
        // 校验合法性
        long isDefaultErrorCount = contactList.stream().map(c -> DefaultStatusEnum.checkValue(c.getIsDefault())).filter(Boolean.FALSE::equals).count();
        if (isDefaultErrorCount > NumberConstants.LONG_ZERO) {
            return BaseResult.ofFail(CommonErrorCode.DEFAULT_STATUS_INVALID);
        }
        // 与数据库的数据进行校验
        // 限制建档校验
        Set<String> commonMails = contactList.stream().map(SysContactVo::getCommonMail)
                .filter(CharSequenceUtil::isNotBlank).collect(Collectors.toSet());
        Set<String> alternativeMails = contactList.stream().map(SysContactVo::getAlternativeMail)
                .filter(CharSequenceUtil::isNotBlank).collect(Collectors.toSet());
        Set<String> mails = new HashSet<>();
        if (CollUtil.isNotEmpty(commonMails)) {
            mails.addAll(commonMails);
        }
        if (CollUtil.isNotEmpty(alternativeMails)) {
            mails.addAll(alternativeMails);
        }
        if (CollUtil.isNotEmpty(mails)) {
            GetRestrictCreateArchivesMailDto reqDto = new GetRestrictCreateArchivesMailDto();
            reqDto.setEmails(new ArrayList<>(mails));
            reqDto.setMailSettingType(MailSettingTypeEnum.RESTRICT.getKey());
            reqDto.setOrgId(user.getOrgId());
            reqDto.setTenantId(user.getTenantId());
            Collection<String> restrictCreateArchivesMail = remoteMailAccountSettingService.getRestrictCreateArchivesMail(reqDto).getData();
            if (CollUtil.isNotEmpty(restrictCreateArchivesMail)) {
                return BaseResult.ofFailWithArgs(AdminErrorCode.E16696, CollUtil.join(restrictCreateArchivesMail, StrPool.COMMA));
            }
        }
        // 重复校验 (只对比其他客户校验)
        if (CollUtil.isNotEmpty(conflictFieldsList)) {
            List<SysContactVo> activeContactList = contactList.stream()
                    .filter(this::shouldCheckCustomerCrossConflict)
                    .toList();
            if (CollUtil.isNotEmpty(activeContactList)) {
                return checkCustomerCrossCustomerConflict(activeContactList, conflictFieldsList, user);
            }
        }
        return BaseResult.ofSuccess();
    }

    private List<Map<String, Object>> getMailDuplicationCustomerCode(Long moduleId, String mail, Long orgId) {
        return baseMapper.getMailDuplicationCustomerCode(moduleId, mail, orgId);
    }

    public BaseResult<Object> customerEnableDuplicateCheck(List<Long> contactIds) {
        List<SysContactVo> contactList = getContactAndFieldValueByContactIds(contactIds);
        if (CollUtil.isEmpty(contactList)) {
            return BaseResult.ofSuccess();
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        List<String> conflictFieldsList = getCustomerConflictFields(user);
        if (CollUtil.isEmpty(conflictFieldsList)) {
            return BaseResult.ofSuccess();
        }
        BaseResult<Object> batchSelfCheck = checkCustomerBatchSelfConflict(contactList, conflictFieldsList);
        if (!batchSelfCheck.isSuccess()) {
            return batchSelfCheck;
        }
        return checkCustomerCrossCustomerConflict(contactList, conflictFieldsList, user);
    }

    private List<String> getCustomerConflictFields(SecurityUserInfo user) {
        String realKey = RedisDataKeyEnum.CRM_CONFLICT_CONFIG.getRealKey(user.getTenantId(), user.getOrgId());
        Object configObj = RedisUtil.strGet(realKey);
        String conflictFieldsStr;
        if (configObj != null) {
            JSONObject jsonObject = JSON.parseObject(JSON.toJSONString(configObj));
            conflictFieldsStr = jsonObject.getString("conflictFields");
        } else {
            conflictFieldsStr = baseMapper.getCrmConflictFields(user.getOrgId());
        }
        if (CharSequenceUtil.isBlank(conflictFieldsStr)) {
            return Collections.emptyList();
        }
        return StrUtil.split(conflictFieldsStr, ',');
    }

    private BaseResult<Object> checkCustomerCrossCustomerConflict(List<SysContactVo> contactList, Collection<String> checkFields,
                                                                  SecurityUserInfo user) {
        Long orgId = user.getOrgId();
        for (SysContactVo sysContactVo : contactList) {
            if (checkFields.contains(CustomerConflictFieldEnum.COMMON_MAIL.getFieldCode())
                    && CharSequenceUtil.isNotBlank(sysContactVo.getCommonMail())) {
                List<Map<String, Object>> codes = getMailDuplicationCustomerCode(sysContactVo.getModuleId(),
                        sysContactVo.getCommonMail(), orgId);
                if (CollUtil.isNotEmpty(codes)) {
                    return BaseResult.ofFailWithArgs(CommonErrorCode.IS_EXIST, CustomerConflictFieldEnum.COMMON_MAIL.getFieldName());
                }
            }
            if (checkFields.contains(CustomerConflictFieldEnum.ALTERNATIVE_MAIL.getFieldCode())
                    && CharSequenceUtil.isNotBlank(sysContactVo.getAlternativeMail())) {
                List<Map<String, Object>> codes = getMailDuplicationCustomerCode(sysContactVo.getModuleId(),
                        sysContactVo.getAlternativeMail(), orgId);
                if (CollUtil.isNotEmpty(codes)) {
                    return BaseResult.ofFailWithArgs(CommonErrorCode.IS_EXIST, CustomerConflictFieldEnum.ALTERNATIVE_MAIL.getFieldName());
                }
            }
            List<ContactTypeFiledValue> contactTypeList = sysContactVo.getContactTypeList();
            if (CollUtil.isEmpty(contactTypeList)) {
                continue;
            }
            List<ContactTypeFiledValue> extChecks = new ArrayList<>();
            for (ContactTypeFiledValue field : contactTypeList) {
                String typeCode = field.getContactTypeCode();
                String val = field.getValue();
                if (checkFields.contains(typeCode) && CharSequenceUtil.isNotBlank(val)) {
                    field.setModuleName(ModuleConstants.CUSTOMER);
                    field.setOrgId(user.getOrgId());
                    if (ContactTypeCodeConstants.PHONE_TYPE.contains(field.getContactTypeCode())) {
                        field.setCleanValue(cleanContactPhone(field.getValue()));
                    }
                    extChecks.add(field);
                }
            }
            if (CollUtil.isEmpty(extChecks)) {
                continue;
            }
            List<ContactTypeFiledValue> exists = contactTypeFiledValueService.getDuplicateContactTypeFiledValue(
                    extChecks, null, user.getOrgId(), ModuleConstants.CUSTOMER, sysContactVo.getModuleId());
            if (CollUtil.isNotEmpty(exists)) {
                return BaseResult.ofFailWithArgs(CommonErrorCode.IS_EXIST, exists.get(0).getAuxName());
            }
        }
        return BaseResult.ofSuccess();
    }

    private BaseResult<Object> checkCustomerBatchSelfConflict(List<SysContactVo> contactList, Collection<String> checkFields) {
        if (contactList.size() <= NumberConstants.ONE) {
            return BaseResult.ofSuccess();
        }
        for (SysContactVo sysContactVo : contactList) {
            if (checkFields.contains(CustomerConflictFieldEnum.COMMON_MAIL.getFieldCode())
                    && CharSequenceUtil.isNotBlank(sysContactVo.getCommonMail())
                    && hasBatchMailConflict(contactList, sysContactVo, sysContactVo.getCommonMail())) {
                return BaseResult.ofFailWithArgs(CommonErrorCode.IS_EXIST, CustomerConflictFieldEnum.COMMON_MAIL.getFieldName());
            }
            if (checkFields.contains(CustomerConflictFieldEnum.ALTERNATIVE_MAIL.getFieldCode())
                    && CharSequenceUtil.isNotBlank(sysContactVo.getAlternativeMail())
                    && hasBatchMailConflict(contactList, sysContactVo, sysContactVo.getAlternativeMail())) {
                return BaseResult.ofFailWithArgs(CommonErrorCode.IS_EXIST, CustomerConflictFieldEnum.ALTERNATIVE_MAIL.getFieldName());
            }
            List<ContactTypeFiledValue> contactTypeList = sysContactVo.getContactTypeList();
            if (CollUtil.isEmpty(contactTypeList)) {
                continue;
            }
            for (ContactTypeFiledValue field : contactTypeList) {
                if (checkFields.contains(field.getContactTypeCode())
                        && CharSequenceUtil.isNotBlank(field.getValue())
                        && hasBatchContactTypeConflict(contactList, sysContactVo, field)) {
                    return BaseResult.ofFailWithArgs(CommonErrorCode.IS_EXIST, field.getAuxName());
                }
            }
        }
        return BaseResult.ofSuccess();
    }

    private boolean hasBatchMailConflict(List<SysContactVo> contactList, SysContactVo currentContact, String currentMail) {
        return contactList.stream().anyMatch(other ->
                !Objects.equals(other.getModuleId(), currentContact.getModuleId())
                        && !Objects.equals(other.getContactId(), currentContact.getContactId())
                        && (CharSequenceUtil.equalsIgnoreCase(currentMail, other.getCommonMail())
                        || CharSequenceUtil.equalsIgnoreCase(currentMail, other.getAlternativeMail())));
    }

    private boolean hasBatchContactTypeConflict(List<SysContactVo> contactList, SysContactVo currentContact,
                                                ContactTypeFiledValue currentField) {
        String currentValue = normalizeContactTypeValue(currentField);
        if (CharSequenceUtil.isBlank(currentValue)) {
            return false;
        }
        return contactList.stream()
                .filter(other -> !Objects.equals(other.getModuleId(), currentContact.getModuleId())
                        && !Objects.equals(other.getContactId(), currentContact.getContactId()))
                .map(SysContactVo::getContactTypeList)
                .filter(CollUtil::isNotEmpty)
                .flatMap(Collection::stream)
                .anyMatch(otherField -> CharSequenceUtil.equals(currentField.getContactTypeCode(), otherField.getContactTypeCode())
                        && CharSequenceUtil.isNotBlank(otherField.getValue())
                        && CharSequenceUtil.equalsIgnoreCase(currentValue, normalizeContactTypeValue(otherField)));
    }

    private String normalizeContactTypeValue(ContactTypeFiledValue field) {
        if (field == null || CharSequenceUtil.isBlank(field.getValue())) {
            return null;
        }
        if (ContactTypeCodeConstants.PHONE_TYPE.contains(field.getContactTypeCode())) {
            return cleanContactPhone(field.getValue());
        }
        return field.getValue();
    }

    private boolean shouldCheckCustomerCrossConflict(SysContactVo sysContactVo) {
        return !Objects.equals(resolveContactStatus(sysContactVo), EnableDisableEnum.DISABLE.getValue());
    }

    private Integer resolveContactStatus(SysContactVo sysContactVo) {
        if (Objects.nonNull(sysContactVo.getContactStatus())) {
            return sysContactVo.getContactStatus();
        }
        if (Objects.nonNull(sysContactVo.getContactId())) {
            SysContact contact = getById(sysContactVo.getContactId());
            if (Objects.nonNull(contact) && Objects.nonNull(contact.getContactStatus())) {
                return contact.getContactStatus();
            }
        }
        return EnableDisableEnum.ENABLE.getValue();
    }

    /**
     * 检查是否疑似建档
     *
     * @param contactId 联系人id
     * @param email     邮箱
     * @return boolean
     */
    private boolean checkCommonMailSuspected(Long moduleId, Long contactId, String email, Long orgId) {
        String mailSuffix = MailIdUtil.handleContactDomain(email);
        return baseMapper.countCommonMailSuffixCustomers(moduleId, contactId, mailSuffix, orgId) > NumberConstants.ZERO;
    }

    public Long getFirstModuleIdByEmail(String mail, Long orgId, Long tenantId) {
        return baseMapper.getFirstModuleIdByEmail(mail, orgId, tenantId);
    }

    /**
     * 校验传入的多个联系人的联系邮箱、备用邮箱、联系电话、固定座机、工作电话是否重复
     *
     * @param contactVos 联系人集合
     */
    public void checkContacts(List<SysContactVo> contactVos) {
        if (CollUtil.isEmpty(contactVos)) {
            return;
        }
        if (contactVos.size() > 1) {
            boolean hasDuplicateMail = contactVos.stream().flatMap(contact -> {
                        List<String> mails = new ArrayList<>();
                        if (CharSequenceUtil.isNotEmpty(contact.getCommonMail())) {
                            mails.add(contact.getCommonMail());
                        }
                        if (CharSequenceUtil.isNotEmpty(contact.getAlternativeMail())) {
                            mails.add(contact.getAlternativeMail());
                        }
                        return mails.stream();
                    })
                    .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()))
                    .values().stream().anyMatch(count -> count > 1);
            if (hasDuplicateMail) {
                throw new ServiceException(AdminErrorCode.E16695);
            }
        }
    }


    /**
     * 校验联系人邮箱是否与其他联系人邮箱重复
     *
     * @param contactId       联系人 id
     * @param orgId           组织 id
     * @param commonMail      联系邮箱
     * @param alternativeMail 备用邮箱
     * @param moduleName      模块名称
     * @return boolean
     */
    private boolean customerCheckMail(Long contactId, Long orgId, String commonMail, String alternativeMail, String moduleName) {
        return baseMapper.customerCheckMail(contactId, orgId, commonMail, alternativeMail, moduleName) > NumberConstants.LONG_ZERO;
    }

    /**
     * 校验单个客户内联系人邮箱是否与其他联系人邮箱重复
     *
     * @param moduleId        客户 id
     * @param contactId       当前联系人id
     * @param orgId           组织 id
     * @param commonMail      联系邮箱
     * @param alternativeMail 备用邮箱
     * @param moduleName      模块名称
     * @return boolean
     */
    private boolean singleCustomerCheckMail(Long moduleId, Long contactId, Long orgId, String commonMail, String alternativeMail, String moduleName) {
        return baseMapper.singleCustomerCheckMail(moduleId, contactId, orgId, commonMail, alternativeMail, moduleName) > NumberConstants.LONG_ZERO;
    }

    /**
     * 限制建档校验
     *
     * @param email 邮箱
     */
    private boolean restrictCreateArchivesCheck(String email) {
        SecurityUserInfo user = SecurityUtil.getUser();
        SelectRestrictCreateArchivesDto reqDto = new SelectRestrictCreateArchivesDto();
        reqDto.setEmail(email);
        reqDto.setMailSettingType(MailSettingTypeEnum.RESTRICT.getKey());
        reqDto.setOrgId(user.getOrgId());
        reqDto.setTenantId(user.getTenantId());
        try {
            BaseResult<Long> longBaseResult = remoteMailAccountSettingService.selectRestrictCreateArchives(reqDto);
            return Objects.nonNull(longBaseResult) && Objects.nonNull(longBaseResult.getData()) && longBaseResult.getData() > NumberConstants.ZERO;
        } catch (Exception e) {
            log.error("限制建档数据获取异常", e);
            return false;
        }
    }

    /**
     * 新增数据
     *
     * @param sysContactVo 实例对象
     * @return 实例对象
     */
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = {"sys:contacts"}, allEntries = true)
    public BaseResult<Object> insert(SysContactVo sysContactVo) {
        log.info("Insert data，sysContactVo：{}", sysContactVo);
        //校验
        BaseResult<Object> checkResult;
        if (StringUtils.equals(sysContactVo.getModuleName(), ModuleConstants.CUSTOMER)) {
            checkResult = customerCheck(sysContactVo);
        } else {
            checkResult = check(sysContactVo, null);
        }
        if (!checkResult.isSuccess()) {
            return checkResult;
        }
        //判断是否为默认，0默认1不默认
        if (Objects.equals(sysContactVo.getIsDefault(), DefaultStatusEnum.THE_DEFAULT.getKey())) {
            //将原有默认改为非默认
            updateOtherNotDefault(sysContactVo.getModuleId());
        }
        Set<String> bandingMails = getDealMailAndUpdateTime(sysContactVo);
        SecurityUserInfo user = SecurityUtil.getUser();
        SysContact contact = new SysContact();
        BeanUtil.copyProperties(sysContactVo, contact);
        contact.setContactId(IdWorker.getId());
        contact.setContactCode(getContactCode(sysContactVo.getModuleId()));
        contact.setContactStatus(EnableDisableEnum.ENABLE.getValue());
        contact.setOrgId(user.getOrgId());
        contact.setTenantId(user.getTenantId());
        int insert = baseMapper.insert(contact);
        if (insert > 0) {
            List<ContactTypeFiledValue> contactTypeList = sysContactVo.getContactTypeList();
            if (CollUtil.isNotEmpty(contactTypeList)) {
                contactTypeList.forEach(c -> {
                    c.setContactId(contact.getContactId());
                    c.setModuleName(contact.getModuleName());
                    c.setId(IdWorker.getId());
                    c.setOrgId(contact.getOrgId());
                    c.setTenantId(contact.getTenantId());
                    if (ContactTypeCodeConstants.PHONE_TYPE.contains(c.getContactTypeCode())) {
                        c.setCleanValue(SysContactService.cleanContactPhone(c.getValue()));
                    }
                });
                contactTypeFiledValueService.saveAll(contactTypeList);
            }
        }
        // 触发计算客户完善度
        if (StringUtils.equals(sysContactVo.getModuleName(), ModuleConstants.CUSTOMER)) {
            crmStatArchiveCompletionRateService.customerArchiveCompletionRate(
                    Collections.singletonList(sysContactVo.getModuleId()), CrmCompletionRateEnum.CONTACTS_INSERT);
        }
        // 异步关联历史邮件
        if (ModuleConstants.CUSTOMER.equals(contact.getModuleName())) {
            if (CollUtil.isNotEmpty(bandingMails)) {
                processEmailListBinding(bandingMails, contact.getModuleId(), contact.getOrgId(), contact.getTenantId());
            }
        }
        if (insert > 0) {
            applicationEventPublisher.publishEvent(new ArchiveContactChangedEvent(
                    contact.getContactId(), contact.getModuleId(), contact.getTenantId(), contact.getOrgId(),
                    contact.getModuleName(), "CREATED"));
        }
        return BaseResult.ofSuccess(contact);

    }

    /**
     * 联系人的编号生成器
     *
     * @param moduleId 模块编号
     * @return 生成的编号
     */
    private String getContactCode(Long moduleId) {
        //先获取最大值
        List<SysContact> sysContacts = list(new LambdaQueryWrapper<SysContact>().eq(SysContact::getModuleId, moduleId)
                .orderByDesc(SysContact::getCreateTime));
        if (CollUtil.isEmpty(sysContacts)) {
            return String.format(CONTACT_CODE, NumberConstants.INTEGER_ONE);
        }
        String code = sysContacts.get(0).getContactCode();
        if (CharSequenceUtil.isEmpty(code)) {
            return String.format(CONTACT_CODE, NumberConstants.INTEGER_ONE);
        }
        String codeMax = code.substring(NumberConstants.THREE);
        //再自增AtomicInteger保证线程安全
        AtomicInteger count = new AtomicInteger(Integer.parseInt(codeMax));
        count.getAndAdd(NumberConstants.INTEGER_ONE);
        return String.format(CONTACT_CODE, count.get());
    }


    /**
     * 将原有默认改为非默认
     */
    public void updateOtherNotDefault(Long moduleId) {
        LambdaUpdateWrapper<SysContact> luw = new LambdaUpdateWrapper<>();
        luw.eq(SysContact::getIsDefault, DefaultStatusEnum.THE_DEFAULT.getKey())
                .eq(SysContact::getModuleId, moduleId)
                .eq(SysContact::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey());
        luw.set(SysContact::getIsDefault, DefaultStatusEnum.NOT_DEFAULT.getKey());
        baseMapper.update(luw);
    }

    @SysEdit(operateType = OperateTypeEnum.EDIT, cla = ContactEditDataVo.class,
            tablePreFix = TablePreFixEnum.CRM, keyPreFix = RedisCachePreFixEnum.CONTACT,
            beanClass = SysContactService.class, method = "getEditData")
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = {"sys:contacts"}, allEntries = true)
    public BaseResult<Object> updateCrm(SysContactVo sysContactVo, @NotNull(groups = CrmUpdateGroup.class)
    ContactEditDataVo crmContactEditDataVo) {
        updateData(sysContactVo);
        return BaseResult.ofSuccess(crmContactEditDataVo);
    }

    @SysEdit(operateType = OperateTypeEnum.EDIT, cla = ContactEditDataVo.class,
            tablePreFix = TablePreFixEnum.BP, keyPreFix = RedisCachePreFixEnum.CONTACT,
            beanClass = SysContactService.class, method = "getEditData")
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = {"sys:contacts"}, allEntries = true)
    public BaseResult<Object> updateBp(SysContactVo sysContactVo, @NotNull(groups = BpUpdateGroup.class)
    ContactEditDataVo contactEditDataVo) {
        updateData(sysContactVo);
        return BaseResult.ofSuccess(contactEditDataVo);
    }

    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = {"sys:contacts"}, allEntries = true)
    public BaseResult<Object> update(SysContactVo sysContactVo) {
        log.info("Update data，sysContactVo：{}", sysContactVo);
        //校验唯一
        BaseResult<Object> checkResult;
        if (StringUtils.equals(sysContactVo.getModuleName(), ModuleConstants.CUSTOMER)) {
            checkResult = customerCheck(sysContactVo);
        } else {
            checkResult = check(sysContactVo, null);
        }
        if (!checkResult.isSuccess()) {
            return checkResult;
        }
        SysContact contact = getById(sysContactVo.getContactId());
        if (Objects.isNull(contact)) {
            return BaseResult.ofFail(AdminErrorCode.CUSTOM_CUSTOMER_CONTACT_NOT_EXIST);
        }
        BaseResult<Object> updateResult = BaseResult.ofFail(CommonErrorCode.EDIT_FAIL);
        // 根据module名称执行不同的方法
        if (Objects.equals(ModuleConstants.CUSTOMER, sysContactVo.getModuleName())) {
            Set<String> addMails = getAddCrmMail(sysContactVo, contact);
            Set<String> delMails = getDelCrmMail(sysContactVo, contact);
            // 重新获取代理对象
            updateResult = ((SysContactService) AopContext.currentProxy()).updateCrm(sysContactVo,
                    buildEditData(sysContactVo));
            // 触发计算客户完善度
            crmStatArchiveCompletionRateService.customerArchiveCompletionRate(
                    Collections.singletonList(sysContactVo.getModuleId()), CrmCompletionRateEnum.CONTACTS_UPDATE);
            // 首次绑定邮箱时，异步关联历史邮件
            processEmailListBinding(addMails, contact.getModuleId(), contact.getOrgId(), contact.getTenantId());
            processDelCrmMail(delMails, contact.getModuleId());
        }
        if (Objects.equals(ModuleConstants.SUPPLIER, sysContactVo.getModuleName())
                || Objects.equals(ModuleConstants.CARRIER, sysContactVo.getModuleName())
                || Objects.equals(ModuleConstants.DEALING_COMPANY,
                sysContactVo.getModuleName())) {
            // 重新获取代理对象
            updateResult = ((SysContactService) AopContext.currentProxy()).updateBp(sysContactVo,
                    buildEditData(sysContactVo));
        }
        return updateResult;
    }

    /**
     * 修改数据
     *
     * @param sysContactVo 实例对象
     */
    public void updateData(SysContactVo sysContactVo) {
        log.info("Update data，sysContactVo：{}", sysContactVo);
        SysContact contact = getById(sysContactVo.getContactId());
        if (Objects.isNull(contact)) {
            throw new ServiceException(AdminErrorCode.CUSTOM_CUSTOMER_CONTACT_NOT_EXIST);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        //校验合法性
        if (Boolean.FALSE.equals(DefaultStatusEnum.checkValue(sysContactVo.getIsDefault()))) {
            throw new ServiceException(CommonErrorCode.DEFAULT_STATUS_INVALID);
        }

        //判断是否为默认，0默认1不默认
        if (Objects.equals(sysContactVo.getIsDefault(), DefaultStatusEnum.THE_DEFAULT.getKey())) {
            //将原有默认改为非默认
            updateOtherNotDefault(sysContactVo.getModuleId());
        }
        BeanUtil.copyProperties(sysContactVo, contact);
        contact.setOrgId(user.getOrgId());
        contact.setTenantId(user.getTenantId());

        // 常见邮箱域名 备用邮箱域名
        if (CharSequenceUtil.isNotBlank(contact.getCommonMail())) {
            contact.setCommonMailDomain(MailIdUtil.handleContactDomain(contact.getCommonMail()));
        } else {
            contact.setCommonMailDomain("");
        }
        // 备用邮箱域名
        if (CharSequenceUtil.isNotBlank(contact.getAlternativeMail())) {
            contact.setAlternativeMailDomain(MailIdUtil.handleContactDomain(contact.getAlternativeMail()));
        } else {
            contact.setAlternativeMailDomain("");
        }
        int update = baseMapper.updateById(contact);
        log.info("更新联系人信息：{}", JSON.toJSONString(sysContactVo));
        if (update > 0) {
            contactTypeFiledValueService.remove(new LambdaUpdateWrapper<ContactTypeFiledValue>()
                    .eq(ContactTypeFiledValue::getContactId, contact.getContactId()));
            List<ContactTypeFiledValue> contactTypeList = sysContactVo.getContactTypeList();
            if (CollUtil.isNotEmpty(contactTypeList)) {
                contactTypeList.forEach(c -> {
                    c.setContactId(contact.getContactId());
                    c.setModuleName(contact.getModuleName());
                    c.setId(IdWorker.getId());
                    c.setOrgId(contact.getOrgId());
                    c.setTenantId(contact.getTenantId());
                    if (ContactTypeCodeConstants.PHONE_TYPE.contains(c.getContactTypeCode())) {
                        c.setCleanValue(SysContactService.cleanContactPhone(c.getValue()));
                    }
                });
                log.info("更新联系人联系信息：{}", JSON.toJSONString(contactTypeList));
                contactTypeFiledValueService.getBaseMapper().insertBatch(contactTypeList);
            }
            applicationEventPublisher.publishEvent(new ArchiveContactChangedEvent(
                    contact.getContactId(), contact.getModuleId(), contact.getTenantId(), contact.getOrgId(),
                    contact.getModuleName(), "UPDATED"));
        }
    }

    /**
     * 反射调用，勿删
     */
    @ReflectionMethod
    public ContactEditDataVo getEditData(Long contactId) {
        BaseResult<SysContactVo> contactOne = getContactOne(contactId);
        if (!contactOne.isSuccess()) {
            return null;
        }
        return buildEditData(contactOne.getData());
    }

    private ContactEditDataVo buildEditData(SysContactVo sysContactVo) {
        ContactEditDataVo contactEditDataVo = new ContactEditDataVo();
        BeanUtil.copyProperties(sysContactVo, contactEditDataVo);
        // todo 组装联系方式数据
        if (CollUtil.isNotEmpty(sysContactVo.getContactTypeList())) {
            Map<String, String> contactMap = sysContactVo.getContactTypeList().stream()
                    .collect(Collectors.toMap(ContactTypeFiledValue::getContactTypeCode, ContactTypeFiledValue::getValue, (oldValue, newValue) -> newValue));
            contactEditDataVo.setAlibabaQianNiu(contactMap.get(ContactTypeCodeConstants.ALI_THOUSANDS_OF_COWS));
            contactEditDataVo.setFacebook(contactMap.get(ContactTypeCodeConstants.FACEBOOK));
            contactEditDataVo.setDingTalk(contactMap.get(ContactTypeCodeConstants.DING_TALK));
            contactEditDataVo.setDouYin(contactMap.get(ContactTypeCodeConstants.DOU_YIN));
            contactEditDataVo.setInstagram(contactMap.get(ContactTypeCodeConstants.INSTAGRAM));
            contactEditDataVo.setLinkedin(contactMap.get(ContactTypeCodeConstants.LINKEDIN));
            contactEditDataVo.setMobilePhone(contactMap.get(ContactTypeCodeConstants.PHONE));
            contactEditDataVo.setTelephone(contactMap.get(ContactTypeCodeConstants.LANDLINE_PHONE));
            contactEditDataVo.setSkype(contactMap.get(ContactTypeCodeConstants.SKYPE));
            contactEditDataVo.setTikTok(contactMap.get(ContactTypeCodeConstants.TIK_TOK));
            contactEditDataVo.setTradeManager(contactMap.get(ContactTypeCodeConstants.TRADE_MANAGER));
            contactEditDataVo.setPinterest(contactMap.get(ContactTypeCodeConstants.PINTEREST));
            contactEditDataVo.setWechat(contactMap.get(ContactTypeCodeConstants.WECHAT));
            contactEditDataVo.setQq(contactMap.get(ContactTypeCodeConstants.QQ));
            contactEditDataVo.setWhatapps(contactMap.get(ContactTypeCodeConstants.WHATSAPP));
            contactEditDataVo.setTwitter(contactMap.get(ContactTypeCodeConstants.TWITTER));
            contactEditDataVo.setYouTobe(contactMap.get(ContactTypeCodeConstants.YOU_TOBE));
            contactEditDataVo.setWorkPhone(contactMap.get(ContactTypeCodeConstants.WORK_PHONE));
        }
        //性别
        if (sysContactVo.getSex() != null) {
            contactEditDataVo.setSexDetail(DictUtils.getDictLabel(DictDataEnum.SYS_USER_SEX.getDictType(),
                    sysContactVo.getSex().toString()));
        }
        //是否默认
        contactEditDataVo.setIsDefault(DefaultStatusEnum.getValueByKey(sysContactVo.getIsDefault()));
        contactEditDataVo.setIsDefaultPair(KeyValuePair.of(sysContactVo.getIsDefault(), contactEditDataVo.getIsDefault()));
        return contactEditDataVo;
    }

    /**
     * 批量删除数据
     *
     * @param deleteReqVo 入參
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = {"sys:contacts"}, allEntries = true)
    public BaseResult<Object> delete(DeleteReqVo deleteReqVo) {
        // 查询该联系人所属模块id
        LambdaQueryWrapper<SysContact> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.in(SysContact::getContactId, deleteReqVo.getIdList())
                .eq(SysContact::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey());
        List<SysContact> sysContacts = baseMapper.selectList(queryWrapper);
        deleteBatchByIds(deleteReqVo.getIdList());
        if (TablePreFixEnum.CRM.getTableNo().equals(deleteReqVo.getTableNo())) {
            List<String> removeMailAddressList = sysContacts.stream().flatMap(contact -> {
                List<String> mails = new ArrayList<>();
                if (CharSequenceUtil.isNotEmpty(contact.getCommonMail())) {
                    mails.add(contact.getCommonMail());
                }
                if (CharSequenceUtil.isNotEmpty(contact.getAlternativeMail())) {
                    mails.add(contact.getAlternativeMail());
                }
                return mails.stream();
            }).distinct().collect(Collectors.toList());
            if (CollUtil.isNotEmpty(removeMailAddressList)) {
                ReflectUtil.invoke(crmMailRelationService, "deleteCrmMailRelation", sysContacts.get(0).getModuleId(), removeMailAddressList);
            }
        }
        return BaseResult.ofSuccess(sysContacts);
    }

    /**
     * 根据客户id批量删除数据
     *
     * @param moduleIdList 客户id集合
     * @return 是否成功
     */
    @CrmWriteEs(operateType = CrmOperateEsTypeEnum.EDIT, fieldName = "moduleIdList", fieldType = List.class)
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = {"sys:contacts"}, allEntries = true)
    public BaseResult<Object> deleteByModuleIdList(List<Long> moduleIdList) {
        List<Long> ids = baseMapper.selectList(new LambdaQueryWrapper<SysContact>()
                        .in(SysContact::getModuleId, moduleIdList)).stream()
                .map(SysContact::getContactId).toList();
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofSuccess();
        }
        DeleteReqVo deleteReqVo = new DeleteReqVo();
        deleteReqVo.setIdList(ids);
        deleteReqVo.setTableNo(TablePreFixEnum.CRM.getTableNo());
        return BaseResult.ofSuccess(sysContactService.delete(deleteReqVo));
    }

    /**
     * 启用禁用
     *
     * @param req 启用禁用视图
     * @return 是否成功
     */
    @CacheEvict(cacheNames = {"sys:contacts"}, allEntries = true)
    public BaseResult<Integer> enableOrDisable(EnableOrDisableReqVo req) {
        return QuickSqlUtil.enableOrDisable(req, getBaseMapper(), "contact_status");
    }

    /**
     * 联系人信息合并
     *
     * @param addContacts      需要增加的联系人
     * @param removeContactIds 需要删除的联系人id集合
     * @param retainCustomerId 保留客户id
     */
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = {"sys:contacts"}, allEntries = true)
    public void updateMergeContact(List<SysContactVo> addContacts,
                                   List<Long> removeContactIds, Long retainCustomerId) {
        if (CollUtil.isNotEmpty(addContacts)) {
            saveAll(retainCustomerId, addContacts);
        }
        if (CollUtil.isNotEmpty(removeContactIds)) {
            DeleteReqVo deleteReqVo = new DeleteReqVo();
            deleteReqVo.setIdList(removeContactIds);
            deleteReqVo.setTableNo(TablePreFixEnum.CRM.getTableNo());
            sysContactService.delete(deleteReqVo);
        }
    }

    public void deleteAndCheck(boolean oldExist, List<Long> oldIds, List<Long> updIds) {
        // 存在需要操作的数据
        if (oldExist) {
            // 删除数据
            List<Long> removeIds =
                    // 在被保留模块的联系人信息集合中筛选掉未删除的联系人信息id，剩余的是已删除的
                    oldIds.stream().filter(o -> CollUtil.isEmpty(updIds) || !updIds.contains(o)).toList();
            if (CollUtil.isNotEmpty(removeIds)) {
                DeleteReqVo deleteReqVo = new DeleteReqVo();
                deleteReqVo.setIdList(removeIds);
                deleteReqVo.setTableNo(TablePreFixEnum.CRM.getTableNo());
                sysContactService.delete(deleteReqVo);
            }
        }
    }

    /**
     * 批量新增数据
     *
     * @param insertDatas 联系人集合
     * @param moduleId    moduleId
     */
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = {"sys:contacts"}, allEntries = true)
    public void saveAll(Long moduleId, List<SysContactVo> insertDatas) {
        if (CollUtil.isEmpty(insertDatas)) {
            return;
        }
        SecurityUserInfo loginUser = SecurityUtil.getUser();
        Date now = new Date();
        List<SysContact> contacts = insertDatas.stream().map(c -> {
            SysContact contact = new SysContact();
            BeanUtil.copyProperties(c, contact);
            contact.setModuleId(moduleId);
            if (Objects.isNull(contact.getContactId())) {
                contact.setContactId(IdWorker.getId());
            }
            contact.setContactCode(getContactCode(moduleId));
            if (Objects.isNull(contact.getContactStatus())) {
                contact.setContactStatus(EnableDisableEnum.ENABLE.getValue());
            }
            contact.setTenantId(loginUser.getTenantId());
            contact.setOrgId(loginUser.getOrgId());
            contact.setCreateTime(now);
            contact.setCreateBy(loginUser.getUserId());
            contact.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
            contact.setUpdateTime(now);
            contact.setUpdateBy(loginUser.getUserId());
            BeanUtil.copyProperties(contact, c);
            return contact;
        }).collect(Collectors.toList());
        int insert = baseMapper.insertBatch(contacts);
        if (insert > 0) {
            List<ContactTypeFiledValue> contactTypeAddList = CollUtil.newArrayList();
            insertDatas.forEach(contact -> {
                List<ContactTypeFiledValue> contactTypeList = contact.getContactTypeList();
                if (CollUtil.isNotEmpty(contactTypeList)) {
                    contactTypeList.forEach(c -> {
                        c.setContactId(contact.getContactId());
                        c.setModuleName(contact.getModuleName());
                        c.setId(IdWorker.getId());
                        c.setOrgId(contact.getOrgId());
                        c.setTenantId(contact.getTenantId());
                        if (ContactTypeCodeConstants.PHONE_TYPE.contains(c.getContactTypeCode())) {
                            c.setCleanValue(SysContactService.cleanContactPhone(c.getValue()));
                        }
                    });
                    contactTypeAddList.addAll(contactTypeList);
                }
            });
            if (CollUtil.isNotEmpty(contactTypeAddList)) {
                contactTypeFiledValueService.saveAll(contactTypeAddList);
            }
        }

    }

    /**
     * 批量修改
     *
     * @param datas    联系人集合
     * @param moduleId moduleId
     */
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = {"sys:contacts"}, allEntries = true)
    public void updateBatch(Long moduleId, String moduleName, @Validated List<SysContactVo> datas) {
        List<Long> upIds = new ArrayList<>();
        // 查询旧的联系人与本次联系人比较
        List<SysContactVo> oldDatas = getContactsByModuleIds(CollUtil.toList(moduleId));
        if (CollUtil.isNotEmpty(datas)) {
            Set<String> alternativeMails = datas.stream().map(SysContactVo::getAlternativeMail).filter(StringUtils::isNotBlank).collect(Collectors.toSet());
            Set<String> commonMails = datas.stream().map(SysContactVo::getCommonMail).filter(StringUtils::isNotBlank).collect(Collectors.toSet());
            // 限制建档校验
            Set<String> mails = new HashSet<>();
            if (CollUtil.isNotEmpty(alternativeMails)) {
                mails.addAll(alternativeMails);
            }
            if (CollUtil.isNotEmpty(commonMails)) {
                mails.addAll(commonMails);
            }
            if (CollUtil.isNotEmpty(mails)) {
                SecurityUserInfo user = SecurityUtil.getUser();
                GetRestrictCreateArchivesMailDto reqDto = new GetRestrictCreateArchivesMailDto();
                reqDto.setEmails(new ArrayList<>(mails));
                reqDto.setMailSettingType(MailSettingTypeEnum.RESTRICT.getKey());
                reqDto.setOrgId(user.getOrgId());
                reqDto.setTenantId(user.getTenantId());
                Collection<String> restrictCreateArchivesMail = remoteMailAccountSettingService.getRestrictCreateArchivesMail(reqDto).getData();
                if (CollUtil.isNotEmpty(restrictCreateArchivesMail)) {
                    throw new ServiceException(AdminErrorCode.E16696, CollUtil.join(restrictCreateArchivesMail, StrPool.COMMA));
                }
            }
            List<SysContactVo> updateDatas = datas.stream().filter(d -> Objects.nonNull(d.getContactId())
                            && !Objects.equals(d.getContactId(), NumberConstants.LONG_ZERO))
                    .toList();

            List<SysContactVo> insertDatas = datas.stream().filter(d -> Objects.isNull(d.getContactId())
                            || Objects.equals(d.getContactId(), NumberConstants.LONG_ZERO))
                    .peek(d -> d.setContactId(IdWorker.getId()))
                    .toList();
            if (CollUtil.isNotEmpty(insertDatas)) {
                saveAll(moduleId, insertDatas);
            }

            if (CollUtil.isNotEmpty(updateDatas)) {
                if (CharSequenceUtil.equals(moduleName, ModuleConstants.CUSTOMER)) {
                    for (SysContactVo u : updateDatas) {
                        ContactEditDataVo editDataVo = buildEditData(u);
                        ((SysContactService) AopContext.currentProxy()).updateCrm(u, editDataVo);
                        upIds.add(u.getContactId());
                    }
                } else if (CharSequenceUtil.equals(moduleName, ModuleConstants.BP)) {
                    for (SysContactVo u : updateDatas) {
                        ContactEditDataVo editDataVo = buildEditData(u);
                        ((SysContactService) AopContext.currentProxy()).updateBp(u, editDataVo);
                        upIds.add(u.getContactId());
                    }
                }
            }
        }
        List<Long> oldIds = oldDatas.stream().map(SysContactVo::getContactId).toList();
        sysContactService.deleteAndCheck(CollUtil.isNotEmpty(oldIds), oldIds, upIds);
    }

    /**
     * 通过联系人邮箱查询档案联系人 包括客户、供货商、承运商、业务伙伴
     *
     * @param fromAddress 邮箱号
     * @return #{@link SysContact}
     */
    public List<SysContact> searchMailFromArchivesInfo(Set<String> fromAddress) {
        if (CollUtil.isEmpty(fromAddress)) {
            return Lists.newArrayList();
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        if (user == null || user.getOrgId() == null) {
            // Feign 内部调用（如邮件同步 MQ 线程）若未携带有效用户上下文，
            // 这里按「未建档」返回空集合，避免 NPE 被全局异常兜底成 500 服务异常。
            // 注意：此处必须打 ERROR，否则会退化成「联系人档案永远查不到」且无任何异常信号。
            log.error("[Feign上下文缺失]查询联系人邮箱缺少用户上下文，按未建档返回空结果，fromAddress = {}", fromAddress);
            return Lists.newArrayList();
        }
        return baseMapper.searchMailFromArchivesInfo(fromAddress, user.getOrgId());
    }

    /**
     * 订单获取联系人信息 先取默认地址 后取最新的地址
     *
     * @param moduleId 模块id
     * @return 联系人信息
     */
    public BaseResult<SysContactVo> getContactListByModuleId(Long moduleId) {
        List<SysContactVo> contacts = baseMapper.getContactListByModuleIds(Collections.singletonList(moduleId));

        // 过滤及排序
        List<SysContactVo> list = contacts.stream()
                .filter(o -> Objects.equals(o.getContactStatus(), DefaultStatusEnum.THE_DEFAULT.getKey()))
                .sorted(Comparator.comparing(SysContactVo::getIsDefault)
                        .thenComparing((con1, con2) -> con2.getContactId().compareTo(con1.getContactId())))
                .toList();
        if (CollUtil.isEmpty(list)) {
            return BaseResult.ofSuccess(new SysContactVo());
        }
        setFieldValue(list);
        // 获取联系人的其他信息
        return BaseResult.ofSuccess(list.get(0));
    }

    /**
     * 获取联系人邮箱 或 备用邮箱 相同的客户信息
     *
     * @param moduleName         模块信息
     * @param orgId              组织id
     * @param recipientEmailList 邮箱集合
     */
    public Map<String, Set<Long>> findByEmail(String moduleName, Long orgId, Set<String> recipientEmailList) {
        if (CollUtil.isEmpty(recipientEmailList)) {
            return Collections.emptyMap();
        }
        List<SysContact> contacts = findContactsByEmail(moduleName, orgId, recipientEmailList);
        if (CollUtil.isEmpty(contacts)) {
            return Collections.emptyMap();
        }
        // 收集所有邮箱和对应的moduleId，生成一个临时的键值对列表
        List<Map.Entry<String, Long>> mailModulePairs = contacts.stream()
                .flatMap(contact -> {
                    List<Map.Entry<String, Long>> pairs = new ArrayList<>();
                    // 添加commonMail（过滤空值）
                    if (CharSequenceUtil.isNotEmpty(contact.getCommonMail())) {
                        pairs.add(new AbstractMap.SimpleEntry<>(contact.getCommonMail().toLowerCase(), contact.getModuleId()));
                    }
                    // 添加alternativeMail（过滤空值）
                    if (CharSequenceUtil.isNotEmpty(contact.getAlternativeMail())) {
                        pairs.add(new AbstractMap.SimpleEntry<>(contact.getAlternativeMail().toLowerCase(), contact.getModuleId()));
                    }
                    return pairs.stream();
                }).collect(Collectors.toList());
        // 按邮箱分组，并收集不重复的moduleId
        return mailModulePairs.stream().collect(Collectors.groupingBy(Map.Entry::getKey,
                Collectors.mapping(Map.Entry::getValue, Collectors.toSet())));
    }

    public List<SysContact> findContactsByEmail(String moduleName, Long orgId, Set<String> recipientEmailList) {
        if (CollUtil.isEmpty(recipientEmailList)) {
            return Collections.emptyList();
        }
        SysContactEmailVo sysContactEmailVo = new SysContactEmailVo();
        sysContactEmailVo.setEmailList(recipientEmailList);
        sysContactEmailVo.setModuleName(moduleName);
        sysContactEmailVo.setOrgId(orgId);
        // 此处只查询 联系人启用，并且联系人邮箱启用自动归档的
        return baseMapper.getContactByEmails(sysContactEmailVo);
    }

    /**
     * 回填联系方式校验
     *
     * @param contactTypeFiledValue 校验的实体类
     * @return 校验结果
     */
    public BaseResult<Object> checkContactType(ContactTypeFiledValue contactTypeFiledValue) {
        if (!ContactTypeCodeConstants.IS_NEED_CHECK_UNIQUE
                .contains(contactTypeFiledValue.getContactTypeCode())
                || CharSequenceUtil.isBlank(contactTypeFiledValue.getValue())) {
            return BaseResult.ofSuccess();
        }
        LambdaQueryWrapper<ContactTypeFiledValue> qw = new LambdaQueryWrapper<>();
        qw.eq(ContactTypeFiledValue::getOrgId, SecurityUtil.getUser().getOrgId())
                .ne(!Objects.isNull(contactTypeFiledValue.getContactId()), ContactTypeFiledValue::getContactId,
                        contactTypeFiledValue.getContactId());
        qw.eq(CharSequenceUtil.isNotBlank(contactTypeFiledValue.getValue()),
                        ContactTypeFiledValue::getAuxId, contactTypeFiledValue.getAuxId())
                .eq(CharSequenceUtil.isNotBlank(contactTypeFiledValue.getValue()),
                        ContactTypeFiledValue::getValue, contactTypeFiledValue.getValue());
        List<ContactTypeFiledValue> contactList = contactTypeFiledValueService.list(qw);
        if (CollUtil.isNotEmpty(contactList)) {
            ContactTypeFiledValue contact = contactList.get(0);
            if (CharSequenceUtil.isNotBlank(contact.getValue())
                    && CharSequenceUtil.isNotBlank(contactTypeFiledValue.getValue())
                    && Objects.equals(contactTypeFiledValue.getValue(), contact.getContactTypeCode())) {
                return BaseResult.ofFailWithArgs(CommonErrorCode.IS_EXIST, contactTypeFiledValue.getAuxName());
            }
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 对联系人的联系方式回填
     *
     * @param contactTypeFiledValue 校验的实体类
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = {"sys:contacts"}, allEntries = true)
    public Object updateContactType(ContactTypeFiledValue contactTypeFiledValue) {
        BaseResult<SysContactVo> contactResult = getContactOne(contactTypeFiledValue.getContactId());
        if (!contactResult.isSuccess()) {
            throw new ServiceException(AdminErrorCode.E16697);
        }
        SysContactVo data = contactResult.getData();
        AtomicBoolean exists = new AtomicBoolean(false);
        List<ContactTypeFiledValue> contactTypeList = data.getContactTypeList();
        for (ContactTypeFiledValue c : contactTypeList) {
            if (c.getAuxId().equals(contactTypeFiledValue.getAuxId())) {
                c.setValue(contactTypeFiledValue.getValue());
                exists.set(true);
                break;
            }
        }
        if (!exists.get()) {
            contactTypeList.add(contactTypeFiledValue);
        }
        data.setContactTypeList(contactTypeList);
        ContactEditDataVo editDataVo = buildEditData(data);
        if (CharSequenceUtil.equals(data.getModuleName(), ModuleConstants.CUSTOMER)) {
            return ((SysContactService) AopContext.currentProxy()).updateCrm(data, editDataVo);
        }
        if (CharSequenceUtil.equals(data.getModuleName(), ModuleConstants.BP)) {
            return ((SysContactService) AopContext.currentProxy()).updateBp(data, editDataVo);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 根据联系邮箱及类型查询联系人信息
     *
     * @param mailList 联系邮箱集合
     * @return 符合条件的联系人信息
     */
    @Cacheable(cacheNames = "sys:contacts:mails", unless = "#result.isEmpty()")
    public List<SysContact> searchContactByMails(Set<String> mailList) {
        if (CollUtil.isEmpty(mailList)) {
            return Lists.newArrayList();
        }
        return baseMapper.searchContactByMails(mailList, SecurityUtil.getUser().getOrgId());
    }

    /**
     * 根据联系邮箱及类型查询联系人信息
     *
     * @param mailSuffixList 联系邮箱尾缀集合
     * @return 符合条件的联系人信息
     */
    @Cacheable(cacheNames = "sys:contacts:domain", unless = "#result.isEmpty()")
    public List<SysContact> searchContactByMailDomain(List<String> mailSuffixList) {
        if (CollUtil.isEmpty(mailSuffixList)) {
            return Lists.newArrayList();
        }
        return baseMapper.searchContactByMailDomain(mailSuffixList, SecurityUtil.getUser().getOrgId());
    }

    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = {"sys:contacts"}, allEntries = true)
    public void physicsDeleteByModuleIds(List<Long> moduleIds) {
        if (CollUtil.isEmpty(moduleIds)) {
            return;
        }
        List<SysContact> contacts = list(new LambdaQueryWrapper<SysContact>()
                .in(SysContact::getModuleId, moduleIds));
        baseMapper.physicsDeleteByModuleIds(moduleIds);
        if (CollUtil.isNotEmpty(contacts)) {
            List<Long> batchIds = contacts.stream().map(SysContact::getContactId).toList();
            contactTypeFiledValueService.remove(new LambdaQueryWrapper<ContactTypeFiledValue>()
                    .in(ContactTypeFiledValue::getContactId, batchIds));
            Map<Long, List<SysContact>> contactMap = contacts.stream().collect(Collectors.groupingBy(SysContact::getModuleId));
            for (Long moduleId : moduleIds) {
                List<String> removeMailAddressList = contactMap.get(moduleId).stream().flatMap(contact -> {
                    List<String> mails = new ArrayList<>();
                    if (CharSequenceUtil.isNotEmpty(contact.getCommonMail())) {
                        mails.add(contact.getCommonMail());
                    }
                    if (CharSequenceUtil.isNotEmpty(contact.getAlternativeMail())) {
                        mails.add(contact.getAlternativeMail());
                    }
                    return mails.stream();
                }).distinct().collect(Collectors.toList());
                if (CollUtil.isNotEmpty(removeMailAddressList)) {
                    ReflectUtil.invoke(crmMailRelationService, "deleteCrmMailRelation", moduleId, removeMailAddressList);
                }
            }
        }
    }

    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = {"sys:contacts"}, allEntries = true)
    public void updateCrmContact(Long moduleId, @Validated List<SysContactVo> contactList) {
        if (CollUtil.isEmpty(contactList)) {
            return;
        }
        Map<Long, SysContactVo> oldContactMap = new HashMap<>();
        List<SysContactVo> oldContactVos = getContactsByModuleIds(Lists.newArrayList(moduleId));
        if (CollUtil.isNotEmpty(oldContactVos)) {
            oldContactMap = oldContactVos.stream().collect(Collectors.toMap(SysContactVo::getContactId, Function.identity()));
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        List<SysContactVo> insertContactList = new ArrayList<>();
        List<Long> updateContactIds = new ArrayList<>();
        List<SysContact> updateContactList = new ArrayList<>();
        List<ContactTypeFiledValue> updateContactTypeList = new ArrayList<>();
        Set<String> bandingMails = new HashSet<>();
        Set<String> removeMails = new HashSet<>();
        Date now = new Date();
        Long defaultModuleId = null;
        for (SysContactVo contactVo : contactList) {
            Long contactId = contactVo.getContactId();
            if (Objects.isNull(contactId)) {
                contactVo.setContactId(IdWorker.getId());
                insertContactList.add(contactVo);
                Set<String> dealMailAndUpdateTime = getDealMailAndUpdateTime(contactVo);
                if (CollUtil.isNotEmpty(dealMailAndUpdateTime)) {
                    bandingMails.addAll(dealMailAndUpdateTime);
                }
            } else {
                if (Objects.equals(contactVo.getIsDefault(), DefaultStatusEnum.THE_DEFAULT.getKey())) {
                    defaultModuleId = moduleId;
                }
                if (!oldContactMap.containsKey(contactId)) {
                    throw new ServiceException(AdminErrorCode.CUSTOM_CUSTOMER_CONTACT_NOT_EXIST);
                }
                SysContact contact = new SysContact();
                SysContactVo oldContactVo = oldContactMap.get(contactId);
                BeanUtil.copyProperties(oldContactVo, contact);
                Set<String> addMails = getAddCrmMail(contactVo, contact);
                Set<String> delMails = getDelCrmMail(contactVo, contact);
                if (CollUtil.isNotEmpty(addMails)) {
                    bandingMails.addAll(addMails);
                }
                if (CollUtil.isNotEmpty(delMails)) {
                    removeMails.addAll(delMails);
                }
                BeanUtil.copyProperties(contactVo, contact);
                contact.setOrgId(user.getOrgId());
                contact.setTenantId(user.getTenantId());
                // 常见邮箱域名 备用邮箱域名
                if (CharSequenceUtil.isNotBlank(contact.getCommonMail())) {
                    contact.setCommonMailDomain(MailIdUtil.handleContactDomain(contact.getCommonMail()));
                } else {
                    contact.setCommonMailDomain("");
                }
                // 备用邮箱域名
                if (CharSequenceUtil.isNotBlank(contact.getAlternativeMail())) {
                    contact.setAlternativeMailDomain(MailIdUtil.handleContactDomain(contact.getAlternativeMail()));
                } else {
                    contact.setAlternativeMailDomain("");
                }
                // 更新时间
                contact.setUpdateTime(now);
                contact.setUpdateBy(user.getUserId());
                List<ContactTypeFiledValue> contactTypeList = contactVo.getContactTypeList();
                // 联系方式字段值
                List<ContactTypeFiledValue> contactTypeFiledValues = buildContactTypeFiledValue(contactTypeList, contact);
                if (CollUtil.isNotEmpty(contactTypeFiledValues)) {
                    updateContactTypeList.addAll(contactTypeFiledValues);
                }
                updateContactList.add(contact);
                updateContactIds.add(contactVo.getContactId());
            }
        }
        batchDeleteContact(moduleId, oldContactVos, updateContactIds);
        // 批量更新联系人信息
        if (CollUtil.isNotEmpty(updateContactList)) {
            // 判断是否为默认，0默认1不默认
            if (Objects.nonNull(defaultModuleId)) {
                //将原有默认改为非默认
                updateOtherNotDefault(defaultModuleId);
            }
            // 批量删除联系人属性
            contactTypeFiledValueService.deleteBatchByContactIds(updateContactIds);
            if (CollUtil.isNotEmpty(updateContactTypeList)) {
                // 批量保存联系人属性
                contactTypeFiledValueService.saveAll(updateContactTypeList);
            }
            // 批量更新联系人信息
            this.updateBatchContacts(updateContactList);
        }
        // 批量插入联系人信息
        if (CollUtil.isNotEmpty(insertContactList)) {
            saveAll(moduleId, insertContactList);
        }
        processEmailListBinding(bandingMails, moduleId, user.getOrgId(), user.getTenantId());
        processDelCrmMail(removeMails, moduleId);
    }

    /**
     * 批量删除联系人信息
     *
     * @param moduleId         模块id
     * @param oldContactVos    旧联系人信息
     * @param updateContactIds 更新联系人id
     */
    public void batchDeleteContact(Long moduleId, List<SysContactVo> oldContactVos, List<Long> updateContactIds) {
        if (CollUtil.isEmpty(oldContactVos)) {
            return;
        }
        List<SysContactVo> removeContacts = oldContactVos.stream()
                .filter(o -> !updateContactIds.contains(o.getContactId())).toList();
        if (CollUtil.isEmpty(removeContacts)) {
            return;
        }
        List<Long> removeIds = removeContacts.stream().map(SysContactVo::getContactId).collect(Collectors.toList());
        List<String> removeMailAddressList = removeContacts.stream().flatMap(contact -> {
            List<String> mails = new ArrayList<>();
            if (CharSequenceUtil.isNotEmpty(contact.getCommonMail())) {
                mails.add(contact.getCommonMail());
            }
            if (CharSequenceUtil.isNotEmpty(contact.getAlternativeMail())) {
                mails.add(contact.getAlternativeMail());
            }
            return mails.stream();
        }).distinct().collect(Collectors.toList());
        // 批量删除联系人属性
        contactTypeFiledValueService.deleteBatchByContactIds(removeIds);
        deleteBatchByIds(removeIds);
        if (CollUtil.isNotEmpty(removeMailAddressList)) {
            ReflectUtil.invoke(crmMailRelationService, "deleteCrmMailRelation", moduleId, removeMailAddressList);
        }
    }

    public List<ContactTypeFiledValue> buildContactTypeFiledValue(List<ContactTypeFiledValue> contactTypeList, SysContact contact) {
        if (CollUtil.isEmpty(contactTypeList)) {
            return Collections.emptyList();
        }
        List<ContactTypeFiledValue> updateContactTypeList = new ArrayList<>();
        for (ContactTypeFiledValue contactTypeFiledValue : contactTypeList) {
            contactTypeFiledValue.setContactId(contact.getContactId());
            contactTypeFiledValue.setModuleName(contact.getModuleName());
            contactTypeFiledValue.setId(IdWorker.getId());
            contactTypeFiledValue.setOrgId(contact.getOrgId());
            contactTypeFiledValue.setTenantId(contact.getTenantId());
            if (ContactTypeCodeConstants.PHONE_TYPE.contains(contactTypeFiledValue.getContactTypeCode())) {
                contactTypeFiledValue.setCleanValue(cleanContactPhone(contactTypeFiledValue.getValue()));
            }
            updateContactTypeList.add(contactTypeFiledValue);
        }
        return updateContactTypeList;
    }

    /**
     * 批量更新联系人信息
     *
     * @param contactList 联系人信息集合
     */
    public void updateBatchContacts(List<SysContact> contactList) {
        this.baseMapper.updateBatchContacts(contactList);
    }

    public void deleteBatchByIds(List<Long> contactIds) {
        List<SysContact> contacts = listByIds(contactIds);
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        String deleteAppendMessage = "删除人： " + user.getRealName() + ";删除时间" + DateUtil.format(new Date(), DatePattern.NORM_DATETIME_PATTERN);
        String remarks = ColumnUtil.getFieldNameToUnderlineCase(SysContact::getRemarks);
        LambdaUpdateWrapper<SysContact> updateWrapper = new LambdaUpdateWrapper<SysContact>()
                .set(SysContact::getDeleteFlag, NormalDeleteEnum.DELETED.getKey())
                .setSql(remarks + " = SUBSTRING(concat('" + deleteAppendMessage + "', " + remarks + "), 1, 255)")
                .in(SysContact::getContactId, contactIds);
        if (update(updateWrapper)) {
            for (SysContact contact : contacts) {
                applicationEventPublisher.publishEvent(new ArchiveContactChangedEvent(
                        contact.getContactId(), contact.getModuleId(), contact.getTenantId(), contact.getOrgId(),
                        contact.getModuleName(), "DELETED"));
            }
        }
    }

    public Set<String> getAllTenContactMails() {
        return baseMapper.getAllTenContactMails();
    }

    /**
     * 处理邮箱的刪除逻辑
     *
     * @param mails      要删除的邮箱
     * @param customerId 客户ID
     */
    public void processDelCrmMail(Set<String> mails, Long customerId) {
        if (CollUtil.isEmpty(mails)) {
            return;
        }
        List<String> removeMails = new ArrayList<>(mails);
        ReflectUtil.invoke(crmMailRelationService, "deleteCrmMailRelation", customerId, removeMails);
    }

    /**
     * 处理多个邮箱的绑定逻辑
     *
     * @param mails      要绑定的邮箱
     * @param customerId 客户ID
     * @param orgId      组织ID
     * @param tenantId   租户ID
     */
    public void processEmailListBinding(Set<String> mails, Long customerId, Long orgId, Long tenantId) {
        if (CollUtil.isEmpty(mails)) {
            return;
        }
        // 批量处理邮箱
        for (String dealMail : mails) {
            processEmailBinding(dealMail, customerId, orgId, tenantId);
        }
    }


    /**
     * 处理单个邮箱的绑定逻辑
     *
     * @param mail       要绑定的邮箱
     * @param customerId 客户ID
     * @param orgId      组织ID
     * @param tenantId   租户ID
     */
    public void processEmailBinding(String mail, Long customerId, Long orgId, Long tenantId) {
        if (CharSequenceUtil.isEmpty(mail)) {
            return;
        }
        threadPoolTaskExecutor.execute(() -> {
            Long firstModuleId = getFirstModuleIdByEmail(mail, orgId, tenantId);
            // 非首次出现直接跳过
            if (Objects.nonNull(firstModuleId) && !customerId.equals(firstModuleId)) {
                log.info("保存/修改联系人邮箱后，客户[{}]非首次出现该邮箱[{}]！", customerId, mail);
                return;
            }
            log.info("保存/修改联系人邮箱后，客户[{}]首次出现该邮箱[{}]！", firstModuleId, mail);
            CrmMailPageReqVo reqVo = new CrmMailPageReqVo();
            reqVo.setOrgId(orgId);
            reqVo.setMail(mail);
            reqVo.setPageNum(1);
            reqVo.setPageSize(1000);

            // 分页处理所有邮件
            while (true) {
                Page<CrmMailPageRespVo> mailPage = ReflectUtil.invoke(crmMailRelationService, "historyMailPage", reqVo);
                if (mailPage.getTotal() == 0 || CollUtil.isEmpty(mailPage.getRecords())) {
                    log.info("客户[{}]无该邮箱[{}]的邮件，无需处理！", customerId, mail);
                    break;
                }
                buildAndSaveCrmMailRelation(mailPage.getRecords(), mail, customerId, orgId, tenantId);
                // 处理下一页
                if ((long) reqVo.getPageNum() * reqVo.getPageSize() >= mailPage.getTotal()) {
                    break;
                }
                reqVo.setPageNum(reqVo.getPageNum() + 1);
            }
        });
    }

    public void buildAndSaveCrmMailRelation(List<CrmMailPageRespVo> records, String mail, Long customerId, Long orgId,
                                            Long tenantId) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        String mailStr = records.stream().map(r -> String.valueOf(r.getMailId())).collect(Collectors.joining(","));
        log.info("联系人变更后，客户[{}]处理[{}]的邮箱绑定，邮件id数据：{}", customerId, mail, mailStr);
        List<CrmMailRelation> crmMailRelations = new ArrayList<>();
        for (CrmMailPageRespVo record : records) {
            CrmMailRelation crmMailRelation = new CrmMailRelation();
            crmMailRelation.setId(IdWorker.getId());
            crmMailRelation.setMailId(record.getMailId());
            crmMailRelation.setCustomerId(customerId);
            crmMailRelation.setType(record.getType());
            crmMailRelation.setMail(mail);
            crmMailRelation.setOrgId(orgId);
            crmMailRelation.setTenantId(tenantId);
            crmMailRelations.add(crmMailRelation);
        }
        ReflectUtil.invoke(crmMailRelationService, "batchSaveCrmMailRelation", crmMailRelations);
    }

    public Set<String> getAddCrmMail(SysContactVo newContact, SysContact oldContact) {
        Date now = new Date();
        Set<String> bindingMails = new HashSet<>();
        String commonMail = newContact.getCommonMail();
        if (!CharSequenceUtil.equals(commonMail, oldContact.getCommonMail())) {
            newContact.setCommonUpdateTime(now);
            if (CharSequenceUtil.isNotBlank(commonMail) && Boolean.TRUE.equals(newContact.getEnableCommonMerge())) {
                bindingMails.add(commonMail);
            }
        }
        String alternativeMail = newContact.getAlternativeMail();
        if (!CharSequenceUtil.equals(alternativeMail, oldContact.getAlternativeMail())) {
            newContact.setAlternativeUpdateTime(now);
            if (CharSequenceUtil.isNotBlank(alternativeMail) && Boolean.TRUE.equals(newContact.getEnableAlternativeMerge())) {
                bindingMails.add(alternativeMail);
            }
        }
        if (EnableDisableEnum.DISABLE.getValue() == newContact.getContactStatus()) {
            return Collections.emptySet();
        }
        return bindingMails;
    }

    public Set<String> getDelCrmMail(SysContactVo newContact, SysContact oldContact) {
        Set<String> removeMails = new HashSet<>();
        String commonMail = newContact.getCommonMail();
        if (!CharSequenceUtil.equals(commonMail, oldContact.getCommonMail())) {
            removeMails.add(oldContact.getCommonMail());
        }
        String alternativeMail = newContact.getAlternativeMail();
        if (!CharSequenceUtil.equals(alternativeMail, oldContact.getAlternativeMail())) {
            removeMails.add(oldContact.getAlternativeMail());
        }
        return removeMails;
    }

    public Set<String> getDealMailAndUpdateTime(SysContactVo newContact) {
        Date now = new Date();
        Set<String> bindingMails = new HashSet<>();
        // 联系邮箱
        String commonMail = newContact.getCommonMail();
        if (CharSequenceUtil.isNotBlank(commonMail)) {
            newContact.setCommonMailDomain(MailIdUtil.handleContactDomain(newContact.getCommonMail()));
            newContact.setCommonUpdateTime(now);
            if (Boolean.TRUE.equals(newContact.getEnableCommonMerge())) {
                bindingMails.add(commonMail);
            }
        }
        // 备用邮箱
        String alternativeMail = newContact.getAlternativeMail();
        if (CharSequenceUtil.isNotBlank(alternativeMail)) {
            newContact.setAlternativeMailDomain(MailIdUtil.handleContactDomain(newContact.getAlternativeMail()));
            newContact.setAlternativeUpdateTime(new Date());
            if (Boolean.TRUE.equals(newContact.getEnableAlternativeMerge())) {
                bindingMails.add(alternativeMail);
            }
        }
        return bindingMails;
    }

    public static String cleanContactPhone(String phone) {
        if (StrUtil.isBlank(phone)) {
            return null;
        }
        // 正则表达式匹配所有需要移除的符号，替换为空白字符串
        return phone.replaceAll("[-+ ()（）]", "");
    }


}
