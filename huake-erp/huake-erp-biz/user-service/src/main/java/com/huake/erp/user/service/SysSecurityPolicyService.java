package com.huake.erp.user.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.NumberUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.PopErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.dao.SysSecurityPolicyMapper;
import com.huake.erp.user.entity.SysSecurityPolicy;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 安全策略(SysSecurityPolicy)表服务实现类
 *
 * @author kimi
 * @since 2023-11-06
 */
@Slf4j
@Service
public class SysSecurityPolicyService extends ServiceImpl<SysSecurityPolicyMapper, SysSecurityPolicy> {
    @Value("${WARNING_TIMES}")
    private Integer warningTimes;
    @Value("${STATISTICAL_PERIOD}")
    private Integer statisticalPeriod;
    @Value("${WHITELIST_VALIDITY_PERIOD}")
    private Integer whitelistValidityPeriod;

    public SysSecurityPolicy detail(SecurityUserInfo user) {
        return getSysSecurityPolicy(user.getOrgId(), user.getTenantId());
    }

    @NotNull
    public SysSecurityPolicy getSysSecurityPolicy(Long orgId, Long tenantId) {
        SysSecurityPolicy sysSecurityPolicy = baseMapper.selectOrgSecurityPolicy(orgId, tenantId);
        if (Objects.isNull(sysSecurityPolicy)) {
            sysSecurityPolicy = new SysSecurityPolicy();
        }
        if (Objects.isNull(sysSecurityPolicy.getStatisticalPeriod())) {
            sysSecurityPolicy.setStatisticalPeriod(statisticalPeriod);
        }
        if (Objects.isNull(sysSecurityPolicy.getWhitelistValidityPeriod())) {
            sysSecurityPolicy.setWhitelistValidityPeriod(whitelistValidityPeriod);
        }
        if (Objects.isNull(sysSecurityPolicy.getWarningTimes())) {
            sysSecurityPolicy.setWarningTimes(warningTimes);
        }
        if (Objects.isNull(sysSecurityPolicy.getMsgNoticeSwitch())) {
            sysSecurityPolicy.setMsgNoticeSwitch(Boolean.FALSE);
        }
        if (Objects.isNull(sysSecurityPolicy.getMailNoticeSwitch())) {
            sysSecurityPolicy.setMailNoticeSwitch(Boolean.FALSE);
        }
        if (CharSequenceUtil.isNotBlank(sysSecurityPolicy.getCommonLanding())) {
            sysSecurityPolicy.setCommonLandingList(baseMapper.selectAreas(sysSecurityPolicy.getCommonLanding()));
        }
        return sysSecurityPolicy;
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> edit(SysSecurityPolicy policy) {
        log.info("修改安全策略：{}", policy);
        SecurityUserInfo user = SecurityUtil.getUser();
        if (NumberUtil.equals(user.getOrgId(), policy.getOrgId())) {
            return BaseResult.ofFail(PopErrorCode.SECURITY_POLICIES_OF_OTHER_ORGANIZATIONS_CANNOT_MODIFIED);
        }
        if ((Objects.nonNull(policy.getId()) && Objects.nonNull(getById(policy.getId())))) {
            policy.setOrgId(user.getOrgId());
            policy.setTenantId(user.getTenantId());
            policy.setUpdateBy(user.getUserId());
            policy.setUpdateTime(new Date());
            return BaseResult.ofSuccess(updateById(policy));
        }
        LambdaQueryWrapper<SysSecurityPolicy> queryWrapper = new LambdaQueryWrapper<SysSecurityPolicy>()
                .eq(SysSecurityPolicy::getOrgId, policy.getOrgId());
        List<SysSecurityPolicy> list = list(queryWrapper);
        if (CollUtil.isNotEmpty(list)) {
            baseMapper.delete(queryWrapper);
        }
        policy.setId(IdWorker.getId());
        policy.setOrgId(user.getOrgId());
        policy.setTenantId(user.getTenantId());
        policy.setCreateBy(user.getUserId());
        policy.setCreateTime(new Date());
        return BaseResult.ofSuccess(baseMapper.insert(policy));
    }


    public BaseResult<Object> checkHaveCommonLanding() {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (user.getIsTenantAdmin()) {
            return BaseResult.ofSuccess();
        }
        SysSecurityPolicy detail = detail(user);
        //如果是管理员，并且当前组织未设置常用登陆地，则需要预警，加弹窗提示
        // GMTL-6469需求将预警更改为如果没有设置常用登录地，将给所有成员都弹框
        if (Boolean.TRUE.equals(Objects.isNull(detail.getCommonLandingList()))) {
            return BaseResult.ofFail(PopErrorCode.NO_COMMON_LANDING);
        }
        return BaseResult.ofSuccess();
    }


}
