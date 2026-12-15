package com.huake.erp.user.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.BearerTokenException;
import com.huake.erp.model.base.annotation.ReflectionMethod;
import com.huake.erp.model.base.msg.AuthErrorCode;
import com.huake.erp.model.base.vo.TableCapacity;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.dao.SysTenantExpansionMapper;
import com.huake.erp.user.entity.SysTenantExpansion;
import com.huake.erp.user.util.OnlineUserUtil;
import com.huake.erp.workbenches.vo.resp.HelpPopupVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;


/**
 * 租户登录人数限制服务实现类
 *
 * @author zhangfan
 * @since 2024-05-10
 */
@Slf4j
@Service
public class SysTenantExpansionService extends ServiceImpl<SysTenantExpansionMapper, SysTenantExpansion> {


    @Value("${spring.redis.redisScanCount:3000}")
    private Long redisScanCount;

    public HelpPopupVo checkLoginCount(SecurityUserInfo securityUserInfo, boolean checkException) {
        Long tenantId = securityUserInfo.getTenantId();
        HelpPopupVo result = new HelpPopupVo();
        //查询租户订购用户数
        result.setCustomerCount(securityUserInfo.getTenantUserCount());
        //获取在线用户
        result.setCustomerOnlineCount(OnlineUserUtil.getOnlineCount(tenantId, redisScanCount));
        // 判断是否超出租户订购用户数 >= 判断是否等于是因为每次登录成功后会更新redis中的在线用户数
        if (checkException && result.getCustomerOnlineCount() >= result.getCustomerCount()) {
            throw new BearerTokenException(AuthErrorCode.USER_COUNT_OUT.getMessage(), AuthErrorCode.USER_COUNT_OUT.getCode());
        }
        // 查询智能沟通配额
        List<Map<String, Object>> chatQuotaList = baseMapper.getChatQuotaList(tenantId);
        if (chatQuotaList != null && !chatQuotaList.isEmpty()) {
            List<HelpPopupVo.ChatAccountQuota> quotaList = new ArrayList<>();
            for (Map<String, Object> quota : chatQuotaList) {
                HelpPopupVo.ChatAccountQuota accountQuota = new HelpPopupVo.ChatAccountQuota();
                accountQuota.setAccountType((String) quota.get("account_type"));
                accountQuota.setAccount((Integer) quota.get("max_account_count"));
                quotaList.add(accountQuota);
            }
            result.setChatAccountQuotaList(quotaList);
        }
        return result;
    }

    @Transactional(rollbackFor = Exception.class)
    public void batchUpdateUsedCapacity(List<SysTenantExpansion> tenantExpansionList) {
        baseMapper.batchUpdateUsedCapacity(tenantExpansionList);
    }

    @ReflectionMethod
    public SysTenantExpansion selectUsedCapacityByTenantId(Long tenantId) {
        return baseMapper.selectUsedCapacityByTenantId(tenantId);
    }

    public List<String> getTableNamesHasTenantId(String schemaName) {
        return baseMapper.getTableNamesHasTenantId(schemaName);
    }

    public List<TableCapacity> getTableCapacity(String schemaName, List<String> tableNames) {
        return baseMapper.getTableCapacity(schemaName, tableNames);
    }

    public List<Map<String, Object>> getSingleTableRows(String tableName) {
        return baseMapper.getSingleTableRows(tableName);
    }

    public List<Map<String, Object>> staticsFileSize() {
        return baseMapper.staticsFileSize();
    }

    public List<SysTenantExpansion> getTenantInitCapacityList() {
        return baseMapper.getTenantInitCapacityList();
    }

    /**
     * 根据到期日期查询租户列表
     *
     * @param expirationDate 到期日期
     * @return 租户列表
     */
    public List<SysTenantExpansion> getTenantsByExpirationDate(Date expirationDate) {
        return baseMapper.getTenantsByExpirationDate(expirationDate);
    }
}
