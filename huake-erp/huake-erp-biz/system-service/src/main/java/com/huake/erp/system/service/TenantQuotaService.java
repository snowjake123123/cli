package com.huake.erp.system.service;

import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.system.entity.TenantQuota;
import com.huake.erp.model.system.entity.TenantQuotaLog;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.dao.TenantQuotaMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Date;

/**
 * @author jiangzc
 * @since 2025-07-01
 */
@Service
public class TenantQuotaService extends ServiceImpl<TenantQuotaMapper, TenantQuota> {

    @Resource
    private TenantQuotaLogService tenantQuotaLogService;

    @Transactional(rollbackFor = Exception.class)
    public Boolean expend(Long tenantId) {
        // 修改租户余量
        TenantQuota tenantQuota = baseMapper.selectById(tenantId);
        if (ObjectUtil.isNull(tenantQuota)) {
            return false;
        }
        Long beforeCount = tenantQuota.getAvailableCount();
        Long changeCount = 1L;
        Long afterCount = beforeCount - changeCount;

        int rows = baseMapper.update(new LambdaUpdateWrapper<TenantQuota>()
                .eq(TenantQuota::getTenantId, tenantId)
                .ge(TenantQuota::getAvailableCount, 1)
                .set(TenantQuota::getAvailableCount, tenantQuota.getAvailableCount() - 1));
        if (rows < 1) {
            return false;
        }

        // 添加消耗记录
        SecurityUserInfo user = SecurityUtil.getUser();
        TenantQuotaLog quotaLog = new TenantQuotaLog();
        quotaLog.setLogId(IdWorker.getId());
        quotaLog.setTenantId(tenantId);
        quotaLog.setLogType(2);
        quotaLog.setBeforeCount(beforeCount);
        quotaLog.setChangeCount(changeCount);
        quotaLog.setAfterCount(afterCount);
        quotaLog.setOrgId(user.getOrgId());
        quotaLog.setOperatorName(user.getOrgName());
        quotaLog.setUpdateSource(1);
        quotaLog.setOperateTime(new Date());

        tenantQuotaLogService.save(quotaLog);

        return true;
    }
}
