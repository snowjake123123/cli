package com.huake.erp.user.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.model.base.model.SysTenant;
import com.huake.erp.user.dao.SysTenantMapper;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @author wangkai
 * @since 2023-07-12
 */
@Service
public class SysTenantService extends ServiceImpl<SysTenantMapper, SysTenant> {


    /**
     * 查询所有的租户ID
     *
     * @return 租户ID
     */
    public List<Long> getAllTenantId() {
        return baseMapper.getAllTenantId();
    }


    public SysTenant getTenantById(Long tenantId) {
        return baseMapper.getTenantById(tenantId);
    }

    /**
     * 查询所有的租户ID
     *
     * @return 租户ID
     */
    public List<SysTenant> getAllNormalTenant() {
        return baseMapper.getAllNormalTenant();
    }
}
