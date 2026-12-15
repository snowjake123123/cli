package com.huake.erp.job.jobhandler.crm;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import com.huake.erp.crm.service.CrmJobService;
import com.huake.erp.model.base.msg.AuthXXLJobMsg;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.user.dao.SysTenantMapper;
import com.huake.erp.user.entity.SysOrganization;
import com.huake.erp.user.service.SysOrganizationService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 标记老客户任务
 *
 * @author lwk
 * @since 2024-05-06
 */
@Slf4j
@Component
public class MaskOldCustomerJob {
    @Resource
    private CrmJobService crmJobService;

    @Resource
    private SysTenantMapper sysTenantMapper;

    @Resource
    private SysOrganizationService sysOrganizationService;

    @Resource
    private SysParamSettingService sysParamSettingService;


    /**
     * 标记老客户任务
     */
    @XxlJob("maskOldCustomersJob")
    public void maskOldCustomersJob() {
        XxlJobHelper.log("标记老客户任务开始============================{}",
                DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));
        log.info("标记老客户任务开始============================{}",
                DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));

        String xxlSuccessResponse = AuthXXLJobMsg.XXL_SUCCESS_RESPONSE;
        // 记录成功任务个数
        AtomicInteger totalTasks = new AtomicInteger(0);
        AtomicInteger successTasks = new AtomicInteger(0);
        // 获取所有的租户
        List<Long> tenantIds = sysTenantMapper.getAllTenantId();
        try {
            for (Long tenantId : tenantIds) {
                // 根据租户获取组织信息
                List<SysOrganization> organizations = sysOrganizationService.getAllOrganizationByTenantId(tenantId);
                totalTasks.getAndSet(totalTasks.get() + organizations.size());
                for (SysOrganization organization : organizations) {
                    // 获取老客户判定规则
                    String maskOldRule = getMaskOldRule(organization.getTenantId(), organization.getOrgId());
                    if (Objects.isNull(maskOldRule)) {
                        log.error("标记老客户任务失败，失败原因：未找到对应的老客户判定规则");
                        continue;
                    }
                    // 获取对应的天数信息
                    crmJobService.handleMaskOldCustomers(organization.getOrgId(), organization.getTenantId(), maskOldRule);
                    successTasks.getAndSet(successTasks.get() + 1);
                }
            }
        } catch (Exception e) {
            log.error(e.getMessage(), e);
        }
        log.info("标记老客户任务结束============================{}",
                DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));
        XxlJobHelper.log("标记老客户任务结束============================{}",
                DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));
        //返回XXL-JOB执行备注
        String successMsg = StrUtil.format(xxlSuccessResponse, totalTasks, successTasks);
        XxlJobHelper.handleSuccess(successMsg);
    }

    /**
     * 获取老客户判定规则
     *
     * @param tenantId 租户id
     * @param orgId    组织id
     * @return 获取对应的天数信息
     */
    private String getMaskOldRule(Long tenantId, Long orgId) {
        SysParamSetting paramSetting = sysParamSettingService.getParamValueByKeyAndOrg(SysParamKeyEnum.CRM_MASK_OLD_RULE.getParamKey(),
                orgId, tenantId);
        if (Objects.isNull(paramSetting)) {
            return null;
        }
        return paramSetting.getParamValue();
    }

}
