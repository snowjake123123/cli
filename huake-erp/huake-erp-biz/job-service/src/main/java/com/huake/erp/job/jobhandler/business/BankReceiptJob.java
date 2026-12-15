package com.huake.erp.job.jobhandler.business;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import com.huake.erp.fms.service.FmsCollectionClaimService;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.user.dao.SysTenantMapper;
import com.huake.erp.user.entity.SysOrganization;
import com.huake.erp.user.service.SysOrganizationService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 水单删除定时任务
 *
 * @author kimi
 * @since 2023-03-14
 */
@Slf4j
@Component
public class BankReceiptJob {

    @Resource
    private FmsCollectionClaimService collectionClaimService;
    @Resource
    private SysTenantMapper sysTenantMapper;

    @Resource
    private SysOrganizationService sysOrganizationService;

    @Resource
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;

    @Resource
    private SysParamSettingService sysParamSettingService;

    /**
     * 水单删除定时任务
     */
    @XxlJob("bankReceiptHandler")
    public void bankReceiptHandler() {
        XxlJobHelper.log("定时任务【水单删除】============================{}",
                DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));
        log.info("定时任务【水单删除】==========================={}",
                DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));
        List<Long> tenantIds = sysTenantMapper.getAllTenantId();
        for (Long tenantId : tenantIds) {
            // 根据租户获取组织信息
            threadPoolTaskExecutor.execute(() -> {
                List<SysOrganization> organizations = sysOrganizationService.getAllOrganizationByTenantId(tenantId);
                for (SysOrganization organization : organizations) {
                    Integer day = getValue(organization.getOrgId(), tenantId);
                    collectionClaimService.deleteBankReceipt(organization.getOrgId(), day);
                }
            });
        }
    }

    /**
     * 获取天数信息
     *
     * @param orgId    组织id
     * @param tenantId 租户id
     * @return 获取对应的天数信息
     */
    private Integer getValue(Long orgId, Long tenantId) {
        SysParamSetting paramSetting =
                sysParamSettingService.getParamValueByKeyAndOrg(SysParamKeyEnum.RETENTION_PERIOD_OF_MEMO.getParamKey(),
                        orgId, tenantId);
        if (Objects.isNull(paramSetting)) {
            return NumberConstants.ZERO;
        }
        int result = Integer.parseInt(paramSetting.getParamValue());
        // 最小值 0
        return Math.max(result, 0);
    }

}
