package com.huake.erp.crm.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.bean.copier.CopyOptions;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.ReflectUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.google.common.collect.Lists;
import com.huake.erp.business.api.dto.CrmMergeDto;
import com.huake.erp.business.api.message.BusinessMessage;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.annotation.CrmWriteEs;
import com.huake.erp.common.tools.contants.EditDataCachePrefix;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.transaction.service.OutboxService;
import com.huake.erp.crm.dao.CrmCustomerConflictMapper;
import com.huake.erp.crm.entity.CrmBillingInfo;
import com.huake.erp.crm.entity.CrmChargeUser;
import com.huake.erp.crm.entity.CrmConsigneeAddress;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.entity.CrmCustomerDetail;
import com.huake.erp.crm.entity.CrmCustomerTag;
import com.huake.erp.crm.entity.CrmMailRelation;
import com.huake.erp.crm.entity.CrmMergeRelation;
import com.huake.erp.crm.enums.CustomerConflictFieldEnum;
import com.huake.erp.crm.enums.CustomerStatusEnum;
import com.huake.erp.crm.enums.RecycleTypeEnum;
import com.huake.erp.crm.service.es.CrmConflictEsService;
import com.huake.erp.crm.vo.req.CrmConflictDifferentiatedReqVo;
import com.huake.erp.crm.vo.req.CrmCustomerBaseVo;
import com.huake.erp.crm.vo.req.CrmCustomerConflictReqVo;
import com.huake.erp.crm.vo.req.CrmCustomerDetailReqVo;
import com.huake.erp.crm.vo.req.CrmDelVo;
import com.huake.erp.crm.vo.req.CustomerMergeVo;
import com.huake.erp.crm.vo.resp.CrmChargeUserVo;
import com.huake.erp.crm.vo.resp.CrmConflictCustomerRespVo;
import com.huake.erp.crm.vo.resp.CrmConflictDifferentiatedRespVo;
import com.huake.erp.crm.vo.resp.CrmCustomerConflictPageVo;
import com.huake.erp.crm.vo.resp.CrmCustomerDetailRespVo;
import com.huake.erp.crm.vo.resp.CrmCustomerListVo;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.mail.api.dto.ListMailMergerDto;
import com.huake.erp.mail.api.dto.MailMergerDto;
import com.huake.erp.mail.api.feign.RemoteMailMergerService;
import com.huake.erp.mail.api.message.MailMessage;
import com.huake.erp.model.base.constants.ContactTypeCodeConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.CrmOperateEsTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.enums.RedisCachePreFixEnum;
import com.huake.erp.model.base.msg.CustomerErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.system.entity.SysBankAccount;
import com.huake.erp.model.system.enums.CrmCompletionRateEnum;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.req.SysContactVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.CrmStatArchiveCompletionRateService;
import com.huake.erp.system.service.SysBankAccountService;
import com.huake.erp.system.service.SysContactService;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.enums.DictDataEnum;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysDictTypeService;
import com.huake.erp.user.util.DictUtils;
import com.huake.erp.user.vo.resp.SysUserDeptRespVo;
import io.netty.util.internal.StringUtil;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.time.DateUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static java.util.stream.Collectors.mapping;
import static java.util.stream.Collectors.toList;

/**
 * 客户查询服务
 *
 * @author heyangyang
 * @since 2022-12-30
 */
@Service
public class CrmConflictService {
    @Resource
    private CrmCustomerBaseService crmCustomerBaseService;
    @Resource
    private SysContactService sysContactService;
    @Resource
    private CrmCustomerDetailService crmCustomerDetailService;
    @Resource
    private CrmChargeUserService crmChargeUserService;
    @Resource
    private SysDeptService sysDeptService;
    @Resource
    private CrmContactRecordService crmContactRecordService;
    @Resource
    private CrmStatArchiveCompletionRateService crmStatArchiveCompletionRateService;
    @Resource
    private CrmCustomerConflictMapper crmCustomerConflictMapper;
    @Resource
    private CrmConflictEsService crmConflictEsService;
    @Resource
    private CrmConsigneeAddressService crmConsigneeAddressService;
    @Resource
    private CrmBillingInfoService crmBillingInfoService;
    @Resource
    private SysBankAccountService bankAccountService;
    @Resource
    private RemoteMailMergerService remoteMailMergerService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private CrmCustomerTagService crmCustomerTagService;
    @Resource
    private SysParamSettingService sysParamSettingService;
    @Resource
    private SysDictTypeService dictTypeService;
    @Resource
    private CrmCustomerBaseTwoService crmCustomerBaseTwoService;
    @Resource
    private CrmMergeRelationService crmMergeRelationService;
    @Resource
    private CrmMailRelationService crmMailRelationService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private CrmCustomerFavouriteService crmCustomerFavouriteService;
    @Resource
    private OutboxService outboxService;

    // 公共需要忽略的数据
    public static final String CUSTOMER_ID = "customerId";
    public static final String DELETE_FLAG = "deleteFlag";
    public static final String TENANT_ID = "tenantId";
    public static final String CREATE_BY = "createBy";
    public static final String CREATE_TIME = "createTime";
    public static final String UPDATE_BY = "updateBy";
    public static final String UPDATE_TIME = "updateTime";
    /**
     * 客户基础信息忽略的属性名称
     */
    List<String> ignoreCustomerBasePropertyName = Lists.newArrayList("serialVersionUID", "customerCode",
            "orgId", CUSTOMER_ID, DELETE_FLAG, TENANT_ID, CREATE_BY, CREATE_TIME, UPDATE_BY, UPDATE_TIME);
    /**
     * 客户明细忽略的属性名称
     */
    List<String> ignoreCustomerDetailPropertyName = Lists.newArrayList("serialVersionUID", "detailId",
            CUSTOMER_ID, DELETE_FLAG, TENANT_ID, CREATE_BY, CREATE_TIME, UPDATE_BY, UPDATE_TIME);


    /**
     * 设置客户所属团队
     *
     * @param records     返回数据
     * @param userDeptMap 用户所属团队信息
     */
    private static void dealData(List<CrmCustomerConflictPageVo> records, Map<Long, List<SysDept>> userDeptMap) {
        for (CrmCustomerConflictPageVo r : records) {
            // 非私海以及公海客户 无部门信息
            if (!Objects.equals(CustomerStatusEnum.NORMAL.getValue(), r.getCustomerStatus())) {
                continue;
            }

            List<SysDept> allDeptList = Lists.newArrayList();
            for (CrmChargeUserVo chargeUser : r.getChargeUsers()) {
                // 过滤已存在的部门
                List<Long> allDeptIdList = allDeptList.stream().map(SysDept::getDeptId).toList();
                List<SysDept> depts = userDeptMap.getOrDefault(chargeUser.getUserId(), Lists.newArrayList());
                List<SysDept> addDeptList = depts.stream().filter(dept -> !allDeptIdList.contains(dept.getDeptId())).toList();
                if (CollUtil.isNotEmpty(addDeptList)) {
                    allDeptList.addAll(addDeptList);
                }
            }
            r.setTeamName(allDeptList.stream().map(SysDept::getDeptName).collect(Collectors.joining(StrPool.COMMA)));
        }
    }

    /**
     * 获取客户差异化数据
     *
     * @param crmConflictDifferentiatedReqVo 差异化数据搜索条件
     * @return 差异的数据
     */
    public BaseResult<CrmConflictDifferentiatedRespVo> getDifferentiatedDate(
            CrmConflictDifferentiatedReqVo crmConflictDifferentiatedReqVo) {
        Long mergeCustomerId = crmConflictDifferentiatedReqVo.getMergeCustomerId();
        Long retainCustomerId = crmConflictDifferentiatedReqVo.getRetainCustomerId();
        // 获取客户基本信息
        List<Long> customerIds = CollUtil.newArrayList(
                crmConflictDifferentiatedReqVo.getRetainCustomerId(),
                crmConflictDifferentiatedReqVo.getMergeCustomerId()
        );
        List<CrmCustomerBase> crmCustomerBases = crmCustomerBaseService.listByIds(customerIds);
        ErrorCodeModel checkResult = checkPublicData(mergeCustomerId, retainCustomerId, crmCustomerBases);
        if (null != checkResult) {
            return BaseResult.ofFail(checkResult);
        }
        Map<Long, List<CrmCustomerBase>> crmCustomerBaseMap = crmCustomerBases.stream()
                .collect(Collectors.groupingBy(CrmCustomerBase::getCustomerId));
        // 获取客户明细信息
        List<CrmCustomerDetailRespVo> detailList = crmCustomerDetailService.getDetailVoByCustomerIds(customerIds);
        Map<Long, List<CrmCustomerDetailRespVo>> detailMap =
                detailList.stream().collect(Collectors.groupingBy(CrmCustomerDetailRespVo::getCustomerId));
        // 客户分管人信息
        List<CrmChargeUserVo> crmChargeUserByCustoms = crmChargeUserService.getCrmChargeUserByCustomIds(customerIds);
        Map<Long, List<CrmChargeUserVo>> chargeUserMap =
                crmChargeUserByCustoms.stream().collect(Collectors.groupingBy(CrmChargeUserVo::getCustomerId));
        // 客户联系人列表信息
        List<SysContactVo> contacts = sysContactService.getContactAndFieldValueByModuleIds(customerIds);
        Map<Long, List<SysContactVo>> contactMap =
                contacts.stream().collect(Collectors.groupingBy(SysContactVo::getModuleId));
        // 客户联系地址列表信息
        List<CrmConsigneeAddress> crmConsigneeAddresses = crmConsigneeAddressService.getCrmConsigneeAddressListByCustomerIds(customerIds);
        Map<Long, List<CrmConsigneeAddress>> crmConsigneeAddressesMap = crmConsigneeAddresses.stream()
                .collect(Collectors.groupingBy(CrmConsigneeAddress::getCustomerId));
        // 客户开票信息
        List<CrmBillingInfo> billingInfosByCustomerIds = crmBillingInfoService.getBillingInfosByCustomerIds(customerIds);
        Map<Long, List<CrmBillingInfo>> billingInfosMap = billingInfosByCustomerIds.stream().collect(Collectors.groupingBy(CrmBillingInfo::getCustomerId));
        // 客户银行账户
        List<SysBankAccount> crmBankAccounts = bankAccountService.getBankAccountsByCustomerIds(customerIds);
        Map<Long, List<SysBankAccount>> bankAccountMap = crmBankAccounts.stream().collect(Collectors.groupingBy(SysBankAccount::getModuleId));
        // 返回结果
        CrmConflictDifferentiatedRespVo crmConflictDifferentiatedRespVo = new CrmConflictDifferentiatedRespVo();
        // 基本信息
        CrmConflictCustomerRespVo mergeCrmConflictCustomerRespVo = new CrmConflictCustomerRespVo();
        CrmConflictCustomerRespVo retainCrmConflictCustomerRespVo = new CrmConflictCustomerRespVo();
        CrmConflictCustomerRespVo afterMergeCrmConflictCustomerRespVo = new CrmConflictCustomerRespVo();
        // 设置被合并人的基本信息
        CrmCustomerBase mergeCrmCustomerBase = crmCustomerBaseMap.get(mergeCustomerId).get(NumberConstants.ZERO);
        BeanUtil.copyProperties(mergeCrmCustomerBase, mergeCrmConflictCustomerRespVo);
        // 设置保留人的基本信息
        CrmCustomerBase retainCrmCustomerBase = crmCustomerBaseMap.get(retainCustomerId).get(NumberConstants.ZERO);
        BeanUtil.copyProperties(retainCrmCustomerBase, retainCrmConflictCustomerRespVo);
        // 基础信息数据比较并返回合并后的基础信息
        List<String> baseDiffes = baseCheck(mergeCrmCustomerBase, retainCrmCustomerBase);
        crmConflictDifferentiatedRespVo.setCrmCustomerBaseVarianceData(baseDiffes);
        // 合并客户基本信息
        BeanUtil.copyProperties(retainCrmConflictCustomerRespVo, afterMergeCrmConflictCustomerRespVo);
        // 只拷贝不同的值
        BeanUtil.copyProperties(mergeCrmConflictCustomerRespVo, afterMergeCrmConflictCustomerRespVo,
                CopyOptions.create().setPropertiesFilter((field, fieldValue) -> baseDiffes.contains(field.getName())));
        // 分管人信息
        List<CrmChargeUserVo> afterMergeCrmChargeUserVo = handleDifference(crmConflictDifferentiatedRespVo, chargeUserMap, mergeCustomerId,
                retainCustomerId, CrmChargeUserVo::getUserId, "crmChargeUsers");
        mergeCrmConflictCustomerRespVo.setCrmChargeUsers(chargeUserMap.get(mergeCustomerId));
        retainCrmConflictCustomerRespVo.setCrmChargeUsers(chargeUserMap.get(retainCustomerId));
        afterMergeCrmConflictCustomerRespVo.setCrmChargeUsers(afterMergeCrmChargeUserVo);
        // 客户详细信息
        CrmCustomerDetailRespVo mergeCrmCustomerDetailRespVo = detailMap.get(mergeCustomerId).get(0);
        CrmCustomerDetailRespVo retainCrmCustomerDetailRespVo = detailMap.get(retainCustomerId).get(0);
        // 客户详细信息比较
        CrmCustomerDetailRespVo afterMergeCrmCustomerDetailRespVo = new CrmCustomerDetailRespVo();
        List<String> detailDiffes = detailCheck(mergeCrmCustomerDetailRespVo, retainCrmCustomerDetailRespVo);
        crmConflictDifferentiatedRespVo.setCrmCustomerDetailVarianceDate(detailDiffes);
        // 设置客户详细信息
        mergeCrmConflictCustomerRespVo.setCrmCustomerDetailRespVo(mergeCrmCustomerDetailRespVo);
        retainCrmConflictCustomerRespVo.setCrmCustomerDetailRespVo(retainCrmCustomerDetailRespVo);
        // 合并客户详细信息
        BeanUtil.copyProperties(retainCrmCustomerDetailRespVo, afterMergeCrmCustomerDetailRespVo);
        // 只拷贝不同的值
        BeanUtil.copyProperties(mergeCrmCustomerDetailRespVo, afterMergeCrmCustomerDetailRespVo,
                CopyOptions.create().setPropertiesFilter((field, fieldValue) -> detailDiffes.contains(field.getName())));
        afterMergeCrmConflictCustomerRespVo.setCrmCustomerDetailRespVo(afterMergeCrmCustomerDetailRespVo);
        // 联系人
        List<SysContactVo> afterMergeCrmContactVos = handleDifference(crmConflictDifferentiatedRespVo, contactMap, mergeCustomerId,
                retainCustomerId, SysContactVo::getContactId, "crmContacts");
        mergeCrmConflictCustomerRespVo.setCrmContacts(contactMap.get(mergeCustomerId));
        retainCrmConflictCustomerRespVo.setCrmContacts(contactMap.get(retainCustomerId));
        afterMergeCrmConflictCustomerRespVo.setCrmContacts(afterMergeCrmContactVos);
        // 收件地址
        List<CrmConsigneeAddress> afterMergeCrmConsigneeAddressVos = handleDifference(crmConflictDifferentiatedRespVo, crmConsigneeAddressesMap, mergeCustomerId,
                retainCustomerId, CrmConsigneeAddress::getAddressId, "crmConsigneeAddresses");
        mergeCrmConflictCustomerRespVo.setCrmConsigneeAddresses(crmConsigneeAddressesMap.get(mergeCustomerId));
        retainCrmConflictCustomerRespVo.setCrmConsigneeAddresses(crmConsigneeAddressesMap.get(retainCustomerId));
        afterMergeCrmConflictCustomerRespVo.setCrmConsigneeAddresses(afterMergeCrmConsigneeAddressVos);
        // 开票信息
        List<CrmBillingInfo> afterMergeCrmBillingInfos = handleDifference(crmConflictDifferentiatedRespVo, billingInfosMap, mergeCustomerId,
                retainCustomerId, CrmBillingInfo::getBillingId, "crmBillingInfos");
        mergeCrmConflictCustomerRespVo.setCrmBillingInfos(billingInfosMap.get(mergeCustomerId));
        retainCrmConflictCustomerRespVo.setCrmBillingInfos(billingInfosMap.get(retainCustomerId));
        afterMergeCrmConflictCustomerRespVo.setCrmBillingInfos(afterMergeCrmBillingInfos);
        // 银行账号
        List<SysBankAccount> afterMergeCrmBankAccountVos = handleDifference(crmConflictDifferentiatedRespVo, bankAccountMap, mergeCustomerId,
                retainCustomerId, SysBankAccount::getAccountId, "crmBankAccounts");
        mergeCrmConflictCustomerRespVo.setCrmBankAccounts(bankAccountMap.get(mergeCustomerId));
        retainCrmConflictCustomerRespVo.setCrmBankAccounts(bankAccountMap.get(retainCustomerId));
        afterMergeCrmConflictCustomerRespVo.setCrmBankAccounts(afterMergeCrmBankAccountVos);
        // 返回数据
        crmConflictDifferentiatedRespVo.setMergeCrmCustomerBase(mergeCrmConflictCustomerRespVo);
        crmConflictDifferentiatedRespVo.setRetainCrmCustomerBase(retainCrmConflictCustomerRespVo);
        crmConflictDifferentiatedRespVo.setAfterMergeCrmCustomerBase(afterMergeCrmConflictCustomerRespVo);
        return BaseResult.ofSuccess(crmConflictDifferentiatedRespVo);
    }

    /**
     * 合并客户
     *
     * @param customerMerge 合并客户信息
     * @return 合并客户
     */
    @CrmWriteEs(operateType = CrmOperateEsTypeEnum.MERGE)
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> mergeCustomer(CustomerMergeVo customerMerge) {
        Long mergeCustomerId = customerMerge.getMergedCustomerId();
        Long retainCustomerId = customerMerge.getRetainCustomerId();
        List<Long> customerIds = CollUtil.newArrayList(mergeCustomerId, retainCustomerId);
        SecurityUserInfo user = SecurityUtil.getUser();
        // 基础数据校验
        CrmCustomerBaseVo crmCustomerBase = customerMerge.getCrmCustomerBase();
        CrmCustomerDetailReqVo detail = customerMerge.getCrmCustomerDetail();
        // 查询客户数据
        List<CrmCustomerBase> crmCustomerBases = crmCustomerBaseService.listByIds(customerIds);
        ErrorCodeModel checkResult = checkPublicData(mergeCustomerId, retainCustomerId, crmCustomerBases);
        if (null != checkResult) {
            return BaseResult.ofFail(checkResult);
        }
        // 合并数据校验
        BaseResult<Object> baseResult = checkMergeCustomerData(customerMerge);
        if (Objects.nonNull(baseResult)) {
            return baseResult;
        }
        String delReason = "因档案被合并到" + crmCustomerBase.getCustomerName() + "而被系统自动删除";
        // 保存合并关系
        CrmMergeRelation crmMergeRelation = new CrmMergeRelation();
        crmMergeRelation.setId(IdWorker.getId());
        crmMergeRelation.setCustomerId(mergeCustomerId);
        crmMergeRelation.setRetainCustomerId(retainCustomerId);
        crmMergeRelation.setRetainCustomerCode(crmCustomerBase.getCustomerCode());
        crmMergeRelation.setRetainCustomerName(crmCustomerBase.getCustomerName());
        crmMergeRelation.setReason(delReason);
        crmMergeRelation.setCreateDate(new Date());
        crmMergeRelation.setCreateBy(user.getUserId());
        crmMergeRelation.setOrgId(user.getOrgId());
        crmMergeRelation.setTenantId(user.getTenantId());
        crmMergeRelationService.save(crmMergeRelation);
        // 删除被合并的客户信息
        CrmDelVo crmDel = new CrmDelVo();
        crmDel.setCustomerIds(Collections.singletonList(mergeCustomerId));
        crmDel.setRecycleType(RecycleTypeEnum.RECYCLE_CANNOT_RECOVER.getType());
        crmDel.setReason(delReason);
        BaseResult<Object> deleteCrm = crmCustomerBaseService.delete(crmDel, false);
        if (!deleteCrm.isSuccess()) {
            return deleteCrm;
        }
        // 更新客户基础信息
        updateCustomerBaseAndChargeUser(customerMerge, crmCustomerBase);
        // 更新客户详细信息
        if (Objects.nonNull(detail)) {
            crmCustomerDetailService.update(detail, user);
        }
        // 合并归并邮件
        handleMergeMail(mergeCustomerId, retainCustomerId, customerIds);
        // 合并收件地址
        handleConsigneeAddress(mergeCustomerId, retainCustomerId, customerMerge.getCrmConsigneeAddresses(), customerIds);
        // 客户开票信息
        handleBillingInfo(mergeCustomerId, retainCustomerId, customerMerge.getCrmBillingInfos(), customerIds);
        // 客户银行账户
        handleBankAccount(mergeCustomerId, retainCustomerId, customerMerge.getCrmBankAccounts(), customerIds);
        // 往来附件
        handleAttachment(mergeCustomerId, retainCustomerId, user.getUserId());
        // 其他单据的处理
        outboxService.sendMessage(CrmMergeDto.builder().mergeCustomerId(mergeCustomerId).retainCustomerId(retainCustomerId).orgId(user.getOrgId())
                .build(), BusinessMessage.mergeCustomerMsg());
        // 设置操作原因
        String key = EditDataCachePrefix.getKey(RedisCachePreFixEnum.CRM, user.getTenantId(),
                user.getOrgId(), customerMerge.getMergedCustomerId());
        String objectCodeCache = RedisUtil.hashGet(key, "customerCode");
        if (Objects.nonNull(objectCodeCache)) {
            String reason = "当前客户与编号%s的客户是同一个客户,已合并";
            customerMerge.setReason(String.format(reason, objectCodeCache));
        }
        // 更新档案完善率
        crmStatArchiveCompletionRateService.customerArchiveCompletionRate(
                Collections.singletonList(customerMerge.getRetainCustomerId()), CrmCompletionRateEnum.CONTACTS_MERGE);
        return BaseResult.ofSuccess();
    }

    private void handleMergeMail(Long mergeCustomerId, Long retainCustomerId, List<Long> customerIds) {
        List<MailMergerDto> mailMergers = remoteMailMergerService.getByCustomerIds(customerIds).getData();
        if (CollUtil.isEmpty(mailMergers)) {
            return;
        }
        Map<Long, List<MailMergerDto>> mailMergersMap = mailMergers.stream().collect(Collectors.groupingBy(MailMergerDto::getSourceBillId));
        List<MailMergerDto> mergeMails = mailMergersMap.get(mergeCustomerId);
        if (CollUtil.isNotEmpty(mergeMails)) {
            mergeMails.forEach(m -> {
                m.setMailMergerId(IdWorker.getId());
                m.setSourceBillId(retainCustomerId);
            });
//            remoteMailMergerService.saveBatch(mergeMails);
            outboxService.sendMessage(ListMailMergerDto.builder().mergeMails(mergeMails).build(), MailMessage.saveBatch());
        }
    }

    private void handleConsigneeAddress(Long mergeCustomerId, Long retainCustomerId,
                                        List<CrmConsigneeAddress> crmConsigneeAddresses, List<Long> customerIds) {
        List<CrmConsigneeAddress> allCrmConsigneeAddresses = crmConsigneeAddressService.getCrmConsigneeAddressListByCustomerIds(customerIds);
        Set<Long> allAddressesIds = allCrmConsigneeAddresses.stream().map(CrmConsigneeAddress::getAddressId).collect(Collectors.toSet());
        List<Long> retainAddressesIds = crmConsigneeAddresses.stream().map(CrmConsigneeAddress::getAddressId).toList();
        Map<Long, List<Long>> allAddressIdsMap = allCrmConsigneeAddresses.stream()
                .collect(Collectors.groupingBy(CrmConsigneeAddress::getCustomerId, mapping(CrmConsigneeAddress::getAddressId, toList())));
        List<Long> oldRetainAddressesIds = allAddressIdsMap.get(retainCustomerId);
        List<Long> mergeAddressesIds = allAddressIdsMap.get(mergeCustomerId);
        Map<String, List<Long>> differAddressesIds = getDifferContactIds(mergeAddressesIds, retainAddressesIds, oldRetainAddressesIds, allAddressesIds);
        if (CollUtil.isNotEmpty(differAddressesIds)) {
            List<Long> addAddressesIds = differAddressesIds.get("add");
            List<Long> removeAddressesIds = differAddressesIds.get("remove");
            if (CollUtil.isNotEmpty(mergeAddressesIds)) {
                removeAddressesIds.addAll(mergeAddressesIds);
            }
            crmConsigneeAddressService.updateMergeAddress(addAddressesIds, allCrmConsigneeAddresses, removeAddressesIds, retainCustomerId);
        }

    }

    private void handleBankAccount(Long mergeCustomerId, Long retainCustomerId, List<SysBankAccount> crmBankAccounts, List<Long> customerIds) {
        List<SysBankAccount> allBankAccounts = bankAccountService.getBankAccountsByCustomerIds(customerIds);
        Set<Long> allBankAccountIds = allBankAccounts.stream().map(SysBankAccount::getAccountId).collect(Collectors.toSet());
        List<Long> retainBankAccountIds = crmBankAccounts.stream().map(SysBankAccount::getAccountId).toList();
        Map<Long, List<Long>> allBankAccountIdsMap = allBankAccounts.stream()
                .collect(Collectors.groupingBy(SysBankAccount::getModuleId, mapping(SysBankAccount::getAccountId, toList())));
        List<Long> oldRetainBankAccountIds = allBankAccountIdsMap.get(retainCustomerId);
        List<Long> mergeBankAccountIds = allBankAccountIdsMap.get(mergeCustomerId);
        Map<String, List<Long>> differBankAccountIds = getDifferContactIds(mergeBankAccountIds, retainBankAccountIds, oldRetainBankAccountIds, allBankAccountIds);
        if (CollUtil.isNotEmpty(differBankAccountIds)) {
            List<Long> addBankAccountIds = differBankAccountIds.get("add");
            List<Long> removeBankAccountIds = differBankAccountIds.get("remove");
            if (CollUtil.isNotEmpty(mergeBankAccountIds)) {
                removeBankAccountIds.addAll(mergeBankAccountIds);
            }
            bankAccountService.updateBankAccount(addBankAccountIds, allBankAccounts, removeBankAccountIds, retainCustomerId);
        }
    }

    private void handleBillingInfo(Long mergeCustomerId, Long retainCustomerId, List<CrmBillingInfo> billingInfoAddVos, List<Long> customerIds) {
        List<CrmBillingInfo> allBillingInfos = crmBillingInfoService.getBillingInfosByCustomerIds(customerIds);
        Set<Long> allBillingInfoIds = allBillingInfos.stream().map(CrmBillingInfo::getBillingId).collect(Collectors.toSet());
        List<Long> retainBillingInfoIds = billingInfoAddVos.stream().map(CrmBillingInfo::getBillingId).toList();
        Map<Long, List<Long>> allBillingInfoIdsMap = allBillingInfos.stream()
                .collect(Collectors.groupingBy(CrmBillingInfo::getCustomerId, mapping(CrmBillingInfo::getBillingId, toList())));
        List<Long> oldRetainBillingInfoIds = allBillingInfoIdsMap.get(retainCustomerId);
        List<Long> mergeBillingInfoIds = allBillingInfoIdsMap.get(mergeCustomerId);
        Map<String, List<Long>> differBillingInfoIds = getDifferContactIds(mergeBillingInfoIds, retainBillingInfoIds, oldRetainBillingInfoIds, allBillingInfoIds);
        if (CollUtil.isNotEmpty(differBillingInfoIds)) {
            List<Long> addBillingInfoIds = differBillingInfoIds.get("add");
            List<Long> removeBillingInfoIds = differBillingInfoIds.get("remove");
            if (CollUtil.isNotEmpty(mergeBillingInfoIds)) {
                removeBillingInfoIds.addAll(mergeBillingInfoIds);
            }
            crmBillingInfoService.updateBillingInfo(addBillingInfoIds, allBillingInfos, removeBillingInfoIds, retainCustomerId);
        }
    }

    /**
     * 合并往来附件
     *
     * @param mergeCustomerId  被合并的id
     * @param retainCustomerId 保留的id
     */
    private void handleAttachment(Long mergeCustomerId, Long retainCustomerId, Long userId) {
        List<BizFileResp> mergeCustomerBizFiles = fileRelatedSearchService.getFullFileByObjIdAndObjType(mergeCustomerId, FileObjTypeEnum.CRM_CUSTOMER_ATTACHMENT.getObjType());
        if (CollUtil.isNotEmpty(mergeCustomerBizFiles)) {
            BizFileReq bizFileReq = new BizFileReq();
            bizFileReq.setObjId(retainCustomerId);
            bizFileReq.setObjType(FileObjTypeEnum.CRM_CUSTOMER_ATTACHMENT.getObjType());
            bizFileReq.copyFileRelated(mergeCustomerBizFiles, FileObjTypeEnum.CRM_CUSTOMER_ATTACHMENT.getObjType(), retainCustomerId, userId);
            bizFileReq.setDeleteIdList(mergeCustomerBizFiles.stream().map(BizFileResp::getRelatedId).toList());
            sysFileService.updateFileRelated(bizFileReq);
        }
    }

    private void handleMailRecord(Long mergeCustomerId, Long retainCustomerId, List<Long> customerIds, Long orgId, Long tenantId) {
        List<CrmMailRelation> mailRelations = crmMailRelationService.getListByCustomerIds(customerIds, orgId, tenantId);
        if (CollUtil.isEmpty(mailRelations)) {
            return;
        }
        Map<Long, List<CrmMailRelation>> mailRelationsMap = mailRelations.stream().collect(Collectors.groupingBy(CrmMailRelation::getCustomerId));
        List<CrmMailRelation> mergeMails = mailRelationsMap.get(mergeCustomerId);
        List<CrmMailRelation> retainMails = mailRelationsMap.get(retainCustomerId);
        Set<Long> retainMailIds = new HashSet<>();
        if (CollUtil.isNotEmpty(retainMails)) {
            retainMailIds = retainMails.stream().map(CrmMailRelation::getMailId).collect(Collectors.toSet());
        }
        if (CollUtil.isNotEmpty(mergeMails)) {
            List<CrmMailRelation> saveMails = new ArrayList<>();
            for (CrmMailRelation mergeMail : mergeMails) {
                if (!retainMailIds.contains(mergeMail.getMailId())) {
                    mergeMail.setCustomerId(retainCustomerId);
                    mergeMail.setId(IdWorker.getId());
                    saveMails.add(mergeMail);
                }
            }
            crmMailRelationService.batchSaveCrmMailRelation(saveMails);
        }
    }

    /**
     * 冲突客户分页列表查询
     *
     * @param reqVo 冲突客户分页列表查询条件
     * @return 客户冲突分页数据
     */
    public BaseResult<Page<CrmCustomerConflictPageVo>> conflictPage(CrmCustomerConflictReqVo reqVo) {
        Page<CrmCustomerConflictPageVo> crmCustomerConflictPageVoPage = doConflictPage(reqVo, Arrays.asList(CustomerStatusEnum.NORMAL.getValue()));
        return BaseResult.ofSuccess(crmCustomerConflictPageVoPage);
    }

    public Page<CrmCustomerConflictPageVo> doConflictPage(CrmCustomerConflictReqVo reqVo, List<Integer> customerStatus) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 设置参数
        setParamData(reqVo, user);
        // 电话类字段搜索前，统一清洗关键词（去除格式字符，与 clean_value 对齐）
        if (StringUtils.isNotBlank(reqVo.getSearchField()) && StringUtils.isNotBlank(reqVo.getSearchListKey())
            && ContactTypeCodeConstants.PHONE_TYPE.contains(reqVo.getSearchField())) {
            reqVo.setSearchListKey(SysContactService.cleanContactPhone(reqVo.getSearchListKey()));
        }
        // 网址精确搜索前，统一归一化搜索关键词（去除协议头/www/末尾斜杠，与 websiteClean 对齐）
        if (CustomerConflictFieldEnum.WEBSITE.equals(reqVo.getSearchField()) && StringUtils.isNotBlank(reqVo.getSearchListKey())
            && Boolean.TRUE.equals(reqVo.getExactMatch())) {
            List<String> cleanedWebsites = CrmCustomerDetailService.getSplitWebsites(reqVo.getSearchListKey());
            if (CollUtil.isNotEmpty(cleanedWebsites)) {
                reqVo.setSearchListKey(cleanedWebsites.get(0));
            }
        }
        // es 处理
        if (dictTypeService.selectEsEnabledDictData()) {
            return crmConflictEsService.conflictPage(reqVo, user, customerStatus);
        }
        // 没有数据设置分页数据
        Page<CrmCustomerListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<CrmCustomerConflictPageVo> crmCustomerConflictPageVoPage = crmCustomerConflictMapper.pageTeamCrmCustomerConflictPageVo(page, reqVo);
        // 设置数据
        setPageData(crmCustomerConflictPageVoPage, customerStatus);
        return crmCustomerConflictPageVoPage;
    }

    /**
     * 客户合并选择客户分页列表查询
     *
     * @param reqVo 客户冲突分页列表查询条件
     * @return {@link BaseResult }<{@link Page }<{@link CrmCustomerConflictPageVo }>>
     */
    public BaseResult<Page<CrmCustomerConflictPageVo>> mergePage(CrmCustomerConflictReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 设置参数
        setParamData(reqVo, user);
        setDeptIds(reqVo, user);
        // es 处理
        if (dictTypeService.selectEsEnabledDictData()) {
            return crmConflictEsService.mergePage(reqVo);
        }
        // 设置分页数据
        Page<CrmCustomerListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<CrmCustomerConflictPageVo> crmCustomerConflictPageVoPage =
                crmCustomerConflictMapper.mergePage(page, reqVo);
        // 设置数据
        setPageData(crmCustomerConflictPageVoPage, Arrays.asList(CustomerStatusEnum.NORMAL.getValue()));
        return BaseResult.ofSuccess(crmCustomerConflictPageVoPage);
    }

    /**
     * 更新客户及联系人信息
     *
     * @param customerMerge   合并客户信息
     * @param crmCustomerBase 更新的数据
     */
    public void updateCustomerBaseAndChargeUser(CustomerMergeVo customerMerge, CrmCustomerBaseVo crmCustomerBase) {
        if (Objects.isNull(crmCustomerBase)) {
            return;
        }
        CrmCustomerBase crmCustomerBaseUpd = new CrmCustomerBase();
        BeanUtil.copyProperties(crmCustomerBase, crmCustomerBaseUpd);
        crmCustomerBaseUpd.setUpdateBy(SecurityUtil.getUser().getUserId());
        setCustomerContactTime(customerMerge, crmCustomerBaseUpd);
        crmCustomerBaseService.updateByPrimaryKeySelective(crmCustomerBaseUpd,
                Collections.singletonList(crmCustomerBaseUpd.getCustomerId()));

        // 更新合并客户分管人信息
        if (CollUtil.isNotEmpty(crmCustomerBase.getChargeUsers())) {
            // 两个客户的现存分管人信息进行合并处理
            crmChargeUserService.mergeUser(customerMerge.getMergedCustomerId(), customerMerge.getRetainCustomerId());

            // 更新客户分管人信息
            crmChargeUserService.upsertBatch(Lists.newArrayList(crmCustomerBase.getCustomerId()), crmCustomerBase.getChargeUsers());
        }
    }

    /**
     * 分页数据国家设置
     *
     * @param crmCustomerConflictPageVoPage 返回的分页数据
     */
    private void setPageData(Page<CrmCustomerConflictPageVo> crmCustomerConflictPageVoPage, List<Integer> customerStatus) {
        List<CrmCustomerConflictPageVo> records = crmCustomerConflictPageVoPage.getRecords();
        if (CollUtil.isEmpty(records)) {
            return;
        }
        // 设置国家信息
        setDetailInfo(records);
        // 设置分管人信息
        setCrmChargeUser(records, customerStatus);
        // 设置部门名称
        setDeptName(records);
        // 设置成交状态
        setDealStatusName(records);
        // 设置所属位置
        Locale locale = UserLocaleContextHolder.getLocale();
        records.forEach(r -> r.setPosition(i18nConverter.convertConstant(CustomerStatusEnum.getI18nKey(r.getCustomerStatus()), locale)));
        // 设置客户标签
        setCustomerTags(records);
        // 设置当前操作人收藏信息
        setFavouriteStatus(records);
    }

    private void setFavouriteStatus(List<CrmCustomerConflictPageVo> records) {
        List<Long> crmIds = records.stream().map(CrmCustomerConflictPageVo::getCustomerId).toList();
        if (CollUtil.isNotEmpty(crmIds)) {
            List<Long> favouriteCrmIds = crmCustomerFavouriteService.listCrmIdsByPageCrm(crmIds);
            records.forEach(i -> {
                if (favouriteCrmIds.contains(i.getCustomerId())) {
                    i.setHasFavourite(true);
                }
            });
        }
    }

    /**
     * 设置分管人信息
     *
     * @param records 返回的分页数据
     */
    public void setCrmChargeUser(List<CrmCustomerConflictPageVo> records, List<Integer> customerStatus) {
        // 私海+公海 分管人获取
        List<Long> ids = records.stream()
                .filter(r -> customerStatus.contains(r.getCustomerStatus()))
                .map(CrmCustomerConflictPageVo::getCustomerId)
                .toList();
        if (CollUtil.isEmpty(ids)) {
            return;
        }
        Map<Long, List<CrmChargeUserVo>> crmChargeUserCustomIdMap =
                crmChargeUserService.getCrmChargeUserIgnoreDeleteByCustomIds(ids)
                        .stream().collect(Collectors.groupingBy(CrmChargeUserVo::getCustomerId));
        if (CollUtil.isNotEmpty(ids)) {
            for (CrmCustomerConflictPageVo record : records) {
                if (crmChargeUserCustomIdMap.containsKey(record.getCustomerId())) {
                    List<CrmChargeUserVo> crmChargeUserVos = crmChargeUserCustomIdMap.get(record.getCustomerId());
                    if (record.getCustomerStatus().equals(CustomerStatusEnum.NORMAL.getValue())) {
                        crmChargeUserVos = crmChargeUserVos.stream().filter(custom -> Objects.equals(custom.getDeleteFlag(), NormalDeleteEnum.NORMAL.getKey())).toList();
                    } else if (record.getCustomerStatus().equals(CustomerStatusEnum.PUBLIC.getValue())) {
                        crmChargeUserVos = crmChargeUserVos.stream().filter(custom -> Objects.equals(custom.getDeleteFlag(), NormalDeleteEnum.DELETED.getKey())).toList();
                    }
                    record.setChargeUsers(crmChargeUserVos);
                }
            }
        }
    }

    /**
     * 设置客户列表所属团队 当前组织的第一个团队名称
     *
     * @param records 客户分页列表数据
     */
    private void setDeptName(List<CrmCustomerConflictPageVo> records) {
        Set<List<CrmChargeUserVo>> users = records.stream()
                .filter(o -> Objects.equals(CustomerStatusEnum.NORMAL.getValue(), o.getCustomerStatus()))
                .map(CrmCustomerConflictPageVo::getChargeUsers)
                .collect(Collectors.toSet());
        if (CollUtil.isEmpty(users)) {
            return;
        }

        // 获取团队所有用户信息
        Set<Long> userIds = new HashSet<>();
        for (List<CrmChargeUserVo> userList : users) {
            userIds.addAll(userList.stream().map(CrmChargeUserVo::getUserId).toList());
        }

        // 获取用户对应的团队信息
        List<SysUserDeptRespVo> userDeptResps =
                sysDeptService.getUserDeptByUserIds(SecurityUtil.getUser().getOrgId(), userIds);
        Map<Long, List<SysDept>> userDeptMap =
                userDeptResps.stream().collect(
                        Collectors.toMap(SysUserDeptRespVo::getUserId, SysUserDeptRespVo::getDepts));
        dealData(records, userDeptMap);
    }

    /**
     * 设置成交状态名称
     *
     * @param records 客户列表页数据
     */
    private void setDealStatusName(List<CrmCustomerConflictPageVo> records) {
        Map<String, String> resultMap =
                DictUtils.selectDictByType(DictDataEnum.CRM_DEAL_STATUS.getDictType());
        records.forEach(o -> o.setDealStatusName(
                resultMap.getOrDefault(o.getDealStatus(), StringUtil.EMPTY_STRING))
        );
    }

    /**
     * 分页数据国家设置
     *
     * @param records 返回的分页数据
     */
    private void setDetailInfo(List<CrmCustomerConflictPageVo> records) {
        List<Long> customerIds = records.stream()
                .map(CrmCustomerConflictPageVo::getCustomerId).toList();
        Map<Long, CrmCustomerDetail> detailMap = crmCustomerDetailService.getCountryNameByCustomerIds(customerIds);
        for (CrmCustomerConflictPageVo r : records) {
            CrmCustomerDetail crmCustomerDetail = detailMap.get(r.getCustomerId());
            if (Objects.nonNull(crmCustomerDetail)) {
                r.setCountryName(crmCustomerDetail.getLangCountryName(UserLocaleContextHolder.getLocale().getLanguage()));
                r.setRemarks(crmCustomerDetail.getRemarks());
            }
        }
    }

    /**
     * 合并数据校验
     *
     * @param customerMerge 合并的数据
     * @return 是否有错
     */
    private BaseResult<Object> checkMergeCustomerData(CustomerMergeVo customerMerge) {
        CrmCustomerBaseVo crmCustomerBase = customerMerge.getCrmCustomerBase();
        CrmCustomerDetailReqVo detail = customerMerge.getCrmCustomerDetail();
        // 客户明细不为空的判断
        BaseResult<Object> customerDetailResult = getObjectBaseDetailResult(customerMerge, crmCustomerBase, detail);
        if (customerDetailResult != null) {
            return customerDetailResult;
        }

        // 分管人不为空的判断
        BaseResult<Object> customerChargeUserNotExistsResult = getChargeUserResult(crmCustomerBase);
        if (customerChargeUserNotExistsResult != null) {
            return customerChargeUserNotExistsResult;
        }

        // 客户联系人不为空的判断
        return getCustomerContactResult(customerMerge);
    }

    /**
     * 客户联系人不为空的判断
     *
     * @param customerMerge 合并的客户信息
     * @return 是否有错
     */
    private BaseResult<Object> getCustomerContactResult(CustomerMergeVo customerMerge) {
        List<Long> customerIds = CollUtil.newArrayList(customerMerge.getMergedCustomerId(), customerMerge.getRetainCustomerId());
        List<SysContactVo> allContacts = sysContactService.getContactAndFieldValueByModuleIds(customerIds);
        Set<Long> allContactIds = allContacts.stream().map(SysContactVo::getContactId).collect(Collectors.toSet());
        List<Long> retainContactIds = customerMerge.getCrmCustomerContactVos().stream().map(SysContactVo::getContactId).toList();
        Map<Long, List<Long>> allContactIdsMap = allContacts.stream()
                .collect(Collectors.groupingBy(SysContactVo::getModuleId, mapping(SysContactVo::getContactId, toList())));
        List<Long> oldRetainContactIds = allContactIdsMap.get(customerMerge.getRetainCustomerId());
        List<Long> mergeContactIds = allContactIdsMap.get(customerMerge.getMergedCustomerId());
        Map<String, List<Long>> differContactIds = getDifferContactIds(mergeContactIds, retainContactIds, oldRetainContactIds, allContactIds);
        if (CollUtil.isEmpty(differContactIds)) {
            return null;
        }
        List<Long> removeContactIds = differContactIds.get("remove");
        if (CollUtil.isEmpty(removeContactIds)) {
            return null;
        }
        // 删除联系人判断是否依赖业务单据
        if (CollUtil.isNotEmpty(removeContactIds)) {
            Long count = crmContactRecordService.countContactNumber(removeContactIds);
            if (count.compareTo(NumberConstants.LONG_ZERO) > 0) {
                return BaseResult.ofFail(CustomerErrorCode.CONTACT_REFERENCED);
            }
        }
        return null;
    }

    /**
     * 获取需要删除和增加的数据(只删除保留客户中的id，只增加被合并客户的id)
     *
     * @param retainContactIds 被合并客户id
     * @param mergeContactIds  保留客户id
     * @param allContactIds    保留客户联系人
     * @return {@link Map }<{@link String }, {@link List }<{@link Long }>>
     */
    private Map<String, List<Long>> getDifferContactIds(List<Long> mergeContactIds, List<Long> retainContactIds,
                                                        List<Long> oldRetainContactIds, Set<Long> allContactIds) {
        if (CollUtil.isEmpty(allContactIds)) {
            return null;
        }
        Map<String, List<Long>> result = new HashMap<>();
        // 需要删除的联系人id
        List<Long> removeContactIds = new ArrayList<>();
        List<Long> addContactIds = new ArrayList<>();
        // 找出需要删除和增加的联系人id
        if (CollUtil.isEmpty(retainContactIds)) {
            if (CollUtil.isNotEmpty(oldRetainContactIds)) {
                removeContactIds.addAll(oldRetainContactIds);
            }
        } else {
            if (CollUtil.isEmpty(mergeContactIds) && CollUtil.isNotEmpty(oldRetainContactIds)) {
                oldRetainContactIds.forEach(o -> {
                    if (!retainContactIds.contains(o)) {
                        removeContactIds.add(o);
                    }
                });
            } else if (CollUtil.isNotEmpty(mergeContactIds) && CollUtil.isEmpty(oldRetainContactIds)) {
                retainContactIds.forEach(o -> {
                    if (mergeContactIds.contains(o)) {
                        addContactIds.add(o);
                    }
                });
            } else if (CollUtil.isNotEmpty(mergeContactIds) && CollUtil.isNotEmpty(oldRetainContactIds)) {
                retainContactIds.forEach(o -> {
                    if (mergeContactIds.contains(o)) {
                        addContactIds.add(o);
                    }
                });
                oldRetainContactIds.forEach(o -> {
                    if (!retainContactIds.contains(o)) {
                        removeContactIds.add(o);
                    }
                });
            }
        }
        result.put("add", addContactIds);
        result.put("remove", removeContactIds);
        return result;
    }

    /**
     * 分管人不为空的判断
     *
     * @param crmCustomerBase 客户信息
     * @return 是否有错
     */
    public BaseResult<Object> getChargeUserResult(CrmCustomerBaseVo crmCustomerBase) {
        if (CollUtil.isNotEmpty(crmCustomerBase.getChargeUsers())) {
            // 判断用户是否正常
            boolean checkUser = crmCustomerBaseTwoService.checkUser(crmCustomerBase.getChargeUsers()
                    .stream().map(CrmChargeUser::getUserId).toList());
            if (!checkUser) {
                return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_CHARGE_USER_NOT_EXISTS);
            }

            // 判断用户数量是否满足
            return crmCustomerBaseService.checkBasicUser(crmCustomerBase);
        }
        return null;
    }

    /**
     * 设置参数
     *
     * @param crmConflictDifferentiatedReqVo 参数
     */
    public void setParamData(CrmCustomerConflictReqVo crmConflictDifferentiatedReqVo, SecurityUserInfo user) {
        // 设置常规参数
        crmConflictDifferentiatedReqVo.setOrgId(user.getOrgId());
        crmConflictDifferentiatedReqVo.setTenantId(user.getTenantId());
        // 普通搜索客户名称去掉全部空格
        if (StringUtils.isNotBlank(crmConflictDifferentiatedReqVo.getSearchListKey())) {
            String customerNameRemoveSpace = crmConflictDifferentiatedReqVo.getSearchListKey()
                    .replaceAll(String.valueOf(StrPool.C_SPACE), StringUtil.EMPTY_STRING);
            crmConflictDifferentiatedReqVo.setCustomerNameRemoveSpace(customerNameRemoveSpace);
        } else if (StringUtils.isNotBlank(crmConflictDifferentiatedReqVo.getKeyword())) {
            String customerNameRemoveSpace = crmConflictDifferentiatedReqVo.getKeyword()
                    .replaceAll(String.valueOf(StrPool.C_SPACE), StringUtil.EMPTY_STRING);
            crmConflictDifferentiatedReqVo.setCustomerNameRemoveSpace(customerNameRemoveSpace);
        }

        if (Objects.nonNull(crmConflictDifferentiatedReqVo.getEndDate())) {
            crmConflictDifferentiatedReqVo
                    .setEndDate(DateUtils.addDays(crmConflictDifferentiatedReqVo.getEndDate(), NumberConstants.INTEGER_ONE));
        }
        List<Integer> customerStatuses = crmConflictDifferentiatedReqVo.getCustomerStatuses();
        if (CollUtil.isNotEmpty(customerStatuses)) {
            if (customerStatuses.contains(NumberConstants.MINUS_ONE)) {
                crmConflictDifferentiatedReqVo.setRecycleTypes(Lists.newArrayList(RecycleTypeEnum.RECYCLE.getType(), RecycleTypeEnum.RECYCLE_CANNOT_RECOVER.getType()));
                customerStatuses.removeIf(item -> NumberConstants.MINUS_ONE == item);
            }
        }
        // 设置语言版本
        crmConflictDifferentiatedReqVo.setLang(UserLocaleContextHolder.getLocale().getLanguage());
    }

    /**
     * 客户明细不为空的判断
     *
     * @param customerMerge   合并的数据
     * @param crmCustomerBase 客户基础信息
     * @param detail          客户明细信息
     * @return 是否有错
     */
    private BaseResult<Object> getObjectBaseDetailResult(CustomerMergeVo customerMerge,
                                                         CrmCustomerBaseVo crmCustomerBase,
                                                         CrmCustomerDetailReqVo detail) {
        if (detail != null) {
            Long detailId = crmCustomerDetailService.countBasicInfo(customerMerge.getRetainCustomerId());
            if (Objects.isNull(detailId)) {
                return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_DETAIL_ERROR);
            }
        }
        return null;
    }

    /**
     * 处理客户信息差异
     *
     * @param crmConflictDifferentiatedRespVo 客户返回数据
     * @param map
     * @param mergeCustomerId
     * @param retainCustomerId
     * @param idExtractor
     * @param variance
     */
    private <T> List<T> handleDifference(CrmConflictDifferentiatedRespVo crmConflictDifferentiatedRespVo,
                                         Map<Long, List<T>> map, Long mergeCustomerId, Long retainCustomerId,
                                         Function<T, ?> idExtractor, String variance) {
        List<T> result = Lists.newArrayList();
        List<T> mergeVos = map.getOrDefault(mergeCustomerId, Lists.newArrayList());
        List<T> retainVos = map.getOrDefault(retainCustomerId, Lists.newArrayList());
        if (CollUtil.isEmpty(mergeVos) && CollUtil.isEmpty(retainVos)) {
            return result;
        }
        if (CollUtil.isEmpty(mergeVos)) {
            crmConflictDifferentiatedRespVo.addCrmCustomerBaseVariance(variance);
            result.addAll(retainVos);
            return result;
        }
        if (CollUtil.isEmpty(retainVos)) {
            crmConflictDifferentiatedRespVo.addCrmCustomerBaseVariance(variance);
            result.addAll(mergeVos);
            return result;
        }
        List<T> diffes = findUniqueInSecondList(mergeVos, retainVos, idExtractor);
        if (CollUtil.isNotEmpty(diffes)) {
            result.addAll(retainVos);
            result.addAll(diffes);
            crmConflictDifferentiatedRespVo.addCrmCustomerBaseVariance(variance);
        }
        return result;
    }

    /**
     * 找出list2中但不在list1中的对象
     *
     * @param list1
     * @param list2
     * @param idExtractor
     * @return {@link List }<{@link T }>
     */
    private <T> List<T> findUniqueInSecondList(List<T> list1, List<T> list2, Function<T, ?> idExtractor) {
        // 提取list1中的所有ID
        Set<?> idsInList2 = list2.stream().map(idExtractor).collect(Collectors.toSet());
        // 从list2中筛选出那些ID不在idsInList1中的对象
        return list1.stream()
                .filter(item -> !idsInList2.contains(idExtractor.apply(item)))
                .collect(toList());
    }

    /**
     * 客户明细数据校验
     *
     * @param crmMergeCustomerDetailVo
     * @param crmRetainCustomerDetailVo
     * @return {@link List }<{@link String }>
     */
    private List<String> detailCheck(CrmCustomerDetailRespVo crmMergeCustomerDetailVo, CrmCustomerDetailRespVo crmRetainCustomerDetailVo) {
        return getDiffProperty(crmRetainCustomerDetailVo, crmMergeCustomerDetailVo, ignoreCustomerDetailPropertyName);
    }

    /**
     * 基础数据校验
     *
     * @param mergeCrmCustomerBase  被合并的客户基础信息
     * @param retainCrmCustomerBase 保留客户基础信息
     * @return {@link List }<{@link String }>
     */
    private List<String> baseCheck(CrmCustomerBase mergeCrmCustomerBase, CrmCustomerBase retainCrmCustomerBase) {
        return getDiffProperty(mergeCrmCustomerBase, retainCrmCustomerBase, ignoreCustomerBasePropertyName);
    }

    /**
     * 新增/修改数据校验
     *
     * @param mergeCustomerId  合并客户id
     * @param retainCustomerId 保留客户id
     * @param crmCustomerBases 合并客户与保留客户基础信息
     * @return 数据是否有问题
     */
    private ErrorCodeModel checkPublicData(Long mergeCustomerId, Long retainCustomerId, List<CrmCustomerBase> crmCustomerBases) {
        // 判断是否是同一个客户
        if (Objects.equals(mergeCustomerId, retainCustomerId)) {
            return CustomerErrorCode.CUSTOMER_CUSTOMER_CONFLICT_TYPE_ERROR_DIFFERENT;
        }
        // 判断客户是否存在
        if (crmCustomerBases.size() != NumberConstants.TWO) {
            return CustomerErrorCode.CUSTOMER_NOT_EXIST;
        }
        Map<Long, List<CrmCustomerBase>> crmCustomerBaseMap = crmCustomerBases.stream()
                .collect(Collectors.groupingBy(CrmCustomerBase::getCustomerId));
        // 判断被合并客户和保留客户是否同私或者同公
        CrmCustomerBase mergeCustomer = crmCustomerBaseMap.get(mergeCustomerId).get(NumberConstants.ZERO);
        CrmCustomerBase retainCustomer = crmCustomerBaseMap.get(retainCustomerId).get(NumberConstants.ZERO);
        if (Objects.equals(mergeCustomer.getCustomerStatus(), CustomerStatusEnum.NORMAL.getValue())
            && Objects.equals(retainCustomer.getCustomerStatus(), CustomerStatusEnum.PUBLIC.getValue())) {
            return CustomerErrorCode.CUSTOMER_MERGE_NOT_CUSTOMER_STATUS;
        }
        return null;
    }

    /**
     * 获取差异化数据
     *
     * @param o1             对象1
     * @param o2             对象2
     * @param ignoreProperty 忽略的属性名称
     * @return 差异化数据
     */
    List<String> getDiffProperty(Object o1, Object o2, List<String> ignoreProperty) {
        Field[] fields = ReflectUtil.getFields(o1.getClass());
        List<String> differFields = new ArrayList<>();
        //获取属性的名字
        for (Field field : fields) {
            String fieldName = field.getName();
            if (ignoreProperty.contains(fieldName)) {
                continue;
            }
            Object value = ReflectUtil.getFieldValue(o1, field);
            Object value1 = ReflectUtil.getFieldValue(o2, field);
            if (!Objects.equals(value1, value)) {
                differFields.add(fieldName);
            }
            if (value instanceof String valueStr && (StringUtils.isBlank(valueStr))) {
                differFields.add(fieldName);
            }
        }
        return differFields;
    }

    /**
     * 权限下的部门
     *
     * @param crmConflictDifferentiatedReqVo 参数
     */
    private void setDeptIds(CrmCustomerConflictReqVo crmConflictDifferentiatedReqVo, SecurityUserInfo user) {
        //根据权限过滤可见部门列表（包含子部门）
        List<Long> deptList = new ArrayList<>();
        Boolean booleanValue = sysParamSettingService.getBooleanValue(
                SysParamKeyEnum.CRM_OPEN_POOL_VISIBLE_ONLY_TEAM, user.getOrgId());
        if (Boolean.TRUE.equals(booleanValue) && Boolean.FALSE.equals(user.isOrgGeneralManager())) {
            deptList = sysDeptService.getAffiliationDeptIdsByUserId(user.getUserId());
        }
        if (CollUtil.isNotEmpty(deptList)) {
            if (CollUtil.isNotEmpty(crmConflictDifferentiatedReqVo.getDeptIds())) {
                List<Long> selectDeptIds = crmConflictDifferentiatedReqVo.getDeptIds();
                //此处理论上取两个集合的交集，但是以为预选的部门只可能为权限下的部门，因此此处制作过滤处理即可
                crmConflictDifferentiatedReqVo.setDeptIds(selectDeptIds.stream().filter(deptList::contains).collect(Collectors.toList()));
            } else {
                crmConflictDifferentiatedReqVo.setDeptIds(deptList);
            }
        }
    }

    /**
     * 设置客户联系时间
     * 被合并以及合并客户取客户最新的联系时间
     *
     * @param customerMerge   合并客户信息
     * @param crmCustomerBase 保留客户信息
     */
    private void setCustomerContactTime(CustomerMergeVo customerMerge, CrmCustomerBase crmCustomerBase) {
        Long mergeCustomerId = customerMerge.getMergedCustomerId();
        Long retainCustomerId = customerMerge.getRetainCustomerId();

        List<CrmCustomerBase> crmCustomerBaseList = crmCustomerBaseService.listByIds(Lists.newArrayList(mergeCustomerId, retainCustomerId));
        Date contactTime = crmCustomerBaseList.stream().map(CrmCustomerBase::getContactTime).filter(Objects::nonNull)
                .max(Date::compareTo).orElse(null);
        crmCustomerBase.setContactTime(contactTime);
    }

    private void setCustomerTags(List<CrmCustomerConflictPageVo> crmCustomerListVoPage) {
        List<Long> customerIds = crmCustomerListVoPage.stream().map(CrmCustomerConflictPageVo::getCustomerId).toList();
        List<CrmCustomerTag> crmCustomerTags = crmCustomerTagService.getCustomerTagsByCustomerIds(customerIds);
        if (CollUtil.isEmpty(crmCustomerTags)) {
            return;
        }
        Map<Long, List<CrmCustomerTag>> customerTagMap = crmCustomerTags.stream()
                .collect(Collectors.groupingBy(CrmCustomerTag::getCustomerId));
        for (CrmCustomerConflictPageVo crmCustomerListVo : crmCustomerListVoPage) {
            if (customerTagMap.containsKey(crmCustomerListVo.getCustomerId())) {
                crmCustomerListVo.setCustomerTags(customerTagMap.get(crmCustomerListVo.getCustomerId()));
            }
        }
    }

    public BaseResult<Object> handleMergeCrmMail(CustomerMergeVo customerMergeVo) {
        Long mergedCustomerId = customerMergeVo.getMergedCustomerId();
        Long retainCustomerId = customerMergeVo.getRetainCustomerId();
        List<Long> customerIds = Lists.newArrayList(mergedCustomerId, retainCustomerId);
        List<CrmCustomerBase> crmCustomerBaseList = crmCustomerBaseService.getBaseMapper().selectCustomerByCustomerIds(customerIds);
        if (CollUtil.isEmpty(crmCustomerBaseList) || crmCustomerBaseList.size() != 2) {
            return BaseResult.ofFail(CustomerErrorCode.E26719);
        }
        CrmCustomerBase crmCustomerBase1 = crmCustomerBaseList.get(0);
        CrmCustomerBase crmCustomerBase2 = crmCustomerBaseList.get(1);
        if (!Objects.equals(crmCustomerBase1.getOrgId(), crmCustomerBase2.getOrgId())) {
            return BaseResult.ofFail(CustomerErrorCode.E26720);
        }
        handleMailRecord(mergedCustomerId, retainCustomerId, customerIds, crmCustomerBase1.getOrgId(), crmCustomerBase1.getTenantId());
        return BaseResult.ofSuccess();
    }
}
