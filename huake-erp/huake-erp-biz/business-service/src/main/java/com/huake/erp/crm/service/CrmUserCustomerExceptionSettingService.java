package com.huake.erp.crm.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.dao.CrmUserCustomerExceptionSettingMapper;
import com.huake.erp.crm.entity.CrmChargeUser;
import com.huake.erp.crm.entity.CrmUserCustomerExceptionSetting;
import com.huake.erp.crm.service.es.CrmCustomerEsService;
import com.huake.erp.crm.vo.req.CrmExceptionSettingReqVo;
import com.huake.erp.crm.vo.req.CrmThresholdSelVo;
import com.huake.erp.crm.vo.resp.CrmUserCustomerExceptionSettingVo;
import com.huake.erp.model.base.msg.CustomerErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.CrmFollowedUpCommonService;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * @author jiangzc
 * @since 2024-06-26
 */

@Service
@Slf4j
public class CrmUserCustomerExceptionSettingService extends ServiceImpl<CrmUserCustomerExceptionSettingMapper,
        CrmUserCustomerExceptionSetting> {

    @Resource
    private CrmChargeUserService crmChargeUserService;
    @Resource
    private CrmFollowedUpCommonService crmFollowedUpCommonService;
    @Resource
    private CrmCustomerEsService crmCustomerEsService;
    @Resource
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;

    public List<CrmUserCustomerExceptionSettingVo> selectExceptionSettingList(CrmThresholdSelVo thresholdSelVo) {
        return baseMapper.selectExceptionSettingList(thresholdSelVo);
    }


    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> updateSettings(CrmExceptionSettingReqVo reqVo) {
        List<Long> userIds = reqVo.getUserIds();
        if (CollUtil.isEmpty(userIds)) {
            return BaseResult.ofFail(CustomerErrorCode.PLEASE_SELECT_THE_PERSONNEL_TO_BE_SET);
        }
        List<CrmChargeUser> crmChargeUsers = crmChargeUserService.getAllUseFulChargeUserByUserIds(reqVo.getUserIds());
        List<Long> customerIds = crmChargeUsers.stream().map(CrmChargeUser::getCustomerId).distinct().toList();

        SecurityUserInfo user = SecurityUtil.getUser();
        LambdaQueryWrapper<CrmUserCustomerExceptionSetting> eq = new LambdaQueryWrapper<CrmUserCustomerExceptionSetting>()
                .in(CrmUserCustomerExceptionSetting::getUserId, reqVo.getUserIds())
                .eq(CrmUserCustomerExceptionSetting::getOrgId, user.getOrgId())
                .eq(CrmUserCustomerExceptionSetting::getTenantId, user.getTenantId());
        if (Boolean.TRUE.equals(reqVo.getIsOpen())) {
            List<CrmUserCustomerExceptionSetting> checkList = baseMapper.selectList(eq);
            if (CollUtil.isNotEmpty(checkList)) {
                List<Long> errorIds = checkList.stream().map(CrmUserCustomerExceptionSetting::getId).toList();
                log.error("Update Customer exception setting :Contains abnormal data.. userId : {}", errorIds);
                removeBatchByIds(errorIds);
            }
            List<CrmUserCustomerExceptionSetting> insertEntities = buildExceptionSettings(reqVo, user);
            saveBatch(insertEntities);

            //此处将所有用户的作为分管人的客户 释放日期置为null
            crmChargeUserService.update(new LambdaUpdateWrapper<CrmChargeUser>()
                    .in(CrmChargeUser::getUserId, reqVo.getUserIds()).set(CrmChargeUser::getReleaseDate, null));
            // 批量保存客户到ES
            if (CollUtil.isNotEmpty(customerIds)) {
                crmCustomerEsService.buildAndSaveCustomerListToEs(customerIds);
            }
        } else {
            baseMapper.delete(eq);
            List<Long> list = crmChargeUsers.stream().map(CrmChargeUser::getId).toList();
            if (CollUtil.isEmpty(list)) {
                return BaseResult.ofSuccess();
            }
            crmChargeUserService.update(new LambdaUpdateWrapper<CrmChargeUser>()
                    .in(CrmChargeUser::getId, list)
                    .set(CrmChargeUser::getCalculatedContactTime, new Date())
                    .set(CrmChargeUser::getCalculatedDealTime, new Date()));

            if (CollUtil.isNotEmpty(customerIds)) {
                threadPoolTaskExecutor.execute(() -> {
                    // 计算分管人释放时间
                    crmFollowedUpCommonService.handlerCalculatedTime(
                            customerIds,
                            reqVo.getUserIds(),
                            user.getOrgId(),
                            user.getTenantId());

                    crmCustomerEsService.buildAndSaveCustomerListToEs(customerIds);
                });
            }
        }
        return BaseResult.ofSuccess();
    }

    @NotNull
    private static List<CrmUserCustomerExceptionSetting> buildExceptionSettings(CrmExceptionSettingReqVo reqVo,
                                                                                SecurityUserInfo user) {
        List<CrmUserCustomerExceptionSetting> insertEntities = new ArrayList<>(reqVo.getUserIds().size());
        for (Long userId : reqVo.getUserIds()) {
            CrmUserCustomerExceptionSetting exceptionSetting = new CrmUserCustomerExceptionSetting();
            exceptionSetting.setUserId(userId);
            exceptionSetting.setOrgId(user.getOrgId());
            exceptionSetting.setTenantId(user.getTenantId());
            insertEntities.add(exceptionSetting);
        }
        return insertEntities;
    }

    public List<CrmUserCustomerExceptionSetting> getOrgList(Long orgId, Long tenantId) {
        return baseMapper.getOrgList(orgId, tenantId);
    }
}
