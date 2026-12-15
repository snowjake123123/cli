package com.huake.erp.crm.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.collection.ListUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.annotation.CrmWriteEs;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.vo.ArchiveContactDelVo;
import com.huake.erp.common.vo.ArchiveContactUpsertVo;
import com.huake.erp.crm.constants.CrmConstant;
import com.huake.erp.crm.dao.CrmCustomerBaseMapper;
import com.huake.erp.crm.entity.CrmChargeUser;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.entity.CrmMailRelation;
import com.huake.erp.crm.entity.CrmMergeRelation;
import com.huake.erp.crm.entity.CrmOperationRecord;
import com.huake.erp.crm.enums.CustomerFilterRangeTypeEnum;
import com.huake.erp.crm.enums.CustomerStatusEnum;
import com.huake.erp.crm.enums.RecycleTypeEnum;
import com.huake.erp.crm.service.es.CrmCustomerEsService;
import com.huake.erp.crm.util.CrmAdvancedConditionUtil;
import com.huake.erp.crm.vo.req.CrmCustomerBaseDynamicDataPageSelVo;
import com.huake.erp.crm.vo.req.CrmCustomerBasePageSelVo;
import com.huake.erp.crm.vo.req.CrmCustomerHandoverVo;
import com.huake.erp.crm.vo.req.CrmCustomerModifyFieldVo;
import com.huake.erp.crm.vo.req.CrmHistoryMailDataReqVo;
import com.huake.erp.crm.vo.req.CrmMailPageReqVo;
import com.huake.erp.crm.vo.req.CrmOpenPoolAllotReqVo;
import com.huake.erp.crm.vo.req.CrmPageAdvancedConditionVo;
import com.huake.erp.crm.vo.resp.CrmChargeUserVo;
import com.huake.erp.crm.vo.resp.CrmCustomerListVo;
import com.huake.erp.crm.vo.resp.CrmEditDataVo;
import com.huake.erp.crm.vo.resp.CrmMailPageRespVo;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessageJumpParamVo;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.annotation.SysBatchEdit;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.CrmOperateEsTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.enums.OperateTypeEnum;
import com.huake.erp.model.base.enums.RedisCachePreFixEnum;
import com.huake.erp.model.base.enums.TablePreFixEnum;
import com.huake.erp.model.base.msg.CustomerErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.model.system.entity.SysContact;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.model.system.vo.req.DeleteReqVo;
import com.huake.erp.model.system.vo.req.SysContactVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysContactService;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.user.entity.SysOrganization;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysOrganizationService;
import com.huake.erp.user.service.SysUserAuthScopeService;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.user.service.SysUserService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.time.DateUtils;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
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
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 客户服务
 *
 * @author heyangyang
 * @since 2022-11-30
 */
@Service
@Slf4j
public class CrmCustomerBaseTwoService extends ServiceImpl<CrmCustomerBaseMapper, CrmCustomerBase> {
    @Resource
    private SysContactService sysContactService;
    @Resource
    private CrmCustomerEsService crmCustomerEsService;
    @Resource
    private CrmOpenPoolService crmOpenPoolService;
    @Resource
    private SysUserService userService;
    @Resource
    private SysUserQueryService userQueryService;
    @Resource
    private CrmChargeUserService crmChargeUserService;
    @Resource
    private CrmHandoverRecordService crmHandoverRecordService;
    @Resource
    private SysParamSettingService sysParamSettingService;
    @Resource
    private CrmStorageCapacityService crmStorageCapacityService;
    @Resource
    private CrmMailRelationService crmMailRelationService;
    @Resource(name = "virThreadPoolExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    @Resource
    private SysOrganizationService sysOrganizationService;
    @Resource
    private CrmOperationRecordService crmOperationRecordService;
    @Resource
    private CrmMergeRelationService crmMergeRelationService;
    @Resource
    private ApplicationEventPublisher applicationEventPublisher;
    @Resource
    private SysUserAuthScopeService userAuthScopeService;
    @Resource
    private I18nConverter i18nConverter;

    public BaseResult<CrmCustomerBase> getOrderBaseById(Long id) {
        CrmCustomerBase crmCustomerBase = baseMapper.selectByPrimaryKey(id);
        if (null == crmCustomerBase) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_NOT_EXIST);
        }
        return BaseResult.ofSuccess(crmCustomerBase);
    }

    /**
     * 联系人客户来源、星级标签反填客户
     *
     * @param crmCustomerBases 客户信息
     * @param sysContactVos    所有的联系人信息
     */
    public void updateCustomerByContact(List<CrmCustomerBase> crmCustomerBases, List<SysContactVo> sysContactVos) {
        Map<Long, List<SysContactVo>> crmSysContactMap = new HashMap<>();
        if (CollUtil.isNotEmpty(sysContactVos)) {
            crmSysContactMap = sysContactVos.stream().collect(Collectors.groupingBy(SysContactVo::getModuleId));
        }
        for (CrmCustomerBase crmCustomerBase : crmCustomerBases) {
            List<SysContactVo> contactList = crmSysContactMap.get(crmCustomerBase.getCustomerId());
            if (CollUtil.isEmpty(contactList)) {
                crmCustomerBase.setStarLevel(null);
                crmCustomerBase.setStarLevelName("");
                continue;
            }
            // 联系人客户来源反填客户
            if (StrUtil.isEmpty(crmCustomerBase.getCustomerSourceName())) {
                SysContactVo sysContactVo = contactList.get(0);
                if (Objects.nonNull(sysContactVo.getCreateTime())) {
                    contactList.sort(Comparator.comparing(SysContactVo::getCreateTime));
                }
                for (SysContactVo contactVo : contactList) {
                    if (StrUtil.isNotEmpty(contactVo.getCustomerSourceName())) {
                        crmCustomerBase.setCustomerSourceName(contactVo.getCustomerSourceName());
                        crmCustomerBase.setCustomerSourceType(contactVo.getCustomerSourceType());
                        break;
                    }
                }
            }
            // 联系人星级标签反填客户
            Optional<SysContactVo> firstSysContactVo = contactList.stream()
                    .filter(c -> Objects.nonNull(c.getStarLevel()) && StrUtil.isNotEmpty(c.getStarLevelName()))
                    .max(Comparator.comparing(SysContactVo::getStarLevel));
            if (firstSysContactVo.isPresent()) {
                crmCustomerBase.setStarLevel(firstSysContactVo.get().getStarLevel());
                crmCustomerBase.setStarLevelName(firstSysContactVo.get().getStarLevelName());
            } else {
                crmCustomerBase.setStarLevel(null);
                crmCustomerBase.setStarLevelName("");
            }
        }
    }

    /**
     * 更新客户的客户来源、星级标签
     *
     * @param customerIds 客户id
     */
    public void updateStarAndSource(List<Long> customerIds) {
        List<CrmCustomerBase> crmCustomerBases = this.listByIds(customerIds);
        if (CollUtil.isEmpty(crmCustomerBases) || crmCustomerBases.size() != customerIds.size()) {
            throw new ServiceException(CustomerErrorCode.CUSTOMER_NOT_EXIST);
        }
        List<SysContactVo> sysContactVos = sysContactService.getBaseMapper().getEnableContactListByModuleIds(customerIds);
        updateCustomerByContact(crmCustomerBases, sysContactVos);
        baseMapper.batchUpdateByPrimaryKeySelectiveTmp(crmCustomerBases);
    }

    /**
     * 新增客户的联系人
     *
     * @param sysContactVo 联系人信息
     * @return {@link BaseResult }<{@link Object }>
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> insertContact(SysContactVo sysContactVo) {
        BaseResult<Object> baseResult = sysContactService.insert(sysContactVo);
        if (!baseResult.isSuccess()) {
            return baseResult;
        }
        SysContact contact = (SysContact) baseResult.getData();
        updateStarAndSource(Lists.newArrayList(sysContactVo.getModuleId()));

        // 新增档案关联关系
        sysContactVo.setContactId(contact.getContactId());
        applicationEventPublisher.publishEvent(new ArchiveContactUpsertVo(sysContactVo.getContactId(), sysContactVo.getModuleId(),
                BizSourceBillTypeEnum.CUSTOMER, OperateTypeEnum.ADD));
        return BaseResult.ofSuccess(contact);
    }

    /**
     * 修改客户的联系人
     *
     * @param sysContactVo 联系人信息
     * @return {@link BaseResult }<{@link Object }>
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> updateContact(SysContactVo sysContactVo) {
        BaseResult<Object> baseResult = sysContactService.update(sysContactVo);
        if (!baseResult.isSuccess()) {
            return baseResult;
        }
        updateStarAndSource(Lists.newArrayList(sysContactVo.getModuleId()));

        // 修改联系人信息
        applicationEventPublisher.publishEvent(new ArchiveContactUpsertVo(sysContactVo.getContactId(),
                sysContactVo.getModuleId(), BizSourceBillTypeEnum.CUSTOMER, OperateTypeEnum.EDIT));
        return BaseResult.ofSuccess();
    }


    /**
     * 删除联系人
     *
     * @param deleteReqVo 删除请求参数
     * @return {@link BaseResult }<{@link Object }>
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> deleteContact(DeleteReqVo deleteReqVo) {
        BaseResult<Object> baseResult = sysContactService.delete(deleteReqVo);
        if (!baseResult.isSuccess()) {
            return baseResult;
        }
        List<SysContact> sysContacts = Optional.ofNullable(baseResult.getData())
                .filter(data -> data instanceof List)
                .map(data -> (List<?>) data)
                .orElse(Collections.emptyList())
                .stream()
                .filter(item -> item instanceof SysContact)
                .map(item -> (SysContact) item)
                .collect(Collectors.toList());
        if (CollUtil.isEmpty(sysContacts)) {
            return BaseResult.ofSuccess();
        }
        List<Long> moduleIds = sysContacts.stream().map(SysContact::getModuleId).distinct().collect(Collectors.toList());
        updateStarAndSource(moduleIds);
        // 删除联系人删除关联档案信息
        applicationEventPublisher.publishEvent(new ArchiveContactDelVo(deleteReqVo.getIdList()));
        return BaseResult.ofSuccess(sysContacts);
    }

    /**
     * 启用或禁用联系人
     *
     * @param reqVo 启用或禁用请求参数
     * @return {@link BaseResult }<{@link Integer }>
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> enableOrDisableContact(EnableOrDisableReqVo reqVo) throws Exception {
        List<Long> idList = reqVo.getIdList();
        List<SysContact> sysContacts = sysContactService.list(new LambdaQueryWrapper<SysContact>()
                .in(SysContact::getContactId, idList)
                .select(SysContact::getModuleId));
        if (Objects.equals(reqVo.getStatus(), EnableDisableEnum.ENABLE.getValue())) {
            BaseResult<Object> checkResult = sysContactService.customerEnableDuplicateCheck(idList);
            if (!checkResult.isSuccess()) {
                return BaseResult.ofFail(checkResult.getCode(), checkResult.getMsg(), null, checkResult.getArgs());
            }
        }
        BaseResult<Integer> baseResult = sysContactService.enableOrDisable(reqVo);
        if (!baseResult.isSuccess()) {
            return baseResult;
        }
        List<Long> moduleIds = sysContacts.stream().map(SysContact::getModuleId).distinct().collect(Collectors.toList());
        updateStarAndSource(moduleIds);
        crmCustomerEsService.updateCustomerToEs(moduleIds);
        return BaseResult.ofSuccess();
    }

    /**
     * 批量字段修改
     *
     * @param crmCustomerModifyField 批量修改的数据
     */
    @CrmWriteEs(operateType = CrmOperateEsTypeEnum.EDIT, fieldName = "customerIds", fieldType = List.class)
    @SysBatchEdit(cla = CrmEditDataVo.class, operateType = OperateTypeEnum.EDIT,
            tablePreFix = TablePreFixEnum.CRM, keyPreFix = RedisCachePreFixEnum.CRM,
            beanClass = CrmCustomerCacheService.class, method = "getEditData")
    @Transactional(rollbackFor = Exception.class)
    public void doModifyField(List<Long> ids, CrmCustomerModifyFieldVo crmCustomerModifyField) {
        // 修改客户基本信息
        CrmCustomerBase crmCustomerBase = new CrmCustomerBase();
        BeanUtil.copyProperties(crmCustomerModifyField, crmCustomerBase);
        crmCustomerBase.setUpdateBy(SecurityUtil.getUser().getUserId());
        baseMapper.updateByPrimaryKeySelective(crmCustomerBase, ids);
        // 修改客户部门信息
        if (CollUtil.isNotEmpty(crmCustomerModifyField.getDeptIds())) {
            crmOpenPoolService.batchModifyDept(ids, crmCustomerModifyField.getDeptIds());
        }
    }

    /**
     * 交接分管人
     *
     * @param crmCustomerHandoverVo 交接分管人参数
     * @return 个数
     */
    @CrmWriteEs(operateType = CrmOperateEsTypeEnum.EDIT, fieldName = "customerIds", fieldType = List.class)
    @Transactional(rollbackFor = Exception.class)
    @SysBatchEdit(cla = CrmEditDataVo.class, operateType = OperateTypeEnum.EDIT,
            tablePreFix = TablePreFixEnum.CRM, keyPreFix = RedisCachePreFixEnum.CRM,
            beanClass = CrmCustomerCacheService.class, method = "getEditData")
    public BaseResult<Object> changePersonCharge(List<Long> customerIds, CrmCustomerHandoverVo crmCustomerHandoverVo) {
        // 数据校验
        BaseResult<Object> checkResult = checkHandover(crmCustomerHandoverVo);
        if (checkResult != null) {
            return checkResult;
        }
        return changeCommonPersonCharge(customerIds, crmCustomerHandoverVo);
    }

    /**
     * 批量修改客户负责人
     *
     * @param customerIds           客户id
     * @param crmCustomerHandoverVo 修改参数
     * @return 批量修改结果
     */
    public BaseResult<Object> changeCommonPersonCharge(List<Long> customerIds, CrmCustomerHandoverVo crmCustomerHandoverVo) {
        // 设置交接分管人信息
        SecurityUserInfo user = SecurityUtil.getUser();
        changePersonRecord(customerIds, user, crmCustomerHandoverVo);
        List<CrmChargeUserVo> oldCustomerChargeUserList = crmChargeUserService.getCrmChargeUserByCustomIds(customerIds);
        // 根据客户获取客户所属分管人
        crmChargeUserService.upsertBatch(customerIds, crmCustomerHandoverVo.getUsers());
        // 更新客户更新时间
        LambdaUpdateWrapper<CrmCustomerBase> updateWrapper = new LambdaUpdateWrapper<CrmCustomerBase>()
                .set(CrmCustomerBase::getUpdateTime, new Date())
                .in(CrmCustomerBase::getCustomerId, customerIds);
        update(updateWrapper);
        // 交接发送消息
        handlerSendMessage(customerIds, crmCustomerHandoverVo.getUsers(), user, oldCustomerChargeUserList);
        return BaseResult.ofSuccess();
    }

    /**
     * 数据校验
     *
     * @param crmCustomerHandoverVo 交接客户
     * @return 返回数据信息
     */
    public BaseResult<Object> checkHandover(CrmCustomerHandoverVo crmCustomerHandoverVo) {
        // 客户数据是否正常
        List<CrmCustomerBase> crmCustomerBases = this.listByIds(crmCustomerHandoverVo.getCustomerIds());
        int size = crmCustomerHandoverVo.getCustomerIds().size();
        if (!Objects.equals(crmCustomerBases.size(), size)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_CODE_EXISTS);
        }
        // 校验客户状态是否正常
        if (crmCustomerBases.stream().anyMatch(o -> !Objects.equals(o.getCustomerStatus(), CustomerStatusEnum.NORMAL.getValue()))) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_EXISTS_NORMAL_STATUS_NO_HANDOVER);
        }
        // 客户分管人是否正常
        boolean checkUser = checkUser(crmCustomerHandoverVo.getUsers().stream().map(CrmChargeUser::getUserId).toList());
        if (!checkUser) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_CHARGE_USER_NOT_EXISTS);
        }
        // 判断用户数量是否满足
        Boolean checkUserNumber = whetherTheNumberOfPersonsInChargeIsSatisfied(crmCustomerHandoverVo.getUsers());
        if (Boolean.FALSE.equals(checkUserNumber)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_CHARGE_USER_ONLY_ONE);
        }
        // 用户对应的库容判断
        List<CrmChargeUserVo> crmChargeUserByCustomId = crmChargeUserService
                .getCrmChargeUserByCustomIds(crmCustomerHandoverVo.getCustomerIds());
        // 判断是否可以交接自己自己的客户
        // 交接客户时，是否允许交接自己的客户 0 否 1 是
        BaseResult<Object> customerHandOverPersonally = getHandOverPersonallyResult(crmChargeUserByCustomId);
        if (customerHandOverPersonally != null) {
            return customerHandOverPersonally;
        }
        // 交接分管人属于客户分管人的数量
        return crmStorageCapacityService.checkBatchCustomer(crmCustomerHandoverVo.getCustomerIds(), crmCustomerHandoverVo.getUsers().stream().map(CrmChargeUser::getUserId).toList());
    }

    /**
     * 客户批量操作时 校验客户信息  是否满足条件
     */
    public List<String> checkCustomerInfo(CrmCustomerHandoverVo crmCustomerHandoverVo) {
        List<String> result = Lists.newArrayList();
        // 客户数据是否正常
        List<CrmCustomerBase> crmCustomerBases = this.listByIds(crmCustomerHandoverVo.getCustomerIds());
        int size = crmCustomerHandoverVo.getCustomerIds().size();
        Locale locale = UserLocaleContextHolder.getLocale();
        if (!Objects.equals(crmCustomerBases.size(), size)) {
            result.add(i18nConverter.convertConstant(CustomerErrorCode.CUSTOMER_BATCH_REFRESH_MESSAGE.getCode(), locale));
        }
        // 校验客户状态是否正常
        if (crmCustomerBases.stream().anyMatch(o -> !Objects.equals(o.getCustomerStatus(), CustomerStatusEnum.NORMAL.getValue()))) {
            result.add(i18nConverter.convertConstant(CustomerErrorCode.CUSTOMER_EXISTS_NORMAL_STATUS_NO_HANDOVER.getCode(), locale));
        }
        // 客户分管人是否正常
        boolean checkUser = checkUser(crmCustomerHandoverVo.getUsers().stream().map(CrmChargeUser::getUserId).toList());
        if (!checkUser) {
            result.add(i18nConverter.convertConstant(CustomerErrorCode.CUSTOMER_CHARGE_USER_NOT_EXISTS.getCode(), locale));
        }

        // 判断用户数量是否满足
        Boolean checkUserNumber = whetherTheNumberOfPersonsInChargeIsSatisfied(crmCustomerHandoverVo.getUsers());
        if (Boolean.FALSE.equals(checkUserNumber)) {
            result.add(i18nConverter.convertConstant(CustomerErrorCode.CUSTOMER_CHARGE_USER_ONLY_ONE.getCode(), locale));
        }
        return result;
    }

    // 校验分管人信息
    public List<String> checkUser(CrmCustomerHandoverVo crmCustomerHandoverVo) {
        List<String> result = Lists.newArrayList();
        // 交接客户时，是否允许交接自己的客户 0 否 1 是
        // 用户对应的库容判断
        List<CrmChargeUserVo> crmChargeUserByCustomId = crmChargeUserService.getCrmChargeUserByCustomIds(crmCustomerHandoverVo.getCustomerIds());
        BaseResult<Object> customerHandOverPersonally = getHandOverPersonallyResult(crmChargeUserByCustomId);
        if (customerHandOverPersonally != null) {
            result.add(i18nConverter.convertConstant(customerHandOverPersonally.getCode(), UserLocaleContextHolder.getLocale()));
        }
        // 交接分管人属于客户分管人的数量
        result.addAll(crmStorageCapacityService.checkBatchCustomerMessage(crmCustomerHandoverVo.getCustomerIds(), crmCustomerHandoverVo.getUsers().stream().map(CrmChargeUser::getUserId).toList()));
        return result;
    }

    /**
     * 交接记录设置
     *
     * @param customerIds           交接的客户id
     * @param user                  用户信息
     * @param crmCustomerHandoverVo 交接客户信息
     */
    private void changePersonRecord(List<Long> customerIds, SecurityUserInfo user,
                                    CrmCustomerHandoverVo crmCustomerHandoverVo) {
        if (CollUtil.isEmpty(customerIds)) {
            return;
        }
        // 新增记录
        crmHandoverRecordService.insertBatch(customerIds, crmCustomerHandoverVo, user);
    }

    /**
     * 校验分管人数量
     *
     * @param crmChargeUsers 分管人数量
     * @return 分管人是否符合
     */
    public Boolean whetherTheNumberOfPersonsInChargeIsSatisfied(List<CrmChargeUser> crmChargeUsers) {
        boolean onePersonInChargeOfTheCustomerJudge = sysParamSettingService.getBooleanValue(
                SysParamKeyEnum.CRM_ONE_PERSON_CHARGE, SecurityUtil.getUser().getOrgId());
        // 只能是一个客户分管人0 否 1 是
        if (!onePersonInChargeOfTheCustomerJudge) {
            return true;
        }
        // 判断分管人数量是否超过设定的阈值
        return crmChargeUsers.size() <= NumberConstants.ONE;
    }

    /**
     * 交接客户时，是否允许交接自己的客户 0 否 1 是
     *
     * @param crmChargeUserByCustomId 原分管人
     * @return 是否允许交接自己的客户
     */
    public BaseResult<Object> getHandOverPersonallyResult(List<CrmChargeUserVo> crmChargeUserByCustomId) {
        SysParamSetting paramSetting = sysParamSettingService.getParamValueByKeyAndOrg(
                SysParamKeyEnum.CRM_HAND_OVER_PERSONALLY.getParamKey(), SecurityUtil.getUser().getOrgId());
        boolean onePersonInChargeOfTheCustomerJudge = Objects.nonNull(paramSetting)
                ? Boolean.valueOf(paramSetting.getParamValue()) : Boolean.FALSE;
        if (!onePersonInChargeOfTheCustomerJudge) {
            Set<Long> userIds = crmChargeUserByCustomId
                    .stream()
                    .map(CrmChargeUserVo::getUserId).collect(Collectors.toSet());
            if (userIds.contains(SecurityUtil.getUser().getUserId())) {
                return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_NOT_ALLOWED_OWN_CUSTOMERS);
            }
        }
        return null;
    }

    /**
     * 判断分管人是否全部正常
     *
     * @param userIds 用户集合
     * @return 用户是否全部正常
     */
    public boolean checkUser(List<Long> userIds) {
        if (CollUtil.isEmpty(userIds)) {
            return true;
        }
        // 分管人必须是未删除且启用用户，避免客户分配到禁用账号。
        List<SysUser> enabledUsers = userService.getEnableUserByUserIds(userIds);
        return Objects.equals(userIds.size(), enabledUsers.size());
    }

    /**
     * 客户交接后发送消息
     *
     * @param customerIds               客户id集合
     * @param users                     交接的分管人信息
     * @param user                      当前用户
     * @param oldCustomerChargeUserList 原分管人信息
     */
    public void handlerSendMessage(List<Long> customerIds, List<CrmChargeUser> users, SecurityUserInfo user,
                                   List<CrmChargeUserVo> oldCustomerChargeUserList) {
        // 人员分管的客户信息
        Map<Long, List<Long>> userCustomerMap = oldCustomerChargeUserList.stream()
                .collect(Collectors.groupingBy(CrmChargeUserVo::getUserId, Collectors.mapping(CrmChargeUserVo::getCustomerId, Collectors.toList())));
        // 推送交接消息
        List<CrmCustomerBase> customerBaseList = listByIds(customerIds);
        for (CrmChargeUser chargeUser : users) {
            // 当前操作人不进行消息提醒
            if (Objects.equals(chargeUser.getUserId(), user.getUserId())) {
                continue;
            }
            Long userId = chargeUser.getUserId();
            List<Long> customerIdList = userCustomerMap.getOrDefault(userId, Lists.newArrayList());
            List<CrmCustomerBase> sendMegCustomerList = customerBaseList.stream()
                    .filter(crm -> !customerIdList.contains(crm.getCustomerId()))
                    .toList();
            if (CollUtil.isEmpty(sendMegCustomerList)) {
                continue;
            }
            List<String> customerCodeList = Lists.newArrayList();
            List<MessageJumpParamVo> messageJumpParamVos = Lists.newArrayList();
            for (CrmCustomerBase crmCustomerBase : sendMegCustomerList) {
                customerCodeList.add(crmCustomerBase.getCustomerCode());
                messageJumpParamVos.add(new MessageJumpParamVo(crmCustomerBase.getCustomerId(), BizSourceBillTypeEnum.CUSTOMER.getValue(), crmCustomerBase.getCustomerCode(),
                        crmCustomerBase.getCreateBy()));
            }
            Object[] contentParams = {user.getRealName(), customerCodeList.size(), CharSequenceUtil.join(StrPool.COMMA, customerCodeList)};
            MessagePushParam pushParam = new MessagePushParam(Collections.singleton(chargeUser.getUserId()), user.getTenantId(), user.getOrgId());
            pushParam.setBodyParam(new MessageBodyParam(contentParams));
            pushParam.setMessageJumpParamVos(messageJumpParamVos);
            MessagePushUtil.asyncPushMessage(MessageKeyEnum.CRM_HANDOVER_MSG, pushParam);
        }
        // 推送分管人变更消息
        Map<Long, String> customerIdCodeMap = customerBaseList.stream()
                .collect(Collectors.toMap(CrmCustomerBase::getCustomerId, CrmCustomerBase::getCustomerCode, (key1, key2) -> key1));
        Set<Long> newChargeUserIds = users.stream().map(CrmChargeUser::getUserId).collect(Collectors.toSet());
        String newChargeUserNames = users.stream().map(CrmChargeUser::getUserName).collect(Collectors.joining("、"));
        Map<Long, List<CrmChargeUserVo>> customerIdChargeUserMap = oldCustomerChargeUserList.stream()
                .collect(Collectors.groupingBy(CrmChargeUserVo::getCustomerId));
        for (Long customerId : customerIds) {
            // 原分管人
            if (!customerIdChargeUserMap.containsKey(customerId)) {
                continue;
            }
            List<CrmChargeUserVo> oldChargeUsers = customerIdChargeUserMap.get(customerId);
            // 当前操作人不进行消息提醒, 且新分管人不在原分管人中
            Set<Long> sendMsgOldChargeUserIds = oldChargeUsers.stream()
                    .filter(crm -> !crm.getUserId().equals(user.getUserId()) && !newChargeUserIds.contains(crm.getUserId()))
                    .map(CrmChargeUserVo::getUserId).collect(Collectors.toSet());
            if (CollUtil.isEmpty(sendMsgOldChargeUserIds)) {
                continue;
            }
            // 发送消息
            Object[] contentParams = {user.getRealName(), newChargeUserNames, customerIdCodeMap.get(customerId)};
            MessagePushParam pushParam = new MessagePushParam(sendMsgOldChargeUserIds);
            pushParam.setBodyParam(new MessageBodyParam(contentParams));
            MessagePushUtil.syncPushMessage(MessageKeyEnum.CRM_CHARGE_CHANGE_MSG, pushParam);
        }
    }

    public boolean checkCustomerCount(List<Long> customerIds) {
        CrmCustomerBaseDynamicDataPageSelVo pageSelVo = new CrmCustomerBaseDynamicDataPageSelVo();
        setPageParam(pageSelVo);
        pageSelVo.setCustomerIds(customerIds);
        Long customerCount = baseMapper.selectCustomerCount(pageSelVo);
        return Objects.isNull(customerCount) || customerCount != customerIds.size();
    }

    public boolean checkCustomerCount(List<Long> customerIds, List<Long> userIdList) {
        CrmCustomerBaseDynamicDataPageSelVo pageSelVo = new CrmCustomerBaseDynamicDataPageSelVo();
        setPageParam(pageSelVo);
        pageSelVo.setCustomerIds(customerIds);
        pageSelVo.setUserIds(userIdList);
        Long customerCount = baseMapper.selectCustomerIgnoreUserCount(pageSelVo);
        return Objects.isNull(customerCount) || customerCount != customerIds.size();
    }

    /**
     * 设置查询数据范围信息
     *
     * @param crmCustomerBasePageSel 查询条件数据封装
     */
    public void setPageParam(CrmCustomerBasePageSelVo crmCustomerBasePageSel) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 高级搜索周期筛选 rangeType 换算（私海/监管/收藏的列表、漏斗、计数均共用本入口，幂等仅首次生效）
        CustomerFilterRangeTypeEnum.resolvePeriod(crmCustomerBasePageSel.getContactTimeFilter());
        CustomerFilterRangeTypeEnum.resolvePeriod(crmCustomerBasePageSel.getScheduleDateFilter());
        CustomerFilterRangeTypeEnum.resolvePeriod(crmCustomerBasePageSel.getGuidanceFilter());
        // 设置高级搜索值
        setAdvancedValue(crmCustomerBasePageSel);
        // 当前客户操作人
        crmCustomerBasePageSel.setCurrentUserId(user.getUserId());
        crmCustomerBasePageSel.setRecycleType(RecycleTypeEnum.NORMAL.getType());
        crmCustomerBasePageSel.setOrgId(user.getOrgId());
        crmCustomerBasePageSel.setTenantId(user.getTenantId());
        // range = 4 显示监管客户
        if (Objects.isNull(crmCustomerBasePageSel.getRange()) || crmCustomerBasePageSel.getRange() != 4) {
            crmCustomerBasePageSel.setCustomerStatus(CustomerStatusEnum.NORMAL.getValue());
        }
        // 判断是否释放公海
        Boolean releaseHighSea = sysParamSettingService
                .getBooleanValue(SysParamKeyEnum.CRM_OPEN_POOL_SWITCH, user.getOrgId());
        crmCustomerBasePageSel.setReleaseHighSea(releaseHighSea);
        // 时间处理
        if (Objects.nonNull(crmCustomerBasePageSel.getContactTimeEnd())) {
            crmCustomerBasePageSel.setContactTimeEnd(DateUtils.addDays(crmCustomerBasePageSel.getContactTimeEnd(), NumberConstants.INTEGER_ONE));
        }
        if (Objects.nonNull(crmCustomerBasePageSel.getEndDate())) {
            crmCustomerBasePageSel.setEndDate(DateUtils.addDays(crmCustomerBasePageSel.getEndDate(), NumberConstants.INTEGER_ONE));
        }
        // 根据参数设置新增客户数据展示范围
        setNewCustomerShowScope(crmCustomerBasePageSel);
        // 设置语言版本
        crmCustomerBasePageSel.setLang(UserLocaleContextHolder.getLocale().getLanguage());
    }

    /**
     * 高级搜索默认值设置
     *
     * @param crmCustomerBasePageSel 高级搜索条件
     */
    private void setAdvancedValue(CrmCustomerBasePageSelVo crmCustomerBasePageSel) {
        List<CrmPageAdvancedConditionVo> advancedList = crmCustomerBasePageSel.getAdvancedList();
        if (CollUtil.isEmpty(advancedList)) {
            return;
        }
        CrmAdvancedConditionUtil.normalizeKeywordValues(advancedList);
        List<CrmPageAdvancedConditionVo> advancedDetail = Lists.newArrayList();
        List<CrmPageAdvancedConditionVo> advancedBase = Lists.newArrayList();
        for (CrmPageAdvancedConditionVo crmPageAdvancedConditionVo : advancedList) {
            Integer key = crmPageAdvancedConditionVo.getKey();
            // 条件：0-包含，1-不包含，2-介于，3-小于，4-大于，5-小于等于，6-大于等于
            List<Object> value = crmPageAdvancedConditionVo.getValue();
            if (CollUtil.isEmpty(value)) {
                continue;
            }
            // 字段：0-客户编码，1-成交状态，2-跟进状态，3-客户来源，4-客户等级，5-客户类型，6-业务类型，7-分管人，
            // 8-地理区域，9-国家，10-城市，11-创建人，12-关注产品，13-关注行业，14-联系时间
            switch (key) {
                case 0, 1, 2, 3, 4, 5, 6, 11 -> advancedBase.add(crmPageAdvancedConditionVo);
                case 7 -> crmCustomerBasePageSel.setAdvancedChargeUser(crmPageAdvancedConditionVo);
                case 8, 9, 10, 12 -> advancedDetail.add(crmPageAdvancedConditionVo);
                case 13 -> crmCustomerBasePageSel.setAdvancedIndustry(crmPageAdvancedConditionVo);
                case 14 -> advancedBase.add(crmPageAdvancedConditionVo);
                default -> log.error("高级搜索字段异常：{}", crmPageAdvancedConditionVo);
            }
        }
        crmCustomerBasePageSel.setAdvancedDetail(advancedDetail);
        crmCustomerBasePageSel.setAdvancedBase(advancedBase);
    }


    /**
     * 根据系统参数设置新增客户展示范围
     *
     * @param pageSelVo 分页查询条件
     */
    private void setNewCustomerShowScope(CrmCustomerBasePageSelVo pageSelVo) {
        if (Objects.nonNull(pageSelVo.getRange()) && 3 == pageSelVo.getRange()) {
            SysParamSetting paramSettingValue = sysParamSettingService.getParamSettingValue(SysParamKeyEnum.CRM_NEW_SHOW_SCOPE.getParamKey());
            String paramValue = paramSettingValue.getParamValue();
            if (StringUtils.isNotBlank(paramValue)) {
                int days = NumberUtil.parseInt(paramValue);
                Date date = DateUtil.offsetDay(DateUtil.beginOfDay(new Date()), -days);
                pageSelVo.setNewCustomerDate(date);
            }
        }
    }

    /**
     * 获取客户 map
     *
     * @param customerIds 客户id
     * @return 客户基础信息返回信息
     */
    public Map<Long, CrmCustomerListVo> getBaseInfoMap(List<Long> customerIds, SecurityUserInfo user) {
        Map<Long, CrmCustomerListVo> customerMap = new HashMap<>();
        if (CollUtil.isNotEmpty(customerIds)) {
            List<CrmCustomerBase> databaseCustomerInfos = getCustomerBaseList(customerIds, user.getOrgId());
            // 获取分管人
            Map<Long, List<CrmChargeUserVo>> crmChargeUserMap = getCrmChargeUser(customerIds);
            customerMap = databaseCustomerInfos.stream().map(d -> {
                CrmCustomerListVo crmCustomerListVo = new CrmCustomerListVo();
                BeanUtil.copyProperties(d, crmCustomerListVo);
                if (crmChargeUserMap.containsKey(d.getCustomerId())) {
                    crmCustomerListVo.setChargeUsers(crmChargeUserMap.get(d.getCustomerId()));
                }
                return crmCustomerListVo;
            }).collect(Collectors.toMap(CrmCustomerBase::getCustomerId, p -> p));
        }
        return customerMap;
    }

    /**
     * 获取分管人信息
     *
     * @param customerIds 客户id
     * @return {@link Map }<{@link Long }, {@link List }<{@link CrmChargeUserVo }>>
     */
    public Map<Long, List<CrmChargeUserVo>> getCrmChargeUser(List<Long> customerIds) {
        List<CrmChargeUserVo> chargeUserByCustomIds = crmChargeUserService.getCrmChargeUserByCustomIds(customerIds);
        Map<Long, List<CrmChargeUserVo>> crmChargeUserCustomIdMap = new HashMap<>();
        if (CollUtil.isNotEmpty(chargeUserByCustomIds)) {
            crmChargeUserCustomIdMap = chargeUserByCustomIds.stream().collect(Collectors.groupingBy(CrmChargeUserVo::getCustomerId));
        }
        return crmChargeUserCustomIdMap;
    }

    public Long getNormalCustomerCount(Long customerId, Long orgId) {
        return baseMapper.selectCount(new LambdaQueryWrapper<CrmCustomerBase>()
                .eq(CrmCustomerBase::getCustomerId, customerId)
                .eq(CrmCustomerBase::getOrgId, orgId)
                .eq(CrmCustomerBase::getRecycleType, RecycleTypeEnum.NORMAL.getType()));
    }

    public List<CrmCustomerBase> getCustomerBaseList(List<Long> customerIds, Long orgId) {
        return baseMapper.selectList(new LambdaQueryWrapper<CrmCustomerBase>()
                .in(CrmCustomerBase::getCustomerId, customerIds)
                .eq(CrmCustomerBase::getOrgId, orgId)
                .eq(CrmCustomerBase::getRecycleType, RecycleTypeEnum.NORMAL.getType())
                .select(CrmCustomerBase::getCustomerId, CrmCustomerBase::getCustomerName,
                        CrmCustomerBase::getCustomerCode, CrmCustomerBase::getCustomerStatus, CrmCustomerBase::getRecycleType));
    }

    @CrmWriteEs(operateType = CrmOperateEsTypeEnum.EDIT, fieldName = "customerIds", fieldType = List.class)
    @Transactional(rollbackFor = Exception.class)
    @SysBatchEdit(cla = CrmEditDataVo.class, operateType = OperateTypeEnum.EDIT,
            tablePreFix = TablePreFixEnum.CRM, keyPreFix = RedisCachePreFixEnum.CRM,
            beanClass = CrmCustomerCacheService.class, method = "getEditData")
    public void customerPrivateHandover(List<Long> customerIds, CrmCustomerHandoverVo crmCustomerHandoverVo, Date start) {
        log.info("异步批量交接私海客户信息开始:{}", start);
        for (int i = 0; i < customerIds.size(); i += NumberConstants.ONE_THOUSAND) {
            int endIndex = Math.min(i + NumberConstants.ONE_THOUSAND, customerIds.size());
            List<Long> batchCustomerIds = customerIds.subList(i, endIndex);
            crmCustomerHandoverVo.setCustomerIds(batchCustomerIds);
            changeCommonPersonCharge(batchCustomerIds, crmCustomerHandoverVo);
        }
    }

    @CrmWriteEs(operateType = CrmOperateEsTypeEnum.EDIT, fieldName = "customerIds", fieldType = List.class)
    @Transactional(rollbackFor = Exception.class)
    @SysBatchEdit(cla = CrmEditDataVo.class, operateType = OperateTypeEnum.EDIT,
            tablePreFix = TablePreFixEnum.CRM, keyPreFix = RedisCachePreFixEnum.CRM,
            beanClass = CrmCustomerCacheService.class, method = "getEditData")
    public void customerOpenHandover(List<Long> customerIds, CrmOpenPoolAllotReqVo crmOpenPoolAllotReqVo, Date start, CrmOpenPoolService crmOpenPoolService) {
        log.info("异步批量分配公海客户信息开始:{}", start);
        for (int i = 0; i < customerIds.size(); i += NumberConstants.ONE_THOUSAND) {
            int endIndex = Math.min(i + NumberConstants.ONE_THOUSAND, customerIds.size());
            List<Long> batchCustomerIds = customerIds.subList(i, endIndex);
            crmOpenPoolAllotReqVo.setIds(batchCustomerIds);
            crmOpenPoolService.batchCommonAllotCustomer(crmOpenPoolAllotReqVo);
        }
    }


    /**
     * 处理重复邮箱联系人数据
     *
     * @return {@link BaseResult }<{@link Object }>
     */
    public BaseResult<Object> dealCrmRepeatEmail() {
        // 1. 处理重复邮箱联系人数据
        log.info("--------------------------处理重复邮箱联系人数据开始--------------------------");
        List<SysContact> duplicationSysContact = getDuplicationMailData();
        if (CollUtil.isNotEmpty(duplicationSysContact)) {
            List<List<SysContact>> partition = ListUtil.partition(duplicationSysContact, NumberConstants.ONE_THOUSAND);
            for (List<SysContact> partContacts : partition) {
                sysContactService.updateBatchContacts(partContacts);
            }
        }
        log.info("--------------------------处理重复邮箱联系人数据结束--------------------------");
        return BaseResult.ofSuccess();
    }

    /**
     * 处理单个客户与全量邮件的历史数据
     *
     * @param customerId 客户id
     * @return {@link BaseResult }<{@link Object }>
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> allDealSingCustomerHistoryMail(Long customerId) {
        List<Long> customerIds = Lists.newArrayList(customerId);
        List<CrmCustomerBase> crmCustomerBases = baseMapper.selectCustomerByCustomerIds(customerIds);
        if (CollUtil.isEmpty(crmCustomerBases)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_NOT_EXIST);
        }
        Long orgId = crmCustomerBases.get(0).getOrgId();
        Long tenantId = crmCustomerBases.get(0).getTenantId();
        Date endTime = new Date();
        // 查询客户的所有未删除、有邮箱的联系人
        List<SysContact> sysContacts = sysContactService.getExistMailContactByModuleIds(customerIds, orgId, tenantId);
        if (CollUtil.isNotEmpty(sysContacts)) {
            Map<Long, List<SysContact>> contactsMap = sysContacts.stream().collect(Collectors.groupingBy(SysContact::getModuleId));
            for (Map.Entry<Long, List<SysContact>> entry : contactsMap.entrySet()) {
                processCustomerMailBinding(entry.getKey(), entry.getValue(), orgId, tenantId, null, endTime, CrmConstant.DEFAULT_CRM_MAIL_TABLE_NAME);
            }
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 全量处理客户与邮件的历史数据
     *
     * @param reqVo 客户id
     * @return {@link BaseResult }<{@link Object }>
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> allDealHistoryMailData(CrmHistoryMailDataReqVo reqVo) {
        Long reqOrgId = reqVo.getOrgId();
        Long reqTenantId = reqVo.getTenantId();
        Date endTime = reqVo.getEndTime();
        if (Objects.isNull(endTime)) {
            return BaseResult.ofFail(CustomerErrorCode.THE_END_TIME_CANNOT_BE_EMPTY);
        }
        if (Objects.isNull(reqOrgId) && Objects.isNull(reqTenantId)) {
            threadPoolTaskExecutor.execute(() -> {
                log.info("--------------------------异步处理邮箱与客户关系开始--------------------------");
                Map<Long, Long> allOrganizationMap = sysOrganizationService.getAllOrganizationMap();
                for (Map.Entry<Long, Long> orgEntry : allOrganizationMap.entrySet()) {
                    Long orgId = orgEntry.getKey();
                    Long tenantId = orgEntry.getValue();
                    reqVo.setOrgId(orgId);
                    reqVo.setTenantId(tenantId);
                    doAllDealHistoryMailData(reqVo);
                }
                log.info("--------------------------异步处理邮箱与客户关系结束--------------------------");
            });
        } else if (Objects.nonNull(reqOrgId) && Objects.nonNull(reqTenantId)) {
            List<SysOrganization> organizationByTenantId = sysOrganizationService.getAllOrganizationByTenantId(reqTenantId);
            boolean isNotExistOrg = organizationByTenantId.stream().noneMatch(organization -> Objects.equals(organization.getOrgId(), reqOrgId));
            if (isNotExistOrg) {
                return BaseResult.ofFail(CustomerErrorCode.ORGANIZATION_DOES_NOT_MATCH_THE_TENANT);
            }
            threadPoolTaskExecutor.execute(() -> doAllDealHistoryMailData(reqVo));
        } else {
            return BaseResult.ofFail(CustomerErrorCode.NEITHER_THE_ORGANIZATION_NOR_THE_TENANT_CAN_BE_EMPTY);
        }
        return BaseResult.ofSuccess();
    }

    private void doAllDealHistoryMailData(CrmHistoryMailDataReqVo reqVo) {
        Long orgId = reqVo.getOrgId();
        Long tenantId = reqVo.getTenantId();
        Date startTime = reqVo.getStartTime();
        Date endTime = reqVo.getEndTime();
        String tableName = reqVo.getTableName();
        if (Objects.isNull(tableName)) {
            tableName = CrmConstant.DEFAULT_CRM_MAIL_TABLE_NAME;
        }
        log.info("--------------------------处理组织[{}]邮箱与客户关系开始--------------------------", orgId);
        // 分页查询该组织下的所有客户
        long pageSize = 1000L;
        Long total = baseMapper.selectCountByOrgId(orgId, tenantId);
        log.info("--------------------------该组织下的客户总数为:{} --------------------------", total);
        long processedCount = 0;
        long pageNum = total % pageSize == 0 ? (total / pageSize) : (total / pageSize + 1);
        for (int i = 0; i < pageNum; i++) {
            List<Long> customerIds = baseMapper.selectCustomerIdByOrgId(i * pageSize, pageSize, orgId, tenantId);
            if (CollUtil.isEmpty(customerIds)) {
                continue;
            }
            processedCount += customerIds.size();
            // 查询客户的所有未删除、有邮箱的联系人
            List<SysContact> sysContacts = sysContactService.getExistMailContactByModuleIds(customerIds, orgId, tenantId);
            if (CollUtil.isNotEmpty(sysContacts)) {
                Map<Long, List<SysContact>> contactsMap = sysContacts.stream().collect(Collectors.groupingBy(SysContact::getModuleId));
                for (Map.Entry<Long, List<SysContact>> entry : contactsMap.entrySet()) {
                    log.info("--------------------------处理客户[{}]，联系人[{}]开始--------------------------", entry.getKey(), entry.getValue());
                    processCustomerMailBinding(entry.getKey(), entry.getValue(), orgId, tenantId, startTime, endTime, tableName);
                    log.info("--------------------------处理客户[{}]，联系人[{}]结束--------------------------", entry.getKey(), entry.getValue());
                }
            }
            log.info("--------------------------已处理客户数量：{}--------------------------", processedCount);
        }
        log.info("--------------------------处理组织[{}]邮箱与客户关系结束--------------------------", orgId);
    }

    /**
     * 增量处理客户与邮件的历史数据
     *
     * @param reqVo 处理数据请求Vo
     * @return {@link BaseResult }<{@link Object }>
     */
    public BaseResult<Object> incDealHistoryMailData(CrmHistoryMailDataReqVo reqVo) {
        Long reqOrgId = reqVo.getOrgId();
        Long reqTenantId = reqVo.getTenantId();
        Date startTime = reqVo.getStartTime();
        if (Objects.isNull(startTime)) {
            return BaseResult.ofFail(CustomerErrorCode.START_TIME_CANNOT_BE_EMPTY);
        }
        Date endTime = reqVo.getEndTime();
        if (Objects.isNull(endTime)) {
            return BaseResult.ofFail(CustomerErrorCode.THE_END_TIME_CANNOT_BE_EMPTY);
        }
        if (Objects.isNull(reqOrgId) && Objects.isNull(reqTenantId)) {
            threadPoolTaskExecutor.execute(() -> {
                log.info("--------------------------异步处理邮箱与客户关系开始--------------------------");
                Map<Long, Long> allOrganizationMap = sysOrganizationService.getAllOrganizationMap();
                for (Map.Entry<Long, Long> orgEntry : allOrganizationMap.entrySet()) {
                    Long orgId = orgEntry.getKey();
                    Long tenantId = orgEntry.getValue();
                    reqVo.setOrgId(orgId);
                    reqVo.setTenantId(tenantId);
                    doIncDealHistoryMailData(reqVo);
                }
                log.info("--------------------------异步处理邮箱与客户关系结束--------------------------");
            });
        } else if (Objects.nonNull(reqOrgId) && Objects.nonNull(reqTenantId)) {
            List<SysOrganization> organizationByTenantId = sysOrganizationService.getAllOrganizationByTenantId(reqTenantId);
            boolean isNotExistOrg = organizationByTenantId.stream().noneMatch(organization -> Objects.equals(organization.getOrgId(), reqOrgId));
            if (isNotExistOrg) {
                return BaseResult.ofFail(CustomerErrorCode.ORGANIZATION_DOES_NOT_MATCH_THE_TENANT);
            }
            threadPoolTaskExecutor.execute(() -> doIncDealHistoryMailData(reqVo));
        } else {
            return BaseResult.ofFail(CustomerErrorCode.NEITHER_THE_ORGANIZATION_NOR_THE_TENANT_CAN_BE_EMPTY);
        }
        return BaseResult.ofSuccess();
    }

    private void doIncDealHistoryMailData(CrmHistoryMailDataReqVo reqVo) {
        Long orgId = reqVo.getOrgId();
        Long tenantId = reqVo.getTenantId();
        Date startTime = reqVo.getStartTime();
        Date endTime = reqVo.getEndTime();
        String tableName = reqVo.getTableName();
        if (Objects.isNull(tableName)) {
            tableName = CrmConstant.DEFAULT_CRM_MAIL_TABLE_NAME;
        }
        log.info("--------------------------处理组织[{}]邮箱与客户关系开始--------------------------", orgId);
        // 分页查询该组织下的所有客户
        long pageSize = 1000L;
        Long total = baseMapper.selectCountByOrgId(orgId, tenantId);
        log.info("--------------------------该组织下的客户总数为:{} --------------------------", total);
        long processedCount = 0;
        long pageNum = total % pageSize == 0 ? (total / pageSize) : (total / pageSize + 1);
        for (int i = 0; i < pageNum; i++) {
            List<Long> customerIds = baseMapper.selectCustomerIdByOrgId(i * pageSize, pageSize, orgId, tenantId);
            if (CollUtil.isEmpty(customerIds)) {
                continue;
            }
            processedCount += customerIds.size();
            // 查询客户的所有未删除、有邮箱的联系人
            List<SysContact> sysContacts = sysContactService.getExistMailContactByModuleIds(customerIds, orgId, tenantId);
            if (CollUtil.isEmpty(sysContacts)) {
                // 如果没有 有邮箱的联系人直接删除掉关联关系
                crmMailRelationService.deleteByCustomerIds(customerIds);
            } else {
                Map<Long, List<SysContact>> contactsMap = sysContacts.stream().collect(Collectors.groupingBy(SysContact::getModuleId));
                // 查询原来的邮件关系
                List<CrmMailRelation> oldMailRelations = crmMailRelationService.getListByCustomerIds(customerIds, orgId, tenantId);
                Map<Long, List<CrmMailRelation>> oldMailRelationMap = oldMailRelations.stream().collect(Collectors.groupingBy(CrmMailRelation::getCustomerId));
                Set<Long> oldCustomerIds = oldMailRelationMap.keySet();
                // 处理需要新增的客户
                List<Long> insertCustomerIds = CollUtil.subtractToList(customerIds, oldCustomerIds);
                if (CollUtil.isNotEmpty(insertCustomerIds)) {
                    Set<Long> insertDistinctCustomerIds = new HashSet<>(insertCustomerIds);
                    for (Long insertDistinctCustomerId : insertDistinctCustomerIds) {
                        if (contactsMap.containsKey(insertDistinctCustomerId)) {
                            processCustomerMailBinding(insertDistinctCustomerId, contactsMap.get(insertDistinctCustomerId),
                                    orgId, tenantId, null, endTime, tableName);
                        }
                    }
                }
                // 处理需要删除的客户
                List<Long> deleteCustomerIds = CollUtil.subtractToList(oldCustomerIds, customerIds);
                if (CollUtil.isNotEmpty(deleteCustomerIds)) {
                    crmMailRelationService.deleteByCustomerIds(deleteCustomerIds);
                }
                // 处理与原来相同的客户
                Set<Long> sameCustomerIds = CollUtil.intersectionDistinct(oldCustomerIds, customerIds);
                if (CollUtil.isNotEmpty(sameCustomerIds)) {
                    for (Long sameCustomerId : sameCustomerIds) {
                        List<CrmMailRelation> sameOldMailRelations = oldMailRelationMap.get(sameCustomerId);
                        Set<String> oldMailAddress = sameOldMailRelations.stream().map(CrmMailRelation::getMail).collect(Collectors.toSet());
                        List<SysContact> contacts = contactsMap.get(sameCustomerId);
                        Map<String, SysContact> contactMap = getContactMails(contacts);
                        Set<String> contactMails = contactMap.keySet();
                        // 处理需要增加的邮箱地址
                        List<String> insertMail = CollUtil.subtractToList(contactMails, oldMailAddress);
                        if (CollUtil.isNotEmpty(insertMail)) {
                            for (String email : insertMail) {
                                SysContact contact = contactMap.get(email);
                                processEmailBinding(email, sameCustomerId, contact.getCreateTime(), orgId, tenantId, startTime, endTime, tableName);
                            }
                        }
                        // 处理需要删除的邮箱地址
                        List<String> deleteMail = CollUtil.subtractToList(oldMailAddress, contactMails);
                        if (CollUtil.isNotEmpty(deleteMail)) {
                            crmMailRelationService.deleteCrmMailRelation(sameCustomerId, deleteMail);
                        }
                        // 处理相同邮箱地址
                        Set<String> sameMail = CollUtil.intersectionDistinct(contactMails, oldMailAddress);
                        if (CollUtil.isNotEmpty(sameMail)) {
                            for (String sameEmail : sameMail) {
                                processEmailBinding(sameEmail, sameCustomerId, null, orgId, tenantId, startTime, endTime, tableName);
                            }
                        }
                    }
                }
            }
            log.info("--------------------------已处理客户数量：{}--------------------------", processedCount);
        }
        log.info("--------------------------处理组织[{}]邮箱与客户关系结束--------------------------", orgId);
    }

    /**
     * 获取重复邮箱联系人数据
     *
     * @return {@link List }<{@link SysContact }>
     */
    public List<SysContact> getDuplicationMailData() {
        List<SysContact> contacts = sysContactService.getBaseMapper().getDuplicationContact(null);
        if (CollUtil.isEmpty(contacts)) {
            return Collections.emptyList();
        }
        Map<Long, List<SysContact>> contactMap = contacts.stream().collect(Collectors.groupingBy(SysContact::getModuleId,
                Collectors.collectingAndThen(
                        Collectors.toList(),
                        list -> {
                            list.sort(Comparator.comparing(SysContact::getContactStatus)
                                    .thenComparing(SysContact::getCreateTime)
                                    .thenComparing(SysContact::getIsDefault)
                                    .thenComparing(SysContact::getContactId));
                            return list;
                        }
                )));
        List<SysContact> contactsToUpdate = new ArrayList<>();
        for (Map.Entry<Long, List<SysContact>> entry : contactMap.entrySet()) {
            // 记录已出现的邮箱
            Set<String> seenEmails = new HashSet<>();
            List<SysContact> customerContacts = entry.getValue();
            for (SysContact contact : customerContacts) {
                boolean modified = false;
                // 处理常用邮箱
                if (StringUtils.isNotBlank(contact.getCommonMail())) {
                    String commonMail = contact.getCommonMail().trim();
                    if (seenEmails.contains(commonMail)) {
                        // 重复邮箱，清空常用邮箱及其域名
                        contact.setCommonMail(null);
                        contact.setCommonMailDomain(null);
                        String remarks = contact.getRemarks() + ",已删除重复的联系邮箱[" + commonMail + "]";
                        remarks = remarks.length() > 255 ? remarks.substring(0, 255) : remarks;
                        contact.setRemarks(remarks);
                        modified = true;
                    } else {
                        // 首次出现，保留并记录
                        seenEmails.add(commonMail);
                    }
                }
                // 处理备用邮箱
                if (StringUtils.isNotBlank(contact.getAlternativeMail())) {
                    String altMail = contact.getAlternativeMail().trim();
                    if (seenEmails.contains(altMail)) {
                        // 重复邮箱，清空备用邮箱及其域名
                        contact.setAlternativeMail(null);
                        contact.setAlternativeMailDomain(null);
                        String remarks = contact.getRemarks() + ",已删除重复的备用邮箱[" + altMail + "]";
                        remarks = remarks.length() > 255 ? remarks.substring(0, 255) : remarks;
                        contact.setRemarks(remarks);
                        modified = true;
                    } else {
                        // 首次出现，保留并记录
                        seenEmails.add(altMail);
                    }
                }
                // 如果有修改，添加到更新列表
                if (modified) {
                    contactsToUpdate.add(contact);
                }
            }
        }
        return contactsToUpdate;
    }

    /**
     * 处理单个客户的邮件绑定
     */
    public void processCustomerMailBinding(Long customerId, List<SysContact> sysContacts, Long orgId, Long tenantId,
                                           Date startTime, Date endTime, String tableName) {
        processCustomerMailBinding(customerId, sysContacts, orgId, tenantId, startTime, endTime, tableName, null);
    }

    /**
     * 处理单个客户的邮件绑定（支持同步邮件任务的统计与幂等差集）
     *
     * @param stat 同步邮件统计上下文；为空时保持原有重算口径（不按开关过滤）
     */
    public void processCustomerMailBinding(Long customerId, List<SysContact> sysContacts, Long orgId, Long tenantId,
                                           Date startTime, Date endTime, String tableName, MailSyncStat stat) {
        if (CollUtil.isEmpty(sysContacts)) {
            log.info("客户[{}]无联系人，无需处理！", customerId);
            return;
        }
        for (SysContact contact : sysContacts) {
            if (Objects.isNull(stat)) {
                // 处理常用邮箱
                processEmailBinding(contact.getCommonMail(), customerId, contact.getCreateTime(), orgId, tenantId, startTime, endTime, tableName);
                // 处理备用邮箱
                processEmailBinding(contact.getAlternativeMail(), customerId, contact.getCreateTime(), orgId, tenantId, startTime, endTime, tableName);
                continue;
            }
            // 同步邮件：只处理启用联系人中开启自动归并的邮箱，与实时归档口径保持一致
            if (!Objects.equals(EnableDisableEnum.ENABLE.getValue(), contact.getContactStatus())) {
                continue;
            }
            if (Boolean.TRUE.equals(contact.getEnableCommonMerge())) {
                processEmailBinding(contact.getCommonMail(), customerId, contact.getCreateTime(), orgId, tenantId, startTime, endTime, tableName, stat);
            }
            if (Boolean.TRUE.equals(contact.getEnableAlternativeMerge())) {
                processEmailBinding(contact.getAlternativeMail(), customerId, contact.getCreateTime(), orgId, tenantId, startTime, endTime, tableName, stat);
            }
        }
    }

    /**
     * 处理单个邮箱的绑定逻辑
     *
     * @param mail       要绑定的邮箱
     * @param startTime  邮箱创建时间
     * @param customerId 客户ID
     * @param orgId      组织ID
     * @param tenantId   租户ID
     */
    public void processEmailBinding(String mail, Long customerId, Date createTime, Long orgId, Long tenantId, Date startTime,
                                    Date endTime, String tableName) {
        processEmailBinding(mail, customerId, createTime, orgId, tenantId, startTime, endTime, tableName, null);
    }

    /**
     * 处理单个邮箱的绑定逻辑（支持同步邮件任务的统计与幂等差集）
     *
     * @param stat 同步邮件统计上下文；为空时保持原有重算口径
     */
    public void processEmailBinding(String mail, Long customerId, Date createTime, Long orgId, Long tenantId, Date startTime,
                                    Date endTime, String tableName, MailSyncStat stat) {
        if (StrUtil.isEmpty(mail)) {
            return;
        }
        CrmMailPageReqVo reqVo = new CrmMailPageReqVo();
        reqVo.setStartTime(startTime);
        Long firstModuleId = sysContactService.getFirstModuleIdByEmail(mail, orgId, tenantId);
        // 非首次出现需按创建时间过滤
        if (Objects.nonNull(firstModuleId) && !customerId.equals(firstModuleId) && Objects.nonNull(createTime)) {
            reqVo.setStartTime(createTime);
            log.info("客户[{}]非首次出现该邮箱[{}]，按创建时间：[{}]作为开始时间过滤！", customerId, mail, createTime);
        } else {
            log.info("客户[{}]首次出现该邮箱[{}]，按开始时间：[{}]作为开始时间过滤！", firstModuleId, mail, startTime);
        }
        reqVo.setEndTime(endTime);
        reqVo.setMail(mail);
        reqVo.setPageNum(1);
        reqVo.setPageSize(CrmConstant.MAIL_SYNC_MAIL_PAGE_SIZE);
        reqVo.setOrgId(orgId);
        // 分页处理所有邮件
        while (true) {
            Page<CrmMailPageRespVo> mailPage = crmMailRelationService.historyMailPage(reqVo);
            if (mailPage.getTotal() == 0 || CollUtil.isEmpty(mailPage.getRecords())) {
                log.info("客户[{}]无该邮箱[{}]的邮件，无需处理！", customerId, mail);
                break;
            }
            buildAndSaveCrmMailRelation(mailPage.getRecords(), mail, customerId, orgId, tenantId, tableName, stat);
            // 处理下一页
            if ((long) reqVo.getPageNum() * reqVo.getPageSize() >= mailPage.getTotal()) {
                break;
            }
            reqVo.setPageNum(reqVo.getPageNum() + 1);
        }
    }

    public void buildAndSaveCrmMailRelation(List<CrmMailPageRespVo> records, String mail, Long customerId, Long orgId,
                                            Long tenantId, String tableName) {
        buildAndSaveCrmMailRelation(records, mail, customerId, orgId, tenantId, tableName, null);
    }

    /**
     * 构建并保存邮件客户关联关系（支持同步邮件任务的统计与幂等差集）
     *
     * <p>同步邮件场景先按客户已存在的 mailId 做应用层差集，命中差集的记录直接计入跳过；
     * 剩余记录依赖 uk_customer_mail 唯一索引兜底，批量插入返回的影响行数即为真实新增数。</p>
     *
     * @param stat 同步邮件统计上下文；为空时保持原有重算口径
     */
    public void buildAndSaveCrmMailRelation(List<CrmMailPageRespVo> records, String mail, Long customerId, Long orgId,
                                            Long tenantId, String tableName, MailSyncStat stat) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        if (Objects.isNull(stat)) {
            String mailStr = records.stream().map(r -> String.valueOf(r.getMailId())).collect(Collectors.joining(","));
            log.info("客户[{}]处理[{}]的邮箱绑定，邮件id数据：{}", customerId, mail, mailStr);
            List<CrmMailRelation> crmMailRelations = new ArrayList<>();
            for (CrmMailPageRespVo record : records) {
                crmMailRelations.add(buildCrmMailRelation(record, mail, customerId, orgId, tenantId));
            }
            crmMailRelationService.batchSaveCrmMailRelationByTable(crmMailRelations, tableName);
            return;
        }
        List<CrmMailRelation> crmMailRelations = new ArrayList<>();
        List<String> batchMailKeys = new ArrayList<>();
        for (CrmMailPageRespVo record : records) {
            // 去重键是「邮件id|收件邮箱」：同一封邮件发给多个联系邮箱时 mailId 相同、mail 不同，必须都保留
            String mailKey = MailSyncStat.mailKey(record.getMailId(), mail);
            if (stat.getExistMailKeys().contains(mailKey)) {
                stat.addSkipped(1);
                continue;
            }
            crmMailRelations.add(buildCrmMailRelation(record, mail, customerId, orgId, tenantId));
            batchMailKeys.add(mailKey);
        }
        if (CollUtil.isEmpty(crmMailRelations)) {
            return;
        }
        try {
            crmMailRelationService.batchSaveCrmMailRelationByTable(crmMailRelations, tableName);
            // 应用层差集已排除该客户已有及本任务已写入的「邮件id|邮箱」组合，本批记录均为新增；
            // 唯一索引只兜底并发写入，且驱动默认返回匹配行数（非受影响行数），不能用于判断新增量
            stat.addInserted(crmMailRelations.size());
            stat.addExistMailKeys(batchMailKeys);
        } catch (Exception e) {
            log.error("客户[{}]邮箱[{}]保存邮件关联失败，本批{}条", customerId, mail, crmMailRelations.size(), e);
            stat.addFailed(crmMailRelations.size());
        }
    }

    private CrmMailRelation buildCrmMailRelation(CrmMailPageRespVo record, String mail, Long customerId, Long orgId,
                                                 Long tenantId) {
        CrmMailRelation crmMailRelation = new CrmMailRelation();
        crmMailRelation.setId(IdWorker.getId());
        crmMailRelation.setMailId(record.getMailId());
        crmMailRelation.setCustomerId(customerId);
        crmMailRelation.setType(record.getType());
        crmMailRelation.setMail(mail);
        crmMailRelation.setOrgId(orgId);
        crmMailRelation.setTenantId(tenantId);
        return crmMailRelation;
    }

    public Map<String, SysContact> getContactMails(List<SysContact> sysContacts) {
        Map<String, SysContact> emailMap = new HashMap<>();
        for (SysContact sysContact : sysContacts) {
            if (StrUtil.isNotEmpty(sysContact.getCommonMail())) {
                emailMap.put(sysContact.getCommonMail(), sysContact);
            }
            if (StrUtil.isNotEmpty(sysContact.getAlternativeMail())) {
                emailMap.put(sysContact.getAlternativeMail(), sysContact);
            }
        }
        return emailMap;
    }

    public void handleRecycleDelReason(List<CrmCustomerListVo> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        List<Long> delCustomerIds = records.stream().map(CrmCustomerBase::getCustomerId).collect(Collectors.toList());
        // 查询操作记录中的正常删除原因
        List<CrmOperationRecord> crmOperationRecords = crmOperationRecordService.getLastRecordByCustomerIds(delCustomerIds, OperateTypeEnum.DEL.getValue());
        Map<Long, CrmOperationRecord> crmOperationRecordMap = new HashMap<>();
        if (CollUtil.isNotEmpty(crmOperationRecords)) {
            crmOperationRecordMap = crmOperationRecords.stream().collect(Collectors.toMap(CrmOperationRecord::getCustomerId, Function.identity(), (r1, r2) -> r1));
        }
        // 查询合并删除的保留客户信息
        List<Long> mergeDelCustomerIds = records.stream().filter(r -> RecycleTypeEnum.RECYCLE_CANNOT_RECOVER.getType().equals(r.getRecycleType()))
                .map(CrmCustomerBase::getCustomerId).collect(Collectors.toList());
        List<CrmMergeRelation> crmMergeRelations = crmMergeRelationService.getByCustomerIds(mergeDelCustomerIds);
        Map<Long, CrmMergeRelation> crmMergeRelationsMap = new HashMap<>();
        if (CollUtil.isNotEmpty(crmMergeRelations)) {
            crmMergeRelationsMap = crmMergeRelations.stream().collect(Collectors.toMap(CrmMergeRelation::getCustomerId, Function.identity(), (r1, r2) -> r1));
        }
        if (CollUtil.isEmpty(crmMergeRelationsMap) && CollUtil.isEmpty(crmOperationRecordMap)) {
            return;
        }
        for (CrmCustomerListVo record : records) {
            if (crmOperationRecordMap.containsKey(record.getCustomerId())) {
                CrmOperationRecord crmOperationRecord = crmOperationRecordMap.get(record.getCustomerId());
                record.setDelReason(crmOperationRecord.getReason());
            }
            if (RecycleTypeEnum.RECYCLE_CANNOT_RECOVER.getType().equals(record.getRecycleType()) && crmMergeRelationsMap.containsKey(record.getCustomerId())) {
                CrmMergeRelation crmMergeRelation = crmMergeRelationsMap.get(record.getCustomerId());
                record.setRetainCustomerId(crmMergeRelation.getRetainCustomerId());
                record.setRetainCustomerName(crmMergeRelation.getRetainCustomerName());
                record.setDelReason(crmMergeRelation.getReason());
            }
        }
    }

    /**
     * 释放校验
     *
     * @param customerIds 客户id集合
     * @return {@link BaseResult }<{@link Boolean }>
     */
    public BaseResult<Object> releaseCheck(List<Long> customerIds) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Map<Long, List<CrmChargeUserVo>> chargeUserMap = crmChargeUserService.getCrmChargeUserByCustomIds(customerIds)
                .stream().collect(Collectors.groupingBy(CrmChargeUserVo::getCustomerId));
        // 获取当前用户的所有下属用户
        Set<Long> subUserIds = userAuthScopeService.getScopeAsDirectionLeaderWithSub(user.getOrgId(), user.getUserId());
        subUserIds.add(user.getUserId());
        // 获取当前操作人的直属下级 如果存在可以释放 否则不能释放
        for (Long customerId : customerIds) {
            List<CrmChargeUserVo> crmChargeUserByCustomId = chargeUserMap.get(customerId);
            if (CollUtil.isEmpty(crmChargeUserByCustomId)) {
                log.error("该客户信息已经没有分管人, 客户id：{}", customerId.toString());
                continue;
            }
            List<Long> chargeUserIds = crmChargeUserByCustomId.stream().map(CrmChargeUser::getUserId).toList();
            Collection<Long> intersectionUserIds = CollUtil.intersectionDistinct(chargeUserIds, subUserIds);
            if (CollUtil.isEmpty(intersectionUserIds)) {
                return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_RELEASE_NOT_DIRECT_SUBORDINATE);
            }
        }
        return BaseResult.ofSuccess();
    }
}
