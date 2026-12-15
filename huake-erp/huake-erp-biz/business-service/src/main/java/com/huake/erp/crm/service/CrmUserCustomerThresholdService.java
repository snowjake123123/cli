package com.huake.erp.crm.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Maps;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.dao.CrmUserCustomerThresholdMapper;
import com.huake.erp.crm.entity.CrmUserCustomerThreshold;
import com.huake.erp.crm.vo.req.CrmThresholdBatchVo;
import com.huake.erp.crm.vo.req.CrmThresholdSelVo;
import com.huake.erp.crm.vo.resp.CrmUserCustomerThresholdEditVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.CustomerErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.user.vo.req.SysUserReqVo;
import com.huake.erp.user.vo.resp.SysUserListVo;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 用户库容(CrmUserCustomerThreshold)表服务实现类
 *
 * @author kimi
 * @since 2023-10-27
 */
@Service
public class CrmUserCustomerThresholdService extends ServiceImpl<CrmUserCustomerThresholdMapper, CrmUserCustomerThreshold> {
    @Resource
    private SysParamSettingService paramSettingService;
    @Resource
    private SysUserService userService;

    /**
     * 批量库容设置
     *
     * @param batchVo 用户批量库容
     * @return 是否成功
     */
    public BaseResult<Object> setThresholdBatch(CrmThresholdBatchVo batchVo) {
        // 判断库容
        BaseResult<Object> result = storageCapacityJudgment(batchVo.getCustomerFilingThreshold(),
                batchVo.getTransactionCustomerThreshold(), batchVo.getUncompletedCustomerThreshold());
        if (Objects.nonNull(result)) {
            return result;
        }

        SecurityUserInfo user = SecurityUtil.getUser();
        List<Long> userIds = batchVo.getUserIds();
        //查询已有数据
        List<CrmUserCustomerThreshold> crmUserCustomerThresholds = list(new LambdaQueryWrapper<CrmUserCustomerThreshold>()
                .in(CrmUserCustomerThreshold::getUserId, userIds)
                .eq(CrmUserCustomerThreshold::getOrgId, user.getOrgId())
                .eq(CrmUserCustomerThreshold::getTenantId, user.getTenantId()));
        if (CollUtil.isNotEmpty(crmUserCustomerThresholds)) {
            //已有数据更新操作
            Set<Long> existIds = crmUserCustomerThresholds.stream().map(CrmUserCustomerThreshold::getUserId).collect(Collectors.toSet());
            LambdaUpdateWrapper<CrmUserCustomerThreshold> lqw = new LambdaUpdateWrapper<>();
            lqw.set(CrmUserCustomerThreshold::getCustomerFilingThreshold, batchVo.getCustomerFilingThreshold())
                    .set(CrmUserCustomerThreshold::getTransactionCustomerThreshold,
                            batchVo.getTransactionCustomerThreshold())
                    .set(CrmUserCustomerThreshold::getUncompletedCustomerThreshold,
                            batchVo.getUncompletedCustomerThreshold())
                    .in(CrmUserCustomerThreshold::getUserId, existIds);
            update(lqw);
            userIds.removeAll(existIds);
        }
        //没有的数据插入操作
        if (CollUtil.isNotEmpty(userIds)) {
            baseMapper.insertAll(CollUtil.trans(userIds, u -> {
                CrmUserCustomerThreshold t = new CrmUserCustomerThreshold();
                t.setId(IdWorker.getId());
                t.setUserId(u);
                t.setCustomerFilingThreshold(batchVo.getCustomerFilingThreshold());
                t.setUncompletedCustomerThreshold(batchVo.getUncompletedCustomerThreshold());
                t.setTransactionCustomerThreshold(batchVo.getTransactionCustomerThreshold());
                t.setOrgId(user.getOrgId());
                t.setTenantId(user.getTenantId());
                return t;
            }));
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 保存库容设置
     *
     * @param thresholds 用户批量库容
     * @return 是否成功
     */
    public BaseResult<Object> saveUserThreshold(List<CrmUserCustomerThreshold> thresholds) {
        for (CrmUserCustomerThreshold threshold : thresholds) {
            BaseResult<Object> result = storageCapacityJudgment(threshold.getCustomerFilingThreshold(),
                    threshold.getTransactionCustomerThreshold(), threshold.getUncompletedCustomerThreshold());
            if (Objects.nonNull(result)) {
                return result;
            }
        }

        if (CollUtil.isNotEmpty(thresholds)) {
            SecurityUserInfo user = SecurityUtil.getUser();

            Map<Long, Long> thresholdMap = getThreshold(user, thresholds);

            thresholds.forEach(t -> {
                t.setOrgId(user.getOrgId());
                t.setTenantId(user.getTenantId());
                if (Objects.isNull(t.getId())) {
                    t.setId(thresholdMap.getOrDefault(t.getUserId(), null));
                }
            });
            List<CrmUserCustomerThreshold> insertDatas = thresholds.stream().filter(d -> Objects.isNull(d.getId())
                            || Objects.equals(d.getId(), NumberConstants.LONG_ZERO))
                    .toList();
            if (CollUtil.isNotEmpty(insertDatas)) {
                insertDatas.forEach(t -> t.setId(IdWorker.getId()));
                baseMapper.insertAll(insertDatas);
            }
            List<CrmUserCustomerThreshold> updateDatas = thresholds.stream().filter(d -> Objects.nonNull(d.getId())
                            && !Objects.equals(d.getId(), NumberConstants.LONG_ZERO))
                    .toList();
            updateBatch(updateDatas);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 获取用户所属库容信息
     *
     * @param user       用户
     * @param thresholds 用户库容
     * @return 用户所属库容信息
     */
    private Map<Long, Long> getThreshold(SecurityUserInfo user, List<CrmUserCustomerThreshold> thresholds) {
        if (CollUtil.isEmpty(thresholds)) {
            return Maps.newHashMap();
        }
        LambdaQueryWrapper<CrmUserCustomerThreshold> queryWrapper = new LambdaQueryWrapper<CrmUserCustomerThreshold>()
                .in(CrmUserCustomerThreshold::getUserId, thresholds.stream().map(CrmUserCustomerThreshold::getUserId)
                        .collect(Collectors.toSet()))
                .eq(CrmUserCustomerThreshold::getOrgId, user.getOrgId())
                .eq(CrmUserCustomerThreshold::getTenantId, user.getTenantId());
        return list(queryWrapper).stream().collect(Collectors.toMap(CrmUserCustomerThreshold::getUserId,
                CrmUserCustomerThreshold::getId));
    }

    private void updateBatch(List<CrmUserCustomerThreshold> updateDatas) {
        if (CollUtil.isEmpty(updateDatas)) {
            return;
        }

        for (CrmUserCustomerThreshold threshold : updateDatas) {
            LambdaUpdateWrapper<CrmUserCustomerThreshold> updateWrapper =
                    new LambdaUpdateWrapper<CrmUserCustomerThreshold>()
                            .set(CrmUserCustomerThreshold::getCustomerFilingThreshold,
                                    threshold.getCustomerFilingThreshold())
                            .set(CrmUserCustomerThreshold::getTransactionCustomerThreshold,
                                    threshold.getTransactionCustomerThreshold())
                            .set(CrmUserCustomerThreshold::getUncompletedCustomerThreshold,
                                    threshold.getUncompletedCustomerThreshold())
                            .eq(CrmUserCustomerThreshold::getId, threshold.getId());
            update(updateWrapper);
        }
    }


    /**
     * 分页模糊搜索
     *
     * @param thresholdSelVo 筛选条件
     * @return 查询结果
     */
    public Page<CrmUserCustomerThreshold> selectThresholdListPage(CrmThresholdSelVo thresholdSelVo) {
        thresholdSelVo.setTenantId(SecurityUtil.getUser().getTenantId());
        thresholdSelVo.setOrgId(SecurityUtil.getUser().getOrgId());
        Page<CrmUserCustomerThreshold> page = new Page<>(thresholdSelVo.getPageNum(), thresholdSelVo.getPageSize());
        Page<CrmUserCustomerThreshold> crmUserCustomerThresholdPage = baseMapper.selectThresholdList(thresholdSelVo, page);
        if (CollUtil.isNotEmpty(crmUserCustomerThresholdPage.getRecords())) {
            setThreshold(crmUserCustomerThresholdPage.getRecords(), thresholdSelVo);
        }
        return crmUserCustomerThresholdPage;
    }

    /**
     * 模糊搜索
     *
     * @param thresholdSelVo 筛选条件
     * @return 查询结果
     */
    public List<CrmUserCustomerThreshold> selectThresholdList(CrmThresholdSelVo thresholdSelVo) {
        List<CrmUserCustomerThreshold> crmUserCustomerThresholds = baseMapper.selectThresholdList(thresholdSelVo);
        if (CollUtil.isNotEmpty(crmUserCustomerThresholds)) {
            setThreshold(crmUserCustomerThresholds, thresholdSelVo);
        }
        return crmUserCustomerThresholds;
    }

    private void setThreshold(List<CrmUserCustomerThreshold> crmUserCustomerThresholds,
                              CrmThresholdSelVo thresholdSelVo) {
        //成交客户阈值开关
        Boolean transaction = getSysParamValue(SysParamKeyEnum.IS_ENABLE_THE_TRANSACTION_CUSTOMER_STORAGE_SETTING,
                thresholdSelVo.getTenantId(), thresholdSelVo.getOrgId());
        //未成交客户阈值开关
        Boolean uncompleted = getSysParamValue(SysParamKeyEnum.IS_ENABLE_THE_UNCOMPLETED_CUSTOMER_STORAGE_SETTING,
                thresholdSelVo.getTenantId(), thresholdSelVo.getOrgId());
        //分管客户阈值开关
        Boolean customerFile = getSysParamValue(SysParamKeyEnum.IS_ENABLE_CUSTOMER_FILE_STORAGE_SETTING,
                thresholdSelVo.getTenantId(), thresholdSelVo.getOrgId());
        crmUserCustomerThresholds.forEach(t -> {
            t.setCustomerFilingThreshold(Boolean.FALSE.equals(customerFile) ? null : t.getCustomerFilingThreshold());
            t.setTransactionCustomerThreshold(Boolean.FALSE.equals(transaction) ? null : t.getTransactionCustomerThreshold());
            t.setUncompletedCustomerThreshold(Boolean.FALSE.equals(uncompleted) ? null : t.getUncompletedCustomerThreshold());
        });
    }

    public BaseResult<List<SysUserListVo>> getSubordinates() {
        SecurityUserInfo user = SecurityUtil.getUser();
        Set<Long> userIds = userService.selectLeaderSelfAndSubUserIds(user);
        if (CollUtil.isEmpty(userIds)) {
            SysUserListVo listVo = new SysUserListVo();
            BeanUtil.copyProperties(user, listVo);
            return BaseResult.ofSuccess(CollUtil.newArrayList(listVo));
        }
        SysUserReqVo reqVo = new SysUserReqVo();
        reqVo.setUserIdList(userIds.stream().toList());
        return userService.getUserList(reqVo);
    }

    /**
     * 是否可以编辑 如果系统参数中三个值都为关闭状态不能编辑
     *
     * @return 是否可以修改
     */
    public BaseResult<CrmUserCustomerThresholdEditVo> isEdit() {
        SecurityUserInfo user = SecurityUtil.getUser();
        //成交客户阈值开关
        Boolean transaction = getSysParamValue(SysParamKeyEnum.IS_ENABLE_THE_TRANSACTION_CUSTOMER_STORAGE_SETTING,
                user.getTenantId(), user.getOrgId());
        //未成交客户阈值开关
        Boolean uncompleted = getSysParamValue(SysParamKeyEnum.IS_ENABLE_THE_UNCOMPLETED_CUSTOMER_STORAGE_SETTING,
                user.getTenantId(), user.getOrgId());
        //分管客户阈值开关
        Boolean customerFile = getSysParamValue(SysParamKeyEnum.IS_ENABLE_CUSTOMER_FILE_STORAGE_SETTING,
                user.getTenantId(), user.getOrgId());
        if (Arrays.asList(transaction, uncompleted, customerFile).contains(Boolean.TRUE)) {
            CrmUserCustomerThresholdEditVo result = new CrmUserCustomerThresholdEditVo(transaction,
                    uncompleted, customerFile);
            return BaseResult.ofSuccess(result);
        }
        return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_SC_NOT_EDIT);
    }

    /**
     * 判断库容设置的正确与否
     * 私海库容 >= 未成交客户 + 已成交客户
     *
     * @param customerFilingThreshold      私海客户数
     * @param transactionCustomerThreshold 已成交客户数
     * @param uncompletedCustomerThreshold 未成交客户数
     * @return 是否有错
     */
    private BaseResult<Object> storageCapacityJudgment(Integer customerFilingThreshold,
                                                       Integer transactionCustomerThreshold,
                                                       Integer uncompletedCustomerThreshold) {
        if (Objects.isNull(customerFilingThreshold)) {
            return null;
        }

        // 私海客户 < 未成交 + 已成交
        if (ObjectUtil.isAllNotEmpty(transactionCustomerThreshold, uncompletedCustomerThreshold)
                && (customerFilingThreshold < (transactionCustomerThreshold + uncompletedCustomerThreshold))) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_SC_STORAGE_ALL_CAPACITY);

        }

        // 私海客户 < 未成交
        if (Objects.nonNull(uncompletedCustomerThreshold) && customerFilingThreshold < uncompletedCustomerThreshold) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_SC_STORAGE_UNCOMPLETED_CAPACITY);
        }

        // 私海客户 < 已成交
        if (Objects.nonNull(transactionCustomerThreshold) && customerFilingThreshold < transactionCustomerThreshold) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_SC_STORAGE_CLOSED_CAPACITY);
        }
        return null;
    }

    /**
     * 获取系统参数
     *
     * @param sysParamKeyEnum 要获取的系统参数
     * @param tenantId        租户id
     * @param orgId           组织id
     * @return 系统参数的值
     */
    private Boolean getSysParamValue(SysParamKeyEnum sysParamKeyEnum, Long tenantId, Long orgId) {
        SysParamSetting sysParamSetting = paramSettingService.getParamValueByKeyAndOrg(
                sysParamKeyEnum.getParamKey(), orgId, tenantId);
        return Boolean.valueOf(sysParamSetting.getParamValue());
    }
}
