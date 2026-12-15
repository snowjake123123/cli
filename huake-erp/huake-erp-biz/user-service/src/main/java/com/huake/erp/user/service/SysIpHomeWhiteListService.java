package com.huake.erp.user.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.dao.SysIpHomeWhiteListMapper;
import com.huake.erp.user.entity.SysIpHomeWhiteList;
import com.huake.erp.user.entity.SysLoginLog;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * ip归属地临时白名单(SysIpHomeWhiteList)表服务实现类
 *
 * @author kimi
 * @since 2023-11-06
 */
@Service
public class SysIpHomeWhiteListService extends ServiceImpl<SysIpHomeWhiteListMapper, SysIpHomeWhiteList> {
    @Resource
    private SysSecurityPolicyService policyService;

    public boolean selectIsExistWhiteList(SecurityUserInfo user, SysLoginLog loginLog) {
        List<SysIpHomeWhiteList> sysIpHomeWhiteLists = baseMapper.selectUserIpHomeWhiteList(user.getUserId(),
                user.getOrgId(), user.getTenantId());
        if (CollUtil.isEmpty(sysIpHomeWhiteLists)) {
            return false;
        }
        List<SysIpHomeWhiteList> ipHomeWhiteLists = sysIpHomeWhiteLists.stream().filter(c ->
                loginLog.getProvince().startsWith(c.getProvince()) && loginLog.getCity().startsWith(c.getCity())).toList();
        if (CollUtil.isEmpty(ipHomeWhiteLists)) {
            return false;
        }
        SysIpHomeWhiteList sysIpHomeWhiteList = ipHomeWhiteLists.get(0);
        if (DateUtil.compare(DateUtil.offsetDay(sysIpHomeWhiteList.getTakingEffectTime(),
                policyService.detail(user).getWhitelistValidityPeriod()), loginLog.getLoginDate()) < 0) {
            baseMapper.deleteById(sysIpHomeWhiteList.getId());
            return false;
        }
        return true;
    }

}
