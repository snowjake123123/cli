package com.huake.erp.crm.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUnit;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.ObjectUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.ImportProcess;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.service.ImportProgressService;
import com.huake.erp.common.tools.annotation.CrmWriteEs;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.msg.ImportValidatorResult;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.RecordTimeUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.dao.CrmOpenPoolDeptRelationMapper;
import com.huake.erp.crm.dao.CrmOpenPoolMapper;
import com.huake.erp.crm.entity.CrmChargeUser;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.entity.CrmCustomerTag;
import com.huake.erp.crm.entity.CrmOpenPool;
import com.huake.erp.crm.entity.CrmOpenPoolDeptRelation;
import com.huake.erp.crm.entity.CrmOperationRecord;
import com.huake.erp.crm.enums.CustomerFilterRangeTypeEnum;
import com.huake.erp.crm.enums.CustomerStatOperationRecordEnum;
import com.huake.erp.crm.enums.CustomerStatusEnum;
import com.huake.erp.crm.service.es.CrmOpenEsService;
import com.huake.erp.crm.util.CrmAdvancedConditionUtil;
import com.huake.erp.crm.vo.req.CrmChargeUserSelVo;
import com.huake.erp.crm.vo.req.CrmCustomerModifyFieldVo;
import com.huake.erp.crm.vo.req.CrmOpenPoolAllotReqVo;
import com.huake.erp.crm.vo.req.CrmOpenPoolMoveReqVo;
import com.huake.erp.crm.vo.req.CrmOpenPoolQueryReqVo;
import com.huake.erp.crm.vo.req.CrmOpenPoolReceiveReqVo;
import com.huake.erp.crm.vo.req.CrmPageAdvancedConditionVo;
import com.huake.erp.crm.vo.resp.CrmChargeUserVo;
import com.huake.erp.crm.vo.resp.CrmCustomerBaseImportVo;
import com.huake.erp.crm.vo.resp.CrmEditDataVo;
import com.huake.erp.crm.vo.resp.CrmOpenPoolPageVo;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessageJumpParamVo;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.annotation.SysBatchEdit;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.CrmOperateEsTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.enums.OperateTypeEnum;
import com.huake.erp.model.base.enums.RedisCachePreFixEnum;
import com.huake.erp.model.base.enums.RedisDataKeyEnum;
import com.huake.erp.model.base.enums.RedisLockKeyEnum;
import com.huake.erp.model.base.enums.TablePreFixEnum;
import com.huake.erp.model.base.msg.CustomerErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.enums.CrmCompletionRateEnum;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.CrmFollowedUpCommonService;
import com.huake.erp.system.service.CrmStatArchiveCompletionRateService;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.enums.LangEnum;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysDictTypeService;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.user.vo.resp.SysUserDeptRespVo;
import io.netty.util.internal.StringUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.time.DateUtils;
import org.springframework.aop.framework.AopContext;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.DefaultTransactionDefinition;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * @author jiangzc
 * @since 2022-12-23
 */
@Service
@Slf4j
public class CrmOpenPoolService extends ServiceImpl<CrmOpenPoolMapper, CrmOpenPool> {

    @Resource
    private SysDictTypeService dictTypeService;
    @Resource
    private CrmCustomerBaseService crmCustomerBaseService;
    @Resource
    private CrmCustomerBaseTwoService crmCustomerBaseTwoService;
    @Resource
    private CrmChargeUserService crmChargeUserService;
    @Resource
    private CrmBlackListService crmBlackListService;
    @Resource
    private SysDeptService sysDeptService;
    @Resource
    private CrmOpenPoolDeptRelationMapper deptRelationMapper;
    @Resource
    private SysParamSettingService sysParamSettingService;
    @Resource
    private CrmStatOperationRecordService crmStatOperationRecordService;
    @Resource
    private CrmStatArchiveCompletionRateService crmStatArchiveCompletionRateService;
    @Resource
    private CrmStorageCapacityService crmStorageCapacityService;
    @Resource
    private CrmFollowedUpCommonService crmFollowedUpCommonService;
    @Resource
    private SysUserService sysUserService;
    @Resource
    private CrmOpenEsService crmOpenEsService;
    @Resource
    private CrmCustomerTagService crmCustomerTagService;
    @Resource
    private CrmCustomerFavouriteService crmCustomerFavouriteService;
    @Resource(name = "virThreadPoolExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    @Resource
    private CrmOperationRecordLogService crmOperationRecordLogService;
    @Resource
    private DataSourceTransactionManager transactionManager;
    @Resource
    private DefaultTransactionDefinition transactionDefinition;
    @Resource
    private ImportProgressService importProgressService;

    /**
     * 分页查询公海池列表
     *
     * @param crmOpenPoolReqVo 查询条件
     * @return 分页数据
     */
    public Page<CrmOpenPoolPageVo> getOpenPoolList(CrmOpenPoolQueryReqVo crmOpenPoolReqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 设置公海客户可查询范围信息
        Integer pageNum = crmOpenPoolReqVo.getPageNum();
        Integer pageSize = crmOpenPoolReqVo.getPageSize();
        setRange(crmOpenPoolReqVo);
        crmOpenPoolReqVo.setOrgId(user.getOrgId());
        Page<CrmOpenPoolPageVo> page = new Page<>(pageNum, pageSize);
        Page<CrmOpenPoolPageVo> result;
        // 如何true,则使用es查询
        if (dictTypeService.selectEsEnabledDictData()) {
            result = crmOpenEsService.pageCustomerFromEs(crmOpenPoolReqVo, page);
            if (CollUtil.isNotEmpty(result.getRecords())) {
                // 设置原分管人以及部门名称
                setDeptName(result.getRecords());
                // 未联系天数处理
                setDaysNotContacted(result.getRecords());
                // 设置客户标签
                setCustomerTags(result.getRecords());
                // 设置当前操作人收藏信息
                setFavouriteStatus(result.getRecords());
                // 设置客户国家名称
                setCrmDetail(result.getRecords());
            }
        } else {
            result = baseMapper.selectOpenPoolList(crmOpenPoolReqVo, page);
            if (CollUtil.isNotEmpty(result.getRecords())) {
                // 设置原分管人以及部门名称
                setUserDept(result.getRecords());
                // 未联系天数处理
                setDaysNotContacted(result.getRecords());
                // 设置客户标签
                setCustomerTags(result.getRecords());
                // 设置当前操作人收藏信息
                setFavouriteStatus(result.getRecords());
                // 设置客户国家名称
                setCrmDetail(result.getRecords());
            }
        }
        return result;
    }

    private void setFavouriteStatus(List<CrmOpenPoolPageVo> records) {
        List<Long> crmIds = records.stream().map(CrmOpenPoolPageVo::getCustomerId).toList();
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
     * 设置客户详情
     *
     * @param crmCustomerListVoPage 客户列表
     */
    public void setCrmDetail(List<CrmOpenPoolPageVo> crmCustomerListVoPage) {
        if (!LangEnum.localLanguage(UserLocaleContextHolder.getLocale().getLanguage())) {
            for (CrmOpenPoolPageVo crmOpenPoolPageVo : crmCustomerListVoPage) {
                crmOpenPoolPageVo.setCountryName(crmOpenPoolPageVo.getCountryNameEn());
            }
        }
    }

    /**
     * 获取查看的部门列表信息
     * 此方法存在BUG：如果当前登陆人没有部门信息，则返回空列表，与管理员权限和查看全部返回值相同（业务中暂时不存在用户没有部门信息的情况，暂不修复）
     *
     * @return 部门信息
     */
    public List<Long> getAllDeptIds() {
        Boolean booleanValue = sysParamSettingService.getBooleanValue(
                SysParamKeyEnum.CRM_OPEN_POOL_VISIBLE_ONLY_TEAM, SecurityUtil.getUser().getOrgId());
        if (Boolean.TRUE.equals(booleanValue) && Boolean.FALSE.equals(SecurityUtil.getUser().isOrgGeneralManager())) {
            return sysDeptService.getAffiliationDeptIdsByUserId(SecurityUtil.getUser().getUserId());
        }
        return Lists.newArrayList();
    }

    /**
     * 客户进入公海池操作
     *
     * @param customerId 客户id
     * @param reason     释放原因
     * @return 插入数据
     */
    public BaseResult<Integer> insert(Long customerId, String reason) {
        return insert(customerId, reason, new Date());
    }

    /**
     * 客户进入公海池操作
     *
     * @param customerId  客户id
     * @param reason      释放原因
     * @param releaseTime 释放时间
     * @return 插入数据
     */
    public BaseResult<Integer> insert(Long customerId, String reason, Date releaseTime) {
        CrmOpenPool crmOpenPool = new CrmOpenPool();
        Date openPoolCreateTime = Objects.nonNull(releaseTime) ? releaseTime : new Date();
        crmOpenPool.setCustomerId(customerId);
        crmOpenPool.setReason(reason);
        // 公海客户释放时间取公海池创建时间，线索聚合导入时需与客户创建时间保持一致
        crmOpenPool.setCreateTime(openPoolCreateTime);
        crmOpenPool.setUpdateTime(openPoolCreateTime);
        return BaseResult.ofSuccess(baseMapper.insert(crmOpenPool));
    }

    /**
     * 领取客户
     *
     * @param crmOpenPoolReqVo 公海池领取操作入参
     * @return 领取客户数量
     */
    @CrmWriteEs(operateType = CrmOperateEsTypeEnum.EDIT, fieldName = "ids", fieldType = List.class)
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> receiveCustomer(CrmOpenPoolReceiveReqVo crmOpenPoolReqVo) {
        RecordTimeUtil.task("公海客户领取开始");
        SecurityUserInfo user = SecurityUtil.getUser();

        RecordTimeUtil.start("查询客户信息和校验");
        List<CrmCustomerBase> crmCustomerBases = getCrmCustomerBases(crmOpenPoolReqVo.getIds());

        if (crmCustomerBases.size() != crmOpenPoolReqVo.getIds().size()) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_LIST_ABNORMAL);
        }

        // 校验
        List<String> unReceive = unReceiveCheck(crmCustomerBases);
        if (CollUtil.isNotEmpty(unReceive)) {
            return BaseResult.ofFailWithArgs(CustomerErrorCode.CUSTOMER_IS_PROHIBITED_FROM_RECEIVING, String.join(" , ", unReceive));
        }
        RecordTimeUtil.stop();

        // 库容校验
        BaseResult<Object> result = crmStorageCapacityService.checkBatchCustomer(
                crmOpenPoolReqVo.getIds(), Collections.singletonList(user.getUserId()));
        if (Objects.nonNull(result)) {
            return result;
        }

        RecordTimeUtil.start("客户领取相关操作");
        // 查询客户原分管人，后面用作发消息用（领取时会删除）
        CrmChargeUserSelVo crmChargeUserSelVo = new CrmChargeUserSelVo();
        crmChargeUserSelVo.setCustomerIds(crmOpenPoolReqVo.getIds());
        crmChargeUserSelVo.setLastPersonCharge(true);
        crmChargeUserSelVo.setTenantId(user.getTenantId());
        List<CrmChargeUserVo> chargeUserList = crmChargeUserService.getBaseMapper().selectByCrmChargeUserDTO(crmChargeUserSelVo);

        // 领取客户相关操作调整
        relatedOperation(crmCustomerBases, CollUtil.newArrayList(user));
        RecordTimeUtil.stop();

        RecordTimeUtil.start("客户领取操作");
        // 新增客户操作记录
        crmStatOperationRecordService.insertBatch(crmOpenPoolReqVo.getIds(),
                Collections.singletonList(user.getUserId()), user.getOrgId(),
                user.getTenantId(), CustomerStatOperationRecordEnum.RECEIVE_CUSTOMER);

        // 更新档案完善率
        crmStatArchiveCompletionRateService.customerArchiveCompletionRate(
                crmOpenPoolReqVo.getIds(), CrmCompletionRateEnum.CUSTOMER_COLLECTING);

        // 更新客户释放时间
        crmFollowedUpCommonService.updateCalculatedTime(crmOpenPoolReqVo.getIds(),
                Collections.singletonList(user.getUserId()));
        RecordTimeUtil.stop();

        RecordTimeUtil.start("客户领取发送消息");
        // 领取发送消息（异步处理）
        Boolean booleanValue = sysParamSettingService.getBooleanValue(
                SysParamKeyEnum.IS_ALLOW_RECEIVE_OLD_CHARGE_MSG, user.getOrgId());
        if (Boolean.TRUE.equals(booleanValue)) {
            handlerReceiveCustomerSendMessage(chargeUserList, crmCustomerBases, user);
        }
        RecordTimeUtil.stop();
        RecordTimeUtil.printAndClear();
        return BaseResult.ofSuccess(crmCustomerBases.size());
    }

    /**
     * 领取客户发送消息
     *
     * @param chargeUserList   最后分管人
     * @param crmCustomerBases 客户信息
     * @param user             当前用户
     */
    private void handlerReceiveCustomerSendMessage(List<CrmChargeUserVo> chargeUserList, List<CrmCustomerBase> crmCustomerBases, SecurityUserInfo user) {
        if (CollUtil.isEmpty(chargeUserList)) {
            log.error("领取客户发送消息失败，最后分管人为空！");
            return;
        }
        Map<Long, List<CrmChargeUserVo>> listMap = chargeUserList.stream().collect(Collectors.groupingBy(CrmChargeUserVo::getCustomerId));
        for (CrmCustomerBase crmCustomerBase : crmCustomerBases) {
            List<CrmChargeUserVo> chargeUserVos = listMap.get(crmCustomerBase.getCustomerId());
            if (CollUtil.isNotEmpty(chargeUserVos)) {
                CrmChargeUserVo lastChargeUser = chargeUserVos.get(0);
                // 原分管人是自己 不进行消息提醒
                if (!lastChargeUser.getUserId().equals(user.getUserId())) {
                    // 发送消息
                    Object[] contentParams = {crmCustomerBase.getCustomerCode(), user.getRealName()};
                    MessagePushParam pushParam = new MessagePushParam(Collections.singletonList(lastChargeUser.getUserId()));
                    pushParam.setBodyParam(new MessageBodyParam(contentParams));
                    MessagePushUtil.syncPushMessage(MessageKeyEnum.CRM_CUSTOMER_RECEIVE_OLD_CHARGE_MSG, pushParam);
                }
            }
        }
    }

    /**
     * 客户相关操作
     *
     * @param crmCustomerBases 客户信息
     * @param users            分管人
     */
    public void relatedOperation(List<CrmCustomerBase> crmCustomerBases, List<SysUser> users) {
        List<Long> customerIds = crmCustomerBases.stream().map(CrmCustomerBase::getCustomerId)
                .filter(Objects::nonNull)
                .toList();
        if (CollUtil.isEmpty(customerIds)) {
            return;
        }

        //将客户状态变为正常状态
        crmCustomerBaseService.update(new CrmCustomerBase(), new LambdaUpdateWrapper<CrmCustomerBase>()
                .in(CrmCustomerBase::getCustomerId, customerIds)
                .set(CrmCustomerBase::getCustomerStatus, CustomerStatusEnum.NORMAL.getValue())
        );

        //删除公海池表中该客户的数据
        baseMapper.delete(new LambdaQueryWrapper<CrmOpenPool>()
                .in(CrmOpenPool::getCustomerId, customerIds));
        // 删除公海客户与部门的绑定关系
        baseMapper.deleteDeptRelationsByCustomerIds(customerIds);

        List<Long> userIds = users.stream().map(SysUser::getUserId).toList();
        //在客户分管人中插入(更新)当前操作者的新数据
        crmChargeUserService.openPoolSetUpChargeUser(customerIds, userIds);
    }


    /**
     * 分配客户
     *
     * @param crmOpenPoolAllotReqVo 参数
     * @return 操作客户数量
     */
    @CrmWriteEs(operateType = CrmOperateEsTypeEnum.EDIT, fieldName = "ids", fieldType = List.class)
    @Transactional(rollbackFor = Exception.class)
    @SysBatchEdit(cla = CrmEditDataVo.class, operateType = OperateTypeEnum.EDIT,
            tablePreFix = TablePreFixEnum.CRM, keyPreFix = RedisCachePreFixEnum.CRM,
            beanClass = CrmCustomerCacheService.class, method = "getEditData")
    public BaseResult<Object> allotCustomer(List<Long> ids, CrmOpenPoolAllotReqVo crmOpenPoolAllotReqVo) {
        log.info("allotCustomer ids:{}", ids);
        BaseResult<Object> errorMsg = allotCustomerCheck(ids, crmOpenPoolAllotReqVo);
        if (Objects.nonNull(errorMsg) && !errorMsg.isSuccess()) {
            return errorMsg;
        }

        batchCommonAllotCustomer(crmOpenPoolAllotReqVo);
        return BaseResult.ofSuccess(ids.size());
    }

    /**
     * 校验数据是否有误
     *
     * @param ids                   客户id
     * @param crmOpenPoolAllotReqVo 参数
     * @return 错误信息
     */
    public BaseResult<Object> allotCustomerCheck(List<Long> ids, CrmOpenPoolAllotReqVo crmOpenPoolAllotReqVo) {
        if (checkCustomerStatus(ids)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_LIST_ALLOCATION);
        }
        //库容校验
        BaseResult<Object> result = crmStorageCapacityService.checkBatchCustomer(crmOpenPoolAllotReqVo.getIds(),
                crmOpenPoolAllotReqVo.getUsers().stream().map(SysUser::getUserId).toList());
        if (Objects.nonNull(result)) {
            return result;
        }
        return null;
    }

    /**
     * 校验客户状态是否全部是公海客户
     *
     * @param ids 客户id
     * @return 错误信息
     */
    private boolean checkCustomerStatus(List<Long> ids) {
        List<CrmCustomerBase> crmCustomerBases = getCrmCustomerBases(ids);
        // 存在非公海的客户
        if (crmCustomerBases.size() != ids.size()) {
            return true;
        }
        return false;
    }

    /**
     * 批量分配客户
     *
     * @param crmOpenPoolAllotReqVo 参数
     */
    public void batchCommonAllotCustomer(CrmOpenPoolAllotReqVo crmOpenPoolAllotReqVo) {
        List<CrmCustomerBase> crmCustomerBases = getCrmCustomerBases(crmOpenPoolAllotReqVo.getIds());

        // 分配客户相关调整
        relatedOperation(crmCustomerBases, crmOpenPoolAllotReqVo.getUsers());

        // 计算客户释放时间
        crmFollowedUpCommonService.updateCalculatedTime(crmOpenPoolAllotReqVo.getIds(),
                crmOpenPoolAllotReqVo.getUsers().stream().map(SysUser::getUserId).toList());
        // 分配客户消息通知
        handlerAllotCustomerSendMessage(crmCustomerBases, crmOpenPoolAllotReqVo, SecurityUtil.getUser());
    }


    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> batchAllotCustomer(CrmOpenPoolAllotReqVo crmOpenPoolAllotReqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 尝试加锁
        String lockKey = RedisLockKeyEnum.BATCH_MODIFY_OPEN_CRM_LOCK.getRealKey(user.getOrgId(), user.getUserId());
        Boolean tryLock = RedisUtil.tryLock(lockKey, 1, NumberConstants.HALF_HOURS_SECONDS, TimeUnit.SECONDS);
        if (!tryLock) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_LIST_BATCH_MODIFYING);
        }

        ImportProcess importProcess = importProgressService.start();
        CrmOpenPoolService crmOpenPoolService = (CrmOpenPoolService) AopContext.currentProxy();
        // 执行异步批量修改
        threadPoolTaskExecutor.execute(() -> {
            TransactionStatus status = transactionManager.getTransaction(transactionDefinition);
            HuakeSecurityContextHolder.setContext(user);
            // 从缓存中取出要修改的数据
            String key = RedisDataKeyEnum.OPEN_CRM_BATCH_ALLOT.getRealKey(user.getTenantId(), user.getOrgId(), user.getUserId(), crmOpenPoolAllotReqVo.getEditId());
            try {

                List<Long> customerIds = checkCustomerAndGetCustomerIds(crmOpenPoolAllotReqVo, key, importProcess);
                if (CollUtil.isEmpty(customerIds)) {
                    return;
                }
                importProcess.setProgress(50.0);
                importProgressService.setProgress(importProcess);
                Date start = new Date();
                crmCustomerBaseTwoService.customerOpenHandover(customerIds, crmOpenPoolAllotReqVo, start, crmOpenPoolService);
                importProcess.setImportStatus(true);
                importProcess.setProgress(100.0);
                importProgressService.setProgress(importProcess);
                transactionManager.commit(status);
                log.info("异步批量分配公海客户信息总时间:{}s", DateUtil.between(DateUtil.date(), start, DateUnit.SECOND));
            } catch (Exception e) {
                log.error("open crm batch allot exception：{}", e.getMessage());
                transactionManager.rollback(status);
            } finally {
                // 删除数据
                RedisUtil.delete(key);
                // 释放锁
                RedisUtil.unlock(lockKey, 1);
                HuakeSecurityContextHolder.clearContext();
                // 结束任务
                importProgressService.endProgress(importProcess);
            }
        });
        return BaseResult.ofSuccess(importProcess);
    }

    /**
     * 校验客户信息并且返回需要更新的es数据
     *
     * @param crmOpenPoolAllotReqVo 更新参数
     * @param key                   es存储的customer信息
     * @param importProcess         进度
     * @return
     */
    private List<Long> checkCustomerAndGetCustomerIds(CrmOpenPoolAllotReqVo crmOpenPoolAllotReqVo, String key, ImportProcess importProcess) {
        if (!RedisUtil.hasKey(key)) {
            importProcess.setEndImportProcess(CustomerErrorCode.CUSTOMER_LIST_CHANGED.getMessage());
            return Lists.newArrayList();
        }
        List<Long> customerIds = new ArrayList<>();
        List<Long> element;
        while (CollUtil.isNotEmpty(element = RedisUtil.listLeftPop(key, NumberConstants.ONE_THOUSAND))) {
            customerIds.addAll(element);
            // 检查公海客户可查询范围信息
            if (checkOpenPoolCount(element)) {
                importProcess.setEndImportProcess(CustomerErrorCode.CUSTOMER_LIST_CHANGED.getMessage());
                importProgressService.setProgress(importProcess);
                return Lists.newArrayList();
            }
        }
        if (CollUtil.isEmpty(customerIds)) {
            importProcess.setEndImportProcess(CustomerErrorCode.CUSTOMER_LIST_CHANGED.getMessage());
            importProgressService.setProgress(importProcess);
            return Lists.newArrayList();
        }

        importProcess.setProgress(10.0);
        importProgressService.setProgress(importProcess);

        // 人员信息挨个校验
        boolean hasError = false;
        boolean customerStatus = checkCustomerStatus(customerIds);
        List<ImportValidatorResult> importResultList = importProcess.getImportResultList();
        if (customerStatus) {
            importResultList.add(ImportValidatorResult.error(CustomerErrorCode.CUSTOMER_LIST_ALLOCATION.getMessage()));
            hasError = true;
        }
        for (SysUser userTmp : crmOpenPoolAllotReqVo.getUsers()) {
            List<String> result = crmStorageCapacityService.checkBatchCustomerMessage(customerIds, Collections.singletonList(userTmp.getUserId()));
            for (String s : result) {
                importResultList.add(ImportValidatorResult.error(s));
                hasError = true;
            }
        }

        if (hasError) {
            importProcess.setIsEnd(true);
            importProcess.setProgress(100.0);
            importProgressService.setProgress(importProcess);
            return Lists.newArrayList();
        }
        return customerIds;
    }

    /**
     * 分配客户后给接收人发送消息
     *
     * @param crmOpenPoolAllotReqVo 分配客户入参
     * @param user                  当前用户
     */
    private void handlerAllotCustomerSendMessage(List<CrmCustomerBase> crmCustomerBases, CrmOpenPoolAllotReqVo crmOpenPoolAllotReqVo, SecurityUserInfo user) {
        // 分管人
        List<SysUser> users = crmOpenPoolAllotReqVo.getUsers();
        // 分管人是自己 不进行消息提醒
        List<Long> otherUsers = users.stream().map(SysUser::getUserId).filter(userId -> !Objects.equals(userId, user.getUserId())).collect(Collectors.toList());

        // 构建消息推送参数
        List<String> customerCodeList = Lists.newArrayList();
        List<MessageJumpParamVo> messageJumpParamVos = Lists.newArrayList();
        for (CrmCustomerBase crmCustomerBase : crmCustomerBases) {
            customerCodeList.add(crmCustomerBase.getCustomerCode());
            messageJumpParamVos.add(new MessageJumpParamVo(crmCustomerBase.getCustomerId(), BizSourceBillTypeEnum.CUSTOMER.getValue(), crmCustomerBase.getCustomerCode(),
                    crmCustomerBase.getCreateBy()));
        }
        Object[] contentParams = {user.getRealName(), customerCodeList.size(), CharSequenceUtil.join(StrPool.COMMA, customerCodeList)};

        // 消息整合提醒
        for (Long userId : otherUsers) {
            MessagePushParam pushParam = new MessagePushParam(Collections.singleton(userId), user.getTenantId(), user.getOrgId());
            pushParam.setBodyParam(new MessageBodyParam(contentParams));
            pushParam.setMessageJumpParamVos(messageJumpParamVos);
            MessagePushUtil.asyncPushMessage(MessageKeyEnum.CRM_CUSTOMER_ALLOT_MSG, pushParam);
        }
    }

    /**
     * @param moveReqVo 公海池移动操作入参
     * @return 操作的客户数
     */
    @CrmWriteEs(operateType = CrmOperateEsTypeEnum.EDIT, fieldName = "ids", fieldType = List.class)
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> move(CrmOpenPoolMoveReqVo moveReqVo) {
        List<CrmOpenPool> crmOpenPools = baseMapper.selectList(new LambdaQueryWrapper<CrmOpenPool>()
                .select(CrmOpenPool::getCustomerId)
                .in(CrmOpenPool::getCustomerId, moveReqVo.getIds()));

        List<Long> customerIds = crmOpenPools.stream().map(CrmOpenPool::getCustomerId).toList();
        return crmBlackListService.doMove(customerIds, moveReqVo.getTarget(), moveReqVo.getReason(),
                CustomerStatusEnum.PUBLIC.getValue());

    }

    /**
     * 批量增加客户公海池原因
     *
     * @param tenantId         租户id
     * @param customerBaseList 客户及原因
     */
    public void insertBatch(Long tenantId, List<CrmCustomerBase> customerBaseList) {
        if (CollUtil.isEmpty(customerBaseList)) {
            return;
        }

        List<CrmOpenPool> insertBatchData = new ArrayList<>();
        for (CrmCustomerBase crmCustomer : customerBaseList) {
            CrmOpenPool crmOpenPool = new CrmOpenPool();
            crmOpenPool.setCustomerId(crmCustomer.getCustomerId());
            crmOpenPool.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
            crmOpenPool.setReason(crmCustomer.getFollowedUpReason());
            crmOpenPool.setTenantId(tenantId);
            crmOpenPool.setCreateTime(new Date());
            crmOpenPool.setUpdateTime(new Date());
            crmOpenPool.setId(IdWorker.getId(crmOpenPool));
            insertBatchData.add(crmOpenPool);
        }
        baseMapper.insertRecords(insertBatchData);
    }

    /**
     * 定时任务批量增加客户公海池原因
     *
     * @param tenantId         租户id
     * @param customerBaseList 客户及原因
     */
    public void insertBatchJob(Long tenantId, List<CrmCustomerBase> customerBaseList) {
        if (CollUtil.isEmpty(customerBaseList)) {
            return;
        }

        List<CrmOpenPool> insertBatchData = new ArrayList<>();
        for (CrmCustomerBase crmCustomer : customerBaseList) {
            CrmOpenPool crmOpenPool = new CrmOpenPool();
            crmOpenPool.setCustomerId(crmCustomer.getCustomerId());
            crmOpenPool.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
            crmOpenPool.setReason(crmCustomer.getFollowedUpReason());
            crmOpenPool.setTenantId(tenantId);
            crmOpenPool.setCreateTime(new Date());
            crmOpenPool.setUpdateTime(new Date());
            crmOpenPool.setCreateBy(CommonConstants.SYSTEM_BY);
            crmOpenPool.setUpdateBy(CommonConstants.SYSTEM_BY);
            crmOpenPool.setUpdateTime(new Date());
            crmOpenPool.setId(IdWorker.getId(crmOpenPool));
            insertBatchData.add(crmOpenPool);
        }
        baseMapper.insertRecords(insertBatchData);
    }

    /**
     * 公海客户是否可以查看详情
     *
     * @return 是否查看详情
     */
    public BaseResult<Boolean> viewDetail() {
        Boolean booleanValue = sysParamSettingService.getBooleanValue(
                SysParamKeyEnum.CRM_OPEN_POOL_VIEW_DETAIL, SecurityUtil.getUser().getOrgId());
        return BaseResult.ofSuccess(booleanValue);
    }

    /**
     * 获取公海可见客户id集合
     *
     * @return 公海客户id集合
     */
    public List<Long> getOpenAllUserIds() {
        // 判断获取所有的公海部门id
        SecurityUserInfo user = SecurityUtil.getUser();
        List<Long> userIds = Lists.newArrayList();
        List<Long> deptList = getAllDeptIds();
        // 根据部门集合获取客户信息
        if (CollUtil.isNotEmpty(deptList)) {
            userIds = sysDeptService.getUserIdsByDeptIds(deptList);
        }
        if (dictTypeService.selectEsEnabledDictData()) {
            // es 获取公海客户信息
            return crmOpenEsService.getOpenUserIds(userIds, user);
        }
        return baseMapper.getOpenUserIds(user.getOrgId(), userIds);
    }

    /**
     * 设置部门名称
     *
     * @param records 返回的分页数据
     */
    private void setUserDept(List<CrmOpenPoolPageVo> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        //获取客户指定部门
        List<Long> customerIds = records.stream().map(CrmOpenPoolPageVo::getCustomerId).toList();
        List<CrmOpenPoolDeptRelation> crmOpenPoolDeptRelations = deptRelationMapper.selectList(new LambdaQueryWrapper<CrmOpenPoolDeptRelation>()
                .in(CrmOpenPoolDeptRelation::getCustomerId, customerIds));
        Map<Long, List<Long>> customerIdToDeptIdsMap = new HashMap<>();
        Map<Long, SysDept> deptMap = new HashMap<>();
        if (CollUtil.isNotEmpty(crmOpenPoolDeptRelations)) {
            customerIdToDeptIdsMap = crmOpenPoolDeptRelations.stream()
                    .collect(Collectors.groupingBy(CrmOpenPoolDeptRelation::getCustomerId, Collectors.mapping(CrmOpenPoolDeptRelation::getDeptId, Collectors.toList())));
            Set<Long> deptIds = crmOpenPoolDeptRelations.stream().map(CrmOpenPoolDeptRelation::getDeptId).collect(Collectors.toSet());
            SecurityUserInfo userInfo = SecurityUtil.getUser();
            List<SysDept> sysDepts = sysDeptService.getBaseMapper().selectList(new LambdaQueryWrapper<SysDept>().in(SysDept::getDeptId, deptIds)
                    .eq(SysDept::getOrgId, userInfo.getOrgId()));
            deptMap = sysDepts.stream().collect(Collectors.toMap(SysDept::getDeptId, d -> d));
        }
        // 获取分管人id
        Set<Long> userIds = records.stream().map(CrmOpenPoolPageVo::getUserId).collect(Collectors.toSet());
        // 获取用户信息
        List<SysUser> sysUsers = sysUserService.listByIds(userIds);
        Map<Long, String> userMap = sysUsers.stream().collect(Collectors.toMap(SysUser::getUserId, SysUser::getRealName));

        // 设置数据
        for (CrmOpenPoolPageVo r : records) {
            r.setDeptList(Lists.newArrayList());
            // 设置最后的分管人
            if (StringUtils.isBlank(r.getRealName())) {
                r.setRealName(userMap.getOrDefault(r.getUserId(), StringUtil.EMPTY_STRING));
            }
            if (customerIdToDeptIdsMap.containsKey(r.getCustomerId())) {
                r.setDeptList(customerIdToDeptIdsMap.get(r.getCustomerId()).stream().map(deptMap::get).filter(Objects::nonNull).collect(Collectors.toList()));
            }
        }
    }

    /**
     * 设置部门名称
     *
     * @param records 返回的分页数据
     */
    private void setDeptName(List<CrmOpenPoolPageVo> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        //获取客户指定部门
        List<Long> customerIds = records.stream().map(CrmOpenPoolPageVo::getCustomerId).toList();
        List<CrmOpenPoolDeptRelation> crmOpenPoolDeptRelations = deptRelationMapper.selectList(new LambdaQueryWrapper<CrmOpenPoolDeptRelation>()
                .in(CrmOpenPoolDeptRelation::getCustomerId, customerIds));
        if (CollUtil.isNotEmpty(crmOpenPoolDeptRelations)) {
            Map<Long, List<Long>> customerIdToDeptIdsMap = crmOpenPoolDeptRelations.stream()
                    .collect(Collectors.groupingBy(CrmOpenPoolDeptRelation::getCustomerId, Collectors.mapping(CrmOpenPoolDeptRelation::getDeptId, Collectors.toList())));
            Set<Long> deptIds = crmOpenPoolDeptRelations.stream().map(CrmOpenPoolDeptRelation::getDeptId).collect(Collectors.toSet());
            SecurityUserInfo userInfo = SecurityUtil.getUser();
            List<SysDept> sysDepts = sysDeptService.getBaseMapper().selectList(new LambdaQueryWrapper<SysDept>().in(SysDept::getDeptId, deptIds)
                    .eq(SysDept::getOrgId, userInfo.getOrgId()));
            Map<Long, SysDept> deptMap = sysDepts.stream().collect(Collectors.toMap(SysDept::getDeptId, d -> d));
            for (CrmOpenPoolPageVo r : records) {
                // 设置部门信息
                if (customerIdToDeptIdsMap.containsKey(r.getCustomerId())) {
                    r.setDeptList(customerIdToDeptIdsMap.get(r.getCustomerId()).stream().map(deptMap::get).filter(Objects::nonNull).collect(Collectors.toList()));
                }
            }
        }
    }

    /**
     * 物理删除
     *
     * @param customerIds 客户id集合
     */
    public void physicsDeleteByCustomerIds(List<Long> customerIds) {
        if (CollUtil.isEmpty(customerIds)) {
            return;
        }
        baseMapper.deleteByCustomerIds(customerIds);
    }

    /**
     * 设置公海查询范围搜索
     *
     * @param crmOpenPoolReqVo 查询条件
     */
    public void setRange(CrmOpenPoolQueryReqVo crmOpenPoolReqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 高级搜索联系时间筛选 rangeType 换算（列表/漏斗/批量共用本入口，幂等仅首次生效）
        CustomerFilterRangeTypeEnum.resolvePeriod(crmOpenPoolReqVo.getContactTimeFilter());
        crmOpenPoolReqVo.setOrgId(user.getOrgId());
        //根据权限过滤可见部门列表（包含子部门）
        List<Long> deptList = getAllDeptIds();
        if (CollUtil.isNotEmpty(deptList)) {
            if (CollUtil.isNotEmpty(crmOpenPoolReqVo.getDeptIds())) {
                List<Long> selectDeptIds = crmOpenPoolReqVo.getDeptIds();
                //此处理论上取两个集合的交集，但是以为预选的部门只可能为权限下的部门，因此此处制作过滤处理即可
                crmOpenPoolReqVo.setDeptIds(selectDeptIds.stream().filter(deptList::contains).collect(Collectors.toList()));
            } else {
                crmOpenPoolReqVo.setDeptIds(deptList);
            }
        }
        // 高级搜索设置条件
        setAdvancedValue(crmOpenPoolReqVo);
        // 时间处理
        if (Objects.nonNull(crmOpenPoolReqVo.getEndDate())) {
            crmOpenPoolReqVo.setEndDate(DateUtils.addDays(crmOpenPoolReqVo.getEndDate(), NumberConstants.INTEGER_ONE));
        }
        // 设置语言版本
        crmOpenPoolReqVo.setLang(UserLocaleContextHolder.getLocale().getLanguage());
    }

    /**
     * 高级搜索默认值设置
     *
     * @param crmOpenPoolReqVo 高级搜索条件
     */
    private void setAdvancedValue(CrmOpenPoolQueryReqVo crmOpenPoolReqVo) {
        List<CrmPageAdvancedConditionVo> advancedList = crmOpenPoolReqVo.getAdvancedList();
        if (CollUtil.isEmpty(advancedList)) {
            return;
        }
        CrmAdvancedConditionUtil.normalizeKeywordValues(advancedList);
        List<CrmPageAdvancedConditionVo> advancedDetail = Lists.newArrayList();
        List<CrmPageAdvancedConditionVo> advancedBase = Lists.newArrayList();
        for (CrmPageAdvancedConditionVo crmPageAdvancedConditionVo : advancedList) {
            Integer key = crmPageAdvancedConditionVo.getKey();
            // 条件：0-包含，1-不包含，2-介于，3-小于，4-大于，5-小于等于，6-大于等于
            if (CollUtil.isEmpty(crmPageAdvancedConditionVo.getValue())) {
                continue;
            }
            // 字段：0-客户编码，1-成交状态，2-跟进状态，3-客户来源，4-客户等级，5-客户类型，6-业务类型，7-分管人，
            // 8-地理区域，9-国家，10-城市，11-创建人，12-关注产品，13-关注行业，14-联系时间
            switch (key) {
                case 0, 1, 2, 3, 4, 5, 6, 11 -> advancedBase.add(crmPageAdvancedConditionVo);
                case 8, 9, 10, 12 -> advancedDetail.add(crmPageAdvancedConditionVo);
                case 13 -> crmOpenPoolReqVo.setAdvancedIndustry(crmPageAdvancedConditionVo);
                case 14 -> advancedBase.add(crmPageAdvancedConditionVo);
                default -> log.error("高级搜索字段异常：{}", crmPageAdvancedConditionVo);
            }
        }
        crmOpenPoolReqVo.setAdvancedDetail(advancedDetail);
        crmOpenPoolReqVo.setAdvancedBase(advancedBase);
    }


    /**
     * 校验客户是否在可领取的范围之内
     *
     * @param crmCustomerBases 客户信息
     * @return 不可领取的时间
     */
    private List<String> unReceiveCheck(List<CrmCustomerBase> crmCustomerBases) {
        List<String> unReceive = new ArrayList<>(crmCustomerBases.size());
        SecurityUserInfo user = SecurityUtil.getUser();

        // 如果为0表示 可以随时领取客户
        int pickDay = crmChargeUserService.getPickDay(user.getOrgId(), user.getTenantId());
        if (pickDay == NumberConstants.ZERO) {
            return unReceive;
        }
        List<Long> customerIds = crmCustomerBases.stream().map(CrmCustomerBase::getCustomerId).collect(Collectors.toList());
        List<CrmChargeUser> crmChargeUserList = crmChargeUserService.selectReleasedByCustomerIds(customerIds);
        Map<Long, List<CrmChargeUser>> cutomerChargerMap = crmChargeUserList.stream().collect(Collectors.groupingBy(CrmChargeUser::getCustomerId));
        for (CrmCustomerBase crmCustomerBase : crmCustomerBases) {
            List<CrmChargeUser> chargeUsers = cutomerChargerMap.getOrDefault(crmCustomerBase.getCustomerId(), new ArrayList<>());
            Map<Long, Date> collect = chargeUsers.stream()
                    .filter(us -> Objects.nonNull(us.getReleaseDate()))
                    .collect(Collectors.toMap(CrmChargeUser::getUserId, CrmChargeUser::getReleaseDate));
            Date date = collect.get(user.getUserId());
            if (Objects.nonNull(date)) {
                int compare = DateUtil.compare(DateUtils.addDays(date, pickDay), new Date());
                if (compare > 0) {
                    unReceive.add(crmCustomerBase.getCustomerName());
                }
            }
        }
        return unReceive;
    }

    /**
     * 获取客户信息
     *
     * @param ids 客户id
     * @return 客户信息
     */
    private List<CrmCustomerBase> getCrmCustomerBases(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return CollUtil.newArrayList();
        }
        // 分批查询 crm_open_pool
        List<CrmOpenPool> openPools = new ArrayList<>();
        for (List<Long> batchIds : Lists.partition(ids, NumberConstants.ONE_THOUSAND)) {
            List<CrmOpenPool> batchResult = baseMapper.selectList(new LambdaQueryWrapper<CrmOpenPool>()
                    .select(CrmOpenPool::getCustomerId)
                    .in(CrmOpenPool::getCustomerId, batchIds));
            if (CollUtil.isNotEmpty(batchResult)) {
                openPools.addAll(batchResult);
            }
        }
        List<Long> customerIds = openPools.stream().map(CrmOpenPool::getCustomerId).toList();
        if (CollUtil.isEmpty(customerIds)) {
            return CollUtil.newArrayList();
        }
        return crmCustomerBaseService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<CrmCustomerBase>()
                        .in(CrmCustomerBase::getCustomerId, customerIds)
                        .eq(CrmCustomerBase::getCustomerStatus, CustomerStatusEnum.PUBLIC.getValue()));
    }

    /**
     * 设置未联系天数
     *
     * @param records 页面展示数据
     */
    private void setDaysNotContacted(List<CrmOpenPoolPageVo> records) {
        records.forEach(r -> {
            if (Objects.nonNull(r.getContactTime())) {
                r.setDaysNotContacted(DateUtil.between(new Date(), r.getContactTime(), DateUnit.DAY));
            }
        });
    }

    private void setCustomerTags(List<CrmOpenPoolPageVo> crmCustomerListVoPage) {
        List<Long> customerIds = crmCustomerListVoPage.stream().map(CrmOpenPoolPageVo::getCustomerId).toList();
        List<CrmCustomerTag> crmCustomerTags = crmCustomerTagService.getCustomerTagsByCustomerIds(customerIds);
        if (CollUtil.isEmpty(crmCustomerTags)) {
            return;
        }
        Map<Long, List<CrmCustomerTag>> customerTagMap = crmCustomerTags.stream()
                .collect(Collectors.groupingBy(CrmCustomerTag::getCustomerId));
        for (CrmOpenPoolPageVo crmCustomerListVo : crmCustomerListVoPage) {
            if (customerTagMap.containsKey(crmCustomerListVo.getCustomerId())) {
                crmCustomerListVo.setCustomerTags(customerTagMap.get(crmCustomerListVo.getCustomerId()));
            }
        }
    }

    /**
     * 按公海列表当前查询条件解析命中的全部客户id
     *
     * <p>与公海列表分页、批量修改「修改全部」共用同一套数据范围和权限口径，
     * 供同步邮件等按范围批量处理的任务复用。</p>
     *
     * @param crmOpenPoolReqVo 公海列表查询条件
     * @return 命中的客户id，无数据时返回空集合
     */
    public List<Long> resolveCustomerIdsByCondition(CrmOpenPoolQueryReqVo crmOpenPoolReqVo) {
        setRange(crmOpenPoolReqVo);
        List<Long> customerIds = baseMapper.selectOpenPoolCustomerId(crmOpenPoolReqVo);
        return Objects.isNull(customerIds) ? Collections.emptyList() : customerIds;
    }

    /**
     * 查询数量并缓存到redis中
     *
     * @param crmOpenPoolReqVo 请求参数
     * @return {@link BaseResult }<{@link Long }>
     */
    public BaseResult<Long> batchEditCount(CrmOpenPoolQueryReqVo crmOpenPoolReqVo) {
        // 设置公海客户可查询范围信息
        setRange(crmOpenPoolReqVo);
        if (ObjectUtil.equals(crmOpenPoolReqVo.getEditType(), NumberConstants.INTEGER_TWO)) {
            crmOpenPoolReqVo.setCustomerIds(null);
        }
        List<Long> customerIds = baseMapper.selectOpenPoolCustomerId(crmOpenPoolReqVo);
        if (CollUtil.isEmpty(customerIds)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_SELECTED_DATA_NOT_EXIST);
        }
        if (ObjectUtil.equals(crmOpenPoolReqVo.getEditType(), NumberConstants.INTEGER_ONE)
                && crmOpenPoolReqVo.getCustomerIds().size() != customerIds.size()) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_LIST_CHANGED);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        // 尝试加锁
        String lockKey = RedisLockKeyEnum.BATCH_MODIFY_OPEN_CRM_LOCK.getRealKey(user.getOrgId(), user.getUserId());
        Boolean tryLock = RedisUtil.tryLock(lockKey, 1, NumberConstants.HALF_HOURS_SECONDS, TimeUnit.SECONDS);
        if (!tryLock) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_LIST_BATCH_MODIFYING);
        }
        try {
            // 缓存到redis中
            String key = crmOpenPoolReqVo.getOperateType() == 1 ?
                    RedisDataKeyEnum.OPEN_CRM_BATCH_UPDATE.getRealKey(user.getTenantId(), user.getOrgId(), user.getUserId(), crmOpenPoolReqVo.getEditId())
                    : RedisDataKeyEnum.OPEN_CRM_BATCH_ALLOT.getRealKey(user.getTenantId(), user.getOrgId(), user.getUserId(), crmOpenPoolReqVo.getEditId());
            if (RedisUtil.hasKey(key)) {
                RedisUtil.delete(key);
            }
            log.info("错了--- key:{}", key);
            RedisUtil.listRightPushAll(key, customerIds);
            RedisUtil.setExpireByKey(key, RedisDataKeyEnum.OPEN_CRM_BATCH_UPDATE.getExpire());
            return BaseResult.ofSuccess((long) customerIds.size());
        } finally {
            RedisUtil.unlock(lockKey, 1);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> modifyField(CrmCustomerModifyFieldVo modifyFieldVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 尝试加锁
        String lockKey = RedisLockKeyEnum.BATCH_MODIFY_OPEN_CRM_LOCK.getRealKey(user.getOrgId(), user.getUserId());
        Boolean tryLock = RedisUtil.tryLock(lockKey, 1, NumberConstants.HALF_HOURS_SECONDS, TimeUnit.SECONDS);
        if (!tryLock) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_LIST_BATCH_MODIFYING);
        }
        ImportProcess importProcess = importProgressService.start();
        // 执行异步批量修改
        threadPoolTaskExecutor.execute(() -> {
            TransactionStatus status = transactionManager.getTransaction(transactionDefinition);
            HuakeSecurityContextHolder.setContext(user);
            // 从缓存中取出要修改的数据
            String key = RedisDataKeyEnum.OPEN_CRM_BATCH_UPDATE.getRealKey(user.getTenantId(), user.getOrgId(), user.getUserId(), modifyFieldVo.getEditId());
            try {
                if (!RedisUtil.hasKey(key)) {
                    throw new ServiceException(CustomerErrorCode.CUSTOMER_LIST_CHANGED);
                }
                List<Long> customerIds = new ArrayList<>();
                List<Long> element;
                while (CollUtil.isNotEmpty(element = RedisUtil.listLeftPop(key, NumberConstants.ONE_THOUSAND))) {
                    customerIds.addAll(element);
                    // 检查公海客户可查询范围信息
                    if (checkOpenPoolCount(element)) {
                        throw new ServiceException(CustomerErrorCode.CUSTOMER_LIST_CHANGED);
                    }
                }
                if (CollUtil.isEmpty(customerIds)) {
                    throw new ServiceException(CustomerErrorCode.CUSTOMER_LIST_CHANGED);
                }
                importProcess.setProgress(50.0);
                importProgressService.setProgress(importProcess);
                Date start = new Date();
                log.info("异步批量更新公海客户信息开始:{}", start);
                for (int i = 0; i < customerIds.size(); i += NumberConstants.ONE_THOUSAND) {
                    int endIndex = Math.min(i + NumberConstants.ONE_THOUSAND, customerIds.size());
                    List<Long> batchCustomerIds = customerIds.subList(i, endIndex);
                    crmCustomerBaseTwoService.doModifyField(batchCustomerIds, modifyFieldVo);
                }
                importProcess.setImportStatus(true);
                importProcess.setProgress(100.0);
                importProgressService.setProgress(importProcess);
                log.info("异步批量更新公海客户信息总时间:{}s", DateUtil.between(DateUtil.date(), start, DateUnit.SECOND));
                transactionManager.commit(status);
            } catch (Exception e) {
                log.error("open crm batch modifyField exception：{}", e.getMessage());
                transactionManager.rollback(status);
            } finally {
                // 删除数据
                RedisUtil.delete(key);
                // 释放锁
                RedisUtil.unlock(lockKey, 1);
                HuakeSecurityContextHolder.clearContext();
                // 结束任务
                importProgressService.endProgress(importProcess);
            }
        });
        return BaseResult.ofSuccess(importProcess);
    }

    @Transactional(rollbackFor = Exception.class)
    public void batchModifyDept(List<Long> customerIds, List<Long> deptIds) {
        //删除该客户之前绑定的部门信息
        baseMapper.deleteDeptRelationsByCustomerIds(customerIds);
        //重新新增相关数据
        List<CrmOpenPoolDeptRelation> insertList = customerIds.stream()
                .flatMap(customerId -> deptIds.stream()
                        .map(deptId -> {
                            CrmOpenPoolDeptRelation relation = new CrmOpenPoolDeptRelation();
                            relation.setId(IdWorker.getId());
                            relation.setCustomerId(customerId);
                            relation.setDeptId(deptId);
                            return relation;
                        }))
                .collect(Collectors.toList());
        baseMapper.batchInsertDeptRelations(insertList);
    }

    /**
     * 释放后更新客户关联部门信息
     *
     * @param customerLastUserIdMap 客户id-最后分管人id
     */
    public void updateCustomerRelationDeptsAfterRelease(Map<Long, Long> customerLastUserIdMap, Long orgId) {
        log.info("更新客户部门，客户及分管人id============================{}", JSON.toJSONString(customerLastUserIdMap));
        if (CollUtil.isNotEmpty(customerLastUserIdMap)) {
            List<SysUserDeptRespVo> userDeptByUserIds = sysDeptService.getUserDeptByUserIds(orgId, new HashSet<>(customerLastUserIdMap.values()));
            Map<Long, List<SysDept>> userDeptsMap = userDeptByUserIds.stream().collect(Collectors.toMap(SysUserDeptRespVo::getUserId, SysUserDeptRespVo::getDepts));
            List<CrmOpenPoolDeptRelation> list = new ArrayList<>();
            for (Map.Entry<Long, Long> longLongEntry : customerLastUserIdMap.entrySet()) {
                Long customerId = longLongEntry.getKey();
                Long lastUserId = longLongEntry.getValue();
                if (userDeptsMap.containsKey(lastUserId) && CollUtil.isNotEmpty(userDeptsMap.get(lastUserId))) {
                    List<SysDept> userDepts = userDeptsMap.getOrDefault(lastUserId, new ArrayList<>());
                    for (SysDept userDept : userDepts) {
                        CrmOpenPoolDeptRelation relation = new CrmOpenPoolDeptRelation();
                        relation.setId(IdWorker.getId());
                        relation.setCustomerId(customerId);
                        relation.setDeptId(userDept.getDeptId());
                        list.add(relation);
                    }
                }
            }
            log.info("更新客户部门，客户及部门id============================{}", JSON.toJSONString(list));
            if (CollUtil.isNotEmpty(list)) {
                baseMapper.batchInsertDeptRelations(list);
            }
        }
    }

    /**
     * 检查公海客户数量
     *
     * @param customerIds 客户id集合
     * @return boolean
     */
    private boolean checkOpenPoolCount(List<Long> customerIds) {
        CrmOpenPoolQueryReqVo crmOpenPoolReqVo = new CrmOpenPoolQueryReqVo();
        setRange(crmOpenPoolReqVo);
        crmOpenPoolReqVo.setCustomerIds(customerIds);
        Long openPoolCount = baseMapper.selectOpenPoolCount(crmOpenPoolReqVo);
        return Objects.isNull(openPoolCount) || openPoolCount != customerIds.size();
    }


    public boolean isCustomerBuiltAndInOpenPool(Long customerId) {
        // 判断客户是否已建档
        CrmCustomerBase customerBase = crmCustomerBaseService.getOne(new LambdaQueryWrapper<CrmCustomerBase>()
                .eq(CrmCustomerBase::getCustomerId, customerId));
        if (customerBase == null) {
            return false;
        }

        // 判断客户是否在公海池
        CrmOpenPool openPool = baseMapper.selectOne(new LambdaQueryWrapper<CrmOpenPool>()
                .eq(CrmOpenPool::getCustomerId, customerId));
        return openPool != null;
    }

    /**
     * 分配客户
     *
     * @param allotImportCustomer 分配客户
     * @param user                当前操作人
     */
    @Transactional(rollbackFor = Exception.class)
    public void allotImportCustomer(Collection<CrmCustomerBaseImportVo> allotImportCustomer, SecurityUserInfo user) {
        if (CollUtil.isEmpty(allotImportCustomer)) {
            log.info("分配客户为空");
            return;
        }
        List<Long> customerIds = allotImportCustomer.stream().map(CrmCustomerBase::getCustomerId).toList();
        //将客户状态变为正常状态
        crmCustomerBaseService.update(new CrmCustomerBase(), new LambdaUpdateWrapper<CrmCustomerBase>()
                .in(CrmCustomerBase::getCustomerId, customerIds)
                .set(CrmCustomerBase::getCustomerStatus, CustomerStatusEnum.NORMAL.getValue())
        );
        //删除公海池表中该客户的数据
        baseMapper.delete(new LambdaQueryWrapper<CrmOpenPool>()
                .in(CrmOpenPool::getCustomerId, customerIds));
        // 删除公海客户与部门的绑定关系
        baseMapper.deleteDeptRelationsByCustomerIds(customerIds);
        // 物理删除原有的客户分管人
        crmChargeUserService.deleteChargeUserByCustomerIds(customerIds, user.getOrgId());
        // 保存分配记录
        List<CrmOperationRecord> crmOperationRecords = new ArrayList<>();
        // 批量发送消息
        Map<Long, List<CrmCustomerBaseImportVo>> sendCustomerMap = new HashMap<>();
        // 批量保存的客户分管人
        List<CrmChargeUser> insertBatch = new ArrayList<>();
        for (CrmCustomerBaseImportVo crmCustomerBaseImportVo : allotImportCustomer) {
            List<CrmChargeUserVo> crmChargeUserList = crmCustomerBaseImportVo.getCrmChargeUserList();
            if (CollUtil.isEmpty(crmChargeUserList)) {
                continue;
            }
            for (CrmChargeUserVo crmChargeUserVo : crmChargeUserList) {
                CrmOperationRecord r = new CrmOperationRecord();
                r.setCustomerId(crmCustomerBaseImportVo.getCustomerId());
                r.setCustomerCode(crmCustomerBaseImportVo.getCustomerCode());
                r.setUserId(user.getUserId());
                r.setUserName(user.getRealName());
                r.setTypeValue(OperateTypeEnum.ALLOT.getValue());
                r.setType(OperateTypeEnum.ALLOT.getOperateType());
                r.setReason("分配给" + crmChargeUserVo.getUserName());
                r.setOperationTime(new Date());
                r.setOrgId(user.getOrgId());
                r.setTenantId(user.getTenantId());
                r.setId(IdWorker.getId(r));
                crmOperationRecords.add(r);
                Long chargeUserId = crmChargeUserVo.getUserId();
                // 分管人是自己的不通知
                if (chargeUserId.equals(user.getUserId())) {
                    continue;
                }
                if (sendCustomerMap.containsKey(chargeUserId)) {
                    sendCustomerMap.get(chargeUserId).add(crmCustomerBaseImportVo);
                } else {
                    sendCustomerMap.put(chargeUserId, Lists.newArrayList(crmCustomerBaseImportVo));
                }
            }
            insertBatch.addAll(crmChargeUserList);
        }
        // 批量保存客户分管人
        crmChargeUserService.saveAll(insertBatch);
        // 批量保存分配记录
        crmOperationRecordLogService.insertBatch(crmOperationRecords);
        // 分配客户消息通知
        // 合并构建消息推送参数
        for (Map.Entry<Long, List<CrmCustomerBaseImportVo>> entry : sendCustomerMap.entrySet()) {
            Long userId = entry.getKey();
            List<CrmCustomerBaseImportVo> crmCustomerBases = entry.getValue();
            List<String> customerCodeList = Lists.newArrayList();
            List<MessageJumpParamVo> messageJumpParamVos = Lists.newArrayList();
            for (CrmCustomerBase crmCustomerBase : crmCustomerBases) {
                customerCodeList.add(crmCustomerBase.getCustomerCode());
                messageJumpParamVos.add(new MessageJumpParamVo(crmCustomerBase.getCustomerId(), BizSourceBillTypeEnum.CUSTOMER.getValue(), crmCustomerBase.getCustomerCode(),
                        crmCustomerBase.getCreateBy()));
            }
            Object[] contentParams = {user.getRealName(), customerCodeList.size(), CharSequenceUtil.join(StrPool.COMMA, customerCodeList)};
            MessagePushParam pushParam = new MessagePushParam(Collections.singleton(userId), user.getTenantId(), user.getOrgId());
            pushParam.setBodyParam(new MessageBodyParam(contentParams));
            pushParam.setMessageJumpParamVos(messageJumpParamVos);
            MessagePushUtil.asyncPushMessage(MessageKeyEnum.CRM_CUSTOMER_ALLOT_MSG, pushParam);
        }
    }

    /**
     * 获取开启公海客户邮件跟进参数
     *
     * @return {@link BaseResult }<{@link Object }>
     */
    public BaseResult<Object> getEnableMailFollowParam() {
        Boolean booleanValue = sysParamSettingService.getBooleanValue(
                SysParamKeyEnum.IS_ENABLE_OPEN_CRM_MAIL_FOLLOW, SecurityUtil.getUser().getOrgId());
        return BaseResult.ofSuccess(booleanValue);
    }
}
