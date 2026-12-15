package com.huake.erp.crm.service.app;

import com.huake.erp.system.service.CrmFollowupSettingsService;
import com.huake.erp.security.model.SimpleUserInfo;
import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.BooleanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.StringPool;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import com.huake.erp.common.tools.annotation.CrmWriteEs;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.dao.app.CustomerAppMapper;
import com.huake.erp.crm.dao.app.CustomerNormalAppMapper;
import com.huake.erp.crm.entity.CrmChargeUser;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.entity.CrmCustomerConflictConfig;
import com.huake.erp.crm.entity.CrmStatOperationRecord;
import com.huake.erp.crm.enums.CustomerRangeEnum;
import com.huake.erp.crm.enums.CustomerStatOperationRecordEnum;
import com.huake.erp.crm.enums.CustomerStatusEnum;
import com.huake.erp.crm.service.CrmBillingInfoService;
import com.huake.erp.crm.service.CrmChargeUserService;
import com.huake.erp.crm.service.CrmCustomerBaseService;
import com.huake.erp.crm.service.CrmCustomerCacheService;
import com.huake.erp.crm.service.CrmCustomerConflictConfigService;
import com.huake.erp.crm.service.CrmCustomerDetailService;
import com.huake.erp.crm.service.CrmCustomerTagService;
import com.huake.erp.crm.service.CrmOpenPoolService;
import com.huake.erp.crm.service.CrmStatOperationRecordService;
import com.huake.erp.crm.service.CrmStorageCapacityService;
import com.huake.erp.crm.vo.req.CrmCustomerBaseVo;
import com.huake.erp.crm.vo.req.CrmReleaseReqVo;
import com.huake.erp.crm.vo.req.app.CrmCustomerBaseFunnelRangeReqVo;
import com.huake.erp.crm.vo.req.app.CrmCustomerNormalAppPageReqVo;
import com.huake.erp.crm.vo.req.app.CrmCustomerUpdateAppVo;
import com.huake.erp.crm.vo.req.app.EmailFrequentContactsReqVo;
import com.huake.erp.crm.vo.resp.CrmChargeUserVo;
import com.huake.erp.crm.vo.resp.CrmCustomerInsertRespVo;
import com.huake.erp.crm.vo.resp.CrmCustomerRespBaseVo;
import com.huake.erp.crm.vo.resp.CrmEditDataVo;
import com.huake.erp.crm.vo.resp.app.CustomerDetailAppVo;
import com.huake.erp.crm.vo.resp.app.CustomerIncorporatePageRespVo;
import com.huake.erp.crm.vo.resp.app.CustomerNormalAppPageRespVo;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.annotation.SysEdit;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.CrmOperateEsTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.enums.OperateTypeEnum;
import com.huake.erp.model.base.enums.RedisCachePreFixEnum;
import com.huake.erp.model.base.enums.TablePreFixEnum;
import com.huake.erp.model.base.msg.CustomerErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.enums.CrmCompletionRateEnum;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.CrmStatArchiveCompletionRateService;
import com.huake.erp.system.service.SysBankAccountService;
import com.huake.erp.system.service.SysContactService;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserAuthScopeService;
import com.huake.erp.user.service.SysUserService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * app 客户获取数据
 *
 * @author heyangyang
 * @since 2024-01-23
 */
@Service
@Slf4j
public class CrmCustomerBaseAppService extends ServiceImpl<CustomerNormalAppMapper, CrmCustomerBase> {

    @Resource
    private CustomerCommonAppService customerCommonAppService;
    @Resource
    private CrmFollowupSettingsService followupSettingsService;
    @Resource
    private CrmChargeUserAppService crmChargeUserAppService;
    @Resource
    private CustomerAppMapper customerAppMapper;
    @Resource
    private SysUserService userService;
    @Resource
    private CrmCustomerDetailAppService crmCustomerDetailAppService;
    @Resource
    private SysParamSettingService sysParamSettingService;
    @Resource
    private CrmStorageCapacityService crmStorageCapacityService;
    @Resource
    private CrmOpenPoolAppService crmOpenPoolAppService;
    @Resource
    private CrmStatOperationRecordService crmStatOperationRecordService;
    @Resource
    private SysUserAuthScopeService userAuthScopeService;
    @Resource
    private CrmStatArchiveCompletionRateService crmStatArchiveCompletionRateService;
    @Resource
    private SysContactService sysContactService;
    @Resource
    private CrmConsigneeAddressAppService crmConsigneeAddressAppService;
    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;
    @Resource
    private SysBankAccountService crmBankAccountService;
    @Resource
    private CrmBillingInfoService crmBillingInfoService;
    @Resource
    private CrmStorageCapacityAppService crmStorageCapacityAppService;
    @Resource
    private CrmCustomerTagService crmCustomerTagService;
    @Resource
    private CrmCustomerBaseService crmCustomerBaseService;
    @Resource
    private CrmChargeUserService crmChargeUserService;
    @Resource
    private CrmOpenPoolService crmOpenPoolService;
    @Resource
    private CrmCustomerDetailService crmCustomerDetailService;
    @Resource
    private CrmCustomerConflictConfigService customerConflictConfigService;

    /**
     * 获取客户归并数据
     *
     * @param reqVo 查询条件
     * @return 返回结果
     */
    public BaseResult<Page<CustomerIncorporatePageRespVo>> pageIncorporateCustomer(EmailFrequentContactsReqVo reqVo) {
        reqVo.setOpenPollDeptIdList(customerCommonAppService.handlerSpecialOpenPoolCustomerDeptIds());
        Page<CustomerIncorporatePageRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(customerAppMapper.pageIncorporateCustomer(page, reqVo));
    }

    /**
     * 获取客户数据
     *
     * @param pageReqVo 查询条件
     * @return 返回结果
     */
    public BaseResult<Page<CustomerNormalAppPageRespVo>> page(CrmCustomerNormalAppPageReqVo pageReqVo) {
        CrmCustomerBaseFunnelRangeReqVo rangeReqVo = customerCommonAppService.getRangeReqVo();
        Page<CustomerNormalAppPageRespVo> page = new Page<>(pageReqVo.getPageNum(), pageReqVo.getPageSize());
        if (Boolean.FALSE.equals(rangeReqVo.getQuery())) {
            return BaseResult.ofSuccess(page);
        }
        // 范围数据区别
        handlerRangePageReqVo(pageReqVo, rangeReqVo);
        if (Boolean.FALSE.equals(pageReqVo.getQuery())) {
            return BaseResult.ofSuccess(page);
        }

        // 请求参数处理
        handlerPageReqVo(pageReqVo);
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        followupSettingsService.prepare(pageReqVo, simpleUser.getOrgId(), simpleUser.getTenantId());
        Page<CustomerNormalAppPageRespVo> result = baseMapper.page(page, pageReqVo);
        // 设置分管人
        setChargeUser(result.getRecords());
        // 设置成交状态
        customerCommonAppService.setDealStatusName(result.getRecords());
        return BaseResult.ofSuccess(result);
    }

    /**
     * 根据id获取客户信息
     *
     * @param customerId 客户id
     * @return 客户信息
     */
    public BaseResult<CustomerDetailAppVo> getCustomerBaseById(Long customerId) {
        CrmCustomerBase crmCustomerBase = getById(customerId);
        // 客户属于其它组织时按无数据处理，避免用其它组织的客户id查看数据
        if (null == crmCustomerBase || !Objects.equals(crmCustomerBase.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_NOT_EXIST);
        }
        CustomerDetailAppVo result = getBaseInfo(crmCustomerBase);
        // 获取客户明细信息
        result.setCrmCustomerDetail(crmCustomerDetailAppService.getCustomerDetailByCustomerId(customerId));
        // 获取客户分管人信息
        result.setCrmChargeUsers(crmChargeUserAppService.getCrmChargeUserByCustomIds(Collections.singletonList(customerId)));
        return BaseResult.ofSuccess(result);
    }


    /**
     * 增加客户
     *
     * @param upsertVo 客户信息
     * @return 新增客户返回的条数
     */
    @CrmWriteEs(operateType = CrmOperateEsTypeEnum.ADD)
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> insert(CrmCustomerUpdateAppVo upsertVo) {

        CrmCustomerBase crmCustomerBase = new CrmCustomerBase();
        BeanUtil.copyProperties(upsertVo.getCrmCustomerBase(), crmCustomerBase);
        crmCustomerBase.setCustomerId(IdWorker.getId());
        SecurityUserInfo user = SecurityUtil.getUser();
        // 切换用户场景下，创建人应使用原始用户
        SecurityUserInfo originalUser = Objects.nonNull(user.getOriginalUser()) ? user.getOriginalUser() : user;

        // 生成编码并校验
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.CUSTOMER_PROFILES, BizSourceBillTypeEnum.CUSTOMER,
                crmCustomerBase.getCustomerId(), crmCustomerBase.getCustomerCode(), user.getOrgId(), user.getTenantId());
        crmCustomerBase.setCustomerCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        // 数据校验
        BaseResult<Object> objectBaseResult = checkBasic(upsertVo, user);
        if (Objects.nonNull(objectBaseResult)) {
            return objectBaseResult;
        }

        // 库容校验
        objectBaseResult = crmStorageCapacityAppService.checkStorageCapacity(upsertVo);
        if (Objects.nonNull(objectBaseResult)) {
            return BaseResult.ofFail(CommonConstants.NOT_TRANSLATE_CODE, objectBaseResult.getMsg());
        }

        // 判断用户数量是否满足
        Boolean checkUserNumber = whetherTheNumberOfPersonsInChargeIsSatisfied(upsertVo.getCrmCustomerBase().getChargeUsers());
        if (Boolean.FALSE.equals(checkUserNumber)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_CHARGE_USER_ONLY_ONE);
        }
        Date date = new Date();
        crmCustomerBase.setOrgId(user.getOrgId());
        crmCustomerBase.setCreateTime(date);
        crmCustomerBase.setCreateName(originalUser.getRealName());
        // 后期需要调整成调用接口来访问
        baseMapper.insert(crmCustomerBase);

        // 新增客户明细
        Long customerId = crmCustomerBase.getCustomerId();
        upsertVo.getCrmCustomerDetail().setCustomerId(customerId);
        crmCustomerDetailAppService.insert(upsertVo.getCrmCustomerDetail());


        // 新增分管人信息
        crmChargeUserAppService.insert(customerId, upsertVo.getCrmCustomerBase().getChargeUsers(), date);

        // 其他单据处理
        handlerOtherInfo(customerId, upsertVo, false);

        // 保存客户标签
        crmCustomerTagService.buildAndSaveAll(customerId, upsertVo.getCrmCustomerBase().getCustomerTags(), user);

        CrmCustomerInsertRespVo result = new CrmCustomerInsertRespVo();
        result.setCustomerId(customerId);
        result.setCreateName(originalUser.getRealName());

        // 更新档案完善率
        crmStatArchiveCompletionRateService.customerArchiveCompletionRate(
                Collections.singletonList(customerId), CrmCompletionRateEnum.CUSTOMER_INSERT);
        return BaseResult.ofSuccess(result);
    }


    /**
     * 客户其他信息处理
     *
     * @param customerId 客户id
     * @param upsertVo   客户新增/修改数据
     * @param updatePart 是否部分更新
     */
    private void handlerOtherInfo(Long customerId, CrmCustomerUpdateAppVo upsertVo, boolean updatePart) {
        // 联系人信息处理
        sysContactService.updateCrmContact(customerId, upsertVo.getContactList());
        if (!updatePart) {
            // 收货地址处理
            crmConsigneeAddressAppService.updateBatch(customerId, upsertVo.getConsigneeAddressList());

            // 银行账户处理
            crmBankAccountService.updateBatch(customerId, upsertVo.getBankAccountList());

            // 开票信息处理
            crmBillingInfoService.upsertBatch(customerId, upsertVo.getBillingInfoList());
        }
    }


    /**
     * 修改客户信息
     *
     * @param upsertVo      修改信息
     * @param crmEditDataVo 修改记录
     * @return 返回结果
     */
    @CrmWriteEs(operateType = CrmOperateEsTypeEnum.EDIT, fieldClass = CrmCustomerBaseVo.class)
    @Transactional(rollbackFor = Exception.class)
    @SysEdit(operateType = OperateTypeEnum.EDIT, cla = CrmEditDataVo.class,
            tablePreFix = TablePreFixEnum.CRM, keyPreFix = RedisCachePreFixEnum.CRM,
            beanClass = CrmCustomerCacheService.class, method = "getEditData")
    public BaseResult<Object> updateCustomer(CrmCustomerUpdateAppVo upsertVo, CrmEditDataVo crmEditDataVo) {
        CrmCustomerBase crmCustomerBase = getById(upsertVo.getCrmCustomerBase().getCustomerId());
        if (null == crmCustomerBase) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_NOT_EXIST);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        upsertVo.getCrmCustomerBase().setCustomerCode(null);
        Long detailId = crmCustomerDetailAppService.countBasicInfo(crmCustomerBase.getCustomerId());
        upsertVo.getCrmCustomerDetail().setDetailId(detailId);
        // 客户数据校验
        BaseResult<Object> objectBaseResult = checkBasic(upsertVo, user);
        if (Objects.nonNull(objectBaseResult)) {
            return objectBaseResult;
        }

        // 如果客户分管人不变或者减少不进行库容校验
        List<Long> dbChargeUserIds = crmChargeUserAppService.getAllChargeUserByCustomerId(crmCustomerBase.getCustomerId())
                .stream().map(CrmChargeUser::getUserId).toList();
        List<Long> currentChargeUserIds = upsertVo.getCrmCustomerBase().getChargeUsers().stream().map(CrmChargeUser::getUserId).toList();
        if (!CollUtil.containsAll(dbChargeUserIds, currentChargeUserIds)) {
            // 客户库容校验
            objectBaseResult = crmStorageCapacityService.checkPersonChargeApp(upsertVo);
            if (Objects.nonNull(objectBaseResult)) {
                return objectBaseResult;
            }
        }
        // 更新客户基础信息
        CrmCustomerBase crmCustomerBaseUpd = new CrmCustomerBase();
        BeanUtil.copyProperties(upsertVo.getCrmCustomerBase(), crmCustomerBaseUpd);
        crmCustomerBaseUpd.setUpdateBy(user.getUserId());
        baseMapper.updateByPrimaryKeySelective(crmCustomerBaseUpd,
                Collections.singletonList(crmCustomerBaseUpd.getCustomerId()));

        // 更新客户详细信息
        upsertVo.getCrmCustomerDetail().setCustomerId(crmCustomerBase.getCustomerId());
        crmCustomerDetailAppService.update(upsertVo.getCrmCustomerDetail());

        // 更新客户分管人信息
        crmChargeUserAppService.upsertBatch(Lists.newArrayList(crmCustomerBase.getCustomerId()), upsertVo.getCrmCustomerBase().getChargeUsers());

        // 保存客户标签
        crmCustomerTagService.updateByCustomerId(upsertVo.getCrmCustomerBase().getCustomerId(), upsertVo.getCrmCustomerBase().getCustomerTags(), user);
        return BaseResult.ofSuccess(crmEditDataVo);
    }

    /**
     * 获取客户基本信息
     *
     * @param crmCustomerBase 客户基础信息
     * @return 客户基本信息
     */
    private CustomerDetailAppVo getBaseInfo(CrmCustomerBase crmCustomerBase) {
        CustomerDetailAppVo result = new CustomerDetailAppVo();
        // 设置客户基本信息
        CrmCustomerRespBaseVo crmCustomerRespBaseVo = new CrmCustomerRespBaseVo();
        BeanUtil.copyProperties(crmCustomerBase, crmCustomerRespBaseVo);
        // 获取客户标签
        crmCustomerRespBaseVo.setCustomerTags(crmCustomerTagService.getCustomerTagsByCustomerIds(Collections.singletonList(crmCustomerRespBaseVo.getCustomerId())));
        result.setCrmCustomerBase(crmCustomerRespBaseVo);
        return result;
    }

    /**
     * 请求参数处理
     *
     * @param pageReqVo  查询条件
     * @param rangeReqVo 动态数据权限
     */
    private void handlerRangePageReqVo(CrmCustomerNormalAppPageReqVo pageReqVo, CrmCustomerBaseFunnelRangeReqVo rangeReqVo) {
        boolean all = BooleanUtil.isTrue(rangeReqVo.getAll());
        pageReqVo.setAll(all);
        boolean followedUp = BooleanUtil.isTrue(rangeReqVo.getFollowedUp());
        pageReqVo.setFollowedUp(followedUp);
        boolean uncompleted = BooleanUtil.isTrue(rangeReqVo.getUncompleted());
        pageReqVo.setUncompleted(uncompleted);
        boolean completed = BooleanUtil.isTrue(rangeReqVo.getCompleted());
        pageReqVo.setCompleted(completed);
        boolean important = BooleanUtil.isTrue(rangeReqVo.getImportant());
        pageReqVo.setImportant(important);
        pageReqVo.setQuery(Boolean.TRUE);

        // 查询全部数据
        if (CollUtil.isEmpty(pageReqVo.getRangeList())) {
            return;
        }

        // 全部客户处理
        if (!pageReqVo.getRangeList().contains(CustomerRangeEnum.ALL_CUSTOMER.getKey()) && all) {
            pageReqVo.setAll(Boolean.FALSE);
        }

        // 待跟进客户处理
        if (!pageReqVo.getRangeList().contains(CustomerRangeEnum.FOLLOWED_UP.getKey()) && followedUp) {
            pageReqVo.setFollowedUp(Boolean.FALSE);
        }

        // 未成交客户处理
        if (!pageReqVo.getRangeList().contains(CustomerRangeEnum.UNCOMPLETED.getKey()) && uncompleted) {
            pageReqVo.setUncompleted(Boolean.FALSE);
        }

        // 成交客户处理
        if (!pageReqVo.getRangeList().contains(CustomerRangeEnum.COMPLETED.getKey()) && completed) {
            pageReqVo.setCompleted(Boolean.FALSE);
        }

        // 重点客户处理
        if (!pageReqVo.getRangeList().contains(CustomerRangeEnum.IMPORTANT.getKey()) && important) {
            pageReqVo.setImportant(Boolean.FALSE);
        }

        // 判断是否需要查询sql
        if (BooleanUtil.isFalse(pageReqVo.getAll()) && BooleanUtil.isFalse(pageReqVo.getFollowedUp())
                && BooleanUtil.isFalse(pageReqVo.getUncompleted()) && BooleanUtil.isFalse(pageReqVo.getCompleted())
                && BooleanUtil.isFalse(pageReqVo.getImportant())) {
            pageReqVo.setQuery(Boolean.FALSE);
        }
    }

    /**
     * 请求参数处理
     *
     * @param pageReqVo 查询条件
     */
    private void handlerPageReqVo(CrmCustomerNormalAppPageReqVo pageReqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        pageReqVo.setCurrentUserId(user.getUserId());
        pageReqVo.setOrgId(user.getOrgId());
        if (Objects.equals(pageReqVo.getType(), NumberConstants.ONE)) {
            pageReqVo.setUserId(user.getUserId());
        }
    }

    /**
     * 分管人数据处理
     *
     * @param records 数据
     */
    private void setChargeUser(List<CustomerNormalAppPageRespVo> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }

        List<Long> customerIds = records.stream().map(CustomerNormalAppPageRespVo::getCustomerId).toList();
        List<CrmChargeUserVo> crmChargeUser = crmChargeUserAppService.getCrmChargeUserByCustomIds(customerIds);

        Map<Long, List<CrmChargeUserVo>> chargeUserMap =
                crmChargeUser.stream().collect(Collectors.groupingBy(CrmChargeUserVo::getCustomerId));
        for (CustomerNormalAppPageRespVo r : records) {
            List<CrmChargeUserVo> chargeUserVoList = chargeUserMap.get(r.getCustomerId());
            r.setChargeUserName(chargeUserVoList.stream()
                    .map(CrmChargeUserVo::getRealName).collect(Collectors.joining(StringPool.COMMA)));
        }
    }

    /**
     * 基础数据校验
     *
     * @param upsertVo 数据
     * @return 校验结果
     */
    private BaseResult<Object> checkBasic(CrmCustomerUpdateAppVo upsertVo, SecurityUserInfo user) {
        // 客户数据校验
        BaseResult<Object> result = checkCustomerUniquenessData(upsertVo, user);
        if (Objects.nonNull(result)) {
            return result;
        }

        // 用户数据校验
        boolean userResult = checkUser(upsertVo.getCrmCustomerBase().getChargeUsers()
                .stream().map(CrmChargeUser::getUserId).toList());
        if (!userResult) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_CHARGE_USER_NOT_EXISTS);
        }

        // 用户数据校验
        result = checkBasicUser(upsertVo.getCrmCustomerBase());
        if (Objects.nonNull(result)) {
            return result;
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
        LambdaQueryWrapper<SysUser> wrappers = new LambdaQueryWrapper<SysUser>()
                .in(SysUser::getUserId, userIds)
                .eq(SysUser::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey());
        List<SysUser> list = userService.list(wrappers);
        return Objects.equals(userIds.size(), list.size());
    }

    /**
     * 分管人数据校验
     *
     * @param crmCustomerBase 客户基本信息
     * @return 是否有错
     */
    public BaseResult<Object> checkBasicUser(CrmCustomerBaseVo crmCustomerBase) {
        // 判断用户数量是否满足
        Boolean checkUserNumber = whetherTheNumberOfPersonsInChargeIsSatisfied(crmCustomerBase.getChargeUsers());
        if (Boolean.FALSE.equals(checkUserNumber)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_CHARGE_USER_ONLY_ONE);
        }
        return null;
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

    @CrmWriteEs(operateType = CrmOperateEsTypeEnum.EDIT, fieldName = "customerIds", fieldType = List.class)
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> release(List<Long> customerIds, CrmReleaseReqVo crmReleaseReqVo) {
        List<CrmCustomerBase> crmCustomerBases = baseMapper.selectList(new LambdaUpdateWrapper<CrmCustomerBase>()
                .in(CrmCustomerBase::getCustomerId, customerIds)
                .eq(CrmCustomerBase::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey()));
        if (CollUtil.isEmpty(crmCustomerBases)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_NOT_EXIST);
        } else if (crmCustomerBases.stream().anyMatch(crmCustomerBase ->
                !Objects.equals(CustomerStatusEnum.NORMAL.getValue(), crmCustomerBase.getCustomerStatus()))) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_HAS_RELEASE);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        Integer releaseNum = 0;
        List<Long> customerIdList = crmCustomerBases.stream().map(CrmCustomerBase::getCustomerId).toList();
        Map<Long, List<CrmChargeUserVo>> chargeUserMap = crmChargeUserAppService
                .getCrmChargeUserByCustomIds(customerIdList)
                .stream().collect(Collectors.groupingBy(CrmChargeUserVo::getCustomerId));
        // 需要更新分管人为最后分管人
        List<Long> chargeUserIdList = Lists.newArrayList();
        // 邮件线索需要删除的分管人
        Map<Long, Set<Long>> removeCustomerUserIdMap = new HashMap<>();
        List<CrmStatOperationRecord> insertBatch = Lists.newArrayList();
        Map<Long, Long> customerLastUserIdMap = new HashMap<>();
        Map<Long, String> reasonMap = crmCustomerBaseService.splicingReason(crmReleaseReqVo.getReason(), customerIdList);
        // 获取当前操作人的直属下级 如果存在可以释放 否则不能释放
        Set<Long> subUserIds = userAuthScopeService.getScopeAsDirectionLeaderWithSub(user.getOrgId(), user.getUserId());
        for (CrmCustomerBase crmCustomerBase : crmCustomerBases) {
            Long customerId = crmCustomerBase.getCustomerId();
            List<CrmChargeUserVo> crmChargeUserByCustomId = chargeUserMap.get(customerId);
            if (CollUtil.isEmpty(crmChargeUserByCustomId)) {
                log.error("该客户信息已经没有分管人, 客户id：" + customerId.toString());
                break;
            }
            List<Long> chargeUserIds = crmChargeUserByCustomId.stream().map(CrmChargeUser::getUserId).toList();
            //查询该客户其余分管人的释放原因并合并
            String reason = reasonMap.get(customerId);
            //构建修改wrapper对象
            LambdaUpdateWrapper<CrmChargeUser> chargeUserUpdateWrapper = new LambdaUpdateWrapper<>();
            chargeUserUpdateWrapper.eq(CrmChargeUser::getCustomerId, customerId);
            chargeUserUpdateWrapper.set(CrmChargeUser::getDeleteFlag, NormalDeleteEnum.DELETED.getKey());
            chargeUserUpdateWrapper.set(CrmChargeUser::getFollowedUp, Boolean.FALSE);
            chargeUserUpdateWrapper.set(CrmChargeUser::getFollowedUpReason, StringUtils.EMPTY);
            chargeUserUpdateWrapper.set(CrmChargeUser::getReleaseDate, new Date());
            chargeUserUpdateWrapper.set(CrmChargeUser::getFreeReason, crmReleaseReqVo.getReason());
            //分管人拉黑
            if (chargeUserIds.contains(user.getUserId())) {
                //分管人只有登录用户一人，修改客户状态为公海
                if (chargeUserIds.size() == 1) {
                    // 更新客户为公海客户
                    handlerCustomerOpenPoll(crmCustomerBase, reason);
                    chargeUserIdList.add(crmChargeUserByCustomId.get(NumberConstants.ZERO).getId());
                    customerLastUserIdMap.put(customerId, user.getUserId());
                }
                // 邮件线索需要删除的分管人id
                removeCustomerUserIdMap.put(customerId, Sets.newHashSet(user.getUserId()));
                chargeUserUpdateWrapper.eq(CrmChargeUser::getUserId, user.getUserId());
                insertBatch.addAll(crmCustomerBaseService.getCrmStatOperationRecord(Collections.singletonList(user.getUserId()), crmCustomerBase.getCustomerId(),
                        CustomerStatOperationRecordEnum.RELEASE_CUSTOMER, user));
            } else {
                Collection<Long> intersectionUserIds = CollUtil.intersection(chargeUserIds, subUserIds);
                if (CollUtil.isEmpty(intersectionUserIds)) {
                    return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_RELEASE_NOT_DIRECT_SUBORDINATE);
                }

                chargeUserUpdateWrapper.in(CrmChargeUser::getUserId, intersectionUserIds);
                insertBatch.addAll(crmCustomerBaseService.getCrmStatOperationRecord(intersectionUserIds, crmCustomerBase.getCustomerId(),
                        CustomerStatOperationRecordEnum.RELEASE_CUSTOMER, user));

                if (CollUtil.containsAll(intersectionUserIds, chargeUserIds)) {
                    // 更新客户为公海客户
                    handlerCustomerOpenPoll(crmCustomerBase, reason);
                    chargeUserIdList.add(crmChargeUserByCustomId.get(NumberConstants.ZERO).getId());
                    customerLastUserIdMap.put(customerId, crmChargeUserByCustomId.get(NumberConstants.ZERO).getUserId());
                }
                // 邮件线索需要删除的分管人id
                removeCustomerUserIdMap.put(customerId, Sets.newHashSet(intersectionUserIds));
                // 发送手动释放消息
                Object[] contentParams = {crmCustomerBase.getCustomerCode(), crmReleaseReqVo.getReason(), user.getRealName()};
                MessagePushParam pushParam = new MessagePushParam(intersectionUserIds);
                pushParam.setBodyParam(new MessageBodyParam(contentParams));
                pushParam.setMessageJumpParamVos(pushParam.addMessageJump(customerId, BizSourceBillTypeEnum.CUSTOMER, crmCustomerBase.getCustomerCode(), crmCustomerBase.getCreateBy()));
                MessagePushUtil.syncPushMessage(MessageKeyEnum.CRM_MANUAL_RELEASE_MSG, pushParam);
            }
            crmChargeUserAppService.update(new CrmChargeUser(), chargeUserUpdateWrapper);
            releaseNum++;
        }
        // 设置最后的分管人信息
        if (CollUtil.isNotEmpty(chargeUserIdList)) {
            CrmChargeUser chargeUser = new CrmChargeUser();
            chargeUser.setLastPersonCharge(Boolean.TRUE);
            crmChargeUserService.getBaseMapper().updateByPrimaryKeySelective(chargeUser, chargeUserIdList);
            // 此处会获取到最后一个分管人的信息，根据分管人信息获取部门信息并与客户绑定关系
            crmOpenPoolService.updateCustomerRelationDeptsAfterRelease(customerLastUserIdMap, user.getOrgId());
        }
        // 客户分管人被剔除后 删除该客户分管人的线索邮件
        crmChargeUserService.removeChargeUserAfter(removeCustomerUserIdMap);
        // 新增客户操作记录
        crmStatOperationRecordService.insertBatch(insertBatch);
        // 更新档案完善率
        crmStatArchiveCompletionRateService.customerArchiveCompletionRate(
                customerIds, CrmCompletionRateEnum.CUSTOMER_RELEASE);
        return BaseResult.ofSuccess(releaseNum);
    }

    /**
     * 基础数据校验
     *
     * @param upsertVo 数据
     * @return 校验结果
     */
    private BaseResult<Object> checkCustomerUniquenessData(CrmCustomerUpdateAppVo upsertVo, SecurityUserInfo user) {
        // 获取客户冲突字段配置
        CrmCustomerConflictConfig conflictConfig = customerConflictConfigService.getConflictConfig(user.getOrgId(), user.getTenantId());
        List<String> conflictFieldsList = conflictConfig.getConflictFieldsList();
        // 客户基础数据校验
        BaseResult<Object> result = crmCustomerBaseService.checkCustomerBase(upsertVo.getCrmCustomerBase(), conflictFieldsList, user);
        if (Objects.nonNull(result)) {
            return result;
        }

        // 客户详细信息校验
        result = crmCustomerDetailService.checkCustomerUniquenessData(upsertVo.getCrmCustomerDetail(), conflictFieldsList, user);
        if (Objects.nonNull(result)) {
            return result;
        }
        // 联系人校验
        result = sysContactService.customerBatchCheck(upsertVo.getContactList(), conflictFieldsList, user);
        if (!result.isSuccess()) {
            return result;
        }
        return null;
    }

    /**
     * 新增客户数据校验
     *
     * @param customerBase 客户信息
     * @return 是否有误
     */
    private BaseResult<Object> checkBase(CrmCustomerBaseVo customerBase, List<String> conflictFieldsList, SecurityUserInfo user) {
        // 校验客户名称和客户简码是否一致
        LambdaQueryWrapper<CrmCustomerBase> lambdaQueryWrapper = new LambdaQueryWrapper<>();
        lambdaQueryWrapper.eq(CrmCustomerBase::getOrgId, user.getOrgId());
        lambdaQueryWrapper.eq(CrmCustomerBase::getCustomerName, customerBase.getCustomerName());
        lambdaQueryWrapper.ne(Objects.nonNull(customerBase.getCustomerId()), CrmCustomerBase::getCustomerId, customerBase.getCustomerId());

        List<CrmCustomerBase> list = list(lambdaQueryWrapper);
        if (list.stream().anyMatch(o -> Objects.equals(o.getCustomerName(), customerBase.getCustomerName()))) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_CUSTOMER_NAME_EXISTS);
        }
        return null;
    }

    /**
     * 查询该客户其余分管人的释放原因并合并
     *
     * @param crmReleaseReqVo 客户释放操作入参
     * @param crmCustomerBase 客户信息
     * @return 释放原因
     */
    private String splicingReason(CrmReleaseReqVo crmReleaseReqVo, CrmCustomerBase crmCustomerBase) {
        List<CrmChargeUser> crmDeletedChargeUsers =
                crmChargeUserAppService.selectReleasedByCustomerId(crmCustomerBase.getCustomerId());
        String reason = crmReleaseReqVo.getReason();
        if (CollUtil.isNotEmpty(crmDeletedChargeUsers)) {
            String oleReason = crmDeletedChargeUsers
                    .stream().map(CrmChargeUser::getFreeReason)
                    .filter(StringUtils::isNotBlank)
                    .collect(Collectors.joining(";"));
            if (CharSequenceUtil.isNotBlank(oleReason)) {
                reason = String.join(";", oleReason, reason);
            }
        }
        return reason;
    }

    /**
     * 释放客户
     *
     * @param crmCustomerBase 释放客户请求参数
     * @param reason          释放原因
     */
    private void handlerCustomerOpenPoll(CrmCustomerBase crmCustomerBase, String reason) {
        crmCustomerBase.setCustomerStatus(CustomerStatusEnum.PUBLIC.getValue());
        baseMapper.updateById(crmCustomerBase);
        //在公海池表中新增数据
        crmOpenPoolAppService.insert(crmCustomerBase.getCustomerId(), reason);
    }

}
