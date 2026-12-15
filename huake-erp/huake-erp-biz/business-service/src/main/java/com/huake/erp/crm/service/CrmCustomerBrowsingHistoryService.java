package com.huake.erp.crm.service;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.NumberUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.dao.CrmCustomerBrowsingHistoryMapper;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.entity.CrmCustomerBrowsingHistory;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.CustomerErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysParamSettingService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Date;
import java.util.Objects;

/**
 * 客户-用户浏览记录信息 服务实现类
 *
 * @author heyangyang
 * @since 2023-08-23
 */
@Service
public class CrmCustomerBrowsingHistoryService
        extends ServiceImpl<CrmCustomerBrowsingHistoryMapper, CrmCustomerBrowsingHistory>
        implements IService<CrmCustomerBrowsingHistory> {

    @Resource
    private SysParamSettingService sysParamSettingService;
    @Resource
    private CrmCustomerBaseService crmCustomerBaseService;

    /**
     * 是否可以访问客户详情
     *
     * @param customerId 客户id
     * @return 是否可以访问客户详情
     */
    public BaseResult<Object> access(Long customerId) {
        CrmCustomerBase customerBase = crmCustomerBaseService.getById(customerId);
        if (Objects.isNull(customerBase)
                || !Objects.equals(customerBase.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_NOT_EXIST);
        }

        SecurityUserInfo user = SecurityUtil.getUser();
        SysParamSetting sysParamSetting = sysParamSettingService.getParamValueByKeyAndOrg(
                SysParamKeyEnum.CRM_MAXIMUM_DAILY_BROWSING_LIMIT.getParamKey(),
                user.getOrgId());
        // 无系统配置
        if (Objects.isNull(sysParamSetting)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_BROWSING_MISSING_SYSTEM_CONFIGURATION);
        }

        // 判断是否已经存在历史记录
        LambdaQueryWrapper<CrmCustomerBrowsingHistory> lambdaQueryWrapper =
                new LambdaQueryWrapper<CrmCustomerBrowsingHistory>()
                        .eq(CrmCustomerBrowsingHistory::getCustomerId, customerId)
                        .eq(CrmCustomerBrowsingHistory::getOrgId, user.getOrgId())
                        .ge(CrmCustomerBrowsingHistory::getCreateTime, DateUtil.beginOfDay(new Date()));
        if (!NumberUtil.equals(count(lambdaQueryWrapper), NumberConstants.ZERO)) {
            return BaseResult.ofSuccess();
        }

        // 判断数量是否已满
        lambdaQueryWrapper = new LambdaQueryWrapper<CrmCustomerBrowsingHistory>()
                .eq(CrmCustomerBrowsingHistory::getCreateBy, user.getUserId())
                .eq(CrmCustomerBrowsingHistory::getOrgId, user.getOrgId())
                .ge(CrmCustomerBrowsingHistory::getCreateTime, DateUtil.beginOfDay(new Date()));
        Long number = Long.valueOf(sysParamSetting.getParamValue());
        if (number.compareTo(count(lambdaQueryWrapper)) <= 0) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_BROWSING_EXCEEDED_ACCESS_LIMIT);
        }

        // 新增记录返回正确信息
        CrmCustomerBrowsingHistory crmCustomerBrowsingHistory = new CrmCustomerBrowsingHistory();
        crmCustomerBrowsingHistory.setCustomerId(customerId);
        crmCustomerBrowsingHistory.setCreateBy(user.getUserId());
        crmCustomerBrowsingHistory.setCreateTime(new Date());
        crmCustomerBrowsingHistory.setOrgId(user.getOrgId());
        crmCustomerBrowsingHistory.setTenantId(user.getTenantId());
        this.save(crmCustomerBrowsingHistory);

        return BaseResult.ofSuccess();
    }
}
