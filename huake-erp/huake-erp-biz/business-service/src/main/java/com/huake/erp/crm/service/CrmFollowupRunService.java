package com.huake.erp.crm.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.context.TenantIgnoreContext;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SimpleUserContextHolder;
import com.huake.erp.crm.dao.CrmChargeUserMapper;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.service.es.CrmCustomerEsService;
import com.huake.erp.crm.vo.req.CrmFollowupRunReqVo;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * 按指定客户复用每日待跟进与到期释放流程。
 *
 * @author 杨海生
 * @since 2026-10-30
 */
@Service
@Slf4j
public class CrmFollowupRunService {

    @Resource
    private CrmCustomerBaseService crmCustomerBaseService;
    @Resource
    private CrmChargeUserMapper crmChargeUserMapper;
    @Resource
    private CrmJobService crmJobService;
    @Resource
    private CrmCustomerEsService crmCustomerEsService;

    /**
     * 测试入口按客户编码跨组织查找，不校验登录、归属人员或客户状态。
     * 使用客户自身组织的最新参数和真实当前时间重算，满足自动释放条件时实际释放，并清除已释放关系的领取等待限制。
     * 各阶段沿用原任务事务，后续阶段失败不会回滚此前已经提交的阶段。
     *
     * @param request 必填客户编码
     * @return 全部阶段是否执行成功；客户未找到时返回 false
     */
    public BaseResult<Boolean> run(CrmFollowupRunReqVo request) {
        // 1. 只按编码定位客户，避免使用调用人的组织和租户。
        log.info("按客户编码执行待跟进检查，customerCode={}", request.getCustomerCode());
        CrmCustomerBase customer = findCustomer(request.getCustomerCode());
        if (customer == null) {
            log.warn("未找到待重算客户，customerCode={}", request.getCustomerCode());
            return BaseResult.ofSuccess(Boolean.FALSE);
        }
        // 2. 复用定时任务的系统身份，执行后恢复调用线程上下文。
        SecurityUserInfo previous = HuakeSecurityContextHolder.getContext();
        SimpleUserInfo previousSimple = SimpleUserContextHolder.getContext();
        try {
            SecurityUserInfo systemUser = SecurityUserInfo.build(customer.getTenantId(), customer.getOrgId(), CommonConstants.SYSTEM_BY);
            HuakeSecurityContextHolder.setContext(systemUser);
            SimpleUserContextHolder.setContext(SimpleUserInfo.from(systemUser));
            runCustomer(customer);
            return BaseResult.ofSuccess(Boolean.TRUE);
        } finally {
            // 重算成功或失败均恢复上下文，防止后续请求串用客户组织。
            if (previous == null) {
                HuakeSecurityContextHolder.clearContext();
            } else {
                HuakeSecurityContextHolder.setContext(previous);
            }
            if (previousSimple == null) {
                SimpleUserContextHolder.clearContext();
            } else {
                SimpleUserContextHolder.setContext(previousSimple);
            }
        }
    }

    /**
     * 在客户自身组织上下文中复用原任务的重算、释放和索引同步。
     */
    private void runCustomer(CrmCustomerBase customer) {
        // 1. 使用客户自身的范围，供任务查询和写入使用，不作权限判断。
        Long customerId = customer.getCustomerId();
        List<Long> customerIds = List.of(customerId);
        Long orgId = customer.getOrgId();
        Long tenantId = customer.getTenantId();

        // 使用同一实时期限查询，测试入口只处理指定客户。
        crmJobService.jobHighSeasPond(tenantId, orgId, customerIds);

        // 4. 释放完成后再清除历史释放时间，避免本次释放重新生成领取等待限制。
        int cleared = crmChargeUserMapper.clearReceiveCooldown(customerId, orgId);
        log.info("测试客户领取等待限制已清除，orgId={}, customerId={}, cleared={}", orgId, customerId, cleared);

        // 5. 仅同步该客户的列表索引，不执行全组织库容清理与索引重建。
        crmCustomerEsService.updateCustomerToEs(customerIds);
        log.info("指定客户待跟进检查完成，orgId={}, customerId={}", orgId, customerId);
    }

    /**
     * 仅查找客户身份与实际所属范围，临时忽略租户拦截并在查询后恢复。
     */
    private CrmCustomerBase findCustomer(String customerCode) {
        boolean previousIgnore = TenantIgnoreContext.isIgnored();
        try {
            TenantIgnoreContext.setIgnore(true);
            return crmCustomerBaseService.getOne(new LambdaQueryWrapper<CrmCustomerBase>()
                    .select(CrmCustomerBase::getCustomerId, CrmCustomerBase::getOrgId, CrmCustomerBase::getTenantId)
                    .eq(CrmCustomerBase::getCustomerCode, StringUtils.trimToNull(customerCode)));
        } finally {
            if (previousIgnore) {
                TenantIgnoreContext.setIgnore(true);
            } else {
                TenantIgnoreContext.clear();
            }
        }
    }
}
