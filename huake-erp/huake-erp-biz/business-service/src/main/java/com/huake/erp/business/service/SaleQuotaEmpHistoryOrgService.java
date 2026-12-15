package com.huake.erp.business.service;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.business.vo.resp.SaleQuotaHistoryOrgExecuteResultVo;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.user.dao.SysUserMapper;
import com.huake.erp.user.entity.SysOrganization;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.vo.req.SaleQuotaUserChangeDTO;
import com.huake.erp.user.vo.req.SaleQuotaUserChangeItem;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 销售目标历史修正组织级事务服务
 *
 * @author lwk
 * @since 2026-08-21
 */
@Service
public class SaleQuotaEmpHistoryOrgService {

    private static final int ACTION_TYPE_DISABLE = 1;
    private static final int MAX_USER_BATCH_SIZE = 500;

    @Resource
    private SysUserMapper sysUserMapper;
    @Resource
    private SaleQuotaEmpMigrationService saleQuotaEmpMigrationService;

    /**
     * 单个组织独立事务；失败向上抛出，由外层记录该组织失败并继续处理其他组织。
     */
    @Transactional(rollbackFor = Exception.class)
    public SaleQuotaHistoryOrgExecuteResultVo executeOneOrg(SysOrganization org, List<Long> userIds) {
        List<SysUser> users = sysUserMapper.selectSaleQuotaHistoryDisabledUsers(org.getOrgId(), userIds);
        SaleQuotaHistoryOrgExecuteResultVo result = new SaleQuotaHistoryOrgExecuteResultVo();
        result.setOrgId(org.getOrgId());
        result.setOrgName(org.getOrgName());
        result.setSuccessCount(0);
        result.setSkipCount(0);
        result.setFailCount(0);
        result.setReleaseTaskSum(BigDecimal.ZERO);
        result.setReleaseChallengeSum(BigDecimal.ZERO);
        for (List<SysUser> userBatch : CollUtil.split(users, MAX_USER_BATCH_SIZE)) {
            SaleQuotaUserChangeDTO dto = new SaleQuotaUserChangeDTO();
            dto.setActionType(ACTION_TYPE_DISABLE);
            dto.setActionTime(LocalDateTime.now());
            dto.setTenantId(org.getTenantId());
            dto.setOperatorId(SecurityUtil.getCurrentUserId());
            dto.setItems(userBatch.stream().map(user -> buildChangeItem(user, org.getOrgId()))
                    .collect(Collectors.toList()));
            SaleQuotaEmpMigrationService.MigrationResult batchResult = saleQuotaEmpMigrationService.handle(dto);
            result.setSuccessCount(result.getSuccessCount() + batchResult.getSuccessCount());
            result.setSkipCount(result.getSkipCount() + batchResult.getSkipCount());
            result.setReleaseTaskSum(result.getReleaseTaskSum().add(batchResult.getReleaseTask()));
            result.setReleaseChallengeSum(result.getReleaseChallengeSum().add(batchResult.getReleaseChallenge()));
        }
        return result;
    }

    private SaleQuotaUserChangeItem buildChangeItem(SysUser user, Long orgId) {
        SaleQuotaUserChangeItem item = new SaleQuotaUserChangeItem();
        item.setUserId(user.getUserId());
        item.setOrgId(orgId);
        item.setDimissionDate(user.getDimissionDate().toInstant()
                .atZone(ZoneId.systemDefault()).toLocalDateTime());
        return item;
    }
}
