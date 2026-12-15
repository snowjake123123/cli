package com.huake.erp.business.service;

import com.huake.erp.business.vo.req.SaleQuotaHistoryRequestVo;
import com.huake.erp.business.vo.resp.SaleQuotaHistoryExecuteRespVo;
import com.huake.erp.business.vo.resp.SaleQuotaHistoryOrgExecuteResultVo;
import com.huake.erp.user.dao.SysOrganizationMapper;
import com.huake.erp.user.entity.SysOrganization;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 销售目标历史修正服务
 *
 * @author lwk
 * @since 2026-08-21
 */
@Service
public class SaleQuotaEmpHistoryMigrationService {

    @Resource
    private SysOrganizationMapper sysOrganizationMapper;
    @Resource
    private SaleQuotaEmpHistoryOrgService saleQuotaEmpHistoryOrgService;

    /**
     * 按全部有效组织同步执行历史禁用员工的目标修正。
     */
    public SaleQuotaHistoryExecuteRespVo execute(SaleQuotaHistoryRequestVo req) {
        List<SysOrganization> orgs = sysOrganizationMapper.selectAllOrganization();
        SaleQuotaHistoryExecuteRespVo result = new SaleQuotaHistoryExecuteRespVo();
        result.setOrgList(new ArrayList<>());
        int totalSuccess = 0;
        int totalSkip = 0;
        int totalFail = 0;
        BigDecimal totalReleaseTask = BigDecimal.ZERO;
        BigDecimal totalReleaseChallenge = BigDecimal.ZERO;
        for (SysOrganization org : orgs) {
            SaleQuotaHistoryOrgExecuteResultVo orgResult;
            try {
                orgResult = saleQuotaEmpHistoryOrgService.executeOneOrg(
                        org, req == null ? null : req.getUserIds());
            } catch (Exception ex) {
                orgResult = new SaleQuotaHistoryOrgExecuteResultVo();
                orgResult.setOrgId(org.getOrgId());
                orgResult.setOrgName(org.getOrgName());
                orgResult.setSuccessCount(0);
                orgResult.setSkipCount(0);
                orgResult.setFailCount(1);
                orgResult.setReleaseTaskSum(BigDecimal.ZERO);
                orgResult.setReleaseChallengeSum(BigDecimal.ZERO);
                SaleQuotaHistoryOrgExecuteResultVo.FailDetail detail =
                        new SaleQuotaHistoryOrgExecuteResultVo.FailDetail();
                detail.setMessage(ex.getMessage());
                orgResult.setFailDetails(Collections.singletonList(detail));
            }
            result.getOrgList().add(orgResult);
            totalSuccess += valueOrZero(orgResult.getSuccessCount());
            totalSkip += valueOrZero(orgResult.getSkipCount());
            totalFail += valueOrZero(orgResult.getFailCount());
            totalReleaseTask = totalReleaseTask.add(valueOrZero(orgResult.getReleaseTaskSum()));
            totalReleaseChallenge = totalReleaseChallenge.add(valueOrZero(orgResult.getReleaseChallengeSum()));
        }
        result.setTotalSuccess(totalSuccess);
        result.setTotalSkip(totalSkip);
        result.setTotalFail(totalFail);
        result.setTotalReleaseTask(totalReleaseTask);
        result.setTotalReleaseChallenge(totalReleaseChallenge);
        return result;
    }

    private int valueOrZero(Integer value) {
        return value == null ? 0 : value;
    }

    private BigDecimal valueOrZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
