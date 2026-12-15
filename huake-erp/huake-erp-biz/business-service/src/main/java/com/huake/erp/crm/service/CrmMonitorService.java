package com.huake.erp.crm.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUnit;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.ImportProcess;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.service.ImportProgressService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.msg.ImportValidatorResult;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.RecordTimeUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.dao.CrmMonitorMapper;
import com.huake.erp.crm.dao.CrmOpenPoolDeptRelationMapper;
import com.huake.erp.crm.entity.CrmChargeUser;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.entity.CrmOpenPoolDeptRelation;
import com.huake.erp.crm.enums.CustomerStatusEnum;
import com.huake.erp.crm.service.es.CrmMonitorEsService;
import com.huake.erp.crm.vo.req.CrmCustomerBaseDynamicDataPageSelVo;
import com.huake.erp.crm.vo.req.CrmCustomerHandoverVo;
import com.huake.erp.crm.vo.req.CrmCustomerModifyFieldVo;
import com.huake.erp.crm.vo.resp.CrmChargeUserVo;
import com.huake.erp.crm.vo.resp.CrmCustomerListVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.enums.RedisDataKeyEnum;
import com.huake.erp.model.base.enums.RedisLockKeyEnum;
import com.huake.erp.model.base.msg.CustomerErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysDictTypeService;
import com.huake.erp.user.vo.resp.SysUserDeptRespVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.DefaultTransactionDefinition;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 监管客户处理类
 *
 * @author heyangyang
 * @since 2024-05-21
 */
@Slf4j
@Service
public class CrmMonitorService extends ServiceImpl<CrmMonitorMapper, CrmCustomerBase> {

    @Resource
    private CrmCustomerBaseService crmCustomerBaseService;
    @Resource
    private CrmChargeUserService crmChargeUserService;
    @Resource
    private SysDeptService sysDeptService;
    @Resource
    private CrmMonitorEsService crmMonitorEsService;
    @Resource
    private CrmOpenPoolService openPoolService;
    @Resource
    private CrmOpenPoolDeptRelationMapper openPoolDeptRelationMapper;
    @Resource
    private CrmCustomerBaseTwoService crmCustomerBaseTwoService;
    @Resource
    private CrmOpenPoolService crmOpenPoolService;
    @Resource
    private SysDictTypeService dictTypeService;
    @Resource(name = "virThreadPoolExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    @Resource
    private DataSourceTransactionManager transactionManager;
    @Resource
    private DefaultTransactionDefinition transactionDefinition;
    @Resource
    private ImportProgressService importProgressService;

    /**
     * 设置客户所属团队
     *
     * @param records     返回数据
     * @param userDeptMap 用户所属团队信息
     */
    private static void dealPrivateData(List<CrmCustomerListVo> records, Map<Long, List<SysDept>> userDeptMap) {
        for (CrmCustomerListVo r : records) {
            r.setDeptList(Lists.newArrayList());
            // 非私海以及监管客户 无部门信息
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
            r.setDeptList(allDeptList);
        }
    }

    /**
     * 设置监管查询范围搜索
     *
     * @return 是否返回数据 不为空直接返回 空 往下查询
     */
    private void setOpenRange(CrmCustomerBaseDynamicDataPageSelVo selVo) {
        //根据权限过滤可见部门列表（包含子部门）
        List<Long> deptList = openPoolService.getAllDeptIds();
        selVo.setOpenPoolAuthDeptIds(deptList);

        crmCustomerBaseService.setParamUserIds(selVo);
    }

    /**
     * 设置分管人信息
     *
     * @param records 返回的分页数据
     */
    private void setCrmChargeUser(List<CrmCustomerListVo> records) {
        // 私海+监管 分管人获取
        List<Long> ids = records.stream()
                .filter(r -> Arrays.asList(CustomerStatusEnum.NORMAL.getValue(),
                        CustomerStatusEnum.PUBLIC.getValue()).contains(r.getCustomerStatus()))
                .map(CrmCustomerListVo::getCustomerId)
                .toList();

        if (CollUtil.isEmpty(ids)) {
            return;
        }

        Map<Long, List<CrmChargeUserVo>> crmChargeUserCustomIdMap =
                crmChargeUserService.getCrmChargeUserIgnoreDeleteByCustomIds(ids)
                        .stream().collect(Collectors.groupingBy(CrmChargeUserVo::getCustomerId));
        if (CollUtil.isNotEmpty(ids)) {
            records.forEach(o -> {
                        List<CrmChargeUserVo> list = crmChargeUserCustomIdMap.getOrDefault(o.getCustomerId(), new ArrayList<>())
                                .stream().filter(custom -> Objects.equals(custom.getDeleteFlag(), NormalDeleteEnum.NORMAL.getKey()))
                                .toList();
                        o.setChargeUsers(list);
                    }
            );
        }
    }

    /**
     * 监管客户分页查询
     *
     * @param pageSel 分页查询条件
     * @return 分页查询结果
     */
    public BaseResult<Page<CrmCustomerListVo>> page(CrmCustomerBaseDynamicDataPageSelVo pageSel) {
        crmCustomerBaseTwoService.setPageParam(pageSel);
        // 设置用户
        setOpenRange(pageSel);
        // es 处理
        if (dictTypeService.selectEsEnabledDictData()) {
            return crmMonitorEsService.page(pageSel);
        }
        Page<CrmCustomerListVo> page = new Page<>(pageSel.getPageNum(),
                pageSel.getPageSize());
        Page<CrmCustomerListVo> crmCustomerListVoPage = baseMapper.page(page, pageSel);
        List<CrmCustomerListVo> records = crmCustomerListVoPage.getRecords();
        RecordTimeUtil.stop();
        RecordTimeUtil.start("客户列表填充数据");
        // 私海
        crmCustomerBaseService.handlerPageResult(records);
        setCrmChargeUser(records);
        RecordTimeUtil.stop();
        // 全部客户获取客户部门信息
        RecordTimeUtil.start("填充客户部门信息");
        setDeptName(records);
        RecordTimeUtil.stop();
        CrmCommonParamService.handlerReleaseData(pageSel.getReleaseHighSea(), crmCustomerListVoPage.getRecords());
        // 设置收藏信息
        crmCustomerBaseService.setFavourite(records);
        RecordTimeUtil.printAndClear();
        return BaseResult.ofSuccess(crmCustomerListVoPage);
    }

    /**
     * 设置客户列表所属团队 当前组织的第一个团队名称
     *
     * @param records 客户分页列表数据
     */
    private void setDeptName(List<CrmCustomerListVo> records) {
        Set<List<CrmChargeUserVo>> users = records.stream()
                .filter(o -> Objects.equals(CustomerStatusEnum.NORMAL.getValue(), o.getCustomerStatus()))
                .map(CrmCustomerListVo::getChargeUsers)
                .collect(Collectors.toSet());
        if (CollUtil.isNotEmpty(users)) {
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
            dealPrivateData(records, userDeptMap);
        }

        Set<Long> openSeaCustomerIds = records.stream()
                .filter(o -> Objects.equals(CustomerStatusEnum.PUBLIC.getValue(), o.getCustomerStatus()))
                .map(CrmCustomerListVo::getCustomerId)
                .collect(Collectors.toSet());
        if (CollUtil.isNotEmpty(openSeaCustomerIds)) {
            List<CrmOpenPoolDeptRelation> deptRelations = openPoolDeptRelationMapper.selectList(new LambdaQueryWrapper<CrmOpenPoolDeptRelation>()
                    .in(CrmOpenPoolDeptRelation::getCustomerId, openSeaCustomerIds));
            if (CollUtil.isNotEmpty(deptRelations)) {
                List<Long> deptIds = deptRelations.stream().map(CrmOpenPoolDeptRelation::getDeptId).distinct().toList();
                List<SysDept> deptList = sysDeptService.listByIds(deptIds);
                Map<Long, List<CrmOpenPoolDeptRelation>> deptRelateMap = deptRelations.stream()
                        .collect(Collectors.groupingBy(CrmOpenPoolDeptRelation::getCustomerId));
                dealOpenSeaData(records, deptList, deptRelateMap);
            }
        }
    }

    private void dealOpenSeaData(List<CrmCustomerListVo> records, List<SysDept> deptList, Map<Long, List<CrmOpenPoolDeptRelation>> deptRelateMap) {
        for (CrmCustomerListVo r : records) {
            if (!Objects.equals(CustomerStatusEnum.PUBLIC.getValue(), r.getCustomerStatus())) {
                continue;
            }
            List<CrmOpenPoolDeptRelation> deptRelations = deptRelateMap.getOrDefault(r.getCustomerId(), Lists.newArrayList());
            if (CollUtil.isEmpty(deptRelations)) {
                continue;
            }
            List<Long> deptIds = deptRelations.stream().map(CrmOpenPoolDeptRelation::getDeptId).toList();
            r.setDeptList(deptList.stream().filter(dept -> deptIds.contains(dept.getDeptId())).toList());
        }
    }

    public BaseResult<List<SysDept>> monitorDept(CrmCustomerBaseDynamicDataPageSelVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long orgId = user.getOrgId();
        reqVo.setOrgId(orgId);
        Set<SysDept> deptByUserIds = new HashSet<>();
        List<Long> userIds = baseMapper.getPrivateUserIds(reqVo);
        if (CollUtil.isNotEmpty(userIds)) {
            deptByUserIds.addAll(sysDeptService.getDeptByUserIds(orgId, userIds));
        }
        reqVo.setDeptIds(crmOpenPoolService.getAllDeptIds());
        List<Long> openSeaDeptIds = baseMapper.openSeaDepts(reqVo);
        if (CollUtil.isNotEmpty(openSeaDeptIds)) {
            deptByUserIds.addAll(sysDeptService.listByIds(openSeaDeptIds));
        }
        List<SysDept> sysDepts = deptByUserIds.stream()
                .filter(SysDeptService.distinctByDeptId(SysDept::getDeptId))
                .toList();
        return BaseResult.ofSuccess(sysDepts);
    }

    /**
     * 批量修改
     *
     * @param modifyFieldVo 修改字段
     * @return {@link BaseResult }<{@link Object }>
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> modifyField(CrmCustomerModifyFieldVo modifyFieldVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 尝试加锁
        String lockKey = RedisLockKeyEnum.BATCH_MODIFY_CRM_LOCK.getRealKey(user.getOrgId(), user.getUserId());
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
            String key = RedisDataKeyEnum.MONITOR_CRM_BATCH_UPDATE.getRealKey(user.getTenantId(), user.getOrgId(), user.getUserId(), modifyFieldVo.getEditId());
            try {
                if (!RedisUtil.hasKey(key)) {
                    throw new ServiceException(CustomerErrorCode.CUSTOMER_LIST_CHANGED);
                }
                List<Long> customerIds = new ArrayList<>();
                List<Long> element;
                while (CollUtil.isNotEmpty(element = RedisUtil.listLeftPop(key, NumberConstants.ONE_THOUSAND))) {
                    customerIds.addAll(element);
                    // 检查监管客户可查询范围信息
                    if (checkMonitorCount(element)) {
                        throw new ServiceException(CustomerErrorCode.CUSTOMER_LIST_CHANGED);
                    }
                }
                if (CollUtil.isEmpty(customerIds)) {
                    throw new ServiceException(CustomerErrorCode.CUSTOMER_LIST_CHANGED);
                }
                importProcess.setProgress(50.0);
                importProgressService.setProgress(importProcess);
                Date start = new Date();
                log.info("异步批量更新监管客户信息开始:{}", start);
                for (int i = 0; i < customerIds.size(); i += NumberConstants.ONE_THOUSAND) {
                    int endIndex = Math.min(i + NumberConstants.ONE_THOUSAND, customerIds.size());
                    List<Long> batchCustomerIds = customerIds.subList(i, endIndex);
                    crmCustomerBaseTwoService.doModifyField(batchCustomerIds, modifyFieldVo);
                }
                importProcess.setImportStatus(true);
                importProcess.setProgress(100.0);
                importProgressService.setProgress(importProcess);
                log.info("异步批量更新监管客户信息总时间:{}s", DateUtil.between(DateUtil.date(), start, DateUnit.SECOND));
                transactionManager.commit(status);
            } catch (Exception e) {
                log.error("monitor crm batch modifyField exception：{}", e.getMessage());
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

    public BaseResult<Long> batchEditCount(CrmCustomerBaseDynamicDataPageSelVo pageSelVo) {
        // 设置监管客户可查询范围信息
        crmCustomerBaseTwoService.setPageParam(pageSelVo);
        setOpenRange(pageSelVo);
        if (ObjectUtil.equals(pageSelVo.getEditType(), NumberConstants.INTEGER_TWO)) {
            pageSelVo.setCustomerIds(null);
        }
        List<Long> customerIds = baseMapper.selectMonitorCustomerId(pageSelVo);
        if (CollUtil.isEmpty(customerIds)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_SELECTED_DATA_NOT_EXIST);
        }
        // 如果是交接，需要校验交接的客户是否都是私海客户
        if (pageSelVo.getOperateType().equals(NumberConstants.INTEGER_TWO)) {
            List<Long> privateCustomerIds = baseMapper.selectMonitorChangeCustomerId(pageSelVo);
            if (CollUtil.isNotEmpty(privateCustomerIds) && customerIds.size() != privateCustomerIds.size()) {
                return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_EXISTS_NORMAL_STATUS_NO_CHANGE);
            }
        }
        // 如果是勾选，需要校验勾选的客户是否都在权限内
        if (ObjectUtil.equals(pageSelVo.getEditType(), NumberConstants.INTEGER_ONE) && pageSelVo.getCustomerIds().size() != customerIds.size()) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_LIST_CHANGED);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        // 尝试加锁
        String lockKey = RedisLockKeyEnum.BATCH_MODIFY_CRM_LOCK.getRealKey(user.getOrgId(), user.getUserId());
        Boolean tryLock = RedisUtil.tryLock(lockKey, 1, NumberConstants.HALF_HOURS_SECONDS, TimeUnit.SECONDS);
        if (!tryLock) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_LIST_BATCH_MODIFYING);
        }
        try {
            // 缓存到redis中
            RedisDataKeyEnum redisDataKeyEnum = pageSelVo.getOperateType() == 1 ? RedisDataKeyEnum.MONITOR_CRM_BATCH_UPDATE : RedisDataKeyEnum.MONITOR_CRM_BATCH_CHANGE;
            String key = redisDataKeyEnum.getRealKey(user.getTenantId(), user.getOrgId(), user.getUserId(), pageSelVo.getEditId());
            if (RedisUtil.hasKey(key)) {
                RedisUtil.delete(key);
            }
            RedisUtil.listRightPushAll(key, customerIds);
            RedisUtil.setExpireByKey(key, redisDataKeyEnum.getExpire());
            return BaseResult.ofSuccess((long) customerIds.size());
        } finally {
            RedisUtil.unlock(lockKey, 1);
        }
    }


    /**
     * 批量交接客户
     *
     * @param crmCustomerHandoverVo 交接分管人参数
     * @return {@link BaseResult }<{@link Object }>
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> batchChangePersonCharge(CrmCustomerHandoverVo crmCustomerHandoverVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 尝试加锁
        String lockKey = RedisLockKeyEnum.BATCH_MODIFY_MONITOR_CRM_LOCK.getRealKey(user.getOrgId(), user.getUserId());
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
            String key = RedisDataKeyEnum.MONITOR_CRM_BATCH_CHANGE.getRealKey(user.getTenantId(), user.getOrgId(), user.getUserId(), crmCustomerHandoverVo.getEditId());
            try {
                List<Long> customerIds = checkCustomerAndGetCustomerIds(crmCustomerHandoverVo, key, importProcess);
                if (CollUtil.isEmpty(customerIds)) {
                    return;
                }
                importProcess.setProgress(50.0);
                importProgressService.setProgress(importProcess);
                Date start = new Date();
                crmCustomerBaseTwoService.customerPrivateHandover(customerIds, crmCustomerHandoverVo, start);
                importProcess.setImportStatus(true);
                importProcess.setProgress(100.0);
                importProgressService.setProgress(importProcess);
                log.info("异步批量交接监管信息总时间:{}s", DateUtil.between(DateUtil.date(), start, DateUnit.SECOND));
                transactionManager.commit(status);
            } catch (Exception e) {
                log.error("crm batch change exception：{}", e.getMessage());
                transactionManager.rollback(status);
            } finally {
                // 释放锁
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
     * 校验客户信息且获取需要更新的客户id信息
     *
     * @param crmCustomerHandoverVo 交接参数
     * @param key                   redis存储的客户key
     * @param importProcess         进度
     * @return 客户id集合
     */
    private List<Long> checkCustomerAndGetCustomerIds(CrmCustomerHandoverVo crmCustomerHandoverVo, String key, ImportProcess importProcess) {
        if (!RedisUtil.hasKey(key)) {
            importProcess.setEndImportProcess(CustomerErrorCode.CUSTOMER_LIST_CHANGED.getMessage());
            importProgressService.setProgress(importProcess);
            return Lists.newArrayList();
        }
        importProcess.setProcessWithResult(10, Lists.newArrayList());
        List<Long> customerIds = new ArrayList<>();
        List<Long> element;
        while (CollUtil.isNotEmpty(element = RedisUtil.listLeftPop(key, NumberConstants.ONE_THOUSAND))) {
            customerIds.addAll(element);
            // 查询私海客户可查询范围信息
            if (crmCustomerBaseTwoService.checkCustomerCount(element)) {
                importProcess.setEndImportProcess(CustomerErrorCode.CUSTOMER_LIST_CHANGED.getMessage());
                importProgressService.setProgress(importProcess);
                return Lists.newArrayList();
            }
        }

        // 是否有异常
        boolean hasError = false;
        // 客户校验
        List<String> result = crmCustomerBaseTwoService.checkCustomerInfo(crmCustomerHandoverVo);
        List<ImportValidatorResult> importResultList = importProcess.getImportResultList();
        for (String s : result) {
            importResultList.add(ImportValidatorResult.error(s));
            hasError = true;
        }

        // 客户分管人校验
        // 人员信息挨个校验
        for (CrmChargeUser crmCustomerHandoverVoUser : crmCustomerHandoverVo.getUsers()) {
            CrmCustomerHandoverVo userCheck = new CrmCustomerHandoverVo();
            userCheck.setUsers(Lists.newArrayList(crmCustomerHandoverVoUser));
            userCheck.setCustomerIds(crmCustomerHandoverVo.getCustomerIds());
            result = crmCustomerBaseTwoService.checkUser(userCheck);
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

        if (CollUtil.isEmpty(customerIds)) {
            importProcess.setImportStatus(true);
            importProcess.setProgress(100.0);
            importProgressService.setProgress(importProcess);
            return Lists.newArrayList();
        }
        return customerIds;
    }


    /**
     * 检查监管客户数量
     *
     * @param customerIds 客户id集合
     * @return boolean
     */
    private boolean checkMonitorCount(List<Long> customerIds) {
        CrmCustomerBaseDynamicDataPageSelVo pageSelVo = new CrmCustomerBaseDynamicDataPageSelVo();
        // 设置监管客户可查询范围信息
        crmCustomerBaseTwoService.setPageParam(pageSelVo);
        setOpenRange(pageSelVo);
        pageSelVo.setCustomerIds(customerIds);
        Long count = baseMapper.selectMonitorCount(pageSelVo);
        return Objects.isNull(count) || count != customerIds.size();
    }
}
