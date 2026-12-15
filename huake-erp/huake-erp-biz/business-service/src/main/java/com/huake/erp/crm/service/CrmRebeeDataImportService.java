package com.huake.erp.crm.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.ReflectUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.excel.annotation.ExcelProperty;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.huake.erp.business.enums.BizOrderSourceEnum;
import com.huake.erp.business.service.imports.BizImportBatchService;
import com.huake.erp.business.util.ValidatorUtil;
import com.huake.erp.common.ImportProcess;
import com.huake.erp.common.ImportProcessTask;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.service.ImportMessageConverter;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.msg.ImportValidatorResult;
import com.huake.erp.common.tools.util.ExcelImportUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.entity.CrmChargeUser;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.entity.CrmCustomerDetail;
import com.huake.erp.crm.entity.CrmOpenPool;
import com.huake.erp.crm.entity.CrmOperationRecord;
import com.huake.erp.crm.enums.CustomerLevelEnum;
import com.huake.erp.crm.enums.CustomerStatusEnum;
import com.huake.erp.crm.enums.FollowedUpCustomerEnum;
import com.huake.erp.crm.service.es.CrmCustomerEsService;
import com.huake.erp.crm.vo.req.RebeeCustomerContactImportVo;
import com.huake.erp.crm.vo.req.RebeeCustomerImportVo;
import com.huake.erp.model.base.annotation.FieldName;
import com.huake.erp.model.base.constants.AuxiliaryConstants;
import com.huake.erp.model.base.constants.CommonCachePrefix;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.ContactTypeCodeConstants;
import com.huake.erp.model.base.constants.ImportConstants;
import com.huake.erp.model.base.constants.ModuleConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.ImportResultTypeEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.enums.OperateTypeEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.CustomerErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.ImportResult;
import com.huake.erp.model.system.entity.ContactTypeFiledValue;
import com.huake.erp.model.system.entity.SysContact;
import com.huake.erp.model.system.entity.SysGeographicalArea;
import com.huake.erp.model.system.entity.SysGeographicalCountry;
import com.huake.erp.model.system.entity.SysGeographicalProvince;
import com.huake.erp.model.system.entity.buildin.MAuxiliary;
import com.huake.erp.model.system.enums.CrmCompletionRateEnum;
import com.huake.erp.model.system.vo.req.ExcelImportVo;
import com.huake.erp.model.system.vo.resp.SysAuxiliaryPageVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.ContactTypeFiledValueService;
import com.huake.erp.system.service.CrmFollowedUpCommonService;
import com.huake.erp.system.service.CrmStatArchiveCompletionRateService;
import com.huake.erp.system.service.SysAuxiliaryService;
import com.huake.erp.system.service.SysContactService;
import com.huake.erp.system.service.SysGeographicalAreaService;
import com.huake.erp.user.enums.DictDataEnum;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.user.util.DictUtils;
import com.huake.erp.user.vo.req.SysUserReqVo;
import com.huake.erp.user.vo.resp.SysUserListVo;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.compress.utils.Lists;
import org.apache.commons.lang3.time.DateUtils;
import org.jetbrains.annotations.NotNull;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.DefaultTransactionDefinition;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.huake.erp.model.base.constants.CommonConstants.CONTACT_CODE;
import static com.huake.erp.model.base.constants.ImportConstants.CREDIT_LIMIT_FORMAT_ERROR;
import static com.huake.erp.model.base.constants.ImportConstants.CUSTOMER_BUSINESS_TYPE_NOT_EXIST_NEED_CREATE;
import static com.huake.erp.model.base.constants.ImportConstants.CUSTOMER_CHARGE_USER_DUPLICATE;
import static com.huake.erp.model.base.constants.ImportConstants.CUSTOMER_CHARGE_USER_NOT_EXIST;
import static com.huake.erp.model.base.constants.ImportConstants.CUSTOMER_CREATE_TIME_FORMAT_ERROR;
import static com.huake.erp.model.base.constants.ImportConstants.CUSTOMER_LAST_CONTACT_TIME_FORMAT_ERROR;
import static com.huake.erp.model.base.constants.ImportConstants.CUSTOMER_SOURCE_NOT_EXIST_NEED_CREATE;
import static com.huake.erp.model.base.constants.ImportConstants.CUSTOMER_TYPE_NOT_EXIST_NEED_CREATE;
import static com.huake.erp.model.base.constants.ImportConstants.IMPORT_DATA_FAILED;

/**
 * 睿贝客户数据导入处理业务
 *
 * @author kimi
 * @since 2023-12-27
 */
@Service
@Slf4j
public class CrmRebeeDataImportService {

    @Resource
    private CrmCustomerBaseService baseService;
    @Resource
    private CrmCustomerDetailService detailService;
    @Resource
    private CrmChargeUserService chargeUserService;
    @Resource
    private SysContactService contactService;
    @Resource
    private ContactTypeFiledValueService contactTypeFiledValueService;
    @Resource
    private SysGeographicalAreaService sysGeographicalAreaService;
    @Resource
    private SysAuxiliaryService auxiliaryService;
    @Resource
    private SysUserService sysUserService;
    @Resource
    private CrmStatArchiveCompletionRateService crmStatArchiveCompletionRateService;
    @Resource
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    @Resource
    private CrmOperationRecordService crmOperationRecordService;
    @Resource
    private CrmFollowedUpCommonService crmFollowedUpCommonService;
    @Resource
    private BizImportBatchService importBatchService;
    @Resource
    private DataSourceTransactionManager transactionManager;
    @Resource
    private DefaultTransactionDefinition def;
    @Resource
    private CrmOpenPoolService openPoolService;
    @Resource
    private CrmCustomerEsService crmCustomerEsService;
    @Resource
    private ImportMessageConverter importMessageConverter;

    @Transactional(rollbackFor = Exception.class)
    public void deleteImportBatch(List<Long> batchIds) {
        if (CollUtil.isEmpty(batchIds)) {
            return;
        }
        baseService.physicsDeleteBatchIds(batchIds);
    }

    private static void buildContactTypeFiled(SysContact sysContact,
                                              Map<String, MAuxiliary> auxiliaryMap,
                                              String code,
                                              String c,
                                              List<ContactTypeFiledValue> filedValueList) {
        ContactTypeFiledValue filedValue = new ContactTypeFiledValue();
        filedValue.setTenantId(sysContact.getTenantId());
        filedValue.setOrgId(sysContact.getOrgId());
        filedValue.setContactId(sysContact.getContactId());
        filedValue.setAuxId(auxiliaryMap.get(code).getId());
        filedValue.setAuxName(auxiliaryMap.get(code).getCnName());
        filedValue.setModuleName(ModuleConstants.CUSTOMER);
        filedValue.setValue(c);
        if (ContactTypeCodeConstants.PHONE_TYPE.contains(code)) {
            filedValue.setCleanValue(SysContactService.cleanContactPhone(c));
        }
        filedValue.setContactTypeCode(code);
        filedValueList.add(filedValue);
    }

    private static void businessType(Map<String, Long> businessTypeMap, RebeeCustomerImportVo data, List<ImportResult> results, Map<String, String> importMessageMap) {
        if (CharSequenceUtil.isNotBlank(data.getBusinessTypeName())) {
            Long businessType = businessTypeMap.get(data.getBusinessTypeName());
            if (businessType == null) {
                // 加入检验日志--error-业务类型不存在
                results.add(ImportResult.warn(importMessageMap.get(CUSTOMER_BUSINESS_TYPE_NOT_EXIST_NEED_CREATE), data.getBusinessTypeName()));
                data.setBusinessType(CommonConstants.SYSTEM_REDUNDANCY);
            } else {
                data.setBusinessType(businessType);
            }
        }
    }

    private static List<CrmCustomerBase> buildBase(Long orgId,
                                                   Long tenantId,
                                                   Map<String, RebeeCustomerImportVo> dataMap, Long userId, Date date,
                                                   Integer customerStatus) {
        return CollUtil.trans(dataMap.values(), d -> {
            CrmCustomerBase base = new CrmCustomerBase();
            BeanUtil.copyProperties(d, base);
            // 客户基本信息字段超长截取
            if (CharSequenceUtil.isNotBlank(base.getCustomerName()) && base.getCustomerName().length() > 200) {
                base.setCustomerName(base.getCustomerName().substring(0, 200));
            }
            if (CharSequenceUtil.isNotBlank(base.getCustomerShortName()) && base.getCustomerShortName().length() > 64) {
                base.setCustomerShortName(base.getCustomerShortName().substring(0, 64));
            }
            if (CharSequenceUtil.isNotBlank(base.getCustomerSourceName())
                    && base.getCustomerSourceName().length() > 200) {
                base.setCustomerSourceName(base.getCustomerSourceName().substring(0, 200));
            }
            if (ObjectUtil.isNull(base.getCustomerSource())) {
                base.setCustomerSource(CommonConstants.SYSTEM_REDUNDANCY);
            }
            if (CharSequenceUtil.isBlank(base.getCustomerShortName())) {
                base.setCustomerShortName("");
            }
            base.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
            base.setSource(BizOrderSourceEnum.IMPORT.getValue());
            base.setCustomerStatus(0);
            base.setRecycleType(0);
            base.setOrgId(orgId);
            base.setTenantId(tenantId);
            base.setUpdateBy(userId);
            base.setCustomerStatus(customerStatus);
            base.setUpdateTime(date);
//            base.setCreateTime(date);
            // 如果客户状态为“已成交”，系统自动修改客户身份为“老客户”
//            base.setCustomerIdentity(base.getDealStatus().equals("1") ? 1 : 0);
            return base;
        }).stream().toList();
    }

    @NotNull
    private static List<CrmCustomerDetail> getCrmCustomerDetails(Long userId, Long tenantId, Map<String, RebeeCustomerImportVo> dataMap) {
        List<CrmCustomerDetail> detailList = CollUtil.trans(dataMap.values(), d -> {
            CrmCustomerDetail crmCustomerDetail = new CrmCustomerDetail();
            BeanUtil.copyProperties(d, crmCustomerDetail);
            if (CharSequenceUtil.isNotBlank(crmCustomerDetail.getBusinessAddress())
                    && crmCustomerDetail.getBusinessAddress().length() > 500) {
                crmCustomerDetail.setBusinessAddress(crmCustomerDetail.getBusinessAddress().substring(0, 500));
            }
            if (CharSequenceUtil.isNotBlank(crmCustomerDetail.getTelephone())
                    && crmCustomerDetail.getTelephone().length() > 200) {
                crmCustomerDetail.setTelephone(crmCustomerDetail.getTelephone().substring(0, 200));
            }
            if (CharSequenceUtil.isNotBlank(crmCustomerDetail.getWebsite())
                    && crmCustomerDetail.getWebsite().length() > 100) {
                crmCustomerDetail.setWebsite(crmCustomerDetail.getWebsite().substring(0, 100));
            }
            if (CharSequenceUtil.isNotBlank(crmCustomerDetail.getRemarks())
                    && crmCustomerDetail.getRemarks().length() > 500) {
                crmCustomerDetail.setRemarks(crmCustomerDetail.getRemarks().substring(0, 500));
            }
            if (CharSequenceUtil.isNotBlank(crmCustomerDetail.getPostCode())
                    && crmCustomerDetail.getPostCode().length() > 10) {
                crmCustomerDetail.setPostCode(crmCustomerDetail.getPostCode().substring(0, 10));
            }
            // 设置区域名称
            crmCustomerDetail.setRegionName(d.getRebeeRegionName());
            crmCustomerDetail.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
            crmCustomerDetail.setDetailId(IdWorker.getId());
            crmCustomerDetail.setTenantId(tenantId);
            crmCustomerDetail.setUpdateBy(userId);
            crmCustomerDetail.setUpdateTime(new Date());
            return crmCustomerDetail;
        }).stream().toList();
        return detailList;
    }

    private static void crmSource(Map<String, SysAuxiliaryPageVo> crmSource, RebeeCustomerImportVo data, List<ImportResult> results, Map<String, String> importMessageMap) {
        if (CharSequenceUtil.isNotBlank(data.getCustomerSourceName())) {
            SysAuxiliaryPageVo source = crmSource.get(data.getCustomerSourceName());
            if (ObjectUtil.isNotNull(source)) {
                data.setCustomerSource(source.getId());
                data.setCustomerSourceName(source.getSourceName() + StrUtil.DASHED + source.getSourceWay());
            } else {
                data.setCustomerSourceName(data.getCustomerSourceName());
                results.add(ImportResult.warn(importMessageMap.get(CUSTOMER_SOURCE_NOT_EXIST_NEED_CREATE), data.getCustomerSourceName()));
            }

        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void insertContactHandler(Long orgId,
                                     Long tenantId,
                                     List<RebeeCustomerContactImportVo> contactImportVos,
                                     Map<String, RebeeCustomerImportVo> dataMap,
                                     List<ImportValidatorResult> irList,
                                     ImportProcess importProcess) {
        List<ContactTypeFiledValue> filedValueList = new ArrayList<>();
        Map<String, MAuxiliary> auxiliaryMap = auxiliaryService.getContactAuxCodeMap();
        List<SysContact> contactList = CollUtil.trans(contactImportVos, c -> {
            if (CharSequenceUtil.isNotBlank(c.getDuty()) && c.getDuty().length() > 50) {
                c.setDuty(c.getDuty().substring(0, 50));
            }
            SysContact sysContact = new SysContact();
            BeanUtil.copyProperties(c, sysContact);
            sysContact.setContactId(IdWorker.getId());
            RebeeCustomerImportVo customerImportVo = dataMap.get(c.getCustomerCode());
            sysContact.setModuleId(customerImportVo.getCustomerId());
            sysContact.setOrgId(orgId);
            sysContact.setTenantId(tenantId);
            sysContact.setRemarks(CharSequenceUtil.blankToDefault(c.getContactRemarks(), "") + " "
                    + CharSequenceUtil.blankToDefault(c.getMailRemarks(), ""));
            sysContact.setModuleName(ModuleConstants.CUSTOMER);
            sysContact.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
            sysContact.setContactStatus(EnableDisableEnum.ENABLE.getValue());
            sysContact.setUpdateBy(customerImportVo.getCreateBy());
            sysContact.setUpdateTime(customerImportVo.getCreateTime());
            if (CharSequenceUtil.isNotBlank(sysContact.getRemarks()) && sysContact.getRemarks().length() > 100) {
                sysContact.setRemarks(sysContact.getRemarks().substring(0, 100));
            }
            //电子邮件
            sysContact.setCommonMail(c.getCommonMail());
            //电话
            if (StringUtils.isNotBlank(c.getPhone())) {
                buildContactTypeFiled(sysContact, auxiliaryMap, ContactTypeCodeConstants.LANDLINE_PHONE,
                        c.getPhone(), filedValueList);
            }
            //手机
            if (StringUtils.isNotBlank(c.getCellphone())) {
                buildContactTypeFiled(sysContact, auxiliaryMap, ContactTypeCodeConstants.PHONE,
                        c.getCellphone(), filedValueList);
            }
            //TradeManager
            if (StringUtils.isNotBlank(c.getTradeManager())) {
                buildContactTypeFiled(sysContact, auxiliaryMap, ContactTypeCodeConstants.TRADE_MANAGER,
                        c.getTradeManager(), filedValueList);
            }
            //skype
            if (StringUtils.isNotBlank(c.getSkype())) {
                buildContactTypeFiled(sysContact, auxiliaryMap, ContactTypeCodeConstants.SKYPE,
                        c.getSkype(), filedValueList);
            }
            //whatsapp
            if (StringUtils.isNotBlank(c.getWhatsapp())) {
                buildContactTypeFiled(sysContact, auxiliaryMap, ContactTypeCodeConstants.WHATSAPP,
                        c.getWhatsapp(), filedValueList);
            }
            //qq
            if (StringUtils.isNotBlank(c.getQq())) {
                buildContactTypeFiled(sysContact, auxiliaryMap, ContactTypeCodeConstants.QQ,
                        c.getQq(), filedValueList);
            }
            //微信
            if (StringUtils.isNotBlank(c.getWechat())) {
                buildContactTypeFiled(sysContact, auxiliaryMap, ContactTypeCodeConstants.WECHAT,
                        c.getWechat(), filedValueList);
            }
            //facebook
            if (StringUtils.isNotBlank(c.getFacebook())) {
                buildContactTypeFiled(sysContact, auxiliaryMap, ContactTypeCodeConstants.FACEBOOK,
                        c.getFacebook(), filedValueList);
            }
            //linkedin
            if (StringUtils.isNotBlank(c.getLinkedin())) {
                buildContactTypeFiled(sysContact, auxiliaryMap, ContactTypeCodeConstants.LINKEDIN,
                        c.getLinkedin(), filedValueList);
            }
            //twitter
            if (StringUtils.isNotBlank(c.getTwitter())) {
                buildContactTypeFiled(sysContact, auxiliaryMap, ContactTypeCodeConstants.TWITTER,
                        c.getTwitter(), filedValueList);
            }
            return sysContact;
        }).stream().toList();
        if (CollUtil.isNotEmpty(contactList)) {
            contactService.getBaseMapper().insertBatch(contactList);
            importProcess.setProcessWithResult(85, irList);
        }
        if (CollUtil.isNotEmpty(filedValueList)) {
            contactTypeFiledValueService.getBaseMapper().insertBatch(filedValueList);
        }
    }

    private static void creditLineText(RebeeCustomerImportVo data, List<ImportResult> results, Map<String, String> importMessageMap) {
        if (CharSequenceUtil.isNotBlank(data.getCreditLineText())) {
            try {
                data.setCreditLine(new BigDecimal(data.getCreditLineText()));
            } catch (Exception e) {
                log.error("转换赊账额度失败", e);
                //todo 加入检验日志--警告
                results.add(ImportResult.warn(importMessageMap.get(CREDIT_LIMIT_FORMAT_ERROR)));
            }
        }
    }

    private static void crmType(Map<String, String> customerTypeMap, RebeeCustomerImportVo data, List<ImportResult> results, Map<String, String> importMessageMap) {
        //客户类型
        if (CharSequenceUtil.isNotBlank(data.getCustomerTypeName())) {
            String customerType = customerTypeMap
                    .get(data.getCustomerTypeName());
            if (CharSequenceUtil.isBlank(customerType)) {
                // 加入检验日志--error-客户类型不存在
                results.add(ImportResult.warn(importMessageMap.get(CUSTOMER_TYPE_NOT_EXIST_NEED_CREATE), data.getCustomerTypeName()));
                data.setCustomerType(String.valueOf(CommonConstants.SYSTEM_REDUNDANCY));
            } else {
                data.setCustomerType(customerType);
            }
        }
    }

    private static void crmCreator(SecurityUserInfo user, List<SysUserListVo> users, RebeeCustomerImportVo data) {
        if (CharSequenceUtil.isNotBlank(data.getCreateName())) {
            List<SysUserListVo> createUsers = users.stream()
                    .filter(userVo -> CharSequenceUtil.equals(data.getCreateName(), userVo.getRealName())).toList();
            if (CollUtil.isEmpty(createUsers) || createUsers.size() > 1) {
                data.setCreateBy(CommonConstants.SYSTEM_REDUNDANCY);
                data.setCreateName(user.getRealName());
            } else {
                data.setCreateBy(createUsers.get(0).getUserId());
                data.setCreateName(createUsers.get(0).getRealName());
            }
        } else {
            data.setCreateBy(user.getUserId());
            data.setCreateName(user.getRealName());
        }
    }

    private static void createTimeAndContactTime(Date date, RebeeCustomerImportVo data, List<ImportResult> results, Map<String, String> importMessageMap) {
        if (CharSequenceUtil.isNotBlank(data.getCreateTimeStr())) {
            try {
                data.setCreateTime(DateUtil.parse(data.getCreateTimeStr(), DatePattern.NORM_DATE_PATTERN));
            } catch (Exception e) {
                try {
                    data.setCreateTime(DateUtil.parse(data.getCreateTimeStr(), "yyyy/MM/dd"));
                } catch (Exception e1) {
                    //todo 加入导入日志-警告
                    results.add(ImportResult.warn(importMessageMap.get(CUSTOMER_CREATE_TIME_FORMAT_ERROR)));
                    data.setCreateTime(date);
                }
            }
        } else {
            data.setCreateTime(date);
        }
        if (CharSequenceUtil.isNotBlank(data.getContactTimeStr())) {
            try {
                data.setContactTime(DateUtil.parse(data.getContactTimeStr(), DatePattern.NORM_DATE_PATTERN));
            } catch (Exception e) {
                try {
                    data.setContactTime(DateUtil.parse(data.getContactTimeStr(), "yyyy/MM/dd"));
                } catch (Exception e1) {
                    results.add(ImportResult.warn(importMessageMap.get(CUSTOMER_LAST_CONTACT_TIME_FORMAT_ERROR), data.getContactTimeStr()));
                    data.setContactTime(date);
                }
            }
        } else {
            data.setContactTime(date);
        }
    }

    private static void focusProduct(RebeeCustomerImportVo data) {
        if (CharSequenceUtil.isNotBlank(data.getFocusProduct())) {
            List<String> focusPds = Arrays.stream(data.getFocusProduct().split(";")).distinct().collect(Collectors.toList());
            if (focusPds.size() > 10) {
                focusPds = focusPds.subList(0, 10);
            } else {
                for (int i = focusPds.size(); i < 10; i++) {
                    focusPds.add("");
                }
            }
            data.setFocusProduct(String.join(",", focusPds));
        }
    }

    private static void chargeUserCheck(SecurityUserInfo user, Long tenantId, List<SysUserListVo> users,
                                        RebeeCustomerImportVo data, List<ImportResult> results, Map<String, String> importMessageMap) {
        if (CharSequenceUtil.isNotBlank(data.getChargeUserNames())) {
            String[] chargeUserrNameArr = data.getChargeUserNames().split(",|，|、");
            List<String> chargeUserNameList = Arrays.asList(chargeUserrNameArr);
            Map<String, Long> userMap = new HashMap<>();
            if (CollUtil.isNotEmpty(users)) {
                List<SysUserListVo> chargeUsers = users.stream().filter(userVo -> chargeUserNameList.contains(userVo.getRealName())).toList();
                if (CollUtil.isNotEmpty(chargeUsers)) {
                    userMap.putAll(chargeUsers.stream()
                            .collect(Collectors.toMap(SysUserListVo::getRealName, SysUserListVo::getUserId,
                                    (k, v) -> CommonConstants.SYSTEM_REDUNDANCY)));
                }
            }
            // 改为for循环
            List<CrmChargeUser> chargeUserList = new ArrayList<>();
            for (String name : chargeUserNameList) {
                Long userId = userMap.get(name);
                if (userId == null) {
                    // 加入检验日志--error
                    results.add(ImportResult.warn(importMessageMap.get(CUSTOMER_CHARGE_USER_NOT_EXIST), name));
                    continue;
                }
                if (Objects.equals(CommonConstants.SYSTEM_REDUNDANCY, userId)) {
                    results.add(ImportResult.warn(importMessageMap.get(CUSTOMER_CHARGE_USER_DUPLICATE), name));
                    continue;
                }
                CrmChargeUser crmChargeUser = new CrmChargeUser();
                crmChargeUser.setId(IdWorker.getId());
                crmChargeUser.setCustomerId(data.getCustomerId());
                crmChargeUser.setUserId(userId);
                crmChargeUser.setUserName(name);
                crmChargeUser.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
                crmChargeUser.setTenantId(tenantId);
                crmChargeUser.setCalculatedDealTime(new Date());
                crmChargeUser.setCalculatedContactTime(new Date());
                crmChargeUser.setOrgId(user.getOrgId());
                crmChargeUser.setFreeReason(org.apache.commons.lang3.StringUtils.EMPTY);
                crmChargeUser.setContactTime(new Date());
                crmChargeUser.setDealTime(new Date());
                crmChargeUser.setFollowedUp(Boolean.FALSE);
                crmChargeUser.setFollowedUpType(FollowedUpCustomerEnum.FILING_OF_NEW_CUSTOMERS.getReasonType());
                crmChargeUser.setFollowedUpReason(org.apache.commons.lang3.StringUtils.EMPTY);
                crmChargeUser.setReleaseDate(DateUtils.addDays(new Date(), NumberConstants.THREE));
                crmChargeUser.setOrgId(user.getOrgId());
                crmChargeUser.setCreateBy(CommonConstants.SYSTEM_BY);
                crmChargeUser.setCreateTime(new Date());
                crmChargeUser.setUpdateBy(CommonConstants.SYSTEM_BY);
                crmChargeUser.setUpdateTime(new Date());
                chargeUserList.add(crmChargeUser);
            }
            if (CollUtil.isEmpty(chargeUserList)) {
                // 加入检验日志--error-分管人不存在或有重复
                results.add(ImportResult.error(importMessageMap.get(ImportConstants.CUSTOMER_NO_AVAILABLE_CHARGE_USER)));
            } else {
                data.setChargeUsers(chargeUserList);
            }
        } else {
            // 加入检验日志--error-分管人不存在或有重复
            results.add(ImportResult.error(importMessageMap.get(ImportConstants.CUSTOMER_CHARGE_USER_NOT_EMPTY)));
        }
    }

    private static void contactCheck(Map<String, List<RebeeCustomerContactImportVo>> contactMap, RebeeCustomerImportVo data) {
        List<RebeeCustomerContactImportVo> contacts = contactMap.get(data.getCustomerCode());
        if (CollUtil.isNotEmpty(contacts)) {
            List<RebeeCustomerContactImportVo> contactList = new ArrayList<>();
            for (int i = 0; i < contacts.size(); i++) {
                RebeeCustomerContactImportVo c = contacts.get(i);
                c.setContactCode(String.format(CONTACT_CODE, i + 1));
                if (CharSequenceUtil.isNotBlank(c.getIsDefaultName())) {
                    c.setIsDefault(CharSequenceUtil.equals(c.getIsDefaultName(), "是") ? 0 : 1);
                }
                if (CharSequenceUtil.isNotBlank(c.getSexName())) {
                    Map<String, String> sexMap = MapUtil.inverse(DictUtils.selectDictByType(
                            DictDataEnum.SYS_USER_SEX.getDictType()));
                    c.setSex(sexMap.get(c.getSexName()));
                }
                contactList.add(c);
            }
            data.setContactImportVos(contactList);
        }
    }

    /**
     * 客户档案导入
     *
     * @param file 文件
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    @SneakyThrows
    public BaseResult<Object> excelImport(MultipartFile file) {

        Integer customerStatus;
        try {
            customerStatus = handlerFileName(file);
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            throw new ServiceException(e);
        }
        ImportProcess importProcess = ImportProcessTask.start();
        List<ImportValidatorResult> irList = new ArrayList<>();
        ExcelImportVo importVo = new ExcelImportVo();
        importVo.setSheetNo(0);
        importVo.setClazz(RebeeCustomerImportVo.class);
        importVo.setDataRowIndex(4);
        importVo.setHeadRowIndex(4);
        List<RebeeCustomerImportVo> dataList = ExcelImportUtil.read(file, importVo);
        if (CollUtil.isEmpty(dataList)) {
            return BaseResult.ofFail(CommonErrorCode.IMPORT_TEMPLATE_IS_ABNORMAL);
        }
        importProcess.setProcessWithResult(5, Lists.newArrayList());

        List<RebeeCustomerContactImportVo> contactImportVos = CollUtil.trans(dataList, data -> {
            RebeeCustomerContactImportVo c = new RebeeCustomerContactImportVo();
            BeanUtil.copyProperties(data, c);
            // 校验邮箱
            if (CharSequenceUtil.isNotBlank(c.getCommonMail())) {
                // 拆分邮箱
                List<String> mails = Arrays.stream(c.getCommonMail().split("、|，|,|;|\\s|\\|")).toList();
                c.setCommonMail(mails.get(0));
                if (mails.size() == 2) {
                    c.setAlternativeMail(mails.get(1));
                }
                if (mails.size() > 2) {
                    c.setAlternativeMail(mails.get(1));
                    c.setMailRemarks(CollUtil.join(mails.subList(2, mails.size()), StrUtil.COMMA));
                }
            }
            return c;
        }).stream().toList();
        contactImportVos = contactImportVos.stream().filter(c -> {
            Field[] fields = ReflectUtil.getFields(c.getClass(), f -> f.isAnnotationPresent(ExcelProperty.class)
                    && !f.isAnnotationPresent(FieldName.class)
                    && ObjectUtil.isNotNull(BeanUtil.getFieldValue(c, f.getName()))
                    && CharSequenceUtil.isNotBlank(String.valueOf(BeanUtil.getFieldValue(c, f.getName()))));
            return CollUtil.isNotEmpty(Arrays.asList(fields));
        }).toList();
        importProcess.setProcessWithResult(10, Lists.newArrayList());
        List<RebeeCustomerContactImportVo> finalContactImportVos = contactImportVos;
        // 加锁
        SecurityUserInfo user = SecurityUtil.getUser();
        String processKey = String.format(CommonCachePrefix.IMPORT_LOCK, user.getTenantId(),
                "crm", user.getOrgId());
        Boolean tryLock = RedisUtil.tryLock(processKey, 1, NumberConstants.HALF_HOURS_SECONDS, TimeUnit.SECONDS);
        Map<String, String> importMessageMap = importMessageConverter.getMessage();

        //拿到锁就执行
        if (Boolean.TRUE.equals(tryLock)) {
            threadPoolTaskExecutor.execute(() -> {
                TransactionStatus status = transactionManager.getTransaction(def);
                try {
                    doExcelImport(dataList, finalContactImportVos, importProcess, irList, customerStatus, user, importMessageMap);
                    importProcess.setImportStatus(true);
                    importProcess.setProgress(100.0);
                    transactionManager.commit(status);
                } catch (Exception e) {
                    log.error("客户档案导入异常", e);
                    transactionManager.rollback(status);
                } finally {
                    RedisUtil.unlock(processKey, 1);
                    importProcess.end();
                }
            });
        } else {
            //没有拿到锁就返回
            return BaseResult.ofFail(CommonErrorCode.IMPORT_UN_FINISHED);
        }
        return BaseResult.ofSuccess(importProcess);
    }

    @Transactional(rollbackFor = Exception.class)
    public void doExcelImport(List<RebeeCustomerImportVo> dataList,
                              List<RebeeCustomerContactImportVo> contactImportVos,
                              ImportProcess importProcess, List<ImportValidatorResult> irList, Integer customerStatus,
                              SecurityUserInfo user,
                              Map<String, String> importMessageMap) {
        Long userId = user.getUserId();
        Long orgId = user.getOrgId();
        Long tenantId = user.getTenantId();
        Date date = new Date();
        irList.add(ImportValidatorResult.normal(importMessageMap.get(ImportConstants.DETECTING_MSG), dataList.size()));
        irList.add(ImportValidatorResult.normal(importMessageMap.get(ImportConstants.ANALYZING)));
        //  校验信息
        validParamAndCrmDataHandler(dataList, contactImportVos, irList, importProcess, user, date, importMessageMap);
        //  导入数据存在报错信息
        if (ImportValidatorResult.containErrorResult(irList)) {
            List<ImportValidatorResult> validatorResultList = irList.stream().filter(i -> i.getState() ==
                    ImportResultTypeEnum.ERROR.getValue() && Objects.nonNull(i.getRowNumber())).toList();
            irList.add(ImportValidatorResult.error(importMessageMap.get(IMPORT_DATA_FAILED), validatorResultList.size()));
            importProcess.setProcessWithResult(35, irList);
            throw new ServiceException(CustomerErrorCode.E26712);
        }
        importProcess.setProcessWithResult(35, irList);
        Map<String, RebeeCustomerImportVo> dataMap = dataList.stream().collect(Collectors
                .toMap(RebeeCustomerImportVo::getCustomerCode, Function.identity(), (o1, o2) -> o1));
        // 构建客户档案
        List<CrmCustomerBase> baseList = buildBase(orgId, tenantId, dataMap, userId, date, customerStatus);
        if (CollUtil.isNotEmpty(baseList)) {
            baseService.getBaseMapper().saveCrmBaseBatch(baseList);
            importProcess.setProcessWithResult(40, irList);
            // 更新档案完善率
            crmStatArchiveCompletionRateService.customerArchiveCompletionRate(
                    baseList.stream().map(CrmCustomerBase::getCustomerId).toList(), CrmCompletionRateEnum.CUSTOMER_INSERT);
            // 保存分管人，先转为一维列表
            List<CrmChargeUser> chargeUserList = dataList.stream().map(RebeeCustomerImportVo::getChargeUsers)
                    .filter(CollUtil::isNotEmpty)
                    .flatMap(Collection::stream)
                    .toList();
            if (CollUtil.isNotEmpty(chargeUserList)) {
                Date releaseDaye = DateUtils.addDays(new Date(), NumberConstants.MINUS_THREE_HUNDRED_AND_SIXTY_FIVE);
                for (CrmChargeUser crmChargeUser : chargeUserList) {
                    // 公海客户处理
                    if (CustomerStatusEnum.PUBLIC.getValue().equals(customerStatus)) {
                        crmChargeUser.setDeleteFlag(NormalDeleteEnum.DELETED.getKey());
                        crmChargeUser.setReleaseDate(releaseDaye);
                    }
                    crmChargeUser.setFreeReason(StrUtil.EMPTY);
                    crmChargeUser.setOrgId(user.getOrgId());
                }
                chargeUserService.getBaseMapper().saveChargeUserBatch(chargeUserList);

                // 标记最后的分管人
                Map<Long, Long> customerLastUserIdMap = new HashMap<>();
                if (CustomerStatusEnum.PUBLIC.getValue().equals(customerStatus)) {
                    List<Long> chargeUserIdList = Lists.newArrayList();
                    Map<Long, List<CrmChargeUser>> chargeUserMap = chargeUserList.stream()
                            .collect(Collectors.groupingBy(CrmChargeUser::getCustomerId));
                    for (Map.Entry<Long, List<CrmChargeUser>> entry : chargeUserMap.entrySet()) {
                        CrmChargeUser crmChargeUser = entry.getValue().get(NumberConstants.ZERO);
                        Long chargeUserId = crmChargeUser.getId();
                        chargeUserIdList.add(chargeUserId);
                        customerLastUserIdMap.put(entry.getKey(), crmChargeUser.getUserId());
                    }
                    CrmChargeUser chargeUser = new CrmChargeUser();
                    chargeUser.setLastPersonCharge(Boolean.TRUE);
                    chargeUserService.getBaseMapper().updateByPrimaryKeySelective(chargeUser, chargeUserIdList);
                }
                if (CollUtil.isNotEmpty(customerLastUserIdMap)) {
                    openPoolService.updateCustomerRelationDeptsAfterRelease(customerLastUserIdMap, user.getOrgId());
                }
            }
            importProcess.setProcessWithResult(50, irList);
            // 公海客户处理
            handlerOpenPool(customerStatus, baseList, tenantId);

            importProcess.setProcessWithResult(60, irList);
            // 构建客户详情
            List<CrmCustomerDetail> detailList = getCrmCustomerDetails(userId, tenantId, dataMap);
            if (CollUtil.isNotEmpty(detailList)) {
                detailService.getBaseMapper().saveCrmDetailBatch(detailList);
            }
            importProcess.setProcessWithResult(70, irList);
            // 构建客户联系人
            List<RebeeCustomerContactImportVo> contacts = dataMap.values().stream().map(RebeeCustomerImportVo::getContactImportVos)
                    .filter(CollUtil::isNotEmpty)
                    .flatMap(Collection::stream).toList();
            if (CollUtil.isNotEmpty(contacts)) {
                insertContactHandler(orgId, tenantId, contacts, dataMap, irList, importProcess);
            }
            importProcess.setProcessWithResult(90, irList);
            // 增加操作记录导入
            String customerCode = baseList.get(0).getCustomerCode();
            CrmOperationRecord r = new CrmOperationRecord();
            r.setId(IdWorker.getId());
            r.setCustomerCode(customerCode + "...");
            r.setUserId(user.getUserId());
            r.setUserName(user.getRealName());
            r.setTypeValue(OperateTypeEnum.IMPORT.getValue());
            r.setType(OperateTypeEnum.IMPORT.getOperateType());
            r.setReason(String.format("共导入%s条客户数据", dataList.size()));
            r.setOrgId(user.getOrgId());
            r.setTenantId(user.getTenantId());
            crmOperationRecordService.getBaseMapper().saveOne(r);
        }
        if (CustomerStatusEnum.NORMAL.getValue().equals(customerStatus)) {
            // 处理所有客户释放时间
            crmFollowedUpCommonService.handlerAllCustomers(user);
        }
        // 批量保存客户到ES
        if (CollUtil.isNotEmpty(baseList)) {
            List<Long> customerIds = baseList.stream().map(CrmCustomerBase::getCustomerId).toList();
            crmCustomerEsService.buildAndSaveCustomerListToEs(customerIds);
        }
        //保存导入批次
        importBatchService.saveImportBatch(BizSourceBillTypeEnum.CUSTOMER.getValue(),
                baseList.stream().map(CrmCustomerBase::getCustomerId).toList(), user);
        irList.add(ImportValidatorResult.success(importMessageMap.get(ImportConstants.SUCCESS)));
        importProcess.setProcessWithResult(100, irList);
    }

    private void validParamAndCrmDataHandler(List<RebeeCustomerImportVo> dataList,
                                             List<RebeeCustomerContactImportVo> contactImportVos,
                                             List<ImportValidatorResult> irList,
                                             ImportProcess importProcess,
                                             SecurityUserInfo user, Date date, Map<String, String> importMessageMap) {
        Long tenantId = user.getTenantId();
        //编码重复查询
        List<String> codes = dataList.stream().map(RebeeCustomerImportVo::getCustomerCode).filter(StrUtil::isNotBlank).toList();
        List<CrmCustomerBase> orderBases = baseService.getBaseMapper().selectCrmListByCustomerCode(codes, user.getOrgId());
        List<String> existCodes = orderBases.stream().map(CrmCustomerBase::getCustomerCode).toList();
        Map<String, List<RebeeCustomerContactImportVo>> contactMap = contactImportVos.stream().filter(c -> CharSequenceUtil.isNotBlank(c.getCustomerCode()))
                .collect(Collectors.groupingBy(RebeeCustomerContactImportVo::getCustomerCode));
        //客户类型数据字典
        Map<String, String> customerTypeMap = MapUtil.inverse(DictUtils.selectDictByType(
                DictDataEnum.CRM_CUSTOMER_TYPE.getDictType()));
        //业务类型数据
        Map<String, Long> businessTypeMap = MapUtil.inverse(auxiliaryService.auxiliaryByOrgMap(AuxiliaryConstants.BUSINESS_TYPE, user.getOrgId()));
        // 获取所有的国家信息
        List<SysGeographicalCountry> countries = sysGeographicalAreaService.getBaseMapper().allCountry();
        // 将国家信息映射为以国家id为key的map，value为国家对象
        Map<Long, SysGeographicalCountry> countryMap = countries.stream()
                .collect(Collectors.toMap(SysGeographicalCountry::getId, Function.identity(), (k, v) -> k));
        // 获取所有的省份信息
        List<SysGeographicalProvince> provinces = sysGeographicalAreaService.getBaseMapper().selectAllProvince();
        // 将省份信息映射为以省份id为key的map，value为省份对象
        Map<Long, SysGeographicalProvince> provinceMap = provinces.stream()
                .collect(Collectors.toMap(SysGeographicalProvince::getId, Function.identity(), (k, v) -> k));
        // 获取所有的城市信息
        List<SysGeographicalArea> citys = sysGeographicalAreaService.getBaseMapper().selectAllCity();
        // 获取客户来源
        Map<String, SysAuxiliaryPageVo> crmSource = auxiliaryService.auxiliarySourceNameMap(user.getOrgId());
        //当前组织所有用户
        SysUserReqVo reqVo = new SysUserReqVo();
        reqVo.setOrgId(user.getOrgId());
        List<SysUserListVo> users = sysUserService.getBaseMapper().selectUserList(reqVo, user.getOrgId());
        importProcess.setProcessWithResult(15, irList);
        double process = 15;
        double div = NumberUtil.div(20, dataList.size(), NumberConstants.FIVE);
        for (RebeeCustomerImportVo data : dataList) {
            ImportValidatorResult importValidatorResult = new ImportValidatorResult();
            List<ImportResult> results = new ArrayList<>();
            importValidatorResult.setRowNumber(data.getRowIndex());
            importValidatorResult.setCode(data.getCustomerCode());
            List<ImportResult> validate = ValidatorUtil.validate(data);
            if (CollUtil.isNotEmpty(validate)) {
                results.addAll(validate);
            }
            if (CharSequenceUtil.isBlank(data.getCustomerCode())) {
                results.add(ImportResult.error(importMessageMap.get(ImportConstants.CUSTOMER_CODE_EMPTY)));
            }
            if (CharSequenceUtil.isBlank(data.getCustomerName())) {
                results.add(ImportResult.error(importMessageMap.get(ImportConstants.CUSTOMER_NAME_EMPTY)));
            }
            if (existCodes.contains(data.getCustomerCode())) {
                results.add(ImportResult.error(importMessageMap.get(ImportConstants.CUSTOMER_CODE_EXISTED)));
            }
            data.setCustomerId(IdWorker.getId());
            createTimeAndContactTime(date, data, results, importMessageMap);
            //成交状态
            data.setDealStatus(CharSequenceUtil.equals(data.getTraceStatusName(), "已成交") ? "1" : "0");
            //关注产品
            focusProduct(data);
            //分管人
            chargeUserCheck(user, tenantId, users, data, results, importMessageMap);
            //国家
            countryAndProvinceHelper(data, countries, provinces, citys, countryMap, provinceMap);
            //客户等级
            if (CharSequenceUtil.isNotBlank(data.getCustomerLevelName())) {
                data.setCustomerLevel(CustomerLevelEnum.getLevelByShow(data.getCustomerLevelName()));
            }
            crmType(customerTypeMap, data, results, importMessageMap);
            //业务类型
            businessType(businessTypeMap, data, results, importMessageMap);
            //客户来源
            crmSource(crmSource, data, results, importMessageMap);
            //创建人
            crmCreator(user, users, data);
            //信用额度
            creditLineText(data, results, importMessageMap);
            //联系人
            contactCheck(contactMap, data);
            importValidatorResult.setResults(results);
            if (CollUtil.isNotEmpty(results)) {
                irList.add(importValidatorResult);
            }
            process = process + div;
            importProcess.setProcessWithResult(process < 35 ? BigDecimal.valueOf(process).intValue() : 35, irList);
        }

    }


    private void countryAndProvinceHelper(RebeeCustomerImportVo data,
                                          List<SysGeographicalCountry> countries,
                                          List<SysGeographicalProvince> provinces,
                                          List<SysGeographicalArea> citys,
                                          Map<Long, SysGeographicalCountry> countryMap,
                                          Map<Long, SysGeographicalProvince> provinceMap) {
        if (CharSequenceUtil.isBlank(data.getRebeeRegionName())) {
            return;
        }
        Optional<SysGeographicalCountry> countryOptional = countries.stream().filter(r -> CharSequenceUtil.isNotBlank(r.getCname())
                && (data.getRebeeRegionName().startsWith(r.getCname())
                || r.getCname().startsWith(data.getRebeeRegionName()))).findFirst();
        // 如果找到了匹配的国家对象
        if (countryOptional.isPresent()) {
            SysGeographicalCountry country = countryOptional.get();
            // 设置data的countryid为匹配的国家id
            data.setCountryId(country.getId());
            // 设置data的countryname为匹配的国家名
            data.setCountryName(country.getCname());
            // 设置data的region为匹配的国家所属的大洲id
            data.setRegion(country.getContinentId());
            return;
            // 返回结果
        }
        // 从省份信息中找到地区名为data.getRebeeRegionName()的省份对象
        Optional<SysGeographicalProvince> provinceOptional = provinces.stream().filter(r -> CharSequenceUtil.isNotBlank(r.getCname())
                && (data.getRebeeRegionName().startsWith(r.getCname())
                || r.getCname().startsWith(data.getRebeeRegionName()))).findFirst();
        // 如果找到了匹配的省份对象
        if (provinceOptional.isPresent()) {
            SysGeographicalProvince province = provinceOptional.get();
            // 设置data的provinceid为匹配的省份id
            data.setProvinceId(province.getId());
            // 设置data的provincename为匹配的省份名
            data.setProvinceName(province.getCname());
            // 设置data的countryid为匹配的省份所属的国家id
            data.setCountryId(province.getCountryId());
            data.setCountryName(countryMap.get(province.getCountryId()).getCname());
            // 设置data的region为匹配的国家所属的大洲id
            data.setRegion(countryMap.get(province.getCountryId()).getContinentId());
            return;
            // 返回结果
        }
        // 从城市信息中找到地区名为data.getRebeeRegionName()的城市对象
        Optional<SysGeographicalArea> cityOptional = citys.stream().filter(r -> CharSequenceUtil.isNotBlank(r.getCname())
                && (data.getRebeeRegionName().startsWith(r.getCname())
                || r.getCname().startsWith(data.getRebeeRegionName()))).findFirst();
        // 如果找到了匹配的城市对象
        if (cityOptional.isPresent()) {
            SysGeographicalArea city = cityOptional.get();
            // 设置data的cityid为匹配的城市id
            data.setCityId(city.getId());
            // 设置data的cityname为匹配的城市名
            data.setCityName(city.getCname());
            // 设置data的provinceid为匹配的城市所属的省份id
            data.setProvinceId(city.getStateId());
            // 获取匹配的城市所属的省份对象
            SysGeographicalProvince province1 = provinceMap.get(city.getStateId());
            // 设置data的provincename为匹配的省份名
            data.setProvinceName(province1.getCname());
            // 设置data的countryid为匹配的省份所属的国家id
            data.setCountryId(province1.getCountryId());
            // 获取匹配的省份所属的国家对象
            SysGeographicalCountry country1 = countryMap.get(province1.getCountryId());
            // 设置data的countryname为匹配的国家名
            data.setCountryName(country1.getCname());
            // 设置data的region为匹配的国家所属的大洲id
            data.setRegion(country1.getContinentId());
        }
    }


    /**
     * 私海
     */
    public static final String PRIVATE_SEA = "私海";

    /**
     * 公海
     */
    public static final String PUBLIC_SEA = "公海";

    /**
     * 判断私海或者公海
     *
     * @param file 上传的文件
     */
    private Integer handlerFileName(MultipartFile file) {
        String filename = file.getOriginalFilename();
        if (filename.contains(PRIVATE_SEA) && filename.contains(PUBLIC_SEA)) {
            throw new ServiceException(CommonErrorCode.FILE_NAME_CANNOT_CONTAIN_BOTH_PRIVATE_AND_PUBLIC_SEA);
        } else if (filename.contains(PRIVATE_SEA)) {
            return CustomerStatusEnum.NORMAL.getValue();
        } else if (filename.contains(PUBLIC_SEA)) {
            return CustomerStatusEnum.PUBLIC.getValue();
        }
        throw new ServiceException(CommonErrorCode.FILE_NAME_CANNOT_CONTAIN_PRIVATE_OR_PUBLIC_SEA);
    }

    /**
     * 公海客户处理
     *
     * @param customerStatus 客户状态
     * @param baseList       需要新增的客户
     * @param tenantId
     */
    private void handlerOpenPool(Integer customerStatus, List<CrmCustomerBase> baseList, Long tenantId) {
        if (!CustomerStatusEnum.PUBLIC.getValue().equals(customerStatus) || CollUtil.isEmpty(baseList)) {
            return;
        }

        Date releaseDay = DateUtils.addDays(new Date(), NumberConstants.MINUS_THREE_HUNDRED_AND_SIXTY_FIVE);
        List<CrmOpenPool> insertBatch = Lists.newArrayList();
        for (CrmCustomerBase crmCustomerBase : baseList) {
            CrmOpenPool openPool = BeanUtil.copyProperties(crmCustomerBase, CrmOpenPool.class);
            openPool.setCreateTime(releaseDay);
            openPool.setId(IdWorker.getId());
            openPool.setCustomerId(crmCustomerBase.getCustomerId());
            openPool.setTenantId(tenantId);
            openPool.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
            openPool.setUpdateTime(new Date());
            insertBatch.add(openPool);
        }
        openPoolService.getBaseMapper().insertRecords(insertBatch);
    }
}
