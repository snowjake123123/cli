package com.huake.erp.user.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.user.dao.SysUserClientMapper;
import com.huake.erp.user.entity.SysUserClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @author jiangzc
 * @since 2025-08-11
 */
@Slf4j
@Service
public class SysUserClientService extends ServiceImpl<SysUserClientMapper, SysUserClient> {

    public void deleteHisClientUsed(Long userId, String trimClientId, Long tenantId) {
        baseMapper.deleteHisClientUsed(userId, trimClientId, tenantId);
    }

    public boolean existsByUserIdAndClientId(Long userId, String finalTrimClientId, Long tenantId) {
        List<SysUserClient> sysUserClients = baseMapper.selectExistsByUserIdAndClientId(userId, finalTrimClientId, tenantId);
        return CollUtil.isEmpty(sysUserClients);
    }

    public List<SysUserClient> selectListByUserIdsAndTenantId(List<Long> userIds, Long tenantId) {
        return baseMapper.selectList(new LambdaQueryWrapper<SysUserClient>().in(SysUserClient::getUserId, userIds).eq(SysUserClient::getTenantId, tenantId));
    }

}
